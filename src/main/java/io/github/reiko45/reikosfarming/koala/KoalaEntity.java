package io.github.reiko45.reikosfarming.koala;

import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.eucalyptus.EucalyptusTrees;
import io.github.reiko45.reikosfarming.marsupial.MarsupialEntity;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * A koala. See {@link Koalas}.
 *
 * <ul>
 *   <li>It makes for the nearest tree it can climb and lives up there, hugging the trunk: asleep all day, near the top; at night
 *       awake, shifting up and down, munching.</li>
 *   <li>It comes down to go to another tree (once in a night or two), to a sprig someone's holding out, to a mate, and to let a
 *       joey that's old enough off her back. On the ground it waddles about on all fours and climbs back up before long.</li>
 *   <li>Up its tree nothing frightens it. It never lets go but when the tree's cut from under it.</li>
 * </ul>
 */
public class KoalaEntity extends MarsupialEntity {
    private static final EntityDimensions JOEY_DIMENSIONS = EntityDimensions.scalable(0.4F, 0.45F).withEyeHeight(0.33F);
    private static final EntityDataAccessor<Boolean> DATA_CLIMBING = SynchedEntityData.defineId(KoalaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(KoalaEntity.class, EntityDataSerializers.BYTE);

    public static final double SHY_DISTANCE = 6.0;
    /** How long between meals, and how long each takes, in ticks. */
    public static final int MEAL_INTERVAL = 900;
    public static final int MEAL_TIME = 80;
    /** How seldom it takes it into its head to change trees: one chance in this many, every second of the night. */
    public static final int RESTLESS_CHANCE = 700;
    /** How far off it sees a sprig held out to it from up its tree. */
    public static final double SPRIG_SIGHT = 8.0;
    /** How far off somebody walking by is worth turning its head for, holding on to a trunk. */
    public static final double WATCH_DISTANCE = 16.0;
    /** How long it stays down when it's come down for something, in ticks. */
    public static final int DOWN_TIME = 300;

    /** What it's up to. */
    public enum Action {
        NONE, ASLEEP, EATING;

        static Action byId(int id) {
            Action[] actions = values();
            return id >= 0 && id < actions.length ? actions[id] : NONE;
        }
    }

    /** The trunk it's up, and how high above the foot of it its feet mean to be; null when it's on the ground. */
    @Nullable
    private Koalas.Perch perch;
    private double height;
    private boolean comingDown;
    /** The foot of the tree it left last, not to go straight back up. */
    @Nullable
    private BlockPos lastTree;
    private int mealIn = MEAL_INTERVAL / 2;
    private int mealTicks;
    private int stayDown;

    // Client side: how far it has reared up against the trunk.
    private float cling;
    private float clingO;
    // Client side: whether it's on its way up or down the trunk, eased from 0 to 1.
    private float climb;
    private float climbO;

    public KoalaEntity(EntityType<? extends KoalaEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.16)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        // Whatever it's come down for has to wait till it's on the ground: up a trunk, only the tree goal can move it.
        goalSelector.addGoal(1, new HopInGoal(1.3) {
            @Override
            public boolean canUse() {
                return !isClimbing() && super.canUse();
            }
        });
        goalSelector.addGoal(2, new BreedGoal(this, 1.0) {
            @Override
            public boolean canUse() {
                return !isClimbing() && super.canUse();
            }
        });
        goalSelector.addGoal(3, new TemptGoal(this, 1.2, stack -> stack.is(Koalas.FOOD), false) {
            @Override
            public boolean canUse() {
                return !isClimbing() && super.canUse();
            }
        });
        goalSelector.addGoal(4, new TreeGoal());
        goalSelector.addGoal(5, new BoltGoal(1.6));
        goalSelector.addGoal(6, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CLIMBING, false);
        builder.define(DATA_ACTION, (byte) 0);
    }

    // --- What it is and what it's doing

    @Override
    public List<String> coatNames() {
        return Koalas.COATS;
    }

    @Override
    protected int wildCoat(ServerLevelAccessor level, RandomSource random) {
        return random.nextInt(Koalas.PALE_CHANCE) == 0 ? 2 : random.nextInt(3) == 0 ? 1 : 0;
    }

    /** Whether it's holding on to a trunk. Works on the client too. */
    public boolean isClimbing() {
        return entityData.get(DATA_CLIMBING);
    }

    public Action getAction() {
        return Action.byId(entityData.get(DATA_ACTION));
    }

    public void setAction(Action action) {
        if (action != getAction()) {
            entityData.set(DATA_ACTION, (byte) action.ordinal());
        }
    }

    public boolean isAsleep() {
        return getAction() == Action.ASLEEP;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Koalas.FOOD);
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return isBaby() ? JOEY_DIMENSIONS : super.getDefaultDimensions(pose);
    }

    /** It sleeps by day. */
    @Override
    public boolean isRestTime() {
        return level().isDay();
    }

    @Override
    protected double shyDistance() {
        return SHY_DISTANCE;
    }

    /** Up a tree, nothing worries it. */
    @Override
    protected boolean isWary() {
        return super.isWary() && !isClimbing();
    }

    /** The young get on from the ground, or up a trunk as they climb by, but only down here do they get off. */
    @Override
    public boolean canLetOut() {
        return super.canLetOut() && !isClimbing();
    }

    @Override
    public boolean isPushable() {
        return !isClimbing() && super.isPushable();
    }

    /** It drops to the ground like a sack, and gets up again. */
    @Override
    protected int calculateFallDamage(float fallDistance, float damageMultiplier) {
        return super.calculateFallDamage(fallDistance / 2.0F, damageMultiplier);
    }

    // --- Up its tree

    /** The tree it's up, or null. */
    @Nullable
    public Koalas.Perch perch() {
        return isClimbing() ? perch : null;
    }

    /** Puts it up {@code perch}, {@code logs} logs above the foot of it, holding on. */
    public void putUp(Koalas.Perch perch, int logs) {
        this.perch = perch;
        this.height = Mth.clamp(logs, 1, Math.max(1, perch.height() - 1)) + 0.1;
        comingDown = false;
        Vec3 at = holdingOn(perch);
        moveTo(at.x, perch.trunk().getY() + height, at.z, perch.side().getOpposite().toYRot(), 0.0F);
        hold(true);
    }

    /** Where it holds on to {@code perch}, at the height of its foot. */
    private Vec3 holdingOn(Koalas.Perch perch) {
        double reach = 0.5 + getBbWidth() / 2.0 + 0.01;
        return new Vec3(perch.trunk().getX() + 0.5 + perch.side().getStepX() * reach, perch.trunk().getY(),
                perch.trunk().getZ() + 0.5 + perch.side().getStepZ() * reach);
    }

    private void hold(boolean holding) {
        setNoGravity(holding);
        entityData.set(DATA_CLIMBING, holding);
        if (!holding) {
            setAction(Action.NONE);
        }
    }

    /** Whether there's something on the ground worth coming down for. */
    public boolean wantsDown() {
        return isInLove() || isLeashed() || isCarrying() && joeyTicks() == 0 && !isRestTime() || isSprigHeldOut();
    }

    private boolean isSprigHeldOut() {
        Player player = level().getNearestPlayer(getX(), getY(), getZ(), SPRIG_SIGHT + 4.0,
                entity -> entity instanceof Player who && !who.isSpectator() && (isFood(who.getMainHandItem()) || isFood(who.getOffhandItem())));
        return player != null && player.position().subtract(position()).horizontalDistance() < SPRIG_SIGHT;
    }

    /** It has a mouthful of leaves, and may drop a sprig. */
    public void eatLeaves(ServerLevel level) {
        if (random.nextDouble() < Koalas.sprigChance()) {
            spawnAtLocation(new ItemStack(EucalyptusTrees.SPRIG.get()));
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (stayDown > 0) {
            stayDown--;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            clingO = cling;
            cling = Mth.approach(cling, isClimbing() ? 1.0F : 0.0F, 0.12F);
            climbO = climb;
            climb = Mth.approach(climb, isClimbing() && Math.abs(getY() - yo) > 0.01 ? 1.0F : 0.0F, 0.15F);
        }
    }

    /** On a trunk its body stays put, facing it, and only its head turns. */
    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                if (isClimbing()) {
                    yBodyRot = getYRot();
                } else {
                    super.clientTick();
                }
            }
        };
    }

    /** Client side: how far it has reared up against the trunk, 0 to 1. */
    public float getCling(float partialTick) {
        return Mth.lerp(partialTick, clingO, cling);
    }

    /** Client side: 1 while it's going up or down the trunk, 0 holding still, and something between as it starts and stops. */
    public float getClimb(float partialTick) {
        return Mth.lerp(partialTick, climbO, climb);
    }

    // --- Sounds: snores by day; by night grunts, and great bellows

    @Override
    protected SoundEvent getAmbientSound() {
        if (isAsleep()) {
            return Koalas.SNORE.get();
        }
        return !isBaby() && level().isNight() && random.nextInt(3) == 0 ? Koalas.BELLOW.get() : Koalas.AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 500;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Koalas.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Koalas.DEATH.get();
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (isClimbing() && perch != null) {
            tag.put("Tree", NbtUtils.writeBlockPos(perch.trunk()));
            tag.putInt("Side", perch.side().get2DDataValue());
            tag.putInt("TreeHeight", perch.height());
            tag.putDouble("Height", height);
        }
        tag.putInt("MealIn", mealIn);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        BlockPos trunk = NbtUtils.readBlockPos(tag, "Tree").orElse(null);
        perch = trunk == null ? null : new Koalas.Perch(trunk, Direction.from2DDataValue(tag.getInt("Side")), tag.getInt("TreeHeight"));
        height = tag.getDouble("Height");
        hold(perch != null);
        mealIn = tag.getInt("MealIn");
    }

    // --- Goals

    /** Its life: up the nearest tree, and there it stays, till there's something to come down for. */
    private final class TreeGoal extends Goal {
        private int ticks;
        private int cooldown;
        private boolean walking;
        private boolean done;

        TreeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        /** Nothing else has it let go of the trunk. */
        @Override
        public boolean isInterruptable() {
            return walking;
        }

        @Override
        public boolean canUse() {
            if (isClimbing() && perch != null) {
                return true; // loaded, or put up there
            }
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            cooldown = 30;
            if (stayDown > 0 || !onGround() || isInWater() || isPassenger() || wantsDown()) {
                return false;
            }
            perch = findTree();
            return perch != null;
        }

        /** The nearest tree with nobody up it that it can get to; the one it's just left last of all. */
        @Nullable
        private Koalas.Perch findTree() {
            List<Koalas.Perch> perches = new ArrayList<>(Koalas.perchesNear(level(), blockPosition(), Koalas.TREE_SEARCH));
            perches.sort((a, b) -> Boolean.compare(a.trunk().equals(lastTree), b.trunk().equals(lastTree)));
            int tries = 0;
            for (Koalas.Perch found : perches) {
                if (Koalas.isTaken(level(), found.trunk(), KoalaEntity.this)) {
                    continue;
                }
                Path way = WayThere.plan(KoalaEntity.this, found.foot(), 0);
                if (way != null && way.canReach()) {
                    return found;
                }
                if (++tries >= 5) {
                    break;
                }
            }
            return null;
        }

        @Override
        public void start() {
            ticks = 0;
            done = false;
            walking = !isClimbing();
            if (walking) {
                comingDown = false;
                walk();
            }
        }

        @Override
        public boolean canContinueToUse() {
            return !done && perch != null && (!walking || !wantsDown());
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        private void walk() {
            if (perch != null) {
                getNavigation().moveTo(getNavigation().createPath(perch.foot(), 0), isBolting() ? 1.6 : 1.1);
            }
        }

        @Override
        public void stop() {
            hold(false);
            getNavigation().stop();
            perch = null;
            walking = false;
        }

        @Override
        public void tick() {
            if (perch == null) {
                return;
            }
            ticks++;
            if (walking) {
                approach(perch);
            } else {
                climb(perch);
            }
        }

        private void approach(Koalas.Perch tree) {
            Vec3 foot = Vec3.atBottomCenterOf(tree.foot());
            double away = Mth.square(getX() - foot.x) + Mth.square(getZ() - foot.z);
            getLookControl().setLookAt(tree.trunk().getX() + 0.5, getEyeY(), tree.trunk().getZ() + 0.5);
            if (Math.abs(getY() - foot.y) < 0.6 && (away < 0.5 || getNavigation().isDone() && away < 2.0)) {
                // At the foot of it: arms round the trunk, and up.
                getNavigation().stop();
                walking = false;
                ticks = 0;
                chooseHeight(tree);
                mealIn = Math.min(mealIn, MEAL_INTERVAL / 4);
                hold(true);
            } else if (ticks > 500) {
                lastTree = tree.trunk();
                cooldown = 100;
                done = true;
            } else if (ticks % 10 == 0 || getNavigation().isDone()) {
                walk();
            }
        }

        /** By day near the top; at night anywhere up it. */
        private void chooseHeight(Koalas.Perch tree) {
            int top = tree.height() - 1;
            height = (isRestTime() ? top : 1 + random.nextInt(Math.max(1, top))) + 0.1;
        }

        private void climb(Koalas.Perch tree) {
            BlockPos log = new BlockPos(tree.trunk().getX(), Mth.floor(getY() + 0.1), tree.trunk().getZ());
            if (!level().getBlockState(log).is(Koalas.TREES)) {
                done = true; // the tree's been cut from under it: down it comes
                return;
            }
            float yaw = tree.side().getOpposite().toYRot();
            setYRot(yaw);
            yBodyRot = yaw;
            Vec3 at = holdingOn(tree);
            if (!comingDown && (tickCount + getId()) % 20 == 0) {
                boolean restless = !isRestTime() && !isBaby() && random.nextInt(RESTLESS_CHANCE) == 0;
                if (restless || wantsDown()) {
                    comingDown = true;
                    lastTree = restless ? tree.trunk() : null;
                    stayDown = restless ? 0 : DOWN_TIME;
                }
            }
            double goal = comingDown ? tree.trunk().getY() - 1.0 : tree.trunk().getY() + height;
            double rise = Mth.clamp(goal - getY(), -0.06, 0.045);
            boolean moving = Math.abs(goal - getY()) > 0.05;
            if (rise > 0.0 && verticalCollision && !verticalCollisionBelow) {
                height = getY() - tree.trunk().getY(); // leaves over its head: that's high enough
            }
            setDeltaMovement(Mth.clamp(at.x - getX(), -0.1, 0.1), rise, Mth.clamp(at.z - getZ(), -0.1, 0.1));
            if (comingDown) {
                setAction(Action.NONE);
                if (verticalCollisionBelow || getY() <= tree.trunk().getY() + 0.02) {
                    comingDown = false;
                    done = true;
                }
                return;
            }
            if (moving) {
                setAction(Action.NONE);
                if (ticks % 16 == 0) {
                    playStepSound(log, level().getBlockState(log));
                }
                return;
            }
            settled(tree);
        }

        /** Holding on where it means to be: asleep, or having a meal, or shifting to somewhere else on the trunk. */
        private void settled(Koalas.Perch tree) {
            if (isRestTime()) {
                mealTicks = 0;
                setAction(Action.ASLEEP);
                return;
            }
            if (getAction() == Action.ASLEEP) {
                setAction(Action.NONE);
            }
            Player watching = level().getNearestPlayer(KoalaEntity.this, WATCH_DISTANCE);
            if (watching != null) {
                getLookControl().setLookAt(watching, 8.0F, 40.0F);
            }
            if (mealTicks > 0) {
                mealTicks--;
                if (mealTicks % 12 == 0 && level() instanceof ServerLevel level) {
                    playSound(Koalas.MUNCH.get(), 0.5F, getVoicePitch());
                    Vec3 mouth = getEyePosition().add(Vec3.directionFromRotation(0.0F, yBodyRot + 90.0F).scale(0.2));
                    level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(EucalyptusTrees.SPRIG.get())), mouth.x, mouth.y - 0.1,
                            mouth.z, 3, 0.08, 0.05, 0.08, 0.02);
                }
                if (mealTicks == 0 && level() instanceof ServerLevel level) {
                    eatLeaves(level);
                    setAction(Action.NONE);
                    mealIn = MEAL_INTERVAL + random.nextInt(MEAL_INTERVAL);
                }
                return;
            }
            if (--mealIn <= 0) {
                mealTicks = MEAL_TIME;
                setAction(Action.EATING);
            } else if (random.nextInt(400) == 0) {
                chooseHeight(tree);
            }
        }
    }

    @Override
    protected void onHurtBy(LivingEntity attacker) {
        if (!isClimbing()) {
            super.onHurtBy(attacker);
        }
    }
}
