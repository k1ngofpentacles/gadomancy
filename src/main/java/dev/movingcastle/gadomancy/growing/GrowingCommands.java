package dev.movingcastle.gadomancy.growing;

import com.leclowndu93150.thaumaturge.content.aura.node.BlockEntityNode;
import com.mojang.brigadier.CommandDispatcher;
import dev.movingcastle.gadomancy.Gadomancy;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Staging for tests and the QA book: {@code /gadomancy growing <pos>} makes the host node there growing (with the listing and the client sync a
 * {@code /data merge} would skip), {@code /gadomancy growing <pos> clear} makes it a plain node again, {@code /gadomancy growing <pos> prey <prey>}
 * locks it onto a prey (the probe is random and the lock is not saved). Operators only (permission level 2).
 */
@EventBusSubscriber(modid = Gadomancy.MODID)
public final class GrowingCommands {
    private GrowingCommands() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(Commands.literal("gadomancy").requires(s -> s.hasPermission(2))
                .then(Commands.literal("growing")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(c -> run(c.getSource(), BlockPosArgument.getLoadedBlockPos(c, "pos"), false))
                                .then(Commands.literal("clear").executes(c -> run(c.getSource(), BlockPosArgument.getLoadedBlockPos(c, "pos"), true)))
                                .then(Commands.literal("prey").then(Commands.argument("prey", BlockPosArgument.blockPos())
                                        .executes(c -> prey(c.getSource(), BlockPosArgument.getLoadedBlockPos(c, "pos"),
                                                BlockPosArgument.getLoadedBlockPos(c, "prey"))))))));
    }

    /** {@code /gadomancy growing <pos> prey <prey>}: locks a growing node onto a prey node by the probe's own rule (free, no larger), for scenes. */
    private static int prey(CommandSourceStack source, BlockPos pos, BlockPos at) {
        GrowingState s = source.getLevel().getBlockEntity(pos) instanceof BlockEntityNode node ? GrowingNodes.state(node) : null;
        if (s == null || !GrowingNodes.tryLock(source.getLevel(), pos, (BlockEntityNode) source.getLevel().getBlockEntity(pos), s, at)) {
            source.sendFailure(Component.literal("No growing node at " + pos.toShortString() + " or no free, smaller node at " + at.toShortString()));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Preying on " + at.toShortString()), true);
        return 1;
    }

    private static int run(CommandSourceStack source, BlockPos pos, boolean clear) {
        if (!(source.getLevel().getBlockEntity(pos) instanceof BlockEntityNode node)) {
            source.sendFailure(Component.literal("No node at " + pos.toShortString()));
            return 0;
        }
        if (clear) {
            GrowingNodes.clearGrowing(source.getLevel(), node);
        } else {
            GrowingNodes.makeGrowing(source.getLevel(), node);
        }
        source.sendSuccess(() -> Component.literal((clear ? "Plain node at " : "Growing node at ") + pos.toShortString()), true);
        return 1;
    }
}
