package dev.movingcastle.gadomancy.growing;

import com.leclowndu93150.thaumaturge.api.capability.PlayerResearch;
import com.leclowndu93150.thaumaturge.api.research.IResearchEntry;
import com.leclowndu93150.thaumaturge.api.research.ResearchUnlockConditions;
import com.leclowndu93150.thaumaturge.api.research.UnlockRequirement;
import com.leclowndu93150.thaumaturge.content.research.ResearchManager;
import dev.movingcastle.gadomancy.Gadomancy;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

/**
 * The four witnessed entries (original {@code GROWING}, {@code GROWING_GROWTH}, {@code GROWING_ATTACK}, {@code GROWING_AGGRESSION}: all {@code setLost}).
 * They cannot be bought: each carries a hidden-entry unlock condition that nothing ever raises ({@link #NEVER}), and a player who sees the thing happen
 * within the original's radius is given the entry outright (the original's {@code ResearchHelper.distributeResearch}: if the parents are done and the
 * entry is not, complete it). Completing an entry directly is how the host's {@code ResearchManager.complete} works: it learns the entry first and does not look at
 * the unlock condition.
 */
public final class GrowingResearch {
    public static final ResourceLocation GROWING = Gadomancy.id("growing");
    public static final ResourceLocation GROWTH = Gadomancy.id("growing_growth");
    public static final ResourceLocation ATTACK = Gadomancy.id("growing_attack");
    public static final ResourceLocation AGGRESSION = Gadomancy.id("growing_aggression");
    public static final ResourceLocation CLUE = Gadomancy.id("growing_growthclue");
    /** A flag nothing grants: the witnessed entries wait on it, so the book never offers them for purchase. */
    public static final ResourceLocation NEVER = Gadomancy.id("flag/never");

    /** The original's radii: growing 12 (the manipulator result), growth 6, attack 16, aggression 6. */
    public static final double R_GROWING = 12.0;
    public static final double R_GROWTH = 6.0;
    public static final double R_ATTACK = 16.0;
    public static final double R_AGGRESSION = 6.0;

    private GrowingResearch() {
    }

    @EventBusSubscriber(modid = Gadomancy.MODID, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {
        }

        @SubscribeEvent
        public static void common(FMLCommonSetupEvent event) {
            event.enqueueWork(() -> {
                for (ResourceLocation entry : new ResourceLocation[] {GROWING, GROWTH, ATTACK, AGGRESSION}) {
                    ResearchUnlockConditions.require(entry, UnlockRequirement.completed(NEVER),
                            Component.translatable("research.gadomancy.growing.locked"));
                }
            });
        }
    }

    /** Gives {@code entry} to every player within {@code radius} of the node block who has its parents and not the entry. */
    public static void witness(ServerLevel level, BlockPos pos, ResourceLocation entry, double radius) {
        witness(level.getEntitiesOfClass(ServerPlayer.class, new AABB(pos).inflate(radius)), pos, entry, radius);
    }

    /** The same for a given set of players (those whose box meets the node block's box grown by the radius, as the original's entity search). */
    public static void witness(Iterable<? extends ServerPlayer> players, BlockPos pos, ResourceLocation entry, double radius) {
        AABB box = new AABB(pos).inflate(radius);
        for (ServerPlayer player : players) {
            if (box.intersects(player.getBoundingBox())) {
                grant(player, entry);
            }
        }
    }

    /** The original's rule for one player; true when it was given now. */
    public static boolean grant(ServerPlayer player, ResourceLocation entry) {
        PlayerResearch knowledge = ResearchManager.of(player);
        if (knowledge.hasCompleted(entry)) {
            return false;
        }
        Holder<IResearchEntry> holder = player.registryAccess().lookup(IResearchEntry.REGISTRY_KEY)
                .flatMap(lookup -> lookup.get(ResourceKey.create(IResearchEntry.REGISTRY_KEY, entry))).orElse(null);
        if (holder == null || !ResearchManager.parentsSatisfied(knowledge, holder.value())) {
            return false;
        }
        return ResearchManager.complete(player, entry);
    }
}
