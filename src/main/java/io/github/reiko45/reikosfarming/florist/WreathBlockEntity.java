package io.github.reiko45.reikosfarming.florist;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The flowers on a hung wreath, which its model is tinted with. They come from the item it was hung from, and go back onto the
 * item it drops.
 */
public class WreathBlockEntity extends BlockEntity {
    private static final String FLOWERS_TAG = "flowers";

    private Arrangement arrangement = Arrangement.EMPTY;

    public WreathBlockEntity(BlockPos pos, BlockState state) {
        super(Floristry.WREATH_BLOCK_ENTITY.get(), pos, state);
    }

    public Arrangement getArrangement() {
        return arrangement;
    }

    public void setArrangement(Arrangement arrangement) {
        this.arrangement = arrangement;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** The flowers on the wreath at {@code pos}, or none if there isn't one. */
    public static Arrangement arrangementAt(@Nullable BlockGetter level, @Nullable BlockPos pos) {
        if (level != null && pos != null && level.getBlockEntity(pos) instanceof WreathBlockEntity wreath) {
            return wreath.getArrangement();
        }
        return Arrangement.EMPTY;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        Arrangement.CODEC.encodeStart(NbtOps.INSTANCE, arrangement).ifSuccess(flowers -> tag.put(FLOWERS_TAG, flowers));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        arrangement = tag.contains(FLOWERS_TAG)
                ? Arrangement.CODEC.parse(NbtOps.INSTANCE, tag.get(FLOWERS_TAG)).result().orElse(Arrangement.EMPTY)
                : Arrangement.EMPTY;
        if (level != null && level.isClientSide) {
            // New flowers from the server: draw the wreath again in their colours.
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        arrangement = input.getOrDefault(Floristry.ARRANGEMENT.get(), Arrangement.EMPTY);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(Floristry.ARRANGEMENT.get(), arrangement);
    }

    @Override
    @SuppressWarnings("deprecation") // Still how a block entity says which saved keys its components replace.
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove(FLOWERS_TAG);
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
