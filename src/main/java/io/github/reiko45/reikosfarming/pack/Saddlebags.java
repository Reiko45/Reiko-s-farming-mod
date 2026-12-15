package io.github.reiko45.reikosfarming.pack;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * The saddlebags a donkey or mule carries, and what's in them: the {@code reikosfarming:saddlebags} data attachment on the
 * animal, saved with it and sent to players nearby, who see the bags on its back bulge as they fill.
 */
public record Saddlebags(boolean worn, ItemContainerContents contents) {
    /** No saddlebags on. */
    public static final Saddlebags NONE = new Saddlebags(false, ItemContainerContents.EMPTY);

    public static final Codec<Saddlebags> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("worn", false).forGetter(Saddlebags::worn),
            ItemContainerContents.CODEC.optionalFieldOf("contents", ItemContainerContents.EMPTY).forGetter(Saddlebags::contents)
    ).apply(instance, Saddlebags::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, Saddlebags> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, Saddlebags::worn,
            ItemContainerContents.STREAM_CODEC, Saddlebags::contents,
            Saddlebags::new);

    /** How many of the bags' slots hold something. */
    public int filledSlots() {
        return (int) contents.nonEmptyStream().filter(stack -> !stack.isEmpty()).count();
    }

    /** How full the bags look, from 0 (flat) to 1 (bulging): the share of their slots in use. */
    public float fullness() {
        return Math.min(1.0F, filledSlots() / (float) PackAnimals.BAG_SLOTS);
    }

    /** The bags as an item, with what's in them. */
    public ItemStack toItem() {
        ItemStack stack = new ItemStack(PackAnimals.SADDLEBAGS_ITEM.get());
        if (filledSlots() > 0) {
            stack.set(net.minecraft.core.component.DataComponents.CONTAINER, contents);
        }
        return stack;
    }
}
