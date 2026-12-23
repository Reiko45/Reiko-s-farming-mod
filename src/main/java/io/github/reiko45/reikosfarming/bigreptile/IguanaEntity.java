package io.github.reiko45.reikosfarming.bigreptile;

import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.preserve.HerbPreserves;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/**
 * An iguana: a leaf-eater with a crest down its back, a flap under its chin and a tail it can crack like a whip. See {@link BigReptiles}.
 *
 * <ul>
 *   <li>It bobs its head and spreads its dewlap at whoever comes by, and lashes at whatever attacks it.</li>
 *   <li>Cold through and through, on a cold night or in a cold place, it goes stiff as a board. Anybody can pick it up then and carry it
 *       to a Heat Lamp or into the sun. It doesn't forget who thawed it out.</li>
 *   <li>Fed greens, an ordinary one leaves Manure behind every {@value #MEALS_TO_MANURE} meals.</li>
 *   <li>Marine iguanas live on warm shores, dive for seaweed, and come out chilled and full of salt: they lie in the sun till they're
 *       warm, and sneeze it out.</li>
 * </ul>
 */
public class IguanaEntity extends BigReptileEntity {
    public static final int MARINE = 3;
    public static final int MEALS_TO_MANURE = 3;
    public static final float WHIP = 2.0F;
    /** How long a dive for seaweed takes at the most, and how long it grazes down there, in ticks. */
    public static final int DIVE_TIME = 600;
    public static final int GRAZE_TIME = 60;
    public static final int SEAWEED_SEARCH = 14;

    private static final List<String> COATS = List.of("green", "blue", "red", "marine");
    private static final EntityDataAccessor<Boolean> DATA_STIFF = SynchedEntityData.defineId(IguanaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final byte WHIP_EVENT = 61;
    private static final byte DISPLAY_EVENT = 62;
    private static final byte SNEEZE_EVENT = 63;
    private static final int DISPLAY_TIME = 60;

    private int meals;
    private boolean diving;
    /** Ticks till it sneezes, or 0 if it has nothing to sneeze. */
    private int sneezeIn;
    private int nextDisplay = 100;
    /** Who picked it up, stiff. */
    @Nullable
    private UUID rescuer;
    /** Client side: how many ticks it's been since it lashed out and since it sneezed, and how long it goes on showing off. */
    private int whippedAgo = 100;
    private int sneezedAgo = 100;
    private int displaying;
    private float dewlap;
    private float dewlapO;

    public IguanaEntity(EntityType<? extends IguanaEntity> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 4.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this) {
            @Override
            public boolean canUse() {
                return !diving && super.canUse();
            }
        });
        goalSelector.addGoal(1, new PanicGoal(this, 1.6));
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new LayEggsGoal());
        goalSelector.addGoal(4, new KeepAwayGoal(1.1, 1.6));
        goalSelector.addGoal(5, new TemptGoal(this, 1.1, stack -> stack.is(food()), false));
        goalSelector.addGoal(6, new DiveGoal());
        goalSelector.addGoal(7, new BaskGoal());
        goalSelector.addGoal(8, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(9, new LieAboutGoal());
        goalSelector.addGoal(10, new WaterAvoidingRandomStrollGoal(this, 1.0));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STIFF, false);
    }

    @Override
    public List<String> coatNames() {
        return COATS;
    }

    /** Marine ones on their shores; elsewhere mostly green, with a few blue and red. */
    @Override
    protected int wildCoat(ServerLevelAccessor level, RandomSource random) {
        if (level.getBiome(blockPosition()).is(BigReptiles.MARINE_IGUANAS_SPAWN_IN)) {
            return MARINE;
        }
        int roll = random.nextInt(10);
        return roll < 6 ? 0 : roll < 8 ? 1 : 2;
    }

    /** Whether it's a marine iguana. Works on the client too. */
    public boolean isMarine() {
        return getCoat() == MARINE;
    }

    @Override
    public TagKey<Item> food() {
        return BigReptiles.IGUANA_FOOD;
    }

    @Override
    protected int clutchSize() {
        return 4;
    }

    @Override
    protected boolean canBeCarried() {
        return true;
    }

    @Override
    protected void fed() {
        if (!isMarine() && !isBaby() && ++meals >= MEALS_TO_MANURE) {
            meals = 0;
            spawnAtLocation(Composting.MANURE.get());
        }
    }

    // --- Going stiff with cold

    /** Whether it's stiff with cold. Works on the client too. */
    public boolean isStiff() {
        return entityData.get(DATA_STIFF);
    }

    public void setStiff(boolean stiff) {
        entityData.set(DATA_STIFF, stiff);
        if (stiff) {
            setResting(false);
            getNavigation().stop();
        }
    }

    /** Whether it's cold enough here to stiffen it: a cold place, or a night or a storm out in the open. */
    private boolean isChilly(ServerLevel level) {
        BlockPos pos = blockPosition();
        return level.getBiome(pos).value().coldEnoughToSnow(pos) || level.canSeeSky(pos) && (level.isNight() || level.isRainingAt(pos));
    }

    @Override
    protected void warmthTold(ServerLevel level) {
        super.warmthTold(level);
        if (isStiff() ? isWarm() || !BigReptiles.iguanasStiffen() : !isWarm() && !isInWarmth() && !isInWater() && BigReptiles.iguanasStiffen() && isChilly(level)) {
            setStiff(!isStiff());
            if (!isStiff()) {
                thawed(level);
            }
        }
        if (isStiff() && level.getBiome(blockPosition()).value().coldEnoughToSnow(blockPosition())) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.3, getZ(), 1, 0.2, 0.1, 0.2, 0.0);
        }
    }

    /** It can move again, and knows who to thank for it. */
    private void thawed(ServerLevel level) {
        playSound(BigReptiles.IGUANA_HUFF.get(), 0.8F, getVoicePitch());
        Player friend = rescuer == null ? null : level.getPlayerByUUID(rescuer);
        rescuer = null;
        if (friend != null && !isTrusting()) {
            winTrust(friend);
        }
    }

    @Override
    protected boolean isImmobile() {
        return isStiff() || super.isImmobile();
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (isStiff()) {
            if (hand == InteractionHand.MAIN_HAND && player.getItemInHand(hand).isEmpty() && player.isSecondaryUseActive() && !isPassenger()) {
                if (!level().isClientSide() && climbOnto(player)) {
                    rescuer = player.getUUID();
                }
                return InteractionResult.sidedSuccess(level().isClientSide());
            }
            if (!level().isClientSide()) {
                player.displayClientMessage(Component.translatable("entity.reikosfarming.iguana.stiff"), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    // --- Its tail

    /** Hit from close by, it cracks its tail at whoever did it. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && isAlive() && !level().isClientSide() && !isStiff() && !isBaby() && source.getEntity() instanceof LivingEntity attacker
                && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(attacker) && distanceToSqr(attacker) < 9.0) {
            whip(attacker);
        }
        return hurt;
    }

    public void whip(LivingEntity target) {
        level().broadcastEntityEvent(this, WHIP_EVENT);
        playSound(BigReptiles.IGUANA_WHIP.get(), 1.0F, getVoicePitch());
        if (target.hurt(damageSources().mobAttack(this), WHIP)) {
            target.knockback(0.8, getX() - target.getX(), getZ() - target.getZ());
        }
    }

    // --- Diving

    /** Whether it's down after seaweed. */
    public boolean isDiving() {
        return diving;
    }

    /** It has been down in the sea: chilled, and with salt up its nose. */
    public void comeUp() {
        diving = false;
        warmFor(0);
        sneezeIn = 200 + random.nextInt(300);
    }

    public void setSneezeIn(int ticks) {
        sneezeIn = ticks;
    }

    private void sneeze(ServerLevel level) {
        level.broadcastEntityEvent(this, SNEEZE_EVENT);
        playSound(BigReptiles.IGUANA_SNEEZE.get(), 1.0F, getVoicePitch());
        if (random.nextDouble() < BigReptiles.iguanaSaltChance()) {
            spawnAtLocation(new ItemStack(HerbPreserves.SALT.get()));
        }
    }

    /** Any iguana can hold its breath for a good while. (Asked before it has a coat, so it can't go by which kind it is.) */
    @Override
    public int getMaxAirSupply() {
        return 2400;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (sneezeIn > 0 && !isInWater() && --sneezeIn == 0 && level() instanceof ServerLevel level) {
            sneeze(level);
        }
        if (--nextDisplay <= 0) {
            nextDisplay = 60;
            if (!isBaby() && !isInWater() && !isPassenger() && random.nextInt(3) == 0 && hasOnlookers()) {
                level().broadcastEntityEvent(this, DISPLAY_EVENT);
                nextDisplay = 300 + random.nextInt(400);
            }
        }
    }

    /** Whether there's anybody about to show off to. */
    private boolean hasOnlookers() {
        return !level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(7.0, 3.0, 7.0),
                entity -> entity != this && (entity instanceof Player || entity instanceof IguanaEntity)).isEmpty();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            whippedAgo++;
            if (sneezedAgo++ == 3) {
                Vec3 nose = position().add(Vec3.directionFromRotation(0.0F, yHeadRot).scale(0.6)).add(0.0, 0.35, 0.0);
                Vec3 out = Vec3.directionFromRotation(10.0F, yHeadRot).scale(0.15);
                for (int i = 0; i < 6; i++) {
                    level().addParticle(ParticleTypes.CLOUD, nose.x, nose.y, nose.z, out.x + random.nextGaussian() * 0.03, 0.02, out.z + random.nextGaussian() * 0.03);
                }
            }
            displaying = Math.max(0, displaying - 1);
            dewlapO = dewlap;
            dewlap = Mth.approach(dewlap, displaying > 0 ? 1.0F : 0.0F, 0.15F);
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        switch (id) {
            case WHIP_EVENT -> whippedAgo = 0;
            case DISPLAY_EVENT -> displaying = DISPLAY_TIME;
            case SNEEZE_EVENT -> sneezedAgo = 0;
            default -> super.handleEntityEvent(id);
        }
    }

    /** Client side: how far round its tail has swung, 0 to 1 and back. */
    public float getWhip(float partialTick) {
        float time = (whippedAgo + partialTick) / 8.0F;
        return time < 1.0F ? Mth.sin(time * Mth.PI) : 0.0F;
    }

    /** Client side: how far through a sneeze it is, 0 to 1 and back. */
    public float getSneeze(float partialTick) {
        float time = (sneezedAgo + partialTick) / 9.0F;
        return time < 1.0F ? Mth.sin(time * Mth.PI) : 0.0F;
    }

    /** Client side: how far its dewlap's spread, 0 to 1. */
    public float getDewlap(float partialTick) {
        return Mth.lerp(partialTick, dewlapO, dewlap);
    }

    // --- Sounds

    /** Iguanas have no voice: they only huff as they thaw out, and sneeze. */
    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return BigReptiles.IGUANA_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return BigReptiles.IGUANA_HURT.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.5F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.06F, 1.4F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Stiff", isStiff());
        tag.putInt("Meals", meals);
        tag.putInt("SneezeIn", sneezeIn);
        if (rescuer != null) {
            tag.putUUID("Rescuer", rescuer);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(DATA_STIFF, tag.getBoolean("Stiff"));
        meals = tag.getInt("Meals");
        sneezeIn = tag.getInt("SneezeIn");
        rescuer = tag.hasUUID("Rescuer") ? tag.getUUID("Rescuer") : null;
    }

    // --- Goals

    /** Warm, on a fine day, a marine iguana swims out over some seaweed, dives to it, grazes, and comes up again. */
    private final class DiveGoal extends Goal {
        @Nullable
        private BlockPos weed;
        /** The top of the water over it. */
        private int surface;
        private int ticks;
        private int grazed;
        private int cooldown = 100;
        private boolean done;

        DiveGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); // it floats on the way out: only once it's diving does that stop
        }

        @Override
        public boolean canUse() {
            if (!isMarine() || isBaby() || --cooldown > 0) {
                return false;
            }
            cooldown = 40;
            if (!isWarm() || isPassenger() || isLeashed() || isInLove() || isCarryingEggs() || !level().isDay() || random.nextInt(5) != 0) {
                return false;
            }
            weed = findSeaweed();
            return weed != null;
        }

        @Nullable
        private BlockPos findSeaweed() {
            BlockPos from = blockPosition();
            for (BlockPos pos : BlockPos.withinManhattan(from, SEAWEED_SEARCH, 8, SEAWEED_SEARCH)) {
                if (pos.getY() < from.getY() && level().getBlockState(pos).is(BigReptiles.SEAWEED)) {
                    BlockPos.MutableBlockPos up = pos.mutable().move(0, 1, 0);
                    while (level().getFluidState(up).is(net.minecraft.tags.FluidTags.WATER) && up.getY() < pos.getY() + 12) {
                        up.move(0, 1, 0);
                    }
                    if (level().getBlockState(up).isAir()) {
                        surface = up.getY() - 1;
                        return pos.immutable();
                    }
                }
            }
            return null;
        }

        @Override
        public boolean canContinueToUse() {
            return weed != null && !done && ticks < DIVE_TIME && !isPassenger();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            grazed = 0;
            done = false;
        }

        @Override
        public void stop() {
            if (diving) {
                comeUp();
            }
            weed = null;
            cooldown = 2400 + random.nextInt(2400);
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (weed == null || done) {
                return;
            }
            ticks++;
            Vec3 at = Vec3.atCenterOf(weed);
            double off = Mth.square(getX() - at.x) + Mth.square(getZ() - at.z);
            if (!diving) {
                if (off < 2.2 * 2.2 && isInWater()) {
                    getNavigation().stop();
                    diving = true;
                } else if (ticks % 10 == 1) {
                    getNavigation().moveTo(getNavigation().createPath(new BlockPos(weed.getX(), surface, weed.getZ()), 0), 1.2);
                }
                return;
            }
            if (grazed < GRAZE_TIME) {
                Vec3 to = at.add(0.0, 0.1, 0.0).subtract(position());
                boolean there = to.lengthSqr() < 1.0;
                swim(there ? to.scale(0.1) : to.normalize().scale(0.13));
                getLookControl().setLookAt(at);
                if (there && ++grazed % 12 == 0 && level() instanceof ServerLevel level) {
                    BlockState state = level.getBlockState(weed);
                    if (!state.isAir()) {
                        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, at.y, at.z, 4, 0.2, 0.2, 0.2, 0.0);
                    }
                    playSound(SoundEvents.GENERIC_EAT, 0.4F, 0.8F);
                }
                return;
            }
            if (isUnderWater()) {
                swim(new Vec3(0.0, 0.14, 0.0));
            } else {
                heal(2.0F);
                done = true;
            }
        }

        private void swim(Vec3 motion) {
            setDeltaMovement(getDeltaMovement().scale(0.6).add(motion.scale(0.4)));
            if (motion.horizontalDistanceSqr() > 1.0E-4) {
                setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(motion.z, motion.x) * Mth.RAD_TO_DEG) - 90.0F, 8.0F));
            }
        }
    }
}
