package io.github.reiko45.reikosfarming.chipmunk;

import io.github.reiko45.reikosfarming.badger.Badgers;
import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import io.github.reiko45.reikosfarming.den.DenDweller;
import io.github.reiko45.reikosfarming.den.Dens;
import io.github.reiko45.reikosfarming.den.DigDenGoal;
import io.github.reiko45.reikosfarming.den.EnterDenGoal;
import io.github.reiko45.reikosfarming.squirrel.Squirrels;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A chipmunk: a tiny ground squirrel, chestnut with five dark stripes and two pale ones down its back, a striped face, and cheeks
 * that swell with all the seeds it can cram in. See {@link Chipmunks}.
 */
public class ChipmunkEntity extends Animal implements DenDweller {
    /** How many seeds and nuts its cheeks hold. */
    public static final int CHEEK_ROOM = 8;
    /** How near something scary comes before it bolts, in blocks. */
    public static final float FLEE_RANGE = 7.0F;
    /** How long it stays down its burrow after a fright, and to empty its cheeks, in ticks. */
    public static final int HIDE_TIME = 200;
    public static final int STASH_TIME = 60;
    /** How long it rummages in a clump of grass, in ticks. */
    public static final int RUMMAGE_TIME = 40;

    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(ChipmunkEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_CHEEKS = SynchedEntityData.defineId(ChipmunkEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(ChipmunkEntity.class, EntityDataSerializers.BYTE);

    /** What it's doing with its hands: nothing, rummaging or digging, or sitting up stuffing its cheeks. */
    public enum Action {
        NONE, DIGGING, STUFFING;

        static Action byId(int id) {
            Action[] actions = values();
            return id >= 0 && id < actions.length ? actions[id] : NONE;
        }
    }

    /** A chipmunk's fur. */
    public enum Coat {
        /** An eastern chipmunk: chestnut, with bold black and cream stripes. */
        EASTERN("eastern"),
        /** A least chipmunk of the pines: greyer, with narrow stripes. */
        LEAST("least"),
        /** A rare blonde one. */
        BLONDE("blonde");

        private final String name;

        Coat(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        public static Coat byId(int id) {
            Coat[] coats = values();
            return id >= 0 && id < coats.length ? coats[id] : EASTERN;
        }

        static Coat byName(String name) {
            for (Coat coat : values()) {
                if (coat.name.equals(name)) {
                    return coat;
                }
            }
            return EASTERN;
        }

        /** A wild one's coat: a least chipmunk in the pines, an eastern one elsewhere, and one in fifty blonde. */
        public static Coat wild(boolean pines, RandomSource random) {
            return random.nextInt(50) == 0 ? BLONDE : pines ? LEAST : EASTERN;
        }
    }

    private final List<ItemStack> cheeks = new ArrayList<>();
    @Nullable
    private BlockPos den;
    /** Ticks till it next rummages in the grass. */
    private int forageTime;
    /** Client side: how full its cheeks look, 0 to 1, and ticks since its action changed. */
    private float puff;
    private float puffO;
    private int actionTicks;
    private Action shownAction = Action.NONE;

    public ChipmunkEntity(EntityType<? extends ChipmunkEntity> type, Level level) {
        super(type, level);
        forageTime = level.getRandom().nextInt(200) + 40;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 5.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new EnterDenGoal<>(this, this::isThreatened, this::den, () -> 1.8, () -> level().getGameTime() + HIDE_TIME));
        goalSelector.addGoal(2, new PanicGoal(this, 1.8));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, LivingEntity.class, FLEE_RANGE, 1.4, 1.8, this::isScary));
        goalSelector.addGoal(4, new BreedGoal(this, 1.0));
        goalSelector.addGoal(5, new TemptGoal(this, 1.1, stack -> stack.is(Chipmunks.FOOD), false));
        goalSelector.addGoal(6, new EnterDenGoal<>(this, this::wantsHome, this::den, () -> 1.25, () -> level().getGameTime() + STASH_TIME));
        goalSelector.addGoal(7, new GatherGoal());
        goalSelector.addGoal(8, new BurrowGoal());
        goalSelector.addGoal(9, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(10, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(12, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, Coat.EASTERN.ordinal());
        builder.define(DATA_CHEEKS, 0);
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

    // --- Its burrow

    @Nullable
    @Override
    public BlockPos getDenPos() {
        return den;
    }

    @Override
    public void setDenPos(@Nullable BlockPos pos) {
        den = pos == null ? null : pos.immutable();
    }

    /** Whether it's time to go home: night, or its cheeks are full and there's room in the larder. */
    private boolean wantsHome() {
        if (!level().isDay()) {
            return true;
        }
        return cheekCount() >= CHEEK_ROOM && den() instanceof ChipmunkBurrowBlockEntity burrow && burrow.hasRoomFor(cheeks.getFirst());
    }

    // --- Cheeks

    /** How many seeds and nuts are in its cheeks. Works on the client too. */
    public int cheekCount() {
        return entityData.get(DATA_CHEEKS);
    }

    /** What's in its cheeks. */
    public List<ItemStack> cheeks() {
        return List.copyOf(cheeks);
    }

    /** Crams as many of {@code seeds} into its cheeks as fit, and takes them off the stack. Returns how many went in. */
    public int stuffCheeks(ItemStack seeds) {
        int fits = Math.min(seeds.getCount(), CHEEK_ROOM - cheekCount());
        if (fits <= 0) {
            return 0;
        }
        ItemStack taken = seeds.split(fits);
        for (ItemStack stack : cheeks) {
            if (ItemStack.isSameItemSameComponents(stack, taken) && stack.getCount() + taken.getCount() <= stack.getMaxStackSize()) {
                stack.grow(taken.getCount());
                taken = ItemStack.EMPTY;
                break;
            }
        }
        if (!taken.isEmpty()) {
            cheeks.add(taken);
        }
        cheeksChanged();
        playSound(Chipmunks.STUFF.get(), 0.7F, getVoicePitch());
        return fits;
    }

    private void cheeksChanged() {
        entityData.set(DATA_CHEEKS, cheeks.stream().mapToInt(ItemStack::getCount).sum());
    }

    /** Empties its cheeks into the larder of {@code burrow}, as far as there's room. */
    void emptyCheeksInto(ChipmunkBurrowBlockEntity burrow) {
        List<ItemStack> left = new ArrayList<>();
        for (ItemStack stack : cheeks) {
            ItemStack rest = burrow.stash(stack);
            if (!rest.isEmpty()) {
                left.add(rest);
            }
        }
        cheeks.clear();
        cheeks.addAll(left);
        cheeksChanged();
    }

    // --- Fear

    /** Whether {@code entity} frightens it: a dog, cat, fox or owl, or a player coming at it who isn't crouching or holding seeds. */
    public boolean isScary(LivingEntity entity) {
        if (entity == this || !entity.isAlive()) {
            return false;
        }
        return entity instanceof Player player ? Dens.isFrightening(player, this, Chipmunks.FOOD, 4.0) : entity.getType().is(Chipmunks.THREATS);
    }

    public boolean isThreatened() {
        return !level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(FLEE_RANGE), this::isScary).isEmpty();
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return fallDistance > 6.0F && super.causeFallDamage(fallDistance - 3.0F, multiplier, source);
    }

    @Override
    public boolean canTrample(BlockState state, BlockPos pos, float fallDistance) {
        return false;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            puffO = puff;
            puff = Mth.approach(puff, (float) cheekCount() / CHEEK_ROOM, 0.05F);
            Action action = getAction();
            actionTicks = action == shownAction ? actionTicks + 1 : 0;
            shownAction = action;
        } else if (forageTime > 0) {
            forageTime--;
        }
    }

    /** Client side: how full its cheeks look, 0 to 1. */
    public float getPuff(float partialTick) {
        return Mth.lerp(partialTick, puffO, puff);
    }

    /** Client side: how many ticks it has been doing what it's doing with its hands. */
    public int getActionTicks() {
        return actionTicks;
    }

    /** Sets how long till it next rummages in the grass, in ticks. */
    public void setForageTime(int ticks) {
        forageTime = ticks;
    }

    // --- Players

    /** Offered seeds it can't breed on just now, it crams in as many as fit. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        InteractionResult result = super.mobInteract(player, hand);
        if (result.consumesAction() || !stack.is(Chipmunks.FOOD) || cheekCount() >= CHEEK_ROOM || isBaby()) {
            return result;
        }
        if (!level().isClientSide()) {
            stuffCheeks(player.hasInfiniteMaterials() ? stack.copy() : stack);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Chipmunks.FOOD);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        ChipmunkEntity pup = Chipmunks.ENTITY.get().create(level);
        if (pup != null) {
            pup.setCoat(otherParent instanceof ChipmunkEntity other && random.nextBoolean() ? other.getCoat() : getCoat());
        }
        return pup;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setCoat(Coat.wild(level.getBiome(blockPosition()).is(Chipmunks.LEAST_CHIPMUNK_BIOMES), level.getRandom()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        cheeks.forEach(this::spawnAtLocation);
        cheeks.clear();
        cheeksChanged();
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return Chipmunks.CHIP.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 180;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return Chipmunks.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Chipmunks.DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.5F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.03F, 1.8F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", getCoat().getSerializedName());
        ListTag inCheeks = new ListTag();
        for (ItemStack stack : cheeks) {
            inCheeks.add(stack.save(registryAccess()));
        }
        tag.put("Cheeks", inCheeks);
        if (den != null) {
            tag.put("Den", NbtUtils.writeBlockPos(den));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(Coat.byName(tag.getString("Coat")));
        cheeks.clear();
        for (Tag stack : tag.getList("Cheeks", Tag.TAG_COMPOUND)) {
            ItemStack.parse(registryAccess(), stack).filter(parsed -> !parsed.isEmpty()).ifPresent(cheeks::add);
        }
        cheeksChanged();
        den = NbtUtils.readBlockPos(tag, "Den").orElse(null);
    }

    // --- Goals

    /** Homeless, it moves into a burrow with room, or digs one. */
    private final class BurrowGoal extends DigDenGoal<ChipmunkEntity> {
        BurrowGoal() {
            super(ChipmunkEntity.this);
        }

        @Override
        protected boolean wantsToDig(ServerLevel level) {
            return den() == null && level.isDay() && Chipmunks.digsBurrows();
        }

        @Nullable
        @Override
        protected DenBlockEntity findDen(ServerLevel level) {
            return Chipmunks.burrowWithRoomNear(level, blockPosition(), Chipmunks.BURROW_SEARCH);
        }

        @Nullable
        @Override
        protected BlockPos findSpot(ServerLevel level) {
            for (int tries = 0; tries < 12; tries++) {
                int x = getBlockX() + random.nextInt(9) - 4;
                int z = getBlockZ() + random.nextInt(9) - 4;
                BlockPos spot = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                if (Math.abs(spot.getY() - getBlockY()) <= 2 && isSpot(level, spot)) {
                    return spot;
                }
            }
            return null;
        }

        @Override
        protected boolean isSpot(ServerLevel level, BlockPos pos) {
            return Dens.canDigAt(level, pos, Badgers.DIGGABLE);
        }

        @Override
        protected BlockState newDen() {
            return Chipmunks.BURROW.get().defaultBlockState();
        }

        @Override
        protected SoundEvent digSound() {
            return Squirrels.DIG.get();
        }

        @Override
        protected void setDigging(boolean digging) {
            setAction(digging ? Action.DIGGING : Action.NONE);
        }
    }

    /** By day, with room in its cheeks: it fetches seeds lying about, and now and then rummages in the grass for more. */
    private final class GatherGoal extends Goal {
        private static final int GIVE_UP_TIME = 300;

        @Nullable
        private ItemEntity seeds;
        @Nullable
        private BlockPos plant;
        private int ticks;
        private int rummaging;
        private int stuffing;
        private int cooldown;

        GatherGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            cooldown = 20;
            if (isBaby() || isInLove() || cheekCount() >= CHEEK_ROOM || !level().isDay() || !(level() instanceof ServerLevel level)) {
                return false;
            }
            seeds = seedsIn(level, getBoundingBox());
            DenBlockEntity home = den();
            if (seeds == null && home != null && home.getBlockPos().closerToCenterThan(position(), 2 * Chipmunks.SEED_SEARCH)) {
                // It keeps an ear out for the ground round its burrow, wherever it has wandered off to.
                seeds = seedsIn(level, new AABB(home.getBlockPos()));
            }
            if (seeds != null) {
                return true;
            }
            if (forageTime > 0) {
                return false;
            }
            plant = findPlant(level);
            if (plant == null) {
                forageTime = 200;
            }
            return plant != null;
        }

        /** The nearest seeds lying within its search of {@code around}, once they've lain a while. */
        @Nullable
        private ItemEntity seedsIn(ServerLevel level, AABB around) {
            int reach = Chipmunks.SEED_SEARCH;
            return level.getEntitiesOfClass(ItemEntity.class, around.inflate(reach, 3, reach), found -> found.isAlive()
                            && found.onGround() && found.getAge() > Chipmunks.LAIN_TIME && found.getItem().is(Chipmunks.FOOD)).stream()
                    .min(Comparator.comparingDouble(found -> found.distanceToSqr(ChipmunkEntity.this))).orElse(null);
        }

        /** A clump of grass nearby to rummage in: any one at random. */
        @Nullable
        private BlockPos findPlant(ServerLevel level) {
            int reach = Chipmunks.SEED_SEARCH - 2;
            for (int tries = 0; tries < 40; tries++) {
                BlockPos at = blockPosition().offset(random.nextInt(2 * reach + 1) - reach, random.nextInt(5) - 2,
                        random.nextInt(2 * reach + 1) - reach);
                if (level.getBlockState(at).is(Chipmunks.RUMMAGES_IN)) {
                    return at;
                }
            }
            return null;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < GIVE_UP_TIME && !isInLove() && (stuffing > 0 || seeds != null && seeds.isAlive() || plant != null);
        }

        @Override
        public void start() {
            ticks = 0;
            rummaging = 0;
            stuffing = 0;
            walk();
        }

        @Override
        public void stop() {
            if (plant != null) {
                forageTime = 200;
            }
            if (ticks >= GIVE_UP_TIME) {
                // It can't get to them, over a fence maybe: leave them be for a while.
                cooldown = 600;
            }
            seeds = null;
            plant = null;
            setAction(Action.NONE);
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        private void walk() {
            BlockPos to = seeds != null ? seeds.blockPosition() : plant;
            if (to != null) {
                getNavigation().moveTo(getNavigation().createPath(to, 0), 1.15);
            }
        }

        @Override
        public void tick() {
            if (!(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            if (stuffing > 0) {
                stuffing--;
                return;
            }
            Vec3 at = seeds != null ? seeds.position() : plant != null ? Vec3.atBottomCenterOf(plant) : null;
            if (at == null) {
                return;
            }
            getLookControl().setLookAt(at);
            double away = distanceToSqr(at);
            if (rummaging == 0 && !(away < 1.0 || getNavigation().isDone() && away < 2.4)) {
                if (ticks % 10 == 0 || getNavigation().isDone()) {
                    walk();
                }
                return;
            }
            getNavigation().stop();
            if (seeds != null) {
                ItemStack stack = seeds.getItem();
                if (stuffCheeks(stack) > 0) {
                    sitUp();
                }
                if (stack.isEmpty()) {
                    seeds.discard();
                } else {
                    seeds.setItem(stack.copy());
                }
                seeds = null;
                return;
            }
            if (rummaging++ == 0) {
                setAction(Action.DIGGING);
            }
            if (rummaging % 10 == 1) {
                BlockState grass = level.getBlockState(plant);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, grass), at.x, at.y + 0.2, at.z, 4, 0.2, 0.1, 0.2, 0.05);
                playSound(grass.getSoundType().getHitSound(), 0.4F, 1.3F);
            }
            if (rummaging >= RUMMAGE_TIME) {
                ItemStack found = Chipmunks.rummage(level, plant);
                int time = Chipmunks.forageTime();
                forageTime = time / 2 + random.nextInt(time + 1);
                plant = null;
                rummaging = 0;
                if (!found.isEmpty() && stuffCheeks(found) > 0) {
                    sitUp();
                }
            }
        }

        private void sitUp() {
            stuffing = 25;
            setAction(Action.STUFFING);
        }
    }
}
