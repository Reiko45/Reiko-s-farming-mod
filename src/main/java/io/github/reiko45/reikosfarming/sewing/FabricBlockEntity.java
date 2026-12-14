package io.github.reiko45.reikosfarming.sewing;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a placed quilt, curtain or rug remembers: its {@link FabricColors}, which the block's model is tinted with. They come from
 * the item it was placed from, and go back onto the item it drops.
 */
public class FabricBlockEntity extends BlockEntity {
    private static final String MAIN_TAG = "main";
    private static final String TRIM_TAG = "trim";

    private FabricColors colors = FabricColors.DEFAULT;

    public FabricBlockEntity(BlockPos pos, BlockState state) {
        super(Sewing.FABRIC_BLOCK_ENTITY.get(), pos, state);
    }

    public FabricColors getColors() {
        return colors;
    }

    public void setColors(FabricColors colors) {
        this.colors = colors;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** The item this block drops or is picked as, in its colours. */
    public ItemStack asItem() {
        ItemStack stack = new ItemStack(getBlockState().getBlock());
        stack.set(Sewing.FABRIC_COLORS.get(), colors);
        return stack;
    }

    /** The colours of the fabric block at {@code pos}, or undyed linen if there isn't one. */
    public static FabricColors colorsAt(@Nullable net.minecraft.world.level.BlockGetter level, @Nullable BlockPos pos) {
        if (level != null && pos != null && level.getBlockEntity(pos) instanceof FabricBlockEntity fabric) {
            return fabric.getColors();
        }
        return FabricColors.DEFAULT;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(MAIN_TAG, colors.main());
        tag.putInt(TRIM_TAG, colors.trim());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        int main = tag.contains(MAIN_TAG) ? tag.getInt(MAIN_TAG) : FabricColors.NATURAL;
        colors = new FabricColors(main, tag.contains(TRIM_TAG) ? tag.getInt(TRIM_TAG) : main);
        if (level != null && level.isClientSide) {
            // New colours from the server: draw the block again in them.
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        colors = input.getOrDefault(Sewing.FABRIC_COLORS.get(), FabricColors.DEFAULT);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(Sewing.FABRIC_COLORS.get(), colors);
    }

    @Override
    @SuppressWarnings("deprecation") // Still how a block entity says which saved keys its components replace.
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove(MAIN_TAG);
        tag.remove(TRIM_TAG);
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
