package io.github.reiko45.reikosfarming.boar;

import io.github.reiko45.reikosfarming.elk.KeepWithHerdGoal;
import io.github.reiko45.reikosfarming.mini.MiniAnimals;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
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
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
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
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A wild boar: a long-snouted, high-shouldered pig of the woods on slim legs, its coat of coarse brown-grey bristles standing
 * up in a mane along its back, small ears, a tufted tail. A grown boar has curving tusks; the piglets are striped. See
 * {@link WildBoars}.
 *
 * <ul>
 *   <li>Sows and piglets keep together in a sounder; grown boars go about alone. Wild ones are wary, and keep away from people.</li>
 *   <li>It roots about in the grass now and then (see {@link #root}), and at night a wild one comes out to the fields to eat the
 *       ripe crops it can get at ({@link BoarRaidGoal}).</li>
 *   <li>Leave a wild one be ({@code wildBoarCharge}): hurt it and it charges whoever hurt it, and a sow charges anyone who comes
 *       within {@value #PIGLET_GUARD} blocks of her piglets. It calms down {@value #CALM_TIME} ticks after the last blow.</li>
 *   <li>A wild piglet fed from your hand may be won over and grows up tame: tame boar never charge or raid, and breed. A grown
 *       wild one won't take food from your hand.</li>
 * </ul>
 */
public class WildBoarEntity extends Animal implements OwnableEntity {
    /** How long after the last blow a charging boar calms down, in ticks. */
    public static final int CALM_TIME = 300;
    /** How close to her piglets a wild sow lets anyone come before she charges. */
    public static final double PIGLET_GUARD = 5.0;
    /** How far from her a piglet can be and still be hers to guard. */
    public static final double PIGLET_RANGE = 10.0;
    /** How close a person may come before a wild boar moves off. */
    public static final float WARY_DISTANCE = 8.0F;
    /** The chance a rooting turns something up. */
    public static final float FIND_CHANCE = 0.25F;
    /** How long it noses at the ground for a rooting (or a crop), in ticks. */
    public static final int NOSE_TIME = 40;
    private static final double CHARGE_SPEED = 1.6;
    private static final byte NOSE_EVENT = 124;

    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(WildBoarEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_MALE = SynchedEntityData.defineId(WildBoarEntity.class, EntityDataSerializers.BOOLEAN);

    /** A wild boar's coat. */
    public enum Coat {
        /** The usual: grizzled brown-grey bristles, darker on the legs and snout. */
        BROWN("brown"),
        /** A darker boar, nearly black-brown. */
        DARK("dark"),
        /** Rare: a pale, tawny blond boar. */
        BLOND("blond");

        private final String name;

        Coat(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        public static Coat byId(int id) {
            Coat[] coats = values();
            return id >= 0 && id < coats.length ? coats[id] : BROWN;
        }

        public static Coat byName(String name) {
            for (Coat coat : values()) {
                if (coat.name.equals(name)) {
                    return coat;
                }
            }
            return BROWN;
        }

        /** A wild boar's coat: brown mostly, a quarter dark, one in thirty blond. */
        public static Coat wild(RandomSource random) {
            int roll = random.nextInt(30);
            return roll == 0 ? BLOND : roll < 8 ? DARK : BROWN;
        }

        /** A piglet's coat: like one parent or the other. */
        public static Coat inherit(Coat a, Coat b, RandomSource random) {
            return random.nextBoolean() ? a : b;
        }
    }

    /** Whether it's used to people: won over as a piglet, or born of tame boar. */
    private boolean tame;
    /** Who won it over (or bred it), when it's tame. */
    @Nullable
    private UUID owner;
    /** When it calms down after a charge, as a game time. */
    private long calmAt;
    /** Ticks until it next roots about. */
    private int rootIn;
    /** How many ripe crops it has eaten tonight, and which night that was. */
    private int mealsTonight;
    private long mealNight = Long.MIN_VALUE;
    /** How many crops it has eaten, and times it has rooted. Not saved. */
    private int meals;
    private int rootings;
    /** Client side: ticks left of nosing at the ground. */
    private int noseTicks;

    public WildBoarEntity(EntityType<? extends WildBoarEntity> type, Level level) {
        super(type, level);
        rootIn = nextRoot();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ARMOR, 2.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new ChargeGoal());
        goalSelector.addGoal(1, new PigletPanicGoal());
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new HandTemptGoal());
        goalSelector.addGoal(3, new WaryGoal());
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(5, new BoarRaidGoal(this));
        goalSelector.addGoal(6, new KeepWithSounderGoal());
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new StandUpForItselfGoal());
        targetSelector.addGoal(2, new GuardPigletsGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, Coat.BROWN.ordinal());
        builder.define(DATA_MALE, false);
    }

    public Coat getCoat() {
        return Coat.byId(entityData.get(DATA_COAT));
    }

    public void setCoat(Coat coat) {
        entityData.set(DATA_COAT, coat.ordinal());
    }

    /** Whether it's a boar (a male) rather than a sow. Works on the client too. */
    public boolean isMale() {
        return entityData.get(DATA_MALE);
    }

    public void setMale(boolean male) {
        entityData.set(DATA_MALE, male);
    }

    /** Whether it carries tusks: a grown boar. Works on the client too. */
    public boolean hasTusks() {
        return isMale() && !isBaby();
    }

    // --- Tame and wild

    public boolean isTame() {
        return tame;
    }

    public void setTame(boolean tame) {
        this.tame = tame;
        if (tame) {
            setPersistenceRequired();
        } else {
            owner = null;
        }
    }

    @Nullable
    @Override
    public UUID getOwnerUUID() {
        return tame ? owner : null;
    }

    public void setOwnerUUID(@Nullable UUID owner) {
        this.owner = owner;
    }

    // --- Charging

    /** Whether it's a grown wild boar, which charges whoever hurts it (or, a sow, comes too near her piglets). */
    public boolean charges() {
        return !isBaby() && !tame && WildBoars.charges();
    }

    /** Her piglets: the young boar within {@value #PIGLET_RANGE} blocks of a sow. A boar has none to guard. */
    public List<WildBoarEntity> piglets() {
        if (isMale() || isBaby()) {
            return List.of();
        }
        return level().getEntitiesOfClass(WildBoarEntity.class, getBoundingBox().inflate(PIGLET_RANGE), other -> other.isBaby() && other.isAlive());
    }

    /** Which of {@code players} has come too close to a wild sow's piglets, or null. */
    @Nullable
    public Player threatAmong(List<? extends Player> players) {
        if (!charges()) {
            return null;
        }
        for (WildBoarEntity piglet : piglets()) {
            Player nearest = null;
            double best = PIGLET_GUARD * PIGLET_GUARD;
            for (Player player : players) {
                double distance = player.distanceToSqr(piglet);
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
                playSound(WildBoars.SNORT.get(), 1.2F, getVoicePitch());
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

    /** A charge home: tusks first, a blow that throws its target back. */
    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            playSound(SoundEvents.HOGLIN_ATTACK, 0.8F, 1.2F);
        }
        return hit;
    }

    // --- Rooting

    private int nextRoot() {
        int time = WildBoars.rootTime();
        return time / 2 + random.nextInt(Math.max(1, time));
    }

    public int rootings() {
        return rootings;
    }

    /** It noses at the ground (drawn on the client), grunting. */
    public void nose() {
        level().broadcastEntityEvent(this, NOSE_EVENT);
        playSound(WildBoars.GRUNT.get(), 0.9F, getVoicePitch());
    }

    /**
     * Roots in the ground it stands on, if it's something it roots in (grass, podzol and the like): turns it over to dirt, and
     * now and then digs something up ({@link WildBoars#ROOTING_FINDS}). Returns whether it rooted.
     */
    public boolean root(ServerLevel level) {
        if (isPassenger() || !onGround() || isBaby()) {
            return false;
        }
        BlockPos below = getBlockPosBelowThatAffectsMyMovement();
        BlockState ground = level.getBlockState(below);
        if (!ground.is(MiniAnimals.ROOTABLE)) {
            return false;
        }
        nose();
        level.levelEvent(2001, below, Block.getId(ground));
        level.setBlockAndUpdate(below, Blocks.DIRT.defaultBlockState());
        level.gameEvent(GameEvent.BLOCK_CHANGE, below, GameEvent.Context.of(this, ground));
        rootings++;
        if (random.nextFloat() < FIND_CHANCE) {
            for (ItemStack find : dig(level)) {
                spawnAtLocation(find, 0.3F);
            }
        }
        return true;
    }

    /** One roll of what a rooting turns up. */
    public List<ItemStack> dig(ServerLevel level) {
        LootTable table = level.getServer().reloadableRegistries().getLootTable(WildBoars.ROOTING_FINDS);
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, position())
                .withParameter(LootContextParams.THIS_ENTITY, this)
                .create(LootContextParamSets.GIFT);
        return table.getRandomItems(params);
    }

    // --- Raiding the fields

    /** Whether it's a grown wild boar out raiding the fields: at night, raids on ({@code wildBoarRaids}). */
    public boolean raids() {
        return !isBaby() && !tame && WildBoars.raids() && level().isNight() && getTarget() == null && !isLeashed()
                && (!(level() instanceof ServerLevel level) || EventHooks.canEntityGrief(level, this));
    }

    /** How many more ripe crops it can eat tonight. */
    public int mealsLeft() {
        long night = Math.floorDiv(level().getDayTime() + 12000L, 24000L);
        return night == mealNight ? Math.max(0, WildBoars.appetite() - mealsTonight) : WildBoars.appetite();
    }

    public int meals() {
        return meals;
    }

    /** It eats the ripe crop at {@code crop}, roots and all: the crop is gone, and nothing's left to harvest. */
    public void eatCrop(ServerLevel level, BlockPos crop) {
        BlockState state = level.getBlockState(crop);
        level.levelEvent(2001, crop, Block.getId(state));
        level.removeBlock(crop, false);
        level.gameEvent(GameEvent.BLOCK_DESTROY, crop, GameEvent.Context.of(this, state));
        playSound(SoundEvents.GENERIC_EAT, 0.8F, 0.8F);
        long night = Math.floorDiv(level.getDayTime() + 12000L, 24000L);
        if (night != mealNight) {
            mealNight = night;
            mealsTonight = 0;
        }
        mealsTonight++;
        meals++;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            if (noseTicks > 0) {
                noseTicks--;
            }
            return;
        }
        if (getTarget() != null && (level().getGameTime() >= calmAt || !charges())) {
            setTarget(null);
        }
        if (level() instanceof ServerLevel level && isAlive() && --rootIn <= 0) {
            rootIn = nextRoot();
            if (WildBoars.rooting() && getTarget() == null && EventHooks.canEntityGrief(level, this)) {
                root(level);
            }
        }
    }

    // --- How it's drawn

    /** How far down its snout is, nosing at the ground, 0 to 1. Client side. */
    public float getNose(float partialTick) {
        if (noseTicks <= 0) {
            return 0.0F;
        }
        float t = noseTicks - partialTick;
        return Mth.clamp(Math.min(t, NOSE_TIME - t) / 6.0F, 0.0F, 1.0F);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == NOSE_EVENT) {
            noseTicks = NOSE_TIME;
        } else {
            super.handleEntityEvent(id);
        }
    }

    // --- Players

    /**
     * A wild piglet takes food from your hand, and is now and then won over ({@code wildBoarTameChance}): hearts when it is, a
     * puff of smoke when it takes the food and stays wild. A grown wild boar won't come to your hand. A tame one is fed and bred
     * as usual.
     */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!tame && isFood(stack)) {
            if (!isBaby()) {
                if (!level().isClientSide()) {
                    player.displayClientMessage(Component.translatable("entity.reikosfarming.wild_boar.wary"), true);
                }
                return InteractionResult.sidedSuccess(level().isClientSide());
            }
            if (level() instanceof ServerLevel level) {
                usePlayerItem(player, hand, stack);
                if (random.nextDouble() < WildBoars.tameChance()) {
                    setTame(true);
                    owner = player.getUUID();
                    setTarget(null);
                    getNavigation().stop();
                    level.sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight(), getZ(), 5, 0.3, 0.2, 0.3, 0.0);
                } else {
                    level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + getBbHeight(), getZ(), 6, 0.3, 0.2, 0.3, 0.02);
                }
                playSound(WildBoars.GRUNT.get(), 0.8F, getVoicePitch());
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    // --- Breeding and spawning

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(WildBoars.FOOD);
    }

    /** Only tame boar breed. */
    @Override
    public boolean canFallInLove() {
        return tame && super.canFallInLove();
    }

    /** A piglet takes after one parent's coat, and (born of tame boar) is tame. */
    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        WildBoarEntity piglet = WildBoars.ENTITY.get().create(level);
        if (piglet != null) {
            Coat other = otherParent instanceof WildBoarEntity boar ? boar.getCoat() : getCoat();
            piglet.setCoat(Coat.inherit(getCoat(), other, random));
            piglet.setMale(random.nextBoolean());
            piglet.setTame(true);
            piglet.owner = owner;
        }
        return piglet;
    }

    /** What a sounder spawning together keeps count of: it makes its own piglets, never vanilla's. */
    static final class SounderData extends AgeableMob.AgeableMobGroupData {
        SounderData() {
            super(false);
        }
    }

    /**
     * Out in the wild a sounder spawns together: the first a sow, the others piglets, more sows, and now and then a young boar.
     * Any other way (a spawn egg, a command) it's a grown wild boar or sow.
     */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        RandomSource random = level.getRandom();
        setCoat(Coat.wild(random));
        boolean wild = spawnType == MobSpawnType.NATURAL || spawnType == MobSpawnType.CHUNK_GENERATION;
        if (wild && groupData instanceof SounderData) {
            float roll = random.nextFloat();
            if (roll < 0.5F) {
                setAge(AgeableMob.BABY_START_AGE);
                setMale(random.nextBoolean());
            } else {
                setMale(roll >= 0.8F);
            }
        } else if (wild) {
            setMale(false);
            groupData = new SounderData();
        } else {
            setMale(random.nextBoolean());
        }
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    /** A grown boar leaves its tusks. */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (hasTusks()) {
            spawnAtLocation(new ItemStack(WildBoars.BOAR_TUSK.get(), 1 + random.nextInt(2)));
        }
    }

    // --- The rest

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return WildBoars.GRUNT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return WildBoars.SQUEAL.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return WildBoars.DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return isBaby() ? (random.nextFloat() - random.nextFloat()) * 0.2F + 1.5F : super.getVoicePitch() * (isMale() ? 0.85F : 1.0F);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.PIG_STEP, 0.15F, 0.9F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", getCoat().getSerializedName());
        tag.putBoolean("Male", isMale());
        tag.putBoolean("Tame", tame);
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
        if (mealNight != Long.MIN_VALUE) {
            tag.putLong("MealNight", mealNight);
            tag.putInt("MealsTonight", mealsTonight);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(Coat.byName(tag.getString("Coat")));
        setMale(tag.getBoolean("Male"));
        tame = tag.getBoolean("Tame");
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        mealNight = tag.contains("MealNight") ? tag.getLong("MealNight") : Long.MIN_VALUE;
        mealsTonight = tag.getInt("MealsTonight");
    }

    // --- Goals

    /** A grown wild boar runs at whoever it's angry with, head down, tusks first. */
    private final class ChargeGoal extends MeleeAttackGoal {
        ChargeGoal() {
            super(WildBoarEntity.this, CHARGE_SPEED, true);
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

    /** Piglets run when hurt; so do tame boar, and grown ones with no one to charge. */
    private final class PigletPanicGoal extends PanicGoal {
        PigletPanicGoal() {
            super(WildBoarEntity.this, 1.8);
        }

        @Override
        protected boolean shouldPanic() {
            return super.shouldPanic() && (!charges() || getTarget() == null || isOnFire() || isFreezing());
        }
    }

    /** Tame boar, and wild piglets, follow someone holding their food; a grown wild one doesn't. */
    private final class HandTemptGoal extends TemptGoal {
        HandTemptGoal() {
            super(WildBoarEntity.this, 1.1, stack -> stack.is(WildBoars.FOOD), false);
        }

        @Override
        public boolean canUse() {
            return (tame || isBaby()) && super.canUse();
        }
    }

    /** A grown wild boar keeps its distance from people, unless it's charging (or a sow, guarding). */
    private final class WaryGoal extends AvoidEntityGoal<Player> {
        WaryGoal() {
            super(WildBoarEntity.this, Player.class, WARY_DISTANCE, 1.0, 1.4, EntitySelector.NO_CREATIVE_OR_SPECTATOR::test);
        }

        @Override
        public boolean canUse() {
            return !tame && !isBaby() && getTarget() == null && super.canUse();
        }
    }

    /** Sows and piglets keep together in their sounder; a grown boar goes his own way. */
    private final class KeepWithSounderGoal extends KeepWithHerdGoal<WildBoarEntity> {
        KeepWithSounderGoal() {
            super(WildBoarEntity.this, WildBoarEntity.class, 1.0);
        }

        @Override
        public boolean canUse() {
            return !hasTusks() && super.canUse();
        }
    }

    /** Hurt, a grown wild boar turns on whoever hurt it. */
    private final class StandUpForItselfGoal extends HurtByTargetGoal {
        StandUpForItselfGoal() {
            super(WildBoarEntity.this);
        }

        @Override
        public boolean canUse() {
            return charges() && super.canUse();
        }
    }

    /** A wild sow turns on anyone who comes within {@value #PIGLET_GUARD} blocks of her piglets. */
    private final class GuardPigletsGoal extends TargetGoal {
        @Nullable
        private Player threat;
        private int nextLook;

        GuardPigletsGoal() {
            super(WildBoarEntity.this, false);
            setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(10);
            threat = threatAmong(level().players());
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
