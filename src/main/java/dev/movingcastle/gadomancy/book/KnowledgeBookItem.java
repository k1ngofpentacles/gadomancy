package dev.movingcastle.gadomancy.book;

import javax.annotation.Nullable;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Book of Knowledge's item (original {@code ItemBlockKnowledgeBook}): it places only when the clicked face is the top of an arcane
 * pedestal and the block two above the pedestal is air. Otherwise nothing is placed and no message is shown.
 */
public final class KnowledgeBookItem extends BlockItem {
    public KnowledgeBookItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Nullable
    @Override
    protected BlockState getPlacementState(BlockPlaceContext context) {
        if (context.getClickedFace() != Direction.UP || !KnowledgeBookBlock.validAt(context.getLevel(), context.getClickedPos())) {
            return null;
        }
        return super.getPlacementState(context);
    }
}
