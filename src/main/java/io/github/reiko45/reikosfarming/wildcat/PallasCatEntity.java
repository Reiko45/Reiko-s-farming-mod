package io.github.reiko45.reikosfarming.wildcat;

import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.savanna.Ease;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * A Pallas's cat: a round, grey, enormously fluffy cat of the cold steppe, with short legs, a flat, cross face with its ears set low at the
 * sides, white cheeks with two black stripes and black rings on its tail. See {@link WildCats}.
 *
 * <ul>
 *   <li>It can't run far, so it doesn't: it presses itself to the ground, its ears flat, and hopes. While someone within {@value #SEEN_FROM}
 *       blocks is looking at it, it won't move, and glares. Closer than {@value #TOO_CLOSE}, unless they're crouching, it runs after all.</li>
 *   <li>Nobody ever wins one over. But put raw meat on the ground and look the other way, and it comes and eats it, leaves a tuft of its coat
 *       ({@code pallasFluffTime}), and lives round there from then on, where it's death on mice.</li>
 * </ul>
 */
public class PallasCatEntity extends SmallCatEntity {
    /** From how far a stare pins it down, and how near is too near, in blocks. */
    public static final double SEEN_FROM = 12.0;
    public static final double TOO_CLOSE = 3.0;
    /** How far off it smells meat on the ground, in blocks, and how long it takes over a piece, in ticks. */
    public static final int MEAT_RANGE = 12;
    private static final int EATING_TIME = 30;
    /** How long it stays down after the last look, in ticks. */
    private static final int STAYS_DOWN = 30;
    private static final EntityDataAccessor<Boolean> DATA_FROZEN = SynchedEntityData.defineId(PallasCatEntity.class, EntityDataSerializers.BOOLEAN);
    private static final List<String> COATS = List.of("grey", "ochre");

    private int downTicks;
    private long nextFluff;
    private int mealsLeftOut;
    /** Client side: how flat it is. */
    private final Ease flat = new Ease(0.15F);

    public PallasCatEntity(EntityType<? extends PallasCatEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.SAFE_FALL_DISTANCE, 6.0)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void addOwnGoals(GoalSelector goals) {
        super.addOwnGoals(goals);
        goals.addGoal(3, new TakeMeatGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FROZEN, false);
    }

    @Override
    public List<String> variantNames() {
        return COATS;
    }

    @Override
    protected int wildVariant(RandomSource random) {
        return random.nextInt(4) == 0 ? 1 : 0;
    }

    @Override
    protected TagKey<EntityType<?>> smallGame() {
        return WildCats.PALLAS_CAT_PREY;
    }

    @Override
    protected boolean isPoacher() {
        return false;
    }

    /** Never. */
    @Override
    public boolean canBeWon() {
        return false;
    }

    @Override
    public boolean tease(Player player) {
        return false;
    }

    @Override
    protected double pounceNear() {
        return 1.4;
    }

    @Override
    protected double pounceFar() {
        return 3.0;
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    // --- Nothing to see here

    /** Whether it's flat on the ground, being a stone. Works on the client too. */
    public boolean isFrozen() {
        return entityData.get(DATA_FROZEN);
    }

    /** People don't frighten it till they're nearly on top of it. */
    @Override
    public boolean isThreat(LivingEntity entity, double range) {
        if (entity instanceof Player player) {
            double near = Math.min(range, TOO_CLOSE);
            return player.isAlive() && !player.isSpectator() && !player.isCrouching() && player.distanceToSqr(this) <= near * near;
        }
        return super.isThreat(entity, range);
    }

    /** Whether {@code player} has it in view: near enough, looking its way, and nothing between. */
    public boolean isSeenBy(Player player) {
        if (player.isSpectator() || !player.isAlive() || player.distanceToSqr(this) > SEEN_FROM * SEEN_FROM) {
            return false;
        }
        Vec3 toward = new Vec3(getX() - player.getX(), getY(0.5) - player.getEyeY(), getZ() - player.getZ());
        return player.getViewVector(1.0F).dot(toward.normalize()) > 0.86 && player.hasLineOfSight(this);
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isFrozen();
    }

    @Override
    protected boolean isLowDown() {
        return isFrozen();
    }

    @Override
    public float getFlattened(float partialTick) {
        return flat.at(partialTick);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            flat.tick(isFrozen());
            return;
        }
        if (downTicks > 0) {
            downTicks--;
        }
        if ((tickCount + getId()) % 5 == 0 && !isAsleep() && !isPouncing() && onGround()) {
            boolean seen = !isFleeing() && level().players().stream().anyMatch(this::isSeenBy);
            if (seen) {
                downTicks = STAYS_DOWN;
                if (!isFrozen()) {
                    getNavigation().stop();
                    setStalking(false);
                    playSound(WildCats.CAT_HISS.get(), 0.4F, 0.8F);
                }
            }
        }
        boolean frozen = downTicks > 0 && !isFleeing() && !isAsleep();
        if (frozen != isFrozen()) {
            entityData.set(DATA_FROZEN, frozen);
        }
    }

    // --- Meat left out for it

    /** How many meals it has found left out. */
    public int mealsLeftOut() {
        return mealsLeftOut;
    }

    /** Whether it's hungry enough to come for meat on the ground: awake, and nobody about to frighten it. */
    public boolean comesForMeat() {
        return isOut() && !isAsleep() && !isFrozen() && !isFleeing() && !isPassenger() && !isLeashed();
    }

    /** The nearest raw meat on the ground it can get to, or null. */
    @Nullable
    public ItemEntity findMeat() {
        return level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(MEAT_RANGE, 4.0, MEAT_RANGE), item -> item.isAlive() && item.onGround()
                        && item.getItem().is(WildCats.CAT_FOOD))
                .stream().sorted(Comparator.comparingDouble(this::distanceToSqr)).limit(4).filter(item -> {
                    Path way = WayThere.plan(this, item.blockPosition(), 1);
                    return way != null && way.canReach();
                }).findFirst().orElse(null);
    }

    /** It eats one of {@code meat}, leaves a tuft of fluff if it has any to spare, and lives here from now on. */
    public void eat(ItemEntity meat) {
        ItemStack stack = meat.getItem().copy();
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, stack.copyWithCount(1)), meat.getX(), meat.getY() + 0.2, meat.getZ(), 8, 0.1, 0.1, 0.1, 0.05);
        }
        stack.shrink(1);
        if (stack.isEmpty()) {
            meat.discard();
        } else {
            meat.setItem(stack);
        }
        playSound(SoundEvents.CAT_EAT, 0.8F, 0.8F);
        heal(4.0F);
        mealsLeftOut++;
        setPersistenceRequired();
        setHome(blockPosition());
        if (!isBaby() && level().getGameTime() >= nextFluff) {
            nextFluff = level().getGameTime() + WildCats.pallasFluffTime();
            spawnAtLocation(new ItemStack(WildCats.PALLAS_FLUFF.get(), 1 + random.nextInt(2)));
        }
    }

    @Override
    protected SoundEvent getAlarmSound() {
        return WildCats.CAT_HISS.get();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() || isStalking() || isFrozen() ? null : WildCats.PALLAS_CAT_YIP.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return WildCats.CAT_YOWL.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return WildCats.CAT_YOWL.get();
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.85F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("NextFluff", nextFluff);
        tag.putInt("MealsLeftOut", mealsLeftOut);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        nextFluff = tag.getLong("NextFluff");
        mealsLeftOut = tag.getInt("MealsLeftOut");
    }

    /** It creeps up to meat on the ground, and eats it. */
    private final class TakeMeatGoal extends Goal {
        @Nullable
        private ItemEntity meat;
        private int nextLook;
        private int ticks;
        private int eating;

        TakeMeatGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !comesForMeat() || !onGround()) {
                return false;
            }
            nextLook = reducedTickDelay(40);
            meat = findMeat();
            return meat != null;
        }

        @Override
        public boolean canContinueToUse() {
            return meat != null && meat.isAlive() && comesForMeat() && ticks < 400;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            eating = 0;
        }

        @Override
        public void tick() {
            ticks++;
            if (meat == null) {
                return;
            }
            getLookControl().setLookAt(meat, 30.0F, 40.0F);
            if (distanceToSqr(meat) > 1.2 * 1.2) {
                eating = 0;
                if (ticks % 10 == 1) {
                    getNavigation().moveTo(getNavigation().createPath(meat.blockPosition(), 0), 0.9);
                }
                return;
            }
            getNavigation().stop();
            if (++eating >= EATING_TIME) {
                eat(meat);
                meat = null;
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
            meat = null;
            nextLook = reducedTickDelay(100);
        }
    }
}
