package io.github.reiko45.reikosfarming.teahouse;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Objects;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * What's in a Teapot carried off the table, to set down again as it was: the loose tea ({@code leaves}), whether there's hot water
 * on it and how long it has steeped, the tea it made (one of it for each cup left), what that turns to if it's left too long
 * ({@code stewed}), and how long the tea has sat.
 */
public record TeapotContents(ItemStack leaves, boolean water, int steeped, ItemStack tea, ItemStack stewed, int sitting) {
    public static final TeapotContents EMPTY = new TeapotContents(ItemStack.EMPTY, false, 0, ItemStack.EMPTY, ItemStack.EMPTY, 0);

    public static final Codec<TeapotContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStack.OPTIONAL_CODEC.optionalFieldOf("leaves", ItemStack.EMPTY).forGetter(TeapotContents::leaves),
            Codec.BOOL.optionalFieldOf("water", false).forGetter(TeapotContents::water),
            Codec.INT.optionalFieldOf("steeped", 0).forGetter(TeapotContents::steeped),
            ItemStack.OPTIONAL_CODEC.optionalFieldOf("tea", ItemStack.EMPTY).forGetter(TeapotContents::tea),
            ItemStack.OPTIONAL_CODEC.optionalFieldOf("stewed", ItemStack.EMPTY).forGetter(TeapotContents::stewed),
            Codec.INT.optionalFieldOf("sitting", 0).forGetter(TeapotContents::sitting)
    ).apply(instance, TeapotContents::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, TeapotContents> STREAM_CODEC = StreamCodec.composite(
            ItemStack.OPTIONAL_STREAM_CODEC, TeapotContents::leaves,
            ByteBufCodecs.BOOL, TeapotContents::water,
            ByteBufCodecs.VAR_INT, TeapotContents::steeped,
            ItemStack.OPTIONAL_STREAM_CODEC, TeapotContents::tea,
            ItemStack.OPTIONAL_STREAM_CODEC, TeapotContents::stewed,
            ByteBufCodecs.VAR_INT, TeapotContents::sitting,
            TeapotContents::new);

    /** Whether there's nothing in it. */
    public boolean isEmpty() {
        return leaves.isEmpty() && tea.isEmpty();
    }

    // ItemStack has no equals of its own: compare the stacks by item, count and components, so equal contents are equal.

    @Override
    public boolean equals(Object other) {
        return other instanceof TeapotContents that && water == that.water && steeped == that.steeped && sitting == that.sitting
                && ItemStack.matches(leaves, that.leaves) && ItemStack.matches(tea, that.tea) && ItemStack.matches(stewed, that.stewed);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ItemStack.hashItemAndComponents(leaves), leaves.getCount(), water, steeped,
                ItemStack.hashItemAndComponents(tea), tea.getCount(), ItemStack.hashItemAndComponents(stewed), sitting);
    }
}
