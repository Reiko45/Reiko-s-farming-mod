package io.github.reiko45.reikosfarming.corn;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Corn, and the Corn Crib that dries it: corn on the cob goes into the slatted crib, the wind dries it into Dried Corn, and a
 * dried ear shells into Corn Kernels (leaving its Corncob, which burns). Kernels feed chickens and pigs and make Animal Feed,
 * the Grain Mill grinds them into Cornmeal (which bakes into Cornbread), and a furnace pops them into Popcorn.
 *
 * <p>Corn turns up in the grass now and then (see {@link WildCornModifier}). HarvestCraft 2 Crops has its own corn, which takes
 * the place of this mod's when it's installed, the way its soybean does; the crib takes either, through {@code c:crops/corn}.
 * HarvestCraft 2 Food Extended has its own Cornmeal, Cornbread and Popcorn, and its dishes ask for them: with it, the mill, the
 * oven and the furnace make its own, so they go straight into its recipes.
 */
public final class CornDrying {
    // --- The crop

    public static final DeferredBlock<CornCropBlock> CORN_CROP = ModRegistries.BLOCKS.register("corn_crop",
            () -> new CornCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT)));
    /** Corn on the cob: picked from the stalk, eaten fresh, and planted again like a carrot. */
    public static final DeferredItem<ItemNameBlockItem> CORN = ModRegistries.ITEMS.register("corn",
            () -> new ItemNameBlockItem(CORN_CROP.get(), new Item.Properties()
                    .food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.6F).build())));

    // --- The crib

    public static final DeferredBlock<CornCribBlock> CORN_CRIB = ModRegistries.BLOCKS.register("corn_crib",
            () -> new CornCribBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> CORN_CRIB_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(CORN_CRIB);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CornCribBlockEntity>> CORN_CRIB_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("corn_crib",
                    () -> BlockEntityType.Builder.of(CornCribBlockEntity::new, CORN_CRIB.get()).build(null));

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<WildCornModifier>> WILD_CORN_MODIFIER =
            ModRegistries.LOOT_MODIFIERS.register("wild_corn", () -> WildCornModifier.CODEC);

    // --- What it makes

    /** A bare corncob, the kernels shelled off: it burns as long as a plank does. */
    public static final DeferredItem<Item> CORNCOB = ModRegistries.ITEMS.registerSimpleItem("corncob");
    /** An ear dried in the crib. Shelling it in a crafting grid gives Corn Kernels and leaves the Corncob behind. */
    public static final DeferredItem<Item> DRIED_CORN = ModRegistries.ITEMS.register("dried_corn",
            () -> new Item(new Item.Properties().craftRemainder(CORNCOB.get())));
    /** Hard dried kernels: chicken and pig feed, Animal Feed, Cornmeal in the mill, and Popcorn in a furnace. */
    public static final DeferredItem<Item> CORN_KERNELS = ModRegistries.ITEMS.registerSimpleItem("corn_kernels");
    /** Dried kernels ground in the Grain Mill. Bakes into Cornbread; HarvestCraft's dishes take it as their cornmeal. */
    public static final DeferredItem<Item> CORNMEAL = ModRegistries.ITEMS.registerSimpleItem("cornmeal");
    /** Cornmeal baked in a furnace, a smoker or over a campfire. */
    public static final DeferredItem<Item> CORNBREAD = food("cornbread", 5, 0.6F, false);
    /** Kernels popped in a furnace, a smoker or over a campfire: light, and quick to eat. */
    public static final DeferredItem<Item> POPCORN = food("popcorn", 2, 0.2F, true);
    /** Popcorn tossed in sugar or molasses. */
    public static final DeferredItem<Item> CARAMEL_CORN = food("caramel_corn", 4, 0.3F, true);

    /** The crib, in the creative tab right after the Silo, the other block that keeps a harvest for the animals. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(CORN_CRIB_ITEM);
    /** The corn and what it makes, at the end of the tab with the other crops and food. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(CORN, DRIED_CORN, CORN_KERNELS, CORNCOB, CORNMEAL,
            CORNBREAD, POPCORN, CARAMEL_CORN);

    // --- Tags

    /** What a crib dries: corn on the cob, this mod's and HarvestCraft's ({@code c:crops/corn}). */
    public static final TagKey<Item> CRIB_CORN = ItemTags.create(ReikosFarming.id("crib_corn"));
    /** Popcorn: this mod's, and HarvestCraft Food Extended's, which its Theatre Box asks for. */
    public static final TagKey<Item> POPCORN_TAG = ItemTags.create(ReikosFarming.id("popcorn"));
    /** Cornmeal: this mod's and HarvestCraft's, HarvestCraft's {@code c:cornmeal}, which its tortillas, grits and cornbread ask for. */
    public static final TagKey<Item> CORNMEAL_TAG = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "cornmeal"));

    private CornDrying() {
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation, boolean fast) {
        return ModRegistries.ITEMS.register(name, () -> {
            FoodProperties.Builder food = new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation);
            if (fast) {
                food.fast();
            }
            return new Item(new Item.Properties().food(food.build()));
        });
    }

    /** Whether HarvestCraft 2 Crops' own corn takes the place of this mod's. */
    public static boolean harvestCraftReplaces() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) && Config.HARVESTCRAFT_INTEGRATION.get();
    }

    /** What grass gives: HarvestCraft's corn seed when it replaces this mod's corn, otherwise this mod's Corn. */
    public static Item wildCorn() {
        return harvestCraftReplaces() ? harvestCraftItem("cornseeditem", CORN.get()) : CORN.get();
    }

    /**
     * The corn a crib gives back when it's broken or emptied before the corn has dried: HarvestCraft's when it replaces this
     * mod's, otherwise this mod's. (A crib only counts its corn, as any corn dries the same.)
     */
    public static Item freshCorn() {
        return harvestCraftReplaces() ? harvestCraftItem("cornitem", CORN.get()) : CORN.get();
    }

    private static Item harvestCraftItem(String name, Item fallback) {
        Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, name));
        return item == Items.AIR ? fallback : item;
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(CornDrying::registerCapabilities);
    }

    /** Hoppers fill the crib with corn and take the Dried Corn out. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CORN_CRIB_BLOCK_ENTITY.get(), (crib, side) -> crib.getItemHandler());
    }
}
