package io.github.reiko45.reikosfarming.crawly;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.MobSpawnType;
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
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Flat Stone: you can't leave one lying without having a look under it. Turned over, there may be crickets, or worms, or a
 * {@link ScorpionEntity scorpion}. Put it back, and before long something else has moved in ({@code flatStoneRestockChance}).
 */
public class FlatStoneBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<FlatStoneBlock> CODEC = simpleCodec(FlatStoneBlock::new);
    /** Whether it's leaning up on its edge. */
    public static final BooleanProperty TURNED = BooleanProperty.create("turned");
    /** Whether there's something under it that hasn't been seen yet. */
    public static final BooleanProperty STOCKED = BooleanProperty.create("stocked");
    private static final VoxelShape LYING = Block.box(1, 0, 1, 15, 5, 15);

    public FlatStoneBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(TURNED, false).setValue(STOCKED, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, TURNED, STOCKED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    /** Whether {@code state} is one a scorpion can lie up under. */
    public static boolean isShelter(BlockState state) {
        return state.getBlock() instanceof FlatStoneBlock && !state.getValue(TURNED);
    }

    /** Leaning up on its edge, at the back of where it lay. */
    private static VoxelShape turned(Direction facing) {
        return switch (facing) {
            case SOUTH -> Block.box(1, 0, 1, 15, 13, 6);
            case WEST -> Block.box(10, 0, 1, 15, 13, 15);
            case EAST -> Block.box(1, 0, 1, 6, 13, 15);
            default -> Block.box(1, 0, 10, 15, 13, 15);
        };
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(TURNED) ? turned(state.getValue(FACING)) : LYING;
    }

    /** A crawly gets in under it. */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return context instanceof net.minecraft.world.phys.shapes.EntityCollisionContext who && who.getEntity() instanceof ScorpionEntity ? Shapes.empty()
                : super.getCollisionShape(state, level, pos, context);
    }

    @Override
    protected boolean isPathfindable(BlockState state, net.minecraft.world.level.pathfinder.PathComputationType type) {
        return true;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState beside, LevelAccessor level, BlockPos pos, BlockPos besidePos) {
        return side == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : super.updateShape(state, side, beside, level, pos, besidePos);
    }

    /** Over it goes, or back. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel here) {
            turn(here, pos, state);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Turns it over, and brings to light whatever's under it; or lays it back down. Returns the scorpion that was there, or null. */
    @Nullable
    public static ScorpionEntity turn(ServerLevel level, BlockPos pos, BlockState state) {
        level.playSound(null, pos, Crawlies.STONE_TURN.get(), SoundSource.BLOCKS, 0.8F, 0.9F + level.getRandom().nextFloat() * 0.2F);
        if (state.getValue(TURNED)) {
            level.setBlock(pos, state.setValue(TURNED, false), Block.UPDATE_ALL);
            return null;
        }
        level.setBlock(pos, state.setValue(TURNED, true).setValue(STOCKED, false), Block.UPDATE_ALL);
        List<ScorpionEntity> home = level.getEntitiesOfClass(ScorpionEntity.class, new AABB(pos), ScorpionEntity::isSheltered);
        for (ScorpionEntity scorpion : home) {
            scorpion.setSheltered(false);
        }
        if (!home.isEmpty()) {
            return home.get(0);
        }
        if (!state.getValue(STOCKED)) {
            return null;
        }
        if (level.getBiome(pos).is(Crawlies.SCORPIONS_SPAWN_IN) && level.getRandom().nextDouble() < Crawlies.stoneScorpionChance()) {
            ScorpionEntity scorpion = Crawlies.SCORPION.get().create(level);
            if (scorpion != null) {
                scorpion.moveTo(pos.getX() + 0.5, pos.getY() + 0.05, pos.getZ() + 0.5, state.getValue(FACING).toYRot(), 0.0F);
                scorpion.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
                level.addFreshEntity(scorpion);
                return scorpion;
            }
        }
        level.getServer().reloadableRegistries().getLootTable(Crawlies.FLAT_STONE_LOOT).getRandomItems(new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos)).create(LootContextParamSets.CHEST)).forEach(found -> Block.popResource(level, pos, found));
        return null;
    }

    /** Left lying, something moves in. */
    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return !state.getValue(TURNED) && !state.getValue(STOCKED);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextDouble() < Crawlies.stoneRestockChance()) {
            level.setBlock(pos, state.setValue(STOCKED, true), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
