package io.github.reiko45.reikosfarming.shorebird;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A Puffin Burrow: a grassy bank with a hole dug in it. A pair of puffins comes to live in one on the coast (see {@link Shorebirds}).
 *
 * <p>Every morning, birds being birds, some of the grass and crops round it come on ({@code puffinGreenChance}); and now and then the
 * pair has an egg ({@code puffinEggChance}), which hatches the morning after.
 */
public class PuffinBurrowBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<PuffinBurrowBlock> CODEC = simpleCodec(PuffinBurrowBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** Whether there's an egg down there. */
    public static final BooleanProperty EGG = BooleanProperty.create("egg");
    /** How many grown puffins live in one: a pair. */
    public static final int MAX_PUFFINS = 2;
    /** How far round it things grow, in blocks, and how many a morning at most. */
    public static final int GREEN_REACH = 4;
    public static final int GREENS = 3;
    /** How many puffins there can be round a burrow before there are no more eggs. */
    public static final int CROWD = 6;

    public PuffinBurrowBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(EGG, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, EGG);
    }

    /** Its hole faces whoever sets it down. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    /** Where a puffin stands at the burrow at {@code pos}: just outside, one to each side of the hole. */
    public static Vec3 door(BlockPos pos, BlockState state, int side) {
        Direction facing = state.getValue(FACING);
        Direction right = facing.getClockWise();
        double across = side == 0 ? -0.3 : 0.3;
        return Vec3.atBottomCenterOf(pos).add(facing.getStepX() * 0.95 + right.getStepX() * across, 0.0, facing.getStepZ() * 0.95 + right.getStepZ() * across);
    }

    // --- Who lives there

    /** The grown puffins that live in the burrow at {@code pos}. */
    public static List<PuffinEntity> residents(ServerLevel level, BlockPos pos) {
        return level.getEntitiesOfClass(PuffinEntity.class, new AABB(pos).inflate(ShoreBird.RANGE + 20.0), bird -> bird.isAlive() && pos.equals(bird.getHome()));
    }

    /** {@code puffin} makes its home in the burrow at {@code pos}, if there's room. Returns whether it did. */
    public static boolean takeIn(ServerLevel level, BlockPos pos, PuffinEntity puffin) {
        if (residents(level, pos).size() >= MAX_PUFFINS) {
            return false;
        }
        puffin.setHome(pos);
        return true;
    }

    /** Whether wild puffins might come to it: it's on the coast, with the water close by and room at the door. */
    public static boolean isGoodSpot(ServerLevel level, BlockPos pos) {
        return level.getBiome(pos).is(Shores.COASTS) && Shores.openWaterNear(level, pos, 12, 8) >= 12;
    }

    // --- Mornings

    /** The morning at the burrow at {@code pos}: yesterday's egg hatches, or there may be a new one, and the grass round it comes on. */
    public static void morning(ServerLevel level, BlockPos pos, RandomSource random) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof PuffinBurrowBlock)) {
            return;
        }
        List<PuffinEntity> pair = residents(level, pos);
        if (pair.isEmpty()) {
            return;
        }
        green(level, pos, random);
        if (state.getValue(EGG)) {
            hatch(level, pos, state, pair.get(random.nextInt(pair.size())).getKind());
        } else if (pair.size() >= MAX_PUFFINS && random.nextDouble() < Shorebirds.puffinEggChance()
                && level.getEntitiesOfClass(PuffinEntity.class, new AABB(pos).inflate(16.0)).size() < CROWD) {
            level.setBlockAndUpdate(pos, state.setValue(EGG, true));
        }
    }

    /** The egg hatches: a puffling waddles out. Returns it. */
    @Nullable
    public static PuffinEntity hatch(ServerLevel level, BlockPos pos, BlockState state, PuffinEntity.Kind kind) {
        level.setBlockAndUpdate(pos, state.setValue(EGG, false));
        PuffinEntity puffling = PuffinEntity.puffling(level, kind);
        if (puffling != null) {
            Vec3 door = door(pos, state, 0);
            puffling.setBaby(true);
            puffling.moveTo(door.x, door.y, door.z, state.getValue(FACING).toYRot(), 0.0F);
            level.addFreshEntity(puffling);
            level.playSound(null, pos, Shorebirds.CHICK.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
        return puffling;
    }

    /** What the birds leave does the ground good: some of the crops and grass round {@code pos} grow. Returns how many did. */
    public static int green(ServerLevel level, BlockPos pos, RandomSource random) {
        int grown = 0;
        for (int tries = 0; tries < 24 && grown < GREENS; tries++) {
            BlockPos at = pos.offset(random.nextInt(GREEN_REACH * 2 + 1) - GREEN_REACH, random.nextInt(3) - 1, random.nextInt(GREEN_REACH * 2 + 1) - GREEN_REACH);
            BlockState state = level.getBlockState(at);
            if (level.isLoaded(at) && state.getBlock() instanceof BonemealableBlock plant && plant.isValidBonemealTarget(level, at, state)) {
                if (random.nextDouble() < Shorebirds.puffinGreenChance()) {
                    plant.performBonemeal(level, random, at, state);
                    level.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.getX() + 0.5, at.getY() + 0.8, at.getZ() + 0.5, 5, 0.3, 0.2, 0.3, 0.0);
                    grown++;
                }
            }
        }
        return grown;
    }

    // --- Looking in

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            player.displayClientMessage(status(server, pos), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What it says when it's looked into: who lives there and whether there's an egg, or why no one does. */
    public static Component status(ServerLevel level, BlockPos pos) {
        int puffins = residents(level, pos).size();
        if (puffins > 0) {
            return Component.translatable("block.reikosfarming.puffin_burrow." + (level.getBlockState(pos).getValue(EGG) ? "egg" : "lived_in"), puffins);
        }
        return Component.translatable("block.reikosfarming.puffin_burrow." + (isGoodSpot(level, pos) ? "empty" : "inland"));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.puffin_burrow.hint").withStyle(ChatFormatting.GRAY));
    }
}
