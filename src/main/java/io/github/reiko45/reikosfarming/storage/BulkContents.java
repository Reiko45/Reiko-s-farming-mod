package io.github.reiko45.reikosfarming.storage;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Many of one kind of item, stored as an item and a count instead of a list of stacks. Used by
 * the Produce Crate (on the block and on the dropped crate item) and the Seed Bag.
 *
 * <p>Only items without extra data (no custom name, enchantments and so on) are stored this way,
 * so nothing is lost by keeping just the item and the count.
 */
public record BulkContents(Item item, int count) {
    public static final BulkContents EMPTY = new BulkContents(Items.AIR, 0);

    public static final Codec<BulkContents> CODEC = RecordCodecBuilder.<BulkContents>create(instance -> instance.group(
                    BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(BulkContents::item),
                    ExtraCodecs.NON_NEGATIVE_INT.fieldOf("count").forGetter(BulkContents::count))
            .apply(instance, BulkContents::of));

    public static final StreamCodec<RegistryFriendlyByteBuf, BulkContents> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.registry(Registries.ITEM), BulkContents::item,
            ByteBufCodecs.VAR_INT, BulkContents::count,
            BulkContents::of);

    /** Returns {@link #EMPTY} for air or a count of zero, so there is only one empty value. */
    public static BulkContents of(Item item, int count) {
        return item == Items.AIR || count <= 0 ? EMPTY : new BulkContents(item, count);
    }

    public boolean isEmpty() {
        return count <= 0 || item == Items.AIR;
    }

    /** Whether {@code stack} is the same item as this, or this is empty. Ignores the count. */
    public boolean canMerge(ItemStack stack) {
        return isEmpty() || stack.is(item);
    }

    /** The largest stack of this item, or 64 when empty. */
    public int maxStackSize() {
        return isEmpty() ? Item.DEFAULT_MAX_STACK_SIZE : new ItemStack(item).getMaxStackSize();
    }

    /** {@code stacks} full stacks of the stored item (or of {@code incoming} when empty). */
    public int capacity(int stacks, ItemStack incoming) {
        int maxStack = isEmpty() ? incoming.isEmpty() ? Item.DEFAULT_MAX_STACK_SIZE : incoming.getMaxStackSize() : maxStackSize();
        return stacks * maxStack;
    }

    public BulkContents withCount(int newCount) {
        return of(item, newCount);
    }

    /** A new stack of the stored item, at most one full stack and at most {@code amount}. */
    public ItemStack take(int amount) {
        if (isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = new ItemStack(item);
        stack.setCount(Math.min(Math.min(amount, count), stack.getMaxStackSize()));
        return stack;
    }

    /** "Carrot", or "Empty" when there is nothing stored. */
    public Component itemName() {
        return isEmpty() ? Component.translatable("tooltip.reikosfarming.empty") : new ItemStack(item).getHoverName();
    }
}
