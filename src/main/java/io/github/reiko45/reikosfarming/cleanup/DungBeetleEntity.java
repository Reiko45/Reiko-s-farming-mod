package io.github.reiko45.reikosfarming.cleanup;

import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.insect.GardenInsect;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.soil.SoilMemory;
import io.github.reiko45.reikosfarming.soil.Soils;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A dung beetle: a sacred scarab, a horned rainbow scarab or a gazelle beetle. Where livestock grazes it finds a pat (or takes some
 * Manure that's been left lying), pats a piece of it into a ball twice its own size, turns round, and pushes it along backwards with its
 * hind legs to the nearest poor farmland. There it buries it, and that soil is rich for a while ({@code dungBeetleHarvests}). In the
 * rain it loses its way: it steers by the sun and the stars. See {@link CleanupCrew}.
 */
public class DungBeetleEntity extends GardenInsect {
    public static final String SACRED_SCARAB = "sacred_scarab";
    public static final String RAINBOW_SCARAB = "rainbow_scarab";
    public static final String GAZELLE_BEETLE = "gazelle_beetle";
    public static final List<String> KINDS = List.of(SACRED_SCARAB, RAINBOW_SCARAB, GAZELLE_BEETLE);
    /** How big a ball gets, in steps, and how long each takes it, in ticks. */
    public static final int BALL = 5;
    public static final int STEP_TIME = 24;
    /** How long Manure has to have been lying about before it helps itself, in ticks. */
    public static final int LEFT_LYING = 600;
    /** How far it goes for dung, and for soil that needs it, in blocks. */
    public static final int DUNG_RANGE = 12;
    public static final int SOIL_RANGE = 12;
    /** How long it rests after burying a ball, in ticks, and how long before it gives up on one. */
    public static final int REST = 1200;
    private static final int GIVE_UP = 1600;

    private static final EntityDataAccessor<Byte> DATA_KIND = SynchedEntityData.defineId(DungBeetleEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_BALL = SynchedEntityData.defineId(DungBeetleEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_DIGGING = SynchedEntityData.defineId(DungBeetleEntity.class, EntityDataSerializers.BOOLEAN);

    /** The farmland its ball is for, or null. */
    @Nullable
    private BlockPos soil;
    private long rested;
    private int step;
    private int trying;
    private int buried;

    /** Client side: how far its ball has rolled, in radians. */
    private float rolled;
    private float oldRolled;

    public DungBeetleEntity(EntityType<? extends DungBeetleEntity> type, Level level) {
        super(type, level);
        setNoGravity(false);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, (byte) 0);
        builder.define(DATA_BALL, (byte) 0);
        builder.define(DATA_DIGGING, false);
    }

    // --- What it is

    public String getKind() {
        return KINDS.get(Mth.clamp(entityData.get(DATA_KIND), 0, KINDS.size() - 1));
    }

    public void setKind(String kind) {
        entityData.set(DATA_KIND, (byte) Math.max(0, KINDS.indexOf(kind)));
    }

    /** How big its ball is, from 0 (it has none) to {@value #BALL}. Works on the client too. */
    public int getBall() {
        return entityData.get(DATA_BALL);
    }

    public void setBall(int size) {
        entityData.set(DATA_BALL, (byte) Mth.clamp(size, 0, BALL));
    }

    /** Whether it's burying its ball. Works on the client too. */
    public boolean isDigging() {
        return entityData.get(DATA_DIGGING);
    }

    /** How many balls it has buried. */
    public int buried() {
        return buried;
    }

    /** Sacred scarabs where it's hot, rainbow scarabs where it isn't, and gazelle beetles anywhere. */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        RandomSource random = level.getRandom();
        boolean hot = level.getBiome(blockPosition()).value().getBaseTemperature() >= 1.0F;
        setKind(random.nextInt(5) < 2 ? GAZELLE_BEETLE : hot ? SACRED_SCARAB : RAINBOW_SCARAB);
        setHome(blockPosition());
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    @Override
    public ItemStack caughtItem() {
        return new ItemStack(CleanupCrew.caught(getKind()));
    }

    // --- What it does all day

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (isDigging()) {
            dig(level);
        } else if (soil != null) {
            carryOn(level);
        } else if (level.getGameTime() >= rested && (tickCount + getId()) % 20 == 0 && !level.isNight() && lookForWork(level)) {
            trying = 0;
        } else {
            wander();
        }
    }

    /** Soil round here that needs something, and dung to give it: then it's off. Returns whether there were both. */
    private boolean lookForWork(ServerLevel level) {
        // With a whole ball already, as after the world was closed, it only needs the soil.
        target = getBall() == BALL ? position() : findDung(level);
        soil = target == null ? null : findSoil(level);
        if (soil == null) {
            setBall(0);
            rested = level.getGameTime() + 200; // not worth looking again for a while
        }
        return soil != null;
    }

    /** The nearest Manure left lying, or else an animal that has left some, or null. */
    @Nullable
    public Vec3 findDung(ServerLevel level) {
        ItemEntity manure = nearestManure(level, DUNG_RANGE);
        if (manure != null) {
            return manure.position();
        }
        Animal grazer = null;
        for (Animal animal : level.getEntitiesOfClass(Animal.class, getBoundingBox().inflate(DUNG_RANGE, 3.0, DUNG_RANGE),
                animal -> animal.isAlive() && !animal.isBaby() && animal.getType().is(Composting.MAKES_MANURE))) {
            if (grazer == null || animal.distanceToSqr(this) < grazer.distanceToSqr(this)) {
                grazer = animal;
            }
        }
        return grazer == null ? null : grazer.position();
    }

    @Nullable
    private ItemEntity nearestManure(ServerLevel level, double range) {
        ItemEntity nearest = null;
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(range, 3.0, range),
                item -> item.isAlive() && item.onGround() && item.getAge() >= LEFT_LYING && item.getItem().is(Composting.MANURES))) {
            if (nearest == null || item.distanceToSqr(this) < nearest.distanceToSqr(this)) {
                nearest = item;
            }
        }
        return nearest;
    }

    /** The nearest farmland that isn't rich already, or null. */
    @Nullable
    public BlockPos findSoil(ServerLevel level) {
        return Shores.nearest(level, blockPosition(), SOIL_RANGE, 2, pos -> needsDung(level, pos));
    }

    private static boolean needsDung(Level level, BlockPos pos) {
        return Soils.isFarmland(level.getBlockState(pos)) && Soils.get(level, pos).rich() == 0
                && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty();
    }

    /** It goes to the dung, makes its ball, and rolls it to the soil. */
    private void carryOn(ServerLevel level) {
        if (++trying > GIVE_UP || !needsDung(level, soil)) {
            BlockPos other = trying > GIVE_UP ? null : findSoil(level);
            soil = other;
            if (other == null) {
                letGo(level);
            }
            return;
        }
        if (getBall() < BALL) {
            if (target != null && getBall() == 0 && position().subtract(target).horizontalDistanceSqr() > 0.7) {
                scuttle(target, 0.075);
                return;
            }
            if (++step >= STEP_TIME) {
                step = 0;
                if (getBall() == 0) {
                    ItemEntity manure = nearestManure(level, 1.5);
                    if (manure != null) {
                        ItemStack left = manure.getItem().copyWithCount(manure.getItem().getCount() - 1);
                        if (left.isEmpty()) {
                            manure.discard();
                        } else {
                            manure.setItem(left);
                        }
                    }
                }
                setBall(getBall() + 1);
                playSound(SoundEvents.MUD_HIT, 0.4F, 1.6F);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MUD.defaultBlockState()), getX(), getY() + 0.1, getZ(), 3, 0.1, 0.05, 0.1, 0.02);
            }
            return;
        }
        Vec3 to = Vec3.atBottomCenterOf(soil.above());
        if (position().subtract(to).horizontalDistanceSqr() < 0.12) {
            entityData.set(DATA_DIGGING, true);
            step = 0;
            return;
        }
        if (level.isRainingAt(blockPosition().above())) {
            // No sun and no stars to steer by.
            to = position().add(to.subtract(position()).yRot(Mth.sin((tickCount + getId()) * 0.035F) * 1.5F));
        }
        push(to, 0.055);
    }

    /** Down goes the ball, a bit at a time, and the soil's the better for it. */
    private void dig(ServerLevel level) {
        setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
        if (++step < STEP_TIME) {
            return;
        }
        step = 0;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()), getX(), getY() + 0.1, getZ(), 8, 0.2, 0.05, 0.2, 0.05);
        playSound(SoundEvents.ROOTED_DIRT_PLACE, 0.5F, 1.4F);
        setBall(getBall() - 1);
        if (getBall() == 0) {
            if (soil != null) {
                bury(level, soil);
            }
            entityData.set(DATA_DIGGING, false);
            soil = null;
            rested = level.getGameTime() + REST;
        }
    }

    /** The farmland at {@code pos} is rich now, for as many harvests as {@code dungBeetleHarvests}. */
    public void bury(ServerLevel level, BlockPos pos) {
        buried++;
        SoilMemory.Entry entry = Soils.get(level, pos);
        if (Soils.isFarmland(level.getBlockState(pos)) && entry.rich() < CleanupCrew.dungBeetleHarvests()) {
            Soils.set(level, pos, entry.withRich(CleanupCrew.dungBeetleHarvests()));
        }
        level.sendParticles(ParticleTypes.COMPOSTER, pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5, 10, 0.3, 0.05, 0.3, 0.0);
    }

    private void letGo(ServerLevel level) {
        setBall(0);
        step = 0;
        rested = level.getGameTime() + REST / 4;
    }

    // --- Getting about

    /** Along the ground towards {@code to}, head first. */
    private void scuttle(Vec3 to, double speed) {
        go(to, speed, 0.0F);
    }

    /** The same, but tail first, with the ball in front. */
    private void push(Vec3 to, double speed) {
        go(to, speed, 180.0F);
    }

    private void go(Vec3 to, double speed, float turn) {
        Vec3 way = to.subtract(position()).multiply(1.0, 0.0, 1.0);
        if (way.lengthSqr() < 1.0E-4) {
            return;
        }
        way = way.normalize();
        float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F + turn;
        setYRot(Mth.approachDegrees(getYRot(), yaw, 12.0F));
        yBodyRot = getYRot();
        yHeadRot = getYRot();
        double up = isInWater() ? 0.06 : getDeltaMovement().y;
        setDeltaMovement(way.x * speed, up, way.z * speed);
        hasImpulse = true;
    }

    /** Here and there, with a stop to think now and then. */
    private void wander() {
        if (target != null && position().subtract(target).horizontalDistanceSqr() < 0.2) {
            target = null;
        }
        if (target == null || trying > 240) {
            trying = 0;
            target = random.nextInt(80) == 0 ? wanderTarget(0.0, 0.0) : null;
        }
        if (target != null) {
            trying++;
            scuttle(target, 0.05);
        }
    }

    // --- The ball, as it rolls

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            oldRolled = rolled;
            if (getBall() > 0) {
                rolled += (float) Math.sqrt(Mth.square(getX() - xo) + Mth.square(getZ() - zo)) * 2.6F;
            }
        }
    }

    /** How far its ball has rolled, in radians. */
    public float rolled(float partialTick) {
        return Mth.lerp(partialTick, oldRolled, rolled);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", getKind());
        tag.putInt("Ball", getBall());
        tag.putInt("Buried", buried);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(tag.getString("Kind"));
        setBall(tag.getInt("Ball"));
        buried = tag.getInt("Buried");
    }
}
