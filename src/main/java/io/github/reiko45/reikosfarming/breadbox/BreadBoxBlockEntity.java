package io.github.reiko45.reikosfarming.breadbox;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;

/**
 * A Bread Box's nine places for bread. Bread kept here doesn't go stale: each day that goes by, the day every loaf in it was
 * baked moves on a day too (see {@link Staleness}), so a loaf comes out as fresh as it went in. Bread already stale when it
 * goes in turns to Stale Bread as it would anywhere; the box keeps bread, it doesn't bring it back.
 */
public class BreadBoxBlockEntity extends BaseContainerBlockEntity {
    public static final int SIZE = 9;
    /** No day seen yet. */
    private static final int UNSET = Integer.MIN_VALUE;

    private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private final IItemHandler itemHandler = new InvWrapper(this);
    /** The last day the box looked at the clock. */
    private int lastDay = UNSET;
    private boolean contentsChanged = true;

    private final ContainerOpenersCounter openersCounter = new ContainerOpenersCounter() {
        @Override
        protected void onOpen(Level level, BlockPos pos, BlockState state) {
            playSound(state, SoundEvents.BARREL_OPEN);
            setOpen(state, true);
        }

        @Override
        protected void onClose(Level level, BlockPos pos, BlockState state) {
            playSound(state, SoundEvents.BARREL_CLOSE);
            setOpen(state, false);
        }

        @Override
        protected void openerCountChanged(Level level, BlockPos pos, BlockState state, int count, int openCount) {
        }

        @Override
        protected boolean isOwnContainer(Player player) {
            return player.containerMenu instanceof BreadBoxMenu menu && menu.container() == BreadBoxBlockEntity.this;
        }
    };

    public BreadBoxBlockEntity(BlockPos pos, BlockState state) {
        super(BreadBoxes.BREAD_BOX_BLOCK_ENTITY.get(), pos, state);
    }

    /** Whether {@code stack} goes in a Bread Box: bread, stale or fresh, and the other baked goods in {@code #reikosfarming:bread_box_goods}. */
    public static boolean accepts(ItemStack stack) {
        return stack.is(BreadBoxes.BREAD_BOX_GOODS) || Staleness.goesStale(stack) || stack.is(BreadBoxes.STALE_BREAD.get());
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    // --- Keeping it fresh

    public static void serverTick(Level level, BlockPos pos, BlockState state, BreadBoxBlockEntity box) {
        box.tick();
    }

    /** Moves the bread's baking days on with the days that have gone by, and checks bread that has just gone in. */
    public void tick() {
        if (level != null) {
            tickOn(Staleness.today(level));
        }
    }

    /** {@link #tick()} on the world's day {@code today}. */
    public void tickOn(int today) {
        if (lastDay == UNSET) {
            lastDay = today;
        } else if (today != lastDay) {
            int gone = today - lastDay;
            lastDay = today;
            if (gone > 0) {
                for (ItemStack stack : items) {
                    if (Staleness.goesStale(stack)) {
                        Staleness.keepFresh(stack, gone);
                    }
                }
            }
            setChanged();
        }
        if (contentsChanged) {
            contentsChanged = false;
            for (int slot = 0; slot < items.size(); slot++) {
                ItemStack replacement = Staleness.checked(items.get(slot), today);
                if (replacement != null) {
                    items.set(slot, replacement);
                    setChanged();
                }
            }
        }
    }

    // --- The container

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
        contentsChanged = true;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        super.setItem(slot, stack);
        contentsChanged = true;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return accepts(stack);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("container.reikosfarming.bread_box");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new BreadBoxMenu(id, inventory, this);
    }

    @Override
    public void startOpen(Player player) {
        if (!remove && !player.isSpectator()) {
            openersCounter.incrementOpeners(player, getLevel(), getBlockPos(), getBlockState());
        }
    }

    @Override
    public void stopOpen(Player player) {
        if (!remove && !player.isSpectator()) {
            openersCounter.decrementOpeners(player, getLevel(), getBlockPos(), getBlockState());
        }
    }

    public void recheckOpen() {
        if (!remove) {
            openersCounter.recheckOpeners(getLevel(), getBlockPos(), getBlockState());
        }
    }

    private void setOpen(BlockState state, boolean open) {
        if (level != null && state.hasProperty(BreadBoxBlock.OPEN)) {
            level.setBlock(getBlockPos(), state.setValue(BreadBoxBlock.OPEN, open), 3);
        }
    }

    private void playSound(BlockState state, SoundEvent sound) {
        if (level != null) {
            level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 0.4F, level.random.nextFloat() * 0.1F + 1.2F);
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        if (lastDay != UNSET) {
            tag.putInt("LastDay", lastDay);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        lastDay = tag.contains("LastDay") ? tag.getInt("LastDay") : UNSET;
        contentsChanged = true;
    }
}
