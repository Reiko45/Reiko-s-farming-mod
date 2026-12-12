package io.github.reiko45.reikosfarming.shearing;

import io.github.reiko45.reikosfarming.Config;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.IShearable;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * A Shearing Station's shears, the wool in its bin, and its timer.
 *
 * <p>Every {@code shearingStationInterval} ticks it shears the nearest grown sheep (any animal in
 * {@code reikosfarming:shearing_station_shears}) with wool within {@code shearingStationRadius}
 * blocks, which wears its shears down like a player's would. The wool drops into whatever takes
 * items under the station (a chest, a hopper, a Weaving Loom or a Dye Vat); what doesn't fit there
 * waits in the bin, and it stops shearing once the bin has no free slot.
 *
 * <p>Hoppers and pipes see slot 0, which takes a pair of shears, and slots 1 to 9, which give the wool.
 */
public class ShearingStationBlockEntity extends BlockEntity {
    public static final int SHEARS = 0;
    /** Stacks of wool the bin holds. */
    public static final int WOOL_SLOTS = 9;
    /** How far up and down it reaches, like a Feeding Trough. */
    public static final int HEIGHT = 2;
    /** Ticks between tries at passing wool from the bin to what's under the station. */
    private static final int PASS_INTERVAL = 20;

    private final ItemStackHandler items = new ItemStackHandler(1 + WOOL_SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot != SHEARS || Shearing.isShears(stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == SHEARS ? 1 : super.getSlotLimit(slot);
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

    public ShearingStationBlockEntity(BlockPos pos, BlockState state) {
        super(Shearing.SHEARING_STATION_BLOCK_ENTITY.get(), pos, state);
    }

    public IItemHandler getItemHandler() {
        return automation;
    }

    /** The shears on its hook, or empty. Don't change the stack. */
    public ItemStack getShears() {
        return items.getStackInSlot(SHEARS);
    }

    public boolean hasShears() {
        return !getShears().isEmpty();
    }

    /** Hangs a pair of shears on the hook, if it has none. Doesn't change {@code stack}: returns whether one was taken. */
    public boolean putShears(ItemStack stack) {
        if (hasShears() || !Shearing.isShears(stack)) {
            return false;
        }
        items.setStackInSlot(SHEARS, stack.copyWithCount(1));
        return true;
    }

    /** Takes the shears off the hook. */
    public ItemStack takeShears() {
        ItemStack shears = getShears();
        items.setStackInSlot(SHEARS, ItemStack.EMPTY);
        return shears;
    }

    /** The wool in the bin, one entry a slot, empty slots left out. Copies. */
    public List<ItemStack> wool() {
        List<ItemStack> wool = new ArrayList<>();
        for (int slot = 1; slot <= WOOL_SLOTS; slot++) {
            if (!items.getStackInSlot(slot).isEmpty()) {
                wool.add(items.getStackInSlot(slot).copy());
            }
        }
        return wool;
    }

    /** How many items of wool are in the bin. */
    public int woolCount() {
        int count = 0;
        for (int slot = 1; slot <= WOOL_SLOTS; slot++) {
            count += items.getStackInSlot(slot).getCount();
        }
        return count;
    }

    /** Takes all the wool out of the bin. */
    public List<ItemStack> takeWool() {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot = 1; slot <= WOOL_SLOTS; slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                taken.add(stack);
                items.setStackInSlot(slot, ItemStack.EMPTY);
            }
        }
        return taken;
    }

    /** Whether the bin has a free slot, so a sheep's wool will fit. */
    public boolean hasRoom() {
        for (int slot = 1; slot <= WOOL_SLOTS; slot++) {
            if (items.getStackInSlot(slot).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** The space it shears sheep in. */
    public AABB reach() {
        int radius = Config.SHEARING_STATION_RADIUS.get();
        return new AABB(worldPosition).inflate(radius, HEIGHT, radius);
    }

    /** Called every tick on the server. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, ShearingStationBlockEntity station) {
        if (++station.passClock >= PASS_INTERVAL) {
            station.passClock = 0;
            station.passWoolDown();
        }
        if (--station.cooldown > 0) {
            return;
        }
        station.cooldown = Config.SHEARING_STATION_INTERVAL.get();
        station.shearOne((ServerLevel) level, station.reach());
    }

    /** The animals in {@code area} it could shear now, nearest first. */
    public List<LivingEntity> shearable(ServerLevel level, AABB area) {
        ItemStack shears = getShears();
        Vec3 here = Vec3.atCenterOf(worldPosition);
        List<LivingEntity> found = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class, area, entity -> entity.isAlive()
                && entity.getType().is(Shearing.SHEARS)
                && entity instanceof IShearable target
                && target.isShearable(null, shears, level, entity.blockPosition())));
        found.sort(Comparator.comparingDouble(entity -> entity.distanceToSqr(here)));
        return found;
    }

    /**
     * Shears the nearest animal in {@code area} that has wool, if it has shears and room for the wool.
     * Returns that animal, or null if it sheared none.
     */
    @Nullable
    public LivingEntity shearOne(ServerLevel level, AABB area) {
        if (!hasShears() || !hasRoom()) {
            return null;
        }
        List<LivingEntity> targets = shearable(level, area);
        if (targets.isEmpty()) {
            return null;
        }
        LivingEntity target = targets.getFirst();
        ItemStack shears = getShears().copy();
        List<ItemStack> drops = ((IShearable) target).onSheared(null, shears, level, target.blockPosition());
        target.gameEvent(GameEvent.SHEAR);
        shears.hurtAndBreak(1, level, (LivingEntity) null, item -> level.playSound(null, worldPosition, SoundEvents.ITEM_BREAK,
                SoundSource.BLOCKS, 0.8F, 0.8F + level.getRandom().nextFloat() * 0.4F));
        items.setStackInSlot(SHEARS, shears.isEmpty() ? ItemStack.EMPTY : shears);
        for (ItemStack drop : drops) {
            store(level, drop.copy());
        }
        return target;
    }

    /** Drops {@code stack} into what's under the station, then the bin; anything left spills out on top. */
    private void store(ServerLevel level, ItemStack stack) {
        IItemHandler below = below();
        if (below != null) {
            stack = ItemHandlerHelper.insertItemStacked(below, stack, false);
        }
        for (int slot = 1; slot <= WOOL_SLOTS && !stack.isEmpty(); slot++) {
            stack = items.insertItem(slot, stack, false);
        }
        if (!stack.isEmpty()) {
            Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5, stack);
        }
    }

    /** Passes wool waiting in the bin to what's under the station, as room comes free there. */
    public void passWoolDown() {
        IItemHandler below = below();
        if (below == null) {
            return;
        }
        for (int slot = 1; slot <= WOOL_SLOTS; slot++) {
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

    /** What takes items under the station: a chest, a hopper, a Weaving Loom, a Dye Vat, or null. */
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

    /** Shows the shears on the hook and how full the bin is. */
    private void updateLook() {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(ShearingStationBlock.WOOL)) {
            return;
        }
        int wool = woolCount();
        int fill = wool == 0 ? 0 : hasRoom() ? 1 : 2;
        BlockState updated = state.setValue(ShearingStationBlock.HAS_SHEARS, hasShears()).setValue(ShearingStationBlock.WOOL, fill);
        if (updated != state) {
            level.setBlock(worldPosition, updated, Block.UPDATE_CLIENTS);
        }
    }

    /** How full the bin is, for comparators: 0 empty, 15 with every slot full. */
    public int signal() {
        float fullness = 0;
        for (int slot = 1; slot <= WOOL_SLOTS; slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (!stack.isEmpty()) {
                fullness += (float) stack.getCount() / Math.min(items.getSlotLimit(slot), stack.getMaxStackSize());
            }
        }
        return fullness == 0 ? 0 : 1 + (int) (fullness / WOOL_SLOTS * 14);
    }

    /** Everything in it, for dropping when it's broken. */
    public List<ItemStack> contents() {
        List<ItemStack> contents = new ArrayList<>();
        for (int slot = 0; slot < items.getSlots(); slot++) {
            contents.add(items.getStackInSlot(slot));
        }
        return contents;
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putInt("Cooldown", cooldown);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
        cooldown = tag.getInt("Cooldown");
    }

    /** Shears go in (one pair, on an empty hook), wool comes out; never the other way round. */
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
            return slot == SHEARS ? items.insertItem(SHEARS, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == SHEARS ? ItemStack.EMPTY : items.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == SHEARS && items.isItemValid(SHEARS, stack);
        }
    }
}
