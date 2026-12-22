package io.github.reiko45.reikosfarming.cleanup;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.wetland.BirdHomeBlock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Carrion Slab: a flat stone out in the open to put out rotten flesh or raw meat on. Vultures come to it, make it their own, and leave
 * Bone Meal.
 */
public class CarrionSlabBlock extends BirdHomeBlock {
    public static final MapCodec<CarrionSlabBlock> CODEC = simpleCodec(CarrionSlabBlock::new);
    /** How many pieces lie on it. */
    public static final int MAX_MEAT = 4;
    public static final IntegerProperty MEAT = IntegerProperty.create("meat", 0, MAX_MEAT);
    /** How many come, and how many may call it their own. */
    public static final int PARTY = 2;
    public static final int ROOM = 4;
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 7, 16);

    public CarrionSlabBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(MEAT, 0));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(MEAT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Where a vulture stands on the slab at {@code pos}. */
    public static Vec3 perch(BlockPos pos) {
        return new Vec3(pos.getX() + 0.5, pos.getY() + 7.0 / 16.0, pos.getZ() + 0.5);
    }

    public static int meatOn(BlockState state) {
        return state.getOptionalValue(MEAT).orElse(0);
    }

    /** A vulture eats one piece off the slab at {@code pos}. Returns whether there was one. */
    public static boolean takeMeat(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (meatOn(state) == 0) {
            return false;
        }
        level.setBlock(pos, state.setValue(MEAT, meatOn(state) - 1), Block.UPDATE_ALL);
        return true;
    }

    public static List<VultureEntity> residents(ServerLevel level, BlockPos pos) {
        return residents(level, pos, VultureEntity.class);
    }

    public static boolean hasRoom(ServerLevel level, BlockPos pos) {
        return residents(level, pos).stream().filter(bird -> !bird.isBaby()).count() < ROOM;
    }

    /** Whether vultures might come to it: there's meat on it, out where they can see it from above, and it isn't freezing. */
    public static boolean isGoodSpot(ServerLevel level, BlockPos pos) {
        return meatOn(level.getBlockState(pos)) > 0 && level.canSeeSky(pos.above()) && isWarmEnough(level, pos);
    }

    private static boolean isWarmEnough(ServerLevel level, BlockPos pos) {
        return level.getBiome(pos).value().getBaseTemperature() >= 0.2F;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(CleanupCrew.CARRION) || meatOn(state) >= MAX_MEAT) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (!level.isClientSide()) {
            stack.consume(1, player);
            level.setBlock(pos, state.setValue(MEAT, meatOn(state) + 1), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 0.6F, 0.8F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return meatOn(state);
    }

    @Override
    public Component statusOf(ServerLevel level, BlockPos pos) {
        int birds = residents(level, pos).size();
        int meat = meatOn(level.getBlockState(pos));
        if (birds > 0) {
            return Component.translatable("block.reikosfarming.carrion_slab.lived_in", birds, meat, MAX_MEAT);
        }
        return !level.canSeeSky(pos.above()) ? Component.translatable("block.reikosfarming.carrion_slab.covered")
                : !isWarmEnough(level, pos) ? Component.translatable("block.reikosfarming.carrion_slab.too_cold")
                : meat == 0 ? Component.translatable("block.reikosfarming.carrion_slab.bare")
                : Component.translatable("block.reikosfarming.carrion_slab.waiting", meat, MAX_MEAT);
    }
}
