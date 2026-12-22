package io.github.reiko45.reikosfarming.arctic;

import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A beluga: a white whale with a round forehead and a smile, that turns its head to look at you, which no other whale can. Its calves
 * are slate grey, go paler as they grow, and are white by the time they're grown (see {@link ArcticLife}).
 *
 * <ul>
 *   <li>It's the canary of the sea: it chirps, whistles and trills all day.</li>
 *   <li>It blows bubble rings at people ({@link RingGoal}). Under water, a ring that reaches you is a breath of air.</li>
 *   <li>One that's been fed brings you what's fallen into the water ({@link FetchGoal}), whether you dropped it or threw it in for the
 *       fun of it ({@code belugasFetch}).</li>
 * </ul>
 */
public class BelugaEntity extends IceWhale {
    private static final EntityDataAccessor<ItemStack> DATA_CARRIED = SynchedEntityData.defineId(BelugaEntity.class, EntityDataSerializers.ITEM_STACK);
    /** How far off it sees something in the water to fetch, and someone to bring it to, in blocks. */
    public static final double FETCH_RANGE = 18.0;
    public static final double FRIEND_RANGE = 28.0;
    /** How long something's in the water before it goes for it, in ticks: long enough to pick it up yourself. */
    public static final int LEAVE_BE = 40;
    /** How long it takes over a bubble ring, in ticks, how far one goes, in blocks, and the breath there's in it, in ticks. */
    public static final int RING_TIME = 44;
    public static final double RING_REACH = 7.0;
    public static final int RING_AIR = 90;

    /** What it's doing: nothing in particular, breathing, singing or blowing a bubble ring. */
    public enum Action {
        NONE, BREATHING, SINGING, RINGING
    }

    /** It blows a ring at the next person it sees. */
    private boolean eager;
    /** Not saved. */
    private int fetched;
    private int rings;

    public BelugaEntity(EntityType<? extends BelugaEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.MOVEMENT_SPEED, 0.15)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FleeGoal());
        goalSelector.addGoal(1, new BreatheGoal());
        goalSelector.addGoal(2, new BreedGoal(this, 1.2));
        goalSelector.addGoal(3, new FetchGoal());
        goalSelector.addGoal(4, new RingGoal());
        goalSelector.addGoal(5, new FeedGoal(5));
        goalSelector.addGoal(6, new HuntGoal());
        goalSelector.addGoal(7, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(8, new PodGoal());
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 10.0F, 0.1F));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CARRIED, ItemStack.EMPTY);
    }

    // --- What it is and what it's doing

    /** The name of its skin's texture: calves are slate, then grey, and it's white once it's grown. */
    public String coat() {
        return "beluga/" + (!isBaby() ? "white" : getAge() < AgeableMob.BABY_START_AGE / 2 ? "calf" : "grey");
    }

    public Action getAction() {
        int action = actionId();
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    @Override
    protected int breathingAction() {
        return Action.BREATHING.ordinal();
    }

    @Override
    protected SoundEvent voice() {
        return ArcticLife.BELUGA_SONG.get();
    }

    /** What it has in its mouth, or nothing. Works on the client too. */
    public ItemStack getCarried() {
        return entityData.get(DATA_CARRIED);
    }

    public void carry(ItemStack stack) {
        entityData.set(DATA_CARRIED, stack);
    }

    /** How many things it has brought people. */
    public int fetched() {
        return fetched;
    }

    public int rings() {
        return rings;
    }

    public void setEager(boolean eager) {
        this.eager = eager;
    }

    // --- Singing

    @Override
    public void playAmbientSound() {
        super.playAmbientSound();
        if (isInWater() && getAction() == Action.NONE) {
            act(Action.SINGING.ordinal(), 40);
        }
    }

    @Override
    public int getAmbientSoundInterval() {
        return 220;
    }

    // --- Fetching

    /** Whether it would fetch {@code item}: it's been in the water a while, and no beluga has just brought it. */
    public boolean wouldFetch(ItemEntity item) {
        return item.isAlive() && item.isInWater() && item.getAge() > LEAVE_BE && !(item.getOwner() instanceof BelugaEntity);
    }

    /** It gives {@code player} what it's carrying. */
    public void giveTo(Player player) {
        BehaviorUtils.throwItem(this, getCarried(), player.position().add(0.0, 0.3, 0.0));
        carry(ItemStack.EMPTY);
        fetched++;
        playSound(voice(), 1.0F, 1.3F);
        spray(ParticleTypes.HEART, position().add(0.0, getBbHeight() + 0.3, 0.0), 3, 0.4, 0.2, 0.02);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        spawnAtLocation(getCarried());
        carry(ItemStack.EMPTY);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return super.removeWhenFarAway(distanceToClosestPlayer) && getCarried().isEmpty();
    }

    // --- Calves

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        BelugaEntity calf = ArcticLife.BELUGA.get().create(level);
        if (calf != null) {
            calf.setTrusting(true);
        }
        return calf;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (!getCarried().isEmpty()) {
            tag.put("Carried", getCarried().save(registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        carry(tag.contains("Carried") ? ItemStack.parseOptional(registryAccess(), tag.getCompound("Carried")) : ItemStack.EMPTY);
    }

    // --- Goals

    /** It picks up what's lying in the water and brings it to whoever's nearest. */
    private final class FetchGoal extends Goal {
        @Nullable
        private ItemEntity item;
        @Nullable
        private Player friend;
        private int ticks;

        FetchGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Nullable
        private Player findFriend() {
            return nearest(Player.class, FRIEND_RANGE, player -> !player.isSpectator());
        }

        @Override
        public boolean canUse() {
            if (!isInWater() || isBaby()) {
                return false;
            }
            if (!getCarried().isEmpty()) {
                friend = findFriend();
                return true;
            }
            if (!isTrusting() || !ArcticLife.belugasFetch() || (tickCount + getId()) % 20 > 1) {
                return false;
            }
            friend = findFriend();
            if (friend == null) {
                return false;
            }
            item = null;
            List<ItemEntity> found = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(FETCH_RANGE), BelugaEntity.this::wouldFetch);
            for (ItemEntity one : found) {
                if ((item == null || one.distanceToSqr(BelugaEntity.this) < item.distanceToSqr(BelugaEntity.this)) && isClearTo(one.position())) {
                    item = one;
                }
            }
            return item != null;
        }

        @Override
        public boolean canContinueToUse() {
            return isInWater() && (!getCarried().isEmpty() || item != null && wouldFetch(item) && ticks < 400);
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (getCarried().isEmpty()) {
                if (item == null) {
                    return;
                }
                if (getBoundingBox().inflate(0.7).intersects(item.getBoundingBox())) {
                    carry(item.getItem().copy());
                    item.discard();
                    item = null;
                    ticks = 0;
                    return;
                }
                swimTo(item.position().add(0.0, -getBbHeight() * 0.4, 0.0), 1.7);
                return;
            }
            if (friend == null || !friend.isAlive() || friend.level() != level()) {
                if (ticks > 200) {
                    spawnAtLocation(getCarried()); // no one left to give it to
                    carry(ItemStack.EMPTY);
                }
                return;
            }
            getLookControl().setLookAt(friend);
            // As near as the water goes; from there it tosses it.
            double flat = friend.position().subtract(position()).horizontalDistance();
            if (flat < 2.6 || horizontalCollision && flat < 9.0 && ticks > 40 || ticks > 500) {
                giveTo(friend);
                return;
            }
            double top = surfaceOver(level(), BlockPos.containing(getX(), getY() + 0.2, getZ()));
            swimTo(new Vec3(friend.getX(), Math.min(friend.getY(), top - getBbHeight() * 0.85), friend.getZ()), 1.6);
        }

        @Override
        public void stop() {
            item = null;
            friend = null;
        }
    }

    /** With someone to show off to, it looks at them, purses its lips and blows them a ring of bubbles. */
    private final class RingGoal extends Goal {
        @Nullable
        private Player watcher;
        private Vec3 from = Vec3.ZERO;
        private Vec3 way = Vec3.ZERO;
        private int ticks;
        private boolean met;

        RingGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isInWater() || isBaby() || getAction() != Action.NONE || !eager && random.nextInt(reducedTickDelay(400)) != 0) {
                return false;
            }
            watcher = nearest(Player.class, 9.0, player -> !player.isSpectator() && isClearTo(player.position()));
            return watcher != null;
        }

        @Override
        public boolean canContinueToUse() {
            return watcher != null && watcher.isAlive() && ticks < RING_TIME + 30;
        }

        @Override
        public void start() {
            ticks = 0;
            met = false;
            eager = false;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (watcher == null) {
                return;
            }
            ticks++;
            Vec3 to = watcher.getEyePosition().subtract(getEyePosition());
            if (ticks < 30) {
                // Round to face them first.
                setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F, 9.0F));
                yBodyRot = getYRot();
                yHeadRot = getYRot();
                return;
            }
            if (ticks == 30) {
                act(Action.RINGING.ordinal(), RING_TIME);
                way = to.normalize();
                from = getEyePosition().add(way.scale(getBbWidth() * 0.9));
                playSound(ArcticLife.BUBBLE_RING.get(), 1.0F, 1.0F);
                rings++;
            }
            ring((ticks - 30) / (double) RING_TIME);
        }

        /** The ring, {@code along} its way from 0 to 1, opening out as it goes. */
        private void ring(double along) {
            if (along > 1.0 || !(level() instanceof ServerLevel level)) {
                return;
            }
            Vec3 middle = from.add(way.scale(along * RING_REACH));
            Vec3 right = way.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
            Vec3 up = right.cross(way);
            double wide = 0.25 + along * 0.7;
            for (int i = 0; i < 14; i++) {
                double angle = i / 14.0 * Mth.TWO_PI + along * 2.0;
                Vec3 at = middle.add(right.scale(Math.cos(angle) * wide)).add(up.scale(Math.sin(angle) * wide));
                level.sendParticles(ParticleTypes.BUBBLE, at.x, at.y, at.z, 1, 0.01, 0.01, 0.01, 0.0);
            }
            if (!met && watcher != null && watcher.isUnderWater() && watcher.getBoundingBox().inflate(0.6).contains(middle)) {
                met = true;
                breathOfAir(watcher);
            }
        }
    }

    /** A ring's worth of air for {@code player}. */
    public void breathOfAir(Player player) {
        player.setAirSupply(Math.min(player.getMaxAirSupply(), player.getAirSupply() + RING_AIR));
        spray(ParticleTypes.BUBBLE_POP, player.getEyePosition(), 10, 0.3, 0.3, 0.02);
        playSound(net.minecraft.sounds.SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 1.0F, 1.0F);
    }
}
