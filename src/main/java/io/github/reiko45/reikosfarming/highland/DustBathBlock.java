package io.github.reiko45.reikosfarming.highland;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Dust Bath: a wide shallow bowl of fine dust ({@link Highlands#DUST}: wood ash, or sand). Chinchillas roll in it at night to keep their
 * fur as it should be, and chickens and the other farm birds that like to scratch about come to it by day, and are the happier for it
 * ({@link DustBathGoal}). Every bath kicks some of the dust out; a handful fills it up a step.
 */
public class DustBathBlock extends Block {
    public static final MapCodec<DustBathBlock> CODEC = simpleCodec(DustBathBlock::new);
    public static final int FULL = 4;
    /** How much dust there is in it. */
    public static final IntegerProperty DUST = IntegerProperty.create("dust", 0, FULL);
    private static final VoxelShape SHAPE = Shapes.join(box(1.0, 0.0, 1.0, 15.0, 5.0, 15.0), box(3.0, 1.0, 3.0, 13.0, 5.0, 13.0), BooleanOp.ONLY_FIRST);

    public DustBathBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DUST, 0));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DUST);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** It's there to be got into. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return true;
    }

    /** Whether {@code state} is a bath with dust in it. */
    public static boolean hasDust(BlockState state) {
        return state.getBlock() instanceof DustBathBlock && state.getValue(DUST) > 0;
    }

    /** Someone has had a good roll in the bath at {@code pos}: some of the dust's gone. */
    public static void use(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (hasDust(state)) {
            level.setBlock(pos, state.setValue(DUST, state.getValue(DUST) - 1), Block.UPDATE_ALL);
        }
    }

    /** Dust flies out of the bath at {@code pos}. */
    public static void puff(ServerLevel level, BlockPos pos) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()), pos.getX() + 0.5, pos.getY() + 0.35,
                pos.getZ() + 0.5, 6, 0.25, 0.1, 0.25, 0.08);
        level.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 0.35, pos.getZ() + 0.5, 1, 0.2, 0.05, 0.2, 0.01);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        if (!stack.is(Highlands.DUST)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        int dust = state.getValue(DUST);
        if (dust >= FULL) {
            return ItemInteractionResult.CONSUME;
        }
        if (!level.isClientSide()) {
            level.setBlock(pos, state.setValue(DUST, Math.min(FULL, dust + 2)), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 0.8F, 1.2F);
            level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            stack.consume(1, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(DUST) * 15 / FULL;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.dust_bath.hint").withStyle(ChatFormatting.GRAY));
    }
}
