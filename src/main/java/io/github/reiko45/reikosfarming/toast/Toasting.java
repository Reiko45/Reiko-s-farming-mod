package io.github.reiko45.reikosfarming.toast;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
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
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Toast: the Toaster Rack, a little iron camp toaster set over a fire, and what goes on toast.
 *
 * <ul>
 *   <li>A loaf of bread (any {@code c:bread}, sourdough too) leaned on the rack over a lit fire toasts into two slices of Toast.
 *       With HarvestCraft's Food Core, its own Toast instead, so all of its jelly toasts and toast dishes take it.</li>
 *   <li>Toast left on the fire too long burns ({@code toastBurnTime}).</li>
 *   <li>A sandwich toasts too, and keeps its fillings: see {@code Sandwiches}.</li>
 *   <li>On toast (in the crafting grid): butter, jam or jelly, honey (the bottle comes back), or butter, cinnamon and sugar.</li>
 * </ul>
 */
public final class Toasting {
    public static final DeferredBlock<ToasterRackBlock> TOASTER_RACK = ModRegistries.BLOCKS.register("toaster_rack",
            () -> new ToasterRackBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(1.5F, 4.0F)
                    .sound(SoundType.LANTERN)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> TOASTER_RACK_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(TOASTER_RACK);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ToasterRackBlockEntity>> TOASTER_RACK_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("toaster_rack",
                    () -> BlockEntityType.Builder.of(ToasterRackBlockEntity::new, TOASTER_RACK.get()).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<ToastingRecipe>> TOASTING_TYPE =
            ModRegistries.RECIPE_TYPES.register("toasting", () -> RecipeType.simple(ReikosFarming.id("toasting")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ToastingRecipe>> TOASTING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("toasting",
                    () -> new SimpleCookingSerializer<>(ToastingRecipe::new, ToastingRecipe.DEFAULT_TIME));

    // --- Toast

    /** A golden slice of toasted bread. In {@code c:toast}. HarvestCraft's Food Core toasts its own Toast instead. */
    public static final DeferredItem<Item> TOAST = food("toast", 3, 0.6F);
    /** Toast left too long on the fire: black, bitter, and barely worth eating. */
    public static final DeferredItem<Item> BURNT_TOAST = food("burnt_toast", 1, 0.1F);
    /** Hot toast with butter melting into it. */
    public static final DeferredItem<Item> BUTTERED_TOAST = food("buttered_toast", 5, 0.7F);
    /** Toast spread with jam or jelly. */
    public static final DeferredItem<Item> JAM_TOAST = food("jam_toast", 6, 0.7F);
    /** Toast drizzled with honey. */
    public static final DeferredItem<Item> HONEY_TOAST = food("honey_toast", 6, 0.7F);
    /** Buttered toast dusted with cinnamon and sugar. HarvestCraft's Food Extended makes its own Cinnamon Toast instead. */
    public static final DeferredItem<Item> CINNAMON_TOAST = food("cinnamon_toast", 7, 0.7F);

    /** The rack, in the creative tab right after the Bakery Oven. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(TOASTER_RACK_ITEM);
    /** Toast and what goes on it, after the pastries. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(TOAST, BURNT_TOAST, BUTTERED_TOAST, JAM_TOAST, HONEY_TOAST,
            CINNAMON_TOAST);

    // --- Tags

    /** Loaves the rack toasts into two slices: bread, and anything in {@code c:bread}. */
    public static final TagKey<Item> TOASTABLE_BREADS = ItemTags.create(ReikosFarming.id("toastable_breads"));
    /** Toast, any mod's: {@code c:toast}, as HarvestCraft's toast dishes take it. */
    public static final TagKey<Item> C_TOAST = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "toast"));
    /** What burns on the rack if it's left there too long, into Burnt Toast: toast. */
    public static final TagKey<Item> BURNS_ON_RACK = ItemTags.create(ReikosFarming.id("burns_on_toaster_rack"));
    /** What spreads on Jam Toast: any jam from the Canning Stove, or a jelly ({@code c:jellies}). */
    public static final TagKey<Item> TOAST_SPREADS = ItemTags.create(ReikosFarming.id("toast_spreads"));
    /**
     * What heats a Toaster Rack set right on top of it, when lit: campfires, fire, magma and lava, a Charcoal Brazier (which
     * toasts faster), and a lit furnace, smoker, Bakery Oven or Canning Stove.
     */
    public static final TagKey<Block> HEAT_SOURCES = BlockTags.create(ReikosFarming.id("toaster_heat_sources"));

    private Toasting() {
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.register(name,
                () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build())));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Toasting::registerCapabilities);
    }

    /** Hoppers and pipes lean bread on the rack and take the toast off. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, TOASTER_RACK_BLOCK_ENTITY.get(), (rack, side) -> rack.getItemHandler());
    }
}
