package io.github.reiko45.reikosfarming.cave;

import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;

/**
 * A salamander (see {@link CaveAnimals}): wet, slow and quiet, under every damp log and stone.
 *
 * <ul>
 *   <li>A fire salamander, black and yellow, doesn't mind fire at all: it curls up on lit campfires ({@link WarmGoal}). Feed one, and
 *       fire can't hurt you either for a while ({@code salamanderFireTime}).</li>
 *   <li>A cave salamander, orange with black spots, walks straight up walls.</li>
 *   <li>A tiger salamander, barred with yellow, is the one that lives under meadows.</li>
 *   <li>They keep mushrooms free of slugs and grubs: a Mushroom Bed near one grows faster ({@code salamanderMushroomBonus}).</li>
 *   <li>By day they lie curled in their {@link SalamanderLogBlock Salamander Log}, if they have one.</li>
 * </ul>
 */
public class SalamanderEntity extends CaveCritter {
    public static final String FIRE = "fire";
    public static final String CAVE = "cave";
    public static final String TIGER = "tiger";
    public static final List<String> KINDS = List.of(FIRE, CAVE, TIGER);
    /** How far off a fire salamander feels a campfire, and how far from its log it goes, in blocks. */
    public static final int WARMTH_RANGE = 8;
    public static final int RANGE = 12;

    private static final EntityDataAccessor<Boolean> DATA_CURLED = SynchedEntityData.defineId(SalamanderEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_CLIMBING = SynchedEntityData.defineId(SalamanderEntity.class, EntityDataSerializers.BOOLEAN);

    @Nullable
    private BlockPos home;
    /** Client side: how far it's curled up, from 0 to 1. */
    private float curl;
    private float oldCurl;

    public SalamanderEntity(EntityType<? extends SalamanderEntity> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6.0).add(Attributes.MOVEMENT_SPEED, 0.13).add(Attributes.FOLLOW_RANGE, 12.0)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.7));
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.2, this::isFood, false));
        goalSelector.addGoal(4, new WarmGoal());
        goalSelector.addGoal(5, new CurlUpGoal());
        goalSelector.addGoal(6, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(7, new RandomStrollGoal(this, 1.0, 90));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CURLED, false);
        builder.define(DATA_CLIMBING, false);
    }

    @Override
    public List<String> kinds() {
        return KINDS;
    }

    /** A fire salamander isn't afraid to walk where it's hot. */
    @Override
    public void setKind(String kind) {
        super.setKind(kind);
        float malus = kind.equals(FIRE) ? 0.0F : -1.0F;
        setPathfindingMalus(PathType.DAMAGE_FIRE, kind.equals(FIRE) ? 0.0F : 16.0F);
        setPathfindingMalus(PathType.DANGER_FIRE, kind.equals(FIRE) ? 0.0F : 8.0F);
        setPathfindingMalus(PathType.LAVA, malus);
    }

    @Override
    protected TagKey<Item> foodTag() {
        return CaveAnimals.SALAMANDER_FOOD;
    }

    @Override
    protected int hungerTime() {
        return 2400;
    }

    @Override
    public boolean fireImmune() {
        return getKind().equals(FIRE) || super.fireImmune();
    }

    public boolean isCurled() {
        return entityData.get(DATA_CURLED);
    }

    public void setCurled(boolean curled) {
        entityData.set(DATA_CURLED, curled);
    }

    /** How far it's curled up, from 0 to 1. Client side. */
    public float curl(float partialTick) {
        return net.minecraft.util.Mth.lerp(partialTick, oldCurl, curl);
    }

    /** A little of what makes it fireproof rubs off on whoever feeds it. */
    @Override
    protected void onFed(ServerLevel level, Player player) {
        int time = CaveAnimals.salamanderFireTime();
        if (getKind().equals(FIRE) && time > 0) {
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, time, 0), this);
            level.sendParticles(ParticleTypes.SMALL_FLAME, getX(), getY() + 0.3, getZ(), 8, 0.25, 0.1, 0.25, 0.01);
        }
    }

    // --- Climbing

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            oldCurl = curl;
            curl = net.minecraft.util.Mth.clamp(curl + (isCurled() ? 0.08F : -0.12F), 0.0F, 1.0F);
        } else {
            entityData.set(DATA_CLIMBING, getKind().equals(CAVE) && horizontalCollision && !isCurled());
        }
    }

    /** Whether it's going up a wall. */
    public boolean isClimbing() {
        return entityData.get(DATA_CLIMBING);
    }

    @Override
    public boolean onClimbable() {
        return isClimbing() || super.onClimbable();
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false; // it weighs next to nothing
    }

    // --- Its log

    @Nullable
    public BlockPos getHome() {
        return home;
    }

    public void setHome(@Nullable BlockPos home) {
        this.home = home == null ? null : home.immutable();
    }

    @Override
    public boolean requiresCustomPersistence() {
        return super.requiresCustomPersistence() || home != null;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return home == null && super.removeWhenFarAway(distanceToClosestPlayer);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (tickCount % 100 != 0 || !(level() instanceof ServerLevel level)) {
            return;
        }
        if (home != null && level.isLoaded(home) && !level.getBlockState(home).is(CaveAnimals.SALAMANDER_LOG.get())) {
            home = null;
        }
        if (home == null && !isBaby()) {
            for (BlockPos log : Shores.blocksNear(level, CaveAnimals.SALAMANDER_LOG_POI.getKey(), blockPosition(), RANGE)) {
                if (SalamanderLogBlock.residents(level, log).size() < SalamanderLogBlock.ROOM) {
                    home = log;
                    break;
                }
            }
        }
    }

    // --- In the wild

    /**
     * They turn up where it's damp: under the ground near water, in the dark; and in the woods and meadows by water, when it's dark or
     * it rains.
     */
    public static boolean checkSalamanderSpawnRules(EntityType<SalamanderEntity> type, ServerLevelAccessor level, MobSpawnType spawnType, BlockPos pos,
            net.minecraft.util.RandomSource random) {
        BlockState below = level.getBlockState(pos.below());
        if (!below.is(BlockTags.DIRT) && !below.is(BlockTags.BASE_STONE_OVERWORLD) && !below.is(CaveAnimals.DAMP_GROUND)) {
            return false;
        }
        boolean outside = level.canSeeSky(pos);
        return (level.getMaxLocalRawBrightness(pos) <= 7 || outside && level.getLevel().isRaining()) && Shores.waterNear(level, pos, 8, 1) != null;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        setKind(kindFor(level, blockPosition()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    /** Cave salamanders under the ground, fire salamanders in the woods, and tiger salamanders everywhere else, mostly. */
    public static String kindFor(ServerLevelAccessor level, BlockPos pos) {
        if (level.getRandom().nextInt(6) == 0) {
            return KINDS.get(level.getRandom().nextInt(KINDS.size()));
        }
        if (pos.getY() < level.getSeaLevel() - 4 && !level.canSeeSky(pos)) {
            return CAVE;
        }
        return level.getBiome(pos).is(BiomeTags.IS_FOREST) || level.getBiome(pos).is(BiomeTags.IS_TAIGA) ? FIRE : TIGER;
    }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(CaveAnimals.SALAMANDER_BUCKET.get());
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isCurled() ? null : CaveAnimals.SALAMANDER_SQUEAK.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 700;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AXOLOTL_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.AXOLOTL_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.FROG_STEP, 0.05F, 1.6F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) {
            tag.put("Home", NbtUtils.writeBlockPos(home));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        home = NbtUtils.readBlockPos(tag, "Home").orElse(null);
    }

    // --- Goals

    private static boolean isWarm(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(BlockTags.CAMPFIRES) && CampfireBlock.isLitCampfire(state) && Shores.isOpen(level, pos.above());
    }

    /** A fire salamander walks into the nearest campfire and curls up on it. */
    private final class WarmGoal extends Goal {
        @Nullable
        private BlockPos fire;
        private int ticks;
        private int time;

        WarmGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!getKind().equals(FIRE) || isInLove() || random.nextInt(reducedTickDelay(100)) != 0) {
                return false;
            }
            fire = Shores.nearest(level(), blockPosition(), WARMTH_RANGE, 3, pos -> isWarm(level(), pos));
            return fire != null;
        }

        @Override
        public boolean canContinueToUse() {
            return fire != null && isWarm(level(), fire) && time > 0 && ticks < 1200 && !isInLove() && hurtTime == 0;
        }

        @Override
        public void start() {
            ticks = 0;
            time = 400 + random.nextInt(400);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (fire == null) {
                return;
            }
            double far = fire.getBottomCenter().subtract(position()).horizontalDistance();
            if (far < 0.3 && getY() > fire.getY() + 0.2) {
                getNavigation().stop();
                setCurled(true);
                time--;
                if (ticks % 40 == 0 && level() instanceof ServerLevel level) {
                    level.sendParticles(ParticleTypes.SMALL_FLAME, getX(), getY() + 0.2, getZ(), 2, 0.2, 0.05, 0.2, 0.005);
                }
            } else if (far < 1.6) {
                // The last step is a jump up on the logs.
                getMoveControl().setWantedPosition(fire.getX() + 0.5, fire.getY() + 0.5, fire.getZ() + 0.5, 1.0);
            } else if (ticks % 20 == 1) {
                getNavigation().moveTo(fire.getX() + 0.5, fire.getY() + 0.5, fire.getZ() + 0.5, 1.1);
            }
        }

        @Override
        public void stop() {
            setCurled(false);
            fire = null;
        }
    }

    /** By day it goes back to its log, or lies up somewhere dark, curled round. */
    private final class CurlUpGoal extends Goal {
        private int ticks;
        private int time;

        CurlUpGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        private boolean isTime() {
            return !level().isNight() && !level().isRaining();
        }

        @Override
        public boolean canUse() {
            return !isBaby() && !isInLove() && !isInWater() && onGround() && random.nextInt(reducedTickDelay(isTime() ? 160 : 900)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return time > 0 && hurtTime == 0 && !isInLove() && !isInWater();
        }

        @Override
        public void start() {
            ticks = 0;
            time = 300 + random.nextInt(600);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (home != null && ticks < 400 && !SalamanderLogBlock.isInside(home, position())) {
                if (home.distToCenterSqr(position()) < 2.6) {
                    getMoveControl().setWantedPosition(home.getX() + 0.5, home.getY() + 0.1, home.getZ() + 0.5, 1.0);
                } else if (ticks % 20 == 1) {
                    getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 1.0);
                }
                return;
            }
            getNavigation().stop();
            setCurled(true);
            time--;
        }

        @Override
        public void stop() {
            setCurled(false);
        }
    }
}
