package io.github.reiko45.reikosfarming.sealife;

import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A shark: a great white, a hammerhead or a blacktip reef shark, each its own entity type (see {@link SeaLife}).
 *
 * <ul>
 *   <li>It never stops swimming. It hunts wild fish, and comes to chum on the water.</li>
 *   <li>Someone swimming, or out in a boat, makes it curious: it circles them a while with its fin out of the water ({@link CircleGoal}),
 *       and goes on its way.</li>
 *   <li>It only bites back ({@link BiteGoal}), except that a great white goes for a swimmer who's badly hurt ({@code sharksBite}).
 *       It gives anyone with a Shark Tooth Necklace, and anyone who has fed it, a wide berth.</li>
 *   <li>Fed a fish from the hand it sheds a Shark Tooth, now and then.</li>
 *   <li>It clears off when there's an orca about.</li>
 * </ul>
 */
public class SharkEntity extends SeaAnimal {
    /** How close someone in the water has to be for it to take an interest, in blocks. */
    public static final double CURIOUS = 18.0;
    /** How long it circles, and how long after that it doesn't care, in ticks. */
    public static final int CIRCLE_TIME = 300;
    public static final int CIRCLE_REST = 1200;
    /** How far off it circles. */
    public static final double CIRCLE_RADIUS = 5.0;
    /** How near an orca has to be to see it off. */
    public static final double ORCA_RANGE = 18.0;
    /** How long after it sheds a tooth it may shed another, in ticks. */
    public static final int TOOTH_TIME = 6000;
    /** How long it takes over a bite, in ticks, and how many it takes. */
    public static final int BITE_TIME = 10;
    public static final int BITES = 2;

    /** A kind of shark. */
    public enum Kind {
        GREAT_WHITE("great_white_shark", 0.17, 40.0, 7.0),
        HAMMERHEAD("hammerhead_shark", 0.16, 30.0, 5.0),
        REEF("reef_shark", 0.17, 16.0, 3.0);

        private final String name;
        private final double pace;
        private final double health;
        private final double bite;

        Kind(String name, double pace, double health, double bite) {
            this.name = name;
            this.pace = pace;
            this.health = health;
            this.bite = bite;
        }

        public String getSerializedName() {
            return name;
        }

        static Kind of(EntityType<?> type) {
            return type == SeaLife.REEF_SHARK.get() ? REEF : type == SeaLife.HAMMERHEAD_SHARK.get() ? HAMMERHEAD : GREAT_WHITE;
        }
    }

    /** What it's doing: swimming about, or circling someone. */
    public enum Action {
        NONE, CIRCLING
    }

    /** The entity event for a bite, as for a vanilla mob's attack. */
    private static final byte BITE_EVENT = 4;

    private long nextTooth = NEVER;
    private long nextCircle = NEVER;
    /** Bites taken, and circles swum. Not saved. */
    private int bites;
    private int circles;
    /** Client side: what's left of the bite it's taking, in ticks. */
    private int biteTicks;

    public SharkEntity(EntityType<? extends SharkEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes(Kind kind) {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, kind.health)
                .add(Attributes.MOVEMENT_SPEED, kind.pace)
                .add(Attributes.ATTACK_DAMAGE, kind.bite)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FleeGoal() {
            @Nullable
            @Override
            protected Vec3 danger() {
                WhaleEntity orca = nearest(WhaleEntity.class, ORCA_RANGE, whale -> whale.getKind() == WhaleEntity.Kind.ORCA && !whale.isBaby());
                return orca == null ? null : orca.position();
            }
        });
        goalSelector.addGoal(1, new BiteGoal());
        goalSelector.addGoal(2, new BreedGoal(this, 1.2));
        goalSelector.addGoal(3, new FeedGoal(5) {
            @Override
            protected void ate(SeaBaitEntity bait) {
                snap();
            }
        });
        goalSelector.addGoal(4, new HuntGoal());
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(6, new CircleGoal());
        goalSelector.addGoal(7, new CruiseGoal(0));
    }

    public Kind getKind() {
        return Kind.of(getType());
    }

    public Action getAction() {
        int action = actionId();
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    public void setAction(Action action) {
        setActionId(action.ordinal());
    }

    @Override
    protected float turnRate() {
        return getKind() == Kind.REEF ? 9.0F : 6.5F;
    }

    @Override
    protected int hungerTime() {
        return 8000;
    }

    @Override
    protected int shallowest() {
        return 0;
    }

    @Override
    protected int deepest() {
        return getKind() == Kind.REEF ? 5 : 9;
    }

    @Override
    public boolean eats(SeaBaitEntity.Kind kind) {
        return kind == SeaBaitEntity.Kind.CHUM;
    }

    @Override
    protected boolean isPrey(Entity prey) {
        return Shores.isWildFish(prey);
    }

    @Override
    protected void caught(Entity prey) {
        snap();
    }

    public int bites() {
        return bites;
    }

    public int circles() {
        return circles;
    }

    /** Its jaws open and shut. */
    private void snap() {
        level().broadcastEntityEvent(this, BITE_EVENT);
        playSound(SeaLife.SHARK_BITE.get(), 0.9F, getVoicePitch());
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == BITE_EVENT) {
            biteTicks = BITE_TIME;
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (biteTicks > 0) {
            biteTicks--;
        }
    }

    /** How wide open its jaws are, from 0 to 1. Client side. */
    public float jaws(float partialTick) {
        return biteTicks == 0 ? 0.0F : Mth.sin(Mth.clamp((biteTicks - partialTick) / BITE_TIME, 0.0F, 1.0F) * Mth.PI);
    }

    // --- Who it bites

    /** Whether it would never bite {@code someone}: they wear a Shark Tooth Necklace, or they've fed it. */
    public boolean leavesBe(LivingEntity someone) {
        return isTrusting() || someone instanceof Player player && SeaLife.hasNecklace(player);
    }

    /** Whether it's after {@code someone} in the water: they've hurt it, or it's a great white and they're badly hurt. */
    public boolean isAfter(LivingEntity someone) {
        if (!someone.isAlive() || !someone.isInWater() || someone.isPassenger() || isBaby() || level().getDifficulty() == Difficulty.PEACEFUL
                || someone instanceof Player player && (player.isCreative() || player.isSpectator()) || leavesBe(someone)) {
            return false;
        }
        if (someone == getLastHurtByMob() && tickCount - getLastHurtByMobTimestamp() < 200) {
            return true;
        }
        return getKind() == Kind.GREAT_WHITE && SeaLife.sharksBite() && someone instanceof Player
                && someone.getHealth() < someone.getMaxHealth() * 0.5F;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof Player player && !level().isClientSide() && !player.isCreative()) {
            setTrusting(false);
        }
        return super.hurt(source, amount);
    }

    // --- Hand feeding and pups

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Shores.FISH) || stack.is(SeaLife.CHUM.get());
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isFood(stack)) {
            return super.mobInteract(player, hand);
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction()) {
            if (isBaby()) {
                return result;
            }
            usePlayerItem(player, hand, stack); // it never says no
            heal(4.0F);
            result = InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (level() instanceof ServerLevel level && !isBaby()) {
            setTrusting(true);
            snap();
            shedTooth(level);
        }
        return result;
    }

    /** A tooth comes loose, with {@code sharkToothChance}, if it hasn't lost one lately. Returns whether it did. */
    public boolean shedTooth(ServerLevel level) {
        if (nextTooth != NEVER && level.getGameTime() < nextTooth || random.nextDouble() >= SeaLife.toothChance()) {
            return false;
        }
        nextTooth = level.getGameTime() + TOOTH_TIME;
        spawnAtLocation(new ItemStack(SeaLife.SHARK_TOOTH.get()), getBbHeight() * 0.5F);
        return true;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        Entity pup = getType().create(level);
        if (pup instanceof SharkEntity young) {
            young.setTrusting(true);
            return young;
        }
        return null;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(getBbWidth() * 1.6);
    }

    // --- Sounds: sharks are silent

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.DOLPHIN_HURT;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * (getKind() == Kind.REEF ? 1.25F : getKind() == Kind.HAMMERHEAD ? 1.0F : 0.85F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (nextTooth != NEVER) {
            tag.putLong("NextTooth", nextTooth);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        nextTooth = tag.contains("NextTooth") ? tag.getLong("NextTooth") : NEVER;
    }

    // --- Goals

    /** It comes at who it's after, bites, and wheels away before it comes again. After {@value #BITES} bites it's had enough. */
    private final class BiteGoal extends Goal {
        @Nullable
        private LivingEntity victim;
        private int taken;
        private int wheel;
        private int ticks;

        BiteGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isInWater() || (tickCount + getId()) % 10 > 1) {
                return false;
            }
            victim = nearest(LivingEntity.class, 20.0, SharkEntity.this::isAfter);
            return victim != null;
        }

        @Override
        public boolean canContinueToUse() {
            return victim != null && isAfter(victim) && taken < BITES && ticks < 600 && distanceToSqr(victim) < 900.0;
        }

        @Override
        public void start() {
            taken = 0;
            wheel = 0;
            ticks = 0;
        }

        @Override
        public void stop() {
            victim = null;
            if (taken >= BITES) {
                setLastHurtByMob(null);
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (victim == null) {
                return;
            }
            ticks++;
            if (wheel > 0) {
                wheel--;
                Vec3 away = position().subtract(victim.position()).multiply(1.0, 0.0, 1.0).normalize().yRot(0.6F).scale(7.0);
                swimTo(victim.position().add(away).add(0.0, -1.0, 0.0), 1.5);
                return;
            }
            swimTo(victim.position().add(0.0, victim.getBbHeight() * 0.4 - getBbHeight() * 0.5, 0.0), 2.1);
            if (getBoundingBox().inflate(0.5).intersects(victim.getBoundingBox())) {
                snap();
                doHurtTarget(victim);
                bites++;
                taken++;
                wheel = 40;
            }
        }
    }

    /** Someone swimming or out in a boat: it swims round them with its fin out of the water, and then loses interest. */
    private final class CircleGoal extends Goal {
        @Nullable
        private Player centre;
        private int ticks;

        CircleGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (isBaby() || !isInWater() || (tickCount + getId()) % 20 > 1 || nextCircle != NEVER && level().getGameTime() < nextCircle) {
                return false;
            }
            centre = nearest(Player.class, CURIOUS, player -> !player.isSpectator() && isAtSea(player));
            return centre != null;
        }

        private boolean isAtSea(Player player) {
            return player.isInWater() || player.getVehicle() != null && player.getVehicle().isInWater();
        }

        @Override
        public boolean canContinueToUse() {
            return centre != null && centre.isAlive() && ticks < CIRCLE_TIME && isAtSea(centre) && distanceToSqr(centre) < 900.0;
        }

        @Override
        public void start() {
            ticks = 0;
            circles++;
            setAction(Action.CIRCLING);
        }

        @Override
        public void stop() {
            centre = null;
            nextCircle = level().getGameTime() + CIRCLE_REST;
            setAction(Action.NONE);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (centre == null) {
                return;
            }
            ticks++;
            double angle = Math.atan2(getZ() - centre.getZ(), getX() - centre.getX()) + (getId() % 2 == 0 ? 0.55 : -0.55);
            double top = surfaceOver(level(), BlockPos.containing(getX(), getY() + 0.1, getZ()));
            // Just under, so the fin on its back cuts the top of the water.
            swimTo(new Vec3(centre.getX() + Math.cos(angle) * CIRCLE_RADIUS, top - getBbHeight() * 0.95, centre.getZ() + Math.sin(angle) * CIRCLE_RADIUS), 0.8);
        }
    }
}
