package io.github.reiko45.reikosfarming.cake;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * What a Slice of Cake was cut from: the whole cake's item, and for a layer cake, how it was made and decorated. Kept on the slice
 * (as {@link Cakes#SLICE_OF}) to name it and draw it in the cake's colours.
 */
public record CakeSlice(Item cake, Optional<CakeDecor> decor) {
    public static final Codec<CakeSlice> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("cake").forGetter(CakeSlice::cake),
            CakeDecor.CODEC.optionalFieldOf("decor").forGetter(CakeSlice::decor)
    ).apply(instance, CakeSlice::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, CakeSlice> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.registry(Registries.ITEM), CakeSlice::cake,
            ByteBufCodecs.optional(CakeDecor.STREAM_CODEC).cast(), CakeSlice::decor,
            CakeSlice::new);

    /** The whole cake this was cut from, as an item, with its decoration: for its name. */
    public ItemStack cakeStack() {
        ItemStack stack = new ItemStack(cake);
        decor.ifPresent(found -> stack.set(Cakes.CAKE.get(), found));
        return stack;
    }
}
