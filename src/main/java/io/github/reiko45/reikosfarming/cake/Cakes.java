package io.github.reiko45.reikosfarming.cake;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Layer cakes and decorating them.
 *
 * <ul>
 *   <li>Sponges are baked in the Bakery Oven from batter, a sweetener, an egg, butter and what flavours them: vanilla, cocoa,
 *       carrots, a lemon, or cocoa and beetroot for red velvet.</li>
 *   <li>Butter and sugar beat into Frosting, which a dye colours (any of the sixteen). Two sponges of one flavour and a frosting
 *       make a Layer Cake in that frosting: "Chocolate Layer Cake".</li>
 *   <li>A whole cake, set down, is decorated where it stands: a second frosting pipes a border round its edges in that colour,
 *       Sprinkles cover its top, and a candle (up to three) makes it a Birthday Cake. Light the candles, then blow them out to make
 *       a wish (a while of good luck); the first slice takes the candles off.</li>
 *   <li>Three layer cakes stacked with frosting and flowers make a Wedding Cake: right-click it to cut a slice to hand round, twelve
 *       in all, top tier first.</li>
 *   <li>A Cake Stand shows off a whole cake under a glass dome (vanilla's cake, the Honey Cake or a layer cake) and cuts it into
 *       slices to carry off: a Slice of Cake named for and coloured like the cake it came from.</li>
 * </ul>
 */
public final class Cakes {
    // --- Data components

    /** How a layer cake is made and decorated (see {@link CakeDecor}). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CakeDecor>> CAKE =
            ModRegistries.DATA_COMPONENTS.registerComponentType("cake",
                    builder -> builder.persistent(CakeDecor.CODEC).networkSynchronized(CakeDecor.STREAM_CODEC));
    /** The colour of a Frosting. None means white. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<DyeColor>> FROSTING_COLOR =
            ModRegistries.DATA_COMPONENTS.registerComponentType("frosting_color",
                    builder -> builder.persistent(DyeColor.CODEC).networkSynchronized(DyeColor.STREAM_CODEC));
    /** What a Slice of Cake was cut from (see {@link CakeSlice}). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CakeSlice>> SLICE_OF =
            ModRegistries.DATA_COMPONENTS.registerComponentType("slice_of",
                    builder -> builder.persistent(CakeSlice.CODEC).networkSynchronized(CakeSlice.STREAM_CODEC));

    // --- Sponges, frosting and sprinkles

    static final Map<SpongeFlavor, DeferredItem<Item>> SPONGES = new EnumMap<>(SpongeFlavor.class);

    static {
        for (SpongeFlavor flavor : SpongeFlavor.values()) {
            SPONGES.put(flavor, ModRegistries.ITEMS.register(flavor.id() + "_sponge", () -> new Item(new Item.Properties()
                    .food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.4F).build()))));
        }
    }

    /** Butter beaten with sugar, white until a dye colours it. */
    public static final DeferredItem<FrostingItem> FROSTING = ModRegistries.ITEMS.register("frosting",
            () -> new FrostingItem(new Item.Properties()));
    /** Tiny sugar strands in every colour, for the top of a cake. */
    public static final DeferredItem<Item> SPRINKLES = ModRegistries.ITEMS.registerSimpleItem("sprinkles");

    // --- Cakes

    private static BlockBehaviour.Properties cakeProperties(MapColor color) {
        return BlockBehaviour.Properties.of()
                .mapColor(color)
                .forceSolidOn()
                .strength(0.5F)
                .sound(SoundType.WOOL)
                .pushReaction(PushReaction.DESTROY);
    }

    public static final DeferredBlock<LayerCakeBlock> LAYER_CAKE = ModRegistries.BLOCKS.register("layer_cake",
            () -> new LayerCakeBlock(cakeProperties(MapColor.SNOW)));
    public static final DeferredItem<CakeItem> LAYER_CAKE_ITEM = ModRegistries.ITEMS.register("layer_cake",
            () -> new CakeItem(LAYER_CAKE.get(), new Item.Properties().stacksTo(1)));

    public static final DeferredBlock<BirthdayCakeBlock> BIRTHDAY_CAKE = ModRegistries.BLOCKS.register("birthday_cake",
            () -> new BirthdayCakeBlock(cakeProperties(MapColor.SNOW).lightLevel(BirthdayCakeBlock::lightLevel)));
    public static final DeferredItem<CakeItem> BIRTHDAY_CAKE_ITEM = ModRegistries.ITEMS.register("birthday_cake",
            () -> new CakeItem(BIRTHDAY_CAKE.get(), new Item.Properties().stacksTo(1)));

    public static final DeferredBlock<WeddingCakeBlock> WEDDING_CAKE = ModRegistries.BLOCKS.register("wedding_cake",
            () -> new WeddingCakeBlock(cakeProperties(MapColor.SNOW)));
    public static final DeferredItem<CakeItem> WEDDING_CAKE_ITEM = ModRegistries.ITEMS.register("wedding_cake",
            () -> new CakeItem(WEDDING_CAKE.get(), new Item.Properties().stacksTo(1)));

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LayerCakeBlockEntity>> LAYER_CAKE_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("layer_cake",
                    () -> BlockEntityType.Builder.of(LayerCakeBlockEntity::new, LAYER_CAKE.get(), BIRTHDAY_CAKE.get()).build(null));

    // --- The Cake Stand and slices

    public static final DeferredBlock<CakeStandBlock> CAKE_STAND = ModRegistries.BLOCKS.register("cake_stand",
            () -> new CakeStandBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ)
                    .strength(0.8F)
                    .sound(SoundType.GLASS)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> CAKE_STAND_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(CAKE_STAND);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CakeStandBlockEntity>> CAKE_STAND_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("cake_stand",
                    () -> BlockEntityType.Builder.of(CakeStandBlockEntity::new, CAKE_STAND.get()).build(null));

    /** A slice of whatever cake it was cut from, as filling as a slice of it. */
    public static final DeferredItem<CakeSliceItem> CAKE_SLICE = ModRegistries.ITEMS.register("cake_slice",
            () -> new CakeSliceItem(new Item.Properties().stacksTo(16)
                    .food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.1F).build())));

    // --- Recipes

    /** Crafting recipes that keep what they're made from: layer cakes, birthday cakes, cut cookies (see {@link DecoratingRecipe}). */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<DecoratingRecipe>> DECORATING_RECIPE_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("decorating", DecoratingRecipe.Serializer::new);

    // --- Tags

    /** The whole cakes a Cake Stand takes: vanilla's cake, the Honey Cake and layer cakes. */
    public static final TagKey<Item> CAKE_STAND_CAKES = ItemTags.create(ReikosFarming.id("cake_stand_cakes"));
    /** Every whole cake of this mod's and vanilla's. */
    public static final TagKey<Item> CAKES = ItemTags.create(ReikosFarming.id("cakes"));

    /** The sponges, frosting, sprinkles and cakes, then the Slice of Cake, in the creative tab after the pastries. */
    public static final List<DeferredItem<? extends Item>> GOODS;

    static {
        List<DeferredItem<? extends Item>> goods = new ArrayList<>(SPONGES.values());
        goods.addAll(List.of(FROSTING, SPRINKLES, LAYER_CAKE_ITEM, BIRTHDAY_CAKE_ITEM, WEDDING_CAKE_ITEM, CAKE_SLICE));
        GOODS = List.copyOf(goods);
    }

    /** The Cake Stand, in the creative tab after the Bread Boxes. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(CAKE_STAND_ITEM);

    private Cakes() {
    }

    /**
     * What the creative tab shows for {@code item}: Frosting in all sixteen colours, a Layer Cake of each flavour, and everything
     * else as itself.
     */
    public static List<ItemStack> tabStacks(Item item) {
        if (item == FROSTING.get()) {
            List<ItemStack> stacks = new ArrayList<>();
            for (DyeColor color : DyeColor.values()) {
                stacks.add(FrostingItem.of(color, 1));
            }
            return stacks;
        }
        if (item == LAYER_CAKE_ITEM.get()) {
            List<ItemStack> stacks = new ArrayList<>();
            for (SpongeFlavor flavor : SpongeFlavor.values()) {
                ItemStack cake = new ItemStack(item);
                if (flavor != SpongeFlavor.VANILLA) {
                    cake.set(CAKE.get(), CakeDecor.of(flavor)); // a plain one is vanilla in white
                }
                stacks.add(cake);
            }
            return stacks;
        }
        return List.of(new ItemStack(item));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void bootstrap() {
    }
}
