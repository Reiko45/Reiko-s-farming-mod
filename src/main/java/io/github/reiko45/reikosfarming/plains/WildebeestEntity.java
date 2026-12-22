package io.github.reiko45.reikosfarming.plains;

import io.github.reiko45.reikosfarming.bear.Bears;
import io.github.reiko45.reikosfarming.savanna.HerdAnimal;
import io.github.reiko45.reikosfarming.savanna.SafariAnimal;
import io.github.reiko45.reikosfarming.savanna.WateringHoles;
import java.util.EnumSet;
import java.util.List;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * A wildebeest: a bearded, high-shouldered, long-faced antelope that never goes anywhere alone.
 *
 * <ul>
 *   <li>When {@value #STAMPEDE} or more of a herd run together it's a stampede ({@code wildebeestStampedes}): people, monsters and
 *       big cats in the way are trampled. Farm animals and the other herds aren't.</li>
 *   <li>Every few days ({@code wildebeestMigrationDays}) a wild herd moves on to another watering hole, if there's one in reach:
 *       in a long line behind the leader ({@link #migrateTo}). The zebras and gazelles that graze with it move there too.</li>
 * </ul>
 */
public class WildebeestEntity extends HerdAnimal {
    public static final List<String> COATS = List.of("blue", "white_bearded", "black");
    public static final float SHY_DISTANCE = 9.0F;
    /** How big a herd grows by itself. */
    public static final int BIG_HERD = 14;
    /** How many have to run together, and how near each other, for a stampede, and what being trampled does. */
    public static final int STAMPEDE = 5;
    public static final double STAMPEDE_RANGE = 16.0;
    public static final float TRAMPLE_DAMAGE = 4.0F;
    /** How far to either side of the way the herd's running one may go, in radians. */
    private static final double STRAIGHT = Math.PI / 8.0;
    /** How fast one has to be going to bowl anyone over, in blocks a tick. */
    private static final double TRAMPLE_SPEED = 0.06;
    /** How far off a new watering hole has to be to be worth the walk, and how far from the old one it's looked for. */
    public static final int MOVE_AT_LEAST = 40;
    private static final int LOOK_OUT = 64;
    private static final int LOOK_ROUND = 20;
    /** How near its new watering hole the walk is over, how close behind each other they walk, and when the leader waits. */
    public static final double ARRIVED = 12.0;
    private static final double IN_LINE = 3.5;
    private static final double STRAGGLER = 18.0;
    /** How far from a herd that's moving on the others that go with it are. */
    private static final double COMPANY = 24.0;

    /** The day it last moved on, and where it's walking to, or null. */
    private long movedDay = Long.MIN_VALUE;
    @Nullable
    private BlockPos pasture;
    private boolean stampeding;

    public WildebeestEntity(EntityType<? extends WildebeestEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void addOwnGoals() {
        super.addOwnGoals();
        goalSelector.addGoal(8, new MigrateGoal());
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    protected TagKey<Item> food() {
        return Plains.WILDEBEEST_FOOD;
    }

    @Override
    protected float shyDistance() {
        return SHY_DISTANCE;
    }

    @Override
    public double warnDistance() {
        return 0.0;
    }

    @Override
    public double guardDistance() {
        return 0.0;
    }

    @Override
    protected boolean charges() {
        return false;
    }

    @Override
    protected double runSpeed() {
        return 1.7;
    }

    @Override
    protected int herdFull() {
        return BIG_HERD;
    }

    // --- Stampedes

    /** Whether it's one of a stampede: {@value #STAMPEDE} or more running close together. */
    public boolean isStampeding() {
        return stampeding;
    }

    private boolean runsWithEnough() {
        return Plains.wildebeestStampede() && isFleeing() && !isBaby()
                && 1 + herd().stream().filter(other -> other.isFleeing() && distanceToSqr(other) <= STAMPEDE_RANGE * STAMPEDE_RANGE).count() >= STAMPEDE;
    }

    /** Whether a stampede goes over {@code one} rather than round them: people, monsters and whatever hunts the herd. */
    public static boolean isTrampled(LivingEntity one) {
        return one.isAlive() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(one)
                && (one instanceof Player || one instanceof Enemy || one instanceof SafariAnimal hunter && hunter.isHunter());
    }

    /** A herd on the run keeps together: they all go the same way, straight away from what frightened them. */
    @Nullable
    @Override
    protected Vec3 wayOut(Vec3 from) {
        List<HerdAnimal> running = herd().stream().filter(other -> other.isFleeing() && distanceToSqr(other) <= STAMPEDE_RANGE * STAMPEDE_RANGE).toList();
        Vec3 middle = running.stream().map(HerdAnimal::position).reduce(position(), Vec3::add).scale(1.0 / (running.size() + 1));
        Vec3 line = middle.subtract(from).multiply(1.0, 0.0, 1.0);
        Vec3 on = line.lengthSqr() < 1.0E-2 ? null
                : DefaultRandomPos.getPosTowards(this, 16, 6, position().add(line.normalize().scale(16.0)), STRAIGHT);
        return on != null ? on : super.wayOut(from);
    }

    private void trample(ServerLevel level) {
        double speed = Mth.length(getX() - xo, getZ() - zo);
        if (speed < TRAMPLE_SPEED) {
            return;
        }
        if (onGround() && tickCount % 3 == 0) {
            BlockState ground = getBlockStateOn();
            if (ground.getRenderShape() != RenderShape.INVISIBLE) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), getX(), getY() + 0.1, getZ(), 6, 0.4, 0.1, 0.4, 0.05);
            }
            level.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.2, getZ(), 1, 0.3, 0.1, 0.3, 0.01);
        }
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.4, 0.0, 0.4),
                WildebeestEntity::isTrampled)) {
            if (one.hurt(damageSources().mobAttack(this), TRAMPLE_DAMAGE)) {
                one.knockback(1.1, getX() - one.getX(), getZ() - one.getZ());
                one.hurtMarked = true;
                if (one instanceof SafariAnimal hunter) {
                    hunter.startle(position(), BOLT_TIME); // it thinks better of it
                }
            }
        }
    }

    // --- Moving on

    /** Where it's walking to, or null if it's staying where it is. */
    @Nullable
    public BlockPos pasture() {
        return pasture;
    }

    /** Another watering hole at least {@value #MOVE_AT_LEAST} blocks from the herd's, in country that's loaded, or null. */
    @Nullable
    public BlockPos findPasture(ServerLevel level) {
        BlockPos home = wateringHole() != null ? wateringHole() : blockPosition();
        int turn = random.nextInt(8);
        for (int i = 0; i < 8; i++) {
            double angle = (turn + i) * Math.PI / 4.0;
            BlockPos spot = home.offset(Mth.floor(Math.cos(angle) * LOOK_OUT), 0, Mth.floor(Math.sin(angle) * LOOK_OUT));
            if (!level.isLoaded(spot)) {
                continue;
            }
            BlockPos hole = WateringHoles.nearest(level, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spot), LOOK_ROUND);
            if (hole != null && hole.distSqr(home) >= MOVE_AT_LEAST * MOVE_AT_LEAST) {
                return hole;
            }
        }
        return null;
    }

    /** The herd sets off for the watering hole at {@code hole}, and the wild animals that graze with it aren't far behind. */
    public void migrateTo(BlockPos hole) {
        call(Plains.WILDEBEEST_GNU.get(), 3.0F);
        setOut(hole);
        for (HerdAnimal other : herd()) {
            if (other instanceof WildebeestEntity wildebeest && !wildebeest.isTrusting()) {
                wildebeest.setOut(hole);
            }
        }
        for (HerdAnimal other : level().getEntitiesOfClass(HerdAnimal.class, getBoundingBox().inflate(COMPANY, 12.0, COMPANY),
                other -> other.getType().is(Plains.GRAZES_WITH_WILDEBEEST) && !other.isTrusting())) {
            other.clearRestriction();
            other.setWateringHole(hole);
        }
    }

    private void setOut(BlockPos hole) {
        movedDay = Bears.dayOf(level());
        pasture = hole.immutable();
        clearRestriction();
        setWateringHole(pasture);
    }

    /** Those of the herd that are on their way, in the order they walk in. */
    private List<WildebeestEntity> line() {
        return Stream.concat(Stream.of(this), herd().stream().filter(WildebeestEntity.class::isInstance).map(WildebeestEntity.class::cast))
                .filter(other -> other.pasture != null)
                .sorted((one, other) -> one == other ? 0 : leads(one, other) ? -1 : 1).toList();
    }

    @Nullable
    @Override
    public SafariAnimal newDay(ServerLevel level) {
        SafariAnimal calf = super.newDay(level);
        long day = Bears.dayOf(level);
        pasture = null; // if it isn't there by now it never will be
        if (movedDay == Long.MIN_VALUE) {
            movedDay = day - random.nextInt(2);
        } else if (Plains.migrationDays() > 0 && day - movedDay >= Plains.migrationDays() && !isTrusting() && !isBaby() && leader() == this) {
            BlockPos next = findPasture(level);
            if (next != null) {
                migrateTo(next);
            }
        }
        return calf;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if ((tickCount + getId()) % 10 == 0) {
            stampeding = runsWithEnough();
        }
        if (stampeding) {
            trample(level);
            if (tickCount % 30 == 0 && leader() == this) {
                playSound(Plains.WILDEBEEST_STAMPEDE.get(), 2.0F, 0.95F + random.nextFloat() * 0.1F);
            }
        }
    }

    // --- The rest

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return Plains.WILDEBEEST_GNU.get();
    }

    /** Never quiet for long. */
    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    @Override
    protected SoundEvent getWarningSound() {
        return Plains.WILDEBEEST_SNORT.get();
    }

    @Override
    protected SoundEvent getAlarmSound() {
        return Plains.WILDEBEEST_SNORT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Plains.WILDEBEEST_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Plains.WILDEBEEST_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.COW_STEP, 0.15F, 0.9F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (movedDay != Long.MIN_VALUE) {
            tag.putLong("MovedDay", movedDay);
        }
        if (pasture != null) {
            tag.put("Pasture", NbtUtils.writeBlockPos(pasture));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        movedDay = tag.contains("MovedDay") ? tag.getLong("MovedDay") : Long.MIN_VALUE;
        pasture = NbtUtils.readBlockPos(tag, "Pasture").orElse(null);
    }

    /** The herd moves on in a long line: each behind the one ahead, and the leader waits for those that fall behind. */
    private final class MigrateGoal extends Goal {
        /** How long the leader waits for stragglers, in looks round. */
        private static final int PATIENCE = 12;

        private int nextStep;
        private int waited;

        MigrateGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return pasture != null && !isTrusting() && !isLeashed() && !isPassenger() && !isFleeing();
        }

        @Override
        public void start() {
            nextStep = 0;
            waited = 0;
        }

        @Override
        public void tick() {
            if (pasture == null || --nextStep > 0) {
                return;
            }
            nextStep = adjustedTickDelay(20);
            Vec3 there = Vec3.atBottomCenterOf(pasture);
            if (distanceToSqr(there) <= ARRIVED * ARRIVED) {
                pasture = null;
                return;
            }
            List<WildebeestEntity> line = line();
            int place = line.indexOf(WildebeestEntity.this);
            if (place > 0) {
                WildebeestEntity ahead = line.get(place - 1);
                double gap = distanceToSqr(ahead);
                if (gap > IN_LINE * IN_LINE) {
                    getNavigation().moveTo(ahead, gap > 100.0 ? 1.3 : 1.05);
                } else {
                    getNavigation().stop();
                }
                return;
            }
            if (waited < PATIENCE && line.stream().anyMatch(other -> distanceToSqr(other) > STRAGGLER * STRAGGLER)) {
                waited++;
                getNavigation().stop();
                return;
            }
            waited = 0;
            if (getNavigation().isDone()) {
                Vec3 step = LandRandomPos.getPosTowards(WildebeestEntity.this, 14, 7, there);
                if (step == null) {
                    step = DefaultRandomPos.getPosTowards(WildebeestEntity.this, 10, 7, there, Math.PI / 2.0);
                }
                if (step != null) {
                    getNavigation().moveTo(step.x, step.y, step.z, 1.0);
                }
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }
}
