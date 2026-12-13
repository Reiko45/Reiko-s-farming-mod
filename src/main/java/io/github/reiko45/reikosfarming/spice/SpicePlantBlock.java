package io.github.reiko45.reikosfarming.spice;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.feature.Greenhouse;
import java.util.function.Consumer;
import javax.annotation.Nullable;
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
 * A spice plant in the spice garden: a Pepper Vine, a Cinnamon Shrub or a Vanilla Orchid. Like a tea bush, it stays put and is
 * picked again and again.
 *
 * <ul>
 *   <li>Plant a cutting on grass, dirt or farmland. It grows in four stages (cutting, young plant, grown, ripe), in daylight or
 *       under a light, a little faster when watered, near bees or under greenhouse glass.</li>
 *   <li>Spices come from the tropics: where it's cold enough to snow they only grow under Greenhouse Glass
 *       ({@code spiceNeedsWarmth}).</li>
 *   <li>Right-click a ripe plant (strings of peppercorns, peeling red bark, long green pods) to pick two or three; it grows
 *       more. The sickle, the Auto-Harvester, the Farm Golem and the tractor's harvester pick it too.</li>
 *   <li>Shears snip a cutting off a grown plant, to plant another. Breaking a plant gives its cutting back.</li>
 * </ul>
 *
 * <p>A Vanilla Orchid flowers before it sets pods, and the flowers have to be pollinated (see {@link VanillaOrchidBlock}).
 * What a plant gives is {@link SpiceKind#produce()}: HarvestCraft 2 Trees' items when that's installed.
 */
public class SpicePlantBlock extends BushBlock implements BonemealableBlock {
    public static final MapCodec<SpicePlantBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            SpiceKind.CODEC.fieldOf("kind").forGetter(SpicePlantBlock::kind),
            propertiesCodec()
    ).apply(instance, SpicePlantBlock::new));
    public static final int MAX_AGE = 3;
    /** Where a plant goes back to once it's picked: grown, but not ripe. A Vanilla Orchid flowers again here. */
    public static final int PICKED_AGE = 2;
    /** Where a plant goes back to once shears snip a cutting off it. */
    public static final int SNIPPED_AGE = 1;
    /** Light a plant needs on its leaves to grow, like a crop. */
    public static final int MIN_LIGHT = 9;
    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
    private static final VoxelShape CUTTING_SHAPE = box(4, 0, 4, 12, 8, 12);
    private static final VoxelShape YOUNG_SHAPE = box(2, 0, 2, 14, 12, 14);
    private static final VoxelShape GROWN_SHAPE = box(1, 0, 1, 15, 15, 15);

    private final SpiceKind kind;

    public SpicePlantBlock(SpiceKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(AGE, 0));
    }

    public SpiceKind kind() {
        return kind;
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    /** Whether {@code state} is a ripe spice plant, ready to pick. */
    public static boolean isRipe(BlockState state) {
        return state.getBlock() instanceof SpicePlantBlock && state.getValue(AGE) >= MAX_AGE;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(kind.cutting());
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

    /**
     * Whether it's warm enough at {@code pos} for a spice plant to grow: anywhere it doesn't snow, or under Greenhouse Glass, or
     * anywhere at all with {@code spiceNeedsWarmth} off.
     */
    public static boolean isWarmEnough(Level level, BlockPos pos) {
        return !Config.SPICE_NEEDS_WARMTH.get() || !level.getBiome(pos).value().coldEnoughToSnow(pos) || Greenhouse.isUnderGlass(level, pos);
    }

    /**
     * Whether the plant can take its next step at all, before the growth roll: true here; a Vanilla Orchid's flowers need
     * pollinating first.
     */
    protected boolean readyToGrow(ServerLevel level, BlockPos pos, BlockState state) {
        return true;
    }

    /** The plant one stage on. */
    protected BlockState grown(BlockState state) {
        return state.setValue(AGE, Math.min(MAX_AGE, state.getValue(AGE) + 1));
    }

    /** The plant once it's picked or snipped back to {@code age}. */
    protected BlockState cutBack(BlockState state, int age) {
        return state.setValue(AGE, age);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(AGE) < MAX_AGE;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(AGE) >= MAX_AGE || level.getRawBrightness(pos.above(), 0) < MIN_LIGHT || !isWarmEnough(level, pos)
                || !readyToGrow(level, pos, state)) {
            return;
        }
        if (CommonHooks.canCropGrow(level, pos, state, random.nextDouble() < Config.SPICE_PLANT_GROWTH_CHANCE.get())) {
            BlockState grown = grown(state);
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
        level.setBlock(pos, grown(state), Block.UPDATE_CLIENTS);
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
        // Bone meal grows a plant that isn't ripe yet; on a ripe one the click picks it instead, like a sweet berry bush.
        if (age < MAX_AGE && stack.is(Items.BONE_MEAL)) {
            if (!isValidBonemealTarget(level, pos, state)) {
                if (!level.isClientSide()) {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.vanilla_orchid.needs_pollinating"), true);
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide());
            }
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
     * Picks a ripe plant: two or three of its produce go to {@code dropSink}, and the plant goes back to {@link #PICKED_AGE} to
     * grow more. Returns false, changing nothing, if it isn't a ripe spice plant.
     */
    public static boolean pick(ServerLevel level, BlockPos pos, BlockState state, @Nullable Player player, Consumer<ItemStack> dropSink) {
        if (!isRipe(state)) {
            return false;
        }
        SpicePlantBlock plant = (SpicePlantBlock) state.getBlock();
        dropSink.accept(new ItemStack(plant.kind().produce(), 2 + level.getRandom().nextInt(2)));
        level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F,
                0.8F + level.getRandom().nextFloat() * 0.4F);
        BlockState picked = plant.cutBack(state, PICKED_AGE);
        level.setBlock(pos, picked, Block.UPDATE_CLIENTS);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, picked));
        if (player != null) {
            player.awardStat(Stats.BLOCK_MINED.get(state.getBlock()));
        }
        return true;
    }

    /** Snips a cutting off a grown plant, which is cut back to a young one. */
    public static void snip(ServerLevel level, BlockPos pos, BlockState state, @Nullable Player player) {
        SpicePlantBlock plant = (SpicePlantBlock) state.getBlock();
        popResource(level, pos, new ItemStack(plant.kind().cutting()));
        level.playSound(null, pos, SoundEvents.GROWING_PLANT_CROP, SoundSource.BLOCKS, 1.0F, 1.0F);
        BlockState snipped = plant.cutBack(state, SNIPPED_AGE);
        level.setBlock(pos, snipped, Block.UPDATE_CLIENTS);
        level.gameEvent(GameEvent.SHEAR, pos, GameEvent.Context.of(player, snipped));
    }

    /** A ripe plant that's broken drops what was on it too, as well as its cutting (from the loot table). */
    @Override
    protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropExperience) {
        super.spawnAfterBreak(state, level, pos, tool, dropExperience);
        if (isRipe(state)) {
            popResource(level, pos, new ItemStack(kind.produce(), 1 + level.getRandom().nextInt(2)));
        }
    }
}
