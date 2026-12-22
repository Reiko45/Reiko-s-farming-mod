package io.github.reiko45.reikosfarming.petdog;

import io.github.reiko45.reikosfarming.dog.DogCoat;
import io.github.reiko45.reikosfarming.dog.FarmDogEntity;
import io.github.reiko45.reikosfarming.savanna.Ease;
import java.util.EnumMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * One of the pet breeds (see {@link PetDogs}). They're told to stay, follow and work like a {@link FarmDogEntity Farm Dog}, and any two
 * dogs breed; but none of them lives in the wild. Each does something of its own, and shows it: what it's {@link #getDoing() doing} is
 * known on the client, which eases it in and out of the pose.
 */
public abstract class PetDogEntity extends FarmDogEntity {
    /** How old one from the wandering trader is, in ticks: a puppy, with a day to go. */
    public static final int PUPPY_AGE = -24000;

    /** What a pet dog may be busy with, for drawing it. */
    public enum Doing {
        NOTHING,
        /** Nose to the sky (a husky). */
        HOWLING,
        /** Front paws going like a drummer's on a fire (a Dalmatian). */
        STAMPING,
        /** Nose down and earth flying (a husky in the snow, a dachshund at a sett). */
        DIGGING,
        /** Up on its hind legs, and round (a poodle). */
        DANCING,
        /** Flat out and snoring (a pug). */
        NAPPING;

        private static final Doing[] VALUES = values();

        static Doing byId(int id) {
            return VALUES[Math.floorMod(id, VALUES.length)];
        }
    }

    private static final EntityDataAccessor<Byte> DATA_DOING = SynchedEntityData.defineId(PetDogEntity.class, EntityDataSerializers.BYTE);

    private final Map<Doing, Ease> eases = new EnumMap<>(Doing.class);

    protected PetDogEntity(EntityType<? extends PetDogEntity> type, Level level) {
        super(type, level);
    }

    /** What every breed of them has, with a {@code health}, {@code speed} and {@code bite} of its own. */
    protected static AttributeSupplier.Builder createDogAttributes(double health, double speed, double bite) {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, health)
                .add(Attributes.MOVEMENT_SPEED, speed)
                .add(Attributes.ATTACK_DAMAGE, bite)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_DOING, (byte) 0);
    }

    /** A pet breed's coats are all as likely. */
    @Override
    protected DogCoat randomCoat(RandomSource random) {
        return coats().get(random.nextInt(coats().size()));
    }

    // --- What it's doing

    public Doing getDoing() {
        return Doing.byId(entityData.get(DATA_DOING));
    }

    protected void setDoing(Doing doing) {
        if (getDoing() != doing) {
            entityData.set(DATA_DOING, (byte) doing.ordinal());
        }
    }

    /** It has set about something, or left off: its tail and its ears show it. */
    void workingAt(boolean atIt) {
        setAction(atIt ? ACTION_ON_THE_JOB : ACTION_NONE);
    }

    /** How far it is into {@code doing}, 0 to 1. Client side. */
    public float getDoing(Doing doing, float partialTick) {
        Ease ease = eases.get(doing);
        return ease == null ? 0.0F : ease.at(partialTick);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            Doing now = getDoing();
            if (now != Doing.NOTHING) {
                eases.computeIfAbsent(now, doing -> new Ease(0.125F));
            }
            eases.forEach((doing, ease) -> ease.tick(doing == now));
        }
    }

    // --- Its owner

    /** Its owner, if they're about (in this world, alive and not looking on as a spectator) and within {@code range} blocks. */
    @Nullable
    protected LivingEntity ownerWithin(double range) {
        LivingEntity owner = getOwner();
        return owner != null && owner.isAlive() && !owner.isSpectator() && owner.level() == level() && distanceToSqr(owner) <= range * range ? owner : null;
    }

    /** Whether it's up and with its owner: tame, grown, told to follow, and not in a sled's traces or on a lead. */
    public boolean isKeepingCompany() {
        return isTame() && getMode() == Mode.FOLLOW && !isBaby() && !isPassenger() && !isLeashed();
    }

    // --- The rest

    /** One the wandering trader sells is a puppy. */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        if (spawnType == MobSpawnType.BUCKET) {
            setAge(PUPPY_AGE);
        }
        return data;
    }

    /** Turns to face {@code target} at once: for something it's right on top of. */
    protected void faceNow(double x, double z) {
        float yaw = (float) (Mth.atan2(z - getZ(), x - getX()) * Mth.RAD_TO_DEG) - 90.0F;
        setYRot(Mth.rotLerp(0.5F, getYRot(), yaw));
        yBodyRot = getYRot();
    }
}
