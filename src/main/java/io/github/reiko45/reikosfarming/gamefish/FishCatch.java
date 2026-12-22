package io.github.reiko45.reikosfarming.gamefish;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

/**
 * A fish somebody caught: what it weighed, who caught it and on what day. A trophy fish carries its own, and the {@link FishRecords fishing
 * records} are made of them.
 */
public record FishCatch(float weight, String angler, long day) {
    public static final Codec<FishCatch> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.fieldOf("weight").forGetter(FishCatch::weight),
            Codec.STRING.optionalFieldOf("angler", "").forGetter(FishCatch::angler),
            Codec.LONG.optionalFieldOf("day", 0L).forGetter(FishCatch::day)
    ).apply(instance, FishCatch::new));
    public static final StreamCodec<ByteBuf, FishCatch> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, FishCatch::weight,
            ByteBufCodecs.stringUtf8(64), FishCatch::angler,
            ByteBufCodecs.VAR_LONG, FishCatch::day,
            FishCatch::new);

    /** What {@code stack} weighed when it was caught, if it's a trophy. */
    @Nullable
    public static FishCatch of(ItemStack stack) {
        return stack.get(GameFish.CATCH.get());
    }

    /** Makes {@code stack} a trophy: one of a kind, with a name to go with it. */
    public ItemStack onto(ItemStack stack) {
        stack.set(GameFish.CATCH.get(), this);
        stack.set(DataComponents.MAX_STACK_SIZE, 1);
        stack.set(DataComponents.RARITY, Rarity.UNCOMMON);
        stack.set(DataComponents.ITEM_NAME, Component.translatable("item.reikosfarming.trophy_fish", FishSize.name(stack.getItem())));
        return stack;
    }
}
