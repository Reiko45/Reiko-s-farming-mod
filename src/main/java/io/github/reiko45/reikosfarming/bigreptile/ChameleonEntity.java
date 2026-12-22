package io.github.reiko45.reikosfarming.bigreptile;

import io.github.reiko45.reikosfarming.badger.Badgers;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A chameleon: eyes that look two ways at once, a tongue longer than itself, and a skin that takes after whatever it's on. See
 * {@link BigReptiles}.
 *
 * <ul>
 *   <li>Its colour follows the block it's sitting on, and its mood: dark when it's scared or cold, bright when it's courting, and pale
 *       while it sleeps at night.</li>
 *   <li>It creeps to within {@value #TONGUE_REACH} blocks of a crop with pests on it and picks them off with its tongue, up to
 *       {@code chameleonAppetite} crops a day.</li>
 *   <li>One that's used to people can be picked up, and rides on your head, shooting pests off the crops you walk past.</li>
 * </ul>
 */
public class ChameleonEntity extends BigReptileEntity {
    /** How far its tongue reaches, in blocks. */
    public static final double TONGUE_REACH = 4.5;
    /** How long it takes aim, in ticks. */
    public static final int AIM_TIME = 16;
    /** How much of its colour is what it's sitting on. */
    public static final float BLEND = 0.6F;

    private static final List<String> COATS = List.of("veiled", "panther", "jacksons");
    /** What each kind looks like left to itself, and courting. */
    private static final int[] TONES = {0x7FBF4A, 0x4FB58A, 0x6AAA4C};
    private static final int[] COURTING = {0xC8E03C, 0xF0683C, 0x9AF04A};

    private static final EntityDataAccessor<Integer> DATA_SKIN = SynchedEntityData.defineId(ChameleonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_TONGUE = SynchedEntityData.defineId(ChameleonEntity.class, EntityDataSerializers.FLOAT);
    private static final byte TONGUE_EVENT = 61;
    private static final int TONGUE_TIME = 8;

    private int scaredFor;
    private int mealsToday;
    private long mealDay = Long.MIN_VALUE;
    /** The crop it's taking aim at. */
    @Nullable
    private BlockPos aim;
    /** Client side: the colour it's turning from, and how many ticks ago it shot its tongue out. */
    private float[] shown;
    private int shotAgo = 100;

    public ChameleonEntity(EntityType<? extends ChameleonEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.13)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.8));
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new LayEggsGoal());
        goalSelector.addGoal(4, new SnapPestsGoal());
        goalSelector.addGoal(5, new TemptGoal(this, 1.2, stack -> stack.is(food()), false));
        goalSelector.addGoal(6, new KeepAwayGoal(1.2, 1.7));
        goalSelector.addGoal(7, new BaskGoal());
        goalSelector.addGoal(8, new LieAboutGoal());
        goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SKIN, TONES[0]);
        builder.define(DATA_TONGUE, 0.0F);
    }

    @Override
    public List<String> coatNames() {
        return COATS;
    }

    @Override
    protected int wildCoat(ServerLevelAccessor level, RandomSource random) {
        return random.nextInt(COATS.size());
    }

    @Override
    public void setCoat(int coat) {
        super.setCoat(coat);
        if (!level().isClientSide()) {
            changeColour();
        }
    }

    @Override
    public TagKey<Item> food() {
        return BigReptiles.CHAMELEON_FOOD;
    }

    @Override
    protected int clutchSize() {
        return 4;
    }

    @Override
    protected boolean canBeCarried() {
        return true;
    }

    // --- Its skin

    /** The colour it is, or is turning. Works on the client too. */
    public int getSkin() {
        return entityData.get(DATA_SKIN);
    }

    /** Whether it's asleep: at night, if nothing's the matter. */
    public boolean isAsleep() {
        return level().isNight() && isResting() && scaredFor <= 0;
    }

    /** The colour of what it's sitting on, or -1 if it's sitting on nothing in particular. */
    private int colourUnderIt() {
        BlockPos at = blockPosition();
        for (BlockPos pos : List.of(at, BlockPos.containing(getX(), getY() - 0.2, getZ()), at.below())) {
            BlockState state = level().getBlockState(pos);
            MapColor colour = state.getMapColor(level(), pos);
            if (!state.isAir() && colour != MapColor.NONE) {
                return colour.col;
            }
        }
        return -1;
    }

    /** What colour it should be, where it is and how it feels. */
    public int rightColour() {
        int tone = TONES[getCoat()];
        if (isInLove()) {
            return COURTING[getCoat()];
        }
        int under = isPassenger() ? -1 : colourUnderIt();
        int colour = under < 0 ? tone : FastColor.ARGB32.lerp(BLEND, tone, under) & 0xFFFFFF;
        if (scaredFor > 0) {
            return FastColor.ARGB32.lerp(0.62F, colour, 0x14120F) & 0xFFFFFF;
        }
        if (!isWarm()) {
            return FastColor.ARGB32.lerp(0.4F, colour, 0x33261A) & 0xFFFFFF; // dark, to soak up what sun there is
        }
        return isAsleep() ? FastColor.ARGB32.lerp(0.5F, colour, 0xE8EED0) & 0xFFFFFF : colour;
    }

    private void changeColour() {
        entityData.set(DATA_SKIN, rightColour());
    }

    /** Client side: its colour just now, on the way to {@link #getSkin()}. */
    public int getShownSkin() {
        return shown == null ? 0xFF000000 | getSkin() : FastColor.ARGB32.color(255, Math.round(shown[0]), Math.round(shown[1]), Math.round(shown[2]));
    }

    private void fadeTowardsSkin() {
        int skin = getSkin();
        float[] wanted = {FastColor.ARGB32.red(skin), FastColor.ARGB32.green(skin), FastColor.ARGB32.blue(skin)};
        if (shown == null) {
            shown = wanted;
            return;
        }
        for (int i = 0; i < 3; i++) {
            shown[i] = Mth.lerp(0.05F, shown[i], wanted[i]);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide()) {
            scaredFor = 400;
            setResting(false);
            changeColour();
            playSound(BigReptiles.CHAMELEON_HISS.get(), 0.7F, getVoicePitch());
        }
        return hurt;
    }

    // --- Its tongue

    /** How many more crops' pests it could eat today. */
    public int mealsLeft() {
        return BigReptiles.chameleonAppetite() - (mealDay == Badgers.dayOf(level()) ? mealsToday : 0);
    }

    /** Whether it could hit {@code crop} with its tongue from here. */
    public boolean canReach(BlockPos crop) {
        Vec3 at = Vec3.atBottomCenterOf(crop).add(0.0, 0.4, 0.0);
        Vec3 mouth = getEyePosition();
        return mouth.distanceToSqr(at) <= TONGUE_REACH * TONGUE_REACH
                && level().clip(new ClipContext(mouth, at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getBlockPos().distSqr(crop) <= 1.0;
    }

    /** Its tongue shoots out to {@code crop} and back with the pests that were on it. */
    public void snapPestsOff(ServerLevel level, BlockPos crop) {
        entityData.set(DATA_TONGUE, (float) getEyePosition().distanceTo(Vec3.atBottomCenterOf(crop).add(0.0, 0.4, 0.0)));
        level.broadcastEntityEvent(this, TONGUE_EVENT);
        playSound(BigReptiles.CHAMELEON_TONGUE.get(), 1.0F, getVoicePitch());
        CropDiseases.forget(level, crop);
        level.sendParticles(ParticleTypes.POOF, crop.getX() + 0.5, crop.getY() + 0.4, crop.getZ() + 0.5, 3, 0.2, 0.1, 0.2, 0.0);
        long day = Badgers.dayOf(level);
        mealsToday = mealDay == day ? mealsToday + 1 : 1;
        mealDay = day;
        heal(1.0F);
    }

    /** Client side: how far out its tongue is, in blocks. */
    public float getTongue(float partialTick) {
        float time = (shotAgo + partialTick) / TONGUE_TIME;
        return time >= 1.0F ? 0.0F : entityData.get(DATA_TONGUE) * Mth.sin(time * Mth.PI);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == TONGUE_EVENT) {
            shotAgo = 0;
        } else {
            super.handleEntityEvent(id);
        }
    }

    // --- Each tick

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        scaredFor = Math.max(0, scaredFor - 1);
        if ((tickCount + getId()) % 10 == 0) {
            changeColour();
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            shotAgo++;
            fadeTowardsSkin();
        }
    }

    // --- On your head

    @Override
    protected double carriedHeight(Player player) {
        return player.isCrouching() ? 1.5 : 1.82;
    }

    /** It turns to what it's aiming at. */
    @Override
    protected float carriedYaw(Player player) {
        if (aim == null) {
            return player.getYHeadRot();
        }
        Vec3 to = Vec3.atBottomCenterOf(aim).subtract(position());
        return (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
    }

    // --- Sounds

    /** It's a quiet thing. */
    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return BigReptiles.CHAMELEON_HISS.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return BigReptiles.CHAMELEON_HISS.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.5F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (mealDay != Long.MIN_VALUE) {
            tag.putLong("MealDay", mealDay);
            tag.putInt("Meals", mealsToday);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        mealDay = tag.contains("MealDay") ? tag.getLong("MealDay") : Long.MIN_VALUE;
        mealsToday = tag.getInt("Meals");
    }

    // --- Goals

    /** It creeps up on the nearest crop with pests on it, takes aim and shoots. On somebody's head, it shoots at whatever comes in reach. */
    private final class SnapPestsGoal extends Goal {
        /** How long it leaves a crop it couldn't get to, in ticks. */
        private static final int IGNORE_TIME = 600;

        private final Map<Long, Long> ignored = new HashMap<>();
        private int ticks;
        private int aimed;
        private int nextLook;

        SnapPestsGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0) {
                return false;
            }
            nextLook = 10 + random.nextInt(10);
            if (isBaby() || isInLove() || mealsLeft() <= 0 || level().isNight() && !isPassenger() || !CropDiseases.enabled()
                    || !(level() instanceof ServerLevel level)) {
                return false;
            }
            aim = nearestPests(level);
            return aim != null;
        }

        @Nullable
        private BlockPos nearestPests(ServerLevel level) {
            long now = level.getGameTime();
            ignored.values().removeIf(until -> until < now);
            double reach = isPassenger() ? TONGUE_REACH : BigReptiles.chameleonRadius();
            return CropDiseases.afflictedIn(level, AABB.ofSize(position(), 2.0 * reach + 1.0, 7.0, 2.0 * reach + 1.0), Affliction.PESTS).stream()
                    .filter(pos -> !ignored.containsKey(pos.asLong()) && (!isPassenger() || canReach(pos)))
                    .min(Comparator.comparingDouble(pos -> pos.distToCenterSqr(position()))).orElse(null);
        }

        @Override
        public boolean canContinueToUse() {
            return aim != null && !isInLove();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            aimed = 0;
        }

        @Override
        public void stop() {
            aim = null;
            nextLook = 10;
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (aim == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            if (CropDiseases.getAffliction(level, aim) != Affliction.PESTS) {
                aim = null;
                return;
            }
            ticks++;
            Vec3 at = Vec3.atBottomCenterOf(aim);
            getLookControl().setLookAt(at.x, at.y + 0.4, at.z, 20.0F, 60.0F);
            if (canReach(aim)) {
                getNavigation().stop();
                if (!isPassenger()) {
                    setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(at.z - getZ(), at.x - getX()) * Mth.RAD_TO_DEG) - 90.0F, 12.0F));
                }
                if (++aimed >= AIM_TIME) {
                    snapPestsOff(level, aim);
                    aim = null;
                }
            } else if (isPassenger()) {
                aim = null; // carried past it
            } else if (ticks > 900) {
                ignored.put(aim.asLong(), level.getGameTime() + IGNORE_TIME);
                aim = null;
            } else {
                aimed = 0;
                if (ticks % 10 == 1) {
                    getNavigation().moveTo(getNavigation().createPath(aim, 2), 1.3);
                }
            }
        }
    }
}
