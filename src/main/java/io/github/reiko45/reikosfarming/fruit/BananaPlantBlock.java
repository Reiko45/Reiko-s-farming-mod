package io.github.reiko45.reikosfarming.fruit;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.quality.CropQualityModifier;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * A Potted Banana Plant: a dwarf banana in a Citrus Pot, so bananas grow in any game, without HarvestCraft Trees.
 *
 * <ul>
 *   <li>Right-click an empty Citrus Pot with a Banana Sucker to pot it up. Suckers turn up now and then in jungle grass, and
 *       wandering traders sell them. Bananas have no seeds: only a sucker plants one.</li>
 *   <li>It grows in five stages: a sucker, a young plant, grown, in flower (a purple banana heart hangs under the leaves) and in
 *       fruit. It needs good light, and water and bees help. It's greenhouse fruit, like citrus: full pace indoors, half pace in
 *       the open, and not at all where it snows (see {@link GreenhouseFruits}).</li>
 *   <li>Right-click a plant in fruit to cut the bunch: three to five bananas, with quality rolled, and now and then
 *       ({@code bananaSuckerChance}) a new sucker from its root. The plant rests, grown, then flowers again. The sickle, the
 *       Auto-Harvester and the Farm Golem pick it too.</li>
 *   <li>Breaking it gives back the pot and a sucker.</li>
 * </ul>
 *
 * <p>It gives HarvestCraft 2 Trees' banana when that's installed, so there's only one banana in the game.
 */
public class BananaPlantBlock extends Block implements BonemealableBlock {
    public static final MapCodec<BananaPlantBlock> CODEC = simpleCodec(BananaPlantBlock::new);
    public static final int MAX_AGE = 4;
    public static final IntegerProperty AGE = BlockStateProperties.AGE_4;
    /** Grown, the stage a plant rests at after its bunch is cut. */
    public static final int GROWN_AGE = 2;
    /** In flower: the banana heart hangs under the leaves. */
    public static final int FLOWER_AGE = 3;
    /** Light a plant needs to grow. */
    public static final int MIN_LIGHT = CitrusPotBlock.MIN_LIGHT;

    private static final VoxelShape POT = box(3, 0, 3, 13, 8, 13);
    private static final VoxelShape YOUNG = Shapes.or(POT, box(5, 8, 5, 11, 15, 11));
    private static final VoxelShape GROWN = Shapes.or(POT, box(1, 8, 1, 15, 16, 15));

    public BananaPlantBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AGE, 0));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(AGE)) {
            case 0 -> POT;
            case 1 -> YOUNG;
            default -> GROWN;
        };
    }

    /** Whether {@code state} is a Potted Banana Plant in fruit, ready to cut. */
    public static boolean isRipe(BlockState state) {
        return state.getBlock() instanceof BananaPlantBlock && state.getValue(AGE) >= MAX_AGE;
    }

    /** Whether HarvestCraft 2 Trees' banana takes the place of this mod's. */
    public static boolean harvestCraftReplaces() {
        return CitrusKind.harvestCraftReplaces();
    }

    /** What a plant in fruit gives: HarvestCraft's banana when it's installed, otherwise this mod's. */
    public static Item produce() {
        if (harvestCraftReplaces()) {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.TREES, "bananaitem"));
            if (item != Items.AIR) {
                return item;
            }
        }
        return GreenhouseFruits.BANANA.get();
    }

    /**
     * Pots up the Banana Sucker in {@code stack} in the empty Citrus Pot at {@code pos}, which becomes a Potted Banana Plant. The
     * Citrus Pot calls this when it's right-clicked with a sucker.
     */
    public static ItemInteractionResult potUp(ItemStack stack, Level level, BlockPos pos, Player player) {
        if (!level.isClientSide()) {
            BlockState planted = GreenhouseFruits.POTTED_BANANA_PLANT.get().defaultBlockState();
            level.setBlock(pos, planted, Block.UPDATE_ALL);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, planted));
            level.playSound(null, pos, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0F, 1.0F);
            stack.consume(1, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(GreenhouseFruits.BANANA_SUCKER.get());
    }

    // --- Growing

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(AGE) < MAX_AGE;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int age = state.getValue(AGE);
        if (age < MAX_AGE && level.getRawBrightness(pos, 0) >= MIN_LIGHT
                && CommonHooks.canCropGrow(level, pos, state, random.nextDouble() < Config.BANANA_GROWTH_CHANCE.get())) {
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

    // --- Picking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        // A plant in fruit is cut with anything in hand. Otherwise the item does what it does: bone meal grows the plant.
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
     * Cuts the bunch off a plant in fruit: three to five bananas go to {@code dropSink}, with quality rolled, and now and then a
     * Banana Sucker. The plant rests, grown. Returns false, changing nothing, if it isn't in fruit.
     */
    public static boolean pick(ServerLevel level, BlockPos pos, BlockState state, @Nullable Player player, Consumer<ItemStack> dropSink) {
        if (!isRipe(state)) {
            return false;
        }
        RandomSource random = level.getRandom();
        ObjectArrayList<ItemStack> bunch = new ObjectArrayList<>();
        bunch.add(new ItemStack(produce(), 3 + random.nextInt(3)));
        CropQualityModifier.improveHarvest(bunch, level, null, state, random).forEach(dropSink);
        if (random.nextDouble() < Config.BANANA_SUCKER_CHANCE.get()) {
            dropSink.accept(new ItemStack(GreenhouseFruits.BANANA_SUCKER.get()));
        }
        level.playSound(null, pos, SoundEvents.CAVE_VINES_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.7F + random.nextFloat() * 0.3F);
        BlockState picked = state.setValue(AGE, GROWN_AGE);
        level.setBlock(pos, picked, Block.UPDATE_CLIENTS);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, picked));
        if (player != null) {
            player.awardStat(Stats.BLOCK_MINED.get(state.getBlock()));
        }
        return true;
    }

    /** A plant broken in fruit drops a couple of its bananas too, as well as the pot and a sucker (from the loot table). */
    @Override
    protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropExperience) {
        super.spawnAfterBreak(state, level, pos, tool, dropExperience);
        if (isRipe(state)) {
            popResource(level, pos, new ItemStack(produce(), 1 + level.getRandom().nextInt(2)));
        }
    }
}
