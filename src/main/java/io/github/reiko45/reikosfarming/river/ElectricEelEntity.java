package io.github.reiko45.reikosfarming.river;

import io.github.reiko45.reikosfarming.reef.ReefLife;
import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponents;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Bucketable;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * An electric eel: two metres of tail with a flat head on the front, lying about on the bottom of a muddy river. It charges itself up
 * (see {@link #getCharge}), and lets it all go at once (see {@link RiverLife}).
 *
 * <ul>
 *   <li>Come too close and it draws itself up, hums and crackles; stay there, and everything in the water round it gets a shock
 *       ({@link ShockGoal}, {@code electricEelsShock}). Boots of leather or rubber keep it out ({@link RiverLife#INSULATES}).</li>
 *   <li>It shocks fish the same way, and eats them while they're stunned.</li>
 *   <li>It leaves you be once you've fed it a fish.</li>
 *   <li>Flat, just after a shock, it can be scooped up in a Bucket. With a charge in it, the bucket bites back. In an
 *       {@link EelTankBlock Eel Tank} it lights the lamps.</li>
 * </ul>
 */
public class ElectricEelEntity extends SeaAnimal implements Bucketable {
    private static final EntityDataAccessor<Byte> DATA_CHARGE = SynchedEntityData.defineId(ElectricEelEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_FROM_BUCKET = SynchedEntityData.defineId(ElectricEelEntity.class, EntityDataSerializers.BOOLEAN);
    public static final int FULL = 100;
    /** With less than this it's flat: it can't shock, and it can be scooped up. */
    public static final int FLAT = 30;
    /** How many ticks it takes to gain one of the hundred. */
    private static final int CHARGE_PACE = 12;
    /** How close something can come before it takes against it, how far its shock reaches, both in blocks, and how long it warns, in ticks. */
    public static final double PATIENCE = 3.2;
    public static final double REACH = 4.5;
    public static final int WARN_TIME = 30;
    /** What a shock takes at full charge. */
    public static final float SHOCK = 6.0F;

    /** What it's doing: nothing in particular, drawing itself up, or letting go. */
    public enum Action {
        NONE, CHARGING, DISCHARGING
    }

    private int actionTime;
    /** Not saved. */
    private int shocks;

    public ElectricEelEntity(EntityType<? extends ElectricEelEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 16.0)
                .add(Attributes.MOVEMENT_SPEED, 0.08)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new ShockGoal());
        goalSelector.addGoal(1, new FleeGoal());
        goalSelector.addGoal(2, new BreedGoal(this, 1.2));
        goalSelector.addGoal(3, new TemptGoal(this, 1.3, this::isFood, false));
        goalSelector.addGoal(4, new HuntGoal());
        goalSelector.addGoal(5, new CruiseGoal(120) {
            @Nullable
            @Override
            protected Vec3 pick() {
                return pickSpot(getYRot(), 70.0F, 4.0, 10.0);
            }
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CHARGE, (byte) FULL);
        builder.define(DATA_FROM_BUCKET, false);
    }

    // --- What it is and what it's doing

    public Action getAction() {
        int action = actionId();
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    /** How much of a charge it has, from 0 to {@value #FULL}. */
    public int getCharge() {
        return entityData.get(DATA_CHARGE);
    }

    public void setCharge(int charge) {
        entityData.set(DATA_CHARGE, (byte) Mth.clamp(charge, 0, FULL));
    }

    public boolean isFlat() {
        return getCharge() < FLAT;
    }

    /** How often it has let go. */
    public int shocks() {
        return shocks;
    }

    @Override
    protected float turnRate() {
        return 9.0F;
    }

    @Override
    protected int hungerTime() {
        return 4800;
    }

    @Override
    protected int shallowest() {
        return 2;
    }

    @Override
    protected int deepest() {
        return 12;
    }

    /** It hunts by stunning things, so it needs a charge to. */
    @Override
    protected boolean isPrey(Entity prey) {
        return Shores.isWildFish(prey) && !isFlat();
    }

    /** A quick zap goes with every catch. */
    @Override
    protected void caught(Entity prey) {
        crackle(prey.position(), 14, 0.5);
        playSound(RiverLife.EEL_ZAP.get(), 0.5F, 1.5F);
        setCharge(getCharge() - 25);
        act(Action.DISCHARGING, 8);
    }

    private void act(Action action, int ticks) {
        setActionId(action.ordinal());
        actionTime = ticks;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            float charge = getCharge() / (float) FULL;
            if (isInWater() && random.nextFloat() < (getAction() == Action.CHARGING ? 0.9F : charge * 0.05F)) {
                level().addParticle(ParticleTypes.ELECTRIC_SPARK, getRandomX(1.1), getRandomY(), getRandomZ(1.1), 0.0, 0.0, 0.0);
            }
            return;
        }
        if (actionTime > 0 && --actionTime == 0) {
            setActionId(0);
        }
        if (getAction() == Action.NONE && tickCount % CHARGE_PACE == 0 && getCharge() < FULL) {
            setCharge(getCharge() + 1);
        }
    }

    // --- The shock

    private void crackle(Vec3 at, int count, double spread) {
        spray(ParticleTypes.ELECTRIC_SPARK, at.add(0.0, 0.2, 0.0), count, spread, spread * 0.4, 0.15);
    }

    /** Whether {@code victim} feels it when an eel lets go nearby. */
    public static boolean feels(LivingEntity victim) {
        return victim.isAlive() && victim.isInWater() && !(victim instanceof ElectricEelEntity) && !victim.getType().is(ReefLife.STING_PROOF)
                && !(victim instanceof Player player && (player.isCreative() || player.isSpectator()));
    }

    /** Whether {@code victim}'s boots keep a shock out. */
    public static boolean isInsulated(LivingEntity victim) {
        return victim.getItemBySlot(EquipmentSlot.FEET).is(RiverLife.INSULATES);
    }

    /** Whether it minds {@code who} being this close. */
    private boolean minds(LivingEntity who) {
        if (!feels(who)) {
            return false;
        }
        if (who == getLastHurtByMob()) {
            return true;
        }
        if (who instanceof Player player) {
            return !isTrusting() && !player.isShiftKeyDown() && !isFood(player.getMainHandItem()) && !isFood(player.getOffhandItem());
        }
        return who instanceof Enemy || who.getType().is(RiverLife.EELS_FEAR);
    }

    /** It lets go: everything in the water round it feels it. Returns how many did. */
    public int shock() {
        if (!(level() instanceof ServerLevel level)) {
            return 0;
        }
        float strength = getCharge() / (float) FULL;
        setCharge(0);
        act(Action.DISCHARGING, 14);
        shocks++;
        playSound(RiverLife.EEL_ZAP.get(), 1.4F, 1.0F);
        crackle(position(), 60, REACH * 0.45);
        int felt = 0;
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(REACH), ElectricEelEntity::feels)) {
            if (one.distanceToSqr(this) > REACH * REACH || isTrusting() && one instanceof Player || isInsulated(one)) {
                continue;
            }
            crackle(one.position().add(0.0, one.getBbHeight() * 0.5, 0.0), 12, 0.4);
            one.hurt(RiverLife.shockDamage(level, this), Math.max(1.0F, SHOCK * strength));
            one.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 3), this);
            felt++;
        }
        return felt;
    }

    // --- Fish from the hand, and a bucket

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Shores.FISH);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(Items.WATER_BUCKET) && isAlive()) {
            if (isFlat()) {
                return Bucketable.bucketMobPickup(player, hand, this).orElse(InteractionResult.PASS);
            }
            if (!level().isClientSide()) {
                player.displayClientMessage(Component.translatable("entity.reikosfarming.electric_eel.charged"), true);
                if (!isInsulated(player) && RiverLife.eelsShock() && level() instanceof ServerLevel level) {
                    player.hurt(RiverLife.shockDamage(level, this), 1.0F);
                    crackle(player.position().add(0.0, 1.0, 0.0), 10, 0.4);
                    playSound(RiverLife.EEL_ZAP.get(), 0.6F, 1.4F);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!isFood(stack)) {
            return super.mobInteract(player, hand);
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction()) {
            if (isTrusting() && getHealth() >= getMaxHealth() && !isHungry()) {
                return InteractionResult.PASS;
            }
            usePlayerItem(player, hand, stack);
            result = InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!level().isClientSide()) {
            heal(4.0F);
            fed();
            setTrusting(true);
            spray(ParticleTypes.HEART, position().add(0.0, getBbHeight() + 0.3, 0.0), 2, 0.3, 0.1, 0.02);
            playSound(SoundEvents.GENERIC_EAT, 0.6F, 1.2F);
        }
        return result;
    }

    @Override
    public boolean fromBucket() {
        return entityData.get(DATA_FROM_BUCKET);
    }

    @Override
    public void setFromBucket(boolean fromBucket) {
        entityData.set(DATA_FROM_BUCKET, fromBucket);
    }

    @Override
    public void saveToBucketTag(ItemStack stack) {
        Bucketable.saveDefaultDataToBucketTag(this, stack);
        CustomData.update(DataComponents.BUCKET_ENTITY_DATA, stack, tag -> {
            tag.putByte("Charge", (byte) getCharge());
            tag.putBoolean("Trusting", isTrusting());
            tag.putInt("Age", getAge());
        });
    }

    @Override
    public void loadFromBucketTag(CompoundTag tag) {
        Bucketable.loadDefaultDataFromBucketTag(this, tag);
        setCharge(tag.getByte("Charge"));
        setTrusting(tag.getBoolean("Trusting"));
        setAge(tag.getInt("Age"));
    }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(RiverLife.EEL_BUCKET.get());
    }

    @Override
    public SoundEvent getPickupSound() {
        return SoundEvents.BUCKET_FILL_FISH;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return super.requiresCustomPersistence() || fromBucket();
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return super.removeWhenFarAway(distanceToClosestPlayer) && !fromBucket();
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        ElectricEelEntity young = RiverLife.ELECTRIC_EEL.get().create(level);
        if (young != null) {
            young.setTrusting(true);
            young.setCharge(0);
        }
        return young;
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isInWater() && !isFlat() ? RiverLife.EEL_HUM.get() : null;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.COD_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.COD_DEATH;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("Charge", (byte) getCharge());
        tag.putBoolean("FromBucket", fromBucket());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCharge(tag.contains("Charge") ? tag.getByte("Charge") : FULL);
        setFromBucket(tag.getBoolean("FromBucket"));
    }

    // --- Goals

    /** Something's too close: it stops, draws itself up, hums, and if whatever it is hasn't taken the hint by then it lets go. */
    private final class ShockGoal extends Goal {
        @Nullable
        private LivingEntity bother;
        private int ticks;

        ShockGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isInWater() || isBaby() || isFlat() || getAction() != Action.NONE || !RiverLife.eelsShock() || (tickCount + getId()) % 5 > 1) {
                return false;
            }
            bother = nearest(LivingEntity.class, PATIENCE, one -> minds(one) && isClearTo(one.position()));
            return bother != null;
        }

        @Override
        public boolean canContinueToUse() {
            return bother != null && isInWater();
        }

        @Override
        public void start() {
            ticks = 0;
            setActionId(Action.CHARGING.ordinal());
            playSound(RiverLife.EEL_HUM.get(), 1.0F, 1.3F);
        }

        @Override
        public void stop() {
            bother = null;
            if (getAction() == Action.CHARGING) {
                setActionId(0);
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (bother == null) {
                return;
            }
            Vec3 to = bother.position().subtract(position());
            setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F, 8.0F));
            yBodyRot = getYRot();
            yHeadRot = getYRot();
            if (++ticks < WARN_TIME) {
                return;
            }
            boolean still = bother.isAlive() && minds(bother) && bother.distanceToSqr(ElectricEelEntity.this) < Mth.square(PATIENCE + 1.0);
            bother = null;
            if (still) {
                shock();
            }
        }
    }
}
