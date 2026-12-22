package io.github.reiko45.reikosfarming.cleanup;

import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.showybird.LandBird;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/**
 * A vulture: a turkey vulture in most places, a griffon in the hills, a lappet-faced vulture where it's dry and a king vulture in the
 * jungle. See {@link CleanupCrew}.
 *
 * <ul>
 *   <li>It circles high up over whoever has just died, till their things are picked up, and over farm animals that are ailing
 *       ({@code vultureWatchRadius}): look up to see where to go.</li>
 *   <li>It clears up carrion: rotten flesh that's been lying about, raw meat that's been lying about longer, and what's on a
 *       {@link CarrionSlabBlock Carrion Slab}. It leaves Bone Meal ({@code vultureBoneChance}). With one about, farm animals fall sick
 *       less often ({@code vultureSicknessFactor}).</li>
 *   <li>In the morning it sits with its wings held open to the sun. Hurt it, and it throws up on you.</li>
 * </ul>
 */
public class VultureEntity extends LandBird {
    public static final String TURKEY = "turkey";
    public static final String GRIFFON = "griffon";
    public static final String LAPPET_FACED = "lappet_faced";
    public static final String KING = "king";
    public static final List<String> KINDS = List.of(TURKEY, GRIFFON, LAPPET_FACED, KING);
    /** How long meat has to have been lying about before it's any good, in ticks: rotten flesh, and anything fresh. */
    public static final int ROTTEN_AGE = 100;
    public static final int RAW_AGE = 1200;
    /** How far off it sees something to eat from the ground, in blocks. */
    public static final double SIGHT = 24.0;
    /** How long it takes over one thing, in ticks. */
    public static final int MEAL_TIME = 80;
    /** How wide and how high it circles, in blocks, and for how long at the most, in ticks. */
    public static final double CIRCLE = 7.0;
    public static final double CIRCLE_HEIGHT = 13.0;
    public static final int CIRCLE_TIME = 1200;
    /** How long it goes without circling after that. */
    private static final int CIRCLE_REST = 900;
    /** How long before it has anything to throw up again. */
    private static final int RETCH_REST = 600;

    private long nextCircle;
    private long nextRetch;
    private int meals;
    @Nullable
    private BlockPos circling;

    public VultureEntity(EntityType<? extends VultureEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new FlyGoal());
        goalSelector.addGoal(1, new BreedGoal(this, 1.0));
        goalSelector.addGoal(2, new FeastGoal());
        goalSelector.addGoal(3, new CircleGoal());
        goalSelector.addGoal(4, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(6, new SunGoal());
        goalSelector.addGoal(7, new NapGoal());
        goalSelector.addGoal(8, new SlabFlitGoal(900));
        goalSelector.addGoal(9, new StrollGoal(0.8));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 12.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    @Override
    public List<String> kinds() {
        return KINDS;
    }

    @Override
    protected String wildKind(ServerLevelAccessor level, BlockPos pos, RandomSource random) {
        var biome = level.getBiome(pos);
        if (biome.is(BiomeTags.IS_JUNGLE)) {
            return KING;
        }
        if (biome.is(BiomeTags.IS_SAVANNA) || biome.is(BiomeTags.IS_BADLANDS) || biome.is(Tags.Biomes.IS_DESERT)) {
            return LAPPET_FACED;
        }
        return biome.is(BiomeTags.IS_MOUNTAIN) || biome.is(BiomeTags.IS_HILL) ? GRIFFON : TURKEY;
    }

    /** Chicks are white and fluffy, with a black face. */
    @Override
    public String coat() {
        return isBaby() ? "young" : getKind();
    }

    @Override
    protected TagKey<Item> foodTag() {
        return CleanupCrew.CARRION;
    }

    @Override
    protected int hungerTime() {
        return 2400;
    }

    @Override
    protected double flushRadius() {
        return 4.5;
    }

    @Override
    protected double cruise() {
        return 0.42;
    }

    @Override
    protected float perchShare() {
        return 0.8F;
    }

    @Override
    protected SoundEvent call() {
        return CleanupCrew.VULTURE_HISS.get();
    }

    /** It hasn't much to say. */
    @Override
    public int getAmbientSoundInterval() {
        return 500;
    }

    /** Nothing it eats makes it ill. */
    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return !effect.is(MobEffects.POISON) && !effect.is(MobEffects.HUNGER) && super.canBeAffected(effect);
    }

    @Override
    protected void checkHome(ServerLevel level) {
        BlockPos home = getHome();
        if (home != null && level.isLoaded(home) && !level.getBlockState(home).is(CleanupCrew.CARRION_SLAB.get())) {
            setHome(null);
        }
        if (getHome() == null && !isBaby()) {
            for (BlockPos slab : Shores.blocksNear(level, CleanupCrew.CARRION_SLAB_POI.getKey(), blockPosition(), RANGE)) {
                if (CarrionSlabBlock.hasRoom(level, slab)) {
                    setHome(slab);
                    break;
                }
            }
        }
    }

    // --- Carrion

    /** Whether {@code item} has been lying about long enough for it. */
    public static boolean isCarrion(ItemEntity item) {
        ItemStack stack = item.getItem();
        return item.isAlive() && item.onGround() && stack.is(CleanupCrew.CARRION) && item.getAge() >= (stack.is(Items.ROTTEN_FLESH) ? ROTTEN_AGE : RAW_AGE);
    }

    /** The nearest carrion lying about, or null. */
    @Nullable
    public ItemEntity findCarrion(double range) {
        ItemEntity best = null;
        for (ItemEntity item : level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(range, 24.0, range), VultureEntity::isCarrion)) {
            if (best == null || item.distanceToSqr(this) < best.distanceToSqr(this)) {
                best = item;
            }
        }
        return best;
    }

    /** How many things it has eaten. */
    public int meals() {
        return meals;
    }

    /** It has picked {@code food} clean, and may leave the bones, ground small. */
    public void pickClean(ServerLevel level, ItemStack food) {
        meals++;
        fed();
        heal(4.0F);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, food), getX(), getY() + 0.3, getZ(), 8, 0.2, 0.1, 0.2, 0.04);
        if (random.nextDouble() < CleanupCrew.vultureBoneChance()) {
            spawnAtLocation(Items.BONE_MEAL);
        }
    }

    /** Down to whatever's dead, and at it. */
    private final class FeastGoal extends Goal {
        @Nullable
        private ItemEntity carrion;
        private boolean slab;
        private int ticks;
        private boolean done;

        FeastGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (isBaby() || !isIdle() || !isOut() || (tickCount + getId()) % 20 > 1) {
                return false;
            }
            slab = false;
            carrion = findCarrion(SIGHT);
            Vec3 to = carrion == null ? null : carrion.position();
            BlockPos home = getHome();
            if (to == null && isHungry() && home != null && level().isLoaded(home) && CarrionSlabBlock.meatOn(level().getBlockState(home)) > 0) {
                slab = true;
                to = CarrionSlabBlock.perch(home);
            }
            if (to == null) {
                return false;
            }
            if (position().distanceToSqr(to) > 4.0) {
                flyTo(to, 3.0);
                return false;
            }
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return !done && !isFlying() && (slab || carrion != null && carrion.isAlive() && carrion.distanceToSqr(VultureEntity.this) < 9.0);
        }

        @Override
        public void start() {
            ticks = 0;
            done = false;
            getNavigation().stop();
            setAction(Action.FEASTING);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (done || !(level() instanceof ServerLevel level)) {
                return;
            }
            if (carrion != null) {
                getLookControl().setLookAt(carrion);
            }
            if (++ticks % 14 == 0) {
                playSound(SoundEvents.GENERIC_EAT, 0.5F, 0.6F + random.nextFloat() * 0.2F);
            }
            if (ticks < MEAL_TIME) {
                return;
            }
            done = true;
            if (slab) {
                if (getHome() != null && CarrionSlabBlock.takeMeat(level, getHome())) {
                    pickClean(level, new ItemStack(Items.ROTTEN_FLESH));
                }
            } else if (carrion != null && carrion.isAlive()) {
                ItemStack food = carrion.getItem().copyWithCount(1);
                ItemStack left = carrion.getItem().copyWithCount(carrion.getItem().getCount() - 1);
                if (left.isEmpty()) {
                    carrion.discard();
                } else {
                    carrion.setItem(left);
                }
                pickClean(level, food);
            }
        }

        @Override
        public void stop() {
            carrion = null;
            VultureEntity.this.stop(Action.FEASTING);
        }
    }

    // --- Circling

    /** What it's circling over, or null. Only the server knows. */
    @Nullable
    public BlockPos circlingOver() {
        return circling;
    }

    /** Round and round, wings held up in a V, over something that's dead or doesn't look well. */
    private final class CircleGoal extends Goal {
        private int ticks;
        private float angle;

        CircleGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (isBaby() || !isIdle() || !isOut() || !canFly() || level().getGameTime() < nextCircle || (tickCount + getId()) % 40 > 1
                    || !(level() instanceof ServerLevel level)) {
                return false;
            }
            circling = CleanupCrew.whatsWrong(level, blockPosition());
            return circling != null;
        }

        @Override
        public boolean canContinueToUse() {
            return circling != null && ticks < CIRCLE_TIME && isFlying() && isOut();
        }

        @Override
        public void start() {
            ticks = 0;
            angle = circling == null ? 0.0F : (float) Mth.atan2(getZ() - circling.getZ(), getX() - circling.getX());
            takeOff();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (circling == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            if (++ticks % 40 == 0) {
                BlockPos now = CleanupCrew.whatsWrong(level, circling);
                if (now == null || now.distSqr(circling) > 40 * 40) {
                    circling = null; // all's well again
                    return;
                }
                circling = now;
            }
            angle += (float) (0.32 / CIRCLE);
            steer(new Vec3(circling.getX() + 0.5 + Mth.cos(angle) * CIRCLE, circling.getY() + CIRCLE_HEIGHT + Mth.sin(ticks * 0.02F) * 1.5,
                    circling.getZ() + 0.5 + Mth.sin(angle) * CIRCLE), 0.34);
        }

        @Override
        public void stop() {
            nextCircle = level().getGameTime() + (circling == null ? 200 : CIRCLE_REST);
            circling = null;
            Vec3 perch = findPerch(position().add(0.0, -CIRCLE_HEIGHT, 0.0), 2.0, 14.0);
            release();
            if (perch != null && isFlying()) {
                flyTo(perch, 1.0);
            }
        }
    }

    // --- Sunning itself

    /** Of a morning it sits with its wings held open, getting warm. */
    private final class SunGoal extends Goal {
        private int time;

        SunGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !isBaby() && isIdle() && onGround() && getNavigation().isDone() && isSunny() && random.nextInt(reducedTickDelay(300)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return --time > 0 && !isFlying() && isSunny() && getAction() == Action.SUNNING;
        }

        @Override
        public void start() {
            time = reducedTickDelay(400 + random.nextInt(400));
            getNavigation().stop();
            setAction(Action.SUNNING);
        }

        @Override
        public void stop() {
            VultureEntity.this.stop(Action.SUNNING);
        }
    }

    private boolean isSunny() {
        return level().getDayTime() % 24000L < 4000L && !level().isRaining() && level().canSeeSky(blockPosition().above());
    }

    // --- Throwing up

    /** Anyone who comes close enough to hurt it gets its last meal in the face. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !isBaby() && level() instanceof ServerLevel level && source.getEntity() instanceof LivingEntity attacker && attacker.distanceToSqr(this) < 20.0
                && level.getGameTime() >= nextRetch) {
            nextRetch = level.getGameTime() + RETCH_REST;
            attacker.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160), this);
            attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1), this);
            Vec3 way = attacker.getEyePosition().subtract(getEyePosition()).normalize();
            for (int i = 1; i <= 6; i++) {
                Vec3 at = getEyePosition().add(way.scale(i * 0.35));
                level.sendParticles(ParticleTypes.ITEM_SLIME, at.x, at.y, at.z, 3, 0.08, 0.08, 0.08, 0.02);
            }
            playSound(CleanupCrew.VULTURE_RETCH.get(), 1.0F, getVoicePitch());
        }
        return hurt;
    }

    /** Round about its slab. */
    private final class SlabFlitGoal extends FlitGoal {
        SlabFlitGoal(int interval) {
            super(interval);
        }

        @Override
        protected Vec3 homeSpot() {
            return getHome() == null ? null : CarrionSlabBlock.perch(getHome());
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Meals", meals);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        meals = tag.getInt("Meals");
    }
}
