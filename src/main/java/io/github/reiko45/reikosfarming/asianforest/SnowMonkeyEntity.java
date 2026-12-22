package io.github.reiko45.reikosfarming.asianforest;

import io.github.reiko45.reikosfarming.ape.Apes;
import io.github.reiko45.reikosfarming.ape.PrimateEntity;
import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.hotspring.HotSprings;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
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
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/**
 * A snow monkey, the Japanese macaque: thick grey-brown fur, a bare red face, and no more tail than a rabbit. No monkey lives farther
 * north. See {@link AsianForests}.
 *
 * <ul>
 *   <li>It loves a hot bath. It finds the nearest hot spring, or a pool with a Hot Spring Vent in it, and sits in it up to its chest with its
 *       eyes shut ({@link SoakGoal}). Get in beside it and keep still, and it may come to trust you.</li>
 *   <li>Snow settles on its fur, till it has had a soak or got in out of it.</li>
 *   <li>It makes snowballs, and throws them at the others ({@link SnowballGoal}). Throw one at it and you'll get one back.</li>
 *   <li>It washes its food. Give one that trusts you up to {@value #WASH_MOST} roots, and it takes them to the water, rinses the earth off and
 *       brings them back; each one may come up a step in quality ({@code snowMonkeyWashChance}).</li>
 * </ul>
 */
public class SnowMonkeyEntity extends PrimateEntity {
    public static final List<String> COATS = List.of("grey", "brown", "pale");
    /** How far off it goes for a bath, how long it sits in it, and how long it is before it wants another, in ticks. */
    public static final int BATH_SEARCH = 24;
    public static final int SOAK_TIME = 700;
    public static final long SOAK_AGAIN = 5000L;
    /** How deep it sits: how far its feet are under the surface, in blocks. */
    private static final double SOAK_DEPTH = 0.42;
    /** How near someone has to sit to share its bath, in blocks, and how often it makes up its mind about them, in ticks. */
    public static final double SHARE_RANGE = 4.0;
    public static final int SHARE_TIME = 160;
    /** How long it has to be out in falling snow for that to settle on it, and how long out of it to melt, in ticks. */
    public static final int SNOWED_ON = 400;
    private static final int MELTS_IN = 1600;
    /** How many roots it takes at a time, how long it's at the water with them, and how far off that may be. */
    public static final int WASH_MOST = 8;
    public static final int WASH_TIME = 90;
    public static final int WATER_SEARCH = 14;
    /** How far it can throw a snowball, in blocks. */
    private static final double THROW_RANGE = 9.0;
    private static final int THROW_TIME = 14;

    private static final EntityDataAccessor<Boolean> DATA_SNOWY = SynchedEntityData.defineId(SnowMonkeyEntity.class, EntityDataSerializers.BOOLEAN);

    private long soakedAt = Long.MIN_VALUE;
    private int snowTicks;
    /** What it has been given to wash, by whom, and whether that's done. */
    private ItemStack laundry = ItemStack.EMPTY;
    @Nullable
    private UUID washesFor;
    private boolean washed;
    /** Who has just hit it with a snowball. */
    @Nullable
    private LivingEntity rival;
    /** Baths it has had, and snowballs it has thrown. Not saved. */
    private int soaks;
    private int throwsMade;

    public SnowMonkeyEntity(EntityType<? extends SnowMonkeyEntity> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 2.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 28.0);
    }

    @Override
    protected void addOwnGoals() {
        goalSelector.addGoal(3, new WashGoal());
        goalSelector.addGoal(4, new SnowballGoal());
        goalSelector.addGoal(7, new SoakGoal());
        goalSelector.addGoal(10, new RoostGoal());
        goalSelector.addGoal(10, new SleepHereGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SNOWY, false);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    public TagKey<Item> food() {
        return AsianForests.SNOW_MONKEY_FOOD;
    }

    @Override
    protected ItemStack snack() {
        return new ItemStack(random.nextBoolean() ? Items.APPLE : Items.SWEET_BERRIES);
    }

    /** Snow doesn't slow it down. */
    @Override
    public boolean canFreeze() {
        return false;
    }

    // --- The bath

    public boolean isSoaking() {
        return getAction() == Action.SOAK;
    }

    /** How many baths it has had. Not saved. */
    public int soaks() {
        return soaks;
    }

    public boolean hasSoakedWithin(long ticks) {
        return soakedAt != Long.MIN_VALUE && level().getGameTime() - soakedAt < ticks;
    }

    /** It sits on the bottom, or on whatever there is under the water, and doesn't paddle. */
    @Override
    public double getFluidJumpThreshold() {
        return isSoaking() ? 2.0 : super.getFluidJumpThreshold();
    }

    /** People sharing its bath: in the water by it, and keeping still. */
    public List<Player> bathers() {
        return level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(SHARE_RANGE),
                player -> player.isAlive() && !player.isSpectator() && !player.isSprinting() && player.isInWater() && HotSprings.isHot(level(), player.blockPosition()));
    }

    // --- Snow

    /** Whether there's snow on its fur. Works on the client too. */
    public boolean isSnowy() {
        return entityData.get(DATA_SNOWY);
    }

    public void setSnowy(boolean snowy) {
        entityData.set(DATA_SNOWY, snowy);
        snowTicks = 0;
    }

    /** Whether snow's falling on it. */
    public boolean isSnowedOn() {
        BlockPos at = blockPosition();
        return level().isRaining() && level().canSeeSky(at) && level().getBiome(at).value().getPrecipitationAt(at) == Biome.Precipitation.SNOW;
    }

    private void gatherSnow() {
        boolean falling = isSnowedOn() && !isInWater();
        if (falling == isSnowy()) {
            snowTicks = 0;
        } else if (isInWater() || ++snowTicks >= (falling ? SNOWED_ON : MELTS_IN)) {
            setSnowy(falling);
        }
    }

    /** How many snowballs it has thrown. Not saved. */
    public int throwsMade() {
        return throwsMade;
    }

    /** Whether there's snow within reach to make a snowball of. */
    public boolean hasSnow() {
        for (BlockPos pos : BlockPos.betweenClosed(blockPosition().offset(-1, -1, -1), blockPosition().offset(1, 0, 1))) {
            if (level().getBlockState(pos).is(BlockTags.SNOW)) {
                return true;
            }
        }
        return false;
    }

    /** It throws a snowball at {@code target}. */
    public void throwAt(LivingEntity target) {
        Snowball ball = new Snowball(level(), this);
        double dx = target.getX() - getX();
        double dy = target.getY() + target.getBbHeight() * 0.6 - ball.getY();
        double dz = target.getZ() - getZ();
        double flat = Math.sqrt(dx * dx + dz * dz);
        ball.shoot(dx, dy + flat * 0.12, dz, 0.9F, 4.0F);
        playSound(SoundEvents.SNOW_GOLEM_SHOOT, 0.7F, 1.2F / (random.nextFloat() * 0.4F + 0.8F));
        level().addFreshEntity(ball);
        throwsMade++;
    }

    /** A snowball is all in fun. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getDirectEntity() instanceof Snowball) {
            if (!level().isClientSide() && !isBaby() && !isAsleep() && source.getEntity() instanceof LivingEntity thrower && thrower != this) {
                rival = thrower;
                playSound(getCall(), 0.8F, getVoicePitch() * 1.2F);
            }
            return false;
        }
        return super.hurt(source, amount);
    }

    /** Who it'll throw the next one at. */
    @Nullable
    public LivingEntity rival() {
        return rival;
    }

    // --- Washing

    /** What it has been given to wash, or has washed. */
    public ItemStack laundry() {
        return laundry;
    }

    public boolean hasWashed() {
        return washed;
    }

    /** Whether it could make anything of {@code stack}: roots with the earth still on, and not the best there are. */
    public static boolean canWash(ItemStack stack) {
        return stack.is(AsianForests.SNOW_MONKEY_WASHES) && CropQuality.get(stack) != Quality.GOLD;
    }

    /** {@code stack} rinsed clean: each of them comes up a step in quality {@code chance} of the time. */
    public static List<ItemStack> wash(ItemStack stack, double chance, RandomSource random) {
        Quality quality = CropQuality.get(stack);
        Quality better = quality == Quality.SILVER ? Quality.GOLD : quality == Quality.GOLD ? null : Quality.SILVER;
        int improved = 0;
        for (int i = 0; i < stack.getCount(); i++) {
            if (better != null && (quality != null || CropQuality.canHaveQuality(stack)) && random.nextDouble() < chance) {
                improved++;
            }
        }
        List<ItemStack> clean = new ArrayList<>();
        if (improved < stack.getCount()) {
            clean.add(stack.copyWithCount(stack.getCount() - improved));
        }
        if (improved > 0) {
            clean.add(CropQuality.withQuality(stack.copyWithCount(improved), better));
        }
        return clean;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isTrusting() && !isBaby() && !isAsleep() && laundry.isEmpty() && canWash(stack)) {
            if (!level().isClientSide()) {
                laundry = stack.copyWithCount(Math.min(WASH_MOST, stack.getCount()));
                stack.consume(laundry.getCount(), player);
                washesFor = player.getUUID();
                washed = false;
                carry(laundry);
                playSound(getCall(), 0.8F, getVoicePitch());
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    /** It puts what it has washed, or was going to, down at its feet. */
    private void putDown(ServerLevel level) {
        for (ItemStack clean : washed ? wash(laundry, AsianForests.snowMonkeyWashChance(), random) : List.of(laundry)) {
            spawnAtLocation(clean);
        }
        laundry = ItemStack.EMPTY;
        washesFor = null;
        washed = false;
        carry(ItemStack.EMPTY);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (!laundry.isEmpty()) {
            putDown(level);
        }
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level() instanceof ServerLevel) {
            gatherSnow();
            if (rival != null && (!rival.isAlive() || isAlarmed())) {
                rival = null;
            }
        } else if (isSoaking() && random.nextInt(60) == 0) {
            level().addParticle(ParticleTypes.CLOUD, getX(), getEyeY() - 0.1, getZ(), 0.0, 0.02, 0.0);
        }
    }

    // --- The rest

    @Override
    protected SoundEvent getCall() {
        return AsianForests.SNOW_MONKEY_COO.get();
    }

    @Override
    protected SoundEvent getAlarmCall() {
        return AsianForests.SNOW_MONKEY_BARK.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return AsianForests.SNOW_MONKEY_SQUEAL.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AsianForests.SNOW_MONKEY_SQUEAL.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.08F, 1.4F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Snowy", isSnowy());
        if (soakedAt != Long.MIN_VALUE) {
            tag.putLong("SoakedAt", soakedAt);
        }
        if (!laundry.isEmpty()) {
            tag.put("Laundry", laundry.save(registryAccess()));
            tag.putBoolean("Washed", washed);
            if (washesFor != null) {
                tag.putUUID("WashesFor", washesFor);
            }
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setSnowy(tag.getBoolean("Snowy"));
        soakedAt = tag.contains("SoakedAt") ? tag.getLong("SoakedAt") : Long.MIN_VALUE;
        laundry = ItemStack.parseOptional(registryAccess(), tag.getCompound("Laundry"));
        washed = tag.getBoolean("Washed");
        washesFor = tag.hasUUID("WashesFor") ? tag.getUUID("WashesFor") : null;
        carry(laundry);
    }

    /** It turns to face {@code at}. */
    private void face(Vec3 at) {
        Vec3 to = at.subtract(position());
        if (to.horizontalDistanceSqr() > 0.01) {
            setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F, 25.0F));
            yBodyRot = getYRot();
        }
        getLookControl().setLookAt(at.x, at.y, at.z);
    }

    // --- Goals

    /** It goes to the nearest hot water, gets in and sits there with its eyes shut. Whoever shares the bath with it may win it over. */
    private final class SoakGoal extends Goal {
        private static final int GIVE_UP_TIME = 500;

        @Nullable
        private BlockPos bath;
        private int nextLook;
        private int ticks;
        private int soaked;

        SoakGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); // not JUMP: afloat, that's taken
        }

        private boolean isFree() {
            return !isAlarmed() && !isAsleep() && !isLeashed() && !isPassenger() && !isInLove() && laundry.isEmpty();
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !isFree() || isBaby() && isPassenger() || hasSoakedWithin(SOAK_AGAIN) || !(level() instanceof ServerLevel level)) {
                return false;
            }
            nextLook = reducedTickDelay(100 + random.nextInt(100));
            bath = HotSprings.findBath(level, blockPosition(), BATH_SEARCH);
            return bath != null;
        }

        @Override
        public boolean canContinueToUse() {
            return bath != null && isFree() && ticks < GIVE_UP_TIME && soaked < SOAK_TIME && level().getFluidState(bath).is(FluidTags.WATER);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            soaked = 0;
            walk();
        }

        private void walk() {
            if (bath != null) {
                getNavigation().moveTo(bath.getX() + 0.5, bath.getY(), bath.getZ() + 0.5, 1.0);
            }
        }

        @Override
        public void tick() {
            if (bath == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            Vec3 middle = Vec3.atBottomCenterOf(bath);
            Vec3 to = middle.subtract(position());
            if (soaked == 0 && (to.horizontalDistance() > 0.7 || !isInWater())) {
                if (++ticks % 20 == 0) {
                    walk();
                } else if (getNavigation().isDone()) {
                    getMoveControl().setWantedPosition(middle.x, middle.y, middle.z, 1.0);
                }
                return;
            }
            if (soaked++ == 0) {
                getNavigation().stop();
                setAction(Action.SOAK);
                setSnowy(false);
                playSound(getCall(), 0.7F, getVoicePitch() * 0.9F);
            }
            // Up to its chest, however deep the pool is.
            double surface = bath.getY() + level.getFluidState(bath).getHeight(level, bath);
            double up = Mth.clamp((surface - SOAK_DEPTH - getY()) * 0.25, -0.08, 0.08);
            setDeltaMovement(to.x * 0.05, up, to.z * 0.05);
            fallDistance = 0.0F;
            if (soaked % 100 == 0) {
                heal(1.0F);
            }
            if (soaked % SHARE_TIME == 0 && !isTrusting() && !bathers().isEmpty() && random.nextDouble() < Apes.trustChance()) {
                winOver();
            }
            if (soaked >= SOAK_TIME) {
                soakedAt = level.getGameTime();
                soaks++;
            }
        }

        @Override
        public void stop() {
            if (soaked > SOAK_TIME / 4) {
                soakedAt = level().getGameTime();
            }
            bath = null;
            setAction(Action.NONE);
            getNavigation().stop();
        }
    }

    /** It throws snowballs: back at whoever threw one at it, or at another of the troop for the fun of it. */
    private final class SnowballGoal extends Goal {
        private int nextLook;
        private int ticks;
        private int left;

        SnowballGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (isBaby() || !isAtEase() || !laundry.isEmpty()) {
                return false;
            }
            if (rival == null && --nextLook <= 0) {
                nextLook = reducedTickDelay(500 + random.nextInt(900));
                if (!level().isNight() && hasSnow()) {
                    rival = troop().stream().filter(other -> !other.isAsleep() && !other.isInWater() && other.getAction() == Action.NONE
                            && distanceToSqr(other) < THROW_RANGE * THROW_RANGE && hasLineOfSight(other)).findFirst().orElse(null);
                }
            }
            if (rival != null && (!hasSnow() || distanceToSqr(rival) > THROW_RANGE * THROW_RANGE * 2.0)) {
                rival = null;
            }
            return rival != null;
        }

        @Override
        public boolean canContinueToUse() {
            return rival != null && rival.isAlive() && isAtEase() && left > 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            left = 1 + random.nextInt(2);
            getNavigation().stop();
            playSound(SoundEvents.SNOW_HIT, 0.8F, 1.0F);
        }

        @Override
        public void tick() {
            if (rival == null || left <= 0) {
                return;
            }
            face(rival.getEyePosition());
            ticks++;
            if (ticks == 12) {
                carry(new ItemStack(Items.SNOWBALL));
                setAction(Action.THROW);
            } else if (ticks == 12 + THROW_TIME) {
                carry(ItemStack.EMPTY);
                throwAt(rival);
            } else if (ticks >= 24 + THROW_TIME) {
                setAction(Action.NONE);
                ticks = 0;
                left--;
            }
        }

        @Override
        public void stop() {
            rival = null;
            carry(ItemStack.EMPTY);
            setAction(Action.NONE);
        }
    }

    /** It takes what it has been given to the water, washes it, and brings it back. */
    private final class WashGoal extends Goal {
        private static final int GIVE_UP_TIME = 400;

        /** The dry spot it washes at, and the water in front of that. */
        @Nullable
        private BlockPos bank;
        @Nullable
        private BlockPos water;
        private int ticks;
        private int washing;

        WashGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return !laundry.isEmpty() && !isAlarmed() && onGround();
        }

        @Override
        public boolean canContinueToUse() {
            return !laundry.isEmpty() && !isAlarmed();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            washing = 0;
            setAsleep(false);
            if (!washed && !findBank()) {
                level().broadcastEntityEvent(SnowMonkeyEntity.this, (byte) 6); // no water: it hands them back as they are
                if (level() instanceof ServerLevel level) {
                    putDown(level);
                }
            }
        }

        /** The nearest dry spot beside water that it can get to. */
        private boolean findBank() {
            BlockPos at = blockPosition();
            record Spot(BlockPos bank, BlockPos water) {
            }
            List<Spot> spots = new ArrayList<>();
            for (BlockPos pos : BlockPos.betweenClosed(at.offset(-WATER_SEARCH, -4, -WATER_SEARCH), at.offset(WATER_SEARCH, 3, WATER_SEARCH))) {
                if (!level().getFluidState(pos).is(FluidTags.WATER) || !level().getBlockState(pos.above()).isAir()) {
                    continue;
                }
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    BlockPos dry = pos.relative(side).above();
                    if (level().getBlockState(dry.below()).isFaceSturdy(level(), dry.below(), Direction.UP)
                            && level().getBlockState(dry).getCollisionShape(level(), dry).isEmpty() && level().getFluidState(dry).isEmpty()) {
                        spots.add(new Spot(dry, pos.immutable()));
                        break;
                    }
                }
            }
            spots.sort(Comparator.comparingDouble(spot -> spot.bank().distSqr(at)));
            for (Spot spot : spots.subList(0, Math.min(4, spots.size()))) {
                var way = WayThere.plan(SnowMonkeyEntity.this, spot.bank(), 0);
                if (way != null && way.canReach()) {
                    bank = spot.bank();
                    water = spot.water();
                    return true;
                }
            }
            return false;
        }

        @Override
        public void tick() {
            if (laundry.isEmpty() || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            if (washed) {
                bringBack(level);
                return;
            }
            if (bank == null || water == null || ticks > GIVE_UP_TIME) {
                putDown(level);
                return;
            }
            Vec3 at = Vec3.atBottomCenterOf(bank);
            if (washing == 0 && position().subtract(at).horizontalDistance() > 0.8) {
                if (ticks % 20 == 1) {
                    getNavigation().moveTo(WayThere.plan(SnowMonkeyEntity.this, bank, 0), 1.2);
                } else if (getNavigation().isDone()) {
                    getMoveControl().setWantedPosition(at.x, at.y, at.z, 1.0);
                }
                return;
            }
            getNavigation().stop();
            Vec3 pool = Vec3.atCenterOf(water);
            face(pool);
            setAction(Action.WASH);
            if (++washing % 10 == 0) {
                playSound(SoundEvents.PLAYER_SPLASH, 0.25F, 1.4F + random.nextFloat() * 0.3F);
                Vec3 hands = position().add(pool.subtract(position()).multiply(0.7, 0.0, 0.7));
                level.sendParticles(ParticleTypes.SPLASH, hands.x, getY() + 0.05, hands.z, 8, 0.12, 0.02, 0.12, 0.05);
                level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, laundry), hands.x, getY() + 0.1, hands.z, 2, 0.06, 0.02, 0.06, 0.02);
            }
            if (washing >= WASH_TIME) {
                washed = true;
                ticks = 0;
                setAction(Action.NONE);
            }
        }

        private void bringBack(ServerLevel level) {
            Player person = washesFor == null ? null : level.getPlayerByUUID(washesFor);
            if (person == null || !person.isAlive() || person.isSpectator() || distanceToSqr(person) > 32.0 * 32.0 || ticks > GIVE_UP_TIME) {
                putDown(level);
                return;
            }
            getLookControl().setLookAt(person);
            if (distanceToSqr(person) > 5.0) {
                if (ticks % 10 == 1) {
                    getNavigation().moveTo(person, 1.2);
                }
                return;
            }
            getNavigation().stop();
            swing(InteractionHand.MAIN_HAND);
            putDown(level);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.7, getZ(), 6, 0.3, 0.2, 0.3, 0.0);
            playSound(getCall(), 0.8F, getVoicePitch());
        }

        @Override
        public void stop() {
            bank = null;
            water = null;
            setAction(Action.NONE);
            getNavigation().stop();
        }
    }
}
