package io.github.reiko45.reikosfarming.island;

import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.savanna.Ease;
import io.github.reiko45.reikosfarming.savanna.SafariAnimal;
import io.github.reiko45.reikosfarming.savanna.WallowGoal;
import io.github.reiko45.reikosfarming.savanna.Wallower;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A giant tortoise, as big as a boulder and older than anybody. There are domed ones, saddlebacks (whose shell is arched up in front, so they
 * can reach higher), and dark ones from Aldabra.
 *
 * <ul>
 *   <li>It grows all its life ({@link #getYears}): a hatchling fits in your hand, one of a hundred is as tall as you are.</li>
 *   <li>It grazes on grass, fallen fruit and cactus, spines and all, and every few meals leaves Manure behind. The seeds in it come up:
 *       flowers and grass on earth, a cactus on sand.</li>
 *   <li>Crouch and scratch its neck, and it stands up as tall as it can on straight legs, neck stretched out, with its eyes shut. That's how
 *       it lets birds pick it clean, too, and it does it good. Its age shows while you're at it.</li>
 *   <li>Fed or scratched {@value #TRUST} times it knows you, and one that's big enough lets you climb on. It goes where it likes, very
 *       slowly, or where you look while you hold something it wants to eat.</li>
 *   <li>Two males settle who's boss by who can hold his head up higher, and the loser walks away.</li>
 *   <li>It wallows in mud in the heat of the day, sleeps at night, and shuts itself up in its shell when something hurts it.</li>
 * </ul>
 */
public class GiantTortoiseEntity extends SafariAnimal implements Wallower {
    public static final String DOMED = "domed";
    public static final String SADDLEBACK = "saddleback";
    public static final String ALDABRA = "aldabra";
    public static final List<String> COATS = List.of(DOMED, SADDLEBACK, ALDABRA);
    /** How often it has to be fed or scratched before someone may climb on. */
    public static final int TRUST = 3;
    /** How long it stays in its shell after a fright, and stands tall for a scratch, in ticks. */
    public static final int TUCK_TIME = 120;
    public static final int TALL_TIME = 200;
    /** How much of a blow gets through its shell. */
    public static final float THROUGH_SHELL = 0.15F;
    /** From how near a monster sends it into its shell. */
    public static final double THREAT_RANGE = 4.0;
    /** How far off it goes for something to eat, how long it takes over it in ticks, and how many meals go into a dropping. */
    public static final int GRAZE_SEARCH = 8;
    public static final int GRAZE_TIME = 70;
    public static final int DROPPING_MEALS = 3;
    /** How old it is when it has all but finished growing, and how old it has to be for someone to ride it, in years. */
    public static final int FULL_YEARS = 100;
    public static final int RIDE_YEARS = 20;
    /** How big a newly grown one is, and one of a hundred, next to the size it's built. */
    private static final double SMALL = 0.62;
    private static final double BIG = 1.2;
    /** How often it grows older, in ticks. */
    private static final int GROW_EVERY = 1200;
    /** How far off two males square up to each other, and how long they keep it up, in ticks. */
    public static final double DUEL_RANGE = 10.0;
    public static final int DUEL_TIME = 160;
    public static final int WALLOW_SEARCH = 16;
    public static final int WALLOW_TIME = 200;
    public static final long MUD_TIME = 12000L;
    /** How much higher a saddleback reaches. */
    private static final double SADDLEBACK_REACH = 0.15;

    private static final EntityDataAccessor<Boolean> DATA_TUCKED = SynchedEntityData.defineId(GiantTortoiseEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_TALL = SynchedEntityData.defineId(GiantTortoiseEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_ASLEEP = SynchedEntityData.defineId(GiantTortoiseEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_MUDDY = SynchedEntityData.defineId(GiantTortoiseEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_WALLOWING = SynchedEntityData.defineId(GiantTortoiseEntity.class, EntityDataSerializers.BOOLEAN);

    private double years;
    private int trust;
    private int tuckTime;
    private int tallTime;
    private int meals;
    private long muddyUntil;
    @Nullable
    private GiantTortoiseEntity rival;
    /** Not saved. */
    private int sown;
    private int duelsWon;
    /** Client side: how far it is into its shell, up on its toes, down asleep and down in the mud. */
    private final Ease tucked = new Ease(0.12F);
    private final Ease tall = new Ease(0.04F);
    private final Ease asleep = new Ease(0.04F);
    private final Ease wallow = new Ease(0.05F);

    public GiantTortoiseEntity(EntityType<? extends GiantTortoiseEntity> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.DANGER_OTHER, 0.0F); // spines are nothing to it
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.1)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void addOwnGoals() {
        goalSelector.addGoal(0, new HoldStillGoal());
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new TemptGoal(this, 1.3, this::isFood, false));
        goalSelector.addGoal(5, new DuelGoal());
        goalSelector.addGoal(6, new GrazeGoal());
        goalSelector.addGoal(7, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(8, new WallowGoal<>(this, WALLOW_SEARCH, WALLOW_TIME));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TUCKED, false);
        builder.define(DATA_TALL, false);
        builder.define(DATA_ASLEEP, false);
        builder.define(DATA_MUDDY, false);
        builder.define(DATA_WALLOWING, false);
    }

    // --- What it's like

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
        return 0.0;
    }

    @Override
    protected boolean charges() {
        return false;
    }

    @Override
    protected SoundEvent getWarningSound() {
        return Islands.TORTOISE_HISS.get();
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Islands.GIANT_TORTOISE_FOOD);
    }

    // --- Its years

    /** How old it is, in years. */
    public int getYears() {
        return (int) years;
    }

    public void setYears(double years) {
        this.years = Math.max(0.0, years);
        AttributeInstance scale = getAttribute(Attributes.SCALE);
        if (scale != null) {
            scale.setBaseValue(sizeAt(this.years));
        }
    }

    /** How big one is at {@code years}: fast at first, and hardly at all once it's a hundred. */
    public static double sizeAt(double years) {
        return Mth.lerp(Math.sqrt(Math.min(1.0, years / FULL_YEARS)), SMALL, BIG);
    }

    /** How high it can hold its head, for settling an argument. */
    public double reach() {
        return getScale() + (getCoat().equals(SADDLEBACK) ? SADDLEBACK_REACH : 0.0);
    }

    // --- Its shell, and standing tall

    /** Whether it's shut up in its shell. Works on the client too. */
    public boolean isTucked() {
        return entityData.get(DATA_TUCKED);
    }

    /** Whether it's up on straight legs with its neck stretched out. Works on the client too. */
    public boolean isTall() {
        return entityData.get(DATA_TALL);
    }

    @Override
    public boolean isAsleep() {
        return entityData.get(DATA_ASLEEP);
    }

    /** It pulls in its head and legs for {@code ticks}. */
    public void tuck(int ticks) {
        tuckTime = Math.max(tuckTime, ticks);
        tallTime = 0;
        if (!isTucked()) {
            entityData.set(DATA_TUCKED, true);
            getNavigation().stop();
            playSound(Islands.TORTOISE_HISS.get(), 1.0F, getVoicePitch());
        }
    }

    /** It stands as tall as it can for {@code ticks}, neck out. */
    public void standTall(int ticks) {
        if (isTucked()) {
            return;
        }
        tallTime = Math.max(tallTime, ticks);
        setHeadDown(false);
        entityData.set(DATA_TALL, true);
    }

    private boolean isDanger() {
        return !level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(THREAT_RANGE, 2.0, THREAT_RANGE),
                entity -> entity instanceof Enemy && entity.isAlive()).isEmpty();
    }

    /** Hardly any of a blow gets through its shell, once it's in it. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean shut = isTucked() && !source.is(DamageTypeTags.BYPASSES_ARMOR) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        boolean hurt = super.hurt(source, shut ? amount * THROUGH_SHELL : amount);
        if (hurt && isAlive() && !level().isClientSide() && !isInWater()) {
            ejectPassengers();
            tuck(TUCK_TIME);
            if (shut) {
                playSound(SoundEvents.SHIELD_BLOCK, 0.6F, 0.9F);
            }
        }
        return hurt;
    }

    /** Cactus is dinner. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypes.CACTUS) || source.is(DamageTypes.SWEET_BERRY_BUSH) || super.isInvulnerableTo(source);
    }

    // --- Getting to know it, and climbing on

    /** Whether it knows people well enough to carry them. */
    public boolean isTrusting() {
        return trust >= TRUST;
    }

    public void setTrusting(boolean trusting) {
        trust = trusting ? TRUST : 0;
    }

    @Override
    public boolean isWild() {
        return !isTrusting();
    }

    /** Whether it's grown big enough to carry someone. */
    public boolean canCarry() {
        return !isBaby() && getYears() >= RIDE_YEARS;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isFood(stack)) {
            ItemStack eaten = stack.copyWithCount(1);
            InteractionResult result = super.mobInteract(player, hand);
            if (!result.consumesAction()) {
                usePlayerItem(player, hand, stack);
            }
            if (level() instanceof ServerLevel level) {
                tuckTime = 0; // it'll come out for that
                trust++;
                level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, eaten), mouth().x, mouth().y, mouth().z, 8, 0.1, 0.05, 0.1, 0.03);
                playSound(SoundEvents.GENERIC_EAT, 0.7F, 0.6F);
                ate(level);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!stack.isEmpty() || hand != InteractionHand.MAIN_HAND || isTucked()) {
            return super.mobInteract(player, hand);
        }
        if (player.isSecondaryUseActive()) {
            if (!level().isClientSide()) {
                scratch(player);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (isVehicle()) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide()) {
            String no = isBaby() || !canCarry() ? "small" : !isTrusting() ? "wary" : null;
            if (no != null) {
                player.displayClientMessage(Component.translatable("entity.reikosfarming.giant_tortoise." + no), true);
            } else {
                entityData.set(DATA_ASLEEP, false);
                tallTime = 0;
                player.startRiding(this);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    /** {@code player} scratches its neck. */
    public void scratch(Player player) {
        if (!isTall()) {
            trust++;
            heal(4.0F);
            playSound(Islands.TORTOISE_GROAN.get(), 0.8F, getVoicePitch());
        }
        entityData.set(DATA_ASLEEP, false);
        standTall(TALL_TIME);
        player.displayClientMessage(isBaby() ? Component.translatable("entity.reikosfarming.giant_tortoise.hatchling")
                : Component.translatable("entity.reikosfarming.giant_tortoise.age", getYears()), true);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, mouth().x, mouth().y + 0.4, mouth().z, 5, 0.3, 0.2, 0.3, 0.0);
        }
    }

    /** About where its mouth is. */
    public Vec3 mouth() {
        return position().add(Vec3.directionFromRotation(0.0F, yBodyRot).scale(getBbWidth() * 0.75)).add(0.0, getBbHeight() * (isHeadDown() ? 0.15 : 0.7), 0.0);
    }

    /** Whoever's on it steers it by holding out something it likes to eat. Otherwise it goes where it likes. */
    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player player && (isFood(player.getMainHandItem()) || isFood(player.getOffhandItem())) && !isTucked() ? player
                : super.getControllingPassenger();
    }

    @Override
    protected void tickRidden(Player player, Vec3 travelVector) {
        super.tickRidden(player, travelVector);
        setRot(Mth.approachDegrees(getYRot(), player.getYRot(), 4.0F), 0.0F);
        yRotO = yBodyRot = yHeadRot = getYRot();
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 travelVector) {
        return new Vec3(0.0, 0.0, player.zza > 0.0F ? 1.0F : 0.0F);
    }

    /** At a stretch, for something good. */
    @Override
    protected float getRiddenSpeed(Player player) {
        return (float) (getAttributeValue(Attributes.MOVEMENT_SPEED) * 1.1);
    }

    @Override
    protected boolean canAddPassenger(net.minecraft.world.entity.Entity passenger) {
        return getPassengers().isEmpty() && canCarry();
    }

    // --- Meals

    /** It has eaten something. Every {@value #DROPPING_MEALS} meals it leaves Manure, and something may come up there. Returns whether it did. */
    public boolean ate(ServerLevel level) {
        heal(2.0F);
        if (isBaby() || ++meals < DROPPING_MEALS) {
            return false;
        }
        meals = 0;
        spawnAtLocation(Composting.MANURE.get());
        playSound(SoundEvents.CHICKEN_EGG, 0.6F, 0.5F);
        if (random.nextDouble() < Islands.giantTortoiseSeedChance() && EventHooks.canEntityGrief(level, this)) {
            sow(level);
        }
        return true;
    }

    /** A seed that has been through it comes up within three blocks: a cactus on sand, a flower or a tuft of something on earth. Returns where, or null. */
    @Nullable
    public BlockPos sow(ServerLevel level) {
        List<BlockPos> spots = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(blockPosition().offset(-3, -1, -3), blockPosition().offset(3, 1, 3))) {
            if (level.getBlockState(pos).isAir() && plantFor(level, pos) != null && level.getEntitiesOfClass(LivingEntity.class, new AABB(pos)).isEmpty()) {
                spots.add(pos.immutable());
            }
        }
        if (spots.isEmpty()) {
            return null;
        }
        BlockPos spot = spots.get(random.nextInt(spots.size()));
        BlockState plant = plantFor(level, spot);
        if (plant == null) {
            return null;
        }
        level.setBlock(spot, plant, Block.UPDATE_ALL);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, spot.getX() + 0.5, spot.getY() + 0.4, spot.getZ() + 0.5, 8, 0.4, 0.3, 0.4, 0.0);
        sown++;
        return spot;
    }

    /** What could come up at {@code pos}, or null. */
    @Nullable
    private BlockState plantFor(ServerLevel level, BlockPos pos) {
        if (level.getBlockState(pos.below()).is(BlockTags.SAND)) {
            BlockState cactus = Blocks.CACTUS.defaultBlockState();
            return cactus.canSurvive(level, pos) ? cactus : null;
        }
        return BuiltInRegistries.BLOCK.getRandomElementOf(Islands.GIANT_TORTOISE_SOWS, random).map(Holder::value).map(Block::defaultBlockState)
                .filter(state -> state.canSurvive(level, pos)).orElse(null);
    }

    /** How many plants have come up from its droppings, and how many arguments it has won. Not saved. */
    public int sown() {
        return sown;
    }

    public int duelsWon() {
        return duelsWon;
    }

    // --- Mud

    @Override
    public boolean isMuddy() {
        return entityData.get(DATA_MUDDY);
    }

    @Override
    public boolean wantsMud() {
        long time = Math.floorMod(level().getDayTime(), 24000L);
        return !isMuddy() && time > 3500 && time < 11000 && !level().isRaining() && !isTucked() && !isTall() && !isLeashed() && !isVehicle() && rival == null;
    }

    @Override
    public void setWallowing(boolean wallowing) {
        entityData.set(DATA_WALLOWING, wallowing);
    }

    public boolean isWallowing() {
        return entityData.get(DATA_WALLOWING);
    }

    @Override
    public void getMuddy() {
        muddyUntil = level().getGameTime() + MUD_TIME;
        entityData.set(DATA_MUDDY, true);
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            tucked.tick(isTucked());
            tall.tick(isTall());
            asleep.tick(isAsleep());
            wallow.tick(isWallowing());
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tuckTime > 0) {
            tuckTime--;
        }
        if (tallTime > 0 && --tallTime == 0 || isTall() && tallTime <= 0) {
            entityData.set(DATA_TALL, false);
        }
        if ((tickCount + getId()) % 10 == 0) {
            if (isInWater()) {
                tuckTime = 0; // it can't swim shut up
            } else if (isDanger()) {
                tuck(TUCK_TIME);
            }
            entityData.set(DATA_ASLEEP, level().isNight() && onGround() && !isInWater() && !isInLove() && !isVehicle() && !isLeashed() && tallTime <= 0 && !isTucked());
        }
        if (isTucked() && tuckTime <= 0) {
            entityData.set(DATA_TUCKED, false);
        }
        if (isMuddy() && (level().getGameTime() >= muddyUntil || isInWater() && level().getFluidState(blockPosition().above()).is(net.minecraft.tags.FluidTags.WATER))) {
            entityData.set(DATA_MUDDY, false);
        }
        if ((tickCount + getId()) % GROW_EVERY == 0 && !isBaby()) {
            setYears(years + Islands.giantTortoiseYearsPerDay() * GROW_EVERY / 24000.0);
        }
        if (rival != null && (!rival.isAlive() || rival.isTucked() || isTucked() || distanceToSqr(rival) > DUEL_RANGE * DUEL_RANGE * 2.0)) {
            rival = null;
        }
    }

    /** Client side: how far into its shell, up on its toes, down asleep and down in the mud it is, each 0 to 1. */
    public float getTucked(float partialTick) {
        return tucked.at(partialTick);
    }

    public float getTall(float partialTick) {
        return tall.at(partialTick);
    }

    public float getAsleep(float partialTick) {
        return asleep.at(partialTick);
    }

    public float getWallow(float partialTick) {
        return wallow.at(partialTick);
    }

    // --- The rest

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        setCoat(COATS.get(random.nextInt(COATS.size())));
        setMale(random.nextBoolean());
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        setYears(isBaby() ? 0.0 : RIDE_YEARS + random.nextInt(120));
        return data;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        AgeableMob young = super.getBreedOffspring(level, partner);
        if (young instanceof GiantTortoiseEntity hatchling) {
            hatchling.setYears(0.0);
            hatchling.trust = TRUST;
        }
        return young;
    }

    /** Grown up, it sheds one of the scutes it's too big for. */
    @Override
    protected void ageBoundaryReached() {
        super.ageBoundaryReached();
        if (!isBaby() && !level().isClientSide() && level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
            spawnAtLocation(Items.TURTLE_SCUTE);
        }
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isTucked() || isAsleep() ? null : Islands.TORTOISE_GROAN.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 2000;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Islands.TORTOISE_HISS.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Islands.TORTOISE_GROAN.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.TURTLE_SHAMBLE, 0.25F, 0.5F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putDouble("Years", years);
        tag.putInt("Trust", trust);
        tag.putInt("TuckTime", tuckTime);
        tag.putInt("Meals", meals);
        if (isMuddy()) {
            tag.putLong("MuddyUntil", muddyUntil);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setYears(tag.getDouble("Years"));
        trust = tag.getInt("Trust");
        tuckTime = tag.getInt("TuckTime");
        entityData.set(DATA_TUCKED, tuckTime > 0);
        meals = tag.getInt("Meals");
        muddyUntil = tag.getLong("MuddyUntil");
        entityData.set(DATA_MUDDY, muddyUntil > level().getGameTime());
    }

    // --- Goals

    /** Shut up in its shell, asleep, or stretched out to be scratched, it does nothing else. */
    private final class HoldStillGoal extends Goal {
        HoldStillGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return isTucked() || isAsleep() || isTall() && rival == null;
        }

        @Override
        public void start() {
            getNavigation().stop();
            setHeadDown(false);
        }
    }

    /** It plods up to a plant, a cactus or some fallen fruit, and takes its time over it. */
    private final class GrazeGoal extends Goal {
        @Nullable
        private BlockPos plant;
        @Nullable
        private ItemEntity fruit;
        private int ticks;
        private int eating;
        private long nextGraze;

        GrazeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (level().getGameTime() < nextGraze || isTucked() || isTall() || isInLove() || isVehicle() || rival != null || !onGround()
                    || random.nextInt(reducedTickDelay(20)) != 0) {
                return false;
            }
            fruit = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(GRAZE_SEARCH, 2.0, GRAZE_SEARCH),
                    item -> item.isAlive() && isFood(item.getItem()) && item.onGround()).stream().min(Comparator.comparingDouble(GiantTortoiseEntity.this::distanceToSqr)).orElse(null);
            plant = fruit == null && EventHooks.canEntityGrief(level(), GiantTortoiseEntity.this) ? findPlant() : null;
            if (fruit == null && plant == null) {
                nextGraze = level().getGameTime() + 200;
                return false;
            }
            return true;
        }

        @Nullable
        private BlockPos findPlant() {
            List<BlockPos> found = new ArrayList<>();
            BlockPos at = blockPosition();
            for (BlockPos pos : BlockPos.betweenClosed(at.offset(-GRAZE_SEARCH, -1, -GRAZE_SEARCH), at.offset(GRAZE_SEARCH, stretch(), GRAZE_SEARCH))) {
                if (canEat(pos)) {
                    found.add(pos.immutable());
                }
            }
            return found.stream().sorted(Comparator.comparingDouble(pos -> pos.distSqr(at))).limit(4).filter(pos -> {
                Path way = WayThere.planBeside(GiantTortoiseEntity.this, pos, stretch());
                return way != null && way.canReach();
            }).findFirst().orElse(null);
        }

        /** How many blocks up it gets at something: a saddleback has the longer neck. */
        private int stretch() {
            return getCoat().equals(SADDLEBACK) ? 2 : 1;
        }

        /** Anything it grazes on; of a cactus, only the top off one that's two high or more. */
        private boolean canEat(BlockPos pos) {
            BlockState state = level().getBlockState(pos);
            return state.is(Islands.GIANT_TORTOISE_GRAZES) && (!state.is(Blocks.CACTUS)
                    || level().getBlockState(pos.below()).is(Blocks.CACTUS) && !level().getBlockState(pos.above()).is(Blocks.CACTUS));
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < 600 && !isTucked() && !isTall() && !isVehicle() && (fruit != null ? fruit.isAlive() : plant != null && canEat(plant));
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            eating = 0;
        }

        @Override
        public void stop() {
            setHeadDown(false);
            plant = null;
            fruit = null;
            getNavigation().stop();
            nextGraze = level().getGameTime() + 400 + random.nextInt(800);
        }

        @Override
        public void tick() {
            if (!(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            Vec3 at = fruit != null ? fruit.position() : plant != null ? Vec3.atCenterOf(plant) : position();
            getLookControl().setLookAt(at);
            double reach = getBbWidth() * 0.5 + 1.1;
            if (eating == 0 && position().subtract(at).horizontalDistanceSqr() > reach * reach) {
                if (ticks % 20 == 1 || getNavigation().isDone()) {
                    BlockPos to = BlockPos.containing(at);
                    Path way = fruit != null ? WayThere.plan(GiantTortoiseEntity.this, to, 1) : WayThere.planBeside(GiantTortoiseEntity.this, to, stretch());
                    boolean there = way != null && way.getNodeCount() <= 1; // the way ends round a corner from it
                    if (there || way == null || !way.canReach()) {
                        closeIn(at);
                    } else {
                        getNavigation().moveTo(way, 1.0);
                    }
                }
                return;
            }
            getNavigation().stop();
            yBodyRot = Mth.rotLerp(0.2F, yBodyRot, yHeadRot);
            setHeadDown(at.y < getY() + 0.8);
            if (eating++ % 14 == 0) {
                playSound(SoundEvents.GENERIC_EAT, 0.5F, 0.6F);
                level.sendParticles(fruit != null ? new ItemParticleOption(ParticleTypes.ITEM, fruit.getItem().copyWithCount(1))
                        : new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(plant)), at.x, at.y + 0.1, at.z, 5, 0.15, 0.1, 0.15, 0.0);
            }
            if (eating < GRAZE_TIME) {
                return;
            }
            if (fruit != null) {
                fruit.getItem().shrink(1);
                if (fruit.getItem().isEmpty()) {
                    fruit.discard();
                }
            } else {
                BlockState state = level.getBlockState(plant);
                BlockPos root = state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
                        && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER ? plant.below() : plant;
                level.levelEvent(2001, root, Block.getId(state));
                level.removeBlock(root, false);
            }
            ate(level);
            ticks = 600;
        }
    }

    /** Whether {@code other} is another male it might argue with. */
    public boolean isRival(GiantTortoiseEntity other) {
        return other != this && other.isAlive() && isMale() && other.isMale() && !isBaby() && !other.isBaby() && !other.isTucked() && !other.isAsleep()
                && !other.isVehicle() && !other.isLeashed() && other.rival == null;
    }

    /** It and {@code other} square up. */
    public void challenge(GiantTortoiseEntity other) {
        rival = other;
        other.rival = this;
    }

    @Nullable
    public GiantTortoiseEntity rival() {
        return rival;
    }

    /** Face to face with another male, it stretches up as high as it goes. The one that reaches less far gives in and walks off. */
    private final class DuelGoal extends Goal {
        private int ticks;
        private int stretching;

        DuelGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (rival != null) {
                return !isTucked();
            }
            if (!isMale() || isBaby() || isVehicle() || isLeashed() || isTall() || random.nextInt(reducedTickDelay(3000)) != 0) {
                return false;
            }
            level().getEntitiesOfClass(GiantTortoiseEntity.class, getBoundingBox().inflate(DUEL_RANGE, 3.0, DUEL_RANGE), GiantTortoiseEntity.this::isRival)
                    .stream().min(Comparator.comparingDouble(GiantTortoiseEntity.this::distanceToSqr)).ifPresent(GiantTortoiseEntity.this::challenge);
            return rival != null;
        }

        @Override
        public boolean canContinueToUse() {
            return rival != null && ticks < 700;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            stretching = 0;
            setHeadDown(false);
        }

        @Override
        public void tick() {
            GiantTortoiseEntity other = rival;
            if (other == null) {
                return;
            }
            ticks++;
            getLookControl().setLookAt(other, 30.0F, 30.0F);
            double apart = (getBbWidth() + other.getBbWidth()) * 0.5 + 1.6;
            if (stretching == 0 && distanceToSqr(other) > apart * apart) {
                if (ticks % 20 == 1) {
                    getNavigation().moveTo(other, 1.2);
                }
                return;
            }
            getNavigation().stop();
            yBodyRot = Mth.rotLerp(0.2F, yBodyRot, yHeadRot);
            standTall(20);
            if (stretching++ % 50 == 10) {
                playSound(Islands.TORTOISE_HISS.get(), 0.9F, getVoicePitch() * 0.8F);
            }
            if (stretching >= DUEL_TIME && (reach() > other.reach() || reach() == other.reach() && getId() > other.getId())) {
                duelsWon++;
                rival = null;
                other.giveIn(position());
                playSound(Islands.TORTOISE_GROAN.get(), 1.2F, getVoicePitch() * 0.9F);
            }
        }

        @Override
        public void stop() {
            if (rival != null) {
                rival.rival = null;
                rival = null;
            }
            getNavigation().stop();
        }
    }

    /** It lets its neck down and walks off, away from {@code from}. */
    private void giveIn(Vec3 from) {
        rival = null;
        tallTime = 0;
        entityData.set(DATA_TALL, false);
        startle(from, 100);
    }

    /** It never does more than walk. */
    @Override
    protected double runSpeed() {
        return 1.3;
    }
}
