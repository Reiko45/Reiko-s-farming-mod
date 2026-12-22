package io.github.reiko45.reikosfarming.gardenbug;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import javax.annotation.Nullable;

/**
 * A praying mantis: it sits quite still on a plant, arms folded, swaying like a leaf, and turns its head to watch you. Pests on
 * the crops round it don't last long. Come right up to it and it rears up, arms wide and wings spread, to look as big as it can.
 * In the jungle, and among cherry blossom, there are pink and white ones that look like orchids.
 */
public class MantisEntity extends GardenBug {
    private static final EntityDataAccessor<Boolean> DATA_THREATENING = SynchedEntityData.defineId(MantisEntity.class, EntityDataSerializers.BOOLEAN);
    /** How close someone comes before it rears up at them, in blocks. */
    public static final double THREAT_RANGE = 2.5;
    /** Its kinds. */
    public static final int GREEN = 0;
    public static final int BROWN = 1;
    public static final int ORCHID = 2;

    // Client side: how far it has reared up.
    private float rear;
    private float rearO;

    public MantisEntity(EntityType<? extends MantisEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_THREATENING, false);
    }

    @Override
    public GardenBugs.Family family() {
        return GardenBugs.MANTISES;
    }

    @Override
    protected int wildKind(ServerLevelAccessor level, RandomSource random) {
        var biome = level.getBiome(blockPosition());
        if (biome.is(GardenBugs.ORCHID_MANTISES_LIVE_IN) && random.nextInt(3) != 0) {
            return ORCHID;
        }
        return biome.is(BiomeTags.IS_SAVANNA) || biome.is(BiomeTags.IS_BADLANDS) || random.nextInt(4) == 0 ? BROWN : GREEN;
    }

    /** By day, rain or shine: it takes more than a shower to move it. */
    @Override
    public boolean isOut() {
        return level().isDay();
    }

    @Override
    protected TagKey<Block> perches() {
        return GardenBugs.MANTIS_PLANTS;
    }

    @Override
    protected int perchTime() {
        return 500 + random.nextInt(900);
    }

    @Override
    protected double flySpeed() {
        return 0.12;
    }

    @Override
    public boolean eatsPests() {
        return true;
    }

    /** Whether it's reared up at someone. Works on the client too. */
    public boolean isThreatening() {
        return entityData.get(DATA_THREATENING);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if ((tickCount + getId()) % 5 == 0) {
            watch(isSettled() ? level().getNearestPlayer(this, 8.0) : null);
        }
    }

    /** Turns its head to follow {@code near}, and rears up if they're crowding it. Null, and there's nobody to watch. */
    public void watch(@Nullable Player near) {
        if (near == null || near.isSpectator()) {
            entityData.set(DATA_THREATENING, false);
            return;
        }
        boolean threatening = distanceToSqr(near) < THREAT_RANGE * THREAT_RANGE && !near.isCrouching();
        if (threatening && !isThreatening()) {
            playSound(GardenBugs.WINGS.get(), 0.6F, 0.8F);
        }
        entityData.set(DATA_THREATENING, threatening);
        // Its head turns to follow you; reared up, all of it does.
        float yaw = (float) (Mth.atan2(near.getZ() - getZ(), near.getX() - getX()) * Mth.RAD_TO_DEG) - 90.0F;
        yHeadRot = threatening ? yaw : yBodyRot + Mth.clamp(Mth.wrapDegrees(yaw - yBodyRot), -100.0F, 100.0F);
        if (threatening) {
            setYRot(yaw);
            yBodyRot = yaw;
        }
    }

    @Override
    public int getMaxHeadYRot() {
        return 110;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            rearO = rear;
            rear = Mth.approach(rear, isThreatening() ? 1.0F : 0.0F, 0.2F);
        }
    }

    /** Client side: how far it has reared up, 0 to 1. */
    public float getRear(float partialTick) {
        return Mth.lerp(partialTick, rearO, rear);
    }
}
