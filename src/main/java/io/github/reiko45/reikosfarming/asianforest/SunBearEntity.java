package io.github.reiko45.reikosfarming.asianforest;

import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.jungle.ClimbingAnimal;
import io.github.reiko45.reikosfarming.showybird.NestHollowBlock;
import io.github.reiko45.reikosfarming.showybird.ShowyBirds;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A sun bear, the smallest bear there is: sleek and black, with a golden sunrise on its chest that no two share, and a tongue as long as
 * your hand. See {@link AsianForests}.
 *
 * <ul>
 *   <li>It's mad about honey. It gets up on its hind legs at a wild bees' nest that's full and licks it out ({@link #lickOut}); the bees
 *       don't get through its coat. A piece of the comb falls out for whoever's near.</li>
 *   <li>One you've tamed knows where there's more: give it honey and it leads you to the nearest wild bees' nest within
 *       {@value #NOSE} blocks, waiting for you on the way ({@link GuideGoal}).</li>
 *   <li>It claws holes in trees after grubs. Now and then ({@code sunBearHollowChance}) one's just the size for a pair of hornbills: a
 *       Nest Hollow, high up in the trunk.</li>
 *   <li>It sleeps up in a tree through the heat of the day, and it's shy of strangers.</li>
 * </ul>
 */
public class SunBearEntity extends ClimbingAnimal {
    /** How close a stranger may come, and anything it's afraid of, in blocks. */
    public static final double STRANGER_RANGE = 6.0;
    public static final double THREAT_RANGE = 9.0;
    /** How far off it smells honey: for itself, and when it shows somebody the way. */
    public static final int SWEET_TOOTH = 14;
    public static final int NOSE = 64;
    /** How high over its feet a nest may be for it to get its tongue in, in blocks. */
    public static final int TONGUE_REACH = 3;
    /** How long it's at a nest, and at a trunk, in ticks. */
    public static final int LICK_TIME = 100;
    public static final int CLAW_TIME = 120;
    /** How far apart the hollows it makes are, at least. */
    public static final int HOLLOWS_APART = 24;
    /** How long it leads somebody before it gives up, in ticks. */
    private static final int GUIDE_TIME = 3600;
    /** The shape of the patch on its chest, by name. */
    public static final List<String> COATS = List.of("crescent", "horseshoe", "sunrise", "cream");

    /** What it's doing. */
    public enum Action {
        NONE, LICKING, CLAWING
    }

    private static final EntityDataAccessor<Byte> DATA_COAT = SynchedEntityData.defineId(SunBearEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(SunBearEntity.class, EntityDataSerializers.BYTE);

    private long nextTree;
    private int alarm;
    /** The bees' nest it's showing its owner, and how much longer it will. */
    @Nullable
    private BlockPos guidingTo;
    private int guideTicks;
    /** Nests licked out, and hollows made. Not saved. */
    private int nests;
    private int hollows;
    /** Client side: how far up on its hind legs it is, how far sat down, and how far out its tongue is. */
    private float up;
    private float oldUp;
    private float sat;
    private float oldSat;
    private float tongue;
    private float oldTongue;

    public SunBearEntity(EntityType<? extends SunBearEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FleeUpGoal());
        goalSelector.addGoal(2, new TamableAnimalPanicGoal(1.5));
        goalSelector.addGoal(3, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(4, new BreedGoal(this, 1.0));
        goalSelector.addGoal(5, new GuideGoal());
        goalSelector.addGoal(6, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(7, new HoneyGoal());
        goalSelector.addGoal(8, new FollowOwnerGoal(this, 1.2, 10.0F, 3.0F));
        goalSelector.addGoal(9, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(10, new NapUpGoal());
        goalSelector.addGoal(11, new ClawGoal());
        goalSelector.addGoal(12, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(13, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(14, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, (byte) 0);
        builder.define(DATA_ACTION, (byte) 0);
    }

    // --- What it looks like and what it's doing

    public String coat() {
        int coat = entityData.get(DATA_COAT);
        return COATS.get(coat >= 0 && coat < COATS.size() ? coat : 0);
    }

    public void setCoat(String coat) {
        entityData.set(DATA_COAT, (byte) Math.max(0, COATS.indexOf(coat)));
    }

    /** Works on the client too. */
    public Action getAction() {
        int action = entityData.get(DATA_ACTION);
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    private void setAction(Action action) {
        entityData.set(DATA_ACTION, (byte) action.ordinal());
    }

    public int nests() {
        return nests;
    }

    public int hollows() {
        return hollows;
    }

    /** The bees' nest it's leading its owner to, or null. */
    @Nullable
    public BlockPos guidingTo() {
        return guidingTo;
    }

    /** It won't claw at a tree before game time {@code time}. */
    public void setNextTree(long time) {
        nextTree = time;
    }

    /** How far up on its hind legs it is, 0 to 1. Client side. */
    public float getUp(float partialTick) {
        return Mth.lerp(partialTick, oldUp, up);
    }

    /** How far sat down it is, 0 to 1. Client side. */
    public float getSat(float partialTick) {
        return Mth.lerp(partialTick, oldSat, sat);
    }

    /** How far out its tongue is, 0 to 1. Client side. */
    public float getTongue(float partialTick) {
        return Mth.lerp(partialTick, oldTongue, tongue);
    }

    // --- Fear

    @Override
    public boolean isScary(LivingEntity entity) {
        if (entity instanceof Player player) {
            return !isTame() && !player.isSpectator() && !player.isCreative() && !player.isCrouching() && !player.isHolding(this::isFood)
                    && distanceToSqr(player) < STRANGER_RANGE * STRANGER_RANGE;
        }
        return entity.getType().is(AsianForests.SUN_BEAR_THREATS) && !entity.isBaby()
                || entity instanceof Enemy && entity instanceof Mob mob && mob.getTarget() == this;
    }

    /** Bees don't get through its thick, loose coat. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() != null && source.getEntity().getType() == EntityType.BEE) {
            return false;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide()) {
            setAsleep(false);
            setOrderedToSit(false);
            guidingTo = null;
            alarm = 300;
        }
        return hurt;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            oldUp = up;
            oldSat = sat;
            oldTongue = tongue;
            up = Mth.clamp(up + (getAction() != Action.NONE || isClimbing() ? 0.12F : -0.12F), 0.0F, 1.0F);
            sat = Mth.clamp(sat + (isInSittingPose() ? 0.12F : -0.12F), 0.0F, 1.0F);
            // Out for honey; and now and then it just hangs out as it sits.
            boolean out = getAction() == Action.LICKING || isInSittingPose() && !isAsleep() && (tickCount + getId() * 37) % 200 < 60;
            tongue = Mth.clamp(tongue + (out ? 0.15F : -0.15F), 0.0F, 1.0F);
            return;
        }
        if (alarm > 0) {
            alarm--;
        }
        if (isAsleep() && (!isNapTime() || isInWater() || isInLove())) {
            setAsleep(false);
        }
    }

    /** It rests up through the heat of the day. */
    public boolean isNapTime() {
        long time = Math.floorMod(level().getDayTime(), 24000L);
        return !level().dimensionType().hasFixedTime() && time >= 5500L && time < 8000L;
    }

    // --- Honey

    /** Whether there's a wild bees' nest at {@code pos} with {@code honey} or more in it. */
    private static boolean hasHoney(Level level, BlockPos pos, int honey) {
        BlockState state = level.getBlockState(pos);
        return state.is(Blocks.BEE_NEST) && state.getValue(BeehiveBlock.HONEY_LEVEL) >= honey;
    }

    /** The nearest wild bees' nest within {@code reach} blocks with {@code honey} or more in it, or null. */
    @Nullable
    public BlockPos findNest(ServerLevel level, int reach, int honey) {
        return level.getPoiManager().findClosest(type -> type.is(PoiTypes.BEE_NEST), pos -> hasHoney(level, pos, honey), blockPosition(), reach,
                PoiManager.Occupancy.ANY).orElse(null);
    }

    /** It has licked the bees' nest at {@code nest} clean. The bees stay at home, and a piece of comb falls out. */
    public void lickOut(ServerLevel level, BlockPos nest) {
        BlockState state = level.getBlockState(nest);
        if (!state.is(Blocks.BEE_NEST)) {
            return;
        }
        nests++;
        level.setBlock(nest, state.setValue(BeehiveBlock.HONEY_LEVEL, 0), Block.UPDATE_ALL);
        Direction front = state.getValue(BeehiveBlock.FACING);
        Block.popResourceFromFace(level, nest, level.getBlockState(nest.relative(front)).isAir() ? front : Direction.DOWN, new ItemStack(Items.HONEYCOMB));
        heal(6.0F);
        playSound(SoundEvents.HONEY_DRINK, 0.8F, 0.8F);
    }

    /** It sniffs out the nearest wild bees' nest and sets off to it, with its owner after it. Returns whether there is one. */
    public boolean leadTheWay(ServerLevel level) {
        guidingTo = findNest(level, NOSE, 0);
        guideTicks = GUIDE_TIME;
        if (guidingTo == null) {
            level.sendParticles(ParticleTypes.SMOKE, getX(), getEyeY() + 0.4, getZ(), 8, 0.2, 0.1, 0.2, 0.01);
            return false;
        }
        setOrderedToSit(false);
        setInSittingPose(false);
        setAsleep(false);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getEyeY() + 0.4, getZ(), 8, 0.4, 0.2, 0.4, 0.0);
        return true;
    }

    // --- Trees

    /** Whether it could claw a hollow in the log at {@code log} as it hangs on to it, facing {@code side}. */
    public boolean canHollowOut(ServerLevel level, BlockPos log, Direction side) {
        return level.getBlockState(log).is(BlockTags.OVERWORLD_NATURAL_LOGS) && EventHooks.canEntityGrief(level, this)
                && level.getBlockState(log.relative(side.getOpposite())).getCollisionShape(level, log.relative(side.getOpposite())).isEmpty()
                && level.getPoiManager().findClosest(type -> type.is(ShowyBirds.NEST_HOLLOW_POI.getKey()), log, HOLLOWS_APART, PoiManager.Occupancy.ANY).isEmpty();
    }

    /** It has clawed the log at {@code log}, which it's facing {@code side} to, into a Nest Hollow. */
    public void hollowOut(ServerLevel level, BlockPos log, Direction side) {
        hollows++;
        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, log, Block.getId(level.getBlockState(log)));
        level.setBlock(log, ShowyBirds.NEST_HOLLOW.get().defaultBlockState().setValue(NestHollowBlock.FACING, side.getOpposite()), Block.UPDATE_ALL);
    }

    // --- People

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(AsianForests.SUN_BEAR_FOOD);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean client = level().isClientSide();
        boolean honey = stack.is(AsianForests.SUN_BEAR_HONEY);
        if (honey && isTame() && !isBaby() && isOwnedBy(player)) {
            if (level() instanceof ServerLevel level) {
                eat(player, hand, stack);
                heal(4.0F);
                boolean found = leadTheWay(level);
                player.displayClientMessage(Component.translatable("entity.reikosfarming.sun_bear." + (found ? "leads" : "no_nest"), getName()), true);
            }
            return InteractionResult.sidedSuccess(client);
        }
        if ((honey || isFood(stack)) && (!isTame() || getHealth() < getMaxHealth())) {
            if (!client) {
                eat(player, hand, stack);
                if (isTame()) {
                    heal(4.0F);
                } else if (random.nextInt(honey ? 2 : 4) == 0 && !EventHooks.onAnimalTame(this, player)) {
                    befriend(player);
                } else {
                    level().broadcastEntityEvent(this, (byte) 6);
                }
            }
            return InteractionResult.sidedSuccess(client);
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction() && isTame() && isOwnedBy(player)) {
            if (!client) {
                setOrderedToSit(!isOrderedToSit());
                setAsleep(false);
                guidingTo = null;
                jumping = false;
                getNavigation().stop();
            }
            return InteractionResult.sidedSuccess(client);
        }
        return result;
    }

    /** It has what's in {@code player}'s hand, and gives the bottle back. */
    private void eat(Player player, InteractionHand hand, ItemStack stack) {
        setAsleep(false);
        playSound(stack.is(Items.HONEY_BOTTLE) ? SoundEvents.HONEY_DRINK : SoundEvents.PANDA_EAT, 0.9F, 0.9F);
        ItemStack empty = stack.getCraftingRemainingItem();
        if (stack.is(Items.HONEY_BOTTLE) && empty.isEmpty()) {
            empty = new ItemStack(Items.GLASS_BOTTLE);
        }
        if (empty.isEmpty() || player.hasInfiniteMaterials()) {
            stack.consume(1, player);
        } else {
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, empty));
        }
    }

    /** It's {@code player}'s bear now. */
    public void befriend(Player player) {
        tame(player);
        setPersistenceRequired();
        alarm = 0;
        getNavigation().stop();
        level().broadcastEntityEvent(this, (byte) 7);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        SunBearEntity cub = AsianForests.SUN_BEAR.get().create(level);
        if (cub != null) {
            cub.setCoat(COATS.get(random.nextInt(COATS.size()))); // no two alike
            if (isTame()) {
                cub.setOwnerUUID(getOwnerUUID());
                cub.setTame(true, true);
            }
        }
        return cub;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        setCoat(COATS.get(level.getRandom().nextInt(COATS.size())));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() ? null : AsianForests.SUN_BEAR_GRUNT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return AsianForests.SUN_BEAR_BARK.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AsianForests.SUN_BEAR_BARK.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.POLAR_BEAR_STEP, 0.1F, 1.2F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", coat());
        tag.putLong("NextTree", nextTree);
        if (guidingTo != null) {
            tag.put("GuidingTo", NbtUtils.writeBlockPos(guidingTo));
            tag.putInt("GuideTicks", guideTicks);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(tag.getString("Coat"));
        nextTree = tag.getLong("NextTree");
        Optional<BlockPos> nest = NbtUtils.readBlockPos(tag, "GuidingTo");
        guidingTo = nest.orElse(null);
        guideTicks = tag.getInt("GuideTicks");
    }

    // --- Goals

    private boolean isFree() {
        return !isAsleep() && !isInLove() && !isOrderedToSit() && !isLeashed() && !isPassenger() && alarm <= 0;
    }

    /** It turns to face {@code at}. */
    private void face(Vec3 at) {
        Vec3 to = at.subtract(position());
        if (to.horizontalDistanceSqr() > 0.01) {
            setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F, 20.0F));
            yBodyRot = getYRot();
        }
        getLookControl().setLookAt(at.x, at.y, at.z);
    }

    /** Somebody it doesn't know, or something with teeth, or a blow: up the nearest tree, till it's quiet again. */
    private final class FleeUpGoal extends ClimbGoal {
        private int quiet;

        FleeUpGoal() {
            super(1.5);
        }

        @Override
        protected boolean wantsUp() {
            if (alarm > 0 || (tickCount + getId()) % 6 == 0 && isThreatened(THREAT_RANGE)) {
                quiet = 100;
            }
            return quiet > 0;
        }

        @Override
        public void start() {
            setAsleep(false);
            setAction(Action.NONE);
            playSound(AsianForests.SUN_BEAR_BARK.get(), 0.9F, getVoicePitch());
            super.start();
        }

        @Override
        public void tick() {
            quiet--;
            super.tick();
        }

        @Override
        protected void down() {
            quiet = 0;
        }
    }

    /** At midday it climbs up and has a nap in the crook of a branch, if there's a tree about. */
    private final class NapUpGoal extends ClimbGoal {
        NapUpGoal() {
            super(1.0);
        }

        @Override
        protected int lookInterval() {
            return 100;
        }

        @Override
        protected boolean wantsUp() {
            return isNapTime() && !isBaby() && !isInLove() && !isTame();
        }

        @Override
        protected void hold(int held) {
            if (held == 40) {
                setAsleep(true);
            }
        }

        @Override
        protected void down() {
            setAsleep(false);
        }
    }

    /** Every day or so it goes up a tree and claws at the trunk after grubs; now and then there's a proper hole there afterwards. */
    private final class ClawGoal extends ClimbGoal {
        private boolean done;

        ClawGoal() {
            super(1.0);
        }

        @Override
        protected int lookInterval() {
            return 100;
        }

        @Override
        protected boolean wantsUp() {
            return !done && !isBaby() && isFree() && !level().isNight() && level().getGameTime() >= nextTree && AsianForests.sunBearHollowChance() > 0.0;
        }

        @Override
        protected void hold(int held) {
            if (done || !(level() instanceof ServerLevel level)) {
                return;
            }
            setAction(Action.CLAWING);
            Direction side = trunkSide();
            BlockPos log = side == null ? null : blockPosition().relative(side);
            if (log != null && held % 10 == 0) {
                BlockState state = level.getBlockState(log);
                playSound(SoundEvents.WOOD_HIT, 0.8F, 0.7F + random.nextFloat() * 0.2F);
                Vec3 at = Vec3.atCenterOf(log).relative(side.getOpposite(), 0.55);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, at.y + 0.3, at.z, 6, 0.15, 0.2, 0.15, 0.05);
            }
            if (held >= CLAW_TIME) {
                done = true;
                nextTree = level.getGameTime() + 12000L + random.nextInt(12000);
                heal(2.0F);
                playSound(SoundEvents.PANDA_EAT, 0.6F, 1.0F);
                if (log != null && random.nextDouble() < AsianForests.sunBearHollowChance() && canHollowOut(level, log, side)) {
                    hollowOut(level, log, side);
                }
            }
        }

        @Override
        protected void down() {
            done = false;
            setAction(Action.NONE);
        }
    }

    /** A wild bees' nest that's full: up on its hind legs, and in with its tongue. */
    private final class HoneyGoal extends Goal {
        private static final int GIVE_UP_TIME = 300;

        @Nullable
        private BlockPos nest;
        private int nextLook;
        private int ticks;
        private int licking;

        HoneyGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || isBaby() || !isFree() || !onGround() || !(level() instanceof ServerLevel level) || !AsianForests.sunBearsRaidNests()) {
                return false;
            }
            nextLook = reducedTickDelay(100 + random.nextInt(60));
            nest = level.getPoiManager().findAll(type -> type.is(PoiTypes.BEE_NEST), pos -> hasHoney(level, pos, BeehiveBlock.MAX_HONEY_LEVELS), blockPosition(),
                            SWEET_TOOTH, PoiManager.Occupancy.ANY)
                    .sorted(Comparator.comparingDouble(pos -> pos.distSqr(blockPosition()))).limit(2)
                    .filter(pos -> {
                        var way = WayThere.planBeside(SunBearEntity.this, pos, TONGUE_REACH);
                        return way != null && way.canReach();
                    }).findFirst().orElse(null);
            return nest != null;
        }

        @Override
        public boolean canContinueToUse() {
            return nest != null && isFree() && ticks < GIVE_UP_TIME && hasHoney(level(), nest, BeehiveBlock.MAX_HONEY_LEVELS);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            licking = 0;
            walk();
        }

        private void walk() {
            if (nest != null) {
                getNavigation().moveTo(WayThere.planBeside(SunBearEntity.this, nest, TONGUE_REACH), 1.1);
            }
        }

        @Override
        public void tick() {
            if (nest == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            Vec3 middle = Vec3.atCenterOf(nest);
            if (licking == 0 && middle.subtract(position()).horizontalDistance() > 1.9) {
                if (ticks % 20 == 0 || getNavigation().isDone()) {
                    walk();
                }
                return;
            }
            getNavigation().stop();
            face(middle);
            setAction(Action.LICKING);
            licking++;
            ticks--;
            if (licking % 12 == 0) {
                playSound(AsianForests.SUN_BEAR_SLURP.get(), 0.7F, 0.9F + random.nextFloat() * 0.2F);
                level.sendParticles(ParticleTypes.FALLING_HONEY, middle.x, middle.y - 0.45, middle.z, 2, 0.3, 0.05, 0.3, 0.0);
            }
            if (licking >= LICK_TIME) {
                lickOut(level, nest);
                nest = null;
            }
        }

        @Override
        public void stop() {
            nest = null;
            setAction(Action.NONE);
            getNavigation().stop();
        }
    }

    /** It leads its owner to a wild bees' nest: on ahead, and back a step or two when they don't keep up. */
    private final class GuideGoal extends Goal {
        /** How far on ahead it goes, how near they've to come before it goes on, and how near the nest it stops, in blocks. */
        private static final double AHEAD = 9.0;
        private static final double CLOSE_BEHIND = 5.0;
        private static final double THERE = 4.5;
        private boolean waiting;
        private int repath;

        GuideGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return guidingTo != null && isFree() && getOwner() instanceof Player;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            waiting = false;
            repath = 0;
        }

        @Override
        public void tick() {
            LivingEntity owner = getOwner();
            if (guidingTo == null || owner == null) {
                return;
            }
            if (--guideTicks <= 0 || !owner.isAlive() || distanceToSqr(owner) > 48.0 * 48.0
                    || level().isLoaded(guidingTo) && !level().getBlockState(guidingTo).is(Blocks.BEE_NEST)) {
                guidingTo = null;
                return;
            }
            Vec3 nest = Vec3.atCenterOf(guidingTo);
            double left = nest.subtract(position()).horizontalDistance();
            double behind = distanceTo(owner);
            if (left < THERE) {
                getNavigation().stop();
                face(nest);
                if (behind < AHEAD) {
                    arrive(nest);
                }
                return;
            }
            waiting = behind > (waiting ? CLOSE_BEHIND : AHEAD);
            if (waiting) {
                getNavigation().stop();
                getLookControl().setLookAt(owner, 30.0F, 30.0F);
                if (guideTicks % 60 == 0) {
                    playSound(AsianForests.SUN_BEAR_GRUNT.get(), 1.0F, getVoicePitch());
                }
                return;
            }
            if (--repath <= 0 || getNavigation().isDone()) {
                repath = 30;
                boolean onItsWay = left < 18.0 && getNavigation().moveTo(WayThere.planBeside(SunBearEntity.this, guidingTo, 6), 1.15);
                if (!onItsWay) {
                    Vec3 step = DefaultRandomPos.getPosTowards(SunBearEntity.this, 14, 7, nest, Math.PI / 3.0);
                    if (step == null) {
                        step = DefaultRandomPos.getPosTowards(SunBearEntity.this, 14, 7, nest, Math.PI / 1.5);
                    }
                    if (step != null) {
                        getNavigation().moveTo(step.x, step.y, step.z, 1.15);
                    }
                }
            }
        }

        private void arrive(Vec3 nest) {
            if (level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.WAX_ON, nest.x, nest.y, nest.z, 24, 0.5, 0.5, 0.5, 0.0);
                level.playSound(null, BlockPos.containing(nest), SoundEvents.BEEHIVE_DRIP, SoundSource.NEUTRAL, 1.5F, 1.0F);
                playSound(AsianForests.SUN_BEAR_GRUNT.get(), 1.2F, 1.2F);
            }
            guidingTo = null;
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }
}
