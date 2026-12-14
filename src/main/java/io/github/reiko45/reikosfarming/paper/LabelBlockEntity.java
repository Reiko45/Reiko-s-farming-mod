package io.github.reiko45.reikosfarming.paper;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a Label shows: the item it was right-clicked with (drawn on the paper with its name under it), the name it was
 * given in an anvil (written in place of the item's), and the colour of dye it's written in.
 */
public class LabelBlockEntity extends BlockEntity {
    private ItemStack icon = ItemStack.EMPTY;
    @Nullable
    private Component customName;
    @Nullable
    private DyeColor ink;

    public LabelBlockEntity(BlockPos pos, BlockState state) {
        super(Papermaking.LABEL_BLOCK_ENTITY.get(), pos, state);
    }

    /** The item drawn on the label, or empty. */
    public ItemStack getIcon() {
        return icon;
    }

    /** Draws one of {@code stack} on the label (empty clears it). */
    public void setIcon(ItemStack stack) {
        icon = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
        changed();
    }

    /** The name it was given in an anvil, if any. */
    @Nullable
    public Component customName() {
        return customName;
    }

    /** The dye it's written in, or null for plain ink. */
    @Nullable
    public DyeColor getInk() {
        return ink;
    }

    public void setInk(@Nullable DyeColor ink) {
        this.ink = ink;
        changed();
    }

    /** What's written on it: its own name if it has one, otherwise the name of the item drawn on it. Null for a blank label. */
    @Nullable
    public Component writing() {
        if (customName != null) {
            return customName;
        }
        return icon.isEmpty() ? null : icon.getHoverName();
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        icon = tag.contains("Icon") ? ItemStack.parseOptional(registries, tag.getCompound("Icon")) : ItemStack.EMPTY;
        customName = tag.contains("CustomName") ? parseCustomNameSafe(tag.getString("CustomName"), registries) : null;
        ink = tag.contains("Ink") ? DyeColor.byName(tag.getString("Ink"), null) : null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!icon.isEmpty()) {
            tag.put("Icon", icon.save(registries));
        }
        if (customName != null) {
            tag.putString("CustomName", Component.Serializer.toJson(customName, registries));
        }
        if (ink != null) {
            tag.putString("Ink", ink.getName());
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    // The name from an anvil goes onto the label when it's stuck on, and back onto the item when it's taken off.

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        customName = input.get(DataComponents.CUSTOM_NAME);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        builder.set(DataComponents.CUSTOM_NAME, customName);
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("CustomName");
    }
}
