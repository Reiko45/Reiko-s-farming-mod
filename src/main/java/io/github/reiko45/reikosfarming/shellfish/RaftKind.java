package io.github.reiko45.reikosfarming.shellfish;

import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** What hangs on a Shellfish Raft's lines: nothing yet, oysters, or mussels. */
public enum RaftKind implements StringRepresentable {
    EMPTY,
    /** Oysters, in mesh bags: they like warm seas, and grow slowly in cold ones. */
    OYSTER,
    /** Mussels, in socks on ropes: they like cold seas, and grow slowly in warm ones. */
    MUSSEL;

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The shellfish this kind seeds from and harvests into, or null for an empty raft. */
    @Nullable
    public Item shellfish() {
        return switch (this) {
            case OYSTER -> Shellfish.OYSTER.get();
            case MUSSEL -> Shellfish.MUSSEL.get();
            case EMPTY -> null;
        };
    }

    /** The kind {@code stack} seeds a raft with, or {@link #EMPTY} if it isn't an oyster or a mussel. */
    public static RaftKind seededBy(ItemStack stack) {
        if (stack.is(Shellfish.OYSTER.get())) {
            return OYSTER;
        }
        if (stack.is(Shellfish.MUSSEL.get())) {
            return MUSSEL;
        }
        return EMPTY;
    }
}
