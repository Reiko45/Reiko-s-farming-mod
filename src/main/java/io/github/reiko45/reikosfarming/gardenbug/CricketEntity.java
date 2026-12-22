package io.github.reiko45.reikosfarming.gardenbug;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A cricket: it sits in the grass on warm nights with its wings up and sings, faster the warmer it is. When anything comes near
 * it's suddenly silent, so when all the crickets stop, look behind you. Too close, and it hops away.
 */
public class CricketEntity extends GardenBug {
    private static final EntityDataAccessor<Boolean> DATA_SINGING = SynchedEntityData.defineId(CricketEntity.class, EntityDataSerializers.BOOLEAN);
    /** How near a monster hushes it, or someone walking about, in blocks. */
    public static final double HUSH_MONSTER = 10.0;
    public static final double HUSH_PLAYER = 4.0;
    /** How near before it hops away. */
    public static final double HOP_AWAY = 1.8;
    /** How long it's quiet once it has been hushed, in ticks. */
    public static final int HUSH_TIME = 100;

    private int hopIn = 40;
    private int hushed;
    private int chirpIn = 20;
    /** How many times it's chirped since it was loaded, for tests. */
    private int chirps;

    public CricketEntity(EntityType<? extends CricketEntity> type, Level level) {
        super(type, level);
        setNoGravity(false);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SINGING, false);
    }

    @Override
    public GardenBugs.Family family() {
        return GardenBugs.CRICKETS;
    }

    @Override
    protected int wildKind(ServerLevelAccessor level, RandomSource random) {
        return random.nextInt(family().kinds().size());
    }

    /** On dry nights (or under a roof). */
    @Override
    public boolean isOut() {
        return level().isNight() && !level().isRainingAt(blockPosition());
    }

    @Override
    protected TagKey<Block> perches() {
        return GardenBugs.CRICKET_PLANTS;
    }

    @Override
    protected int perchTime() {
        return 200;
    }

    @Override
    protected double flySpeed() {
        return 0.1;
    }

    /** Whether it's singing, wings up. Works on the client too. */
    public boolean isSinging() {
        return entityData.get(DATA_SINGING);
    }

    public int chirps() {
        return chirps;
    }

    /** How long between chirps where it is, in ticks: from 90 somewhere cool to 34 in the hottest places. */
    public static int chirpInterval(float temperature) {
        return Math.round(Mth.clamp(90.0F - (temperature - 0.3F) * 33.0F, 34.0F, 90.0F));
    }

    /** What makes a cricket at {@code pos} go quiet: a monster within {@code monsters} blocks, or someone not treading softly within {@code people}. */
    public static boolean isAnyoneNear(Level level, Vec3 pos, double monsters, double people) {
        return !level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(pos, 2 * monsters, 2 * monsters, 2 * monsters),
                entity -> entity.isAlive() && !entity.isSpectator()
                        && (entity instanceof Enemy && entity.distanceToSqr(pos) < monsters * monsters
                                || entity instanceof Player player && !player.isCrouching() && player.distanceToSqr(pos) < people * people)).isEmpty();
    }

    @Override
    protected void live(ServerLevel level) {
        if (isSettled()) {
            setSettled(false); // it's been asleep in the grass
        }
        if ((tickCount + getId()) % 5 == 0 && isAnyoneNear(level, position(), HUSH_MONSTER, HUSH_PLAYER)) {
            hushed = HUSH_TIME;
        }
        if (hushed > 0) {
            hushed--;
            entityData.set(DATA_SINGING, false);
            Player close = level.getNearestPlayer(this, HOP_AWAY);
            if (close != null && !close.isCrouching() && !close.isSpectator() && onGround()) {
                hop(position().subtract(close.position()));
            }
            return;
        }
        if (onGround() && --hopIn <= 0) {
            hopIn = 60 + random.nextInt(240);
            Vec3 to = wanderTarget(0.0, 0.0);
            hop(to.subtract(position()));
        }
        entityData.set(DATA_SINGING, onGround());
        if (onGround() && --chirpIn <= 0) {
            chirpIn = chirpInterval(level.getBiome(blockPosition()).value().getBaseTemperature()) + random.nextInt(12);
            chirps++;
            playSound(GardenBugs.CHIRP.get(), 0.45F, 0.95F + getKind() * 0.12F + random.nextFloat() * 0.06F);
        }
    }

    /** One great spring, off that way. */
    private void hop(Vec3 way) {
        Vec3 flat = new Vec3(way.x, 0.0, way.z);
        if (flat.lengthSqr() < 1.0E-4) {
            flat = Vec3.directionFromRotation(0.0F, random.nextFloat() * 360.0F);
        }
        flat = flat.normalize();
        setYRot((float) (Mth.atan2(flat.z, flat.x) * Mth.RAD_TO_DEG) - 90.0F);
        yBodyRot = getYRot();
        yHeadRot = getYRot();
        setDeltaMovement(flat.x * 0.22, 0.32, flat.z * 0.22);
        setOnGround(false);
        hasImpulse = true;
    }

    /** A cricket goes to ground where it is. */
    @Override
    protected void goHome() {
        entityData.set(DATA_SINGING, false);
        if (onGround() != isSettled()) {
            setSettled(onGround());
        }
    }
}
