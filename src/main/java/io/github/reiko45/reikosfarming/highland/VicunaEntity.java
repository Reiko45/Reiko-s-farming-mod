package io.github.reiko45.reikosfarming.highland;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.crag.CragAnimal;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.ranch.RangeGame;
import io.github.reiko45.reikosfarming.shearing.Shearing;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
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
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.neoforged.neoforge.common.IShearable;

/**
 * A vicuña: the llama's small wild cousin, cinnamon above and white below, with a long neck, great dark eyes and a silky white bib. See
 * {@link Highlands}.
 *
 * <ul>
 *   <li>Its fleece is the finest there is, and it takes {@code vicunaWoolTime} ticks to grow. A wild one won't let anybody near enough
 *       to shear it, so people have always gone about it together: they string a {@link ChaccuRopeBlock Chaccu Rope} round the herd. A
 *       vicuña won't go under one or over it, and with the rope all round it ({@link #isRoundedUp()}) it stands quite still, gives more
 *       fiber than at any other time, and as often as not doesn't mind people so much afterwards ({@code vicunaCalmChance}).</li>
 *   <li>A herd goes to the same heap to leave its dung. Yours do too: {@link Composting#MANURE Manure}, all in the one place.</li>
 *   <li>It hums to the others, and whistles when it takes fright.</li>
 * </ul>
 */
public class VicunaEntity extends CragAnimal implements IShearable {
    /** How far off a rope may be and still hem it in, in blocks. */
    public static final int ROPE_REACH = 10;
    /** How many ways it looks for one, how many of them must be shut, and how many of those with rope. */
    private static final int WAYS = 16;
    private static final int SHUT = 14;
    private static final int ROPED = 8;
    /** How long it is between its visits to the dung heap, in ticks. */
    public static final int DUNG_TIME = 24000;
    /** How far off the herd's heap can be. */
    public static final double HEAP_REACH = 32.0;
    private static final List<String> COATS = List.of("cinnamon", "fawn");
    private static final EntityDataAccessor<Boolean> DATA_FLEECED = SynchedEntityData.defineId(VicunaEntity.class, EntityDataSerializers.BOOLEAN);

    /** Ticks till its fleece has grown back, and till it next goes to the heap. */
    private int woolTime;
    private int dungTime;
    /** Where it leaves its dung, or null. */
    @Nullable
    private BlockPos heap;
    /** Whether it was hemmed in when it last looked round, and when that was. Not saved. */
    private boolean roundedUp;
    private long lookedRound = -100L;

    public VicunaEntity(EntityType<? extends VicunaEntity> type, Level level) {
        super(type, level);
        dungTime = DUNG_TIME / 4 + random.nextInt(DUNG_TIME / 2);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return baseAttributes().add(Attributes.MAX_HEALTH, 14.0).add(Attributes.MOVEMENT_SPEED, 0.26);
    }

    @Override
    protected void addOwnGoals(GoalSelector goals) {
        goals.addGoal(6, new DungGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FLEECED, true);
    }

    @Override
    public List<String> coatNames() {
        return COATS;
    }

    @Override
    protected int wildCoat(RandomSource random) {
        return random.nextInt(4) == 0 ? 1 : 0;
    }

    /** It lives up there on the flat, and has no head for ledges. */
    @Override
    protected boolean leapsLedges() {
        return false;
    }

    @Override
    public int getMaxFallDistance() {
        return 4;
    }

    // --- The rope

    /** A vicuña looks for its way on foot, and takes a Chaccu Rope for a fence. */
    @Override
    protected PathNavigation createNavigation(Level level) {
        return new GroundPathNavigation(this, level) {
            @Override
            protected PathFinder createPathFinder(int maxVisitedNodes) {
                nodeEvaluator = new RopeShyEvaluator();
                nodeEvaluator.setCanPassDoors(true);
                return new PathFinder(nodeEvaluator, maxVisitedNodes);
            }
        };
    }

    private static final class RopeShyEvaluator extends WalkNodeEvaluator {
        private final BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();

        @Override
        public PathType getPathType(PathfindingContext context, int x, int y, int z) {
            return context.getBlockState(at.set(x, y, z)).is(Highlands.CHACCU_ROPE.get()) ? PathType.FENCE : super.getPathType(context, x, y, z);
        }
    }

    /**
     * Whether it's in a ring of rope: there's rope (or a wall or a fence, here and there) nearly every way it looks, within
     * {@value #ROPE_REACH} blocks. It looks round once a second.
     */
    public boolean isRoundedUp() {
        long now = level().getGameTime();
        if (now - lookedRound >= 20L) {
            lookedRound = now;
            roundedUp = looksRoundedUp();
        }
        return roundedUp;
    }

    private boolean looksRoundedUp() {
        int shut = 0;
        int roped = 0;
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int way = 0; way < WAYS; way++) {
            double angle = way * Mth.TWO_PI / WAYS;
            double dx = Math.cos(angle) * 0.5;
            double dz = Math.sin(angle) * 0.5;
            look:
            for (int step = 1; step <= ROPE_REACH * 2; step++) {
                for (int y = -1; y <= 1; y++) {
                    at.set(getX() + dx * step, getY() + 0.1 + y, getZ() + dz * step);
                    BlockState state = level().getBlockState(at);
                    if (state.is(Highlands.CHACCU_ROPE.get())) {
                        shut++;
                        roped++;
                        break look;
                    }
                    if (y == 0 && (state.is(BlockTags.FENCES) || state.is(BlockTags.WALLS) || state.is(BlockTags.FENCE_GATES))) {
                        shut++;
                        break look;
                    }
                }
            }
        }
        return shut >= SHUT && roped >= ROPED;
    }

    /** With the rope round it, it knows when it's beaten: nobody frightens it. */
    @Override
    public boolean scares(LivingEntity entity) {
        return !(entity instanceof Player && !isBolting() && isRoundedUp()) && super.scares(entity);
    }

    // --- Its fleece

    /** Whether it has its fleece. Works on the client too. */
    public boolean isFleeced() {
        return entityData.get(DATA_FLEECED);
    }

    public void setFleeced(boolean fleeced) {
        entityData.set(DATA_FLEECED, fleeced);
        woolTime = fleeced ? 0 : Highlands.vicunaWoolTime();
    }

    /** Whether shears could have its fleece now: it's grown, has it, isn't sick, and stands for it. */
    public boolean canShear() {
        return isAlive() && !isBaby() && isFleeced() && !AnimalCare.isSick(this) && (isTame() || isRoundedUp());
    }

    @Override
    public boolean isShearable(@Nullable Player player, ItemStack item, Level level, BlockPos pos) {
        return canShear();
    }

    /** It gives up its fleece. Rounded up it gives one more, and if it was wild it may be less so from now on. */
    @Override
    public List<ItemStack> onSheared(@Nullable Player player, ItemStack item, Level level, BlockPos pos) {
        if (level.isClientSide() || !canShear()) {
            return List.of();
        }
        boolean ring = isRoundedUp();
        ItemStack fiber = new ItemStack(Highlands.VICUNA_FIBER.get(), 1 + (ring ? 1 : 0) + (isTame() ? AnimalCare.extraWool(this) : 0));
        setFleeced(false);
        level.playSound(null, this, SoundEvents.SHEEP_SHEAR, player == null ? SoundSource.BLOCKS : SoundSource.PLAYERS, 1.0F, 1.1F);
        FarmLedger.recordGoods(this, player, fiber);
        if (level instanceof ServerLevel server) {
            server.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, fiber), getX(), getY(0.6), getZ(), 10, 0.25, 0.2, 0.25, 0.03);
        }
        if (ring && !isTame() && random.nextDouble() < Highlands.vicunaCalmChance()) {
            setTame(true);
            setPersistenceRequired();
            level.broadcastEntityEvent(this, (byte) 7);
        }
        return List.of(fiber);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!Shearing.isShears(stack) || isBaby()) {
            return super.mobInteract(player, hand);
        }
        if (!level().isClientSide()) {
            if (canShear()) {
                for (ItemStack fiber : onSheared(player, stack, level(), blockPosition())) {
                    spawnAtLocation(fiber, 0.8F);
                }
                stack.hurtAndBreak(1, player, getSlotForHand(hand));
            } else {
                player.displayClientMessage(Component.translatable("entity.reikosfarming.vicuna."
                        + (!isFleeced() ? "shorn" : AnimalCare.isSick(this) ? "sick" : "wild")), true);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        if (!isFleeced() && !isBaby()) {
            woolTime -= RangeGame.saltedToday(this) ? 2 : 1;
            if (woolTime <= 0) {
                setFleeced(true);
            }
        }
        if (dungTime > 0) {
            dungTime--;
        }
    }

    // --- The dung heap

    /** Where it leaves its dung, or null if it hasn't settled on a place. */
    @Nullable
    public BlockPos getHeap() {
        return heap;
    }

    public void setHeap(@Nullable BlockPos pos) {
        heap = pos == null ? null : pos.immutable();
    }

    /** It needs to go to the heap in {@code ticks}. */
    public void setDungTime(int ticks) {
        dungTime = ticks;
    }

    /** The heap the herd uses: its own, or another's nearby, or else a new one where it stands. */
    private BlockPos chooseHeap() {
        if (heap != null && heap.closerToCenterThan(position(), HEAP_REACH)) {
            return heap;
        }
        for (VicunaEntity other : level().getEntitiesOfClass(VicunaEntity.class, getBoundingBox().inflate(HEAP_REACH, 12.0, HEAP_REACH), other -> other != this)) {
            if (other.heap != null && other.heap.closerToCenterThan(position(), HEAP_REACH)) {
                return other.heap;
            }
        }
        return blockPosition();
    }

    // --- The rest

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Highlands.VICUNA_FOOD);
    }

    /** It lives where the nights are freezing: that's what the fleece is for. */
    @Override
    public boolean canFreeze() {
        return !isFleeced() && super.canFreeze();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return Highlands.VICUNA_HUM.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 260;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Highlands.VICUNA_WHISTLE.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Highlands.VICUNA_WHISTLE.get();
    }

    @Override
    protected SoundEvent leapSound() {
        return SoundEvents.LLAMA_STEP;
    }

    @Override
    public void bolt(net.minecraft.world.phys.Vec3 from) {
        if (!isBolting()) {
            playSound(Highlands.VICUNA_WHISTLE.get(), 1.0F, getVoicePitch());
        }
        super.bolt(from);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.LLAMA_STEP, 0.15F, 1.2F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Fleeced", isFleeced());
        tag.putInt("WoolTime", woolTime);
        tag.putInt("DungTime", dungTime);
        if (heap != null) {
            tag.put("Heap", NbtUtils.writeBlockPos(heap));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Fleeced")) {
            setFleeced(tag.getBoolean("Fleeced"));
            woolTime = tag.getInt("WoolTime");
            dungTime = tag.getInt("DungTime");
        }
        heap = NbtUtils.readBlockPos(tag, "Heap").orElse(null);
    }

    /** One of yours that needs to goes where the herd goes, and leaves its Manure there. */
    private final class DungGoal extends Goal {
        @Nullable
        private BlockPos to;
        private int ticks;

        DungGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (dungTime > 0 || !isTame() || isBaby() || isBolting() || isLeashed() || isInLove() || !onGround()) {
                return false;
            }
            to = chooseHeap();
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return to != null && dungTime <= 0 && !isBolting() && !isLeashed();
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
            if (to == null || dungTime > 0 || !(level() instanceof ServerLevel level)) {
                return;
            }
            boolean there = to.closerToCenterThan(position(), 1.8);
            if (!there && ticks++ < 400) {
                if (ticks % 20 == 1) {
                    getNavigation().moveTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5, 1.0);
                }
                return;
            }
            getNavigation().stop();
            setHeap(there ? to : blockPosition()); // no getting to it: it starts another
            dungTime = DUNG_TIME + random.nextInt(1200) - 600;
            spawnAtLocation(Composting.MANURE.get());
            playSound(SoundEvents.ROOTED_DIRT_PLACE, 0.4F, 1.1F);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ROOTED_DIRT.defaultBlockState()), getX(), getY() + 0.1, getZ(), 6, 0.15, 0.05, 0.15, 0.02);
        }

        @Override
        public void stop() {
            to = null;
            getNavigation().stop();
        }
    }
}
