package io.github.reiko45.reikosfarming.highland;

import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.jungle.ClimbingAnimal;
import io.github.reiko45.reikosfarming.squirrel.Squirrels;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A spectacled bear, the only bear of the Andes: black and shaggy, with cream-coloured rings round its eyes that run down to its throat, and
 * no two marked the same ({@link #COATS}). See {@link Highlands}.
 *
 * <ul>
 *   <li>It lives on fruit, and it's shy: anyone it doesn't know, or anything with teeth, and it's up the nearest tree.</li>
 *   <li>It gets up on its hind legs against a tree and shakes it till the fruit comes down, with whatever else was in the leaves
 *       ({@link #shake}), once every {@code spectacledBearShakeTime} ticks. It has one of them itself.</li>
 *   <li>The seeds go where it goes: often as not a sapling comes up after its meal ({@code spectacledBearSeedChance}).</li>
 *   <li>Fruit wins it over. A tame one sits or follows, and two that are fed have a cub.</li>
 * </ul>
 */
public class SpectacledBearEntity extends ClimbingAnimal {
    /** How close a stranger may come, and anything it's afraid of, in blocks. */
    public static final double STRANGER_RANGE = 6.0;
    public static final double THREAT_RANGE = 9.0;
    /** How long it shakes a tree, and how long it sits over its fruit, in ticks. */
    public static final int SHAKE_TIME = 60;
    public static final int EAT_TIME = 80;
    /** How many of a tree's leaves a shake gets something out of, and how near the trunk and how high up they are. */
    public static final int LEAVES = 20;
    private static final int LEAF_REACH = 3;
    private static final int LEAF_HEIGHT = 10;
    /** How many leaves there have to be for a tree to be worth it. */
    private static final int ENOUGH_LEAVES = 6;
    /** How far from its meal a sapling may come up, in blocks. */
    private static final int SEED_RANGE = 5;
    /** The names of the marks on their faces. */
    public static final List<String> COATS = List.of("spectacles", "crescents", "bib", "pale");

    /** What it's doing. */
    public enum Action {
        NONE, SHAKING, EATING
    }

    private static final EntityDataAccessor<Byte> DATA_COAT = SynchedEntityData.defineId(SpectacledBearEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(SpectacledBearEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<ItemStack> DATA_MEAL = SynchedEntityData.defineId(SpectacledBearEntity.class, EntityDataSerializers.ITEM_STACK);

    private long nextShake;
    private int alarm;
    /** Trees shaken, meals had and saplings that have come up after it. Not saved. */
    private int shakes;
    private int meals;
    private int saplings;
    /** Client side: how far up on its hind legs it is, and how far sat down. */
    private float up;
    private float oldUp;
    private float sat;
    private float oldSat;

    public SpectacledBearEntity(EntityType<? extends SpectacledBearEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 28.0)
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
        goalSelector.addGoal(5, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(6, new FruitGoal());
        goalSelector.addGoal(7, new FollowOwnerGoal(this, 1.2, 10.0F, 3.0F));
        goalSelector.addGoal(8, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(9, new NapUpGoal());
        goalSelector.addGoal(10, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(12, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, (byte) 0);
        builder.define(DATA_ACTION, (byte) 0);
        builder.define(DATA_MEAL, ItemStack.EMPTY);
    }

    // --- What it looks like and what it's doing

    public String coat() {
        int coat = entityData.get(DATA_COAT);
        return COATS.get(coat >= 0 && coat < COATS.size() ? coat : 0);
    }

    public void setCoat(String coat) {
        entityData.set(DATA_COAT, (byte) Math.max(0, COATS.indexOf(coat)));
    }

    public Action getAction() {
        int action = entityData.get(DATA_ACTION);
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    private void setAction(Action action) {
        entityData.set(DATA_ACTION, (byte) action.ordinal());
    }

    /** The fruit in its paws while it eats, or nothing. Works on the client too. */
    public ItemStack getMeal() {
        return entityData.get(DATA_MEAL);
    }

    public int shakes() {
        return shakes;
    }

    public int meals() {
        return meals;
    }

    public int saplings() {
        return saplings;
    }

    /** It won't think of shaking a tree before game time {@code time}. */
    public void setNextShake(long time) {
        nextShake = time;
    }

    /** How far up on its hind legs it is, 0 to 1. Client side. */
    public float getUp(float partialTick) {
        return Mth.lerp(partialTick, oldUp, up);
    }

    /** How far sat down it is, 0 to 1. Client side. */
    public float getSat(float partialTick) {
        return Mth.lerp(partialTick, oldSat, sat);
    }

    // --- Fear

    @Override
    public boolean isScary(LivingEntity entity) {
        if (entity instanceof Player player) {
            return !isTame() && !player.isSpectator() && !player.isCreative() && !player.isCrouching() && !player.isHolding(this::isFood)
                    && distanceToSqr(player) < STRANGER_RANGE * STRANGER_RANGE;
        }
        return entity.getType().is(Highlands.SPECTACLED_BEAR_THREATS) && !entity.isBaby()
                || entity instanceof Enemy && entity instanceof Mob mob && mob.getTarget() == this;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide()) {
            setAsleep(false);
            setOrderedToSit(false);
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
            up = Mth.clamp(up + (getAction() == Action.SHAKING || isClimbing() ? 0.12F : -0.12F), 0.0F, 1.0F);
            sat = Mth.clamp(sat + (getAction() == Action.EATING || isInSittingPose() ? 0.12F : -0.12F), 0.0F, 1.0F);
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

    // --- Trees

    /** The leaves of the tree whose foot is at {@code trunk}, near enough to the trunk to feel it. */
    public List<BlockPos> leavesOf(BlockPos trunk) {
        List<BlockPos> leaves = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(trunk.offset(-LEAF_REACH, 1, -LEAF_REACH), trunk.offset(LEAF_REACH, LEAF_HEIGHT, LEAF_REACH))) {
            if (level().getBlockState(pos).is(BlockTags.LEAVES)) {
                leaves.add(pos.immutable());
            }
        }
        return leaves;
    }

    /** The nearest tree worth shaking that it can walk up to, or null. */
    @Nullable
    public BlockPos findFruitTree() {
        BlockPos trunk = findTrunk();
        if (trunk == null || leavesOf(trunk).size() < ENOUGH_LEAVES) {
            return null;
        }
        var way = WayThere.planBeside(this, trunk, 0);
        return way != null && way.canReach() ? trunk : null;
    }

    /**
     * It has shaken the tree at {@code trunk} for all it's worth: down come fruit ({@link Highlands#BEAR_SHAKE_LOOT}) and what a score of the
     * leaves would've dropped. The leaves stay where they are. Returns what fell.
     */
    public List<ItemEntity> shake(ServerLevel level, BlockPos trunk) {
        shakes++;
        nextShake = level.getGameTime() + Highlands.bearShakeTime();
        List<ItemEntity> fallen = new ArrayList<>();
        List<BlockPos> leaves = leavesOf(trunk);
        if (leaves.isEmpty()) {
            return fallen;
        }
        Collections.shuffle(leaves, new java.util.Random(random.nextLong()));
        for (ItemStack fruit : Highlands.forage(level, this, Highlands.BEAR_SHAKE_LOOT)) {
            fallen.add(fall(level, leaves.get(random.nextInt(leaves.size())), fruit));
        }
        for (BlockPos leaf : leaves.subList(0, Math.min(LEAVES, leaves.size()))) {
            BlockState state = level.getBlockState(leaf);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), leaf.getX() + 0.5, leaf.getY(), leaf.getZ() + 0.5, 3, 0.4, 0.1, 0.4, 0.0);
            for (ItemStack drop : Block.getDrops(state, level, leaf, null)) {
                fallen.add(fall(level, leaf, drop));
            }
        }
        level.playSound(null, trunk.above(3), SoundEvents.AZALEA_LEAVES_BREAK, SoundSource.BLOCKS, 1.2F, 0.7F);
        return fallen;
    }

    private static ItemEntity fall(ServerLevel level, BlockPos leaf, ItemStack stack) {
        // Out from under the leaves, or it'd sit on top of the ones below.
        BlockPos.MutableBlockPos at = leaf.mutable();
        while (level.getBlockState(at).is(BlockTags.LEAVES) && leaf.getY() - at.getY() < LEAF_HEIGHT) {
            at.move(0, -1, 0);
        }
        ItemEntity item = new ItemEntity(level, at.getX() + 0.5, at.getY() + 0.3, at.getZ() + 0.5, stack, 0.0, 0.0, 0.0);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
        return item;
    }

    /** It has finished {@code fruit} by the tree at {@code trunk}. A seed in it may come up, or one of the tree's own. Returns where, or null. */
    @Nullable
    public BlockPos finishMeal(ServerLevel level, ItemStack fruit, @Nullable BlockPos trunk) {
        meals++;
        heal(4.0F);
        if (random.nextDouble() >= Highlands.bearSeedChance() || !EventHooks.canEntityGrief(level, this)) {
            return null;
        }
        Block sapling = Squirrels.sproutOf(fruit);
        if (sapling == null && trunk != null) {
            sapling = saplingOf(level, trunk);
        }
        BlockPos spot = sapling == null ? null : Squirrels.plantNear(level, blockPosition(), sapling, SEED_RANGE, random);
        if (spot != null) {
            saplings++;
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, spot.getX() + 0.5, spot.getY() + 0.5, spot.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.0);
        }
        return spot;
    }

    /** The sapling that grows into the tree at {@code trunk}, going by the name of its leaves, or null. */
    @Nullable
    private Block saplingOf(ServerLevel level, BlockPos trunk) {
        for (BlockPos leaf : leavesOf(trunk)) {
            ResourceLocation name = BuiltInRegistries.BLOCK.getKey(level.getBlockState(leaf).getBlock());
            if (name.getPath().endsWith("_leaves")) {
                Block sapling = BuiltInRegistries.BLOCK.get(name.withPath(path -> path.substring(0, path.length() - "_leaves".length()) + "_sapling"));
                if (sapling != Blocks.AIR && sapling.defaultBlockState().is(BlockTags.SAPLINGS)) {
                    return sapling;
                }
            }
        }
        return null;
    }

    // --- People

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Highlands.SPECTACLED_BEAR_FOOD);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean client = level().isClientSide();
        if (isFood(stack) && (!isTame() || getHealth() < getMaxHealth())) {
            if (!client) {
                setAsleep(false);
                playSound(SoundEvents.PANDA_EAT, 0.9F, 0.8F);
                stack.consume(1, player);
                if (isTame()) {
                    heal(4.0F);
                } else if (random.nextInt(4) == 0 && !EventHooks.onAnimalTame(this, player)) {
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
                jumping = false;
                getNavigation().stop();
            }
            return InteractionResult.sidedSuccess(client);
        }
        return result;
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
        SpectacledBearEntity cub = Highlands.SPECTACLED_BEAR.get().create(level);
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

    /** Of all the bears it has the most to say for itself: it trills, and squeaks. */
    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() ? null : Highlands.SPECTACLED_BEAR_TRILL.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Highlands.SPECTACLED_BEAR_HUFF.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Highlands.SPECTACLED_BEAR_HUFF.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.POLAR_BEAR_STEP, 0.12F, 1.0F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", coat());
        tag.putLong("NextShake", nextShake);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(tag.getString("Coat"));
        nextShake = tag.getLong("NextShake");
    }

    // --- Goals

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
            playSound(Highlands.SPECTACLED_BEAR_HUFF.get(), 1.0F, getVoicePitch());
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

    /** At midday it climbs up and has a nap on a branch, if there's a tree about. */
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

    /** It goes up to a tree, gets up against it, shakes it, and sits down to what it fancies of what falls. */
    private final class FruitGoal extends Goal {
        @Nullable
        private BlockPos trunk;
        private int nextLook;
        private int ticks;
        private int shaking;
        private int eating;
        private boolean done;

        FruitGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        private boolean isAble() {
            return !isBaby() && !isAsleep() && !isInLove() && !isOrderedToSit() && !isLeashed() && !isPassenger() && alarm <= 0;
        }

        @Override
        public boolean canUse() {
            if (Highlands.bearShakeTime() <= 0 || level().getGameTime() < nextShake || !isAble() || !onGround() || isInWater() || --nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(80) + random.nextInt(40);
            trunk = findFruitTree();
            return trunk != null;
        }

        @Override
        public boolean canContinueToUse() {
            return trunk != null && !done && isAble() && ticks < 500 && level().getBlockState(trunk).is(BlockTags.LOGS);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            shaking = 0;
            eating = 0;
            done = false;
            walk();
        }

        private void walk() {
            if (trunk != null) {
                getNavigation().moveTo(WayThere.planBeside(SpectacledBearEntity.this, trunk, 0), 1.0);
            }
        }

        @Override
        public void tick() {
            if (trunk == null || done || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            if (eating > 0) {
                eat(level);
                return;
            }
            Vec3 at = Vec3.atBottomCenterOf(trunk);
            Vec3 to = at.subtract(position());
            if (shaking == 0 && to.horizontalDistance() > 1.75) {
                if (ticks % 20 == 0 || getNavigation().isDone()) {
                    walk();
                }
                return;
            }
            getNavigation().stop();
            float heading = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
            setYRot(Mth.approachDegrees(getYRot(), heading, 20.0F));
            yBodyRot = getYRot();
            getLookControl().setLookAt(at.x, getEyeY() + 1.5, at.z);
            setAction(Action.SHAKING);
            shaking++;
            if (shaking % 12 == 0) {
                BlockState log = level.getBlockState(trunk.above());
                playSound(log.getSoundType(level, trunk.above(), SpectacledBearEntity.this).getHitSound(), 0.8F, 0.6F);
                level.playSound(null, trunk.above(3), SoundEvents.AZALEA_LEAVES_HIT, SoundSource.BLOCKS, 1.0F, 0.7F);
            }
            if (shaking >= SHAKE_TIME) {
                pick(shake(level, trunk));
            }
        }

        /** It keeps the first of what fell that it likes. */
        private void pick(List<ItemEntity> fallen) {
            for (ItemEntity item : fallen) {
                if (isFood(item.getItem())) {
                    entityData.set(DATA_MEAL, item.getItem().copyWithCount(1));
                    ItemStack left = item.getItem().copy();
                    left.shrink(1);
                    if (left.isEmpty()) {
                        item.discard();
                    } else {
                        item.setItem(left);
                    }
                    setAction(Action.EATING);
                    eating = 1;
                    return;
                }
            }
            done = true;
        }

        private void eat(ServerLevel level) {
            if (++eating % 14 == 0) {
                Vec3 mouth = getEyePosition().add(Vec3.directionFromRotation(0.0F, yBodyRot).scale(0.7));
                level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, getMeal().isEmpty() ? new ItemStack(Items.APPLE) : getMeal()),
                        mouth.x, mouth.y - 0.2, mouth.z, 4, 0.1, 0.1, 0.1, 0.03);
                playSound(SoundEvents.PANDA_EAT, 0.6F, 0.8F + random.nextFloat() * 0.1F);
            }
            if (eating >= EAT_TIME) {
                finishMeal(level, getMeal(), trunk);
                done = true;
            }
        }

        @Override
        public void stop() {
            setAction(Action.NONE);
            entityData.set(DATA_MEAL, ItemStack.EMPTY);
            trunk = null;
            getNavigation().stop();
        }
    }
}
