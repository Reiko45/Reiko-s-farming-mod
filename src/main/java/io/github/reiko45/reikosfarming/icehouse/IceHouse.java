package io.github.reiko45.reikosfarming.icehouse;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * The ice house: ice cut from frozen ponds in cold biomes, kept in Ice Boxes, and the ice cream and chilled drinks it makes.
 *
 * <ul>
 *   <li>Cutting: an {@link IceSawItem Ice Saw} cuts a block of ice out of a frozen pond or river and leaves the water behind,
 *       so it freezes over again where it's cold enough to snow. Packed and blue ice cut out whole.</li>
 *   <li>Keeping: an {@link IceBoxBlock Ice Box} holds the ice ({@link #ICE_VALUES}: a block of ice is 1, packed ice 9, blue
 *       ice 81). Ice slowly melts away where it's warm. Where it snows it never melts; an ice house (a root cellar) keeps it
 *       four times longer, and hay, wool or snow packed around the box keeps it longer still.</li>
 *   <li>Chilled drinks: drinks put in an Ice Box with ice in it get chilled ({@link ChilledDrinks}). A chilled drink fills a
 *       little more and cools you down.</li>
 *   <li>Ice cream: an {@link IceCreamMakerBlock Ice Cream Maker} churns milk and sugar with a block of ice into Ice Cream,
 *       HarvestCraft 2's own Ice Cream when its Food Core is installed. Ice cream crafts with honey, maple syrup, berries,
 *       cocoa or vanilla into flavoured ice cream.</li>
 * </ul>
 */
public final class IceHouse {
    // --- The saw

    public static final DeferredItem<IceSawItem> ICE_SAW = ModRegistries.ITEMS.register("ice_saw",
            () -> new IceSawItem(new Item.Properties().durability(250)));

    // --- The Ice Box and the Ice Cream Maker

    public static final DeferredBlock<IceBoxBlock> ICE_BOX = ModRegistries.BLOCKS.register("ice_box",
            () -> new IceBoxBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PODZOL)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> ICE_BOX_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(ICE_BOX);

    public static final DeferredBlock<IceCreamMakerBlock> ICE_CREAM_MAKER = ModRegistries.BLOCKS.register("ice_cream_maker",
            () -> new IceCreamMakerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> ICE_CREAM_MAKER_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(ICE_CREAM_MAKER);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<IceBoxBlockEntity>> ICE_BOX_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("ice_box",
                    () -> BlockEntityType.Builder.of(IceBoxBlockEntity::new, ICE_BOX.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<IceCreamMakerBlockEntity>> ICE_CREAM_MAKER_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("ice_cream_maker",
                    () -> BlockEntityType.Builder.of(IceCreamMakerBlockEntity::new, ICE_CREAM_MAKER.get()).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<IceCreamRecipe>> ICE_CREAM_TYPE =
            ModRegistries.RECIPE_TYPES.register("ice_cream", () -> RecipeType.simple(ReikosFarming.id("ice_cream")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<IceCreamRecipe>> ICE_CREAM_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("ice_cream", IceCreamRecipe.Serializer::new);

    // --- Ice cream

    /** Churned from milk, sugar and ice. In {@code c:icecream}, the tag HarvestCraft's flavoured ice creams are made from. */
    public static final DeferredItem<Item> ICE_CREAM = iceCream("ice_cream", 4, 0.3F);
    /** Ice cream with honey stirred through. */
    public static final DeferredItem<Item> HONEY_ICE_CREAM = iceCream("honey_ice_cream", 6, 0.5F);
    /** Ice cream with maple syrup. */
    public static final DeferredItem<Item> MAPLE_ICE_CREAM = iceCream("maple_ice_cream", 6, 0.5F);
    /** Ice cream with berries: sweet berries, or HarvestCraft's strawberries, raspberries, blueberries and blackberries. */
    public static final DeferredItem<Item> BERRY_ICE_CREAM = iceCream("berry_ice_cream", 6, 0.5F);
    /** Ice cream with cocoa. Only crafted without HarvestCraft 2 Food Core, whose Chocolate Ice Cream takes its place. */
    public static final DeferredItem<Item> CHOCOLATE_ICE_CREAM = iceCream("chocolate_ice_cream", 6, 0.5F);
    /** Ice cream with vanilla. Only crafted without HarvestCraft 2 Food Extended, whose Vanilla Ice Cream takes its place. */
    public static final DeferredItem<Item> VANILLA_ICE_CREAM = iceCream("vanilla_ice_cream", 6, 0.5F);

    /** Set on a drink that's been chilled in an Ice Box. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> CHILLED =
            ModRegistries.DATA_COMPONENTS.registerComponentType("chilled",
                    builder -> builder.persistent(Codec.unit(Unit.INSTANCE)).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    /** How many blocks of ice an item is worth in an Ice Box: {@code {"ice": 9}}. */
    public record IceValue(int ice) {
        public static final Codec<IceValue> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.intRange(1, 100000).fieldOf("ice").forGetter(IceValue::ice)
        ).apply(instance, IceValue::new));
    }

    /**
     * What goes into an Ice Box as ice, and how many blocks of ice each is worth: data map {@code reikosfarming:ice_values}, in
     * {@code data/<namespace>/data_maps/item/ice_values.json}. Ice is 1, packed ice 9 and blue ice 81, as they craft.
     */
    public static final DataMapType<Item, IceValue> ICE_VALUES = DataMapType.builder(ReikosFarming.id("ice_values"),
            Registries.ITEM, IceValue.CODEC).synced(IceValue.CODEC, false).build();

    /** The saw, after the other hand tools. */
    public static final List<DeferredItem<? extends Item>> TOOLS = List.of(ICE_SAW);
    /** The Ice Box and the Ice Cream Maker, in the order they go in the creative tab. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(ICE_BOX_ITEM, ICE_CREAM_MAKER_ITEM);
    /** The ice creams, at the end of the tab with the other food. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(ICE_CREAM, HONEY_ICE_CREAM, MAPLE_ICE_CREAM, BERRY_ICE_CREAM,
            CHOCOLATE_ICE_CREAM, VANILLA_ICE_CREAM);

    // --- Tags

    /** Ice an Ice Saw cuts out whole: ice, packed ice and blue ice. */
    public static final TagKey<Block> SAWABLE_ICE = BlockTags.create(ReikosFarming.id("sawable_ice"));
    /**
     * What keeps an Ice Box cold when it's packed around it: hay bales, wool, snow, ice and dried kelp. Each of the six sides
     * against one melts the ice a little slower.
     */
    public static final TagKey<Block> ICE_INSULATION = BlockTags.create(ReikosFarming.id("ice_insulation"));
    /**
     * Drinks an Ice Box chills: milk, honey, juices, wine, ale, spirits, tea and coffee, and HarvestCraft 2's juices,
     * smoothies, sodas, teas and coffees.
     */
    public static final TagKey<Item> CHILLABLE_DRINKS = ItemTags.create(ReikosFarming.id("chillable_drinks"));
    /** What sweetens ice cream in an Ice Cream Maker: sugar, and anything in {@code c:sugar} (Maple Sugar, Molasses). */
    public static final TagKey<Item> ICE_CREAM_SWEETENERS = ItemTags.create(ReikosFarming.id("ice_cream_sweeteners"));
    /** Berries that make Berry Ice Cream: sweet berries and HarvestCraft's strawberries, raspberries, blueberries and blackberries. */
    public static final TagKey<Item> ICE_CREAM_BERRIES = ItemTags.create(ReikosFarming.id("ice_cream_berries"));
    /** Every ice cream, plain or flavoured: ours, and HarvestCraft's in {@code c:icecreams}. */
    public static final TagKey<Item> ICE_CREAMS = ItemTags.create(ReikosFarming.id("ice_creams"));
    /** HarvestCraft 2's plain ice cream tag, which its flavoured ice creams are made from: {@code c:icecream}. */
    public static final TagKey<Item> C_ICECREAM = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "icecream"));
    /** HarvestCraft 2's tag of every ice cream: {@code c:icecreams}. */
    public static final TagKey<Item> C_ICECREAMS = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "icecreams"));

    private IceHouse() {
    }

    /** How many blocks of ice {@code stack} (one of it) is worth in an Ice Box, or 0 if it isn't ice. */
    public static int iceValue(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        @SuppressWarnings("deprecation")
        Holder<Item> holder = stack.getItem().builtInRegistryHolder();
        IceValue value = holder.getData(ICE_VALUES);
        return value == null ? 0 : value.ice();
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(IceHouse::registerCapabilities);
        modEventBus.addListener((RegisterDataMapTypesEvent event) -> event.register(ICE_VALUES));
        NeoForge.EVENT_BUS.addListener(ChilledDrinks::onFinishUsing);
    }

    /** Hoppers put ice and drinks in an Ice Box and take out the chilled drinks; they fill and empty an Ice Cream Maker. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ICE_BOX_BLOCK_ENTITY.get(), (box, side) -> box.getItemHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ICE_CREAM_MAKER_BLOCK_ENTITY.get(), (maker, side) -> maker.getItemHandler());
    }

    private static DeferredItem<Item> iceCream(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.register(name, () -> new Item(new Item.Properties()
                .food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build())));
    }
}
