package io.github.reiko45.reikosfarming.block;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.item.WateringCanItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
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
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * An open wooden tub that catches rain.
 *
 * <ul>
 *   <li>Put it out in the open. While it rains on it, it fills up (16 buckets at most).</li>
 *   <li>Right-click with a watering can to fill the can, or with a bucket to take or add water.</li>
 *   <li>A sprinkler on top of it or next to it drinks from it, so it works without a water hole.</li>
 *   <li>Pipes and other mods' machines can take water from it. Comparators read how full it is.</li>
 * </ul>
 */
public class RainCollectorBlock extends BaseEntityBlock {
    public static final MapCodec<RainCollectorBlock> CODEC = simpleCodec(RainCollectorBlock::new);
    public static final int MAX_LEVEL = 4;
    /** How full it looks, in quarters. */
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, MAX_LEVEL);
    /** Water in mB for one watering-can pour: a full can (100 pours) is one bucket. */
    public static final int WATER_PER_POUR = 10;

    private static final VoxelShape OUTER = Shapes.block();
    private static final VoxelShape SHAPE = Shapes.join(OUTER, box(2, 2, 2, 14, 16, 14), BooleanOp.ONLY_FIRST);

    public RainCollectorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LEVEL, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEVEL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return OUTER;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RainCollectorBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, ModRegistries.RAIN_COLLECTOR_BLOCK_ENTITY.get(), RainCollectorBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof RainCollectorBlockEntity collector)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.getItem() instanceof WateringCanItem) {
            if (!level.isClientSide()) {
                fillCan(level, pos, player, stack, collector);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // Buckets and other mods' fluid containers.
        if (FluidUtil.getFluidHandler(stack).isPresent()) {
            return FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection())
                    ? ItemInteractionResult.sidedSuccess(level.isClientSide())
                    : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** Tops up a watering can from the collector. Returns how many pours went in. */
    public static int fillCan(Level level, BlockPos pos, @Nullable Player player, ItemStack can, RainCollectorBlockEntity collector) {
        int missing = WateringCanItem.CAPACITY - WateringCanItem.getWater(can);
        int pours = Math.min(missing, collector.getWater() / WATER_PER_POUR);
        if (pours <= 0) {
            if (player != null) {
                player.displayClientMessage(Component.translatable(missing <= 0
                        ? "block.reikosfarming.rain_collector.can_full" : "block.reikosfarming.rain_collector.empty"), true);
            }
            return 0;
        }
        collector.getTank().drain(pours * WATER_PER_POUR, IFluidHandler.FluidAction.EXECUTE);
        WateringCanItem.setWater(can, WateringCanItem.getWater(can) + pours);
        level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
        return pours;
    }

    /** An empty hand shows how much water there is. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof RainCollectorBlockEntity collector)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            player.displayClientMessage(Component.translatable("block.reikosfarming.rain_collector.water",
                    collector.getWater(), RainCollectorBlockEntity.CAPACITY), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof RainCollectorBlockEntity collector
                ? (int) Math.ceil(15.0 * collector.getWater() / RainCollectorBlockEntity.CAPACITY) : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.rain_collector.hint").withStyle(ChatFormatting.GRAY));
    }
}
