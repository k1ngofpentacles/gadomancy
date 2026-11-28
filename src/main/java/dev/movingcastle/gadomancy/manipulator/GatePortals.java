package dev.movingcastle.gadomancy.manipulator;

import com.leclowndu93150.thaumaturge.api.capability.PlayerResearchAccess;
import com.leclowndu93150.thaumaturge.api.labyrinth.LabyrinthHelper;
import com.leclowndu93150.thaumaturge.api.labyrinth.LabyrinthPhase;
import com.leclowndu93150.thaumaturge.api.labyrinth.MazeId;
import com.leclowndu93150.thaumaturge.content.eldritch.OuterLands;
import com.leclowndu93150.thaumaturge.content.eldritch.labyrinth.LabyrinthService;
import com.leclowndu93150.thaumaturge.content.eldritch.portal.LabyrinthTransit;
import com.leclowndu93150.thaumaturge.registry.TTBlocks;
import dev.movingcastle.gadomancy.Gadomancy;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.entity.PortalProcessor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * The gates the manipulator's gate mode has made (original {@code TileAdditionalEldritchPortal}: a player with the research who touches the portal goes
 * through, and the portal block is removed once the maze is built, "will not survive more than one entity passing through"). The portal itself is the
 * host's eldritch portal block, which lets any player in; this record is how we hold it to the original's rule, with the one cancellable hook the host's
 * portal path has, NeoForge's {@link EntityTravelToDimensionEvent} (fired by {@code ServerPlayer.changeDimension} after the destination is worked out):
 * <ul>
 * <li>a player heading to the Outer Lands whose portal entry position (the public {@code Entity.portalProcess}) is a recorded gate: without the research,
 * or at a gate already used, the travel is cancelled and the host's pending transit is released ({@code LabyrinthTransit.abandon}, silent as the
 * original); otherwise the gate is marked used and its portal block removed;</li>
 * <li>when a player leaves the Outer Lands, every used gate's maze is asked to retire ({@code LabyrinthService.unlink}: only a conquered maze does) and
 * the records of retired or vanished mazes, and of gates whose portal block is gone, are dropped, so gate mazes do not hold the host's cap for ever.</li>
 * </ul>
 * A saved list on the overworld; no tick.
 */
@EventBusSubscriber(modid = Gadomancy.MODID)
public final class GatePortals extends SavedData {
    private static final String NAME = "gadomancy_gates";
    private static final SavedData.Factory<GatePortals> FACTORY = new SavedData.Factory<>(GatePortals::new, GatePortals::load, DataFixTypes.LEVEL);

    public enum Decision {
        ALLOW,
        /** The player lacks the Gate research: silent refusal. */
        DENY_NO_RESEARCH,
        /** Someone has gone through already. */
        DENY_USED
    }

    /** One gate: where its portal block is, its maze, and whether it has been passed. */
    public static final class Gate {
        public final ResourceKey<Level> dimension;
        public final BlockPos pos;
        public final MazeId maze;
        private boolean used;

        Gate(ResourceKey<Level> dimension, BlockPos pos, MazeId maze, boolean used) {
            this.dimension = dimension;
            this.pos = pos;
            this.maze = maze;
            this.used = used;
        }

        public boolean used() {
            return this.used;
        }
    }

    private final List<Gate> gates = new ArrayList<>();

    /** The rule as a pure function: the one passage, and the research. */
    public static Decision decide(boolean hasResearch, boolean used) {
        if (used) {
            return Decision.DENY_USED;
        }
        return hasResearch ? Decision.ALLOW : Decision.DENY_NO_RESEARCH;
    }

    public static GatePortals get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    public List<Gate> gates() {
        return this.gates;
    }

    /** Records a new gate (the portal block is already placed at {@code pos}). */
    public Gate record(ResourceKey<Level> dimension, BlockPos pos, MazeId maze) {
        Gate gate = new Gate(dimension, pos.immutable(), maze, false);
        this.gates.add(gate);
        this.setDirty();
        return gate;
    }

    @Nullable
    public Gate at(ResourceKey<Level> dimension, BlockPos pos) {
        for (Gate gate : this.gates) {
            if (gate.dimension.equals(dimension) && gate.pos.equals(pos)) {
                return gate;
            }
        }
        return null;
    }

    public void markUsed(Gate gate) {
        gate.used = true;
        this.setDirty();
    }

    public void remove(Gate gate) {
        if (this.gates.remove(gate)) {
            this.setDirty();
        }
    }

    // ------------------------------------------------------------------ the passage

    @SubscribeEvent
    public static void onTravel(EntityTravelToDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getDimension() != OuterLands.DIMENSION || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        PortalProcessor process = player.portalProcess;
        if (process == null) {
            return;
        }
        GatePortals data = get(level.getServer());
        Gate gate = data.at(level.dimension(), process.getEntryPosition());
        if (gate == null) {
            return;
        }
        // a gate already used refuses, even when its block has gone (a second player standing in it when the first went through)
        if (!gate.used && !level.getBlockState(gate.pos).is(TTBlocks.ELDRITCH_PORTAL.get())) {
            data.remove(gate);
            return;
        }
        ResourceLocation research = ManipulatorMode.E_PORTAL_CREATOR.research;
        if (decide(PlayerResearchAccess.of(player).hasCompleted(research), gate.used) != Decision.ALLOW) {
            event.setCanceled(true);
            LabyrinthTransit.abandon(player);
            return;
        }
        data.markUsed(gate);
        level.removeBlock(gate.pos, false);
    }

    // ------------------------------------------------------------------ housekeeping

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getFrom() == OuterLands.DIMENSION && event.getEntity() instanceof ServerPlayer player) {
            get(player.server).cleanup(player.server);
        }
    }

    /** Asks each used gate's maze to retire and drops the records of retired or vanished mazes and of unused gates whose portal block is gone. */
    public void cleanup(MinecraftServer server) {
        boolean changed = false;
        for (Gate gate : new ArrayList<>(this.gates)) {
            boolean drop;
            if (gate.used) {
                LabyrinthService.unlink(server, gate.maze);
                Optional<com.leclowndu93150.thaumaturge.api.labyrinth.LabyrinthView> view = LabyrinthHelper.byId(server, gate.maze);
                drop = view.isEmpty() || view.get().phase() == LabyrinthPhase.RETIRED;
            } else {
                ServerLevel level = server.getLevel(gate.dimension);
                drop = level != null && level.isLoaded(gate.pos) && !level.getBlockState(gate.pos).is(TTBlocks.ELDRITCH_PORTAL.get());
            }
            if (drop) {
                this.gates.remove(gate);
                changed = true;
            }
        }
        if (changed) {
            this.setDirty();
        }
    }

    // ------------------------------------------------------------------ saving

    public static GatePortals load(CompoundTag tag, HolderLookup.Provider registries) {
        GatePortals data = new GatePortals();
        for (Tag t : tag.getList("gates", Tag.TAG_COMPOUND)) {
            CompoundTag g = (CompoundTag) t;
            ResourceLocation dim = ResourceLocation.tryParse(g.getString("dim"));
            if (dim != null) {
                data.gates.add(new Gate(ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, dim), BlockPos.of(g.getLong("pos")),
                        new MazeId(g.getInt("maze")), g.getBoolean("used")));
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag out = new ListTag();
        for (Gate gate : this.gates) {
            CompoundTag g = new CompoundTag();
            g.putString("dim", gate.dimension.location().toString());
            g.putLong("pos", gate.pos.asLong());
            g.putInt("maze", gate.maze.value());
            g.putBoolean("used", gate.used);
            out.add(g);
        }
        tag.put("gates", out);
        return tag;
    }
}
