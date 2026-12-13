package io.github.reiko45.reikosfarming.parlor;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * A Milking Machine's empty buckets and bottles, the milk it has drawn, and its timer.
 *
 * <p>Every {@code milkingMachineInterval} ticks it milks the nearest animal within {@code milkingMachineRadius} blocks that
 * has milk to give (see {@link MilkingParlor#canMilk}): into an empty bucket if it has one, else into up to four glass
 * bottles. The milk goes into whatever takes items under the machine (a chest, a hopper, a Butter Churn or a Cheese
 * Press), and what doesn't fit there waits in the machine. When it runs out of buckets and bottles it takes the empties
 * from what's under it, so it keeps going on top of a churn or a press, or a chest with buckets in it.
 *
 * <p>Hoppers and pipes see slot 0, which takes empty buckets, slot 1, which takes glass bottles, and slots 2 to 10, which
 * give the milk.
 */
public class MilkingMachineBlockEntity extends BlockEntity {
    public static final int BUCKETS = 0;
    public static final int BOTTLES = 1;
    public static final int FIRST_MILK = 2;
    /** Stacks of milk it holds. */
    public static final int MILK_SLOTS = 9;
    /** Empty buckets it holds. */
    public static final int BUCKET_LIMIT = 16;
    /** How far up and down it reaches. */
    public static final int HEIGHT = 1;
    /** Ticks the hose stays on an animal after milking it. */
    public static final int HOSE_TIME = 50;
    /** Ticks between tries at passing milk to what's under the machine. */
    private static final int PASS_INTERVAL = 20;

    private final ItemStackHandler items = new ItemStackHandler(FIRST_MILK + MILK_SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case BUCKETS -> stack.is(Items.BUCKET);
                case BOTTLES -> stack.is(Items.GLASS_BOTTLE);
                default -> true;
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == BUCKETS ? BUCKET_LIMIT : super.getSlotLimit(slot);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            updateLook();
        }
    };
    private final IItemHandler automation = new AutomationHandler();
    private int cooldown;
    private int passClock;
    /** The animal the hose is on, by entity id, or -1. Synced to clients for the hose. */
    private int hoseTarget = -1;
    /** Ticks the hose stays on {@link #hoseTarget}. */
    private int hoseTicks;

    public MilkingMachineBlockEntity(BlockPos pos, BlockState state) {
        super(MilkingParlor.MILKING_MACHINE_BLOCK_ENTITY.get(), pos, state);
    }

    public IItemHandler getItemHandler() {
        return automation;
    }

    public int buckets() {
        return items.getStackInSlot(BUCKETS).getCount();
    }

    public int bottles() {
        return items.getStackInSlot(BOTTLES).getCount();
    }

    /** Whether it has a bucket or a bottle to milk into. */
    public boolean hasContainers() {
        return buckets() > 0 || bottles() > 0;
    }

    /**
     * Puts empty buckets or glass bottles from {@code stack} in, as many as fit. Doesn't change {@code stack}: returns how many
     * it took.
     */
    public int putContainers(ItemStack stack) {
        int slot = stack.is(Items.BUCKET) ? BUCKETS : stack.is(Items.GLASS_BOTTLE) ? BOTTLES : -1;
        if (slot < 0) {
            return 0;
        }
        ItemStack left = items.insertItem(slot, stack.copy(), false);
        return stack.getCount() - left.getCount();
    }

    /** Takes all the empty buckets and bottles out. */
    public List<ItemStack> takeContainers() {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot : new int[] {BUCKETS, BOTTLES}) {
            ItemStack stack = items.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                taken.add(stack);
                items.setStackInSlot(slot, ItemStack.EMPTY);
            }
        }
        return taken;
    }

    /** The milk waiting in it, one entry a slot, empty slots left out. Copies. */
    public List<ItemStack> milk() {
        List<ItemStack> milk = new ArrayList<>();
        for (int slot = FIRST_MILK; slot < FIRST_MILK + MILK_SLOTS; slot++) {
            if (!items.getStackInSlot(slot).isEmpty()) {
                milk.add(items.getStackInSlot(slot).copy());
            }
        }
        return milk;
    }

    /** How many slots of milk are waiting in it. */
    public int milkSlotsUsed() {
        int used = 0;
        for (int slot = FIRST_MILK; slot < FIRST_MILK + MILK_SLOTS; slot++) {
            if (!items.getStackInSlot(slot).isEmpty()) {
                used++;
            }
        }
        return used;
    }

    /** Takes all the milk out. */
    public List<ItemStack> takeMilk() {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot = FIRST_MILK; slot < FIRST_MILK + MILK_SLOTS; slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                taken.add(stack);
                items.setStackInSlot(slot, ItemStack.EMPTY);
            }
        }
        return taken;
    }

    /** Whether it has a free slot for another lot of milk. */
    public boolean hasRoom() {
        return milkSlotsUsed() < MILK_SLOTS;
    }

    /** The space it milks animals in. */
    public AABB reach() {
        int radius = Config.MILKING_MACHINE_RADIUS.get();
        return new AABB(worldPosition).inflate(radius, HEIGHT, radius);
    }

    /** The animal the hose is on, on either side, or null. */
    @Nullable
    public Animal hoseTarget() {
        if (level == null || hoseTicks <= 0 || hoseTarget < 0) {
            return null;
        }
        Entity entity = level.getEntity(hoseTarget);
        return entity instanceof Animal animal && animal.isAlive() ? animal : null;
    }

    /** Ticks the hose stays on its animal. */
    public int hoseTicks() {
        return hoseTicks;
    }

    // ---- ticking

    /** Called every tick on the server. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, MilkingMachineBlockEntity machine) {
        if (machine.hoseTicks > 0) {
            machine.holdStill();
        }
        if (++machine.passClock >= PASS_INTERVAL) {
            machine.passClock = 0;
            machine.passMilkDown();
        }
        if (--machine.cooldown > 0) {
            return;
        }
        machine.cooldown = Config.MILKING_MACHINE_INTERVAL.get();
        machine.milkOne((ServerLevel) level, machine.reach());
    }

    /** Called every tick on the client: the hose comes off when its time is up. */
    public static void clientTick(Level level, BlockPos pos, BlockState state, MilkingMachineBlockEntity machine) {
        if (machine.hoseTicks > 0) {
            machine.hoseTicks--;
        }
    }

    /** Keeps the animal on the hose standing still and looking at the machine until it's done. */
    private void holdStill() {
        Animal animal = hoseTarget();
        if (--hoseTicks <= 0 || animal == null) {
            hoseTicks = 0;
            hoseTarget = -1;
            return;
        }
        animal.getNavigation().stop();
        Vec3 here = Vec3.atCenterOf(worldPosition);
        animal.getLookControl().setLookAt(here.x, here.y, here.z);
    }

    /** The animals in {@code area} it could milk now, nearest first. */
    public List<Animal> milkable(ServerLevel level, AABB area) {
        Vec3 here = Vec3.atCenterOf(worldPosition);
        List<Animal> found = new ArrayList<>(level.getEntitiesOfClass(Animal.class, area, MilkingParlor::canMilk));
        found.sort(Comparator.comparingDouble(animal -> animal.distanceToSqr(here)));
        return found;
    }

    /**
     * Milks the nearest animal in {@code area} that has milk, if it has a bucket or bottles (taking empties from what's under
     * it if it ran out) and room for the milk. Returns that animal, or null if it milked none.
     */
    @Nullable
    public Animal milkOne(ServerLevel level, AABB area) {
        if (!hasRoom()) {
            return null;
        }
        List<Animal> animals = milkable(level, area);
        if (animals.isEmpty() || !hasContainers() && !restock()) {
            return null;
        }
        Animal animal = animals.getFirst();
        ItemStack milk;
        if (buckets() > 0) {
            milk = MilkingParlor.milkFrom(animal, 0);
            items.extractItem(BUCKETS, 1, false);
        } else {
            milk = MilkingParlor.milkFrom(animal, bottles());
            items.extractItem(BOTTLES, milk.getCount(), false);
        }
        MilkingParlor.rest(animal);
        level.playSound(null, animal, MilkingParlor.milkingSound(animal), SoundSource.BLOCKS, 1.0F, 1.0F);
        animal.gameEvent(GameEvent.ENTITY_INTERACT);
        FarmLedger.recordGoods(animal, null, milk);
        store(level, milk);
        hoseTarget = animal.getId();
        hoseTicks = HOSE_TIME;
        animal.getNavigation().stop();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        return animal;
    }

    /** Takes empty buckets, or else glass bottles, from what's under the machine. Returns whether it got any. */
    private boolean restock() {
        IItemHandler below = below();
        if (below == null) {
            return false;
        }
        for (int slot : new int[] {BUCKETS, BOTTLES}) {
            for (int from = 0; from < below.getSlots(); from++) {
                ItemStack there = below.getStackInSlot(from);
                if (there.isEmpty() || !items.isItemValid(slot, there)) {
                    continue;
                }
                int room = items.getSlotLimit(slot) - items.getStackInSlot(slot).getCount();
                ItemStack taken = below.extractItem(from, Math.min(room, there.getCount()), false);
                if (!taken.isEmpty()) {
                    ItemStack left = items.insertItem(slot, taken, false);
                    if (!left.isEmpty()) {
                        ItemHandlerHelper.insertItemStacked(below, left, false);
                    }
                }
                if (hasContainers()) {
                    return true;
                }
            }
        }
        return hasContainers();
    }

    /** Puts {@code stack} into what's under the machine, then its own slots; anything left spills out on top. */
    private void store(ServerLevel level, ItemStack stack) {
        IItemHandler below = below();
        if (below != null) {
            stack = ItemHandlerHelper.insertItemStacked(below, stack, false);
        }
        for (int slot = FIRST_MILK; slot < FIRST_MILK + MILK_SLOTS && !stack.isEmpty(); slot++) {
            stack = items.insertItem(slot, stack, false);
        }
        if (!stack.isEmpty()) {
            Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5, stack);
        }
    }

    /** Passes milk waiting in the machine to what's under it, as room comes free there. */
    public void passMilkDown() {
        IItemHandler below = below();
        if (below == null) {
            return;
        }
        for (int slot = FIRST_MILK; slot < FIRST_MILK + MILK_SLOTS; slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack left = ItemHandlerHelper.insertItemStacked(below, stack.copy(), false);
            if (left.getCount() != stack.getCount()) {
                items.setStackInSlot(slot, left);
            }
        }
    }

    /** What takes items under the machine: a chest, a hopper, a Butter Churn, a Cheese Press, or null. */
    @Nullable
    private IItemHandler below() {
        if (level == null) {
            return null;
        }
        BlockPos under = worldPosition.below();
        if (!level.isLoaded(under)) {
            return null;
        }
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, under, Direction.UP);
        return handler == automation ? null : handler;
    }

    /** Shows the milk cans beside the machine: none, one, or two when its slots are full. */
    private void updateLook() {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(MilkingMachineBlock.MILK)) {
            return;
        }
        int used = milkSlotsUsed();
        int cans = used == 0 ? 0 : used < MILK_SLOTS ? 1 : 2;
        BlockState updated = state.setValue(MilkingMachineBlock.MILK, cans);
        if (updated != state) {
            level.setBlock(worldPosition, updated, Block.UPDATE_CLIENTS);
        }
    }

    /** How full it is of milk, for comparators: 0 empty, 15 with every slot full. */
    public int signal() {
        float fullness = 0;
        for (int slot = FIRST_MILK; slot < FIRST_MILK + MILK_SLOTS; slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                fullness += (float) stack.getCount() / Math.min(items.getSlotLimit(slot), stack.getMaxStackSize());
            }
        }
        return fullness == 0 ? 0 : 1 + (int) (fullness / MILK_SLOTS * 14);
    }

    /** Everything in it, for dropping when it's broken. */
    public List<ItemStack> contents() {
        List<ItemStack> contents = new ArrayList<>();
        for (int slot = 0; slot < items.getSlots(); slot++) {
            contents.add(items.getStackInSlot(slot));
        }
        return contents;
    }

    // ---- saving and syncing

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putInt("Cooldown", cooldown);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Items")) {
            items.deserializeNBT(registries, tag.getCompound("Items"));
        }
        cooldown = tag.getInt("Cooldown");
        if (tag.contains("HoseTarget")) {
            hoseTarget = tag.getInt("HoseTarget");
            hoseTicks = tag.getInt("HoseTicks");
        }
    }

    /** What clients see: just which animal the hose is on, and for how long. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("HoseTarget", hoseTarget);
        tag.putInt("HoseTicks", hoseTicks);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Empty buckets and bottles go in (each in its own slot), milk comes out; never the other way round. */
    private final class AutomationHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return items.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot < FIRST_MILK ? items.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot < FIRST_MILK ? ItemStack.EMPTY : items.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot < FIRST_MILK && items.isItemValid(slot, stack);
        }
    }
}
