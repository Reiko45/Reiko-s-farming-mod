package io.github.reiko45.reikosfarming.dairy;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.bees.BeeProducts;
import io.github.reiko45.reikosfarming.cellar.RootCellars;
import io.github.reiko45.reikosfarming.mushroom.MushroomCropBlock;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A fresh Cheese Wheel from the Cheese Press, ageing where it was put down.
 *
 * <p>It goes through {@value #MAX_AGE} stages, a step at a time on random ticks (like a crop
 * grows), and after the last one it becomes an {@link AgedCheeseWheelBlock Aged Cheese Wheel}. Each
 * random tick it ages with {@code cheeseAgingChance}, twice as likely in a dark cellar (light
 * {@code cheeseCellarMaxLight} or less; daylight always counts as bright) and twice again once
 * sealed with Beeswax. Left out in a bright room, a wheel takes about a Minecraft day; waxed and in
 * a cellar, about five minutes.
 *
 * <p>Right-click it with Beeswax to seal it, or with an empty hand to see how far along it is. Broken,
 * it keeps its stage and wax.
 *
 * <p>A Goat Cheese Wheel (pressed from goat milk) is the same block with its own aged wheel.
 */
public class CheeseWheelBlock extends Block {
    public static final MapCodec<CheeseWheelBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("aged_wheel").forGetter(wheel -> wheel.agedWheel.get()),
            propertiesCodec()
    ).apply(instance, (aged, properties) -> new CheeseWheelBlock(properties, () -> aged)));
    /** Stages a fresh wheel goes through before it is aged. */
    public static final int MAX_AGE = 3;
    public static final IntegerProperty AGE = IntegerProperty.create("age", 0, MAX_AGE);
    /** Sealed with Beeswax, so it ages twice as fast. */
    public static final BooleanProperty WAXED = BooleanProperty.create("waxed");

    /** How tall a wheel is, in sixteenths of a block. */
    public static final int HEIGHT = 6;
    /**
     * The wheel's round outline, as columns from west to east: {x1, x2, z1, z2} in sixteenths. The
     * models are built from the same columns.
     */
    public static final float[][] COLUMNS = {
            {1, 3, 5, 11},
            {3, 5, 3, 13},
            {5, 11, 2, 14},
            {11, 13, 3, 13},
            {13, 15, 5, 11}};
    /** The width of a whole wheel, from {@code COLUMNS}. */
    public static final float WIDTH = 14;

    private static final VoxelShape SHAPE = shape(0, 1);

    /** What it becomes once it has aged. */
    private final Supplier<? extends Block> agedWheel;

    public CheeseWheelBlock(Properties properties, Supplier<? extends Block> agedWheel) {
        super(properties);
        this.agedWheel = agedWheel;
        registerDefaultState(stateDefinition.any().setValue(AGE, 0).setValue(WAXED, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE, WAXED);
    }

    /**
     * The outline of a wheel with {@code cut} of its {@code slices} slices cut off its west side, as
     * columns clipped at the cut.
     */
    public static VoxelShape shape(int cut, int slices) {
        float cutX = cutX(cut, slices);
        VoxelShape shape = Shapes.empty();
        for (float[] column : COLUMNS) {
            if (column[1] > cutX) {
                shape = Shapes.or(shape, Block.box(Math.max(column[0], cutX), 0, column[2], column[1], HEIGHT, column[3]));
            }
        }
        return shape;
    }

    /** Where a wheel with {@code cut} of {@code slices} slices gone is cut, in sixteenths from the west side. */
    public static float cutX(int cut, int slices) {
        return COLUMNS[0][0] + WIDTH * cut / slices;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    // --- Standing on something, like a cake

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isSolid();
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        // Without anything under it, it drops as an item (the game breaks blocks that turn into air this way).
        return direction == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    // --- Ageing

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextDouble() < agingChance(level, pos, state)) {
            age(level, pos, state);
        }
    }

    /** What this wheel becomes once it has aged. */
    public Block agedWheel() {
        return agedWheel.get();
    }

    /** Ages the wheel at {@code pos} one stage, or turns it into its aged wheel after its last stage. */
    public static void age(Level level, BlockPos pos, BlockState state) {
        if (state.getValue(AGE) < MAX_AGE) {
            level.setBlock(pos, state.setValue(AGE, state.getValue(AGE) + 1), Block.UPDATE_CLIENTS);
        } else if (state.getBlock() instanceof CheeseWheelBlock wheel) {
            BlockState aged = wheel.agedWheel().defaultBlockState();
            level.setBlock(pos, aged, Block.UPDATE_ALL);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(aged));
        }
    }

    /** The chance that a random tick ages the wheel at {@code pos} a stage. */
    public static double agingChance(LevelReader level, BlockPos pos, BlockState state) {
        double chance = Config.CHEESE_AGING_CHANCE.get();
        if (isInCellar(level, pos)) {
            chance *= 2;
        }
        if (state.getValue(WAXED)) {
            chance *= 2;
        }
        // A root cellar speeds it up again, on top of the dark.
        chance *= RootCellars.agingSpeed(level, pos);
        return Math.min(1.0, chance);
    }

    /** Whether it's dark enough at {@code pos} to count as a cheese cellar. Daylight always counts as bright. */
    public static boolean isInCellar(LevelReader level, BlockPos pos) {
        return MushroomCropBlock.lightAt(level, pos) <= Config.CHEESE_CELLAR_MAX_LIGHT.get();
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!stack.is(BeeProducts.BEESWAX.get())) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (state.getValue(WAXED)) {
            // Already sealed: say so instead of waxing whatever is behind it.
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.cheese_wheel.already_waxed"), true);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        level.setBlock(pos, state.setValue(WAXED, true), Block.UPDATE_ALL_IMMEDIATE);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, state.setValue(WAXED, true)));
        level.levelEvent(player, 3003, pos, 0); // the wax-on sparkle copper gets
        level.playSound(player, pos, SoundEvents.HONEYCOMB_WAX_ON, SoundSource.BLOCKS, 1.0F, 1.0F);
        stack.consume(1, player);
        if (!level.isClientSide()) {
            player.displayClientMessage(Component.translatable("block.reikosfarming.cheese_wheel.waxed"), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            player.displayClientMessage(status(level, pos, state), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** How far along the wheel is, about how long it has left here, and what would speed it up. */
    public static Component status(Level level, BlockPos pos, BlockState state) {
        int stage = state.getValue(AGE) + 1;
        double chance = agingChance(level, pos, state);
        int randomTickSpeed = level.getGameRules().getInt(GameRules.RULE_RANDOMTICKING);
        if (chance <= 0 || randomTickSpeed <= 0) {
            return Component.translatable("block.reikosfarming.cheese_wheel.stopped", stage, MAX_AGE + 1);
        }
        // A block gets a random tick about every 4096 / randomTickSpeed ticks.
        int stagesLeft = MAX_AGE + 1 - state.getValue(AGE);
        long ticks = Math.round(stagesLeft * 4096.0 / randomTickSpeed / chance);
        String timeLeft = StringUtil.formatTickDuration((int) Math.min(Integer.MAX_VALUE, ticks), level.tickRateManager().tickrate());
        boolean cellar = isInCellar(level, pos);
        boolean waxed = state.getValue(WAXED);
        boolean rootCellar = RootCellars.isInCellar(level, pos);
        String tip = cellar && waxed ? (rootCellar ? "best" : "root_cellar") : cellar ? "wax_it" : waxed ? "cellar" : "both";
        MutableComponent status = Component.translatable("block.reikosfarming.cheese_wheel.status", stage, MAX_AGE + 1, timeLeft);
        if (rootCellar) {
            status.append(" ").append(Component.translatable("block.reikosfarming.cheese_wheel.in_root_cellar"));
        }
        return status.append(" ").append(Component.translatable("block.reikosfarming.cheese_wheel.tip." + tip));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        BlockItemStateProperties properties = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY);
        Boolean waxed = properties.get(WAXED);
        Integer age = properties.get(AGE);
        if (age != null && age > 0) {
            tooltip.add(Component.translatable("block.reikosfarming.cheese_wheel.stage", age + 1, MAX_AGE + 1).withStyle(ChatFormatting.GOLD));
        }
        if (Boolean.TRUE.equals(waxed)) {
            tooltip.add(Component.translatable("block.reikosfarming.cheese_wheel.waxed_tooltip").withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
