package io.github.reiko45.reikosfarming.pie;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a pie set down is filled with, which its model is tinted with. It comes from the item it was set down from, and goes
 * back onto the item a whole pie drops.
 */
public class PieBlockEntity extends BlockEntity {
    private static final String FILLING_TAG = "Filling";

    @Nullable
    private Item filling;

    public PieBlockEntity(BlockPos pos, BlockState state) {
        super(Pies.PIE_BLOCK_ENTITY.get(), pos, state);
    }

    /** What it's filled with, or nothing for a pie that came from a command. */
    @Nullable
    public Item filling() {
        return filling;
    }

    public void setFilling(@Nullable Item filling) {
        this.filling = filling == Items.AIR ? null : filling;
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** What the pie at {@code pos} is filled with, or nothing. */
    @Nullable
    public static Item fillingAt(@Nullable BlockGetter level, @Nullable BlockPos pos) {
        return level != null && pos != null && level.getBlockEntity(pos) instanceof PieBlockEntity pie ? pie.filling : null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (filling != null) {
            tag.putString(FILLING_TAG, BuiltInRegistries.ITEM.getKey(filling).toString());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ResourceLocation id = ResourceLocation.tryParse(tag.getString(FILLING_TAG));
        Item item = id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
        filling = item == Items.AIR ? null : item;
        if (level != null && level.isClientSide()) {
            // A new filling from the server: draw the pie again in its colours.
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        filling = input.get(Pies.FILLING.get());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (filling != null) {
            components.set(Pies.FILLING.get(), filling);
        }
    }

    @Override
    @SuppressWarnings("deprecation") // Still how a block entity says which saved keys its components replace.
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove(FILLING_TAG);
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
