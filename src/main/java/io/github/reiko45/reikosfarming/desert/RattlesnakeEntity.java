package io.github.reiko45.reikosfarming.desert;

import io.github.reiko45.reikosfarming.mice.MouseEntity;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A rattlesnake, which would much rather be left alone and says so. See {@link DesertAnimals}.
 *
 * <ul>
 *   <li>Someone walking up to within {@value #WARN_RANGE} blocks gets a warning: it coils, lifts its tail and rattles. Back off, or
 *       crouch, and that's all there is to it. Stay within {@value #STRIKE_RANGE} blocks for {@code rattlesnakeWarningTime} ticks, or
 *       hit it, and it strikes: a venomous bite.</li>
 *   <li>It eats mice, wherever it finds them.</li>
 *   <li>It's no match for a roadrunner or a gang of meerkats, and slides away from both.</li>
 *   <li>Crouch down to a calm one with a glass bottle, and it can be milked of its venom.</li>
 * </ul>
 */
public class RattlesnakeEntity extends DesertAnimal {
    /** How near someone may come before it rattles, and before it thinks about striking. */
    public static final double WARN_RANGE = 4.5;
    public static final double STRIKE_RANGE = 2.5;
    public static final float BITE = 2.0F;
    /** How long its venom works, in ticks. */
    public static final int VENOM_TIME = 120;
    /** How long it slides away for, in ticks. */
    public static final int FLEE_TIME = 100;
    /** How long it takes over a mouse, and to make more venom once it's milked, in ticks. */
    public static final int DIGEST_TIME = 6000;
    public static final int VENOM_REGROWS = 6000;
    public static final double MOUSE_SIGHT = 9.0;

    private static final List<String> COATS = List.of("diamondback", "red", "sidewinder");
    private static final EntityDataAccessor<Boolean> DATA_COILED = SynchedEntityData.defineId(RattlesnakeEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_RATTLING = SynchedEntityData.defineId(RattlesnakeEntity.class, EntityDataSerializers.BOOLEAN);
    private static final byte STRIKE_EVENT = 61;

    private long fleeUntil;
    @Nullable
    private Vec3 fleeFrom;
    private int digesting;
    private int milkedFor;
    /** Client side: how coiled up it is, 0 to 1, and how many ticks ago it struck. */
    private float coiled;
    private float coiledO;
    private int struckAgo = 100;

    public RattlesnakeEntity(EntityType<? extends RattlesnakeEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 9.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FleeGoal());
        goalSelector.addGoal(2, new WarnGoal());
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new HuntMouseGoal());
        goalSelector.addGoal(5, new RestGoal());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COILED, false);
        builder.define(DATA_RATTLING, false);
    }

    @Override
    public List<String> coatNames() {
        return COATS;
    }

    /** Red ones among the red rocks, and diamondbacks on the sand. (The coat called "sidewinder" is only on old ones: sidewinders are a snake of their own now.) */
    @Override
    protected int wildCoat(ServerLevelAccessor level, RandomSource random) {
        boolean badlands = level.getBiome(blockPosition()).is(net.minecraft.tags.BiomeTags.IS_BADLANDS);
        int roll = random.nextInt(10);
        return badlands ? roll < 7 ? 1 : 0 : roll < 9 ? 0 : 1;
    }

    @Override
    public TagKey<Item> food() {
        return DesertAnimals.RATTLESNAKE_FOOD;
    }

    /** Whether it's coiled up. Works on the client too. */
    public boolean isCoiled() {
        return entityData.get(DATA_COILED);
    }

    /** Whether it's rattling at someone. Works on the client too. */
    public boolean isRattling() {
        return entityData.get(DATA_RATTLING);
    }

    private void setPose(boolean coiled, boolean rattling) {
        entityData.set(DATA_COILED, coiled);
        entityData.set(DATA_RATTLING, rattling);
    }

    // --- Its temper

    /** Whether {@code player} is bothering it: near, and not treading softly. */
    public boolean isBotheredBy(Player player) {
        return EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) && player.isAlive() && !player.isCrouching()
                && distanceToSqr(player) < WARN_RANGE * WARN_RANGE;
    }

    /** It slides off away from {@code from}. */
    public void flee(Vec3 from) {
        fleeFrom = from;
        fleeUntil = level().getGameTime() + FLEE_TIME;
    }

    public boolean isFleeing() {
        return fleeFrom != null && level().getGameTime() < fleeUntil;
    }

    /** It strikes at {@code target}: a bite, and venom with it if it has any. */
    public void strike(LivingEntity target) {
        level().broadcastEntityEvent(this, STRIKE_EVENT);
        playSound(DesertAnimals.RATTLESNAKE_STRIKE.get(), 1.0F, getVoicePitch());
        if (target.hurt(damageSources().mobAttack(this), BITE) && milkedFor <= 0) {
            target.addEffect(new MobEffectInstance(MobEffects.POISON, VENOM_TIME), this);
        }
        flee(target.position());
    }

    /** Hit from close by, it strikes back at once and is off; hit from further away, it's just off. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && isAlive() && !level().isClientSide() && source.getEntity() instanceof LivingEntity attacker) {
            boolean seesOff = attacker instanceof Player player ? EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) : !attacker.getType().is(DesertAnimals.SNAKE_HUNTERS);
            if (seesOff && DesertAnimals.rattlesnakesStrike() && !isFleeing() && distanceToSqr(attacker) < STRIKE_RANGE * STRIKE_RANGE * 1.5) {
                strike(attacker);
            } else {
                flee(attacker.position());
            }
        }
        return hurt;
    }

    // --- Milking it, and feeding it

    /** Milks its venom into a glass bottle, if it's calm and has any. Returns what there is to tell the player, or null if it worked. */
    @Nullable
    public Component milk(Player player, InteractionHand hand) {
        if (isBaby() || !player.isCrouching() || isRattling()) {
            return Component.translatable("entity.reikosfarming.rattlesnake.tread_softly");
        }
        if (milkedFor > 0) {
            return Component.translatable("entity.reikosfarming.rattlesnake.no_venom");
        }
        milkedFor = VENOM_REGROWS;
        player.setItemInHand(hand, ItemUtils.createFilledResult(player.getItemInHand(hand), player, new ItemStack(DesertAnimals.SNAKE_VENOM.get())));
        playSound(SoundEvents.BOTTLE_FILL, 0.8F, 1.2F);
        return null;
    }

    public boolean hasVenom() {
        return milkedFor <= 0;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player.getItemInHand(hand).is(Items.GLASS_BOTTLE)) {
            if (!level().isClientSide()) {
                Component trouble = milk(player, hand);
                if (trouble != null) {
                    player.displayClientMessage(trouble, true);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    /** Whether it has a mouse inside it. */
    public boolean isFull() {
        return digesting > 0;
    }

    private void swallow(ServerLevel level, MouseEntity mouse) {
        level.broadcastEntityEvent(this, STRIKE_EVENT);
        level.sendParticles(ParticleTypes.POOF, mouse.getX(), mouse.getY() + 0.1, mouse.getZ(), 4, 0.1, 0.05, 0.1, 0.01);
        playSound(DesertAnimals.RATTLESNAKE_STRIKE.get(), 0.8F, getVoicePitch());
        mouse.discard();
        digesting = DIGEST_TIME;
        heal(4.0F);
    }

    // --- Each tick

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        digesting = Math.max(0, digesting - 1);
        milkedFor = Math.max(0, milkedFor - 1);
        if (isRattling() && (tickCount + getId()) % 12 == 0) {
            playSound(DesertAnimals.RATTLESNAKE_RATTLE.get(), 0.9F, 0.95F + random.nextFloat() * 0.1F);
        }
        if (isCoiled()) {
            yBodyRot = getYRot();
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            coiledO = coiled;
            coiled = Mth.approach(coiled, isCoiled() ? 1.0F : 0.0F, 0.08F);
            struckAgo++;
        }
    }

    /** Client side: how coiled up it is, 0 to 1. */
    public float getCoiled(float partialTick) {
        return Mth.lerp(partialTick, coiledO, coiled);
    }

    /** Client side: how far out its head has shot, 0 to 1. */
    public float getStrike(float partialTick) {
        float time = struckAgo + partialTick;
        return time < 2.0F ? time / 2.0F : Math.max(0.0F, 1.0F - (time - 2.0F) / 6.0F);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == STRIKE_EVENT) {
            struckAgo = 0;
        } else {
            super.handleEntityEvent(id);
        }
    }

    // --- Sounds

    /** It keeps quiet, till it has something to say. */
    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return DesertAnimals.RATTLESNAKE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return DesertAnimals.RATTLESNAKE_HURT.get();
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
        tag.putInt("MilkedFor", milkedFor);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        digesting = tag.getInt("Digesting");
        milkedFor = tag.getInt("MilkedFor");
    }

    // --- Goals

    /** It slides away from what it's had enough of, and from roadrunners and the like before they get to it. */
    private final class FleeGoal extends Goal {
        private int nextLook;

        FleeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isFleeing() && --nextLook <= 0) {
                nextLook = 5;
                level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5.0, 2.0, 5.0),
                                entity -> entity.isAlive() && !entity.isBaby() && entity.getType().is(DesertAnimals.SNAKE_HUNTERS)).stream()
                        .min(Comparator.comparingDouble(RattlesnakeEntity.this::distanceToSqr))
                        .ifPresent(hunter -> flee(hunter.position()));
            }
            return isFleeing();
        }

        @Override
        public boolean canContinueToUse() {
            return isFleeing();
        }

        @Override
        public void start() {
            setPose(false, false);
            getNavigation().stop();
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (fleeFrom != null && getNavigation().isDone()) {
                Vec3 away = DefaultRandomPos.getPosAway(RattlesnakeEntity.this, 10, 4, fleeFrom);
                if (away != null) {
                    getNavigation().moveTo(away.x, away.y, away.z, 1.8);
                }
            }
        }
    }

    /** Someone has come too near: it coils up, faces them and rattles; and if they won't take the hint, it strikes. */
    private final class WarnGoal extends Goal {
        @Nullable
        private Player intruder;
        /** How long they've been within reach. */
        private int patience;

        WarnGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Nullable
        private Player nearest() {
            return level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(WARN_RANGE, 2.0, WARN_RANGE),
                            player -> isBotheredBy(player) && hasLineOfSight(player)).stream()
                    .min(Comparator.comparingDouble(RattlesnakeEntity.this::distanceToSqr)).orElse(null);
        }

        @Override
        public boolean canUse() {
            if (isBaby()) {
                return false;
            }
            intruder = nearest();
            return intruder != null;
        }

        /** It keeps it up till they're a step further off than when it began, or crouch. */
        @Override
        public boolean canContinueToUse() {
            return intruder != null && intruder.isAlive() && !intruder.isCrouching() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(intruder)
                    && distanceToSqr(intruder) < Mth.square(WARN_RANGE + 1.0);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            patience = 0;
            getNavigation().stop();
            setPose(true, true);
        }

        @Override
        public void stop() {
            intruder = null;
            setPose(false, false);
        }

        @Override
        public void tick() {
            if (intruder == null) {
                return;
            }
            Vec3 to = intruder.position().subtract(position());
            setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F, 12.0F));
            yHeadRot = getYRot();
            getLookControl().setLookAt(intruder, 40.0F, 40.0F);
            boolean close = distanceToSqr(intruder) < STRIKE_RANGE * STRIKE_RANGE;
            patience = close ? patience + 1 : Math.max(0, patience - 2);
            if (close && patience >= DesertAnimals.rattlesnakeWarningTime() && DesertAnimals.rattlesnakesStrike()) {
                strike(intruder);
            }
        }
    }

    /** Hungry, it slips up on a mouse and strikes. */
    private final class HuntMouseGoal extends Goal {
        @Nullable
        private MouseEntity mouse;
        private int ticks;
        private int nextLook;

        HuntMouseGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0) {
                return false;
            }
            nextLook = 10 + random.nextInt(10);
            if (isBaby() || isFull() || isInLove()) {
                return false;
            }
            mouse = level().getEntitiesOfClass(MouseEntity.class, getBoundingBox().inflate(MOUSE_SIGHT, 3.0, MOUSE_SIGHT), MouseEntity::isAlive).stream()
                    .min(Comparator.comparingDouble(RattlesnakeEntity.this::distanceToSqr)).orElse(null);
            return mouse != null;
        }

        @Override
        public boolean canContinueToUse() {
            return mouse != null && mouse.isAlive() && !isFull() && ticks < 400 && distanceToSqr(mouse) < Mth.square(MOUSE_SIGHT * 1.5);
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
            mouse = null;
            nextLook = ticks >= 400 ? 600 : 40; // one it couldn't get to it leaves be for a while
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (mouse == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            getLookControl().setLookAt(mouse, 30.0F, 30.0F);
            double away = distanceToSqr(mouse);
            if (away < 1.2 * 1.2) {
                swallow(level, mouse);
            } else if (ticks % 5 == 0) {
                getNavigation().moveTo(getNavigation().createPath(mouse, 0), away < 9.0 ? 1.9 : 1.3);
            }
            ticks++;
        }
    }

    /** Most of the time it lies coiled up, doing nothing. */
    private final class RestGoal extends Goal {
        private int ticks;

        RestGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return onGround() && random.nextInt(reducedTickDelay(200)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks > 0;
        }

        @Override
        public void start() {
            ticks = reducedTickDelay(400 + random.nextInt(800));
            getNavigation().stop();
            setPose(true, false);
        }

        @Override
        public void stop() {
            if (!isRattling()) {
                setPose(false, false);
            }
        }

        @Override
        public void tick() {
            ticks--;
        }
    }
}
