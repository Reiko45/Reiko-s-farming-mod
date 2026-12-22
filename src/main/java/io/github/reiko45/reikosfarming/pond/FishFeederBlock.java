package io.github.reiko45.reikosfarming.pond;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.fishfarm.FarmFishEntity;
import io.github.reiko45.reikosfarming.warmfish.WarmWater;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A feed box on a post that turns a pond into a fish farm.
 *
 * <ul>
 *   <li>Put it on the bank of a pond, or in the water. Its pond is the water within
 *       {@code fishFeederRadius} blocks.</li>
 *   <li>Right-click with crops or seeds (or Animal Feed) to fill it: it holds four stacks. Hoppers can fill it too.</li>
 *   <li>Let two fish of a kind into the pond from buckets. Every minute the feeder uses one crop
 *       and a new fish of that kind hatches, until the pond is full: one fish for every four water blocks.</li>
 *   <li>Fishing in the pond catches its fish, as long as two of the kind are left to breed.</li>
 *   <li>Right-click with an empty hand to see the food and the fish.</li>
 * </ul>
 */
public class FishFeederBlock extends BaseEntityBlock implements SimpleWaterloggedBlock {
    public static final MapCodec<FishFeederBlock> CODEC = simpleCodec(FishFeederBlock::new);
    /** Shows feed in the box while it has food. */
    public static final BooleanProperty FILLED = BooleanProperty.create("filled");
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(6.0, 0.0, 6.0, 10.0, 9.0, 10.0),
            Block.box(3.0, 9.0, 3.0, 13.0, 15.0, 13.0));

    public FishFeederBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FILLED, false).setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FILLED, WATERLOGGED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean water = context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER;
        return defaultBlockState().setValue(WATERLOGGED, water);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FishFeederBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, FishPonds.FISH_FEEDER_BLOCK_ENTITY.get(), FishFeederBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!FishFeederBlockEntity.isFishFood(stack) || !(level.getBlockEntity(pos) instanceof FishFeederBlockEntity feeder)) {
            // Anything else does what it normally does, such as emptying a bucket of fish next to the feeder.
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            int moved = stack.getCount() - feeder.insert(stack, false).getCount();
            if (moved > 0) {
                stack.consume(moved, player);
                level.playSound(null, pos, SoundEvents.COMPOSTER_FILL, SoundSource.BLOCKS, 1.0F, 1.2F);
            }
            player.displayClientMessage(moved == 0
                    ? Component.translatable("block.reikosfarming.fish_feeder.full", feeder.food(), FishFeederBlockEntity.CAPACITY)
                    : status((ServerLevel) level, feeder), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof FishFeederBlockEntity feeder)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            player.displayClientMessage(status((ServerLevel) level, feeder), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * The food and the pond, shown above the hotbar, with what's holding breeding up if anything is, how the fry in it are
     * getting on, and whether it's too cold for its catfish and tilapia or too bright for its cave fish.
     */
    static Component status(ServerLevel level, FishFeederBlockEntity feeder) {
        Component pond = pondStatus(level, feeder);
        List<Mob> fish = PondFishing.fishIn(level, feeder.reach());
        long fry = fish.stream().filter(PondFishing::isFry).count();
        if (fry > 0) {
            pond = Component.translatable(feeder.fryFood() > 0 ? "block.reikosfarming.fish_feeder.fry_growing"
                    : "block.reikosfarming.fish_feeder.fry_hungry", pond, fry);
        }
        // Catfish and tilapia in a cold pond: say how many heaters it has and needs.
        boolean warmWaterFish = fish.stream().anyMatch(mob -> mob instanceof FarmFishEntity farmed && farmed.needsWarmWater());
        AABB reach = feeder.reach();
        if (warmWaterFish && !WarmWater.isWarm(level, reach, feeder.getBlockPos())) {
            int needed = WarmWater.heatersNeeded(FishFeederBlockEntity.waterBlocks(level, reach));
            pond = Component.translatable("block.reikosfarming.fish_feeder.too_cold", pond, WarmWater.heaters(level, reach), needed);
        }
        if (fish.stream().anyMatch(mob -> mob instanceof FarmFishEntity farmed && farmed.isTooBright())) {
            pond = Component.translatable("block.reikosfarming.fish_feeder.too_bright", pond);
        }
        return pond;
    }

    /** The food and the pond's fish, with what's holding breeding up if anything is. */
    private static Component pondStatus(ServerLevel level, FishFeederBlockEntity feeder) {
        if (feeder.food() == 0) {
            return Component.translatable("block.reikosfarming.fish_feeder.empty");
        }
        AABB pond = feeder.reach();
        List<Mob> fish = PondFishing.fishIn(level, pond);
        int capacity = FishFeederBlockEntity.capacity(level, pond);
        Component food = Component.translatable("block.reikosfarming.fish_feeder.food", feeder.food(), FishFeederBlockEntity.CAPACITY);
        if (capacity == 0) {
            return Component.translatable("block.reikosfarming.fish_feeder.no_water", food, FishFeederBlockEntity.WATER_PER_FISH);
        }
        if (fish.size() >= capacity) {
            return Component.translatable("block.reikosfarming.fish_feeder.pond_full", food, fish.size());
        }
        if (io.github.reiko45.reikosfarming.swan.PondAlgae.isChoked(level, pond)) {
            int share = (int) Math.round(io.github.reiko45.reikosfarming.swan.PondAlgae.coverage(level, pond) * 100.0);
            return Component.translatable("block.reikosfarming.fish_feeder.algae", food, share);
        }
        if (PondFishing.choosePair(fish, Vec3.atCenterOf(feeder.getBlockPos())).isEmpty()) {
            return Component.translatable("block.reikosfarming.fish_feeder.no_pairs", food, fish.size());
        }
        String every = StringUtil.formatTickDuration(Config.FISH_BREED_TIME.get(), level.tickRateManager().tickrate());
        return Component.translatable("block.reikosfarming.fish_feeder.status", food, fish.size(), capacity, every);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof FishFeederBlockEntity feeder) {
            feeder.contents().forEach(stack -> Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy()));
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how full it is

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof FishFeederBlockEntity feeder) || feeder.food() == 0) {
            return 0;
        }
        return 1 + feeder.food() * 14 / FishFeederBlockEntity.CAPACITY;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.fish_feeder.hint").withStyle(ChatFormatting.GRAY));
    }
}
