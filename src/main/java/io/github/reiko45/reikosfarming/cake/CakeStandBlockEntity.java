package io.github.reiko45.reikosfarming.cake;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The whole cake on a Cake Stand, and how many slices of it are left. A cake put on keeps the slices it had (a cake picked up with
 * slices gone keeps them in its block state), and goes back the same way.
 */
public class CakeStandBlockEntity extends BlockEntity {
    private ItemStack cake = ItemStack.EMPTY;
    private int slices;

    public CakeStandBlockEntity(BlockPos pos, BlockState state) {
        super(Cakes.CAKE_STAND_BLOCK_ENTITY.get(), pos, state);
    }

    /** The cake on the stand, as a whole one (its slices gone aren't on it), or empty. */
    public ItemStack cake() {
        return cake;
    }

    /** Slices left of the cake on the stand. */
    public int slices() {
        return slices;
    }

    /** Slices gone from the cake on the stand: how far it's eaten, as a cake block's {@code bites}. */
    public int bites() {
        return cake.isEmpty() ? 0 : totalSlices(cake) - slices;
    }

    /** Slices in a whole {@code cake}: seven for vanilla's cake and the Honey Cake. */
    public static int totalSlices(ItemStack cake) {
        if (cake.getItem() instanceof BlockItem block && block.getBlock() instanceof SlicedCake sliced) {
            return sliced.slices();
        }
        return CakeBlock.MAX_BITES + 1;
    }

    /** Slices already gone from {@code cake}, from its block state. */
    private static int bitesOf(ItemStack cake) {
        BlockItemStateProperties state = cake.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY);
        Integer bites = state.get(CakeBlock.BITES);
        return bites == null ? 0 : Math.max(0, Math.min(bites, totalSlices(cake) - 1));
    }

    /** Puts one of {@code stack} on the stand, if it's empty and the stand takes it. */
    public boolean put(ItemStack stack) {
        if (!cake.isEmpty() || !stack.is(Cakes.CAKE_STAND_CAKES)) {
            return false;
        }
        cake = stack.copyWithCount(1);
        slices = totalSlices(cake) - bitesOf(cake);
        cake.remove(DataComponents.BLOCK_STATE);
        changed();
        return true;
    }

    /** Cuts a slice off the cake on the stand: empty if there's none. The last slice leaves the stand empty. */
    public ItemStack cutSlice() {
        if (cake.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack slice = CakeSliceItem.of(cake.getItem(), cake.getItem() instanceof CakeItem item && item.decorated() ? CakeItem.decorOf(cake) : null);
        slices--;
        if (slices <= 0) {
            cake = ItemStack.EMPTY;
            slices = 0;
        }
        changed();
        return slice;
    }

    /** Takes the cake off the stand, with what slices are gone kept in its block state: empty if there's none. */
    public ItemStack takeCake() {
        if (cake.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = cake.copy();
        int bites = bites();
        if (bites > 0) {
            taken.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(CakeBlock.BITES, bites));
        }
        cake = ItemStack.EMPTY;
        slices = 0;
        changed();
        return taken;
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!cake.isEmpty()) {
            tag.put("Cake", cake.save(registries));
            tag.putInt("Slices", slices);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        cake = tag.contains("Cake") ? ItemStack.parseOptional(registries, tag.getCompound("Cake")) : ItemStack.EMPTY;
        slices = cake.isEmpty() ? 0 : Math.max(1, Math.min(tag.getInt("Slices"), totalSlices(cake)));
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }
}
