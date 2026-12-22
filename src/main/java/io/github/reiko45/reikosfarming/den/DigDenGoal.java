package io.github.reiko45.reikosfarming.den;

import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.neoforged.neoforge.event.EventHooks;

/**
 * An animal with no den moving into one nearby, or digging one of its own: it picks a spot, goes there and digs till there's a
 * den, then lives in it.
 */
public abstract class DigDenGoal<T extends Animal & DenDweller> extends Goal {
    /** How long it digs, in ticks. */
    public static final int DIG_TIME = 80;
    /** How often it looks round, in ticks. */
    private static final int LOOK_INTERVAL = 60;

    protected final T animal;
    @Nullable
    private BlockPos spot;
    private int ticks;
    private int digging;
    private int cooldown;
    private boolean done;

    protected DigDenGoal(T animal) {
        this.animal = animal;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        cooldown = 20 + animal.getRandom().nextInt(LOOK_INTERVAL);
    }

    /** Whether it wants a new den dug now (it has none, or the town's to grow). */
    protected abstract boolean wantsToDig(ServerLevel level);

    /** A den nearby with room for it, or null. */
    @Nullable
    protected abstract DenBlockEntity findDen(ServerLevel level);

    /** Somewhere to dig, or null. */
    @Nullable
    protected abstract BlockPos findSpot(ServerLevel level);

    /** Whether a den can still be dug at {@code pos}. */
    protected abstract boolean isSpot(ServerLevel level, BlockPos pos);

    /** The den it digs. */
    protected abstract BlockState newDen();

    protected abstract SoundEvent digSound();

    /** It starts or stops digging (for its looks). */
    protected abstract void setDigging(boolean digging);

    /** It has dug {@code den}. By default it lives there from now on. */
    protected void dug(ServerLevel level, DenBlockEntity den) {
        den.settle(animal);
    }

    @Override
    public boolean canUse() {
        if (cooldown > 0) {
            cooldown--;
            return false;
        }
        cooldown = LOOK_INTERVAL + animal.getRandom().nextInt(LOOK_INTERVAL);
        if (!(animal.level() instanceof ServerLevel level) || animal.isInLove() || animal.isLeashed() || animal.isPassenger()) {
            return false;
        }
        if (animal.den() == null) {
            DenBlockEntity den = findDen(level);
            if (den != null && den.settle(animal)) {
                return false;
            }
        }
        if (animal.isBaby() || !animal.onGround() || !wantsToDig(level) || !EventHooks.canEntityGrief(level, animal)) {
            return false;
        }
        spot = findSpot(level);
        if (spot != null) {
            // Not over a fence or behind a wall: it would stand there wanting it.
            Path path = animal.getNavigation().createPath(spot, 0);
            if (path == null || !path.canReach()) {
                spot = null;
                cooldown = 20;
            }
        }
        return spot != null;
    }

    @Override
    public boolean canContinueToUse() {
        return !done && spot != null && ticks < 600 && animal.level() instanceof ServerLevel level && isSpot(level, spot);
    }

    @Override
    public void start() {
        ticks = 0;
        digging = 0;
        done = false;
        walk();
    }

    @Override
    public void stop() {
        setDigging(false);
        animal.getNavigation().stop();
        spot = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    private void walk() {
        if (spot != null) {
            animal.getNavigation().moveTo(animal.getNavigation().createPath(spot, 0), 1.0);
        }
    }

    @Override
    public void tick() {
        if (spot == null || !(animal.level() instanceof ServerLevel level)) {
            return;
        }
        ticks++;
        double dx = spot.getX() + 0.5 - animal.getX();
        double dz = spot.getZ() + 0.5 - animal.getZ();
        double away = Mth.square(dx) + Mth.square(dz);
        animal.getLookControl().setLookAt(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5);
        if (digging == 0 && !(away < 0.8 || animal.getNavigation().isDone() && away < 2.6)) {
            if (ticks % 10 == 0 || animal.getNavigation().isDone()) {
                walk();
            }
            return;
        }
        if (digging++ == 0) {
            animal.getNavigation().stop();
            setDigging(true);
        }
        if (digging % 12 == 1) {
            animal.playSound(digSound(), 0.8F, animal.getVoicePitch());
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(spot.below())), spot.getX() + 0.5,
                    spot.getY() + 0.1, spot.getZ() + 0.5, 8, 0.2, 0.05, 0.2, 0.1);
        }
        if (digging >= DIG_TIME) {
            done = true;
            level.destroyBlock(spot, false, animal);
            level.setBlock(spot, newDen(), Block.UPDATE_ALL);
            if (level.getBlockEntity(spot) instanceof DenBlockEntity den) {
                dug(level, den);
            }
        }
    }
}
