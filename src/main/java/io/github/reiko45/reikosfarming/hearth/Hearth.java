package io.github.reiko45.reikosfarming.hearth;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The Stone Hearth Oven: a wood-fired dome that bakes on its stone floor ({@link HearthOvenBlock}), and what it bakes: crusty
 * Country Loaves from plain dough, Sourdough Boules, Herb Fougasse, and pizzas in a few seconds when it's searing hot.
 *
 * <p>Pizzas are made up raw at the crafting table (dough, cheese and a topping), baked on the hearth, and set down whole to eat
 * a slice at a time ({@link PizzaBlock}). A Bread Peel takes things out of a hot oven without burning your hand.
 */
public final class Hearth {
    public static final DeferredBlock<HearthOvenBlock> HEARTH_OVEN = ModRegistries.BLOCKS.register("stone_hearth_oven",
            () -> new HearthOvenBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_LIGHT_GRAY)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops()
                    .strength(2.5F, 6.0F)
                    .sound(SoundType.MUD_BRICKS)
                    .lightLevel(HearthOvenBlock::lightLevel)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> HEARTH_OVEN_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(HEARTH_OVEN);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HearthOvenBlockEntity>> HEARTH_OVEN_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("stone_hearth_oven",
                    () -> BlockEntityType.Builder.of(HearthOvenBlockEntity::new, HEARTH_OVEN.get()).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<HearthBakingRecipe>> HEARTH_BAKING_TYPE =
            ModRegistries.RECIPE_TYPES.register("hearth_baking", () -> RecipeType.simple(ReikosFarming.id("hearth_baking")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<HearthBakingRecipe>> HEARTH_BAKING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("hearth_baking", HearthBakingRecipe.Serializer::new);

    /** A long-handled wooden paddle for sliding bread out of a hot oven. */
    public static final DeferredItem<Item> BREAD_PEEL = ModRegistries.ITEMS.register("bread_peel",
            () -> new Item(new Item.Properties().stacksTo(1)));

    // --- Loaves

    /** Dough worked with fresh herbs, shaped into a leaf for fougasse. */
    public static final DeferredItem<Item> HERB_DOUGH = ModRegistries.ITEMS.registerSimpleItem("herb_dough");
    /** Levain and flour, shaped into a round and left to rise in a basket. */
    public static final DeferredItem<Item> BOULE_DOUGH = ModRegistries.ITEMS.registerSimpleItem("boule_dough");
    /** A big crusty loaf baked right on the hearth stone, with a crackling crust. In {@code c:bread}. */
    public static final DeferredItem<Item> COUNTRY_LOAF = food("country_loaf", 7, 0.8F);
    /** A round sourdough loaf with a dark, blistered crust and a slash across the top. In {@code c:bread}. */
    public static final DeferredItem<Item> SOURDOUGH_BOULE = food("sourdough_boule", 8, 0.9F);
    /** A leaf-shaped flatbread of herb dough, crisp at the edges. In {@code c:bread}. */
    public static final DeferredItem<Item> HERB_FOUGASSE = food("herb_fougasse", 6, 0.8F);

    /** The hearth-baked loaves. */
    public static final List<DeferredItem<Item>> LOAVES = List.of(COUNTRY_LOAF, SOURDOUGH_BOULE, HERB_FOUGASSE);

    // --- Pizzas

    /** The pizzas: what tops them, and how filling a slice is. */
    public enum Pizza {
        /** Two cheeses, or cheese and tomato. */
        CHEESE(3, 0.6F),
        /** Cheese and mushrooms. */
        MUSHROOM(4, 0.6F),
        /** Cheese and sausage or bacon. */
        SAUSAGE(5, 0.7F),
        /** Cheese and hot peppers. */
        HOT_PEPPER(4, 0.7F),
        /** Buffalo mozzarella and basil. */
        MARGHERITA(4, 0.7F);

        private final int sliceNutrition;
        private final float sliceSaturation;

        Pizza(int sliceNutrition, float sliceSaturation) {
            this.sliceNutrition = sliceNutrition;
            this.sliceSaturation = sliceSaturation;
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        public int sliceNutrition() {
            return sliceNutrition;
        }

        public float sliceSaturation() {
            return sliceSaturation;
        }

        public DeferredItem<Item> raw() {
            return RAW_PIZZAS.get(this);
        }

        public DeferredBlock<PizzaBlock> block() {
            return PIZZA_BLOCKS.get(this);
        }

        public DeferredItem<BlockItem> item() {
            return PIZZA_ITEMS.get(this);
        }
    }

    private static final Map<Pizza, DeferredItem<Item>> RAW_PIZZAS = new EnumMap<>(Pizza.class);
    private static final Map<Pizza, DeferredBlock<PizzaBlock>> PIZZA_BLOCKS = new EnumMap<>(Pizza.class);
    private static final Map<Pizza, DeferredItem<BlockItem>> PIZZA_ITEMS = new EnumMap<>(Pizza.class);

    static {
        for (Pizza pizza : Pizza.values()) {
            RAW_PIZZAS.put(pizza, ModRegistries.ITEMS.register("raw_" + pizza.id() + "_pizza", () -> new Item(new Item.Properties().stacksTo(16))));
            DeferredBlock<PizzaBlock> block = ModRegistries.BLOCKS.register(pizza.id() + "_pizza",
                    () -> new PizzaBlock(pizza, BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_ORANGE)
                            .strength(0.5F)
                            .sound(SoundType.WOOL)
                            .forceSolidOn()
                            .pushReaction(PushReaction.DESTROY)));
            PIZZA_BLOCKS.put(pizza, block);
            PIZZA_ITEMS.put(pizza, ModRegistries.ITEMS.register(pizza.id() + "_pizza",
                    () -> new BlockItem(block.get(), new Item.Properties().stacksTo(16))));
        }
    }

    // --- Tags

    /** What burns in a hearth: Firewood and charcoal. */
    public static final TagKey<Item> HEARTH_FUELS = ItemTags.create(ReikosFarming.id("hearth_fuels"));
    /** What tops a Sausage Pizza: sausages, bacon, and HarvestCraft's pepperoni. */
    public static final TagKey<Item> PIZZA_MEATS = ItemTags.create(ReikosFarming.id("pizza_meats"));
    /** Every pizza, whole. */
    public static final TagKey<Item> PIZZAS = ItemTags.create(ReikosFarming.id("pizzas"));

    // --- The creative tab

    /** The oven and its peel, in the creative tab right after the Bakery Oven. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(HEARTH_OVEN_ITEM, BREAD_PEEL);

    /** The doughs, loaves and pizzas, raw and baked, with the rest of the baking. */
    public static List<DeferredItem<? extends Item>> goods() {
        List<DeferredItem<? extends Item>> goods = new ArrayList<>(List.of(HERB_DOUGH, BOULE_DOUGH, COUNTRY_LOAF, SOURDOUGH_BOULE, HERB_FOUGASSE));
        for (Pizza pizza : Pizza.values()) {
            goods.add(pizza.raw());
            goods.add(pizza.item());
        }
        return goods;
    }

    private Hearth() {
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.register(name,
                () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build())));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Hearth::registerCapabilities);
    }

    /** Hoppers put what's to bake in from above and fuel from the sides, and take what's baked out from below. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, HEARTH_OVEN_BLOCK_ENTITY.get(), HearthOvenBlockEntity::getItemHandler);
    }
}
