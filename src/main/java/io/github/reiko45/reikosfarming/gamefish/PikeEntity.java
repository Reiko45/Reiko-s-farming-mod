package io.github.reiko45.reikosfarming.gamefish;

import io.github.reiko45.reikosfarming.fishfarm.FarmFishEntity;
import io.github.reiko45.reikosfarming.koi.KoiPonds;
import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import java.util.Comparator;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A northern pike: all teeth and tail. It hangs in the weed without moving anything but its fins, for minutes on end, until something small
 * comes by; then it draws itself up like a spring and shoots at it. It eats perch, tadpoles and the fry of other fish
 * ({@code pikesHunt}), so it isn't one to keep in a pond with fry in it.
 */
public class PikeEntity extends GameFishEntity {
    /** How far off it sees something to eat, how near it creeps, and how long it draws itself up for. */
    private static final double SEES = 9.0;
    private static final double SPRINGS = 3.4;
    private static final int COIL_TICKS = 14;
    /** How long it goes without after a miss. */
    private static final int MISSED = 500;
    /** What it eats weighs no more than this much of what it weighs itself. */
    private static final float MOUTHFUL = 0.34F;
    /** How often a perch with its fin up is more than it bargained for. */
    private static final float SPITS_OUT = 0.6F;

    /** Ticks until it's hungry. */
    private int full;

    public PikeEntity(EntityType<? extends PikeEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return GameFishEntity.createAttributes().add(Attributes.MAX_HEALTH, 12.0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new AmbushGoal());
    }

    @Override
    public Item asFish() {
        return GameFish.RAW_PIKE.get();
    }

    /** One to a stretch of water. */
    @Override
    public int getMaxSchoolSize() {
        return 1;
    }

    /** Slow to grow: there's a lot of it. */
    @Override
    public int fryMeals() {
        return super.fryMeals() * 3 / 2;
    }

    @Override
    protected double keenness() {
        return full > 0 ? 0.35 : 0.7;
    }

    @Override
    protected double likes(BlockPos pos) {
        double weed = GameFish.isWeedy(level(), pos) ? 2.0 : 0.0;
        return weed - 0.1 * Math.abs(SeaAnimal.surfaceOver(level(), pos) - pos.getY() - 1.5);
    }

    @Override
    protected int stay(RandomSource random) {
        return 300 + random.nextInt(500);
    }

    public boolean isHungry() {
        return full <= 0;
    }

    public void setFull(int ticks) {
        full = ticks;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide()) {
            full = Math.max(0, full - 1);
        }
    }

    /** Whether it could swallow {@code prey} and would. Nobody's named fish, and nothing kept for its looks. */
    public boolean eats(LivingEntity prey) {
        if (prey == this || !prey.isAlive() || !prey.isInWater() || prey.hasCustomName() || prey.getType().is(KoiPonds.ORNAMENTAL_FISH)) {
            return false;
        }
        if (prey instanceof FarmFishEntity fish && fish.isFry()) {
            return true;
        }
        return prey.getType().is(GameFish.PIKE_PREY) && (!(prey instanceof GameFishEntity fish) || fish.getWeight() <= getWeight() * MOUTHFUL);
    }

    /** What it does with {@code prey} once it has it: swallows it, unless it's a perch and sticks. Returns whether it went down. */
    public boolean snap(LivingEntity prey) {
        gape();
        if (!(level() instanceof ServerLevel server)) {
            return false;
        }
        server.playSound(null, getX(), getY(), getZ(), SoundEvents.FOX_BITE, SoundSource.NEUTRAL, 0.35F, 0.8F);
        server.sendParticles(ParticleTypes.BUBBLE, prey.getX(), prey.getY(0.5), prey.getZ(), 10, 0.2, 0.15, 0.2, 0.05);
        if (prey instanceof PerchEntity perch && perch.isBristling() && random.nextFloat() < SPITS_OUT) {
            Vec3 away = perch.position().subtract(position()).normalize();
            perch.setDeltaMovement(away.scale(0.35));
            full = MISSED;
            return false;
        }
        prey.discard();
        heal(4.0F);
        full = GameFish.pikeHungerTime();
        return true;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Full", full);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        full = tag.getInt("Full");
    }

    @Override
    protected ItemStack grownBucket() {
        return new ItemStack(GameFish.PIKE_BUCKET.get());
    }

    @Override
    protected ItemStack fryBucket() {
        return new ItemStack(GameFish.PIKE_FRY_BUCKET.get());
    }

    /** Creeps up on something small, draws itself up, and springs. */
    private class AmbushGoal extends Goal {
        @Nullable
        private LivingEntity prey;
        private int look;
        private int coil;
        private int dash;
        private int patience;

        AmbushGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (isFry() || !isHungry() || !isInWater() || !GameFish.pikesHunt() || --look > 0) {
                return false;
            }
            look = 15 + random.nextInt(15);
            prey = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SEES), other -> eats(other) && hasLineOfSight(other)).stream()
                    .min(Comparator.comparingDouble(PikeEntity.this::distanceToSqr)).orElse(null);
            return prey != null;
        }

        @Override
        public void start() {
            coil = 0;
            dash = 0;
            patience = 300;
        }

        @Override
        public boolean canContinueToUse() {
            return prey != null && isHungry() && eats(prey) && --patience > 0 && distanceToSqr(prey) < SEES * SEES * 2.0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            Vec3 at = prey.position().add(0.0, prey.getBbHeight() * 0.5 - getBbHeight() * 0.5, 0.0);
            double far = position().distanceTo(at);
            face(at);
            if (dash > 0) {
                if (far < 0.8 + getBbWidth() * 0.5) {
                    snap(prey);
                    prey = null;
                } else if (--dash == 0) {
                    full = MISSED / 4;
                    prey = null;
                } else {
                    nudge(at, 0.16);
                }
            } else if (far <= SPRINGS) {
                getNavigation().stop();
                setMood(Mood.COILED);
                if (++coil >= COIL_TICKS) {
                    setMood(Mood.CALM);
                    dash = 14;
                    setDeltaMovement(at.subtract(position()).normalize().scale(0.6));
                }
            } else {
                setMood(Mood.CALM);
                coil = 0;
                if (patience % 8 == 0 || getNavigation().isDone()) {
                    getNavigation().moveTo(at.x, at.y, at.z, 0.8);
                }
            }
        }

        @Override
        public void stop() {
            prey = null;
            setMood(Mood.CALM);
            getNavigation().stop();
        }
    }
}
