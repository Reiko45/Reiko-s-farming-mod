package io.github.reiko45.reikosfarming.sealife;

import io.github.reiko45.reikosfarming.deepsea.DeepSea;
import io.github.reiko45.reikosfarming.deepsea.GiantSquidEntity;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A whale: a humpback, a sperm whale or an orca, each its own entity type (see {@link SeaLife}).
 *
 * <ul>
 *   <li>It dives, and comes up to breathe ({@link BreatheGoal}): it blows a spout, a tall one for a humpback and one that slants forward
 *       for a sperm whale, then lifts its tail and goes down again.</li>
 *   <li>Now and then it leaps right out of the water and comes down with a great splash ({@link BreachGoal}).</li>
 *   <li>A humpback sings, and lunges up through krill with its mouth wide open ({@link LungeGoal}). What it leaves behind feeds the sea
 *       round it: kelp, seagrass and Shellfish Rafts nearby grow ({@link SeaLife#feedSea}).</li>
 *   <li>A sperm whale dives deep for squid and comes to chum, and after a meal it may leave a lump of ambergris floating. A giant squid it
 *       has to fight first, but that always makes some; and so does a Squid Beak from the hand of someone it trusts.</li>
 *   <li>An orca hunts fish, scares sharks off, and one that's been fed swims along with you and lends you its grace in the water.</li>
 *   <li>Fed what they like by hand, two of them have a calf, which keeps by its mother.</li>
 * </ul>
 */
public class WhaleEntity extends SeaAnimal {
    /** How long it stays down between breaths, in ticks, at least, and how much longer it may. */
    public static final int DIVE_TIME = 900;
    public static final int DIVE_SPREAD = 900;
    /** How long it takes over a breath, and how many it takes before it dives. */
    public static final int BREATH_TIME = 50;
    public static final int BREATHS = 3;
    /** How deep the water has to be for it to leap out of it, in blocks. */
    public static final int BREACH_DEPTH = 7;
    /** What a sperm whale's bite takes from a giant squid, how far apart they are, in ticks, and how little health beats one. */
    public static final float SQUID_BITE = 9.0F;
    public static final int SQUID_BITE_TIME = 30;
    public static final float SQUID_BEATEN = 16.0F;
    /** Servings of bait in one mouthful of a humpback's. */
    public static final int MOUTHFUL = 4;
    /** How far off a swimmer an orca that's been fed lends its grace, in blocks. */
    public static final double ESCORT_RANGE = 12.0;
    /** How fast it comes up out of the water when it leaps, in blocks a tick. */
    private static final double LEAP = 0.72;

    /** A kind of whale. */
    public enum Kind {
        HUMPBACK("humpback_whale", 0.12),
        SPERM("sperm_whale", 0.12),
        ORCA("orca", 0.2);

        private final String name;
        private final double pace;

        Kind(String name, double pace) {
            this.name = name;
            this.pace = pace;
        }

        public String getSerializedName() {
            return name;
        }

        static Kind of(EntityType<?> type) {
            return type == SeaLife.ORCA.get() ? ORCA : type == SeaLife.SPERM_WHALE.get() ? SPERM : HUMPBACK;
        }
    }

    /** What it's doing: swimming, blowing at the surface, lifting its tail to dive, lunging with its mouth open, or in the air. */
    public enum Action {
        NONE, BLOWING, DIVING, LUNGING, BREACHING
    }

    /** Ticks till it needs to breathe. */
    private int breath = DIVE_TIME;
    /** Not saved: spouts, leaps and mouthfuls so far. */
    private int blows;
    private int breaches;
    private int lunges;
    private int lastBite;
    /** Set to have it leap as soon as it can. */
    private boolean eager;

    public WhaleEntity(EntityType<? extends WhaleEntity> type, Level level) {
        super(type, level);
        breath = random.nextInt(DIVE_TIME);
    }

    public static AttributeSupplier.Builder createAttributes(Kind kind) {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, kind == Kind.ORCA ? 50.0 : 100.0)
                .add(Attributes.MOVEMENT_SPEED, kind.pace)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FleeGoal() {
            /** A sperm whale doesn't run from its dinner, however much of a fight that puts up. */
            @Nullable
            @Override
            protected Vec3 danger() {
                return getKind() == Kind.SPERM && getLastHurtByMob() instanceof GiantSquidEntity ? null : super.danger();
            }
        });
        goalSelector.addGoal(1, new BreatheGoal());
        goalSelector.addGoal(2, new BreedGoal(this, 1.2));
        if (getKind() == Kind.HUMPBACK) {
            goalSelector.addGoal(3, new LungeGoal());
        } else {
            goalSelector.addGoal(3, new FeedGoal(6) {
                @Override
                protected void finished() {
                    digest();
                }
            });
            goalSelector.addGoal(4, new HuntGoal());
        }
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(6, new BreachGoal());
        if (getKind() == Kind.ORCA) {
            goalSelector.addGoal(7, new EscortGoal());
        }
        goalSelector.addGoal(8, new PodGoal());
    }

    public Kind getKind() {
        return Kind.of(getType());
    }

    public Action getAction() {
        int action = actionId();
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    public void setAction(Action action) {
        setActionId(action.ordinal());
    }

    @Override
    protected float turnRate() {
        return getKind() == Kind.ORCA ? 5.0F : 2.6F;
    }

    @Override
    protected int hungerTime() {
        return getKind() == Kind.HUMPBACK ? 200 : 6000; // a humpback always has room for more krill
    }

    @Override
    protected int shallowest() {
        return getKind() == Kind.SPERM ? 5 : 2;
    }

    @Override
    protected int deepest() {
        return getKind() == Kind.SPERM ? 30 : getKind() == Kind.ORCA ? 10 : 14;
    }

    @Override
    public boolean eats(SeaBaitEntity.Kind kind) {
        return switch (getKind()) {
            case HUMPBACK -> kind == SeaBaitEntity.Kind.KRILL;
            case ORCA, SPERM -> kind == SeaBaitEntity.Kind.CHUM;
        };
    }

    @Override
    protected boolean isPrey(Entity prey) {
        return switch (getKind()) {
            case ORCA -> Shores.isWildFish(prey);
            case SPERM -> prey instanceof Squid squid && squid.isAlive() && !squid.hasCustomName() && !squid.isPersistenceRequired()
                    || prey instanceof GiantSquidEntity giant && giant.isAlive() && giant.isInWater() && !giant.hasCustomName();
            case HUMPBACK -> false;
        };
    }

    /** A giant squid isn't swallowed until there's not much fight left in it. */
    @Override
    protected boolean overpower(Entity prey) {
        if (!(prey instanceof GiantSquidEntity giant)) {
            return true;
        }
        if (tickCount - lastBite < SQUID_BITE_TIME) {
            return false;
        }
        lastBite = tickCount;
        giant.hurt(damageSources().mobAttack(this), SQUID_BITE);
        playSound(SeaLife.GULP.get(), 1.2F, 0.9F);
        return giant.isAlive() && giant.getHealth() <= SQUID_BEATEN;
    }

    /** Beaks and all: a giant squid always makes a lump of ambergris. */
    @Override
    protected void caught(Entity prey) {
        if (prey instanceof GiantSquidEntity) {
            leaveAmbergris();
        } else {
            digest();
        }
    }

    /** After a meal a sperm whale may leave a lump of ambergris ({@code ambergrisChance}). */
    private void digest() {
        if (getKind() == Kind.SPERM && random.nextDouble() < SeaLife.ambergrisChance()) {
            leaveAmbergris();
        }
    }

    /** It leaves a lump of ambergris, which floats up to the top. */
    public ItemEntity leaveAmbergris() {
        ItemEntity lump = spawnAtLocation(new ItemStack(SeaLife.AMBERGRIS.get()), getBbHeight());
        if (lump != null) {
            lump.setExtendedLifetime(); // someone has to find it first
        }
        return lump;
    }

    public int blows() {
        return blows;
    }

    public int breaches() {
        return breaches;
    }

    public int lunges() {
        return lunges;
    }

    /** It needs to breathe after {@code ticks}. */
    public void setBreath(int ticks) {
        breath = ticks;
    }

    /** It leaps out of the water as soon as there's room to. */
    public void setEager(boolean eager) {
        this.eager = eager;
    }

    // --- Blowing

    /** Its blowhole: on top of its head, or at the front left of a sperm whale's. */
    private Vec3 blowhole() {
        double ahead = getBbWidth() * (getKind() == Kind.SPERM ? 1.1 : 0.75);
        Vec3 nose = Vec3.directionFromRotation(0.0F, getYRot());
        return position().add(nose.x * ahead, getBbHeight() * 0.95, nose.z * ahead);
    }

    /** It breathes out: a spout of spray, and a sound like a great sigh. */
    public void blow() {
        blows++;
        setAirSupply(getMaxAirSupply());
        Vec3 hole = blowhole();
        double top = Math.max(hole.y, surfaceOver(level(), BlockPos.containing(hole.x, getY() + 0.2, hole.z)));
        Vec3 way = switch (getKind()) {
            case HUMPBACK -> new Vec3(0.0, 0.34, 0.0);
            case SPERM -> Vec3.directionFromRotation(0.0F, getYRot() - 30.0F).scale(0.16).add(0.0, 0.24, 0.0); // forward and to the left
            case ORCA -> new Vec3(0.0, 0.22, 0.0);
        };
        if (isBaby()) {
            way = way.scale(0.6);
        }
        for (int i = 0; i < 14; i++) {
            Vec3 at = new Vec3(hole.x, top, hole.z).add(way.scale(i * 0.55)).add(random.nextGaussian() * 0.012 * i, 0.0, random.nextGaussian() * 0.012 * i);
            spray(ParticleTypes.CLOUD, at, 1, 0.02 + i * 0.012, 0.03, 0.01);
            if (i % 3 == 0) {
                spray(ParticleTypes.SPLASH, at, 5, 0.12, 0.1, 0.1);
            }
        }
        playSound(SeaLife.BLOW.get(), 1.6F, isBaby() ? 1.5F : getKind() == Kind.ORCA ? 1.3F : 0.9F);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        breath--;
        if (getKind() == Kind.ORCA && tickCount % 40 == 0 && isTrusting() && isInWater()) {
            for (Player player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(ESCORT_RANGE), Player::isInWater)) {
                player.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 100, 0, true, false, true), this);
            }
        }
    }

    // --- Hand feeding and calves

    @Override
    public boolean isFood(ItemStack stack) {
        return getKind() == Kind.HUMPBACK ? stack.is(SeaLife.KRILL.get()) : stack.is(Shores.FISH) || getKind() == Kind.SPERM && stack.is(net.minecraft.world.item.Items.INK_SAC);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (getKind() == Kind.SPERM && isTrusting() && !isBaby() && stack.is(DeepSea.SQUID_BEAK.get())) {
            // What ambergris is made round: the beaks of the squid it has eaten.
            if (!level().isClientSide()) {
                usePlayerItem(player, hand, stack);
                playSound(SeaLife.GULP.get(), 1.0F, 1.0F);
                leaveAmbergris();
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!isFood(stack)) {
            return super.mobInteract(player, hand);
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction()) {
            if (isTrusting() && getHealth() >= getMaxHealth()) {
                return InteractionResult.PASS;
            }
            usePlayerItem(player, hand, stack);
            heal(6.0F);
            result = InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!level().isClientSide()) {
            setTrusting(true);
            playSound(voice(), getSoundVolume(), getVoicePitch());
        }
        return result;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        Entity calf = getType().create(level);
        if (calf instanceof WhaleEntity young) {
            young.setTrusting(true);
            return young;
        }
        return null;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        return super.finalizeSpawn(level, difficulty, spawnType, groupData == null ? new AgeableMob.AgeableMobGroupData(0.3F) : groupData);
    }

    /** It's a good deal longer than its hitbox. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(getBbWidth() * 1.8);
    }

    // --- Sounds

    private SoundEvent voice() {
        return switch (getKind()) {
            case HUMPBACK -> SeaLife.WHALE_SONG.get();
            case SPERM -> SeaLife.WHALE_CLICKS.get();
            case ORCA -> SeaLife.ORCA_CALL.get();
        };
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isInWater() ? voice() : null;
    }

    @Override
    public int getAmbientSoundInterval() {
        return getKind() == Kind.HUMPBACK ? 900 : 600;
    }

    /** You hear a whale a long way off. */
    @Override
    protected float getSoundVolume() {
        return isBaby() ? 1.2F : 2.6F;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SeaLife.WHALE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SeaLife.WHALE_HURT.get();
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Breath", breath);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Breath")) {
            breath = tag.getInt("Breath");
        }
    }

    // --- Goals

    /** Short of breath, it swims up, blows a few times with its back out of the water, then lifts its tail and goes down again. */
    private final class BreatheGoal extends Goal {
        private int breaths;
        private int ticks;
        private int pause;
        @Nullable
        private Vec3 down;

        BreatheGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return breath <= 0 && isInWater();
        }

        @Override
        public boolean canContinueToUse() {
            return breath <= 0 && ticks < 900 || down != null;
        }

        @Override
        public void start() {
            breaths = 0;
            ticks = 0;
            pause = 0;
            down = null;
        }

        @Override
        public void stop() {
            setAction(Action.NONE);
            if (breath <= 0) {
                breath = DIVE_TIME + random.nextInt(DIVE_SPREAD);
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (down != null) {
                if (--pause <= 0) {
                    down = null; // well on its way
                } else {
                    swimTo(down, 1.1);
                }
                return;
            }
            double top = surfaceOver(level(), BlockPos.containing(getX(), getY() + 0.2, getZ()));
            Vec3 ahead = position().add(Vec3.directionFromRotation(0.0F, getYRot() + (horizontalCollision ? 90.0F : 0.0F)).scale(4.0));
            boolean up = getY() + getBbHeight() > top - 0.15;
            swimTo(new Vec3(ahead.x, top - getBbHeight() * 0.86, ahead.z), up ? 0.6 : 1.5);
            if (!up || --pause > 0) {
                return;
            }
            setAction(Action.BLOWING);
            blow();
            pause = BREATH_TIME;
            if (++breaths >= BREATHS) {
                // A last deep breath, tail up, and down.
                breath = DIVE_TIME + random.nextInt(DIVE_SPREAD);
                setAction(Action.DIVING);
                down = ahead.add(0.0, -deepest(), 0.0);
                pause = 60;
            }
        }
    }

    /** With krill on the water, a humpback goes down under it, then comes up through it with its mouth wide open. */
    private final class LungeGoal extends Goal {
        @Nullable
        private SeaBaitEntity bait;
        private boolean rising;
        private int ticks;
        private double depth;

        LungeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (isBaby() || !isInWater() || !isHungry() || (tickCount + getId()) % 10 > 1) {
                return false;
            }
            bait = findBait();
            return bait != null;
        }

        @Override
        public boolean canContinueToUse() {
            return bait != null && bait.isAlive() && ticks < 700;
        }

        @Override
        public void start() {
            ticks = 0;
            rising = false;
            if (bait != null) {
                int water = waterUnder(level(), BlockPos.containing(bait.getX(), bait.getY() - 0.3, bait.getZ()), 10);
                depth = Mth.clamp(water - getBbHeight() * 0.5, 1.5, 7.0);
            }
        }

        @Override
        public void stop() {
            bait = null;
            setAction(Action.NONE);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (bait == null) {
                return;
            }
            ticks++;
            Vec3 to = bait.position();
            double flat = to.subtract(position()).horizontalDistance();
            if (!rising) {
                Vec3 under = to.add(0.0, -depth - getBbHeight() * 0.5, 0.0);
                swimTo(under, flat > 10.0 ? 2.0 : 1.3);
                rising = flat < 2.2 && getY() < to.y - depth * 0.55 || flat < 2.2 && ticks > 400;
                if (rising) {
                    ticks = Math.max(ticks, 400);
                    setAction(Action.LUNGING);
                }
                return;
            }
            swimTo(to.add(0.0, 0.4, 0.0), 2.6);
            if (getBoundingBox().inflate(0.7).contains(to) || getBoundingBox().inflate(0.7).intersects(bait.getBoundingBox().inflate(0.4))) {
                gulp(bait);
                bait = null;
            }
        }
    }

    /** One mouthful of what's on the water. The sea's the richer for it afterwards. */
    public void gulp(SeaBaitEntity bait) {
        for (int i = 0; i < MOUTHFUL && bait.isAlive(); i++) {
            bait.takeServing();
        }
        lunges++;
        fed();
        heal(6.0F);
        splash(getBbWidth());
        playSound(SeaLife.GULP.get(), 1.6F, 0.8F);
        if (level() instanceof ServerLevel level) {
            SeaLife.feedSea(level, blockPosition(), random);
        }
    }

    /** Now and then, with a player about to see it, it leaps right out of the water. */
    private final class BreachGoal extends Goal {
        private enum Phase { DOWN, UP, OUT, DONE }

        private Phase phase = Phase.DONE;
        private int ticks;
        private double top;
        private float heading;

        BreachGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!isInWater() || isBaby() || !eager && (SeaLife.breachChance() <= 0.0
                    || random.nextDouble() >= SeaLife.breachChance() / 600.0 || level().getNearestPlayer(WhaleEntity.this, 64.0) == null)) {
                return false;
            }
            BlockPos here = blockPosition();
            top = surfaceOver(level(), here);
            BlockPos above = BlockPos.containing(getX(), top, getZ());
            return waterUnder(level(), above.below(), BREACH_DEPTH) >= BREACH_DEPTH
                    && level().getHeight(Heightmap.Types.MOTION_BLOCKING, here.getX(), here.getZ()) <= top + 0.01;
        }

        @Override
        public boolean canContinueToUse() {
            return phase != Phase.DONE && ticks < 300;
        }

        @Override
        public boolean isInterruptable() {
            return phase == Phase.DOWN;
        }

        @Override
        public void start() {
            phase = Phase.DOWN;
            ticks = 0;
            eager = false;
            heading = getYRot();
        }

        @Override
        public void stop() {
            phase = Phase.DONE;
            setAction(Action.NONE);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            Vec3 way = Vec3.directionFromRotation(0.0F, heading);
            switch (phase) {
                case DOWN -> {
                    double low = top - BREACH_DEPTH + 0.6;
                    swimTo(new Vec3(getX() + way.x, low, getZ() + way.z), 1.8);
                    if (getY() < low + 0.8 || ticks > 120) {
                        phase = Phase.UP;
                    }
                }
                case UP -> {
                    setXRot(Mth.approachDegrees(getXRot(), -72.0F, 9.0F));
                    double lift = Math.min(LEAP, getDeltaMovement().y + 0.06);
                    setDeltaMovement(way.x * 0.16, lift, way.z * 0.16);
                    if (getY() + getBbHeight() * 0.3 > top) {
                        phase = Phase.OUT;
                        setAction(Action.BREACHING);
                        splash(getBbWidth() * 0.8);
                        breaches++;
                    } else if (verticalCollision && getDeltaMovement().y <= 0.0) {
                        phase = Phase.DONE;
                    }
                }
                case OUT -> {
                    // Over it goes, nose first, or flat on its back in a sheet of spray.
                    double flat = Math.max(0.05, getDeltaMovement().horizontalDistance());
                    float pitch = -(float) (Mth.atan2(getDeltaMovement().y, flat) * Mth.RAD_TO_DEG);
                    setXRot(Mth.approachDegrees(getXRot(), Mth.clamp(pitch, -72.0F, 40.0F), 4.0F));
                    if (getDeltaMovement().y < -0.1 && isAfloat() || onGround()) {
                        splash(getBbWidth() * 1.8);
                        playSound(SeaLife.BREACH.get(), 3.0F, getKind() == Kind.ORCA ? 1.2F : 0.85F);
                        phase = Phase.DONE;
                    }
                }
                case DONE -> {
                }
            }
        }
    }

    /** An orca that knows you keeps you company while you swim or sail. */
    private final class EscortGoal extends Goal {
        @Nullable
        private Player friend;
        private int ticks;

        EscortGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!isTrusting() || !isInWater() || (tickCount + getId()) % 20 > 1) {
                return false;
            }
            friend = nearest(Player.class, 24.0, player -> !player.isSpectator() && (player.isInWater() || player.isPassenger()));
            return friend != null;
        }

        @Override
        public boolean canContinueToUse() {
            return friend != null && friend.isAlive() && ticks < 400 && distanceToSqr(friend) < 900.0 && (friend.isInWater() || friend.isPassenger());
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (friend == null) {
                return;
            }
            ticks++;
            Vec3 beside = friend.position().add(Vec3.directionFromRotation(0.0F, friend.getYRot() + 90.0F).scale(3.2)).add(0.0, -1.0, 0.0);
            double far = position().distanceTo(beside);
            if (far > 1.2) {
                swimTo(beside, Mth.clamp(far * 0.35, 0.7, 2.4));
            }
        }
    }

    /** It cruises along, not too far from others of its kind. */
    private final class PodGoal extends CruiseGoal {
        PodGoal() {
            super(0);
        }

        @Nullable
        @Override
        protected Vec3 pick() {
            WhaleEntity other = random.nextInt(3) == 0 ? nearest(WhaleEntity.class, 40.0, whale -> whale.getType() == getType()) : null;
            if (other != null && distanceToSqr(other) > 144.0) {
                Vec3 to = other.position().subtract(position());
                return pickSpot((float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F, 15.0F, 8.0, 20.0);
            }
            return pickSpot(getYRot(), 40.0F, 10.0, 24.0);
        }
    }
}
