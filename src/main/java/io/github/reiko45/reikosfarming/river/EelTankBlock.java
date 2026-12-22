package io.github.reiko45.reikosfarming.river;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.growlight.GrowLightBlock;
import io.github.reiko45.reikosfarming.shore.Shores;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * An Eel Tank: a glass tank with copper round it and an electric eel in it. Feed the eel raw fish, and each one keeps it charged for
 * {@code eelTankTime}. While it's charged the tank gives a redstone signal, and keeps the Grow Lights that touch it lit, as many as a mill
 * at full speed would. A Bucket gets the eel out again.
 */
public class EelTankBlock extends BaseEntityBlock {
    public static final MapCodec<EelTankBlock> CODEC = simpleCodec(EelTankBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** Whether there's an eel in it, and whether it's charged. */
    public static final BooleanProperty EEL = BooleanProperty.create("eel");
    public static final BooleanProperty CHARGED = BooleanProperty.create("charged");
    private static final String KEY = "block.reikosfarming.eel_tank.";

    public EelTankBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(EEL, false).setValue(CHARGED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, EEL, CHARGED);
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
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EelTankBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, RiverLife.EEL_TANK_BLOCK_ENTITY.get(), EelTankBlockEntity::serverTick);
    }

    /** Whether there's a charged eel in a tank at {@code pos}. */
    public static boolean isPowering(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof EelTankBlock && state.getValue(CHARGED);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof EelTankBlockEntity tank)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.is(RiverLife.EEL_BUCKET.get()) && !tank.hasEel()) {
            if (!level.isClientSide()) {
                tank.putIn(stack);
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY_FISH, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (tank.hasEel() && (stack.is(Items.BUCKET) || stack.is(Items.WATER_BUCKET))) {
            if (!level.isClientSide()) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, tank.takeOut(), false));
                level.playSound(null, pos, SoundEvents.BUCKET_FILL_FISH, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (stack.is(Shores.FISH)) {
            if (!level.isClientSide()) {
                int added = tank.addFish(stack, false);
                if (added > 0) {
                    stack.consume(added, player);
                    level.playSound(null, pos, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 0.4F, 1.4F);
                }
                player.displayClientMessage(status(tank), true);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof EelTankBlockEntity tank) {
            player.displayClientMessage(status(tank), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** How the eel's doing, shown above the hotbar. */
    public static Component status(EelTankBlockEntity tank) {
        if (!tank.hasEel()) {
            return Component.translatable(KEY + "empty");
        }
        int fish = tank.fish().getCount();
        if (!tank.isCharged()) {
            return Component.translatable(KEY + "flat");
        }
        return Component.translatable(KEY + "charged", Math.max(1, Math.round(tank.charge() / 1200.0F)), fish);
    }

    /** The eel comes out, water and all, and so do the fish it hadn't eaten. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof EelTankBlockEntity tank) {
                tank.spill();
            }
            level.updateNeighbourForOutputSignal(pos, this);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Redstone

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    /** Full strength while the eel's charged; but not to a Grow Light, which a signal would switch off. */
    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(CHARGED) && !(level.getBlockState(pos.relative(direction.getOpposite())).getBlock() instanceof GrowLightBlock) ? 15 : 0;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    /** How much of its charge is left. */
    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof EelTankBlockEntity tank ? tank.comparator() : 0;
    }

    /** It crackles now and then. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(CHARGED)) {
            return;
        }
        if (random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.1 + random.nextDouble() * 0.8, pos.getY() + 0.25 + random.nextDouble() * 0.5,
                    pos.getZ() + 0.1 + random.nextDouble() * 0.8, 0.0, 0.0, 0.0);
        }
        if (random.nextInt(240) == 0) {
            level.playLocalSound(pos, RiverLife.EEL_HUM.get(), SoundSource.BLOCKS, 0.35F, 1.0F, false);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(KEY + "hint").withStyle(ChatFormatting.GRAY));
    }
}
