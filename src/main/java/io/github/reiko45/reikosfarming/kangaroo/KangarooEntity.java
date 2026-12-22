package io.github.reiko45.reikosfarming.kangaroo;

import io.github.reiko45.reikosfarming.elk.KeepWithHerdGoal;
import io.github.reiko45.reikosfarming.gamefence.FenceLeapGoal;
import io.github.reiko45.reikosfarming.gamefence.FenceLeaper;
import io.github.reiko45.reikosfarming.marsupial.MarsupialEntity;
import io.github.reiko45.reikosfarming.marsupial.Marsupials;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * A kangaroo. See {@link Kangaroos}.
 *
 * <ul>
 *   <li>It hops: a few easy bounds to somewhere near, great leaps when it bolts, as far as the way ahead of it is clear. To graze it
 *       gets down on all fours and shuffles, propped on its tail.</li>
 *   <li>Kangaroos live in mobs. The first to notice danger thumps the ground with its feet, and the whole mob is off. An ordinary
 *       fence doesn't hold them; a Game Fence does.</li>
 *   <li>Bucks (big, and red if they're red kangaroos) box one another, rearing up and pushing, and nobody's hurt. A buck
 *       that's hurt itself turns and kicks, hard. Does (smaller; a red one's a smoky blue) carry the joeys in their pouches.</li>
 *   <li>In the heat of the day, and at night, it lies about on its side, in the shade if there's any near.</li>
 * </ul>
 */
public class KangarooEntity extends MarsupialEntity {
    private static final EntityDimensions JOEY_DIMENSIONS = EntityDimensions.scalable(0.45F, 0.8F).withEyeHeight(0.68F);
    /** How tall it is lying down. It's no wider, or the game would lift it off the ground to make room as it lay down. */
    private static final float LYING_HEIGHT = 0.7F;
    private static final EntityDataAccessor<Boolean> DATA_FEMALE = SynchedEntityData.defineId(KangarooEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(KangarooEntity.class, EntityDataSerializers.BYTE);

    public static final double SHY_DISTANCE = 12.0;
    /** How far round one that thumps the mob takes fright with it. */
    public static final double MOB_ALARM = 20.0;
    /** How long a hop lasts in the air, in ticks, and how long it's on the ground between hops. */
    public static final int HOP_TIME = 12;
    private static final int GROUND_TIME = 2;
    /** How long a hop is at the least (shorter, and it walks), at its ease, and when it bolts, in blocks. */
    public static final double MIN_HOP = 1.1;
    public static final double EASY_HOP = 2.0;
    public static final double BOLT_HOP = 4.4;
    /** How far a hop carries it for each block a tick it leaves the ground at. */
    private static final double CARRY = 7.4;
    /** How long a bout of boxing lasts, in ticks. */
    public static final int BOUT_TIME = 160;
    /** How long a buck stays angry with whoever hurt it, in ticks. */
    public static final int ANGER_TIME = 120;

    private static final byte EVENT_HOP = 90;
    private static final byte EVENT_KICK = 91;

    /** What it's up to. */
    public enum Action {
        NONE, GRAZING, LOUNGING, BOXING;

        static Action byId(int id) {
            Action[] actions = values();
            return id >= 0 && id < actions.length ? actions[id] : NONE;
        }
    }

    private final FenceLeaper leaper = new FenceLeaper(this);
    private int hopCooldown;
    /** How many hops it's made since it was loaded, for tests. */
    private int hops;
    private int angerTicks;
    private int boutTicks;
    @Nullable
    private KangarooEntity rival;

    // Client side: how far through a hop it is, a kick's ticks left, and how far it has settled down to graze or lie.
    private int hopTicks;
    private int kickTicks;
    private float graze;
    private float grazeO;
    private float lie;
    private float lieO;

    public KangarooEntity(EntityType<? extends KangarooEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 22.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.5)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new HopInGoal(1.6));
        goalSelector.addGoal(2, new KickGoal());
        goalSelector.addGoal(3, new FenceLeapGoal(this, this::fenceLeaper, this::boltingFrom));
        goalSelector.addGoal(4, new BoltGoal(2.0));
        goalSelector.addGoal(5, new BoxGoal());
        goalSelector.addGoal(6, new BreedGoal(this, 1.0));
        goalSelector.addGoal(7, new TemptGoal(this, 1.1, stack -> stack.is(Kangaroos.FOOD), false));
        goalSelector.addGoal(8, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(9, new LoungeGoal());
        goalSelector.addGoal(10, new KeepWithHerdGoal<>(this, KangarooEntity.class, 1.1));
        goalSelector.addGoal(11, new GrazeGoal());
        goalSelector.addGoal(12, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(13, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(14, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FEMALE, false);
        builder.define(DATA_ACTION, (byte) 0);
    }

    // --- What kind of kangaroo it is

    @Override
    public List<String> coatNames() {
        return Kangaroos.COATS;
    }

    @Override
    protected int wildCoat(ServerLevelAccessor level, RandomSource random) {
        if (random.nextInt(Kangaroos.WHITE_CHANCE) == 0) {
            return Kangaroos.WHITE;
        }
        return level.getBiome(blockPosition()).is(Kangaroos.RED_LIVE_IN) ? Kangaroos.RED : Kangaroos.GREY;
    }

    /** Whether it's a doe (or will be). Works on the client too. */
    public boolean isFemale() {
        return entityData.get(DATA_FEMALE);
    }

    public void setFemale(boolean female) {
        entityData.set(DATA_FEMALE, female);
    }

    public Action getAction() {
        return Action.byId(entityData.get(DATA_ACTION));
    }

    public void setAction(Action action) {
        if (action != getAction()) {
            entityData.set(DATA_ACTION, (byte) action.ordinal());
        }
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_ACTION.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Kangaroos.FOOD);
    }

    @Override
    public boolean canCarry() {
        return super.canCarry() && isFemale();
    }

    /** It takes a buck and a doe. */
    @Override
    public boolean canMate(Animal other) {
        return other instanceof KangarooEntity mate && mate.isFemale() != isFemale() && super.canMate(other);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        AgeableMob young = super.getBreedOffspring(level, otherParent);
        if (young instanceof KangarooEntity joey) {
            joey.setFemale(random.nextBoolean());
        }
        return young;
    }

    /** A mob: all of a kind but for a rare white one, led by a buck, some of the does with a joey aboard already. */
    private static final class MobData extends AgeableMobGroupData {
        private final int coat;
        private int count;

        private MobData(int coat) {
            super(false);
            this.coat = coat;
        }
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        RandomSource random = level.getRandom();
        int coat = wildCoat(level, random);
        MobData mob = groupData instanceof MobData data ? data : new MobData(coat);
        setCoat(coat == Kangaroos.WHITE ? coat : mob.coat == Kangaroos.WHITE ? coat : mob.coat);
        // One on its own may be either; the first of a mob's its buck, and most of the rest are does.
        boolean alone = spawnType == MobSpawnType.SPAWN_EGG || spawnType == MobSpawnType.DISPENSER;
        setFemale(alone ? random.nextBoolean() : mob.count > 0 && random.nextInt(4) != 0);
        mob.count++;
        if (isFemale() && spawnType != MobSpawnType.SPAWN_EGG && random.nextInt(3) == 0
                && getType().create(level.getLevel()) instanceof KangarooEntity joey) {
            joey.setCoat(getCoat());
            joey.setFemale(random.nextBoolean());
            joey.setBaby(true);
            joey.moveTo(position());
            carry(joey, 1 + random.nextInt(Math.max(1, Marsupials.pouchTime())), true);
        }
        return super.finalizeSpawn(level, difficulty, spawnType, mob);
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        if (isBaby()) {
            return JOEY_DIMENSIONS;
        }
        EntityDimensions standing = super.getDefaultDimensions(pose).scale(isFemale() ? 0.85F : 1.0F);
        return getAction() != Action.LOUNGING ? standing
                : EntityDimensions.scalable(standing.width(), LYING_HEIGHT).withEyeHeight(LYING_HEIGHT * 0.7F);
    }

    // --- Taking fright

    @Override
    protected double shyDistance() {
        return SHY_DISTANCE;
    }

    /** The first to notice thumps the ground, and the whole mob's off. */
    @Override
    protected void takeFright(LivingEntity threat) {
        thump(threat.position());
    }

    /** Thumps the ground with its feet: every kangaroo within {@value #MOB_ALARM} blocks runs from {@code from}. Returns how many. */
    public int thump(Vec3 from) {
        playSound(Kangaroos.THUMP.get(), 1.4F, isBaby() ? 1.4F : 1.0F);
        if (level() instanceof ServerLevel level) {
            BlockState ground = level.getBlockState(getOnPos());
            if (!ground.isAir()) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), getX(), getY() + 0.1, getZ(), 14, 0.3, 0.05, 0.3, 0.1);
            }
        }
        int count = 0;
        for (KangarooEntity other : level().getEntitiesOfClass(KangarooEntity.class, getBoundingBox().inflate(MOB_ALARM), LivingEntity::isAlive)) {
            if (!other.isPassenger() && other.getTarget() == null && (other == this || !other.isTrusting())) {
                other.endBout();
                other.bolt(from, BOLT_TIME);
                count++;
            }
        }
        return count;
    }

    /** A buck turns on whoever hurt it; a doe or a joey runs. Either way the rest of the mob's away. */
    @Override
    protected void onHurtBy(LivingEntity attacker) {
        endBout();
        if (!isFemale() && !isBaby() && Kangaroos.kick() && canAttack(attacker) && !(attacker instanceof KangarooEntity)) {
            calmDown();
            setTarget(attacker);
            angerTicks = ANGER_TIME;
        }
        thump(attacker.position());
    }

    /** Leaning back on its tail, it kicks with both feet. */
    @Override
    public boolean doHurtTarget(Entity target) {
        level().broadcastEntityEvent(this, EVENT_KICK);
        playSound(Kangaroos.KICK.get(), 1.0F, getVoicePitch());
        return super.doHurtTarget(target);
    }

    // --- Hopping

    /** What it uses to bound over fences. */
    public FenceLeaper fenceLeaper() {
        return leaper;
    }

    public int hops() {
        return hops;
    }

    /**
     * Hops along the path it's on, if there's somewhere to land: as far as the way runs straight and clear, up to a stride's
     * length. Anything shorter than {@value #MIN_HOP} blocks it walks.
     */
    private void tickHopping() {
        if (hopCooldown > 0) {
            hopCooldown--;
        }
        if (hopCooldown > 0 || !onGround() || isInWater() || leaper.isBusy() || getAction() != Action.NONE) {
            return;
        }
        Vec3 landing = landing(isBolting() || isMakingForMother() || getTarget() != null ? BOLT_HOP : EASY_HOP);
        if (landing == null) {
            return;
        }
        double dx = landing.x - getX();
        double dz = landing.z - getZ();
        double length = Math.sqrt(dx * dx + dz * dz);
        double pace = length / CARRY;
        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        setYRot(yaw);
        yBodyRot = yaw;
        // Higher for a longer hop, or to get up onto something.
        double spring = landing.y > getY() + 0.3 ? 0.46 : 0.3 + 0.03 * length;
        setDeltaMovement(dx / length * pace, spring, dz / length * pace);
        setOnGround(false);
        hasImpulse = true;
        hopCooldown = HOP_TIME + GROUND_TIME;
        hops++;
        level().broadcastEntityEvent(this, EVENT_HOP);
        if (hops % 2 == 0) {
            playSound(Kangaroos.HOP.get(), 0.25F, 0.9F + random.nextFloat() * 0.2F);
        }
    }

    /** Where a hop of up to {@code stride} blocks along its path would come down, or null if it had better walk. */
    @Nullable
    private Vec3 landing(double stride) {
        Path path = getNavigation().getPath();
        if (path == null || path.isDone()) {
            return null;
        }
        if (isBaby()) {
            stride *= 0.7;
        }
        Vec3 best = null;
        Vec3 way = null;
        for (int i = path.getNextNodeIndex(); i < path.getNodeCount(); i++) {
            Vec3 at = path.getEntityPosAtNode(this, i);
            Vec3 step = new Vec3(at.x - getX(), 0.0, at.z - getZ());
            double length = step.length();
            if (length > stride || Math.abs(at.y - getY()) > 1.05) {
                break;
            }
            if (length < 0.3) {
                continue;
            }
            Vec3 direction = step.normalize();
            if (way == null) {
                way = direction;
            } else if (way.dot(direction) < 0.93) {
                break;
            }
            best = at;
            if (Math.abs(at.y - getY()) > 0.3) {
                break; // up or down a step: land on it, and look again
            }
        }
        if (best == null || best.subtract(position()).horizontalDistance() < MIN_HOP) {
            return null;
        }
        return best;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        leaper.tick();
        if (angerTicks > 0 && --angerTicks == 0 || getTarget() != null && !getTarget().isAlive()) {
            setTarget(null);
        }
        if (boutTicks > 0) {
            boutTicks--;
            if (rival == null || !rival.isAlive() || rival.rival != this || isBolting()) {
                endBout();
            }
        }
        if (getAction() == Action.LOUNGING && isInWater()) {
            setAction(Action.NONE);
        }
        tickHopping();
    }

    /** It lands springy, and takes no harm from a drop that would hurt anything else. */
    @Override
    protected int calculateFallDamage(float fallDistance, float damageMultiplier) {
        return super.calculateFallDamage(fallDistance - 4.0F, damageMultiplier);
    }

    // --- Boxing

    /** Whether it's a grown buck with nothing better to do. */
    public boolean isUpForBoxing() {
        return !isFemale() && !isBaby() && !isBolting() && !isInLove() && getTarget() == null && boutTicks == 0 && !isInWater()
                && !isLeashed() && !isPassenger() && getAction() != Action.LOUNGING;
    }

    /** Squares up to {@code other}, and it to this one. */
    public void box(KangarooEntity other) {
        rival = other;
        other.rival = this;
        boutTicks = BOUT_TIME;
        other.boutTicks = BOUT_TIME;
    }

    public boolean isBoxing() {
        return boutTicks > 0 && rival != null;
    }

    private void endBout() {
        KangarooEntity other = rival;
        rival = null;
        boutTicks = 0;
        if (getAction() == Action.BOXING) {
            setAction(Action.NONE);
        }
        if (other != null && other.rival == this) {
            other.endBout();
        }
    }

    // --- On the client

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_HOP) {
            hopTicks = HOP_TIME;
        } else if (id == EVENT_KICK) {
            kickTicks = 10;
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (hopTicks > 0) {
                hopTicks--;
            }
            if (kickTicks > 0) {
                kickTicks--;
            }
            grazeO = graze;
            graze = Mth.approach(graze, getAction() == Action.GRAZING || hopTicks == 0 && walkAnimation.speed() > 0.05F && walkAnimation.speed() < 0.5F
                    ? 1.0F : 0.0F, 0.12F);
            lieO = lie;
            lie = Mth.approach(lie, getAction() == Action.LOUNGING ? 1.0F : 0.0F, 0.1F);
        }
    }

    /** Client side: how far through a hop it is, 0 as it leaves the ground to 1 as it lands; -1 on the ground. */
    public float getHop(float partialTick) {
        return hopTicks == 0 ? -1.0F : Mth.clamp((HOP_TIME - hopTicks + partialTick) / HOP_TIME, 0.0F, 1.0F);
    }

    /** Client side: how far through a kick it is, 0 to 1; 0 when it isn't kicking. */
    public float getKick(float partialTick) {
        return kickTicks == 0 ? 0.0F : Mth.sin(Mth.clamp((10 - kickTicks + partialTick) / 10.0F, 0.0F, 1.0F) * Mth.PI);
    }

    /** Client side: how far it's down on all fours, 0 to 1. */
    public float getGraze(float partialTick) {
        return Mth.lerp(partialTick, grazeO, graze);
    }

    /** Client side: how far it's lying down, 0 to 1. */
    public float getLie(float partialTick) {
        return Mth.lerp(partialTick, lieO, lie);
    }

    // --- Sounds: soft clucks and coughs

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return getAction() == Action.LOUNGING ? null : Kangaroos.AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Kangaroos.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Kangaroos.DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (hopCooldown == 0) {
            super.playStepSound(pos, state); // on its hop, its landings have a sound of their own
        }
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Female", isFemale());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setFemale(tag.getBoolean("Female"));
    }

    // --- Goals

    /** Whether it's too hot to be up and about where it is: late in the morning and early in the afternoon. */
    public boolean isHeatOfDay() {
        long time = level().getDayTime() % 24000L;
        return time >= 4000L && time < 8500L && !level().isRaining();
    }

    private boolean isAtEase() {
        return !isBolting() && getTarget() == null && boutTicks == 0 && !isInLove() && onGround() && !isInWater() && !isLeashed() && !isPassenger();
    }

    /** A buck that's been hurt goes for whoever did it, till it's cooled off. */
    private final class KickGoal extends MeleeAttackGoal {
        KickGoal() {
            super(KangarooEntity.this, 1.6, true);
        }

        /** In the air it can't tell the way: it waits till it's landed. */
        @Override
        public boolean canUse() {
            return angerTicks > 0 && onGround() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return angerTicks > 0 && super.canContinueToUse();
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (onGround() || target != null && isWithinMeleeAttackRange(target)) {
                super.tick();
            }
        }
    }

    /** Two bucks square up now and then: up on their toes, face to face, pawing and shoving. */
    private final class BoxGoal extends Goal {
        BoxGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (isBoxing()) {
                return true;
            }
            if ((tickCount + getId()) % 10 != 0 || random.nextInt(Kangaroos.BOUT_CHANCE) != 0 || !isUpForBoxing()) {
                return false;
            }
            level().getEntitiesOfClass(KangarooEntity.class, getBoundingBox().inflate(8.0, 2.0, 8.0),
                            other -> other != KangarooEntity.this && other.isUpForBoxing())
                    .stream().min((a, b) -> Double.compare(distanceToSqr(a), distanceToSqr(b))).ifPresent(KangarooEntity.this::box);
            return isBoxing();
        }

        @Override
        public boolean canContinueToUse() {
            return isBoxing();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (rival == null) {
                return;
            }
            double away = distanceTo(rival);
            getLookControl().setLookAt(rival, 30.0F, 30.0F);
            if (away > 1.7) {
                setAction(Action.NONE);
                getNavigation().moveTo(rival, 1.0);
                return;
            }
            getNavigation().stop();
            setAction(Action.BOXING);
            double dx = rival.getX() - getX();
            double dz = rival.getZ() - getZ();
            float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
            setYRot(Mth.rotLerp(0.3F, getYRot(), yaw));
            yBodyRot = getYRot();
            if (away < 1.15 && onGround()) {
                setDeltaMovement(getDeltaMovement().add(-dx * 0.04, 0.0, -dz * 0.04));
            }
            // They take it in turns: a flurry of paws, and now and then a push with both feet.
            if ((boutTicks + (getId() < rival.getId() ? 0 : 12)) % 24 == 0) {
                if (random.nextInt(3) == 0) {
                    level().broadcastEntityEvent(KangarooEntity.this, EVENT_KICK);
                    playSound(Kangaroos.KICK.get(), 0.5F, 1.1F);
                    rival.push(dx * 0.25, 0.12, dz * 0.25);
                } else {
                    playSound(Kangaroos.BOX.get(), 0.5F, 0.9F + random.nextFloat() * 0.2F);
                }
            }
        }

        @Override
        public void stop() {
            endBout();
            getNavigation().stop();
        }
    }

    /** In the heat of the day, and at night, it finds a bit of shade and lies down on its side, propped on an elbow. */
    private final class LoungeGoal extends Goal {
        private int ticks;
        private int cooldown;

        LoungeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        private boolean isTime() {
            return isHeatOfDay() || level().isNight();
        }

        @Override
        public boolean canUse() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            return isTime() && isAtEase() && random.nextInt(60) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks > 0 && isAtEase() && isTime();
        }

        @Override
        public void start() {
            ticks = 400 + random.nextInt(800);
            BlockPos shade = level().isNight() ? null : findShade();
            if (shade != null) {
                getNavigation().moveTo(getNavigation().createPath(shade, 0), 1.0);
            }
        }

        @Nullable
        private BlockPos findShade() {
            BlockPos at = blockPosition();
            if (!level().canSeeSky(at)) {
                return null;
            }
            BlockPos best = null;
            for (BlockPos pos : BlockPos.betweenClosed(at.offset(-8, -1, -8), at.offset(8, 1, 8))) {
                if ((best == null || pos.distSqr(at) < best.distSqr(at)) && !level().canSeeSky(pos) && level().getBlockState(pos).isAir()
                        && level().getBlockState(pos.below()).is(BlockTags.DIRT)) {
                    best = pos.immutable();
                }
            }
            return best;
        }

        @Override
        public void tick() {
            ticks--;
            if (getNavigation().isDone() && onGround()) {
                setAction(Action.LOUNGING);
            }
        }

        @Override
        public void stop() {
            if (getAction() == Action.LOUNGING) {
                setAction(Action.NONE);
            }
            cooldown = 200;
        }
    }

    /** It gets down on its paws and crops the grass. */
    private final class GrazeGoal extends Goal {
        private int ticks;

        GrazeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return (tickCount + getId()) % 10 == 0 && random.nextInt(12) == 0 && isAtEase() && level().getBlockState(getOnPos()).is(BlockTags.DIRT);
        }

        @Override
        public boolean canContinueToUse() {
            return ticks > 0 && isAtEase();
        }

        @Override
        public void start() {
            ticks = reducedTickDelay(80 + random.nextInt(120));
            getNavigation().stop();
            setAction(Action.GRAZING);
        }

        @Override
        public void tick() {
            ticks--;
        }

        @Override
        public void stop() {
            if (getAction() == Action.GRAZING) {
                setAction(Action.NONE);
            }
        }
    }
}
