package io.github.reiko45.reikosfarming.holiday;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * A King Cake: a ring of cinnamon brioche under icing and purple, green and gold sugar, set down and eaten a quarter at a time
 * from the north-west round. Baked into one of the four slices (which, nobody knows: it's picked when the cake is set down) is a
 * tiny baby. Whoever eats that slice finds it, and is king, or queen, for the day: they get a {@link PaperCrownItem Paper Crown}
 * and a spell of good luck.
 */
public class KingCakeBlock extends Block {
    public static final MapCodec<KingCakeBlock> CODEC = simpleCodec(KingCakeBlock::new);
    public static final int SLICES = 4;
    /** Hunger a slice fills. */
    public static final int NUTRITION = 4;
    /** How much a slice satisfies, as a saturation modifier. */
    public static final float SATURATION = 0.4F;
    /** How long the good luck of finding the baby lasts, in ticks: five minutes. */
    public static final int LUCK_TICKS = 6000;
    /** How many slices are gone. */
    public static final IntegerProperty BITES = IntegerProperty.create("bites", 0, SLICES - 1);
    /** Which slice the baby is in, counting as the slices are eaten. */
    public static final IntegerProperty BABY = IntegerProperty.create("baby", 0, SLICES - 1);
    private static final VoxelShape[] QUARTERS = {
            box(1, 0, 1, 8, 5, 8),
            box(8, 0, 1, 15, 5, 8),
            box(8, 0, 8, 15, 5, 15),
            box(1, 0, 8, 8, 5, 15)};
    private static final VoxelShape[] SHAPES = new VoxelShape[SLICES];

    static {
        for (int bites = 0; bites < SLICES; bites++) {
            VoxelShape shape = Shapes.empty();
            for (int quarter = bites; quarter < SLICES; quarter++) {
                shape = Shapes.or(shape, QUARTERS[quarter]);
            }
            SHAPES[bites] = shape;
        }
    }

    public KingCakeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BITES, 0).setValue(BABY, 0));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BITES, BABY);
    }

    /** The baby goes in a slice nobody can see. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BABY, context.getLevel().getRandom().nextInt(SLICES));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(BITES)];
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.canEat(false)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        eatSlice(level, pos, state, player);
        return InteractionResult.CONSUME;
    }

    /** {@code player} eats a slice of the cake at {@code pos}, and finds the baby if it's in it; the last slice takes the cake away. */
    public static void eatSlice(Level level, BlockPos pos, BlockState state, Player player) {
        player.getFoodData().eat(NUTRITION, SATURATION);
        player.awardStat(Stats.EAT_CAKE_SLICE);
        level.playSound(null, pos, SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.8F, 0.9F + level.random.nextFloat() * 0.2F);
        level.gameEvent(player, GameEvent.EAT, pos);
        int bites = state.getValue(BITES);
        if (bites == state.getValue(BABY)) {
            findBaby(level, pos, player);
        }
        if (bites < SLICES - 1) {
            level.setBlock(pos, state.setValue(BITES, bites + 1), Block.UPDATE_ALL);
        } else {
            level.removeBlock(pos, false);
            level.gameEvent(player, GameEvent.BLOCK_DESTROY, pos);
        }
    }

    /** The baby! A Paper Crown and good luck for whoever found it. */
    private static void findBaby(Level level, BlockPos pos, Player player) {
        player.getInventory().placeItemBackInInventory(new ItemStack(HolidayBreads.PAPER_CROWN.get()));
        player.addEffect(new MobEffectInstance(MobEffects.LUCK, LUCK_TICKS));
        player.displayClientMessage(Component.translatable("block.reikosfarming.king_cake.baby").withStyle(ChatFormatting.GOLD), true);
        level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.4F);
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
        return (SLICES - state.getValue(BITES)) * 3;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.king_cake.hint").withStyle(ChatFormatting.GRAY));
    }
}
