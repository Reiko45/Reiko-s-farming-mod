package io.github.reiko45.reikosfarming.coldframe;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.util.TriState;

/**
 * A Cold Frame: a little raised bed of soil with a glass box over the crop growing in it.
 *
 * <ul>
 *   <li>Plant seeds in it like on farmland. Its soil stays damp under the glass, so it needs no water.</li>
 *   <li>With the lid shut, seedlings in it sprout early: a young crop gets an extra chance to grow
 *       ({@code coldFrameSeedlingChance}) each time it tries and doesn't. And frost can't get at it, so crops grow in snowy
 *       biomes as well as anywhere (see {@link Frost}).</li>
 *   <li>In a hot biome a shut frame in the sun gets too hot and its crop stops growing: right-click it with an empty hand to
 *       prop the lid open, and again to shut it. A redstone signal opens it too, so a daylight sensor can air it in the
 *       day. With the lid open it's plain, damp farmland.</li>
 *   <li>Its walls keep animals and trampling feet off the crop. With a block on top, there's no room for the glass box, and
 *       it's only a raised bed.</li>
 * </ul>
 *
 * <p>The glass box is drawn in the space of the block above, where the crop is; the crop is an ordinary crop block, so
 * everything that harvests, waters or feeds crops works on it as usual.
 */
public class ColdFrameBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<ColdFrameBlock> CODEC = simpleCodec(ColdFrameBlock::new);
    /** Whether the lid is propped open. */
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    /** Whether the glass box is up: there's nothing solid on top of the frame. */
    public static final BooleanProperty BOXED = BooleanProperty.create("boxed");
    /** Top of the soil, in pixels: one below a full block, like farmland, so crops sit on it the same way. */
    public static final int SOIL_TOP = 15;
    /** How high the glass walls keep animals out: as high as a fence. */
    public static final int WALL_TOP = 24;

    private static final VoxelShape BED = box(0, 0, 0, 16, SOIL_TOP, 16);
    private static final VoxelShape WALLED = Shapes.or(BED,
            box(0, SOIL_TOP, 0, 16, WALL_TOP, 1),
            box(0, SOIL_TOP, 15, 16, WALL_TOP, 16),
            box(0, SOIL_TOP, 1, 1, WALL_TOP, 15),
            box(15, SOIL_TOP, 1, 16, WALL_TOP, 15));

    public ColdFrameBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(OPEN, false)
                .setValue(POWERED, false)
                .setValue(BOXED, true));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN, POWERED, BOXED);
    }

    /** The lid opens towards whoever placed the frame, hinged at the back. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        boolean powered = level.hasNeighborSignal(pos);
        return defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(OPEN, powered)
                .setValue(POWERED, powered)
                .setValue(BOXED, hasRoomAbove(level, pos.above()));
    }

    /** Whether the glass box fits over the frame: the block above is one you can walk through, like air or a crop. */
    public static boolean hasRoomAbove(BlockGetter level, BlockPos above) {
        return level.getBlockState(above).getCollisionShape(level, above).isEmpty();
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        if (direction == Direction.UP) {
            return state.setValue(BOXED, neighborState.getCollisionShape(level, neighborPos).isEmpty());
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    // --- Shape

    /** You point at the bed; the crop above it is pointed at as itself. */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return BED;
    }

    /** The glass walls stand round the crop, fence high, so nothing walks in on it. */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(BOXED) ? WALLED : BED;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    // --- Growing

    /** Crops (anything in {@code reikosfarming:cold_frame_plants}) can be planted in it. */
    @Override
    public TriState canSustainPlant(BlockState state, BlockGetter level, BlockPos soilPosition, Direction facing, BlockState plant) {
        return facing == Direction.UP && plant.is(ColdFrames.COLD_FRAME_PLANTS) ? TriState.TRUE : TriState.DEFAULT;
    }

    /** Its soil is always damp, like wet farmland, under the glass. */
    @Override
    public boolean isFertile(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    /** Whether {@code state} is a Cold Frame shut tight over its crop: its glass box up and its lid closed. */
    public static boolean isShut(BlockState state) {
        return state.getBlock() instanceof ColdFrameBlock && state.getValue(BOXED) && !state.getValue(OPEN);
    }

    /**
     * Whether the shut Cold Frame at {@code pos} is too hot for its crop: it stands in a biome at least as warm as
     * {@code coldFrameOverheatTemperature}, in the sun, on a clear day.
     */
    public static boolean isOverheating(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        BlockPos crop = pos.above();
        return isShut(state) && overheats(level.getBiome(crop).value().getBaseTemperature(), level.isDay(), level.isRaining(),
                level.canSeeSky(crop));
    }

    /**
     * Whether a shut frame overheats: in a biome at least {@code coldFrameOverheatTemperature} warm (deserts, savannas and
     * badlands, by default), in daylight, with the sun on it and no rain.
     */
    public static boolean overheats(float biomeTemperature, boolean day, boolean raining, boolean inTheSun) {
        return biomeTemperature >= Config.COLD_FRAME_OVERHEAT_TEMPERATURE.get() && day && !raining && inTheSun;
    }

    // --- Opening and shutting the lid

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        // An empty hand works the lid (see useWithoutItem); anything else, like seeds, does what it normally does.
        return stack.isEmpty() ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    }

    /** An empty hand props the lid open, or shuts it, and says what the frame does now. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!state.getValue(BOXED)) {
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.cold_frame.covered"), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        BlockState toggled = state.cycle(OPEN);
        if (!level.isClientSide()) {
            level.setBlock(pos, toggled, Block.UPDATE_CLIENTS);
            playLidSound(level, pos, toggled.getValue(OPEN));
            level.gameEvent(player, toggled.getValue(OPEN) ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
            player.displayClientMessage(status(level, pos), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What the frame is doing, for its message: shut and growing, shut and too hot, or open. */
    public static Component status(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        String key = "block.reikosfarming.cold_frame.";
        if (!(state.getBlock() instanceof ColdFrameBlock)) {
            return Component.empty();
        }
        if (!state.getValue(BOXED)) {
            return Component.translatable(key + "covered");
        }
        if (state.getValue(OPEN)) {
            return Component.translatable(key + "open");
        }
        return Component.translatable(key + (isOverheating(level, pos) ? "too_hot" : "shut"));
    }

    /** A redstone signal props the lid open, and it shuts again when the signal stops, like a trapdoor. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean isMoving) {
        if (level.isClientSide()) {
            return;
        }
        boolean powered = level.hasNeighborSignal(pos);
        if (powered != state.getValue(POWERED)) {
            if (state.getValue(OPEN) != powered) {
                state = state.setValue(OPEN, powered);
                playLidSound(level, pos, powered);
                level.gameEvent(null, powered ? GameEvent.BLOCK_OPEN : GameEvent.BLOCK_CLOSE, pos);
            }
            level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
        }
    }

    private static void playLidSound(Level level, BlockPos pos, boolean open) {
        level.playSound(null, pos.above(), open ? SoundEvents.WOODEN_TRAPDOOR_OPEN : SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundSource.BLOCKS,
                0.8F, 1.2F);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.cold_frame.hint").withStyle(ChatFormatting.GRAY));
    }
}
