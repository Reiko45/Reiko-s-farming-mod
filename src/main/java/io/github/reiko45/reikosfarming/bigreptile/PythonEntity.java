package io.github.reiko45.reikosfarming.bigreptile;

import io.github.reiko45.reikosfarming.mice.MouseEntity;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.reptile.Reptiles;
import java.util.Comparator;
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
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.minecraft.core.Holder;

/**
 * A python: metres of snake, and no venom at all. See {@link BigReptiles}.
 *
 * <ul>
 *   <li>It spends most of its time coiled up in a heap with its head on top. Hungry, it slides up to something small, throws its coils
 *       round it and squeezes; then it swallows it whole, and there's a bulge in it for the next {@value #DIGEST_TIME} ticks.</li>
 *   <li>Once a meal's gone down it may shed its skin.</li>
 *   <li>Her eggs she keeps warm herself, coiled round them, and doesn't leave them till they hatch.</li>
 *   <li>One that's used to people leaves the livestock alone. It takes only mice, and mice know better than to move in near it. Crouch
 *       and pick it up with an empty hand, and it drapes itself round your shoulders.</li>
 * </ul>
 */
public class PythonEntity extends BigReptileEntity {
    public static final int DIGEST_TIME = 12000;
    /** How long it squeezes for, in ticks. */
    public static final int SQUEEZE_TIME = 60;
    public static final double PREY_SIGHT = 10.0;
    public static final float BITE = 3.0F;

    private static final List<String> COATS = List.of("royal", "burmese", "green_tree", "albino");
    private static final EntityDataAccessor<Integer> DATA_MEAL = SynchedEntityData.defineId(PythonEntity.class, EntityDataSerializers.INT);
    private static final byte STRIKE_EVENT = 61;

    private int digesting;
    /** Her clutch, if she has one to brood. */
    @Nullable
    private BlockPos clutchAt;
    private boolean brooding;
    private boolean bitten;
    /** Client side: how many ticks ago it struck. */
    private int struckAgo = 100;

    public PythonEntity(EntityType<? extends PythonEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.ATTACK_DAMAGE, BITE)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.5));
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new LayEggsGoal());
        goalSelector.addGoal(4, new BroodGoal());
        goalSelector.addGoal(5, new TemptGoal(this, 1.1, stack -> stack.is(food()), false) {
            @Override
            public boolean canUse() {
                return !isPassenger() && isHungry() && super.canUse();
            }
        });
        goalSelector.addGoal(6, new SqueezeGoal());
        goalSelector.addGoal(7, new BaskGoal());
        goalSelector.addGoal(8, new LieAboutGoal());
        goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 1.0));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MEAL, 0);
    }

    @Override
    public List<String> coatNames() {
        return COATS;
    }

    /** Royal pythons on the savanna, green tree pythons in the jungle, Burmese pythons by the water, and once in a while an albino. */
    @Override
    protected int wildCoat(ServerLevelAccessor level, RandomSource random) {
        if (random.nextInt(30) == 0) {
            return 3;
        }
        Holder<Biome> biome = level.getBiome(blockPosition());
        boolean usual = random.nextInt(4) != 0;
        return biome.is(BiomeTags.IS_JUNGLE) ? usual ? 2 : 1 : biome.is(BiomeTags.IS_SAVANNA) ? usual ? 0 : 1 : biome.is(Tags.Biomes.IS_WET) ? usual ? 1 : 2
                : random.nextInt(3);
    }

    @Override
    public TagKey<Item> food() {
        return BigReptiles.PYTHON_FOOD;
    }

    @Override
    protected int clutchSize() {
        return 4;
    }

    @Override
    protected boolean canBeCarried() {
        return true;
    }

    /** Whether it's coiled up in a heap. Works on the client too. */
    public boolean isCoiled() {
        return isResting();
    }

    // --- Dinner

    /** How big a lump its last meal still makes in it, 0 to 100. Works on the client too. */
    public int getMeal() {
        return entityData.get(DATA_MEAL);
    }

    /** It has {@code percent} of a meal still to digest. */
    public void setMeal(int percent) {
        entityData.set(DATA_MEAL, Mth.clamp(percent, 0, 100));
        digesting = getMeal() * DIGEST_TIME / 100;
    }

    @Override
    protected boolean isHungry() {
        return getMeal() <= 0;
    }

    @Override
    protected void fed() {
        setMeal(60);
    }

    /** Whether it would eat {@code entity}: only mice, once it's used to people, and otherwise anything small enough. */
    public boolean isPrey(LivingEntity entity) {
        return entity != this && Predators.isFairGame(entity)
                && (entity instanceof MouseEntity || !isTrusting() && BigReptiles.bigReptilesHunt() && entity.getType().is(BigReptiles.PYTHON_PREY));
    }

    /** It swallows {@code prey} whole. */
    public void swallow(ServerLevel level, LivingEntity prey) {
        level.sendParticles(ParticleTypes.POOF, prey.getX(), prey.getY() + 0.2, prey.getZ(), 6, 0.2, 0.1, 0.2, 0.01);
        playSound(BigReptiles.PYTHON_SWALLOW.get(), 1.0F, getVoicePitch());
        setMeal(prey instanceof MouseEntity ? 50 : 100);
        prey.discard();
        heal(6.0F);
    }

    /** The meal's gone down. */
    private void digested() {
        entityData.set(DATA_MEAL, 0);
        if (!isBaby() && random.nextDouble() < BigReptiles.pythonShedChance()) {
            spawnAtLocation(Reptiles.SNAKESKIN_ITEM.get());
            playSound(Reptiles.SLITHER.get(), 0.9F, 0.7F);
        }
    }

    // --- Its eggs

    /** Whether she's coiled round her eggs, keeping them warm. Server side only. */
    public boolean isBrooding() {
        return brooding;
    }

    @Override
    protected void laid(BlockPos pos) {
        clutchAt = pos;
    }

    // --- Each tick

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (digesting > 0) {
            digesting--;
            // A growing or a warm snake digests faster.
            if (isInWarmth() && digesting > 0) {
                digesting--;
            }
            if (digesting == 0) {
                digested();
            } else if (tickCount % 20 == 0) {
                entityData.set(DATA_MEAL, Math.max(1, digesting * 100 / DIGEST_TIME));
            }
        }
        if (isCoiled()) {
            yBodyRot = getYRot();
        }
        bitten &= getLastHurtByMob() != null;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            struckAgo++;
        }
    }

    /** Client side: how far out its head has shot, 0 to 1. */
    public float getStrike(float partialTick) {
        float time = struckAgo + partialTick;
        return time < 2.0F ? time / 2.0F : Math.max(0.0F, 1.0F - (time - 2.0F) / 7.0F);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == STRIKE_EVENT) {
            struckAgo = 0;
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** Hit from close by, it bites back, once, and is off. There's no venom in it. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && isAlive() && !level().isClientSide()) {
            setResting(false);
            if (!bitten && !isBaby() && source.getEntity() instanceof LivingEntity attacker && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(attacker)
                    && distanceToSqr(attacker) < 9.0) {
                bitten = true;
                level().broadcastEntityEvent(this, STRIKE_EVENT);
                playSound(BigReptiles.PYTHON_HISS.get(), 1.0F, getVoicePitch());
                attacker.hurt(damageSources().mobAttack(this), BITE);
            }
        }
        return hurt;
    }

    // --- Round your shoulders

    @Override
    protected double carriedHeight(Player player) {
        return player.isCrouching() ? 1.05 : 1.32;
    }

    // --- Sounds

    /** A python says nothing until something threatens it: see its hiss at whoever comes too close. */
    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return BigReptiles.PYTHON_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return BigReptiles.PYTHON_HURT.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }

    /** No feet, no footsteps. */
    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Digesting", digesting);
        if (clutchAt != null) {
            tag.put("Clutch", NbtUtils.writeBlockPos(clutchAt));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        digesting = tag.getInt("Digesting");
        entityData.set(DATA_MEAL, digesting == 0 ? 0 : Mth.clamp(digesting * 100 / DIGEST_TIME, 1, 100));
        clutchAt = NbtUtils.readBlockPos(tag, "Clutch").orElse(null);
    }

    // --- Goals

    /** Hungry, it slides up to something small, throws its coils round it and squeezes till it can be swallowed. */
    private final class SqueezeGoal extends Goal {
        @Nullable
        private LivingEntity prey;
        private int ticks;
        private int squeezed;
        private int nextLook;

        SqueezeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0) {
                return false;
            }
            nextLook = 20 + random.nextInt(20);
            if (isBaby() || !isHungry() || isInLove() || isPassenger() || isCarryingEggs()) {
                return false;
            }
            prey = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(PREY_SIGHT, 3.0, PREY_SIGHT), PythonEntity.this::isPrey).stream()
                    .min(Comparator.comparingDouble(PythonEntity.this::distanceToSqr)).orElse(null);
            return prey != null;
        }

        @Override
        public boolean canContinueToUse() {
            return prey != null && prey.isAlive() && isHungry() && ticks < 400 && !isPassenger() && distanceToSqr(prey) < Mth.square(PREY_SIGHT * 1.5);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            squeezed = 0;
        }

        @Override
        public void stop() {
            prey = null;
            nextLook = ticks >= 400 ? 600 : 40; // one it couldn't get to it leaves be for a while
            getNavigation().stop();
            setResting(false);
        }

        @Override
        public void tick() {
            if (prey == null || !prey.isAlive() || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            getLookControl().setLookAt(prey, 30.0F, 30.0F);
            double away = distanceToSqr(prey);
            if (squeezed > 0) {
                squeeze(level, prey);
            } else if (away < 1.5 * 1.5) {
                level.broadcastEntityEvent(PythonEntity.this, STRIKE_EVENT);
                playSound(BigReptiles.PYTHON_SQUEEZE.get(), 1.0F, getVoicePitch());
                getNavigation().stop();
                squeezed = 1;
            } else if (ticks % 5 == 0) {
                getNavigation().moveTo(getNavigation().createPath(prey, 0), away < 12.0 ? 1.9 : 1.2);
            }
        }

        private void squeeze(ServerLevel level, LivingEntity held) {
            setResting(true);
            // It's round it: neither of them's going anywhere.
            Vec3 middle = held.position();
            if (distanceToSqr(middle) > 0.05) {
                move(net.minecraft.world.entity.MoverType.SELF, new Vec3((middle.x - getX()) * 0.25, 0.0, (middle.z - getZ()) * 0.25));
            }
            held.setDeltaMovement(0.0, Math.min(0.0, held.getDeltaMovement().y), 0.0);
            if (held instanceof Mob mob) {
                mob.getNavigation().stop();
            }
            if (++squeezed % 20 == 0) {
                playSound(BigReptiles.PYTHON_SQUEEZE.get(), 0.7F, getVoicePitch() * 0.9F);
            }
            if (squeezed >= (held instanceof MouseEntity ? SQUEEZE_TIME / 4 : SQUEEZE_TIME)) {
                swallow(level, held);
                prey = null;
            }
        }
    }

    /** With a clutch laid, she lies coiled round it till it hatches. */
    private final class BroodGoal extends Goal {
        private int ticks;

        BroodGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        private boolean hasClutch() {
            if (clutchAt == null || isPassenger() || !level().isLoaded(clutchAt)) {
                return false;
            }
            if (!level().getBlockState(clutchAt).is(BigReptiles.PYTHON_EGGS.get()) || !closerThan(clutchAt)) {
                clutchAt = null; // hatched, or moved
                return false;
            }
            return true;
        }

        private boolean closerThan(BlockPos pos) {
            return pos.closerToCenterThan(position(), 24.0);
        }

        @Override
        public boolean canUse() {
            return hasClutch() && !isLeashed();
        }

        @Override
        public boolean canContinueToUse() {
            return hasClutch();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void stop() {
            brooding = false;
            setResting(false);
        }

        @Override
        public void tick() {
            if (clutchAt == null) {
                return;
            }
            Vec3 at = Vec3.atBottomCenterOf(clutchAt);
            double away = Mth.square(getX() - at.x) + Mth.square(getZ() - at.z);
            if (away < 0.12 && Math.abs(getY() - at.y) < 0.6) {
                getNavigation().stop();
                brooding = true;
                setResting(true);
            } else {
                brooding = false;
                setResting(false);
                if (away < 2.6) {
                    getMoveControl().setWantedPosition(at.x, at.y, at.z, 1.0); // paths stop short of the middle
                } else if (ticks % 10 == 0) {
                    getNavigation().moveTo(getNavigation().createPath(clutchAt, 0), 1.0);
                }
            }
            ticks++;
        }
    }
}
