package io.github.reiko45.reikosfarming.dyeing;

import io.github.reiko45.reikosfarming.ReikosFarming;
import java.util.function.Supplier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * The three dye plants dyers have grown for centuries, one for each of the colours the rest are mixed from: indigo
 * (blue, from its leaves), madder (red, from its roots) and weld (yellow, from its flowering tops).
 *
 * <p>Their seeds turn up now and then when a flower of their colour is picked (see {@link WildDyeSeedsModifier}): blue
 * flowers for indigo, red ones for madder and yellow ones for weld. HarvestCraft 2 has no dye plants, so these are
 * always this mod's own.
 */
public enum DyePlant {
    INDIGO("indigo", DyeColor.BLUE, () -> Dyeing.INDIGO_SEEDS.get(), () -> Dyeing.INDIGO_LEAVES.get()),
    MADDER("madder", DyeColor.RED, () -> Dyeing.MADDER_SEEDS.get(), () -> Dyeing.MADDER_ROOT.get()),
    WELD("weld", DyeColor.YELLOW, () -> Dyeing.WELD_SEEDS.get(), () -> Dyeing.WELD_FLOWERS.get());

    private final String name;
    private final DyeColor color;
    private final Supplier<Item> seeds;
    private final Supplier<Item> produce;
    private final TagKey<Block> wildFlowers;

    DyePlant(String name, DyeColor color, Supplier<Item> seeds, Supplier<Item> produce) {
        this.name = name;
        this.color = color;
        this.seeds = seeds;
        this.produce = produce;
        this.wildFlowers = BlockTags.create(ReikosFarming.id("wild_" + name));
    }

    /** {@code indigo}, {@code madder} or {@code weld}: the name in the {@code c:crops} and {@code c:seeds} tags. */
    public String getName() {
        return name;
    }

    /** The dye it gives: blue, red or yellow. */
    public DyeColor color() {
        return color;
    }

    public Item seeds() {
        return seeds.get();
    }

    /** What a ripe plant gives: Indigo Leaves, Madder Root or Weld Flowers. */
    public Item produce() {
        return produce.get();
    }

    /**
     * The flowers that sometimes give this plant's seeds when picked: {@code reikosfarming:wild_indigo} (blue flowers),
     * {@code wild_madder} (red ones) and {@code wild_weld} (yellow ones).
     */
    public TagKey<Block> wildFlowers() {
        return wildFlowers;
    }
}
