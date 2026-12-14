package io.github.reiko45.reikosfarming.sandwich;

import io.github.reiko45.reikosfarming.toast.Toasting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A sandwich being built on a Sandwich Board: the bread at the bottom, then its fillings one on top of another.
 */
public class SandwichBoardBlockEntity extends BlockEntity {
    /** The bread, then up to {@link SandwichContents#MAX} fillings. */
    public static final int LAYERS = 1 + SandwichContents.MAX;

    private final NonNullList<ItemStack> layers = NonNullList.withSize(LAYERS, ItemStack.EMPTY);

    public SandwichBoardBlockEntity(BlockPos pos, BlockState state) {
        super(Sandwiches.SANDWICH_BOARD_BLOCK_ENTITY.get(), pos, state);
    }

    /** The bread and fillings, bottom first. Don't change the stacks. */
    public NonNullList<ItemStack> layers() {
        return layers;
    }

    /** The bread on the board, or nothing yet. */
    public ItemStack bread() {
        return layers.get(0);
    }

    /** How many fillings are on it. */
    public int fillingCount() {
        int count = 0;
        for (int layer = 1; layer < LAYERS; layer++) {
            if (!layers.get(layer).isEmpty()) {
                count++;
            }
        }
        return count;
    }

    /** How many layers are on it, bread included. */
    public int layerCount() {
        return bread().isEmpty() ? 0 : 1 + fillingCount();
    }

    public boolean isEmpty() {
        return bread().isEmpty();
    }

    /** Whether {@code stack} goes on the board next: bread on an empty board, a filling on bread with room for more. */
    public boolean accepts(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (isEmpty()) {
            return stack.is(Sandwiches.BREADS);
        }
        return fillingCount() < SandwichContents.MAX && stack.is(Sandwiches.FILLINGS) && !stack.is(Sandwiches.BREADS);
    }

    /** Lays one of {@code stack} on the board, if it goes on next. Doesn't change {@code stack}: returns whether one was taken. */
    public boolean add(ItemStack stack) {
        if (!accepts(stack)) {
            return false;
        }
        layers.set(layerCount(), stack.copyWithCount(1));
        changed();
        return true;
    }

    /** Takes the top layer back off, or nothing if the board is empty. */
    public ItemStack takeTop() {
        int top = layerCount() - 1;
        if (top < 0) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = layers.get(top);
        layers.set(top, ItemStack.EMPTY);
        changed();
        return taken;
    }

    /** What's on the board as a sandwich, without taking it: nothing until there's bread and at least one filling. */
    public SandwichContents contents() {
        if (isEmpty() || fillingCount() == 0) {
            return null;
        }
        List<Item> fillings = new ArrayList<>();
        for (int layer = 1; layer < LAYERS; layer++) {
            if (!layers.get(layer).isEmpty()) {
                fillings.add(layers.get(layer).getItem());
            }
        }
        // A sandwich made on toast is a toasted one.
        return new SandwichContents(bread().getItem(), fillings, bread().is(Toasting.C_TOAST));
    }

    /** Closes the sandwich (the bread makes its top slice too) and hands it over, clearing the board; or nothing if it isn't ready. */
    public ItemStack finish() {
        SandwichContents contents = contents();
        if (contents == null) {
            return ItemStack.EMPTY;
        }
        for (int layer = 0; layer < LAYERS; layer++) {
            layers.set(layer, ItemStack.EMPTY);
        }
        changed();
        return contents.toStack();
    }

    /** Saves (which also updates comparators), and tells players nearby so the board shows what's on it. */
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
        ContainerHelper.saveAllItems(tag, layers, true, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        for (int layer = 0; layer < LAYERS; layer++) {
            layers.set(layer, ItemStack.EMPTY);
        }
        ContainerHelper.loadAllItems(tag, layers, registries);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ContainerHelper.saveAllItems(tag, layers, true, registries);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
