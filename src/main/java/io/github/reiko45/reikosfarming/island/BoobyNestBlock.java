package io.github.reiko45.reikosfarming.island;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.ItemAbilities;

/**
 * A blue-footed booby's nest: nothing but a bare patch with a ring of guano round it. Up to two eggs lie in it, which a pair takes turns to
 * keep warm on their feet ({@link BoobyEntity}). The longer boobies live round it, the thicker the ring gets; a shovel scrapes it off as
 * {@linkplain Islands#SEABIRD_GUANO Seabird Guano}.
 */
public class BoobyNestBlock extends Block {
    public static final MapCodec<BoobyNestBlock> CODEC = simpleCodec(BoobyNestBlock::new);
    public static final int MAX_EGGS = 2;
    public static final int MAX_GUANO = 3;
    public static final IntegerProperty EGGS = IntegerProperty.create("eggs", 0, MAX_EGGS);
    public static final IntegerProperty GUANO = IntegerProperty.create("guano", 0, MAX_GUANO);
    /** How near a booby has to be for the ring to grow, and how near one has to be for the eggs to hatch, in blocks. */
    public static final double GUANO_RANGE = 6.0;
    public static final double WARM_RANGE = 3.0;
    private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 2.0, 15.0);

    public BoobyNestBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(EGGS, 0).setValue(GUANO, 0));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(EGGS, GUANO);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** They walk right in. */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    /** Whether a booby could make its nest at {@code pos}: on open ground. */
    public static boolean isGoodSpot(LevelReader level, BlockPos pos) {
        return level.getBlockState(pos).canBeReplaced() && level.getFluidState(pos).isEmpty() && level.getBlockState(pos.below()).is(Islands.BOOBIES_NEST_ON);
    }

    // --- What happens in it

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        tick(level, pos, random.nextDouble() < Islands.boobyHatchChance(), random.nextDouble() < Islands.boobyGuanoChance());
    }

    /** With boobies about, an egg hatches if {@code hatch}, and else the ring of guano gets thicker if {@code guano}. */
    public static void tick(ServerLevel level, BlockPos pos, boolean hatch, boolean guano) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BoobyNestBlock)) {
            return;
        }
        List<BoobyEntity> near = level.getEntitiesOfClass(BoobyEntity.class, new AABB(pos).inflate(GUANO_RANGE), booby -> booby.isAlive() && !booby.isBaby());
        if (near.isEmpty()) {
            return;
        }
        if (hatch && state.getValue(EGGS) > 0 && near.stream().anyMatch(booby -> booby.distanceToSqr(pos.getCenter()) < WARM_RANGE * WARM_RANGE)) {
            hatch(level, pos, near.getFirst().isTrusting());
        } else if (guano && state.getValue(GUANO) < MAX_GUANO) {
            level.setBlock(pos, state.setValue(GUANO, state.getValue(GUANO) + 1), Block.UPDATE_ALL);
        }
    }

    /** One of the eggs hatches. Returns the chick, or null. */
    @Nullable
    public static BoobyEntity hatch(ServerLevel level, BlockPos pos, boolean trusting) {
        BlockState state = level.getBlockState(pos);
        BoobyEntity chick = Islands.BOOBY.get().create(level);
        if (chick == null || !(state.getBlock() instanceof BoobyNestBlock) || state.getValue(EGGS) == 0) {
            return null;
        }
        level.setBlock(pos, state.setValue(EGGS, state.getValue(EGGS) - 1), Block.UPDATE_ALL);
        chick.setKind(BoobyEntity.KINDS.get(level.random.nextInt(BoobyEntity.KINDS.size())));
        chick.setBaby(true);
        chick.setTrusting(trusting);
        chick.setHome(pos.below());
        chick.moveTo(pos.getX() + 0.5, pos.getY() + 0.05, pos.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
        level.addFreshEntity(chick);
        level.playSound(null, pos, SoundEvents.TURTLE_EGG_HATCH, SoundSource.BLOCKS, 0.8F, 1.1F);
        level.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 6, 0.2, 0.1, 0.2, 0.0);
        return chick;
    }

    /** {@code by} scrapes off all the guano there is with a shovel. Returns how much that was. */
    public static int scrape(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by) {
        int guano = state.getValue(GUANO);
        if (guano > 0) {
            level.setBlock(pos, state.setValue(GUANO, 0), Block.UPDATE_ALL);
            popResource(level, pos, new ItemStack(Islands.SEABIRD_GUANO.get(), guano));
            level.playSound(null, pos, SoundEvents.SHOVEL_FLATTEN, SoundSource.BLOCKS, 0.8F, 1.1F);
        }
        return guano;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.canPerformAction(ItemAbilities.SHOVEL_FLATTEN) || state.getValue(GUANO) == 0) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (!level.isClientSide()) {
            scrape(level, pos, state, player);
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            int guano = state.getValue(GUANO);
            player.displayClientMessage(Component.translatable("block.reikosfarming.booby_nest." + (guano > 0 ? "guano" : "clean"), state.getValue(EGGS), guano), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** How many grown boobies live at the nest at {@code pos}, not counting the one called {@code but}. */
    public static int residents(LevelReader level, BlockPos pos, UUID but) {
        return level instanceof Level world ? world.getEntitiesOfClass(BoobyEntity.class, new AABB(pos).inflate(BoobyEntity.RANGE + 8.0, 24.0, BoobyEntity.RANGE + 8.0),
                booby -> booby.isAlive() && !booby.isBaby() && !booby.getUUID().equals(but) && pos.below().equals(booby.getHome())).size() : 0;
    }
}
