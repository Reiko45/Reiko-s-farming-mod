package io.github.reiko45.reikosfarming.shellfish;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Shellfish Raft: a deck of logs that floats at the surface of the sea, with lines hanging down from it into the water for
 * oysters or mussels to grow on.
 *
 * <ul>
 *   <li>Set it on the water (it only goes on the surface of still water). Right-click it with an oyster or a mussel to seed
 *       its lines.</li>
 *   <li>Its shellfish grow in four stages, a stage now and then ({@code shellfishGrowthChance} each random tick), in salt
 *       water ({@link Shellfish#SALT_WATER}) with {@code shellfishRaftDepth} blocks of water under it. Oysters grow half as
 *       fast again in warm seas and half as fast in cold ones; mussels the other way round. With more than
 *       {@code shellfishRaftCrowdLimit} other rafts within two blocks it grows at half the pace.</li>
 *   <li>Ripe, an empty hand pulls up {@value Shellfish#MIN_HARVEST} to {@value Shellfish#MAX_HARVEST} of them (mussels one
 *       more), leaving the lines seeded to grow again. Before that, it says how they're getting on.</li>
 * </ul>
 */
public class ShellfishRaftBlock extends Block implements SimpleWaterloggedBlock {
    public static final MapCodec<ShellfishRaftBlock> CODEC = simpleCodec(ShellfishRaftBlock::new);
    public static final EnumProperty<RaftKind> KIND = EnumProperty.create("kind", RaftKind.class);
    /** How far the shellfish on its lines have grown: 0 just seeded, {@value #RIPE} ready to harvest. */
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 3);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    public static final int RIPE = 3;
    /** How far round a raft others crowd it, in blocks. */
    public static final int CROWD_REACH = 2;
    /** How deep under a raft it looks for water. */
    private static final int MAX_DEPTH = 8;

    /** The deck, three pixels thick, floating with its top at the surface. */
    private static final VoxelShape SHAPE = Block.box(0.0, 12.0, 0.0, 16.0, 15.0, 16.0);

    public ShellfishRaftBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(KIND, RaftKind.EMPTY).setValue(STAGE, 0).setValue(WATERLOGGED, true));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(KIND, STAGE, WATERLOGGED);
    }

    /** Only on the surface of still water: a water source with nothing but air above it. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        return isSurface(level, pos) ? defaultBlockState() : null;
    }

    /** Whether {@code pos} is still water at the surface: a water source with no water over it. */
    public static boolean isSurface(BlockGetter level, BlockPos pos) {
        FluidState water = level.getFluidState(pos);
        return water.is(Fluids.WATER) && water.isSource() && level.getFluidState(pos.above()).isEmpty();
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level, BlockPos pos,
            BlockPos neighbourPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    // --- Growing

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        tryGrow(level, pos, state, random, level.getBiome(pos));
    }

    /**
     * Gives the shellfish on the raft at {@code pos} a chance to grow a stage, as if the sea there were {@code biome}. Returns
     * whether they grew.
     */
    public static boolean tryGrow(ServerLevel level, BlockPos pos, BlockState state, RandomSource random, Holder<Biome> biome) {
        int stage = state.getValue(STAGE);
        if (stage >= RIPE) {
            return false;
        }
        double chance = growthChance(level, pos, state.getValue(KIND), biome);
        if (chance <= 0.0 || random.nextDouble() >= chance) {
            return false;
        }
        level.setBlock(pos, state.setValue(STAGE, stage + 1), Block.UPDATE_CLIENTS);
        return true;
    }

    /** The chance each random tick that {@code kind} on the raft at {@code pos} grows a stage, in a sea like {@code biome}. */
    public static double growthChance(Level level, BlockPos pos, RaftKind kind, Holder<Biome> biome) {
        if (kind == RaftKind.EMPTY || depth(level, pos) < Shellfish.raftDepth()) {
            return 0.0;
        }
        double chance = Shellfish.growthChance() * Shellfish.climate(biome, kind);
        if (isCrowded(level, pos)) {
            chance *= 0.5;
        }
        return Math.min(1.0, chance);
    }

    /** How many blocks of water hang under the raft at {@code pos}, up to {@value #MAX_DEPTH}. */
    public static int depth(BlockGetter level, BlockPos pos) {
        int depth = 0;
        BlockPos.MutableBlockPos below = pos.mutable();
        while (depth < MAX_DEPTH) {
            below.move(Direction.DOWN);
            if (!level.getFluidState(below).is(FluidTags.WATER)) {
                break;
            }
            depth++;
        }
        return depth;
    }

    /** How many other rafts are within {@value #CROWD_REACH} blocks of {@code pos}, level with it. */
    public static int neighbours(BlockGetter level, BlockPos pos) {
        int count = 0;
        for (BlockPos other : BlockPos.betweenClosed(pos.offset(-CROWD_REACH, 0, -CROWD_REACH), pos.offset(CROWD_REACH, 0, CROWD_REACH))) {
            if (!other.equals(pos) && level.getBlockState(other).getBlock() instanceof ShellfishRaftBlock) {
                count++;
            }
        }
        return count;
    }

    /** Whether so many rafts float round the one at {@code pos} that they share out the food in the water. */
    public static boolean isCrowded(BlockGetter level, BlockPos pos) {
        return neighbours(level, pos) > Shellfish.crowdLimit();
    }

    // --- Seeding and harvesting

    /** An oyster or a mussel seeds an empty raft's lines. Anything else, and a seeded raft, is like an empty hand. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        RaftKind kind = RaftKind.seededBy(stack);
        if (kind == RaftKind.EMPTY || state.getValue(KIND) != RaftKind.EMPTY) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            seed(level, pos, state, kind);
            stack.consume(1, player);
            level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            player.displayClientMessage(Component.translatable("block.reikosfarming.shellfish_raft.seeded", kindName(kind)), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Seeds the raft at {@code pos} with {@code kind}, just starting to grow. */
    public static void seed(Level level, BlockPos pos, BlockState state, RaftKind kind) {
        level.setBlock(pos, state.setValue(KIND, kind).setValue(STAGE, 0), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.BLOCKS, 0.6F, 1.2F);
    }

    /** A ripe raft gives up its harvest to an empty hand; before that, it says how its shellfish are getting on. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }
        if (state.getValue(KIND) != RaftKind.EMPTY && state.getValue(STAGE) >= RIPE) {
            ItemStack harvest = harvest(serverLevel, pos, state, player);
            if (!player.getInventory().add(harvest)) {
                player.drop(harvest, false);
            }
        } else {
            player.displayClientMessage(status(level, pos, state, level.getBiome(pos)), true);
        }
        return InteractionResult.CONSUME;
    }

    /**
     * Pulls the ripe shellfish off the raft at {@code pos}, for {@code actor} (a player, or null), leaving its lines seeded to
     * grow again. Returns what came off, nothing if it wasn't ripe.
     */
    public static ItemStack harvest(ServerLevel level, BlockPos pos, BlockState state, @Nullable Player actor) {
        RaftKind kind = state.getValue(KIND);
        if (kind == RaftKind.EMPTY || state.getValue(STAGE) < RIPE) {
            return ItemStack.EMPTY;
        }
        int count = Shellfish.MIN_HARVEST + level.getRandom().nextInt(Shellfish.MAX_HARVEST - Shellfish.MIN_HARVEST + 1)
                + (kind == RaftKind.MUSSEL ? 1 : 0);
        ItemStack harvest = new ItemStack(kind.shellfish(), count);
        FarmLedger.recordHarvest(level, pos, actor, harvest);
        level.setBlock(pos, state.setValue(STAGE, 0), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.BUCKET_FILL_FISH, SoundSource.BLOCKS, 0.8F, 1.0F);
        level.gameEvent(actor, GameEvent.BLOCK_CHANGE, pos);
        return harvest;
    }

    /** How the raft at {@code pos} is getting on, as if the sea there were {@code biome}. */
    public static Component status(Level level, BlockPos pos, BlockState state, Holder<Biome> biome) {
        RaftKind kind = state.getValue(KIND);
        if (kind == RaftKind.EMPTY) {
            return Component.translatable("block.reikosfarming.shellfish_raft.empty");
        }
        if (!Shellfish.isSaltWater(biome)) {
            return Component.translatable("block.reikosfarming.shellfish_raft.fresh_water", kindName(kind));
        }
        int need = Shellfish.raftDepth();
        if (depth(level, pos) < need) {
            return Component.translatable("block.reikosfarming.shellfish_raft.too_shallow", need);
        }
        int percent = state.getValue(STAGE) * 100 / RIPE;
        MutableComponent status = Component.translatable("block.reikosfarming.shellfish_raft.growing", kindName(kind), percent);
        double climate = Shellfish.climate(biome, kind);
        if (climate > 1.0) {
            status.append(Component.translatable("block.reikosfarming.shellfish_raft.likes_the_water"));
        } else if (climate < 1.0) {
            status.append(Component.translatable("block.reikosfarming.shellfish_raft.dislikes_the_water"));
        }
        if (isCrowded(level, pos)) {
            status.append(Component.translatable("block.reikosfarming.shellfish_raft.crowded"));
        }
        return status;
    }

    private static Component kindName(RaftKind kind) {
        return Component.translatable("block.reikosfarming.shellfish_raft.kind." + kind.getSerializedName());
    }
}
