package io.github.reiko45.reikosfarming.cake;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Birthday Cake: a whole layer cake with one to three candles in it. Flint and steel or a fire charge lights them; then an empty
 * hand blows them out, and the first to do it makes a wish, a while of good luck. The first slice takes the candles off (they
 * drop) and leaves a {@link LayerCakeBlock} with a slice gone. It can still be decorated like a layer cake, and more candles added.
 */
public class BirthdayCakeBlock extends BaseEntityBlock implements SlicedCake {
    public static final MapCodec<BirthdayCakeBlock> CODEC = simpleCodec(BirthdayCakeBlock::new);
    public static final int MAX_CANDLES = 3;
    public static final IntegerProperty CANDLES = IntegerProperty.create("candles", 1, MAX_CANDLES);
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final BooleanProperty SPRINKLES = LayerCakeBlock.SPRINKLES;
    public static final BooleanProperty TRIM = LayerCakeBlock.TRIM;
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 8, 15);
    /** Where each candle stands, {x, z} in sixteenths, for one, two and three candles. */
    public static final float[][][] CANDLE_SPOTS = {
            {{8, 8}},
            {{5.5F, 8}, {10.5F, 8}},
            {{8, 5}, {5, 10.5F}, {11, 10.5F}}};
    /** How tall a candle stands over the top of the cake, in sixteenths, with its wick a sixteenth over that. */
    public static final float CANDLE_HEIGHT = 5;

    public BirthdayCakeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(CANDLES, 1).setValue(LIT, false).setValue(SPRINKLES, true).setValue(TRIM, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CANDLES, LIT, SPRINKLES, TRIM);
    }

    /** Three light for each lit candle, as candles give. */
    public static int lightLevel(BlockState state) {
        return state.getValue(LIT) ? 3 * state.getValue(CANDLES) : 0;
    }

    @Override
    public int slices() {
        return LayerCakeBlock.SLICES;
    }

    @Override
    public int sliceNutrition() {
        return LayerCakeBlock.NUTRITION;
    }

    @Override
    public float sliceSaturation() {
        return LayerCakeBlock.SATURATION;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LayerCakeBlockEntity(pos, state);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        CakeDecor decor = CakeItem.decorOf(context.getItemInHand());
        return defaultBlockState().setValue(SPRINKLES, decor.sprinkles()).setValue(TRIM, decor.trim().isPresent())
                .setValue(CANDLES, MAX_CANDLES);
    }

    // --- Candles

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.is(Items.CANDLE) && state.getValue(CANDLES) < MAX_CANDLES) {
            if (!level.isClientSide()) {
                level.setBlock(pos, state.setValue(CANDLES, state.getValue(CANDLES) + 1), Block.UPDATE_ALL);
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.CAKE_ADD_CANDLE, SoundSource.BLOCKS, 1.0F, 1.0F);
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if ((stack.is(Items.FLINT_AND_STEEL) || stack.is(Items.FIRE_CHARGE)) && !state.getValue(LIT)) {
            if (!level.isClientSide()) {
                level.setBlock(pos, state.setValue(LIT, true), Block.UPDATE_ALL);
                if (stack.is(Items.FLINT_AND_STEEL)) {
                    level.playSound(null, pos, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1.0F, level.getRandom().nextFloat() * 0.4F + 0.8F);
                    stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
                } else {
                    level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.0F, level.getRandom().nextFloat() * 0.4F + 0.8F);
                    stack.consume(1, player);
                }
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
                player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return LayerCakeBlock.decorate(stack, state, level, pos, player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(LIT)) {
            if (!level.isClientSide()) {
                blowOut(state, (ServerLevel) level, pos, player);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (!player.canEat(false)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            cut(state, level, pos, player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * {@code player} blows the candles out and, if nobody has yet, makes a wish: good luck for {@code birthdayWishTicks}.
     */
    public static void blowOut(BlockState state, ServerLevel level, BlockPos pos, Player player) {
        level.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        for (float[] spot : CANDLE_SPOTS[state.getValue(CANDLES) - 1]) {
            level.sendParticles(ParticleTypes.SMOKE, pos.getX() + spot[0] / 16.0, pos.getY() + (8 + CANDLE_HEIGHT + 1.5) / 16.0,
                    pos.getZ() + spot[1] / 16.0, 2, 0.01, 0.02, 0.01, 0.01);
        }
        int ticks = Config.BIRTHDAY_WISH_TICKS.get();
        if (ticks > 0 && level.getBlockEntity(pos) instanceof LayerCakeBlockEntity cake && !cake.wished()) {
            cake.setWished();
            player.addEffect(new MobEffectInstance(MobEffects.LUCK, ticks));
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 8, 0.3, 0.2, 0.3, 0.0);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.2F);
            player.displayClientMessage(Component.translatable("block.reikosfarming.birthday_cake.wish"), true);
        }
    }

    /**
     * {@code player} takes the first slice: the candles come out (and drop), and what's left is a layer cake, decorated as this
     * one was, with a slice gone.
     */
    public static void cut(BlockState state, Level level, BlockPos pos, Player player) {
        CakeDecor decor = LayerCakeBlockEntity.decorAt(level, pos);
        Block.popResource(level, pos.above(), new ItemStack(Items.CANDLE, state.getValue(CANDLES)));
        BlockState cake = Cakes.LAYER_CAKE.get().defaultBlockState()
                .setValue(LayerCakeBlock.SPRINKLES, state.getValue(SPRINKLES))
                .setValue(LayerCakeBlock.TRIM, state.getValue(TRIM));
        level.setBlock(pos, cake, Block.UPDATE_ALL);
        if (level.getBlockEntity(pos) instanceof LayerCakeBlockEntity entity) {
            entity.setDecor(decor);
        }
        LayerCakeBlock.eatSlice(level, pos, cake, player);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) {
            return;
        }
        for (float[] spot : CANDLE_SPOTS[state.getValue(CANDLES) - 1]) {
            double x = pos.getX() + spot[0] / 16.0;
            double y = pos.getY() + (8 + CANDLE_HEIGHT + 1.5) / 16.0;
            double z = pos.getZ() + spot[1] / 16.0;
            float roll = random.nextFloat();
            if (roll < 0.3F) {
                level.addParticle(ParticleTypes.SMOKE, x, y, z, 0.0, 0.0, 0.0);
                if (roll < 0.17F) {
                    level.playLocalSound(x, y, z, SoundEvents.CANDLE_AMBIENT, SoundSource.BLOCKS, 1.0F + random.nextFloat(),
                            random.nextFloat() * 0.7F + 0.3F, false);
                }
            }
            level.addParticle(ParticleTypes.SMALL_FLAME, x, y, z, 0.0, 0.0, 0.0);
        }
    }

    /** Picked with its decoration. */
    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        ItemStack stack = super.getCloneItemStack(level, pos, state);
        stack.set(Cakes.CAKE.get(), LayerCakeBlockEntity.decorAt(level, pos));
        return stack;
    }

    // --- It sits on something solid, like a cake

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        return direction == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isSolid();
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return LayerCakeBlock.SLICES * 2;
    }
}
