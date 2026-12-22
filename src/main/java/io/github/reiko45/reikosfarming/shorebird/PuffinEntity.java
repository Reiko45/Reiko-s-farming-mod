package io.github.reiko45.reikosfarming.shorebird;

import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A puffin (see {@link Shorebirds}): a small upright bird in black and white with a great striped bill.
 *
 * <ul>
 *   <li>It whirs out to sea, dives and flies along under water after sand eels ({@link EelGoal}), and comes home with a row of them
 *       hanging crosswise from its bill. (It never takes real fish.) A puffling that's fed grows faster.</li>
 *   <li>A pair lives in a {@link PuffinBurrowBlock Puffin Burrow}, and rub their bills together outside it ({@link BillGoal}).</li>
 * </ul>
 */
public class PuffinEntity extends ShoreBird {
    /** How many sand eels it can carry. */
    public static final int BILLFUL = 6;
    /** How long it's down catching them, in ticks. */
    public static final int DIVE_TIME = 180;
    /** How much sooner a puffling grows up for each billful, in ticks. */
    public static final int GROWTH = 3000;
    /** How long two of them rub bills, in ticks. */
    public static final int BILL_TIME = 80;

    private static final EntityDataAccessor<Byte> DATA_EELS = SynchedEntityData.defineId(PuffinEntity.class, EntityDataSerializers.BYTE);

    /** A kind of puffin. */
    public enum Kind {
        /** An Atlantic puffin: a white face and front, and a bill striped blue, yellow and red. */
        ATLANTIC("atlantic"),
        /** A tufted puffin: black all over but its face, with long golden plumes. */
        TUFTED("tufted");

        private final String name;

        Kind(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        public static Kind byName(String name) {
            return name.equals("tufted") ? TUFTED : ATLANTIC;
        }
    }

    /** What it's doing: nothing in particular, flying under water, or rubbing bills. */
    public enum Action {
        NONE, SWIMMING, BILLING
    }

    @Nullable
    private PuffinEntity mate;
    /** Not saved. */
    private int catches;
    private int billings;

    public PuffinEntity(EntityType<? extends PuffinEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FlyGoal());
        goalSelector.addGoal(1, new BreedGoal(this, 1.0));
        goalSelector.addGoal(2, new TemptGoal(this, 1.2, this::isFood, false));
        goalSelector.addGoal(3, new BringHomeGoal());
        goalSelector.addGoal(4, new EelGoal());
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(6, new BillGoal());
        goalSelector.addGoal(7, new RoamGoal(1100) {
            @Nullable
            @Override
            protected Vec3 homeSpot() {
                return doorstep();
            }
        });
        goalSelector.addGoal(8, new PaddleGoal());
        goalSelector.addGoal(9, new RandomStrollGoal(this, 0.8, 100));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_EELS, (byte) 0);
    }

    public Kind getKind() {
        return kindId() == 1 ? Kind.TUFTED : Kind.ATLANTIC;
    }

    public void setKind(Kind kind) {
        setKindId(kind.ordinal());
    }

    public Action getAction() {
        int action = actionId();
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    /** How many sand eels it has in its bill. Works on the client too. */
    public int getEels() {
        return entityData.get(DATA_EELS);
    }

    public void setEels(int eels) {
        entityData.set(DATA_EELS, (byte) Mth.clamp(eels, 0, BILLFUL));
    }

    @Override
    protected int hungerTime() {
        return 3000;
    }

    @Override
    protected double flushRadius() {
        return 3.5;
    }

    @Override
    protected double cruise() {
        return 0.42;
    }

    @Override
    protected SoundEvent call() {
        return Shorebirds.PUFFIN_GROWL.get();
    }

    public int catches() {
        return catches;
    }

    public int billings() {
        return billings;
    }

    /** Where it stands outside its burrow, or null if it has none. */
    @Nullable
    private Vec3 doorstep() {
        BlockPos home = getHome();
        return home != null && level().getBlockState(home).is(Shorebirds.BURROW.get()) ? PuffinBurrowBlock.door(home, level().getBlockState(home), getId() % 2) : null;
    }

    @Override
    protected void checkHome(ServerLevel level) {
        BlockPos home = getHome();
        if (home != null && level.isLoaded(home) && !level.getBlockState(home).is(Shorebirds.BURROW.get())) {
            setHome(null);
        }
        if (getHome() == null && !isBaby()) {
            for (BlockPos burrow : Shores.blocksNear(level, Shorebirds.BURROW_POI.getKey(), blockPosition(), RANGE)) {
                if (PuffinBurrowBlock.takeIn(level, burrow, this)) {
                    break;
                }
            }
        }
    }

    /** It has what it caught: a puffling close by gets it, else it eats it itself. Returns whether it went to a puffling. */
    public boolean shareEels() {
        setEels(0);
        for (PuffinEntity puffling : level().getEntitiesOfClass(PuffinEntity.class, getBoundingBox().inflate(6.0), PuffinEntity::isBaby)) {
            puffling.ageUp(GROWTH / 20, true);
            puffling.playSound(Shorebirds.CHICK.get(), 0.8F, 1.0F);
            fed();
            return true;
        }
        fed();
        heal(2.0F);
        return false;
    }

    // --- Hand feeding and pufflings

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Shores.FISH);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isFood(stack)) {
            return super.mobInteract(player, hand);
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction()) {
            if (isTrusting() && !isHungry()) {
                return InteractionResult.PASS;
            }
            usePlayerItem(player, hand, stack);
            result = InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!level().isClientSide()) {
            fed();
            setTrusting(true);
            playSound(net.minecraft.sounds.SoundEvents.PARROT_EAT, 0.8F, 0.9F);
        }
        return result;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return puffling(level, otherParent instanceof PuffinEntity other && random.nextBoolean() ? other.getKind() : getKind());
    }

    /** A puffling of {@code kind}, used to people already. */
    @Nullable
    static PuffinEntity puffling(ServerLevel level, Kind kind) {
        PuffinEntity puffling = Shorebirds.PUFFIN.get().create(level);
        if (puffling != null) {
            puffling.setKind(kind);
            puffling.setTrusting(true);
        }
        return puffling;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        ColonyData colony = groupData instanceof ColonyData data ? data : new ColonyData(level.getRandom().nextInt(4) == 0 ? Kind.TUFTED : Kind.ATLANTIC);
        setKind(colony.kind);
        return super.finalizeSpawn(level, difficulty, spawnType, colony);
    }

    private static final class ColonyData extends AgeableMob.AgeableMobGroupData {
        private final Kind kind;

        ColonyData(Kind kind) {
            super(0.1F);
            this.kind = kind;
        }
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isBaby() ? Shorebirds.CHICK.get() : super.getAmbientSound();
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", getKind().getSerializedName());
        tag.putInt("Eels", getEels());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(Kind.byName(tag.getString("Kind")));
        setEels(tag.getInt("Eels"));
    }

    // --- Goals

    /** Hungry, it flies out over deep enough water, dives, and chases sand eels about down there till it has a billful. */
    private final class EelGoal extends Goal {
        private Vec3 over = Vec3.ZERO;
        private Vec3 to = Vec3.ZERO;
        private int ticks;
        private int under;

        EelGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!canFly() || isFlying() || !isOut() || isInLove() || getEels() > 0 || !isHungry() || (tickCount + getId()) % 40 > 1) {
                return false;
            }
            Vec3 water = landingNear(position(), 0.0, 20.0, pos -> Shores.isWater(level(), pos) && Shores.isWater(level(), pos.below()));
            if (water == null) {
                return false;
            }
            over = water;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < 600 && under < DIVE_TIME && (isFlying() || isDiving());
        }

        @Override
        public void start() {
            ticks = 0;
            under = 0;
            takeOff();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (!isDiving()) {
                double flat = over.subtract(position()).horizontalDistance();
                steer(flat > 3.0 ? over.add(0.0, 3.5, 0.0) : over.add(0.0, -1.0, 0.0), flat > 3.0 ? cruise() : 0.5);
                if (isInWater()) {
                    setDiving(true);
                    setActionId(Action.SWIMMING.ordinal());
                    to = position();
                    if (level() instanceof ServerLevel level) {
                        level.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.4, getZ(), 20, 0.25, 0.1, 0.25, 0.1);
                    }
                }
                return;
            }
            under++;
            setAirSupply(getMaxAirSupply());
            if (position().distanceToSqr(to) < 0.7 || horizontalCollision || verticalCollision || under % 40 == 0) {
                to = pickUnder();
            }
            steer(to, 0.24);
            if (level() instanceof ServerLevel level && under % 3 == 0) {
                level.sendParticles(ParticleTypes.BUBBLE, getX(), getY() + 0.3, getZ(), 1, 0.1, 0.1, 0.1, 0.01);
            }
            if (under % (DIVE_TIME / BILLFUL) == 0) {
                setEels(getEels() + 1);
                playSound(net.minecraft.sounds.SoundEvents.FISH_SWIM, 0.4F, 1.6F);
            }
        }

        private Vec3 pickUnder() {
            for (int tries = 0; tries < 12; tries++) {
                Vec3 spot = position().add((random.nextDouble() - 0.5) * 7.0, (random.nextDouble() - 0.6) * 4.0, (random.nextDouble() - 0.5) * 7.0);
                BlockPos at = BlockPos.containing(spot);
                if (Shores.isWater(level(), at) && Shores.isWater(level(), at.above()) && level().getBlockState(at).getCollisionShape(level(), at).isEmpty()) {
                    return spot;
                }
            }
            return new Vec3(over.x, getY(), over.z);
        }

        @Override
        public void stop() {
            if (isDiving()) {
                setDiving(false);
                setActionId(0);
            }
            if (getEels() > 0) {
                catches++;
            }
            if (isFlying() && getLanding() == null) {
                release();
            }
        }
    }

    /** With a billful, it flies home, or to the shore, and shares it out. */
    private final class BringHomeGoal extends Goal {
        private int ticks;

        BringHomeGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return getEels() > 0 && !isFlying() && !isDiving();
        }

        @Override
        public void start() {
            ticks = 0;
            Vec3 to = doorstep();
            if (to == null && isInWater()) {
                to = landingNear(position(), 2.0, 20.0, pos -> !Shores.isWater(level(), pos));
            }
            if (to != null && position().distanceToSqr(to) > 4.0) {
                flyTo(to, 4.0);
            }
        }

        @Override
        public void tick() {
            if (!isFlying() && ++ticks > 30) {
                shareEels();
            }
        }
    }

    /** Two of them by their burrow, or close together ashore, tap and rub their bills. */
    private final class BillGoal extends Goal {
        private int ticks;

        BillGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (mate != null) {
                return mate.isAlive() && !mate.isFlying();
            }
            if (isBaby() || isInWater() || isFlying() || getEels() > 0 || random.nextInt(reducedTickDelay(500)) != 0) {
                return false;
            }
            for (PuffinEntity other : level().getEntitiesOfClass(PuffinEntity.class, getBoundingBox().inflate(5.0, 2.0, 5.0),
                    found -> found != PuffinEntity.this && !found.isBaby() && !found.isInWater() && !found.isFlying() && found.mate == null)) {
                mate = other;
                other.mate = PuffinEntity.this;
                return true;
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return mate != null && mate.isAlive() && mate.mate == PuffinEntity.this && !mate.isFlying() && ticks < 300;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (mate == null) {
                return;
            }
            ticks++;
            getLookControl().setLookAt(mate, 60.0F, 60.0F);
            if (getAction() != Action.BILLING) {
                if (distanceToSqr(mate) > 0.75) {
                    getNavigation().moveTo(mate, 0.9);
                } else {
                    getNavigation().stop();
                    setActionId(Action.BILLING.ordinal());
                    ticks = 300 - BILL_TIME;
                    billings++;
                }
                return;
            }
            Vec3 to = mate.position().subtract(position());
            setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F, 20.0F));
            yBodyRot = getYRot();
            if (ticks % 12 == 0) {
                playSound(Shorebirds.BILL_CLACK.get(), 0.5F, 0.9F + random.nextFloat() * 0.2F);
            }
            if (ticks % 40 == 0 && level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.HEART, getX() + to.x * 0.5, getY() + getBbHeight() + 0.2, getZ() + to.z * 0.5, 1, 0.1, 0.1, 0.1, 0.0);
            }
        }

        @Override
        public void stop() {
            mate = null;
            setActionId(0);
        }
    }
}
