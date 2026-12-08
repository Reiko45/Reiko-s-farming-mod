package io.github.reiko45.reikosfarming.storage;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import net.minecraft.core.component.DataComponentPatch;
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
 * Many of one kind of item, stored as an item, its extra data and a count instead of a list of
 * stacks. Used by the Produce Crate (on the block and on the dropped crate item) and the Seed Bag.
 *
 * <p>"One kind" means the same item with the same data, like one stack: plain carrots and
 * gold-quality carrots are different kinds. The crate and the seed bag decide which data they
 * accept (only crop quality, for the crate; none, for the seed bag).
 */
public record BulkContents(Item item, DataComponentPatch components, int count) {
    public static final BulkContents EMPTY = new BulkContents(Items.AIR, DataComponentPatch.EMPTY, 0);

    /** Saved form. "components" is left out when there are none, which also reads older saves. */
    public static final Codec<BulkContents> CODEC = RecordCodecBuilder.<BulkContents>create(instance -> instance.group(
                    BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(BulkContents::item),
                    DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(BulkContents::components),
                    ExtraCodecs.NON_NEGATIVE_INT.fieldOf("count").forGetter(BulkContents::count))
            .apply(instance, BulkContents::of));

    public static final StreamCodec<RegistryFriendlyByteBuf, BulkContents> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.registry(Registries.ITEM), BulkContents::item,
            DataComponentPatch.STREAM_CODEC, BulkContents::components,
            ByteBufCodecs.VAR_INT, BulkContents::count,
            BulkContents::of);

    /** Returns {@link #EMPTY} for air or a count of zero, so there is only one empty value. */
    public static BulkContents of(Item item, DataComponentPatch components, int count) {
        return item == Items.AIR || count <= 0 ? EMPTY : new BulkContents(item, components, count);
    }

    /** {@code count} plain items. */
    public static BulkContents of(Item item, int count) {
        return of(item, DataComponentPatch.EMPTY, count);
    }

    /** {@code count} items of the same kind as {@code stack} (its item and data). */
    public static BulkContents of(ItemStack stack, int count) {
        return of(stack.getItem(), stack.getComponentsPatch(), count);
    }

    public boolean isEmpty() {
        return count <= 0 || item == Items.AIR;
    }

    /** Whether {@code stack} is the same kind (item and data) as this. Ignores the count. */
    public boolean matches(ItemStack stack) {
        return !isEmpty() && stack.is(item) && stack.getComponentsPatch().equals(components);
    }

    /** Whether {@code stack} is the same kind as this, or this is empty. Ignores the count. */
    public boolean canMerge(ItemStack stack) {
        return isEmpty() || matches(stack);
    }

    /** The largest stack of this item, or 64 when empty. */
    public int maxStackSize() {
        return isEmpty() ? Item.DEFAULT_MAX_STACK_SIZE : stack(1).getMaxStackSize();
    }

    /** {@code stacks} full stacks of the stored item (or of {@code incoming} when empty). */
    public int capacity(int stacks, ItemStack incoming) {
        int maxStack = isEmpty() ? incoming.isEmpty() ? Item.DEFAULT_MAX_STACK_SIZE : incoming.getMaxStackSize() : maxStackSize();
        return stacks * maxStack;
    }

    public BulkContents withCount(int newCount) {
        return of(item, components, newCount);
    }

    /** A stack of the stored kind with any count (it may be bigger than a normal stack). */
    public ItemStack stack(int stackCount) {
        if (isEmpty() || stackCount <= 0) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(BuiltInRegistries.ITEM.wrapAsHolder(item), stackCount, components);
    }

    /** A new stack of the stored kind, at most one full stack and at most {@code amount}. */
    public ItemStack take(int amount) {
        if (isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        return stack(Math.min(Math.min(amount, count), maxStackSize()));
    }

    /** "Carrot", "Carrot (gold)" for quality produce, or "Empty" when there is nothing stored. */
    public Component itemName() {
        if (isEmpty()) {
            return Component.translatable("tooltip.reikosfarming.empty");
        }
        ItemStack stack = stack(1);
        Quality quality = CropQuality.get(stack);
        return quality == null ? stack.getHoverName()
                : Component.translatable(quality.translationKey() + ".named", stack.getHoverName());
    }
}
