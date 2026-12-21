package io.github.reiko45.reikosfarming.ranch;

import io.github.reiko45.reikosfarming.elk.BigDeerEntity;
import io.github.reiko45.reikosfarming.elk.KeepWithHerdGoal;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A pronghorn: a slight, long-legged animal of the open plains, tan above and white below, with two white bands across its
 * throat and a big white rump. Bucks carry short black horns with a prong forward, and shed the sheaths every year. It's not a
 * deer, but it's farmed like one. See {@link RangeGame}.
 *
 * <ul>
 *   <li>It's the fastest thing on four legs, and the shyest game there is ({@value #SHY_DISTANCE} blocks). It won't jump a fence,
 *       though: an ordinary fence keeps it.</li>
 *   <li>The first of a wild band to see someone coming flares the white hair of its rump and snorts, and the whole band within
 *       {@value #HERD_ALARM} blocks flies with it.</li>
 * </ul>
 */
public class PronghornEntity extends RangeGameEntity {
    private static final EntityDimensions FAWN_DIMENSIONS = EntityDimensions.scalable(0.45F, 0.75F).withEyeHeight(0.65F);
    private static final EntityDataAccessor<Boolean> DATA_FLARING = SynchedEntityData.defineId(PronghornEntity.class, EntityDataSerializers.BOOLEAN);
    /** How far off a wild pronghorn notices someone coming. */
    public static final float SHY_DISTANCE = 16.0F;
    /** How far its flared rump is seen: the band within it takes fright too. */
    public static final double HERD_ALARM = 24.0;
    /** How fast it runs from danger, against its walk. */
    public static final double FLEE_SPEED = 2.2;
    /** The coat; there's only the one. */
    public static final String[] COATS = {"tan"};

    public PronghornEntity(EntityType<? extends PronghornEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new RangeFleeGoal(this, FLEE_SPEED));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, SHY_DISTANCE, 1.4, FLEE_SPEED, this::scares));
        goalSelector.addGoal(4, new BreedGoal(this, 1.0));
        goalSelector.addGoal(5, new TemptGoal(this, 1.0, stack -> stack.is(RangeGame.PRONGHORN_FOOD), false));
        goalSelector.addGoal(6, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(7, new KeepWithHerdGoal<>(this, PronghornEntity.class, 1.0));
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 12.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FLARING, false);
    }

    // ---- what kind of animal it is

    @Override
    public float shyDistance() {
        return SHY_DISTANCE;
    }

    @Override
    public double herdAlarm() {
        return HERD_ALARM;
    }

    @Override
    protected TagKey<Item> food() {
        return RangeGame.PRONGHORN_FOOD;
    }

    @Override
    public Item shedAntler() {
        return RangeGame.PRONGHORN_HORN.get();
    }

    @Override
    protected String[] coatNames() {
        return COATS;
    }

    @Override
    protected int wildCoat(RandomSource random) {
        return 0;
    }

    @Nullable
    @Override
    protected BigDeerEntity newCalf(ServerLevel level) {
        return RangeGame.PRONGHORN.get().create(level);
    }

    // ---- the white rump

    /** Whether its rump hair is flared in alarm right now (synced, for its look). */
    public boolean isFlaring() {
        return entityData.get(DATA_FLARING);
    }

    /**
     * The first to see someone coming flares and snorts, and the band bolts with it. It stays flared while it runs, or while
     * whoever frightened it is near.
     */
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        Vec3 danger = scaredOf();
        if (danger != null && !isBolting()) {
            takeFright(danger);
        }
        entityData.set(DATA_FLARING, isBolting() || danger != null);
    }

    /** It sees danger at {@code from}: it flares its rump and snorts, and it and its band within {@value #HERD_ALARM} bolt. */
    public void takeFright(Vec3 from) {
        sound(RangeGame.PRONGHORN_SNORT.get());
        entityData.set(DATA_FLARING, true);
        bolt(from);
        alarmHerd(from);
    }

    private void sound(SoundEvent sound) {
        playSound(sound, getSoundVolume() * 1.5F, getVoicePitch());
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return isBaby() ? FAWN_DIMENSIONS : super.getDefaultDimensions(pose);
    }

    // ---- sounds: a soft bleat, a wheezing snort of alarm

    @Override
    protected SoundEvent getAmbientSound() {
        return RangeGame.PRONGHORN_AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 420;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return RangeGame.PRONGHORN_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return RangeGame.PRONGHORN_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return isBaby() ? (random.nextFloat() - random.nextFloat()) * 0.2F + 1.4F : super.getVoicePitch();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.GOAT_STEP, 0.15F, 1.2F);
    }
}
