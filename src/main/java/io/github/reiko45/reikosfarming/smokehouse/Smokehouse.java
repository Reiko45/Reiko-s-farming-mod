package io.github.reiko45.reikosfarming.smokehouse;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SimpleCookingSerializer;
import net.minecraft.world.level.block.Block;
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
 * The Smokehouse and the smoked meat and fish it makes.
 *
 * <p>A Smokehouse set over a lit campfire slowly smokes raw meat and fish hung inside it: pork into
 * Smoked Ham, beef into Smoked Brisket, and so on, and cod and salmon from a fish pond into Smoked
 * Cod and Smoked Salmon. Smoking takes minutes rather than the seconds a Smoker takes, but smoked
 * food is far more filling than cooked food, so it keeps you going much longer between meals. What
 * smokes into what is set by {@link SmokehouseRecipe}s.
 */
public final class Smokehouse {
    public static final DeferredBlock<SmokehouseBlock> SMOKEHOUSE = ModRegistries.BLOCKS.register("smokehouse",
            () -> new SmokehouseBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BROWN)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));

    public static final DeferredItem<BlockItem> SMOKEHOUSE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(SMOKEHOUSE);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SmokehouseBlockEntity>> SMOKEHOUSE_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("smokehouse",
                    () -> BlockEntityType.Builder.of(SmokehouseBlockEntity::new, SMOKEHOUSE.get()).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<SmokehouseRecipe>> SMOKEHOUSE_TYPE =
            ModRegistries.RECIPE_TYPES.register("smokehouse", () -> RecipeType.simple(ReikosFarming.id("smokehouse")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SmokehouseRecipe>> SMOKEHOUSE_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("smokehouse",
                    () -> new SimpleCookingSerializer<>(SmokehouseRecipe::new, SmokehouseRecipe.DEFAULT_TIME));

    // --- Smoked food. Each fills as much as its cooked form, and keeps you full about half as long again.

    public static final DeferredItem<Item> SMOKED_HAM = food("smoked_ham", 8, 1.2F);
    public static final DeferredItem<Item> SMOKED_BRISKET = food("smoked_brisket", 8, 1.2F);
    public static final DeferredItem<Item> SMOKED_CHICKEN = food("smoked_chicken", 6, 1.0F);
    public static final DeferredItem<Item> SMOKED_MUTTON = food("smoked_mutton", 6, 1.2F);
    public static final DeferredItem<Item> SMOKED_RABBIT = food("smoked_rabbit", 5, 1.0F);
    public static final DeferredItem<Item> SMOKED_COD = food("smoked_cod", 5, 1.0F);
    public static final DeferredItem<Item> SMOKED_SALMON = food("smoked_salmon", 6, 1.2F);
    /** Any other fish that smokes, such as tropical fish. */
    public static final DeferredItem<Item> SMOKED_FISH = food("smoked_fish", 4, 1.0F);

    /** Smoked meat, in the order it goes in the creative tab. */
    public static final List<DeferredItem<Item>> SMOKED_MEAT = List.of(SMOKED_HAM, SMOKED_BRISKET, SMOKED_CHICKEN, SMOKED_MUTTON, SMOKED_RABBIT);
    /** Smoked fish, in the order it goes in the creative tab. */
    public static final List<DeferredItem<Item>> SMOKED_FISHES = List.of(SMOKED_COD, SMOKED_SALMON, SMOKED_FISH);
    /** All the smoked food, meat then fish. */
    public static final List<DeferredItem<Item>> GOODS = List.of(SMOKED_HAM, SMOKED_BRISKET, SMOKED_CHICKEN, SMOKED_MUTTON, SMOKED_RABBIT,
            SMOKED_COD, SMOKED_SALMON, SMOKED_FISH);

    /**
     * Blocks that fill a Smokehouse one or two blocks above them with smoke: campfires and soul
     * campfires, while lit.
     */
    public static final TagKey<Block> SMOKE_SOURCES = BlockTags.create(ReikosFarming.id("smokehouse_smoke_sources"));

    private Smokehouse() {
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.register(name,
                () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build())));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Smokehouse::registerCapabilities);
    }

    /** Lets hoppers and pipes hang meat and fish up and take the smoked food down. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, SMOKEHOUSE_BLOCK_ENTITY.get(), (smokehouse, side) -> smokehouse.getItemHandler());
    }
}
