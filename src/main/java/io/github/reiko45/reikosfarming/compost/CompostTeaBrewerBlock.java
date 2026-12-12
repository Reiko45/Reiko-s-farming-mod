package io.github.reiko45.reikosfarming.compost;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidUtil;

/**
 * A wooden tub with a copper tap that brews Compost Tea.
 *
 * <ul>
 *   <li>Right-click with Fertilizer to put it in (up to 16), and with a water bucket to pour water
 *       in. A Rain Collector, or Irrigation Pipes from one, beside or under it fill it by themselves.</li>
 *   <li>Each Fertilizer steeps in a bucket of water for {@code compostTeaBrewTime} and makes a bucket of tea.</li>
 *   <li>Irrigation Pipes and sprinklers beside it take the tea. An empty bucket takes a bucketful.</li>
 *   <li>Right-click with an empty hand to see what's in it. Comparators read how much tea it holds.</li>
 * </ul>
 */
public class CompostTeaBrewerBlock extends BaseEntityBlock {
    public static final MapCodec<CompostTeaBrewerBlock> CODEC = simpleCodec(CompostTeaBrewerBlock::new);
    public static final int MAX_LEVEL = 4;
    /** Which way the tap faces. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** How full the tub looks, in quarters. */
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, MAX_LEVEL);
    /** Whether the tub shows tea (brown) rather than water. */
    public static final BooleanProperty TEA = BooleanProperty.create("tea");
    /** Whether it's steeping, so it bubbles. */
    public static final BooleanProperty BREWING = BooleanProperty.create("brewing");

    private static final VoxelShape SHAPE = Shapes.join(Shapes.block(), box(2, 2, 2, 14, 16, 14), BooleanOp.ONLY_FIRST);

    public CompostTeaBrewerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LEVEL, 0)
                .setValue(TEA, false).setValue(BREWING, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LEVEL, TEA, BREWING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.block();
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CompostTeaBrewerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, CompostTea.BREWER_BLOCK_ENTITY.get(), CompostTeaBrewerBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CompostTeaBrewerBlockEntity brewer)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (CompostTeaBrewerBlockEntity.isIngredient(stack)) {
            if (!level.isClientSide()) {
                if (brewer.addFertilizer(stack.copyWithCount(1)) > 0) {
                    stack.consume(1, player);
                    level.playSound(null, pos, SoundEvents.COMPOSTER_FILL, SoundSource.BLOCKS, 1.0F, 0.8F);
                } else {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.compost_tea_brewer.full"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // Water and tea buckets, and other mods' fluid containers.
        if (FluidUtil.getFluidHandler(stack).isPresent()) {
            return FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection())
                    ? ItemInteractionResult.sidedSuccess(level.isClientSide())
                    : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CompostTeaBrewerBlockEntity brewer)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            player.displayClientMessage(status(level, brewer), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What's in the brewer and what it's doing, shown above the hotbar. */
    static Component status(Level level, CompostTeaBrewerBlockEntity brewer) {
        ItemStack ingredient = brewer.getIngredient();
        Component contents = Component.translatable("block.reikosfarming.compost_tea_brewer.contents",
                brewer.getTea(), brewer.getWater(), brewer.getFertilizer(),
                ingredient.isEmpty() ? ModRegistries.FERTILIZER.get().getDescription() : ingredient.getHoverName());
        Component doing;
        if (brewer.canBrew()) {
            int left = Math.max(0, Config.COMPOST_TEA_BREW_TIME.get() - brewer.getProgress());
            doing = Component.translatable("block.reikosfarming.compost_tea_brewer.brewing",
                    StringUtil.formatTickDuration(left, level.tickRateManager().tickrate()));
        } else if (brewer.getFertilizer() == 0) {
            doing = Component.translatable("block.reikosfarming.compost_tea_brewer.needs_fertilizer");
        } else if (brewer.getWater() < CompostTea.TEA_PER_FERTILIZER) {
            doing = Component.translatable("block.reikosfarming.compost_tea_brewer.needs_water");
        } else {
            doing = Component.translatable("block.reikosfarming.compost_tea_brewer.tea_full");
        }
        return Component.translatable("block.reikosfarming.compost_tea_brewer.status", contents, doing);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CompostTeaBrewerBlockEntity brewer) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), brewer.takeFertilizer());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(BREWING) || random.nextInt(3) != 0) {
            return;
        }
        double surface = pos.getY() + 0.3 + state.getValue(LEVEL) * 0.15;
        level.addParticle(ParticleTypes.BUBBLE_POP, pos.getX() + 0.25 + random.nextDouble() * 0.5, surface,
                pos.getZ() + 0.25 + random.nextDouble() * 0.5, 0.0, 0.02, 0.0);
    }

    // --- Comparators read how much tea it holds

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof CompostTeaBrewerBlockEntity brewer) || brewer.getTea() <= 0) {
            return 0;
        }
        return 1 + brewer.getTea() * 14 / CompostTeaBrewerBlockEntity.CAPACITY;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.compost_tea_brewer.hint").withStyle(ChatFormatting.GRAY));
    }
}
