package io.github.reiko45.reikosfarming.elk;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A moose: the biggest deer of all, standing taller than a horse on long pale legs, dark brown and humped at the shoulder, with
 * a long overhanging nose and a "bell" of skin under its throat. Bulls carry broad, flat, palm-shaped antlers. See
 * {@link ElkMoose}.
 *
 * <ul>
 *   <li>It keeps to itself: a moose doesn't herd, and doesn't run from people. Now and then one is white, and two white moose
 *       have a white calf half the time.</li>
 *   <li>Leave a wild one be ({@code mooseCharge}): hurt it and it charges whoever hurt it, and a cow charges anyone who comes too
 *       close to her calf. It calms down {@value #CALM_TIME} ticks after the last blow. A tame moose never charges.</li>
 *   <li>It wades ({@link MooseWadeGoal}): now and then it walks into water nearby and stands there browsing on the water plants,
 *       which feeds it like grazing a pasture; a moose that's waded today is happier for it.</li>
 *   <li>Cold never troubles it: it's happiest where it's cold enough to snow, and sulks in the heat.</li>
 * </ul>
 */
public class MooseEntity extends BigDeerEntity {
    private static final EntityDimensions CALF_DIMENSIONS = EntityDimensions.scalable(0.75F, 1.2F).withEyeHeight(1.05F);
    /** How long after the last blow a charging moose calms down, in ticks. */
    public static final int CALM_TIME = 300;
    /** How close to her calf a wild cow moose lets anyone come before she charges. */
    public static final double CALF_GUARD = 5.0;
    /** How far from her a calf can be and still be hers to guard. */
    public static final double CALF_RANGE = 10.0;
    /** A moose that last waded longer ago than this goes looking for water to wade in, in ticks. */
    public static final long WADE_AGAIN = 6000L;
    /** How fast it charges. */
    private static final double CHARGE_SPEED = 1.7;
    /** How much deeper a moose's call is. */
    private static final float VOICE = 0.7F;
    private static final long NEVER = Long.MIN_VALUE / 2;
    /** The coats, in order: brown, and the rare white "spirit moose". */
    public static final String[] COATS = {"brown", "white"};
    public static final int BROWN = 0;
    public static final int WHITE = 1;

    /** When it calms down, as a game time. */
    private long calmAt;
    /** When it last waded, as a game time. */
    private long lastWade = NEVER;

    public MooseEntity(EntityType<? extends MooseEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.ARMOR, 2.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.2)
                .add(Attributes.FOLLOW_RANGE, 16.0)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new ChargeGoal());
        goalSelector.addGoal(1, new CalfPanicGoal());
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.1, stack -> stack.is(ElkMoose.MOOSE_FOOD), false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(5, new MooseWadeGoal(this));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new StandUpForItselfGoal());
        targetSelector.addGoal(2, new GuardCalfGoal());
    }

    // ---- what kind of deer it is

    @Override
    protected TagKey<Item> food() {
        return ElkMoose.MOOSE_FOOD;
    }

    @Override
    public Item shedAntler() {
        return ElkMoose.MOOSE_ANTLER.get();
    }

    @Override
    protected String[] coatNames() {
        return COATS;
    }

    /** One wild moose in fifty is white. */
    @Override
    protected int wildCoat(RandomSource random) {
        return random.nextInt(50) == 0 ? WHITE : BROWN;
    }

    /** Two white parents have a white calf half the time; otherwise it's brown. */
    @Override
    protected int calfCoat(BigDeerEntity partner) {
        return getCoat() == WHITE && partner.getCoat() == WHITE && random.nextBoolean() ? WHITE : BROWN;
    }

    @Nullable
    @Override
    protected BigDeerEntity newCalf(ServerLevel level) {
        return ElkMoose.MOOSE.get().create(level);
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return isBaby() ? CALF_DIMENSIONS : super.getDefaultDimensions(pose);
    }

    // ---- standing its ground

    /** Whether it's a grown wild moose, which charges whoever hurts it or comes too near its calf. */
    public boolean charges() {
        return !isBaby() && !isTame() && ElkMoose.mooseCharges();
    }

    /** Her calves: the young moose within {@value #CALF_RANGE} blocks of a cow. A bull has none to guard. */
    public List<MooseEntity> calves() {
        if (isBull() || isBaby()) {
            return List.of();
        }
        return level().getEntitiesOfClass(MooseEntity.class, getBoundingBox().inflate(CALF_RANGE), other -> other.isBaby() && other.isAlive());
    }

    /**
     * Who's come too close to her calf: the nearest player (not in creative or spectating) within {@value #CALF_GUARD} blocks of
     * one of a wild cow's calves, or null.
     */
    @Nullable
    public Player threatToCalf() {
        return threatAmong(level().players());
    }

    /** Which of {@code players} has come too close to her calf, as {@link #threatToCalf} looks among everyone in the world. */
    @Nullable
    public Player threatAmong(List<? extends Player> players) {
        if (!charges()) {
            return null;
        }
        for (MooseEntity calf : calves()) {
            Player nearest = null;
            double best = CALF_GUARD * CALF_GUARD;
            for (Player player : players) {
                double distance = player.distanceToSqr(calf);
                if (distance <= best && player.isAlive() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)) {
                    nearest = player;
                    best = distance;
                }
            }
            if (nearest != null) {
                return nearest;
            }
        }
        return null;
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && getTarget() != target) {
            calmAt = level().getGameTime() + CALM_TIME;
            if (!level().isClientSide()) {
                playSound(ElkMoose.MOOSE_GRUNT.get(), 1.6F, 0.8F);
            }
        }
        super.setTarget(target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && getTarget() != null) {
            calmAt = level().getGameTime() + CALM_TIME;
        }
        return hurt;
    }

    /** A charge home: a heavy blow that throws its target back. */
    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            playSound(SoundEvents.GOAT_RAM_IMPACT, 1.0F, 0.6F);
        }
        return hit;
    }

    // ---- wading

    /** Whether it's standing in water. */
    public boolean isWading() {
        return isInWater();
    }

    /** Whether it's waded in the last day. */
    public boolean hadAWadeToday() {
        return lastWade != NEVER && level().getGameTime() - lastWade < AnimalCare.DAY;
    }

    /** Whether it's a while since it waded, so it'll go looking for water. */
    public boolean wantsAWade() {
        return lastWade == NEVER || level().getGameTime() - lastWade > WADE_AGAIN;
    }

    public long lastWade() {
        return lastWade;
    }

    public void setLastWade(long time) {
        lastWade = time;
    }

    // ---- each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        if (getTarget() != null && (level().getGameTime() >= calmAt || !charges())) {
            setTarget(null);
        }
        if ((tickCount + getId()) % 10 == 0 && isWading()) {
            lastWade = level().getGameTime();
        }
    }

    /** The cold never troubles a moose. */
    @Override
    public boolean canFreeze() {
        return false;
    }

    // ---- sounds: a long, low moan, and a bull's grunt in the rut

    @Override
    protected SoundEvent getAmbientSound() {
        return isInHardAntler() && random.nextInt(3) == 0 ? ElkMoose.MOOSE_GRUNT.get() : ElkMoose.MOOSE_AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ElkMoose.MOOSE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ElkMoose.MOOSE_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 1.3F;
    }

    @Override
    public float getVoicePitch() {
        return isBaby() ? (random.nextFloat() - random.nextFloat()) * 0.2F + 1.25F : super.getVoicePitch() * VOICE;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.COW_STEP, 0.25F, 0.75F);
    }

    // ---- saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (lastWade != NEVER) {
            tag.putLong("LastWade", lastWade);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        lastWade = tag.contains("LastWade") ? tag.getLong("LastWade") : NEVER;
    }

    // ---- goals

    /** A grown wild moose runs at whoever it's angry with, head down, and strikes. */
    private final class ChargeGoal extends MeleeAttackGoal {
        ChargeGoal() {
            super(MooseEntity.this, CHARGE_SPEED, true);
        }

        @Override
        public boolean canUse() {
            return charges() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return charges() && super.canContinueToUse();
        }
    }

    /** Calves run when hurt; so do tame moose, and grown ones with no one to charge (a creative player, say). */
    private final class CalfPanicGoal extends PanicGoal {
        CalfPanicGoal() {
            super(MooseEntity.this, 1.6);
        }

        @Override
        protected boolean shouldPanic() {
            return super.shouldPanic() && (!charges() || getTarget() == null || isOnFire() || isFreezing());
        }
    }

    /** Hurt, a grown wild moose turns on whoever hurt it. It's on its own: no herd joins in. */
    private final class StandUpForItselfGoal extends HurtByTargetGoal {
        StandUpForItselfGoal() {
            super(MooseEntity.this);
        }

        @Override
        public boolean canUse() {
            return charges() && super.canUse();
        }
    }

    /** A wild cow moose turns on anyone who comes within {@value #CALF_GUARD} blocks of her calf. */
    private final class GuardCalfGoal extends TargetGoal {
        @Nullable
        private Player threat;
        private int nextLook;

        GuardCalfGoal() {
            super(MooseEntity.this, false);
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(10);
            threat = threatToCalf();
            return threat != null;
        }

        @Override
        public void start() {
            setTarget(threat);
            targetMob = threat;
            super.start();
        }
    }
}
