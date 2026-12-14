package io.github.reiko45.reikosfarming.cake;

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
 * How a layer or birthday cake that's set down is made and decorated, which its model is tinted with, and whether a wish has been
 * made on its candles. It comes from the item it was set down from, and goes back onto the item a whole cake drops.
 */
public class LayerCakeBlockEntity extends BlockEntity {
    private static final String DECOR_TAG = "Cake";
    private static final String WISHED_TAG = "Wished";

    private CakeDecor decor = CakeDecor.DEFAULT;
    private boolean wished;

    public LayerCakeBlockEntity(BlockPos pos, BlockState state) {
        super(Cakes.LAYER_CAKE_BLOCK_ENTITY.get(), pos, state);
    }

    public CakeDecor decor() {
        return decor;
    }

    public void setDecor(CakeDecor decor) {
        this.decor = decor;
        changed();
    }

    /** Whether someone has blown out this birthday cake's candles and made a wish. Only the first wish counts. */
    public boolean wished() {
        return wished;
    }

    public void setWished() {
        wished = true;
        changed();
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** How the cake at {@code pos} is decorated, or the plain default if there's none there. */
    public static CakeDecor decorAt(@Nullable BlockGetter level, @Nullable BlockPos pos) {
        return level != null && pos != null && level.getBlockEntity(pos) instanceof LayerCakeBlockEntity cake ? cake.decor : CakeDecor.DEFAULT;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CakeDecor.CODEC.encodeStart(NbtOps.INSTANCE, decor).ifSuccess(encoded -> tag.put(DECOR_TAG, encoded));
        if (wished) {
            tag.putBoolean(WISHED_TAG, true);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        decor = tag.contains(DECOR_TAG)
                ? CakeDecor.CODEC.parse(NbtOps.INSTANCE, tag.get(DECOR_TAG)).result().orElse(CakeDecor.DEFAULT)
                : CakeDecor.DEFAULT;
        wished = tag.getBoolean(WISHED_TAG);
        if (level != null && level.isClientSide()) {
            // New decorations from the server: draw the cake again in its colours.
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        CakeDecor fromItem = input.get(Cakes.CAKE.get());
        if (fromItem != null) {
            decor = fromItem;
        } else if (getBlockState().getBlock() instanceof BirthdayCakeBlock) {
            decor = CakeDecor.DEFAULT.withSprinkles();
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(Cakes.CAKE.get(), decor);
    }

    @Override
    @SuppressWarnings("deprecation") // Still how a block entity says which saved keys its components replace.
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove(DECOR_TAG);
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
