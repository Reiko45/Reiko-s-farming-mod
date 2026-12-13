package io.github.reiko45.reikosfarming.bakery;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.MenuType;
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
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The Bakery Oven: a wood-fired brick oven that bakes bread, pies and cakes a whole batch at a time ({@link BakingRecipe}s),
 * and with HarvestCraft 2 loaded, everything its bakeware makes too (see {@link OvenRecipes}).
 *
 * <p>Without HarvestCraft's Food Core, Dough (flour and water) and Batter (flour, egg and milk) are made here, and bake into
 * bread, Apple Pie, Sweet Berry Pie, pumpkin pie and cake. With Food Core, its own Dough and Batter go in instead, and the oven
 * bakes its pies and cakes with no bakeware needed.
 */
public final class Bakery {
    public static final DeferredBlock<BakeryOvenBlock> BAKERY_OVEN = ModRegistries.BLOCKS.register("bakery_oven",
            () -> new BakeryOvenBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops()
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.STONE)
                    .lightLevel(state -> state.getValue(BakeryOvenBlock.LIT) ? 13 : 0)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> BAKERY_OVEN_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(BAKERY_OVEN);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BakeryOvenBlockEntity>> BAKERY_OVEN_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("bakery_oven",
                    () -> BlockEntityType.Builder.of(BakeryOvenBlockEntity::new, BAKERY_OVEN.get()).build(null));

    public static final DeferredHolder<MenuType<?>, MenuType<BakeryOvenMenu>> BAKERY_OVEN_MENU =
            ModRegistries.MENU_TYPES.register("bakery_oven", () -> IMenuTypeExtension.create(BakeryOvenMenu::new));

    public static final DeferredHolder<RecipeType<?>, RecipeType<BakingRecipe>> BAKING_TYPE =
            ModRegistries.RECIPE_TYPES.register("baking", () -> RecipeType.simple(ReikosFarming.id("baking")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<BakingRecipe>> BAKING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("baking", BakingRecipe.Serializer::new);

    // --- What goes in, and what comes out

    /** Flour worked with water. In {@code c:dough}. HarvestCraft's Food Core makes its own Dough instead. */
    public static final DeferredItem<Item> DOUGH = ModRegistries.ITEMS.registerSimpleItem("dough");
    /** Flour beaten with egg and milk. In {@code c:batter}. HarvestCraft's Food Core makes its own Batter instead. */
    public static final DeferredItem<Item> BATTER = ModRegistries.ITEMS.registerSimpleItem("batter");
    /** A golden lattice pie of sweet apples. HarvestCraft's Food Core bakes its own Apple Pie instead. */
    public static final DeferredItem<Item> APPLE_PIE = food("apple_pie", 8, 0.5F);
    /** A tart, ruby-red pie of sweet berries. HarvestCraft's Food Core bakes its own Sweet Berry Pie instead. */
    public static final DeferredItem<Item> SWEET_BERRY_PIE = food("sweet_berry_pie", 7, 0.5F);

    /** The oven, in the creative tab after the Smokehouse. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(BAKERY_OVEN_ITEM);
    /** What goes into it and what it bakes, at the end of the tab with the other food. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(DOUGH, BATTER, APPLE_PIE, SWEET_BERRY_PIE);

    // --- Tags

    /** What sweetens the oven's pies and cakes: sugar, and anything in {@code c:sugar} (Molasses, Maple Sugar, HarvestCraft's). */
    public static final TagKey<Item> SWEETENERS = ItemTags.create(ReikosFarming.id("baking_sweeteners"));

    private Bakery() {
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.register(name,
                () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build())));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Bakery::registerCapabilities);
        // What counts as bakeware can change with the tags.
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> OvenRecipes.forget());
    }

    /** Hoppers put ingredients in from above and fuel from the sides, and take the baked goods out from below. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BAKERY_OVEN_BLOCK_ENTITY.get(), BakeryOvenBlockEntity::getItemHandler);
    }
}
