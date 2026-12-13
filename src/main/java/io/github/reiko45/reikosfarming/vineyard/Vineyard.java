package io.github.reiko45.reikosfarming.vineyard;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cooking.DrinkItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The vineyard: Trellises that grape vines (and hop bines, see {@link io.github.reiko45.reikosfarming.brewing.Brewing})
 * climb, the grapes, and the Wine Press that squeezes grapes (and, with HarvestCraft 2, all its fruit) into juice.
 *
 * <p>Grapes come from wild vines (see {@link WildGrapesModifier}), or from HarvestCraft 2 Crops,
 * whose grapes a vine then gives back (see {@link VineKind#produce}).
 */
public final class Vineyard {
    // --- The trellis and the grapes

    public static final DeferredBlock<GrapeTrellisBlock> GRAPE_TRELLIS = ModRegistries.BLOCKS.register("grape_trellis",
            () -> new GrapeTrellisBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(0.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .forceSolidOff() // so farmland under it stays farmland, like under a crop
                    .randomTicks()
                    .pushReaction(PushReaction.DESTROY)
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> GRAPE_TRELLIS_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(GRAPE_TRELLIS);

    /** Sweet, and quick to snack on. */
    public static final DeferredItem<Item> GRAPES = ModRegistries.ITEMS.register("grapes",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).fast().build())));
    public static final DeferredItem<Item> GREEN_GRAPES = ModRegistries.ITEMS.register("green_grapes",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).fast().build())));

    // --- The press and its juices

    public static final DeferredBlock<WinePressBlock> WINE_PRESS = ModRegistries.BLOCKS.register("wine_press",
            () -> new WinePressBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> WINE_PRESS_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(WINE_PRESS);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WinePressBlockEntity>> WINE_PRESS_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("wine_press",
                    () -> BlockEntityType.Builder.of(WinePressBlockEntity::new, WINE_PRESS.get()).build(null));

    public static final DeferredItem<DrinkItem> GRAPE_JUICE = juice("grape_juice");
    public static final DeferredItem<DrinkItem> GREEN_GRAPE_JUICE = juice("green_grape_juice");

    public static final DeferredHolder<RecipeType<?>, RecipeType<PressingRecipe>> PRESSING_TYPE =
            ModRegistries.RECIPE_TYPES.register("pressing", () -> RecipeType.simple(ReikosFarming.id("pressing")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<PressingRecipe>> PRESSING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("pressing", PressingRecipe.Serializer::new);

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<WildGrapesModifier>> WILD_GRAPES_MODIFIER =
            ModRegistries.LOOT_MODIFIERS.register("wild_grapes", () -> WildGrapesModifier.CODEC);

    /** The blocks first, then the grapes and their juice, in the order they go in the creative tab. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(GRAPE_TRELLIS_ITEM, WINE_PRESS_ITEM);
    public static final List<DeferredItem<? extends Item>> PRODUCE = List.of(GRAPES, GREEN_GRAPES, GRAPE_JUICE, GREEN_GRAPE_JUICE);

    // --- Tags

    /** Blocks a grape vine or hop bine can be planted on: dirt, grass and farmland. */
    public static final TagKey<Block> VINE_SOIL = BlockTags.create(ReikosFarming.id("vine_soil"));
    /** Things that plant a red grape vine on a trellis: red grapes and their seeds, of any mod. */
    public static final TagKey<Item> PLANTS_RED_GRAPES = ItemTags.create(ReikosFarming.id("plants_red_grapes"));
    /** Things that plant a green grape vine on a trellis: green grapes and their seeds, of any mod. */
    public static final TagKey<Item> PLANTS_GREEN_GRAPES = ItemTags.create(ReikosFarming.id("plants_green_grapes"));
    /** Things that plant a hop bine on a trellis: hops ({@code c:crops/hops}), of any mod. */
    public static final TagKey<Item> PLANTS_HOPS = ItemTags.create(ReikosFarming.id("plants_hops"));

    private Vineyard() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Vineyard::registerCapabilities);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, WINE_PRESS_BLOCK_ENTITY.get(), (press, side) -> press.getItemHandler());
    }

    /** A juice: a filling drink, like HarvestCraft's. */
    private static DeferredItem<DrinkItem> juice(String name) {
        return ModRegistries.ITEMS.register(name, () -> new DrinkItem(new Item.Properties()
                .food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.6F).build())));
    }
}
