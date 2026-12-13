package io.github.reiko45.reikosfarming.spirits;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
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
 * A Juniper Bush: a low evergreen shrub that stays put and is picked again and again, like a mulberry bush, for the berries
 * that give gin its taste.
 *
 * <ul>
 *   <li>Plant a Juniper Cutting on grass, dirt or farmland. It grows in four stages (cutting, young bush, bush, ripe), in
 *       daylight or under a light, a little faster when watered, near bees or under greenhouse glass. Juniper doesn't mind
 *       the cold.</li>
 *   <li>Right-click a ripe bush (dusty blue berries among the needles) to pick two or three Juniper Berries; it grows more. The
 *       sickle, the Auto-Harvester, the Farm Golem and the tractor's harvester pick it too.</li>
 *   <li>Shears snip a cutting off a grown bush, to plant another. Breaking a bush gives its cutting back.</li>
 * </ul>
 *
 * <p>The berries are {@link Spirits#juniperBerries()}: HarvestCraft 2 Crops' Juniper Berry when that's installed.
 *
 * <p>Other shrubs picked the same way (Wormwood) extend it and say what they're planted from, what they give and how fast they
 * grow; everything that picks a ripe juniper bush picks them too.
 */
public class JuniperBushBlock extends BushBlock implements BonemealableBlock {
    public static final MapCodec<JuniperBushBlock> CODEC = simpleCodec(JuniperBushBlock::new);
    public static final int MAX_AGE = 3;
    /** Where a bush goes back to once it's picked: grown, but not ripe. */
    public static final int PICKED_AGE = 2;
    /** Where a bush goes back to once shears snip a cutting off it. */
    public static final int SNIPPED_AGE = 1;
    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
    private static final VoxelShape CUTTING_SHAPE = box(4, 0, 4, 12, 8, 12);
    private static final VoxelShape YOUNG_SHAPE = box(2, 0, 2, 14, 12, 14);
    private static final VoxelShape GROWN_SHAPE = box(1, 0, 1, 15, 15, 15);

    public JuniperBushBlock(Properties properties) {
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

    /** Whether {@code state} is a ripe juniper bush, ready to pick. */
    public static boolean isRipe(BlockState state) {
        return state.getBlock() instanceof JuniperBushBlock && state.getValue(AGE) >= MAX_AGE;
    }

    // --- What it is: overridden by shrubs picked the same way

    /** What the bush is planted from, and what shears snip off it. */
    public Item cutting() {
        return Spirits.JUNIPER_CUTTING.get();
    }

    /** What picking a ripe bush gives: two or three Juniper Berries. */
    protected ItemStack picked(RandomSource random) {
        return new ItemStack(Spirits.juniperBerries(), 2 + random.nextInt(2));
    }

    /** What a ripe bush gives as well as its cutting when it's broken: a berry or two. */
    protected ItemStack brokenWhenRipe(RandomSource random) {
        return new ItemStack(Spirits.juniperBerries(), 1 + random.nextInt(2));
    }

    /** Chance, each random tick, that it grows a stage. */
    protected double growthChance() {
        return Config.JUNIPER_BUSH_GROWTH_CHANCE.get();
    }

    protected SoundEvent pickSound() {
        return SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(cutting());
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
                && CommonHooks.canCropGrow(level, pos, state, random.nextDouble() < growthChance())) {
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
     * Picks a ripe bush: two or three Juniper Berries (or what else the shrub gives) go to {@code dropSink}, and the bush goes
     * back to {@link #PICKED_AGE} to grow more. Returns false, changing nothing, if it isn't a ripe bush.
     */
    public static boolean pick(ServerLevel level, BlockPos pos, BlockState state, @Nullable Player player, Consumer<ItemStack> dropSink) {
        if (!isRipe(state)) {
            return false;
        }
        JuniperBushBlock bush = (JuniperBushBlock) state.getBlock();
        RandomSource random = level.getRandom();
        dropSink.accept(bush.picked(random));
        level.playSound(null, pos, bush.pickSound(), SoundSource.BLOCKS, 1.0F, 0.8F + random.nextFloat() * 0.4F);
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
        popResource(level, pos, new ItemStack(((JuniperBushBlock) state.getBlock()).cutting()));
        level.playSound(null, pos, SoundEvents.GROWING_PLANT_CROP, SoundSource.BLOCKS, 1.0F, 1.0F);
        BlockState snipped = state.setValue(AGE, SNIPPED_AGE);
        level.setBlock(pos, snipped, Block.UPDATE_CLIENTS);
        level.gameEvent(GameEvent.SHEAR, pos, GameEvent.Context.of(player, snipped));
    }

    /** A ripe bush that's broken drops a berry or two as well as its cutting (from the loot table). */
    @Override
    protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropExperience) {
        super.spawnAfterBreak(state, level, pos, tool, dropExperience);
        if (isRipe(state)) {
            popResource(level, pos, brokenWhenRipe(level.getRandom()));
        }
    }
}
