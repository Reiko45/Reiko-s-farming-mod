package io.github.reiko45.reikosfarming.dairy;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A wheel of cheese that has finished ageing. Right-click it with an empty hand (or one holding
 * Aged Cheese) to cut a slice of Aged Cheese; it has {@value #SLICES} slices, and goes when the last one is cut. Broken whole, it
 * drops itself; broken after cutting, it drops the slices that are left.
 */
public class AgedCheeseWheelBlock extends Block {
    public static final MapCodec<AgedCheeseWheelBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("slice").forGetter(wheel -> wheel.slice.get()),
            propertiesCodec()
    ).apply(instance, (slice, properties) -> new AgedCheeseWheelBlock(properties, () -> slice)));
    /** Slices in a whole wheel. */
    public static final int SLICES = 4;
    /** Slices cut off so far (off the west side, like bites out of a cake). */
    public static final IntegerProperty CUT = IntegerProperty.create("cut", 0, SLICES - 1);

    private static final VoxelShape[] SHAPES = new VoxelShape[SLICES];

    static {
        for (int cut = 0; cut < SLICES; cut++) {
            SHAPES[cut] = CheeseWheelBlock.shape(cut, SLICES);
        }
    }

    /** What a slice cut off it is. */
    private final Supplier<? extends Item> slice;

    public AgedCheeseWheelBlock(Properties properties, Supplier<? extends Item> slice) {
        super(properties);
        this.slice = slice;
        registerDefaultState(stateDefinition.any().setValue(CUT, 0));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CUT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(CUT)];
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

    // --- Cutting slices

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        // An empty hand cuts a slice (see useWithoutItem), and so does a hand holding the slices cut
        // so far, as the first one often lands in the hand. Anything else is used as normal.
        return stack.isEmpty() || stack.is(slice.get()) ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            player.getInventory().placeItemBackInInventory(cutSlice(level, pos, state));
            level.playSound(null, pos, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 0.5F, 1.3F);
            level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Cuts one slice off the wheel at {@code pos} and returns it. The last slice takes the wheel away. */
    public static ItemStack cutSlice(Level level, BlockPos pos, BlockState state) {
        int cut = state.getValue(CUT) + 1;
        if (cut < SLICES) {
            level.setBlock(pos, state.setValue(CUT, cut), Block.UPDATE_ALL);
        } else {
            level.removeBlock(pos, false);
        }
        return state.getBlock() instanceof AgedCheeseWheelBlock wheel ? new ItemStack(wheel.slice()) : ItemStack.EMPTY;
    }

    /** What a slice cut off this wheel is. */
    public Item slice() {
        return slice.get();
    }

    // --- Comparators read the slices left, like a cake's

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return (SLICES - state.getValue(CUT)) * 3;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
