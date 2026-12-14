package io.github.reiko45.reikosfarming.fruit;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.quality.CropQualityModifier;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * A Citrus Pot: a big terracotta pot for a little lemon, lime, orange, grapefruit or olive tree, the size of a bush, that stands
 * anywhere and fruits again and again. No orchard needed.
 *
 * <ul>
 *   <li>Plant it with a citrus seedling, or with a fruit of the tree you want (its pips take). The tree grows in five
 *       stages: seedling, young tree, grown, in blossom, in fruit. It needs good light, and water and bees help.</li>
 *   <li>It's greenhouse fruit: indoors (under Greenhouse Glass or a roof) it grows all year at its full pace; out in the open
 *       at half the pace, and not at all where it's cold enough to snow (see {@link GreenhouseFruits}).</li>
 *   <li>Right-click a tree in fruit to pick two to four; it rests, grown, then blossoms again. The sickle, the
 *       Auto-Harvester and the Farm Golem pick it too.</li>
 *   <li>A tree in blossom feeds bees, and a hive near enough of them makes Citrus Blossom Honey.</li>
 *   <li>Breaking the pot gives back the pot and the tree's seedling.</li>
 *   <li>A Banana Sucker pots up in an empty one too: it becomes a {@link BananaPlantBlock}.</li>
 * </ul>
 *
 * <p>It gives HarvestCraft 2 Trees' fruit when that's installed (see {@link CitrusKind#produce()}).
 */
public class CitrusPotBlock extends Block implements BonemealableBlock {
    public static final MapCodec<CitrusPotBlock> CODEC = simpleCodec(CitrusPotBlock::new);
    public static final EnumProperty<CitrusKind> TREE = EnumProperty.create("tree", CitrusKind.class);
    public static final int MAX_AGE = 4;
    public static final IntegerProperty AGE = BlockStateProperties.AGE_4;
    /** Grown, the stage a tree rests at after it's picked. */
    public static final int GROWN_AGE = 2;
    /** In blossom: bees feed on it, and it gives honey its flavour. */
    public static final int BLOSSOM_AGE = 3;
    /** Light a tree needs to grow. */
    public static final int MIN_LIGHT = 9;

    private static final VoxelShape POT = box(3, 0, 3, 13, 8, 13);
    private static final VoxelShape YOUNG = Shapes.or(POT, box(5, 8, 5, 11, 14, 11));
    private static final VoxelShape GROWN = Shapes.or(POT, box(2, 9, 2, 14, 16, 14));

    public CitrusPotBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(TREE, CitrusKind.NONE).setValue(AGE, 0));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TREE, AGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (state.getValue(TREE) == CitrusKind.NONE || state.getValue(AGE) == 0) {
            return POT;
        }
        return state.getValue(AGE) == 1 ? YOUNG : GROWN;
    }

    /** Whether {@code state} is a Citrus Pot with a tree in fruit, ready to pick. */
    public static boolean isRipe(BlockState state) {
        return state.getBlock() instanceof CitrusPotBlock && state.getValue(TREE) != CitrusKind.NONE && state.getValue(AGE) >= MAX_AGE;
    }

    /** Whether {@code state} is a Citrus Pot with a tree in blossom (or fruit, with blossom still on it), which bees feed on. */
    public static boolean isInBlossom(BlockState state) {
        return state.getBlock() instanceof CitrusPotBlock && state.getValue(TREE) != CitrusKind.NONE && state.getValue(AGE) >= BLOSSOM_AGE;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(GreenhouseFruits.CITRUS_POT_ITEM.get());
    }

    // --- Growing

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(TREE) != CitrusKind.NONE && state.getValue(AGE) < MAX_AGE;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int age = state.getValue(AGE);
        if (state.getValue(TREE) != CitrusKind.NONE && age < MAX_AGE && level.getRawBrightness(pos, 0) >= MIN_LIGHT
                && CommonHooks.canCropGrow(level, pos, state, random.nextDouble() < Config.CITRUS_GROWTH_CHANCE.get())) {
            BlockState grown = state.setValue(AGE, age + 1);
            level.setBlock(pos, grown, Block.UPDATE_CLIENTS);
            CommonHooks.fireCropGrowPost(level, pos, state);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(grown));
        }
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return state.getValue(TREE) != CitrusKind.NONE && state.getValue(AGE) < MAX_AGE;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(AGE, Math.min(MAX_AGE, state.getValue(AGE) + 1)), Block.UPDATE_CLIENTS);
    }

    // --- Planting and picking

    /** The tree {@code stack} plants in an empty pot: a citrus seedling, or a citrus fruit (its pips). NONE if neither. */
    public static CitrusKind planting(ItemStack stack) {
        CitrusKind seedling = CitrusKind.ofSeedling(stack.getItem());
        if (seedling != null) {
            return seedling;
        }
        for (CitrusKind kind : CitrusKind.TREES) {
            if (stack.is(kind.fruitTag()) || stack.is(kind.ownFruit())) {
                return kind;
            }
        }
        return CitrusKind.NONE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(TREE) == CitrusKind.NONE) {
            if (stack.is(GreenhouseFruits.BANANA_SUCKER.get())) {
                // A banana sucker pots up too, and the pot becomes a Potted Banana Plant.
                return BananaPlantBlock.potUp(stack, level, pos, player);
            }
            CitrusKind kind = planting(stack);
            if (kind == CitrusKind.NONE) {
                return stack.isEmpty() ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                        : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
            }
            if (!level.isClientSide()) {
                BlockState planted = state.setValue(TREE, kind).setValue(AGE, 0);
                level.setBlock(pos, planted, Block.UPDATE_ALL);
                level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, planted));
                level.playSound(null, pos, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0F, 1.0F);
                stack.consume(1, player);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // A tree in fruit is picked with anything in hand. Otherwise the item does what it does: bone meal grows the tree.
        return isRipe(state) || stack.isEmpty() ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel serverLevel) {
            if (isRipe(state)) {
                pick(serverLevel, pos, state, player, stack -> popResource(level, pos, stack));
            } else if (state.getValue(TREE) == CitrusKind.NONE) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.citrus_pot.empty"), true);
            } else {
                player.displayClientMessage(GreenhouseFruits.status(serverLevel, pos, state.getValue(AGE) + 1, MAX_AGE + 1,
                        level.getRawBrightness(pos, 0) >= MIN_LIGHT), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * Picks a tree in fruit: two to four fruit go to {@code dropSink}, with quality rolled, and the tree rests, grown. Returns
     * false, changing nothing, if it isn't in fruit.
     */
    public static boolean pick(ServerLevel level, BlockPos pos, BlockState state, @Nullable Player player, Consumer<ItemStack> dropSink) {
        if (!isRipe(state)) {
            return false;
        }
        ObjectArrayList<ItemStack> fruit = new ObjectArrayList<>();
        fruit.add(new ItemStack(state.getValue(TREE).produce(), 2 + level.getRandom().nextInt(3)));
        CropQualityModifier.improveHarvest(fruit, level, null, state, level.getRandom()).forEach(dropSink);
        level.playSound(null, pos, SoundEvents.CAVE_VINES_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.8F + level.getRandom().nextFloat() * 0.4F);
        BlockState picked = state.setValue(AGE, GROWN_AGE);
        level.setBlock(pos, picked, Block.UPDATE_CLIENTS);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, picked));
        if (player != null) {
            player.awardStat(Stats.BLOCK_MINED.get(state.getBlock()));
        }
        return true;
    }

    /** A pot broken with a tree in fruit drops some of the fruit too, as well as the pot and the seedling (from the loot table). */
    @Override
    protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropExperience) {
        super.spawnAfterBreak(state, level, pos, tool, dropExperience);
        if (isRipe(state)) {
            popResource(level, pos, new ItemStack(state.getValue(TREE).produce(), 1 + level.getRandom().nextInt(2)));
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.citrus_pot.hint").withStyle(ChatFormatting.GRAY));
    }
}
