package io.github.reiko45.reikosfarming.dyeing;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Vanilla's wool and carpets, one block of each colour. A Dye Vat recolours them by swapping in the
 * block of the bath's colour (blue wool for white wool in a blue bath), where cloth keeps its colour
 * in a component instead; washing them in clear water makes them white again.
 */
final class WoolColors {
    /** The kinds that come in all sixteen colours, by the end of their names: {@code blue_wool}, {@code blue_carpet}. */
    private static final List<String> KINDS = List.of("wool", "carpet");

    /** For each coloured item: its kind's items by colour, and its own colour. */
    private static Map<Item, Colored> byItem;

    private record Colored(Map<DyeColor, Item> kind, DyeColor color) {
    }

    private WoolColors() {
    }

    private static Map<Item, Colored> byItem() {
        if (byItem == null) {
            Map<Item, Colored> map = new HashMap<>();
            for (String kind : KINDS) {
                Map<DyeColor, Item> colors = new EnumMap<>(DyeColor.class);
                for (DyeColor color : DyeColor.values()) {
                    Item item = BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(color.getName() + "_" + kind));
                    if (item != Items.AIR) {
                        colors.put(color, item);
                    }
                }
                colors.forEach((color, item) -> map.put(item, new Colored(colors, color)));
            }
            byItem = map;
        }
        return byItem;
    }

    /** The colour of a wool block or carpet, or null for anything else. */
    @Nullable
    static DyeColor colorOf(Item item) {
        Colored colored = byItem().get(item);
        return colored == null ? null : colored.color();
    }

    /** The same kind of block in {@code color}, or null if {@code item} isn't wool or a carpet. */
    @Nullable
    static Item recolored(Item item, DyeColor color) {
        Colored colored = byItem().get(item);
        return colored == null ? null : colored.kind().get(color);
    }
}
