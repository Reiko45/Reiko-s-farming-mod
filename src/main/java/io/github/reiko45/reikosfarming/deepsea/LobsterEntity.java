package io.github.reiko45.reikosfarming.deepsea;

import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/**
 * A lobster: a crusher claw on one side, a cutter on the other, walking the bottom of the sea on eight thin legs (see {@link DeepSea}).
 *
 * <ul>
 *   <li>Near all of them are dark brown; one in a great many is blue, gold, calico, half and half, or white as a pearl
 *       ({@code rareLobsterChance}). In warm seas live spiny lobsters, which have no claws at all, and long feelers instead. In the rain
 *       they march along the bottom one behind the other ({@link MarchGoal}).</li>
 *   <li>It puts its claws up at anyone who comes close, and an empty hand gets pinched, unless it comes from behind: crouch, and it's yours
 *       ({@link LobsterItem}). A spiny one can't pinch.</li>
 *   <li>Hurt, it's off backwards with one flick of its tail.</li>
 *   <li>Two that have been fed don't have young there and then: she carries the eggs under her tail ({@link #isBerried}), and they hatch
 *       {@value #BROOD_TIME} ticks later.</li>
 *   <li>One that smells the bait in a {@link LobsterPotBlock Lobster Pot} walks in.</li>
 * </ul>
 */
public class LobsterEntity extends Animal {
    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(LobsterEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_BERRIED = SynchedEntityData.defineId(LobsterEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(LobsterEntity.class, EntityDataSerializers.BYTE);
    /** How much faster it sinks in water than a walking mob would. */
    private static final double SINK = 0.02;
    /** How far over the bottom a wild one may turn up. */
    private static final int BOTTOM_REACH = 7;
    /** How long she carries her eggs, in ticks. */
    public static final int BROOD_TIME = 6000;
    /** How close anyone can come before it puts its claws up, in blocks. */
    public static final double WARY = 2.8;
    /** What a pinch takes. */
    public static final float PINCH = 1.0F;
    /** How far off it smells bait, in blocks. */
    public static final int NOSE = 10;
    private static final int FLICK_TIME = 14;

    /** The colours lobsters come in, and the spiny ones, which are another kind. */
    public enum Variant implements StringRepresentable {
        BROWN, BLUE, GOLD, CALICO, SPLIT, PEARL, SPINY;

        public static final StringRepresentable.EnumCodec<Variant> CODEC = StringRepresentable.fromEnum(Variant::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static Variant byId(int id) {
            return values()[Math.floorMod(id, values().length)];
        }

        /** Whether it's one people come to look at. */
        public boolean isRare() {
            return this != BROWN && this != SPINY;
        }
    }

    /** What it's doing: nothing in particular, claws up, or shooting off backwards. */
    public enum Action {
        NONE, THREATENING, FLICKING
    }

    private int actionTime;
    /** Ticks till her eggs hatch, and the colour of their father. */
    private int brood;
    private Variant father = Variant.BROWN;
    /** Not saved. */
    private int pinches;
    /** The one it's walking behind, on the march. */
    @Nullable
    private LobsterEntity ahead;

    /** Client side: ticks since what it's doing changed. */
    private int sinceAction;

    public LobsterEntity(EntityType<? extends LobsterEntity> type, Level level) {
        super(type, level);
        // It walks under water as it does on land, along the bottom, so water costs it nothing.
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.12)
                .add(Attributes.ARMOR, 4.0) // its shell
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0); // as quick under water as on land
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, 0);
        builder.define(DATA_BERRIED, false);
        builder.define(DATA_ACTION, (byte) 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new WardOffGoal());
        goalSelector.addGoal(1, new BreedGoal(this, 1.0));
        goalSelector.addGoal(2, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(3, new PotGoal());
        goalSelector.addGoal(4, new MarchGoal());
        goalSelector.addGoal(5, new RandomStrollGoal(this, 1.0, 80) {
            @Nullable
            @Override
            protected Vec3 getPosition() {
                for (int i = 0; i < 10; i++) {
                    Vec3 pos = DefaultRandomPos.getPos(LobsterEntity.this, 8, 3);
                    if (pos != null && Shores.isWater(level(), BlockPos.containing(pos))) {
                        return pos;
                    }
                }
                BlockPos water = isInWater() ? null : Shores.waterNear(level(), blockPosition(), 8, 1);
                return water == null ? null : Vec3.atBottomCenterOf(water);
            }
        });
    }

    // --- What it is and what it's doing

    public Variant getVariant() {
        return Variant.byId(entityData.get(DATA_VARIANT));
    }

    public void setVariant(Variant variant) {
        entityData.set(DATA_VARIANT, variant.ordinal());
    }

    /** Whether she's carrying eggs. */
    public boolean isBerried() {
        return entityData.get(DATA_BERRIED);
    }

    /** She has eggs under her tail, that {@code father} is the father of. */
    public void setBerried(Variant father) {
        entityData.set(DATA_BERRIED, true);
        this.father = father;
        brood = BROOD_TIME;
    }

    /** The colour of her young's father. */
    public Variant getFather() {
        return father;
    }

    /** She'll have her young as soon as she can. */
    public void hatchSoon() {
        brood = Math.min(brood, 1);
    }

    public Action getAction() {
        int action = entityData.get(DATA_ACTION);
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    private void act(Action action, int ticks) {
        entityData.set(DATA_ACTION, (byte) action.ordinal());
        actionTime = ticks;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_ACTION.equals(key)) {
            sinceAction = 0;
        }
    }

    /** Ticks since it started what it's doing. Client side. */
    public float actionTicks(float partialTick) {
        return sinceAction + partialTick;
    }

    public int pinches() {
        return pinches;
    }

    @Nullable
    public LobsterEntity getAhead() {
        return ahead;
    }

    /**
     * The kind of lobster a sea like {@code biome} has: spiny where it's warm, clawed elsewhere, and now and then in a colour hardly anyone
     * has ever seen. Pearl ones are the rarest there are.
     */
    public static Variant wildVariant(Holder<Biome> biome, RandomSource random) {
        if (biome.is(DeepSea.SPINY_WATERS)) {
            return Variant.SPINY;
        }
        if (random.nextDouble() >= DeepSea.rareChance()) {
            return Variant.BROWN;
        }
        int roll = random.nextInt(20);
        return roll < 8 ? Variant.BLUE : roll < 12 ? Variant.GOLD : roll < 16 ? Variant.CALICO : roll < 19 ? Variant.SPLIT : Variant.PEARL;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        if (spawnType != MobSpawnType.BREEDING) {
            setVariant(wildVariant(level.getBiome(blockPosition()), level.getRandom()));
        }
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Living under water: it's in minecraft:can_breathe_under_water

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public void travel(Vec3 travelVector) {
        super.travel(travelVector);
        if (isInWater() && !onGround() && !jumping && getDeltaMovement().y < 0.1) {
            setDeltaMovement(getDeltaMovement().add(0.0, -SINK, 0.0));
        }
    }

    /** On the bottom of the sea, a good way down, or not far over it: it sinks the rest of the way. */
    public static boolean checkLobsterSpawnRules(EntityType<LobsterEntity> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (pos.getY() > level.getSeaLevel() - 6 || !DeepSea.isOpenSea(level, pos)) {
            return false;
        }
        BlockPos.MutableBlockPos at = pos.mutable();
        for (int down = 0; down <= BOTTOM_REACH; down++) {
            if (!Shores.isWater(level, at)) {
                return level.getBlockState(at).isFaceSturdy(level, at, Direction.UP);
            }
            at.move(Direction.DOWN);
        }
        return false;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        sinceAction++;
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (actionTime > 0 && --actionTime == 0) {
            act(Action.NONE, 0);
        }
        if (isBerried() && --brood <= 0) {
            hatch(level);
        }
    }

    // --- Claws and tail

    /** It gives {@code who} a good pinch. */
    public void pinch(LivingEntity who) {
        pinches++;
        playSound(DeepSea.LOBSTER_CLICK.get(), 0.8F, 1.0F);
        who.hurt(damageSources().mobAttack(this), PINCH);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && isAlive() && isInWater() && !level().isClientSide() && source.getEntity() != null) {
            flick();
        }
        return hurt;
    }

    /** One flick of its tail, and it's gone, backwards. */
    public void flick() {
        act(Action.FLICKING, FLICK_TIME);
        getNavigation().stop();
        Vec3 back = Vec3.directionFromRotation(0.0F, yBodyRot).scale(-1.0);
        setDeltaMovement(back.x * 0.9, 0.28, back.z * 0.9);
        hasImpulse = true;
        playSound(SoundEvents.FISH_SWIM, 0.6F, 0.8F);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.BUBBLE, getX(), getY() + 0.1, getZ(), 8, 0.2, 0.1, 0.2, 0.05);
        }
    }

    // --- Food, hands and young

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(DeepSea.LOBSTER_FOOD);
    }

    /** It leaves itself, in its own colour, or cooked in its shell. */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        spawnAtLocation(isOnFire() ? new ItemStack(DeepSea.COOKED_LOBSTER.get()) : LobsterItem.of(this));
    }

    /** Picks it up with an empty hand: from behind, if you know what you're about. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!player.getItemInHand(hand).isEmpty() || isBaby()) {
            return super.mobInteract(player, hand);
        }
        if (level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!player.isSecondaryUseActive() && getVariant() != Variant.SPINY) {
            pinch(player);
            player.displayClientMessage(Component.translatable("entity.reikosfarming.lobster.pinched"), true);
            return InteractionResult.CONSUME;
        }
        ItemStack lobster = LobsterItem.of(this);
        player.setItemInHand(hand, lobster);
        playSound(SoundEvents.ITEM_PICKUP, 0.4F, 0.8F);
        discard();
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean canFallInLove() {
        return super.canFallInLove() && !isBerried();
    }

    /** No young yet: one of the two carries the eggs. */
    @Override
    public void spawnChildFromBreeding(ServerLevel level, Animal mate) {
        ServerPlayer player = getLoveCause() != null ? getLoveCause() : mate.getLoveCause();
        if (player != null) {
            player.awardStat(Stats.ANIMALS_BRED);
        }
        setAge(PARENT_AGE_AFTER_BREEDING);
        mate.setAge(PARENT_AGE_AFTER_BREEDING);
        resetLove();
        mate.resetLove();
        if (mate instanceof LobsterEntity other && !isBerried()) {
            setBerried(other.getVariant());
            setPersistenceRequired();
        }
        level.broadcastEntityEvent(this, (byte) 18);
    }

    /** Her eggs hatch, two or three of them. */
    public void hatch(ServerLevel level) {
        entityData.set(DATA_BERRIED, false);
        int young = 2 + random.nextInt(2);
        for (int i = 0; i < young; i++) {
            LobsterEntity little = DeepSea.LOBSTER.get().create(level);
            if (little != null) {
                little.setBaby(true);
                little.setVariant(childOf(getVariant(), father, random));
                little.setPersistenceRequired();
                little.moveTo(getX() + (random.nextDouble() - 0.5) * 0.4, getY() + 0.1, getZ() + (random.nextDouble() - 0.5) * 0.4, random.nextFloat() * 360.0F, 0.0F);
                level.addFreshEntity(little);
            }
        }
        level.sendParticles(ParticleTypes.BUBBLE, getX(), getY() + 0.2, getZ(), 10, 0.3, 0.1, 0.3, 0.03);
    }

    /** Colour runs in the family, but not strongly: a rare parent hands it on two times in five. */
    private static Variant childOf(Variant mother, Variant father, RandomSource random) {
        Variant one = random.nextBoolean() ? mother : father;
        if (one.isRare() && random.nextInt(5) >= 2 + (mother == father ? 2 : 0)) {
            return Variant.BROWN;
        }
        return one;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        LobsterEntity little = DeepSea.LOBSTER.get().create(level);
        if (little != null) {
            little.setVariant(childOf(getVariant(), otherParent instanceof LobsterEntity other ? other.getVariant() : getVariant(), random));
        }
        return little;
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.TURTLE_HURT_BABY;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.TURTLE_EGG_BREAK;
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        // Too light to be heard walking.
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Variant", getVariant().getSerializedName());
        if (isBerried()) {
            tag.putInt("Brood", brood);
            tag.putString("Father", father.getSerializedName());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setVariant(Variant.CODEC.byName(tag.getString("Variant"), Variant.BROWN));
        entityData.set(DATA_BERRIED, tag.contains("Brood"));
        brood = tag.getInt("Brood");
        father = Variant.CODEC.byName(tag.getString("Father"), Variant.BROWN);
    }

    // --- Goals

    /** Someone's close: it turns to face them, claws up. Whoever's crouching doesn't bother it, and nor does whoever has something for it. */
    private final class WardOffGoal extends Goal {
        @Nullable
        private Player who;

        WardOffGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean bothers(@Nullable Player who) {
            return who != null && who.isAlive() && !who.isSpectator() && !who.isCrouching() && !isFood(who.getMainHandItem()) && !isFood(who.getOffhandItem())
                    && distanceToSqr(who) < WARY * WARY;
        }

        @Override
        public boolean canUse() {
            if (isBaby() || getVariant() == Variant.SPINY || !isInWater() || isInLove() || getAction() != Action.NONE) {
                return false;
            }
            who = level().getNearestPlayer(getX(), getY(), getZ(), WARY, one -> one instanceof Player player && bothers(player));
            return who != null;
        }

        @Override
        public boolean canContinueToUse() {
            return bothers(who) && getAction() == Action.THREATENING && !isInLove();
        }

        @Override
        public void start() {
            getNavigation().stop();
            act(Action.THREATENING, 0);
            playSound(DeepSea.LOBSTER_CLICK.get(), 0.5F, 1.1F + random.nextFloat() * 0.2F);
        }

        @Override
        public void stop() {
            who = null;
            if (getAction() == Action.THREATENING) {
                act(Action.NONE, 0);
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (who != null) {
                float yaw = (float) (Mth.atan2(who.getZ() - getZ(), who.getX() - getX()) * Mth.RAD_TO_DEG) - 90.0F;
                setYRot(Mth.approachDegrees(getYRot(), yaw, 12.0F));
                yBodyRot = getYRot();
                yHeadRot = getYRot();
            }
        }
    }

    /** It smells bait, and walks into the pot after it. */
    private final class PotGoal extends Goal {
        @Nullable
        private LobsterPotBlockEntity pot;
        private int ticks;

        PotGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private boolean isTempting(@Nullable LobsterPotBlockEntity pot) {
            return pot != null && !pot.isRemoved() && pot.isFishing();
        }

        @Override
        public boolean canUse() {
            if (isBaby() || hasCustomName() || !isInWater() || isInLove() || random.nextInt(reducedTickDelay(200)) != 0 || !(level() instanceof ServerLevel level)) {
                return false;
            }
            pot = null;
            for (BlockPos at : Shores.blocksNear(level, DeepSea.LOBSTER_POT_POI.getKey(), blockPosition(), NOSE)) {
                if (level.getBlockEntity(at) instanceof LobsterPotBlockEntity one && isTempting(one)
                        && (pot == null || at.distSqr(blockPosition()) < pot.getBlockPos().distSqr(blockPosition()))) {
                    pot = one;
                }
            }
            return pot != null;
        }

        @Override
        public boolean canContinueToUse() {
            return isTempting(pot) && isAlive() && ticks < 600;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (!isTempting(pot) || !isAlive()) {
                return;
            }
            Vec3 at = Vec3.atBottomCenterOf(pot.getBlockPos());
            if (position().distanceToSqr(at) < 1.9) {
                pot.takeIn(LobsterEntity.this);
                return;
            }
            if (ticks++ % 20 == 0) {
                getNavigation().moveTo(at.x, at.y, at.z, 1.0);
            }
            if (getNavigation().isDone()) {
                getMoveControl().setWantedPosition(at.x, at.y, at.z, 1.0);
            }
        }

        @Override
        public void stop() {
            pot = null;
            getNavigation().stop();
        }
    }

    /** When it rains, the sea gets rough, and spiny lobsters go down to deeper water, in a long line, each with its feelers on the next. */
    private final class MarchGoal extends Goal {
        private int ticks;

        MarchGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private boolean isMarching(LobsterEntity one) {
            return one.isAlive() && !one.isBaby() && one.getVariant() == Variant.SPINY && one.isInWater() && level().isRaining();
        }

        /** Whether {@code one} is behind this one in the line already. */
        private boolean isBehind(LobsterEntity one) {
            LobsterEntity at = one;
            for (int i = 0; i < 32 && at != null; i++) {
                if (at == LobsterEntity.this) {
                    return true;
                }
                at = at.ahead;
            }
            return false;
        }

        @Override
        public boolean canUse() {
            if (!isMarching(LobsterEntity.this) || random.nextInt(reducedTickDelay(20)) != 0) {
                return false;
            }
            var others = level().getEntitiesOfClass(LobsterEntity.class, getBoundingBox().inflate(8.0, 3.0, 8.0), one -> one != LobsterEntity.this && isMarching(one));
            LobsterEntity best = null;
            for (LobsterEntity one : others) {
                if (!isBehind(one) && others.stream().noneMatch(other -> other.ahead == one) && (best == null || distanceToSqr(one) < distanceToSqr(best))) {
                    best = one;
                }
            }
            ahead = best;
            return best != null;
        }

        @Override
        public boolean canContinueToUse() {
            return ahead != null && isMarching(LobsterEntity.this) && isMarching(ahead) && distanceToSqr(ahead) < 144.0;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void stop() {
            ahead = null;
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (ahead == null) {
                return;
            }
            Vec3 tail = ahead.position().subtract(Vec3.directionFromRotation(0.0F, ahead.yBodyRot).scale(0.9));
            double off = position().distanceToSqr(tail);
            if (off > 4.0) {
                if (ticks++ % 10 == 0) {
                    getNavigation().moveTo(tail.x, tail.y, tail.z, 1.3);
                }
            } else {
                getNavigation().stop();
                if (off > 0.06) {
                    getMoveControl().setWantedPosition(tail.x, tail.y, tail.z, 1.1);
                }
            }
        }
    }
}
