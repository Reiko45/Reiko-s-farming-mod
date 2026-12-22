package io.github.reiko45.reikosfarming.seal;

import io.github.reiko45.reikosfarming.shore.ShoreAnimal;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.EnumSet;
import java.util.UUID;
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
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A seal: sleek and quick in the water, a fat, humping, sleepy lump out of it (see {@link Seals}).
 *
 * <ul>
 *   <li>Hungry, it chases down wild cod and salmon. Fed, it swims about a while, then hauls out onto a Seal Raft, a beach or the
 *       ice ({@link HaulOutGoal}) and basks there, head and tail in the air, for a minute or three.</li>
 *   <li>Give it a raw fish and it claps its flippers, and sometimes ({@code sealGiftChance}) dives and brings you something up
 *       from the bottom ({@link GiftGoal}): once every {@value #GIFT_COOLDOWN} ticks at most.</li>
 *   <li>It makes for the water when a wolf, a dog or a polar bear comes near, and stays in it till they've gone.</li>
 *   <li>Short of breath under the ice, it scrapes a breathing hole up through it ({@code sealBreathingHoles}).</li>
 *   <li>It makes the first Seal Raft it hauls out on its own, if no other seal's.</li>
 * </ul>
 */
public class SealEntity extends ShoreAnimal {
    private static final EntityDataAccessor<Byte> DATA_KIND = SynchedEntityData.defineId(SealEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(SealEntity.class, EntityDataSerializers.BYTE);

    /** How long after a meal it's hungry again, in ticks. */
    public static final int HUNGER_TIME = 6000;
    /** How long it swims about before it thinks of hauling out, in ticks. */
    public static final int SWIM_TIME = 900;
    /** How long it basks, in ticks (and up to twice as long again). */
    public static final int BASK_TIME = 1200;
    /** How long it claps for a fish, in ticks. */
    public static final int CLAP_TIME = 40;
    /** How long it stays under looking for something to bring up, in ticks. */
    public static final int DIVE_TIME = 80;
    /** How long before it may bring another gift, in ticks. */
    public static final int GIFT_COOLDOWN = 6000;

    /** A kind of seal. */
    public enum Kind {
        /** A harbor seal: silver-grey, speckled all over with dark spots and rings. */
        HARBOR("harbor"),
        /** A grey seal: big and dark, blotched, with a long nose. */
        GREY("grey"),
        /** A harp seal, of the pack ice: silvery white with a black face and a black harp across its back. Its pups are pure white. */
        HARP("harp");

        private final String name;

        Kind(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        public static Kind byId(int id) {
            Kind[] kinds = values();
            return id >= 0 && id < kinds.length ? kinds[id] : HARBOR;
        }

        static Kind byName(String name) {
            for (Kind kind : values()) {
                if (kind.name.equals(name)) {
                    return kind;
                }
            }
            return HARBOR;
        }

        /** A wild one's kind: harp seals mostly in the cold, harbor and grey seals everywhere else. */
        public static Kind wild(boolean cold, RandomSource random) {
            int roll = random.nextInt(10);
            if (cold) {
                return roll < 6 ? HARP : roll < 8 ? HARBOR : GREY;
            }
            return roll < 6 ? HARBOR : GREY;
        }
    }

    /** What it's doing: nothing in particular, basking, under on a dive for a gift, or clapping. */
    public enum Action {
        NONE, BASKING, DIVING, CLAPPING;

        static Action byId(int id) {
            Action[] actions = values();
            return id >= 0 && id < actions.length ? actions[id] : NONE;
        }
    }

    /** The Seal Raft it calls its own, or null. */
    @Nullable
    private BlockPos home;
    /** How much longer it means to bask, in ticks. */
    private int baskTicks;
    private int clapTicks;
    /** Who it's fetching a gift for, or null, and when it may next fetch one. */
    @Nullable
    private UUID giftFor;
    private long nextGift = NEVER;
    /** What it has done: hauled out, clapped, brought gifts and scraped holes in the ice. Not saved. */
    private int haulOuts;
    private int gifts;
    private int holes;
    /** Client side: how far into its basking pose it is. */
    private float bask;
    private float oldBask;

    public SealEntity(EntityType<? extends SealEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    /** Seals come up on beaches and on the ice, with water close by. */
    public static boolean checkSealSpawnRules(EntityType<SealEntity> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos,
            RandomSource random) {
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
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new ClapGoal());
        goalSelector.addGoal(4, new GiftGoal());
        goalSelector.addGoal(5, new TemptGoal(this, 1.2, stack -> stack.is(Shores.FISH), false));
        goalSelector.addGoal(6, new EatCatchGoal());
        goalSelector.addGoal(7, new HuntGoal());
        goalSelector.addGoal(8, new BaskGoal());
        goalSelector.addGoal(9, new HaulOutGoal());
        goalSelector.addGoal(10, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(11, new GoToSeaGoal(1.0) {
            @Override
            protected boolean wanted() {
                return !isBaby() && random.nextInt(20) == 0;
            }
        });
        goalSelector.addGoal(12, new SwimAboutGoal());
        goalSelector.addGoal(13, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(14, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, (byte) 0);
        builder.define(DATA_ACTION, (byte) 0);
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

    public int haulOuts() {
        return haulOuts;
    }

    public int gifts() {
        return gifts;
    }

    public int holes() {
        return holes;
    }

    /** Who it's fetching something up from the bottom for, or null. */
    @Nullable
    public UUID getGiftFor() {
        return giftFor;
    }

    @Override
    protected int hungerTime() {
        return HUNGER_TIME;
    }

    /** It humps along on its belly: half the pace of anything with legs. */
    @Override
    protected float landPace() {
        return isThreatened() ? 0.6F : 0.4F;
    }

    @Override
    protected SoundEvent munchSound() {
        return Seals.MUNCH.get();
    }

    @Override
    protected boolean mayEatCarried() {
        return giftFor == null && getCarried().is(Shores.FISH);
    }

    @Override
    public int getMaxAirSupply() {
        return 2400;
    }

    // --- Its raft

    @Nullable
    public BlockPos getHome() {
        return home;
    }

    public void setHome(@Nullable BlockPos raft) {
        home = raft == null ? null : raft.immutable();
        if (home != null) {
            setPersistenceRequired();
            restrictTo(home, Seals.RANGE);
        } else {
            clearRestriction();
        }
    }

    // --- Under the ice

    /** Out of breath with ice over it, it swims up under it and scrapes a hole through to the air. Returns whether it has scraped any off. */
    private boolean breakThrough() {
        if (!(level() instanceof ServerLevel level) || !Seals.breathingHoles() || !EventHooks.canEntityGrief(level, this)) {
            return false;
        }
        BlockPos.MutableBlockPos at = blockPosition().mutable();
        for (int up = 0; up < 16; up++) {
            if (level.getBlockState(at).is(Blocks.ICE)) {
                if (at.getY() - getEyeY() < 1.2) {
                    level.levelEvent(2001, at, net.minecraft.world.level.block.Block.getId(level.getBlockState(at)));
                    level.setBlockAndUpdate(at, Blocks.WATER.defaultBlockState());
                    holes++;
                    return true;
                } else {
                    getMoveControl().setWantedPosition(at.getX() + 0.5, at.getY() - 0.5, at.getZ() + 0.5, 1.4);
                }
                return false;
            }
            if (!Shores.isWater(level, at)) {
                return false; // rock, or packed ice too thick to scrape
            }
            at.move(0, 1, 0);
        }
        return false;
    }

    // --- A fish from the hand

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Shores.FISH);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(Shores.FISH) || isBaby()) {
            return super.mobInteract(player, hand);
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction()) {
            if (getAction() == Action.CLAPPING || giftFor != null) {
                return InteractionResult.PASS; // one thing at a time
            }
            usePlayerItem(player, hand, stack);
            result = InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!level().isClientSide()) {
            playSound(munchSound(), 0.8F, getVoicePitch());
            fed();
            heal(4.0F);
            clapTicks = CLAP_TIME;
            baskTicks = 0;
            if (isGiftReady() && random.nextDouble() < Seals.giftChance()) {
                fetchGiftFor(player);
            }
        }
        return result;
    }

    /** Whether it's long enough since its last gift to bring another. */
    public boolean isGiftReady() {
        return nextGift == NEVER || level().getGameTime() >= nextGift;
    }

    /** It'll dive for something for {@code player}, once it's done clapping. */
    public void fetchGiftFor(Player player) {
        giftFor = player.getUUID();
        nextGift = level().getGameTime() + GIFT_COOLDOWN;
    }

    // --- Pups

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        SealEntity pup = Seals.ENTITY.get().create(level);
        if (pup != null) {
            pup.setKind(otherParent instanceof SealEntity other && random.nextBoolean() ? other.getKind() : getKind());
            pup.setPersistenceRequired();
        }
        return pup;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setKind(Kind.wild(Yaks.climate(level, blockPosition()) == Yaks.Climate.COLD, level.getRandom()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            oldBask = bask;
            bask = Mth.clamp(bask + (getAction() == Action.BASKING ? 0.08F : -0.12F), 0.0F, 1.0F);
            if (getAction() == Action.DIVING && random.nextInt(3) == 0) {
                level().addParticle(ParticleTypes.BUBBLE, getRandomX(0.5), getEyeY(), getRandomZ(0.5), 0.0, 0.1, 0.0);
            }
            return;
        }
        if (home != null && tickCount % 100 == 0 && level().isLoaded(home) && !level().getBlockState(home).is(Seals.RAFT.get())) {
            setHome(null);
        }
    }

    /** How far into its basking pose (head and hind flippers up) it is, from 0 to 1. */
    public float bask(float partialTick) {
        return Mth.lerp(partialTick, oldBask, bask);
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        if (isBaby()) {
            return Seals.PUP.get();
        }
        return getAction() == Action.BASKING ? Seals.GRUNT.get() : isInWater() ? null : Seals.BARK.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Seals.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Seals.DEATH.get();
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", getKind().getSerializedName());
        tag.putInt("Bask", baskTicks);
        if (home != null) {
            tag.put("Raft", NbtUtils.writeBlockPos(home));
        }
        if (giftFor != null) {
            tag.putUUID("GiftFor", giftFor);
        }
        if (nextGift != NEVER) {
            tag.putLong("NextGift", nextGift);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(Kind.byName(tag.getString("Kind")));
        baskTicks = tag.getInt("Bask");
        setHome(NbtUtils.readBlockPos(tag, "Raft").orElse(null));
        giftFor = tag.hasUUID("GiftFor") ? tag.getUUID("GiftFor") : null;
        nextGift = tag.contains("NextGift") ? tag.getLong("NextGift") : NEVER;
    }

    // --- Goals

    /** Makes it lie down to bask where it is, for {@code ticks}. */
    public void bask(int ticks) {
        baskTicks = ticks;
    }

    /** Whether it would sooner be in the water: hungry, with a fish about to chase. */
    private boolean wantsFish() {
        return isHungry() && !isBaby() && findPrey() != null;
    }

    /** Ashore, it lies about in the sun, head and tail up. */
    private final class BaskGoal extends Goal {
        BaskGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return baskTicks > 0 && onGround() && !isInWater();
        }

        @Override
        public boolean canContinueToUse() {
            return baskTicks > 0 && !isInWater();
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
        }

        @Override
        public void stop() {
            if (getAction() == Action.BASKING) {
                setAction(Action.NONE);
            }
        }
    }

    /** Swum enough, it hauls out: onto its Seal Raft, an empty one, or the nearest beach or ice, and settles down to bask. */
    private final class HaulOutGoal extends GoAshoreGoal {
        HaulOutGoal() {
            super(1.1);
        }

        @Override
        protected boolean wanted() {
            return swimTicks() >= SWIM_TIME && !isThreatened() && !wantsFish() && giftFor == null;
        }

        @Nullable
        @Override
        protected Vec3 findPlace() {
            if (level() instanceof ServerLevel level) {
                BlockPos raft = Seals.raftFor(level, SealEntity.this);
                if (raft != null) {
                    return SealRaftBlock.top(raft);
                }
            }
            BlockPos from = blockPosition().offset(random.nextInt(9) - 4, 0, random.nextInt(9) - 4);
            BlockPos beach = Shores.nearest(level(), from, SHORE_SEARCH, 4,
                    at -> Shores.isShore(level(), at) && Shores.isWatersEdge(level(), at) && isWithinRestriction(at));
            return beach == null ? null : Vec3.atBottomCenterOf(beach);
        }

        @Override
        protected void arrived(Vec3 at) {
            haulOuts++;
            baskTicks = BASK_TIME + random.nextInt(BASK_TIME * 2);
            BlockPos raft = BlockPos.containing(at);
            if (home == null && level() instanceof ServerLevel level && level.getBlockState(raft).is(Seals.RAFT.get())
                    && Seals.owner(level, raft) == null) {
                setHome(raft);
            }
        }
    }

    /** Given a fish, it rears up and claps its flippers. */
    private final class ClapGoal extends Goal {
        ClapGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return clapTicks > 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            getNavigation().stop();
            setAction(Action.CLAPPING);
        }

        @Override
        public void tick() {
            if (clapTicks-- % 8 == 0) {
                playSound(Seals.CLAP.get(), 0.7F, getVoicePitch());
            }
        }

        @Override
        public void stop() {
            clapTicks = 0;
            if (getAction() == Action.CLAPPING) {
                setAction(Action.NONE);
            }
        }
    }

    /** It goes down to the water, dives, roots about on the bottom, and brings what it finds to whoever fed it. */
    private final class GiftGoal extends Goal {
        @Nullable
        private BlockPos water;
        private int ticks;
        private int dived;

        GiftGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return giftFor != null;
        }

        @Override
        public boolean isInterruptable() {
            return ticks > 2400;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            dived = 0;
            water = Shores.nearest(level(), blockPosition(), SHORE_SEARCH, 5,
                    at -> Shores.isSurface(level(), at) && Shores.isWater(level(), at.below()));
            if (water == null) {
                water = Shores.waterNear(level(), blockPosition(), SHORE_SEARCH, 1);
            }
        }

        @Override
        public void tick() {
            ticks++;
            if (!getCarried().isEmpty()) {
                bringIt();
                return;
            }
            if (water == null || ticks > 1200) {
                giftFor = null; // nowhere to dive
                return;
            }
            if (!isInWater()) {
                goTo(Vec3.atBottomCenterOf(water).add(0.0, 0.8, 0.0), 1.3);
                return;
            }
            setAction(Action.DIVING);
            dived++;
            BlockPos down = water.below();
            goTo(Vec3.atBottomCenterOf(Shores.isWater(level(), down) ? down : water).add(0.0, 0.1, 0.0), 1.2);
            if (dived >= DIVE_TIME) {
                setAction(Action.NONE);
                if (level() instanceof ServerLevel level) {
                    carry(Seals.gift(level, SealEntity.this));
                }
                if (getCarried().isEmpty()) {
                    giftFor = null;
                }
            }
        }

        private void bringIt() {
            Player player = giftFor == null ? null : level().getPlayerByUUID(giftFor);
            if (player == null) { // a game test's player isn't on the list
                player = level().getNearestPlayer(SealEntity.this, 32.0);
            }
            boolean close = player != null && distanceToSqr(player) < 2.5 * 2.5;
            if (player != null && !close && ticks < 2000) {
                getLookControl().setLookAt(player);
                goTo(player.position(), 1.3);
                return;
            }
            Vec3 to = player != null ? player.position() : position().add(getLookAngle());
            BehaviorUtils.throwItem(SealEntity.this, getCarried(), to);
            carry(ItemStack.EMPTY);
            playSound(Seals.BARK.get(), 0.9F, getVoicePitch());
            gifts++;
            giftFor = null;
            clapTicks = CLAP_TIME;
        }

        /** By a path when it's far, straight at it when it's near. */
        private void goTo(Vec3 to, double speed) {
            if (position().distanceToSqr(to) < 3.0 * 3.0) {
                getNavigation().stop();
                getMoveControl().setWantedPosition(to.x, to.y, to.z, speed);
            } else if (ticks % 20 == 1 || getNavigation().isDone()) {
                if (!getNavigation().moveTo(to.x, to.y, to.z, speed)) {
                    getMoveControl().setWantedPosition(to.x, to.y, to.z, speed);
                }
            }
        }

        @Override
        public void stop() {
            if (getAction() == Action.DIVING) {
                setAction(Action.NONE);
            }
            getNavigation().stop();
        }
    }

    /** Whether another seal's lying at {@code at}. */
    boolean isTaken(Vec3 at) {
        return !level().getEntitiesOfClass(SealEntity.class, new AABB(at, at).inflate(0.5), seal -> seal != this && !seal.isBaby()).isEmpty();
    }
}
