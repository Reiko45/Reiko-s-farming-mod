package io.github.reiko45.reikosfarming.owl;

import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * An Owl Box's insides: the owl that lives there (asleep inside by day, saved here the way a beehive keeps its bees, or out
 * hunting by night), the pellets it has coughed up, and how many mice it has caught.
 */
public class OwlBoxBlockEntity extends BlockEntity {
    /** How many pellets a box holds before its owl stops leaving more. */
    public static final int MAX_PELLETS = 16;
    /** How long an owl that's brought a catch home stays in to eat it, in ticks. */
    public static final int EATING_TIME = 600;
    /** How long a box waits for an owl that's out before it gives up on it, in ticks: a day. */
    public static final int FORGET_TIME = 24000;

    /** The owl asleep inside, saved; null when it's out (or there's none). */
    @Nullable
    private CompoundTag owl;
    /** The owl that lives here, inside or out; null for an empty box. */
    @Nullable
    private UUID resident;
    /** When the owl inside may come out again, as a game time. */
    private long restUntil;
    /** When the owl last went out, as a game time. */
    private long wentOut;
    private int pellets;
    private int catches;

    public OwlBoxBlockEntity(BlockPos pos, BlockState state) {
        super(BarnOwls.OWL_BOX_BLOCK_ENTITY.get(), pos, state);
    }

    // --- Who lives here

    /** Whether an owl lives here, asleep inside or out hunting. */
    public boolean hasResident() {
        return resident != null;
    }

    /** Whether the owl is asleep inside. */
    public boolean isOwlInside() {
        return owl != null;
    }

    /** Whether {@code owl} is the owl that lives here. */
    public boolean isHomeOf(BarnOwlEntity owl) {
        return owl.getUUID().equals(resident);
    }

    @Nullable
    public UUID resident() {
        return resident;
    }

    public int pellets() {
        return pellets;
    }

    public int catches() {
        return catches;
    }

    /** Makes {@code owl} live here (out and about for now), if no other owl does. Returns whether it does now. */
    public boolean takeIn(BarnOwlEntity owl) {
        if (resident != null && !isHomeOf(owl)) {
            return false;
        }
        resident = owl.getUUID();
        wentOut = level != null ? level.getGameTime() : 0L;
        owl.setHome(getBlockPos());
        setChanged();
        return true;
    }

    /** The box no longer has an owl (it died, or never came back). */
    public void forgetResident() {
        resident = null;
        owl = null;
        restUntil = 0L;
        updateState();
        setChanged();
    }

    /**
     * {@code owl} comes home and goes in: it's saved in the box and leaves the world, and leaves the pellets of whatever it
     * caught. If it brought a catch home it stays in to eat it before going out again. Returns whether it went in.
     */
    public boolean admit(BarnOwlEntity owl) {
        if (level == null || isOwlInside() || resident != null && !isHomeOf(owl) || !owl.isAlive()) {
            return false;
        }
        resident = owl.getUUID();
        int brought = owl.takeCatchesHome();
        pellets = Math.min(MAX_PELLETS, pellets + brought);
        restUntil = brought > 0 ? level.getGameTime() + EATING_TIME : 0L;
        CompoundTag saved = new CompoundTag();
        owl.stopRiding();
        owl.ejectPassengers();
        if (!owl.save(saved)) {
            return false;
        }
        saved.remove("Leash");
        saved.remove("Passengers");
        owl.discard();
        this.owl = saved;
        level.playSound(null, getBlockPos(), SoundEvents.WOOL_PLACE, SoundSource.NEUTRAL, 0.6F, 1.4F);
        updateState();
        setChanged();
        return true;
    }

    /** Lets the owl inside out, in front of the hole. Returns it, or null if there was none (or it couldn't come out). */
    @Nullable
    public BarnOwlEntity release(ServerLevel level) {
        if (owl == null) {
            return null;
        }
        CompoundTag saved = owl;
        if (saved.hasUUID("UUID") && level.getEntity(saved.getUUID("UUID")) != null) {
            // A copy of it is about already (a box copied in creative, say): this one gets a new name.
            saved = saved.copy();
            saved.remove("UUID");
        }
        Entity entity = EntityType.loadEntityRecursive(saved, level, loaded -> loaded);
        if (!(entity instanceof BarnOwlEntity released)) {
            if (entity != null) {
                entity.discard();
            }
            forgetResident();
            return null;
        }
        Direction facing = getBlockState().getValue(OwlBoxBlock.FACING);
        Vec3 door = BarnOwls.doorOf(getBlockPos(), facing);
        released.moveTo(door.x, door.y - released.getBbHeight() * 0.5, door.z, facing.toYRot(), 0.0F);
        released.setDeltaMovement(Vec3.ZERO);
        if (!level.addFreshEntity(released)) {
            return null;
        }
        owl = null;
        resident = released.getUUID();
        released.setHome(getBlockPos());
        wentOut = level.getGameTime();
        updateState();
        setChanged();
        return released;
    }

    /** {@code owl}, which lives here, caught a mouse. */
    public void recordCatch() {
        catches++;
        setChanged();
    }

    /** Takes the pellets out of the box. */
    public ItemStack takePellets() {
        ItemStack taken = pellets > 0 ? new ItemStack(BarnOwls.OWL_PELLET.get(), pellets) : ItemStack.EMPTY;
        pellets = 0;
        setChanged();
        return taken;
    }

    /** Sets the pellets in the box (for tests and commands). */
    public void setPellets(int pellets) {
        this.pellets = Math.max(0, Math.min(MAX_PELLETS, pellets));
        setChanged();
    }

    /** Lets the owl inside out at once the next time it's night (for tests and commands). */
    public void wakeUp() {
        restUntil = 0L;
    }

    /** Shows (or hides) the owl's face in the hole. Not while the box is being broken: the block there is something else now. */
    private void updateState() {
        if (level == null || level.isClientSide() || isRemoved()) {
            return;
        }
        BlockState state = level.getBlockState(getBlockPos());
        if (state.is(BarnOwls.OWL_BOX.get()) && state.getValue(OwlBoxBlock.OWL) != isOwlInside()) {
            level.setBlock(getBlockPos(), state.setValue(OwlBoxBlock.OWL, isOwlInside()), 3);
        }
    }

    // --- Each tick

    /**
     * Once a second: at night the owl inside goes out to hunt (once it's eaten); a box whose owl has been out a whole day
     * without coming home gives up on it.
     */
    public static void serverTick(Level level, BlockPos pos, BlockState state, OwlBoxBlockEntity box) {
        if (level.getGameTime() % 20 != 0 || !(level instanceof ServerLevel server)) {
            return;
        }
        box.tick(server, BarnOwls.isNight(level));
    }

    /** One second of the box's life, at night or by day. */
    public void tick(ServerLevel level, boolean night) {
        long now = level.getGameTime();
        if (isOwlInside()) {
            if (night && now >= restUntil && doorIsClear(level)) {
                BarnOwlEntity out = release(level);
                if (out != null) {
                    out.playSound(BarnOwls.OWL_SCREECH.get(), 0.8F, out.getVoicePitch());
                }
            }
        } else if (resident != null && now - wentOut > FORGET_TIME) {
            forgetResident();
        }
    }

    /** Whether there's room in front of the hole for the owl to come out. */
    public boolean doorIsClear(Level level) {
        Direction facing = getBlockState().getValue(OwlBoxBlock.FACING);
        BlockPos front = getBlockPos().relative(facing);
        return level.getBlockState(front).getCollisionShape(level, front).isEmpty();
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (owl != null) {
            tag.put("Owl", owl);
        }
        if (resident != null) {
            tag.putUUID("Resident", resident);
        }
        tag.putLong("RestUntil", restUntil);
        tag.putLong("WentOut", wentOut);
        tag.putInt("Pellets", pellets);
        tag.putInt("Catches", catches);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        owl = tag.contains("Owl") ? tag.getCompound("Owl") : null;
        resident = tag.hasUUID("Resident") ? tag.getUUID("Resident") : null;
        restUntil = tag.getLong("RestUntil");
        wentOut = tag.getLong("WentOut");
        pellets = tag.getInt("Pellets");
        catches = tag.getInt("Catches");
    }
}
