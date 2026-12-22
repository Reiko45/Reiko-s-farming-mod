package io.github.reiko45.reikosfarming.southwilds;

import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.predator.GuardLivestockGoal;
import io.github.reiko45.reikosfarming.savanna.Ease;
import io.github.reiko45.reikosfarming.savanna.HerdAnimal;
import io.github.reiko45.reikosfarming.savanna.SafariAnimal;
import io.github.reiko45.reikosfarming.savanna.WallowGoal;
import io.github.reiko45.reikosfarming.savanna.Wallower;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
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
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A peccary: it looks like a small bristly pig on dainty feet, and it isn't one. Three kinds: collared nearly everywhere, white-lipped in the
 * rainforest, and the big-eared Chacoan in the dry thorn country. See {@link SouthWilds}.
 *
 * <ul>
 *   <li>It eats cactus, spines and all: the top off one that's two high or more ({@code peccariesEatCactus}), so that grows again. Now and
 *       then a new one comes up after it ({@code peccaryCactusChance}).</li>
 *   <li>On its own it runs from the big cats. With {@value #STAND} or more grown ones together they turn round, bristles up, and clack their
 *       tusks till it's the cat that runs ({@link StandGoal}).</li>
 *   <li>A herd that trusts you does the same for your livestock: coyotes, foxes and the like are seen off.</li>
 *   <li>In the heat of the day it has a wallow in the mud.</li>
 * </ul>
 */
public class PeccaryEntity extends HerdAnimal implements Wallower {
    public static final String COLLARED = "collared";
    public static final String WHITE_LIPPED = "white_lipped";
    public static final String CHACOAN = "chacoan";
    public static final List<String> COATS = List.of(COLLARED, WHITE_LIPPED, CHACOAN);
    public static final float SHY_DISTANCE = 6.0F;
    /** How many grown ones it takes to stand their ground, how near each other, in blocks, and how long they clack, in ticks. */
    public static final int STAND = 3;
    public static final double STAND_RANGE = 14.0;
    public static final int STAND_TIME = 70;
    private static final int SEEN_OFF_TIME = 240;
    /** How far off it goes for cactus, how long it's at one, and how long it is before it wants more, in ticks. */
    public static final int CACTUS_SEARCH = 10;
    public static final int CACTUS_TIME = 60;
    public static final int CACTUS_AGAIN = 6000;
    /** How far off it goes for mud, how long it wallows, and how long the mud stays on, in ticks. */
    public static final int WALLOW_SEARCH = 14;
    public static final int WALLOW_TIME = 120;
    public static final long MUD_TIME = 12000L;

    private static final EntityDataAccessor<Boolean> DATA_MUDDY = SynchedEntityData.defineId(PeccaryEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_WALLOWING = SynchedEntityData.defineId(PeccaryEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_CLACKING = SynchedEntityData.defineId(PeccaryEntity.class, EntityDataSerializers.BOOLEAN);

    private long muddyUntil;
    private long nextCactus;
    /** What the herd is facing down. */
    @Nullable
    private SafariAnimal hunter;
    /** Hunters it has seen off, pieces of cactus it has eaten, and new ones it has sown. Not saved. */
    private int stands;
    private int cactusEaten;
    private int cactusSown;
    /** Client side: how far it's down in the mud, and how far up its bristles are. */
    private final Ease wallow = new Ease(0.08F);
    private final Ease bristles = new Ease(0.15F);

    public PeccaryEntity(EntityType<? extends PeccaryEntity> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.DANGER_OTHER, 0.0F); // thorns are nothing to it
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void addOwnGoals() {
        super.addOwnGoals();
        goalSelector.addGoal(1, new GuardLivestockGoal(this) {
            @Override
            public boolean canUse() {
                return isTrusting() && super.canUse();
            }
        });
        goalSelector.addGoal(2, new StandGoal());
        goalSelector.addGoal(7, new CactusGoal());
        goalSelector.addGoal(8, new WallowGoal<>(this, WALLOW_SEARCH, WALLOW_TIME));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MUDDY, false);
        builder.define(DATA_WALLOWING, false);
        builder.define(DATA_CLACKING, false);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    /** Which kind lives here: white-lipped ones in the rainforest, Chacoan where it's dry, and collared ones anywhere. */
    @Override
    protected String wildCoat() {
        Holder<Biome> biome = level().getBiome(blockPosition());
        if (biome.is(BiomeTags.IS_JUNGLE)) {
            return random.nextInt(3) > 0 ? WHITE_LIPPED : COLLARED;
        }
        return biome.is(Tags.Biomes.IS_DRY) && random.nextBoolean() ? CHACOAN : COLLARED;
    }

    @Override
    protected TagKey<Item> food() {
        return SouthWilds.PECCARY_FOOD;
    }

    @Override
    protected float shyDistance() {
        return SHY_DISTANCE;
    }

    @Override
    public double warnDistance() {
        return 0.0;
    }

    @Override
    public double guardDistance() {
        return 0.0;
    }

    @Override
    protected boolean charges() {
        return false;
    }

    @Override
    protected double runSpeed() {
        return 1.7;
    }

    @Override
    protected int herdFull() {
        return 12;
    }

    /** Cactus spines don't bother it. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypes.CACTUS) || super.isInvulnerableTo(source);
    }

    // --- Standing its ground

    /** The grown ones round it, itself included, who'd stand with it. */
    public List<PeccaryEntity> standers() {
        return level().getEntitiesOfClass(PeccaryEntity.class, getBoundingBox().inflate(STAND_RANGE, 6.0, STAND_RANGE),
                other -> other.isAlive() && !other.isBaby() && !other.isFleeing() && !other.isLeashed());
    }

    /** With enough of them together they don't run from a hunter: they face it down. */
    @Nullable
    @Override
    public SafariAnimal seesHunter() {
        if (hunter != null) {
            return null;
        }
        SafariAnimal seen = super.seesHunter();
        if (seen == null || seen.isFleeing()) {
            return null; // one that's running itself is nothing to worry about
        }
        if (isBaby()) {
            return seen;
        }
        List<PeccaryEntity> standers = standers();
        if (standers.size() < STAND) {
            return seen;
        }
        standers.forEach(one -> one.hunter = seen);
        return null;
    }

    /** What the herd is facing down, or null. */
    @Nullable
    public SafariAnimal hunter() {
        return hunter;
    }

    /** Whether its bristles are up and its tusks are going. Works on the client too. */
    public boolean isClacking() {
        return entityData.get(DATA_CLACKING);
    }

    /** How many hunters it has seen off. Not saved. */
    public int stands() {
        return stands;
    }

    // --- Cactus

    public int cactusEaten() {
        return cactusEaten;
    }

    public int cactusSown() {
        return cactusSown;
    }

    /** It won't want any cactus before game time {@code time}. */
    public void setNextCactus(long time) {
        nextCactus = time;
    }

    /** The top of the cactus growing at {@code pos}, or null if it's no more than one high: that one's left to grow. */
    @Nullable
    public static BlockPos topOf(Level level, BlockPos pos) {
        BlockPos top = pos;
        while (level.getBlockState(top.above()).is(Blocks.CACTUS)) {
            top = top.above();
        }
        return level.getBlockState(top).is(Blocks.CACTUS) && level.getBlockState(top.below()).is(Blocks.CACTUS) ? top : null;
    }

    /** It has the top off the cactus at {@code pos}, and a seed may come up near by. Returns where, or null. */
    @Nullable
    public BlockPos eatCactus(ServerLevel level, BlockPos pos) {
        BlockPos top = topOf(level, pos);
        if (top == null) {
            return null;
        }
        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, top, Block.getId(level.getBlockState(top)));
        level.removeBlock(top, false);
        cactusEaten++;
        heal(4.0F);
        nextCactus = level.getGameTime() + CACTUS_AGAIN;
        return random.nextDouble() < SouthWilds.peccaryCactusChance() ? sowCactus(level) : null;
    }

    /** A new cactus comes up on the sand within five blocks, if there's room for one. */
    @Nullable
    private BlockPos sowCactus(ServerLevel level) {
        List<BlockPos> spots = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(blockPosition().offset(-5, -2, -5), blockPosition().offset(5, 2, 5))) {
            if (level.getBlockState(pos).isAir() && !level.getBlockState(pos.below()).is(Blocks.CACTUS) && Blocks.CACTUS.defaultBlockState().canSurvive(level, pos)
                    && level.getEntitiesOfClass(Mob.class, new AABB(pos)).isEmpty()) {
                spots.add(pos.immutable());
            }
        }
        if (spots.isEmpty()) {
            return null;
        }
        BlockPos spot = spots.get(random.nextInt(spots.size()));
        level.setBlock(spot, Blocks.CACTUS.defaultBlockState(), Block.UPDATE_ALL);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, spot.getX() + 0.5, spot.getY() + 0.6, spot.getZ() + 0.5, 8, 0.4, 0.4, 0.4, 0.0);
        cactusSown++;
        return spot;
    }

    // --- Mud

    @Override
    public boolean isMuddy() {
        return entityData.get(DATA_MUDDY);
    }

    /** Whether it's rolling in the mud. Works on the client too. */
    public boolean isWallowing() {
        return entityData.get(DATA_WALLOWING);
    }

    @Override
    public void setWallowing(boolean wallowing) {
        entityData.set(DATA_WALLOWING, wallowing);
    }

    @Override
    public void getMuddy() {
        muddyUntil = level().getGameTime() + MUD_TIME;
        entityData.set(DATA_MUDDY, true);
    }

    @Override
    public boolean wantsMud() {
        long time = Math.floorMod(level().getDayTime(), 24000L);
        return !isMuddy() && time > 3500 && time < 11000 && !level().isRaining() && !isFleeing() && !isLeashed();
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            wallow.tick(isWallowing());
            bristles.tick(isClacking());
            return;
        }
        if (isMuddy() && level().getGameTime() >= muddyUntil) {
            entityData.set(DATA_MUDDY, false);
        }
        if (hunter != null && (!hunter.isAlive() || hunter.isFleeing() || isFleeing() || distanceToSqr(hunter) > 24.0 * 24.0)) {
            hunter = null;
        }
    }

    /** How far down in the mud it is, 0 to 1. Client side. */
    public float getWallow(float partialTick) {
        return wallow.at(partialTick);
    }

    /** How far up its bristles are, 0 to 1. Client side. */
    public float getBristles(float partialTick) {
        return bristles.at(partialTick);
    }

    // --- The rest

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return SouthWilds.PECCARY_GRUNT.get();
    }

    @Override
    protected SoundEvent getWarningSound() {
        return SouthWilds.PECCARY_CLACK.get();
    }

    @Override
    protected SoundEvent getAlarmSound() {
        return SouthWilds.PECCARY_SQUEAL.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SouthWilds.PECCARY_SQUEAL.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SouthWilds.PECCARY_SQUEAL.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.PIG_STEP, 0.1F, 1.3F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("NextCactus", nextCactus);
        if (isMuddy()) {
            tag.putLong("MuddyUntil", muddyUntil);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        nextCactus = tag.getLong("NextCactus");
        muddyUntil = tag.getLong("MuddyUntil");
        entityData.set(DATA_MUDDY, muddyUntil > level().getGameTime());
    }

    // --- Goals

    /** Bristles up and tusks clacking, it goes a few steps towards what the herd is facing down; after a while of that, that runs. */
    private final class StandGoal extends Goal {
        private int ticks;

        StandGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return hunter != null && !isBaby() && !isFleeing();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            setHeadDown(false);
            getNavigation().stop();
            entityData.set(DATA_CLACKING, true);
        }

        @Override
        public void tick() {
            SafariAnimal facing = hunter;
            if (facing == null) {
                return;
            }
            ticks++;
            getLookControl().setLookAt(facing, 40.0F, 30.0F);
            if (distanceToSqr(facing) > 4.0 * 4.0) {
                if (ticks % 10 == 1) {
                    getNavigation().moveTo(facing, 1.1);
                }
            } else {
                getNavigation().stop();
                yBodyRot = Mth.rotLerp(0.3F, yBodyRot, yHeadRot);
            }
            if (ticks % 14 == getId() % 5) {
                playSound(SouthWilds.PECCARY_CLACK.get(), 1.2F, getVoicePitch());
            }
            if (ticks >= STAND_TIME) {
                facing.startle(position(), SEEN_OFF_TIME);
                for (PeccaryEntity one : standers()) {
                    if (one.hunter == facing) {
                        one.stands++;
                        one.hunter = null;
                    }
                }
                hunter = null;
            }
        }

        @Override
        public void stop() {
            entityData.set(DATA_CLACKING, false);
            getNavigation().stop();
        }
    }

    /** It goes up to a cactus and has the top off it. */
    private final class CactusGoal extends Goal {
        @Nullable
        private BlockPos cactus;
        private int nextLook;
        private int ticks;
        private int eating;

        CactusGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !SouthWilds.peccariesEatCactus() || isBaby() || isFleeing() || hunter != null || isLeashed() || !onGround()
                    || level().getGameTime() < nextCactus || !EventHooks.canEntityGrief(level(), PeccaryEntity.this)) {
                return false;
            }
            nextLook = reducedTickDelay(80 + random.nextInt(80));
            List<BlockPos> found = new ArrayList<>();
            for (BlockPos pos : BlockPos.betweenClosed(blockPosition().offset(-CACTUS_SEARCH, -2, -CACTUS_SEARCH), blockPosition().offset(CACTUS_SEARCH, 2, CACTUS_SEARCH))) {
                if (level().getBlockState(pos).is(Blocks.CACTUS) && !level().getBlockState(pos.below()).is(Blocks.CACTUS) && topOf(level(), pos) != null) {
                    found.add(pos.immutable());
                }
            }
            cactus = found.stream().sorted(Comparator.comparingDouble(pos -> pos.distSqr(blockPosition()))).limit(3).filter(pos -> {
                var way = WayThere.planBeside(PeccaryEntity.this, pos, 0);
                return way != null && way.canReach();
            }).findFirst().orElse(null);
            return cactus != null;
        }

        @Override
        public boolean canContinueToUse() {
            return cactus != null && !isFleeing() && hunter == null && ticks < 300 && topOf(level(), cactus) != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            eating = 0;
            walk();
        }

        private void walk() {
            if (cactus != null) {
                getNavigation().moveTo(WayThere.planBeside(PeccaryEntity.this, cactus, 0), 1.0);
            }
        }

        @Override
        public void tick() {
            if (cactus == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            Vec3 at = Vec3.atCenterOf(cactus);
            getLookControl().setLookAt(at);
            if (eating == 0 && position().subtract(at).horizontalDistance() > 1.75) {
                if (ticks % 20 == 0) {
                    walk();
                } else if (getNavigation().isDone()) {
                    closeIn(at);
                }
                return;
            }
            getNavigation().stop();
            yBodyRot = Mth.rotLerp(0.3F, yBodyRot, yHeadRot);
            if (++eating % 12 == 0) {
                playSound(SoundEvents.GENERIC_EAT, 0.6F, 0.8F + random.nextFloat() * 0.2F);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CACTUS.defaultBlockState()), (at.x + getX()) / 2.0, getY() + 0.5,
                        (at.z + getZ()) / 2.0, 5, 0.1, 0.1, 0.1, 0.05);
            }
            if (eating >= CACTUS_TIME) {
                eatCactus(level, cactus);
                cactus = null;
            }
        }

        @Override
        public void stop() {
            cactus = null;
            getNavigation().stop();
        }
    }
}
