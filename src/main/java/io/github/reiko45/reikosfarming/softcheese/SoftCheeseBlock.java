package io.github.reiko45.reikosfarming.softcheese;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.cellar.RootCellars;
import io.github.reiko45.reikosfarming.dairy.CheeseWheelBlock;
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
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A fresh Brie, Camembert or Blue Cheese, its mold growing as it ripens where it was put down.
 *
 * <p>It goes through {@value #MAX_AGE} stages on random ticks, like a {@link CheeseWheelBlock cheese wheel} ages, and after the
 * last it becomes its ripe cheese ({@link RipeSoftCheeseBlock}). It only ripens somewhere dark, a cellar
 * ({@code cheeseCellarMaxLight} or darker): each random tick there with {@code softCheeseRipeningChance}, faster in a root
 * cellar. A brie or camembert grows a white, downy rind; a blue cheese turns blue inside, but once the blue has started
 * (stage {@value #PIERCE_AGE}) it needs air to spread, and waits until it's pierced with a Cheese Iron.
 *
 * <p>Right-click it with an empty hand (or a Cheese Iron) to see how far along it is. Broken, it keeps its stage.
 */
public class SoftCheeseBlock extends Block {
    public static final MapCodec<SoftCheeseBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("ripe").forGetter(cheese -> cheese.ripe.get()),
            CheeseShape.CODEC.fieldOf("shape").forGetter(cheese -> cheese.shape),
            Codec.BOOL.optionalFieldOf("blue", false).forGetter(cheese -> cheese.blue),
            Codec.BOOL.optionalFieldOf("cave", false).forGetter(cheese -> cheese.cave),
            propertiesCodec()
    ).apply(instance, (ripe, shape, blue, cave, properties) -> new SoftCheeseBlock(properties, () -> ripe, shape, blue, cave)));
    /** Stages it goes through before it's ripe. */
    public static final int MAX_AGE = 3;
    public static final IntegerProperty AGE = IntegerProperty.create("age", 0, MAX_AGE);
    /** Pierced with a Cheese Iron, so air gets in for the blue mold. */
    public static final BooleanProperty PIERCED = BooleanProperty.create("pierced");
    /** The stage at which a blue cheese waits to be pierced. */
    public static final int PIERCE_AGE = 1;

    private final Supplier<? extends Block> ripe;
    private final CheeseShape shape;
    private final boolean blue;
    private final boolean cave;
    private final VoxelShape outline;

    public SoftCheeseBlock(Properties properties, Supplier<? extends Block> ripe, CheeseShape shape, boolean blue) {
        this(properties, ripe, shape, blue, false);
    }

    /** With {@code cave}, it ripens only in a cave: on natural stone ({@link SoftCheeses#CAVE_STONES}) somewhere dark. */
    public SoftCheeseBlock(Properties properties, Supplier<? extends Block> ripe, CheeseShape shape, boolean blue, boolean cave) {
        super(properties);
        this.ripe = ripe;
        this.shape = shape;
        this.blue = blue;
        this.cave = cave;
        this.outline = shape.shape(0, 1);
        registerDefaultState(stateDefinition.any().setValue(AGE, 0).setValue(PIERCED, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE, PIERCED);
    }

    public CheeseShape cheeseShape() {
        return shape;
    }

    /** Whether it's a blue cheese, which has to be pierced. */
    public boolean isBlue() {
        return blue;
    }

    /** Whether it only ripens in a cave, as Roquefort does. */
    public boolean needsACave() {
        return cave;
    }

    /** Whether the cheese at {@code pos} is in a cave: somewhere dark, sitting on natural stone. */
    public static boolean isInACave(LevelReader level, BlockPos pos) {
        return CheeseWheelBlock.isInCellar(level, pos) && level.getBlockState(pos.below()).is(SoftCheeses.CAVE_STONES);
    }

    /** Whether the cheese at {@code pos} is one that only ripens in a cave, and isn't in one. */
    public static boolean wantsACave(LevelReader level, BlockPos pos, BlockState state) {
        return state.getBlock() instanceof SoftCheeseBlock cheese && cheese.cave && !isInACave(level, pos);
    }

    /** What it becomes once it's ripe. */
    public Block ripe() {
        return ripe.get();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return outline;
    }

    // --- Standing on something, like a cake

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isSolid();
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    // --- Ripening

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextDouble() < ripeningChance(level, pos, state)) {
            ripen(level, pos, state);
        }
    }

    /** Ripens the cheese at {@code pos} a stage, or turns it into its ripe cheese after its last stage. */
    public static void ripen(Level level, BlockPos pos, BlockState state) {
        if (state.getValue(AGE) < MAX_AGE) {
            level.setBlock(pos, state.setValue(AGE, state.getValue(AGE) + 1), Block.UPDATE_CLIENTS);
        } else if (state.getBlock() instanceof SoftCheeseBlock cheese) {
            BlockState ripe = cheese.ripe().defaultBlockState();
            level.setBlock(pos, ripe, Block.UPDATE_ALL);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(ripe));
        }
    }

    /** Whether the cheese at {@code pos} is a blue one that won't go on until it's pierced. */
    public static boolean needsPiercing(BlockState state) {
        return state.getBlock() instanceof SoftCheeseBlock cheese && cheese.blue && !state.getValue(PIERCED)
                && state.getValue(AGE) >= PIERCE_AGE;
    }

    /** The chance that a random tick ripens the cheese at {@code pos} a stage: none in the light, or while a blue waits for air. */
    public static double ripeningChance(LevelReader level, BlockPos pos, BlockState state) {
        if (!CheeseWheelBlock.isInCellar(level, pos) || needsPiercing(state) || wantsACave(level, pos, state)) {
            return 0.0;
        }
        return Math.min(1.0, Config.SOFT_CHEESE_RIPENING_CHANCE.get() * RootCellars.agingSpeed(level, pos));
    }

    /** Pierces a blue cheese, letting the air in. Returns whether it wanted piercing. */
    public static boolean pierce(Level level, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof SoftCheeseBlock cheese) || !cheese.blue || state.getValue(PIERCED)) {
            return false;
        }
        level.setBlock(pos, state.setValue(PIERCED, true), Block.UPDATE_ALL);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(state.setValue(PIERCED, true)));
        return true;
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        // An empty hand reads how it's doing (see useWithoutItem); a Cheese Iron pierces it or reads it (see CheeseIronItem).
        return stack.isEmpty() ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            player.displayClientMessage(status(level, pos, state), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** How far along the cheese is, about how long it has left here, or what it's waiting for. */
    public static Component status(Level level, BlockPos pos, BlockState state) {
        int stage = state.getValue(AGE) + 1;
        if (wantsACave(level, pos, state)) {
            return Component.translatable("block.reikosfarming.soft_cheese.needs_cave", stage, MAX_AGE + 1);
        }
        if (!CheeseWheelBlock.isInCellar(level, pos)) {
            return Component.translatable("block.reikosfarming.soft_cheese.needs_dark", stage, MAX_AGE + 1);
        }
        if (needsPiercing(state)) {
            return Component.translatable("block.reikosfarming.soft_cheese.needs_piercing", stage, MAX_AGE + 1);
        }
        double chance = ripeningChance(level, pos, state);
        int randomTickSpeed = level.getGameRules().getInt(GameRules.RULE_RANDOMTICKING);
        if (chance <= 0 || randomTickSpeed <= 0) {
            return Component.translatable("block.reikosfarming.soft_cheese.stopped", stage, MAX_AGE + 1);
        }
        // A block gets a random tick about every 4096 / randomTickSpeed ticks.
        int stagesLeft = MAX_AGE + 1 - state.getValue(AGE);
        long ticks = Math.round(stagesLeft * 4096.0 / randomTickSpeed / chance);
        String timeLeft = StringUtil.formatTickDuration((int) Math.min(Integer.MAX_VALUE, ticks), level.tickRateManager().tickrate());
        MutableComponent status = Component.translatable("block.reikosfarming.soft_cheese.status", stage, MAX_AGE + 1, timeLeft);
        if (RootCellars.isInCellar(level, pos)) {
            status.append(" ").append(Component.translatable("block.reikosfarming.cheese_wheel.in_root_cellar"));
        }
        return status;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        BlockItemStateProperties properties = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY);
        Integer age = properties.get(AGE);
        if (age != null && age > 0) {
            tooltip.add(Component.translatable("block.reikosfarming.cheese_wheel.stage", age + 1, MAX_AGE + 1).withStyle(ChatFormatting.GOLD));
        }
        if (blue && Boolean.TRUE.equals(properties.get(PIERCED))) {
            tooltip.add(Component.translatable("block.reikosfarming.soft_cheese.pierced_tooltip").withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
