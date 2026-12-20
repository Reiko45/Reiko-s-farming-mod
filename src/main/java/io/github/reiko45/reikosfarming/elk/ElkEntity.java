package io.github.reiko45.reikosfarming.elk;

import io.github.reiko45.reikosfarming.gamefence.FenceLeapGoal;
import io.github.reiko45.reikosfarming.gamefence.FenceLeaper;
import java.util.List;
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
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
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
 * An elk (a wapiti): a big deer of the northern woods and mountain meadows, tawny with a dark brown neck and legs, a shaggy
 * mane and a pale rump. Bulls carry great branching antlers, six points to a side, and bugle in the rut. See {@link ElkMoose}.
 *
 * <ul>
 *   <li>Its coat is the pale Rocky Mountain tan, or the darker Roosevelt brown.</li>
 *   <li>A wild elk is wary: it keeps away from anyone without an apple, a carrot, berries or wheat in hand, and leaps an
 *       ordinary fence to get away (it needs a Game Fence). Fed by hand it may come to trust you ({@code deerTameChance}).</li>
 *   <li>It keeps to its herd ({@link KeepWithHerdGoal}), and when one is hurt the herd round it bolts.</li>
 *   <li>A bull in hard antler bugles now and then: a long, rising whistle that carries a long way.</li>
 * </ul>
 */
public class ElkEntity extends BigDeerEntity {
    private static final EntityDimensions CALF_DIMENSIONS = EntityDimensions.scalable(0.6F, 1.0F).withEyeHeight(0.9F);
    private static final EntityDataAccessor<Boolean> DATA_LEAPING = SynchedEntityData.defineId(ElkEntity.class, EntityDataSerializers.BOOLEAN);
    /** How far off a wild elk notices someone coming. */
    public static final float SHY_DISTANCE = 12.0F;
    /** How far round a hurt elk the herd bolts with it. */
    public static final double HERD_ALARM = 16.0;
    /** How long a bolt lasts once the herd takes fright, in ticks. */
    public static final int BOLT_TIME = 100;
    /** How loud a bugle is: it carries this many times as far as a usual call. */
    public static final float BUGLE_VOLUME = 4.0F;
    /** The coats, in order: Rocky Mountain tan, and the darker Roosevelt brown. */
    public static final String[] COATS = {"tan", "dark"};
    public static final int TAN = 0;
    public static final int DARK = 1;

    private final FenceLeaper leaper = new FenceLeaper(this);
    /** Until when (game time) it runs with the herd, and from where. */
    private long boltUntil;
    @Nullable
    private Vec3 boltFrom;

    public ElkEntity(EntityType<? extends ElkEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 26.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.2)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FenceLeapGoal(this, this::fenceLeaper, this::scaredOf));
        goalSelector.addGoal(2, new HerdBoltGoal(this, 1.8));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, SHY_DISTANCE, 1.2, 1.7, this::scares));
        goalSelector.addGoal(4, new BreedGoal(this, 1.0));
        goalSelector.addGoal(5, new TemptGoal(this, 1.0, stack -> stack.is(ElkMoose.ELK_FOOD), false));
        goalSelector.addGoal(6, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(7, new KeepWithHerdGoal<>(this, ElkEntity.class, 1.0));
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_LEAPING, false);
    }

    // ---- what kind of deer it is

    @Override
    protected TagKey<Item> food() {
        return ElkMoose.ELK_FOOD;
    }

    @Override
    public Item shedAntler() {
        return ElkMoose.ELK_ANTLER.get();
    }

    @Override
    protected String[] coatNames() {
        return COATS;
    }

    /** Most wild elk are the pale tan; one in four the darker brown. */
    @Override
    protected int wildCoat(RandomSource random) {
        return random.nextInt(4) == 0 ? DARK : TAN;
    }

    @Nullable
    @Override
    protected BigDeerEntity newCalf(ServerLevel level) {
        return ElkMoose.ELK.get().create(level);
    }

    // ---- shyness and fences

    /** Whether a wild elk keeps away from {@code entity}: someone who isn't holding food for it (or flying round in creative). */
    public boolean scares(LivingEntity entity) {
        return !isTame() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(entity) && !(entity instanceof Player player && holdsFood(player));
    }

    private boolean holdsFood(Player player) {
        return isFood(player.getMainHandItem()) || isFood(player.getOffhandItem());
    }

    /** Where the nearest person scaring this wild elk is, or null if nobody is. */
    @Nullable
    private Vec3 scaredOf() {
        if (isTame()) {
            return null;
        }
        Player player = level().getNearestPlayer(this, SHY_DISTANCE);
        return player != null && scares(player) ? player.position() : null;
    }

    /** What it uses to bound over fences. */
    public FenceLeaper fenceLeaper() {
        return leaper;
    }

    /** Whether it's in the air over a fence right now (synced, for its pose). */
    public boolean isLeaping() {
        return entityData.get(DATA_LEAPING);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        leaper.tick();
        entityData.set(DATA_LEAPING, leaper.isLeaping());
        if (boltFrom != null && !isBolting()) {
            boltFrom = null;
        }
    }

    // ---- the herd

    /** Hurt, it bolts, and so does the herd round it. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide() && source.getEntity() instanceof LivingEntity attacker) {
            bolt(attacker.position());
            alarmHerd(attacker);
        }
        return hurt;
    }

    /** Sets every free elk within {@value #HERD_ALARM} blocks running from {@code attacker}. Returns how many bolted. */
    public int alarmHerd(LivingEntity attacker) {
        List<ElkEntity> herd = level().getEntitiesOfClass(ElkEntity.class, getBoundingBox().inflate(HERD_ALARM),
                other -> other != this && other.isAlive() && !other.isPassenger());
        for (ElkEntity other : herd) {
            other.bolt(attacker.position());
        }
        return herd.size();
    }

    /** Sets it running from {@code from} for {@value #BOLT_TIME} ticks, as when one of its herd is hurt. */
    public void bolt(Vec3 from) {
        boltFrom = from;
        boltUntil = level().getGameTime() + BOLT_TIME;
    }

    /** Whether it's running with its herd from something that hurt one of them. */
    public boolean isBolting() {
        return boltFrom != null && level().getGameTime() < boltUntil;
    }

    /** Where the herd is running from, while it bolts; null when it doesn't. */
    @Nullable
    public Vec3 boltingFrom() {
        return isBolting() ? boltFrom : null;
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return isBaby() ? CALF_DIMENSIONS : super.getDefaultDimensions(pose);
    }

    // ---- sounds: a cow elk's mew, and a bull's bugle in the rut

    /** Whether its next call is a bugle: a grown bull in hard antler, one call in three. */
    private boolean bugles() {
        return isInHardAntler() && random.nextInt(3) == 0;
    }

    @Override
    public void playAmbientSound() {
        if (bugles()) {
            playSound(ElkMoose.ELK_BUGLE.get(), BUGLE_VOLUME, 0.95F + random.nextFloat() * 0.1F);
        } else {
            super.playAmbientSound();
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ElkMoose.ELK_AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 360;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ElkMoose.ELK_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ElkMoose.ELK_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return isBaby() ? (random.nextFloat() - random.nextFloat()) * 0.2F + 1.35F : super.getVoicePitch();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.GOAT_STEP, 0.25F, 0.8F);
    }
}
