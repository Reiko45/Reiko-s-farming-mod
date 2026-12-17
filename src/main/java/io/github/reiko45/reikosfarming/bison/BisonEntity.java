package io.github.reiko45.reikosfarming.bison;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.shearing.Shearing;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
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
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.IShearable;

/**
 * A bison: a big, heavy beast with a towering hump over its shoulders, a thick shaggy cape of darker hair over its head,
 * shoulders and forelegs, a beard, short black horns curving up, and a short tufted tail. It breeds on wheat and oats.
 *
 * <ul>
 *   <li>Its coat is dark brown; one in fifty is white.</li>
 *   <li>It stands its ground ({@code bisonCharge}): hurt a grown bison and it charges whoever hurt it, and the grown bison
 *       round it charge too. They calm down {@value #CALM_TIME} ticks after the last blow. Calves run.</li>
 *   <li>Shears comb two to four Bison Wool out of its winter coat ({@link #onSheared}), more from a happy bison. The coat
 *       grows back by itself ({@link #growCoat}): in {@code bisonWoolRegrowTime} where it's mild, twice as fast where it's
 *       cold enough to snow, and not at all where it's hot; where it's hot, a bison in full coat moults it in tufts on the
 *       ground ({@link #moult}).</li>
 * </ul>
 */
public class BisonEntity extends Animal implements IShearable {
    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(BisonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SHORN = SynchedEntityData.defineId(BisonEntity.class, EntityDataSerializers.BOOLEAN);
    /** The least wool a bison gives (before animal care adds to it), and how many more it may give. */
    public static final int MIN_WOOL = 2;
    public static final int EXTRA_WOOL = 2;
    /** How long a bison stays angry after it (or one of its herd) was last hurt, in ticks. */
    public static final int CALM_TIME = 400;
    /** One in this many seconds, a bison in full coat somewhere hot moults it. */
    public static final int MOULT_CHANCE = 300;
    /** How much deeper a bison's voice is than a cow's. */
    private static final float VOICE = 0.6F;
    private static final double CHARGE_SPEED = 1.7;

    /** Its coat. */
    public enum Variant {
        BROWN("brown"),
        WHITE("white");

        private final String name;

        Variant(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        public static Variant byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : BROWN;
        }

        public static Variant byName(String name) {
            for (Variant variant : values()) {
                if (variant.name.equals(name)) {
                    return variant;
                }
            }
            return BROWN;
        }
    }

    /** How far a shorn bison's coat has grown back, in ticks of mild weather. */
    private int woolGrowth;
    /** When it calms down, as a game time. */
    private long calmAt;

    public BisonEntity(EntityType<? extends BisonEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.75)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.5)
                .add(Attributes.FOLLOW_RANGE, 16.0)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new ChargeGoal());
        goalSelector.addGoal(1, new CalfPanicGoal());
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.2, stack -> stack.is(Bison.FOOD), false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HerdDefenceGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, Variant.BROWN.ordinal());
        builder.define(DATA_SHORN, false);
    }

    /** On grass or snow, wherever it's light enough. */
    public static boolean checkBisonSpawnRules(EntityType<? extends Animal> type, ServerLevelAccessor level, MobSpawnType reason,
            BlockPos pos, RandomSource random) {
        return level.getBlockState(pos.below()).is(Bison.SPAWNS_ON) && isBrightEnoughToSpawn(level, pos);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Bison.FOOD);
    }

    /** Its thick coat keeps out the cold of powder snow. */
    @Override
    public boolean canFreeze() {
        return false;
    }

    // --- Its coat

    public Variant getVariant() {
        return Variant.byId(entityData.get(DATA_VARIANT));
    }

    public void setVariant(Variant variant) {
        entityData.set(DATA_VARIANT, variant.ordinal());
    }

    /** Whether it has lost its winter coat (to the shears, or moulting) and it hasn't grown back. Works on the client too. */
    public boolean isShorn() {
        return entityData.get(DATA_SHORN);
    }

    /** Whether it can be shorn now: grown, healthy and in its full coat. */
    public boolean readyForShearing() {
        return isAlive() && !isBaby() && !isShorn() && !AnimalCare.isSick(this);
    }

    /** How far its coat has grown back, out of {@code bisonWoolRegrowTime}. */
    public int woolGrowth() {
        return woolGrowth;
    }

    /** Gives it its full winter coat back. */
    public void regrowWool() {
        entityData.set(DATA_SHORN, false);
        woolGrowth = 0;
    }

    private void loseCoat() {
        entityData.set(DATA_SHORN, true);
        woolGrowth = 0;
    }

    /**
     * A second of its coat's year where the air is as {@code climate}: a shorn coat grows back a second's worth where it's
     * mild, two where it's cold, none where it's hot; a full coat somewhere hot is moulted, one time in
     * {@value #MOULT_CHANCE}. Returns the wool moulted, or an empty stack.
     */
    public ItemStack growCoat(Yaks.Climate climate) {
        if (isBaby()) {
            return ItemStack.EMPTY;
        }
        if (isShorn()) {
            woolGrowth += switch (climate) {
                case COLD -> 40;
                case MILD -> 20;
                case HOT -> 0;
            };
            if (woolGrowth >= Bison.woolRegrowTime()) {
                regrowWool();
            }
            return ItemStack.EMPTY;
        }
        return climate == Yaks.Climate.HOT && random.nextInt(MOULT_CHANCE) == 0 ? moult() : ItemStack.EMPTY;
    }

    /** Moults its winter coat: a tuft or two of wool falls to the ground. Returns what fell, or an empty stack. */
    public ItemStack moult() {
        if (level().isClientSide() || isBaby() || isShorn()) {
            return ItemStack.EMPTY;
        }
        ItemStack wool = Bison.woolFrom(getVariant(), 1 + random.nextInt(2));
        loseCoat();
        spawnAtLocation(wool.copy(), 0.5F);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + getBbHeight() * 0.7, getZ(), 12, 0.5, 0.3, 0.5, 0.0);
        }
        return wool;
    }

    /** Ticks until a shorn bison's coat is back if the air stays mild, or 0 if it has it. */
    public int ticksUntilWool() {
        return isShorn() ? Math.max(0, Bison.woolRegrowTime() - woolGrowth) : 0;
    }

    @Override
    public boolean isShearable(@Nullable Player player, ItemStack item, Level level, BlockPos pos) {
        return readyForShearing();
    }

    /**
     * Combs the wool out of its winter coat, by {@code player} (null for a Shearing Station): two to four Bison Wool (more
     * from a happy bison). On the client, or if it can't be shorn, it changes nothing and gives nothing.
     */
    @Override
    public List<ItemStack> onSheared(@Nullable Player player, ItemStack item, Level level, BlockPos pos) {
        if (level.isClientSide() || !readyForShearing()) {
            return List.of();
        }
        int count = MIN_WOOL + random.nextInt(EXTRA_WOOL + 1) + AnimalCare.extraWool(this);
        ItemStack wool = Bison.woolFrom(getVariant(), count);
        loseCoat();
        level.playSound(null, this, SoundEvents.SHEEP_SHEAR, player == null ? SoundSource.BLOCKS : SoundSource.PLAYERS, 1.0F, 0.7F);
        FarmLedger.recordGoods(this, player, wool);
        return List.of(wool);
    }

    // --- Right-clicking

    /** Shears on a bison that's shorn, or poorly, say so; otherwise they shear it (through {@link IShearable}). */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (Shearing.isShears(stack) && !isBaby() && !readyForShearing()) {
            if (!level().isClientSide()) {
                if (AnimalCare.isSick(this)) {
                    player.displayClientMessage(Component.translatable("care.reikosfarming.no_fiber", getDisplayName()), true);
                } else if (Yaks.climate(level(), blockPosition()) == Yaks.Climate.HOT) {
                    player.displayClientMessage(Component.translatable("entity.reikosfarming.bison.too_hot", getDisplayName()), true);
                } else {
                    String wait = StringUtil.formatTickDuration(ticksUntilWool(), level().tickRateManager().tickrate());
                    player.displayClientMessage(Component.translatable("entity.reikosfarming.bison.shorn", wait), true);
                }
            }
            return InteractionResult.CONSUME;
        }
        return super.mobInteract(player, hand);
    }

    // --- Standing its ground

    /** Whether it's a grown bison that charges whoever hurts it or its herd. */
    public boolean charges() {
        return !isBaby() && Bison.charges();
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && getTarget() != target) {
            calmAt = level().getGameTime() + CALM_TIME;
            if (!level().isClientSide()) {
                playSound(SoundEvents.COW_AMBIENT, 1.6F, 0.45F);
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

    /** Charging home: a heavy blow that throws its target back. */
    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            playSound(SoundEvents.GOAT_RAM_IMPACT, 1.0F, 0.7F);
        }
        return hit;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        if (getTarget() != null && (level().getGameTime() >= calmAt || !charges())) {
            setTarget(null);
        }
        if (tickCount % 20 == 0) {
            growCoat(Yaks.climate(level(), blockPosition()));
        }
    }

    // --- Sounds: a cow's, deeper

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.COW_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.COW_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.COW_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.COW_STEP, 0.2F, 0.7F);
    }

    @Override
    protected float getSoundVolume() {
        return 1.2F;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * VOICE;
    }

    // --- Being born and spawned

    @Nullable
    @Override
    public BisonEntity getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        BisonEntity calf = Bison.ENTITY.get().create(level);
        if (calf != null) {
            Variant mine = getVariant();
            Variant theirs = otherParent instanceof BisonEntity other ? other.getVariant() : mine;
            // A white calf now and then from two white parents; otherwise brown.
            calf.setVariant(mine == Variant.WHITE && theirs == Variant.WHITE && random.nextBoolean() ? Variant.WHITE : Variant.BROWN);
        }
        return calf;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnGroupData) {
        setVariant(random.nextInt(50) == 0 ? Variant.WHITE : Variant.BROWN);
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Variant", getVariant().getSerializedName());
        tag.putBoolean("Shorn", isShorn());
        tag.putInt("WoolGrowth", woolGrowth);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Variant")) {
            setVariant(Variant.byName(tag.getString("Variant")));
        }
        entityData.set(DATA_SHORN, tag.getBoolean("Shorn"));
        woolGrowth = tag.getInt("WoolGrowth");
    }

    // --- Goals

    /** A grown bison runs at whoever it's angry with, head down, and butts them. */
    private final class ChargeGoal extends MeleeAttackGoal {
        ChargeGoal() {
            super(BisonEntity.this, CHARGE_SPEED, true);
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

    /** Calves run when hurt; so do grown bison that don't charge, or have no one to charge (a creative player, say). */
    private final class CalfPanicGoal extends PanicGoal {
        CalfPanicGoal() {
            super(BisonEntity.this, 1.6);
        }

        @Override
        protected boolean shouldPanic() {
            return super.shouldPanic() && (!charges() || getTarget() == null || isOnFire() || isFreezing());
        }
    }

    /** Hurt, a grown bison turns on whoever hurt it, and calls the grown bison round it to do the same. */
    private final class HerdDefenceGoal extends HurtByTargetGoal {
        HerdDefenceGoal() {
            super(BisonEntity.this);
            setAlertOthers();
        }

        @Override
        public boolean canUse() {
            return charges() && super.canUse();
        }

        @Override
        protected void alertOther(Mob mob, LivingEntity target) {
            if (mob instanceof BisonEntity bison && bison.charges()) {
                super.alertOther(mob, target);
            }
        }
    }
}
