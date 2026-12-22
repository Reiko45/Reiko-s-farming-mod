package io.github.reiko45.reikosfarming.traps;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.asianforest.GharialEntity;
import io.github.reiko45.reikosfarming.crayfish.CrayfishPonds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * What a Fish Trap has caught, its bait, and how long until it catches the next thing.
 *
 * <p>A trap works while it's waterlogged and not full. It waits {@code fishTrapTime} ticks on average (twice as fast with
 * bait, and half again as long for each other trap within 3 blocks), then, if at least {@code fishTrapMinWater} blocks of
 * water surround it, catches one roll of its water's loot table and uses up one bait.
 */
public class FishTrapBlockEntity extends BlockEntity {
    /** How many different catches it keeps apart. */
    public static final int SLOTS = 4;
    /** Ticks between steps. */
    public static final int STEP = 20;
    /** How far another trap slows this one down, in blocks. */
    public static final int CROWD_RADIUS = 3;
    /** How much longer a trap waits for each other trap that close. */
    public static final double CROWD_SLOWDOWN = 0.5;

    private final NonNullList<ItemStack> catches = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private final IItemHandler itemHandler = new TrapItemHandler();
    private ItemStack bait = ItemStack.EMPTY;
    /** Ticks left (at the unbaited pace) until the next catch; -1 until it's first set. */
    private int wait = -1;
    private int clock;

    public FishTrapBlockEntity(BlockPos pos, BlockState state) {
        super(FishTraps.FISH_TRAP_BLOCK_ENTITY.get(), pos, state);
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    /** What it has caught. Don't change the stacks. */
    public NonNullList<ItemStack> catches() {
        return catches;
    }

    public ItemStack bait() {
        return bait;
    }

    /** How many things it has caught. */
    public int catchCount() {
        int count = 0;
        for (ItemStack stack : catches) {
            count += stack.getCount();
        }
        return count;
    }

    public static int capacity() {
        return Config.FISH_TRAP_CAPACITY.get();
    }

    public boolean isFull() {
        return catchCount() >= capacity();
    }

    /** Whether the trap is sitting in water. */
    public boolean inWater() {
        BlockState state = getBlockState();
        return state.hasProperty(BlockStateProperties.WATERLOGGED) && state.getValue(BlockStateProperties.WATERLOGGED);
    }

    /** How many blocks of water surround the trap, in the 5x3x5 space it sits in the middle of. */
    public int waterAround() {
        if (level == null) {
            return 0;
        }
        int water = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) {
                        continue;
                    }
                    pos.setWithOffset(worldPosition, dx, dy, dz);
                    if (level.getFluidState(pos).is(FluidTags.WATER)) {
                        water++;
                    }
                }
            }
        }
        return water;
    }

    /** Whether there's enough open water around for fish to swim in. */
    public boolean enoughWater() {
        return waterAround() >= Config.FISH_TRAP_MIN_WATER.get();
    }

    /** The kind of water the trap is in, which decides what it catches. */
    public FishTraps.WaterKind waterKind() {
        return level == null ? FishTraps.WaterKind.POND : FishTraps.WaterKind.of(level.getBiome(worldPosition));
    }

    /** Other Fish Traps within {@link #CROWD_RADIUS} blocks, which share the fish. */
    public int trapsNearby() {
        if (level == null) {
            return 0;
        }
        int traps = 0;
        for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-CROWD_RADIUS, -1, -CROWD_RADIUS),
                worldPosition.offset(CROWD_RADIUS, 1, CROWD_RADIUS))) {
            if (!pos.equals(worldPosition) && level.getBlockState(pos).getBlock() instanceof FishTrapBlock) {
                traps++;
            }
        }
        return traps;
    }

    /** Ticks it waits for a catch on average here, without bait. */
    public int averageWait() {
        // Seahorses only stay where the sea is doing well, and so do the fish: a trap by a Seahorse Hotel fills sooner.
        double pace = io.github.reiko45.reikosfarming.sealife.SeaLife.trapPace(level, worldPosition);
        // Gharials drive the fish into the shallows, and into the traps.
        pace *= GharialEntity.trapPace(level, worldPosition);
        return (int) Math.round(Config.FISH_TRAP_TIME.get() * (1.0 + CROWD_SLOWDOWN * trapsNearby()) * pace);
    }

    /** Ticks left until the next catch, at the pace it's going (bait halves it). */
    public int ticksToNextCatch() {
        int left = Math.max(0, wait < 0 ? averageWait() : wait);
        return bait.isEmpty() ? left : left / 2;
    }

    private int nextWait() {
        double spread = level == null ? 1.0 : 0.75 + level.getRandom().nextDouble() * 0.5;
        return Math.max(STEP, (int) Math.round(averageWait() * spread));
    }

    // --- Bait

    /** Puts as much of {@code stack} in as bait as fits. Doesn't change {@code stack}: returns how many went in. */
    public int addBait(ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || !stack.is(FishTraps.BAIT) || (!bait.isEmpty() && !ItemStack.isSameItemSameComponents(bait, stack))) {
            return 0;
        }
        int taken = Math.min(stack.getCount(), stack.getMaxStackSize() - bait.getCount());
        if (taken > 0 && !simulate) {
            bait = stack.copyWithCount(bait.getCount() + taken);
            changed();
        }
        return Math.max(0, taken);
    }

    /** Takes all the bait back out. */
    public ItemStack takeBait() {
        ItemStack taken = bait;
        bait = ItemStack.EMPTY;
        if (!taken.isEmpty()) {
            changed();
        }
        return taken;
    }

    /** Takes out everything it has caught. */
    public List<ItemStack> takeCatch() {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!catches.get(slot).isEmpty()) {
                taken.add(catches.get(slot));
                catches.set(slot, ItemStack.EMPTY);
            }
        }
        if (!taken.isEmpty()) {
            changed();
        }
        return taken;
    }

    // --- Catching

    public static void serverTick(Level level, BlockPos pos, BlockState state, FishTrapBlockEntity trap) {
        if (++trap.clock >= STEP) {
            trap.clock = 0;
            trap.step(STEP);
        }
    }

    /** Lets {@code ticks} pass: the trap waits (twice as fast with bait) and catches something when the wait is over. */
    public void step(int ticks) {
        if (!inWater() || isFull()) {
            return;
        }
        if (wait < 0) {
            wait = nextWait();
        }
        wait -= bait.isEmpty() ? ticks : ticks * 2;
        if (wait <= 0) {
            wait = nextWait();
            if (enoughWater()) {
                catchSomething();
            }
        }
        setChanged();
    }

    /**
     * Catches one roll of the loot table for the water the trap is in and uses up a bait, if there's room: or, in a pond
     * stocked with crayfish, one of the pond's own (see {@link CrayfishPonds#trapFromPond}). Returns what it caught (nothing
     * when it's full or out of water).
     */
    public List<ItemStack> catchSomething() {
        if (!(level instanceof ServerLevel serverLevel) || isFull()) {
            return List.of();
        }
        // A pond stocked with crayfish: one of its own walks in, before anything the water holds.
        List<ItemStack> rolled = CrayfishPonds.trapFromPond(serverLevel, worldPosition);
        if (rolled.isEmpty()) {
            LootTable table = serverLevel.getServer().reloadableRegistries().getLootTable(waterKind().lootTable());
            LootParams params = new LootParams.Builder(serverLevel)
                    .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(worldPosition))
                    .create(LootContextParamSets.CHEST);
            rolled = table.getRandomItems(params);
        }
        List<ItemStack> caught = new ArrayList<>();
        for (ItemStack stack : rolled) {
            ItemStack left = stack.copy();
            store(left);
            if (left.getCount() < stack.getCount()) {
                caught.add(stack.copyWithCount(stack.getCount() - left.getCount()));
            }
        }
        if (!caught.isEmpty()) {
            if (!bait.isEmpty()) {
                bait.shrink(1);
                if (bait.isEmpty()) {
                    bait = ItemStack.EMPTY;
                }
            }
            serverLevel.playSound(null, worldPosition, SoundEvents.FISH_SWIM, SoundSource.BLOCKS, 0.6F, 1.0F);
            changed();
        }
        return caught;
    }

    /** Adds as much of {@code stack} to the catch as there's room for, taking it off {@code stack}. */
    private void store(ItemStack stack) {
        int room = capacity() - catchCount();
        for (boolean same : new boolean[] {true, false}) {
            for (int slot = 0; slot < SLOTS && !stack.isEmpty() && room > 0; slot++) {
                ItemStack there = catches.get(slot);
                if (there.isEmpty() == same || (!there.isEmpty() && !ItemStack.isSameItemSameComponents(there, stack))) {
                    continue;
                }
                int taken = Math.min(Math.min(stack.getCount(), room), stack.getMaxStackSize() - there.getCount());
                if (taken <= 0) {
                    continue;
                }
                catches.set(slot, stack.copyWithCount(there.getCount() + taken));
                stack.shrink(taken);
                room -= taken;
            }
        }
    }

    /** Everything inside, to drop when the trap is broken. */
    public List<ItemStack> contents() {
        List<ItemStack> all = new ArrayList<>();
        for (ItemStack stack : catches) {
            if (!stack.isEmpty()) {
                all.add(stack.copy());
            }
        }
        if (!bait.isEmpty()) {
            all.add(bait.copy());
        }
        return all;
    }

    /** Saves, and lets players nearby see the catch in the cage. */
    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, catches, true, registries);
        if (!bait.isEmpty()) {
            tag.put("Bait", bait.save(registries));
        }
        tag.putInt("Wait", wait);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        catches.clear();
        ContainerHelper.loadAllItems(tag, catches, registries);
        bait = tag.contains("Bait") ? ItemStack.parseOptional(registries, tag.getCompound("Bait")) : ItemStack.EMPTY;
        wait = tag.contains("Wait") ? tag.getInt("Wait") : -1;
    }

    /** Players nearby see the catch in the cage. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ContainerHelper.saveAllItems(tag, catches, true, registries);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Slot 0 takes bait in; slots 1 to 4 give the catch out. */
    private final class TrapItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return SLOTS + 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == 0 ? bait : catches.get(slot - 1);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot != 0) {
                return stack;
            }
            int taken = addBait(stack, simulate);
            return taken == 0 ? stack : stack.copyWithCount(stack.getCount() - taken);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot == 0 || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack there = catches.get(slot - 1);
            if (there.isEmpty()) {
                return ItemStack.EMPTY;
            }
            ItemStack taken = there.copyWithCount(Math.min(amount, there.getCount()));
            if (!simulate) {
                catches.set(slot - 1, there.getCount() > taken.getCount() ? there.copyWithCount(there.getCount() - taken.getCount()) : ItemStack.EMPTY);
                changed();
            }
            return taken;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && stack.is(FishTraps.BAIT);
        }
    }
}
