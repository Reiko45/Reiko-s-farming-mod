package io.github.reiko45.reikosfarming.arctic;

import io.github.reiko45.reikosfarming.shore.ShoreAnimal;
import io.github.reiko45.reikosfarming.shore.Shores;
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
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A walrus: a great wrinkled heap of an animal with a brush of a moustache and two long tusks (see {@link ArcticLife}).
 *
 * <ul>
 *   <li>Hungry, it goes down to the bottom of the sea and roots about there with its whiskers for shellfish ({@link DigGoal}). Now
 *       and then ({@code walrusShareChance}) what it digs up floats to the top.</li>
 *   <li>Fed, it hauls itself out by its tusks, as near as it can get to the others, and they all lie about in a heap ({@link HaulOutGoal}).</li>
 *   <li>In the cold sea the blood leaves its skin and it goes pale; lying in the sun it warms through to brown, and then to pink
 *       ({@link #getFlush}).</li>
 *   <li>Bulls ashore square up to each other, tusks out ({@link SparGoal}): all show. But the herd stands by one that's hurt
 *       ({@code walrusesFight}), and it isn't afraid of a bear.</li>
 *   <li>One that's been fed whistles for you if you ask it.</li>
 * </ul>
 */
public class WalrusEntity extends ShoreAnimal {
    private static final EntityDataAccessor<Boolean> DATA_BULL = SynchedEntityData.defineId(WalrusEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(WalrusEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_FLUSH = SynchedEntityData.defineId(WalrusEntity.class, EntityDataSerializers.BYTE);

    /** How long after a meal it's hungry again, in ticks. */
    public static final int HUNGER_TIME = 7000;
    /** How long it swims about before it thinks of hauling out, and how long it lies there (and up to twice as long again), in ticks. */
    public static final int SWIM_TIME = 800;
    public static final int BASK_TIME = 1800;
    /** How long it digs in one place, in ticks. */
    public static final int DIG_TIME = 120;
    /** How far it goes to dig, and how deep, in blocks. */
    public static final int DIG_RANGE = 12;
    public static final int DIG_DEPTH = 24;
    /** How long two bulls square up to each other, and how long it whistles, in ticks. */
    public static final int SPAR_TIME = 100;
    public static final int WHISTLE_TIME = 36;
    /** How long hauling out takes, in ticks. */
    public static final int HAUL_TIME = 30;
    /** How warm its skin is before it's brown, and before it's pink, out of 100. */
    public static final int BROWN = 35;
    public static final int ROSY = 78;

    /** What it's doing. */
    public enum Action {
        NONE, BASKING, DIGGING, SPARRING, HAULING, WHISTLING;

        static Action byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : NONE;
        }
    }

    private boolean trusting;
    /** How much longer it means to lie there, in ticks. */
    private int baskTicks;
    /** Ticks till it's done with what it's doing, or 0 if a goal sees to that. */
    private int actionTime;
    /** The bull it's squaring up to. */
    @Nullable
    private WalrusEntity rival;
    /** It looks for someone to square up to as soon as it can. */
    private boolean eager;
    /** Not saved. */
    private int digs;
    private int haulOuts;
    private int spars;

    /** Client side: how far it has lain down, and ticks since what it's doing changed. */
    private float lie;
    private float oldLie;
    private int shownTicks;
    private Action shown = Action.NONE;

    public WalrusEntity(EntityType<? extends WalrusEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 44.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    /** They haul out on beaches and on the ice, with water close by. */
    public static boolean checkWalrusSpawnRules(EntityType<WalrusEntity> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return Shores.isShore(level, pos) && isBrightEnoughToSpawn(level, pos) && Shores.waterNear(level, pos, 12, 1) != null;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new SurfaceGoal() {
            @Override
            protected boolean noWayUp() {
                return breakThrough();
            }
        });
        goalSelector.addGoal(1, new GoToSeaGoal(1.8) {
            @Override
            protected boolean wanted() {
                return isThreatened();
            }
        });
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.7, true));
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new TemptGoal(this, 1.2, this::isFood, false));
        goalSelector.addGoal(5, new EatCatchGoal());
        goalSelector.addGoal(6, new SparGoal());
        goalSelector.addGoal(7, new DigGoal());
        goalSelector.addGoal(8, new BaskGoal());
        goalSelector.addGoal(9, new HaulOutGoal());
        goalSelector.addGoal(10, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(11, new GoToSeaGoal(1.0) {
            @Override
            protected boolean wanted() {
                return !isBaby() && isHungry() && random.nextInt(20) == 0;
            }
        });
        goalSelector.addGoal(12, new SwimAboutGoal());
        goalSelector.addGoal(13, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(14, new RandomLookAroundGoal(this));
        // The whole herd stands up for one of its own.
        targetSelector.addGoal(0, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() {
                return ArcticLife.walrusesFight() && !isBaby() && super.canUse();
            }
        }.setAlertOthers());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BULL, false);
        builder.define(DATA_ACTION, (byte) 0);
        builder.define(DATA_FLUSH, (byte) 50);
    }

    // --- What it is and what it's doing

    /** Whether it's a bull: bigger, with longer tusks and lumps all over its neck. */
    public boolean isBull() {
        return entityData.get(DATA_BULL);
    }

    public void setBull(boolean bull) {
        entityData.set(DATA_BULL, bull);
    }

    public Action getAction() {
        return Action.byId(entityData.get(DATA_ACTION));
    }

    public void setAction(Action action) {
        entityData.set(DATA_ACTION, (byte) action.ordinal());
        actionTime = 0;
    }

    private void act(Action action, int ticks) {
        setAction(action);
        actionTime = ticks;
    }

    /** How warm its skin is, from 0, white with cold, to 100, pink. */
    public int getFlush() {
        return entityData.get(DATA_FLUSH);
    }

    public void setFlush(int flush) {
        entityData.set(DATA_FLUSH, (byte) Mth.clamp(flush, 0, 100));
    }

    /** The name of its skin's texture. */
    public String coat() {
        return "walrus/" + (isBaby() ? "calf" : getFlush() < BROWN ? "pale" : getFlush() < ROSY ? "brown" : "rosy");
    }

    public boolean isTrusting() {
        return trusting;
    }

    public void setTrusting(boolean trusting) {
        this.trusting = trusting;
        if (trusting) {
            setPersistenceRequired();
        }
    }

    public int digs() {
        return digs;
    }

    public int haulOuts() {
        return haulOuts;
    }

    public int spars() {
        return spars;
    }

    public void setEager(boolean eager) {
        this.eager = eager;
    }

    /** Makes it lie down where it is, for {@code ticks}. */
    public void bask(int ticks) {
        baskTicks = ticks;
    }

    @Override
    protected int hungerTime() {
        return HUNGER_TIME;
    }

    /** It heaves itself along on its flippers. */
    @Override
    protected float landPace() {
        return getTarget() != null ? 0.65F : 0.38F;
    }

    @Override
    protected SoundEvent munchSound() {
        return ArcticLife.WALRUS_MUNCH.get();
    }

    @Override
    protected boolean mayHunt() {
        return false; // it's after shellfish
    }

    /** Only the calves have anything to fear. */
    @Override
    public boolean isThreatened() {
        return isBaby() && super.isThreatened();
    }

    @Override
    public int getMaxAirSupply() {
        return 3600;
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return super.canAttack(target) && !(target instanceof WalrusEntity) && !(isTrusting() && target instanceof Player && target != getLastHurtByMob());
    }

    // --- Under the ice

    /** Out of breath with ice over it, it swims up under it and breaks through. Returns whether it has broken any. */
    private boolean breakThrough() {
        if (!(level() instanceof ServerLevel level)) {
            return false;
        }
        if (ArcticLife.isLidded(this)) {
            return ArcticLife.breakIceOver(level, this) > 0;
        }
        getMoveControl().setWantedPosition(getX(), getY() + 2.0, getZ(), 1.4);
        return false;
    }

    // --- Shellfish

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ArcticLife.WALRUS_FOOD);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isEmpty() && isTrusting() && !isBaby() && getAction() != Action.WHISTLING && getTarget() == null) {
            if (!level().isClientSide()) {
                whistle();
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!isFood(stack)) {
            return super.mobInteract(player, hand);
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction()) {
            if (isTrusting() && getHealth() >= getMaxHealth() && !isHungry()) {
                return InteractionResult.PASS;
            }
            usePlayerItem(player, hand, stack);
            result = InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!level().isClientSide()) {
            playSound(munchSound(), 1.0F, getVoicePitch());
            fed();
            heal(5.0F);
            setTrusting(true);
            setTarget(null);
        }
        return result;
    }

    /** It purses its lips and whistles, as walruses really do. */
    public void whistle() {
        act(Action.WHISTLING, WHISTLE_TIME);
        playSound(ArcticLife.WALRUS_WHISTLE.get(), 1.0F, getVoicePitch());
    }

    /** It has rooted something up at {@code floor}. Now and then ({@code walrusShareChance}) some of it gets away, and floats to the top. */
    public List<ItemStack> digUp(ServerLevel level, BlockPos floor) {
        digs++;
        fed();
        heal(4.0F);
        playSound(munchSound(), 0.8F, getVoicePitch());
        if (random.nextDouble() >= ArcticLife.walrusShareChance()) {
            return List.of();
        }
        List<ItemStack> found = ArcticLife.forage(level, this, ArcticLife.WALRUS_DIG_LOOT);
        for (ItemStack stack : found) {
            net.minecraft.world.entity.item.ItemEntity item = spawnAtLocation(stack, 0.6F);
            if (item != null) {
                item.setExtendedLifetime();
            }
        }
        return found;
    }

    // --- Calves

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        WalrusEntity calf = ArcticLife.WALRUS.get().create(level);
        if (calf != null) {
            calf.setBull(random.nextBoolean());
            calf.setTrusting(true);
        }
        return calf;
    }

    @Override
    public boolean canMate(net.minecraft.world.entity.animal.Animal other) {
        return super.canMate(other) && other instanceof WalrusEntity walrus && walrus.isBull() != isBull();
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        setBull(level.getRandom().nextInt(5) < 2);
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            Action action = getAction();
            shownTicks = action == shown ? shownTicks + 1 : 0;
            shown = action;
            oldLie = lie;
            lie = Mth.clamp(lie + (action == Action.BASKING ? 0.05F : -0.1F), 0.0F, 1.0F);
            return;
        }
        if (actionTime > 0 && --actionTime == 0) {
            setAction(Action.NONE);
        }
        if (tickCount % 40 == 0) {
            // Pale in the water in a couple of minutes, pink in the sun in a few.
            boolean sunny = level().isDay() && !level().isRaining() && level().canSeeSky(blockPosition().above());
            int warmth = isInWater() ? -3 : sunny ? 2 : getFlush() < 60 ? 1 : 0;
            setFlush(getFlush() + warmth);
        }
    }

    /** How far it has lain down, from 0 to 1. */
    public float lie(float partialTick) {
        return Mth.lerp(partialTick, oldLie, lie);
    }

    /** Ticks since it started what it's doing. Client side. */
    public float actionTicks(float partialTick) {
        return shown == getAction() ? shownTicks + partialTick : 0.0F;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hurt = super.doHurtTarget(target);
        if (hurt) {
            act(Action.SPARRING, 12);
            playSound(ArcticLife.TUSK_CLACK.get(), 1.0F, 0.6F);
        }
        return hurt;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(1.2);
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isInWater() ? null : getAction() == Action.BASKING ? ArcticLife.WALRUS_SNORE.get() : ArcticLife.WALRUS_BELLOW.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 300;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ArcticLife.WALRUS_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ArcticLife.WALRUS_HURT.get();
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Bull", isBull());
        tag.putInt("Flush", getFlush());
        tag.putInt("Bask", baskTicks);
        tag.putBoolean("Trusting", trusting);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setBull(tag.getBoolean("Bull"));
        setFlush(tag.contains("Flush") ? tag.getInt("Flush") : 50);
        baskTicks = tag.getInt("Bask");
        trusting = tag.getBoolean("Trusting");
    }

    // --- Goals

    /** Ashore, it lies about in the sun with the rest of the heap. */
    private final class BaskGoal extends Goal {
        BaskGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return baskTicks > 0 && onGround() && !isInWater() && getTarget() == null && getAction() == Action.NONE;
        }

        @Override
        public boolean canContinueToUse() {
            return baskTicks > 0 && !isInWater() && getTarget() == null && (getAction() == Action.BASKING || getAction() == Action.WHISTLING);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            getNavigation().stop();
            setAction(Action.BASKING);
        }

        @Override
        public void tick() {
            baskTicks--;
            if (getAction() == Action.NONE) {
                setAction(Action.BASKING);
            }
        }

        @Override
        public void stop() {
            if (getAction() == Action.BASKING) {
                setAction(Action.NONE);
            }
        }
    }

    /** Swum enough, it hauls itself out by its tusks onto the ice or a beach: next to the others, if any are lying there. */
    private final class HaulOutGoal extends GoAshoreGoal {
        HaulOutGoal() {
            super(1.1);
        }

        @Override
        protected boolean wanted() {
            return swimTicks() >= SWIM_TIME && !(isHungry() && !isBaby()) && getTarget() == null;
        }

        @Nullable
        @Override
        protected Vec3 findPlace() {
            BlockPos from = blockPosition();
            for (WalrusEntity other : level().getEntitiesOfClass(WalrusEntity.class, getBoundingBox().inflate(SHORE_SEARCH, 5.0, SHORE_SEARCH),
                    walrus -> walrus != WalrusEntity.this && walrus.getAction() == Action.BASKING)) {
                from = other.blockPosition();
                break;
            }
            from = from.offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
            BlockPos beach = Shores.nearest(level(), from, SHORE_SEARCH, 4,
                    at -> Shores.isShore(level(), at) && Shores.waterNear(level(), at, 4, 1) != null && isWithinRestriction(at));
            return beach == null ? null : Vec3.atBottomCenterOf(beach);
        }

        @Override
        protected void arrived(Vec3 at) {
            haulOuts++;
            baskTicks = BASK_TIME + random.nextInt(BASK_TIME * 2);
            act(Action.HAULING, HAUL_TIME);
        }
    }

    /** Hungry, it dives to the bottom, ploughs it up with its whiskers and sucks the shellfish out of their shells. */
    private final class DigGoal extends Goal {
        @Nullable
        private BlockPos floor;
        private int ticks;
        private int dug;

        DigGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (isBaby() || !isInWater() || !isHungry() || getAirSupply() < getMaxAirSupply() / 2 || (tickCount + getId()) % 20 > 1) {
                return false;
            }
            floor = findFloor();
            return floor != null;
        }

        /** Something soft at the bottom with two blocks of water over it. */
        @Nullable
        private BlockPos findFloor() {
            for (int tries = 0; tries < 12; tries++) {
                BlockPos.MutableBlockPos at = blockPosition().offset(random.nextInt(DIG_RANGE * 2 + 1) - DIG_RANGE, 0, random.nextInt(DIG_RANGE * 2 + 1) - DIG_RANGE).mutable();
                if (!level().isLoaded(at) || !Shores.isWater(level(), at)) {
                    continue;
                }
                int deep = 0;
                while (deep < DIG_DEPTH && Shores.isWater(level(), at.below())) {
                    at.move(0, -1, 0);
                    deep++;
                }
                if (deep >= 1 && level().getBlockState(at.below()).is(ArcticLife.WALRUS_DIGS)) {
                    return at.immutable();
                }
            }
            return null;
        }

        @Override
        public boolean canContinueToUse() {
            return floor != null && isInWater() && dug < DIG_TIME && ticks < 700 && getAirSupply() > 400 && getTarget() == null;
        }

        @Override
        public void start() {
            ticks = 0;
            dug = 0;
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (floor == null) {
                return;
            }
            ticks++;
            Vec3 to = Vec3.atBottomCenterOf(floor);
            boolean there = position().subtract(to).horizontalDistanceSqr() < 1.0 && getY() - to.y < 0.7;
            if (dug == 0 && !there) {
                getMoveControl().setWantedPosition(to.x, to.y, to.z, 1.3);
                return;
            }
            if (dug++ == 0) {
                setAction(Action.DIGGING);
            }
            setDeltaMovement(getDeltaMovement().multiply(0.6, 0.6, 0.6).add(0.0, -0.02, 0.0));
            if (level() instanceof ServerLevel level) {
                BlockState ground = level.getBlockState(floor.below());
                if (dug % 4 == 0) {
                    Vec3 nose = position().add(Vec3.directionFromRotation(0.0F, getYRot()).scale(1.3));
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), nose.x, floor.getY() + 0.2, nose.z, 10, 0.4, 0.1, 0.4, 0.05);
                    level.sendParticles(ParticleTypes.BUBBLE, nose.x, floor.getY() + 0.3, nose.z, 4, 0.3, 0.1, 0.3, 0.03);
                }
                if (dug % 20 == 10) {
                    playSound(ground.getSoundType(level, floor.below(), WalrusEntity.this).getHitSound(), 0.7F, 0.6F);
                }
                if (dug == DIG_TIME) {
                    digUp(level, floor);
                }
            }
        }

        @Override
        public void stop() {
            floor = null;
            if (getAction() == Action.DIGGING) {
                setAction(Action.NONE);
            }
        }
    }

    /** Two bulls ashore rear up, show each other their tusks and bellow, till one of them has had enough. */
    private final class SparGoal extends Goal {
        private int ticks;
        private int squared;

        SparGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        private boolean couldSpar(WalrusEntity walrus) {
            return walrus.isBull() && !walrus.isBaby() && !walrus.isInWater() && walrus.rival == null && walrus.getTarget() == null && !walrus.isInLove();
        }

        @Override
        public boolean canUse() {
            if (rival != null) {
                return rival.isAlive();
            }
            if (!couldSpar(WalrusEntity.this) || !eager && random.nextInt(reducedTickDelay(2400)) != 0) {
                return false;
            }
            for (WalrusEntity other : level().getEntitiesOfClass(WalrusEntity.class, getBoundingBox().inflate(8.0, 2.0, 8.0),
                    walrus -> walrus != WalrusEntity.this && couldSpar(walrus))) {
                rival = other;
                other.rival = WalrusEntity.this;
                return true;
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return rival != null && rival.isAlive() && rival.rival == WalrusEntity.this && ticks < 400 && squared < SPAR_TIME && getTarget() == null && !isInWater();
        }

        @Override
        public void start() {
            ticks = 0;
            squared = 0;
            eager = false;
            if (getAction() == Action.BASKING) {
                setAction(Action.NONE);
            }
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
            ticks++;
            getLookControl().setLookAt(rival, 30.0F, 30.0F);
            double reach = getBbWidth() + 1.2;
            if (squared == 0 && distanceToSqr(rival) > reach * reach) {
                if (ticks % 10 == 1) {
                    getNavigation().moveTo(rival, 1.0);
                }
                return;
            }
            if (squared++ == 0) {
                getNavigation().stop();
                setAction(Action.SPARRING);
            }
            Vec3 way = rival.position().subtract(position());
            setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F, 6.0F));
            yBodyRot = getYRot();
            boolean leads = getId() < rival.getId();
            if (squared % 40 == (leads ? 5 : 25)) {
                playSound(ArcticLife.WALRUS_BELLOW.get(), 1.4F, 0.8F + random.nextFloat() * 0.2F);
            }
            if (leads && squared % 20 == 15) {
                playSound(ArcticLife.TUSK_CLACK.get(), 1.0F, 0.6F + random.nextFloat() * 0.2F);
            }
            if (squared == SPAR_TIME) {
                spars++;
                if (!leads) { // the loser backs down, and off
                    Vec3 off = position().subtract(way.normalize().scale(4.0));
                    getNavigation().moveTo(off.x, off.y, off.z, 1.0);
                }
            }
        }

        @Override
        public void stop() {
            rival = null;
            if (getAction() == Action.SPARRING) {
                setAction(Action.NONE);
            }
        }
    }
}
