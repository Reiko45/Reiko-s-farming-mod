package io.github.reiko45.reikosfarming.wilddog;

import io.github.reiko45.reikosfarming.bigcat.BigCatEntity;
import io.github.reiko45.reikosfarming.bigcat.KeepTogetherGoal;
import io.github.reiko45.reikosfarming.bigcat.StealKillGoal;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A dhole, the whistling dog of the Asian jungles: fox-red, with a dark brush of a tail. It hunts the way the big cats do
 * ({@link BigCatEntity}), in a pack, morning and evening.
 *
 * <ul>
 *   <li>They can't see each other in the undergrowth, so they whistle. One whistles, the others whistle back, and those that had strayed
 *       come in ({@link #whistle}); and one that's found something to hunt tells the lot of them.</li>
 *   <li>{@value #BOLD} or more of them will drive a tiger or a leopard off its kill ({@link WildDogs#DHOLES_ROB}, {@code dholesStealKills}).
 *       On its own, one keeps out of people's way.</li>
 *   <li>In the heat of the day they lie up to their chests in shallow water, if there is any.</li>
 * </ul>
 */
public class DholeEntity extends BigCatEntity {
    public static final List<String> COATS = List.of("russet", "golden", "dark_red");
    /** How many grown ones it takes for them to be bold. */
    public static final int BOLD = 4;
    public static final double PUP_RANGE = 6.0;
    /** From how far off they start running, and how long they keep it up, in ticks. */
    public static final double CHASE_DISTANCE = 12.0;
    public static final int CHASE_TIME = 600;
    /** How far off they notice a kill, and how long its owner runs when they drive it off, in ticks. */
    public static final double STEAL_RANGE = 24.0;
    public static final int DRIVE_OFF_TIME = 200;
    /** How far off it looks for water to lie in. */
    public static final int POOL_SEARCH = 12;
    /** How far from the one that whistled a dhole can be and not bother to come in, in blocks. */
    /** How deep in the water it lies. */
    private static final double WADING_DEPTH = 0.3;
    private static final double NEAR = 6.0;
    private static final double SPREAD = 12.0;

    /** When it's due to answer another's whistle, as a game time, or 0; and who whistled. */
    private long answerAt;
    @Nullable
    private DholeEntity caller;
    /** Whether there are enough of them about, as of {@link #countedAt}. */
    private boolean bold;
    private long countedAt = -100L;
    /** How often it has whistled, and answered, and how many kills it has stolen. Not saved. */
    private int whistles;
    private int answers;
    private int stolen;

    public DholeEntity(EntityType<? extends DholeEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attributes(20.0, 0.26, 4.5);
    }

    @Override
    protected void addOwnGoals() {
        super.addOwnGoals();
        goalSelector.addGoal(5, new StealKillGoal(this, () -> WildDogs.dholesStealKills() && isBold(), this::findVictim, this::steal));
        goalSelector.addGoal(9, new KeepTogetherGoal(this, SPREAD));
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
        return !isBold();
    }

    /** Early and late, and never at noon or at night. */
    @Override
    protected boolean isUpAndAbout() {
        long time = Math.floorMod(level().getDayTime(), 24000L);
        return time < 4500 || time >= 9000 && time < 14000 || time >= 22500;
    }

    // --- The hunt

    @Override
    protected boolean huntsTogether() {
        return true;
    }

    @Override
    protected boolean fancies(LivingEntity one) {
        return one.isBaby() || !one.getType().is(WildDogs.TAKES_A_PACK) || isBold();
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
        return 1.8;
    }

    @Override
    protected SoundEvent getRushSound() {
        return WildDogs.DHOLE_YAP.get();
    }

    /** It lets the whole pack know, however far they've strayed. */
    @Override
    protected void rally(LivingEntity quarry) {
        super.rally(quarry);
        whistle();
    }

    // --- The pack

    /** Whether there are {@value #BOLD} or more grown ones about. */
    public boolean isBold() {
        long now = level().getGameTime();
        if (now - countedAt >= 20 || countedAt > now) {
            countedAt = now;
            bold = !isBaby() && 1 + family().stream().filter(other -> !other.isBaby()).count() >= BOLD;
        }
        return bold;
    }

    /** It whistles, and the others of its pack whistle back, one by one, and come in if they've strayed. */
    public void whistle() {
        whistles++;
        call(WildDogs.DHOLE_WHISTLE.get(), 2.5F);
        int wait = 20;
        for (BigCatEntity other : family()) {
            if (other instanceof DholeEntity dhole && !dhole.isBaby() && !dhole.isAsleep() && dhole.answerAt == 0) {
                dhole.answerAt = level().getGameTime() + wait + random.nextInt(10);
                dhole.caller = this;
                wait += 18;
            }
        }
    }

    public int whistles() {
        return whistles;
    }

    public int answers() {
        return answers;
    }

    public int stolen() {
        return stolen;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide() || isBaby()) {
            return;
        }
        if (answerAt > 0 && level().getGameTime() >= answerAt) {
            answerAt = 0;
            if (!isAsleep()) {
                answers++;
                call(WildDogs.DHOLE_WHISTLE.get(), 1.5F);
                if (caller != null && caller.isAlive() && prey() == null && killSpot() == null && !isFleeing() && distanceToSqr(caller) > NEAR * NEAR) {
                    getNavigation().moveTo(caller, 1.3);
                }
            }
            caller = null;
        } else if (!isAsleep() && prey() == null && random.nextInt(2400) == 0) {
            whistle();
        }
    }

    /** The nearest big cat with a kill they could take off it, or null. */
    @Nullable
    public BigCatEntity findVictim() {
        return level().getEntitiesOfClass(BigCatEntity.class, getBoundingBox().inflate(STEAL_RANGE, 8.0, STEAL_RANGE),
                        other -> other.getType().is(WildDogs.DHOLES_ROB) && other.isAlive() && other.killSpot() != null)
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** The pack drives {@code victim} off its kill, and has it instead. */
    public void steal(BigCatEntity victim) {
        if (victim.killSpot() == null) {
            return;
        }
        call(WildDogs.DHOLE_YAP.get(), 2.0F);
        stolen++;
        takeKill(victim, DRIVE_OFF_TIME);
    }

    // --- Water

    @Override
    protected BlockPos restingPlace() {
        BlockPos pool = level().isDay() ? poolNearby(POOL_SEARCH, 3) : null;
        return pool != null ? pool : super.restingPlace();
    }

    @Override
    protected boolean canSleepHere() {
        return super.canSleepHere() || isInWater() && isShallows(level(), blockPosition());
    }

    /** It lies in the water up to its belly, with its head and its back out: it's too small to lie on the bottom, as a tiger does. */
    @Override
    public void travel(Vec3 way) {
        if (isAsleep() && isInWater()) {
            BlockPos pos = blockPosition();
            double floating = pos.getY() + level().getFluidState(pos).getHeight(level(), pos) - WADING_DEPTH;
            setDeltaMovement(0.0, Mth.clamp((floating - getY()) * 0.3, -0.05, 0.05), 0.0);
            move(MoverType.SELF, getDeltaMovement());
            return;
        }
        super.travel(way);
    }

    @Override
    protected float getWaterSlowDown() {
        return 0.9F;
    }

    // --- The rest

    @Override
    protected String wildCoat(ServerLevelAccessor level) {
        int roll = random.nextInt(10);
        return roll < 6 ? "russet" : roll < 8 ? "golden" : "dark_red";
    }

    @Override
    protected boolean isMaleInGroup(int index) {
        return index % 2 == 1;
    }

    @Override
    protected int litter() {
        return 4;
    }

    @Override
    protected int familyFull() {
        return 12;
    }

    @Override
    protected SoundEvent getAwakeSound() {
        return WildDogs.DHOLE_YAP.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return WildDogs.DHOLE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return WildDogs.DHOLE_HURT.get();
    }

    @Override
    protected SoundEvent getWarningSound() {
        return WildDogs.DHOLE_YAP.get();
    }
}
