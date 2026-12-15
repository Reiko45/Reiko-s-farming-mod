package io.github.reiko45.reikosfarming.tractor;

import com.reiko.cars.car.CarEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A disc Mower on a Farm Tractor: a long cutter bar of spinning knife discs under a red hood with a rubber curtain, on two
 * small wheels. Lowered (the discs running), it cuts the grass and ferns it passes over (anything in
 * {@code reikosfarming:mower_cuts}), five rows at a time, seven with a Wing Kit, and lays each one down where it stood as a
 * fresh {@link HayRowBlock row of hay} to dry: a tuft of grass makes a row of one cutting, a tall one a row of two.
 *
 * <p>It doesn't bale anything: the rows dry where they lie, faster once the {@link TedderEntity Tedder} has turned them, and
 * the {@link BalerEntity Hay Baler} picks them up once they're dry. It never touches crops or flowers.
 */
public class MowerEntity extends AttachmentEntity {
    /** Half the width of the strip it mows: five rows. */
    public static final double MOW_HALF_WIDTH = 2.0;
    /** Half the width of the strip it mows with the Wing Kit's extra cutter bar: seven rows. */
    public static final double WINGED_MOW_HALF_WIDTH = 3.0;
    /** How fast the discs turn once they're up to speed, in radians a tick. */
    public static final float DISC_SPEED = 1.1F;
    private static final float DISC_SPIN_UP = 0.08F;

    /** How far the discs have turned, on the client, in radians, and how fast they're turning. */
    private float discs;
    private float discsO;
    private float discSpeed;

    public MowerEntity(EntityType<? extends MowerEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public Item item() {
        return HayMaking.MOWER.get();
    }

    /** Five rows, or seven with the wings' cutter bars. */
    @Override
    public double halfWidth() {
        return hasWings() ? WINGED_MOW_HALF_WIDTH : MOW_HALF_WIDTH;
    }

    @Override
    protected SoundEvent workSound() {
        return SoundEvents.SHEEP_SHEAR;
    }

    @Override
    protected Component loweredMessage() {
        return Component.translatable("attachment.reikosfarming.mower.lowered", rows());
    }

    /** Its wheels are four pixels in radius. */
    @Override
    public float spinPerBlock() {
        return 16.0F / 4.0F;
    }

    /** On the back of the drawbar's frame, over the wheels. */
    @Override
    public double rearHitch() {
        return 14.0 / 16.0;
    }

    /** How far the discs have turned, in radians, for drawing them. */
    public float discs(float partialTick) {
        return Mth.lerp(partialTick, discsO, discs);
    }

    /** Cuts the grass or fern standing on {@code ground} and lays it down there as a fresh row of hay. */
    @Override
    protected boolean work(ServerLevel level, BlockPos ground, Player driver) {
        BlockPos plant = ground.above();
        BlockState state = level.getBlockState(plant);
        if (!state.is(HayMaking.MOWER_CUTS)) {
            return false;
        }
        boolean tall = state.getBlock() instanceof DoublePlantBlock;
        BlockPos bottom = plant;
        if (tall && state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER) {
            bottom = plant.below();
        }
        if (!mayChange(level, bottom, driver)) {
            return false;
        }
        mow(level, bottom, level.getBlockState(bottom), tall ? 2 : 1, driver);
        return true;
    }

    /**
     * Cuts down the plant at {@code pos} (both halves of a tall one) and leaves a fresh row of {@code cuttings} in its place, if
     * the ground there will hold one.
     */
    static void mow(ServerLevel level, BlockPos pos, BlockState plant, int cuttings, @Nullable Player driver) {
        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(plant));
        BlockState row = HayMaking.HAY_ROW.get().fresh(cuttings);
        // Taking away the lower half takes the upper half with it, without dropping anything.
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        if (row.canSurvive(level, pos)) {
            level.setBlock(pos, row, Block.UPDATE_ALL);
        }
        level.gameEvent(GameEvent.BLOCK_DESTROY, pos, GameEvent.Context.of(driver, plant));
    }

    // --- The discs, on the client

    @Override
    protected void clientTick(@Nullable CarEntity tractor, Vec3 before) {
        super.clientTick(tractor, before);
        discsO = discs;
        boolean running = tractor != null && isLowered() && tractor.getControllingPassenger() != null;
        discSpeed = Mth.approach(discSpeed, running ? DISC_SPEED : 0.0F, DISC_SPIN_UP);
        discs += discSpeed;
        if (discs > Mth.TWO_PI * 64.0F) {
            discs -= Mth.TWO_PI * 64.0F;
            discsO -= Mth.TWO_PI * 64.0F;
        }
    }
}
