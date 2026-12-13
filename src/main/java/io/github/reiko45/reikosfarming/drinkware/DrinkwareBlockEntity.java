package io.github.reiko45.reikosfarming.drinkware;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The glasses standing on a table: up to four, one in each corner of the block (0 north-west, 1 north-east, 2 south-west,
 * 3 south-east), each turned the way it was set down.
 */
public class DrinkwareBlockEntity extends BlockEntity {
    public static final int SLOTS = 4;

    private final NonNullList<ItemStack> glasses = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    /** Which way each glass is turned, in sixteenths of a turn like a sign. */
    private final byte[] rotations = new byte[SLOTS];

    public DrinkwareBlockEntity(BlockPos pos, BlockState state) {
        super(Drinkware.DRINKWARE_BLOCK_ENTITY.get(), pos, state);
    }

    /** The glass in {@code slot}, or empty. Don't change the stack. */
    public ItemStack get(int slot) {
        return glasses.get(slot);
    }

    /** Which way the glass in {@code slot} is turned, 0 to 15. */
    public int rotation(int slot) {
        return rotations[slot];
    }

    public int count() {
        int count = 0;
        for (ItemStack glass : glasses) {
            if (!glass.isEmpty()) {
                count++;
            }
        }
        return count;
    }

    public boolean isEmpty() {
        return count() == 0;
    }

    /** Sets a glass down in {@code slot}, turned {@code rotation}. Returns false if the corner is taken. */
    public boolean add(int slot, ItemStack glass, int rotation) {
        if (slot < 0 || slot >= SLOTS || !glasses.get(slot).isEmpty() || glass.isEmpty()) {
            return false;
        }
        glasses.set(slot, glass.copyWithCount(1));
        rotations[slot] = (byte) (rotation & 15);
        changed();
        return true;
    }

    /** Puts {@code glass} in place of the one in {@code slot}, turned the same way (a glass filled where it stands). */
    public void set(int slot, ItemStack glass) {
        glasses.set(slot, glass.copyWithCount(1));
        changed();
    }

    /** Picks up the glass in {@code slot}: it, or empty. */
    public ItemStack take(int slot) {
        ItemStack glass = glasses.get(slot);
        if (glass.isEmpty()) {
            return ItemStack.EMPTY;
        }
        glasses.set(slot, ItemStack.EMPTY);
        changed();
        return glass;
    }

    /** Every glass on the table, for when it's broken. */
    public NonNullList<ItemStack> contents() {
        return glasses;
    }

    // --- Corners

    /** The corner of the block {@code x}, {@code z} (0 to 1 across the block) is in. */
    public static int slotAt(double x, double z) {
        return (x >= 0.5 ? 1 : 0) + (z >= 0.5 ? 2 : 0);
    }

    /** The middle of {@code slot}'s corner across the block, from 0 to 1. */
    public static double slotX(int slot) {
        return slot % 2 == 0 ? 0.25 : 0.75;
    }

    /** The middle of {@code slot}'s corner along the block, from 0 to 1. */
    public static double slotZ(int slot) {
        return slot < 2 ? 0.25 : 0.75;
    }

    /** The free corner nearest {@code x}, {@code z}, or -1 if there's a glass in each. */
    public int freeSlotNear(double x, double z) {
        return nearest(x, z, true);
    }

    /** The corner with a glass nearest {@code x}, {@code z}, or -1 if there's none. */
    public int glassNear(double x, double z) {
        return nearest(x, z, false);
    }

    private int nearest(double x, double z, boolean free) {
        int best = -1;
        double bestDistance = Double.MAX_VALUE;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (glasses.get(slot).isEmpty() != free) {
                continue;
            }
            double dx = slotX(slot) - x;
            double dz = slotZ(slot) - z;
            double distance = dx * dx + dz * dz;
            if (distance < bestDistance) {
                bestDistance = distance;
                best = slot;
            }
        }
        return best;
    }

    // --- Saving and showing

    private void changed() {
        setChanged();
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        BlockState shown = state;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (shown.hasProperty(DrinkwareBlock.SLOTS[slot])) {
                shown = shown.setValue(DrinkwareBlock.SLOTS[slot], !glasses.get(slot).isEmpty());
            }
        }
        if (shown != state) {
            level.setBlock(worldPosition, shown, Block.UPDATE_ALL);
        }
        level.sendBlockUpdated(worldPosition, shown, shown, Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, glasses, true, registries);
        tag.putByteArray("Rotations", rotations.clone());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        glasses.clear();
        ContainerHelper.loadAllItems(tag, glasses, registries);
        byte[] saved = tag.getByteArray("Rotations");
        for (int slot = 0; slot < SLOTS; slot++) {
            rotations[slot] = slot < saved.length ? (byte) (saved[slot] & 15) : 0;
        }
    }

    /** Players nearby see the glasses and what's in them. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
