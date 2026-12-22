package io.github.reiko45.reikosfarming.porcupine;

import io.github.reiko45.reikosfarming.badger.Badgers;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.ranch.RangeGame;
import java.util.Comparator;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A porcupine: a round, slow, waddling rodent with a blunt nose, long guard hair and thirty thousand quills down its back and
 * tail. See {@link Porcupines}.
 *
 * <ul>
 *   <li>By day it climbs the nearest tree, hugging the trunk, and dozes up there. At night it comes down, potters about and
 *       gnaws the bark off a wild tree.</li>
 *   <li>It has no need to run: near a dog, a wolf, or a player who doesn't tread softly it stops, bristles, and turns its back.
 *       Whatever hits it or pushes into it then gets a hide full of quills, and an animal that tried it lets it be.</li>
 *   <li>It sheds a quill now and then, and lets you brush some out once a day if you come up to it quietly.</li>
 * </ul>
 */
public class PorcupineEntity extends Animal {
    /** How near a threat must be for it to bristle, in blocks. */
    public static final double BRISTLE_RANGE = 5.0;
    /** How near a player on foot (not crouching) may come. */
    public static final double PLAYER_RANGE = 2.5;
    /** How long it stays bristled after the last of a threat, in ticks. */
    public static final int BRISTLE_TIME = 60;
    /** How much its quills hurt. */
    public static final float QUILL_DAMAGE = 2.0F;
    /** How long it gnaws at a log to get the bark off, in ticks. */
    public static final int GNAW_TIME = 80;
    /** The least time between quills it loses to those it pricks, in ticks. */
    public static final int LOSE_QUILL_TIME = 200;

    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(PorcupineEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_BRISTLED = SynchedEntityData.defineId(PorcupineEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_CLIMBING = SynchedEntityData.defineId(PorcupineEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(PorcupineEntity.class, EntityDataSerializers.BYTE);

    /** What it's up to: nothing much, gnawing bark, or dozing up a tree. */
    public enum Action {
        NONE, GNAWING, DOZING;

        static Action byId(int id) {
            Action[] actions = values();
            return id >= 0 && id < actions.length ? actions[id] : NONE;
        }
    }

    /** A porcupine's coat. */
    public enum Coat {
        /** The usual: near black, with pale-based quills. */
        DARK("dark"),
        /** Brown, with a yellowish wash, as they are out west. */
        BROWN("brown"),
        /** A rare white one. */
        WHITE("white");

        private final String name;

        Coat(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        public static Coat byId(int id) {
            Coat[] coats = values();
            return id >= 0 && id < coats.length ? coats[id] : DARK;
        }

        static Coat byName(String name) {
            for (Coat coat : values()) {
                if (coat.name.equals(name)) {
                    return coat;
                }
            }
            return DARK;
        }

        /** A wild one's coat: dark mostly, brown one in three, white one in sixty. */
        public static Coat wild(RandomSource random) {
            return random.nextInt(60) == 0 ? WHITE : random.nextInt(3) == 0 ? BROWN : DARK;
        }
    }

    /** Ticks till it sheds its next quill, or -1 before it has been set. */
    private int quillTime = -1;
    private int bristleTicks;
    /** When it last lost a quill to something it pricked, as a game time. */
    private long lostQuill = Long.MIN_VALUE;
    /** The night it last gnawed a tree, and how many logs it has gnawed that night. */
    private long gnawNight = Long.MIN_VALUE;
    private int gnawed;
    /** The day it was last brushed. */
    private long brushedDay = Long.MIN_VALUE;
    /** Client side: how far its quills are up, and how far it has tipped up against a trunk, 0 to 1. */
    private float bristle;
    private float bristleO;
    private float climb;
    private float climbO;

    public PorcupineEntity(EntityType<? extends PorcupineEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.17)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        // Fire and the like are the only things it runs from.
        goalSelector.addGoal(1, new PanicGoal(this, 1.5, DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES));
        goalSelector.addGoal(2, new BristleGoal());
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new TemptGoal(this, 1.1, stack -> stack.is(Porcupines.FOOD), false));
        // (Visiting a Salt Lick slots in here, at LickSaltGoal.PRIORITY: it's in the salt_lick_visitors tag.)
        goalSelector.addGoal(5, new ClimbTreeGoal());
        goalSelector.addGoal(6, new GnawBarkGoal());
        goalSelector.addGoal(7, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, Coat.DARK.ordinal());
        builder.define(DATA_BRISTLED, false);
        builder.define(DATA_CLIMBING, false);
        builder.define(DATA_ACTION, (byte) 0);
    }

    public Coat getCoat() {
        return Coat.byId(entityData.get(DATA_COAT));
    }

    public void setCoat(Coat coat) {
        entityData.set(DATA_COAT, coat.ordinal());
    }

    public Action getAction() {
        return Action.byId(entityData.get(DATA_ACTION));
    }

    public void setAction(Action action) {
        entityData.set(DATA_ACTION, (byte) action.ordinal());
    }

    /** Whether it's hugging a tree trunk, off the ground. Works on the client too. */
    public boolean isClimbing() {
        return entityData.get(DATA_CLIMBING);
    }

    // --- Bristling

    /** Whether its quills are up. Works on the client too. */
    public boolean isBristled() {
        return entityData.get(DATA_BRISTLED);
    }

    /** Puts its quills up, for {@value #BRISTLE_TIME} ticks at least. */
    public void bristleUp() {
        if (!isBristled()) {
            entityData.set(DATA_BRISTLED, true);
            playSound(Porcupines.RATTLE.get(), 1.0F, getVoicePitch());
        }
        bristleTicks = BRISTLE_TIME;
    }

    /** Whether {@code entity} makes it bristle: a dog, wolf or bear, or a player running at it or walking right up without food for it. */
    public boolean isThreat(LivingEntity entity) {
        if (entity == this || !entity.isAlive()) {
            return false;
        }
        if (entity instanceof Player player) {
            if (player.isSpectator() || player.isCrouching()) {
                return false;
            }
            if (player.isSprinting()) {
                return true;
            }
            return !player.getMainHandItem().is(Porcupines.FOOD) && !player.getOffhandItem().is(Porcupines.FOOD)
                    && player.distanceToSqr(this) < PLAYER_RANGE * PLAYER_RANGE;
        }
        return entity.getType().is(Porcupines.THREATS) || entity instanceof Mob mob && mob.getTarget() == this;
    }

    /** The nearest thing within {@value #BRISTLE_RANGE} blocks that makes it bristle, or null. */
    @Nullable
    public LivingEntity nearestThreat() {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(BRISTLE_RANGE), this::isThreat).stream()
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /**
     * {@code other} gets its quills: it's hurt and slowed, a quill is left behind, and if it's an animal or a monster that was
     * after the porcupine it thinks better of it. Returns whether it was pricked.
     */
    public boolean prick(LivingEntity other) {
        if (level().isClientSide() || isBaby() || other instanceof PorcupineEntity || !other.isAlive()) {
            return false;
        }
        boolean pricked = other.hurt(damageSources().thorns(this), QUILL_DAMAGE);
        if (pricked) {
            other.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
            if (level() instanceof ServerLevel level) {
                level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Porcupines.QUILL.get())), other.getX(),
                        other.getY(0.5), other.getZ(), 6, 0.2, 0.2, 0.2, 0.05);
            }
            long now = level().getGameTime();
            if (lostQuill == Long.MIN_VALUE || now - lostQuill >= LOSE_QUILL_TIME) {
                lostQuill = now;
                spawnAtLocation(Porcupines.QUILL.get());
            }
        }
        if (other instanceof Mob mob && (mob.getTarget() == this || mob.getLastHurtByMob() == this)) {
            // Once pricked, never again: whatever it was gives up.
            mob.setTarget(null);
            mob.setLastHurtByMob(null);
            mob.getNavigation().stop();
        }
        return pricked;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (!level().isClientSide() && source.getEntity() instanceof LivingEntity attacker && attacker != this) {
            bristleUp();
            if (source.getDirectEntity() == attacker) {
                prick(attacker);
            }
        }
        return hurt;
    }

    /** Whoever pushes into it while its quills are up is pricked. */
    @Override
    protected void doPush(Entity entity) {
        super.doPush(entity);
        if (isBristled() && entity instanceof LivingEntity living && !(entity instanceof Player player && player.getAbilities().invulnerable)
                && isThreat(living)) {
            prick(living);
        }
    }

    // --- Quills

    /** How many ticks till it sheds its next quill. */
    public int getQuillTime() {
        return quillTime;
    }

    /** Sets when it sheds its next quill, in ticks from now. */
    public void setQuillTime(int ticks) {
        quillTime = ticks;
    }

    private int newQuillTime() {
        int time = Porcupines.quillTime();
        return time / 2 + random.nextInt(time + 1);
    }

    /** Whether it has been brushed for quills today. */
    public boolean brushedToday() {
        return brushedDay == Badgers.dayOf(level());
    }

    /** Brushed quietly, it gives up some loose quills once a day; rushed, it gives you them another way. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(AnimalCare.BRUSHES) || isBaby()) {
            return super.mobInteract(player, hand);
        }
        if (level() instanceof ServerLevel level) {
            if (isBristled()) {
                player.displayClientMessage(Component.translatable("entity.reikosfarming.porcupine.bristled", getDisplayName()), true);
                prick(player);
            } else if (brushedToday()) {
                player.displayClientMessage(Component.translatable("entity.reikosfarming.porcupine.brushed", getDisplayName()), true);
            } else {
                brushedDay = Badgers.dayOf(level);
                int quills = 1 + random.nextInt(2) + (RangeGame.saltedToday(this) ? 1 : 0);
                spawnAtLocation(new ItemStack(Porcupines.QUILL.get(), quills));
                playSound(net.minecraft.sounds.SoundEvents.BRUSH_GENERIC, 0.8F, 1.0F);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY(1.0), getZ(), 4, 0.3, 0.2, 0.3, 0.0);
                stack.hurtAndBreak(1, player, getSlotForHand(hand));
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    // --- Bark

    /** How many logs it has gnawed the bark off tonight. */
    public int gnawedTonight() {
        return gnawNight == Porcupines.nightOf(level()) ? gnawed : 0;
    }

    /** It gnaws the bark off the log at {@code pos}. Returns whether there was any. */
    public boolean gnawBark(ServerLevel level, BlockPos pos) {
        if (!Porcupines.gnaw(level, pos)) {
            return false;
        }
        gnawed = gnawedTonight() + 1;
        gnawNight = Porcupines.nightOf(level);
        heal(2.0F);
        return true;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            bristleO = bristle;
            bristle = Mth.approach(bristle, isBristled() ? 1.0F : 0.0F, 0.15F);
            climbO = climb;
            climb = Mth.approach(climb, isClimbing() ? 1.0F : 0.0F, 0.12F);
            return;
        }
        if (bristleTicks > 0 && --bristleTicks == 0) {
            entityData.set(DATA_BRISTLED, false);
        }
        if (isAlive() && !isBaby()) {
            if (quillTime < 0) {
                quillTime = newQuillTime();
            }
            // Porcupines are mad about salt, and do well on it.
            quillTime -= RangeGame.saltedToday(this) ? 2 : 1;
            if (quillTime <= 0) {
                spawnAtLocation(Porcupines.QUILL.get());
                quillTime = newQuillTime();
            }
        }
    }

    /** Client side: how far its quills are up, 0 to 1. */
    public float getBristle(float partialTick) {
        return Mth.lerp(partialTick, bristleO, bristle);
    }

    /** Client side: how far it has tipped up against the trunk it's climbing, 0 to 1. */
    public float getClimb(float partialTick) {
        return Mth.lerp(partialTick, climbO, climb);
    }

    /** Porcupines fall out of trees rather often, and are none the worse for it. */
    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return !isClimbing() && super.isPushable();
    }

    // --- Breeding and spawning

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Porcupines.FOOD);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        PorcupineEntity porcupette = Porcupines.ENTITY.get().create(level);
        if (porcupette != null) {
            porcupette.setCoat(otherParent instanceof PorcupineEntity other && random.nextBoolean() ? other.getCoat() : getCoat());
        }
        return porcupette;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setCoat(Coat.wild(level.getRandom()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return getAction() == Action.DOZING ? null : isBristled() ? Porcupines.RATTLE.get() : Porcupines.MUMBLE.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return Porcupines.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Porcupines.DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.7F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.1F, 1.1F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", getCoat().getSerializedName());
        tag.putInt("QuillTime", quillTime);
        if (gnawNight != Long.MIN_VALUE) {
            tag.putLong("GnawNight", gnawNight);
            tag.putInt("Gnawed", gnawed);
        }
        if (brushedDay != Long.MIN_VALUE) {
            tag.putLong("BrushedDay", brushedDay);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(Coat.byName(tag.getString("Coat")));
        quillTime = tag.contains("QuillTime") ? tag.getInt("QuillTime") : -1;
        gnawNight = tag.contains("GnawNight") ? tag.getLong("GnawNight") : Long.MIN_VALUE;
        gnawed = tag.getInt("Gnawed");
        brushedDay = tag.contains("BrushedDay") ? tag.getLong("BrushedDay") : Long.MIN_VALUE;
        // One saved up a tree lets go, and climbs back up.
        setNoGravity(false);
    }

    // --- Goals

    /** Near a threat it stops where it is, quills up, and keeps its back to it. */
    private final class BristleGoal extends Goal {
        @Nullable
        private LivingEntity threat;

        BristleGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (isClimbing() || isInWater() || (tickCount + getId()) % 4 != 0) {
                return false;
            }
            threat = nearestThreat();
            return threat != null;
        }

        @Override
        public boolean canContinueToUse() {
            return threat != null && isThreat(threat) && distanceToSqr(threat) < (BRISTLE_RANGE + 2.0) * (BRISTLE_RANGE + 2.0);
        }

        @Override
        public void start() {
            getNavigation().stop();
            bristleUp();
        }

        @Override
        public void stop() {
            threat = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (threat == null) {
                return;
            }
            bristleUp();
            double dx = getX() - threat.getX();
            double dz = getZ() - threat.getZ();
            float away = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
            setYRot(Mth.approachDegrees(getYRot(), away, 12.0F));
            yBodyRot = getYRot();
            yHeadRot = getYRot();
        }
    }

    /**
     * By day it goes to the nearest tree with a clear trunk, climbs it hugging the bark, and dozes up there; at dusk it backs
     * down again.
     */
    private final class ClimbTreeGoal extends Goal {
        private enum Phase { WALK, UP, DOZE, DOWN, DONE }

        private Phase phase = Phase.DONE;
        @Nullable
        private Porcupines.Perch perch;
        private double top;
        private int ticks;
        private int cooldown;

        ClimbTreeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            cooldown = 40;
            if (!Porcupines.isBedtime(level()) || !onGround() || isInWater() || isInLove() || isLeashed() || isPassenger()) {
                return false;
            }
            perch = Porcupines.findPerch(level(), blockPosition(), Porcupines.TREE_SEARCH);
            return perch != null;
        }

        @Override
        public boolean canContinueToUse() {
            return phase != Phase.DONE && perch != null;
        }

        @Override
        public void start() {
            phase = Phase.WALK;
            ticks = 0;
            walk();
        }

        @Override
        public void stop() {
            letGo();
            getNavigation().stop();
            phase = Phase.DONE;
            perch = null;
        }

        private void letGo() {
            setNoGravity(false);
            entityData.set(DATA_CLIMBING, false);
            setAction(Action.NONE);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        private void walk() {
            if (perch != null) {
                getNavigation().moveTo(getNavigation().createPath(perch.foot(), 0), 1.1);
            }
        }

        /** Whether the bark it's holding on to is still there, with room beside it. */
        private boolean holds() {
            if (perch == null) {
                return false;
            }
            BlockPos log = new BlockPos(perch.trunk().getX(), Mth.floor(getY() + 0.1), perch.trunk().getZ());
            return level().getBlockState(log).is(BlockTags.LOGS);
        }

        @Override
        public void tick() {
            if (perch == null) {
                return;
            }
            ticks++;
            if (phase == Phase.WALK) {
                Vec3 foot = Vec3.atBottomCenterOf(perch.foot());
                double away = Mth.square(getX() - foot.x) + Mth.square(getZ() - foot.z);
                getLookControl().setLookAt(perch.trunk().getX() + 0.5, getEyeY(), perch.trunk().getZ() + 0.5);
                if (Math.abs(getY() - foot.y) < 0.6 && (away < 0.6 || getNavigation().isDone() && away < 2.6)) {
                    // At the foot of it: arms round the trunk, and up.
                    getNavigation().stop();
                    top = perch.trunk().getY() + Math.min(perch.height(), 2 + random.nextInt(Porcupines.MAX_CLIMB - 1)) + 0.1;
                    phase = Phase.UP;
                    ticks = 0;
                    setNoGravity(true);
                    entityData.set(DATA_CLIMBING, true);
                } else if (ticks > 400 || !Porcupines.isBedtime(level())) {
                    cooldown = 400;
                    phase = Phase.DONE;
                } else if (ticks % 10 == 0 || getNavigation().isDone()) {
                    walk();
                }
                return;
            }
            if (!holds()) {
                // The tree's been cut from under it: down it comes.
                phase = Phase.DONE;
                return;
            }
            float yaw = perch.side().getOpposite().toYRot();
            setYRot(yaw);
            yBodyRot = yaw;
            yHeadRot = yaw;
            double reach = 0.5 + getBbWidth() / 2.0 + 0.02;
            double dx = perch.trunk().getX() + 0.5 + perch.side().getStepX() * reach - getX();
            double dz = perch.trunk().getZ() + 0.5 + perch.side().getStepZ() * reach - getZ();
            double rise = 0.0;
            switch (phase) {
                case UP -> {
                    boolean stuck = verticalCollision && !verticalCollisionBelow;
                    if (getY() >= top || stuck || ticks > 400) {
                        phase = Phase.DOZE;
                        setAction(Action.DOZING);
                    } else {
                        rise = 0.05;
                        if (ticks % 14 == 0) {
                            playStepSound(perch.trunk(), level().getBlockState(perch.trunk()));
                        }
                    }
                }
                case DOZE -> {
                    if (!Porcupines.isBedtime(level()) || isInLove()) {
                        phase = Phase.DOWN;
                        ticks = 0;
                        setAction(Action.NONE);
                    }
                }
                case DOWN -> {
                    rise = -0.07;
                    if (verticalCollisionBelow || getY() <= perch.trunk().getY() + 0.05 || ticks > 400) {
                        phase = Phase.DONE;
                    }
                }
                default -> {
                }
            }
            setDeltaMovement(Mth.clamp(dx, -0.1, 0.1), rise, Mth.clamp(dz, -0.1, 0.1));
        }
    }

    /** At night, a couple of times, it gnaws the bark off the foot of a wild tree nearby. */
    private final class GnawBarkGoal extends Goal {
        @Nullable
        private BlockPos log;
        private int ticks;
        private int gnawing;
        private int nextLook;
        private boolean done;

        GnawBarkGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (nextLook > 0) {
                nextLook--;
                return false;
            }
            nextLook = 100 + random.nextInt(100);
            if (isBaby() || isInLove() || Porcupines.isBedtime(level()) || !Porcupines.gnawsTrees()
                    || gnawedTonight() >= Porcupines.GNAWS_PER_NIGHT || !(level() instanceof ServerLevel level)
                    || !EventHooks.canEntityGrief(level, PorcupineEntity.this)) {
                return false;
            }
            log = Porcupines.findBark(level, blockPosition(), Porcupines.TREE_SEARCH);
            return log != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !done && log != null && ticks < 600 && Porcupines.hasBark(level().getBlockState(log));
        }

        @Override
        public void start() {
            ticks = 0;
            gnawing = 0;
            done = false;
            walk();
        }

        @Override
        public void stop() {
            setAction(Action.NONE);
            getNavigation().stop();
            log = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        private void walk() {
            if (log != null) {
                getNavigation().moveTo(getNavigation().createPath(log, 1), 1.0);
            }
        }

        @Override
        public void tick() {
            if (log == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            Vec3 middle = Vec3.atCenterOf(log);
            getLookControl().setLookAt(middle);
            double away = Mth.square(getX() - middle.x) + Mth.square(getZ() - middle.z);
            if (gnawing == 0 && !(away < 1.7 || getNavigation().isDone() && away < 3.2)) {
                if (ticks % 10 == 0 || getNavigation().isDone()) {
                    walk();
                }
                return;
            }
            if (gnawing == 0) {
                getNavigation().stop();
                setAction(Action.GNAWING);
            }
            gnawing++;
            if (gnawing % 16 == 1) {
                playSound(Porcupines.GNAW.get(), 0.8F, getVoicePitch());
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(log)), Mth.lerp(0.5, getX(), middle.x),
                        getY() + 0.3, Mth.lerp(0.5, getZ(), middle.z), 5, 0.1, 0.1, 0.1, 0.05);
            }
            if (gnawing >= GNAW_TIME) {
                gnawBark(level, log);
                done = true;
            }
        }
    }
}
