package io.github.reiko45.reikosfarming.den;

import javax.annotation.Nullable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A burrow that a family of {@link BurrowAnimal}s lives in: a low heap with a hole in the top. See {@link BurrowBlockEntity}. */
public abstract class BurrowBlock extends DenBlock {
    /** How high the lip of the hole is, in sixteenths of a block. */
    public static final int TOP = 5;
    private static final VoxelShape SHAPE = Shapes.or(box(0.0, 0.0, 0.0, 16.0, 2.0, 16.0), box(2.0, 0.0, 2.0, 14.0, TOP, 14.0));

    protected BurrowBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, net.minecraft.core.BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : (tickLevel, pos, tickState, entity) -> BurrowBlockEntity.serverTick(tickLevel, pos, entity);
    }
}
