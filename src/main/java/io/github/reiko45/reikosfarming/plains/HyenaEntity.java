package io.github.reiko45.reikosfarming.plains;

import io.github.reiko45.reikosfarming.bigcat.BigCatEntity;
import io.github.reiko45.reikosfarming.bigcat.BigCats;
import io.github.reiko45.reikosfarming.bigcat.KeepTogetherGoal;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A spotted hyena: not a cat at all, for all it hunts like one (and shares the big cats' ways, see {@link BigCatEntity}): sloping
 * back, round ears, and jaws that crack bones.
 *
 * <ul>
 *   <li>Hyenas live in clans, led by a female. They come out at night, and whoop to each other across the plains; the others answer
 *       with a laugh ({@link #whoop}).</li>
 *   <li>They don't stalk or pounce. A clan picks out a victim and runs it down, for {@value #CHASE_TIME} ticks if it has to.</li>
 *   <li>{@value #BOLD} or more of them stand their ground, and drive a big cat off its kill ({@code hyenasStealKills}), unless it's a
 *       pride of lions. One on its own keeps clear of people.</li>
 *   <li>Any bones lying about they crack up into Bone Meal ({@code hyenaBoneMeal}), and that's what their droppings are, too.</li>
 * </ul>
 */
public class HyenaEntity extends BigCatEntity {
    public static final List<String> COATS = List.of("sandy", "ginger", "grey");
    public static final double WARN_RANGE = 5.0;
    public static final double CUB_RANGE = 8.0;
    /** From how far off they start running, and how long they can keep it up, in ticks. */
    public static final double CHASE_DISTANCE = 14.0;
    public static final int CHASE_TIME = 500;
    /** How many it takes for them to be bold. */
    public static final int BOLD = 3;
    /** How far off they notice a kill, how near they come to drive its owner off, and how long that runs, in ticks. */
    public static final double STEAL_RANGE = 24.0;
    public static final double DRIVE_OFF_RANGE = 5.0;
    public static final int DRIVE_OFF_TIME = 200;
    /** How far off it smells a bone, and how long it takes to crack one, in ticks. */
    public static final double BONE_RANGE = 8.0;
    public static final int CRUNCH_TIME = 40;
    private static final double SPREAD = 14.0;
    private static final float WHOOP_VOLUME = 3.0F;

    /** When it's due to answer another's whoop, as a game time, or 0. */
    private long answerAt;
    /** Whether there are enough of them about, as of {@link #countedAt}. */
    private boolean bold;
    private long countedAt = -100L;
    /** How often it has whooped, and laughed back, how many kills it has stolen and bones it has cracked. Not saved. */
    private int whoops;
    private int laughs;
    private int stolen;
    private int bones;

    public HyenaEntity(EntityType<? extends HyenaEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attributes(28.0, 0.25, 6.0);
    }

    @Override
    protected void addOwnGoals() {
        super.addOwnGoals();
        goalSelector.addGoal(5, new StealKillGoal());
        goalSelector.addGoal(5, new CrackBoneGoal());
        goalSelector.addGoal(9, new KeepTogetherGoal(this, SPREAD));
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    public double warnDistance() {
        return isBold() ? WARN_RANGE : 0.0;
    }

    @Override
    public double guardDistance() {
        return CUB_RANGE;
    }

    @Override
    public boolean huntsLargePrey() {
        return false;
    }

    @Override
    protected boolean keepsOutOfSight() {
        return !isBold();
    }

    // --- The hunt

    @Override
    protected boolean huntsTogether() {
        return true;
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

    /** Not so fast, but it doesn't stop. */
    @Override
    protected double rushSpeed() {
        return 1.75;
    }

    @Override
    protected SoundEvent getRushSound() {
        return Plains.HYENA_LAUGH.get();
    }

    @Override
    protected ItemStack droppings() {
        return new ItemStack(Items.BONE_MEAL, 2);
    }

    // --- The clan

    /** Whether there are {@value #BOLD} or more grown ones about. */
    public boolean isBold() {
        long now = level().getGameTime();
        if (now - countedAt >= 20 || countedAt > now) {
            countedAt = now;
            bold = !isBaby() && 1 + family().stream().filter(other -> !other.isBaby()).count() >= BOLD;
        }
        return bold;
    }

    /** It whoops, for the whole plain to hear, and the others of its clan answer with a laugh, one by one. */
    public void whoop() {
        whoops++;
        call(Plains.HYENA_WHOOP.get(), WHOOP_VOLUME);
        int wait = 30;
        for (BigCatEntity other : family()) {
            if (other instanceof HyenaEntity hyena && !hyena.isBaby() && !hyena.isAsleep() && hyena.answerAt == 0) {
                hyena.answerAt = level().getGameTime() + wait + random.nextInt(15);
                wait += 25;
            }
        }
    }

    /** How often it has whooped, and laughed back at another's whoop, how many kills it has stolen and bones it has cracked. Not saved. */
    public int whoops() {
        return whoops;
    }

    public int laughs() {
        return laughs;
    }

    public int stolen() {
        return stolen;
    }

    public int bones() {
        return bones;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide() || isBaby() || isAsleep()) {
            return;
        }
        if (answerAt > 0 && level().getGameTime() >= answerAt) {
            answerAt = 0;
            laughs++;
            call(Plains.HYENA_LAUGH.get(), 2.0F);
        } else if (prey() == null && level().isNight() && random.nextInt(2400) == 0) {
            whoop();
        }
    }

    /** The nearest big cat with a kill they could take off it: not a pride of lions, or another clan. Null if there's none. */
    @Nullable
    public BigCatEntity findVictim() {
        return level().getEntitiesOfClass(BigCatEntity.class, getBoundingBox().inflate(STEAL_RANGE, 8.0, STEAL_RANGE),
                        other -> other.getType() != getType() && other.isAlive() && other.killSpot() != null && !holdsItsOwn(other))
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** Whether {@code cat} has enough of its family round it to keep what it caught. */
    private static boolean holdsItsOwn(BigCatEntity cat) {
        return 1 + cat.family().stream().filter(other -> !other.isBaby() && other.killSpot() != null).count() >= BOLD;
    }

    /** The clan drives {@code victim} off its kill, and has it instead. */
    public void steal(BigCatEntity victim) {
        Vec3 kill = victim.killSpot();
        if (kill == null) {
            return;
        }
        call(Plains.HYENA_LAUGH.get(), 2.0F);
        for (BigCatEntity other : victim.family()) {
            if (kill.equals(other.killSpot())) {
                other.startle(position(), DRIVE_OFF_TIME);
            }
        }
        victim.startle(position(), DRIVE_OFF_TIME);
        stolen++;
        shareKill(kill);
    }

    // --- The rest

    @Override
    protected String wildCoat(ServerLevelAccessor level) {
        return COATS.get(random.nextInt(COATS.size()));
    }

    /** The first of a clan is its matriarch. */
    @Override
    protected boolean isMaleInGroup(int index) {
        return index != 0 && random.nextBoolean();
    }

    @Override
    protected SoundEvent getAwakeSound() {
        return Plains.HYENA_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Plains.HYENA_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Plains.HYENA_DEATH.get();
    }

    @Override
    protected SoundEvent getWarningSound() {
        return Plains.HYENA_AMBIENT.get();
    }

    // --- Goals

    /** Someone else has done the hunting: the clan comes in laughing, and takes it off them. */
    private final class StealKillGoal extends Goal {
        @Nullable
        private BigCatEntity victim;
        private int nextLook;
        private int ticks;

        StealKillGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean isFree() {
            return !isBaby() && !isAsleep() && killSpot() == null && isHungry() && !isFleeing() && !isSeenOff() && getTarget() == null;
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !Plains.hyenasSteal() || !BigCats.hunt() || !isUpAndAbout() || !isFree() || !isBold()) {
                return false;
            }
            nextLook = reducedTickDelay(20);
            victim = findVictim();
            return victim != null;
        }

        @Override
        public boolean canContinueToUse() {
            return victim != null && victim.isAlive() && victim.killSpot() != null && isFree() && ticks < 400;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            playSound(Plains.HYENA_LAUGH.get(), 1.5F, getVoicePitch());
        }

        @Override
        public void tick() {
            if (victim == null) {
                return;
            }
            getLookControl().setLookAt(victim, 30.0F, 30.0F);
            if (distanceToSqr(victim) <= DRIVE_OFF_RANGE * DRIVE_OFF_RANGE) {
                steal(victim);
                victim = null;
            } else if (ticks++ % 10 == 0) {
                getNavigation().moveTo(victim, 1.6);
            }
        }

        @Override
        public void stop() {
            victim = null;
            getNavigation().stop();
        }
    }

    /** Whatever bones are lying about, it cracks. */
    private final class CrackBoneGoal extends Goal {
        @Nullable
        private ItemEntity bone;
        private int nextLook;
        private int ticks;
        private int crunching;

        CrackBoneGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || isAsleep() || isFleeing() || getTarget() != null || Plains.hyenaBoneMeal() <= 0) {
                return false;
            }
            nextLook = reducedTickDelay(20);
            bone = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(BONE_RANGE, 3.0, BONE_RANGE),
                            item -> item.isAlive() && item.getItem().is(Items.BONE) && item.onGround()).stream()
                    .min(Comparator.comparingDouble(HyenaEntity.this::distanceToSqr)).orElse(null);
            return bone != null;
        }

        @Override
        public boolean canContinueToUse() {
            return bone != null && bone.isAlive() && ticks < 300 && !isFleeing() && getTarget() == null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            crunching = 0;
        }

        @Override
        public void tick() {
            if (bone == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            getLookControl().setLookAt(bone, 30.0F, 40.0F);
            double reach = getBbWidth() + 0.8;
            if (crunching == 0 && distanceToSqr(bone) > reach * reach) {
                if (getNavigation().isDone() && !closeIn(bone.position()) || ticks % 20 == 1) {
                    getNavigation().moveTo(bone, 1.1);
                }
                return;
            }
            getNavigation().stop();
            setHeadDown(true);
            if (crunching++ % 10 == 0) {
                playSound(SoundEvents.SKELETON_HURT, 0.6F, 0.6F);
                level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.BONE)), bone.getX(), bone.getY() + 0.2, bone.getZ(),
                        5, 0.1, 0.1, 0.1, 0.05);
            }
            if (crunching >= CRUNCH_TIME) {
                crack(bone);
                bone = null;
            }
        }

        @Override
        public void stop() {
            setHeadDown(false);
            bone = null;
            getNavigation().stop();
        }
    }

    /** It cracks one of the bones in {@code pile}, and leaves the crumbs. It doesn't mind company for a while after. */
    public void crack(ItemEntity pile) {
        ItemStack left = pile.getItem().copy();
        left.shrink(1);
        if (left.isEmpty()) {
            pile.discard();
        } else {
            pile.setItem(left);
        }
        bones++;
        appease();
        heal(2.0F);
        level().addFreshEntity(new ItemEntity(level(), pile.getX(), pile.getY() + 0.1, pile.getZ(), new ItemStack(Items.BONE_MEAL, Plains.hyenaBoneMeal())));
    }
}
