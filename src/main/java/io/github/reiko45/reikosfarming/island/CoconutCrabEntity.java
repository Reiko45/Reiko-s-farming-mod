package io.github.reiko45.reikosfarming.island;

import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.savanna.Ease;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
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
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * A coconut crab, the biggest there is on land: as big as a cat, blue, violet or red, with claws that open coconuts.
 *
 * <ul>
 *   <li>By day it lies half buried in the sand. At night it climbs palms, snips off ripe coconuts, comes down after them, and cracks one
 *       open, leaving Coir and a Coconut Shell. A young one wears half a coconut over its soft back till it's grown.</li>
 *   <li>They call it the robber crab. A wild one carries off shiny things and tools left lying about to where it sleeps, and drops them
 *       there when it's looked them over.</li>
 *   <li>Coconuts win it over. A tame one tidies up at night: whatever's lying about round its home goes in the chest or barrel
 *       next to it, coconuts it has picked and all. Touch it with an empty hand and it stays where it is, and lives there from then on.</li>
 *   <li>Come too near a wild one, and it holds up its claws; touch it, and it pinches. It can't swim.</li>
 * </ul>
 */
public class CoconutCrabEntity extends TamableAnimal {
    public static final List<String> COATS = List.of("blue", "violet", "red");
    /** How far off it goes for a coconut or something lying about, and how high it climbs, in blocks. */
    public static final int SEARCH = 14;
    public static final int CLIMB = 14;
    /** How long it takes to crack a coconut open, and to look something it has taken over, in ticks. */
    public static final int CRACK_TIME = 100;
    public static final int KEEP_TIME = 1200;
    /** How near its home a chest has to be for it to use it, in blocks. */
    public static final int CHEST_RANGE = 4;
    /** From how near someone has it holding up its claws, and how hard it pinches. */
    public static final double THREAT_RANGE = 3.0;
    public static final float PINCH = 2.0F;
    /** How long it is after a meal before it wants another, in ticks. */
    public static final int HUNGER_TIME = 8000;
    /** How many there may be round a palm before no more come to it, and in what range. */
    private static final int ENOUGH = 2;
    private static final double CROWD_RANGE = 32.0;
    private static final double CLIMB_SPEED = 0.07;

    /** What it's doing with itself, for drawing. */
    public enum Action {
        NONE, RESTING, CLIMBING, CRACKING, THREATENING
    }

    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(CoconutCrabEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ACTION = SynchedEntityData.defineId(CoconutCrabEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> DATA_CARRIED = SynchedEntityData.defineId(CoconutCrabEntity.class, EntityDataSerializers.ITEM_STACK);

    /** Where it sleeps, and where it takes things. */
    @Nullable
    private BlockPos home;
    private long hungryAt;
    /** It's on its way to something it has seen lying about, so it won't climb for more just now. */
    private boolean fetching;
    private int keepTicks;
    /** Not saved. */
    private int snipped;
    private int cracked;
    private int taken;
    private int tidied;
    private final Ease resting = new Ease(0.05F);
    private final Ease climbing = new Ease(0.12F);
    private final Ease cracking = new Ease(0.1F);
    private final Ease threatening = new Ease(0.15F);

    public CoconutCrabEntity(EntityType<? extends CoconutCrabEntity> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, -1.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 8.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 16.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ATTACK_DAMAGE, PINCH)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    /** At night a crab may come to a palm with coconuts on it by itself, if it's by the sea and there aren't any about yet. */
    static void comeToPalm(ServerLevel level, BlockPos coconuts, RandomSource random) {
        if (!level.isNight() || random.nextDouble() >= Islands.coconutCrabArrivalChance() || !level.getBiome(coconuts).is(Islands.COCONUT_CRABS_COME_IN)
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)
                || level.getEntitiesOfClass(CoconutCrabEntity.class, new AABB(coconuts).inflate(CROWD_RANGE)).size() >= ENOUGH) {
            return;
        }
        for (int tries = 0; tries < 12; tries++) {
            BlockPos at = coconuts.offset(random.nextInt(13) - 6, 0, random.nextInt(13) - 6);
            BlockPos ground = footOf(level, at);
            if (ground != null && !at.equals(coconuts) && level.getBlockState(ground).isAir() && level.canSeeSky(ground)
                    && level.getNearestPlayer(ground.getX(), ground.getY(), ground.getZ(), 6.0, false) == null) {
                Islands.COCONUT_CRAB.get().spawn(level, ground, MobSpawnType.EVENT);
                return;
            }
        }
    }

    /** The spot on the ground under {@code pos}, no more than {@value #CLIMB} blocks down, or null. */
    @Nullable
    private static BlockPos footOf(Level level, BlockPos pos) {
        BlockPos.MutableBlockPos at = pos.mutable();
        for (int down = 0; down <= CLIMB; down++) {
            BlockState below = level.getBlockState(at.below());
            if (!below.getFluidState().isEmpty()) {
                return null;
            }
            if (below.isFaceSturdy(level, at.below(), Direction.UP)) {
                return at.immutable();
            }
            if (!below.getCollisionShape(level, at.below()).isEmpty()) {
                return null;
            }
            at.move(Direction.DOWN);
        }
        return null;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new ClimbGoal());
        goalSelector.addGoal(2, new SitGoal());
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(5, new ThreatenGoal());
        goalSelector.addGoal(6, new CrackGoal());
        goalSelector.addGoal(7, new StoreGoal());
        goalSelector.addGoal(8, new FetchGoal());
        goalSelector.addGoal(9, new RestGoal());
        goalSelector.addGoal(10, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(12, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, 0);
        builder.define(DATA_ACTION, 0);
        builder.define(DATA_CARRIED, ItemStack.EMPTY);
    }

    // --- What it is and what it's doing

    public String getCoat() {
        int coat = entityData.get(DATA_COAT);
        return COATS.get(coat >= 0 && coat < COATS.size() ? coat : 0);
    }

    public void setCoat(String name) {
        entityData.set(DATA_COAT, Math.max(0, COATS.indexOf(name)));
    }

    /** What it's doing. Works on the client too. */
    public Action getAction() {
        int action = entityData.get(DATA_ACTION);
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    private void act(Action action) {
        entityData.set(DATA_ACTION, action.ordinal());
    }

    /** What it has in its claws, or nothing. Works on the client too. */
    public ItemStack getCarried() {
        return entityData.get(DATA_CARRIED);
    }

    public void carry(ItemStack stack) {
        entityData.set(DATA_CARRIED, stack);
        keepTicks = 0;
    }

    /** It lets go of what it's carrying. */
    public void dropCarried() {
        if (!getCarried().isEmpty()) {
            ItemEntity item = spawnAtLocation(getCarried());
            if (item != null) {
                item.setPickUpDelay(10);
            }
            carry(ItemStack.EMPTY);
        }
    }

    @Nullable
    public BlockPos getHome() {
        return home;
    }

    public void setHome(@Nullable BlockPos home) {
        this.home = home == null ? null : home.immutable();
    }

    /** Whether it's up and about: at night. */
    public boolean isOut() {
        return level().isNight();
    }

    public boolean isHungry() {
        return level().getGameTime() >= hungryAt;
    }

    public void setHungry(boolean hungry) {
        hungryAt = hungry ? 0L : level().getGameTime() + HUNGER_TIME;
    }

    /** How many bunches it has snipped, coconuts it has cracked, and things it has carried off and put away. Not saved. */
    public int snipped() {
        return snipped;
    }

    public int cracked() {
        return cracked;
    }

    public int taken() {
        return taken;
    }

    public int tidied() {
        return tidied;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Islands.COCONUT_CRAB_FOOD);
    }

    private static boolean isCoconut(ItemStack stack) {
        return stack.is(CoconutPalms.WHOLE);
    }

    // --- With people

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isFood(stack)) {
            if (isTame() || isBaby()) {
                InteractionResult result = super.mobInteract(player, hand);
                if (!result.consumesAction() && getHealth() < getMaxHealth()) {
                    usePlayerItem(player, hand, stack);
                    heal(4.0F);
                    crunch(stack);
                    return InteractionResult.sidedSuccess(level().isClientSide());
                }
                return result;
            }
            if (!level().isClientSide()) {
                crunch(stack);
                usePlayerItem(player, hand, stack);
                setHungry(false);
                if (random.nextDouble() < Islands.coconutCrabTameChance() && !EventHooks.onAnimalTame(this, player)) {
                    tame(player);
                    setHome(blockPosition());
                    act(Action.NONE);
                    level().broadcastEntityEvent(this, (byte) 7);
                } else {
                    level().broadcastEntityEvent(this, (byte) 6);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (stack.isEmpty() && hand == InteractionHand.MAIN_HAND && !isBaby()) {
            if (!level().isClientSide()) {
                touchedBy(player);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    private void touchedBy(Player player) {
        if (!isTame()) {
            if (getAction() != Action.CLIMBING) {
                player.hurt(damageSources().mobAttack(this), PINCH);
                playSound(Islands.CRAB_CLICK.get(), 1.0F, getVoicePitch());
            }
        } else if (isOwnedBy(player)) {
            setOrderedToSit(!isOrderedToSit());
            getNavigation().stop();
            setHome(blockPosition());
            player.displayClientMessage(Component.translatable("entity.reikosfarming.coconut_crab." + (isOrderedToSit() ? "stays" : chest() != null ? "tidies" : "roams")), true);
        }
    }

    private void crunch(ItemStack stack) {
        playSound(Islands.CRAB_CRACK.get(), 0.8F, getVoicePitch());
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, stack.copyWithCount(1)), getX(), getY() + 0.3, getZ(), 8, 0.2, 0.1, 0.2, 0.05);
        }
    }

    /** Hurt, it lets go of whatever it has and gets out of the tree. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide()) {
            dropCarried();
            setNoGravity(false);
            if (isTame()) {
                setOrderedToSit(false);
            }
        }
        return hurt;
    }

    // --- Its chest

    /** The chest or barrel nearest its home that it puts things in, or null if it has none. */
    @Nullable
    public BlockPos chest() {
        if (!isTame() || home == null || !level().isLoaded(home)) {
            return null;
        }
        BlockPos best = null;
        for (BlockPos pos : BlockPos.betweenClosed(home.offset(-CHEST_RANGE, -1, -CHEST_RANGE), home.offset(CHEST_RANGE, 2, CHEST_RANGE))) {
            if (level().getBlockState(pos).is(Islands.COCONUT_CRAB_CHESTS) && (best == null || pos.distSqr(home) < best.distSqr(home))) {
                best = pos.immutable();
            }
        }
        return best;
    }

    /** Puts {@code stack} in the chest at {@code pos}, or only sees whether it would go in. Returns what's left of it. */
    private ItemStack store(BlockPos pos, ItemStack stack, boolean simulate) {
        IItemHandler chest = level().getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
        return chest == null ? stack : ItemHandlerHelper.insertItemStacked(chest, stack, simulate);
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            Action action = getAction();
            resting.tick(action == Action.RESTING || isInSittingPose());
            climbing.tick(action == Action.CLIMBING);
            cracking.tick(action == Action.CRACKING);
            threatening.tick(action == Action.THREATENING);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (home == null && onGround()) {
            setHome(blockPosition());
        }
        if (!getCarried().isEmpty() && !isTame() && !isCoconut(getCarried()) && ++keepTicks >= KEEP_TIME) {
            dropCarried(); // it isn't good to eat after all
        }
    }

    /** Client side: how far it's dug in, up a palm, at a coconut, or holding up its claws, each 0 to 1. */
    public float getResting(float partialTick) {
        return resting.at(partialTick);
    }

    public float getClimbing(float partialTick) {
        return climbing.at(partialTick);
    }

    public float getCracking(float partialTick) {
        return cracking.at(partialTick);
    }

    public float getThreatening(float partialTick) {
        return threatening.at(partialTick);
    }

    // --- The rest

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        entityData.set(DATA_COAT, random.nextInt(COATS.size()));
        AttributeInstance scale = getAttribute(Attributes.SCALE);
        if (scale != null) {
            scale.setBaseValue(0.85 + random.nextDouble() * 0.35);
        }
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        CoconutCrabEntity young = Islands.COCONUT_CRAB.get().create(level);
        if (young != null) {
            young.setCoat(partner instanceof CoconutCrabEntity other && random.nextBoolean() ? other.getCoat() : getCoat());
            if (isTame() && getOwnerUUID() != null) {
                young.setOwnerUUID(getOwnerUUID());
                young.setTame(true, true);
                young.setHome(home);
            }
        }
        return young;
    }

    /** Grown, its back is hard, and it leaves its coconut behind. */
    @Override
    protected void ageBoundaryReached() {
        super.ageBoundaryReached();
        if (!isBaby() && !level().isClientSide() && level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
            spawnAtLocation(CoconutPalms.COCONUT_SHELL.get());
        }
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        dropCarried();
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return getAction() == Action.RESTING ? null : Islands.CRAB_CLICK.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 300;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Islands.CRAB_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Islands.CRAB_HURT.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.SPIDER_STEP, 0.12F, 1.4F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", getCoat());
        tag.putLong("HungryAt", hungryAt);
        if (home != null) {
            tag.put("Home", NbtUtils.writeBlockPos(home));
        }
        if (!getCarried().isEmpty()) {
            tag.put("Carried", getCarried().save(registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(tag.getString("Coat"));
        hungryAt = tag.getLong("HungryAt");
        home = NbtUtils.readBlockPos(tag, "Home").orElse(null);
        carry(tag.contains("Carried") ? ItemStack.parseOptional(registryAccess(), tag.getCompound("Carried")) : ItemStack.EMPTY);
        setNoGravity(false); // one that was up a palm comes down
    }

    // --- Goals

    /** Told to stay, it sits where it is. */
    private final class SitGoal extends Goal {
        SitGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isTame() && isOrderedToSit() && onGround();
        }

        @Override
        public void start() {
            getNavigation().stop();
            setInSittingPose(true);
        }

        @Override
        public void stop() {
            setInSittingPose(false);
        }
    }

    /** Whether it could do with something from a palm: for its supper, or to put away. */
    private boolean wantsCoconuts() {
        return isOut() && !isBaby() && !isInLove() && !isLeashed() && getCarried().isEmpty() && !isOrderedToSit() && (isHungry() || isTame() && chest() != null);
    }

    /** At night it goes to a palm with ripe coconuts, climbs it, snips them off, and comes down again. */
    private final class ClimbGoal extends Goal {
        @Nullable
        private BlockPos coconuts;
        @Nullable
        private BlockPos foot;
        private int ticks;
        private int cutting;
        private boolean up;
        private long nextLook;

        ClimbGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (level().getGameTime() < nextLook || fetching || !wantsCoconuts() || !onGround() || random.nextInt(reducedTickDelay(20)) != 0) {
                return false;
            }
            nextLook = level().getGameTime() + 100;
            List<BlockPos> found = new ArrayList<>();
            BlockPos at = blockPosition();
            for (BlockPos pos : BlockPos.betweenClosed(at.offset(-SEARCH, 1, -SEARCH), at.offset(SEARCH, CLIMB, SEARCH))) {
                if (CoconutsBlock.isRipe(level().getBlockState(pos))) {
                    found.add(pos.immutable());
                }
            }
            found.sort(Comparator.comparingDouble(pos -> pos.distSqr(at)));
            for (BlockPos pos : found.subList(0, Math.min(4, found.size()))) {
                BlockPos under = footOf(level(), pos);
                Path way = under == null ? null : WayThere.plan(CoconutCrabEntity.this, under, 0);
                if (way != null && way.canReach()) {
                    coconuts = pos;
                    foot = under;
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return coconuts != null && foot != null && ticks < 900 && !isInWater() && (up || CoconutsBlock.isRipe(level().getBlockState(coconuts)));
        }

        @Override
        public boolean isInterruptable() {
            return !up;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            cutting = 0;
            up = false;
            walk();
        }

        private void walk() {
            if (foot != null) {
                getNavigation().moveTo(WayThere.plan(CoconutCrabEntity.this, foot, 0), 1.0);
            }
        }

        @Override
        public void tick() {
            if (coconuts == null || foot == null) {
                return;
            }
            ticks++;
            Vec3 at = Vec3.atBottomCenterOf(foot);
            if (!up) {
                double flat = position().subtract(at).horizontalDistance();
                if (flat > 0.35) {
                    if (getNavigation().isDone()) {
                        if (flat < 0.9) { // any further off and the trunk may be in between
                            getMoveControl().setWantedPosition(at.x, at.y, at.z, 0.8);
                        } else if (ticks % 10 == 0) {
                            walk();
                        }
                    }
                    return;
                }
                getNavigation().stop();
                up = true;
                setNoGravity(true);
                act(Action.CLIMBING);
            }
            BlockState bunch = level().getBlockState(coconuts);
            boolean cut = !CoconutsBlock.isRipe(bunch);
            // Its back to the open, and its head up the trunk.
            Direction trunk = bunch.is(CoconutPalms.COCONUTS) ? bunch.getValue(CoconutsBlock.FACING) : getDirection();
            setYRot(trunk.toYRot());
            yBodyRot = yHeadRot = getYRot();
            double goal = cut ? at.y : coconuts.getY() - getBbHeight() * 0.5;
            double off = goal - getY();
            Vec3 in = at.subtract(position()).multiply(0.3, 0.0, 0.3);
            setDeltaMovement(in.x, Mth.clamp(off, -CLIMB_SPEED * 1.4, CLIMB_SPEED), in.z);
            hasImpulse = true;
            if (ticks % 9 == 0) {
                playSound(SoundEvents.SPIDER_STEP, 0.2F, 1.2F);
            }
            if (!cut && Math.abs(off) < 0.1 && ++cutting >= 40) {
                CoconutsBlock.drop(level(), coconuts);
                playSound(Islands.CRAB_CRACK.get(), 0.7F, 1.3F);
                snipped++;
            } else if (!cut && cutting > 0 && cutting % 12 == 0) {
                playSound(Islands.CRAB_CLICK.get(), 0.7F, 1.0F);
            }
            if (cut && off > -0.1) {
                coconuts = null; // down again
            }
        }

        @Override
        public void stop() {
            setNoGravity(false);
            if (getAction() == Action.CLIMBING) {
                act(Action.NONE);
            }
            getNavigation().stop();
            nextLook = level().getGameTime() + 100; // it sees to what it has cut down first
            coconuts = null;
            foot = null;
            up = false;
        }
    }

    /** With a coconut in its claws and nobody to put it away for, it hammers it open and eats it. */
    private final class CrackGoal extends Goal {
        private int ticks;

        CrackGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return isCoconut(getCarried()) && isHungry() && onGround() && !isInWater();
        }

        @Override
        public boolean canContinueToUse() {
            return isCoconut(getCarried()) && !isInWater() && ticks < CRACK_TIME + 5;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().stop();
            act(Action.CRACKING);
        }

        @Override
        public void tick() {
            if (++ticks % 16 == 0) {
                crunch(getCarried());
            }
            if (ticks >= CRACK_TIME) {
                carry(ItemStack.EMPTY);
                spawnAtLocation(CoconutPalms.COCONUT_SHELL.get());
                spawnAtLocation(CoconutPalms.COIR.get());
                heal(6.0F);
                setHungry(false);
                cracked++;
            }
        }

        @Override
        public void stop() {
            act(Action.NONE);
        }
    }

    /** What it takes away: something put in its claws, for the chest by its home, or off to where it sleeps. */
    private final class StoreGoal extends Goal {
        @Nullable
        private BlockPos to;
        private boolean chest;
        private int ticks;

        StoreGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (getCarried().isEmpty() || isCoconut(getCarried()) && isHungry() || home == null) {
                return false;
            }
            BlockPos store = chest();
            chest = store != null;
            to = chest ? store : home;
            if (chest && store(to, getCarried(), true).getCount() == getCarried().getCount()) {
                dropCarried(); // it's full
                return false;
            }
            return chest || !blockPosition().closerThan(home, 1.6);
        }

        @Override
        public boolean canContinueToUse() {
            return to != null && !getCarried().isEmpty() && ticks < 600;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void tick() {
            if (to == null) {
                return;
            }
            Vec3 at = Vec3.atBottomCenterOf(to);
            getLookControl().setLookAt(at.add(0.0, 0.5, 0.0));
            if (position().subtract(at).horizontalDistance() < (chest ? 1.7 : 1.0) && Math.abs(getY() - at.y) < 2.0) {
                getNavigation().stop();
                if (chest) {
                    ItemStack left = store(to, getCarried(), false);
                    if (left.getCount() < getCarried().getCount()) {
                        tidied++;
                        playSound(SoundEvents.BARREL_CLOSE, 0.4F, 1.3F);
                    }
                    carry(left);
                    dropCarried();
                }
                to = null;
                return;
            }
            if (ticks++ % 20 == 0) {
                Path way = chest ? WayThere.planBeside(CoconutCrabEntity.this, to, 0) : WayThere.plan(CoconutCrabEntity.this, to, 1);
                if (way == null || !getNavigation().moveTo(way, 1.0)) {
                    if (ticks > 60) {
                        to = null;
                    }
                }
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
            if (to != null && chest) {
                dropCarried(); // it can't get there
            }
        }
    }

    /** Whether it would pick {@code item} up: coconuts, when it's hungry; a wild one, treasure; a tame one, anything lying round its home. */
    public boolean wants(ItemEntity item) {
        ItemStack stack = item.getItem();
        if (!item.isAlive() || stack.isEmpty() || item.hasPickUpDelay() || item.isInWater()) {
            return false;
        }
        if (isCoconut(stack) && isHungry()) {
            return true;
        }
        if (!isTame()) {
            return Islands.coconutCrabsTakeThings() && stack.is(Islands.COCONUT_CRAB_TREASURES) && home != null && item.distanceToSqr(Vec3.atCenterOf(home)) > 9.0
                    && EventHooks.canEntityGrief(level(), CoconutCrabEntity.this);
        }
        int radius = Islands.coconutCrabTidyRadius();
        BlockPos store = home == null || radius <= 0 || !item.blockPosition().closerThan(home, radius) ? null : chest();
        return store != null && store(store, stack, true).getCount() < stack.getCount();
    }

    /** At night it goes and picks up what it {@link #wants}. */
    private final class FetchGoal extends Goal {
        @Nullable
        private ItemEntity item;
        private int ticks;
        private long nextLook;

        FetchGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isOut() || isBaby() || isInLove() || isLeashed() || !getCarried().isEmpty() || level().getGameTime() < nextLook) {
                return false;
            }
            nextLook = level().getGameTime() + 20 + random.nextInt(20);
            int range = Math.max(SEARCH, isTame() ? Islands.coconutCrabTidyRadius() : 0);
            item = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(range, 4.0, range), CoconutCrabEntity.this::wants).stream()
                    .sorted(Comparator.comparingDouble(CoconutCrabEntity.this::distanceToSqr)).limit(3).filter(this::canGetTo).findFirst().orElse(null);
            return item != null;
        }

        private boolean canGetTo(ItemEntity item) {
            Path way = WayThere.plan(CoconutCrabEntity.this, item.blockPosition(), 1);
            return way != null && way.canReach();
        }

        @Override
        public boolean canContinueToUse() {
            return item != null && ticks < 500 && wants(item);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            fetching = true;
        }

        @Override
        public void tick() {
            if (item == null) {
                return;
            }
            getLookControl().setLookAt(item);
            if (distanceToSqr(item) < 1.2 * 1.2) {
                boolean coconut = isCoconut(item.getItem());
                take(item, coconut && isHungry() || !isTame() ? 1 : item.getItem().getCount());
                item = null;
                return;
            }
            if (ticks++ % 15 == 0) {
                getNavigation().moveTo(WayThere.plan(CoconutCrabEntity.this, item.blockPosition(), 0), 1.1);
            } else if (getNavigation().isDone() && distanceToSqr(item) < 4.0 && hasLineOfSight(item)) {
                getMoveControl().setWantedPosition(item.getX(), item.getY(), item.getZ(), 0.9);
            }
        }

        @Override
        public void stop() {
            fetching = false;
            item = null;
            getNavigation().stop();
        }
    }

    /** It takes {@code count} of {@code item} in its claws. */
    public void take(ItemEntity item, int count) {
        carry(item.getItem().split(count));
        if (item.getItem().isEmpty()) {
            item.discard();
        }
        taken++;
        playSound(Islands.CRAB_CLICK.get(), 0.8F, getVoicePitch());
    }

    /** Somebody's too close to a wild one: it backs up against nothing, and holds up its claws. */
    private final class ThreatenGoal extends Goal {
        @Nullable
        private LivingEntity near;

        ThreatenGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (isTame() || isBaby() || !onGround()) {
                return false;
            }
            near = level().getNearestPlayer(getX(), getY(), getZ(), THREAT_RANGE, player -> EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)
                    && !player.isShiftKeyDown() && player instanceof LivingEntity living && !isFood(living.getMainHandItem()) && !isFood(living.getOffhandItem()));
            return near != null;
        }

        @Override
        public void start() {
            getNavigation().stop();
            act(Action.THREATENING);
            playSound(Islands.CRAB_CLICK.get(), 1.0F, 0.8F);
        }

        @Override
        public void tick() {
            if (near != null) {
                getLookControl().setLookAt(near, 40.0F, 30.0F);
                yBodyRot = Mth.rotLerp(0.4F, yBodyRot, yHeadRot);
            }
        }

        @Override
        public void stop() {
            act(Action.NONE);
        }
    }

    /** By day it goes home and digs itself in. */
    private final class RestGoal extends Goal {
        private int ticks;

        RestGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !isOut() && !isInLove() && !isInWater() && !isLeashed() && onGround() && home != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void tick() {
            if (home == null || getAction() == Action.RESTING) {
                return;
            }
            boolean there = blockPosition().closerThan(home, 1.6);
            if (there || ticks > 400) {
                getNavigation().stop();
                act(Action.RESTING);
                playSound(SoundEvents.SAND_PLACE, 0.6F, 0.8F);
            } else if (ticks % 40 == 0) {
                Path way = WayThere.plan(CoconutCrabEntity.this, home, 1);
                if (way != null) {
                    getNavigation().moveTo(way, 0.9);
                }
            }
            ticks++;
        }

        @Override
        public void stop() {
            act(Action.NONE);
        }
    }
}
