package io.github.reiko45.reikosfarming.conveying;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Belt Splitter's belt. What comes onto it is shared out: it takes each lot offered to it in even shares, one for each way out with
 * something there (a lot of nine with three ways out comes on as three lots of three). As each lot reaches the middle it goes to the
 * next of its ways out, in turn (left, straight on, right), that has something there to take it and room for it; ways out with
 * nothing there are left out of the turn. If every way out with something there is full, the lot waits in the middle until one has
 * room. With nothing at any of them it goes straight on.
 */
public class BeltSplitterBlockEntity extends ConveyorBeltBlockEntity {
    /** Which way out is next: 0 left, 1 straight on, 2 right. */
    private int turn;
    /** What's being shared out of the last lot offered: one of it, how many of it are still to come on, and how many in each share. */
    private ItemStack sharing = ItemStack.EMPTY;
    private int sharingLeft;
    private int share;

    public BeltSplitterBlockEntity(BlockPos pos, BlockState state) {
        super(Conveying.BELT_SPLITTER_BLOCK_ENTITY.get(), pos, state);
    }

    @Override
    protected boolean sorts() {
        return true;
    }

    /** Its ways out, in the order it takes turns: left, straight on, right. */
    private Direction[] waysOut() {
        Direction facing = getFacing();
        return new Direction[] {facing.getCounterClockWise(), facing, facing.getClockWise()};
    }

    @Nullable
    @Override
    protected Direction chooseExit(ItemStack stack) {
        Direction[] ways = waysOut();
        boolean any = false;
        for (int step = 0; step < ways.length; step++) {
            int index = (turn + step) % ways.length;
            Direction way = ways[index];
            if (!handsOnTo(way)) {
                continue;
            }
            any = true;
            if (deliver(stack, way, true).getCount() < stack.getCount()) {
                turn = (index + 1) % ways.length;
                setChanged();
                return way;
            }
        }
        return any ? null : getFacing();
    }

    /**
     * Takes one share of {@code stack}: as many as it holds over the number of ways out with something there, rounded up. What's left
     * of the same lot, offered again, comes on in shares of the same size.
     */
    @Override
    public ItemStack accept(ItemStack stack, @Nullable Direction from, boolean simulate) {
        if (stack.isEmpty() || !takesFrom(from)) {
            return stack;
        }
        int each;
        if (sharingLeft > 0 && stack.getCount() <= sharingLeft && ItemStack.isSameItemSameComponents(stack, sharing)) {
            each = share;
        } else {
            int ways = 0;
            for (Direction way : waysOut()) {
                if (handsOnTo(way)) {
                    ways++;
                }
            }
            each = Math.ceilDiv(stack.getCount(), Math.max(1, ways));
            if (!simulate) {
                sharing = stack.copyWithCount(1);
                sharingLeft = stack.getCount();
                share = each;
            }
        }
        int offered = Math.min(each, stack.getCount());
        int taken = offered - super.accept(stack.copyWithCount(offered), from, simulate).getCount();
        if (!simulate) {
            sharingLeft -= taken;
        }
        return stack.copyWithCount(stack.getCount() - taken);
    }

    /** Only from behind, above and below: its sides and front are its ways out. */
    @Override
    public boolean takesFrom(@Nullable Direction from) {
        return from == null || from.getAxis().isVertical() || from == getFacing().getOpposite();
    }

    /** How many ways out it shares things between. */
    public Component describe() {
        int ways = 0;
        for (Direction way : waysOut()) {
            if (handsOnTo(way)) {
                ways++;
            }
        }
        return ways == 0 ? Component.translatable("block.reikosfarming.belt_splitter.status_none")
                : Component.translatable("block.reikosfarming.belt_splitter.status", ways);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Turn", turn);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        turn = Math.floorMod(tag.getInt("Turn"), 3);
    }
}
