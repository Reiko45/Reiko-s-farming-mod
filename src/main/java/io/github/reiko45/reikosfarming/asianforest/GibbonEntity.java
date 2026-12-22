package io.github.reiko45.reikosfarming.asianforest;

import io.github.reiko45.reikosfarming.ape.PrimateEntity;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.jungle.FruitTableBlockEntity;
import io.github.reiko45.reikosfarming.jungle.Jungles;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A gibbon, the acrobat of the Asian forests: long arms, no tail, and on the ground it walks upright with its hands held up out of the way.
 * See {@link AsianForests}.
 *
 * <ul>
 *   <li>It jumps for a branch overhead and goes off hand over hand under the leaves, from one hold to the next ({@link SwingGoal}). When
 *       it's scared that's how it gets away.</li>
 *   <li>At first light a family sings ({@link SongGoal}): the old pair first, then the rest. A siamang's throat blows up like a balloon.
 *       Where a family that trusts you has sung, no monkey comes raiding within {@code gibbonSongRadius} blocks for a day, and the farm
 *       animals that heard it start the day in a better mood.</li>
 *   <li>One that trusts you brings fruit down from the treetops every {@code gibbonFruitTime} ticks, and puts it on a Fruit Table; or into
 *       your hands, if there's no table near.</li>
 * </ul>
 */
public class GibbonEntity extends PrimateEntity {
    /** The siamang is the big black one with the throat sac. */
    public static final String SIAMANG = "siamang";
    /** Dark or blond, with white hands and a white ring round the face: both in the same family. */
    public static final List<String> WHITE_HANDED = List.of("white_handed_dark", "white_handed_blond");
    /** The males are black with golden cheeks, the females golden all over. */
    public static final String YELLOW_CHEEKED = "yellow_cheeked";
    public static final List<String> COATS = List.of("white_handed_dark", "white_handed_blond", YELLOW_CHEEKED, SIAMANG);
    /** How far its hand is over its feet as it hangs by it, in blocks. */
    public static final double REACH = 1.62;
    /** How far off a branch it'll jump for, from the ground, across and up; and how far it swings from one hold to the next. */
    private static final int JUMP_REACH = 6;
    private static final double SHORTEST_SWING = 1.9;
    private static final double LONGEST_SWING = 4.3;
    /** How many swings it takes at a time. */
    private static final int FEWEST_SWINGS = 6;
    private static final int MOST_SWINGS = 14;
    /** How long a song is, in ticks, and how long a family holds its ground with it. */
    public static final int SONG_TIME = 260;
    public static final long SONG_LASTS = 25000L;
    /** How much better farm animals feel for having heard it. */
    public static final float SONG_CHEER = 5.0F;
    /** How far off it takes fruit to a table, and how near it has to be to somebody to give it to them. */
    public static final int TABLE_SEARCH = 24;
    private static final double GIVE_RANGE = 16.0;

    private static final EntityDataAccessor<Boolean> DATA_HANGING = SynchedEntityData.defineId(GibbonEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> DATA_SWINGS = SynchedEntityData.defineId(GibbonEntity.class, EntityDataSerializers.BYTE);

    /** When it last sang, and is next to look for fruit, as game times. */
    private long sangAt = Long.MIN_VALUE;
    private long nextFruit;
    /** The fruit it's bringing down. */
    private ItemStack gift = ItemStack.EMPTY;
    @Nullable
    private Vec3 awayFrom;
    /** Ticks it still joins in for, somebody else having started the song. */
    private int singTicks;
    /** Swings from hold to hold it has made. Not saved. */
    private int swings;
    // Client side: ticks since it last changed hands, and how far it is into hanging.
    private int sinceSwing;
    private byte lastSwing;
    private float hang;
    private float oldHang;

    public GibbonEntity(EntityType<? extends GibbonEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void addOwnGoals() {
        goalSelector.addGoal(0, new SwingGoal(true));
        goalSelector.addGoal(4, new BringFruitGoal());
        goalSelector.addGoal(7, new SongGoal());
        goalSelector.addGoal(7, new SwingGoal(false));
        goalSelector.addGoal(10, new RoostGoal());
        goalSelector.addGoal(10, new SleepHereGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_HANGING, false);
        builder.define(DATA_SWINGS, (byte) 0);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    public TagKey<Item> food() {
        return AsianForests.GIBBON_FOOD;
    }

    @Override
    protected ItemStack snack() {
        return new ItemStack(random.nextBoolean() ? Items.APPLE : Items.GLOW_BERRIES);
    }

    public boolean isSiamang() {
        return SIAMANG.equals(getCoat());
    }

    // --- Hanging about

    /** Whether it's off the ground, hanging by its hands or flying from one to the other. Works on the client too. */
    public boolean isHanging() {
        return entityData.get(DATA_HANGING);
    }

    /** Which hold it has got to, counting up: it takes the odd ones with its left hand. Works on the client too. */
    public int hold() {
        return entityData.get(DATA_SWINGS);
    }

    /** How many times it has swung from one hold to the next. Not saved. */
    public int swings() {
        return swings;
    }

    /** It hangs under a branch by a tree without being up the trunk. */
    @Override
    public boolean isClimbing() {
        return !isHanging() && super.isClimbing();
    }

    /** Client side: how far it is into hanging, 0 to 1. */
    public float getHanging(float partialTick) {
        return Mth.lerp(partialTick, oldHang, hang);
    }

    /** Client side: how many ticks ago it last changed hands. */
    public float sinceSwing(float partialTick) {
        return sinceSwing + partialTick;
    }

    private boolean isOpen(BlockPos pos) {
        return level().getBlockState(pos).getCollisionShape(level(), pos).isEmpty() && level().getFluidState(pos).isEmpty();
    }

    /** Whether it could hang from {@code pos}: a branch, leaves or a beam, with room under it. */
    public boolean isHold(BlockPos pos) {
        return level().isLoaded(pos) && level().getBlockState(pos).is(AsianForests.GIBBON_HOLDS) && isOpen(pos.below()) && isOpen(pos.below(2));
    }

    /** Where its feet are as it hangs from {@code hold}. */
    public static Vec3 under(BlockPos hold) {
        return new Vec3(hold.getX() + 0.5, hold.getY() - REACH, hold.getZ() + 0.5);
    }

    /** Where it is {@code part} of the way from {@code from} to {@code to}: it flies up a little between two holds. */
    private static Vec3 along(Vec3 from, Vec3 to, double part) {
        double rise = Math.sin(part * Math.PI) * Math.min(0.3, from.subtract(to).horizontalDistance() * 0.09);
        return from.lerp(to, part).add(0.0, rise, 0.0);
    }

    /** Whether there's nothing in its way from {@code from} to {@code to}. */
    private boolean isClear(Vec3 from, Vec3 to) {
        // The steps are so short, and the box so much wider than it is, that it can't clip the corner of a trunk between two of them.
        int steps = Math.max(1, Mth.ceil(from.distanceTo(to) / 0.25));
        for (int step = 1; step <= steps; step++) {
            AABB box = getDimensions(getPose()).makeBoundingBox(along(from, to, step / (double) steps)).inflate(0.1, -0.04, 0.1);
            if (!level().noBlockCollision(this, box)) {
                return false;
            }
        }
        return true;
    }

    /** The nearest branch it could jump for from where it stands, or null. */
    @Nullable
    public BlockPos findFirstHold() {
        BlockPos at = blockPosition();
        List<BlockPos> holds = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-JUMP_REACH, 2, -JUMP_REACH), at.offset(JUMP_REACH, JUMP_REACH + 1, JUMP_REACH))) {
            if (isHold(pos)) {
                holds.add(pos.immutable());
            }
        }
        holds.sort(Comparator.comparingDouble(pos -> pos.distSqr(at)));
        return holds.stream().limit(12).filter(pos -> isClear(position(), under(pos))).findFirst().orElse(null);
    }

    /** The next hold from {@code from}, more or less the way it's going, or null if that's the end of the branches. */
    @Nullable
    public BlockPos findNextHold(BlockPos from, @Nullable Vec3 heading) {
        BlockPos best = null;
        double bestScore = -Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(from.offset(-4, -1, -4), from.offset(4, 1, 4))) {
            Vec3 way = new Vec3(pos.getX() - from.getX(), 0.0, pos.getZ() - from.getZ());
            double far = way.length();
            if (far < SHORTEST_SWING || far > LONGEST_SWING) {
                continue;
            }
            double ahead = heading == null ? 0.0 : way.scale(1.0 / far).dot(heading);
            double score = ahead * 2.0 + random.nextDouble();
            if (heading != null && ahead < 0.15 || score <= bestScore || !isHold(pos) || !isClear(under(from), under(pos))) {
                continue;
            }
            best = pos.immutable();
            bestScore = score;
        }
        return best;
    }

    @Override
    public void takeFright(Vec3 from) {
        super.takeFright(from);
        awayFrom = from;
        singTicks = 0;
    }

    // --- The song

    /** Whether it's the time of day gibbons sing. */
    public static boolean isSongTime(Level level) {
        long time = Math.floorMod(level.getDayTime(), 24000L);
        return (time >= 23200L || time < 2600L) && !level.isRaining();
    }

    /** Whether it sang less than {@code ticks} ago. */
    public boolean hasSungWithin(long ticks) {
        return sangAt != Long.MIN_VALUE && level().getGameTime() - sangAt < ticks;
    }

    /** Whether its song keeps monkeys off the crops round it: it trusts people, and it has sung in the last day. */
    public boolean holdsGround() {
        return isAlive() && isTrusting() && hasSungWithin(SONG_LASTS);
    }

    /** The song's over. The family has let the forest know that this is its ground, and the farm's animals have been well woken. */
    public void sung(ServerLevel level) {
        sangAt = level.getGameTime();
        int radius = AsianForests.gibbonSongRadius();
        if (!isTrusting() || radius <= 0 || !AnimalCare.enabled()) {
            return;
        }
        for (Animal animal : level.getEntitiesOfClass(Animal.class, getBoundingBox().inflate(radius), AnimalCare::isCaredFor)) {
            AnimalCare.setMood(animal, AnimalCare.state(animal).mood() + SONG_CHEER);
            level.sendParticles(ParticleTypes.NOTE, animal.getX(), animal.getY() + animal.getBbHeight() + 0.3, animal.getZ(), 1, 0.2, 0.1, 0.2, 0.5);
        }
    }

    // --- Fruit

    /** It won't bring any more fruit down before game time {@code time}. */
    public void setNextFruit(long time) {
        nextFruit = time;
    }

    public ItemStack gift() {
        return gift;
    }

    /** It has found something up there, and brings it down. */
    public void bring(ItemStack fruit) {
        gift = fruit;
        carry(fruit);
        nextFruit = level().getGameTime() + AsianForests.gibbonFruitTime();
    }

    private boolean isFruitDue() {
        return isTrusting() && !isBaby() && gift.isEmpty() && AsianForests.gibbonFruitTime() > 0 && level().getGameTime() >= nextFruit;
    }

    /** Whoever harms it as it brings fruit gets it at their feet. */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (!gift.isEmpty()) {
            spawnAtLocation(gift);
            gift = ItemStack.EMPTY;
        }
    }

    /** It drops from branch to branch, and lands on its feet. */
    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            oldHang = hang;
            hang = Mth.clamp(hang + (isHanging() ? 0.2F : -0.2F), 0.0F, 1.0F);
            byte now = entityData.get(DATA_SWINGS);
            sinceSwing = now == lastSwing ? sinceSwing + 1 : 0;
            lastSwing = now;
        }
    }

    // --- The rest

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        if (WHITE_HANDED.contains(getCoat())) {
            setCoat(WHITE_HANDED.get(random.nextInt(WHITE_HANDED.size()))); // dark and blond in one family
        }
        return result;
    }

    @Override
    protected SoundEvent getCall() {
        return AsianForests.GIBBON_HOOT.get();
    }

    @Override
    protected SoundEvent getAlarmCall() {
        return AsianForests.GIBBON_HOOT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return AsianForests.GIBBON_SQUEAL.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AsianForests.GIBBON_SQUEAL.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.07F, 1.4F);
    }

    /** Its arms reach a long way over its head. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(0.6, 1.2, 0.6);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (sangAt != Long.MIN_VALUE) {
            tag.putLong("SangAt", sangAt);
        }
        tag.putLong("NextFruit", nextFruit);
        if (!gift.isEmpty()) {
            tag.put("Gift", gift.save(registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        sangAt = tag.contains("SangAt") ? tag.getLong("SangAt") : Long.MIN_VALUE;
        nextFruit = tag.getLong("NextFruit");
        gift = ItemStack.parseOptional(registryAccess(), tag.getCompound("Gift"));
        carry(gift);
    }

    // --- Goals

    /**
     * It jumps for a branch, swings along from hold to hold under the leaves, and lets go again. One way for the fun of it, the other to get
     * away from something.
     */
    private final class SwingGoal extends Goal {
        private static final int REST = 50;

        private final boolean escape;
        @Nullable
        private BlockPos hold;
        @Nullable
        private Vec3 from;
        @Nullable
        private Vec3 heading;
        private int ticks;
        private int time;
        private int left;
        private int rest;
        private int nextLook;
        private boolean done;

        SwingGoal(boolean escape) {
            this.escape = escape;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (isBaby() || isHanging() || !onGround() || isInWater() || isPassenger() || isLeashed() || escape != isAlarmed()) {
                return false;
            }
            if (!escape && (--nextLook > 0 || !isAtEase() || level().isNight())) {
                return false;
            }
            nextLook = reducedTickDelay(isFruitDue() ? 80 : 200 + random.nextInt(300));
            hold = findFirstHold();
            return hold != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !done && hold != null && !isInWater() && !isPassenger() && !isLeashed();
        }

        /** It can't very well stop in the middle of the air. */
        @Override
        public boolean isInterruptable() {
            return !isHanging();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            done = false;
            rest = 0;
            left = FEWEST_SWINGS + random.nextInt(MOST_SWINGS - FEWEST_SWINGS + 1);
            heading = awayFrom == null || !isAlarmed() ? null : flat(position().subtract(awayFrom));
            getNavigation().stop();
            setAction(Action.NONE);
            if (hold == null) {
                return;
            }
            Vec3 to = under(hold);
            swing(6 + Mth.ceil(to.subtract(position()).length() * 1.6));
            playSound(SoundEvents.AZALEA_LEAVES_HIT, 0.5F, 1.2F);
        }

        @Nullable
        private static Vec3 flat(Vec3 way) {
            Vec3 flat = new Vec3(way.x, 0.0, way.z);
            return flat.lengthSqr() < 1.0E-3 ? null : flat.normalize();
        }

        /** Off to {@link #hold}, over {@code swingTime} ticks. */
        private void swing(int swingTime) {
            from = position();
            ticks = 0;
            time = swingTime;
            setNoGravity(true);
            entityData.set(DATA_HANGING, true);
            entityData.set(DATA_SWINGS, (byte) (entityData.get(DATA_SWINGS) + 1));
        }

        @Override
        public void tick() {
            if (done || hold == null || from == null) {
                return;
            }
            Vec3 to = under(hold);
            setDeltaMovement(Vec3.ZERO);
            if (ticks < time) {
                ticks++;
                Vec3 at = along(from, to, ticks / (double) time);
                Vec3 way = flat(to.subtract(from));
                if (way != null) {
                    heading = way;
                    float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F;
                    setYRot(Mth.approachDegrees(getYRot(), yaw, 35.0F));
                    yBodyRot = getYRot();
                    yHeadRot = getYRot();
                }
                setPos(at);
                fallDistance = 0.0F;
                if (ticks == time) {
                    level().playSound(null, hold, level().getBlockState(hold).getSoundType(level(), hold, GibbonEntity.this).getStepSound(), getSoundSource(), 0.5F, 1.3F);
                    rest = !isAlarmed() && random.nextInt(4) == 0 ? REST + random.nextInt(REST) : 0;
                }
                return;
            }
            if (!isHold(hold)) {
                letGo(); // somebody has cut the branch
                return;
            }
            if (rest > 0 && !isAlarmed()) {
                rest--;
                return;
            }
            BlockPos next = --left > 0 || isOverWater() && left > -MOST_SWINGS ? findNextHold(hold, heading) : null;
            if (next == null && left > 0) {
                next = findNextHold(hold, null); // the end of the branches: round and back
            }
            if (next == null) {
                letGo();
                return;
            }
            hold = next;
            swings++;
            swing(Math.max(5, Mth.ceil(under(next).subtract(position()).horizontalDistance() * (isAlarmed() ? 2.4 : 3.2))));
        }

        private boolean isOverWater() {
            BlockPos.MutableBlockPos below = blockPosition().mutable();
            for (int down = 0; down < 24; down++) {
                below.move(0, -1, 0);
                if (!isOpen(below)) {
                    return !level().getFluidState(below).isEmpty();
                }
            }
            return false;
        }

        private void letGo() {
            done = true;
            if (isFruitDue() && level() instanceof ServerLevel level) {
                AsianForests.forage(level, GibbonEntity.this, AsianForests.GIBBON_FRUIT_LOOT).stream().findFirst().ifPresent(GibbonEntity.this::bring);
            }
        }

        @Override
        public void stop() {
            if (isHanging() && heading != null) {
                setDeltaMovement(heading.scale(0.12));
            }
            entityData.set(DATA_HANGING, false);
            setNoGravity(false);
            hold = null;
            from = null;
            done = false;
        }
    }

    /** The family sings the sun up. The one that starts it calls on the rest to join in. */
    private final class SongGoal extends Goal {
        private int nextLook;
        private int ticks;
        private boolean starts;

        SongGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (isBaby() || !isAtEase()) {
                return false;
            }
            if (singTicks > 0) {
                starts = false;
                return true;
            }
            if (--nextLook > 0 || !isSongTime(level()) || hasSungWithin(12000L)) {
                return false;
            }
            nextLook = reducedTickDelay(40 + random.nextInt(60));
            starts = true;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return isAtEase() && ticks < SONG_TIME && (starts || singTicks > 0);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().stop();
            setAction(Action.SING);
            if (starts) {
                sangAt = level().getGameTime(); // whatever comes of it, the others needn't start one of their own
                for (PrimateEntity other : troop()) {
                    if (other instanceof GibbonEntity gibbon && !gibbon.isBaby() && gibbon.isAtEase()) {
                        gibbon.sangAt = sangAt;
                        gibbon.singTicks = SONG_TIME - 30 - random.nextInt(30);
                    }
                }
                sing(3.5F);
            }
        }

        private void sing(float volume) {
            playSound((isSiamang() ? AsianForests.SIAMANG_SONG : AsianForests.GIBBON_SONG).get(), volume, isMale() ? 0.94F : 1.04F);
        }

        @Override
        public void tick() {
            if (singTicks > 0) {
                singTicks--;
            }
            ticks++;
            if (!starts && ticks == 40 + getId() % 3 * 25) {
                sing(1.6F); // the answer
            }
            if (ticks % 30 == 10 && level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.NOTE, getX(), getY() + getBbHeight() + 0.35, getZ(), 1, 0.2, 0.1, 0.2, 0.6);
            }
            if (starts && ticks == SONG_TIME && level() instanceof ServerLevel level) {
                sung(level);
            }
        }

        @Override
        public void stop() {
            singTicks = 0;
            setAction(Action.NONE);
        }
    }

    /** It has fruit for the Fruit Table, or for whoever's about, or else for itself. */
    private final class BringFruitGoal extends Goal {
        private static final int GIVE_UP_TIME = 400;

        @Nullable
        private BlockPos table;
        @Nullable
        private Player person;
        private int ticks;

        BringFruitGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return !gift.isEmpty() && onGround() && !isAlarmed() && !isAsleep();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            carry(gift);
            person = null;
            table = level() instanceof ServerLevel level ? Jungles.tablesNear(level, blockPosition(), TABLE_SEARCH).stream()
                    .map(FruitTableBlockEntity::getBlockPos).min(Comparator.comparingDouble(pos -> pos.distSqr(blockPosition()))).orElse(null) : null;
            if (table == null) {
                person = level().getNearestPlayer(getX(), getY(), getZ(), GIVE_RANGE, one -> !one.isSpectator() && one.isAlive());
            }
            walk();
        }

        private void walk() {
            if (table != null) {
                getNavigation().moveTo(table.getX() + 0.5, table.getY(), table.getZ() + 0.5, 1.2);
            } else if (person != null) {
                getNavigation().moveTo(person, 1.2);
            }
        }

        @Override
        public void tick() {
            if (gift.isEmpty()) {
                return;
            }
            ticks++;
            Vec3 to = table != null ? Vec3.atBottomCenterOf(table) : person != null && person.isAlive() ? person.position() : null;
            if (to == null || ticks > GIVE_UP_TIME) {
                fed(gift); // nobody wants it: it has it itself
                gift = ItemStack.EMPTY;
                return;
            }
            getLookControl().setLookAt(to.x, to.y + 0.5, to.z);
            if (distanceToSqr(to) > (table != null ? 4.0 : 6.0)) {
                if (ticks % 15 == 0 || getNavigation().isDone()) {
                    walk();
                }
                return;
            }
            getNavigation().stop();
            swing(InteractionHand.MAIN_HAND);
            if (table != null && level().getBlockEntity(table) instanceof FruitTableBlockEntity fruitTable) {
                gift.shrink(fruitTable.add(gift));
            }
            if (!gift.isEmpty()) {
                spawnAtLocation(gift);
            }
            gift = ItemStack.EMPTY;
            playSound(getCall(), 0.7F, getVoicePitch());
        }

        @Override
        public boolean canContinueToUse() {
            return !gift.isEmpty() && !isAlarmed();
        }

        @Override
        public void stop() {
            carry(ItemStack.EMPTY);
            getNavigation().stop();
        }
    }
}
