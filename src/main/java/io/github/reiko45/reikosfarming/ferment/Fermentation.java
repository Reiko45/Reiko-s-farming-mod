package io.github.reiko45.reikosfarming.ferment;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cooking.DrinkItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Fermentation: the Fermentation Crock, and the pickles, sauerkraut, kimchi, vinegar and wine it
 * makes from the farm's crops ({@link FermentingRecipe}s).
 *
 * <p>Vegetables ferment in brine (a bucket of water), grape juice from the Wine Press into wine.
 * Where HarvestCraft 2 has the same food (Vinegar and Pickled Beets in Food Core; Pickles, Pickled
 * Onions and Kimchi in Food Extended) the crock makes HarvestCraft's, so its recipes take it.
 * HarvestCraft has no sauerkraut or wine, so those are always this mod's.
 */
public final class Fermentation {
    public static final DeferredBlock<FermentationCrockBlock> CROCK = ModRegistries.BLOCKS.register("fermentation_crock",
            () -> new FermentationCrockBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_ORANGE)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops()
                    .strength(1.25F, 4.2F)
                    .sound(SoundType.DECORATED_POT)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> CROCK_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(CROCK);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FermentationCrockBlockEntity>> CROCK_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("fermentation_crock",
                    () -> BlockEntityType.Builder.of(FermentationCrockBlockEntity::new, CROCK.get()).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<FermentingRecipe>> FERMENTING_TYPE =
            ModRegistries.RECIPE_TYPES.register("fermenting", () -> RecipeType.simple(ReikosFarming.id("fermenting")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<FermentingRecipe>> FERMENTING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("fermenting", FermentingRecipe.Serializer::new);

    // --- What it makes

    /** Soured from fruit, or from wine left to turn. An ingredient (in {@code c:vinegar}), and it makes Crop Spray. */
    public static final DeferredItem<Item> VINEGAR = ModRegistries.ITEMS.register("vinegar", () -> new Item(new Item.Properties()));
    public static final DeferredItem<Item> PICKLED_BEETS = food("pickled_beets", 4, 0.6F);
    public static final DeferredItem<Item> PICKLES = food("pickles", 4, 0.6F);
    public static final DeferredItem<Item> SAUERKRAUT = food("sauerkraut", 5, 0.6F);
    public static final DeferredItem<Item> KIMCHI = food("kimchi", 6, 0.8F);
    public static final DeferredItem<DrinkItem> RED_WINE = wine("red_wine");
    public static final DeferredItem<DrinkItem> WHITE_WINE = wine("white_wine");

    /** The crock, in the creative tab after the Wine Press. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(CROCK_ITEM);
    /** What it makes, in the order they go in the creative tab (at the end, with the other food). */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(VINEGAR, PICKLED_BEETS, PICKLES, SAUERKRAUT, KIMCHI,
            RED_WINE, WHITE_WINE);

    // --- Tags

    /** What turns cabbage into kimchi instead of sauerkraut: chili peppers, garlic, ginger, radishes, scallions, spice leaves. */
    public static final TagKey<Item> KIMCHI_SEASONINGS = ItemTags.create(ReikosFarming.id("kimchi_seasonings"));
    /** Fruit (and grain) that sours into vinegar in brine: HarvestCraft's {@code c:vinegar_ingredients}, apples, berries, melon, grapes. */
    public static final TagKey<Item> VINEGAR_INGREDIENTS = ItemTags.create(ReikosFarming.id("vinegar_ingredients"));
    /** Wines, which turn to vinegar if fermented again. */
    public static final TagKey<Item> WINES = ItemTags.create(ReikosFarming.id("wines"));

    private Fermentation() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Fermentation::registerCapabilities);
    }

    /** Hoppers fill the crock and take out what it made; pipes and other mods' tanks pour water in. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CROCK_BLOCK_ENTITY.get(), (crock, side) -> crock.getItemHandler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CROCK_BLOCK_ENTITY.get(), (crock, side) -> crock.getFluidHandler());
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.register(name, () -> new Item(new Item.Properties()
                .food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build())));
    }

    /** A glass of wine: a little filling, and a few seconds of Regeneration. */
    private static DeferredItem<DrinkItem> wine(String name) {
        return ModRegistries.ITEMS.register(name, () -> new DrinkItem(new Item.Properties()
                .food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.4F).alwaysEdible()
                        .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 160, 0), 1.0F)
                        .build())));
    }
}
