package io.github.reiko45.reikosfarming.oil;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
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
 * The Oil Press: a screw press that squeezes sunflowers, seeds, nuts and olives into cooking oil
 * ({@link OilPressingRecipe}s), leaving Oil Cake behind for the animals. It turns by hand, or by a
 * Windmill on Mill Shafts above, like the Grain Mill.
 *
 * <p>With HarvestCraft 2 Food Core it presses HarvestCraft's own Cooking Oil, which its recipes ask
 * for, from its nuts, canola, soybeans and peanuts too, and with Food Extended sesame seeds into its
 * Sesame Oil. Olives (from HarvestCraft 2 Trees) press into this mod's Olive Oil, which HarvestCraft
 * doesn't have; it counts as cooking oil in its recipes.
 */
public final class OilPressing {
    public static final DeferredBlock<OilPressBlock> OIL_PRESS = ModRegistries.BLOCKS.register("oil_press",
            () -> new OilPressBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> OIL_PRESS_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(OIL_PRESS);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<OilPressBlockEntity>> OIL_PRESS_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("oil_press",
                    () -> BlockEntityType.Builder.of(OilPressBlockEntity::new, OIL_PRESS.get()).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<OilPressingRecipe>> OIL_PRESSING_TYPE =
            ModRegistries.RECIPE_TYPES.register("oil_pressing", () -> RecipeType.simple(ReikosFarming.id("oil_pressing")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<OilPressingRecipe>> OIL_PRESSING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("oil_pressing", OilPressingRecipe.Serializer::new);

    // --- What it makes

    /** Pressed from sunflowers and seeds. An ingredient (in {@code c:cookingoil}), and it burns in a furnace like a lamp's oil. */
    public static final DeferredItem<Item> COOKING_OIL = ModRegistries.ITEMS.register("cooking_oil", () -> new Item(new Item.Properties()));
    /** Pressed from olives. Cooking oil too (in {@code c:cookingoil}), and it burns the same. */
    public static final DeferredItem<Item> OLIVE_OIL = ModRegistries.ITEMS.register("olive_oil", () -> new Item(new Item.Properties()));
    /** What's left in the press: rich feed, which crafts into Animal Feed and composts well. */
    public static final DeferredItem<Item> OIL_CAKE = ModRegistries.ITEMS.register("oil_cake", () -> new Item(new Item.Properties()));

    /** The press, in the creative tab after the Grain Mill it shares a windmill with. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(OIL_PRESS_ITEM);
    /** What it makes, at the end of the tab with the other food. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(COOKING_OIL, OLIVE_OIL, OIL_CAKE);

    // --- Tags

    /** Oily crops that press one at a time into two oil: sunflowers, and with HarvestCraft its nuts, canola, soybeans and peanuts. */
    public static final TagKey<Item> OIL_CROPS = ItemTags.create(ReikosFarming.id("oil_crops"));
    /** Small seeds that press four at a time into one oil: wheat, pumpkin, melon and beetroot seeds, flax and cotton seeds. */
    public static final TagKey<Item> OIL_SEEDS = ItemTags.create(ReikosFarming.id("oil_seeds"));

    private OilPressing() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(OilPressing::registerCapabilities);
    }

    /** Hoppers fill the press with seeds and take out the oil and the oil cake. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, OIL_PRESS_BLOCK_ENTITY.get(), (press, side) -> press.getItemHandler());
    }
}
