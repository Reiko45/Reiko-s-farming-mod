package io.github.reiko45.reikosfarming.mice;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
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
 * A Cat Basket: a low wicker basket with a cushion in it, where a barn cat lives (see {@link BarnCats}).
 *
 * <ul>
 *   <li>Right-click it and your nearest tame cat within {@value BarnCats#CALL_RADIUS} blocks moves in. A stray cat that
 *       comes by an empty basket moves in by itself.</li>
 *   <li>Right-click it again to see who lives there and how many mice it has caught; sneak and right-click to call your
 *       cat back out.</li>
 *   <li>Its cat stays within {@code catBasketRadius} blocks, naps curled up in it and hunts the mice round it.</li>
 * </ul>
 *
 * <p>Only its floor is solid, so the cat sits down in it rather than on top of it.
 */
public class CatBasketBlock extends BaseEntityBlock {
    public static final MapCodec<CatBasketBlock> CODEC = simpleCodec(CatBasketBlock::new);

    private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 6.0, 15.0);
    private static final VoxelShape FLOOR = Block.box(1.0, 0.0, 1.0, 15.0, 2.0, 15.0);

    public CatBasketBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return FLOOR;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return type == PathComputationType.LAND;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CatBasketBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, BarnCats.CAT_BASKET_BLOCK_ENTITY.get(), CatBasketBlockEntity::serverTick);
    }

    /**
     * Moves your nearest tame cat in, tells you who lives here, or (sneaking) calls your cat back out.
     */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CatBasketBlockEntity basket)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            player.displayClientMessage(use(serverLevel, basket, player), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What right-clicking {@code basket} does for {@code player}, and the message it shows them. */
    public static Component use(ServerLevel level, CatBasketBlockEntity basket, Player player) {
        BlockPos pos = basket.getBlockPos();
        Cat resident = basket.resident(level);
        if (basket.hasOccupant()) {
            if (player.isSecondaryUseActive() && resident != null && BarnCats.isOwner(resident, player)) {
                BarnCats.leaveHome(resident);
                level.playSound(null, pos, SoundEvents.CAT_AMBIENT, SoundSource.NEUTRAL, 0.8F, 1.0F);
                return Component.translatable("block.reikosfarming.cat_basket.called_back", resident.getName());
            }
            return Component.translatable("block.reikosfarming.cat_basket.status", basket.occupantName(), basket.catches());
        }
        List<Cat> cats = BarnCats.homelessCatsOf(player, level, pos);
        if (cats.isEmpty()) {
            return Component.translatable("block.reikosfarming.cat_basket.empty", BarnCats.CALL_RADIUS);
        }
        Cat cat = cats.getFirst();
        BarnCats.moveIn(cat, basket);
        level.playSound(null, pos, SoundEvents.CAT_PURR, SoundSource.NEUTRAL, 1.0F, 1.0F);
        return Component.translatable("block.reikosfarming.cat_basket.moved_in", cat.getName());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel
                && level.getBlockEntity(pos) instanceof CatBasketBlockEntity basket) {
            Cat resident = basket.resident(serverLevel);
            if (resident != null) {
                BarnCats.leaveHome(resident);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.cat_basket.hint").withStyle(ChatFormatting.GRAY));
    }
}
