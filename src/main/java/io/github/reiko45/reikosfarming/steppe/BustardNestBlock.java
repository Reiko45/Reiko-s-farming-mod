package io.github.reiko45.reikosfarming.steppe;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Bustard Nest: a scrape in the ground lined with feather grass. A hen makes her own when she wants one; put one out in open grass, and a
 * wild pair may come to it ({@code bustardArrivalChance}). See {@link GreatBustardEntity}.
 */
public class BustardNestBlock extends Block {
    public static final MapCodec<BustardNestBlock> CODEC = simpleCodec(BustardNestBlock::new);
    public static final int MAX_EGGS = 3;
    public static final IntegerProperty EGGS = IntegerProperty.create("eggs", 0, MAX_EGGS);
    /** How many grown bustards live on one: a pair. */
    public static final int PAIR = 2;
    /** How many bustards there can be round a nest before there are no more eggs. */
    public static final int CROWD = 7;
    private static final double HEIGHT = 1.0 / 16.0;
    private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 4.0, 15.0);
    private static final VoxelShape FLOOR = Block.box(1.0, 0.0, 1.0, 15.0, 1.0, 15.0);

    public BustardNestBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(EGGS, 0));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(EGGS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return FLOOR;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    /** Where a hen sits in the nest at {@code pos}. */
    public static Vec3 top(BlockPos pos) {
        return Vec3.atBottomCenterOf(pos).add(0.0, HEIGHT, 0.0);
    }

    /** How many eggs there are in {@code state}: none, if it isn't a nest. */
    public static int eggs(BlockState state) {
        return state.getBlock() instanceof BustardNestBlock ? state.getValue(EGGS) : 0;
    }

    /** The grown bustards that live at the nest at {@code pos}. */
    public static List<GreatBustardEntity> residents(ServerLevel level, BlockPos pos) {
        return level.getEntitiesOfClass(GreatBustardEntity.class, new AABB(pos).inflate(GreatBustardEntity.RANGE + 20.0),
                bustard -> bustard.isAlive() && !bustard.isBaby() && pos.equals(bustard.getHome()));
    }

    /** {@code bustard} makes its home at the nest at {@code pos}, if there's room for one of its kind: a he and a she. Returns whether it did. */
    public static boolean takeIn(ServerLevel level, BlockPos pos, GreatBustardEntity bustard) {
        List<GreatBustardEntity> there = residents(level, pos);
        if (there.size() >= PAIR || there.stream().anyMatch(other -> other.isMale() == bustard.isMale())) {
            return false;
        }
        bustard.setHome(pos);
        return true;
    }

    /** Whether bustards might come to it: it's out in the open, with nothing but grass or fields round it. */
    public static boolean isGoodSpot(ServerLevel level, BlockPos pos) {
        if (!level.canSeeSky(pos)) {
            return false;
        }
        int open = 0;
        for (int x = -4; x <= 4; x += 4) {
            for (int z = -4; z <= 4; z += 4) {
                BlockPos at = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, pos.offset(x, 0, z));
                if (Math.abs(at.getY() - pos.getY()) <= 2 && (level.getBlockState(at.below()).is(BlockTags.DIRT) || level.getBlockState(at.below()).is(Blocks.FARMLAND)
                        || level.getBlockState(at.below()).getBlock() instanceof BustardNestBlock)) {
                    open++;
                }
            }
        }
        return open >= 7;
    }

    /** The whole clutch hatches. Returns how many chicks there are. */
    public static int hatch(ServerLevel level, BlockPos pos, RandomSource random, boolean trusting) {
        BlockState state = level.getBlockState(pos);
        int eggs = eggs(state);
        if (eggs == 0) {
            return 0;
        }
        level.setBlockAndUpdate(pos, state.setValue(EGGS, 0));
        int hatched = 0;
        for (int i = 0; i < eggs; i++) {
            GreatBustardEntity chick = GreatBustardEntity.chick(level, random, trusting);
            if (chick != null) {
                Vec3 top = top(pos);
                chick.setBaby(true);
                chick.moveTo(top.x + (i - 1) * 0.3, top.y, top.z + (i % 2) * 0.25, random.nextFloat() * 360.0F, 0.0F);
                level.addFreshEntity(chick);
                hatched++;
            }
        }
        level.playSound(null, pos, Steppes.BUSTARD_PEEP.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
        return hatched;
    }

    // --- Looking in

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            player.displayClientMessage(status(server, pos), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What it says when it's looked at: who lives there and how many eggs there are, or why no one does. */
    public static Component status(ServerLevel level, BlockPos pos) {
        int bustards = residents(level, pos).size();
        int eggs = eggs(level.getBlockState(pos));
        if (bustards > 0 || eggs > 0) {
            return eggs > 0 ? Component.translatable("block.reikosfarming.bustard_nest.eggs", eggs)
                    : Component.translatable("block.reikosfarming.bustard_nest.lived_on", bustards);
        }
        return Component.translatable("block.reikosfarming.bustard_nest." + (isGoodSpot(level, pos) ? "empty" : "covered"));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.bustard_nest.hint").withStyle(ChatFormatting.GRAY));
    }
}
