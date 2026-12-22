package io.github.reiko45.reikosfarming.dune;

import io.github.reiko45.reikosfarming.crawly.CrawlyEntity;
import io.github.reiko45.reikosfarming.critter.CatchGoal;
import io.github.reiko45.reikosfarming.critter.Lounger;
import io.github.reiko45.reikosfarming.critter.NightCritter;
import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.desert.DesertAnimals;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.rainforest.PestGoal;
import io.github.reiko45.reikosfarming.savanna.Ease;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * A fennec fox: the smallest fox there is, cream all over, with a little pointed face, a black tip to its tail, and ears as long as its head
 * that hear what's going on under the sand. See {@link Dunes}.
 *
 * <ul>
 *   <li>Food held out, by someone crouching, wins it over now and then ({@code fennecTrustChance}). Touched with an empty hand it comes
 *       along with whoever did it, or settles where it is.</li>
 *   <li>One that trusts you hears suspicious sand and gravel within {@code fennecHearing} blocks: its ears go up, and it runs over and
 *       digs at it till you come. It hears each only once.</li>
 *   <li>Every so often ({@code fennecDigTime}) it digs something up for you out of plain sand.</li>
 *   <li>It eats mice, silverfish and scorpions, and at night the bugs off your crops ({@code fennecPestRadius}).</li>
 * </ul>
 */
public class FennecFoxEntity extends NightCritter implements Lounger {
    /** How far from where it lives it goes, in blocks. */
    public static final int RANGE = 16;
    /** How far above and below it hears something buried, in blocks. */
    private static final int HEARS_UP = 6;
    /** How long it digs at something, and how long it waits by it for someone to come, in ticks. */
    public static final int DIG_TIME = 60;
    private static final int WAIT_TIME = 200;
    /** How long it listens before it's sure, in ticks. */
    private static final int LISTEN_TIME = 30;
    /** How long it rests after a mouse, in ticks. */
    private static final int HUNT_REST = 600;
    /** How far from whoever it's with it strays, and how far before it gives up running and catches up all at once, in blocks. */
    private static final double FOLLOW_FAR = 7.0;
    private static final double FOLLOW_NEAR = 3.0;
    private static final double LOST = 20.0;
    private static final byte WON_OVER = 18;
    private static final byte STILL_WARY = 6;
    private static final List<String> COATS = List.of("cream", "sand", "pale");
    private static final EntityDataAccessor<Boolean> DATA_TRUSTING = SynchedEntityData.defineId(FennecFoxEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_SITTING = SynchedEntityData.defineId(FennecFoxEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_LISTENING = SynchedEntityData.defineId(FennecFoxEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_DIGGING = SynchedEntityData.defineId(FennecFoxEntity.class, EntityDataSerializers.BOOLEAN);

    @Nullable
    private BlockPos home;
    /** Whom it's out with, or null if it's at home. */
    @Nullable
    private UUID companion;
    /** The last buried thing it showed somebody. */
    @Nullable
    private BlockPos shown;
    private long nextFind;
    private long nextHunt;
    /** How many things it has found, dug up and caught. Not saved. */
    private int pointed;
    private int finds;
    private int caught;
    /** Client side: how far it is into each pose. */
    private final Ease sleeping = new Ease(0.05F);
    private final Ease sitting = new Ease(0.1F);
    private final Ease listening = new Ease(0.15F);
    private final Ease digging = new Ease(0.2F);
    private final Ease bounding = new Ease(0.25F);

    public FennecFoxEntity(EntityType<? extends FennecFoxEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 2.0)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.SAFE_FALL_DISTANCE, 6.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void addOwnGoals(GoalSelector goals) {
        goals.addGoal(0, new WaitGoal());
        goals.addGoal(4, new ShowGoal());
        goals.addGoal(4, new KeepUpGoal());
        goals.addGoal(5, new CatchGoal(this, () -> 12, this::isHunting, this::isPrey, this::caught));
        goals.addGoal(5, new PestGoal(this, Dunes::fennecPestRadius, () -> isUpAndAbout() && !isBaby(), () -> playSound(SoundEvents.FOX_SNIFF, 0.6F, 1.4F),
                () -> heal(1.0F)));
        goals.addGoal(6, new DigUpGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TRUSTING, false);
        builder.define(DATA_SITTING, false);
        builder.define(DATA_LISTENING, false);
        builder.define(DATA_DIGGING, false);
    }

    @Override
    public List<String> variantNames() {
        return COATS;
    }

    @Override
    protected int wildVariant(RandomSource random) {
        int roll = random.nextInt(8);
        return roll == 0 ? 2 : roll < 4 ? 1 : 0;
    }

    /** Out with somebody, it stays up as long as they do. */
    @Override
    public boolean isOut() {
        return super.isOut() || companion != null;
    }

    // --- Trust, and whom it's with

    /** Whether it has been won over, or was born to one that had. Works on the client too. */
    public boolean isTrusting() {
        return entityData.get(DATA_TRUSTING);
    }

    public void setTrusting(boolean trusting) {
        entityData.set(DATA_TRUSTING, trusting);
    }

    @Nullable
    public BlockPos getHome() {
        return home;
    }

    /** It settles at {@code pos}, and won't wander far from there; or nowhere, for null. */
    public void setHome(@Nullable BlockPos pos) {
        home = pos == null ? null : pos.immutable();
        if (home != null) {
            restrictTo(home, RANGE);
        } else {
            clearRestriction();
        }
    }

    /** Whom it's out with, if they're about; or null. */
    @Nullable
    public Player companion() {
        return companion == null ? null : level().getPlayerByUUID(companion);
    }

    public boolean isOutWithSomebody() {
        return companion != null;
    }

    /** It goes along with {@code player}; or, for null, stays where it is and lives there. */
    public void goWith(@Nullable Player player) {
        companion = player == null ? null : player.getUUID();
        setAsleep(false);
        setHome(player == null ? blockPosition() : null);
    }

    /** One that trusts people doesn't mind them, or their tame dogs and cats. */
    @Override
    public boolean isThreat(LivingEntity entity, double range) {
        return !(isTrusting() && (entity instanceof Player || entity instanceof TamableAnimal pet && pet.isTame())) && super.isThreat(entity, range);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Dunes.FENNEC_FOOD);
    }

    @Override
    public boolean canFallInLove() {
        return isTrusting() && super.canFallInLove();
    }

    @Override
    public boolean isBait(ItemStack stack) {
        return isFood(stack);
    }

    @Override
    public boolean wantsBait() {
        return !isTrusting() && super.wantsBait();
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isTrusting()) {
            if (!isFood(stack)) {
                return super.mobInteract(player, hand);
            }
            if (!level().isClientSide()) {
                boolean won = random.nextDouble() < Dunes.fennecTrustChance();
                usePlayerItem(player, hand, stack);
                setAsleep(false);
                playSound(SoundEvents.FOX_EAT, 0.6F, 1.4F);
                setPersistenceRequired();
                if (won) {
                    setTrusting(true);
                    setHome(blockPosition());
                }
                level().broadcastEntityEvent(this, won ? WON_OVER : STILL_WARY);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (stack.isEmpty() && hand == InteractionHand.MAIN_HAND && !player.isSecondaryUseActive()) {
            if (!level().isClientSide()) {
                boolean stays = isOutWithSomebody();
                goWith(stays ? null : player);
                playSound(Dunes.FENNEC_CHIRP.get(), 0.8F, getVoicePitch());
                player.displayClientMessage(Component.translatable(stays ? "entity.reikosfarming.fennec_fox.stays" : "entity.reikosfarming.fennec_fox.comes_along", getDisplayName()), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    /** One bred by hand trusts people from the start, and lives where its mother does. */
    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        AgeableMob young = super.getBreedOffspring(level, otherParent);
        if (young instanceof FennecFoxEntity kit) {
            kit.setTrusting(isTrusting());
            kit.setHome(home != null ? home : blockPosition());
            kit.setPersistenceRequired();
        }
        return young;
    }

    // --- What it does with itself

    /** Whether it's awake, and nothing's the matter. */
    public boolean isUpAndAbout() {
        return isOut() && !isAsleep() && !isFleeing() && !isInLove() && !isPassenger() && !isLeashed() && !isInWater();
    }

    /** Whether it's sitting. Works on the client too. */
    public boolean isSitting() {
        return entityData.get(DATA_SITTING);
    }

    private void setSitting(boolean sitting) {
        entityData.set(DATA_SITTING, sitting);
    }

    /** Whether its ears are up. Works on the client too. */
    public boolean isListening() {
        return entityData.get(DATA_LISTENING);
    }

    private void setListening(boolean listening) {
        entityData.set(DATA_LISTENING, listening);
    }

    /** Whether it's digging. Works on the client too. */
    public boolean isDigging() {
        return entityData.get(DATA_DIGGING);
    }

    private void setDigging(boolean digging) {
        entityData.set(DATA_DIGGING, digging);
    }

    @Override
    public boolean isStalking() {
        return false;
    }

    public boolean isHunting() {
        return isUpAndAbout() && !isBaby() && level().getGameTime() >= nextHunt;
    }

    /** Whether it'd eat {@code entity}. */
    public boolean isPrey(LivingEntity entity) {
        return entity.getType().is(Dunes.FENNEC_PREY) && Predators.isFairGame(entity) && !(entity instanceof CrawlyEntity crawly && crawly.isTrusting());
    }

    private void caught(LivingEntity prey) {
        caught++;
        nextHunt = level().getGameTime() + HUNT_REST;
        heal(2.0F);
        playSound(SoundEvents.FOX_BITE, 0.6F, 1.5F);
    }

    public int caught() {
        return caught;
    }

    // --- What it hears under the sand

    /** How many buried things it has shown people. Not saved. */
    public int pointed() {
        return pointed;
    }

    /** How many things it has dug up. Not saved. */
    public int finds() {
        return finds;
    }

    /** The nearest buried thing within {@code fennecHearing} blocks that it hasn't shown anyone yet and can get to, or null. */
    @Nullable
    public BlockPos hears() {
        int radius = Dunes.fennecHearing();
        if (radius <= 0) {
            return null;
        }
        List<BlockPos> heard = Dunes.buried(level(), blockPosition(), radius, HEARS_UP);
        if (shown != null && level().getBlockState(shown).is(Dunes.FENNEC_HEARS)) {
            heard.remove(shown);
        }
        heard.sort(Comparator.comparingDouble(pos -> pos.distSqr(blockPosition())));
        for (BlockPos pos : heard.subList(0, Math.min(6, heard.size()))) {
            Path way = wayTo(pos);
            if (way != null && way.canReach()) {
                return pos;
            }
        }
        return null;
    }

    /** The way to a spot it can stand at within a step of {@code pos}: beside it, on it, or on the sand over it if it's deep. */
    @Nullable
    private Path wayTo(BlockPos pos) {
        Path beside = WayThere.planBeside(this, pos.above(), 1);
        if (beside != null && beside.canReach()) {
            return beside;
        }
        BlockPos.MutableBlockPos over = pos.mutable().move(0, 1, 0);
        for (int up = 0; up < HEARS_UP && !level().getBlockState(over).getCollisionShape(level(), over).isEmpty(); up++) {
            over.move(0, 1, 0);
        }
        return WayThere.planBeside(this, over.immutable(), 0);
    }

    /** It digs at the ground by {@code pos}, sand flying. */
    private void scratch(BlockPos pos) {
        BlockPos under = level().getBlockState(pos).isAir() ? getOnPos() : pos;
        BlockState state = level().getBlockState(under);
        if (level() instanceof ServerLevel level && !state.isAir()) {
            Vec3 paws = position().add(Vec3.directionFromRotation(0.0F, getYRot()).scale(0.35));
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), paws.x, paws.y + 0.1, paws.z, 5, 0.12, 0.05, 0.12, 0.08);
            playSound(state.getSoundType(level, under, this).getHitSound(), 0.4F, 1.3F);
        }
    }

    /** Whether it could turn something up where it is: it trusts somebody, it's been long enough, and there's sand under it. */
    public boolean canDigUp() {
        return isTrusting() && !isBaby() && isUpAndAbout() && onGround() && Dunes.fennecDigTime() > 0 && level().getGameTime() >= nextFind
                && level().getBlockState(getOnPos()).is(Dunes.FENNEC_DIGS_IN);
    }

    /** Something comes up out of the sand. Returns what. */
    public List<ItemStack> digUp(ServerLevel level) {
        List<ItemStack> found = DesertAnimals.roll(level, Dunes.FENNEC_DIGGING, this);
        found.forEach(this::spawnAtLocation);
        finds++;
        nextFind = level.getGameTime() + Dunes.fennecDigTime();
        playSound(Dunes.FENNEC_CHIRP.get(), 0.8F, getVoicePitch() * 1.1F);
        return found;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            sleeping.tick(isAsleep());
            sitting.tick(isSitting() && !isAsleep());
            listening.tick(isListening());
            digging.tick(isDigging());
            bounding.tick(!onGround() && !isInWater() && getDeltaMovement().horizontalDistanceSqr() > 0.01);
            return;
        }
        if (nextFind == 0L) {
            nextFind = level().getGameTime() + Math.max(1, Dunes.fennecDigTime() / 2);
        }
        if (isAsleep() || isFleeing()) {
            setSitting(false);
            setListening(false);
            setDigging(false);
        }
    }

    @Override
    public float getSleep(float partialTick) {
        return sleeping.at(partialTick);
    }

    @Override
    public float getSitting(float partialTick) {
        return sitting.at(partialTick);
    }

    @Override
    public float getCrouch(float partialTick) {
        return 0.0F;
    }

    @Override
    public float getSpring(float partialTick) {
        return bounding.at(partialTick);
    }

    @Override
    public float getListening(float partialTick) {
        return listening.at(partialTick);
    }

    @Override
    public float getDigging(float partialTick) {
        return digging.at(partialTick);
    }

    // --- The rest

    @Override
    public void handleEntityEvent(byte id) {
        if (id == STILL_WARY) {
            puff(ParticleTypes.SMOKE);
        } else if (id == WON_OVER) {
            puff(ParticleTypes.HEART);
        } else {
            super.handleEntityEvent(id);
        }
    }

    private void puff(ParticleOptions particle) {
        for (int i = 0; i < 6; i++) {
            level().addParticle(particle, getRandomX(1.0), getRandomY() + 0.3, getRandomZ(1.0), random.nextGaussian() * 0.02,
                    random.nextGaussian() * 0.02, random.nextGaussian() * 0.02);
        }
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() || isListening() ? null : Dunes.FENNEC_CHIRP.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Dunes.FENNEC_SQUEAL.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Dunes.FENNEC_SQUEAL.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.03F, 1.7F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Trusting", isTrusting());
        if (home != null) {
            tag.put("Home", NbtUtils.writeBlockPos(home));
        }
        if (companion != null) {
            tag.putUUID("Companion", companion);
        }
        if (shown != null) {
            tag.put("Shown", NbtUtils.writeBlockPos(shown));
        }
        tag.putLong("NextFind", nextFind);
        tag.putLong("NextHunt", nextHunt);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setTrusting(tag.getBoolean("Trusting"));
        setHome(NbtUtils.readBlockPos(tag, "Home").orElse(null));
        companion = tag.hasUUID("Companion") ? tag.getUUID("Companion") : null;
        shown = NbtUtils.readBlockPos(tag, "Shown").orElse(null);
        nextFind = tag.getLong("NextFind");
        nextHunt = tag.getLong("NextHunt");
    }

    // --- Goals

    /** Out with somebody who's standing about, it sits down and waits for them. */
    private final class WaitGoal extends Goal {
        private int still;

        WaitGoal() {
            setFlags(EnumSet.of(Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            Player with = companion();
            boolean idle = with != null && onGround() && getNavigation().isDone() && !isDigging() && !isFleeing() && !isInWater()
                    && distanceToSqr(with) < FOLLOW_FAR * FOLLOW_FAR;
            still = idle ? still + 1 : 0;
            return still > 20;
        }

        @Override
        public void start() {
            setSitting(true);
        }

        @Override
        public void stop() {
            setSitting(false);
            still = 0;
        }
    }

    /** It keeps up with whoever it's out with. */
    private final class KeepUpGoal extends Goal {
        private int repath;

        KeepUpGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            Player with = companion();
            return with != null && !with.isSpectator() && !isPassenger() && !isLeashed() && distanceToSqr(with) > FOLLOW_FAR * FOLLOW_FAR;
        }

        @Override
        public boolean canContinueToUse() {
            Player with = companion();
            return with != null && !isPassenger() && distanceToSqr(with) > FOLLOW_NEAR * FOLLOW_NEAR;
        }

        @Override
        public void start() {
            repath = 0;
        }

        @Override
        public void tick() {
            Player with = companion();
            if (with == null || --repath > 0) {
                return;
            }
            repath = adjustedTickDelay(10);
            if (distanceToSqr(with) > LOST * LOST) {
                catchUp(with);
            } else {
                getNavigation().moveTo(with, distanceToSqr(with) > 100.0 ? 1.5 : 1.15);
            }
        }

        /** Too far behind: it turns up beside them, as a dog does. */
        private void catchUp(Player with) {
            for (int tries = 0; tries < 10; tries++) {
                BlockPos spot = with.blockPosition().offset(random.nextInt(7) - 3, random.nextInt(3) - 1, random.nextInt(7) - 3);
                if (level().getBlockState(spot.below()).isFaceSturdy(level(), spot.below(), net.minecraft.core.Direction.UP) && level().getFluidState(spot).isEmpty()
                        && level().noCollision(FennecFoxEntity.this, getBoundingBox().move(Vec3.atBottomCenterOf(spot).subtract(position())))) {
                    moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, getYRot(), getXRot());
                    getNavigation().stop();
                    return;
                }
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }

    /** Its ears go up; it runs to what it has heard, digs at it, and waits there for somebody to come. */
    private final class ShowGoal extends Goal {
        @Nullable
        private BlockPos spot;
        @Nullable
        private Path way;
        private int nextLook = 20;
        private int ticks;
        private int dug;
        private int waited;

        ShowGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !isTrusting() || isBaby() || !isUpAndAbout() || !onGround()) {
                return false;
            }
            nextLook = reducedTickDelay(80 + random.nextInt(40));
            spot = hears();
            return spot != null;
        }

        @Override
        public boolean canContinueToUse() {
            return spot != null && isUpAndAbout() && level().getBlockState(spot).is(Dunes.FENNEC_HEARS) && ticks < 600 && waited < WAIT_TIME;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            dug = 0;
            waited = 0;
            way = null;
            getNavigation().stop();
            setListening(true);
        }

        @Override
        public void tick() {
            if (spot == null) {
                return;
            }
            ticks++;
            getLookControl().setLookAt(Vec3.atCenterOf(spot));
            if (ticks < LISTEN_TIME) {
                return;
            }
            if (way == null) {
                way = wayTo(spot);
                if (way == null) {
                    spot = null;
                    return;
                }
                getNavigation().moveTo(way, 1.35);
                return;
            }
            if (dug == 0 && !getNavigation().isDone()) {
                return;
            }
            if (dug < DIG_TIME) {
                if (dug++ == 0) {
                    setListening(false);
                    setDigging(true);
                }
                turnTo(spot);
                if (dug % 6 == 0) {
                    scratch(spot);
                }
                if (dug == DIG_TIME) {
                    setDigging(false);
                    setSitting(true);
                    shown = spot;
                    pointed++;
                    playSound(Dunes.FENNEC_CHIRP.get(), 1.0F, getVoicePitch() * 1.2F);
                    if (level() instanceof ServerLevel level) {
                        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, spot.getX() + 0.5, spot.getY() + 1.1, spot.getZ() + 0.5, 6, 0.3, 0.1, 0.3, 0.0);
                    }
                }
                return;
            }
            waited++;
        }

        private void turnTo(BlockPos pos) {
            double dx = pos.getX() + 0.5 - getX();
            double dz = pos.getZ() + 0.5 - getZ();
            if (dx * dx + dz * dz > 0.05) {
                setYRot((float) (net.minecraft.util.Mth.atan2(dz, dx) * net.minecraft.util.Mth.RAD_TO_DEG) - 90.0F);
                yBodyRot = getYRot();
            }
        }

        @Override
        public void stop() {
            setListening(false);
            setDigging(false);
            setSitting(false);
            getNavigation().stop();
            spot = null;
            nextLook = reducedTickDelay(100);
        }
    }

    /** Every so often it digs in the sand where it is, and turns something up. */
    private final class DigUpGoal extends Goal {
        private int ticks;

        DigUpGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return random.nextInt(reducedTickDelay(20)) == 0 && canDigUp();
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < DIG_TIME && canDigUp();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().stop();
            setDigging(true);
        }

        @Override
        public void tick() {
            if (++ticks % 6 == 0) {
                scratch(getOnPos());
            }
            if (ticks >= DIG_TIME && level() instanceof ServerLevel level) {
                digUp(level);
            }
        }

        @Override
        public void stop() {
            setDigging(false);
        }
    }
}
