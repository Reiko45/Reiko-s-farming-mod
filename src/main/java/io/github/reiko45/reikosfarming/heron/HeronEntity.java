package io.github.reiko45.reikosfarming.heron;

import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A heron: tall, still and patient (see {@link Herons}).
 *
 * <ul>
 *   <li>By day it wades out into the shallows and stands there like a post ({@link FishGoal}). It spears a fish that swims within
 *       reach of its bill, takes a slow step nearer to one that doesn't, and swallows its catch whole. With nothing about it makes do
 *       with minnows. On land it takes mice.</li>
 *   <li>It's wary: it croaks and flaps off to other water when someone walks up to it, unless they're crouching or have a fish for
 *       it ({@link #lookOut}). One that's been hand-fed trusts people and stays put.</li>
 *   <li>It won't fish within reach of a Heron Decoy, and flies off if one's put up beside it.</li>
 *   <li>At night it roosts, asleep on one leg.</li>
 *   <li>It flies by itself ({@link #flyTo}): up, across and down onto a landing spot. Chicks can't fly.</li>
 * </ul>
 */
public class HeronEntity extends Animal implements FlyingAnimal {
    private static final long NEVER = Long.MIN_VALUE;
    /** How long after a meal it's hungry again, in ticks. */
    public static final int HUNGER_TIME = 6000;
    /** How far off it sees a fish, in blocks. */
    public static final int SIGHT = 12;
    /** How far its bill reaches, in blocks. */
    public static final double REACH = 2.4;
    /** How long a strike and a swallow take, in ticks; the fish is speared halfway through the strike. */
    public static final int STRIKE_TIME = 10;
    public static final int SWALLOW_TIME = 40;
    /** How long it stands before it makes do with a minnow, in ticks. */
    public static final int PATIENCE = 600;
    /** How long a heron visiting a fish pond stays about, in ticks. */
    public static final int VISIT_TIME = 9000;
    /** How far it flies off when it's put up, in blocks. */
    public static final int FLUSH_NEAR = 16;
    public static final int FLUSH_FAR = 30;
    /** How fast it flies, in blocks a tick. */
    private static final double CRUISE = 0.34;

    private static final EntityDataAccessor<Byte> DATA_KIND = SynchedEntityData.defineId(HeronEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(HeronEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_FLYING = SynchedEntityData.defineId(HeronEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<ItemStack> DATA_CARRIED = SynchedEntityData.defineId(HeronEntity.class, EntityDataSerializers.ITEM_STACK);

    /** A kind of heron. */
    public enum Kind {
        /** A great blue heron: slate blue, a rusty neck and thighs, a white face with a black plume. */
        GREAT_BLUE("great_blue"),
        /** A grey heron: pale grey with black shoulders, a white neck and a black plume. */
        GREY("grey"),
        /** A great egret: pure white, with a yellow bill and black legs. */
        GREAT_EGRET("great_egret");

        private final String name;

        Kind(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        public static Kind byId(int id) {
            Kind[] kinds = values();
            return id >= 0 && id < kinds.length ? kinds[id] : GREAT_BLUE;
        }

        static Kind byName(String name) {
            for (Kind kind : values()) {
                if (kind.name.equals(name)) {
                    return kind;
                }
            }
            return GREAT_BLUE;
        }

        /** A wild one's kind: egrets mostly where it's warm, the blue and the grey where it isn't. */
        public static Kind wild(Biome biome, RandomSource random) {
            int roll = random.nextInt(10);
            if (biome.getBaseTemperature() >= 0.9F) {
                return roll < 6 ? GREAT_EGRET : roll < 9 ? GREAT_BLUE : GREY;
            }
            return roll < 5 ? GREAT_BLUE : roll < 9 ? GREY : GREAT_EGRET;
        }
    }

    /** What it's doing: nothing in particular, stock still over the water, striking, swallowing, or asleep on one leg. */
    public enum Action {
        NONE, STALKING, STRIKING, SWALLOWING, ROOSTING;

        static Action byId(int id) {
            Action[] actions = values();
            return id >= 0 && id < actions.length ? actions[id] : NONE;
        }
    }

    private long lastMeal = NEVER;
    /** Whether it's been hand-fed: then people don't put it up. */
    private boolean trusting;
    /** When a heron visiting a fish pond goes on its way again, in game time. */
    private long visitUntil = NEVER;

    /** Where it's flying to and how high, while it's in the air. Not saved: one that's loaded in the air comes down. */
    @Nullable
    private Vec3 landing;
    private double cruiseHeight;
    private int flightTicks;
    /** Fish and minnows it has caught, and how often it's been put up. Not saved. */
    private int caught;
    private int minnows;
    private int flushes;
    private int deepTicks;

    /** Client side: how far its wings are open, its wing beat, and ticks since its action changed. */
    private float spread;
    private float oldSpread;
    private int actionTicks;
    private Action shownAction = Action.NONE;

    public HeronEntity(EntityType<? extends HeronEntity> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
        getNavigation().setCanFloat(false); // it wades: it walks on the bottom, not on the top
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FOLLOW_RANGE, 24.0)
                .add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0);
    }

    /** Herons come down by rivers and in swamps, on soil, sand or mud with water close by. */
    public static boolean checkHeronSpawnRules(EntityType<HeronEntity> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos,
            RandomSource random) {
        BlockState below = level.getBlockState(pos.below());
        return (below.is(BlockTags.ANIMALS_SPAWNABLE_ON) || below.is(BlockTags.SAND) || below.is(BlockTags.DIRT) || below.is(Shores.GROUND))
                && Animal.isBrightEnoughToSpawn(level, pos) && Shores.waterNear(level, pos, 6, 1) != null;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FlyGoal());
        goalSelector.addGoal(1, new FloatGoal(this) {
            @Override
            public boolean canUse() {
                return isBaby() && super.canUse();
            }
        });
        goalSelector.addGoal(2, new PanicGoal(this, 1.8));
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new TemptGoal(this, 1.1, stack -> stack.is(Shores.FISH), false));
        goalSelector.addGoal(5, new RoostGoal());
        goalSelector.addGoal(6, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(7, new FishGoal());
        goalSelector.addGoal(8, new RandomStrollGoal(this, 0.8, 120));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, (byte) 0);
        builder.define(DATA_ACTION, (byte) 0);
        builder.define(DATA_FLYING, false);
        builder.define(DATA_CARRIED, ItemStack.EMPTY);
    }

    // --- What it is and what it's doing

    public Kind getKind() {
        return Kind.byId(entityData.get(DATA_KIND));
    }

    public void setKind(Kind kind) {
        entityData.set(DATA_KIND, (byte) kind.ordinal());
    }

    public Action getAction() {
        return Action.byId(entityData.get(DATA_ACTION));
    }

    public void setAction(Action action) {
        entityData.set(DATA_ACTION, (byte) action.ordinal());
    }

    /** The fish in its bill, or nothing. Works on the client too. */
    public ItemStack getCarried() {
        return entityData.get(DATA_CARRIED);
    }

    public void carry(ItemStack stack) {
        entityData.set(DATA_CARRIED, stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
    }

    public boolean isTrusting() {
        return trusting;
    }

    public void setTrusting(boolean trusting) {
        this.trusting = trusting;
    }

    public int caught() {
        return caught;
    }

    public int minnows() {
        return minnows;
    }

    public int flushes() {
        return flushes;
    }

    /** Whether it's up and about: by day. */
    public boolean isOut() {
        return !level().isNight();
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    // --- Fishing

    public boolean isHungry() {
        return lastMeal == NEVER || level().getGameTime() - lastMeal >= HUNGER_TIME;
    }

    public void fed() {
        lastMeal = level().getGameTime();
    }

    /** The nearest thing to spear within {@value #SIGHT} blocks ({@link Herons#isPrey}), or null. */
    @Nullable
    public Entity findPrey() {
        List<Entity> found = level().getEntities(this, getBoundingBox().inflate(SIGHT, 3, SIGHT), Herons::isPrey);
        Entity best = null;
        double nearest = Double.MAX_VALUE;
        for (Entity prey : found) {
            double distance = prey.distanceToSqr(this);
            if (distance < nearest) {
                best = prey;
                nearest = distance;
            }
        }
        return best;
    }

    /** Whether {@code prey} is close enough to spear from where it stands. */
    public boolean canReach(Entity prey) {
        double dx = prey.getX() - getX();
        double dz = prey.getZ() - getZ();
        return dx * dx + dz * dz <= REACH * REACH && prey.getY() > getY() - 1.6 && prey.getY() < getY() + 1.6;
    }

    /**
     * Whether a heron could stand at {@code pos} to fish: in water one block deep over a firm bottom, or on the bank right beside
     * the water, and out of reach of any Heron Decoy.
     */
    public static boolean isFishingSpot(Level level, BlockPos pos) {
        BlockPos below = pos.below();
        if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP) || !Shores.isOpen(level, pos.above())) {
            return false;
        }
        boolean wading = Shores.isWater(level, pos) && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
        return (wading || Shores.isOpen(level, pos) && Shores.isWatersEdge(level, pos))
                && !(level instanceof ServerLevel server && Herons.isDecoyNear(server, pos));
    }

    private static boolean isWading(Level level, BlockPos pos) {
        return Shores.isWater(level, pos);
    }

    /** It spears {@code prey}: the prey is gone, and it has it in its bill. */
    public void spear(Entity prey) {
        carry(Herons.catchOf(prey));
        splash(prey.position());
        prey.discard();
        caught++;
        if (getCarried().isEmpty()) {
            fed(); // a mouse goes down in one gulp
        }
    }

    private void splash(Vec3 at) {
        if (level() instanceof ServerLevel level && level.getFluidState(BlockPos.containing(at)).is(FluidTags.WATER)) {
            level.sendParticles(ParticleTypes.SPLASH, at.x, Math.floor(at.y) + 0.95, at.z, 12, 0.2, 0.05, 0.2, 0.1);
        }
    }

    /** It tips its head back and swallows what's in its bill. */
    public void swallow() {
        ItemStack fish = getCarried();
        if (!fish.isEmpty() && level() instanceof ServerLevel level) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, fish), getX(), getEyeY(), getZ(), 4, 0.1, 0.05, 0.1, 0.02);
        }
        carry(ItemStack.EMPTY);
        heal(2.0F);
        fed();
    }

    // --- Being wary

    /** Whether {@code player} is close enough to put it up, and neither crouching nor holding a fish for it. */
    public boolean isWaryOf(Player player) {
        int radius = Herons.flushRadius();
        return radius > 0 && !trusting && !isLeashed() && !isInLove() && player.isAlive() && !player.isCreative() && !player.isSpectator()
                && !player.isShiftKeyDown() && player.distanceToSqr(this) < (double) radius * radius && !Herons.isHoldingFish(player);
    }

    /** What would put it up now: someone walking up, something that hunts it, or a decoy. Null if all's quiet. */
    @Nullable
    public Vec3 lookOut() {
        for (Player player : level().players()) {
            if (isWaryOf(player)) {
                return player.position();
            }
        }
        List<LivingEntity> threats = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(7.0, 4.0, 7.0),
                entity -> entity.isAlive() && entity.getType().is(Shores.THREATS));
        if (!threats.isEmpty()) {
            return threats.getFirst().position();
        }
        if (level() instanceof ServerLevel level && !trusting && !isLeashed()) {
            BlockPos decoy = Herons.decoyNear(level, blockPosition());
            if (decoy != null) {
                return Vec3.atCenterOf(decoy);
            }
        }
        return null;
    }

    /** It croaks and flies off, away from {@code from}, to other water if there's any. Returns whether it got away. */
    public boolean flush(Vec3 from) {
        Vec3 to = landingAwayFrom(from);
        if (to == null || !flyTo(to, 7.0)) {
            return false;
        }
        flushes++;
        playSound(Herons.CROAK.get(), 1.4F, getVoicePitch());
        return true;
    }

    /** Somewhere to come down {@value #FLUSH_NEAR} to {@value #FLUSH_FAR} blocks off, on the far side from {@code from}: water if it can. */
    @Nullable
    private Vec3 landingAwayFrom(Vec3 from) {
        Vec3 away = position().subtract(from).multiply(1.0, 0.0, 1.0);
        double heading = away.lengthSqr() < 0.01 ? random.nextDouble() * Mth.TWO_PI : Math.atan2(away.z, away.x);
        Vec3 dry = null;
        for (int tries = 0; tries < 40 && (dry == null || tries < 24); tries++) {
            double angle = heading + (random.nextDouble() - 0.5) * (tries < 24 ? Math.PI : Mth.TWO_PI); // any way out, if there's none ahead
            double distance = FLUSH_NEAR + random.nextDouble() * (FLUSH_FAR - FLUSH_NEAR);
            Vec3 spot = landingAt(Mth.floor(getX() + Math.cos(angle) * distance), Mth.floor(getZ() + Math.sin(angle) * distance));
            if (spot == null || level() instanceof ServerLevel level && Herons.isDecoyNear(level, BlockPos.containing(spot))) {
                continue;
            }
            if (isWading(level(), BlockPos.containing(spot))) {
                return spot;
            }
            if (dry == null) {
                dry = spot;
            }
        }
        return dry;
    }

    /** Where it could land in the column at {@code x}, {@code z}: on the ground, a treetop, or the bottom of shallow water. Or null. */
    @Nullable
    private Vec3 landingAt(int x, int z) {
        BlockPos column = new BlockPos(x, blockPosition().getY(), z);
        if (!level().isLoaded(column)) {
            return null;
        }
        int y = level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        if (Math.abs(y - getY()) > 24.0) {
            return null;
        }
        BlockPos spot = new BlockPos(x, y, z);
        if (Shores.isWater(level(), spot.below())) {
            spot = spot.below();
            if (Shores.isWater(level(), spot.below())) {
                return null; // too deep to stand in
            }
        }
        BlockState below = level().getBlockState(spot.below());
        return below.getFluidState().isEmpty() && !below.getCollisionShape(level(), spot.below()).isEmpty() ? Vec3.atBottomCenterOf(spot) : null;
    }

    // --- Flying

    /** Whether it's in the air. Works on the client too. */
    @Override
    public boolean isFlying() {
        return entityData.get(DATA_FLYING);
    }

    /** Where it's flying to, or null while it isn't. */
    @Nullable
    public Vec3 getLanding() {
        return landing;
    }

    /** It takes off and flies to {@code to}, {@code height} blocks up on the way. Chicks can't, nor can one on a lead. */
    public boolean flyTo(Vec3 to, double height) {
        if (isBaby() || isLeashed() || isPassenger()) {
            return false;
        }
        landing = to;
        cruiseHeight = Math.max(getY(), to.y) + height;
        flightTicks = 0;
        setAction(Action.NONE);
        getNavigation().stop();
        entityData.set(DATA_FLYING, true);
        setNoGravity(true);
        setOnGround(false);
        level().playSound(null, blockPosition(), SoundEvents.PARROT_FLY, getSoundSource(), 1.2F, 0.5F);
        return true;
    }

    /** It's down (or gives up, and drops). */
    private void land() {
        landing = null;
        entityData.set(DATA_FLYING, false);
        setNoGravity(false);
        setDeltaMovement(getDeltaMovement().multiply(0.2, 0.5, 0.2));
    }

    /** One tick of flight: up to its cruising height, across, and down in a long slant onto its landing spot. */
    private void flightTick() {
        if (landing == null) {
            land();
            return;
        }
        flightTicks++;
        Vec3 to = landing.subtract(position());
        double flat = to.horizontalDistance();
        if (flat < 0.35 && Math.abs(to.y) < 0.35 || flightTicks > 15 && onGround() && flat < 1.2 || flightTicks > 800) {
            land();
            return;
        }
        double slant = landing.y + flat * 0.7;
        double height = Math.min(cruiseHeight, slant);
        double climb = Mth.clamp((height - getY()) * 0.2, -0.28, 0.3);
        double pace = flat < 0.05 ? 0.0 : Math.min(CRUISE, Math.max(0.06, flat * 0.14));
        if (getY() < height - 2.5 && flightTicks < 60) {
            pace *= 0.6; // it labours up at first
        }
        if (horizontalCollision) {
            cruiseHeight = Math.max(cruiseHeight, getY() + 2.0);
            climb = 0.3; // up and over whatever's in the way
        }
        Vec3 wanted = new Vec3(flat < 0.05 ? 0.0 : to.x / flat * pace, climb, flat < 0.05 ? 0.0 : to.z / flat * pace);
        setDeltaMovement(getDeltaMovement().lerp(wanted, 0.3));
        if (flat > 0.5) {
            float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
            setYRot(Mth.approachDegrees(getYRot(), yaw, 12.0F));
            yBodyRot = getYRot();
            yHeadRot = getYRot();
            setXRot(0.0F);
        }
        if (flightTicks % 14 == 0) {
            level().playSound(null, blockPosition(), SoundEvents.PARROT_FLY, getSoundSource(), 0.7F, 0.5F);
        }
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (isControlledByLocalInstance() && isFlying()) {
            move(MoverType.SELF, getDeltaMovement());
        } else {
            super.travel(travelVector);
        }
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    // --- Visiting fish ponds

    /** It's here for the fish: it goes on its way again after {@code ticks}. */
    public void visitFor(int ticks) {
        visitUntil = level().getGameTime() + ticks;
    }

    public boolean isVisiting() {
        return visitUntil != NEVER;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            oldSpread = spread;
            spread = Mth.clamp(spread + (isFlying() ? 0.2F : -0.15F), 0.0F, 1.0F);
            Action action = getAction();
            if (action != shownAction) {
                shownAction = action;
                actionTicks = 0;
            } else {
                actionTicks++;
            }
            return;
        }
        if (isFlying()) {
            flightTick();
            return;
        }
        if (isEyeInFluid(FluidTags.WATER) && !isBaby()) {
            if (++deepTicks > 15) { // out of its depth: up and out
                deepTicks = 0;
                BlockPos shallows = Shores.nearest(level(), blockPosition(), 16, 6, at -> isFishingSpot(level(), at));
                Vec3 to = shallows != null ? Vec3.atBottomCenterOf(shallows) : landingAwayFrom(position());
                if (to != null) {
                    flyTo(to, 3.0);
                }
            }
        } else {
            deepTicks = 0;
        }
        if (tickCount % 10 == 0 && !isBaby()) {
            Vec3 trouble = lookOut();
            if (trouble != null) {
                flush(trouble);
            }
        }
        if (tickCount % 100 == 0) {
            checkVisit();
        }
    }

    private void checkVisit() {
        if (!isVisiting()) {
            return;
        }
        if (hasCustomName() || isLeashed() || trusting || isInLove()) {
            visitUntil = NEVER; // it's someone's heron now
        } else if (level().getGameTime() >= visitUntil && level().getNearestPlayer(this, 32.0) == null) {
            discard();
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && isAlive() && !level().isClientSide()) {
            trusting = trusting && !(source.getEntity() instanceof Player);
            Entity attacker = source.getEntity();
            if (!isFlying()) {
                flush(attacker != null ? attacker.position() : position());
            }
        }
        return hurt;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        if (!getCarried().isEmpty()) {
            spawnAtLocation(getCarried());
            carry(ItemStack.EMPTY);
        }
    }

    // --- For drawing

    /** How far its wings are open, from 0 (folded) to 1. */
    public float spread(float partialTick) {
        return Mth.lerp(partialTick, oldSpread, spread);
    }

    /** Ticks since it started what it's doing. Client side. */
    public float actionTicks(float partialTick) {
        return shownAction == getAction() ? actionTicks + partialTick : 0.0F;
    }

    // --- Hand feeding and breeding

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(Shores.FISH) || isBaby()) {
            return super.mobInteract(player, hand);
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction()) {
            if (!isHungry() && trusting) {
                return InteractionResult.PASS;
            }
            usePlayerItem(player, hand, stack);
            result = InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!level().isClientSide()) {
            playSound(Herons.BILL_SNAP.get(), 0.8F, getVoicePitch());
            fed();
            trusting = true; // a fish from the hand: it knows you now
        }
        return result;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Shores.FISH);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        HeronEntity chick = Herons.ENTITY.get().create(level);
        if (chick != null) {
            chick.setKind(otherParent instanceof HeronEntity other && random.nextBoolean() ? other.getKind() : getKind());
            chick.setTrusting(true);
            chick.setPersistenceRequired();
        }
        return chick;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setKind(Kind.wild(level.getBiome(blockPosition()).value(), level.getRandom()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isOut() && getAction() != Action.STALKING ? Herons.CROAK.get() : null;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 600;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Herons.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Herons.DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.CHICKEN_STEP, 0.1F, 0.7F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", getKind().getSerializedName());
        tag.putBoolean("Trusting", trusting);
        if (lastMeal != NEVER) {
            tag.putLong("LastMeal", lastMeal);
        }
        if (visitUntil != NEVER) {
            tag.putLong("VisitUntil", visitUntil);
        }
        if (!getCarried().isEmpty()) {
            tag.put("Carried", getCarried().save(registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(Kind.byName(tag.getString("Kind")));
        trusting = tag.getBoolean("Trusting");
        lastMeal = tag.contains("LastMeal") ? tag.getLong("LastMeal") : NEVER;
        visitUntil = tag.contains("VisitUntil") ? tag.getLong("VisitUntil") : NEVER;
        carry(tag.contains("Carried") ? ItemStack.parseOptional(registryAccess(), tag.getCompound("Carried")) : ItemStack.EMPTY);
        if (landing == null) {
            setNoGravity(false);
        }
    }

    // --- Goals

    /** While it's in the air it does nothing else. */
    private final class FlyGoal extends Goal {
        FlyGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isFlying();
        }

        @Override
        public boolean isInterruptable() {
            return false;
        }
    }

    /** At night it stands asleep on one leg, by the water if there's some close by, until morning. */
    private final class RoostGoal extends Goal {
        @Nullable
        private BlockPos spot;
        private int ticks;

        RoostGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return !isOut() && !isBaby() && getCarried().isEmpty();
        }

        @Override
        public void start() {
            ticks = 0;
            spot = isFishingSpot(level(), blockPosition()) ? null
                    : Shores.nearest(level(), blockPosition(), 10, 3, at -> isFishingSpot(level(), at));
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (getAction() == Action.ROOSTING || !onGround()) {
                return; // asleep, or still coming down
            }
            boolean walking = !getNavigation().isDone();
            if (spot == null || ticks > 400 || !walking && isFishingSpot(level(), blockPosition())) {
                getNavigation().stop();
                setAction(Action.ROOSTING);
            } else if (!walking && ticks % 20 == 0) {
                getNavigation().moveTo(getNavigation().createPath(spot, 0), 1.0);
            }
            ticks++;
        }

        @Override
        public void stop() {
            if (getAction() == Action.ROOSTING) {
                setAction(Action.NONE);
            }
        }
    }

    /** Hungry, it goes to the shallows, stands and waits, and spears what comes within reach. */
    private final class FishGoal extends Goal {
        /** Where it's making for to stand, until it's there. */
        @Nullable
        private BlockPos spot;
        @Nullable
        private Entity prey;
        private int ticks;
        private int stood;
        /** How far through a strike or a swallow it is, or -1. */
        private int striking = -1;
        private int swallowing = -1;
        private boolean minnow;
        private int nextLook;

        FishGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!getCarried().isEmpty()) {
                spot = null;
                return true; // it still has to swallow what it caught
            }
            if (!isOut() || isBaby() || !isHungry() || --nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(40);
            return look();
        }

        /** Finds something to spear, or at least somewhere to stand and wait. Returns whether there's either. */
        private boolean look() {
            prey = findPrey();
            BlockPos here = blockPosition();
            if (prey != null && !prey.isInWater()) {
                spot = prey.blockPosition();
                return true;
            }
            if (prey != null) {
                BlockPos fish = prey.blockPosition();
                spot = canReach(prey) && isFishingSpot(level(), here) ? here
                        : Shores.nearest(level(), fish, 4, 3, at -> isFishingSpot(level(), at));
                if (spot != null) {
                    return true;
                }
            }
            prey = null;
            spot = isWading(level(), here) && isFishingSpot(level(), here) ? here
                    : Shores.nearest(level(), here, 16, 4, at -> isWading(level(), at) && isFishingSpot(level(), at));
            return spot != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !isFlying() && (!getCarried().isEmpty() || striking >= 0 || swallowing >= 0
                    || isOut() && isHungry() && ticks < 2400 && (spot != null || stood > 0));
        }

        @Override
        public void start() {
            ticks = 0;
            stood = 0;
            striking = -1;
            swallowing = getCarried().isEmpty() ? -1 : 0;
            go();
        }

        private void go() {
            if (spot == null || spot.equals(blockPosition())) {
                return;
            }
            Vec3 to = Vec3.atBottomCenterOf(spot);
            boolean walking = getNavigation().moveTo(getNavigation().createPath(spot, 0), 0.9);
            if (position().distanceToSqr(to) > 10.0 * 10.0 && (!walking || random.nextBoolean())) {
                flyTo(to, 4.0);
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (swallowing >= 0) {
                getNavigation().stop();
                setAction(Action.SWALLOWING);
                if (++swallowing >= SWALLOW_TIME) {
                    swallow();
                    swallowing = -1;
                    setAction(Action.NONE);
                }
                return;
            }
            if (striking >= 0) {
                strikeTick();
                return;
            }
            if (prey != null && (!Herons.isPrey(prey) || prey.distanceToSqr(HeronEntity.this) > 20.0 * 20.0)) {
                prey = null;
            }
            if (prey != null) {
                getLookControl().setLookAt(prey, 30.0F, 60.0F);
                if (canReach(prey) && onGround()) {
                    strike(false);
                    return;
                }
            }
            if (stood == 0 && !arrived()) {
                return;
            }
            stand();
        }

        /** Whether it's come to where it means to stand. A mouse is walked up to; a spot it can't get to is given up. */
        private boolean arrived() {
            if (prey != null && !prey.isInWater()) {
                if (ticks % 10 == 0) {
                    getNavigation().moveTo(prey, 1.0);
                }
                return false;
            }
            if (spot == null || spot.equals(blockPosition()) || getNavigation().isDone() && ticks > 5 && isFishingSpot(level(), blockPosition())) {
                return true;
            }
            if (getNavigation().isDone() && ticks % 40 == 0) {
                if (ticks > 400) {
                    spot = null;
                    ticks = 2400; // no way there on foot
                } else {
                    go();
                }
            }
            return false;
        }

        /** It stands like a post. Now and then it looks again, and takes a slow step nearer to a fish that won't come to it. */
        private void stand() {
            stood++;
            if (getNavigation().isDone()) {
                setAction(Action.STALKING);
            }
            if (stood % 40 == 0) {
                Entity found = findPrey();
                if (found != null) {
                    prey = found;
                    BlockPos nearer = Shores.nearest(level(), found.blockPosition(), 3, 2, at -> isFishingSpot(level(), at));
                    if (nearer != null && !nearer.equals(blockPosition())) {
                        setAction(Action.NONE);
                        getNavigation().moveTo(getNavigation().createPath(nearer, 0), 0.6);
                    }
                }
            }
            if (stood >= PATIENCE && prey == null && isInWater()) {
                strike(true); // only a minnow, but it'll do
            }
        }

        private void strike(boolean atMinnow) {
            minnow = atMinnow;
            striking = 0;
            getNavigation().stop();
            setAction(Action.STRIKING);
        }

        private void strikeTick() {
            if (prey != null) {
                getLookControl().setLookAt(prey, 60.0F, 60.0F);
            }
            if (++striking == STRIKE_TIME / 2) {
                playSound(Herons.BILL_SNAP.get(), 1.0F, getVoicePitch());
                if (minnow) {
                    splash(position().add(getLookAngle().multiply(1.0, 0.0, 1.0)));
                    minnows++;
                    fed();
                } else if (prey != null && Herons.isPrey(prey) && prey.distanceToSqr(HeronEntity.this) < (REACH + 1.2) * (REACH + 1.2)) {
                    spear(prey);
                }
            }
            if (striking >= STRIKE_TIME) {
                striking = -1;
                prey = null;
                stood = Math.max(stood, 1);
                setAction(Action.NONE);
                if (!getCarried().isEmpty()) {
                    swallowing = 0;
                }
            }
        }

        @Override
        public void stop() {
            prey = null;
            spot = null;
            striking = -1;
            swallowing = -1;
            nextLook = reducedTickDelay(100);
            getNavigation().stop();
            if (getAction() != Action.ROOSTING) {
                setAction(Action.NONE);
            }
        }
    }
}
