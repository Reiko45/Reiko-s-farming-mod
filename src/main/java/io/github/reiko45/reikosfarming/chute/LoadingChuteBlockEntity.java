package io.github.reiko45.reikosfarming.chute;

import com.reiko.cars.trailer.Livestock;
import com.reiko.cars.trailer.TrailerEntity;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.dog.Herding;
import io.github.reiko45.reikosfarming.dog.Pens;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What a Loading Chute does: drives a pen's animals up into a livestock trailer backed up to its mouth, or lets a trailer's
 * animals down into the pen, a few seconds at a time. A job isn't saved: a chute that's unloaded mid-way just stops, and
 * its gate comes down.
 *
 * <p>The pen is the ground behind the chute that its fence closes in, found as a Farm Dog finds a trough's pen
 * ({@link Pens}), as far as {@code loadingChuteRadius} blocks each way. The trailer is any of Reiko's Car Mod's trailers
 * that carry livestock, standing still with its back to the chute's mouth, its ramp's length away at most. The animals are
 * the ones in the car mod's {@code reikocars:livestock} tag.
 */
public class LoadingChuteBlockEntity extends BlockEntity {
    /** How often a load's animals are driven on, and checked for having reached the chute, in ticks. */
    public static final int STEP = 5;
    /** How long a load goes on before the chute gives up on the animals that haven't come, in ticks. */
    public static final int LOAD_TICKS = 600;
    /** Ticks between one animal and the next coming down the chute. */
    public static final int UNLOAD_GAP = 8;
    /** How close an animal must come to the back of the chute to go up it, across the ground, in blocks. */
    public static final double ARRIVE = 1.75;
    /** How much further than its ramp's length a trailer's back may be from the chute's mouth, in blocks. */
    public static final double MOUTH_SLACK = 1.5;
    /** The furthest a trailer may be turned from pointing straight out of the chute, in degrees. */
    public static final double MAX_ANGLE = 45.0;
    /** How far into the pen an animal let out walks on from the chute, in blocks. */
    public static final int WALK_IN = 3;
    /** How fast a walking animal that a Farm Dog's drive doesn't steer goes, as a share of its own speed. */
    private static final double WALK_SPEED = 1.15;

    enum Mode {
        IDLE, LOADING, UNLOADING
    }

    private Mode mode = Mode.IDLE;
    @Nullable
    private UUID trailerId;
    @Nullable
    private UUID playerId;
    /** Loading: the animals on their way to the chute. Unloading: the animals still to come down. */
    private final List<UUID> queue = new ArrayList<>();
    @Nullable
    private Pens.Pen pen;
    private long until;
    private int moved;
    private boolean full;
    private int wait;

    public LoadingChuteBlockEntity(BlockPos pos, BlockState state) {
        super(LoadingChutes.BLOCK_ENTITY.get(), pos, state);
    }

    // ---- where things are

    /** Which way its mouth faces: out of the pen. */
    public Direction facing() {
        return getBlockState().getValue(LoadingChuteBlock.FACING);
    }

    /** The spot in the pen at the back of the chute: where animals come to go up it, and come down to. */
    public BlockPos back() {
        return worldPosition.relative(facing().getOpposite());
    }

    /** The middle of its mouth, on the ground. */
    public Vec3 mouth() {
        Direction facing = facing();
        return Vec3.atBottomCenterOf(worldPosition).add(facing.getStepX() * 0.5, 0.0, facing.getStepZ() * 0.5);
    }

    /** True while it's loading or unloading. */
    public boolean isBusy() {
        return mode != Mode.IDLE;
    }

    /** How far each way the chute's pen may reach. */
    public static int radius() {
        return Config.SPEC.isLoaded() ? Config.LOADING_CHUTE_RADIUS.get() : Config.LOADING_CHUTE_RADIUS.getDefault();
    }

    /** The pen behind the chute. */
    public Pens.Pen findPen() {
        return Pens.penFrom(level, back(), radius());
    }

    /** True if {@code trailer} carries livestock and stands with its back to this chute's mouth, about in line with it. */
    public boolean isAtMouth(TrailerEntity trailer) {
        if (!trailer.isAlive() || !trailer.trailerType().carriesLivestock()) {
            return false;
        }
        Vec3 mouth = mouth();
        Vec3 rear = trailer.rear();
        double reach = trailer.trailerType().rampLength() / 16.0 + MOUTH_SLACK;
        if (Mth.square(rear.x - mouth.x) + Mth.square(rear.z - mouth.z) > reach * reach || Math.abs(rear.y - mouth.y) > 2.0) {
            return false;
        }
        Direction facing = facing();
        Vec3 forward = trailer.forward();
        return forward.x * facing.getStepX() + forward.z * facing.getStepZ() >= Math.cos(Math.toRadians(MAX_ANGLE));
    }

    /** The livestock trailer backed up to the chute's mouth, if there is one: the nearest, if there are more. */
    @Nullable
    public TrailerEntity trailerAtMouth() {
        Vec3 mouth = mouth();
        List<TrailerEntity> trailers = level.getEntitiesOfClass(TrailerEntity.class, new AABB(mouth, mouth).inflate(10.0, 3.0, 10.0),
                this::isAtMouth);
        return trailers.stream().min(Comparator.comparingDouble(trailer -> trailer.rear().distanceToSqr(mouth))).orElse(null);
    }

    /** The animals in {@code pen} that can go up the chute (and eat {@code food}, unless it's empty), nearest the chute first. */
    public List<Mob> animalsIn(Pens.Pen pen, ItemStack food) {
        int radius = radius();
        BlockPos back = back();
        AABB area = new AABB(back).inflate(radius, 3.0, radius);
        List<Mob> animals = new ArrayList<>(level.getEntitiesOfClass(Mob.class, area,
                mob -> mob.isAlive() && Livestock.is(mob) && !mob.isPassenger() && !mob.isVehicle() && !mob.isLeashed() && pen.contains(mob)
                        && (food.isEmpty() || mob instanceof Animal animal && animal.isFood(food))));
        Vec3 at = Vec3.atBottomCenterOf(back);
        animals.sort(Comparator.comparingDouble(mob -> mob.distanceToSqr(at)));
        return animals;
    }

    /** True if some animal in the pen behind the chute eats {@code stack}. */
    public boolean isFoodInPen(ItemStack stack) {
        return !isBusy() && !stack.isEmpty() && !animalsIn(findPen(), stack).isEmpty();
    }

    // ---- starting a job

    /**
     * Starts driving the pen's animals (those that eat {@code food}, unless it's empty) up the chute into the trailer at its
     * mouth, or tells {@code player} why it can't. Returns true if it started.
     */
    public boolean startLoading(Player player, ItemStack food) {
        TrailerEntity trailer = readyTrailer(player);
        if (trailer == null) {
            return false;
        }
        Pens.Pen found = findPen();
        List<Mob> animals = animalsIn(found, food);
        if (animals.isEmpty()) {
            tell(player, food.isEmpty() ? Component.translatable("block.reikosfarming.loading_chute.no_animals")
                    : Component.translatable("block.reikosfarming.loading_chute.none_eat", food.getHoverName()));
            return false;
        }
        animals.removeIf(mob -> !Livestock.fits(trailer, mob));
        if (animals.isEmpty()) {
            tell(player, Component.translatable("trailer.reikocars.livestock.full"));
            return false;
        }
        begin(Mode.LOADING, trailer, player, found);
        animals.forEach(mob -> queue.add(mob.getUUID()));
        until = level.getGameTime() + LOAD_TICKS;
        tell(player, Component.translatable("block.reikosfarming.loading_chute.loading", animals.size(), trailer.kindName()));
        return true;
    }

    /** Starts letting the trailer's animals down the chute into the pen, or tells {@code player} why it can't. */
    public boolean startUnloading(Player player) {
        TrailerEntity trailer = readyTrailer(player);
        if (trailer == null) {
            return false;
        }
        List<Entity> animals = trailer.animals();
        if (animals.isEmpty()) {
            tell(player, Component.translatable("block.reikosfarming.loading_chute.trailer_empty", trailer.kindName()));
            return false;
        }
        begin(Mode.UNLOADING, trailer, player, findPen());
        animals.forEach(animal -> queue.add(animal.getUUID()));
        until = level.getGameTime() + (long) animals.size() * UNLOAD_GAP + 100;
        tell(player, Component.translatable("block.reikosfarming.loading_chute.unloading", animals.size()));
        return true;
    }

    /** The trailer at the chute's mouth, if {@code player} may use it, it's standing still and the chute's free. */
    @Nullable
    private TrailerEntity readyTrailer(Player player) {
        if (isBusy()) {
            tell(player, Component.translatable("block.reikosfarming.loading_chute.busy"));
            return null;
        }
        TrailerEntity trailer = trailerAtMouth();
        if (trailer == null) {
            tell(player, Component.translatable("block.reikosfarming.loading_chute.no_trailer"));
            return null;
        }
        if (!trailer.canBeUsedBy(player)) {
            tell(player, Component.translatable("trailer.reikocars.locked"));
            return null;
        }
        if (trailer.isMoving()) {
            tell(player, Component.translatable("trailer.reikocars.livestock.stop_first"));
            return null;
        }
        BlockPos back = back();
        if (!level.getBlockState(back).getCollisionShape(level, back).isEmpty()) {
            tell(player, Component.translatable("block.reikosfarming.loading_chute.blocked"));
            return null;
        }
        return trailer;
    }

    private void begin(Mode mode, TrailerEntity trailer, Player player, Pens.Pen pen) {
        this.mode = mode;
        this.trailerId = trailer.getUUID();
        this.playerId = player.getUUID();
        this.pen = pen;
        this.queue.clear();
        this.moved = 0;
        this.full = false;
        this.wait = 0;
        setGate(true);
    }

    // ---- the job, tick by tick

    public static void serverTick(Level level, BlockPos pos, BlockState state, LoadingChuteBlockEntity chute) {
        chute.tick((ServerLevel) level);
    }

    private void tick(ServerLevel level) {
        if (mode == Mode.IDLE) {
            if (getBlockState().getValue(LoadingChuteBlock.OPEN)) {
                setGate(false); // a job cut short when the chute was last unloaded
            }
            return;
        }
        TrailerEntity trailer = trailerId != null && level.getEntity(trailerId) instanceof TrailerEntity found ? found : null;
        if (trailer == null || trailer.isMoving() || !isAtMouth(trailer)) {
            finish(level, Component.translatable("block.reikosfarming.loading_chute.trailer_left", moved));
            return;
        }
        if (mode == Mode.LOADING) {
            if (level.getGameTime() % STEP == 0) {
                loadStep(level, trailer);
            }
        } else if (--wait <= 0) {
            wait = UNLOAD_GAP;
            unloadStep(level, trailer);
        }
    }

    /** Drives each animal still to come on towards the chute, and sends the ones that have reached it up into the trailer. */
    private void loadStep(ServerLevel level, TrailerEntity trailer) {
        Vec3 back = Vec3.atBottomCenterOf(back());
        for (UUID id : List.copyOf(queue)) {
            Mob mob = level.getEntity(id) instanceof Mob found && found.isAlive() && !found.isPassenger() && !found.isLeashed() ? found : null;
            if (mob == null) {
                queue.remove(id);
                continue;
            }
            if (!Livestock.fits(trailer, mob)) {
                full = true;
                queue.remove(id);
                stopWalking(mob);
                continue;
            }
            double across = Math.sqrt(Mth.square(mob.getX() - back.x) + Mth.square(mob.getZ() - back.z));
            if (across <= ARRIVE && Math.abs(mob.getY() - back.y) <= 1.5) {
                queue.remove(id);
                if (Livestock.load(trailer, mob)) {
                    moved++;
                }
            } else if (pen != null && !pen.contains(mob) && across > 3.0) {
                queue.remove(id); // it got out of the pen some other way: leave it be
            } else {
                walkTo(mob, back(), STEP * 8);
            }
        }
        if (queue.isEmpty() || level.getGameTime() >= until) {
            queue.forEach(id -> {
                if (level.getEntity(id) instanceof Mob mob) {
                    stopWalking(mob);
                }
            });
            String key = full ? "block.reikosfarming.loading_chute.loaded_full" : "block.reikosfarming.loading_chute.loaded";
            finish(level, Component.translatable(key, moved, trailer.animals().size()));
        }
    }

    /** Lets the next animal down the chute into the pen, and on a few steps into it. */
    private void unloadStep(ServerLevel level, TrailerEntity trailer) {
        Entity animal = null;
        while (!queue.isEmpty() && animal == null) {
            Entity next = level.getEntity(queue.removeFirst());
            if (next != null && next.isAlive() && next.getVehicle() == trailer) {
                animal = next;
            }
        }
        if (animal == null || level.getGameTime() >= until) {
            finish(level, Component.translatable("block.reikosfarming.loading_chute.unloaded", moved));
            return;
        }
        BlockPos back = back();
        Direction in = facing().getOpposite();
        Livestock.unload(trailer, animal, 0);
        animal.moveTo(back.getX() + 0.5, back.getY(), back.getZ() + 0.5, in.toYRot(), 0.0F);
        animal.setYHeadRot(in.toYRot());
        animal.setDeltaMovement(Vec3.ZERO);
        moved++;
        level.playSound(null, worldPosition, SoundEvents.WOOD_STEP, SoundSource.BLOCKS, 0.8F, 0.9F);
        BlockPos onIn = back.relative(in, WALK_IN);
        if (animal instanceof Mob mob) {
            walkTo(mob, pen != null && pen.contains(onIn) ? onIn : back, 60);
        }
        if (queue.isEmpty()) {
            finish(level, Component.translatable("block.reikosfarming.loading_chute.unloaded", moved));
        }
    }

    /** Ends the job: the gate comes down, and whoever started it hears how it went. */
    private void finish(ServerLevel level, Component outcome) {
        Player player = playerId == null ? null : level.getPlayerByUUID(playerId);
        if (player != null) {
            tell(player, outcome);
        }
        mode = Mode.IDLE;
        trailerId = null;
        playerId = null;
        pen = null;
        queue.clear();
        setGate(false);
    }

    // ---- animals

    /**
     * Walks {@code mob} to {@code target} for the next {@code ticks} ticks: driven as a Farm Dog drives animals, if it's one
     * a dog herds; else with a walk target for animals that think with a brain (goats), or straight through its navigation.
     */
    static void walkTo(Mob mob, BlockPos target, int ticks) {
        if (mob instanceof PathfinderMob pathfinder && Herding.drive(pathfinder, target, ticks)) {
            return;
        }
        if (mob.getBrain().checkMemory(MemoryModuleType.WALK_TARGET, MemoryStatus.REGISTERED)) {
            mob.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(new BlockPosTracker(target), (float) WALK_SPEED, 0));
            return;
        }
        if (mob.getNavigation().isDone() || mob.tickCount % 20 == 0) {
            mob.getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, WALK_SPEED);
        }
    }

    /** Stops walking {@code mob} where it was going, for one left behind. */
    private static void stopWalking(Mob mob) {
        if (mob.getBrain().checkMemory(MemoryModuleType.WALK_TARGET, MemoryStatus.REGISTERED)) {
            mob.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        }
        if (!(mob instanceof PathfinderMob pathfinder && Herding.isDriven(pathfinder))) {
            mob.getNavigation().stop();
        }
    }

    private void setGate(boolean open) {
        BlockState state = getBlockState();
        if (level == null || state.getValue(LoadingChuteBlock.OPEN) == open) {
            return;
        }
        level.setBlock(worldPosition, state.setValue(LoadingChuteBlock.OPEN, open), 3);
        level.playSound(null, worldPosition, open ? SoundEvents.FENCE_GATE_OPEN : SoundEvents.FENCE_GATE_CLOSE, SoundSource.BLOCKS, 1.0F, 0.8F);
    }

    private static void tell(Player player, Component message) {
        player.displayClientMessage(message, true);
    }
}
