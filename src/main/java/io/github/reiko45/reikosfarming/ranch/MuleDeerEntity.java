package io.github.reiko45.reikosfarming.ranch;

import io.github.reiko45.reikosfarming.elk.BigDeerEntity;
import io.github.reiko45.reikosfarming.elk.KeepWithHerdGoal;
import io.github.reiko45.reikosfarming.gamefence.FenceLeapGoal;
import io.github.reiko45.reikosfarming.gamefence.FenceLeaper;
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
 * A mule deer: a stocky grey-brown deer of the dry hills, with a white rump, a thin black-tipped tail and great ears like a
 * mule's. Bucks carry antlers that fork, and fork again. See {@link RangeGame}.
 *
 * <ul>
 *   <li>Its coat is the grey of winter, or the tawny brown of summer.</li>
 *   <li>A wild one is wary ({@value #SHY_DISTANCE} blocks), and leaps an ordinary fence to get away (it needs a Game Fence).</li>
 *   <li>When its herd takes fright it stots: it bounds away on all four feet at once, springing high every few strides.</li>
 * </ul>
 */
public class MuleDeerEntity extends RangeGameEntity {
    private static final EntityDimensions FAWN_DIMENSIONS = EntityDimensions.scalable(0.5F, 0.85F).withEyeHeight(0.75F);
    private static final EntityDataAccessor<Boolean> DATA_LEAPING = SynchedEntityData.defineId(MuleDeerEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_STOTTING = SynchedEntityData.defineId(MuleDeerEntity.class, EntityDataSerializers.BOOLEAN);
    /** How far off a wild mule deer notices someone coming. */
    public static final float SHY_DISTANCE = 12.0F;
    /** How far round a frightened one the herd takes fright with it. */
    public static final double HERD_ALARM = 16.0;
    /** How hard it springs up with each bound when it stots, and how much further each bound carries it. */
    public static final double STOT_SPRING = 0.55;
    public static final double STOT_CARRY = 1.3;
    /** How many ticks between bounds. */
    public static final int STOT_EVERY = 12;
    /** How fast it must be going to spring, in blocks a tick. */
    private static final double STOT_SPEED = 0.06;
    /** The coats, in order: winter grey, and summer tawny. */
    public static final String[] COATS = {"grey", "tawny"};
    public static final int GREY = 0;
    public static final int TAWNY = 1;

    private final FenceLeaper leaper = new FenceLeaper(this);
    private int stotCooldown;
    /** How many bounds it's made, ever (not saved), for tests. */
    private int bounds;

    public MuleDeerEntity(EntityType<? extends MuleDeerEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 16.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FenceLeapGoal(this, this::fenceLeaper, this::scaredOf));
        goalSelector.addGoal(2, new RangeFleeGoal(this, 1.8));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, SHY_DISTANCE, 1.2, 1.7, this::scares));
        goalSelector.addGoal(4, new BreedGoal(this, 1.0));
        goalSelector.addGoal(5, new TemptGoal(this, 1.0, stack -> stack.is(RangeGame.MULE_DEER_FOOD), false));
        goalSelector.addGoal(6, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(7, new KeepWithHerdGoal<>(this, MuleDeerEntity.class, 1.0));
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_LEAPING, false);
        builder.define(DATA_STOTTING, false);
    }

    // ---- what kind of deer it is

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
        return RangeGame.MULE_DEER_FOOD;
    }

    @Override
    public Item shedAntler() {
        return RangeGame.MULE_DEER_ANTLER.get();
    }

    @Override
    protected String[] coatNames() {
        return COATS;
    }

    /** Wild mule deer are as often in their winter grey as their summer tawny. */
    @Override
    protected int wildCoat(RandomSource random) {
        return random.nextBoolean() ? GREY : TAWNY;
    }

    @Nullable
    @Override
    protected BigDeerEntity newCalf(ServerLevel level) {
        return RangeGame.MULE_DEER.get().create(level);
    }

    // ---- fences and stotting

    /** What it uses to bound over fences. */
    public FenceLeaper fenceLeaper() {
        return leaper;
    }

    /** Whether it's in the air over a fence right now (synced, for its pose). */
    public boolean isLeaping() {
        return entityData.get(DATA_LEAPING);
    }

    /** Whether it's stotting away with its herd right now (synced, for its pose). */
    public boolean isStotting() {
        return entityData.get(DATA_STOTTING);
    }

    /** How many bounds it's made since it was loaded. */
    public int bounds() {
        return bounds;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        leaper.tick();
        entityData.set(DATA_LEAPING, leaper.isLeaping());
        boolean stotting = isBolting() && !isBaby();
        entityData.set(DATA_STOTTING, stotting);
        if (stotCooldown > 0) {
            stotCooldown--;
        }
        if (stotting && stotCooldown == 0 && onGround() && !isInWater() && !leaper.isLeaping()) {
            Vec3 motion = getDeltaMovement();
            if (motion.horizontalDistance() > STOT_SPEED) {
                // All four feet at once: up, and on a little further than a stride would carry it.
                setDeltaMovement(motion.x * STOT_CARRY, STOT_SPRING, motion.z * STOT_CARRY);
                hasImpulse = true;
                stotCooldown = STOT_EVERY;
                bounds++;
            }
        }
    }

    /** It lands springy from its bounds, and takes no harm from them. */
    @Override
    protected int calculateFallDamage(float fallDistance, float damageMultiplier) {
        return super.calculateFallDamage(fallDistance - 2.0F, damageMultiplier);
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return isBaby() ? FAWN_DIMENSIONS : super.getDefaultDimensions(pose);
    }

    // ---- sounds: a soft bleat, and a snort of alarm when it's hurt

    @Override
    protected SoundEvent getAmbientSound() {
        return RangeGame.MULE_DEER_AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return RangeGame.MULE_DEER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return RangeGame.MULE_DEER_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return isBaby() ? (random.nextFloat() - random.nextFloat()) * 0.2F + 1.4F : super.getVoicePitch();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.GOAT_STEP, 0.2F, 1.0F);
    }
}
