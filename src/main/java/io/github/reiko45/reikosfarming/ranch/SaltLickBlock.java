package io.github.reiko45.reikosfarming.ranch;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.preserve.HerbPreserves;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Salt Lick: a block of salt on a board atop a short post. Animals that visit Salt Licks ({@link RangeGame#SALT_LICK_VISITORS})
 * walk over to it for a lick once a day ({@link LickSaltGoal}). Each lick may wear the salt down a little ({@value #WEAR_CHANCE}
 * licks a step, on average); worn down to the board ({@link #BARE}) it draws nothing. A handful of salt builds it back up a step.
 */
public class SaltLickBlock extends Block {
    public static final MapCodec<SaltLickBlock> CODEC = simpleCodec(SaltLickBlock::new);
    /** How far the salt's worn: 0 a fresh block, {@value #BARE} all gone. */
    public static final IntegerProperty WEAR = IntegerProperty.create("wear", 0, 4);
    public static final int BARE = 4;
    /** One lick in this many wears the salt down a step. */
    public static final int WEAR_CHANCE = 10;

    private static final VoxelShape POST = Shapes.or(box(6, 0, 6, 10, 8, 10), box(2, 8, 2, 14, 9, 14));
    /** The salt block as it wears: smaller and lower each step, gone at the last. */
    private static final VoxelShape[] SALT = {
        box(3, 9, 3, 13, 16, 13),
        box(4, 9, 4, 12, 15, 12),
        box(5, 9, 5, 11, 14, 11),
        box(6, 9, 6, 10, 12, 10),
    };
    private static final VoxelShape[] SHAPES = new VoxelShape[BARE + 1];

    static {
        for (int wear = 0; wear <= BARE; wear++) {
            SHAPES[wear] = wear < BARE ? Shapes.or(POST, SALT[wear]) : POST;
        }
    }

    public SaltLickBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WEAR, 0));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WEAR);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(WEAR)];
    }

    /** Animals walk round it, not into it. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    /** Whether {@code state} is a Salt Lick with salt left on it. */
    public static boolean hasSalt(BlockState state) {
        return state.getBlock() instanceof SaltLickBlock && state.getValue(WEAR) < BARE;
    }

    /** A lick at {@code pos}: one in {@value #WEAR_CHANCE} wears the salt down a step. Flecks of salt fly either way. */
    public static void wear(Level level, BlockPos pos, RandomSource random) {
        BlockState state = level.getBlockState(pos);
        if (!hasSalt(state)) {
            return;
        }
        if (level instanceof ServerLevel server) {
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CALCITE.defaultBlockState()),
                    pos.getX() + 0.5, pos.getY() + 0.85, pos.getZ() + 0.5, 4, 0.2, 0.1, 0.2, 0.05);
        }
        if (random.nextInt(WEAR_CHANCE) == 0) {
            level.setBlock(pos, state.setValue(WEAR, state.getValue(WEAR) + 1), Block.UPDATE_ALL);
        }
    }

    /** A handful of salt builds a worn lick back up a step. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(HerbPreserves.C_SALT)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        int wear = state.getValue(WEAR);
        if (wear == 0) {
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.salt_lick.full"), true);
            }
            return ItemInteractionResult.CONSUME;
        }
        if (!level.isClientSide()) {
            level.setBlock(pos, state.setValue(WEAR, wear - 1), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.CALCITE_PLACE, SoundSource.BLOCKS, 1.0F, 1.2F);
            level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            stack.consume(1, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /** A worn lick tells a comparator how much salt is left: 15 fresh, 0 bare. */
    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return (BARE - state.getValue(WEAR)) * 15 / BARE;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
