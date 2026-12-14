package io.github.reiko45.reikosfarming.florist;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** What stands in a Flower Vase: a bouquet, or a single flower, or nothing. */
public class FlowerVaseBlockEntity extends BlockEntity {
    private static final String FLOWERS_TAG = "flowers";

    private ItemStack flowers = ItemStack.EMPTY;

    public FlowerVaseBlockEntity(BlockPos pos, BlockState state) {
        super(Floristry.FLOWER_VASE_BLOCK_ENTITY.get(), pos, state);
    }

    public ItemStack getFlowers() {
        return flowers;
    }

    /** Whether {@code stack} can stand in a vase: a bouquet, or any flower the bench takes. */
    public static boolean fits(ItemStack stack) {
        return stack.is(Floristry.BOUQUET.get()) || Floristry.isFloristFlower(stack);
    }

    public void setFlowers(ItemStack flowers) {
        this.flowers = flowers;
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!flowers.isEmpty()) {
            tag.put(FLOWERS_TAG, flowers.save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        flowers = tag.contains(FLOWERS_TAG) ? ItemStack.parseOptional(registries, tag.getCompound(FLOWERS_TAG)) : ItemStack.EMPTY;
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
