package io.github.reiko45.reikosfarming.river;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.AbstractSchoolingFish;
import net.minecraft.world.entity.animal.Bucketable;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A piranha: a small fish, all chin and teeth. One on its own is as shy as any other; it takes a shoal to be brave (see
 * {@link RiverLife}).
 *
 * <ul>
 *   <li>A shoal of {@value #SHOAL} or more goes for whoever's hurt and in the water with it, and for monsters off the land whether they're
 *       hurt or not ({@link FrenzyGoal}, {@code piranhasBite}). Once it's eaten, it leaves everyone in peace for five minutes.</li>
 *   <li>Raw meat in the water goes the same way ({@link StripGoal}): there's nothing left of it but, now and then, a bone.</li>
 *   <li>It leaves you alone with a river dolphin about: that's what eats piranhas.</li>
 * </ul>
 */
public class PiranhaEntity extends AbstractSchoolingFish {
    private static final EntityDataAccessor<Byte> DATA_VARIANT = SynchedEntityData.defineId(PiranhaEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_FRENZIED = SynchedEntityData.defineId(PiranhaEntity.class, EntityDataSerializers.BOOLEAN);
    /** How many make a shoal that dares, and how far off they count, in blocks. */
    public static final int SHOAL = 3;
    public static final double SHOAL_RANGE = 8.0;
    /** How far off they smell blood, or meat, in blocks. */
    public static final double SCENT = 12.0;
    /** How much of its health something has to have lost before they go for it. */
    public static final float HURT = 0.75F;
    /** How long they've had enough for, once they've eaten, in ticks. */
    public static final int FULL_TIME = 6000;
    /** How far off a river dolphin keeps them off people, in blocks. */
    public static final double DOLPHIN_RANGE = 12.0;
    private static final int BITE_TIME = 12;

    /** The kinds there are: red in the belly, and now and then a black one. */
    public enum Variant implements StringRepresentable {
        RED, BLACK;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        static Variant byName(String name) {
            return "black".equals(name) ? BLACK : RED;
        }

        static Variant wild(RandomSource random) {
            return random.nextInt(6) == 0 ? BLACK : RED;
        }
    }

    /** The game time until which it's had enough. */
    private long fullUntil;

    public PiranhaEntity(EntityType<? extends PiranhaEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractSchoolingFish.createAttributes()
                .add(Attributes.MAX_HEALTH, 4.0)
                .add(Attributes.ATTACK_DAMAGE, 2.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        // A lone one keeps clear of people, like any fish; not a shoal.
        goalSelector.removeAllGoals(goal -> goal instanceof AvoidEntityGoal<?>);
        goalSelector.addGoal(1, new FrenzyGoal());
        goalSelector.addGoal(2, new StripGoal());
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, 8.0F, 1.6, 1.4, player -> !player.isSpectator() && !isShoal()));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, (byte) 0);
        builder.define(DATA_FRENZIED, false);
    }

    public Variant getVariant() {
        return entityData.get(DATA_VARIANT) == 1 ? Variant.BLACK : Variant.RED;
    }

    public void setVariant(Variant variant) {
        entityData.set(DATA_VARIANT, (byte) variant.ordinal());
    }

    /** Whether it's tearing into something. Works on the client too. */
    public boolean isFrenzied() {
        return entityData.get(DATA_FRENZIED);
    }

    private void setFrenzied(boolean frenzied) {
        entityData.set(DATA_FRENZIED, frenzied);
    }

    @Override
    public int getMaxSchoolSize() {
        return 9;
    }

    // --- What the shoal goes for

    /** Whether there are enough of them here to be brave. */
    public boolean isShoal() {
        return level().getEntitiesOfClass(PiranhaEntity.class, getBoundingBox().inflate(SHOAL_RANGE), one -> one.isAlive() && one.isInWater()).size() >= SHOAL;
    }

    public boolean isFull() {
        return level().getGameTime() < fullUntil;
    }

    public void eatFill() {
        fullUntil = level().getGameTime() + FULL_TIME;
    }

    /** It could eat again. */
    public void makeHungry() {
        fullUntil = 0L;
    }

    /** Whether a shoal would go for {@code victim}. */
    public boolean wouldBite(LivingEntity victim) {
        if (!RiverLife.piranhasBite() || !victim.isAlive() || !victim.isInWater() || victim.getType().is(RiverLife.PIRANHAS_LEAVE) || victim instanceof PiranhaEntity) {
            return false;
        }
        if (victim instanceof Player player) {
            if (player.isCreative() || player.isSpectator() || level().getDifficulty() == Difficulty.PEACEFUL
                    || !level().getEntitiesOfClass(RiverDolphinEntity.class, player.getBoundingBox().inflate(DOLPHIN_RANGE), LivingEntity::isAlive).isEmpty()) {
                return false;
            }
        } else if (victim instanceof Enemy) {
            return true;
        }
        return victim.getHealth() < victim.getMaxHealth() * HURT;
    }

    /** It takes a bite out of {@code victim}. */
    public void bite(LivingEntity victim) {
        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * (victim instanceof Player ? 0.5F : 1.0F);
        if (victim.hurt(damageSources().mobAttack(this), damage)) {
            playSound(RiverLife.PIRANHA_FRENZY.get(), 0.7F, 0.9F + random.nextFloat() * 0.3F);
        }
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.BUBBLE, getX(), getY() + 0.2, getZ(), 4, 0.25, 0.2, 0.25, 0.05);
        }
        if (!victim.isAlive()) {
            for (PiranhaEntity one : level().getEntitiesOfClass(PiranhaEntity.class, getBoundingBox().inflate(SHOAL_RANGE))) {
                one.eatFill();
            }
        }
    }

    /** It eats one of what's in {@code meat}. */
    public void strip(ItemEntity meat) {
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        ItemStack stack = meat.getItem();
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, stack.copyWithCount(1)), meat.getX(), meat.getY() + 0.2, meat.getZ(), 8, 0.2, 0.15, 0.2, 0.05);
        level.sendParticles(ParticleTypes.BUBBLE, meat.getX(), meat.getY() + 0.2, meat.getZ(), 10, 0.3, 0.2, 0.3, 0.05);
        playSound(RiverLife.PIRANHA_FRENZY.get(), 0.7F, 0.9F + random.nextFloat() * 0.3F);
        heal(1.0F);
        ItemStack rest = stack.copyWithCount(stack.getCount() - 1);
        if (rest.isEmpty()) {
            meat.discard();
        } else {
            meat.setItem(rest);
        }
        if (random.nextDouble() < RiverLife.boneChance()) {
            ItemEntity bone = new ItemEntity(level, meat.getX(), meat.getY(), meat.getZ(), new ItemStack(Items.BONE));
            bone.setDefaultPickUpDelay();
            level.addFreshEntity(bone);
        }
    }

    // --- Coming and going

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        setVariant(Variant.wild(level.getRandom()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Buckets

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(RiverLife.PIRANHA_BUCKET.get());
    }

    @Override
    public void saveToBucketTag(ItemStack stack) {
        super.saveToBucketTag(stack);
        CustomData.update(DataComponents.BUCKET_ENTITY_DATA, stack, tag -> tag.putString("Variant", getVariant().getSerializedName()));
    }

    @Override
    public void loadFromBucketTag(CompoundTag tag) {
        Bucketable.loadDefaultDataFromBucketTag(this, tag);
        if (tag.contains("Variant")) {
            setVariant(Variant.byName(tag.getString("Variant")));
        }
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Variant", getVariant().getSerializedName());
        tag.putLong("FullUntil", fullUntil);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setVariant(Variant.byName(tag.getString("Variant")));
        fullUntil = tag.getLong("FullUntil");
    }

    // --- Sounds

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SALMON_AMBIENT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return RiverLife.PIRANHA_BARK.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return RiverLife.PIRANHA_BARK.get();
    }

    @Override
    protected SoundEvent getFlopSound() {
        return SoundEvents.SALMON_FLOP;
    }

    // --- Goals

    /** Heads for {@code to} fast: along a path while it's a way off, and straight at it from close by, where a path has no more to say. */
    private void dart(Vec3 to) {
        Vec3 way = to.subtract(position());
        if (way.lengthSqr() > 9.0) {
            if (tickCount % 5 == 0 || getNavigation().isDone()) {
                getNavigation().moveTo(to.x, to.y, to.z, 2.4);
            }
            return;
        }
        getNavigation().stop();
        if (way.lengthSqr() > 0.01) {
            setDeltaMovement(getDeltaMovement().lerp(way.normalize().scale(0.26), 0.25));
            setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F, 30.0F));
            yBodyRot = getYRot();
        }
    }

    /** With enough of them about, it goes for whoever's bleeding in the water, and keeps at it. */
    private final class FrenzyGoal extends Goal {
        @Nullable
        private LivingEntity victim;
        private int ticks;
        private int pause;

        FrenzyGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isInWater() || isFull() || (tickCount + getId()) % 10 > 1) {
                return false;
            }
            victim = null;
            for (LivingEntity one : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SCENT, SCENT * 0.6, SCENT), PiranhaEntity.this::wouldBite)) {
                if (victim == null || one.distanceToSqr(PiranhaEntity.this) < victim.distanceToSqr(PiranhaEntity.this)) {
                    victim = one;
                }
            }
            return victim != null && isShoal();
        }

        @Override
        public boolean canContinueToUse() {
            return victim != null && isInWater() && !isFull() && ticks < 600 && wouldBite(victim) && distanceToSqr(victim) < 24.0 * 24.0;
        }

        @Override
        public void start() {
            ticks = 0;
            pause = 0;
        }

        @Override
        public void stop() {
            victim = null;
            setFrenzied(false);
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
            pause--;
            // In at one side, a bite, and out at the other.
            boolean close = getBoundingBox().inflate(0.35).intersects(victim.getBoundingBox());
            setFrenzied(distanceToSqr(victim) < 9.0);
            double angle = (getId() * 2.4 + ticks * 0.17) % (Math.PI * 2.0);
            Vec3 round = new Vec3(Math.cos(angle), 0.0, Math.sin(angle)).scale(pause > BITE_TIME / 2 ? 1.1 : 0.2);
            dart(victim.position().add(round.x, victim.getBbHeight() * 0.35, round.z));
            if (close && pause <= 0) {
                pause = BITE_TIME + random.nextInt(8);
                bite(victim);
            }
        }
    }

    /** Raw meat that has fallen in: it's stripped to the bone. */
    private final class StripGoal extends Goal {
        @Nullable
        private ItemEntity meat;
        private int ticks;
        private int chewing;

        StripGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean isMeal(ItemEntity item) {
            return item.isAlive() && item.isInWater() && item.getItem().is(RiverLife.PIRANHA_FOOD);
        }

        @Override
        public boolean canUse() {
            if (!isInWater() || (tickCount + getId()) % 10 > 1) {
                return false;
            }
            List<ItemEntity> found = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(SCENT, SCENT * 0.6, SCENT), this::isMeal);
            meat = null;
            for (ItemEntity one : found) {
                if (meat == null || one.distanceToSqr(PiranhaEntity.this) < meat.distanceToSqr(PiranhaEntity.this)) {
                    meat = one;
                }
            }
            return meat != null;
        }

        @Override
        public boolean canContinueToUse() {
            return meat != null && isInWater() && ticks < 400 && isMeal(meat);
        }

        @Override
        public void start() {
            ticks = 0;
            chewing = 0;
        }

        @Override
        public void stop() {
            meat = null;
            setFrenzied(false);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (meat == null) {
                return;
            }
            ticks++;
            dart(meat.position());
            boolean close = getBoundingBox().inflate(0.45).intersects(meat.getBoundingBox());
            setFrenzied(close);
            if (close && ++chewing >= BITE_TIME * 2) {
                chewing = 0;
                strip(meat);
            }
        }
    }
}
