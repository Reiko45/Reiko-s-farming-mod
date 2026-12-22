package io.github.reiko45.reikosfarming.reptile;

import io.github.reiko45.reikosfarming.mice.MouseEntity;
import java.util.Comparator;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A garden snake: slim, shy and harmless. It lies coiled in the sun, slips off through the grass if you come stamping up, and
 * swallows any mouse it catches whole, with a lump in its middle to show for it. See {@link Reptiles}.
 */
public class GardenSnakeEntity extends ReptileEntity {
    /** How long a mouse lasts it, in ticks: it doesn't hunt till then. */
    public static final int DIGEST_TIME = 6000;
    /** How far it notices a mouse, in blocks, and how near it must get to strike. */
    public static final double MOUSE_SIGHT = 10.0;
    public static final double STRIKE_REACH = 1.1;

    private static final EntityDataAccessor<Boolean> DATA_FULL = SynchedEntityData.defineId(GardenSnakeEntity.class, EntityDataSerializers.BOOLEAN);

    /** The kinds of garden snake. */
    public enum Kind {
        /** A garter snake: dark, with three yellow stripes. */
        GARTER("garter_snake"),
        /** A rough green snake: bright green with a pale belly. */
        GREEN("green_snake"),
        /** A corn snake: orange, with red blotches edged in black. */
        CORN("corn_snake"),
        /** A rare pale one, white and peach. */
        PALE("pale_snake");

        private final String name;

        Kind(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        public static Kind byId(int id) {
            Kind[] kinds = values();
            return id >= 0 && id < kinds.length ? kinds[id] : GARTER;
        }

        static Kind byName(String name) {
            for (Kind kind : values()) {
                if (kind.name.equals(name)) {
                    return kind;
                }
            }
            return GARTER;
        }

        /** Half are garters, and the rest green or corn snakes; one in forty is pale. */
        public static Kind wild(RandomSource random) {
            return random.nextInt(40) == 0 ? PALE : random.nextBoolean() ? GARTER : random.nextBoolean() ? GREEN : CORN;
        }
    }

    /** Ticks till it's hungry again. */
    private int digesting;
    /** Ticks till it sheds its skin, or -1 before it's been set. */
    private int shedTime = -1;
    private int hissAgo = 200;

    public GardenSnakeEntity(EntityType<? extends GardenSnakeEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerHunting() {
        goalSelector.addGoal(7, new HuntMouseGoal());
    }

    @Override
    protected TagKey<Item> food() {
        return Reptiles.SNAKE_FOOD;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FULL, false);
    }

    public Kind getKind() {
        return Kind.byId(kindId());
    }

    public void setKind(Kind kind) {
        setKindId(kind.ordinal());
    }

    /** Whether it has a mouse inside it. Works on the client too. */
    public boolean isFull() {
        return entityData.get(DATA_FULL);
    }

    /** It swallows {@code mouse} whole. */
    public void swallow(ServerLevel level, MouseEntity mouse) {
        level.sendParticles(ParticleTypes.POOF, mouse.getX(), mouse.getY() + 0.1, mouse.getZ(), 4, 0.1, 0.05, 0.1, 0.01);
        playSound(Reptiles.STRIKE.get(), 0.9F, getVoicePitch());
        mouse.discard();
        digesting = DIGEST_TIME;
        entityData.set(DATA_FULL, true);
        heal(4.0F);
        RockPileBlockEntity pile = pile();
        if (pile != null) {
            pile.recordMouse();
        }
    }

    /** How many ticks till it sheds its skin. */
    public int getShedTime() {
        return shedTime;
    }

    public void setShedTime(int ticks) {
        shedTime = ticks;
    }

    private int newShedTime() {
        int time = Reptiles.snakeShedTime();
        return time / 2 + random.nextInt(time + 1);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (digesting > 0 && --digesting == 0) {
            entityData.set(DATA_FULL, false);
        }
        hissAgo++;
        if (hissAgo > 100 && (tickCount + getId()) % 10 == 0 && isThreatened()) {
            hissAgo = 0;
            playSound(Reptiles.HISS.get(), 0.9F, getVoicePitch());
        }
        if (!isBaby()) {
            if (shedTime < 0) {
                shedTime = newShedTime();
            }
            // A well-fed snake grows, and sheds sooner.
            shedTime -= isFull() ? 2 : 1;
            if (shedTime <= 0) {
                spawnAtLocation(Reptiles.SNAKESKIN_ITEM.get());
                playSound(Reptiles.SLITHER.get(), 0.8F, 1.0F);
                shedTime = newShedTime();
            }
        }
    }

    // --- Breeding and spawning

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        GardenSnakeEntity young = Reptiles.GARDEN_SNAKE.get().create(level);
        if (young != null) {
            young.setKind(otherParent instanceof GardenSnakeEntity other && random.nextBoolean() ? other.getKind() : getKind());
        }
        return young;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setKind(Kind.wild(level.getRandom()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isBasking() ? null : Reptiles.SLITHER.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 300;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return Reptiles.SNAKE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Reptiles.SNAKE_HURT.get();
    }

    /** No feet, no footsteps. */
    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", getKind().getSerializedName());
        tag.putInt("Digesting", digesting);
        tag.putInt("ShedTime", shedTime);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(Kind.byName(tag.getString("Kind")));
        digesting = tag.getInt("Digesting");
        entityData.set(DATA_FULL, digesting > 0);
        shedTime = tag.contains("ShedTime") ? tag.getInt("ShedTime") : -1;
    }

    // --- Hunting

    /** Warm and empty, it slips up on the nearest mouse, and strikes. */
    private final class HuntMouseGoal extends Goal {
        @Nullable
        private MouseEntity mouse;
        private int ticks;
        private int nextLook;

        HuntMouseGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0) {
                return false;
            }
            nextLook = 10 + random.nextInt(10);
            if (isBaby() || !isWarm() || isFull() || isInLove()) {
                return false;
            }
            mouse = level().getEntitiesOfClass(MouseEntity.class, getBoundingBox().inflate(MOUSE_SIGHT, 3.0, MOUSE_SIGHT), MouseEntity::isAlive).stream()
                    .min(Comparator.comparingDouble(GardenSnakeEntity.this::distanceToSqr)).orElse(null);
            return mouse != null;
        }

        @Override
        public boolean canContinueToUse() {
            return mouse != null && mouse.isAlive() && !isFull() && ticks < 400 && distanceToSqr(mouse) < Mth.square(MOUSE_SIGHT * 1.5);
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void stop() {
            mouse = null;
            // One it couldn't get to it leaves be for a while.
            nextLook = ticks >= 400 ? 600 : 40;
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (mouse == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            getLookControl().setLookAt(mouse, 30.0F, 30.0F);
            double away = distanceToSqr(mouse);
            if (away < STRIKE_REACH * STRIKE_REACH) {
                swallow(level, mouse);
                return;
            }
            if (ticks++ % 5 == 0) {
                // Softly at first, then a rush.
                getNavigation().moveTo(getNavigation().createPath(mouse, 0), away < 9.0 ? 1.7 : 1.2);
            }
        }
    }
}
