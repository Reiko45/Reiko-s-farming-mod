package io.github.reiko45.reikosfarming.pasta;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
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
 * The Pasta Maker: a hand-cranked pair of steel rollers clamped to a pastry board, that rolls flour and eggs into a sheet and
 * cuts it into Pasta or Noodles, whichever cutter is fitted ({@link PastaMakingRecipe}s). Like the presses, a Windmill on
 * Mill Shafts above or a Water Wheel beside can turn the crank.
 *
 * <p>With HarvestCraft 2's Food Core loaded, the wide cutter makes HarvestCraft's own Pasta, so it goes straight into its
 * soups, lasagna, spaghetti and the rest. HarvestCraft has no noodles of its own, so Noodles are always ours; they are in
 * {@code c:pasta} too, which is the tag HarvestCraft's noodle dishes ask for. Without HarvestCraft, our Pasta and Noodles cook
 * into Carbonara and Buttered Noodles.
 */
public final class PastaMaking {
    public static final DeferredBlock<PastaMakerBlock> PASTA_MAKER = ModRegistries.BLOCKS.register("pasta_maker",
            () -> new PastaMakerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> PASTA_MAKER_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(PASTA_MAKER);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PastaMakerBlockEntity>> PASTA_MAKER_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("pasta_maker",
                    () -> BlockEntityType.Builder.of(PastaMakerBlockEntity::new, PASTA_MAKER.get()).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<PastaMakingRecipe>> PASTA_MAKING_TYPE =
            ModRegistries.RECIPE_TYPES.register("pasta_making", () -> RecipeType.simple(ReikosFarming.id("pasta_making")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<PastaMakingRecipe>> PASTA_MAKING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("pasta_making", PastaMakingRecipe.Serializer::new);

    // --- What it makes

    /** Fresh egg pasta, cut in wide ribbons. In {@code c:pasta}. HarvestCraft's Food Core makes its own Pasta instead. */
    public static final DeferredItem<Item> PASTA = ModRegistries.ITEMS.registerSimpleItem("pasta");
    /** Thin egg noodles. In {@code c:pasta}, so HarvestCraft's noodle soups, ramen and chow mein take them. */
    public static final DeferredItem<Item> NOODLES = ModRegistries.ITEMS.registerSimpleItem("noodles");
    /** Pasta tossed with egg, crispy pork and cheese: a big, filling meal. */
    public static final DeferredItem<Item> CARBONARA = food("carbonara", 11, 0.9F);
    /** Noodles tossed in melted butter: quick and comforting. */
    public static final DeferredItem<Item> BUTTERED_NOODLES = food("buttered_noodles", 7, 0.6F);

    /** The maker, in the creative tab after the Cane Press. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(PASTA_MAKER_ITEM);
    /** What it makes and the dishes cooked from it, at the end of the tab with the other food. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(PASTA, NOODLES, CARBONARA, BUTTERED_NOODLES);
    /** The two pastas the maker makes, which go in {@code c:pasta}. */
    public static final List<DeferredItem<Item>> PASTAS = List.of(PASTA, NOODLES);

    private PastaMaking() {
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.register(name,
                () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build())));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(PastaMaking::registerCapabilities);
    }

    /** Hoppers put flour and eggs in and take the pasta out. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, PASTA_MAKER_BLOCK_ENTITY.get(), (maker, side) -> maker.getItemHandler());
    }
}
