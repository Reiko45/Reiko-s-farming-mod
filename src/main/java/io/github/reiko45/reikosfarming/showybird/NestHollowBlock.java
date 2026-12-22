package io.github.reiko45.reikosfarming.showybird;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.wetland.BirdHomeBlock;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Nest Hollow: a length of old log with a hole in its side, put up two blocks or more off the ground. A pair of hornbills, cockatoos or
 * kookaburras moves in, whichever live where it is.
 *
 * <p>A hen hornbill shuts herself in with her egg behind a wall of mud ({@link #SEALED}), with a slit just wide enough for her bill. Her
 * mate brings her fruit, and so can you: hand it in through the slit. See {@link NestHollowBlockEntity}.
 */
public class NestHollowBlock extends BirdHomeBlock implements EntityBlock {
    public static final MapCodec<NestHollowBlock> CODEC = simpleCodec(NestHollowBlock::new);
    /** Whether a hen hornbill has walled herself in. */
    public static final BooleanProperty SEALED = BooleanProperty.create("sealed");
    /** How many grown birds live in one. */
    public static final int PAIR = 2;
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 16, 15);

    public NestHollowBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(SEALED, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(SEALED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Where a bird sits on the hollow at {@code pos}: on top of it. */
    public static Vec3 perch(BlockPos pos) {
        return new Vec3(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
    }

    /** The middle of the hole in its side. */
    public static Vec3 hole(BlockState state, BlockPos pos) {
        return Vec3.atCenterOf(pos).relative(state.getValue(FACING), 0.75);
    }

    /** Whoever lives in the hollow at {@code pos} and isn't shut in. */
    public static List<HollowBird> residents(ServerLevel level, BlockPos pos) {
        return residents(level, pos, HollowBird.class);
    }

    @Nullable
    public static NestHollowBlockEntity at(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof NestHollowBlockEntity hollow ? hollow : null;
    }

    /** Whether {@code bird} could move in: it's empty, or there's just one of its own sort in it. */
    public static boolean hasRoomFor(ServerLevel level, BlockPos pos, HollowBird bird) {
        if (level.getBlockState(pos).getOptionalValue(SEALED).orElse(true)) {
            return false;
        }
        List<HollowBird> there = residents(level, pos).stream().filter(other -> !other.isBaby() && other != bird).toList();
        return there.size() < PAIR && there.stream().allMatch(other -> other.getType() == bird.getType());
    }

    /** Whether it's up off the ground: the two blocks under it, or in front of those, are open. */
    public static boolean isHigh(BlockGetter level, BlockPos pos) {
        Direction front = level.getBlockState(pos).getOptionalValue(FACING).orElse(Direction.NORTH);
        BlockPos before = pos.relative(front);
        for (int down = 0; down <= 2; down++) {
            if (!level.getBlockState(before.below(down)).getCollisionShape(level, before.below(down)).isEmpty()) {
                return false;
            }
        }
        return level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!state.getValue(SEALED) || !stack.is(ShowyBirds.HORNBILL_FOOD)) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        NestHollowBlockEntity hollow = at(level, pos);
        if (hollow != null && level instanceof ServerLevel server) {
            if (hollow.wantsFood()) {
                hollow.feed(server, stack, player);
                stack.consume(1, player);
            }
            player.displayClientMessage(statusOf(server, pos), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public Component statusOf(ServerLevel level, BlockPos pos) {
        NestHollowBlockEntity hollow = at(level, pos);
        if (hollow != null && hollow.isSealed()) {
            return hollow.wantsFood() ? Component.translatable("block.reikosfarming.nest_hollow.sealed", hollow.meals(), ShowyBirds.hornbillBroodMeals())
                    : Component.translatable("block.reikosfarming.nest_hollow.hatching");
        }
        List<HollowBird> birds = residents(level, pos);
        if (!birds.isEmpty()) {
            return Component.translatable("block.reikosfarming.nest_hollow.lived_in", birds.size(), birds.getFirst().getType().getDescription());
        }
        return Component.translatable("block.reikosfarming.nest_hollow." + (!isHigh(level, pos) ? "too_low" : ShowyBirds.hollowGuests(level, pos).isEmpty() ? "too_cold" : "empty"));
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server) {
            NestHollowBlockEntity hollow = at(level, pos);
            if (hollow != null) {
                hollow.letOut(server, state);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NestHollowBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() || !state.getValue(SEALED) || type != ShowyBirds.NEST_HOLLOW_BLOCK_ENTITY.get() ? null
                : (world, pos, now, hollow) -> ((NestHollowBlockEntity) hollow).tick((ServerLevel) world, now);
    }
}
