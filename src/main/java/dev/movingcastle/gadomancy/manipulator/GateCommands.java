package dev.movingcastle.gadomancy.manipulator;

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
 * Staging for the scene and the QA book: {@code /gadomancy gate <pos> run} starts the 400-tick run on the formed gate whose manipulator is at {@code pos}
 * (the work at the start level, no wand needed) and skips the labyrinth step at its end: no portal, no eyes consumed, the node stays. Operators only
 * (permission level 2).
 */
@EventBusSubscriber(modid = Gadomancy.MODID)
public final class GateCommands {
    private GateCommands() {
    }

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> d = event.getDispatcher();
        d.register(Commands.literal("gadomancy").requires(s -> s.hasPermission(2))
                .then(Commands.literal("gate").then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .then(Commands.literal("run").executes(c -> run(c.getSource(), BlockPosArgument.getLoadedBlockPos(c, "pos")))))));
    }

    private static int run(CommandSourceStack source, BlockPos pos) {
        if (!(source.getLevel().getBlockEntity(pos) instanceof NodeManipulatorEntity be) || !be.stageRun()) {
            source.sendFailure(Component.literal("No formed gate that is idle at " + pos.toShortString()));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Gate run started at " + pos.toShortString() + ": 400 ticks, staged, so it ends without opening a labyrinth"
                + " (no portal, no eyes consumed, the node stays)"), true);
        return 1;
    }
}
