package io.github.reiko45.reikosfarming.mice;

import io.github.reiko45.reikosfarming.dog.JackRussellEntity;
import io.github.reiko45.reikosfarming.ferret.FerretEntity;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * A mouse. It moves in at a food store (see {@link Mice}), skitters about near it, and every {@code mouseNibbleTime} ticks
 * runs over and takes a bite (see {@link Larders}). It runs from cats, ferrets, terriers and players who come close, and leaves (slips
 * off and is gone) after a day, when its store and every store near it has nothing left for it, or when a cat (or a working
 * ferret) keeps watch over its store for a few seconds. A hit or a cat's pounce is all it takes to get rid of one.
 */
public class MouseEntity extends PathfinderMob {
    /** How long a mouse stays at a store before it moves on: a day. */
    public static final int STAY_TIME = 24000;
    /** How long a cat must keep watch over a mouse's store before it leaves. */
    public static final int SCARE_TIME = 100;
    /** How long a leaving mouse runs before it's gone. */
    public static final int LEAVE_TIME = 160;
    /** How far a mouse looks for another store when its own runs out. */
    public static final int STORE_SEARCH = 8;
    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(MouseEntity.class, EntityDataSerializers.INT);

    /** Its coat. */
    public enum Variant {
        GREY("grey"),
        BROWN("brown");

        private final String name;

        Variant(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        static Variant byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : GREY;
        }
    }

    /** The store it nibbles at. */
    @Nullable
    private BlockPos home;
    /** Ticks since it moved in. */
    private int lived;
    /** Ticks until it's hungry for another bite. */
    private int nibbleCooldown;
    /** How long a cat has kept watch over its store. */
    private int scared;
    /** Bites it has taken. */
    private int nibbles;
    private boolean leaving;
    private int leaveTicks;

    public MouseEntity(EntityType<? extends MouseEntity> type, Level level) {
        super(type, level);
        // A new mouse waits a little before its first bite: up to a quarter of the time between bites.
        nibbleCooldown = 40 + random.nextInt(Math.max(1, Mice.nibbleTime() / 4));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 2.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.6));
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Cat.class, 8.0F, 1.2, 1.4));
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, FerretEntity.class, 6.0F, 1.2, 1.4));
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, JackRussellEntity.class, 6.0F, 1.2, 1.4));
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, 4.0F, 1.2, 1.4, EntitySelector.NO_CREATIVE_OR_SPECTATOR::test));
        goalSelector.addGoal(3, new LeaveGoal());
        goalSelector.addGoal(4, new NibbleGoal());
        goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, Variant.GREY.ordinal());
    }

    public Variant getVariant() {
        return Variant.byId(entityData.get(DATA_VARIANT));
    }

    public void setVariant(Variant variant) {
        entityData.set(DATA_VARIANT, variant.ordinal());
    }

    // ---- its store

    /** The store it nibbles at, or null if it has none (one from a spawn egg looks for one). */
    @Nullable
    public BlockPos getHome() {
        return home;
    }

    /** Makes it nibble at the store at {@code store}, and stay near it. */
    public void setHome(@Nullable BlockPos store) {
        home = store == null ? null : store.immutable();
        if (home != null && !leaving) {
            restrictTo(home, Mice.HOME_RANGE);
        } else {
            clearRestriction();
        }
    }

    public int nibbles() {
        return nibbles;
    }

    public int nibbleCooldown() {
        return nibbleCooldown;
    }

    /** Sets the ticks until its next bite (for tests and commands). */
    public void setNibbleCooldown(int ticks) {
        nibbleCooldown = Math.max(0, ticks);
    }

    /** Sets how long it has stayed (for tests and commands). */
    public void setLived(int ticks) {
        lived = Math.max(0, ticks);
    }

    public boolean isLeaving() {
        return leaving;
    }

    /** Sends it off: it runs from its store and is gone a few seconds later. */
    public void leave() {
        if (!leaving) {
            leaving = true;
            leaveTicks = 0;
            clearRestriction();
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide() || !isAlive()) {
            return;
        }
        lived++;
        if (nibbleCooldown > 0) {
            nibbleCooldown--;
        }
        if (leaving) {
            if (++leaveTicks >= LEAVE_TIME) {
                discard();
            }
            return;
        }
        if (lived >= STAY_TIME) {
            leave();
            return;
        }
        if (tickCount % 20 == 0) {
            BlockPos watched = home != null ? home : blockPosition();
            scared = Mice.isGuarded(level(), watched) ? scared + 20 : 0;
            if (scared >= SCARE_TIME) {
                leave();
                return;
            }
            if (home == null || !(level().isLoaded(home) && Larders.isStore(level().getBlockEntity(home)))) {
                if (tickCount % 100 == 0) {
                    setHome(findStore());
                }
            }
        }
    }

    /** The nearest store within {@value #STORE_SEARCH} blocks with food a mouse would eat, or null. */
    @Nullable
    public BlockPos findStore() {
        BlockPos at = blockPosition();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-STORE_SEARCH, -2, -STORE_SEARCH), at.offset(STORE_SEARCH, 3, STORE_SEARCH))) {
            if (!level().isLoaded(pos) || !Larders.isStore(level().getBlockEntity(pos))) {
                continue;
            }
            double distance = pos.distSqr(at);
            if (distance < bestDistance && Larders.hasFood(level(), pos)) {
                best = Larders.entrance(level(), pos.immutable());
                bestDistance = distance;
            }
        }
        return best;
    }

    /** Whether it's close enough to its store to take a bite: beside it, or under a shelf it can climb up to. */
    public boolean canReachHome() {
        if (home == null) {
            return false;
        }
        double dx = Math.max(Math.abs(getX() - (home.getX() + 0.5)) - 0.5, 0.0);
        double dz = Math.max(Math.abs(getZ() - (home.getZ() + 0.5)) - 0.5, 0.0);
        double dy = getY() - home.getY();
        return dx * dx + dz * dz <= 0.8 * 0.8 && dy >= -2.5 && dy <= 1.0;
    }

    /**
     * Takes a bite from its store, if it can reach it. Returns what it ate, or an empty stack. When its store has nothing
     * left it moves to another nearby, or leaves if there's none.
     */
    public ItemStack nibble() {
        if (!(level() instanceof ServerLevel level) || home == null) {
            return ItemStack.EMPTY;
        }
        ItemStack eaten = Larders.nibble(level, home, random);
        if (eaten.isEmpty()) {
            BlockPos other = findStore();
            if (other == null) {
                leave();
            } else {
                setHome(other);
            }
            return ItemStack.EMPTY;
        }
        nibbles++;
        nibbleCooldown = Mice.nibbleTime();
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, eaten), getX(), getY() + 0.15, getZ(), 6, 0.1, 0.05, 0.1, 0.05);
        playSound(SoundEvents.GENERIC_EAT, 0.4F, 1.8F + random.nextFloat() * 0.2F);
        playSound(getAmbientSound(), getSoundVolume(), getVoicePitch());
        return eaten;
    }

    // ---- spawning, sounds

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnGroupData) {
        setVariant(random.nextInt(3) == 0 ? Variant.BROWN : Variant.GREY);
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return Mice.MOUSE_AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Mice.MOUSE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Mice.MOUSE_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        // Too light to be heard.
    }

    /** Mice drop from shelves and rafters unhurt. */
    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    // ---- saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Variant", getVariant().getSerializedName());
        if (home != null) {
            tag.put("Store", NbtUtils.writeBlockPos(home));
        }
        tag.putInt("Lived", lived);
        tag.putInt("NibbleCooldown", nibbleCooldown);
        tag.putInt("Nibbles", nibbles);
        tag.putBoolean("Leaving", leaving);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        for (Variant variant : Variant.values()) {
            if (variant.getSerializedName().equals(tag.getString("Variant"))) {
                setVariant(variant);
            }
        }
        lived = tag.getInt("Lived");
        nibbleCooldown = tag.getInt("NibbleCooldown");
        nibbles = tag.getInt("Nibbles");
        leaving = tag.getBoolean("Leaving");
        setHome(NbtUtils.readBlockPos(tag, "Store").orElse(null));
    }

    // ---- goals

    /** Off for a bite: runs to its store when it's hungry again, and nibbles. */
    private final class NibbleGoal extends Goal {
        private int tries;

        NibbleGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return !leaving && home != null && nibbleCooldown <= 0;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse() && tries < 200;
        }

        @Override
        public void start() {
            tries = 0;
            moveHome();
        }

        @Override
        public void stop() {
            if (tries >= 200) {
                nibbleCooldown = 600; // can't get there; try again in a while
            }
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            tries++;
            if (home == null) {
                return;
            }
            if (canReachHome()) {
                getNavigation().stop();
                getLookControl().setLookAt(Vec3.atCenterOf(home));
                nibble();
            } else if (tries % 20 == 0 && getNavigation().isDone()) {
                moveHome();
            }
        }

        private void moveHome() {
            if (home == null) {
                return;
            }
            Path path = getNavigation().createPath(home, 1);
            if (path == null) {
                path = getNavigation().createPath(home.below(), 1);
            }
            getNavigation().moveTo(path, 1.1);
        }
    }

    /** Running off: away from its store as fast as it can, until it's gone. */
    private final class LeaveGoal extends Goal {
        LeaveGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return leaving;
        }

        @Override
        public void start() {
            run();
        }

        @Override
        public void tick() {
            if (getNavigation().isDone()) {
                run();
            }
        }

        private void run() {
            Vec3 from = home != null ? Vec3.atCenterOf(home) : position();
            Vec3 to = DefaultRandomPos.getPosAway(MouseEntity.this, 12, 4, from);
            if (to != null) {
                getNavigation().moveTo(to.x, to.y, to.z, 1.4);
            }
        }
    }
}
