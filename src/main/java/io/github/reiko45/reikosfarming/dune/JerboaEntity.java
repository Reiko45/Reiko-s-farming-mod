package io.github.reiko45.reikosfarming.dune;

import io.github.reiko45.reikosfarming.critter.NightCritter;
import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.savanna.Ease;
import io.github.reiko45.reikosfarming.seedgrade.SeedGrading;
import io.github.reiko45.reikosfarming.tractor.SeederEntity;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A jerboa: a mouse on stilts, all hind legs, ears and whiskers, with a tail longer than itself and a black and white tuft on the end of it. See
 * {@link Dunes}.
 *
 * <ul>
 *   <li>It bounds instead of running, and frightened it goes off in zigzags no hunter can follow.</li>
 *   <li>It stuffs its cheeks with seeds: up to {@value #POUCH}, out of your hand or off the ground at night. Then it sows them, one by one,
 *       in empty farmland near where it lives ({@code jerboaSowRadius}).</li>
 *   <li>Seeds out of your hand win it over now and then ({@code jerboaTrustChance}). Touch one that trusts you with an empty hand and it
 *       empties its cheeks. A Wicker Carrier takes it anywhere.</li>
 * </ul>
 */
public class JerboaEntity extends NightCritter {
    /** How many seeds its cheeks hold. */
    public static final int POUCH = 16;
    /** How far from where it lives it goes, in blocks, and how far off it finds seeds lying about. */
    public static final int RANGE = 12;
    public static final int SEED_RANGE = 8;
    /** How long it takes over burying each seed, and stuffing in what it finds, in ticks. */
    public static final int SOW_TIME = 20;
    private static final byte WON_OVER = 18;
    private static final byte STILL_WARY = 6;
    private static final List<String> COATS = List.of("sand", "rufous", "grey");
    private static final EntityDataAccessor<Boolean> DATA_TRUSTING = SynchedEntityData.defineId(JerboaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_NIBBLING = SynchedEntityData.defineId(JerboaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<ItemStack> DATA_POUCH = SynchedEntityData.defineId(JerboaEntity.class, EntityDataSerializers.ITEM_STACK);

    @Nullable
    private BlockPos home;
    private int nibbleTicks;
    /** Which side it jinks to next. */
    private boolean jinkLeft;
    private int hopIn;
    /** How many seeds it has sown. Not saved. */
    private int sown;
    /** Client side: how far it is into each pose. */
    private final Ease sleeping = new Ease(0.05F);
    private final Ease bounding = new Ease(0.3F);
    private final Ease nibbling = new Ease(0.12F);

    public JerboaEntity(EntityType<? extends JerboaEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.SAFE_FALL_DISTANCE, 8.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void addOwnGoals(GoalSelector goals) {
        goals.addGoal(4, new GatherGoal());
        goals.addGoal(5, new SowGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TRUSTING, false);
        builder.define(DATA_NIBBLING, false);
        builder.define(DATA_POUCH, ItemStack.EMPTY);
    }

    @Override
    public List<String> variantNames() {
        return COATS;
    }

    @Override
    protected int wildVariant(RandomSource random) {
        int roll = random.nextInt(8);
        return roll == 0 ? 2 : roll < 3 ? 1 : 0;
    }

    // --- Trust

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

    @Override
    public boolean isThreat(LivingEntity entity, double range) {
        return !(isTrusting() && entity instanceof Player) && super.isThreat(entity, range);
    }

    /** What it follows, and breeds on: not the seeds it carries, or there'd be no giving it any. */
    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Dunes.JERBOA_FOOD);
    }

    @Override
    public boolean canFallInLove() {
        return isTrusting() && super.canFallInLove();
    }

    @Override
    public boolean isBait(ItemStack stack) {
        return isFood(stack) || SeederEntity.canSow(stack);
    }

    @Override
    public boolean wantsBait() {
        return !isTrusting() && super.wantsBait();
    }

    // --- Its cheeks

    /** The seeds in its cheeks. Works on the client too. */
    public ItemStack pouch() {
        return entityData.get(DATA_POUCH);
    }

    public void setPouch(ItemStack seeds) {
        entityData.set(DATA_POUCH, seeds.copy(), true);
    }

    /** How many of {@code seeds} it has room for: only one kind at a time. */
    public int roomFor(ItemStack seeds) {
        if (isBaby() || !SeederEntity.canSow(seeds)) {
            return 0;
        }
        ItemStack pouch = pouch();
        return pouch.isEmpty() ? Math.min(POUCH, seeds.getMaxStackSize()) : ItemStack.isSameItemSameComponents(pouch, seeds) ? POUCH - pouch.getCount() : 0;
    }

    /** It takes as many of {@code seeds} as it has room for. Returns how many. */
    public int stuff(ItemStack seeds) {
        int taken = Math.min(seeds.getCount(), roomFor(seeds));
        if (taken > 0) {
            ItemStack pouch = pouch();
            setPouch(seeds.copyWithCount(pouch.getCount() + taken));
            nibble();
            playSound(Dunes.JERBOA_NIBBLE.get(), 0.7F, getVoicePitch());
        }
        return taken;
    }

    /** It sits up with something in its paws for a moment. */
    private void nibble() {
        nibbleTicks = 40;
        entityData.set(DATA_NIBBLING, true);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean seeds = roomFor(stack) > 0;
        if (seeds || !isTrusting() && isFood(stack)) {
            if (!level().isClientSide()) {
                boolean tried = !isTrusting();
                boolean won = tried && random.nextDouble() < Dunes.jerboaTrustChance();
                setAsleep(false);
                setPersistenceRequired();
                if (seeds) {
                    int taken = stuff(stack);
                    stack.consume(taken, player);
                } else {
                    usePlayerItem(player, hand, stack);
                    nibble();
                    playSound(Dunes.JERBOA_NIBBLE.get(), 0.7F, getVoicePitch());
                }
                if (won) {
                    setTrusting(true);
                    setHome(blockPosition());
                }
                if (tried) {
                    level().broadcastEntityEvent(this, won ? WON_OVER : STILL_WARY);
                } else {
                    player.displayClientMessage(Component.translatable("entity.reikosfarming.jerboa.pouch", getDisplayName(), pouch().getCount(), pouch().getHoverName()), true);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (isTrusting() && stack.isEmpty() && hand == InteractionHand.MAIN_HAND && !pouch().isEmpty()) {
            if (!level().isClientSide()) {
                spawnAtLocation(pouch());
                setPouch(ItemStack.EMPTY);
                nibble();
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override
    protected void dropEquipment() {
        super.dropEquipment();
        if (!pouch().isEmpty()) {
            spawnAtLocation(pouch());
            setPouch(ItemStack.EMPTY);
        }
    }

    /** One bred by hand trusts people from the start. */
    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        AgeableMob young = super.getBreedOffspring(level, otherParent);
        if (young instanceof JerboaEntity pup) {
            pup.setTrusting(isTrusting());
            pup.setHome(home);
            pup.setPersistenceRequired();
        }
        return young;
    }

    // --- Sowing

    public int sown() {
        return sown;
    }

    /** Whether it's awake, and nothing's the matter. */
    public boolean isUpAndAbout() {
        return isOut() && !isAsleep() && !isFleeing() && !isInLove() && !isPassenger() && !isLeashed() && !isInWater();
    }

    /** Whether what's in its cheeks would grow at {@code spot}: bare farmland, or whatever else those seeds like. */
    public boolean canSowAt(BlockPos spot) {
        return level().isEmptyBlock(spot) && level().getBlockState(spot.below()).getBlock() instanceof FarmBlock
                && pouch().getItem() instanceof BlockItem seed && seed.getBlock().defaultBlockState().canSurvive(level(), spot);
    }

    /** The nearest empty farmland within {@code jerboaSowRadius} blocks it can get to, or null. */
    @Nullable
    public BlockPos findPlot() {
        int radius = Dunes.jerboaSowRadius();
        if (radius <= 0 || pouch().isEmpty()) {
            return null;
        }
        BlockPos at = blockPosition();
        List<BlockPos> plots = BlockPos.betweenClosedStream(at.offset(-radius, -2, -radius), at.offset(radius, 2, radius)).filter(this::canSowAt).map(BlockPos::immutable)
                .sorted(Comparator.comparingDouble(pos -> pos.distSqr(at))).limit(4).toList();
        for (BlockPos plot : plots) {
            Path way = WayThere.plan(this, plot, 1);
            if (way != null && way.canReach()) {
                return plot;
            }
        }
        return null;
    }

    /** It pokes a seed into the ground at {@code spot}. Returns whether it did. */
    public boolean sowAt(ServerLevel level, BlockPos spot) {
        ItemStack seeds = pouch();
        if (!canSowAt(spot) || !(seeds.getItem() instanceof BlockItem seed)) {
            return false;
        }
        BlockState plant = seed.getBlock().defaultBlockState();
        level.setBlock(spot, plant, Block.UPDATE_ALL_IMMEDIATE);
        level.gameEvent(GameEvent.BLOCK_PLACE, spot, GameEvent.Context.of(this, plant));
        SeedGrading.sown(level, spot, plant.getBlock(), seeds);
        level.playSound(null, spot, SoundEvents.CROP_PLANTED, SoundSource.NEUTRAL, 0.8F, 1.2F);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, seeds.copyWithCount(1)), spot.getX() + 0.5, spot.getY() + 0.1, spot.getZ() + 0.5, 4, 0.1, 0.05, 0.1, 0.03);
        setPouch(seeds.getCount() > 1 ? seeds.copyWithCount(seeds.getCount() - 1) : ItemStack.EMPTY);
        sown++;
        return true;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            sleeping.tick(isAsleep());
            bounding.tick(!onGround() && !isInWater() && !isPassenger());
            nibbling.tick(entityData.get(DATA_NIBBLING));
            return;
        }
        if (nibbleTicks > 0 && --nibbleTicks == 0) {
            entityData.set(DATA_NIBBLING, false);
        }
        if (hopIn > 0) {
            hopIn--;
        }
        if (onGround() && hopIn <= 0 && !isAsleep() && !isInWater() && !isPassenger() && !isLeashed() && !getNavigation().isDone()) {
            hop();
        }
    }

    /** It bounds the way it's going: long, high and to one side and then the other if it's frightened. */
    private void hop() {
        Path path = getNavigation().getPath();
        if (path == null || path.isDone()) {
            return;
        }
        Vec3 way = path.getNextEntityPos(this).subtract(position()).multiply(1.0, 0.0, 1.0);
        if (way.lengthSqr() < 0.09) {
            return;
        }
        boolean frightened = isFleeing();
        if (!frightened && way.length() < 0.8) {
            return;
        }
        double turn = frightened ? (jinkLeft ? 0.7 : -0.7) : 0.0;
        jinkLeft = !jinkLeft;
        Vec3 along = way.normalize().yRot((float) turn).scale(frightened ? 0.42 : 0.2);
        setDeltaMovement(along.x, frightened ? 0.4 : 0.26, along.z);
        setYRot((float) (Mth.atan2(along.z, along.x) * Mth.RAD_TO_DEG) - 90.0F);
        hasImpulse = true;
        hopIn = frightened ? 2 : 4;
        playSound(SoundEvents.RABBIT_JUMP, 0.15F, 1.6F);
    }

    /** How far it's rolled up asleep, 0 to 1. Client side. */
    public float getSleep(float partialTick) {
        return sleeping.at(partialTick);
    }

    /** How far it's off the ground at full stretch, 0 to 1. Client side. */
    public float getBound(float partialTick) {
        return bounding.at(partialTick);
    }

    /** How far it's sitting up with something in its paws, 0 to 1. Client side. */
    public float getNibbling(float partialTick) {
        return nibbling.at(partialTick);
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
        for (int i = 0; i < 5; i++) {
            level().addParticle(particle, getRandomX(1.0), getRandomY() + 0.3, getRandomZ(1.0), random.nextGaussian() * 0.02,
                    random.nextGaussian() * 0.02, random.nextGaussian() * 0.02);
        }
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() ? null : Dunes.JERBOA_CHIRP.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Dunes.JERBOA_SQUEAK.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Dunes.JERBOA_SQUEAK.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Trusting", isTrusting());
        if (home != null) {
            tag.put("Home", NbtUtils.writeBlockPos(home));
        }
        if (!pouch().isEmpty()) {
            tag.put("Pouch", pouch().save(registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setTrusting(tag.getBoolean("Trusting"));
        setHome(NbtUtils.readBlockPos(tag, "Home").orElse(null));
        setPouch(tag.contains("Pouch") ? ItemStack.parse(registryAccess(), tag.getCompound("Pouch")).orElse(ItemStack.EMPTY) : ItemStack.EMPTY);
    }

    // --- Goals

    /** It hops over to seeds lying about, and stuffs them in its cheeks. */
    private final class GatherGoal extends Goal {
        @Nullable
        private ItemEntity seeds;
        private int nextLook;
        private int ticks;

        GatherGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !isUpAndAbout() || !(level() instanceof ServerLevel level) || !EventHooks.canEntityGrief(level, JerboaEntity.this)) {
                return false;
            }
            nextLook = reducedTickDelay(30);
            seeds = level.getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(SEED_RANGE, 3.0, SEED_RANGE),
                            item -> item.isAlive() && !item.hasPickUpDelay() && roomFor(item.getItem()) > 0)
                    .stream().min(Comparator.comparingDouble((Entity item) -> distanceToSqr(item))).orElse(null);
            return seeds != null;
        }

        @Override
        public boolean canContinueToUse() {
            return seeds != null && seeds.isAlive() && isUpAndAbout() && roomFor(seeds.getItem()) > 0 && ticks < 200;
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
        public void tick() {
            ticks++;
            if (seeds == null) {
                return;
            }
            getLookControl().setLookAt(seeds, 30.0F, 40.0F);
            if (distanceToSqr(seeds) > 1.0) {
                if (ticks % 10 == 1) {
                    getNavigation().moveTo(getNavigation().createPath(seeds.blockPosition(), 0), 1.1);
                }
                return;
            }
            ItemStack stack = seeds.getItem().copy();
            stack.shrink(stuff(stack));
            if (stack.isEmpty()) {
                seeds.discard();
            } else {
                seeds.setItem(stack);
            }
            getNavigation().stop();
            seeds = null;
        }

        @Override
        public void stop() {
            seeds = null;
            nextLook = reducedTickDelay(40);
        }
    }

    /** With its cheeks full it goes from one bare bit of farmland to the next, burying a seed in each. */
    private final class SowGoal extends Goal {
        @Nullable
        private BlockPos plot;
        private int nextLook;
        private int ticks;
        private int digging;

        SowGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || pouch().isEmpty() || !isUpAndAbout() || !(level() instanceof ServerLevel level)
                    || !EventHooks.canEntityGrief(level, JerboaEntity.this)) {
                return false;
            }
            nextLook = reducedTickDelay(40);
            plot = findPlot();
            return plot != null;
        }

        @Override
        public boolean canContinueToUse() {
            return plot != null && isUpAndAbout() && ticks < 200 && canSowAt(plot);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            digging = 0;
        }

        @Override
        public void tick() {
            ticks++;
            if (plot == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            Vec3 there = Vec3.atBottomCenterOf(plot);
            getLookControl().setLookAt(there.x, there.y, there.z);
            if (position().distanceToSqr(there) > 1.3 * 1.3) {
                if (ticks % 10 == 1) {
                    getNavigation().moveTo(getNavigation().createPath(plot, 0), 1.0);
                }
                return;
            }
            getNavigation().stop();
            if (++digging >= SOW_TIME) {
                sowAt(level, plot);
                plot = null;
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
            plot = null;
            nextLook = reducedTickDelay(10);
        }
    }
}
