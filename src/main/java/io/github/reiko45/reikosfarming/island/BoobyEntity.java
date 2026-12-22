package io.github.reiko45.reikosfarming.island;

import io.github.reiko45.reikosfarming.otter.Otters;
import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.shorebird.TrustingBird;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A blue-footed booby, and very proud of its feet.
 *
 * <ul>
 *   <li>Its feet are as blue as it's well fed ({@link #getBlue}): they come from the fish it eats, and fade without.</li>
 *   <li>A flock fishes together. When one folds its wings and drops into the sea like a dart, the others near it follow
 *       ({@link FishGoal}). What it doesn't eat it brings home, or to somebody who has fed it.</li>
 *   <li>The male dances: he lifts one foot after the other to show them off, then points his bill, wings and tail at the sky
 *       ({@link DanceGoal}). A female who likes the blue lays an egg in a {@link BoobyNestBlock nest} ringed with guano. Crouch up and
 *       down in front of him while he dances and you're dancing too: he trusts you from then on, and picks up a present for you.</li>
 *   <li>They take turns on the eggs, and aren't afraid of anyone. They hardly get out of your way.</li>
 * </ul>
 */
public class BoobyEntity extends TrustingBird {
    public static final String MALE = "male";
    public static final String FEMALE = "female";
    public static final List<String> KINDS = List.of(MALE, FEMALE);
    /** How far off it sees a fish, and how far off one joins a flock that's diving, in blocks. */
    public static final int SIGHT = 24;
    public static final int FLOCK = 20;
    /** How high over the water it folds its wings, in blocks. */
    public static final double DIVE_HEIGHT = 10.0;
    /** How much bluer a fish makes its feet, and how much they fade in a day. */
    public static final float FISH_BLUE = 0.25F;
    public static final float FADE = 0.12F;
    /** How blue they have to be for a female to look twice. */
    public static final float BLUE_ENOUGH = 0.5F;
    /** How long a dance is, and how often in it he points at the sky, in ticks. */
    public static final int DANCE_TIME = 240;
    public static final int DANCE_ROUND = 80;
    /** How often someone has to bob down to have danced with him. */
    public static final int STEPS = 3;
    /** How far off he dances for someone, in blocks. */
    public static final double DANCE_RANGE = 7.0;
    /** How many boobies there can be about before there are no more eggs by themselves. */
    public static final int CROWD = 8;
    /** How long it waits before it dances or lays again, in ticks. */
    public static final int REST_TIME = 6000;

    private static final EntityDataAccessor<Float> DATA_BLUE = SynchedEntityData.defineId(BoobyEntity.class, EntityDataSerializers.FLOAT);

    /** What it's doing: nothing in particular, diving with its wings back, dancing, or sitting on its eggs. */
    public enum Action {
        NONE, DIVING, DANCING, SITTING
    }

    private int actionLeft;
    private long danceAt;
    /** Who it's dancing with. */
    @Nullable
    private UUID partner;
    private int steps;
    private boolean partnerDown;
    /** Not saved. */
    private int dives;
    private int caught;
    private int presents;
    /** Whether it's on its way down, so the rest of the flock joins in. */
    private long divedAt = NEVER;

    public BoobyEntity(EntityType<? extends BoobyEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FlyGoal());
        goalSelector.addGoal(1, new BreedGoal(this, 1.0));
        goalSelector.addGoal(2, new DanceGoal());
        goalSelector.addGoal(3, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(4, new BringGoal());
        goalSelector.addGoal(5, new FishGoal());
        goalSelector.addGoal(6, new BroodGoal());
        goalSelector.addGoal(7, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(8, new SoarGoal(4000));
        goalSelector.addGoal(9, new RoamGoal(1600));
        goalSelector.addGoal(10, new PaddleGoal());
        goalSelector.addGoal(11, new RandomStrollGoal(this, 0.8, 140));
        goalSelector.addGoal(12, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(13, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BLUE, 0.6F);
    }

    // --- What it's like

    @Override
    public List<String> kinds() {
        return KINDS;
    }

    @Override
    protected TagKey<Item> foodTag() {
        return Shores.FISH;
    }

    public boolean isMale() {
        return getKind().equals(MALE);
    }

    /** How blue its feet are, 0 to 1. Works on the client too. */
    public float getBlue() {
        return entityData.get(DATA_BLUE);
    }

    public void setBlue(float blue) {
        entityData.set(DATA_BLUE, Mth.clamp(blue, 0.0F, 1.0F));
    }

    public Action getAction() {
        int action = actionId();
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    private void act(Action action, int ticks) {
        setActionId(action.ordinal());
        actionLeft = ticks;
    }

    @Override
    protected int hungerTime() {
        return 6000;
    }

    /** It doesn't know it should be afraid. */
    @Override
    protected double flushRadius() {
        return 1.2;
    }

    @Override
    protected double cruise() {
        return 0.42;
    }

    /** He whistles, she honks. */
    @Override
    protected SoundEvent call() {
        return isMale() ? Islands.BOOBY_WHISTLE.get() : Islands.BOOBY_HONK.get();
    }

    public int dives() {
        return dives;
    }

    public int caught() {
        return caught;
    }

    public int presents() {
        return presents;
    }

    // --- Food

    /** Every fish it eats makes its feet bluer. */
    @Override
    public void fed() {
        super.fed();
        if (!level().isClientSide()) {
            setBlue(getBlue() + FISH_BLUE);
        }
    }

    @Override
    protected boolean wantsMore() {
        return getBlue() < 0.99F;
    }

    @Override
    protected void onFed(ServerLevel level, Player player) {
        player.displayClientMessage(Component.translatable("entity.reikosfarming.booby." + (getBlue() > 0.9F ? "bluest" : getBlue() >= BLUE_ENOUGH ? "blue" : "pale")), true);
    }

    // --- Its nest

    @Override
    protected void checkHome(ServerLevel level) {
        BlockPos home = getHome();
        if (home != null && level.isLoaded(home) && !level.getBlockState(home.above()).is(Islands.BOOBY_NEST)) {
            setHome(null);
        }
        if (getHome() == null && !isBaby() && random.nextInt(4) == 0) {
            BlockPos at = blockPosition();
            BlockPos.betweenClosedStream(at.offset(-12, -4, -12), at.offset(12, 4, 12)).filter(pos -> level.getBlockState(pos).is(Islands.BOOBY_NEST))
                    .map(BlockPos::immutable).sorted(Comparator.comparingDouble(pos -> pos.distSqr(at)))
                    .filter(pos -> BoobyNestBlock.residents(level, pos, getUUID()) < 2).findFirst().ifPresent(pos -> setHome(pos.below()));
        }
    }

    /** Its nest, or null if it has none. */
    @Nullable
    public BlockPos nest() {
        BlockPos home = getHome();
        return home != null && level().getBlockState(home.above()).is(Islands.BOOBY_NEST) ? home.above() : null;
    }

    /** It lays an egg in its nest, or scrapes one out where it is. Returns where, or null if there's no room for one. */
    @Nullable
    public BlockPos layEgg(ServerLevel level) {
        BlockPos nest = nest();
        if (nest != null && nest.closerToCenterThan(position(), 16.0)) {
            BlockState state = level.getBlockState(nest);
            if (state.getValue(BoobyNestBlock.EGGS) >= BoobyNestBlock.MAX_EGGS) {
                return null;
            }
            level.setBlock(nest, state.setValue(BoobyNestBlock.EGGS, state.getValue(BoobyNestBlock.EGGS) + 1), Block.UPDATE_ALL);
        } else {
            nest = BlockPos.findClosestMatch(blockPosition(), 3, 1, pos -> BoobyNestBlock.isGoodSpot(level, pos)).orElse(null);
            if (nest == null) {
                return null;
            }
            level.setBlock(nest, Islands.BOOBY_NEST.get().defaultBlockState().setValue(BoobyNestBlock.EGGS, 1), Block.UPDATE_ALL);
        }
        playSound(SoundEvents.CHICKEN_EGG, 0.8F, 0.8F);
        setHome(nest.below());
        return nest;
    }

    /** A pair has an egg, not a chick. */
    @Override
    public void spawnChildFromBreeding(ServerLevel level, Animal mate) {
        BlockPos nest = layEgg(level);
        if (nest == null) {
            super.spawnChildFromBreeding(level, mate); // nowhere for a nest here
            return;
        }
        if (mate instanceof BoobyEntity other) {
            other.setHome(nest.below());
        }
        finalizeSpawnChildFromBreeding(level, mate, null);
    }

    // --- Dancing

    /** Whether he feels like dancing: with blue feet, and not too soon after the last time. */
    public boolean canDance() {
        return isMale() && !isBaby() && getBlue() >= BLUE_ENOUGH && level().getGameTime() >= danceAt && !isFlying() && !isInWater() && !isInLove() && isOut();
    }

    public void setDanceAt(long time) {
        danceAt = time;
    }

    /** How often whoever he's dancing for has bobbed down. */
    public int steps() {
        return steps;
    }

    /** He has danced to the end, for {@code with}. */
    private void danced(ServerLevel level, LivingEntity with) {
        danceAt = level.getGameTime() + REST_TIME;
        if (with instanceof BoobyEntity her) {
            if (her.getAge() == 0 && level.getEntitiesOfClass(BoobyEntity.class, new AABB(blockPosition()).inflate(24.0)).size() < CROWD) {
                BlockPos nest = her.layEgg(level);
                if (nest != null) {
                    setHome(nest.below());
                    her.setAge(REST_TIME * 2);
                    level.broadcastEntityEvent(her, (byte) 18);
                }
            }
        } else if (with instanceof Player player && steps >= STEPS) {
            setTrusting(true);
            level.broadcastEntityEvent(this, (byte) 18);
            if (random.nextDouble() < Islands.boobyPresentChance()) {
                present(level, player);
            }
        }
    }

    /** He picks something up off the ground and gives it to {@code player}: a stick, a feather, a shell. */
    public void present(ServerLevel level, Player player) {
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, this).withParameter(LootContextParams.ORIGIN, position())
                .create(LootContextParamSets.GIFT);
        level.getServer().reloadableRegistries().getLootTable(Islands.BOOBY_PRESENT).getRandomItems(params).forEach(stack -> toss(stack, player));
        presents++;
        playSound(call(), 1.0F, getVoicePitch());
    }

    private void toss(ItemStack stack, Entity to) {
        ItemEntity item = spawnAtLocation(stack, 0.4F);
        if (item != null) {
            item.setDeltaMovement(to.position().subtract(position()).scale(0.1).add(0.0, 0.16, 0.0));
        }
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        if (actionLeft > 0 && --actionLeft == 0) {
            setActionId(0);
        }
        if (tickCount % 1200 == 0) {
            setBlue(getBlue() - FADE / 20.0F);
        }
        if (tickCount % 20 == 0 && !getCarried().isEmpty() && isHungry() && !isFlying()) {
            eatCarried();
        }
    }

    /** One that's dancing or on its eggs stays put, unless it's really in trouble. */
    @Nullable
    @Override
    protected Vec3 lookOut() {
        return getAction() == Action.DANCING || getAction() == Action.SITTING ? null : super.lookOut();
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        setKind(random.nextBoolean() ? MALE : FEMALE);
        setBlue(0.35F + random.nextFloat() * 0.6F);
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Blue", getBlue());
        tag.putLong("DanceAt", danceAt);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setBlue(tag.contains("Blue") ? tag.getFloat("Blue") : 0.6F);
        danceAt = tag.getLong("DanceAt");
    }

    // --- Goals

    /** The nearest wild fish it could get at from the air, or null. */
    @Nullable
    public Entity findPrey() {
        return level().getEntities(this, getBoundingBox().inflate(SIGHT, 14.0, SIGHT), Shores::isWildFish).stream()
                .filter(fish -> SeaAnimal.surfaceOver(level(), fish.blockPosition()) - fish.getY() < 5.5 && level().canSeeSky(BlockPos.containing(fish.getX(),
                        SeaAnimal.surfaceOver(level(), fish.blockPosition()) + 1.0, fish.getZ())))
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** Whether another one near it has just gone in after a fish. */
    private boolean flockDives() {
        long now = level().getGameTime();
        return !level().getEntitiesOfClass(BoobyEntity.class, getBoundingBox().inflate(FLOCK), booby -> booby != this && booby.divedAt != NEVER && now - booby.divedAt < 100).isEmpty();
    }

    /** Hungry, or because the others are, it flies up over a fish, folds its wings and drops on it. */
    private final class FishGoal extends Goal {
        @Nullable
        private Entity prey;
        private int ticks;
        private boolean stooping;

        FishGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!canFly() || isFlying() || !isOut() || isInLove() || !getCarried().isEmpty() || (tickCount + getId()) % 20 > 1
                    || !isHungry() && !(flockDives() && random.nextInt(4) == 0) && random.nextInt(60) != 0) {
                return false;
            }
            prey = findPrey();
            return prey != null;
        }

        @Override
        public boolean canContinueToUse() {
            return prey != null && ticks < 400 && Shores.isWildFish(prey) && isFlying();
        }

        @Override
        public void start() {
            ticks = 0;
            stooping = false;
            takeOff();
            divedAt = level().getGameTime();
            playSound(call(), 1.0F, getVoicePitch());
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (prey == null) {
                return;
            }
            ticks++;
            double top = SeaAnimal.surfaceOver(level(), prey.blockPosition());
            Vec3 over = new Vec3(prey.getX(), top, prey.getZ());
            if (!stooping) {
                steer(over.add(0.0, DIVE_HEIGHT, 0.0), 0.45);
                if (over.subtract(position()).horizontalDistance() < 1.2 && getY() > top + DIVE_HEIGHT * 0.75) {
                    stooping = true;
                    act(Action.DIVING, 60);
                }
                return;
            }
            steer(over.add(0.0, -2.0, 0.0), 1.15);
            if (isInWater()) {
                dives++;
                if (level() instanceof ServerLevel level) {
                    level.sendParticles(ParticleTypes.SPLASH, getX(), top + 0.1, getZ(), 40, 0.4, 0.2, 0.4, 0.2);
                    level.sendParticles(ParticleTypes.BUBBLE, getX(), top - 0.6, getZ(), 24, 0.2, 0.5, 0.2, 0.05);
                }
                playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 0.6F, 1.4F);
                if (prey.position().subtract(position()).horizontalDistance() < 2.6 && prey.getY() > getY() - 6.0) {
                    catchFish(prey);
                }
                prey = null;
                setActionId(0);
                land();
            } else if (onGround()) {
                prey = null;
            }
        }

        @Override
        public void stop() {
            prey = null;
            if (isFlying() && getLanding() == null) {
                release();
            }
        }
    }

    /** It has caught {@code fish}: it eats it if it's hungry, and else takes it along. */
    public void catchFish(Entity fish) {
        ItemStack stack = Otters.catchOf(fish);
        fish.discard();
        caught++;
        carry(stack);
        if (isHungry()) {
            eatCarried();
        }
    }

    /** With a fish in its bill it looks for somebody who's been good to it, and else takes it home. */
    private final class BringGoal extends Goal {
        @Nullable
        private Player friend;
        private int ticks;

        BringGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (getCarried().isEmpty() || isFlying() || isBaby()) {
                return false;
            }
            friend = isTrusting() ? level().getNearestPlayer(getX(), getY(), getZ(), RANGE, player -> !player.isSpectator()) : null;
            return friend != null || nest() != null;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public boolean canContinueToUse() {
            return !getCarried().isEmpty() && !isFlying() && ticks < 200;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            BlockPos nest = nest();
            Vec3 to = friend != null ? friend.position() : nest != null ? Vec3.atBottomCenterOf(nest) : position();
            double far = distanceToSqr(to);
            if (friend != null) {
                getLookControl().setLookAt(friend);
            }
            if (far < 2.5 * 2.5) {
                if (friend != null) {
                    toss(getCarried(), friend);
                    carry(ItemStack.EMPTY);
                    playSound(call(), 1.0F, getVoicePitch());
                } else {
                    eatCarried(); // or one of the young ones does
                }
                return;
            }
            if (ticks++ == 0 && far > 6.0 * 6.0 || ticks == 100) {
                Vec3 spot = friend == null ? to : landingNear(to, 1.0, 2.5, pos -> !Shores.isWater(level(), pos));
                if (spot != null) {
                    flyTo(spot, 4.0);
                    return;
                }
            }
            if (ticks % 20 == 1) {
                getNavigation().moveTo(to.x, to.y, to.z, 1.1);
            }
        }
    }

    /** Whoever he'd dance for: a female near him, or else somebody he can see. */
    @Nullable
    private LivingEntity findPartner() {
        LivingEntity her = level().getEntitiesOfClass(BoobyEntity.class, getBoundingBox().inflate(DANCE_RANGE, 2.0, DANCE_RANGE),
                booby -> booby != this && !booby.isMale() && !booby.isBaby() && !booby.isFlying() && booby.getAction() == Action.NONE && booby.isAlive())
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        Player player = level().getNearestPlayer(getX(), getY(), getZ(), DANCE_RANGE, somebody -> !somebody.isSpectator() && hasLineOfSight(somebody));
        return player != null && (her == null || random.nextBoolean()) ? player : her;
    }

    /** He lifts his feet, one after the other, and points at the sky. */
    private final class DanceGoal extends Goal {
        @Nullable
        private LivingEntity with;
        private int ticks;

        DanceGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!canDance() || random.nextInt(reducedTickDelay(80)) != 0) {
                return false;
            }
            with = findPartner();
            return with != null;
        }

        @Override
        public boolean canContinueToUse() {
            return with != null && with.isAlive() && ticks < DANCE_TIME && !isFlying() && !isInWater() && distanceToSqr(with) < DANCE_RANGE * DANCE_RANGE * 2.0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            steps = 0;
            partnerDown = with != null && with.isShiftKeyDown();
            partner = with == null ? null : with.getUUID();
            getNavigation().stop();
            act(Action.DANCING, 0);
            playSound(call(), 1.0F, getVoicePitch());
        }

        @Override
        public void tick() {
            if (with == null) {
                return;
            }
            ticks++;
            getNavigation().stop();
            getLookControl().setLookAt(with, 30.0F, 30.0F);
            yBodyRot = Mth.rotLerp(0.3F, yBodyRot, yHeadRot);
            if (ticks % DANCE_ROUND == DANCE_ROUND * 2 / 3) {
                playSound(call(), 1.2F, getVoicePitch() * 1.1F); // bill to the sky
            } else if (ticks % 16 == 0) {
                playSound(SoundEvents.CHICKEN_STEP, 0.3F, 0.7F);
            }
            if (with instanceof Player player) {
                boolean down = player.isShiftKeyDown();
                if (down && !partnerDown && ++steps <= STEPS && level() instanceof ServerLevel level) {
                    level.sendParticles(ParticleTypes.NOTE, getX(), getY() + 1.1, getZ(), 1, 0.2, 0.1, 0.2, 1.0);
                }
                partnerDown = down;
            } else if (with instanceof BoobyEntity her) {
                her.getLookControl().setLookAt(BoobyEntity.this, 30.0F, 30.0F);
                her.getNavigation().stop();
            }
            if (ticks >= DANCE_TIME && level() instanceof ServerLevel level) {
                danced(level, with);
            }
        }

        @Override
        public void stop() {
            if (getAction() == Action.DANCING) {
                setActionId(0);
            }
            danceAt = Math.max(danceAt, level().getGameTime() + 600);
            with = null;
            partner = null;
        }
    }

    /** Who he's dancing for, or null. */
    @Nullable
    public UUID getPartner() {
        return partner;
    }

    /** With eggs in the nest, one of the two is always on them. */
    private final class BroodGoal extends Goal {
        private int ticks;
        private int time;

        BroodGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        private boolean needsMe() {
            BlockPos nest = nest();
            return nest != null && level().getBlockState(nest).getValue(BoobyNestBlock.EGGS) > 0 && level().getEntitiesOfClass(BoobyEntity.class, new AABB(nest).inflate(1.0),
                    booby -> booby != BoobyEntity.this && booby.getAction() == Action.SITTING).isEmpty();
        }

        @Override
        public boolean canUse() {
            return !isBaby() && !isFlying() && !isInLove() && getCarried().isEmpty() && (tickCount + getId()) % 40 < 2 && needsMe();
        }

        @Override
        public boolean canContinueToUse() {
            return !isFlying() && ticks < time && (getAction() == Action.SITTING ? nest() != null && !(isHungry() && isOut()) : needsMe());
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            time = 1200 + random.nextInt(1200);
        }

        @Override
        public void tick() {
            BlockPos nest = nest();
            if (nest == null) {
                return;
            }
            Vec3 at = Vec3.atBottomCenterOf(nest);
            double flat = position().subtract(at).horizontalDistance();
            ticks++;
            if (flat < 0.35) {
                getNavigation().stop();
                if (getAction() != Action.SITTING) {
                    act(Action.SITTING, 0);
                }
            } else if (flat > 7.0 && ticks == 1) {
                flyTo(at, 3.0);
            } else if (flat < 1.5) {
                getMoveControl().setWantedPosition(at.x, at.y, at.z, 0.7);
            } else if (ticks % 20 == 1 && !getNavigation().moveTo(at.x, at.y, at.z, 1.0) && ticks > 60) {
                flyTo(at, 3.0);
            }
        }

        @Override
        public void stop() {
            if (getAction() == Action.SITTING) {
                setActionId(0);
            }
        }
    }
}
