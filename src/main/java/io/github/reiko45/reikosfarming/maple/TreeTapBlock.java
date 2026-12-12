package io.github.reiko45.reikosfarming.maple;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * A metal spout driven into the side of a tree, with a bucket hung under it that slowly fills with sap.
 *
 * <ul>
 *   <li>Place it on the side of an oak, birch, dark oak or spruce log ({@link MapleTapping#TAPPABLE_LOGS}),
 *       then right-click it with an empty bucket to hang the bucket.</li>
 *   <li>Sap only runs while the tree is alive: its trunk has to reach natural leaves (not ones a player
 *       placed). Each random tick there's a {@code sapFlowChance} the bucket fills another quarter,
 *       twice that on a maple ({@link MapleTapping#MAPLE_LEAVES}, {@link MapleTapping#MAPLE_TRUNKS})
 *       and twice again in a cold biome.</li>
 *   <li>When it's full, right-click with an empty hand to take the Bucket of Sap, or with another empty
 *       bucket to fill that and leave the hung one in place. Sneak with an empty hand to take the
 *       bucket down whenever you like. Hoppers hang buckets and take the full ones too.</li>
 * </ul>
 */
public class TreeTapBlock extends Block {
    public static final MapCodec<TreeTapBlock> CODEC = simpleCodec(TreeTapBlock::new);
    /** The way the spout points: out of the log it's driven into. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether a bucket hangs under the spout. */
    public static final BooleanProperty BUCKET = BooleanProperty.create("bucket");
    public static final int MAX_SAP = 4;
    /** How full the bucket is, in quarters. */
    public static final IntegerProperty SAP = IntegerProperty.create("sap", 0, MAX_SAP);

    /** How far up and down a trunk the tap looks for the rest of the tree. */
    private static final int TRUNK_REACH = 24;
    /** How far around the top of the trunk it looks for leaves. */
    private static final int CANOPY = 3;
    /** Biomes colder than this are cold enough for sap to run fast, like taigas and snowy forests. */
    public static final float COLD_TEMPERATURE = 0.5F;

    private static final Map<Direction, VoxelShape> SPOUT = shapes(box(7, 10, 10, 9, 12, 16));
    private static final Map<Direction, VoxelShape> WITH_BUCKET = shapes(Shapes.or(box(7, 10, 10, 9, 12, 16), box(5, 1, 8, 11, 9, 14)));

    public TreeTapBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(BUCKET, false).setValue(SAP, 0));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BUCKET, SAP);
    }

    // --- Shape and placement

    /** {@code north}, a shape for a tap whose spout points north, turned to face each way. */
    private static Map<Direction, VoxelShape> shapes(VoxelShape north) {
        Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            VoxelShape[] turned = {Shapes.empty()};
            north.forAllBoxes((x1, y1, z1, x2, y2, z2) -> turned[0] = Shapes.or(turned[0], switch (facing) {
                case EAST -> Shapes.box(1 - z2, y1, x1, 1 - z1, y2, x2);
                case SOUTH -> Shapes.box(1 - x2, y1, 1 - z2, 1 - x1, y2, 1 - z1);
                case WEST -> Shapes.box(z1, y1, 1 - x2, z2, y2, 1 - x1);
                default -> Shapes.box(x1, y1, z1, x2, y2, z2);
            }));
            shapes.put(facing, turned[0]);
        }
        return shapes;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return (state.getValue(BUCKET) ? WITH_BUCKET : SPOUT).get(state.getValue(FACING));
    }

    /** The log behind the spout. */
    public static BlockPos logPos(BlockPos pos, BlockState state) {
        return pos.relative(state.getValue(FACING).getOpposite());
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(logPos(pos, state)).is(MapleTapping.TAPPABLE_LOGS);
    }

    /** Goes on the side of the log you're looking at, like a wall torch. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        for (Direction direction : context.getNearestLookingDirections()) {
            if (direction.getAxis().isHorizontal()) {
                BlockState state = defaultBlockState().setValue(FACING, direction.getOpposite());
                if (state.canSurvive(context.getLevel(), context.getClickedPos())) {
                    return state;
                }
            }
        }
        return null;
    }

    /** Pops off (dropping its bucket) when the log behind it goes. */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        return direction == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos)
                ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    // --- The tree

    /** What a tap can tell about the tree it's in. */
    public record Tree(boolean alive, boolean maple) {
        public static final Tree DEAD = new Tree(false, false);
    }

    /**
     * The tree that the log at {@code log} is part of: alive if its trunk reaches natural leaves, and a
     * maple if those leaves are maple leaves or its trunk has a maple syrup log in it.
     */
    public static Tree treeAt(BlockGetter level, BlockPos log) {
        if (!level.getBlockState(log).is(MapleTapping.TAPPABLE_LOGS)) {
            return Tree.DEAD;
        }
        boolean maple = false;
        int top = log.getY();
        for (Direction way : new Direction[] {Direction.DOWN, Direction.UP}) {
            BlockPos.MutableBlockPos cursor = log.mutable();
            for (int i = 0; i < TRUNK_REACH; i++) {
                BlockState state = level.getBlockState(cursor.move(way));
                if (state.is(MapleTapping.MAPLE_TRUNKS)) {
                    maple = true;
                } else if (!state.is(BlockTags.LOGS)) {
                    break;
                }
                if (way == Direction.UP) {
                    top = cursor.getY();
                }
            }
        }
        boolean alive = false;
        for (BlockPos at : BlockPos.betweenClosed(log.getX() - CANOPY, Math.max(log.getY(), top - CANOPY), log.getZ() - CANOPY,
                log.getX() + CANOPY, top + 2, log.getZ() + CANOPY)) {
            BlockState state = level.getBlockState(at);
            if (state.is(BlockTags.LEAVES) && state.hasProperty(LeavesBlock.PERSISTENT) && !state.getValue(LeavesBlock.PERSISTENT)) {
                alive = true;
                maple |= state.is(MapleTapping.MAPLE_LEAVES);
                if (maple) {
                    break;
                }
            }
        }
        return alive ? new Tree(true, maple) : Tree.DEAD;
    }

    /** Whether the biome at {@code pos} is cold enough for sap to run fast. */
    public static boolean isCold(Level level, BlockPos pos) {
        return level.getBiome(pos).value().getBaseTemperature() < COLD_TEMPERATURE;
    }

    /** The chance each random tick that the tap at {@code pos} fills its bucket another quarter. */
    public static float flowChance(Level level, BlockPos pos, BlockState state) {
        Tree tree = treeAt(level, logPos(pos, state));
        if (!tree.alive()) {
            return 0.0F;
        }
        double chance = Config.SAP_FLOW_CHANCE.get();
        if (tree.maple()) {
            chance *= 2;
        }
        if (isCold(level, pos)) {
            chance *= 2;
        }
        return (float) Math.min(1.0, chance);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(BUCKET) && state.getValue(SAP) < MAX_SAP;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (isRandomlyTicking(state) && random.nextFloat() < flowChance(level, pos, state)) {
            level.setBlock(pos, state.setValue(SAP, state.getValue(SAP) + 1), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER_INTO_CAULDRON, SoundSource.BLOCKS, 0.5F, 1.2F);
        }
    }

    /** Sap drips from the spout into the bucket while it fills. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!isRandomlyTicking(state) || random.nextInt(6) != 0 || !treeAt(level, logPos(pos, state)).alive()) {
            return;
        }
        Direction facing = state.getValue(FACING);
        double x = pos.getX() + 0.5 - facing.getStepX() * 0.125;
        double z = pos.getZ() + 0.5 - facing.getStepZ() * 0.125;
        level.addParticle(ParticleTypes.DRIPPING_DRIPSTONE_WATER, x, pos.getY() + 0.6, z, 0.0, 0.0, 0.0);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Items.BUCKET)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!state.getValue(BUCKET)) {
            // Hang the bucket under the spout.
            if (!level.isClientSide()) {
                stack.consume(1, player);
                level.setBlock(pos, state.setValue(BUCKET, true).setValue(SAP, 0), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.LANTERN_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (state.getValue(SAP) == MAX_SAP) {
            // Pour the hung bucket's sap into this one; the hung bucket stays to fill again.
            if (!level.isClientSide()) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(MapleTapping.SAP_BUCKET.get())));
                level.setBlock(pos, state.setValue(SAP, 0), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // tells how full it is
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        boolean hasBucket = state.getValue(BUCKET);
        int sap = state.getValue(SAP);
        if (hasBucket && (sap == MAX_SAP || player.isSecondaryUseActive())) {
            // Take the bucket down: full of sap, or (sneaking) as it is, losing what little sap was in it.
            ItemStack bucket = sap == MAX_SAP ? new ItemStack(MapleTapping.SAP_BUCKET.get()) : new ItemStack(Items.BUCKET);
            player.getInventory().placeItemBackInInventory(bucket);
            level.setBlock(pos, state.setValue(BUCKET, false).setValue(SAP, 0), Block.UPDATE_ALL);
            level.playSound(null, pos, sap == MAX_SAP ? SoundEvents.BUCKET_FILL : SoundEvents.LANTERN_BREAK, SoundSource.BLOCKS, 1.0F, 1.0F);
            return InteractionResult.CONSUME;
        }
        player.displayClientMessage(status(level, pos, state), true);
        return InteractionResult.CONSUME;
    }

    /** What a player is told when they look at a tap that isn't full. */
    private static Component status(Level level, BlockPos pos, BlockState state) {
        if (!state.getValue(BUCKET)) {
            return Component.translatable("block.reikosfarming.tree_tap.no_bucket");
        }
        Tree tree = treeAt(level, logPos(pos, state));
        if (!tree.alive()) {
            return Component.translatable("block.reikosfarming.tree_tap.dead_tree");
        }
        boolean cold = isCold(level, pos);
        String speed = tree.maple() ? cold ? "maple_cold" : "maple" : cold ? "cold" : "plain";
        return Component.translatable("block.reikosfarming.tree_tap.filling." + speed, state.getValue(SAP) * 100 / MAX_SAP);
    }

    // --- Comparators read how full the bucket is

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(BUCKET) ? Mth.ceil(state.getValue(SAP) * 15.0F / MAX_SAP) : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.tree_tap.hint").withStyle(ChatFormatting.GRAY));
    }

    /**
     * What hoppers see of a tap: one slot that takes an empty bucket when none hangs there, and gives
     * the Bucket of Sap once it's full (taking it down, so a hopper can hang a fresh one).
     */
    public static final class BucketHandler implements IItemHandler {
        private final Level level;
        private final BlockPos pos;

        public BucketHandler(Level level, BlockPos pos) {
            this.level = level;
            this.pos = pos;
        }

        private BlockState state() {
            BlockState state = level.getBlockState(pos);
            return state.getBlock() instanceof TreeTapBlock ? state : null;
        }

        private static boolean full(BlockState state) {
            return state != null && state.getValue(BUCKET) && state.getValue(SAP) == MAX_SAP;
        }

        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return full(state()) ? new ItemStack(MapleTapping.SAP_BUCKET.get()) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            BlockState state = state();
            if (state == null || state.getValue(BUCKET) || !stack.is(Items.BUCKET)) {
                return stack;
            }
            if (!simulate) {
                level.setBlock(pos, state.setValue(BUCKET, true).setValue(SAP, 0), Block.UPDATE_ALL);
            }
            return stack.copyWithCount(stack.getCount() - 1);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            BlockState state = state();
            if (amount <= 0 || !full(state)) {
                return ItemStack.EMPTY;
            }
            if (!simulate) {
                level.setBlock(pos, state.setValue(BUCKET, false).setValue(SAP, 0), Block.UPDATE_ALL);
            }
            return new ItemStack(MapleTapping.SAP_BUCKET.get());
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(Items.BUCKET);
        }
    }
}
