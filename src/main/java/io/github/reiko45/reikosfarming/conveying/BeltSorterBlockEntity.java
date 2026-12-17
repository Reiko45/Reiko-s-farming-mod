package io.github.reiko45.reikosfarming.conveying;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Belt Sorter's belt, and the items hung on each of its gates: what comes onto it that matches the left gate's items leaves by
 * its left side, what matches the right gate's by its right, and everything else goes straight on. An item is matched by what it
 * is, whatever else is on it (its quality, say).
 */
public class BeltSorterBlockEntity extends ConveyorBeltBlockEntity {
    /** How many kinds of item each gate can be hung with. */
    public static final int KINDS = 4;

    private final List<ItemStack> left = new ArrayList<>();
    private final List<ItemStack> right = new ArrayList<>();

    public BeltSorterBlockEntity(BlockPos pos, BlockState state) {
        super(Conveying.BELT_SORTER_BLOCK_ENTITY.get(), pos, state);
    }

    /** What happened when a player set a gate with an item. */
    public enum Toggle {
        /** It goes off that side now. */
        ADDED,
        /** It went off that side, and doesn't now. */
        REMOVED,
        /** That gate's already hung with as many kinds as it takes. */
        FULL
    }

    @Override
    protected boolean sorts() {
        return true;
    }

    @Nullable
    @Override
    protected Direction chooseExit(ItemStack stack) {
        Direction facing = getFacing();
        if (matches(left, stack)) {
            return facing.getCounterClockWise();
        }
        if (matches(right, stack)) {
            return facing.getClockWise();
        }
        return facing;
    }

    /** Only from behind, above and below: its sides and front are its ways out. */
    @Override
    public boolean takesFrom(@Nullable Direction from) {
        return from == null || from.getAxis().isVertical() || from == getFacing().getOpposite();
    }

    private static boolean matches(List<ItemStack> gate, ItemStack stack) {
        for (ItemStack kind : gate) {
            if (stack.is(kind.getItem())) {
                return true;
            }
        }
        return false;
    }

    /** The items hung on its right gate ({@code rightSide}) or its left. Not to be changed. */
    public List<ItemStack> gate(boolean rightSide) {
        return Collections.unmodifiableList(rightSide ? right : left);
    }

    /** Sends {@code stack}'s item off its right side ({@code rightSide}) or its left; or, if it already went that way, stops it. */
    public Toggle toggle(boolean rightSide, ItemStack stack) {
        List<ItemStack> gate = rightSide ? right : left;
        for (int i = 0; i < gate.size(); i++) {
            if (stack.is(gate.get(i).getItem())) {
                gate.remove(i);
                changed();
                return Toggle.REMOVED;
            }
        }
        if (gate.size() >= KINDS) {
            return Toggle.FULL;
        }
        // An item goes one way only: hung on this gate, it comes off the other.
        List<ItemStack> other = rightSide ? left : right;
        other.removeIf(kind -> stack.is(kind.getItem()));
        gate.add(stack.copyWithCount(1));
        changed();
        return Toggle.ADDED;
    }

    /** How it's set: what goes off each side, and that everything else goes straight on. */
    public Component describe() {
        return Component.translatable("block.reikosfarming.belt_sorter.status", names(left), names(right));
    }

    private static Component names(List<ItemStack> gate) {
        if (gate.isEmpty()) {
            return Component.translatable("block.reikosfarming.belt_sorter.nothing");
        }
        MutableComponent names = Component.empty();
        for (int i = 0; i < gate.size(); i++) {
            if (i > 0) {
                names.append(", ");
            }
            names.append(gate.get(i).getHoverName());
        }
        return names;
    }

    // --- Saving and sending to the client

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        saveGates(tag, registries);
    }

    private void saveGates(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("Left", saveGate(left, registries));
        tag.put("Right", saveGate(right, registries));
    }

    private static ListTag saveGate(List<ItemStack> gate, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (ItemStack kind : gate) {
            list.add(kind.save(registries));
        }
        return list;
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        loadGate(left, tag.getList("Left", Tag.TAG_COMPOUND), registries);
        loadGate(right, tag.getList("Right", Tag.TAG_COMPOUND), registries);
    }

    private static void loadGate(List<ItemStack> gate, ListTag list, HolderLookup.Provider registries) {
        gate.clear();
        for (int i = 0; i < list.size() && gate.size() < KINDS; i++) {
            ItemStack kind = ItemStack.parseOptional(registries, list.getCompound(i));
            if (!kind.isEmpty()) {
                gate.add(kind.copyWithCount(1));
            }
        }
    }

    /** The client is sent the gates' items too, to hang on them. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        saveGates(tag, registries);
        return tag;
    }
}
