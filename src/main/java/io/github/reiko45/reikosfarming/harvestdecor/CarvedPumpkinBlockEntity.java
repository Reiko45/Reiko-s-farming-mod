package io.github.reiko45.reikosfarming.harvestdecor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The face carved in a Carved Pumpkin. It goes with the pumpkin when it's broken, as the item's {@code reikosfarming:carving}. */
public class CarvedPumpkinBlockEntity extends BlockEntity {
    private Carving carving = Carving.EMPTY;

    public CarvedPumpkinBlockEntity(BlockPos pos, BlockState state) {
        super(HarvestDecor.CARVED_PUMPKIN_BLOCK_ENTITY.get(), pos, state);
    }

    public Carving carving() {
        return carving;
    }

    public void setCarving(Carving carving) {
        this.carving = carving;
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        Carving.CODEC.encodeStart(NbtOps.INSTANCE, carving).ifSuccess(encoded -> tag.put("Carving", encoded));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        carving = tag.contains("Carving")
                ? Carving.CODEC.parse(NbtOps.INSTANCE, tag.get("Carving")).result().orElse(Carving.EMPTY)
                : Carving.EMPTY;
    }

    // --- The item keeps the face

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        carving = input.getOrDefault(HarvestDecor.CARVING.get(), Carving.EMPTY);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(HarvestDecor.CARVING.get(), carving);
    }

    @SuppressWarnings("deprecation")
    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("Carving");
    }

    // --- The client draws the face

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
