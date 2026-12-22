package io.github.reiko45.reikosfarming.crawly;

import io.github.reiko45.reikosfarming.crawly.Surfaces.Foothold;
import io.github.reiko45.reikosfarming.crawly.Surfaces.Trail;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A leafcutter ant out of a {@link LeafcutterNestBlock Leafcutter Nest}. It isn't one of anything: it's one of its colony, which sends it
 * out, counts it in again and forgets it ({@link AntColonyBlockEntity}), and it's never saved.
 *
 * <ul>
 *   <li>A worker follows the colony's trail to a leaf, keeping to the right, cuts a piece out of it, and carries that home over its head
 *       like a sail. Some have a little one riding on the leaf, to keep the flies off. The leaf itself takes no harm.</li>
 *   <li>One may be sent for a stick insect's egg instead, which looks just like a seed worth having ({@link StickInsectEggItem}).</li>
 *   <li>A soldier has a big head, comes out when the nest's disturbed, and goes for the ankles.</li>
 * </ul>
 */
public class LeafcutterAntEntity extends Entity {
    private static final EntityDataAccessor<Byte> DATA_UP = SynchedEntityData.defineId(LeafcutterAntEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_FLAGS = SynchedEntityData.defineId(LeafcutterAntEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Optional<BlockState>> DATA_LOAD = SynchedEntityData.defineId(LeafcutterAntEntity.class, EntityDataSerializers.OPTIONAL_BLOCK_STATE);

    private static final int SOLDIER = 1;
    private static final int RIDER = 2;
    private static final int CUTTING = 4;
    private static final int EGG = 8;

    /** How far it gets in a tick, in blocks: with nothing to carry, and with a leaf. */
    public static final double PACE = 0.06;
    public static final double LADEN_PACE = 0.045;
    /** How long it takes to cut a piece of leaf, in ticks. */
    public static final int CUT_TIME = 40;
    /** How far to the right of the trail it keeps, in blocks. */
    private static final double LANE = 0.09;
    /** A soldier: how fast it runs, how long it's out for, how often it bites and how hard. */
    private static final double RUN = 0.16;
    public static final int SOLDIER_TIME = 200;
    private static final int BITE_REST = 20;
    public static final float BITE = 1.0F;

    @Nullable
    private AntColonyBlockEntity colony;
    @Nullable
    private Trail trail;
    private double along;
    private boolean homeward;
    private int cutting;
    /** What it was sent for, if not a leaf. */
    @Nullable
    private ItemEntity errand;
    private int eggKind = -1;
    @Nullable
    private LivingEntity enemy;
    private int soldierTime;
    private int biteRest;

    /** Client side. */
    private int lerpSteps;
    private double lerpX;
    private double lerpY;
    private double lerpZ;
    private float lerpTurn;
    /** Client side: how far it has walked, for its legs. */
    private float walked;
    private float oldWalked;

    public LeafcutterAntEntity(EntityType<? extends LeafcutterAntEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_UP, (byte) Direction.UP.ordinal());
        builder.define(DATA_FLAGS, (byte) 0);
        builder.define(DATA_LOAD, Optional.empty());
    }

    private boolean flag(int flag) {
        return (entityData.get(DATA_FLAGS) & flag) != 0;
    }

    private void setFlag(int flag, boolean on) {
        entityData.set(DATA_FLAGS, (byte) (on ? entityData.get(DATA_FLAGS) | flag : entityData.get(DATA_FLAGS) & ~flag));
    }

    // --- What it is, and what it carries. All of it works on the client too.

    public boolean isSoldier() {
        return flag(SOLDIER);
    }

    /** Whether there's a little one riding on its leaf. */
    public boolean hasRider() {
        return flag(RIDER);
    }

    /** Whether it's at work with its jaws. */
    public boolean isCutting() {
        return flag(CUTTING);
    }

    public boolean hasEgg() {
        return flag(EGG);
    }

    /** What it has cut a piece out of, or null if it isn't carrying any. */
    @Nullable
    public BlockState getLoad() {
        return entityData.get(DATA_LOAD).orElse(null);
    }

    public void setLoad(@Nullable BlockState plant) {
        entityData.set(DATA_LOAD, Optional.ofNullable(plant));
    }

    /** Which way its back is turned: up on the ground, and out from a wall. */
    public Direction getUp() {
        return Direction.values()[Mth.clamp(entityData.get(DATA_UP), 0, 5)];
    }

    /** As light as the air in front of it, not as dark as the wall it's on. */
    @Override
    public Vec3 getLightProbePosition(float partialTick) {
        return getPosition(partialTick).add(Vec3.atLowerCornerOf(getUp().getNormal()).scale(0.3));
    }

    // --- Sending it out

    /** Off along {@code trail}, from its beginning, for a leaf or for {@code errand}. */
    void sendOut(AntColonyBlockEntity colony, Trail trail, @Nullable ItemEntity errand) {
        this.colony = colony;
        this.trail = trail;
        this.errand = errand;
        along = 0.0;
        follow();
    }

    /** Out after {@code enemy}, from {@code at}. */
    void sendAfter(AntColonyBlockEntity colony, LivingEntity enemy, Vec3 at) {
        this.colony = colony;
        this.enemy = enemy;
        soldierTime = SOLDIER_TIME;
        setFlag(SOLDIER, true);
        moveTo(at.x, at.y, at.z, random.nextFloat() * 360.0F, 0.0F);
    }

    public boolean isHomeward() {
        return homeward;
    }

    /** For setting a scene: {@code along} blocks along its trail, on the way home if {@code homeward}. */
    public void setAlong(double along, boolean homeward) {
        this.along = along;
        this.homeward = homeward;
        follow();
    }

    public void setRider(boolean rider) {
        setFlag(RIDER, rider);
    }

    /** Where it is on its trail, and how it's turned. */
    private void follow() {
        if (trail == null) {
            return;
        }
        along = Mth.clamp(along, 0.0, trail.length());
        Direction up = trail.hold(along).up();
        Vec3 heading = trail.heading(along);
        Vec3 at = trail.at(along, homeward ? -LANE : LANE);
        entityData.set(DATA_UP, (byte) up.ordinal());
        setYRot(Surfaces.turn(up, homeward ? heading.scale(-1.0) : heading));
        setPos(at.x, at.y, at.z);
    }

    // --- Each tick

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            tickClient();
            return;
        }
        if (colony == null || colony.isRemoved() || !(level() instanceof ServerLevel level)) {
            discard();
            return;
        }
        if (isSoldier()) {
            guard(level);
        } else {
            forage(level, colony);
        }
    }

    private void tickClient() {
        double x = getX();
        double y = getY();
        double z = getZ();
        if (lerpSteps > 0) {
            lerpPositionAndRotationStep(lerpSteps, lerpX, lerpY, lerpZ, lerpTurn, 0.0);
            lerpSteps--;
        }
        oldWalked = walked;
        walked += (float) Math.min(0.3, Math.sqrt(Mth.square(getX() - x) + Mth.square(getY() - y) + Mth.square(getZ() - z)));
    }

    private void forage(ServerLevel level, AntColonyBlockEntity colony) {
        if (trail == null) {
            discard();
            return;
        }
        if (cutting > 0) {
            if (--cutting == CUT_TIME / 2) {
                snip(level);
            }
            if (cutting == 0) {
                setFlag(CUTTING, false);
                homeward = true;
            }
            return;
        }
        if (!homeward && !colony.isAwake()) {
            homeward = true;
        }
        along += homeward ? -(getLoad() == null ? PACE : LADEN_PACE) : PACE;
        if (tickCount % 5 == 0 && !trail.hold(Mth.clamp(along, 0.0, trail.length())).isGood(level) && along > 1.0) {
            // The way it came by is gone from under it.
            colony.lost(this);
            discard();
            return;
        }
        follow();
        if (homeward && along <= 0.0) {
            colony.comeHome(this);
            discard();
        } else if (!homeward && along >= trail.length()) {
            arrive(level, trail.end());
        }
    }

    private void arrive(ServerLevel level, Foothold end) {
        if (errand != null) {
            if (errand.isAlive() && errand.getItem().getItem() instanceof StickInsectEggItem && errand.distanceToSqr(this) < 2.5) {
                eggKind = StickInsectEggItem.kindIn(errand.getItem());
                errand.getItem().shrink(1);
                if (errand.getItem().isEmpty()) {
                    errand.discard();
                }
                setFlag(EGG, true);
            }
            errand = null;
            homeward = true;
        } else if (AntColonyBlockEntity.plantAt(level, end) != null) {
            cutting = CUT_TIME;
            setFlag(CUTTING, true);
        } else {
            homeward = true;
        }
    }

    /** What egg it has brought home, or -1. */
    int eggKind() {
        return eggKind;
    }

    /** Out comes a piece of whatever it's at. A crop is set back a little by it. */
    private void snip(ServerLevel level) {
        BlockPos pos = trail == null ? null : AntColonyBlockEntity.plantAt(level, trail.end());
        if (pos == null) {
            return;
        }
        BlockState plant = level.getBlockState(pos);
        if (plant.getBlock() instanceof CropBlock crop) {
            if (!Crawlies.antsCutCrops() || crop.getAge(plant) <= 0) {
                return;
            }
            level.setBlock(pos, crop.getStateForAge(crop.getAge(plant) - 1), 2);
        }
        setLoad(plant);
        setFlag(RIDER, random.nextInt(4) == 0);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, plant), getX(), getY() + 0.1, getZ(), 3, 0.05, 0.05, 0.05, 0.0);
        level.playSound(null, getX(), getY(), getZ(), Crawlies.ANT_SNIP.get(), getSoundSource(), 0.25F, 0.9F + random.nextFloat() * 0.3F);
    }

    /** A soldier runs at whoever disturbed the nest, and bites. Boots keep it out. */
    private void guard(ServerLevel level) {
        if (--soldierTime <= 0 || enemy == null || !enemy.isAlive() || enemy.level() != level || distanceToSqr(enemy) > 100.0) {
            if (colony != null) {
                colony.comeHome(this);
            }
            discard();
            return;
        }
        Vec3 way = enemy.position().subtract(position());
        double off = way.horizontalDistance();
        Vec3 run = off < 0.35 ? Vec3.ZERO : new Vec3(way.x / off * RUN, 0.0, way.z / off * RUN);
        double fall = onGround() ? -0.04 : getDeltaMovement().y - 0.04;
        setDeltaMovement(run.x, horizontalCollision ? 0.15 : fall, run.z);
        if (off > 0.05) {
            setYRot((float) (Mth.atan2(-way.x, way.z) * Mth.RAD_TO_DEG));
        }
        move(MoverType.SELF, getDeltaMovement());
        if (--biteRest <= 0 && getBoundingBox().inflate(0.15).intersects(enemy.getBoundingBox())) {
            biteRest = BITE_REST;
            if (enemy.getItemBySlot(EquipmentSlot.FEET).isEmpty()) {
                enemy.hurt(damageSources().source(Crawlies.ANT_BITE, this), BITE);
            }
            level.playSound(null, getX(), getY(), getZ(), Crawlies.ANT_SNIP.get(), getSoundSource(), 0.4F, 0.7F);
        }
    }

    /** One little ant. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source) || isRemoved()) {
            return false;
        }
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.05, getZ(), 2, 0.03, 0.03, 0.03, 0.0);
            if (colony != null) {
                colony.lost(this);
                if (source.getEntity() instanceof Player player && !isSoldier()) {
                    colony.rouse(player);
                }
            }
            kill();
        }
        return true;
    }

    // --- Client side

    /** How far its legs have carried it, in blocks. */
    public float getWalked(float partialTick) {
        return Mth.lerp(partialTick, oldWalked, walked);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpTurn = yRot;
        lerpSteps = 3;
    }

    @Override
    public double lerpTargetX() {
        return lerpSteps > 0 ? lerpX : getX();
    }

    @Override
    public double lerpTargetY() {
        return lerpSteps > 0 ? lerpY : getY();
    }

    @Override
    public double lerpTargetZ() {
        return lerpSteps > 0 ? lerpZ : getZ();
    }

    @Override
    public float lerpTargetYRot() {
        return lerpSteps > 0 ? lerpTurn : getYRot();
    }

    // --- What it isn't

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }

    /** Its colony sends another. */
    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Nullable
    @Override
    public ItemStack getPickResult() {
        return new ItemStack(Crawlies.QUEEN.get());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
