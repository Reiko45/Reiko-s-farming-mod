package io.github.reiko45.reikosfarming.florist;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The flowers in a bouquet or a wreath, in the order they were laid on the Florist's Bench (up to {@value #MAX}). Its colours
 * come from each flower's {@code reikosfarming:flower_color}.
 */
public record Arrangement(List<Item> flowers) {
    public static final int MAX = 6;
    public static final Arrangement EMPTY = new Arrangement(List.of());

    public static final Codec<Arrangement> CODEC = BuiltInRegistries.ITEM.byNameCodec().listOf()
            .validate(list -> list.size() <= MAX ? DataResult.success(list) : DataResult.error(() -> "At most " + MAX + " flowers"))
            .xmap(Arrangement::new, Arrangement::flowers);
    public static final StreamCodec<RegistryFriendlyByteBuf, Arrangement> STREAM_CODEC = ByteBufCodecs.registry(Registries.ITEM)
            .apply(ByteBufCodecs.list(MAX))
            .map(Arrangement::new, Arrangement::flowers);

    public Arrangement {
        flowers = List.copyOf(flowers);
    }

    /** The flowers on a bench, one of each stack. */
    public static Arrangement of(List<ItemStack> stacks) {
        return new Arrangement(stacks.stream().filter(stack -> !stack.isEmpty()).map(ItemStack::getItem).limit(MAX).toList());
    }

    public int size() {
        return flowers.size();
    }

    /** How many different flowers it has. */
    public int kinds() {
        return (int) flowers.stream().distinct().count();
    }

    /** Each different flower with how many of it there are, most first. */
    public Map<Item, Integer> counts() {
        Map<Item, Integer> counts = new LinkedHashMap<>();
        for (Item flower : flowers) {
            counts.merge(flower, 1, Integer::sum);
        }
        List<Map.Entry<Item, Integer>> entries = new ArrayList<>(counts.entrySet());
        entries.sort(Map.Entry.<Item, Integer>comparingByValue().reversed());
        Map<Item, Integer> sorted = new LinkedHashMap<>();
        entries.forEach(entry -> sorted.put(entry.getKey(), entry.getValue()));
        return sorted;
    }

    /**
     * The three colours it's drawn in, as 0xRRGGBB: its flowers' colours, the most plentiful first, each different one once and
     * then round again if there are fewer than three.
     */
    public int[] colors() {
        List<Integer> distinct = new ArrayList<>();
        for (Item flower : counts().keySet()) {
            int color = Floristry.colorOf(flower);
            if (!distinct.contains(color)) {
                distinct.add(color);
            }
        }
        if (distinct.isEmpty()) {
            distinct.add(Floristry.DEFAULT_COLOR);
        }
        return new int[] {distinct.get(0), distinct.get(1 % distinct.size()), distinct.get(2 % distinct.size())};
    }
}
