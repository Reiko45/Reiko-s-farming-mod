package io.github.reiko45.reikosfarming.savanna;

import io.github.reiko45.reikosfarming.bear.Bears;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * An animal of the savanna's herds: an elephant, giraffe, zebra or rhino, and those of the wider plains (see
 * {@link io.github.reiko45.reikosfarming.plains.Plains}).
 *
 * <ul>
 *   <li>A herd keeps together round its leader, usually its oldest cow, and takes fright together: at anyone who hurts one of them,
 *       and at a big cat that shows itself within {@value #CAT_RANGE} blocks. Grown elephants and rhinos fear nothing.</li>
 *   <li>They're wild. Food held out wins one over now and then ({@code safariTrustChance}); one that trusts people doesn't mind
 *       them close, comes along on a lead, breeds, and is left alone by the big cats.</li>
 *   <li>Wild herds look after themselves: every day a grown female with a male about may have a calf or a foal
 *       ({@code wildHerdBirthChance}), until the herd is {@value #HERD_FULL} strong, or as many as its kind likes
 *       ({@link #herdFull()}).</li>
 * </ul>
 */
public abstract class HerdAnimal extends SafariAnimal {
    /** How far round its leader a herd grazes, and how close it comes back to, in blocks. */
    public static final double HERD_SPREAD = 12.0;
    private static final double HERD_CLOSE = 6.0;
    /** How far off the rest of its herd can be. */
    public static final double HERD_SEARCH = 28.0;
    /** How near a big cat may show itself before the herd's off. */
    public static final double CAT_RANGE = 8.0;
    /** How long a frightened herd runs, in ticks. */
    public static final int BOLT_TIME = 140;
    /** How big a herd grows by itself. */
    public static final int HERD_FULL = 8;
    private static final byte WON_OVER = 18;
    private static final byte STILL_WARY = 6;

    private static final EntityDataAccessor<Boolean> DATA_TRUSTING = SynchedEntityData.defineId(HerdAnimal.class, EntityDataSerializers.BOOLEAN);

    /** The last day it might have had a calf. */
    private long birthDay = Long.MIN_VALUE;

    protected HerdAnimal(EntityType<? extends HerdAnimal> type, Level level) {
        super(type, level);
    }

    // --- What each kind says about itself

    /** What it eats, breeds on, follows and is won over with. */
    protected abstract TagKey<Item> food();

    /** How far off a wild one keeps from people without food for it in hand, in blocks; 0 if it doesn't. */
    protected abstract float shyDistance();

    /** Whether it's afraid of the big cats. */
    protected boolean fearsCats() {
        return true;
    }

    /** How near a big cat may show itself before it's off, with the herd. */
    protected double catRange() {
        return CAT_RANGE;
    }

    /** Whether it gives {@code hunter} the slip just as that strikes at it. */
    public boolean slips(SafariAnimal hunter) {
        return false;
    }

    /** Whether it's lying low where no hunter finds it, or is no use to one as it is. Works on the client too. */
    public boolean isHidden() {
        return false;
    }

    /** Whether a grown one is so big that no big cat gets in its way. */
    public boolean isGiant() {
        return false;
    }

    /** How many strong a herd of its kind grows by itself. */
    protected int herdFull() {
        return HERD_FULL;
    }

    /** The chance that eating {@code food} out of someone's hand wins it over. */
    protected double trustChance(ItemStack food) {
        return Savanna.trustChance();
    }

    /** What it cries as the herd takes fright. */
    protected abstract SoundEvent getAlarmSound();

    @Override
    protected void addOwnGoals() {
        goalSelector.addGoal(4, new ShyGoal());
        goalSelector.addGoal(5, new BreedGoal(this, 1.0));
        goalSelector.addGoal(6, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(8, new FollowParentGoal(this, 1.15));
        goalSelector.addGoal(9, new KeepWithHerdGoal());
        goalSelector.addGoal(11, new GrazeGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TRUSTING, false);
    }

    // --- Trust

    /** Whether it has been won over, or was born to one that had. Works on the client too. */
    public boolean isTrusting() {
        return entityData.get(DATA_TRUSTING);
    }

    public void setTrusting(boolean trusting) {
        entityData.set(DATA_TRUSTING, trusting);
        if (trusting) {
            setTarget(null);
            setWarning(false);
        }
    }

    @Override
    public boolean isWild() {
        return !isTrusting();
    }

    /** One that trusts people doesn't mind them near it, and none minds someone holding out food. */
    @Override
    protected boolean minds(Player player) {
        return !isTrusting() && !holdsFood(player);
    }

    private boolean holdsFood(Player player) {
        return isFood(player.getMainHandItem()) || isFood(player.getOffhandItem());
    }

    /** Whether this wild one keeps away from {@code player}: someone in plain sight without food for it. */
    public boolean scares(LivingEntity player) {
        return !isTrusting() && !isLeashed() && player instanceof Player someone && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(someone)
                && !holdsFood(someone) && !(someone.isCrouching() && distanceToSqr(someone) > shyDistance() * shyDistance() * 0.25);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(food());
    }

    @Override
    public boolean canFallInLove() {
        return isTrusting() && super.canFallInLove();
    }

    @Override
    public boolean canBeLeashed() {
        return isTrusting();
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isTrusting() && isFood(stack)) {
            if (!level().isClientSide()) {
                boolean won = random.nextDouble() < trustChance(stack);
                usePlayerItem(player, hand, stack);
                appease();
                if (won) {
                    setTrusting(true);
                    setPersistenceRequired();
                }
                level().broadcastEntityEvent(this, won ? WON_OVER : STILL_WARY);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == STILL_WARY) {
            puff(ParticleTypes.SMOKE);
        } else if (id == WON_OVER) {
            puff(ParticleTypes.HEART);
        } else {
            super.handleEntityEvent(id);
        }
    }

    private void puff(ParticleOptions particle) {
        for (int i = 0; i < 7; i++) {
            level().addParticle(particle, getRandomX(0.8), getRandomY() + 0.5, getRandomZ(0.8), random.nextGaussian() * 0.02,
                    random.nextGaussian() * 0.02, random.nextGaussian() * 0.02);
        }
    }

    // --- The herd

    /** The others of its herd: its kind within {@value #HERD_SEARCH} blocks. */
    public List<HerdAnimal> herd() {
        return level().getEntitiesOfClass(HerdAnimal.class, getBoundingBox().inflate(HERD_SEARCH, 16.0, HERD_SEARCH),
                other -> other != this && other.isAlive() && other.getType() == getType());
    }

    /** Whom the herd follows: its oldest cow (or bull, in a herd of bulls). May be this one itself. */
    public HerdAnimal leader() {
        HerdAnimal leader = this;
        for (HerdAnimal other : herd()) {
            if (leads(other, leader)) {
                leader = other;
            }
        }
        return leader;
    }

    /** Whether {@code one} goes before {@code other}: the grown before the young, cows before bulls, and the older first. */
    protected static boolean leads(HerdAnimal one, HerdAnimal other) {
        if (one.isBaby() != other.isBaby()) {
            return !one.isBaby();
        }
        if (one.isMale() != other.isMale()) {
            return !one.isMale();
        }
        return one.getId() < other.getId();
    }

    /** The herd takes fright at something at {@code from}: this one cries out, and they all run. Returns how many ran with it. */
    public int alarmHerd(Vec3 from) {
        playSound(getAlarmSound(), 1.4F, getVoicePitch());
        bolt(from);
        List<HerdAnimal> herd = herd();
        herd.forEach(other -> other.bolt(from));
        return herd.size();
    }

    /** It runs from {@code from}, with the herd; one that isn't afraid of anything stays where it is. */
    public void bolt(Vec3 from) {
        if (!isLeashed() && !isPassenger()) {
            startle(from, BOLT_TIME);
        }
    }

    /** The nearest big cat it can see too near for comfort: one that isn't asleep, or creeping about unseen. Null if there's none. */
    @Nullable
    public SafariAnimal seesHunter() {
        if (!fearsCats()) {
            return null;
        }
        double range = catRange();
        return level().getEntitiesOfClass(SafariAnimal.class, getBoundingBox().inflate(range, 4.0, range),
                        other -> other.isHunter() && other.isAlive() && !other.isBaby() && !other.isAsleep() && !other.isCrouched()
                                && distanceToSqr(other) <= range * range && hasLineOfSight(other))
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide() && isAlive() && source.getEntity() instanceof LivingEntity attacker) {
            if (charges() && !isBaby()) {
                chargeAfterWarning(attacker);
            } else {
                alarmHerd(attacker.position());
            }
        }
        return hurt;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if ((tickCount + getId()) % 10 == 0 && !isFleeing()) {
            SafariAnimal hunter = seesHunter();
            if (hunter != null) {
                alarmHerd(hunter.position());
            }
        }
        long day = Bears.dayOf(level);
        if (day != birthDay) {
            if (birthDay != Long.MIN_VALUE) {
                newDay(level);
            }
            birthDay = day;
        }
    }

    // --- Calves and foals

    /** A new day: a grown wild female in a herd that isn't full, with a male about, may have a calf. Returns it, or null. */
    @Nullable
    public SafariAnimal newDay(ServerLevel level) {
        if (isTrusting() || isBaby() || isMale() || random.nextDouble() >= Savanna.birthChance()) {
            return null;
        }
        List<HerdAnimal> herd = herd();
        if (herd.size() + 1 >= herdFull()) {
            return null;
        }
        return herd.stream().filter(other -> other.isMale() && !other.isBaby()).findFirst().map(bull -> bearYoung(level, bull)).orElse(null);
    }

    /** One bred by hand trusts people from the start. */
    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        AgeableMob young = super.getBreedOffspring(level, partner);
        if (young instanceof HerdAnimal calf) {
            calf.setTrusting(isTrusting());
        }
        return young;
    }

    /** The herd it's spawned with shares a coat: it's a kind of its own. */
    private static final class HerdData extends AgeableMob.AgeableMobGroupData {
        private final String coat;

        HerdData(String coat) {
            super(0.3F);
            this.coat = coat;
        }
    }

    /** A wild one's coat, spawned with a herd. */
    protected String wildCoat() {
        return coats().get(random.nextInt(coats().size()));
    }

    /** Out of how many of a wild herd one is a male. */
    protected int cowsPerBull() {
        return 3;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        HerdData herd = groupData instanceof HerdData data ? data : new HerdData(wildCoat());
        setCoat(herd.coat);
        // The second of every herd is a bull, so it has a future.
        setMale(herd.getGroupSize() == 1 || random.nextInt(cowsPerBull()) == 0);
        return super.finalizeSpawn(level, difficulty, spawnType, herd);
    }

    // --- The rest

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Trusting", isTrusting());
        if (birthDay != Long.MIN_VALUE) {
            tag.putLong("BirthDay", birthDay);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setTrusting(tag.getBoolean("Trusting"));
        birthDay = tag.contains("BirthDay") ? tag.getLong("BirthDay") : Long.MIN_VALUE;
    }

    // --- Goals

    /** A wild one moves off when people come near. */
    private final class ShyGoal extends AvoidEntityGoal<Player> {
        ShyGoal() {
            super(HerdAnimal.this, Player.class, Math.max(1.0F, HerdAnimal.this.shyDistance()), 1.1, 1.5, HerdAnimal.this::scares);
        }

        @Override
        public boolean canUse() {
            return shyDistance() > 0.0F && getTarget() == null && super.canUse();
        }
    }

    /** One that has strayed too far goes back to its herd's leader. */
    private final class KeepWithHerdGoal extends Goal {
        @Nullable
        private HerdAnimal leader;
        private int nextLook;
        private int repath;

        KeepWithHerdGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || isLeashed() || isTrusting()) {
                return false;
            }
            nextLook = reducedTickDelay(60 + random.nextInt(40));
            leader = leader();
            return leader != HerdAnimal.this && distanceToSqr(leader) > HERD_SPREAD * HERD_SPREAD;
        }

        @Override
        public boolean canContinueToUse() {
            return leader != null && leader.isAlive() && distanceToSqr(leader) > HERD_CLOSE * HERD_CLOSE && !getNavigation().isStuck();
        }

        @Override
        public void start() {
            repath = 0;
        }

        @Override
        public void tick() {
            if (leader != null && --repath <= 0) {
                repath = adjustedTickDelay(20);
                getNavigation().moveTo(leader, 1.0);
            }
        }

        @Override
        public void stop() {
            leader = null;
            getNavigation().stop();
        }
    }

    /** Whether it could put its head down and graze where it is. */
    protected boolean canGraze() {
        return onGround() && level().getBlockState(blockPosition().below()).is(BlockTags.DIRT);
    }

    /** Now and then it stops to graze: only for show, so the grass is left as it was. */
    private final class GrazeGoal extends Goal {
        private int ticks;

        GrazeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return random.nextInt(reducedTickDelay(160)) == 0 && canGraze() && getTarget() == null;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks > 0 && canGraze();
        }

        @Override
        public void start() {
            ticks = adjustedTickDelay(60 + random.nextInt(80));
            getNavigation().stop();
            setHeadDown(true);
        }

        @Override
        public void tick() {
            ticks--;
        }

        @Override
        public void stop() {
            setHeadDown(false);
        }
    }
}
