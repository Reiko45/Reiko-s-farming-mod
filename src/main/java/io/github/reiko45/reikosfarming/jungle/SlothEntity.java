package io.github.reiko45.reikosfarming.jungle;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.compost.Composting;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * A sloth: a shaggy, smiling, very slow animal that lives its life upside down. See {@link Jungles}.
 *
 * <ul>
 *   <li>It hangs from the underside of leaves and logs ({@link Jungles#SLOTH_PERCHES}) and edges along them, a hand at a time, when it
 *       isn't asleep, which is mostly. About once a day it climbs down, leaves a pile of Manure at the foot of the tree, and climbs up
 *       again.</li>
 *   <li>Moss grows in its coat, a little every {@code slothMossTime} ticks. Brush it, or snip it with shears, for Moss Carpet.</li>
 *   <li>Crouch and pick one up with an empty hand and it holds on to your back; crouch and right-click a branch, or the ground, to put
 *       it there.</li>
 *   <li>Two of them fed leaves have a baby, which clings to its mother.</li>
 * </ul>
 */
public class SlothEntity extends Animal {
    /** How fast it edges along a branch, climbs a trunk and lets itself down, in blocks a tick. */
    public static final double CREEP_SPEED = 0.016;
    public static final double CLIMB_SPEED = 0.045;
    /** How far it looks for a tree to climb. */
    public static final int TREE_SEARCH = 14;
    /** How long it hangs about between trips to the ground, in ticks (and up to half as long again). */
    public static final int HANG_TIME = 20000;
    /** The most moss that grows on it. */
    public static final int MAX_MOSS = 2;

    private static final EntityDataAccessor<Byte> DATA_STATE = SynchedEntityData.defineId(SlothEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_ASLEEP = SynchedEntityData.defineId(SlothEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_MOSS = SynchedEntityData.defineId(SlothEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(SlothEntity.class, EntityDataSerializers.INT);

    /** What it's up to. */
    public enum State {
        /** On the ground, dragging itself along (or on somebody's back). */
        GROUND,
        /** Upside down under a branch. */
        HANGING,
        /** On its way up a trunk. */
        CLIMBING,
        /** Letting itself down. */
        LOWERING;

        private static final State[] VALUES = values();
    }

    /** A kind of sloth. */
    public enum Kind {
        /** The brown-throated three-toed sloth: grey-brown, with a pale mask, dark stripes from its eyes, and a smile. */
        THREE_TOED("three_toed"),
        /** The two-toed sloth: tan and shaggy, with a big pink nose and two long claws on each hand. */
        TWO_TOED("two_toed");

        private final String name;

        Kind(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        static Kind byName(String name) {
            return TWO_TOED.name.equals(name) ? TWO_TOED : THREE_TOED;
        }
    }

    private boolean female;
    /** Ticks till its next trip to the ground, and whether it's still to do what it came down for. */
    private int downIn;
    private boolean onErrand;
    private int groundTicks;
    /** Ticks till more moss has grown on it. */
    private int mossIn;
    /** Ticks till it nods off, or wakes. */
    private int napIn;
    /** Which way it's edging along its branch, and how far there's still to go. */
    @Nullable
    private Direction creeping;
    private double creepLeft;
    private int nextCreep;

    public SlothEntity(EntityType<? extends SlothEntity> type, Level level) {
        super(type, level);
        downIn = HANG_TIME + random.nextInt(HANG_TIME / 2);
        mossIn = nextMoss();
        napIn = 400 + random.nextInt(1200);
        female = random.nextBoolean();
    }

    private int nextMoss() {
        int time = Math.max(1, Jungles.slothMossTime());
        return time / 2 + random.nextInt(time / 2 + 1);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.09)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new TemptGoal(this, 1.2, stack -> stack.is(Jungles.SLOTH_FOOD), false) {
            @Override
            public boolean canUse() {
                return isAbout() && super.canUse();
            }
        });
        goalSelector.addGoal(3, new GoUpGoal());
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 1.0) {
            @Override
            public boolean canUse() {
                return isAbout() && super.canUse();
            }
        });
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 6.0F));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STATE, (byte) 0);
        builder.define(DATA_ASLEEP, false);
        builder.define(DATA_MOSS, 0);
        builder.define(DATA_KIND, 0);
    }

    // --- What it is

    /** Its kind and whether it's a male are one number: a male three-toed sloth has an orange patch on his back. */
    public Kind getKind() {
        return (entityData.get(DATA_KIND) & 1) == 0 ? Kind.THREE_TOED : Kind.TWO_TOED;
    }

    public boolean isFemale() {
        return (entityData.get(DATA_KIND) & 2) != 0;
    }

    public void setLook(Kind kind, boolean female) {
        entityData.set(DATA_KIND, kind.ordinal() | (female ? 2 : 0));
    }

    /** What it's up to. Works on the client too. */
    public State getState() {
        return State.VALUES[Mth.clamp(entityData.get(DATA_STATE), 0, State.VALUES.length - 1)];
    }

    private void setState(State state) {
        entityData.set(DATA_STATE, (byte) state.ordinal());
        setNoGravity(state != State.GROUND);
        if (state != State.HANGING) {
            setAsleep(false);
            creeping = null;
        }
        if (state != State.GROUND) {
            getNavigation().stop();
            setDeltaMovement(Vec3.ZERO);
        } else {
            groundTicks = 0;
        }
    }

    public boolean isHanging() {
        return getState() == State.HANGING;
    }

    public boolean isAsleep() {
        return entityData.get(DATA_ASLEEP);
    }

    public void setAsleep(boolean asleep) {
        entityData.set(DATA_ASLEEP, asleep);
    }

    /** Whether it's about on the ground on its own. */
    private boolean isAbout() {
        return getState() == State.GROUND && !isPassenger();
    }

    // --- Moss

    /** How much moss is growing in its coat: 0 to {@value #MAX_MOSS}. Works on the client too. */
    public int getMoss() {
        return entityData.get(DATA_MOSS);
    }

    public void setMoss(int moss) {
        entityData.set(DATA_MOSS, Mth.clamp(moss, 0, MAX_MOSS));
    }

    /** Its coat's brushed out: Moss Carpet, two for each layer that's grown. Returns how many. */
    public int brushMoss() {
        int carpets = getMoss() * 2;
        if (carpets > 0) {
            spawnAtLocation(new ItemStack(Items.MOSS_CARPET, carpets), 0.3F);
            playSound(SoundEvents.MOSS_CARPET_BREAK, 1.0F, 1.0F);
            setMoss(0);
            mossIn = nextMoss();
        }
        return carpets;
    }

    // --- Hanging about

    /** Whether it can hang from the block at {@code pos}: leaves, a log or a branch. */
    public static boolean isPerch(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(Jungles.SLOTH_PERCHES);
    }

    /** The block right above it. */
    private BlockPos above() {
        return BlockPos.containing(getX(), getY() + getBbHeight() + 0.1, getZ());
    }

    /** Hangs it from the block at {@code perch}: right under it, holding on. */
    public void hangFrom(BlockPos perch) {
        setPos(perch.getX() + 0.5, perch.getY() - getBbHeight(), perch.getZ() + 0.5);
        setState(State.HANGING);
        nextCreep = 100 + random.nextInt(200);
    }

    /** Whether there's room for it to hang from {@code perch}: a branch, with air under it. */
    private boolean canHangFrom(BlockPos perch) {
        BlockPos under = perch.below();
        return isPerch(level(), perch) && level().getBlockState(under).getCollisionShape(level(), under).isEmpty()
                && level().getFluidState(under).isEmpty();
    }

    /** Which side a trunk's on, or null. */
    @Nullable
    private Direction trunkSide() {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (level().getBlockState(blockPosition().relative(side)).is(BlockTags.LOGS)) {
                return side;
            }
        }
        return null;
    }

    /** It starts up the trunk it's beside. */
    private void startClimbing(BlockPos foot) {
        setPos(foot.getX() + 0.5, getY(), foot.getZ() + 0.5);
        setState(State.CLIMBING);
    }

    /** It lets itself down to the ground, slowly. */
    public void comeDown() {
        onErrand = true;
        setState(State.LOWERING);
    }

    public void setDownIn(int ticks) {
        downIn = ticks;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (isPassenger()) {
            if (getState() != State.GROUND) {
                setState(State.GROUND);
            }
            return;
        }
        switch (getState()) {
            case HANGING -> hang();
            case CLIMBING -> climb();
            case LOWERING -> lower();
            case GROUND -> {
                groundTicks++;
                if (onErrand && onGround() && groundTicks >= 60) {
                    onErrand = false;
                    downIn = HANG_TIME + random.nextInt(HANG_TIME / 2);
                    if (Jungles.slothManure() && !isBaby()) {
                        spawnAtLocation(Composting.MANURE.get());
                        playSound(SoundEvents.MUD_PLACE, 0.5F, 0.8F);
                    }
                }
            }
        }
    }

    private void hang() {
        BlockPos perch = above();
        if (!isPerch(level(), perch)) {
            setState(State.LOWERING); // its branch is gone: it comes down in its own time
            return;
        }
        setDeltaMovement(Vec3.ZERO);
        if (downIn > 0 && --downIn == 0) {
            comeDown();
            return;
        }
        if (creeping != null) {
            double step = Math.min(CREEP_SPEED, creepLeft);
            move(MoverType.SELF, new Vec3(creeping.getStepX() * step, 0.0, creeping.getStepZ() * step));
            creepLeft -= step;
            float heading = creeping.toYRot();
            setYRot(Mth.approachDegrees(getYRot(), heading, 2.0F));
            yBodyRot = getYRot();
            if (creepLeft <= 0.0 || horizontalCollision) {
                creeping = null;
                nextCreep = 200 + random.nextInt(600);
            }
            return;
        }
        if (--napIn <= 0) {
            setAsleep(!isAsleep());
            napIn = isAsleep() ? 1200 + random.nextInt(2400) : 400 + random.nextInt(800);
        }
        if (!isAsleep() && --nextCreep <= 0) {
            nextCreep = 100;
            Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            if (canHangFrom(perch.relative(side))) {
                creeping = side;
                // To the middle of the next block along, from wherever it is.
                double from = side.getAxis() == Direction.Axis.X ? getX() - perch.getX() - 0.5 : getZ() - perch.getZ() - 0.5;
                creepLeft = 1.0 - from * side.getAxisDirection().getStep();
            }
        }
    }

    private void climb() {
        BlockPos up = above();
        if (isPerch(level(), up)) {
            hangFrom(up);
            return;
        }
        Direction trunk = trunkSide();
        if (trunk == null || !level().getBlockState(up).getCollisionShape(level(), up).isEmpty()) {
            setState(State.LOWERING); // the top of the trunk, and nothing to hang from
            onErrand = false;
            return;
        }
        setYRot(trunk.toYRot());
        yBodyRot = getYRot();
        move(MoverType.SELF, new Vec3(0.0, CLIMB_SPEED, 0.0));
    }

    private void lower() {
        Direction trunk = trunkSide();
        if (trunk != null) {
            setYRot(trunk.toYRot());
            yBodyRot = getYRot();
        }
        move(MoverType.SELF, new Vec3(0.0, -CLIMB_SPEED, 0.0));
        if (onGround() || isInWater()) {
            setState(State.GROUND);
        }
    }

    /** Off the ground it only moves as it means to, a hand at a time. */
    @Override
    public void travel(Vec3 travelVector) {
        if (getState() == State.GROUND) {
            super.travel(travelVector);
        } else {
            calculateEntityAnimation(true);
        }
    }

    /** Slow as it is, its arms and legs still show it's going somewhere. */
    @Override
    protected void updateWalkAnimation(float distance) {
        walkAnimation.update(Math.min(distance * 25.0F, 0.7F), 0.3F);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        if (Jungles.slothMossTime() > 0 && !isBaby() && getMoss() < MAX_MOSS && --mossIn <= 0) {
            setMoss(getMoss() + 1);
            mossIn = nextMoss();
        }
        if (isBaby()) {
            clingToMother();
        } else if (getVehicle() instanceof SlothEntity) {
            stopRiding();
        }
        if (isInLove() && (tickCount + getId()) % 20 == 0) {
            meetMate();
        }
    }

    private void clingToMother() {
        if (isPassenger()) {
            if (getAge() > -2000) {
                stopRiding();
            }
            return;
        }
        // Straight away when it's born, before it can fall.
        if (getAge() <= -2000 && (tickCount <= 2 || (tickCount + getId()) % 20 == 0)) {
            level().getEntitiesOfClass(SlothEntity.class, getBoundingBox().inflate(2.0), other -> !other.isBaby() && !other.isVehicle()
                    && other.isAlive()).stream().findFirst().ifPresent(mother -> startRiding(mother));
        }
    }

    /** They don't go courting: two of them fed, and near enough, are near enough. */
    private void meetMate() {
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        List<SlothEntity> others = level.getEntitiesOfClass(SlothEntity.class, getBoundingBox().inflate(8.0), this::canMate);
        if (!others.isEmpty()) {
            spawnChildFromBreeding(level, others.get(0));
        }
    }

    // --- Being carried

    /** {@code player} takes it up on their back, where it holds on. Returns whether they've room for it. */
    public boolean climbOnto(Player player) {
        if (!player.getPassengers().isEmpty() || player.isPassenger() || !startRiding(player, true)) {
            return false;
        }
        setState(State.GROUND);
        onErrand = false;
        tellCarrier(player);
        return true;
    }

    /** A player isn't told of their own passengers, as nothing in the game ever rides one: tell them. */
    private static void tellCarrier(Entity carrier) {
        if (carrier instanceof ServerPlayer player) {
            player.connection.send(new ClientboundSetPassengersPacket(player));
        }
    }

    @Override
    public void stopRiding() {
        Entity carrier = getVehicle();
        super.stopRiding();
        if (!level().isClientSide() && carrier != null && getVehicle() == null) {
            tellCarrier(carrier);
        }
    }

    /** The sloth on {@code player}'s back, or null. */
    @Nullable
    public static SlothEntity carriedBy(Player player) {
        return player.getFirstPassenger() instanceof SlothEntity sloth ? sloth : null;
    }

    /** On somebody's back it holds on behind their shoulders, whichever way they turn. */
    @Override
    public Vec3 getVehicleAttachmentPoint(Entity vehicle) {
        if (!(vehicle instanceof Player player)) {
            return super.getVehicleAttachmentPoint(vehicle);
        }
        Vec3 behind = Vec3.directionFromRotation(0.0F, player.yBodyRot).scale(-0.32);
        double height = player.isCrouching() ? 0.45 : 0.65;
        return player.getPassengerRidingPosition(this).subtract(player.position().add(behind.x, height, behind.z));
    }

    @Override
    public void rideTick() {
        super.rideTick();
        if (getVehicle() instanceof Player player) {
            setYRot(player.yBodyRot);
            yBodyRot = player.yBodyRot;
            yHeadRot = Mth.approachDegrees(yHeadRot, player.yBodyRot, 10.0F);
        }
    }

    /** A baby lies on its mother's belly while she hangs, and on her back when she's down. */
    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity entity, EntityDimensions dimensions, float partialTick) {
        return new Vec3(0.0, isHanging() ? getBbHeight() * 0.45 : getBbHeight() * 0.8, 0.0);
    }

    /** Crouching, somebody with a sloth on their back sets it on the ground, or hangs it from the branch, they click on. */
    static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (event.getHand() != InteractionHand.MAIN_HAND || !player.isSecondaryUseActive() || !player.getMainHandItem().isEmpty()) {
            return;
        }
        SlothEntity sloth = carriedBy(player);
        if (sloth == null) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide()));
        if (!event.getLevel().isClientSide() && !sloth.setDown(event.getHitVec())) {
            player.displayClientMessage(Component.translatable("entity.reikosfarming.sloth.no_room"), true);
        }
    }

    /** It lets go of whoever's carrying it for the block at {@code hit}. Returns whether there was room for it there. */
    public boolean setDown(BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        if (canHangFrom(pos) && hit.getDirection() != Direction.UP) {
            stopRiding();
            hangFrom(pos);
        } else {
            BlockPos spot = level().getBlockState(pos).canBeReplaced() ? pos : pos.relative(hit.getDirection());
            Vec3 at = Vec3.atBottomCenterOf(spot);
            if (!level().noCollision(this, getDimensions(getPose()).makeBoundingBox(at))) {
                return false;
            }
            stopRiding();
            setPos(at);
            setState(State.GROUND);
        }
        playSound(Jungles.SLOTH_CALL.get(), 0.6F, getVoicePitch());
        return true;
    }

    // --- People

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean client = level().isClientSide();
        if (getMoss() > 0 && (stack.is(AnimalCare.BRUSHES) || stack.is(Items.BRUSH) || stack.is(Tags.Items.TOOLS_SHEAR))) {
            if (!client) {
                brushMoss();
                stack.hurtAndBreak(1, player, getSlotForHand(hand));
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (hand == InteractionHand.MAIN_HAND && stack.isEmpty() && player.isSecondaryUseActive() && !isPassenger()) {
            if (!client && climbOnto(player)) {
                playSound(Jungles.SLOTH_CALL.get(), 0.6F, getVoicePitch());
                player.displayClientMessage(Component.translatable("entity.reikosfarming.sloth.carried"), true);
            }
            return InteractionResult.sidedSuccess(client);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Jungles.SLOTH_FOOD);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        SlothEntity baby = Jungles.SLOTH.get().create(level);
        if (baby != null) {
            baby.setLook(random.nextBoolean() && otherParent instanceof SlothEntity other ? other.getKind() : getKind(), random.nextBoolean());
        }
        return baby;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setLook(level.getRandom().nextInt(3) == 0 ? Kind.TWO_TOED : Kind.THREE_TOED, female);
        setMoss(level.getRandom().nextInt(MAX_MOSS + 1));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    /** Hit, it lets itself down, in no hurry at all. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide()) {
            setAsleep(false);
        }
        return hurt;
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    /** It holds on: nothing knocks it off its branch, or pushes it along. */
    @Override
    public boolean isPushable() {
        return getState() == State.GROUND && super.isPushable();
    }

    @Override
    public void knockback(double strength, double x, double z) {
        if (getState() == State.GROUND) {
            super.knockback(strength, x, z);
        }
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() ? null : Jungles.SLOTH_CALL.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 600;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return Jungles.SLOTH_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Jungles.SLOTH_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.04F, 0.8F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", getKind().getSerializedName());
        tag.putBoolean("Female", isFemale());
        tag.putByte("State", (byte) getState().ordinal());
        tag.putBoolean("Asleep", isAsleep());
        tag.putInt("Moss", getMoss());
        tag.putInt("MossIn", mossIn);
        tag.putInt("DownIn", downIn);
        tag.putBoolean("OnErrand", onErrand);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setLook(Kind.byName(tag.getString("Kind")), tag.getBoolean("Female"));
        setState(State.VALUES[Mth.clamp(tag.getByte("State"), 0, State.VALUES.length - 1)]);
        setAsleep(tag.getBoolean("Asleep"));
        setMoss(tag.getInt("Moss"));
        if (tag.contains("MossIn")) {
            mossIn = tag.getInt("MossIn");
        }
        if (tag.contains("DownIn")) {
            downIn = tag.getInt("DownIn");
        }
        onErrand = tag.getBoolean("OnErrand");
    }

    // --- Goals

    /** On the ground, it wants nothing so much as to be up a tree again: it finds a trunk with a crown to hang from, and climbs it. */
    private final class GoUpGoal extends Goal {
        @Nullable
        private BlockPos foot;
        private int ticks;
        private int nextLook;

        GoUpGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!isAbout() || onErrand || !onGround() || groundTicks < 100 || --nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(60);
            foot = findTree();
            return foot != null;
        }

        @Override
        public boolean canContinueToUse() {
            return foot != null && isAbout() && ticks < 1200;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            walk();
        }

        private void walk() {
            if (foot != null) {
                getNavigation().moveTo(getNavigation().createPath(foot, 0), 1.0);
            }
        }

        @Override
        public void tick() {
            if (foot == null) {
                return;
            }
            ticks++;
            double off = Mth.square(getX() - foot.getX() - 0.5) + Mth.square(getZ() - foot.getZ() - 0.5);
            if (off < 0.6 * 0.6 && Math.abs(getY() - foot.getY()) < 1.0) {
                startClimbing(foot);
                foot = null;
            } else if (getNavigation().isDone() || ticks % 40 == 0) {
                walk();
            }
        }

        @Override
        public void stop() {
            foot = null;
        }
    }

    /**
     * Somewhere within {@value #TREE_SEARCH} blocks to climb from: ground beside a trunk that goes all the way up to a branch to hang
     * from. The nearest it can walk to, or null.
     */
    @Nullable
    public BlockPos findTree() {
        BlockPos at = blockPosition();
        BlockPos best = null;
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-TREE_SEARCH, -2, -TREE_SEARCH), at.offset(TREE_SEARCH, 2, TREE_SEARCH))) {
            if (best != null && pos.distSqr(at) >= best.distSqr(at) || !level().getBlockState(pos).isAir()
                    || !level().getBlockState(pos.below()).isFaceSturdy(level(), pos.below(), Direction.UP)) {
                continue;
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (leadsUp(pos, side)) {
                    best = pos.immutable();
                    break;
                }
            }
        }
        if (best == null) {
            return null;
        }
        var way = io.github.reiko45.reikosfarming.critter.WayThere.plan(this, best, 0);
        return way != null && way.canReach() ? best : null;
    }

    /** Whether the trunk on the {@code side} of {@code foot} leads up through open air to a branch at least two blocks up. */
    private boolean leadsUp(BlockPos foot, Direction side) {
        BlockPos.MutableBlockPos pos = foot.mutable();
        for (int up = 0; up < 32; up++) {
            if (up > 0) {
                BlockState here = level().getBlockState(pos);
                if (here.is(Jungles.SLOTH_PERCHES)) {
                    return up >= 2;
                }
                if (!here.getCollisionShape(level(), pos).isEmpty()) {
                    return false;
                }
            }
            if (!level().getBlockState(pos.relative(side)).is(BlockTags.LOGS)) {
                return false;
            }
            pos.move(Direction.UP);
        }
        return false;
    }
}
