package io.github.reiko45.reikosfarming.bear;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Who's asleep in a {@link BearDenBlock Bear Den}: one grown bear, and a sow's cubs with her, saved here the way a beehive keeps
 * its bees until the winter's over ({@code bearWinterDays}). A sow with no cubs already may come out with some
 * ({@code bearCubChance}).
 */
public class BearDenBlockEntity extends BlockEntity {
    /** The most cubs a sow has with her in the den. */
    public static final int MAX_CUBS = 3;

    /** The bears asleep inside, saved, the grown one first; empty when there are none. */
    private final List<CompoundTag> sleepers = new ArrayList<>();
    /** The day they'll wake. */
    private long wakeDay;

    public BearDenBlockEntity(BlockPos pos, BlockState state) {
        super(Bears.DEN_BLOCK_ENTITY.get(), pos, state);
    }

    /** Whether there's a bear asleep inside. */
    public boolean isOccupied() {
        return !sleepers.isEmpty();
    }

    /** How many bears are asleep inside, cubs and all. */
    public int insideCount() {
        return sleepers.size();
    }

    /** Whether it's a grizzly asleep in there. */
    public boolean isGrizzly() {
        return isOccupied() && sleepers.getFirst().getString("id").equals(EntityType.getKey(Bears.GRIZZLY_BEAR.get()).toString());
    }

    /** How many more days they'll sleep, at least one while there's anyone in there. */
    public int daysLeft() {
        return !isOccupied() || level == null ? 0 : (int) Math.max(1L, wakeDay - Bears.dayOf(level));
    }

    /** Where a bear goes in and comes out: in front of the hole. */
    public Vec3 door() {
        BlockState state = getBlockState();
        return Bears.doorOf(getBlockPos(), state.hasProperty(BearDenBlock.FACING) ? state.getValue(BearDenBlock.FACING) : Direction.NORTH);
    }

    /** Whether {@code bear} can sleep the winter in it: a grown one, and there's no one in there. */
    public boolean canAdmit(BearEntity bear) {
        return !isOccupied() && bear.isAlive() && !bear.isBaby() && !isRemoved();
    }

    /**
     * {@code bear} goes in for the winter, and a sow's cubs with her: they're saved in the den and leave the world. Returns
     * whether it went in.
     */
    public boolean admit(BearEntity bear) {
        if (level == null || !canAdmit(bear)) {
            return false;
        }
        List<BearEntity> cubs = bear.cubs();
        if (!putIn(bear)) {
            return false;
        }
        cubs.stream().limit(MAX_CUBS).forEach(this::putIn);
        wakeDay = Bears.dayOf(level) + Math.max(1, Bears.winterDays());
        level.playSound(null, getBlockPos(), SoundEvents.ROOTED_DIRT_STEP, SoundSource.NEUTRAL, 1.0F, 0.7F);
        changed();
        return true;
    }

    private boolean putIn(BearEntity bear) {
        bear.stopRiding();
        bear.ejectPassengers();
        bear.setTarget(null);
        bear.setAsleep(false);
        CompoundTag saved = new CompoundTag();
        if (!bear.save(saved)) {
            return false;
        }
        saved.remove("Leash");
        saved.remove("Passengers");
        bear.discard();
        sleepers.add(saved);
        return true;
    }

    /** Lets everyone asleep inside out, in front of the hole, the grown bear first. Returns them. */
    public List<BearEntity> release(ServerLevel level) {
        List<BearEntity> out = new ArrayList<>();
        Vec3 door = door();
        float yaw = getBlockState().hasProperty(BearDenBlock.FACING) ? getBlockState().getValue(BearDenBlock.FACING).toYRot() : 0.0F;
        for (CompoundTag tag : List.copyOf(sleepers)) {
            CompoundTag saved = tag;
            if (saved.hasUUID("UUID") && level.getEntity(saved.getUUID("UUID")) != null) {
                // A copy of it is about already (a den copied in creative, say): this one gets a new name.
                saved = saved.copy();
                saved.remove("UUID");
            }
            Entity entity = EntityType.loadEntityRecursive(saved, level, loaded -> loaded);
            if (!(entity instanceof BearEntity bear)) {
                if (entity != null) {
                    entity.discard();
                }
                sleepers.remove(tag);
                continue;
            }
            bear.moveTo(door.x, door.y, door.z, yaw, 0.0F);
            bear.setDeltaMovement(Vec3.ZERO);
            if (!level.addFreshEntity(bear)) {
                continue;
            }
            sleepers.remove(tag);
            bear.wakeFromWinter();
            out.add(bear);
        }
        changed();
        return out;
    }

    /**
     * Whoever's asleep is woken before their time: out they come, and the grown bear goes for {@code disturber} (if there is one,
     * and they can be gone for). Returns the bears that came out.
     */
    public List<BearEntity> disturb(ServerLevel level, @Nullable Player disturber) {
        if (!isOccupied()) {
            return List.of();
        }
        List<BearEntity> out = release(level);
        if (disturber != null && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(disturber)) {
            for (BearEntity bear : out) {
                if (bear.charges()) {
                    bear.setTarget(disturber);
                }
            }
        }
        return out;
    }

    /** Once a second: see {@link #tick}. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, BearDenBlockEntity den) {
        if (level.getGameTime() % 20 == 0 && level instanceof ServerLevel server) {
            den.tick(server);
        }
    }

    /**
     * One second of the den's life: the winter over, on a bright morning with nothing in the way of the hole, out come the bears,
     * and maybe a new cub or two with a sow who had none.
     */
    public void tick(ServerLevel level) {
        if (!isOccupied() || Bears.dayOf(level) < wakeDay || !level.isDay() || !doorIsClear(level)) {
            return;
        }
        List<BearEntity> out = release(level);
        if (out.isEmpty()) {
            return;
        }
        BearEntity grown = out.getFirst();
        grown.playSound(Bears.GRUNT.get(), 1.2F, grown.getVoicePitch());
        if (out.size() == 1 && !grown.isBaby() && !grown.isMale() && level.getRandom().nextDouble() < Bears.cubChance()) {
            for (int i = 1 + level.getRandom().nextInt(2); i > 0; i--) {
                grown.bearCub(level, level);
            }
        }
    }

    /** Whether there's room in front of the hole for a bear to come out. */
    public boolean doorIsClear(Level level) {
        BlockPos front = getBlockPos().relative(getBlockState().getValue(BearDenBlock.FACING));
        return Bears.isOpen(level, front) && Bears.isOpen(level, front.above());
    }

    /** Saves, and shows whether there's anyone in. Not while the den is being broken. */
    private void changed() {
        setChanged();
        if (level == null || level.isClientSide() || isRemoved()) {
            return;
        }
        BlockState state = level.getBlockState(getBlockPos());
        if (state.is(Bears.DEN.get()) && state.getValue(BearDenBlock.OCCUPIED) != isOccupied()) {
            level.setBlock(getBlockPos(), state.setValue(BearDenBlock.OCCUPIED, isOccupied()), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag inside = new ListTag();
        inside.addAll(sleepers);
        tag.put("Sleepers", inside);
        tag.putLong("WakeDay", wakeDay);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        sleepers.clear();
        for (Tag entry : tag.getList("Sleepers", Tag.TAG_COMPOUND)) {
            sleepers.add((CompoundTag) entry);
        }
        wakeDay = tag.getLong("WakeDay");
    }
}
