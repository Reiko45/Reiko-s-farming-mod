package io.github.reiko45.reikosfarming.clippings;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tractor.HedgeCutters;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * What the tractor's {@link io.github.reiko45.reikosfarming.tractor.HedgeCutterEntity Hedge Cutter} leaves behind it: Mulch from
 * the green clippings, which keeps farmland moist (see {@link Mulch}), and Kindling from the woody ones, which burns.
 */
public final class Clippings {
    /** Chopped green clippings, spread on farmland to keep it moist. */
    public static final DeferredItem<MulchItem> MULCH = ModRegistries.ITEMS.register("mulch", () -> new MulchItem(new Item.Properties()));
    /** Dry twigs and thorny brash off a hedge: quick to catch and quick to burn. */
    public static final DeferredItem<KindlingItem> KINDLING = ModRegistries.ITEMS.register("kindling",
            () -> new KindlingItem(new Item.Properties()));

    /** Leafy plants the Hedge Cutter trims off a field's edge into Mulch: grass, ferns and vines. */
    public static final TagKey<Block> HEDGE_CUTTER_GREENS = TagKey.create(Registries.BLOCK, ReikosFarming.id("hedge_cutter_greens"));
    /** Woody scrub the Hedge Cutter trims into Kindling: dead bushes. */
    public static final TagKey<Block> HEDGE_CUTTER_BRUSH = TagKey.create(Registries.BLOCK, ReikosFarming.id("hedge_cutter_brush"));

    /** What trimming a grown-out hedge gives (besides any berries on it): {@code reikosfarming:gameplay/hedge_cutter/hedge}. */
    public static final ResourceKey<LootTable> HEDGE_CLIPPINGS = lootTable("hedge");
    /** What trimming back a block of leaves off a tree gives. */
    public static final ResourceKey<LootTable> LEAF_CLIPPINGS = lootTable("leaves");
    /** What cutting a block of grass, fern or vine gives (a tall plant gives it twice). */
    public static final ResourceKey<LootTable> GREEN_CLIPPINGS = lootTable("greens");
    /** What cutting a dead bush gives. */
    public static final ResourceKey<LootTable> BRUSH_CLIPPINGS = lootTable("brush");

    private Clippings() {
    }

    private static ResourceKey<LootTable> lootTable(String name) {
        return ResourceKey.create(Registries.LOOT_TABLE, ReikosFarming.id("gameplay/hedge_cutter/" + name));
    }

    /** Mulch and Kindling, in the creative tab. */
    public static List<DeferredItem<? extends Item>> goods() {
        return List.of(MULCH, KINDLING);
    }

    /** Called from {@link ModRegistries#register}, so the entries above (and the Hedge Cutter's) are added in time. */
    public static void register(IEventBus modEventBus) {
        HedgeCutters.register(modEventBus);
        modEventBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> MulchItem.registerDispenserBehavior(MULCH.get())));
    }
}
