package io.github.reiko45.reikosfarming.dog;

import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.disease.CropHealth;
import io.github.reiko45.reikosfarming.hutch.RabbitHutches;
import io.github.reiko45.reikosfarming.petdog.DogSledEntity;
import io.github.reiko45.reikosfarming.petdog.FetchBallGoal;
import io.github.reiko45.reikosfarming.petdog.PetDogs;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.sled.TeamSledEntity;
import io.github.reiko45.reikosfarming.voice.Voices;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A Farm Dog: a sheepdog that lives wild in plains and meadows, and tames with a bone. Its owner right-clicks it to tell
 * it to stay, to follow, or to work the farm where it stands, and sneaks and right-clicks it to hear how the farm is doing.
 *
 * <p>A working dog looks after the field {@code farmDogRadius} blocks to each side of where it was told to work, and
 * {@value #FIELD_HEIGHT} up and down. It does the most pressing thing first (see {@link FarmDogWorkGoal}):
 * <ol>
 *   <li>chases rabbits and foxes out of the field (they keep away from a working dog, and run from its bark);</li>
 *   <li>sniffs out crops with bugs on them and barks the bugs away (it leaves blight to the Sprayer);</li>
 *   <li>herds stray farm animals into pens with a Feeding Trough, opening the pen's gate to let them in and shutting it
 *       behind them. An animal goes to a pen that already holds its kind, or else an empty one. Animals already shut in
 *       somewhere, on a lead or being ridden are left alone.</li>
 * </ol>
 * With nothing to do it potters about where it was told to work. On a lead it stops work, and where the lead comes off
 * becomes its new spot. A Farm Bell calls it home to sit at its spot, and sends it back to work there. Like wolves, it
 * heals on meat, breeds with meat, and wears a collar its owner can dye.
 *
 * <p>The Farm Dog herds every kind alike. The herding breeds built on it ({@link BorderCollieEntity} and
 * {@link CorgiEntity}) each work their own kind of livestock better (see {@link #herderFor}), and are the same dog in
 * everything else. Any two of them breed, and a puppy takes after one parent: its breed and its coat. The working breeds (see
 * {@link WorkingDogs}) are told what to do the same way, but have work of their own to do.
 */
public class FarmDogEntity extends TamableAnimal {
    /** How far up and down from its spot its field reaches. */
    public static final int FIELD_HEIGHT = 4;
    /** How close to its spot it stays with nothing to do. */
    public static final int IDLE_RANGE = 5;
    /** Ticks its head takes to jerk up and back down as it barks. */
    public static final int BARK_ANIMATION = 8;
    /** How much higher a puppy barks than a grown dog. */
    private static final float PUPPY_VOICE = 1.3F;
    /** How long it keeps trying to shut a gate that something's standing in, in ticks. */
    private static final int GATE_PATIENCE = 600;
    /** How close to its spot it sits down when a Farm Bell calls it home. */
    private static final double HOME_REACH = 1.5;

    public static final byte ACTION_NONE = 0;
    public static final byte ACTION_SNIFFING = 1;
    public static final byte ACTION_ON_THE_JOB = 2;
    /** Driving a flock into a pen (a Border Collie crouches and stares at them as it does). */
    public static final byte ACTION_HERDING = 3;
    private static final byte BARK_EVENT = 120;
    private static final byte NIP_EVENT = 121;
    /** Ticks a nip at an animal's heels takes, darting in and back. */
    public static final int NIP_ANIMATION = 6;

    /** The coats a Farm Dog comes in. */
    private static final List<DogCoat> COATS = List.of(DogCoat.BLACK_AND_WHITE, DogCoat.RED_AND_WHITE, DogCoat.TRICOLOUR);

    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(FarmDogEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_COLLAR = SynchedEntityData.defineId(FarmDogEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(FarmDogEntity.class, EntityDataSerializers.BYTE);

    /** What its owner (or a Farm Bell) last told it to do. */
    public enum Mode {
        SIT("sit"),
        FOLLOW("follow"),
        WORK("work"),
        /** Called home by a Farm Bell: it goes back to its spot and sits there. Right-clicking doesn't pick it. */
        HOME("home");

        private final String name;

        Mode(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        static Mode byName(String name) {
            for (Mode mode : values()) {
                if (mode.name.equals(name)) {
                    return mode;
                }
            }
            return SIT;
        }

        /** What a right-click tells it next: stay, follow, work, and round again. Called home, it follows next. */
        Mode next() {
            return switch (this) {
                case SIT, HOME -> FOLLOW;
                case FOLLOW -> WORK;
                case WORK -> SIT;
            };
        }
    }

    private Mode mode = Mode.SIT;
    @Nullable
    private BlockPos home;
    /** Where game tests keep its field to, so it leaves other tests' animals alone. Not saved. */
    @Nullable
    private AABB fieldLimit;
    /** Gates it opened for the herd it's driving now, and the trough of the pen they belong to. */
    private final Map<BlockPos, BlockPos> heldGates = new LinkedHashMap<>();
    /** Gates it opened that it shuts once nothing stands in them: the pen's trough, and when it gives up trying. */
    private final Map<BlockPos, GateToShut> gatesToShut = new LinkedHashMap<>();
    /** Animals and crops it couldn't deal with, and until when it leaves them be. Not saved. */
    private final Map<UUID, Long> ignoredMobs = new HashMap<>();
    private final Map<Long, Long> ignoredCrops = new HashMap<>();
    private int barkAnimation;

    private int nipAnimation;

    private record GateToShut(BlockPos trough, long giveUpAt) {
    }

    /**
     * How well a dog herds one kind of animal.
     *
     * @param flockSize   the most of that kind it drives into a pen at once
     * @param gatherRange how near the animal it's bringing in others of its kind must be to join the flock, in blocks
     * @param drivenSpeed how fast the animals it drives walk, as a share of their own speed
     */
    public record Herder(int flockSize, double gatherRange, double drivenSpeed) {
        /** A Farm Dog's, with every kind of animal; and a herding breed's, outside its own kind. */
        public static final Herder FARM_DOG = new Herder(6, 4.0, Herding.DRIVEN_SPEED);
    }

    public FarmDogEntity(EntityType<? extends FarmDogEntity> type, Level level) {
        super(type, level);
        setTame(false, false);
    }

    // ---- what kind of dog it is

    /** The kinds of farm animal this breed is best at herding, or null for a Farm Dog, which herds every kind alike. */
    @Nullable
    public TagKey<EntityType<?>> specialty() {
        return null;
    }

    /** True if {@code animal} is the kind this breed is best at herding. */
    public boolean isBestWith(Entity animal) {
        TagKey<EntityType<?>> specialty = specialty();
        return specialty != null && animal.getType().is(specialty);
    }

    /** How well it herds {@code animal}: a herding breed does better with its own kind. */
    public Herder herderFor(Entity animal) {
        return Herder.FARM_DOG;
    }

    /** True if it nips at the heels of {@code animal} to hurry it along as it drives it (a Corgi does, with cattle). */
    public boolean nipsHeelsOf(Entity animal) {
        return false;
    }

    /** How far its field reaches from its spot, to each side. */
    public int fieldRadius() {
        return FarmDogs.fieldRadius();
    }

    /** The coats this breed comes in; the first is the one it falls back on. */
    public List<DogCoat> coats() {
        return COATS;
    }

    /** A coat for one born in the wild. */
    protected DogCoat randomCoat(RandomSource random) {
        return DogCoat.random(random);
    }

    /** The message it gives when told to work, with its field's radius after its name. */
    protected String workMessageKey() {
        return "dog.reikosfarming.mode.work";
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new TamableAnimal.TamableAnimalPanicGoal(1.5, DamageTypeTags.PANIC_ENVIRONMENTAL_CAUSES));
        // It sits only when told to stay: unlike a wolf, it doesn't sit down when its owner is away, so it works on.
        goalSelector.addGoal(2, new SitWhenOrderedToGoal(this) {
            @Override
            public boolean canUse() {
                return isTame() && sitsNow() && !isInWaterOrBubble() && onGround();
            }

            @Override
            public boolean canContinueToUse() {
                return sitsNow();
            }
        });
        goalSelector.addGoal(3, new FetchBallGoal(this));
        addWorkGoals();
        goalSelector.addGoal(3, new GoHomeGoal());
        goalSelector.addGoal(4, new FollowOwnerGoal(this, 1.0, 10.0F, 2.0F) {
            @Override
            public boolean canUse() {
                return mode == Mode.FOLLOW && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return mode == Mode.FOLLOW && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(5, new BreedGoal(this, 1.0, FarmDogEntity.class)); // any breed of them
        goalSelector.addGoal(6, new TemptGoal(this, 1.0, stack -> !isTame() && stack.is(Tags.Items.BONES), false));
        goalSelector.addGoal(7, new MoveTowardsRestrictionGoal(this, 0.9));
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    /** What it does when it's told to work, at priority 3. (Called as it's being made: its own fields aren't set yet.) */
    protected void addWorkGoals() {
        goalSelector.addGoal(3, new FarmDogWorkGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, DogCoat.BLACK_AND_WHITE.ordinal());
        builder.define(DATA_COLLAR, DyeColor.RED.getId());
        builder.define(DATA_ACTION, ACTION_NONE);
    }

    // ---- what it's told to do

    public Mode getMode() {
        return mode;
    }

    /** Tells it to stay, follow or work. Told to work, it works the field round where it stands. */
    public void setMode(Mode mode) {
        this.mode = mode;
        setOrderedToSit(mode == Mode.SIT);
        setInSittingPose(mode == Mode.SIT);
        jumping = false;
        getNavigation().stop();
        setTarget(null);
        if (mode == Mode.WORK) {
            setHome(blockPosition());
        } else {
            clearRestriction();
        }
        if (mode != Mode.WORK) {
            letGatesGo();
        }
    }

    /** True when told to stay, or once it's home after a Farm Bell called it there. */
    private boolean sitsNow() {
        return mode == Mode.SIT || mode == Mode.HOME && isOrderedToSit();
    }

    // ---- in a Dog Sled's traces

    /** Whether it's hitched to a {@link TeamSledEntity Dog Sled}. Works on the client too. */
    public boolean isHitched() {
        return TeamSledEntity.isHitched(this);
    }

    /** In the traces it doesn't walk itself: the sled carries it along, and its legs keep pace (see {@link #rideTick}). */
    @Override
    protected void updateWalkAnimation(float distance) {
        if (!isHitched()) {
            super.updateWalkAnimation(distance);
        }
    }

    @Override
    public void rideTick() {
        super.rideTick();
        if (isHitched()) {
            float stride = (float) Mth.length(getX() - xo, 0.0, getZ() - zo);
            walkAnimation.update(Math.min(stride * 5.0F, 1.6F), 0.4F);
        }
    }

    // ---- the Farm Bell

    /** A Farm Bell sends it to work: back to its spot's field, or where it stands if it never had one. */
    public void callToWork() {
        if (isHitched()) {
            return; // it has work already
        }
        mode = Mode.WORK;
        setOrderedToSit(false);
        setInSittingPose(false);
        jumping = false;
        getNavigation().stop();
        setTarget(null);
        setHome(home != null ? home : blockPosition());
    }

    /** A Farm Bell calls it home: it shuts the gates it opened, goes back to its spot and sits there. */
    public void callHome() {
        if (mode == Mode.HOME || isHitched()) {
            return;
        }
        mode = Mode.HOME;
        setOrderedToSit(false);
        setInSittingPose(false);
        getNavigation().stop();
        setTarget(null);
        if (home == null) {
            home = blockPosition().immutable(); // never told to work: it sits where it is
        }
        clearRestriction();
        letGatesGo();
    }

    /** True once it's back at its spot. */
    public boolean isAtHome() {
        return home != null && distanceToSqr(Vec3.atBottomCenterOf(home)) <= HOME_REACH * HOME_REACH;
    }

    /** True while it's looking after the farm: tame, grown up, told to work, and not on a lead. */
    public boolean isWorking() {
        return isTame() && mode == Mode.WORK && home != null && !isBaby() && !isLeashed() && !isOrderedToSit();
    }

    /** Where it was told to work, the middle of its field, or null if it never was. */
    @Nullable
    public BlockPos getHome() {
        return home;
    }

    public void setHome(BlockPos pos) {
        home = pos.immutable();
        restrictTo(home, IDLE_RANGE);
    }

    /** Keeps its field inside {@code limit} (game tests use this to keep it to their own space). */
    public void setFieldLimit(@Nullable AABB limit) {
        fieldLimit = limit;
    }

    /** The space it looks after: {@code farmDogRadius} blocks to each side of its spot, and {@value #FIELD_HEIGHT} up and down. */
    public AABB field() {
        if (home == null) {
            return new AABB(blockPosition());
        }
        int radius = fieldRadius();
        AABB field = new AABB(home).inflate(radius, FIELD_HEIGHT, radius);
        return fieldLimit == null ? field : field.intersect(fieldLimit);
    }

    public boolean isInField(Vec3 pos) {
        return home != null && field().contains(pos);
    }

    // ---- what needs doing in its field

    /** The pens in its field, nearest it first. */
    public List<Pens.Pen> pens() {
        return level() instanceof ServerLevel level && home != null ? Pens.pensIn(level, field(), position()) : List.of();
    }

    /**
     * Farm animals in its field that aren't in a pen or shut in anywhere else, nearest it first; a herding breed's own kind
     * before the rest.
     */
    public List<PathfinderMob> strays(List<Pens.Pen> pens) {
        List<PathfinderMob> strays = new ArrayList<>(level().getEntitiesOfClass(PathfinderMob.class, field(),
                mob -> mob.isAlive() && mob.getType().is(FarmDogs.HERDS) && Herding.canBeDriven(mob) && !isIgnored(mob)
                        && !(mob instanceof OwnableEntity ownable && ownable.getOwnerUUID() != null)));
        strays.removeIf(mob -> isPenned(mob, pens));
        strays.sort(Comparator.comparing((PathfinderMob mob) -> !isBestWith(mob)).thenComparingDouble(this::distanceToSqr));
        return strays;
    }

    /** Rabbits and foxes in its field that aren't kept in a pen or at a Rabbit Hutch, nearest it first. */
    public List<PathfinderMob> pests(List<Pens.Pen> pens) {
        List<PathfinderMob> pests = new ArrayList<>(level().getEntitiesOfClass(PathfinderMob.class, field(),
                mob -> mob.isAlive() && mob.getType().is(FarmDogs.CHASES) && !mob.isLeashed() && !mob.isPassenger() && !isIgnored(mob)
                        && !(mob instanceof OwnableEntity ownable && ownable.getOwnerUUID() != null)));
        // Rabbits penned, or living at a Rabbit Hutch, are kept on purpose: only wild ones are chased off.
        pests.removeIf(mob -> isPenned(mob, pens) || RabbitHutches.isKept(mob));
        pests.sort(Comparator.comparingDouble(this::distanceToSqr));
        return pests;
    }

    /** True if {@code mob} is in one of {@code pens}, or shut in somewhere else. */
    public static boolean isPenned(Entity mob, List<Pens.Pen> pens) {
        for (Pens.Pen pen : pens) {
            if (pen.contains(mob)) {
                return true;
            }
        }
        return Pens.isShutIn(mob);
    }

    /** Crops in its field with bugs on them, nearest it first. */
    public List<BlockPos> buggyCrops() {
        List<BlockPos> crops = new ArrayList<>();
        if (!(level() instanceof ServerLevel level) || home == null || !CropDiseases.enabled()) {
            return crops;
        }
        AABB field = field();
        long now = level.getGameTime();
        for (int cx = SectionPos.blockToSectionCoord(Mth.floor(field.minX)); cx <= SectionPos.blockToSectionCoord(Mth.floor(field.maxX)); cx++) {
            for (int cz = SectionPos.blockToSectionCoord(Mth.floor(field.minZ)); cz <= SectionPos.blockToSectionCoord(Mth.floor(field.maxZ)); cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                CropHealth health = chunk == null ? null : chunk.getExistingDataOrNull(ModRegistries.CROP_HEALTH);
                if (health == null || health.isEmpty()) {
                    continue;
                }
                for (Long2ObjectMap.Entry<Affliction> entry : health.afflictions().long2ObjectEntrySet()) {
                    BlockPos pos = BlockPos.of(entry.getLongKey());
                    if (entry.getValue() == Affliction.PESTS && field.contains(Vec3.atCenterOf(pos))
                            && ignoredCrops.getOrDefault(pos.asLong(), Long.MIN_VALUE) < now) {
                        crops.add(pos);
                    }
                }
            }
        }
        Vec3 at = position();
        crops.sort(Comparator.comparingDouble(pos -> Vec3.atCenterOf(pos).distanceToSqr(at)));
        return crops;
    }

    /** Leaves {@code mob} be for a while: it couldn't drive it or chase it off. */
    protected void ignore(Entity mob, int ticks) {
        ignoredMobs.put(mob.getUUID(), level().getGameTime() + ticks);
    }

    void ignore(BlockPos crop, int ticks) {
        ignoredCrops.put(crop.asLong(), level().getGameTime() + ticks);
    }

    protected boolean isIgnored(Entity mob) {
        return ignoredMobs.getOrDefault(mob.getUUID(), Long.MIN_VALUE) >= level().getGameTime();
    }

    // ---- gates

    /**
     * Opens the fence gate at {@code pos} to let animals into the pen round {@code trough}, swinging it away from itself.
     * It shuts it again once they're in. Returns false if there's no shut gate there.
     */
    public boolean openGate(BlockPos pos, BlockPos trough) {
        BlockState state = level().getBlockState(pos);
        if (!(state.getBlock() instanceof FenceGateBlock) || state.getValue(FenceGateBlock.OPEN)) {
            return false;
        }
        Direction push = Direction.getNearest(pos.getX() + 0.5 - getX(), 0.0, pos.getZ() + 0.5 - getZ());
        if (push.getAxis().isHorizontal() && state.getValue(FenceGateBlock.FACING) == push.getOpposite()) {
            state = state.setValue(FenceGateBlock.FACING, push);
        }
        level().setBlock(pos, state.setValue(FenceGateBlock.OPEN, true), Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
        level().playSound(null, pos, SoundEvents.FENCE_GATE_OPEN, SoundSource.BLOCKS, 1.0F, random.nextFloat() * 0.1F + 0.9F);
        level().gameEvent(this, GameEvent.BLOCK_OPEN, pos);
        heldGates.put(pos.immutable(), trough.immutable());
        gatesToShut.remove(pos);
        return true;
    }

    /** True if it opened the gate at {@code pos} and hasn't shut it yet. */
    public boolean isHoldingGate(BlockPos pos) {
        return heldGates.containsKey(pos) || gatesToShut.containsKey(pos);
    }

    /** Done with the gates it opened: it shuts each one as soon as nothing stands in it. */
    void letGatesGo() {
        long giveUpAt = level().getGameTime() + GATE_PATIENCE;
        heldGates.forEach((gate, trough) -> gatesToShut.put(gate, new GateToShut(trough, giveUpAt)));
        heldGates.clear();
    }

    private void shutGates() {
        if (gatesToShut.isEmpty()) {
            return;
        }
        long now = level().getGameTime();
        Iterator<Map.Entry<BlockPos, GateToShut>> it = gatesToShut.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, GateToShut> entry = it.next();
            BlockPos pos = entry.getKey();
            if (!level().isLoaded(pos)) {
                continue;
            }
            BlockState state = level().getBlockState(pos);
            if (!(state.getBlock() instanceof FenceGateBlock) || !state.getValue(FenceGateBlock.OPEN)) {
                it.remove(); // shut already, or gone
                continue;
            }
            boolean clear = level().getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(0.1)).isEmpty()
                    && !Pens.penAt(level(), entry.getValue().trough()).contains(this); // never shut itself in
            if (clear) {
                level().setBlock(pos, state.setValue(FenceGateBlock.OPEN, false), Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
                level().playSound(null, pos, SoundEvents.FENCE_GATE_CLOSE, SoundSource.BLOCKS, 1.0F, random.nextFloat() * 0.1F + 0.9F);
                level().gameEvent(this, GameEvent.BLOCK_CLOSE, pos);
                it.remove();
            } else if (now > entry.getValue().giveUpAt()) {
                it.remove();
            }
        }
    }

    // ---- barking, sniffing, and how it looks

    /** Barks: a pest runs from it, and its head jerks up. */
    public void bark() {
        playSound(getBarkSound(), 1.0F, (0.95F + random.nextFloat() * 0.1F) * pitchScale() * (isBaby() ? PUPPY_VOICE : 1.0F));
        barkAnimation = BARK_ANIMATION;
        level().broadcastEntityEvent(this, BARK_EVENT);
    }

    /** What its bark sounds like, before {@link #pitchScale()}. */
    protected SoundEvent getBarkSound() {
        return Voices.DOG_BARK.get();
    }

    /** Ticks left of its bark, for drawing it. */
    public float getBarkAnimation(float partialTick) {
        return barkAnimation > 0 ? Math.max(0.0F, barkAnimation - partialTick) / BARK_ANIMATION : 0.0F;
    }

    /** Nips at the heels of {@code animal}: it jumps and hurries on towards where it's being driven. */
    public void nip(PathfinderMob animal) {
        playSound(SoundEvents.FOX_BITE, 0.6F, 1.4F + random.nextFloat() * 0.2F);
        nipAnimation = NIP_ANIMATION;
        level().broadcastEntityEvent(this, NIP_EVENT);
        Herding.hurry(animal);
        Vec3 away = new Vec3(animal.getX() - getX(), 0.0, animal.getZ() - getZ());
        away = away.lengthSqr() < 1.0E-4 ? Vec3.ZERO : away.normalize();
        if (onGround()) {
            setDeltaMovement(getDeltaMovement().add(away.scale(0.35))); // the dart in
        }
        if (animal.onGround()) {
            // A start and a skip forward, away from the dog at its heels.
            animal.setDeltaMovement(animal.getDeltaMovement().add(away.x * 0.25, 0.3, away.z * 0.25));
            animal.hasImpulse = true;
        }
    }

    /** How far through a nip it is, 0 to 1, for drawing it. */
    public float getNipAnimation(float partialTick) {
        return nipAnimation > 0 ? Math.max(0.0F, nipAnimation - partialTick) / NIP_ANIMATION : 0.0F;
    }

    public byte getAction() {
        return entityData.get(DATA_ACTION);
    }

    /** True while it's chasing, shooing or herding (not while sniffing at a crop). */
    public boolean isOnTheJob() {
        byte action = getAction();
        return action == ACTION_ON_THE_JOB || action == ACTION_HERDING;
    }

    protected void setAction(byte action) {
        if (entityData.get(DATA_ACTION) != action) {
            entityData.set(DATA_ACTION, action);
        }
    }

    /** The name of the texture it's drawn with, from its breed's folder: its coat's, unless it looks different for a while. */
    public String skin() {
        return getCoat().getSerializedName();
    }

    /** Its coat: one its breed comes in. */
    public DogCoat getCoat() {
        DogCoat coat = DogCoat.byId(entityData.get(DATA_COAT));
        return coats().contains(coat) ? coat : coats().getFirst();
    }

    /** Puts it in {@code coat}, or its breed's usual coat if its breed doesn't come in that one. */
    public void setCoat(DogCoat coat) {
        entityData.set(DATA_COAT, (coats().contains(coat) ? coat : coats().getFirst()).ordinal());
    }

    public DyeColor getCollarColor() {
        return DyeColor.byId(entityData.get(DATA_COLLAR));
    }

    public void setCollarColor(DyeColor color) {
        entityData.set(DATA_COLLAR, color.getId());
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == BARK_EVENT) {
            barkAnimation = BARK_ANIMATION;
        } else if (id == NIP_EVENT) {
            nipAnimation = NIP_ANIMATION;
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (barkAnimation > 0) {
            barkAnimation--;
        }
        if (nipAnimation > 0) {
            nipAnimation--;
        }
        if (!level().isClientSide) {
            if (mode == Mode.WORK && home == null) {
                setHome(blockPosition()); // one summoned already working
            }
            if (mode == Mode.HOME && !isOrderedToSit() && onGround() && (home == null || isAtHome())) {
                setOrderedToSit(true); // home: sit down and wait for the bell
                getNavigation().stop();
            }
            if (!isWorking() && getAction() != ACTION_NONE) {
                setAction(ACTION_NONE);
            }
            if (tickCount % 10 == 0) {
                shutGates();
            }
        }
    }

    // ---- players

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (level().isClientSide && !(isBaby() && isFood(held))) {
            boolean handled = isOwnedBy(player) || isTame() || held.is(Tags.Items.BONES) && !isTame();
            return handled ? InteractionResult.CONSUME : InteractionResult.PASS;
        }
        if (!isTame()) {
            if (held.is(Tags.Items.BONES)) {
                held.consume(1, player);
                tryToTame(player);
                return InteractionResult.SUCCESS;
            }
            return super.mobInteract(player, hand);
        }
        if (isHitched()) {
            return clickInTraces(player, held);
        }
        if (isFood(held) && getHealth() < getMaxHealth()) {
            FoodProperties food = held.getFoodProperties(this);
            heal(food != null ? 2.0F * food.nutrition() : 2.0F);
            held.consume(1, player);
            gameEvent(GameEvent.EAT);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (held.getItem() instanceof DyeItem dye && isOwnedBy(player)) {
            if (dye.getDyeColor() != getCollarColor()) {
                setCollarColor(dye.getDyeColor());
                held.consume(1, player);
                return InteractionResult.SUCCESS;
            }
            return super.mobInteract(player, hand);
        }
        if (held.is(PetDogs.DOG_SLED_ITEM.get()) && isOwnedBy(player)) {
            return PetDogs.DOG_SLED_ITEM.get().hitchNew(this, player, held) == null ? InteractionResult.FAIL : InteractionResult.SUCCESS;
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (result.consumesAction() || !isOwnedBy(player)) {
            return result;
        }
        if (player.isSecondaryUseActive()) {
            player.displayClientMessage(status(), true);
        } else {
            setMode(mode.next());
            player.displayClientMessage(modeMessage(), true);
        }
        return InteractionResult.SUCCESS_NO_ITEM_USED;
    }

    /** Right-clicked while it's in a sled's traces: a lead takes it out; otherwise it says what it's doing there. */
    private InteractionResult clickInTraces(Player player, ItemStack held) {
        if (held.is(Items.LEAD) && getVehicle() instanceof DogSledEntity sled) {
            sled.unhitchOnto(this, player, held);
        } else {
            player.displayClientMessage(Component.translatable("dog.reikosfarming.hitched", getDisplayName(), getVehicle().getName()), true);
        }
        return InteractionResult.SUCCESS_NO_ITEM_USED;
    }

    private void tryToTame(Player player) {
        if (random.nextInt(3) == 0 && !EventHooks.onAnimalTame(this, player)) {
            tame(player);
            setMode(Mode.SIT);
            level().broadcastEntityEvent(this, (byte) 7);
            player.displayClientMessage(Component.translatable("dog.reikosfarming.tamed", getDisplayName()), true);
        } else {
            level().broadcastEntityEvent(this, (byte) 6);
        }
    }

    /** What it says when told to stay, follow or work. */
    public Component modeMessage() {
        return switch (mode) {
            case SIT -> Component.translatable("dog.reikosfarming.mode.sit", getDisplayName());
            case FOLLOW -> Component.translatable("dog.reikosfarming.mode.follow", getDisplayName());
            case WORK -> isBaby() ? Component.translatable("dog.reikosfarming.mode.work_puppy", getDisplayName())
                    : Component.translatable(workMessageKey(), getDisplayName(), fieldRadius());
            case HOME -> Component.translatable("dog.reikosfarming.mode.home", getDisplayName());
        };
    }

    /** What it says when asked how it's doing: how its work's going if it's at work, or what it was last told to do. */
    public Component status() {
        if (mode == Mode.WORK && isLeashed()) {
            return Component.translatable("dog.reikosfarming.status.leashed", getDisplayName());
        }
        return isWorking() ? workStatus() : modeMessage();
    }

    /** How the farm round it is doing: strays, pens and pests. */
    protected Component workStatus() {
        List<Pens.Pen> pens = pens();
        int strays = strays(pens).size();
        Component herding;
        if (pens.isEmpty()) {
            herding = Component.translatable("dog.reikosfarming.status.no_pens");
        } else if (strays > 0) {
            herding = Component.translatable("dog.reikosfarming.status.strays", strays, pens.size());
        } else {
            herding = Component.translatable("dog.reikosfarming.status.penned", pens.size());
        }
        int bugs = buggyCrops().size();
        int pests = pests(pens).size();
        Component pestNews = bugs + pests == 0 ? Component.translatable("dog.reikosfarming.status.no_pests")
                : Component.translatable("dog.reikosfarming.status.pests", bugs, pests);
        return Component.translatable("dog.reikosfarming.status", herding, pestNews);
    }

    /** Its owner, known by name even while they're away (a wolf only knows its owner when they're about). */
    @Override
    public boolean isOwnedBy(LivingEntity entity) {
        return getOwnerUUID() != null && getOwnerUUID().equals(entity.getUUID());
    }

    // ---- leads

    /** Where the lead comes off is its new spot, so a player can lead a working dog to another field. */
    @Override
    public void dropLeash(boolean broadcastPacket, boolean dropLeash) {
        boolean wasLeashed = isLeashed();
        super.dropLeash(broadcastPacket, dropLeash);
        if (wasLeashed && !isLeashed() && !level().isClientSide && !isRemoved() && mode == Mode.WORK) {
            setHome(blockPosition());
        }
    }

    // ---- breeding

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(FarmDogs.FOOD);
    }

    @Override
    public boolean canMate(Animal other) {
        return other != this && isTame() && other instanceof FarmDogEntity dog && dog.isTame() && !dog.isInSittingPose()
                && isInLove() && dog.isInLove();
    }

    /** A puppy takes after one of its parents, its breed and its coat both: a Corgi and a Farm Dog have one or the other. */
    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        FarmDogEntity like = otherParent instanceof FarmDogEntity other && random.nextBoolean() ? other : this;
        FarmDogEntity puppy = like.getType().create(level) instanceof FarmDogEntity dog ? dog : null;
        if (puppy != null && otherParent instanceof FarmDogEntity other) {
            puppy.setCoat(like.getCoat());
            if (isTame()) {
                puppy.setOwnerUUID(getOwnerUUID());
                puppy.setTame(true, true);
                puppy.setCollarColor(random.nextBoolean() ? getCollarColor() : other.getCollarColor());
                puppy.mode = Mode.FOLLOW;
            }
        }
        return puppy;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setCoat(randomCoat(level.getRandom()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    /** A working dog stays at its post: it doesn't hop to its owner when they wander off. */
    @Override
    public boolean shouldTryTeleportToOwner() {
        return mode == Mode.FOLLOW && super.shouldTryTeleportToOwner();
    }

    // ---- the rest

    /** A good farm dog keeps off the farmland. */
    @Override
    public boolean canTrample(BlockState state, BlockPos pos, float fallDistance) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        if (random.nextInt(3) == 0) {
            return isTame() && getHealth() < getMaxHealth() / 2 ? Voices.DOG_WHINE.get() : Voices.DOG_PANT.get();
        }
        return getBarkSound();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return Voices.DOG_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Voices.DOG_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.WOLF_STEP, 0.15F, 1.0F);
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    /** How much higher than recorded its voice is. */
    protected float pitchScale() {
        return 1.0F;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * pitchScale();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", getCoat().getSerializedName());
        tag.putByte("CollarColor", (byte) getCollarColor().getId());
        tag.putString("Mode", mode.getSerializedName());
        if (home != null) {
            tag.put("Home", NbtUtils.writeBlockPos(home));
        }
        // Gates it opened and hasn't shut yet: it shuts them once it's loaded again.
        ListTag gates = new ListTag();
        heldGates.forEach((gate, trough) -> gates.add(gateTag(gate, trough)));
        gatesToShut.forEach((gate, toShut) -> gates.add(gateTag(gate, toShut.trough())));
        if (!gates.isEmpty()) {
            tag.put("OpenGates", gates);
        }
    }

    private static CompoundTag gateTag(BlockPos gate, BlockPos trough) {
        CompoundTag tag = new CompoundTag();
        tag.put("Gate", LongTag.valueOf(gate.asLong()));
        tag.put("Trough", LongTag.valueOf(trough.asLong()));
        return tag;
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(DogCoat.byName(tag.getString("Coat")));
        if (tag.contains("CollarColor", Tag.TAG_ANY_NUMERIC)) {
            setCollarColor(DyeColor.byId(tag.getInt("CollarColor")));
        }
        mode = tag.contains("Mode") ? Mode.byName(tag.getString("Mode")) : isOrderedToSit() ? Mode.SIT : Mode.FOLLOW;
        NbtUtils.readBlockPos(tag, "Home").ifPresent(this::setHome);
        if (mode != Mode.WORK) {
            clearRestriction();
        }
        long giveUpAt = level().getGameTime() + GATE_PATIENCE;
        for (Tag entry : tag.getList("OpenGates", Tag.TAG_COMPOUND)) {
            CompoundTag gate = (CompoundTag) entry;
            gatesToShut.put(BlockPos.of(gate.getLong("Gate")), new GateToShut(BlockPos.of(gate.getLong("Trough")), giveUpAt));
        }
    }

    /** Called home by a Farm Bell, it walks back to its spot (and sits down there, see {@link #aiStep}). */
    private final class GoHomeGoal extends Goal {
        private static final int MAX_REPATHS = 8;
        private int repaths;

        GoHomeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return isTame() && mode == Mode.HOME && home != null && !isOrderedToSit() && !isLeashed() && !isAtHome();
        }

        @Override
        public boolean canContinueToUse() {
            return mode == Mode.HOME && home != null && !isOrderedToSit() && !isLeashed() && !isAtHome() && repaths <= MAX_REPATHS;
        }

        @Override
        public void start() {
            repaths = 0;
            walkHome();
        }

        @Override
        public void tick() {
            if (getNavigation().isDone() && (onGround() || isInLiquid())) {
                repaths++;
                walkHome();
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
            if (repaths > MAX_REPATHS && mode == Mode.HOME) {
                setOrderedToSit(true); // can't get home from here: it waits where it is
            }
        }

        private void walkHome() {
            if (home != null) {
                getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 1.1);
            }
        }
    }
}
