package io.github.reiko45.reikosfarming.muskox;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.shearing.Shearing;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.ArrayList;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A musk ox: low and broad, its skirt of long, dark guard hair hanging almost to the ground, a pale saddle over its back, pale
 * stockings on its short legs, and a heavy boss of horn over its brow, its horns sweeping down past its cheeks and hooking up
 * at the tips. Under the guard hair it grows qiviut. It breeds on wheat and barley.
 *
 * <ul>
 *   <li>Its qiviut ({@link #comb}): a Qiviut Comb combs one to three Qiviut out of a grown musk ox (more from a happy one). It
 *       grows back ({@link #growCoat}) in {@code muskOxQiviutRegrowTime} where it's mild, twice as fast where it snows, and not at
 *       all where it's hot; and a musk ox in full coat somewhere mild or hot sheds a tuft of it now and then ({@link #shed}).</li>
 *   <li>Its herd stands together ({@link #alarm}): hurt one, or let a wolf or polar bear (the {@code musk_ox_predators} tag)
 *       within {@value #PREDATOR_RANGE} blocks, and every musk ox within {@value #HERD_RANGE} rings up: the calves in the
 *       middle, the grown ones round them, facing out ({@link #ringSpot}), butting whatever comes within reach. They calm down
 *       {@value #CALM_TIME} ticks after the last alarm, or once the threat's gone.</li>
 * </ul>
 */
public class MuskOxEntity extends Animal {
    private static final EntityDataAccessor<Boolean> DATA_COMBED = SynchedEntityData.defineId(MuskOxEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_RINGED = SynchedEntityData.defineId(MuskOxEntity.class, EntityDataSerializers.BOOLEAN);
    /** The least qiviut a musk ox gives (before animal care adds to it), and how much more it may give. */
    public static final int MIN_QIVIUT = 1;
    public static final int EXTRA_QIVIUT = 2;
    /** How far round a musk ox its herd is, for ringing up. */
    public static final double HERD_RANGE = 12.0;
    /** How near a wolf or polar bear makes the herd ring up. */
    public static final double PREDATOR_RANGE = 10.0;
    /** How long the herd stays in its ring after the last alarm, in ticks. */
    public static final int CALM_TIME = 400;
    /** How far past its own front (and the threat's side) a musk ox in the ring reaches to butt, in blocks. */
    public static final double BUTT_REACH = 1.0;
    /** Ticks between butts. */
    public static final int BUTT_COOLDOWN = 30;
    /** The least room the ring leaves round its middle, and how much of its edge each grown musk ox takes, in blocks. */
    public static final double MIN_RING = 1.9;
    public static final double RING_ROOM = 1.6;
    /** One in this many seconds, a musk ox in full coat sheds a tuft of qiviut where it's mild, and where it's hot. */
    public static final int SHED_CHANCE_MILD = 1200;
    public static final int SHED_CHANCE_HOT = 240;
    /** How much deeper a musk ox's voice is than a cow's. */
    private static final float VOICE = 0.55F;

    /** How far its combed qiviut has grown back, in ticks of mild weather. */
    private int qiviutGrowth;
    /** What the herd is ringed up against, on the server, or null. */
    @Nullable
    private LivingEntity threat;
    /** When it calms down, as a game time. */
    private long calmAt;
    private int buttCooldown;

    public MuskOxEntity(EntityType<? extends MuskOxEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 32.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ARMOR, 3.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.7)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.2)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new RingUpGoal());
        goalSelector.addGoal(2, new PanicGoal(this, 1.5) {
            @Override
            protected boolean shouldPanic() {
                return super.shouldPanic() && !isRingedUp();
            }
        });
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new TemptGoal(this, 1.1, stack -> stack.is(MuskOxen.FOOD), false));
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COMBED, false);
        builder.define(DATA_RINGED, false);
    }

    /** On grass or snow, wherever it's light enough. */
    public static boolean checkMuskOxSpawnRules(EntityType<? extends Animal> type, ServerLevelAccessor level, MobSpawnType reason,
            BlockPos pos, RandomSource random) {
        return level.getBlockState(pos.below()).is(MuskOxen.SPAWNS_ON) && isBrightEnoughToSpawn(level, pos);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(MuskOxen.FOOD);
    }

    /** Its coat keeps out the cold of powder snow. */
    @Override
    public boolean canFreeze() {
        return false;
    }

    // --- Its qiviut

    /** Whether its qiviut has been combed out (or shed) and hasn't grown back. Works on the client too. */
    public boolean isCombed() {
        return entityData.get(DATA_COMBED);
    }

    /** Whether it can be combed now: grown, healthy and with its qiviut grown in. */
    public boolean readyForCombing() {
        return isAlive() && !isBaby() && !isCombed() && !AnimalCare.isSick(this);
    }

    /** How far its qiviut has grown back, out of {@code muskOxQiviutRegrowTime}. */
    public int qiviutGrowth() {
        return qiviutGrowth;
    }

    /** Gives it its qiviut back. */
    public void regrowQiviut() {
        entityData.set(DATA_COMBED, false);
        qiviutGrowth = 0;
    }

    private void loseQiviut() {
        entityData.set(DATA_COMBED, true);
        qiviutGrowth = 0;
    }

    /** Ticks until its combed qiviut is back if the air stays mild, or 0 if it has it. */
    public int ticksUntilQiviut() {
        return isCombed() ? Math.max(0, MuskOxen.qiviutRegrowTime() - qiviutGrowth) : 0;
    }

    /**
     * Combs its qiviut out, for {@code player} (or nobody): one to three Qiviut, more from a happy musk ox. Returns what came out,
     * or an empty stack (changing nothing) on the client or if it can't be combed.
     */
    public ItemStack comb(@Nullable Player player) {
        if (level().isClientSide() || !readyForCombing()) {
            return ItemStack.EMPTY;
        }
        int count = MIN_QIVIUT + random.nextInt(EXTRA_QIVIUT + 1) + AnimalCare.extraWool(this);
        ItemStack qiviut = new ItemStack(MuskOxen.QIVIUT.get(), count);
        loseQiviut();
        level().playSound(null, this, SoundEvents.BRUSH_GENERIC, player == null ? SoundSource.NEUTRAL : SoundSource.PLAYERS, 1.0F, 0.8F);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + getBbHeight() * 0.7, getZ(), 10, 0.5, 0.3, 0.5, 0.0);
        }
        FarmLedger.recordGoods(this, player, qiviut);
        return qiviut;
    }

    /**
     * A second of its coat's year where the air is as {@code climate}: combed qiviut grows back a second's worth where it's mild,
     * two where it snows, none where it's hot; qiviut grown in sheds now and then where it's mild, more often where it's hot.
     * Returns the qiviut shed, or an empty stack.
     */
    public ItemStack growCoat(Yaks.Climate climate) {
        if (isBaby()) {
            return ItemStack.EMPTY;
        }
        if (isCombed()) {
            qiviutGrowth += switch (climate) {
                case COLD -> 40;
                case MILD -> 20;
                case HOT -> 0;
            };
            if (qiviutGrowth >= MuskOxen.qiviutRegrowTime()) {
                regrowQiviut();
            }
            return ItemStack.EMPTY;
        }
        return switch (climate) {
            case COLD -> ItemStack.EMPTY;
            case MILD -> random.nextInt(SHED_CHANCE_MILD) == 0 ? shed() : ItemStack.EMPTY;
            case HOT -> random.nextInt(SHED_CHANCE_HOT) == 0 ? shed() : ItemStack.EMPTY;
        };
    }

    /** Sheds its qiviut: a tuft falls to the ground. Returns what fell, or an empty stack. */
    public ItemStack shed() {
        if (level().isClientSide() || isBaby() || isCombed()) {
            return ItemStack.EMPTY;
        }
        ItemStack tuft = new ItemStack(MuskOxen.QIVIUT.get());
        loseQiviut();
        spawnAtLocation(tuft.copy(), 0.5F);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + getBbHeight() * 0.7, getZ(), 8, 0.5, 0.3, 0.5, 0.0);
        }
        return tuft;
    }

    // --- Right-clicking

    /** Shears would only cut its guard hair: they say to use a comb. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (Shearing.isShears(player.getItemInHand(hand)) && !isBaby()) {
            if (!level().isClientSide()) {
                player.displayClientMessage(Component.translatable("entity.reikosfarming.musk_ox.use_a_comb"), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    /** Why it can't be combed now, for {@code player}'s comb: too young, poorly, too hot, or combed already. */
    public Component whyNotCombed() {
        if (isBaby()) {
            return Component.translatable("entity.reikosfarming.musk_ox.too_young", getDisplayName());
        } else if (AnimalCare.isSick(this)) {
            return Component.translatable("care.reikosfarming.no_fiber", getDisplayName());
        } else if (Yaks.climate(level(), blockPosition()) == Yaks.Climate.HOT) {
            return Component.translatable("entity.reikosfarming.musk_ox.too_hot", getDisplayName());
        }
        String wait = StringUtil.formatTickDuration(ticksUntilQiviut(), level().tickRateManager().tickrate());
        return Component.translatable("entity.reikosfarming.musk_ox.combed", wait);
    }

    // --- Ringing up

    /** Whether the herd is ringed up round its calves. Works on the client too. */
    public boolean isRingedUp() {
        return level().isClientSide() ? entityData.get(DATA_RINGED) : threat != null;
    }

    /** What it's ringed up against, on the server, or null. */
    @Nullable
    public LivingEntity threat() {
        return threat;
    }

    /** Rings up the herd round it (itself too) against {@code danger}, if musk oxen ring up ({@code muskOxRing}). */
    public void alarm(LivingEntity danger) {
        if (level().isClientSide() || !MuskOxen.rings()) {
            return;
        }
        for (MuskOxEntity ox : level().getEntitiesOfClass(MuskOxEntity.class, getBoundingBox().inflate(HERD_RANGE), Entity::isAlive)) {
            ox.ringUp(danger);
        }
    }

    private void ringUp(LivingEntity danger) {
        threat = danger;
        calmAt = level().getGameTime() + CALM_TIME;
        entityData.set(DATA_RINGED, true);
    }

    /** Lets go of its ring: the danger's past. */
    public void calmDown() {
        threat = null;
        entityData.set(DATA_RINGED, false);
    }

    /** Whether {@code entity} is a danger that rings the herd up on sight: a wild wolf or a polar bear, say. */
    public static boolean isPredator(Entity entity) {
        return entity.isAlive() && entity.getType().is(MuskOxen.PREDATORS) && !(entity instanceof TamableAnimal pet && pet.isTame());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide() && source.getEntity() instanceof LivingEntity attacker && !(attacker instanceof MuskOxEntity)) {
            alarm(attacker);
        }
        return hurt;
    }

    /** A butt with the boss of its horns, that throws its target back. */
    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            playSound(SoundEvents.GOAT_RAM_IMPACT, 1.0F, 0.7F);
        }
        return hit;
    }

    /** The others ringed up with it, itself among them, alive and within {@value #HERD_RANGE} blocks. */
    public List<MuskOxEntity> ring() {
        return level().getEntitiesOfClass(MuskOxEntity.class, getBoundingBox().inflate(HERD_RANGE), ox -> ox.isAlive() && ox.isRingedUp());
    }

    /** The middle of its ring: where its calves are, or, with none, the middle of the grown ones. */
    public static Vec3 ringMiddle(List<MuskOxEntity> ring) {
        List<MuskOxEntity> calves = ring.stream().filter(MuskOxEntity::isBaby).toList();
        List<MuskOxEntity> around = calves.isEmpty() ? ring : calves;
        double x = 0.0;
        double y = 0.0;
        double z = 0.0;
        for (MuskOxEntity ox : around) {
            x += ox.getX();
            y += ox.getY();
            z += ox.getZ();
        }
        return new Vec3(x / around.size(), y / around.size(), z / around.size());
    }

    /** How far from the middle the grown ones of {@code ring} stand. */
    public static double ringRadius(List<MuskOxEntity> ring) {
        long grown = ring.stream().filter(ox -> !ox.isBaby()).count();
        return Math.max(MIN_RING, grown * RING_ROOM / Mth.TWO_PI);
    }

    /**
     * Where it stands in its ring: a calf in the middle; a grown one on the ring round it, the grown ones evenly spaced in the
     * order they stand round the middle. A lone grown one with no calves stands where it is.
     */
    public Vec3 ringSpot() {
        List<MuskOxEntity> ring = ring();
        if (!ring.contains(this)) {
            ring = new ArrayList<>(ring);
            ring.add(this);
        }
        Vec3 middle = ringMiddle(ring);
        if (isBaby()) {
            return middle;
        }
        List<MuskOxEntity> grown = new ArrayList<>(ring.stream().filter(ox -> !ox.isBaby()).toList());
        if (grown.size() == 1 && grown.size() == ring.size()) {
            return position(); // alone, with no calves to stand round: it stands its ground
        }
        grown.sort(Comparator.comparingDouble(ox -> Mth.atan2(ox.getZ() - middle.z, ox.getX() - middle.x)));
        double first = Mth.atan2(grown.get(0).getZ() - middle.z, grown.get(0).getX() - middle.x);
        double angle = first + grown.indexOf(this) * Mth.TWO_PI / grown.size();
        double radius = ringRadius(ring);
        return new Vec3(middle.x + Math.cos(angle) * radius, getY(), middle.z + Math.sin(angle) * radius);
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        if (threat != null) {
            keepWatch();
        } else if ((tickCount + getId()) % 10 == 0 && MuskOxen.rings()) {
            lookForPredators();
        }
        if (threat != null && !isBaby()) {
            butt();
        }
        if (tickCount % 20 == 0) {
            growCoat(Yaks.climate(level(), blockPosition()));
        }
    }

    /** Stays ringed up while the danger's about; calms down once it's gone, or a while after the last alarm. */
    private void keepWatch() {
        LivingEntity danger = threat;
        if (!MuskOxen.rings() || danger == null || !danger.isAlive() || danger.level() != level() || distanceToSqr(danger) > 24.0 * 24.0) {
            calmDown();
            return;
        }
        if (isPredator(danger) && distanceToSqr(danger) <= PREDATOR_RANGE * PREDATOR_RANGE) {
            calmAt = level().getGameTime() + CALM_TIME; // the wolf's still lurking
        } else if (level().getGameTime() >= calmAt) {
            calmDown();
        }
    }

    private void lookForPredators() {
        List<LivingEntity> near = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(PREDATOR_RANGE),
                MuskOxEntity::isPredator);
        near.stream().min(Comparator.comparingDouble(this::distanceToSqr)).ifPresent(this::alarm);
    }

    /** A grown one in the ring butts the danger once it's come within reach. */
    private void butt() {
        if (buttCooldown > 0) {
            buttCooldown--;
            return;
        }
        LivingEntity danger = threat;
        if (danger == null) {
            return;
        }
        double reach = getBbWidth() / 2.0 + danger.getBbWidth() / 2.0 + BUTT_REACH;
        double dx = danger.getX() - getX();
        double dz = danger.getZ() - getZ();
        if (dx * dx + dz * dz <= reach * reach && Math.abs(danger.getY() - getY()) < 2.0 && hasLineOfSight(danger)) {
            swing(InteractionHand.MAIN_HAND);
            doHurtTarget(danger);
            buttCooldown = BUTT_COOLDOWN;
        }
    }

    // --- Sounds: a cow's, deep and gruff

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.COW_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.COW_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.COW_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.COW_STEP, 0.2F, 0.75F);
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * VOICE;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    // --- Being born

    @Nullable
    @Override
    public MuskOxEntity getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return MuskOxen.ENTITY.get().create(level);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Combed", isCombed());
        tag.putInt("QiviutGrowth", qiviutGrowth);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(DATA_COMBED, tag.getBoolean("Combed"));
        qiviutGrowth = tag.getInt("QiviutGrowth");
    }

    // --- Goals

    /**
     * Ringed up: a calf goes to the middle; a grown one takes its place on the ring and stands there facing out, looking at the
     * danger if it's in front of it.
     */
    private final class RingUpGoal extends Goal {
        /** Within this of its spot, it stands. */
        private static final double CLOSE_ENOUGH = 0.6;
        /** Within this of its spot, it steps straight there instead of finding a path. */
        private static final double STEP_IN = 2.0;
        @Nullable
        private Vec3 spot;
        private int replan;

        RingUpGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return isRingedUp() && !isLeashed() && !isPassenger();
        }

        @Override
        public void start() {
            replan = 0;
        }

        @Override
        public void stop() {
            spot = null;
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (--replan <= 0 || spot == null) {
                spot = ringSpot();
                replan = 10;
            }
            double dx = spot.x - getX();
            double dz = spot.z - getZ();
            double away = dx * dx + dz * dz;
            if (away > CLOSE_ENOUGH * CLOSE_ENOUGH) {
                if (away > STEP_IN * STEP_IN) {
                    if (replan == 10 || getNavigation().isDone()) {
                        getNavigation().moveTo(spot.x, spot.y, spot.z, 1.3);
                    }
                } else {
                    // Close by: it shuffles straight to the very spot (a path would only reach the middle of its block).
                    getNavigation().stop();
                    getMoveControl().setWantedPosition(spot.x, spot.y, spot.z, 0.8);
                }
                return;
            }
            getNavigation().stop();
            if (isBaby()) {
                return;
            }
            // In its place: it turns its back to the middle and faces out, horns down (alone, it faces the danger).
            Vec3 middle = ringMiddle(ring());
            LivingEntity facing = threat;
            float out = middle.distanceToSqr(getX(), middle.y, getZ()) < 0.25 && facing != null ? yawTo(facing)
                    : (float) (Mth.atan2(getZ() - middle.z, getX() - middle.x) * Mth.RAD_TO_DEG) - 90.0F;
            setYRot(Mth.approachDegrees(getYRot(), out, 15.0F));
            yBodyRot = getYRot();
            LivingEntity danger = threat;
            if (danger != null && Math.abs(Mth.wrapDegrees(yawTo(danger) - out)) < 70.0F) {
                getLookControl().setLookAt(danger, 30.0F, 30.0F);
            } else {
                Vec3 ahead = position().add(Vec3.directionFromRotation(0.0F, out).scale(4.0));
                getLookControl().setLookAt(ahead.x, getEyeY(), ahead.z);
            }
        }

        private float yawTo(Entity entity) {
            return (float) (Mth.atan2(entity.getZ() - getZ(), entity.getX() - getX()) * Mth.RAD_TO_DEG) - 90.0F;
        }
    }
}
