package io.github.reiko45.reikosfarming.beaver;

import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;

/**
 * A beaver: a big, stout, chestnut-brown rodent with small round ears, great orange front teeth, webbed hind feet and a broad,
 * flat, scaly tail. It swims low in the water with just its head showing. See {@link Beavers}.
 *
 * <ul>
 *   <li>It's out from dusk till dawn and sleeps the day away in its family's lodge (out of the world), or curled up on a bank
 *       with none.</li>
 *   <li>At night it works: it takes the next job its lodge has ({@link BeaverLodgeBlockEntity#nextJob}), swims or waddles
 *       there, and builds a dam section or gnaws down a tree. A homeless beaver at night builds a lodge in still water near a
 *       bank, well away from any other.</li>
 *   <li>Hurt, or with a wolf, a bear, an alligator or a dog close by, it smacks its tail on the water and makes off.</li>
 *   <li>It holds its breath for minutes, and breeds on saplings, willow and apples.</li>
 * </ul>
 */
public class BeaverEntity extends Animal {
    /** How long it works at a dam section, and gnaws at a tree, in ticks. */
    public static final int BUILD_TIME = 60;
    public static final int GNAW_TIME = 120;
    /** How long it takes to heap up a lodge, in ticks. */
    public static final int LODGE_TIME = 100;
    /** How far it looks for a spot to build a lodge in. */
    public static final int LODGE_SITE_SEARCH = 10;
    /** How long it tries to get home at dawn before it finds its way in all the same, in ticks, and from how near. */
    private static final int HOMING_TIME = 400;
    private static final int HOMING_REACH = 24;
    private static final byte SLAP_EVENT = 124;

    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(BeaverEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_ASLEEP = SynchedEntityData.defineId(BeaverEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> DATA_WORK = SynchedEntityData.defineId(BeaverEntity.class, EntityDataSerializers.BYTE);

    /** What it's busy with: nothing, gnawing a tree, or building (a dam or a lodge). */
    public enum Work {
        NONE, GNAWING, BUILDING;

        static Work byId(int id) {
            Work[] work = values();
            return id >= 0 && id < work.length ? work[id] : NONE;
        }
    }

    /** A beaver's fur. */
    public enum Coat {
        /** The usual: rich chestnut brown, paler underneath. */
        BROWN("brown"),
        /** Dark, nearly black-brown, as beavers of the far north often are. */
        DARK("dark"),
        /** Rare and pale: a cinnamon blonde. */
        PALE("pale");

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

        static Coat byName(String name) {
            for (Coat coat : values()) {
                if (coat.name.equals(name)) {
                    return coat;
                }
            }
            return BROWN;
        }

        /** A wild beaver's coat: brown mostly, a quarter dark (more where it snows), one in forty pale. */
        public static Coat wild(boolean cold, RandomSource random) {
            int roll = random.nextInt(40);
            return roll == 0 ? PALE : roll < (cold ? 21 : 11) ? DARK : BROWN;
        }

        /** A kit takes after one parent or the other, now and then pale. */
        public static Coat inherit(Coat a, Coat b, RandomSource random) {
            int pales = (a == PALE ? 1 : 0) + (b == PALE ? 1 : 0);
            if (random.nextDouble() < (pales == 2 ? 0.5 : pales == 1 ? 0.15 : 0.02)) {
                return PALE;
            }
            if (a == PALE) {
                return b == PALE ? BROWN : b;
            }
            if (b == PALE) {
                return a;
            }
            return random.nextBoolean() ? a : b;
        }
    }

    /** The lodge (its lower half) it lives in, or null. */
    @Nullable
    private BlockPos home;
    /** How many dam sections it has built, trees it has felled and lodges it has heaped up. Not saved. */
    private int built;
    private int felled;
    private int lodgesBuilt;
    /** Client side: ticks left of a tail slap. */
    private int slapTicks;

    public BeaverEntity(EntityType<? extends BeaverEntity> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FOLLOW_RANGE, 20.0)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 0.8)
                .add(NeoForgeMod.SWIM_SPEED, 1.8);
    }

    /** Beavers come out on the banks of rivers and swamps: on soil, sand or grass, in the light. */
    public static boolean checkBeaverSpawnRules(EntityType<BeaverEntity> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos,
            RandomSource random) {
        BlockState below = level.getBlockState(pos.below());
        return (below.is(BlockTags.ANIMALS_SPAWNABLE_ON) || below.is(BlockTags.SAND) || below.is(BlockTags.DIRT))
                && Animal.isBrightEnoughToSpawn(level, pos);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SlapPanicGoal());
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, LivingEntity.class, 8.0F, 1.2, 1.5,
                entity -> entity.getType().is(Beavers.THREATS)));
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new TemptGoal(this, 1.0, stack -> stack.is(Beavers.FOOD), false));
        goalSelector.addGoal(5, new GoHomeGoal());
        goalSelector.addGoal(6, new WorkGoal());
        goalSelector.addGoal(7, new BuildLodgeGoal());
        goalSelector.addGoal(8, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(9, new RestGoal());
        goalSelector.addGoal(10, new RandomStrollGoal(this, 1.0, 80) {
            @Override
            public boolean canUse() {
                return !isAsleep() && super.canUse();
            }
        });
        goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(12, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, Coat.BROWN.ordinal());
        builder.define(DATA_ASLEEP, false);
        builder.define(DATA_WORK, (byte) 0);
    }

    public Coat getCoat() {
        return Coat.byId(entityData.get(DATA_COAT));
    }

    public void setCoat(Coat coat) {
        entityData.set(DATA_COAT, coat.ordinal());
    }

    public Work getWork() {
        return Work.byId(entityData.get(DATA_WORK));
    }

    public void setWork(Work work) {
        entityData.set(DATA_WORK, (byte) work.ordinal());
    }

    public int built() {
        return built;
    }

    public int felled() {
        return felled;
    }

    public int lodgesBuilt() {
        return lodgesBuilt;
    }

    // --- Where it lives

    @Nullable
    public BlockPos getHome() {
        return home;
    }

    /** Makes it live in the lodge at {@code lodge} (or nowhere), and keep near it. */
    public void setHome(@Nullable BlockPos lodge) {
        home = lodge == null ? null : lodge.immutable();
        if (home != null) {
            setPersistenceRequired();
            if (!isLeashed()) {
                restrictTo(home, Beavers.radius() + 8);
            }
        } else if (!isLeashed()) {
            clearRestriction();
        }
    }

    /** Its family's lodge, if it's loaded and it's still one of the family there. */
    @Nullable
    public BeaverLodgeBlockEntity homeLodge() {
        if (home == null || !level().isLoaded(home) || !(level().getBlockEntity(home) instanceof BeaverLodgeBlockEntity lodge)) {
            return null;
        }
        return lodge.isHomeOf(this) ? lodge : null;
    }

    /** Whether it's out and about: at night. */
    public boolean isOut() {
        return Beavers.isNight(level());
    }

    // --- Asleep

    public boolean isAsleep() {
        return entityData.get(DATA_ASLEEP);
    }

    public void setAsleep(boolean asleep) {
        if (asleep != isAsleep()) {
            entityData.set(DATA_ASLEEP, asleep);
            if (asleep) {
                getNavigation().stop();
            }
        }
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isAsleep();
    }

    // --- In the water

    /** It holds its breath for five minutes. */
    @Override
    public int getMaxAirSupply() {
        return 6000;
    }

    @Override
    public boolean canTrample(BlockState state, BlockPos pos, float fallDistance) {
        return false;
    }

    /** It smacks its tail down on the water (or the ground): a warning. */
    public void slapTail() {
        level().broadcastEntityEvent(this, SLAP_EVENT);
        playSound(Beavers.TAIL_SLAP.get(), 1.2F, getVoicePitch());
        if (level() instanceof ServerLevel level && isInWater()) {
            level.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.4, getZ(), 12, 0.3, 0.1, 0.3, 0.2);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide() && isAlive()) {
            setAsleep(false);
            slapTail();
        }
        return hurt;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            if (slapTicks > 0) {
                slapTicks--;
            }
            return;
        }
        if (isAsleep() && (isOut() || isInWater() || isInLove())) {
            setAsleep(false);
        }
        if (tickCount % 20 == 0) {
            checkHome();
        }
    }

    /** Forgets a lodge that's gone; one of the family nearby keeps it in mind; a grown one with none moves into one with room. */
    private void checkHome() {
        if (home != null && level().isLoaded(home)) {
            BeaverLodgeBlockEntity lodge = homeLodge();
            if (lodge == null) {
                setHome(null);
            } else {
                lodge.saw(this);
            }
        }
        if (home == null && !isBaby() && tickCount % 100 == 0 && level() instanceof ServerLevel level) {
            for (BeaverLodgeBlockEntity lodge : Beavers.lodgesNear(level, blockPosition(), Beavers.LODGE_SEARCH)) {
                if (lodge.isWet() && lodge.hasRoom() && lodge.takeIn(this)) {
                    break;
                }
            }
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == SLAP_EVENT) {
            slapTicks = 10;
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** How far through a tail slap it is, 0 to 1 and back. Client side. */
    public float getSlap(float partialTick) {
        if (slapTicks <= 0) {
            return 0.0F;
        }
        float t = (slapTicks - partialTick) / 10.0F;
        return Mth.sin(t * Mth.PI);
    }

    // --- Breeding and spawning

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Beavers.FOOD);
    }

    /** A kit takes after its parents, and lives in their lodge if there's room. */
    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        BeaverEntity kit = Beavers.ENTITY.get().create(level);
        if (kit != null) {
            Coat other = otherParent instanceof BeaverEntity beaver ? beaver.getCoat() : getCoat();
            kit.setCoat(Coat.inherit(getCoat(), other, random));
            BeaverLodgeBlockEntity lodge = homeLodge();
            if (lodge == null && otherParent instanceof BeaverEntity beaver) {
                lodge = beaver.homeLodge();
            }
            if (lodge != null) {
                lodge.takeIn(kit);
            }
        }
        return kit;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        boolean cold = level.getBiome(blockPosition()).value().coldEnoughToSnow(blockPosition());
        setCoat(Coat.wild(cold, level.getRandom()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() ? null : Beavers.MURMUR.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return Beavers.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Beavers.DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.7F;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", getCoat().getSerializedName());
        if (home != null) {
            tag.put("Lodge", NbtUtils.writeBlockPos(home));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(Coat.byName(tag.getString("Coat")));
        setHome(NbtUtils.readBlockPos(tag, "Lodge").orElse(null));
    }

    // --- Lodge building

    /** A spot within {@value #LODGE_SITE_SEARCH} blocks to build a lodge: still water at the surface, beside a bank. Or null. */
    @Nullable
    public BlockPos findLodgeSite() {
        Level level = level();
        BlockPos at = blockPosition();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-LODGE_SITE_SEARCH, -3, -LODGE_SITE_SEARCH),
                at.offset(LODGE_SITE_SEARCH, 3, LODGE_SITE_SEARCH))) {
            double distance = pos.distSqr(at);
            if (distance >= bestDistance || !Beavers.isLodgeSpot(level, pos)) {
                continue;
            }
            boolean bank = false;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos beside = pos.relative(side);
                if (level.getBlockState(beside).isFaceSturdy(level, beside, side.getOpposite())
                        && !level.getFluidState(beside).is(FluidTags.WATER)) {
                    bank = true;
                    break;
                }
            }
            if (bank) {
                best = pos.immutable();
                bestDistance = distance;
            }
        }
        return best;
    }

    /** It heaps up a lodge at {@code site} and moves in, with any homeless grown beaver nearby. Returns the lodge, or null. */
    @Nullable
    public BeaverLodgeBlockEntity buildLodge(ServerLevel level, BlockPos site) {
        if (!Beavers.isLodgeSpot(level, site)) {
            return null;
        }
        BeaverLodgeBlock.placeAt(level, site);
        if (!(level.getBlockEntity(site) instanceof BeaverLodgeBlockEntity lodge)) {
            return null;
        }
        level.playSound(null, site, Beavers.DAM.get().defaultBlockState().getSoundType().getPlaceSound(),
                net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 0.8F);
        lodge.takeIn(this);
        lodgesBuilt++;
        List<BeaverEntity> mates = level.getEntitiesOfClass(BeaverEntity.class, getBoundingBox().inflate(16.0),
                other -> other != this && !other.isBaby() && other.getHome() == null);
        for (BeaverEntity mate : mates) {
            if (!lodge.takeIn(mate)) {
                break;
            }
        }
        return lodge;
    }

    /** Whether there's a lodge within {@value Beavers#LODGE_SPACING} blocks already. */
    public boolean hasLodgeNear(ServerLevel level) {
        return !Beavers.lodgesNear(level, blockPosition(), Beavers.LODGE_SPACING).isEmpty();
    }

    // --- Goals

    /** Hurt, it slaps its tail and makes off. */
    private final class SlapPanicGoal extends PanicGoal {
        SlapPanicGoal() {
            super(BeaverEntity.this, 1.5);
        }
    }

    /** At dawn it swims home to its lodge and goes in to sleep. */
    private final class GoHomeGoal extends Goal {
        private int tries;

        GoHomeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (isOut() || home == null || isInLove()) {
                return false;
            }
            BeaverLodgeBlockEntity lodge = homeLodge();
            return lodge != null && lodge.canAdmit(BeaverEntity.this);
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void start() {
            tries = 0;
            swim();
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            BeaverLodgeBlockEntity lodge = homeLodge();
            if (lodge == null || home == null) {
                return;
            }
            tries++;
            Vec3 middle = Vec3.atBottomCenterOf(home);
            double flat = Mth.square(getX() - middle.x) + Mth.square(getZ() - middle.z);
            if (flat < 2.6 && Math.abs(getY() - middle.y) < 2.5 || tries > HOMING_TIME && flat < HOMING_REACH * HOMING_REACH) {
                lodge.admit(BeaverEntity.this);
                return;
            }
            if (tries % 20 == 0 || getNavigation().isDone()) {
                swim();
            }
            getLookControl().setLookAt(middle);
        }

        private void swim() {
            if (home != null) {
                getNavigation().moveTo(getNavigation().createPath(home, 1), 1.0);
            }
        }
    }

    /** At night it takes on its lodge's next job, gets there, and builds the dam section or fells the tree. */
    private final class WorkGoal extends Goal {
        @Nullable
        private BeaverLodgeBlockEntity.Job job;
        private int ticks;
        private int working;

        WorkGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isOut() || isBaby() || isInLove() || (tickCount + getId()) % 40 != 0 || !(level() instanceof ServerLevel level)) {
                return false;
            }
            BeaverLodgeBlockEntity lodge = homeLodge();
            if (lodge == null) {
                return false;
            }
            job = lodge.nextJob(level, BeaverEntity.this);
            return job != null;
        }

        @Override
        public boolean canContinueToUse() {
            return job != null && isOut() && ticks < 900;
        }

        @Override
        public void start() {
            ticks = 0;
            working = 0;
            go();
        }

        @Override
        public void stop() {
            BeaverLodgeBlockEntity lodge = homeLodge();
            if (job != null && lodge != null) {
                lodge.release(job);
            }
            job = null;
            setWork(Work.NONE);
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (job == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            BlockPos target = job.target();
            Vec3 middle = Vec3.atCenterOf(target);
            getLookControl().setLookAt(middle);
            double flat = Mth.square(getX() - middle.x) + Mth.square(getZ() - middle.z);
            boolean there = job.type() == BeaverLodgeBlockEntity.JobType.FELL ? flat < 3.3 && Math.abs(getY() - target.getY()) < 2.0
                    : flat < 6.3 && Math.abs(getY() - target.getY()) < 3.0;
            if (!there && working == 0) {
                if (ticks % 20 == 1 || getNavigation().isDone()) {
                    go();
                }
                return;
            }
            getNavigation().stop();
            working++;
            boolean felling = job.type() == BeaverLodgeBlockEntity.JobType.FELL;
            setWork(felling ? Work.GNAWING : Work.BUILDING);
            if (working % 10 == 0) {
                BlockState state = level.getBlockState(felling ? target : target.below());
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, felling ? state : Beavers.DAM.get().defaultBlockState()),
                        middle.x, middle.y - 0.2, middle.z, 4, 0.2, 0.2, 0.2, 0.05);
                playSound(felling ? Beavers.GNAW.get() : Beavers.DAM.get().defaultBlockState().getSoundType().getHitSound(), 0.8F,
                        getVoicePitch());
            }
            if (working >= (felling ? GNAW_TIME : BUILD_TIME)) {
                BeaverLodgeBlockEntity lodge = homeLodge();
                if (lodge != null && lodge.complete(level, job)) {
                    if (felling) {
                        felled++;
                    } else {
                        built++;
                    }
                }
                job = null;
            }
        }

        private void go() {
            if (job != null) {
                getNavigation().moveTo(getNavigation().createPath(job.target(), 1), 1.0);
            }
        }
    }

    /** At night a homeless grown beaver, with no lodge for a long way, heaps one up in still water beside a bank. */
    private final class BuildLodgeGoal extends Goal {
        @Nullable
        private BlockPos site;
        private int ticks;
        private int working;

        BuildLodgeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!Beavers.buildLodges() || !isOut() || isBaby() || home != null || (tickCount + getId()) % 100 != 0
                    || !(level() instanceof ServerLevel level) || hasLodgeNear(level)) {
                return false;
            }
            site = findLodgeSite();
            return site != null;
        }

        @Override
        public boolean canContinueToUse() {
            return site != null && home == null && isOut() && ticks < 1200;
        }

        @Override
        public void start() {
            ticks = 0;
            working = 0;
        }

        @Override
        public void stop() {
            site = null;
            setWork(Work.NONE);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (site == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            Vec3 middle = Vec3.atBottomCenterOf(site);
            double flat = Mth.square(getX() - middle.x) + Mth.square(getZ() - middle.z);
            if (flat > 4.0 && working == 0) {
                if (ticks % 20 == 1 || getNavigation().isDone()) {
                    getNavigation().moveTo(getNavigation().createPath(site, 1), 1.0);
                }
                return;
            }
            getNavigation().stop();
            setWork(Work.BUILDING);
            getLookControl().setLookAt(middle);
            if (++working >= LODGE_TIME) {
                buildLodge(level, site);
                site = null;
            }
        }
    }

    /** By day, with no lodge to go into, it hauls out on a bank and curls up to sleep (never in the water). */
    private final class RestGoal extends Goal {
        @Nullable
        private BlockPos spot;
        private int ticks;

        RestGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (isOut() || isAsleep() || isInLove() || (tickCount + getId()) % 40 != 0) {
                return false;
            }
            BeaverLodgeBlockEntity lodge = homeLodge();
            return lodge == null || !lodge.canAdmit(BeaverEntity.this);
        }

        @Override
        public boolean canContinueToUse() {
            return !isOut() && !isAsleep() && !isInLove() && ticks < 400;
        }

        @Override
        public void start() {
            ticks = 0;
            spot = onGround() && !isInWater() ? null : findBank();
            if (spot != null) {
                getNavigation().moveTo(getNavigation().createPath(spot, 0), 1.0);
            }
        }

        @Override
        public void tick() {
            ticks++;
            if (onGround() && !isInWater() && (spot == null || getNavigation().isDone())) {
                setAsleep(true);
            }
        }

        @Nullable
        private BlockPos findBank() {
            BlockPos at = blockPosition();
            BlockPos best = null;
            double bestDistance = Double.MAX_VALUE;
            for (BlockPos pos : BlockPos.betweenClosed(at.offset(-8, -2, -8), at.offset(8, 3, 8))) {
                double distance = pos.distSqr(at);
                if (distance < bestDistance && level().getBlockState(pos).getCollisionShape(level(), pos).isEmpty()
                        && level().getFluidState(pos).isEmpty() && level().getBlockState(pos.above()).getCollisionShape(level(), pos.above()).isEmpty()
                        && level().getBlockState(pos.below()).isFaceSturdy(level(), pos.below(), Direction.UP)
                        && (!hasRestriction() || isWithinRestriction(pos))) {
                    best = pos.immutable();
                    bestDistance = distance;
                }
            }
            return best;
        }
    }
}
