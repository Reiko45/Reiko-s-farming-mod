package io.github.reiko45.reikosfarming.dune;

import io.github.reiko45.reikosfarming.dog.Herding;
import io.github.reiko45.reikosfarming.forest.ForestGrazer;
import io.github.reiko45.reikosfarming.predator.PredatorEntity;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.savanna.Ease;
import io.github.reiko45.reikosfarming.savanna.SafariAnimal;
import io.github.reiko45.reikosfarming.well.Wells;
import io.github.reiko45.reikosfarming.wildcat.SmallCatEntity;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * An oryx: a big, pale desert antelope with a painted face and horns like two spears. It comes in three kinds: the white Arabian oryx, the grey
 * gemsbok with its black and white face, and the scimitar oryx, whose neck is russet and whose horns sweep back. See {@link Dunes}.
 *
 * <ul>
 *   <li>It isn't afraid of lions. It lowers its horns at anything that hunts, and if that doesn't do it, it runs at it and hooks it. One that
 *       trusts you does so for everything on the farm, as far off as a guard animal ({@code livestockGuardRadius}).</li>
 *   <li>Lead one that trusts you about, and it smells water under the ground: it paws where the water table is less than
 *       {@code oryxWaterDepth} blocks down, and says how deep, so you know how many Well Pipes to bring.</li>
 *   <li>It goes for {@link TsammaVineBlock Tsamma Melons}, and where it eats one it leaves the seeds ({@code oryxSowChance}).</li>
 *   <li>In the heat of the day it lies down.</li>
 * </ul>
 */
public class OryxEntity extends ForestGrazer {
    public static final List<String> COATS = List.of("arabian", "gemsbok", "scimitar");
    public static final float SHY_DISTANCE = 9.0F;
    /** How near a wild one lets a hunter come, in blocks. */
    public static final int WILD_RANGE = 9;
    /** How long it lowers its horns before it charges, how long it goes on after, and how long it catches its breath, in ticks. */
    public static final int WARN_TIME = 40;
    private static final int CHARGE_TIME = 160;
    private static final int REST_TIME = 60;
    public static final float HORNS = 7.0F;
    /** How often it sniffs the ground on a lead, in ticks, and how far it must have gone before it says it again, in blocks. */
    public static final int SNIFF_TIME = 60;
    private static final double MOVED_ON = 5.0;
    private static final int PAW_TIME = 40;
    /** How far off it smells a ripe melon, in blocks. */
    public static final int MELON_RANGE = 10;
    private static final EntityDataAccessor<Boolean> DATA_PAWING = SynchedEntityData.defineId(OryxEntity.class, EntityDataSerializers.BOOLEAN);

    private int pawTicks;
    /** Where it last told somebody about the water. Not saved. */
    @Nullable
    private Vec3 sniffedAt;
    /** How deep it last said the water was, or -1 if it couldn't smell any. Not saved. */
    private int smelled = -1;
    /** How many hunters it has seen off, and melons it has eaten. Not saved. */
    private int sawOff;
    private int melons;
    /** Client side: how far into it it is. */
    private final Ease pawing = new Ease(0.15F);

    public OryxEntity(EntityType<? extends OryxEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.ATTACK_DAMAGE, HORNS)
                .add(Attributes.ATTACK_KNOCKBACK, 1.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void addOwnGoals() {
        super.addOwnGoals();
        goalSelector.addGoal(2, new HornsGoal());
        goalSelector.addGoal(8, new MelonGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PAWING, false);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    /** Which kind of oryx lives where it is: gemsbok on the savanna, scimitar oryx in the badlands and Arabian ones on the sand. */
    public static String kindAt(ServerLevelAccessor level, BlockPos pos) {
        var biome = level.getBiome(pos);
        return biome.is(Dunes.HAS_GEMSBOK) ? "gemsbok" : biome.is(Dunes.HAS_SCIMITAR_ORYX) ? "scimitar" : "arabian";
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        SpawnGroupData herd = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        // Out of an egg any kind may come; a wild herd is of the kind that lives there.
        if (!(spawnType == MobSpawnType.SPAWN_EGG || spawnType == MobSpawnType.DISPENSER)) {
            setCoat(kindAt(level, blockPosition()));
        }
        return herd;
    }

    @Override
    protected TagKey<Item> food() {
        return Dunes.ORYX_FOOD;
    }

    @Override
    protected float shyDistance() {
        return SHY_DISTANCE;
    }

    @Override
    protected boolean fearsCats() {
        return false;
    }

    /** It keeps going in any heat, but not if it can help it: it lies down round noon, not at night. */
    @Override
    protected boolean isRestTime() {
        long time = level().getDayTime() % 24000L;
        return time > 5000L && time < 8000L && !level().isRaining();
    }

    /** It lies down, but it doesn't sleep. */
    @Override
    public void setAsleep(boolean asleep) {
        super.setAsleep(false);
    }

    @Override
    protected boolean canGraze() {
        return onGround() && (super.canGraze() || level().getBlockState(blockPosition().below()).is(BlockTags.SAND));
    }

    // --- Its horns

    /** How many hunters it has seen off. Not saved. */
    public int sawOff() {
        return sawOff;
    }

    /** Whether it's free to face anything down. */
    public boolean standsItsGround() {
        return !isBaby() && !isFleeing() && !isLeashed() && !isPassenger() && !isVehicle() && !isInWater();
    }

    /** How far off it won't have a hunter: near it, or, once it's one of the farm's, near any of the animals. */
    public int hornRange() {
        return isTrusting() ? Math.max(WILD_RANGE, Predators.guardRadius()) : WILD_RANGE;
    }

    /** Whether it'd lower its horns at {@code hunter}: one that's out in the open, awake, and not running already. */
    public boolean facesDown(LivingEntity hunter) {
        return hunter.isAlive() && !hunter.isBaby() && hunter.getType().is(Dunes.ORYX_SEES_OFF)
                && !(hunter instanceof PredatorEntity predator && (predator.isAsleep() || predator.isFleeing()))
                && !(hunter instanceof SmallCatEntity cat && cat.isTrusting())
                && !(hunter instanceof SafariAnimal other && (other.isAsleep() || other.isFleeing() || !other.isWild() || other.isCrouched()));
    }

    /** The nearest hunter that's too near, or null. */
    @Nullable
    public LivingEntity findHunter() {
        int range = hornRange();
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range, 5.0, range),
                        other -> facesDown(other) && distanceToSqr(other) <= (double) range * range && hasLineOfSight(other))
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** It hooks {@code hunter} with its horns, and that's the last of it for the night. */
    public void hook(LivingEntity hunter) {
        blow();
        hunter.hurt(damageSources().mobAttack(this), HORNS);
        hunter.knockback(1.2, getX() - hunter.getX(), getZ() - hunter.getZ());
        playSound(SoundEvents.GOAT_RAM_IMPACT, 1.0F, 0.9F);
        sawOff++;
        if (hunter instanceof PredatorEntity predator) {
            predator.seeOff(position());
        } else if (hunter instanceof SafariAnimal other) {
            other.startle(position(), 200);
            Herding.scare(other, position());
        } else if (hunter instanceof PathfinderMob other) {
            Herding.scare(other, position());
        }
    }

    // --- Water

    /** Whether it's pawing the ground. Works on the client too. */
    public boolean isPawing() {
        return entityData.get(DATA_PAWING);
    }

    /** How far down the water table is under it: under its feet at 0; or -1 if it can't smell it. */
    public int smellsWater() {
        int deepest = Dunes.oryxWaterDepth();
        if (deepest <= 0 || !level().dimensionType().natural()) {
            return -1;
        }
        int down = Math.max(0, blockPosition().getY() - Wells.waterTable(level(), blockPosition()));
        return down <= deepest ? down : -1;
    }

    /** Led by {@code player}, it has a sniff; if there's water down there it paws, and they're told how far. Returns what it smelled. */
    public int sniff(Player player) {
        int down = smellsWater();
        if (sniffedAt != null && down == smelled && position().distanceToSqr(sniffedAt) < MOVED_ON * MOVED_ON) {
            return down;
        }
        sniffedAt = position();
        smelled = down;
        if (down < 0) {
            player.displayClientMessage(Component.translatable("entity.reikosfarming.oryx.no_water", getDisplayName()), true);
        } else {
            pawTicks = PAW_TIME;
            entityData.set(DATA_PAWING, true);
            player.displayClientMessage(Component.translatable("entity.reikosfarming.oryx.water", getDisplayName(), down), true);
        }
        return down;
    }

    // --- Melons

    public int melons() {
        return melons;
    }

    /** The nearest ripe Tsamma Melon within {@value #MELON_RANGE} blocks, or null. */
    @Nullable
    public BlockPos findMelon() {
        BlockPos at = blockPosition();
        return BlockPos.betweenClosedStream(at.offset(-MELON_RANGE, -2, -MELON_RANGE), at.offset(MELON_RANGE, 2, MELON_RANGE))
                .filter(pos -> TsammaVineBlock.isRipe(level().getBlockState(pos))).map(BlockPos::immutable)
                .min(Comparator.comparingDouble(pos -> pos.distSqr(at))).orElse(null);
    }

    /** It eats the melon at {@code pos}, rind and all, and the seeds go where they may. Returns where a new vine comes up, or null. */
    @Nullable
    public BlockPos eatMelon(ServerLevel level, BlockPos pos) {
        BlockState eaten = level.getBlockState(pos);
        if (!TsammaVineBlock.isRipe(eaten)) {
            return null;
        }
        melons++;
        heal(4.0F);
        playSound(SoundEvents.HORSE_EAT, 0.8F, 0.9F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, eaten), pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 12, 0.2, 0.1, 0.2, 0.05);
        TsammaVineBlock.pick(level, pos);
        if (random.nextDouble() >= Dunes.oryxSowChance()) {
            return null;
        }
        BlockState vine = Dunes.TSAMMA_VINE.get().defaultBlockState();
        // Any spot near it where one would live, each as likely as the next: if there is one, the seeds find it.
        BlockPos spot = null;
        int fits = 0;
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-3, -1, -3), pos.offset(3, 1, 3))) {
            if (level.isEmptyBlock(near) && vine.canSurvive(level, near) && random.nextInt(++fits) == 0) {
                spot = near.immutable();
            }
        }
        if (spot != null) {
            level.setBlock(spot, vine, Block.UPDATE_ALL);
            level.playSound(null, spot, SoundEvents.CROP_PLANTED, SoundSource.NEUTRAL, 0.6F, 0.9F);
        }
        return spot;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            pawing.tick(isPawing());
            return;
        }
        if (pawTicks > 0) {
            if (pawTicks % 8 == 0 && level() instanceof ServerLevel level && onGround()) {
                BlockState ground = getBlockStateOn();
                Vec3 hoof = position().add(Vec3.directionFromRotation(0.0F, getYRot()).scale(0.8));
                if (!ground.isAir()) {
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), hoof.x, hoof.y + 0.1, hoof.z, 6, 0.15, 0.05, 0.15, 0.05);
                    playSound(ground.getSoundType(level, getOnPos(), this).getHitSound(), 0.6F, 0.8F);
                }
                level.sendParticles(ParticleTypes.SPLASH, hoof.x, hoof.y + 0.1, hoof.z, 4, 0.15, 0.05, 0.15, 0.05);
            }
            if (--pawTicks == 0) {
                entityData.set(DATA_PAWING, false);
            }
        }
        if ((tickCount + getId()) % SNIFF_TIME == 0 && isTrusting() && !isBaby() && onGround() && getLeashHolder() instanceof Player leader) {
            sniff(leader);
        }
    }

    /** How far it's into pawing the ground, 0 to 1. Client side. */
    public float getPawing(float partialTick) {
        return pawing.at(partialTick);
    }

    // --- The rest

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return Dunes.ORYX_LOW.get();
    }

    @Override
    protected SoundEvent getWarningSound() {
        return Dunes.ORYX_SNORT.get();
    }

    @Override
    protected SoundEvent getAlarmSound() {
        return Dunes.ORYX_SNORT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Dunes.ORYX_SNORT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Dunes.ORYX_LOW.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.1F, 1.0F);
    }

    /** It gets up, turns to face whatever's hunting, and lowers its horns at it; then it runs at it. */
    private final class HornsGoal extends Goal {
        @Nullable
        private LivingEntity hunter;
        private int nextLook;
        private int ticks;
        private boolean done;

        HornsGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !standsItsGround()) {
                return false;
            }
            nextLook = reducedTickDelay(20);
            hunter = findHunter();
            return hunter != null;
        }

        @Override
        public boolean canContinueToUse() {
            double far = hornRange() + 6.0;
            return !done && hunter != null && facesDown(hunter) && standsItsGround() && ticks < WARN_TIME + CHARGE_TIME && distanceToSqr(hunter) <= far * far;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            done = false;
            getNavigation().stop();
            setLying(false);
            setHeadDown(false);
            setWarning(true);
            playSound(Dunes.ORYX_SNORT.get(), 1.4F, getVoicePitch());
        }

        @Override
        public void tick() {
            if (hunter == null) {
                return;
            }
            ticks++;
            getLookControl().setLookAt(hunter, 30.0F, 30.0F);
            if (ticks < WARN_TIME) {
                turnTo(hunter);
                return;
            }
            double reach = getBbWidth() * 0.5 + hunter.getBbWidth() * 0.5 + 1.0;
            if (distanceToSqr(hunter) <= reach * reach) {
                hook(hunter);
                done = true;
            } else if (ticks % 8 == 0) {
                getNavigation().moveTo(hunter, 1.8);
            }
        }

        private void turnTo(Entity at) {
            yBodyRot = net.minecraft.util.Mth.approachDegrees(yBodyRot,
                    (float) (net.minecraft.util.Mth.atan2(at.getZ() - getZ(), at.getX() - getX()) * net.minecraft.util.Mth.RAD_TO_DEG) - 90.0F, 12.0F);
            setYRot(yBodyRot);
        }

        @Override
        public void stop() {
            setWarning(false);
            getNavigation().stop();
            hunter = null;
            nextLook = reducedTickDelay(REST_TIME);
        }
    }

    /** It wanders over to a ripe melon, and eats it. */
    private final class MelonGoal extends Goal {
        private static final int EATING_TIME = 40;

        @Nullable
        private BlockPos melon;
        private int nextLook;
        private int ticks;
        private int eating;

        MelonGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !isAtEase() || isBaby() || isLying() || !(level() instanceof ServerLevel level) || !EventHooks.canEntityGrief(level, OryxEntity.this)) {
                return false;
            }
            nextLook = reducedTickDelay(400 + random.nextInt(400));
            melon = findMelon();
            return melon != null;
        }

        @Override
        public boolean canContinueToUse() {
            return melon != null && isAtEase() && ticks < 400 && TsammaVineBlock.isRipe(level().getBlockState(melon));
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
        public void tick() {
            if (melon == null) {
                return;
            }
            Vec3 there = Vec3.atBottomCenterOf(melon);
            getLookControl().setLookAt(there.x, there.y, there.z);
            if (position().distanceToSqr(there) > 1.7 * 1.7) {
                if (ticks % 20 == 0) {
                    getNavigation().moveTo(getNavigation().createPath(melon, 1), 0.9);
                } else if (getNavigation().isDone()) {
                    closeIn(there);
                }
                ticks++;
                return;
            }
            ticks++;
            getNavigation().stop();
            setHeadDown(true);
            if (++eating >= EATING_TIME && level() instanceof ServerLevel level) {
                eatMelon(level, melon);
                melon = null;
            }
        }

        @Override
        public void stop() {
            setHeadDown(false);
            getNavigation().stop();
            melon = null;
        }
    }
}
