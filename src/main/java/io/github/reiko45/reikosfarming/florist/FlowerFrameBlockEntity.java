package io.github.reiko45.reikosfarming.florist;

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

/** The Pressed Flowers under the glass of a Flower Frame: up to {@value #MAX_FLOWERS}, in the order they were put in. */
public class FlowerFrameBlockEntity extends BlockEntity {
    public static final int MAX_FLOWERS = 3;

    private final NonNullList<ItemStack> flowers = NonNullList.withSize(MAX_FLOWERS, ItemStack.EMPTY);

    public FlowerFrameBlockEntity(BlockPos pos, BlockState state) {
        super(Floristry.FLOWER_FRAME_BLOCK_ENTITY.get(), pos, state);
    }

    public NonNullList<ItemStack> flowers() {
        return flowers;
    }

    public int count() {
        int count = 0;
        for (ItemStack flower : flowers) {
            if (!flower.isEmpty()) {
                count++;
            }
        }
        return count;
    }

    /** Puts one of the Pressed Flowers {@code stack} in the frame, if there's room. Returns whether it did (the stack isn't changed). */
    public boolean add(ItemStack stack) {
        int count = count();
        if (!stack.is(Floristry.PRESSED_FLOWER_ITEM.get()) || count >= MAX_FLOWERS) {
            return false;
        }
        flowers.set(count, stack.copyWithCount(1));
        changed();
        return true;
    }

    /** Takes the last flower put in back out, or returns an empty stack if there are none. */
    public ItemStack takeLast() {
        int count = count();
        if (count == 0) {
            return ItemStack.EMPTY;
        }
        ItemStack flower = flowers.get(count - 1);
        flowers.set(count - 1, ItemStack.EMPTY);
        changed();
        return flower;
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, flowers, true, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        for (int i = 0; i < flowers.size(); i++) {
            flowers.set(i, ItemStack.EMPTY);
        }
        ContainerHelper.loadAllItems(tag, flowers, registries);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
