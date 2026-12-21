package io.github.reiko45.reikosfarming.ratite;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.gamefence.FenceLeapGoal;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/**
 * A rhea: a grey-brown bird of the grasslands, smaller than an emu, with a long pale neck, a bare thigh and three toes. See
 * {@link Rheas}.
 *
 * <ul>
 *   <li>It comes in three looks ({@link Variant}): the greater rhea, grey-brown, or (now and then) white; and the smaller Darwin's
 *       rhea, spotted with white, from the cold hills.</li>
 *   <li>A hen gives her egg to a cock near her ({@value #COCK_REACH} blocks) to sit on, if he has room; he sits down on the clutch
 *       ({@link #isBrooding}) and stays put, and after {@code rheaBroodTime} ticks the eggs all hatch round him at once. A sick
 *       cock's eggs wait. He hisses and pecks at anyone within {@value #GUARD_REACH} blocks of him, and at whoever hurts him;
 *       right-click him with an empty hand to take an egg out from under him. If he dies his eggs are left behind.</li>
 *   <li>Startled, it runs off in sharp zigzags ({@link ZigzagPanicGoal}).</li>
 * </ul>
 */
public class RheaEntity extends RatiteEntity {
    /** How far a hen looks for a cock to give her egg to, in blocks. */
    public static final double COCK_REACH = 12.0;
    /** How close someone can come to a brooding cock before he pecks at them, in blocks. */
    public static final double GUARD_REACH = 2.5;
    /** Ticks between a brooding cock's pecks. */
    public static final int PECK_COOLDOWN = 30;
    /** How much smaller a Darwin's rhea is drawn than a greater rhea. */
    public static final float DARWINS_SCALE = 0.85F;

    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(RheaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_BROODING = SynchedEntityData.defineId(RheaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDimensions CHICK_DIMENSIONS = EntityDimensions.scalable(0.4F, 0.65F).withEyeHeight(0.55F);
    private static final long NEVER = Long.MIN_VALUE;

    /** A rhea's look. */
    public enum Variant {
        /** The greater rhea: grey-brown, with a dark crown and a black base to its neck. */
        GREY("grey"),
        /** A white greater rhea, with blue eyes. */
        WHITE("white"),
        /** The smaller Darwin's rhea, brown spotted with white. */
        DARWINS("darwins");

        private final String name;

        Variant(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        public static Variant byId(int id) {
            Variant[] variants = values();
            return id >= 0 && id < variants.length ? variants[id] : GREY;
        }

        static Variant byName(String name) {
            for (Variant variant : values()) {
                if (variant.name.equals(name)) {
                    return variant;
                }
            }
            return GREY;
        }

        /** A wild rhea's look where it was born: Darwin's in the cold hills, else a greater rhea, one in twenty of them white. */
        public static Variant wild(RandomSource random, boolean cold) {
            return cold ? DARWINS : random.nextInt(20) == 0 ? WHITE : GREY;
        }
    }

    /** How many eggs a cock is sitting on. */
    private int clutch;
    /** Ticks until his clutch hatches. */
    private int broodTime;
    private long lastPeck = NEVER;

    public RheaEntity(EntityType<? extends RheaEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 2.0)
                .add(Attributes.FOLLOW_RANGE, 20.0)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new BroodGoal());
        goalSelector.addGoal(2, new FenceLeapGoal(this, this::fenceLeaper, () -> null));
        goalSelector.addGoal(3, new ZigzagPanicGoal(this, 1.9));
        goalSelector.addGoal(4, new BreedGoal(this, 1.0));
        goalSelector.addGoal(5, new TemptGoal(this, 1.15, stack -> stack.is(Ratites.FOOD), false));
        goalSelector.addGoal(6, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, Variant.GREY.ordinal());
        builder.define(DATA_BROODING, false);
    }

    public Variant getVariant() {
        return Variant.byId(entityData.get(DATA_VARIANT));
    }

    public void setVariant(Variant variant) {
        entityData.set(DATA_VARIANT, variant.ordinal());
    }

    // ---- brooding

    /** Whether he's sitting on a clutch of eggs (synced, for his pose). */
    public boolean isBrooding() {
        return entityData.get(DATA_BROODING);
    }

    @Override
    public boolean isSittingDown() {
        return isBrooding();
    }

    /** How many eggs he's sitting on. */
    public int clutch() {
        return clutch;
    }

    /** Ticks until his clutch hatches. */
    public int broodTime() {
        return broodTime;
    }

    /** For game tests: how long until his clutch hatches. */
    public void setBroodTime(int ticks) {
        broodTime = ticks;
    }

    /** Whether he'd take a hen's egg to sit on: he's a grown, healthy cock with room under him. */
    public boolean canTakeAnEgg() {
        return isAlive() && !isHen() && !isBaby() && !AnimalCare.isSick(this) && !isInWater() && clutch < Rheas.clutchSize();
    }

    /** He takes a hen's egg under him (sitting down, if it's his first). Returns false if he can't. */
    public boolean acceptEgg() {
        if (!canTakeAnEgg()) {
            return false;
        }
        if (clutch == 0) {
            broodTime = Rheas.broodTime();
        }
        clutch++;
        updateBrooding();
        getNavigation().stop();
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.5, getZ(), 3, 0.3, 0.2, 0.3, 0.0);
        }
        gameEvent(GameEvent.BLOCK_PLACE);
        return true;
    }

    /** One egg taken out from under him, or nothing if he has none. */
    public ItemStack takeEgg() {
        if (clutch <= 0) {
            return ItemStack.EMPTY;
        }
        clutch--;
        if (clutch == 0) {
            broodTime = 0;
        }
        updateBrooding();
        return new ItemStack(Rheas.RHEA_EGG.get());
    }

    /** His clutch hatches: a chick for every egg, round him, taking after him. Returns the chicks. */
    public List<RheaEntity> hatch() {
        List<RheaEntity> chicks = new ArrayList<>();
        if (!(level() instanceof ServerLevel level)) {
            return chicks;
        }
        for (int i = 0; i < clutch; i++) {
            RheaEntity chick = Rheas.RHEA.get().create(level);
            if (chick == null) {
                continue;
            }
            chick.setBaby(true);
            chick.setHen(random.nextBoolean());
            chick.setVariant(chickVariant(getVariant()));
            float angle = random.nextFloat() * Mth.TWO_PI;
            chick.moveTo(getX() + Mth.cos(angle) * 0.6, getY(), getZ() + Mth.sin(angle) * 0.6, random.nextFloat() * 360.0F, 0.0F);
            level.addFreshEntity(chick);
            chicks.add(chick);
        }
        if (!chicks.isEmpty()) {
            playSound(SoundEvents.TURTLE_EGG_HATCH, 0.8F, 1.3F);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.4, getZ(), 6, 0.5, 0.2, 0.5, 0.0);
        }
        clutch = 0;
        broodTime = 0;
        updateBrooding();
        return chicks;
    }

    private void updateBrooding() {
        entityData.set(DATA_BROODING, clutch > 0 && !isBaby());
    }

    /** The look of a chick of a rhea that looks like {@code parent}: like it, but one in twenty greater rhea chicks is white. */
    private Variant chickVariant(Variant parent) {
        if (parent != Variant.DARWINS && random.nextInt(20) == 0) {
            return Variant.WHITE;
        }
        return parent == Variant.WHITE && random.nextBoolean() ? Variant.GREY : parent;
    }

    /** A hen gives her egg to a brooding cock nearby if there's one with room, and otherwise lays it like any big bird. */
    @Override
    protected boolean placeEgg(ItemStack egg) {
        RheaEntity cock = Rheas.cockFor(this);
        if (cock != null && cock.acceptEgg()) {
            return true;
        }
        return super.placeEgg(egg);
    }

    // ---- guarding

    /** Which of {@code players} has come within {@value #GUARD_REACH} blocks of him while he broods, or null. */
    @Nullable
    public Player threatAmong(List<? extends Player> players) {
        if (!isBrooding() || !Rheas.guardsNest()) {
            return null;
        }
        Player nearest = null;
        double best = GUARD_REACH * GUARD_REACH;
        for (Player player : players) {
            double distance = player.distanceToSqr(this);
            if (distance <= best && player.isAlive() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)) {
                nearest = player;
                best = distance;
            }
        }
        return nearest;
    }

    /** A hiss and a sharp peck at {@code target}, if he hasn't pecked in the last {@value #PECK_COOLDOWN} ticks. */
    public boolean peck(LivingEntity target) {
        long now = level().getGameTime();
        if (lastPeck != NEVER && now - lastPeck < PECK_COOLDOWN) {
            return false;
        }
        lastPeck = now;
        getLookControl().setLookAt(target, 60.0F, 60.0F);
        swing(InteractionHand.MAIN_HAND);
        playSound(Rheas.HISS.get(), 1.0F, getVoicePitch());
        return doHurtTarget(target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        // A cock on his eggs stands his ground: he pecks back at whatever hurt him, if it's close enough.
        if (hurt && !level().isClientSide() && isBrooding() && source.getEntity() instanceof LivingEntity attacker
                && attacker.distanceToSqr(this) <= GUARD_REACH * GUARD_REACH * 2) {
            peck(attacker);
        }
        return hurt;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && isBrooding() && player.getItemInHand(hand).isEmpty()) {
            if (!level().isClientSide()) {
                ItemStack egg = takeEgg();
                if (!egg.isEmpty()) {
                    player.getInventory().placeItemBackInInventory(egg);
                    if (Rheas.guardsNest() && !player.getAbilities().instabuild) {
                        peck(player);
                    }
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide() || !isAlive()) {
            return;
        }
        if (clutch > 0) {
            if (isBaby() || isHen()) {
                clutch = 0; // only a grown cock sits on eggs
                updateBrooding();
            } else if (!AnimalCare.isSick(this) && --broodTime <= 0) {
                hatch();
            } else if ((tickCount + getId()) % 10 == 0) {
                Player threat = threatAmong(level().players());
                if (threat != null) {
                    peck(threat);
                }
            }
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        for (int i = 0; i < clutch; i++) {
            spawnAtLocation(new ItemStack(Rheas.RHEA_EGG.get()));
        }
        clutch = 0;
    }

    // ---- the big bird

    @Override
    protected int nextEggTime(RandomSource random) {
        int time = Ratites.giantEggTime() * 3 / 4;
        return time + random.nextInt(time + 1);
    }

    @Override
    protected ItemStack egg() {
        return new ItemStack(Rheas.RHEA_EGG.get());
    }

    @Override
    protected ItemStack feathers(int count) {
        return new ItemStack(Rheas.RHEA_FEATHER.get(), count);
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return isBaby() ? CHICK_DIMENSIONS : super.getDefaultDimensions(pose);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        RheaEntity chick = Rheas.RHEA.get().create(level);
        if (chick != null) {
            chick.setHen(random.nextBoolean());
            Variant other = partner instanceof RheaEntity rhea ? rhea.getVariant() : getVariant();
            chick.setVariant(chickVariant(random.nextBoolean() ? getVariant() : other));
        }
        return chick;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnGroupData) {
        boolean cold = level.getBiome(blockPosition()).value().getBaseTemperature() < 0.5F;
        setVariant(Variant.wild(level.getRandom(), cold));
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        // A cock booms; a hen only now and then gives a soft call, the same note higher.
        return isHen() && random.nextInt(3) != 0 ? null : Rheas.AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Rheas.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Rheas.DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        if (isBaby()) {
            return (random.nextFloat() - random.nextFloat()) * 0.2F + 1.7F;
        }
        return super.getVoicePitch() * (isHen() ? 1.25F : 1.0F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Variant", getVariant().getSerializedName());
        tag.putInt("Clutch", clutch);
        tag.putInt("BroodTime", broodTime);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setVariant(Variant.byName(tag.getString("Variant")));
        clutch = tag.getInt("Clutch");
        broodTime = tag.getInt("BroodTime");
        updateBrooding();
    }

    // ---- goals

    /** A cock on his eggs sits tight: nothing moves him but water. */
    private final class BroodGoal extends Goal {
        BroodGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isBrooding() && !isInWater();
        }

        @Override
        public void start() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            getNavigation().stop();
        }
    }

    /**
     * A rhea's flight: off at a run, and every half second or so a sharp swerve to one side and then the other, so whatever's after
     * it can't follow.
     */
    static final class ZigzagPanicGoal extends PanicGoal {
        /** How sharply it swerves, in radians off its line. */
        private static final float SWERVE = 0.75F;
        private int nextSwerve;
        private int side = 1;

        ZigzagPanicGoal(RheaEntity rhea, double speed) {
            super(rhea, speed);
        }

        @Override
        public void start() {
            super.start();
            nextSwerve = 8 + mob.getRandom().nextInt(5);
        }

        @Override
        public void tick() {
            if (--nextSwerve > 0) {
                return;
            }
            nextSwerve = 8 + mob.getRandom().nextInt(6);
            side = -side;
            Vec3 away = new Vec3(posX - mob.getX(), 0.0, posZ - mob.getZ());
            if (away.lengthSqr() < 4.0) {
                return;
            }
            Vec3 swerve = away.normalize().yRot(SWERVE * side).scale(Math.min(8.0, away.length()));
            double x = mob.getX() + swerve.x;
            double z = mob.getZ() + swerve.z;
            if (mob.getNavigation().moveTo(x, posY, z, speedModifier)) {
                posX = x;
                posZ = z;
            }
        }
    }
}
