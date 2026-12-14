package io.github.reiko45.reikosfarming.breadbox;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.pantry.Pantry;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Bread going stale, and keeping it fresh.
 *
 * <ul>
 *   <li>Bread goes stale after {@code breadStaleDays} days ({@link Staleness}), unless it's kept in a {@link BreadBoxBlock Bread
 *       Box}, one for each kind of wood.</li>
 *   <li>Stale Bread is still food, but better used up: toasted into Croutons in either oven, crumbled into Breadcrumbs (by hand,
 *       or more in a Grain Mill), baked into Bread Pudding, or fermented into kvass.</li>
 *   <li>Croutons go into a Bread Salad; breadcrumbs coat a cutlet for Schnitzel, and ducks, chickens, quail and turkeys love
 *       them.</li>
 * </ul>
 */
public final class BreadBoxes {
    private static final List<DeferredBlock<BreadBoxBlock>> BOX_BLOCKS = new ArrayList<>();
    private static final List<DeferredItem<BlockItem>> BOX_ITEMS = new ArrayList<>();

    static {
        for (Pantry.Wood wood : Pantry.Wood.values()) {
            DeferredBlock<BreadBoxBlock> box = ModRegistries.BLOCKS.register(wood.woodName() + "_bread_box", () -> {
                Block planks = BuiltInRegistries.BLOCK.get(wood.planks());
                BlockBehaviour.Properties properties = BlockBehaviour.Properties.ofFullCopy(planks)
                        .instrument(NoteBlockInstrument.BASS)
                        .strength(1.5F)
                        .noOcclusion();
                return new BreadBoxBlock(properties);
            });
            BOX_BLOCKS.add(box);
            BOX_ITEMS.add(ModRegistries.ITEMS.registerSimpleBlockItem(box));
        }
    }

    /** Every Bread Box, one for each {@link Pantry.Wood}, in that order. */
    public static final List<DeferredBlock<BreadBoxBlock>> BOXES = Collections.unmodifiableList(BOX_BLOCKS);
    /** Their items, in the same order. */
    public static final List<DeferredItem<BlockItem>> BOX_ITEM_LIST = Collections.unmodifiableList(BOX_ITEMS);
    /** The oak box, the one most players make first. */
    public static final DeferredBlock<BreadBoxBlock> OAK_BREAD_BOX = BOX_BLOCKS.get(Pantry.Wood.OAK.ordinal());

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BreadBoxBlockEntity>> BREAD_BOX_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("bread_box", () -> BlockEntityType.Builder.of(BreadBoxBlockEntity::new,
                    BOX_BLOCKS.stream().map(DeferredBlock::get).toArray(Block[]::new)).build(null));

    public static final DeferredHolder<MenuType<?>, MenuType<BreadBoxMenu>> BREAD_BOX_MENU =
            ModRegistries.MENU_TYPES.register("bread_box", () -> new MenuType<>(BreadBoxMenu::new, FeatureFlags.DEFAULT_FLAGS));

    /** The day a loaf was baked, or first seen fresh: see {@link Staleness}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> BAKED_DAY =
            ModRegistries.DATA_COMPONENTS.registerComponentType("baked_day",
                    builder -> builder.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    // --- Stale bread and what it makes

    /** A loaf gone hard and dry. Still food, just not much of one. */
    public static final DeferredItem<Item> STALE_BREAD = food("stale_bread", 2, 0.3F);
    /** Cubes of stale bread toasted crisp and golden. */
    public static final DeferredItem<Item> CROUTONS = food("croutons", 2, 0.5F);
    /** Stale bread crumbled fine: for coating a cutlet, or for the birds. */
    public static final DeferredItem<Item> BREADCRUMBS = ModRegistries.ITEMS.registerSimpleItem("breadcrumbs");
    /** Croutons tossed with vegetables in a bowl. */
    public static final DeferredItem<Item> BREAD_SALAD = ModRegistries.ITEMS.register("bread_salad",
            () -> new Item(new Item.Properties().stacksTo(16).food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.7F)
                    .usingConvertsTo(Items.BOWL).build())));
    /** Stale bread soaked in sweet custard and baked. */
    public static final DeferredItem<Item> BREAD_PUDDING = food("bread_pudding", 6, 0.7F);
    /** A pork chop or chicken coated in egg and breadcrumbs, to fry. */
    public static final DeferredItem<Item> BREADED_CUTLET = food("breaded_cutlet", 3, 0.3F);
    /** A golden, crumb-coated cutlet. HarvestCraft's Food Extended makes its own Schnitzel instead. */
    public static final DeferredItem<Item> SCHNITZEL = food("schnitzel", 8, 0.8F);

    // --- Tags

    /** Bread that goes stale: everything in {@code c:foods/bread}, and more a data pack adds. */
    public static final TagKey<Item> GOES_STALE = ItemTags.create(ReikosFarming.id("goes_stale"));
    /** Bread that never goes stale even though it's in {@link #GOES_STALE}: for toast, crackers and the like. */
    public static final TagKey<Item> NEVER_STALE = ItemTags.create(ReikosFarming.id("never_stale"));
    /** What goes in a Bread Box besides bread that goes stale and Stale Bread: pies, cakes and other baked goods. */
    public static final TagKey<Item> BREAD_BOX_GOODS = ItemTags.create(ReikosFarming.id("bread_box_goods"));

    // --- The creative tab

    /** The boxes, in the creative tab right after the Pantry Shelves. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.copyOf(BOX_ITEMS);
    /** Stale bread and what it makes, with the rest of the baking. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(STALE_BREAD, CROUTONS, BREADCRUMBS, BREAD_SALAD, BREAD_PUDDING,
            BREADED_CUTLET, SCHNITZEL);

    private BreadBoxes() {
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.register(name,
                () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build())));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(BreadBoxes::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(Staleness::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(Staleness::onContainerOpen);
    }

    /** Hoppers put bread in and take it out, from any side. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BREAD_BOX_BLOCK_ENTITY.get(), (box, side) -> box.getItemHandler());
    }
}
