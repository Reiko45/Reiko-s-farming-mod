package io.github.reiko45.reikosfarming.arctic;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.hutch.RabbitHutches;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * An arctic hare: twice the hare a rabbit is, on long legs, with black tips to its ears (see {@link ArcticLife}).
 *
 * <ul>
 *   <li>Its coat goes by the ground: white where there's snow, grey-brown where there's none. Taken from one to the other it moults
 *       ({@code arcticHareMoultTime}), and leaves a tuft of Rabbit Fur behind; brush one that trusts you while it's moulting, and
 *       you'll have more.</li>
 *   <li>It stands up on its hind legs to look about ({@link LookOutGoal}). If it sees something that hunts hares it thumps, and they
 *       all bolt, each its own way, faster than anything can follow.</li>
 *   <li>It digs down through the snow for what's growing under it ({@link DigGoal}), and sometimes turns something up
 *       ({@code arcticHareFindChance}).</li>
 *   <li>In the snow and at night they sit in a huddle, noses out.</li>
 * </ul>
 */
public class ArcticHareEntity extends Animal {
    private static final EntityDataAccessor<Byte> DATA_COAT = SynchedEntityData.defineId(ArcticHareEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(ArcticHareEntity.class, EntityDataSerializers.BYTE);
    private static final byte EVENT_HOP = 90;

    /** How long a hop lasts, in ticks. */
    public static final int HOP_TIME = 9;
    /** How near someone can walk up to it, and something that hunts it, before it bolts, in blocks. */
    public static final double WARY = 5.0;
    public static final double ALARM = 12.0;
    /** How far off the others hear it thump, in blocks, and how long they run, in ticks. */
    public static final double THUMP_REACH = 14.0;
    public static final int BOLT_TIME = 90;
    /** How long it stands up looking about, and how long it digs, in ticks. */
    public static final int LOOK_TIME = 90;
    public static final int DIG_TIME = 50;
    /** How long after a meal it digs again, in ticks. */
    public static final int DIG_REST = 2400;

    /** Its coat. */
    public enum Coat {
        WHITE, MOULTING, GREY;

        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        static Coat byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : WHITE;
        }

        static Coat byName(String name) {
            for (Coat coat : values()) {
                if (coat.getSerializedName().equals(name)) {
                    return coat;
                }
            }
            return WHITE;
        }
    }

    /** What it's doing. */
    public enum Action {
        NONE, LOOKING, DIGGING, SITTING;

        static Action byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : NONE;
        }
    }

    private boolean trusting;
    /** Ticks till it's a step further in its moult, while it's in the wrong coat. */
    private int moult = 600;
    private int digRest;
    /** How much longer it runs, in ticks, and from where. */
    private int boltTicks;
    private Vec3 boltFrom = Vec3.ZERO;
    /** Not saved. */
    private int thumps;
    private int digs;

    /** Client side: ticks left of a hop, and how far it's up on its hind legs, or sat down. */
    private int hopTicks;
    private float up;
    private float oldUp;
    private float sit;
    private float oldSit;

    public ArcticHareEntity(EntityType<? extends ArcticHareEntity> type, Level level) {
        super(type, level);
        moveControl = new HopControl(this);
        setPathfindingMalus(PathType.POWDER_SNOW, 0.0F);
        setPathfindingMalus(PathType.DANGER_POWDER_SNOW, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.JUMP_STRENGTH, 0.36)
                .add(Attributes.SAFE_FALL_DISTANCE, 6.0)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    public static boolean checkHareSpawnRules(EntityType<ArcticHareEntity> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return level.getBlockState(pos.below()).is(ArcticLife.SNOWFIELD) && isBrightEnoughToSpawn(level, pos);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new BoltGoal());
        goalSelector.addGoal(2, new BreedGoal(this, 0.8));
        goalSelector.addGoal(3, new TemptGoal(this, 0.9, this::isFood, false));
        goalSelector.addGoal(4, new HuddleGoal());
        goalSelector.addGoal(5, new FollowParentGoal(this, 0.9));
        goalSelector.addGoal(6, new LookOutGoal());
        goalSelector.addGoal(7, new DigGoal());
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 10.0F));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, (byte) 0);
        builder.define(DATA_ACTION, (byte) 0);
    }

    // --- What it is and what it's doing

    public Coat getCoat() {
        return Coat.byId(entityData.get(DATA_COAT));
    }

    public void setCoat(Coat coat) {
        entityData.set(DATA_COAT, (byte) coat.ordinal());
    }

    /** The name of its coat's texture. Leverets are grey, snow or no snow. */
    public String coat() {
        return "arctic_hare/" + (isBaby() ? Coat.GREY : getCoat()).getSerializedName();
    }

    public Action getAction() {
        return Action.byId(entityData.get(DATA_ACTION));
    }

    public void setAction(Action action) {
        entityData.set(DATA_ACTION, (byte) action.ordinal());
    }

    public boolean isTrusting() {
        return trusting;
    }

    public void setTrusting(boolean trusting) {
        this.trusting = trusting;
        if (trusting) {
            setPersistenceRequired();
        }
    }

    public boolean isBolting() {
        return boltTicks > 0;
    }

    public int thumps() {
        return thumps;
    }

    public int digs() {
        return digs;
    }

    /** It digs as soon as it's somewhere it can. */
    public void setHungry() {
        digRest = 0;
    }

    // --- Its coat

    /** Whether there's snow about {@code pos}: on the ground, or for most of the year. */
    public static boolean isSnowy(LevelAccessor level, BlockPos pos) {
        return level.getBlockState(pos).is(BlockTags.SNOW) || level.getBlockState(pos.below()).is(BlockTags.SNOW) || level.getBlockState(pos.below()).is(BlockTags.ICE)
                || level.getBiome(pos).value().coldEnoughToSnow(pos);
    }

    /** The coat for the ground it's on. */
    private Coat coatFor(BlockPos pos) {
        return isSnowy(level(), pos) ? Coat.WHITE : Coat.GREY;
    }

    /** It's a step further on in its moult, towards {@code to}. Once it's through, it leaves a tuft behind. */
    public void moultTowards(Coat to) {
        if (getCoat() == to) {
            return;
        }
        if (getCoat() != Coat.MOULTING) {
            setCoat(Coat.MOULTING);
            return;
        }
        setCoat(to);
        shed(1);
    }

    private void shed(int tufts) {
        ItemStack fur = new ItemStack(RabbitHutches.RABBIT_FUR.get(), tufts);
        spawnAtLocation(fur.copy(), 0.3F);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, fur), getX(), getY(0.6), getZ(), 8, 0.2, 0.15, 0.2, 0.03);
        }
    }

    // --- Getting about

    /** How far it is through a hop, from 0 to 1, or -1 on the ground. Client side. */
    public float getHop(float partialTick) {
        return hopTicks == 0 ? -1.0F : Mth.clamp((HOP_TIME - hopTicks + partialTick) / HOP_TIME, 0.0F, 1.0F);
    }

    /** How far up on its hind legs it is, from 0 to 1. Client side. */
    public float getUp(float partialTick) {
        return Mth.lerp(partialTick, oldUp, up);
    }

    /** How far it has sat down, from 0 to 1. Client side. */
    public float getSit(float partialTick) {
        return Mth.lerp(partialTick, oldSit, sit);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_HOP) {
            hopTicks = HOP_TIME;
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            if (hopTicks > 0) {
                hopTicks--;
            }
            oldUp = up;
            up = Mth.approach(up, getAction() == Action.LOOKING ? 1.0F : 0.0F, 0.14F);
            oldSit = sit;
            sit = Mth.approach(sit, getAction() == Action.SITTING ? 1.0F : 0.0F, 0.1F);
            return;
        }
        if (boltTicks > 0) {
            boltTicks--;
        }
        if (digRest > 0) {
            digRest--;
        }
        if (!isBaby()) {
            Coat right = coatFor(blockPosition());
            if (getCoat() == right) {
                moult = ArcticLife.hareMoultTime() / 2;
            } else if (--moult <= 0) {
                moultTowards(right);
                moult = ArcticLife.hareMoultTime() / 2;
            }
        }
        if ((tickCount + getId()) % 10 == 0 && !isBolting()) {
            Vec3 trouble = lookOut();
            if (trouble != null) {
                thump(trouble);
            }
        }
    }

    // --- Being wary

    private boolean isWaryOf(Player player) {
        return !trusting && !isInLove() && player.isAlive() && !player.isCreative() && !player.isSpectator() && !player.isShiftKeyDown()
                && player.distanceToSqr(this) < WARY * WARY && !isFood(player.getMainHandItem()) && !isFood(player.getOffhandItem());
    }

    /** What's too close for its liking: someone walking up, or something that hunts hares. Standing up, it sees them further off. Or null. */
    @Nullable
    private Vec3 lookOut() {
        for (Player player : level().players()) {
            if (isWaryOf(player)) {
                return player.position();
            }
        }
        double range = getAction() == Action.LOOKING ? ALARM * 1.5 : ALARM * 0.6;
        LivingEntity threat = null;
        for (LivingEntity one : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range, 5.0, range),
                entity -> entity.isAlive() && entity.getType().is(ArcticLife.HARE_THREATS) && hasLineOfSight(entity))) {
            if (threat == null || one.distanceToSqr(this) < threat.distanceToSqr(this)) {
                threat = one;
            }
        }
        return threat == null ? null : threat.position();
    }

    /** It thumps the ground, and every hare that hears it bolts, away from {@code from}. Returns how many. */
    public int thump(Vec3 from) {
        thumps++;
        playSound(ArcticLife.HARE_THUMP.get(), 0.9F, 1.0F);
        List<ArcticHareEntity> all = level().getEntitiesOfClass(ArcticHareEntity.class, getBoundingBox().inflate(THUMP_REACH));
        for (ArcticHareEntity hare : all) {
            hare.bolt(from);
        }
        return all.size();
    }

    public void bolt(Vec3 from) {
        boltFrom = from;
        boltTicks = BOLT_TIME + random.nextInt(BOLT_TIME / 2);
        setAction(Action.NONE);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && isAlive() && !level().isClientSide()) {
            trusting = trusting && !(source.getEntity() instanceof Player);
            thump(source.getEntity() != null ? source.getEntity().position() : position());
        }
        return hurt;
    }

    // --- From the hand

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ArcticLife.HARE_FOOD);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(AnimalCare.BRUSHES) && isTrusting() && getCoat() == Coat.MOULTING && !isBaby()) {
            if (!level().isClientSide()) {
                // The old coat comes off all at once.
                setCoat(coatFor(blockPosition()));
                shed(2 + random.nextInt(2));
                playSound(SoundEvents.BRUSH_GENERIC, 0.8F, 1.3F);
                stack.hurtAndBreak(1, player, getSlotForHand(hand));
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
            result = InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!level().isClientSide()) {
            heal(3.0F);
            setTrusting(true);
            boltTicks = 0;
            playSound(SoundEvents.RABBIT_AMBIENT, 0.6F, 0.8F);
        }
        return result;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        ArcticHareEntity leveret = ArcticLife.ARCTIC_HARE.get().create(level);
        if (leveret != null) {
            leveret.setCoat(Coat.GREY);
            leveret.setTrusting(true);
        }
        return leveret;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        setCoat(isSnowy(level, blockPosition()) ? Coat.WHITE : Coat.GREY);
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.RABBIT_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RABBIT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RABBIT_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.8F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.1F, 1.3F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", getCoat().getSerializedName());
        tag.putInt("Moult", moult);
        tag.putInt("DigRest", digRest);
        tag.putBoolean("Trusting", trusting);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(Coat.byName(tag.getString("Coat")));
        moult = tag.contains("Moult") ? tag.getInt("Moult") : 600;
        digRest = tag.getInt("DigRest");
        trusting = tag.getBoolean("Trusting");
    }

    // --- Hopping

    /** It goes everywhere by hops: it only moves on while it's in the air, or running flat out. */
    private static final class HopControl extends MoveControl {
        private final ArcticHareEntity hare;
        private int ground;

        HopControl(ArcticHareEntity hare) {
            super(hare);
            this.hare = hare;
        }

        @Override
        public void tick() {
            boolean going = operation == Operation.MOVE_TO;
            super.tick();
            if (!going || hare.isInWater()) {
                return;
            }
            if (!hare.onGround()) {
                ground = 0;
                return;
            }
            int pause = hare.isBolting() ? 0 : 4;
            if (ground++ < pause) {
                hare.setSpeed(0.0F); // it gathers its legs under it
                hare.setZza(0.0F);
                return;
            }
            hare.hop();
        }
    }

    private void hop() {
        double lift = isBolting() ? 0.3 : 0.24;
        setDeltaMovement(getDeltaMovement().x, Math.max(lift, getDeltaMovement().y), getDeltaMovement().z);
        hasImpulse = true;
        level().broadcastEntityEvent(this, EVENT_HOP);
    }

    // --- Goals

    /** It runs for it, zigzagging, till it's well away. */
    private final class BoltGoal extends Goal {
        private int ticks;

        BoltGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isBolting();
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (ticks++ % 20 == 0 || getNavigation().isDone()) {
                Vec3 to = DefaultRandomPos.getPosAway(ArcticHareEntity.this, 14, 5, boltFrom);
                if (to != null) {
                    getNavigation().moveTo(to.x, to.y, to.z, 1.5);
                }
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }

    /** Every so often it stands up on its toes and has a good look round. */
    private final class LookOutGoal extends Goal {
        private int ticks;
        private double angle;

        LookOutGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return onGround() && !isBaby() && !isInWater() && getAction() == Action.NONE && random.nextInt(reducedTickDelay(360)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < LOOK_TIME && getAction() == Action.LOOKING && !isBolting();
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().stop();
            setAction(Action.LOOKING);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (ticks++ % 25 == 0) {
                angle = random.nextDouble() * Mth.TWO_PI;
            }
            getLookControl().setLookAt(getX() + Math.cos(angle) * 6.0, getEyeY(), getZ() + Math.sin(angle) * 6.0, 12.0F, 20.0F);
        }

        @Override
        public void stop() {
            if (getAction() == Action.LOOKING) {
                setAction(Action.NONE);
            }
        }
    }

    /** Whether there's snow under it to dig through. */
    private boolean isOnSnow() {
        BlockState here = level().getBlockState(blockPosition());
        BlockState below = level().getBlockState(getOnPos());
        return here.getBlock() instanceof SnowLayerBlock || below.is(BlockTags.SNOW) || below.getBlock() instanceof SnowLayerBlock;
    }

    /** It has dug down and had what there was to eat; and now and then ({@code arcticHareFindChance}) it turns up something it doesn't want. */
    public List<ItemStack> digUp(ServerLevel level) {
        digs++;
        digRest = DIG_REST + random.nextInt(DIG_REST);
        heal(1.0F);
        ate();
        for (BlockPos pos : new BlockPos[] {blockPosition(), getOnPos()}) {
            BlockState snow = level.getBlockState(pos);
            if (snow.getBlock() instanceof SnowLayerBlock && EventHooks.canEntityGrief(level, this)) {
                int layers = snow.getValue(SnowLayerBlock.LAYERS);
                level.levelEvent(2001, pos, net.minecraft.world.level.block.Block.getId(snow));
                level.setBlockAndUpdate(pos, layers > 1 ? snow.setValue(SnowLayerBlock.LAYERS, layers - 1) : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
                break;
            }
        }
        if (random.nextDouble() >= ArcticLife.hareFindChance()) {
            return List.of();
        }
        List<ItemStack> found = ArcticLife.forage(level, this, ArcticLife.HARE_DIG_LOOT);
        found.forEach(this::spawnAtLocation);
        return found;
    }

    private final class DigGoal extends Goal {
        private int ticks;

        DigGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return digRest <= 0 && onGround() && !isBaby() && getAction() == Action.NONE && (tickCount + getId()) % 20 < 2 && isOnSnow();
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < DIG_TIME && getAction() == Action.DIGGING && !isBolting();
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().stop();
            setAction(Action.DIGGING);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (!(level() instanceof ServerLevel level)) {
                return;
            }
            if (ticks % 5 == 0) {
                Vec3 behind = position().subtract(Vec3.directionFromRotation(0.0F, getYRot()).scale(0.2));
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.SNOW_BLOCK.defaultBlockState()),
                        behind.x, getY() + 0.1, behind.z, 5, 0.15, 0.05, 0.15, 0.08);
                playSound(SoundEvents.SNOW_HIT, 0.4F, 1.2F);
            }
            if (ticks == DIG_TIME) {
                digUp(level);
            }
        }

        @Override
        public void stop() {
            if (getAction() == Action.DIGGING) {
                setAction(Action.NONE);
            }
        }
    }

    /** At night, and when it's snowing, they sit close together with their backs to the weather. */
    private final class HuddleGoal extends Goal {
        @Nullable
        private ArcticHareEntity by;
        private int ticks;

        HuddleGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        private boolean wantsTo() {
            return !isBolting() && !isInLove() && !isInWater() && (level().isNight() || level().isRaining());
        }

        @Override
        public boolean canUse() {
            if (!wantsTo() || (tickCount + getId()) % 40 > 1) {
                return false;
            }
            by = null;
            for (ArcticHareEntity other : level().getEntitiesOfClass(ArcticHareEntity.class, getBoundingBox().inflate(10.0, 3.0, 10.0), hare -> hare != ArcticHareEntity.this)) {
                // They gather round one of them, not round each other.
                if (other.getId() < getId() && (by == null || other.getId() < by.getId())) {
                    by = other;
                }
            }
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return wantsTo() && ticks < 1200;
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
            ticks++;
            if (by != null && by.isAlive() && ticks < 200 && distanceToSqr(by) > 1.4) {
                if (ticks % 20 == 1) {
                    getNavigation().moveTo(by, 0.6);
                }
                return;
            }
            if (getAction() != Action.SITTING) {
                getNavigation().stop();
                setAction(Action.SITTING);
            }
        }

        @Override
        public void stop() {
            if (getAction() == Action.SITTING) {
                setAction(Action.NONE);
            }
        }
    }
}
