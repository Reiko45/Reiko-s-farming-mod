package io.github.reiko45.reikosfarming.wilddog;

import io.github.reiko45.reikosfarming.bigcat.BigCatEntity;
import io.github.reiko45.reikosfarming.bigcat.KeepTogetherGoal;
import io.github.reiko45.reikosfarming.bigcat.LionEntity;
import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import io.github.reiko45.reikosfarming.nocturnal.Nocturnals;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * An African wild dog: long legs, dish ears, and a coat splashed with black, white and gold that no other has the like of. It hunts the
 * way the big cats do ({@link BigCatEntity}), but by day, in the open, and never alone if it can help it.
 *
 * <ul>
 *   <li>A pack votes on a hunt ({@code wildDogsVote}). The eldest calls them together, they mill about twittering, and whoever's for it
 *       sneezes. If more than half are, they're off; if not, they lie about a while longer. See {@link #castVotes}.</li>
 *   <li>They don't stalk, and they don't pounce: they run, for {@value #CHASE_TIME} ticks if they have to, and almost nothing outlasts
 *       them. One on its own leaves the bigger game be ({@link WildDogs#TAKES_A_PACK}).</li>
 *   <li>Pups eat first. The grown ones stand round for {@value #PUPS_FIRST} ticks before they have theirs.</li>
 *   <li>They have their pups at an Aardvark Burrow within {@value #DEN_SEARCH} blocks, up to {@value #LITTER} at a time, and keep near it
 *       while the pups are small. One of the pack stays home and minds them.</li>
 *   <li>They keep well clear of lions. They never go for people.</li>
 * </ul>
 */
public class AfricanWildDogEntity extends BigCatEntity {
    public static final List<String> COATS = List.of("mottled", "dark", "golden");
    /** How close to its pups it lets someone come. */
    public static final double PUP_RANGE = 6.0;
    /** From how far off they start running, and how long they keep it up, in ticks. */
    public static final double CHASE_DISTANCE = 18.0;
    public static final int CHASE_TIME = 900;
    /** How long a vote takes, how long a hunt that's been voted for may be put off, and how long they wait after voting one down, in ticks. */
    public static final int VOTE_TIME = 120;
    public static final int MANDATE_TIME = 3000;
    public static final int RECESS_TIME = 1200;
    /** The chance that one that's hungry votes for a hunt, and one that isn't. */
    public static final float HUNGRY_VOTE = 0.85F;
    public static final float FED_VOTE = 0.25F;
    /** How long the pups have a kill to themselves, in ticks. */
    public static final int PUPS_FIRST = 140;
    public static final int DEN_SEARCH = 32;
    /** How far from the den they go while there are pups. */
    public static final int DEN_RANGE = 28;
    public static final int LITTER = 5;
    public static final int PACK_FULL = 14;
    public static final float LION_RANGE = 14.0F;
    /** How long a sneeze is drawn for, in ticks. */
    public static final int SNEEZE_TIME = 10;
    private static final double SPREAD = 10.0;
    private static final byte SNEEZE_EVENT = 126;
    private static final EntityDataAccessor<Boolean> DATA_EXCITED = SynchedEntityData.defineId(AfricanWildDogEntity.class, EntityDataSerializers.BOOLEAN);

    /** Till when the pack's agreed on a hunt, and when it may vote again: game times. */
    private long mandateUntil;
    private long nextVote;
    /** When it's due to sneeze, as a game time, or 0; and when it stops milling about. */
    private long sneezeAt;
    private long excitedUntil;
    /** Where there's a kill it has to wait its turn at, and when that is, as a game time. */
    @Nullable
    private Vec3 meal;
    private long mealAt;
    /** The burrow it has its pups at, if it has any. */
    @Nullable
    private BlockPos den;
    /** Whether it's on its own, and whether it's its turn to mind the pups, as of {@link #lookedAt}. */
    private boolean alone;
    private boolean minding;
    private long lookedAt = -100L;
    /** How often it has sneezed. Not saved. */
    private int sneezes;
    /** Client side: ticks left of a sneeze. */
    private int sneezeTicks;

    public AfricanWildDogEntity(EntityType<? extends AfricanWildDogEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attributes(22.0, 0.27, 5.0);
    }

    @Override
    protected void addOwnGoals() {
        super.addOwnGoals();
        goalSelector.addGoal(4, new AvoidEntityGoal<>(this, LionEntity.class, LION_RANGE, 1.2, 1.7));
        goalSelector.addGoal(5, new VoteGoal());
        goalSelector.addGoal(9, new KeepTogetherGoal(this, SPREAD));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_EXCITED, false);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    public double warnDistance() {
        return 0.0;
    }

    @Override
    public double guardDistance() {
        return PUP_RANGE;
    }

    /** It growls over its pups, and no more than that. */
    @Override
    protected boolean charges() {
        return false;
    }

    @Override
    public boolean huntsLargePrey() {
        return false;
    }

    @Override
    protected boolean keepsOutOfSight() {
        return false;
    }

    /** Up with the sun, asleep through the heat of the day, and out again till dark. */
    @Override
    protected boolean isUpAndAbout() {
        long time = Math.floorMod(level().getDayTime(), 24000L);
        return time < 4500 || time >= 7500 && time < 13000;
    }

    // --- The hunt

    @Override
    protected boolean huntsTogether() {
        return true;
    }

    @Override
    protected boolean fancies(LivingEntity one) {
        return one.isBaby() || !one.getType().is(WildDogs.TAKES_A_PACK) || grown().size() >= 2;
    }

    @Override
    protected boolean stalks() {
        return false;
    }

    @Override
    protected boolean pounces() {
        return false;
    }

    @Override
    protected double rushDistance() {
        return CHASE_DISTANCE;
    }

    @Override
    protected int rushTime() {
        return CHASE_TIME;
    }

    @Override
    protected double rushSpeed() {
        return 1.85;
    }

    @Override
    protected int windedTime() {
        return 300;
    }

    @Override
    protected SoundEvent getRushSound() {
        return WildDogs.WILD_DOG_TWITTER.get();
    }

    /** Whether it could do with a hunt, whatever the others think. */
    public boolean wantsToHunt() {
        return super.hunts() && meal == null && !isMindingPups();
    }

    /** A hunt has to be voted for, unless it's all on its own. */
    @Override
    public boolean hunts() {
        return wantsToHunt() && (!WildDogs.wildDogsVote() || hasMandate() || prey() != null || isAlone());
    }

    /** Whether the pack has voted for a hunt. */
    public boolean hasMandate() {
        return level().getGameTime() < mandateUntil;
    }

    // --- The pack

    /** The other grown ones of its pack. */
    public List<AfricanWildDogEntity> grown() {
        List<AfricanWildDogEntity> grown = new ArrayList<>();
        for (BigCatEntity other : family()) {
            if (other instanceof AfricanWildDogEntity dog && !dog.isBaby()) {
                grown.add(dog);
            }
        }
        return grown;
    }

    /** The pack's pups. */
    public List<BigCatEntity> pups() {
        return family().stream().filter(BigCatEntity::isBaby).toList();
    }

    /** Whether it's its turn to stay home with the pups: the youngest of three or more grown ones. */
    public boolean isMindingPups() {
        lookRound();
        return minding;
    }

    /** Whether there are no other grown ones about. */
    public boolean isAlone() {
        lookRound();
        return alone;
    }

    /** Who's about, once a second. */
    private void lookRound() {
        long now = level().getGameTime();
        if (now - lookedAt >= 20 || lookedAt > now) {
            lookedAt = now;
            List<AfricanWildDogEntity> others = grown();
            alone = others.isEmpty();
            minding = !isBaby() && others.size() >= 2 && others.stream().allMatch(other -> other.getId() < getId()) && !pups().isEmpty();
        }
    }

    /** Whether it's milling about, twittering. Works on the client too. */
    public boolean isExcited() {
        return entityData.get(DATA_EXCITED);
    }

    private void excite(int ticks) {
        excitedUntil = level().getGameTime() + ticks;
        entityData.set(DATA_EXCITED, true);
    }

    /** Whether it's for a hunt: most likely if it's hungry. */
    private boolean votes() {
        return random.nextFloat() < (isHungry() ? HUNGRY_VOTE : FED_VOTE);
    }

    /**
     * The pack votes, there and then: it and {@code others} get up and mill about, and those for a hunt sneeze, one after another. Returns
     * whether more than half were for it.
     */
    public boolean castVotes(List<AfricanWildDogEntity> others) {
        List<AfricanWildDogEntity> pack = new ArrayList<>(others);
        pack.addFirst(this);
        long now = level().getGameTime();
        int votes = 0;
        for (AfricanWildDogEntity dog : pack) {
            dog.excite(VOTE_TIME);
            if (dog.votes()) {
                dog.sneezeAt = now + 15 + votes++ * 12L;
            }
        }
        boolean carried = votes * 2 > pack.size();
        for (AfricanWildDogEntity dog : pack) {
            // They hear each other out first, either way.
            dog.nextVote = now + VOTE_TIME + (carried ? MANDATE_TIME : RECESS_TIME);
            dog.mandateUntil = carried ? now + MANDATE_TIME : 0L;
        }
        return carried;
    }

    /** It sneezes (drawn on the client). */
    public void sneeze() {
        sneezes++;
        level().broadcastEntityEvent(this, SNEEZE_EVENT);
        playSound(WildDogs.WILD_DOG_SNEEZE.get(), 1.0F, getVoicePitch());
    }

    /** How often it has sneezed. Not saved. */
    public int sneezes() {
        return sneezes;
    }

    /** How far through a sneeze it is, from 1 down to 0. Client side. */
    public float getSneeze(float partialTick) {
        return sneezeTicks <= 0 ? 0.0F : Math.max(0.0F, sneezeTicks - partialTick) / SNEEZE_TIME;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == SNEEZE_EVENT) {
            sneezeTicks = SNEEZE_TIME;
        } else {
            super.handleEntityEvent(id);
        }
    }

    // --- Pups first

    @Override
    protected void shareKill(Vec3 pos) {
        List<BigCatEntity> pups = pups();
        if (pups.isEmpty()) {
            super.shareKill(pos);
            return;
        }
        pups.forEach(pup -> {
            pup.starve();
            pup.callToKill(pos);
        });
        waitForMeal(pos);
        grown().forEach(other -> other.waitForMeal(pos));
        call(WildDogs.WILD_DOG_HOO.get(), 2.0F);
    }

    private void waitForMeal(Vec3 pos) {
        if (isHungry() && !isFleeing()) {
            meal = pos;
            mealAt = level().getGameTime() + PUPS_FIRST;
        }
    }

    /** Whether it's standing back while the pups eat. */
    public boolean isWaitingItsTurn() {
        return meal != null;
    }

    /** It takes something home in its belly: whoever's minding the pups is fed too. */
    @Override
    public void feed() {
        boolean wasHungry = isHungry();
        super.feed();
        if (wasHungry && !isBaby()) {
            for (AfricanWildDogEntity other : grown()) {
                if (other.isMindingPups() && other.isHungry()) {
                    other.feed();
                }
            }
        }
    }

    // --- The den

    /** The Aardvark Burrow it has its pups at, or null. */
    @Nullable
    public BlockPos den() {
        return den;
    }

    /** Pups are born at a burrow, or not at all. */
    @Override
    public int newDay(ServerLevel level) {
        if (isBaby() || isMale()) {
            return 0;
        }
        List<DenBlockEntity> burrows = Nocturnals.burrowsNear(level, blockPosition(), DEN_SEARCH);
        if (burrows.isEmpty()) {
            return 0;
        }
        BlockPos burrow = burrows.getFirst().getBlockPos();
        int pups = super.newDay(level);
        if (pups > 0) {
            den = burrow;
            for (BigCatEntity other : family()) {
                if (other instanceof AfricanWildDogEntity dog) {
                    dog.den = burrow;
                }
            }
        }
        return pups;
    }

    @Override
    protected int litter() {
        return LITTER;
    }

    @Override
    protected int familyFull() {
        return PACK_FULL;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            if (sneezeTicks > 0) {
                sneezeTicks--;
            }
            return;
        }
        long now = level().getGameTime();
        if (isExcited() && (now >= excitedUntil || isAsleep() || isFleeing())) {
            entityData.set(DATA_EXCITED, false);
        }
        if (sneezeAt > 0 && now >= sneezeAt) {
            sneezeAt = 0;
            if (!isFleeing()) {
                sneeze();
            }
        }
        if (meal != null && (now >= mealAt || isFleeing())) {
            Vec3 pos = meal;
            meal = null;
            callToKill(pos);
        }
        if (den != null && (tickCount + getId()) % 100 == 50) {
            if (isBaby() || !pups().isEmpty()) {
                restrictTo(den, DEN_RANGE);
            } else {
                den = null; // they've grown up: the pack's free to roam again
                clearRestriction();
            }
        }
    }

    // --- The rest

    @Override
    protected String wildCoat(ServerLevelAccessor level) {
        return COATS.get(random.nextInt(COATS.size()));
    }

    @Override
    protected boolean isMaleInGroup(int index) {
        return index % 2 == 1;
    }

    @Override
    protected SoundEvent getAwakeSound() {
        return random.nextInt(4) == 0 ? WildDogs.WILD_DOG_HOO.get() : WildDogs.WILD_DOG_TWITTER.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return WildDogs.WILD_DOG_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return WildDogs.WILD_DOG_HURT.get();
    }

    @Override
    protected SoundEvent getWarningSound() {
        return WildDogs.WILD_DOG_HOO.get();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("MandateUntil", mandateUntil);
        tag.putLong("NextVote", nextVote);
        if (den != null) {
            tag.put("Den", NbtUtils.writeBlockPos(den));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        mandateUntil = tag.getLong("MandateUntil");
        nextVote = tag.getLong("NextVote");
        den = NbtUtils.readBlockPos(tag, "Den").orElse(null);
    }

    // --- Goals

    /** The eldest calls them all together, and they vote. */
    private final class VoteGoal extends Goal {
        private int nextLook;
        private int ticks;

        VoteGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !WildDogs.wildDogsVote()) {
                return false;
            }
            nextLook = reducedTickDelay(40);
            if (!wantsToHunt() || hasMandate() || level().getGameTime() < nextVote) {
                return false;
            }
            List<AfricanWildDogEntity> others = grown();
            return !others.isEmpty() && others.stream().allMatch(other -> other.getId() > getId() || !other.isUpAndAbout() || other.isAsleep());
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < reducedTickDelay(VOTE_TIME) && !isFleeing() && !isAsleep();
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().stop();
            List<AfricanWildDogEntity> awake = grown().stream().filter(other -> !other.isAsleep() && !other.isFleeing()).toList();
            call(WildDogs.WILD_DOG_TWITTER.get(), 1.5F);
            castVotes(awake);
            awake.forEach(other -> other.getNavigation().moveTo(AfricanWildDogEntity.this, 1.1));
        }

        @Override
        public void tick() {
            ticks++;
        }
    }
}
