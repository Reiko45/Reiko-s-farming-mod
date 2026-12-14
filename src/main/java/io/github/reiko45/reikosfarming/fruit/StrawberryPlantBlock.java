package io.github.reiko45.reikosfarming.fruit;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.quality.CropQualityModifier;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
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
 * A Strawberry Plant: a low perennial that's picked again and again, and spreads by runners.
 *
 * <ul>
 *   <li>Plant a Strawberry Runner on farmland (or grass or dirt, a Hydroponic Tray or a Cold Frame). It grows in four
 *       stages: a young runner, leaves, white flowers, then ripe red berries. Bees, water and fertilizer help, as for any
 *       crop.</li>
 *   <li>It's greenhouse fruit: indoors (under Greenhouse Glass, a roof or a shut Cold Frame) it grows all year at its full
 *       pace; out in the open it grows at half the pace, and not at all where it's cold enough to snow (see
 *       {@link GreenhouseFruits}).</li>
 *   <li>Right-click a ripe plant to pick two or three strawberries; it goes back to its leaves to flower again. Sickles, the
 *       Auto-Harvester, the Farm Golem and the tractor's harvester pick it too.</li>
 *   <li>A grown plant now and then sends a runner into empty farmland right beside it ({@code strawberryRunnerChance}),
 *       where a new plant takes root. Shears snip a runner off a flowering plant, to plant elsewhere.</li>
 * </ul>
 *
 * <p>It gives HarvestCraft 2's strawberries when HarvestCraft 2 Crops is installed.
 */
public class StrawberryPlantBlock extends BushBlock implements BonemealableBlock {
    public static final MapCodec<StrawberryPlantBlock> CODEC = simpleCodec(StrawberryPlantBlock::new);
    public static final int MAX_AGE = 3;
    /** Leaves, the stage a plant goes back to once it's picked or a runner is snipped off it. */
    public static final int LEAFY_AGE = 1;
    /** In flower: bees pollinate it here, and shears can snip a runner off it. */
    public static final int FLOWERING_AGE = 2;
    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
    /** Light the plant needs to grow, like crops. */
    public static final int MIN_LIGHT = 9;
    private static final VoxelShape YOUNG_SHAPE = box(4, 0, 4, 12, 5, 12);
    private static final VoxelShape GROWN_SHAPE = box(1, 0, 1, 15, 8, 15);

    public StrawberryPlantBlock(Properties properties) {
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

    /** Whether {@code state} is a Strawberry Plant with ripe berries. */
    public static boolean isRipe(BlockState state) {
        return state.getBlock() instanceof StrawberryPlantBlock && state.getValue(AGE) >= MAX_AGE;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(GreenhouseFruits.STRAWBERRY_RUNNER.get());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AGE) == 0 ? YOUNG_SHAPE : GROWN_SHAPE;
    }

    // --- Growing and spreading

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true; // a ripe plant still sends out runners
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int age = state.getValue(AGE);
        if (age < MAX_AGE && level.getRawBrightness(pos, 0) >= MIN_LIGHT
                && CommonHooks.canCropGrow(level, pos, state, random.nextDouble() < Config.STRAWBERRY_GROWTH_CHANCE.get())) {
            BlockState grown = state.setValue(AGE, age + 1);
            level.setBlock(pos, grown, Block.UPDATE_CLIENTS);
            CommonHooks.fireCropGrowPost(level, pos, state);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(grown));
        }
        if (age >= LEAFY_AGE && random.nextDouble() < Config.STRAWBERRY_RUNNER_CHANCE.get()) {
            sendRunner(level, pos, random);
        }
    }

    /**
     * Sends a runner from the plant at {@code pos} into one of the four spots beside it, picked at random: it takes root if
     * the spot is empty over farmland (or a Hydroponic Tray or Cold Frame), not grass or dirt, so a bed fills up without the
     * plants creeping across a lawn. Returns where it rooted, or null.
     */
    @Nullable
    public static BlockPos sendRunner(ServerLevel level, BlockPos pos, RandomSource random) {
        Direction direction = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        BlockPos spot = pos.relative(direction);
        BlockState young = GreenhouseFruits.STRAWBERRY_PLANT.get().defaultBlockState();
        if (!level.getBlockState(spot).isAir() || level.getBlockState(spot.below()).is(BlockTags.DIRT) || !young.canSurvive(level, spot)) {
            return null;
        }
        level.setBlock(spot, young, Block.UPDATE_ALL);
        level.gameEvent(GameEvent.BLOCK_PLACE, spot, GameEvent.Context.of(young));
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, spot.getX() + 0.5, spot.getY() + 0.3, spot.getZ() + 0.5, 3, 0.2, 0.1, 0.2, 0.0);
        return spot;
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
        if (stack.is(Tags.Items.TOOLS_SHEAR) && state.getValue(AGE) == FLOWERING_AGE) {
            if (level instanceof ServerLevel serverLevel) {
                snip(serverLevel, pos, state, player);
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // Bone meal grows a plant that isn't ripe yet; on a ripe one the click picks it instead, like a sweet berry bush.
        if (!isRipe(state) && stack.is(Items.BONE_MEAL)) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        return isRipe(state) || stack.isEmpty() ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel serverLevel) {
            if (isRipe(state)) {
                pick(serverLevel, pos, state, player, stack -> popResource(level, pos, stack));
            } else {
                player.displayClientMessage(GreenhouseFruits.status(serverLevel, pos, state.getValue(AGE) + 1, MAX_AGE + 1,
                        level.getRawBrightness(pos, 0) >= MIN_LIGHT), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * Picks a ripe plant: two or three strawberries go to {@code dropSink} (with the fertilizer in the soil under it used up a
     * harvest, and quality rolled), and the plant goes back to its leaves. Returns false, changing nothing, if it isn't ripe.
     */
    public static boolean pick(ServerLevel level, BlockPos pos, BlockState state, @Nullable Player player, Consumer<ItemStack> dropSink) {
        if (!isRipe(state)) {
            return false;
        }
        ObjectArrayList<ItemStack> berries = new ObjectArrayList<>();
        berries.add(new ItemStack(GreenhouseFruits.strawberries(), 2 + level.getRandom().nextInt(2)));
        CropQualityModifier.improveHarvest(berries, level, pos.below(), state, level.getRandom()).forEach(dropSink);
        level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F,
                0.9F + level.getRandom().nextFloat() * 0.3F);
        BlockState picked = state.setValue(AGE, LEAFY_AGE);
        level.setBlock(pos, picked, Block.UPDATE_CLIENTS);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, picked));
        if (player != null) {
            player.awardStat(Stats.BLOCK_MINED.get(state.getBlock()));
        }
        return true;
    }

    /** Snips a runner off a flowering plant, which goes back to its leaves. */
    public static void snip(ServerLevel level, BlockPos pos, BlockState state, @Nullable Player player) {
        popResource(level, pos, new ItemStack(GreenhouseFruits.STRAWBERRY_RUNNER.get()));
        level.playSound(null, pos, SoundEvents.GROWING_PLANT_CROP, SoundSource.BLOCKS, 1.0F, 1.0F);
        BlockState snipped = state.setValue(AGE, LEAFY_AGE);
        level.setBlock(pos, snipped, Block.UPDATE_CLIENTS);
        level.gameEvent(GameEvent.SHEAR, pos, GameEvent.Context.of(player, snipped));
    }

    /** A ripe plant that's broken drops a strawberry or two as well as its runner (from the loot table). */
    @Override
    protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropExperience) {
        super.spawnAfterBreak(state, level, pos, tool, dropExperience);
        if (isRipe(state)) {
            popResource(level, pos, new ItemStack(GreenhouseFruits.strawberries(), 1 + level.getRandom().nextInt(2)));
        }
    }
}
