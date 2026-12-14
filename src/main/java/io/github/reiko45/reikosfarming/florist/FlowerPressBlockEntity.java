package io.github.reiko45.reikosfarming.florist;

import io.github.reiko45.reikosfarming.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What's between a Flower Press's boards: up to {@value #MAX_FLOWERS} of one flower, pressing, or the Pressed Flowers they've
 * become. Flowers press flat in {@code flowerPressTime} ticks.
 */
public class FlowerPressBlockEntity extends BlockEntity {
    /** The most flowers a press holds at once. */
    public static final int MAX_FLOWERS = 4;
    private static final String CONTENTS_TAG = "contents";
    private static final String PROGRESS_TAG = "progress";

    private ItemStack contents = ItemStack.EMPTY;
    private int progress;

    public FlowerPressBlockEntity(BlockPos pos, BlockState state) {
        super(Floristry.FLOWER_PRESS_BLOCK_ENTITY.get(), pos, state);
    }

    public ItemStack getContents() {
        return contents;
    }

    public int getProgress() {
        return progress;
    }

    /** Whether what's in the press has been pressed. */
    public boolean isPressed() {
        return contents.is(Floristry.PRESSED_FLOWER_ITEM.get());
    }

    /**
     * Puts as many of {@code stack} in as fit: into an empty press, or onto the same flower still pressing (which starts it
     * again). Returns how many went in; the stack isn't changed.
     */
    public int insert(ItemStack stack) {
        if (!Floristry.isFloristFlower(stack)) {
            return 0;
        }
        if (contents.isEmpty()) {
            int count = Math.min(MAX_FLOWERS, stack.getCount());
            contents = stack.copyWithCount(count);
            progress = 0;
            changed();
            return count;
        }
        if (isPressed() || !ItemStack.isSameItemSameComponents(contents, stack) || contents.getCount() >= MAX_FLOWERS) {
            return 0;
        }
        int count = Math.min(MAX_FLOWERS - contents.getCount(), stack.getCount());
        contents.grow(count);
        progress = 0;
        changed();
        return count;
    }

    /** Takes everything out of the press, pressed or not. */
    public ItemStack takeAll() {
        ItemStack taken = contents;
        contents = ItemStack.EMPTY;
        progress = 0;
        changed();
        return taken;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FlowerPressBlockEntity press) {
        if (press.contents.isEmpty() || press.isPressed()) {
            return;
        }
        press.progress++;
        if (press.progress >= Config.FLOWER_PRESS_TIME.get()) {
            press.contents = PressedFlowerItem.of(press.contents.getItem(), press.contents.getCount());
            press.progress = 0;
            press.changed();
            level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.8F, 0.8F);
        } else if (press.progress % 20 == 0) {
            press.setChanged();
        }
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide) {
            boolean loaded = !contents.isEmpty();
            BlockState state = getBlockState();
            if (state.hasProperty(FlowerPressBlock.LOADED) && state.getValue(FlowerPressBlock.LOADED) != loaded) {
                level.setBlock(worldPosition, state.setValue(FlowerPressBlock.LOADED, loaded), Block.UPDATE_ALL);
            }
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!contents.isEmpty()) {
            tag.put(CONTENTS_TAG, contents.save(registries));
        }
        tag.putInt(PROGRESS_TAG, progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        contents = tag.contains(CONTENTS_TAG) ? ItemStack.parseOptional(registries, tag.getCompound(CONTENTS_TAG)) : ItemStack.EMPTY;
        progress = tag.getInt(PROGRESS_TAG);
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
