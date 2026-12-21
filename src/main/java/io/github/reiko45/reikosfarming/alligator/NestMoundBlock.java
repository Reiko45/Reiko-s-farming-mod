package io.github.reiko45.reikosfarming.alligator;

import com.mojang.serialization.MapCodec;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Nest Mound: a low heap of mud and rotting plants that an alligator lays her eggs in, warmed by the rot inside it (see
 * {@link NestMoundBlockEntity} and {@link MoundWarmth}). Made from leaves and mud, or heaped up by an alligator herself.
 *
 * <ul>
 *   <li>Right-click with an Alligator Egg to bury it in the mound, or with leaves, grass, ferns, vines or a hay bale (the item tag
 *       {@code reikosfarming:nest_mound_fillings}) to top up its rot and keep it warm.</li>
 *   <li>Right-click with an empty hand to see how it's doing: its eggs, how warm it is and what that'll hatch, and how long its rot
 *       will last. Sneak to dig an egg out.</li>
 *   <li>It steams while it's fresh, and shows its eggs on top while it has any. Comparators read how many eggs are in it.</li>
 * </ul>
 */
public class NestMoundBlock extends BaseEntityBlock {
    public static final MapCodec<NestMoundBlock> CODEC = simpleCodec(NestMoundBlock::new);
    /** Whether it still has rotting plants in it, keeping it warm. */
    public static final BooleanProperty FRESH = BooleanProperty.create("fresh");
    /** Whether there are eggs in it. */
    public static final BooleanProperty EGGS = BooleanProperty.create("eggs");

    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 0, 0, 16, 5, 16), Block.box(2, 5, 2, 14, 9, 14));

    public NestMoundBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FRESH, true).setValue(EGGS, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FRESH, EGGS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Block.canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor,
            LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.DOWN && !canSurvive(state, level, pos)
                ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NestMoundBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Alligators.NEST_MOUND_BLOCK_ENTITY.get(), NestMoundBlockEntity::serverTick);
    }

    /** A mound made by hand from leaves and mud starts fresh, with a few fillings' worth of rot in it. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof NestMoundBlockEntity mound) {
            mound.setRot(Alligators.fillTime() * NestMoundBlockEntity.FRESH_FILLINGS);
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof NestMoundBlockEntity mound)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.is(Alligators.ALLIGATOR_EGG.get())) {
            if (!level.isClientSide()) {
                if (mound.addEggs(1) > 0) {
                    stack.consume(1, player);
                    level.playSound(null, pos, SoundEvents.MUD_PLACE, SoundSource.BLOCKS, 0.8F, 1.2F);
                    level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
                } else {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.nest_mound.full",
                            NestMoundBlockEntity.MAX_EGGS), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (stack.is(Alligators.MOUND_FILLINGS)) {
            if (!level.isClientSide()) {
                if (mound.fill(stack)) {
                    stack.consume(1, player);
                    level.playSound(null, pos, SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 0.8F, 0.9F);
                    level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
                    player.displayClientMessage(mound.describe(), true);
                } else {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.nest_mound.stuffed"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** An empty hand says how the mound is getting on; sneaking, it digs an egg out. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof NestMoundBlockEntity mound)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            if (player.isSecondaryUseActive() && mound.eggCount() > 0) {
                player.getInventory().placeItemBackInInventory(mound.takeEgg());
                level.playSound(null, pos, SoundEvents.MUD_BREAK, SoundSource.BLOCKS, 0.8F, 1.1F);
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            } else {
                player.displayClientMessage(mound.describe(), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof NestMoundBlockEntity mound) {
            for (ItemStack egg : mound.eggItems()) {
                popResource(level, pos, egg);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    /** A fresh mound steams a little as it rots. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(FRESH) && random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.WHITE_SMOKE, pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 0.6,
                    pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0.0, 0.02, 0.0);
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof NestMoundBlockEntity mound ? Math.min(15, mound.eggCount() * 2) : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.nest_mound.hint").withStyle(ChatFormatting.GRAY));
    }
}
