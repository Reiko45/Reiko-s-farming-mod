package io.github.reiko45.reikosfarming.rainforest;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.Tags;

/**
 * A termite mound: a red clay spire, baked hard, with up to {@value #FULL} helpings of termites in every block of it. Stack them and
 * only the top one comes to a point. Poke a stick down it and draw it out for some {@link Rainforest#TERMITES}. More hatch by and by
 * ({@code termiteRegrowChance}).
 */
public class TermiteMoundBlock extends Block {
    public static final int FULL = 3;
    public static final IntegerProperty TERMITES = IntegerProperty.create("termites", 0, FULL);
    /** Whether it's the top of the mound. */
    public static final BooleanProperty TIP = BooleanProperty.create("tip");
    private static final VoxelShape BODY = box(1.0, 0.0, 1.0, 15.0, 16.0, 15.0);
    private static final VoxelShape SPIRE = Shapes.or(box(2.0, 0.0, 2.0, 14.0, 7.0, 14.0), box(4.0, 7.0, 4.0, 12.0, 14.0, 12.0));

    public TermiteMoundBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(TERMITES, 1).setValue(TIP, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TERMITES, TIP);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(TIP) ? SPIRE : BODY;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(TIP, !context.getLevel().getBlockState(context.getClickedPos().above()).is(this));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        return direction == Direction.UP ? state.setValue(TIP, !neighbor.is(this)) : super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    /** How many helpings of termites there are in the mound at {@code pos}: 0 if there's none there. */
    public static int termites(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof TermiteMoundBlock ? state.getValue(TERMITES) : 0;
    }

    /** Takes a helping of termites out of the mound at {@code pos}. Returns whether there was one. */
    public static boolean take(ServerLevel level, BlockPos pos) {
        int termites = termites(level, pos);
        if (termites <= 0) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        level.setBlock(pos, state.setValue(TERMITES, termites - 1), UPDATE_CLIENTS);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.35, 0.25, 0.35, 0.02);
        return true;
    }

    /** A stick poked down it comes out covered in termites. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        if (!stack.is(Tags.Items.RODS_WOODEN) || state.getValue(TERMITES) == 0) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (level instanceof ServerLevel server && take(server, pos)) {
            popResourceFromFace(level, pos, hit.getDirection(), new ItemStack(Rainforest.TERMITES.get()));
            level.playSound(null, pos, SoundEvents.ROOTED_DIRT_HIT, SoundSource.BLOCKS, 0.8F, 1.3F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(TERMITES) < FULL;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextDouble() < Rainforest.termiteRegrowChance()) {
            level.setBlock(pos, state.setValue(TERMITES, Math.min(FULL, state.getValue(TERMITES) + 1)), UPDATE_CLIENTS);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
