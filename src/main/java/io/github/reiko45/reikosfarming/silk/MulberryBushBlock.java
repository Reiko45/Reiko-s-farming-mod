package io.github.reiko45.reikosfarming.silk;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.Tags;

/**
 * A Mulberry Bush: a shrub that stays put and is picked again and again, like a tea bush, for the leaves silkworms eat.
 *
 * <ul>
 *   <li>Plant a Mulberry Cutting on grass, dirt or farmland. It grows in four stages (cutting, young bush, bush, ripe), in
 *       daylight or under a light, a little faster when watered, near bees or under greenhouse glass.</li>
 *   <li>Right-click a ripe bush (dark berries among the leaves) to pick two or three Mulberry Leaves and a Mulberry or two;
 *       it grows more. Now and then there are Silkworm Eggs on the leaves too ({@code silkwormEggChance}). The sickle, the
 *       Auto-Harvester, the Farm Golem and the tractor's harvester pick it too.</li>
 *   <li>Shears snip a cutting off a grown bush, to plant another. Breaking a bush gives its cutting back.</li>
 * </ul>
 *
 * <p>The berries are {@link Sericulture#mulberries()}: HarvestCraft 2 Crops' Mulberry when that's installed. The leaves are
 * always this mod's, as HarvestCraft has none.
 */
public class MulberryBushBlock extends BushBlock implements BonemealableBlock {
    public static final MapCodec<MulberryBushBlock> CODEC = simpleCodec(MulberryBushBlock::new);
    public static final int MAX_AGE = 3;
    /** Where a bush goes back to once it's picked: grown, but not ripe. */
    public static final int PICKED_AGE = 2;
    /** Where a bush goes back to once shears snip a cutting off it. */
    public static final int SNIPPED_AGE = 1;
    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
    private static final VoxelShape CUTTING_SHAPE = box(4, 0, 4, 12, 8, 12);
    private static final VoxelShape YOUNG_SHAPE = box(2, 0, 2, 14, 12, 14);
    private static final VoxelShape GROWN_SHAPE = box(1, 0, 1, 15, 15, 15);

    public MulberryBushBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AGE, 0));
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    /** Whether {@code state} is a ripe mulberry bush, ready to pick. */
    public static boolean isRipe(BlockState state) {
        return state.getBlock() instanceof MulberryBushBlock && state.getValue(AGE) >= MAX_AGE;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(Sericulture.MULBERRY_CUTTING.get());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(AGE)) {
            case 0 -> CUTTING_SHAPE;
            case 1 -> YOUNG_SHAPE;
            default -> GROWN_SHAPE;
        };
    }

    // --- Growing

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(AGE) < MAX_AGE;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int age = state.getValue(AGE);
        if (age < MAX_AGE && level.getRawBrightness(pos.above(), 0) >= 9
                && CommonHooks.canCropGrow(level, pos, state, random.nextDouble() < Config.MULBERRY_BUSH_GROWTH_CHANCE.get())) {
            BlockState grown = state.setValue(AGE, age + 1);
            level.setBlock(pos, grown, Block.UPDATE_CLIENTS);
            CommonHooks.fireCropGrowPost(level, pos, state);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(grown));
        }
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return state.getValue(AGE) < MAX_AGE;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(AGE, Math.min(MAX_AGE, state.getValue(AGE) + 1)), Block.UPDATE_CLIENTS);
    }

    // --- Picking and snipping

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        int age = state.getValue(AGE);
        if (stack.is(Tags.Items.TOOLS_SHEAR) && age >= PICKED_AGE && age < MAX_AGE) {
            if (level instanceof ServerLevel serverLevel) {
                snip(serverLevel, pos, state, player);
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // Bone meal grows a bush that isn't ripe yet; on a ripe one the click picks it instead, like a sweet berry bush.
        if (age < MAX_AGE && stack.is(Items.BONE_MEAL)) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!isRipe(state)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            pick(serverLevel, pos, state, player, stack -> popResource(level, pos, stack));
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * Picks a ripe bush: two or three Mulberry Leaves, a Mulberry or two, and now and then Silkworm Eggs go to
     * {@code dropSink}, and the bush goes back to {@link #PICKED_AGE} to grow more. Returns false, changing nothing, if it
     * isn't a ripe bush.
     */
    public static boolean pick(ServerLevel level, BlockPos pos, BlockState state, @Nullable Player player, Consumer<ItemStack> dropSink) {
        if (!isRipe(state)) {
            return false;
        }
        RandomSource random = level.getRandom();
        dropSink.accept(new ItemStack(Sericulture.MULBERRY_LEAVES.get(), 2 + random.nextInt(2)));
        dropSink.accept(new ItemStack(Sericulture.mulberries(), 1 + random.nextInt(2)));
        if (random.nextDouble() < Config.SILKWORM_EGG_CHANCE.get()) {
            dropSink.accept(new ItemStack(Sericulture.SILKWORM_EGGS.get()));
        }
        level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.8F + random.nextFloat() * 0.4F);
        BlockState picked = state.setValue(AGE, PICKED_AGE);
        level.setBlock(pos, picked, Block.UPDATE_CLIENTS);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, picked));
        if (player != null) {
            player.awardStat(Stats.BLOCK_MINED.get(state.getBlock()));
        }
        return true;
    }

    /** Snips a cutting off a grown bush, which is cut back to a young one. */
    public static void snip(ServerLevel level, BlockPos pos, BlockState state, @Nullable Player player) {
        popResource(level, pos, new ItemStack(Sericulture.MULBERRY_CUTTING.get()));
        level.playSound(null, pos, SoundEvents.GROWING_PLANT_CROP, SoundSource.BLOCKS, 1.0F, 1.0F);
        BlockState snipped = state.setValue(AGE, SNIPPED_AGE);
        level.setBlock(pos, snipped, Block.UPDATE_CLIENTS);
        level.gameEvent(GameEvent.SHEAR, pos, GameEvent.Context.of(player, snipped));
    }

    /** A ripe bush that's broken drops some of what was on it too, as well as its cutting (from the loot table). */
    @Override
    protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropExperience) {
        super.spawnAfterBreak(state, level, pos, tool, dropExperience);
        if (isRipe(state)) {
            popResource(level, pos, new ItemStack(Sericulture.MULBERRY_LEAVES.get(), 1 + level.getRandom().nextInt(2)));
            popResource(level, pos, new ItemStack(Sericulture.mulberries()));
        }
    }
}
