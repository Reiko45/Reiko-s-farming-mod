package io.github.reiko45.reikosfarming.penguin;

import io.github.reiko45.reikosfarming.shore.ShoreAnimal;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A penguin (see {@link Penguins}).
 *
 * <ul>
 *   <li>It waddles along the shore in single file behind whoever's going somewhere ({@link MarchGoal}), and over snow and ice it flops
 *       onto its belly and toboggans ({@link #isTobogganing}).</li>
 *   <li>By day it goes to sea when it's hungry and chases down fish, quicker in the water than a seal.</li>
 *   <li>At night, or in a snowstorm, the penguins come ashore and huddle up close together ({@link HuddleGoal}); a pair with a
 *       {@link PenguinNestBoxBlock Penguin Nest Box} goes home to it.</li>
 *   <li>A pair lays one egg, and the parents don't leave it: an emperor keeps it on its feet, the others sit on it on a nest of
 *       pebbles. It hatches after {@code penguinBroodTime}, in half the time in a huddle or at the nest box.</li>
 * </ul>
 */
public class PenguinEntity extends ShoreAnimal {
    private static final EntityDataAccessor<Byte> DATA_KIND = SynchedEntityData.defineId(PenguinEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(PenguinEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_BROODING = SynchedEntityData.defineId(PenguinEntity.class, EntityDataSerializers.BOOLEAN);

    /** How long after a meal it's hungry again, in ticks. */
    public static final int HUNGER_TIME = 4800;
    /** How long it swims about before it comes ashore again, in ticks. */
    public static final int SWIM_TIME = 700;
    /** How far apart penguins see each other to march and huddle, in blocks. */
    public static final double COLONY_RANGE = 12.0;
    /** How close together a huddle stands, in blocks, and how many make one. */
    public static final double HUDDLE_RANGE = 1.8;
    public static final int HUDDLE_SIZE = 3;
    /** The longest line they march in. */
    public static final int LINE_LENGTH = 12;

    /** A kind of penguin. */
    public enum Kind {
        /** An emperor penguin: the tallest, with a golden patch at its neck. It keeps its egg on its feet. */
        EMPEROR("emperor", 1.15),
        /** A gentoo penguin: a white flash over its eye and an orange bill. */
        GENTOO("gentoo", 0.9),
        /** An African penguin, of warm beaches: a black band round its breast, and it brays like a donkey. */
        AFRICAN("african", 0.8);

        private final String name;
        private final double size;

        Kind(String name, double size) {
            this.name = name;
            this.size = size;
        }

        public String getSerializedName() {
            return name;
        }

        public double size() {
            return size;
        }

        public static Kind byId(int id) {
            Kind[] kinds = values();
            return id >= 0 && id < kinds.length ? kinds[id] : GENTOO;
        }

        static Kind byName(String name) {
            for (Kind kind : values()) {
                if (kind.name.equals(name)) {
                    return kind;
                }
            }
            return GENTOO;
        }

        /** What lives at {@code pos}: emperors and gentoos in the snow, gentoos on cold coasts, African penguins where it's mild or warm. */
        public static Kind wild(LevelReader level, BlockPos pos, RandomSource random) {
            if (Yaks.climate(level, pos) == Yaks.Climate.COLD) {
                return random.nextInt(5) < 3 ? EMPEROR : GENTOO;
            }
            return level.getBiome(pos).value().getBaseTemperature() < 0.5F ? GENTOO : AFRICAN;
        }
    }

    /** What it's doing: standing or waddling, tobogganing, or huddled up asleep on its feet. */
    public enum Action {
        NONE, TOBOGGANING, HUDDLING;

        static Action byId(int id) {
            Action[] actions = values();
            return id >= 0 && id < actions.length ? actions[id] : NONE;
        }
    }

    /** The colony it comes with: they're all of a kind. */
    private static final class Colony extends AgeableMobGroupData {
        private final Kind kind;

        Colony(Kind kind) {
            super(0.1F);
            this.kind = kind;
        }
    }

    /** The Penguin Nest Box it lives at, or null, and which side of it is its own. */
    @Nullable
    private BlockPos home;
    private int side;
    /** How much longer its egg has to go, in ticks, or 0 with no egg; and what's in it. */
    private int eggTicks;
    private Kind eggKind = Kind.GENTOO;
    /** Who it's walking behind in the line, and who's behind it. Not saved. */
    @Nullable
    private PenguinEntity ahead;
    @Nullable
    private PenguinEntity behind;
    /** Times it's marched, tobogganed and huddled up, and chicks it's hatched. Not saved. */
    private int marches;
    private int slides;
    private int huddles;
    private int hatched;
    /** Client side: how far onto its belly it is. */
    private float prone;
    private float oldProne;

    public PenguinEntity(EntityType<? extends PenguinEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    /** Penguins come up on shores and on the ice and snow. */
    public static boolean checkPenguinSpawnRules(EntityType<PenguinEntity> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos,
            RandomSource random) {
        return Shores.isShore(level, pos) && isBrightEnoughToSpawn(level, pos);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new SurfaceGoal());
        goalSelector.addGoal(1, new GoToSeaGoal(1.8) {
            @Override
            protected boolean wanted() {
                return isThreatened() && !isBrooding();
            }
        });
        goalSelector.addGoal(2, new BroodGoal());
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new TemptGoal(this, 1.1, stack -> stack.is(Shores.FISH), false));
        goalSelector.addGoal(5, new EatCatchGoal());
        goalSelector.addGoal(6, new HuddleGoal());
        goalSelector.addGoal(7, new HuntGoal());
        goalSelector.addGoal(8, new ComeAshoreGoal());
        goalSelector.addGoal(9, new GoToSeaGoal(1.1) {
            @Override
            protected boolean wanted() {
                return !isBaby() && !isBrooding() && !isBedtime() && random.nextInt(isHungry() ? 20 : 120) == 0;
            }
        });
        goalSelector.addGoal(10, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(11, new MarchGoal());
        goalSelector.addGoal(12, new SwimAboutGoal());
        goalSelector.addGoal(13, new RandomStrollGoal(this, 1.0, 80) {
            @Override
            public boolean canUse() {
                return !isInWater() && super.canUse();
            }
        });
        goalSelector.addGoal(14, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(15, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, (byte) Kind.GENTOO.ordinal());
        builder.define(DATA_ACTION, (byte) 0);
        builder.define(DATA_BROODING, false);
    }

    // --- What it is and what it's doing

    public Kind getKind() {
        return Kind.byId(entityData.get(DATA_KIND));
    }

    /** Makes it {@code kind}, and as big as they come. */
    public void setKind(Kind kind) {
        entityData.set(DATA_KIND, (byte) kind.ordinal());
        AttributeInstance scale = getAttribute(Attributes.SCALE);
        if (scale != null) {
            scale.setBaseValue(kind.size());
        }
    }

    public Action getAction() {
        return Action.byId(entityData.get(DATA_ACTION));
    }

    public void setAction(Action action) {
        entityData.set(DATA_ACTION, (byte) action.ordinal());
    }

    public boolean isTobogganing() {
        return getAction() == Action.TOBOGGANING;
    }

    public int marches() {
        return marches;
    }

    public int slides() {
        return slides;
    }

    public int huddles() {
        return huddles;
    }

    public int hatched() {
        return hatched;
    }

    /** Whether it's time to be ashore with the others: at night, or while it's snowing (or raining) on them in the cold. */
    public boolean isBedtime() {
        return level().isNight() || level().isRaining() && Yaks.climate(level(), blockPosition()) == Yaks.Climate.COLD;
    }

    @Override
    protected int hungerTime() {
        return HUNGER_TIME;
    }

    /** It waddles slowly, and slides three times as fast. */
    @Override
    protected float landPace() {
        return isTobogganing() ? 1.35F : 0.5F;
    }

    @Override
    protected SoundEvent munchSound() {
        return Penguins.MUNCH.get();
    }

    @Override
    protected boolean mayHunt() {
        return super.mayHunt() && !isBrooding() && !isBedtime();
    }

    @Override
    public int getMaxAirSupply() {
        return 1800;
    }

    // --- Its nest box

    @Nullable
    public BlockPos getHome() {
        return home;
    }

    public int getSide() {
        return side;
    }

    /** Makes it live at the Penguin Nest Box at {@code box} (or nowhere), on its own side of the way in. */
    public void setHome(@Nullable BlockPos box, int side) {
        home = box == null ? null : box.immutable();
        this.side = side;
        if (home != null) {
            setPersistenceRequired();
            restrictTo(home, Penguins.RANGE);
        } else {
            clearRestriction();
        }
    }

    /** Where it stands at its nest box, or null if it hasn't one. */
    @Nullable
    public Vec3 homeSpot() {
        if (home == null || !level().isLoaded(home)) {
            return null;
        }
        BlockState state = level().getBlockState(home);
        return state.is(Penguins.NEST_BOX.get()) ? PenguinNestBoxBlock.door(home, state, side) : null;
    }

    public boolean isAtHome() {
        Vec3 spot = homeSpot();
        return spot != null && position().distanceToSqr(spot) < 1.2 * 1.2;
    }

    private void checkHome(ServerLevel level) {
        if (home != null && level.isLoaded(home) && !level.getBlockState(home).is(Penguins.NEST_BOX.get())) {
            setHome(null, 0);
        }
        if (home == null && !isBaby() && tickCount % 200 == 0) {
            for (BlockPos box : Shores.blocksNear(level, Penguins.NEST_BOX_POI.getKey(), blockPosition(), Penguins.BOX_SEARCH)) {
                if (Penguins.takeIn(level, box, this)) {
                    break;
                }
            }
        }
    }

    // --- The colony

    /** The other grown penguins on land within {@code range} blocks. */
    public List<PenguinEntity> neighbours(double range) {
        return level().getEntitiesOfClass(PenguinEntity.class, getBoundingBox().inflate(range, 3.0, range),
                other -> other != this && other.isAlive() && !other.isBaby() && !other.isInWater() && other.distanceToSqr(this) <= range * range);
    }

    /** Whether it's standing in a huddle: {@value #HUDDLE_SIZE} or more of them close together, itself among them. */
    public boolean isInHuddle() {
        return neighbours(HUDDLE_RANGE).size() >= HUDDLE_SIZE - 1;
    }

    /** Who it's following in the line, or null. */
    @Nullable
    public PenguinEntity getAhead() {
        return ahead;
    }

    private boolean isLeading() {
        return ahead == null && !isInWater() && !getNavigation().isDone();
    }

    /** Who's at the head of the line it's in: itself, if it isn't following anyone. Null if the line's as long as they get. */
    @Nullable
    private PenguinEntity headOfLine() {
        PenguinEntity head = this;
        for (int i = 0; i < LINE_LENGTH; i++) {
            if (head.ahead == null) {
                return head;
            }
            head = head.ahead;
        }
        return null;
    }

    private void leaveLine() {
        if (ahead != null) {
            if (ahead.behind == this) {
                ahead.behind = null;
            }
            ahead = null;
        }
    }

    // --- Eggs

    /** Whether it has an egg to mind. Works on the client too. */
    public boolean isBrooding() {
        return entityData.get(DATA_BROODING);
    }

    /** How much longer its egg has to go, in ticks (0 with no egg). */
    public int getEggTicks() {
        return eggTicks;
    }

    /** It has an egg to mind: a chick of {@code kind} hatches out of it in {@code ticks}. */
    public void brood(Kind kind, int ticks) {
        eggKind = kind;
        eggTicks = Math.max(1, ticks);
        entityData.set(DATA_BROODING, true);
        setPersistenceRequired();
    }

    /** An egg goes twice as fast kept warm: in a huddle, or at the nest box. */
    public boolean isEggWarm() {
        return isAtHome() || isInHuddle();
    }

    private void broodTick(ServerLevel level) {
        if (tickCount % 20 != 0) {
            return;
        }
        eggTicks -= isEggWarm() ? 40 : 20;
        if (eggTicks <= 0) {
            hatch(level);
        }
    }

    /** Its egg hatches. Returns the chick. */
    @Nullable
    public PenguinEntity hatch(ServerLevel level) {
        eggTicks = 0;
        entityData.set(DATA_BROODING, false);
        PenguinEntity chick = Penguins.ENTITY.get().create(level);
        if (chick == null) {
            return null;
        }
        chick.setKind(eggKind);
        chick.setBaby(true);
        chick.setPersistenceRequired();
        chick.moveTo(getX(), getY(), getZ(), getYRot(), 0.0F);
        level.addFreshEntity(chick);
        level.broadcastEntityEvent(this, (byte) 18); // hearts
        chick.playSound(Penguins.CHICK.get(), 1.0F, 1.0F);
        hatched++;
        return chick;
    }

    /** A pair doesn't have a chick there and then: one of them gets an egg to mind. */
    @Override
    public void spawnChildFromBreeding(ServerLevel level, Animal mate) {
        PenguinEntity minder = isBrooding() && mate instanceof PenguinEntity other ? other : this;
        Kind kind = mate instanceof PenguinEntity other && random.nextBoolean() ? other.getKind() : getKind();
        finalizeSpawnChildFromBreeding(level, mate, null);
        minder.brood(kind, Penguins.broodTime());
    }

    @Override
    public boolean canFallInLove() {
        return super.canFallInLove() && !isBrooding();
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        PenguinEntity chick = Penguins.ENTITY.get().create(level);
        if (chick != null) {
            chick.setKind(otherParent instanceof PenguinEntity other && random.nextBoolean() ? other.getKind() : getKind());
        }
        return chick;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        if (!(groupData instanceof Colony)) {
            groupData = new Colony(Kind.wild(level, blockPosition(), level.getRandom()));
        }
        setKind(((Colony) groupData).kind);
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- A fish from the hand

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Shores.FISH);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        boolean fish = player.getItemInHand(hand).is(Shores.FISH);
        InteractionResult result = super.mobInteract(player, hand);
        if (fish && result.consumesAction() && !level().isClientSide()) {
            fed();
            playSound(munchSound(), 0.8F, getVoicePitch());
        }
        return result;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            oldProne = prone;
            prone = Mth.clamp(prone + (isTobogganing() || isInWater() ? 0.2F : -0.15F), 0.0F, 1.0F);
            if (isTobogganing() && onGround() && random.nextInt(2) == 0) {
                level().addParticle(ParticleTypes.SNOWFLAKE, getRandomX(0.4), getY() + 0.1, getRandomZ(0.4), 0.0, 0.05, 0.0);
            }
            return;
        }
        if (level() instanceof ServerLevel level) {
            if (tickCount % 20 == 0) {
                checkHome(level);
            }
            if (isBrooding()) {
                broodTick(level);
            }
        }
        slideAlong();
    }

    /** With a way to go over snow or ice, it drops on its belly and toboggans; at the end of it (or off the snow) it gets up. */
    private void slideAlong() {
        boolean slippery = onGround() && !isInWater() && Penguins.isSlippery(getBlockStateOn());
        boolean going = !getNavigation().isDone();
        if (isTobogganing()) {
            if (!going || !slippery && onGround()) {
                setAction(Action.NONE);
            }
        } else if (getAction() == Action.NONE && slippery && going && !isBaby() && !isBrooding() && tickCount % 10 == 0
                && getNavigation().getPath() != null
                && getNavigation().getPath().getTarget().distSqr(blockPosition()) > 4.0 * 4.0) {
            setAction(Action.TOBOGGANING);
            slides++;
            playSound(Penguins.SLIDE.get(), 0.7F, getVoicePitch());
        }
    }

    /** How far onto its belly it is, tobogganing or swimming, from 0 (upright) to 1. */
    public float prone(float partialTick) {
        return Mth.lerp(partialTick, oldProne, prone);
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        if (isBaby()) {
            return Penguins.CHICK.get();
        }
        if (isInWater() || getAction() == Action.HUDDLING) {
            return null;
        }
        return getKind() == Kind.EMPEROR ? Penguins.TRUMPET.get() : Penguins.BRAY.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 320;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Penguins.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Penguins.DEATH.get();
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", getKind().getSerializedName());
        if (home != null) {
            tag.put("NestBox", NbtUtils.writeBlockPos(home));
            tag.putInt("Side", side);
        }
        if (isBrooding()) {
            tag.putInt("Egg", eggTicks);
            tag.putString("EggKind", eggKind.getSerializedName());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(Kind.byName(tag.getString("Kind")));
        setHome(NbtUtils.readBlockPos(tag, "NestBox").orElse(null), tag.getInt("Side"));
        eggTicks = tag.getInt("Egg");
        eggKind = Kind.byName(tag.getString("EggKind"));
        entityData.set(DATA_BROODING, eggTicks > 0);
    }

    // --- Goals

    /** With an egg on a nest of pebbles it sits tight, at its nest box if it has one. An emperor's goes about with it, on its feet. */
    private final class BroodGoal extends Goal {
        private int ticks;

        BroodGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isBrooding() && getKind() != Kind.EMPEROR && !isInWater();
        }

        @Override
        public void start() {
            ticks = 0;
            Vec3 spot = homeSpot();
            if (spot != null && !isAtHome()) {
                getNavigation().moveTo(spot.x, spot.y, spot.z, 1.0);
            } else {
                getNavigation().stop();
            }
        }

        @Override
        public void tick() {
            if (++ticks > 300) {
                getNavigation().stop();
            }
        }
    }

    /** At bedtime it comes home to its nest box, or joins the nearest others and stands close in among them till it's over. */
    private final class HuddleGoal extends Goal {
        private int ticks;

        HuddleGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isBedtime() && !isInWater() && !isThreatened() && getCarried().isEmpty();
        }

        @Override
        public void start() {
            ticks = 0;
            huddles++;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (ticks++ % 20 != 0) {
                return;
            }
            Vec3 spot = homeSpot();
            if (spot == null && !isInHuddle()) {
                spot = middleOf(neighbours(COLONY_RANGE));
            }
            if (spot != null && position().distanceToSqr(spot) > 0.8 * 0.8 && ticks < 1200) {
                setAction(Action.NONE);
                if (position().distanceToSqr(spot) < 2.0 * 2.0) {
                    getNavigation().stop();
                    getMoveControl().setWantedPosition(spot.x, spot.y, spot.z, 1.0);
                } else {
                    getNavigation().moveTo(spot.x, spot.y, spot.z, 1.1);
                }
            } else {
                getNavigation().stop();
                setAction(Action.HUDDLING);
            }
        }

        @Nullable
        private Vec3 middleOf(List<PenguinEntity> others) {
            if (others.isEmpty()) {
                return null;
            }
            Vec3 middle = position();
            for (PenguinEntity other : others) {
                middle = middle.add(other.position());
            }
            return middle.scale(1.0 / (others.size() + 1));
        }

        @Override
        public void stop() {
            if (getAction() == Action.HUDDLING) {
                setAction(Action.NONE);
            }
            getNavigation().stop();
        }
    }

    /** Swum enough, or at bedtime, it comes ashore: by its nest box, or by the nearest others, or just the nearest shore. */
    private final class ComeAshoreGoal extends GoAshoreGoal {
        ComeAshoreGoal() {
            super(1.2);
        }

        @Override
        protected boolean wanted() {
            return !isThreatened() && (isBedtime() || isBrooding() || swimTicks() >= SWIM_TIME);
        }

        @Nullable
        @Override
        protected Vec3 findPlace() {
            BlockPos from = home != null ? home : blockPosition().offset(random.nextInt(5) - 2, 0, random.nextInt(5) - 2);
            BlockPos shore = Shores.nearest(level(), from, SHORE_SEARCH, 5,
                    at -> Shores.isShore(level(), at) && Shores.isWatersEdge(level(), at));
            return shore == null ? null : Vec3.atBottomCenterOf(shore);
        }
    }

    /** It falls in behind another that's on its way somewhere, or behind the last in line. */
    private final class MarchGoal extends Goal {
        private int still;

        MarchGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (isBaby() || isInWater() || ahead != null || (tickCount + getId()) % 5 != 0 || random.nextInt(3) == 0) {
                return false;
            }
            PenguinEntity best = null;
            double nearest = Double.MAX_VALUE;
            for (PenguinEntity other : neighbours(8.0)) {
                PenguinEntity head = other.headOfLine();
                double distance = other.distanceToSqr(PenguinEntity.this);
                if (other.behind == null && head != null && head != PenguinEntity.this && head.isLeading() && !head.isBedtime() && distance < nearest) {
                    best = other;
                    nearest = distance;
                }
            }
            if (best == null) {
                return false;
            }
            ahead = best;
            best.behind = PenguinEntity.this;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return ahead != null && ahead.isAlive() && !ahead.isInWater() && !isInWater() && still < 60 && distanceToSqr(ahead) < 14.0 * 14.0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            still = 0;
            marches++;
        }

        @Override
        public void tick() {
            if (ahead == null) {
                return;
            }
            getLookControl().setLookAt(ahead);
            PenguinEntity head = headOfLine();
            still = head != null && head.isLeading() ? 0 : still + 1;
            double gap = distanceToSqr(ahead);
            if (gap < 1.3 * 1.3) {
                getNavigation().stop();
            } else if (tickCount % 5 == 0) {
                getNavigation().moveTo(ahead, gap > 3.0 * 3.0 ? 1.4 : 1.05);
            }
        }

        @Override
        public void stop() {
            leaveLine();
            getNavigation().stop();
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        leaveLine();
        super.remove(reason);
    }
}
