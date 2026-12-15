package io.github.reiko45.reikosfarming.insect;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A firefly: on warm, clear nights it drifts low over flowers and long grass, its tail blinking on and off in soft
 * yellow-green. A wild one is gone by morning; one let go by someone settles in the grass by day, dark, and lights up again
 * at dusk.
 *
 * <p>Catch three in a Bug Net and put them in a glass bottle for a Firefly Jar, a little lantern.
 */
public class FireflyEntity extends GardenInsect {
    private static final EntityDataAccessor<Boolean> DATA_RESTING = SynchedEntityData.defineId(FireflyEntity.class, EntityDataSerializers.BOOLEAN);
    private static final double SPEED = 0.05;
    /** Ticks in one blink: on for a little under half, then dark. */
    public static final int BLINK = 70;

    private int retarget;

    public FireflyEntity(EntityType<? extends FireflyEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_RESTING, false);
    }

    /** Whether it's settled for the day, dark. */
    public boolean isResting() {
        return entityData.get(DATA_RESTING);
    }

    private void setResting(boolean resting) {
        entityData.set(DATA_RESTING, resting);
    }

    /**
     * How brightly its tail glows, 0 to 1, at {@code ageInTicks}: each firefly blinks in its own time, fading up, holding and
     * fading out, then dark for a while. Resting ones don't glow.
     */
    public float glow(float ageInTicks) {
        if (isResting()) {
            return 0.0F;
        }
        float phase = (ageInTicks + getId() * 23) % BLINK;
        float on = BLINK * 0.42F;
        if (phase >= on) {
            return 0.0F;
        }
        float edge = 6.0F;
        return Math.min(1.0F, Math.min(phase, on - phase) / edge);
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnGroupData) {
        setHome(blockPosition());
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    @Override
    public ItemStack caughtItem() {
        return new ItemStack(GardenInsects.FIREFLY.get());
    }

    /** A firefly night: dark, and dry (or under a roof). */
    public static boolean isFireflyWeather(Level level, BlockPos pos) {
        return level.isNight() && !(level.isRaining() && level.canSeeSky(pos));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        boolean night = isFireflyWeather(level(), blockPosition());
        if (leaveIfOutOfSeason(night)) {
            return;
        }
        if (!night && isReleased()) {
            settle();
            return;
        }
        setResting(false);
        if (target == null || --retarget <= 0 || position().distanceToSqr(target) < 0.05) {
            retarget = 60 + random.nextInt(80);
            target = wanderTarget(0.4, 2.5);
        }
        // A slow, lazy drift with a gentle bob.
        flyTowards(target.add(0.0, Math.sin(tickCount * 0.15 + getId()) * 0.2, 0.0), SPEED);
    }

    /** By day, one that stays drops into the grass by its home and waits for dusk. */
    private void settle() {
        BlockPos home = getHome();
        Vec3 spot = new Vec3(home.getX() + 0.5, groundAt(home.getX() + 0.5, home.getZ() + 0.5) + 0.1, home.getZ() + 0.5);
        if (spot.y > home.getY() + 4) {
            spot = new Vec3(spot.x, home.getY() + 0.1, spot.z);
        }
        if (position().distanceToSqr(spot) > 0.04) {
            setResting(false);
            flyTowards(spot, SPEED * 2.0);
        } else {
            setResting(true);
            setDeltaMovement(Vec3.ZERO);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (isResting()) {
            setDeltaMovement(Vec3.ZERO);
        }
    }
}
