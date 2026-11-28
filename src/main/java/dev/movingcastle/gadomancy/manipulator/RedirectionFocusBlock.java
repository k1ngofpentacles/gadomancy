package dev.movingcastle.gadomancy.manipulator;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.Block;

/**
 * The Redirection Focus (original {@code BlockStoneMachine} meta 3, the same tile as meta 0 with another texture): the focus of the gate pattern. It
 * behaves as the {@link RandomizationFocusBlock} in everything but its identity (bounds, survival on a manipulator, drops itself, forwards the wand click
 * to the manipulator below); the pattern tells the two apart by block.
 */
public final class RedirectionFocusBlock extends RandomizationFocusBlock {
    public static final MapCodec<RedirectionFocusBlock> CODEC = simpleCodec(RedirectionFocusBlock::new);

    public RedirectionFocusBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }
}
