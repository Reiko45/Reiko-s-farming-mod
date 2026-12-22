package io.github.reiko45.reikosfarming.gamefish;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The fish on a {@link TrophyMountBlock Trophy Mount}. */
public class TrophyMountBlockEntity extends BlockEntity {
    /** How much of what a fish has over an ordinary one is to be seen on the wall. */
    private static final float TAMED = 0.55F;

    private ItemStack fish = ItemStack.EMPTY;
    /** What's drawn, on the client: made once for each fish. */
    @Nullable
    private LivingEntity shown;
    private boolean looked;

    public TrophyMountBlockEntity(BlockPos pos, BlockState state) {
        super(GameFish.TROPHY_MOUNT_BLOCK_ENTITY.get(), pos, state);
    }

    public ItemStack getFish() {
        return fish;
    }

    public void setFish(ItemStack stack) {
        fish = stack;
        looked = false;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    /** The fish itself, or null with none on it: the bigger it was the bigger it looks, but a whopper is kept from covering everything next to it. */
    @Nullable
    public LivingEntity shown() {
        if (!looked && level != null) {
            looked = true;
            shown = null;
            FishSize size = FishSize.of(fish);
            FishCatch prize = FishCatch.of(fish);
            if (size != null && prize != null && size.entity().isPresent()) {
                Entity made = size.entity().get().create(level);
                if (made instanceof LivingEntity living) {
                    AttributeInstance scale = living.getAttribute(Attributes.SCALE);
                    if (scale != null) {
                        float real = size.scale(prize.weight());
                        scale.setBaseValue(real <= 1.0F ? real : 1.0F + (real - 1.0F) * TAMED);
                    }
                    // Whatever moves by its own number stays put.
                    living.setId(0);
                    living.refreshDimensions();
                    shown = living;
                }
            }
        }
        return shown;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!fish.isEmpty()) {
            tag.put("Fish", fish.save(registries));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        fish = tag.contains("Fish") ? ItemStack.parseOptional(registries, tag.getCompound("Fish")) : ItemStack.EMPTY;
        looked = false;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        // A tag with nothing in it isn't read at the other end, and an empty mount has to be told too.
        tag.putBoolean("Empty", fish.isEmpty());
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
