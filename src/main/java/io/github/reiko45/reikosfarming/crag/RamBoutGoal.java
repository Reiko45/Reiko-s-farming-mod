package io.github.reiko45.reikosfarming.crag;

import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Two bighorn rams settling which is the better: they draw off from one another, turn, rear up, charge and crack their horns
 * together, two to four times over, till one's had enough. It does neither any harm, but now and then
 * ({@code bighornHornChance}) a clash knocks the worn tip off a horn.
 *
 * <p>Each of the two runs this goal; the one that picked the fight ({@link Bout#first}) keeps the time for both.
 */
public class RamBoutGoal extends Goal {
    /** How far off a ram looks for another to take on. */
    public static final double RIVAL_RANGE = 14.0;
    /** How far they draw off before each charge, from the middle, in blocks. */
    private static final double RUN_UP = 3.5;
    /** How near they are when they crack heads. */
    private static final double CLASH_REACH = 1.9;
    private static final int CHANCE = 400;
    private static final int DRAW_TIME = 70;
    private static final int GLARE_TIME = 24;
    private static final int REAR_TIME = 12;
    private static final int CHARGE_TIME = 40;
    private static final int RECOIL_TIME = 16;

    /** A bout between two rams. */
    static final class Bout {
        final BighornEntity first;
        final BighornEntity second;
        final Vec3 middle;
        final Vec3 line;
        int clashesLeft;
        BighornEntity.Action phase = BighornEntity.Action.DRAWING_OFF;
        int ticks;
        boolean over;

        Bout(BighornEntity first, BighornEntity second, int clashes) {
            this.first = first;
            this.second = second;
            this.clashesLeft = clashes;
            this.middle = first.position().add(second.position()).scale(0.5);
            Vec3 along = second.position().subtract(first.position()).multiply(1.0, 0.0, 1.0);
            this.line = along.lengthSqr() < 0.01 ? new Vec3(1.0, 0.0, 0.0) : along.normalize();
        }

        /** Where {@code ram} draws off to. */
        Vec3 corner(BighornEntity ram) {
            return middle.add(line.scale(ram == first ? -RUN_UP : RUN_UP));
        }

        BighornEntity rivalOf(BighornEntity ram) {
            return ram == first ? second : first;
        }

        void next(BighornEntity.Action phase) {
            this.phase = phase;
            ticks = 0;
        }
    }

    private final BighornEntity ram;

    public RamBoutGoal(BighornEntity ram) {
        this.ram = ram;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (ram.bout != null && ram.bout.over) {
            ram.bout = null; // called off before it got going
        }
        if (ram.bout != null) {
            return true;
        }
        if (ram.getRandom().nextInt(reducedTickDelay(CHANCE)) != 0 || !ram.isUpForIt()) {
            return false;
        }
        BighornEntity rival = findRival();
        if (rival == null) {
            return false;
        }
        begin(ram, rival);
        return true;
    }

    @Nullable
    private BighornEntity findRival() {
        List<BighornEntity> rivals = ram.level().getEntitiesOfClass(BighornEntity.class, ram.getBoundingBox().inflate(RIVAL_RANGE, 3.0, RIVAL_RANGE),
                other -> other != ram && other.isUpForIt() && ram.hasLineOfSight(other));
        return rivals.isEmpty() ? null : rivals.get(ram.getRandom().nextInt(rivals.size()));
    }

    /** {@code first} takes on {@code second}. */
    public static void begin(BighornEntity first, BighornEntity second) {
        Bout bout = new Bout(first, second, 2 + first.getRandom().nextInt(3));
        first.bout = bout;
        second.bout = bout;
    }

    @Override
    public boolean canContinueToUse() {
        Bout bout = ram.bout;
        return bout != null && !bout.over && bout.rivalOf(ram).bout == bout && bout.rivalOf(ram).canFight() && ram.canFight();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void stop() {
        if (ram.bout != null) {
            ram.bout.over = true;
            ram.bout = null;
        }
        ram.setAction(BighornEntity.Action.NONE);
        ram.foughtToday();
        ram.getNavigation().stop();
    }

    @Override
    public void tick() {
        Bout bout = ram.bout;
        if (bout == null || !(ram.level() instanceof ServerLevel level)) {
            return;
        }
        BighornEntity rival = bout.rivalOf(ram);
        if (ram == bout.first) {
            bout.ticks++;
            advance(level, bout);
        }
        ram.setAction(bout.phase);
        switch (bout.phase) {
            case DRAWING_OFF -> {
                Vec3 corner = bout.corner(ram);
                if (bout.ticks % 10 == 1) {
                    ram.getNavigation().moveTo(corner.x, corner.y, corner.z, 1.0);
                }
            }
            case CHARGING -> {
                ram.getLookControl().setLookAt(rival, 60.0F, 30.0F);
                ram.getNavigation().stop();
                ram.getMoveControl().setWantedPosition(rival.getX(), rival.getY(), rival.getZ(), 2.0);
            }
            default -> {
                ram.getNavigation().stop();
                ram.getLookControl().setLookAt(rival, 60.0F, 30.0F);
                Vec3 to = rival.position().subtract(ram.position());
                float yaw = (float) (Math.atan2(to.z, to.x) * 180.0 / Math.PI) - 90.0F;
                ram.setYRot(Mth.approachDegrees(ram.getYRot(), yaw, 15.0F));
                ram.yBodyRot = ram.getYRot();
            }
        }
    }

    private void advance(ServerLevel level, Bout bout) {
        switch (bout.phase) {
            case DRAWING_OFF -> {
                boolean set = bout.first.position().distanceToSqr(bout.corner(bout.first)) < 1.5
                        && bout.second.position().distanceToSqr(bout.corner(bout.second)) < 1.5;
                if (set && bout.ticks > 10 || bout.ticks > DRAW_TIME) {
                    bout.next(BighornEntity.Action.GLARING);
                }
            }
            case GLARING -> {
                if (bout.ticks > GLARE_TIME) {
                    bout.next(BighornEntity.Action.REARING);
                    bout.first.playSound(CragAnimals.BIGHORN_SNORT.get(), 1.0F, bout.first.getVoicePitch());
                }
            }
            case REARING -> {
                if (bout.ticks > REAR_TIME) {
                    bout.next(BighornEntity.Action.CHARGING);
                }
            }
            case CHARGING -> {
                double reach = CLASH_REACH * CLASH_REACH;
                if (bout.first.distanceToSqr(bout.second) <= reach) {
                    clash(level, bout);
                } else if (bout.ticks > CHARGE_TIME) {
                    bout.over = true; // something's in the way: they think better of it
                }
            }
            default -> {
                if (bout.ticks > RECOIL_TIME) {
                    if (bout.clashesLeft <= 0) {
                        bout.over = true;
                    } else {
                        bout.next(BighornEntity.Action.DRAWING_OFF);
                    }
                }
            }
        }
    }

    /** The crack of horn on horn, heard all over the mountain. */
    private void clash(ServerLevel level, Bout bout) {
        bout.clashesLeft--;
        bout.next(BighornEntity.Action.RECOILING);
        Vec3 between = bout.first.getEyePosition().add(bout.second.getEyePosition()).scale(0.5);
        level.playSound(null, between.x, between.y, between.z, CragAnimals.BIGHORN_CLASH.get(), bout.first.getSoundSource(), 3.0F,
                0.92F + level.random.nextFloat() * 0.16F);
        level.sendParticles(ParticleTypes.CRIT, between.x, between.y, between.z, 12, 0.2, 0.2, 0.2, 0.3);
        for (BighornEntity one : List.of(bout.first, bout.second)) {
            one.countClash();
            Vec3 back = one.position().subtract(bout.rivalOf(one).position()).multiply(1.0, 0.0, 1.0).normalize().scale(0.35);
            one.setDeltaMovement(back.x, 0.12, back.z);
            one.hasImpulse = true;
            if (!one.isBroomed() && level.random.nextDouble() < CragAnimals.hornChance()) {
                one.breakTip();
                one.spawnAtLocation(new ItemStack(CragAnimals.BIGHORN_HORN.get()), 1.0F);
            }
        }
    }
}
