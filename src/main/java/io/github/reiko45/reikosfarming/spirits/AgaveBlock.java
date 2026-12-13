package io.github.reiko45.reikosfarming.spirits;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * An Agave: a desert rosette of thick, spiky leaves that grows slowly round a heart, which is cut out for tequila.
 *
 * <ul>
 *   <li>Plant an Agave Pup on sand, red sand, terracotta, dirt or farmland. It grows in four stages (pup, young, grown, ripe),
 *       slowly ({@code agaveGrowthChance}), in daylight or under a light. It needs no watering.</li>
 *   <li>Right-click a ripe agave (a tall flower stalk rising from it) to cut out its Agave Heart. A pup takes its place and
 *       grows again, and now and then there's a second pup to plant. The sickle, the Auto-Harvester, the Farm Golem and the
 *       tractor's harvester cut it too.</li>
 *   <li>Breaking an agave gives its pup back, and its heart too if it was ripe.</li>
 * </ul>
 */
public class AgaveBlock extends BushBlock implements BonemealableBlock {
    public static final MapCodec<AgaveBlock> CODEC = simpleCodec(AgaveBlock::new);
    public static final int MAX_AGE = 3;
    /** Chance that cutting out a heart finds a second pup to plant, besides the one left growing. */
    public static final double EXTRA_PUP_CHANCE = 0.5;
    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
    private static final VoxelShape PUP_SHAPE = box(4, 0, 4, 12, 6, 12);
    private static final VoxelShape YOUNG_SHAPE = box(3, 0, 3, 13, 10, 13);
    private static final VoxelShape GROWN_SHAPE = box(1, 0, 1, 15, 14, 15);

    public AgaveBlock(Properties properties) {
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

    /** Whether {@code state} is a ripe agave, its heart ready to cut out. */
    public static boolean isRipe(BlockState state) {
        return state.getBlock() instanceof AgaveBlock && state.getValue(AGE) >= MAX_AGE;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(Spirits.AGAVE_PUP.get());
    }

    /** Sand, red sand and terracotta as well as dirt and farmland. */
    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(BlockTags.SAND) || state.is(BlockTags.TERRACOTTA) || super.mayPlaceOn(state, level, pos);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(AGE)) {
            case 0 -> PUP_SHAPE;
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
                && CommonHooks.canCropGrow(level, pos, state, random.nextDouble() < Config.AGAVE_GROWTH_CHANCE.get())) {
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

    // --- Cutting out the heart

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        // Bone meal grows an agave that isn't ripe yet; on a ripe one the click cuts out its heart instead.
        if (state.getValue(AGE) < MAX_AGE && stack.is(Items.BONE_MEAL)) {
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
     * Cuts the heart out of a ripe agave: an Agave Heart, and now and then a second Agave Pup, go to {@code dropSink}, and a
     * pup takes the agave's place to grow again. Returns false, changing nothing, if it isn't a ripe agave.
     */
    public static boolean pick(ServerLevel level, BlockPos pos, BlockState state, @Nullable Player player, Consumer<ItemStack> dropSink) {
        if (!isRipe(state)) {
            return false;
        }
        RandomSource random = level.getRandom();
        dropSink.accept(new ItemStack(Spirits.AGAVE_HEART.get()));
        if (random.nextDouble() < EXTRA_PUP_CHANCE) {
            dropSink.accept(new ItemStack(Spirits.AGAVE_PUP.get()));
        }
        level.playSound(null, pos, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 1.0F, 0.7F + random.nextFloat() * 0.2F);
        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state)); // the leaves breaking
        BlockState pup = state.setValue(AGE, 0);
        level.setBlock(pos, pup, Block.UPDATE_CLIENTS);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, pup));
        if (player != null) {
            player.awardStat(Stats.BLOCK_MINED.get(state.getBlock()));
        }
        return true;
    }

    /** A ripe agave that's broken drops its heart as well as its pup (from the loot table). */
    @Override
    protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean dropExperience) {
        super.spawnAfterBreak(state, level, pos, tool, dropExperience);
        if (isRipe(state)) {
            popResource(level, pos, new ItemStack(Spirits.AGAVE_HEART.get()));
        }
    }
}
