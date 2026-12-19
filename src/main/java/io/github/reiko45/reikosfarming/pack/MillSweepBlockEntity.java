package io.github.reiko45.reikosfarming.pack;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.mill.MillPower;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A Mill Sweep's arm and the animal hitched to it.
 *
 * <p>The arm reaches {@value #ARM_REACH} blocks out from the post at the sweep's own height, about the height of a donkey's
 * back, and the animal walks round on the ground one block lower. So the sweep needs a clear ring: nothing solid within
 * the arm's reach at its own height, and nothing in the animal's way on the ring below.
 *
 * <p>Once a second the server sees how the sweep turns ({@link #measure}): a mule walks it round at full speed, a donkey or
 * a horse at three quarters, a hungry one at half that, and a sick one not at all. A hitched animal gets hungry twice as
 * fast as one at grass ({@link AnimalCare}), so give it a Feeding Trough or a manger nearby.
 */
public class MillSweepBlockEntity extends BlockEntity {
    /** How far the arm reaches from the post, in blocks: the radius of the ring the animal walks. */
    public static final int ARM_REACH = 3;
    /** How much faster a hitched animal gets hungry. */
    public static final float HUNGER_RATE = 2.0F;
    /** How fast a mule turns the sweep; a donkey or a horse turns it at {@value #DONKEY_SPEED}. */
    public static final float MULE_SPEED = 1.0F;
    public static final float DONKEY_SPEED = 0.75F;
    /** How far from the post a hitched animal can get before it's counted as gone, in blocks. */
    public static final double STRAY_DISTANCE = 8.0;
    private static final int INTERVAL = 20;

    /** How the sweep is turning. */
    public enum Status {
        TURNING,
        /** No animal is hitched to it. */
        NO_ANIMAL,
        /** Something solid stands in the arm's way or on the animal's ring. */
        BLOCKED,
        /** Its animal is sick and won't work. */
        SICK,
        /** Its animal isn't anywhere near (in an unloaded chunk, perhaps). */
        AWAY
    }

    /** How the sweep is turning, and how fast: 1 is full speed. */
    public record Turn(Status status, float speed) {
        public static final Turn STILL = new Turn(Status.NO_ANIMAL, 0.0F);

        public boolean turning() {
            return status == Status.TURNING && speed > 0.0F;
        }
    }

    @Nullable
    private UUID walker;
    /** The walker's network id, for clients to point the arm at it. */
    private int walkerId = -1;
    private Turn turn = Turn.STILL;
    private int clock;
    // Client side: where the arm pointed last, in degrees, for when the walker is out of sight.
    private float armAngle;

    public MillSweepBlockEntity(BlockPos pos, BlockState state) {
        super(MillSweeps.MILL_SWEEP_BLOCK_ENTITY.get(), pos, state);
    }

    // ---- the animal

    /** Whether {@code entity} is the animal hitched to this sweep. */
    public boolean isWalker(Entity entity) {
        return walker != null && walker.equals(entity.getUUID());
    }

    /** The animal hitched to this sweep, if it's loaded (server side), or null. */
    @Nullable
    public Mob walker() {
        if (walker == null || !(level instanceof ServerLevel server)) {
            return null;
        }
        return server.getEntity(walker) instanceof Mob mob && mob.isAlive() ? mob : null;
    }

    /** The hitched animal's network id, on clients, or -1. */
    public int walkerId() {
        return walkerId;
    }

    public boolean hasWalker() {
        return walker != null;
    }

    /**
     * Hitches {@code animal} to the sweep, taking it off its lead (the lead stays on it, tied to the arm). Returns false if
     * another animal is already hitched, or it can't walk a sweep.
     */
    public boolean hitch(Mob animal) {
        if (level == null || level.isClientSide() || !MillSweeps.isWalker(animal) || walker() != null) {
            return false;
        }
        MillSweepBlockEntity old = MillSweeps.sweepOf(animal);
        if (old != null) {
            old.unhitch(null);
        }
        if (animal.isLeashed()) {
            animal.dropLeash(true, false);
        }
        if (animal.isVehicle()) {
            animal.ejectPassengers();
        }
        walker = animal.getUUID();
        walkerId = animal.getId();
        animal.setData(MillSweeps.HITCHED, worldPosition);
        animal.getNavigation().stop();
        level.playSound(null, worldPosition, SoundEvents.LEASH_KNOT_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
        update();
        sync();
        return true;
    }

    /**
     * Unhitches the animal: back on {@code player}'s lead if there's a player, or else its lead dropped by it. Returns the
     * animal, or null if none was hitched (or it isn't loaded: then it's freed when it next comes by).
     */
    @Nullable
    public Mob unhitch(@Nullable Player player) {
        Mob animal = walker();
        walker = null;
        walkerId = -1;
        if (animal != null) {
            animal.removeData(MillSweeps.HITCHED);
            animal.getNavigation().stop();
            if (player != null && animal.canHaveALeashAttachedToIt()) {
                animal.setLeashedTo(player, true);
            } else if (!animal.isLeashed()) {
                animal.spawnAtLocation(Items.LEAD);
            }
        }
        if (level != null && !level.isClientSide()) {
            level.playSound(null, worldPosition, SoundEvents.LEASH_KNOT_BREAK, SoundSource.BLOCKS, 1.0F, 1.0F);
            update();
            sync();
        }
        return animal;
    }

    // ---- turning

    public static void serverTick(Level level, BlockPos pos, BlockState state, MillSweepBlockEntity sweep) {
        if (++sweep.clock >= INTERVAL) {
            sweep.clock = 0;
            sweep.update();
        }
    }

    /** How the sweep turned when last measured: what turns the machine it's on. */
    public Turn getTurn() {
        return turn;
    }

    /** How fast the sweep turns its machine, 0 when it's still. */
    public float getSpeed() {
        return turn.turning() ? turn.speed() : 0.0F;
    }

    /** Measures again how the sweep turns, lets a stray go, and tells clients if anything they show changed. */
    public void update() {
        if (level == null || level.isClientSide()) {
            return;
        }
        Mob animal = walker();
        if (animal != null && (!pos(animal).closerThan(Vec3.atBottomCenterOf(worldPosition), STRAY_DISTANCE)
                || animal.isLeashed() || !worldPosition.equals(MillSweeps.hitchedTo(animal)))) {
            // Led off, wandered off or hitched elsewhere: it's free of this sweep.
            if (worldPosition.equals(MillSweeps.hitchedTo(animal))) {
                animal.removeData(MillSweeps.HITCHED);
            }
            if (!animal.isLeashed()) {
                animal.spawnAtLocation(Items.LEAD);
            }
            walker = null;
            walkerId = -1;
            sync();
            animal = null;
        }
        if (animal != null && walkerId != animal.getId()) {
            walkerId = animal.getId();
            sync();
        }
        Turn measured = measure(animal);
        boolean changed = measured.status() != turn.status() || Math.abs(measured.speed() - turn.speed()) >= 0.01F;
        turn = measured;
        if (changed) {
            setChanged();
            sync();
        }
    }

    private static Vec3 pos(Entity entity) {
        return entity.position();
    }

    /** How the sweep turns with {@code animal} hitched to it (null if none is, or it's away). */
    public Turn measure(@Nullable Mob animal) {
        if (level == null || walker == null) {
            return Turn.STILL;
        }
        if (animal == null) {
            return new Turn(Status.AWAY, 0.0F);
        }
        if (isBlocked(level, worldPosition)) {
            return new Turn(Status.BLOCKED, 0.0F);
        }
        if (animal instanceof Animal farmAnimal && AnimalCare.isSick(farmAnimal)) {
            return new Turn(Status.SICK, 0.0F);
        }
        return new Turn(Status.TURNING, speedOf(animal));
    }

    /**
     * How fast {@code animal} walks a sweep round: a mule or an ox at full speed, a donkey or horse at three quarters, half that
     * hungry.
     */
    public static float speedOf(Mob animal) {
        // A mule, or a slow but strong ox, turns it at full speed.
        float speed = animal.getType() == EntityType.MULE || io.github.reiko45.reikosfarming.ox.Oxen.isOx(animal) ? MULE_SPEED : DONKEY_SPEED;
        if (animal instanceof Animal farmAnimal && AnimalCare.enabled() && AnimalCare.isCaredFor(farmAnimal)
                && AnimalCare.state(farmAnimal).fullness() < AnimalCare.HUNGRY) {
            speed *= 0.5F;
        }
        // A harness lets it lean into the work.
        return speed * io.github.reiko45.reikosfarming.leather.Harnesses.sweepFactor(animal);
    }

    /**
     * Whether something solid stands in the way of a sweep at {@code pos}: within the arm's reach at its own height, or on
     * the ring its animal walks one block lower.
     */
    public static boolean isBlocked(Level level, BlockPos pos) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        double outer = ARM_REACH + 0.5;
        for (int dx = -ARM_REACH; dx <= ARM_REACH; dx++) {
            for (int dz = -ARM_REACH; dz <= ARM_REACH; dz++) {
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (distance == 0.0 || distance > outer) {
                    continue;
                }
                at.set(pos.getX() + dx, pos.getY(), pos.getZ() + dz);
                if (!level.getBlockState(at).getCollisionShape(level, at).isEmpty()) {
                    return true;
                }
                if (distance >= ARM_REACH - 0.5) {
                    at.move(Direction.DOWN);
                    if (!level.getBlockState(at).getCollisionShape(level, at).isEmpty()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** The machine this sweep turns: on the shafts under it, or else over it. Null if there's none. */
    @Nullable
    public BlockEntity machine() {
        if (level == null) {
            return null;
        }
        BlockEntity below = MillPower.atEndOfShafts(level, worldPosition, Direction.DOWN);
        if (MillPower.isMachine(below)) {
            return below;
        }
        BlockEntity above = MillPower.atEndOfShafts(level, worldPosition, Direction.UP);
        return MillPower.isMachine(above) ? above : null;
    }

    /** Where the walker heads for next: a little further round the ring, counter-clockwise seen from above. */
    public Vec3 nextStep(Vec3 from) {
        double cx = worldPosition.getX() + 0.5;
        double cz = worldPosition.getZ() + 0.5;
        double angle = Math.atan2(from.z - cz, from.x - cx);
        double out = Math.sqrt((from.x - cx) * (from.x - cx) + (from.z - cz) * (from.z - cz));
        // Off the ring: straight for the nearest point of it. On it: 0.6 of a radian on.
        double ahead = Math.abs(out - ARM_REACH) > 1.0 ? 0.0 : -0.6;
        double next = angle + ahead;
        return new Vec3(cx + Math.cos(next) * ARM_REACH, worldPosition.getY() - 1, cz + Math.sin(next) * ARM_REACH);
    }

    // ---- client: the arm

    /** The arm's angle about the post in degrees, as the renderer turns it, pointing at the walker when it can see it. */
    public float armAngle(float partialTick) {
        if (level != null && walkerId >= 0 && level.getEntity(walkerId) instanceof Entity animal) {
            double x = Mth.lerp(partialTick, animal.xo, animal.getX()) - (worldPosition.getX() + 0.5);
            double z = Mth.lerp(partialTick, animal.zo, animal.getZ()) - (worldPosition.getZ() + 0.5);
            if (x * x + z * z > 0.25) {
                armAngle = (float) Math.toDegrees(Math.atan2(z, x));
            }
        }
        return armAngle;
    }

    // ---- saving and sending

    private void sync() {
        if (level != null && !level.isClientSide()) {
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (walker != null) {
            tag.putUUID("Walker", walker);
        }
        tag.putString("Status", turn.status().name());
        tag.putFloat("Speed", turn.speed());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        walker = tag.hasUUID("Walker") ? tag.getUUID("Walker") : null;
        walkerId = tag.contains("WalkerId") ? tag.getInt("WalkerId") : -1;
        Status status;
        try {
            status = Status.valueOf(tag.getString("Status"));
        } catch (IllegalArgumentException e) {
            status = Status.NO_ANIMAL;
        }
        turn = new Turn(status, tag.getFloat("Speed"));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveCustomOnly(registries);
        tag.putInt("WalkerId", walkerId);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
