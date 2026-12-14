package io.github.reiko45.reikosfarming.cake;

import com.mojang.serialization.MapCodec;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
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
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A layer cake, set down: eaten a slice at a time like vanilla's cake, seven slices, each filling {@value #NUTRITION}. Its sponges and
 * frosting (kept by a {@link LayerCakeBlockEntity}) colour it. While it's whole it can be decorated where it stands: a Frosting pipes
 * a border round its edges in its colour, Sprinkles go over the top, and a candle makes it a {@link BirthdayCakeBlock}.
 */
public class LayerCakeBlock extends BaseEntityBlock implements SlicedCake {
    public static final MapCodec<LayerCakeBlock> CODEC = simpleCodec(LayerCakeBlock::new);
    /** How many slices are gone, as on vanilla's cake. */
    public static final IntegerProperty BITES = CakeBlock.BITES;
    public static final int SLICES = CakeBlock.MAX_BITES + 1;
    /** Whether there are sprinkles over the top. */
    public static final BooleanProperty SPRINKLES = BooleanProperty.create("sprinkles");
    /** Whether a border is piped round the edges, in the colour its block entity keeps. */
    public static final BooleanProperty TRIM = BooleanProperty.create("trim");
    /** Hunger a slice fills. */
    public static final int NUTRITION = 3;
    /** How much a slice satisfies, as a saturation modifier. */
    public static final float SATURATION = 0.3F;
    private static final VoxelShape[] SHAPES = new VoxelShape[SLICES];

    static {
        for (int bites = 0; bites < SLICES; bites++) {
            SHAPES[bites] = Block.box(1 + bites * 2, 0, 1, 15, 8, 15);
        }
    }

    public LayerCakeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BITES, 0).setValue(SPRINKLES, false).setValue(TRIM, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BITES, SPRINKLES, TRIM);
    }

    @Override
    public int slices() {
        return SLICES;
    }

    @Override
    public int sliceNutrition() {
        return NUTRITION;
    }

    @Override
    public float sliceSaturation() {
        return SATURATION;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(BITES)];
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LayerCakeBlockEntity(pos, state);
    }

    /** Set down with its piping and sprinkles showing, from the item's decoration. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        CakeDecor decor = CakeItem.decorOf(context.getItemInHand());
        return defaultBlockState().setValue(SPRINKLES, decor.sprinkles()).setValue(TRIM, decor.trim().isPresent());
    }

    // --- Decorating

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(BITES) != 0) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.is(Items.CANDLE)) {
            if (!level.isClientSide()) {
                CakeDecor decor = LayerCakeBlockEntity.decorAt(level, pos);
                level.setBlock(pos, Cakes.BIRTHDAY_CAKE.get().defaultBlockState()
                        .setValue(SPRINKLES, state.getValue(SPRINKLES))
                        .setValue(TRIM, state.getValue(TRIM)), Block.UPDATE_ALL);
                if (level.getBlockEntity(pos) instanceof LayerCakeBlockEntity cake) {
                    cake.setDecor(decor);
                }
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.CAKE_ADD_CANDLE, SoundSource.BLOCKS, 1.0F, 1.0F);
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
                player.awardStat(Stats.ITEM_USED.get(Items.CANDLE));
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return decorate(stack, state, level, pos, player);
    }

    /**
     * Decorates the whole cake at {@code pos} with what {@code player} holds: a Frosting pipes a border round it, if it has none,
     * and Sprinkles go over its top, if it has none. Anything else is used as it normally would be.
     */
    static ItemInteractionResult decorate(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player) {
        if (!(level.getBlockEntity(pos) instanceof LayerCakeBlockEntity cake)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.is(Cakes.FROSTING.get()) && !state.getValue(TRIM)) {
            if (!level.isClientSide()) {
                cake.setDecor(cake.decor().withTrim(FrostingItem.colorOf(stack)));
                level.setBlock(pos, state.setValue(TRIM, true), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.HONEY_BLOCK_PLACE, SoundSource.BLOCKS, 0.8F, 1.3F);
                finishDecorating(stack, level, pos, player);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (stack.is(Cakes.SPRINKLES.get()) && !state.getValue(SPRINKLES)) {
            if (!level.isClientSide()) {
                cake.setDecor(cake.decor().withSprinkles());
                level.setBlock(pos, state.setValue(SPRINKLES, true), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 0.6F, 1.6F);
                finishDecorating(stack, level, pos, player);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    private static void finishDecorating(ItemStack stack, Level level, BlockPos pos, Player player) {
        player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
        stack.consume(1, player);
        level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
    }

    // --- Eating

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            if (eatSlice(level, pos, state, player).consumesAction()) {
                return InteractionResult.SUCCESS;
            }
            if (player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty()) {
                return InteractionResult.CONSUME;
            }
        }
        return eatSlice(level, pos, state, player);
    }

    /** Eats a slice, if {@code player} is hungry: the last slice takes the cake away. */
    public static InteractionResult eatSlice(LevelAccessor level, BlockPos pos, BlockState state, Player player) {
        if (!player.canEat(false)) {
            return InteractionResult.PASS;
        }
        player.awardStat(Stats.EAT_CAKE_SLICE);
        player.getFoodData().eat(NUTRITION, SATURATION);
        int bites = state.getValue(BITES);
        level.gameEvent(player, GameEvent.EAT, pos);
        if (bites < SLICES - 1) {
            level.setBlock(pos, state.setValue(BITES, bites + 1), Block.UPDATE_ALL);
        } else {
            level.removeBlock(pos, false);
            level.gameEvent(player, GameEvent.BLOCK_DESTROY, pos);
        }
        return InteractionResult.SUCCESS;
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

    // --- Comparators read how much is left, like a cake

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return (SLICES - state.getValue(BITES)) * 2;
    }
}
