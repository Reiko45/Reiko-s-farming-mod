package io.github.reiko45.reikosfarming.bigreptile;

import io.github.reiko45.reikosfarming.predator.Predators;
import java.util.Comparator;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Komodo dragon, the biggest lizard there is. See {@link BigReptiles}.
 *
 * <ul>
 *   <li>Somebody walking up to within {@value #WARN_RANGE} blocks gets a hiss, with its throat blown up. If they don't back off, or
 *       crouch, it comes for them. Its bite is venomous: it leaves you weak and slow, and it's in no hurry after that.</li>
 *   <li>It smells meat lying about from {@value #SMELL_RANGE} blocks away, rotten or not, and clears it up. Hungry with none about, it
 *       hunts.</li>
 *   <li>Feed it meat whenever it's hungry, and after {@code komodoTrustMeals} meals it's used to people. Then foxes, coyotes and
 *       whatever else preys on livestock keep well away from it, and it leaves the livestock be.</li>
 *   <li>A female with no mate can lay eggs all by herself.</li>
 * </ul>
 */
public class KomodoDragonEntity extends BigReptileEntity {
    public static final double WARN_RANGE = 5.0;
    /** How long it warns someone before it comes for them, in ticks. */
    public static final int WARN_TIME = 60;
    public static final double SMELL_RANGE = 24.0;
    /** How long a meal lasts it, in ticks. */
    public static final int MEAL_TIME = 2400;
    /** How long its venom works, in ticks. */
    public static final int VENOM_TIME = 160;
    /** How long it lets a bitten one be, in ticks. */
    public static final int BIDE_TIME = 80;
    public static final double MATE_RANGE = 16.0;

    private static final List<String> COATS = List.of("grey", "brown", "clay");
    private static final EntityDataAccessor<Boolean> DATA_WARNING = SynchedEntityData.defineId(KomodoDragonEntity.class, EntityDataSerializers.BOOLEAN);
    private static final byte BITE_EVENT = 61;

    /** The game time it's hungry again, and how many meals it has had from people. */
    private long hungryAt;
    private int meals;
    private long bideUntil;
    /** Client side. */
    private float throat;
    private float throatO;
    private int bitAgo = 100;

    public KomodoDragonEntity(EntityType<? extends KomodoDragonEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.21)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new WarnGoal());
        goalSelector.addGoal(2, new ChargeGoal());
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new LayEggsGoal());
        goalSelector.addGoal(5, new ScavengeGoal());
        goalSelector.addGoal(6, new TemptGoal(this, 1.1, stack -> stack.is(food()), false) {
            @Override
            public boolean canUse() {
                return isHungry() && super.canUse();
            }
        });
        goalSelector.addGoal(7, new BaskGoal());
        goalSelector.addGoal(8, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(9, new LieAboutGoal());
        goalSelector.addGoal(10, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 8.0F));
        targetSelector.addGoal(1, new HuntGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_WARNING, false);
    }

    @Override
    public List<String> coatNames() {
        return COATS;
    }

    @Override
    protected int wildCoat(ServerLevelAccessor level, RandomSource random) {
        return random.nextInt(COATS.size());
    }

    @Override
    public TagKey<Item> food() {
        return BigReptiles.KOMODO_DRAGON_FOOD;
    }

    @Override
    protected int clutchSize() {
        return 3;
    }

    // --- Its temper

    /** Whether it's warning somebody off, its throat blown up. Works on the client too. */
    public boolean isWarning() {
        return entityData.get(DATA_WARNING);
    }

    /** Whether {@code player} has come too close, and isn't treading softly or bringing it something to eat. */
    public boolean isBotheredBy(Player player) {
        return !isTrusting() && !isBaby() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) && player.isAlive() && !player.isCrouching()
                && distanceToSqr(player) < WARN_RANGE * WARN_RANGE && !(isHungry() && (isFood(player.getMainHandItem()) || isFood(player.getOffhandItem())));
    }

    /** Its bite leaves whoever it's bitten weak and slow, and it's content to wait. */
    @Override
    public boolean doHurtTarget(Entity target) {
        level().broadcastEntityEvent(this, BITE_EVENT);
        playSound(BigReptiles.KOMODO_BITE.get(), 1.0F, getVoicePitch());
        boolean hurt = super.doHurtTarget(target);
        if (hurt && target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.POISON, VENOM_TIME / 2), this);
            living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, VENOM_TIME), this);
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, VENOM_TIME, 1), this);
            bideUntil = level().getGameTime() + BIDE_TIME;
            if (!living.isAlive() && !(target instanceof Player)) {
                hungryAt = Math.max(hungryAt, level().getGameTime() + 100); // it lets go, and looks for what fell
            }
            if (target instanceof Player) {
                setTarget(null); // they've been told
            }
        }
        return hurt;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && isAlive() && !level().isClientSide()) {
            setResting(false);
            if (!isBaby() && source.getEntity() instanceof LivingEntity attacker && canAttack(attacker) && !(isTrusting() && attacker instanceof Player)
                    && !(attacker instanceof Player && !BigReptiles.komodoDragonsBite())) {
                setTarget(attacker);
            }
        }
        return hurt;
    }

    // --- Dinner

    /** Whether it's ready for another meal. */
    @Override
    public boolean isHungry() {
        return level().getGameTime() >= hungryAt;
    }

    public void setHungryIn(int ticks) {
        hungryAt = level().getGameTime() + ticks;
    }

    @Override
    protected void fed() {
        setHungryIn(MEAL_TIME);
        setTarget(null);
    }

    @Override
    protected boolean isWonOver() {
        return ++meals >= BigReptiles.komodoTrustMeals();
    }

    /** It bolts down {@code meat}, all of it. */
    private void wolfDown(ItemEntity meat) {
        int count = Math.min(4, meat.getItem().getCount());
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new net.minecraft.core.particles.ItemParticleOption(ParticleTypes.ITEM, meat.getItem().copyWithCount(1)), meat.getX(),
                    meat.getY() + 0.2, meat.getZ(), 8, 0.2, 0.1, 0.2, 0.05);
            level.broadcastEntityEvent(this, BITE_EVENT);
        }
        meat.getItem().shrink(count);
        if (meat.getItem().isEmpty()) {
            meat.discard();
        }
        playSound(SoundEvents.GENERIC_EAT, 1.0F, 0.6F);
        heal(4.0F);
        setHungryIn(MEAL_TIME);
    }

    /** Whether it would hunt {@code entity}. */
    public boolean isPrey(LivingEntity entity) {
        return entity != this && !isTrusting() && BigReptiles.bigReptilesHunt() && Predators.isFairGame(entity) && entity.getType().is(BigReptiles.KOMODO_DRAGON_PREY);
    }

    // --- Each tick

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        // All alone, and nearly out of the mood: she has a clutch by herself.
        if (isInLove() && getInLoveTime() == 40 && !isCarryingEggs()
                && level().getEntitiesOfClass(KomodoDragonEntity.class, getBoundingBox().inflate(MATE_RANGE), other -> other != this && !other.isBaby()).isEmpty()) {
            conceive(null);
            resetLove();
            setAge(6000);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            bitAgo++;
            throatO = throat;
            throat = Mth.approach(throat, isWarning() ? 1.0F : 0.0F, 0.12F);
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == BITE_EVENT) {
            bitAgo = 0;
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** Client side: how far its jaws are open for a bite, 0 to 1 and back. */
    public float getBite(float partialTick) {
        float time = (bitAgo + partialTick) / 10.0F;
        return time < 1.0F ? Mth.sin(time * Mth.PI) : 0.0F;
    }

    /** Client side: how far its throat's blown up, 0 to 1. */
    public float getThroat(float partialTick) {
        return Mth.lerp(partialTick, throatO, throat);
    }

    // --- Sounds

    @Override
    protected SoundEvent getAmbientSound() {
        return BigReptiles.KOMODO_BREATH.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return BigReptiles.KOMODO_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return BigReptiles.KOMODO_HURT.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.15F, 0.8F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("HungryAt", hungryAt);
        tag.putInt("Meals", meals);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        hungryAt = tag.getLong("HungryAt");
        meals = tag.getInt("Meals");
    }

    // --- Goals

    /** Someone has come too near: it swells up its throat and hisses at them, and if they stay, it comes for them. */
    private final class WarnGoal extends Goal {
        @Nullable
        private Player intruder;
        private int ticks;
        private int nextLook;

        WarnGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (getTarget() != null || isTrusting() || isBaby() || --nextLook > 0) {
                return false;
            }
            nextLook = 5;
            intruder = level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(WARN_RANGE, 2.0, WARN_RANGE),
                            player -> isBotheredBy(player) && hasLineOfSight(player)).stream()
                    .min(Comparator.comparingDouble(KomodoDragonEntity.this::distanceToSqr)).orElse(null);
            return intruder != null;
        }

        @Override
        public boolean canContinueToUse() {
            return intruder != null && getTarget() == null && (isBotheredBy(intruder) || ticks < 20);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().stop();
            entityData.set(DATA_WARNING, true);
        }

        @Override
        public void stop() {
            intruder = null;
            entityData.set(DATA_WARNING, false);
            nextLook = getTarget() == null && ticks >= WARN_TIME ? 60 : 10;
        }

        @Override
        public void tick() {
            if (intruder == null) {
                return;
            }
            getLookControl().setLookAt(intruder, 30.0F, 30.0F);
            if (ticks % 25 == 0) {
                playSound(BigReptiles.KOMODO_WARN.get(), 1.2F, getVoicePitch());
            }
            if (++ticks >= WARN_TIME) {
                if (BigReptiles.komodoDragonsBite() && canAttack(intruder)) {
                    setTarget(intruder);
                }
                intruder = null;
            }
        }
    }

    /** It goes for its target, bites, and lets the venom do its work before it bites again. */
    private final class ChargeGoal extends MeleeAttackGoal {
        ChargeGoal() {
            super(KomodoDragonEntity.this, 1.7, true);
        }

        @Override
        public boolean canUse() {
            return level().getGameTime() >= bideUntil && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity target = getTarget();
            return level().getGameTime() >= bideUntil && target != null && distanceToSqr(target) < 18.0 * 18.0 && super.canContinueToUse();
        }

        @Override
        public void stop() {
            super.stop();
            if (level().getGameTime() >= bideUntil) {
                setTarget(null); // too far off to bother
            }
        }
    }

    /** Hungry, it goes to the meat it smells, and clears it up. */
    private final class ScavengeGoal extends Goal {
        @Nullable
        private ItemEntity meat;
        private int ticks;
        private int nextLook;

        ScavengeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0) {
                return false;
            }
            nextLook = 15 + random.nextInt(15);
            if (!isHungry() || isInLove()) {
                return false;
            }
            meat = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(SMELL_RANGE, 6.0, SMELL_RANGE),
                            item -> item.isAlive() && !item.hasPickUpDelay() && isFood(item.getItem())).stream()
                    .min(Comparator.comparingDouble(KomodoDragonEntity.this::distanceToSqr)).orElse(null);
            return meat != null;
        }

        @Override
        public boolean canContinueToUse() {
            return meat != null && meat.isAlive() && isHungry() && ticks < 600;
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
            meat = null;
            nextLook = ticks >= 600 ? 400 : 20;
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (meat == null || !meat.isAlive()) {
                return;
            }
            getLookControl().setLookAt(meat, 30.0F, 30.0F);
            if (getBoundingBox().inflate(0.7, 0.5, 0.7).intersects(meat.getBoundingBox())) {
                wolfDown(meat);
                meat = null;
            } else if (ticks % 10 == 0) {
                getNavigation().moveTo(getNavigation().createPath(meat, 0), 1.2);
            }
            ticks++;
        }
    }

    /** Hungry, with no meat lying about, it looks for something to bite. */
    private final class HuntGoal extends Goal {
        private int nextLook = 40;

        @Override
        public boolean canUse() {
            if (--nextLook > 0) {
                return false;
            }
            nextLook = 40 + random.nextInt(40);
            if (isBaby() || isTrusting() || !isHungry() || isInLove() || getTarget() != null || isWarning()) {
                return false;
            }
            LivingEntity prey = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(12.0, 4.0, 12.0), KomodoDragonEntity.this::isPrey).stream()
                    .min(Comparator.comparingDouble(KomodoDragonEntity.this::distanceToSqr)).orElse(null);
            if (prey != null) {
                setTarget(prey);
            }
            return false;
        }
    }
}
