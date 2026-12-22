package io.github.reiko45.reikosfarming.cave;

import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/**
 * An olm (see {@link CaveAnimals}): a long, pale, blind salamander that never leaves the black water of the deepest caves. People used to
 * take them for the young of dragons.
 *
 * <p>It can't see, but it feels everything that moves. When a monster comes within {@code olmSenseRadius} blocks, whatever's between
 * them, its gills flare bright red; kept in a pool or a well at home, it's an alarm that never sleeps. An empty hand asks it what's there.
 * One in twelve is black.
 */
public class OlmEntity extends CaveCritter {
    public static final String PALE = "pale";
    public static final String BLACK = "black";
    public static final List<String> KINDS = List.of(PALE, BLACK);

    private static final EntityDataAccessor<Boolean> DATA_ALARMED = SynchedEntityData.defineId(OlmEntity.class, EntityDataSerializers.BOOLEAN);

    /** Client side: how far its gills are spread, from 0 to 1. */
    private float flare;
    private float oldFlare;

    public OlmEntity(EntityType<? extends OlmEntity> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0.0F);
        moveControl = new SmoothSwimmingMoveControl(this, 80, 8, 0.05F, 0.1F, false);
        lookControl = new SmoothSwimmingLookControl(this, 10);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6.0).add(Attributes.MOVEMENT_SPEED, 0.7).add(Attributes.FOLLOW_RANGE, 12.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WaterBoundPathNavigation(this, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new PanicGoal(this, 1.6));
        goalSelector.addGoal(1, new BreedGoal(this, 1.0));
        goalSelector.addGoal(2, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(3, new RandomSwimmingGoal(this, 0.8, 80));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ALARMED, false);
    }

    @Override
    public List<String> kinds() {
        return KINDS;
    }

    @Override
    protected TagKey<Item> foodTag() {
        return CaveAnimals.OLM_FOOD;
    }

    /** It can go ten years without a meal, they say. */
    @Override
    protected int hungerTime() {
        return 24000;
    }

    // --- Feeling what's near

    /** Whether its gills are flared: there's a monster near. Works on the client too. */
    public boolean isAlarmed() {
        return entityData.get(DATA_ALARMED);
    }

    /** The nearest monster it can feel, or null. */
    @Nullable
    public LivingEntity feel() {
        int radius = CaveAnimals.olmSenseRadius();
        LivingEntity nearest = null;
        for (LivingEntity monster : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius),
                entity -> entity instanceof Enemy && entity.isAlive() && entity.distanceToSqr(this) < radius * radius)) {
            if (nearest == null || monster.distanceToSqr(this) < nearest.distanceToSqr(this)) {
                nearest = monster;
            }
        }
        return nearest;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            oldFlare = flare;
            flare = Mth.clamp(flare + (isAlarmed() ? 0.1F : -0.04F), 0.0F, 1.0F);
            return;
        }
        if (tickCount % 10 == 0 && level() instanceof ServerLevel level) {
            boolean alarmed = isInWater() && feel() != null;
            if (alarmed != isAlarmed()) {
                entityData.set(DATA_ALARMED, alarmed);
                if (alarmed) {
                    playSound(CaveAnimals.OLM_STIR.get(), 0.8F, getVoicePitch());
                    level.sendParticles(ParticleTypes.BUBBLE, getX(), getY() + 0.2, getZ(), 8, 0.2, 0.1, 0.2, 0.05);
                }
            }
        }
    }

    /** How far its gills are spread, from 0 to 1. Client side. */
    public float flare(float partialTick) {
        return Mth.lerp(partialTick, oldFlare, flare);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player.getItemInHand(hand).isEmpty()) {
            if (!level().isClientSide()) {
                LivingEntity monster = isInWater() ? feel() : null;
                player.displayClientMessage(monster == null ? Component.translatable("entity.reikosfarming.olm.calm")
                        : Component.translatable("entity.reikosfarming.olm.feels", monster.getType().getDescription(), Mth.ceil(monster.distanceTo(this))), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    // --- Swimming

    @Override
    public void travel(Vec3 travelVector) {
        if (isControlledByLocalInstance() && isInWater()) {
            moveRelative(getSpeed(), travelVector);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.9));
            if (getNavigation().isDone()) {
                setDeltaMovement(getDeltaMovement().add(0.0, -0.003, 0.0)); // it settles on the bottom
            }
        } else {
            super.travel(travelVector);
        }
    }

    // --- In the wild

    /** In the dark water of deep caves. */
    public static boolean checkDeepWaterSpawnRules(EntityType<? extends Mob> type, ServerLevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return pos.getY() <= level.getSeaLevel() - 24 && level.getBrightness(LightLayer.BLOCK, pos) <= 7 && level.getBrightness(LightLayer.SKY, pos) == 0
                && Shores.isWater(level, pos);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        setKind(level.getRandom().nextInt(12) == 0 ? BLACK : PALE);
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(CaveAnimals.OLM_BUCKET.get());
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null; // not a sound
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AXOLOTL_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.AXOLOTL_DEATH;
    }
}
