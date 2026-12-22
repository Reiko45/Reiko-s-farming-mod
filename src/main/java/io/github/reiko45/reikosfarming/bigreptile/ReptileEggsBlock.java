package io.github.reiko45.reikosfarming.bigreptile;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A big reptile's clutch, half buried where she laid it. It hatches once it's been kept warm long enough: by the sun, a Heat Lamp or, a
 * python's, by its mother coiled round it. Dug up, it can be moved somewhere warmer, and keeps how far along it is. Its
 * {@link ReptileEggsBlockEntity} knows what's in it.
 */
public class ReptileEggsBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = box(3, 0, 3, 13, 4, 13);

    private final Supplier<? extends EntityType<? extends BigReptileEntity>> layer;
    private final MapCodec<ReptileEggsBlock> codec;

    public ReptileEggsBlock(Supplier<? extends EntityType<? extends BigReptileEntity>> layer, Properties properties) {
        super(properties);
        this.layer = layer;
        this.codec = simpleCodec(copied -> new ReptileEggsBlock(layer, copied));
    }

    @Override
    protected MapCodec<ReptileEggsBlock> codec() {
        return codec;
    }

    /** What hatches out of it. */
    public EntityType<? extends BigReptileEntity> layer() {
        return layer.get();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return true;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        return direction == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ReptileEggsBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, BigReptiles.EGGS_BLOCK_ENTITY.get(), ReptileEggsBlockEntity::serverTick);
    }

    /** A hand laid on them tells how warm they are, and how far along. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof ReptileEggsBlockEntity eggs) {
            player.displayClientMessage(Component.translatable(eggs.isWarm(server) ? "block.reikosfarming.reptile_eggs.warm" : "block.reikosfarming.reptile_eggs.cold",
                    eggs.count(), eggs.percent()), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.reptile_eggs.hint").withStyle(ChatFormatting.GRAY));
    }
}
