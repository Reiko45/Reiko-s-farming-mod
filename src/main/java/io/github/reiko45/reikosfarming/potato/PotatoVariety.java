package io.github.reiko45.reikosfarming.potato;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.netty.buffer.ByteBuf;
import javax.annotation.Nullable;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The three potato varieties, each the best potato for its own dishes (see {@link PotatoDishes}):
 *
 * <ul>
 *   <li>Russet: a big, rough, brown-skinned potato, dry and floury inside. The best for baking, frying and mashing.</li>
 *   <li>Red: a smooth, rosy-skinned potato, waxy inside, that keeps its shape when boiled. The best for salads, soups, stews and
 *       boils.</li>
 *   <li>Purple: a dark violet potato, purple right through, firm and nutty. The best for roasting and for chips.</li>
 * </ul>
 */
public enum PotatoVariety implements StringRepresentable {
    RUSSET("russet"),
    RED("red"),
    PURPLE("purple");

    public static final Codec<PotatoVariety> CODEC = StringRepresentable.fromEnum(PotatoVariety::values);
    public static final StreamCodec<ByteBuf, PotatoVariety> STREAM_CODEC = ByteBufCodecs.idMapper(id -> values()[id], PotatoVariety::ordinal);

    private final String name;
    private final TagKey<Item> dishes;

    PotatoVariety(String name) {
        this.name = name;
        this.dishes = ItemTags.create(ReikosFarming.id("potato_dishes/" + name));
    }

    /** {@code russet}, {@code red} or {@code purple}: the potato is {@code <name>_potato}, its crop {@code <name>_potato_crop}. */
    @Override
    public String getSerializedName() {
        return name;
    }

    /** The dishes this is the best potato for: {@code reikosfarming:potato_dishes/<name>}. */
    public TagKey<Item> dishes() {
        return dishes;
    }

    /** The potato itself, which plants its crop. */
    public Item potato() {
        return Potatoes.potato(this);
    }

    /** The potato chitted, to plant with a head start. */
    public Item chitted() {
        return Potatoes.chitted(this);
    }

    public PotatoCropBlock crop() {
        return Potatoes.crop(this);
    }

    /** "Russet", "Red" or "Purple", for tooltips. */
    public String translationKey() {
        return "potato_variety.reikosfarming." + name;
    }

    /**
     * The variety of a potato, or of something made straight from one that keeps it (a baked potato baked from a russet): null for
     * any other potato, and anything else.
     */
    @Nullable
    public static PotatoVariety of(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        for (PotatoVariety variety : values()) {
            if (stack.is(variety.potato()) || stack.is(variety.chitted())) {
                return variety;
            }
        }
        return stack.get(Potatoes.VARIETY.get());
    }
}
