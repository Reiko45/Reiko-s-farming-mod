package io.github.reiko45.reikosfarming.greywater;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.drinks.Drinks;
import io.github.reiko45.reikosfarming.knitting.ColdWeather;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Wash Tub: a galvanized tin tub, the old farmhouse bath. Fill it (a bucketful, from a bucket or pipes) and right-click it with
 * an empty hand to take a bath: it washes off a hangover and does you a little good, and over a fire (a campfire under it, say)
 * it's a hot bath that thaws the frost and keeps you warm. Then the bathwater runs out of the drain as greywater. Dyed things
 * wash in it too, like at a sink.
 */
public class WashTubBlock extends WashingBlock {
    public static final MapCodec<WashTubBlock> CODEC = simpleCodec(WashTubBlock::new);
    public static final int MAX_LEVEL = 4;
    /** How full the tub looks, in quarters. */
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, MAX_LEVEL);
    /** Ticks of Regeneration a bath gives. */
    public static final int BATH_REGENERATION_TICKS = 100;

    private static final VoxelShape SHAPE = Shapes.join(box(1, 0, 1, 15, 9, 15), box(2, 1, 2, 14, 9, 14), BooleanOp.ONLY_FIRST);

    public WashTubBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LEVEL, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(LEVEL);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return box(1, 0, 1, 15, 9, 15);
    }

    /** Takes a bath, if the tub is full; the bathwater then drains away as greywater. */
    @Override
    protected void use(Level level, BlockPos pos, Player player, WashingBlockEntity tub) {
        if (tub.getWater() < WashingBlockEntity.CAPACITY) {
            player.displayClientMessage(Component.translatable(key() + "needs_water", tub.getWater(), WashingBlockEntity.CAPACITY), true);
            return;
        }
        boolean hot = isHeated(level, pos);
        tub.wash(WashingBlockEntity.CAPACITY);
        bathe(player, hot);
        splash(level, pos);
        player.displayClientMessage(Component.translatable(key() + (hot ? "hot_bath" : "bath")), true);
    }

    /**
     * What a bath does for {@code player}: washes off a hangover and the flames, and gives a little Regeneration; a {@code hot}
     * one also thaws the frost and keeps them warm for {@code warmthTime}, like a hot drink.
     */
    public static void bathe(Player player, boolean hot) {
        player.removeEffect(Drinks.HANGOVER);
        player.clearFire();
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, BATH_REGENERATION_TICKS, 0));
        if (hot) {
            player.setTicksFrozen(0);
            player.addEffect(new MobEffectInstance(Knitting.WARMTH, Config.WARMTH_TIME.get(), 0));
        }
    }

    /** Whether a fire is burning under the tub at {@code pos}, or right beside it, to heat the bath. */
    public static boolean isHeated(Level level, BlockPos pos) {
        if (ColdWeather.isBurning(level.getBlockState(pos.below()))) {
            return true;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (ColdWeather.isBurning(level.getBlockState(pos.relative(side)))) {
                return true;
            }
        }
        return false;
    }

    /** A full tub over a fire steams. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(LEVEL) < MAX_LEVEL || random.nextInt(4) != 0 || !isHeated(level, pos)) {
            return;
        }
        level.addParticle(ParticleTypes.CLOUD, pos.getX() + 0.25 + random.nextDouble() * 0.5, pos.getY() + 0.65,
                pos.getZ() + 0.25 + random.nextDouble() * 0.5, 0.0, 0.03, 0.0);
    }
}
