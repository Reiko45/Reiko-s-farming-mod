package io.github.reiko45.reikosfarming.desert;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A roadrunner: a long-legged, streaky cuckoo that would sooner run than fly. See {@link DesertAnimals}.
 *
 * <ul>
 *   <li>It can't see anything go by fast without racing it: someone riding, driving or sprinting past gets a roadrunner running
 *       alongside ({@link RaceGoal}).</li>
 *   <li>It hunts rattlesnakes, mice and creepy-crawlies ({@link HuntGoal}), and it's too quick for a snake to strike.</li>
 *   <li>Fed by hand, it remembers who fed it for a day, and brings them a present now and then ({@link GiftGoal}).</li>
 * </ul>
 */
public class RoadrunnerEntity extends DesertAnimal {
    /** How far off it sees something to race, and something to eat. */
    public static final double RACE_SIGHT = 14.0;
    public static final double HUNT_SIGHT = 12.0;
    /** How fast something must go for it to race, in blocks a tick. */
    public static final double FAST = 0.16;
    /** How long it races at the most, and how long till it'll race again, in ticks. */
    public static final int RACE_TIME = 400;
    public static final int RACE_AGAIN = 300;
    public static final int PECK_INTERVAL = 12;
    public static final float PECK = 3.0F;
    /** How long it's grateful for food, and the least time between its presents, in ticks. */
    public static final long GRATEFUL_TIME = 24000L;
    public static final int GIFT_INTERVAL = 2400;

    private static final List<String> COATS = List.of("greater", "lesser");
    private static final EntityDataAccessor<Boolean> DATA_RACING = SynchedEntityData.defineId(RoadrunnerEntity.class, EntityDataSerializers.BOOLEAN);

    @Nullable
    private UUID friend;
    private long gratefulUntil;
    private long nextGift;
    /** How many races it has run, and how many of its prey it has had. Not saved. */
    private int races;
    private int catches;
    /** Client side: how far its wings are out, 0 to 1. */
    private float flap;
    private float flapO;

    public RoadrunnerEntity(EntityType<? extends RoadrunnerEntity> type, Level level) {
        super(type, level);
        setDropChance(EquipmentSlot.MAINHAND, 2.0F); // what it's carrying in its beak
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.7));
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, LivingEntity.class, 7.0F, 1.4, 1.8, entity -> entity.getType().is(DesertAnimals.ROADRUNNER_THREATS)));
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(5, new HuntGoal());
        goalSelector.addGoal(6, new RaceGoal());
        goalSelector.addGoal(7, new GiftGoal());
        goalSelector.addGoal(8, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_RACING, false);
    }

    @Override
    public List<String> coatNames() {
        return COATS;
    }

    @Override
    protected int wildCoat(ServerLevelAccessor level, RandomSource random) {
        return random.nextInt(3) == 0 ? 1 : 0;
    }

    @Override
    public TagKey<Item> food() {
        return DesertAnimals.ROADRUNNER_FOOD;
    }

    /** Whether it's running flat out, neck stretched and tail streaming. Works on the client too. */
    public boolean isRacing() {
        return entityData.get(DATA_RACING);
    }

    private void setRacing(boolean racing) {
        entityData.set(DATA_RACING, racing);
    }

    public int races() {
        return races;
    }

    public int catches() {
        return catches;
    }

    // --- It would sooner run than fly, but it flutters down

    @Override
    public void aiStep() {
        super.aiStep();
        Vec3 motion = getDeltaMovement();
        if (!onGround() && motion.y < 0.0) {
            setDeltaMovement(motion.multiply(1.0, 0.65, 1.0));
        }
        if (level().isClientSide()) {
            flapO = flap;
            flap = Mth.approach(flap, onGround() || isInWater() ? 0.0F : 1.0F, 0.2F);
        }
    }

    /** Client side: how far its wings are out, 0 to 1. */
    public float getFlap(float partialTick) {
        return Mth.lerp(partialTick, flapO, flap);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    // --- Friends and presents

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean food = isFood(stack);
        InteractionResult result = super.mobInteract(player, hand);
        if (food && level() instanceof ServerLevel level) {
            if (!result.consumesAction()) {
                usePlayerItem(player, hand, stack);
                heal(2.0F);
            }
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY(1.0), getZ(), 3, 0.2, 0.2, 0.2, 0.0);
            befriend(player);
        }
        return food ? InteractionResult.sidedSuccess(level().isClientSide()) : result;
    }

    /** {@code player} has fed it: it's grateful for a day. */
    public void befriend(Player player) {
        if (friend == null || !friend.equals(player.getUUID()) || !isGrateful()) {
            nextGift = level().getGameTime() + GIFT_INTERVAL / 2 + random.nextInt(GIFT_INTERVAL / 2);
        }
        friend = player.getUUID();
        gratefulUntil = level().getGameTime() + GRATEFUL_TIME;
        setPersistenceRequired();
    }

    public boolean isGrateful() {
        return friend != null && level().getGameTime() < gratefulUntil;
    }

    /** Sets when it next thinks of a present, as a game time. */
    public void setNextGift(long time) {
        nextGift = time;
    }

    /** Whoever fed it, if they're about. */
    @Nullable
    private Player friendAbout() {
        return isGrateful() ? level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(24.0, 8.0, 24.0),
                player -> player.isAlive() && !player.isSpectator() && player.getUUID().equals(friend)).stream().findFirst().orElse(null) : null;
    }

    /** It finds a present and picks it up in its beak. Returns it. */
    public ItemStack findGift(ServerLevel level) {
        ItemStack gift = DesertAnimals.roll(level, DesertAnimals.ROADRUNNER_GIFT, this).stream().findFirst().orElse(ItemStack.EMPTY);
        setItemSlot(EquipmentSlot.MAINHAND, gift);
        return gift;
    }

    /** It sets what it's carrying down for {@code player}, and looks pleased with itself. */
    public void giveGift(ServerLevel level, Entity player) {
        ItemStack gift = getMainHandItem();
        if (gift.isEmpty()) {
            return;
        }
        setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        var dropped = spawnAtLocation(gift);
        if (dropped != null) {
            dropped.setPickUpDelay(10);
            dropped.setDeltaMovement(player.position().subtract(position()).normalize().scale(0.12).add(0.0, 0.15, 0.0));
        }
        playSound(DesertAnimals.ROADRUNNER_COO.get(), 1.0F, getVoicePitch());
        level.sendParticles(ParticleTypes.HEART, getX(), getY(1.2), getZ(), 1, 0.1, 0.1, 0.1, 0.0);
        nextGift = level.getGameTime() + GIFT_INTERVAL + random.nextInt(GIFT_INTERVAL);
    }

    // --- Hunting

    /** It pecks {@code prey}. A snake it doesn't finish off slides away from it. */
    public void peck(LivingEntity prey) {
        swing(InteractionHand.MAIN_HAND);
        playSound(DesertAnimals.ROADRUNNER_CLACK.get(), 0.9F, getVoicePitch());
        prey.hurt(damageSources().mobAttack(this), PECK);
        if (!prey.isAlive()) {
            catches++;
            heal(2.0F);
        } else if (prey instanceof RattlesnakeEntity snake) {
            snake.flee(position());
        }
    }

    // --- Sounds

    @Override
    protected SoundEvent getAmbientSound() {
        return random.nextInt(3) == 0 ? DesertAnimals.ROADRUNNER_CLACK.get() : DesertAnimals.ROADRUNNER_COO.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 260;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return DesertAnimals.ROADRUNNER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return DesertAnimals.ROADRUNNER_HURT.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.CHICKEN_STEP, 0.12F, 1.2F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (friend != null) {
            tag.putUUID("Friend", friend);
            tag.putLong("GratefulUntil", gratefulUntil);
            tag.putLong("NextGift", nextGift);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        friend = tag.hasUUID("Friend") ? tag.getUUID("Friend") : null;
        gratefulUntil = tag.getLong("GratefulUntil");
        nextGift = tag.getLong("NextGift");
    }

    // --- Goals

    /** It runs down {@link DesertAnimals#ROADRUNNER_PREY} and pecks it. */
    private final class HuntGoal extends Goal {
        @Nullable
        private LivingEntity prey;
        private int ticks;
        private int nextPeck;
        private int nextLook;

        HuntGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0) {
                return false;
            }
            nextLook = 10 + random.nextInt(10);
            if (isBaby() || isInLove() || !getMainHandItem().isEmpty()) {
                return false;
            }
            prey = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(HUNT_SIGHT, 3.0, HUNT_SIGHT),
                            entity -> entity.isAlive() && entity.getType().is(DesertAnimals.ROADRUNNER_PREY) && !entity.hasCustomName()).stream()
                    .min(Comparator.comparingDouble(RoadrunnerEntity.this::distanceToSqr)).orElse(null);
            return prey != null;
        }

        @Override
        public boolean canContinueToUse() {
            return prey != null && prey.isAlive() && ticks < 400 && distanceToSqr(prey) < Mth.square(HUNT_SIGHT * 1.5);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            nextPeck = 0;
        }

        @Override
        public void stop() {
            prey = null;
            nextLook = ticks >= 400 ? 600 : 40;
            setRacing(false);
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (prey == null) {
                return;
            }
            nextPeck--;
            getLookControl().setLookAt(prey, 40.0F, 40.0F);
            double away = distanceToSqr(prey);
            setRacing(away > 9.0);
            if (away < 2.0) {
                if (nextPeck <= 0) {
                    nextPeck = PECK_INTERVAL;
                    peck(prey);
                }
            } else if (ticks % 5 == 0) {
                getNavigation().moveTo(getNavigation().createPath(prey, 0), 1.6);
            }
            ticks++;
        }
    }

    /** Something goes by fast, and it's off after it, to run alongside till one of them has had enough. */
    private final class RaceGoal extends Goal {
        /** How long it watches someone to see how fast they're going, in ticks. */
        private static final int WATCH = 6;

        @Nullable
        private Player watched;
        private Vec3 seenAt = Vec3.ZERO;
        private long seenTime;
        @Nullable
        private Player rival;
        private Vec3 pace = Vec3.ZERO;
        private Vec3 last = Vec3.ZERO;
        private int side;
        private int ticks;
        private int slow;
        private long raceAgain;

        RaceGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        /** Whoever's sprinting or riding near it; not one that's got off lightly in spectator. */
        private boolean mightRace(Player player) {
            return player.isAlive() && !player.isSpectator() && (player.isSprinting() || player.isPassenger())
                    && distanceToSqr(player) < RACE_SIGHT * RACE_SIGHT;
        }

        @Override
        public boolean canUse() {
            long now = level().getGameTime();
            if (now < raceAgain || isBaby() || isInLove() || !onGround()) {
                return false;
            }
            if (watched != null && now - seenTime >= WATCH) {
                Player seen = watched;
                watched = null;
                double speed = seen.position().subtract(seenAt).horizontalDistance() / (now - seenTime);
                if (now - seenTime < 3 * WATCH && mightRace(seen) && speed > FAST) {
                    rival = seen;
                    return true;
                }
            }
            if (watched == null) {
                watched = level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(RACE_SIGHT, 5.0, RACE_SIGHT), this::mightRace).stream()
                        .min(Comparator.comparingDouble(RoadrunnerEntity.this::distanceToSqr)).orElse(null);
                if (watched != null) {
                    seenAt = watched.position();
                    seenTime = now;
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return rival != null && rival.isAlive() && ticks < RACE_TIME && slow < 30 && distanceToSqr(rival) < 24.0 * 24.0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            slow = 0;
            races++;
            side = random.nextBoolean() ? 1 : -1;
            last = rival != null ? rival.position() : position();
            pace = Vec3.ZERO;
            setRacing(true);
            playSound(DesertAnimals.ROADRUNNER_CLACK.get(), 1.0F, getVoicePitch());
        }

        @Override
        public void stop() {
            rival = null;
            raceAgain = level().getGameTime() + RACE_AGAIN + random.nextInt(RACE_AGAIN);
            setRacing(false);
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (rival == null) {
                return;
            }
            Vec3 at = rival.position();
            pace = pace.scale(0.7).add(at.subtract(last).multiply(0.3, 0.0, 0.3));
            last = at;
            double speed = pace.length();
            slow = speed < FAST / 2.0 && ticks > 10 ? slow + 1 : 0;
            if (ticks % 5 == 0 && speed > 0.02) {
                // A little ahead of them, and to one side.
                Vec3 ahead = pace.normalize();
                Vec3 to = at.add(ahead.scale(4.0 + speed * 8.0)).add(ahead.yRot(Mth.HALF_PI).scale(2.0 * side));
                double gap = to.subtract(position()).horizontalDistance();
                getNavigation().moveTo(to.x, to.y, to.z, Mth.clamp(1.2 + speed * 1.6 + gap * 0.05, 1.3, 2.6));
            }
            ticks++;
        }
    }

    /** Grateful, it finds a present and runs up with it in its beak. */
    private final class GiftGoal extends Goal {
        @Nullable
        private Player player;
        private int ticks;

        GiftGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!(level() instanceof ServerLevel level) || isBaby() || random.nextInt(reducedTickDelay(20)) != 0) {
                return false;
            }
            if (getMainHandItem().isEmpty()) {
                if (level.getGameTime() < nextGift || friendAbout() == null) {
                    return false;
                }
                if (random.nextDouble() >= DesertAnimals.roadrunnerGiftChance() || findGift(level).isEmpty()) {
                    nextGift = level.getGameTime() + GIFT_INTERVAL;
                    return false;
                }
            }
            player = friendAbout();
            return player != null;
        }

        @Override
        public boolean canContinueToUse() {
            return player != null && player.isAlive() && !getMainHandItem().isEmpty() && ticks < 600;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void stop() {
            player = null;
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (player == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            getLookControl().setLookAt(player);
            if (distanceToSqr(player) < 5.0) {
                giveGift(level, player);
            } else if (ticks++ % 10 == 0) {
                getNavigation().moveTo(player, 1.4);
            }
        }
    }
}
