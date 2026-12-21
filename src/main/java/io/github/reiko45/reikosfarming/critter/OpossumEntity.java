package io.github.reiko45.reikosfarming.critter;

import io.github.reiko45.reikosfarming.guinea.Ticks;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * An opossum: a pale grey, rough-coated animal with a long white face, a pink nose, black paper-thin ears, black legs with
 * pink hands and a long, bare, pink tail. See {@link NightCritters}.
 *
 * <ul>
 *   <li>At night it picks the ticks off livestock within {@code nightCritterRadius} blocks of it (see {@link Ticks}), and eats
 *       carrion and rotten eggs lying about ({@code reikosfarming:opossum_scavenges}).</li>
 *   <li>Frightened (a dog, cat, fox or wolf close, a player sprinting at it or grabbing at it, a blow) it keels over and plays
 *       dead: it lies on its side with its mouth open and its tongue out, gives off a musky smell, and won't stir for at least
 *       {@value #PLAY_DEAD_TIME} ticks, and then not until nothing's been near for {@value #CALM_TIME}. Anything hunting it
 *       loses interest. Then it gets up and hurries off.</li>
 *   <li>Its joeys ride on its back, up to {@value #MAX_JOEYS} of them, until they're grown.</li>
 *   <li>It's tempted by, and breeds on, fruit, berries and eggs, and goes into a trap baited with them.</li>
 * </ul>
 */
public class OpossumEntity extends NightCritter {
    /** The least time it plays dead for, in ticks. */
    public static final int PLAY_DEAD_TIME = 200;
    /** How long nothing must be near before it gets up, in ticks. */
    public static final int CALM_TIME = 60;
    /** How far round it something must be to keep it playing dead, in blocks. */
    public static final double WATCH_RANGE = 8.0;
    /** How close a dog, cat or the like makes it play dead, in blocks. */
    public static final double THREAT_RANGE = 3.0;
    /** How many joeys ride on its back. */
    public static final int MAX_JOEYS = 4;
    /** How long it takes to groom the ticks off an animal, or eat what it found, in ticks. */
    public static final int EAT_TIME = 30;

    private static final EntityDataAccessor<Boolean> DATA_PLAYING_DEAD = SynchedEntityData.defineId(OpossumEntity.class,
            EntityDataSerializers.BOOLEAN);
    private static final List<String> COATS = List.of("grey", "dark", "pale");
    /** Where joeys sit on its back, across and along, in blocks. */
    private static final double[][] SEATS = {{-0.1, 0.12}, {0.1, -0.05}, {-0.08, -0.2}, {0.09, 0.28}};

    /** Ticks it must still lie there, and ticks nothing's been near it. */
    private int deadTicks;
    private int calmTicks;
    @Nullable
    private Vec3 frightFrom;
    /** How many times it has played dead, groomed ticks off an animal and eaten carrion. Not saved. */
    private int faints;
    private int groomed;
    private int scavenged;
    /** Client side: how far it has keeled over, 0 to 1. */
    private float keel;
    private float oKeel;

    public OpossumEntity(EntityType<? extends OpossumEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void addOwnGoals(GoalSelector goals) {
        goals.addGoal(4, new ForageGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PLAYING_DEAD, false);
    }

    @Override
    public List<String> variantNames() {
        return COATS;
    }

    /** Grey mostly, a quarter in the dark coat, and one in thirty a pale, near-white one. */
    @Override
    protected int wildVariant(RandomSource random) {
        int roll = random.nextInt(60);
        return roll < 2 ? 2 : roll < 17 ? 1 : 0;
    }

    // --- Playing dead

    /** Whether it's lying there playing dead. Works on the client too. */
    public boolean isPlayingDead() {
        return entityData.get(DATA_PLAYING_DEAD);
    }

    /** It keels over and plays dead, for {@value #PLAY_DEAD_TIME} ticks at the least, frightened by {@code from}. */
    public void playDead(@Nullable Entity from) {
        if (level().isClientSide()) {
            return;
        }
        setAsleep(false);
        deadTicks = Math.max(deadTicks, PLAY_DEAD_TIME + random.nextInt(PLAY_DEAD_TIME));
        calmTicks = 0;
        if (from != null) {
            frightFrom = from.position();
        }
        if (!isPlayingDead()) {
            entityData.set(DATA_PLAYING_DEAD, true);
            getNavigation().stop();
            playSound(NightCritters.OPOSSUM_HISS.get(), 0.8F, getVoicePitch());
            faints++;
            loseHunters();
        }
    }

    /** It gets up, and hurries off away from what frightened it. */
    public void getUp() {
        if (!isPlayingDead()) {
            return;
        }
        entityData.set(DATA_PLAYING_DEAD, false);
        deadTicks = 0;
        calmTicks = 0;
        startle(frightFrom != null ? frightFrom : position(), FLEE_TIME);
    }

    /** How many times it has played dead. Not saved. */
    public int faints() {
        return faints;
    }

    /** Anything hunting it loses interest: it's dead, isn't it? */
    private void loseHunters() {
        for (Mob mob : level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(16.0), mob -> mob.getTarget() == this)) {
            mob.setTarget(null);
            mob.getNavigation().stop();
        }
    }

    /** Playing dead, it doesn't move. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isPlayingDead();
    }

    /** It can't be woken from playing dead by its own fright; anything else that frightens it makes it play dead. */
    @Override
    protected void onHurt(DamageSource source) {
        playDead(source.getEntity());
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            oKeel = keel;
            keel += Mth.clamp((isPlayingDead() ? 1.0F : 0.0F) - keel, -0.15F, 0.25F);
            return;
        }
        if (isBaby()) {
            climbOnMother();
        }
        if ((tickCount + getId()) % 5 != 0) {
            return;
        }
        if (isPlayingDead()) {
            if (deadTicks > 0) {
                deadTicks -= 5;
            }
            LivingEntity near = nearestThreat(WATCH_RANGE);
            calmTicks = near == null ? calmTicks + 5 : 0;
            if (near != null) {
                frightFrom = near.position();
            }
            if ((tickCount + getId()) % 20 == 0) {
                loseHunters();
                if (level() instanceof ServerLevel level) {
                    level.sendParticles(ParticleTypes.MYCELIUM, getX(), getY() + 0.3, getZ(), 3, 0.3, 0.15, 0.3, 0.0);
                }
            }
            if (deadTicks <= 0 && calmTicks >= CALM_TIME) {
                getUp();
            }
            return;
        }
        if (isPassenger()) {
            return; // a joey on its mother's back is safe there
        }
        LivingEntity threat = nearestThreat(THREAT_RANGE);
        if (threat != null && !isFleeing()) {
            playDead(threat);
        }
    }

    // --- Joeys

    /** A joey without a ride climbs onto the back of a grown opossum beside it that has room. */
    private void climbOnMother() {
        if (isPassenger() || (tickCount + getId()) % 20 != 0 || isPlayingDead() || isAsleep()) {
            return;
        }
        List<OpossumEntity> mothers = level().getEntitiesOfClass(OpossumEntity.class, getBoundingBox().inflate(1.5),
                other -> other != this && !other.isBaby() && other.isAlive() && other.canCarryJoey(this));
        mothers.stream().min(Comparator.comparingDouble(this::distanceToSqr)).ifPresent(mother -> startRiding(mother, true));
    }

    /** Whether {@code joey} can ride on its back: a young opossum, and there's room. */
    public boolean canCarryJoey(Entity joey) {
        return joey instanceof OpossumEntity opossum && opossum.isBaby() && !isBaby() && getPassengers().size() < MAX_JOEYS;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return canCarryJoey(passenger);
    }

    /** Its joeys hang on; they don't steer. */
    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return null;
    }

    /** Each joey has its own place along its back. */
    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float partialTick) {
        int index = Math.max(0, getPassengers().indexOf(passenger)) % SEATS.length;
        double[] seat = SEATS[index];
        double height = dimensions.height() * (isPlayingDead() ? 0.55 : 0.82);
        return new Vec3(seat[0], height, seat[1]).yRot(-yBodyRot * Mth.DEG_TO_RAD);
    }

    /** A joey that grows up gets down. */
    @Override
    protected void ageBoundaryReached() {
        super.ageBoundaryReached();
        if (!isBaby() && isPassenger() && !level().isClientSide()) {
            stopRiding();
        }
    }

    // --- Foraging

    /** It grooms the ticks off {@code animal} and eats them. */
    void groom(Animal animal) {
        if (Ticks.remove(animal)) {
            groomed++;
            playSound(NightCritters.OPOSSUM_CLICK.get(), 0.6F, getVoicePitch());
        }
    }

    /** It eats one of what's lying in {@code item}. */
    void scavenge(ItemEntity item) {
        ItemStack stack = item.getItem();
        if (stack.isEmpty() || !(level() instanceof ServerLevel level)) {
            return;
        }
        level.sendParticles(new net.minecraft.core.particles.ItemParticleOption(ParticleTypes.ITEM, stack.copyWithCount(1)),
                item.getX(), item.getY() + 0.2, item.getZ(), 6, 0.1, 0.05, 0.1, 0.05);
        playSound(SoundEvents.FOX_EAT, 0.7F, getVoicePitch());
        stack.shrink(1);
        if (stack.isEmpty()) {
            item.discard();
        } else {
            item.setItem(stack);
        }
        heal(1.0F);
        scavenged++;
    }

    /** How many animals it has groomed ticks off, and things it has scavenged. Not saved. */
    public int groomed() {
        return groomed;
    }

    public int scavenged() {
        return scavenged;
    }

    // --- Players

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand == InteractionHand.MAIN_HAND && stack.isEmpty()) {
            if (!level().isClientSide()) {
                if (isPlayingDead()) {
                    player.displayClientMessage(Component.translatable("entity.reikosfarming.opossum.playing_dead"), true);
                } else if (player.isSecondaryUseActive()) {
                    getLookControl().setLookAt(player);
                    playSound(NightCritters.OPOSSUM_CLICK.get(), 0.6F, getVoicePitch());
                    player.displayClientMessage(Component.translatable(isAsleep() ? "entity.reikosfarming.opossum.asleep"
                            : "entity.reikosfarming.opossum.sniffs"), true);
                } else {
                    playDead(player);
                    player.displayClientMessage(Component.translatable("entity.reikosfarming.opossum.keels_over"), true);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (isFood(stack) && (isAsleep() || isPlayingDead())) {
            return InteractionResult.PASS;
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(NightCritters.OPOSSUM_FOOD);
    }

    @Override
    public boolean isBait(ItemStack stack) {
        return stack.is(NightCritters.OPOSSUM_FOOD);
    }

    @Override
    public boolean wantsBait() {
        return super.wantsBait() && !isPlayingDead() && getPassengers().isEmpty();
    }

    /** How far it has keeled over onto its side, 0 to 1. Client side. */
    public float getKeel(float partialTick) {
        return Mth.lerp(partialTick, oKeel, keel);
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() || isPlayingDead() ? null : NightCritters.OPOSSUM_CLICK.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return NightCritters.OPOSSUM_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return NightCritters.OPOSSUM_DEATH.get();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (isPlayingDead()) {
            tag.putInt("PlayingDead", Math.max(1, deadTicks));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("PlayingDead")) {
            entityData.set(DATA_PLAYING_DEAD, true);
            deadTicks = tag.getInt("PlayingDead");
        }
    }

    /**
     * At night it looks for livestock with ticks and carrion or rotten eggs lying about within {@code nightCritterRadius} blocks,
     * goes to the nearest, and grooms the ticks off or eats it.
     */
    private final class ForageGoal extends Goal {
        private static final int LOOK_INTERVAL = 40;
        private static final int GIVE_UP_TIME = 240;
        private static final int IGNORE_TIME = 600;
        private static final double ANIMAL_REACH = 1.2;
        private static final double ITEM_REACH = 1.0;

        private final Map<Entity, Long> ignored = new HashMap<>();
        @Nullable
        private Entity food;
        private int ticks;
        private int eating;
        private int nextLook;
        private boolean done;

        ForageGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isOut() || isBaby() || isInLove() || isFleeing() || isPlayingDead() || !(level() instanceof ServerLevel level)) {
                return false;
            }
            if (--nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(LOOK_INTERVAL) + random.nextInt(20);
            long now = level.getGameTime();
            ignored.values().removeIf(until -> until < now);
            int radius = NightCritters.critterForageRadius();
            AABB around = getBoundingBox().inflate(radius, 3.0, radius);
            Vec3 at = position();
            Entity best = null;
            double bestDistance = Double.MAX_VALUE;
            for (Animal animal : level.getEntitiesOfClass(Animal.class, around, animal -> animal.isAlive() && Ticks.hasTicks(animal)
                    && !ignored.containsKey(animal))) {
                double distance = animal.distanceToSqr(at);
                if (distance < bestDistance && distance <= (double) radius * radius) {
                    best = animal;
                    bestDistance = distance;
                }
            }
            for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, around, item -> item.isAlive()
                    && item.getItem().is(NightCritters.OPOSSUM_SCAVENGES) && !ignored.containsKey(item))) {
                double distance = item.distanceToSqr(at);
                if (distance < bestDistance && distance <= (double) radius * radius) {
                    best = item;
                    bestDistance = distance;
                }
            }
            food = best;
            return food != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !done && food != null && food.isAlive() && isOut() && !isFleeing() && !isPlayingDead();
        }

        @Override
        public void start() {
            ticks = 0;
            eating = 0;
            done = false;
            walk();
        }

        private void walk() {
            if (food instanceof ItemEntity) {
                // Right up to it: a path to an entity stops a block short.
                getNavigation().moveTo(getNavigation().createPath(food.blockPosition(), 0), 1.1);
            } else if (food != null) {
                getNavigation().moveTo(food, 1.1);
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (food == null || !(level() instanceof ServerLevel level)) {
                done = true;
                return;
            }
            if (food instanceof Animal animal && !Ticks.hasTicks(animal)) {
                done = true; // combed out, or pecked off by a guinea fowl first
                return;
            }
            ticks++;
            double reach = food instanceof ItemEntity ? ITEM_REACH : ANIMAL_REACH + food.getBbWidth() / 2.0;
            double dx = food.getX() - getX();
            double dz = food.getZ() - getZ();
            if (dx * dx + dz * dz > reach * reach || Math.abs(food.getY() - getY()) > 1.5) {
                if (ticks > GIVE_UP_TIME) {
                    ignored.put(food, level.getGameTime() + IGNORE_TIME);
                    done = true;
                } else if (ticks % 10 == 0 || getNavigation().isDone()) {
                    walk();
                }
                return;
            }
            getNavigation().stop();
            getLookControl().setLookAt(food);
            if (++eating >= EAT_TIME) {
                if (food instanceof Animal animal) {
                    groom(animal);
                } else if (food instanceof ItemEntity item) {
                    scavenge(item);
                }
                done = true;
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
            food = null;
        }
    }
}
