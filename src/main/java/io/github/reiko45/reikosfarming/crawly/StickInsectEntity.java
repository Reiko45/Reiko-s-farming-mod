package io.github.reiko45.reikosfarming.crawly;

import io.github.reiko45.reikosfarming.crawly.Surfaces.Foothold;
import io.github.reiko45.reikosfarming.crawly.Surfaces.Trail;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A stick insect, which is to say a twig, or a leaf, or a dead leaf with a curl in it. You'll have walked past more of them than you've
 * seen.
 *
 * <ul>
 *   <li>It holds on to a trunk or the leaves of a tree, on top, on the side or underneath ({@link #getFace}). By day it only sways a
 *       little, like something in a breeze; by night it climbs about ({@link Surfaces}).</li>
 *   <li>Knock it, and it lets go, drops and plays dead ({@link #isPlayingDead}). When it thinks no one's looking, it climbs back up.</li>
 *   <li>What it eats is leaves, and what comes of that is Frass ({@code stickInsectFrassTime}), which does crops no end of good.</li>
 *   <li>There needn't be two of them: well fed, any of them lays Stick Insect Eggs. Ants take those for seeds and look after them till
 *       they hatch ({@link AntColonyBlockEntity}).</li>
 * </ul>
 */
public class StickInsectEntity extends CrawlyEntity {
    private static final EntityDataAccessor<Direction> DATA_FACE = SynchedEntityData.defineId(StickInsectEntity.class, EntityDataSerializers.DIRECTION);

    public static final List<String> KINDS = List.of("twig", "green", "leaf", "spectre");
    public static final int TWIG = 0;
    public static final int GREEN = 1;
    public static final int LEAF = 2;
    public static final int SPECTRE = 3;

    private static final int CLINGING = 4;
    private static final int PLAYING_DEAD = 8;

    /** How far it climbs in a tick, in blocks. */
    public static final double PACE = 0.016;
    /** How long it plays dead, in ticks. */
    public static final int DEAD_TIME = 160;
    /** How far off it can see a tree to climb, in blocks. */
    private static final int REACH = 10;
    /** The chance that there's an egg with the Frass. */
    public static final double EGG_CHANCE = 0.25;

    private static final double HALF_LENGTH = 0.32;
    private static final double THICK = 0.22;

    // Not saved, all but the last.
    @Nullable
    private Foothold hold;
    @Nullable
    private Trail trail;
    private double along;
    private int restTicks = 100;
    private int deadTicks;
    private int frassTicks;
    /** Client side: how far it has drawn its legs in, playing dead. */
    private float dead;
    private float oldDead;

    public StickInsectEntity(EntityType<? extends StickInsectEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.08)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 12.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new HoldStillGoal());
        goalSelector.addGoal(2, strollGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FACE, Direction.DOWN);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_FACE.equals(key)) {
            setBoundingBox(makeBoundingBox());
        }
    }

    // --- Its kind

    @Override
    public List<String> kinds() {
        return KINDS;
    }

    @Override
    public Item item(int kind) {
        return Crawlies.STICK_INSECT_ITEMS.get(kind).get();
    }

    @Override
    protected int wildKind(ServerLevelAccessor level, RandomSource random) {
        return kindIn(level.getBiome(blockPosition()), random);
    }

    /** Leaf insects and spectres where it's hot and green; twigs and green ones in any wood. */
    public static int kindIn(Holder<Biome> biome, RandomSource random) {
        if (biome.is(BiomeTags.IS_JUNGLE)) {
            int roll = random.nextInt(10);
            return roll < 5 ? LEAF : roll < 8 ? SPECTRE : roll < 9 ? GREEN : TWIG;
        }
        if (biome.is(BiomeTags.IS_SAVANNA)) {
            return random.nextInt(3) == 0 ? SPECTRE : TWIG;
        }
        return random.nextInt(biome.is(Biomes.DARK_FOREST) || biome.is(Biomes.BIRCH_FOREST) ? 2 : 3) == 0 ? GREEN : TWIG;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Crawlies.STICK_INSECT_FOOD);
    }

    // --- How it is. All of it works on the client too.

    /** Which way what it's holding on to is: down on the ground, up under a branch. */
    public Direction getFace() {
        return entityData.get(DATA_FACE);
    }

    /** Whether it's holding on to something, and not lying about on the ground. */
    public boolean isClinging() {
        return flag(CLINGING);
    }

    public boolean isPlayingDead() {
        return flag(PLAYING_DEAD);
    }

    // --- Holding on

    /** Holds on at {@code hold}, turned {@code turn} degrees on it (see {@link Surfaces#turn}). */
    public void clingTo(Foothold hold, float turn) {
        this.hold = hold;
        trail = null;
        settle(hold.point(level()), hold.up(), turn);
        getNavigation().stop();
    }

    private void settle(Vec3 at, Direction up, float turn) {
        entityData.set(DATA_FACE, up.getOpposite());
        setFlag(CLINGING, true);
        setFlag(PLAYING_DEAD, false);
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);
        setYRot(turn);
        yBodyRot = turn;
        yHeadRot = turn;
        setPos(at.x, at.y, at.z);
    }

    /** Lets go, and drops. */
    public void letGo(boolean playDead) {
        if (isClinging()) {
            // Lying flat it reaches further than it did up against a wall: it lets itself down clear of that, or it would catch on every ledge.
            Direction out = getFace().getOpposite();
            double clear = HALF_LENGTH * getScale() * getAgeScale() + 0.02;
            setPos(getX() + out.getStepX() * clear, getY() + out.getStepY() * 0.1 - (out == Direction.DOWN ? 0.25 : 0.0), getZ() + out.getStepZ() * clear);
        }
        hold = null;
        trail = null;
        entityData.set(DATA_FACE, Direction.DOWN);
        setFlag(CLINGING, false);
        setNoGravity(false);
        if (playDead) {
            deadTicks = DEAD_TIME;
            setFlag(PLAYING_DEAD, true);
        }
    }

    /** Flat against what it holds on to: its position is the middle of its underside. */
    @Override
    protected AABB makeBoundingBox() {
        if (entityData == null) {
            return super.makeBoundingBox();
        }
        Direction out = getFace().getOpposite();
        double size = getScale() * getAgeScale();
        double x = HALF_LENGTH * size * (1 - Math.abs(out.getStepX()));
        double y = HALF_LENGTH * size * (1 - Math.abs(out.getStepY()));
        double z = HALF_LENGTH * size * (1 - Math.abs(out.getStepZ()));
        return new AABB(getX() - x, getY() - y, getZ() - z, getX() + x, getY() + y, getZ() + z)
                .expandTowards(out.getStepX() * THICK * size, out.getStepY() * THICK * size, out.getStepZ() * THICK * size);
    }

    /** Off along {@code way}, from its beginning. */
    private void climb(Trail way) {
        trail = way;
        along = 0.0;
    }

    /** Client and server: it goes where its feet take it, not where it's pushed. */
    @Override
    public void travel(Vec3 travelVector) {
        if (isClinging()) {
            setDeltaMovement(Vec3.ZERO);
            calculateEntityAnimation(true);
        } else {
            super.travel(travelVector);
        }
    }

    /** It walks up a trunk, too. */
    @Override
    public void calculateEntityAnimation(boolean includeHeight) {
        super.calculateEntityAnimation(true);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            oldDead = dead;
            dead = Mth.approach(dead, isPlayingDead() ? 1.0F : 0.0F, isPlayingDead() ? 0.25F : 0.08F);
        }
    }

    /** Client side: how far it has drawn its legs in, playing dead, 0 to 1. */
    public float getDead(float partialTick) {
        return Mth.lerp(partialTick, oldDead, dead);
    }

    /** As light as the air in front of it, not as dark as the trunk it's on. */
    @Override
    public Vec3 getLightProbePosition(float partialTick) {
        return getPosition(partialTick).add(Vec3.atLowerCornerOf(getFace().getOpposite().getNormal()).scale(0.3));
    }

    // --- Each tick

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (!isBaby() && --frassTicks <= 0) {
            frassTicks = Crawlies.frassTime() / 2 + random.nextInt(Math.max(1, Crawlies.frassTime()));
            if (isClinging() && level.hasNearbyAlivePlayer(getX(), getY(), getZ(), 32.0)) {
                dropFrass();
            }
        }
        if (isPlayingDead()) {
            if (--deadTicks <= 0) {
                setFlag(PLAYING_DEAD, false);
                restTicks = 20;
            }
        } else if (isClinging()) {
            cling(level);
        } else if (onGround() && !isInWater() && --restTicks <= 0) {
            findPerch(level);
        }
    }

    private void cling(ServerLevel level) {
        if (hold == null) {
            // Just come back into the world: it's where it was.
            hold = new Foothold(BlockPos.containing(position().add(Vec3.atLowerCornerOf(getFace().getOpposite().getNormal()).scale(0.2))), getFace());
        }
        if (tickCount % 10 == 0 && !hold.isGood(level)) {
            letGo(false);
            return;
        }
        if (trail != null) {
            along += PACE;
            Foothold next = trail.hold(along);
            if (!next.equals(hold)) {
                if (!next.isGood(level)) {
                    trail = null;
                    settle(hold.point(level), hold.up(), getYRot());
                    return;
                }
                hold = next;
            }
            settle(trail.at(along, 0.0), hold.up(), Surfaces.turn(hold.up(), trail.heading(along)));
            if (along >= trail.length()) {
                trail = null;
                restTicks = 120 + random.nextInt(300);
            }
            return;
        }
        // By night it's about, one leaf at a time. By day it's a twig.
        if (--restTicks <= 0) {
            restTicks = 200 + random.nextInt(300);
            if (isUp() || !isPlant(level, hold)) {
                Trail way = Surfaces.find(level, hold, 6, 200, random, to -> isPlant(level, to) ? random.nextInt(12) == 0 ? 2 : 1 : 0);
                if (way != null) {
                    climb(way);
                }
            }
        }
    }

    /** On the ground, it looks for something to climb, and goes to it. */
    private void findPerch(ServerLevel level) {
        restTicks = 60 + random.nextInt(60);
        Foothold here = new Foothold(blockPosition(), Direction.DOWN);
        if (!here.isGood(level)) {
            return;
        }
        if (isPlant(level, here)) {
            clingTo(here, getYRot());
            return;
        }
        Trail way = Surfaces.find(level, here, REACH, 3000, random, to -> isPlant(level, to) ? level.getBlockState(to.block()).is(BlockTags.LEAVES) ? 2 : 1 : 0);
        if (way != null) {
            clingTo(here, getYRot());
            climb(way);
        }
    }

    /** Whether {@code hold} is on a tree: leaves, or a trunk. */
    static boolean isPlant(Level level, Foothold hold) {
        BlockState state = level.getBlockState(hold.block());
        return state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS) && hold.face() != Direction.DOWN;
    }

    /** Down it comes: Frass, and now and then an egg among it. */
    public void dropFrass() {
        spawnAtLocation(Crawlies.FRASS.get());
        if (random.nextDouble() < EGG_CHANCE) {
            layEgg();
        }
    }

    public void layEgg() {
        spawnAtLocation(StickInsectEggItem.of(getKind()));
    }

    /** Playing dead, or holding on, it doesn't stir. */
    private final class HoldStillGoal extends Goal {
        HoldStillGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isClinging() || isPlayingDead();
        }

        @Override
        public void start() {
            getNavigation().stop();
        }
    }

    // --- Being knocked about

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && isAlive() && !level().isClientSide()) {
            letGo(true);
        }
        return hurt;
    }

    @Override
    public boolean isInWall() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    /** It weighs nothing. */
    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    /** No one's enemy, whatever it looks like. */
    @Override
    protected boolean isDen(BlockPos pos) {
        return false;
    }

    @Nullable
    @Override
    protected BlockPos findDen(ServerLevel level) {
        return null;
    }

    @Override
    protected void lastStraw(LivingEntity enemy) {
    }

    @Override
    protected boolean standsUp() {
        return false;
    }

    @Override
    protected SoundEvent warning() {
        return SoundEvents.AZALEA_LEAVES_STEP;
    }

    // --- In the hand

    /** Anyone may: it thinks you're a tree. */
    @Override
    protected boolean canBePickedUpBy(Player player) {
        return true;
    }

    /** There needn't be two of them. */
    @Override
    public boolean canFallInLove() {
        return false;
    }

    @Override
    public boolean canMate(Animal other) {
        return false;
    }

    /** Well fed, it lays: half the time, once it's fed by someone it knows. */
    @Override
    protected void fedBy(Player player) {
        if (!isBaby() && isTrusting()) {
            dropFrass();
            if (random.nextBoolean()) {
                layEgg();
            }
        }
    }

    // --- Turning up

    /** On the leaves of a tree, or on its trunk. */
    public static boolean checkStickInsectSpawnRules(EntityType<StickInsectEntity> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return level.getBlockState(pos.below()).is(BlockTags.LEAVES) || level.getBlockState(pos.below()).is(Crawlies.CRAWLIES_SPAWN_ON) && spawnType != MobSpawnType.NATURAL;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        restTicks = 5;
        frassTicks = random.nextInt(Math.max(1, Crawlies.frassTime()));
        return data;
    }

    // --- Sounds

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AZALEA_LEAVES_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.AZALEA_LEAVES_BREAK;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    /** When it dies, bits of twig. */
    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.OAK_LEAVES.defaultBlockState()), getX(), getY() + 0.1, getZ(), 5,
                    0.15, 0.05, 0.15, 0.02);
        }
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Face", getFace().getSerializedName());
        tag.putBoolean("Clinging", isClinging());
        tag.putInt("FrassTicks", frassTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        Direction face = Direction.byName(tag.getString("Face"));
        entityData.set(DATA_FACE, face == null ? Direction.DOWN : face);
        setFlag(CLINGING, tag.getBoolean("Clinging"));
        setNoGravity(isClinging());
        frassTicks = tag.getInt("FrassTicks");
    }
}
