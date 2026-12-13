package io.github.reiko45.reikosfarming.cane;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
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
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The Cane Press: two wooden rollers that squeeze sugar cane into Sugar, with Molasses running off
 * ({@link CanePressingRecipe}s). It turns by hand, or by a Windmill on Mill Shafts above, like the Grain Mill and the Oil
 * Press.
 *
 * <p>Molasses goes in HarvestCraft 2's sugar tag ({@code c:sugar}), so all its baking takes it as a sweetener; it also
 * bakes into Molasses Cookies.
 */
public final class CanePressing {
    public static final DeferredBlock<CanePressBlock> CANE_PRESS = ModRegistries.BLOCKS.register("cane_press",
            () -> new CanePressBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> CANE_PRESS_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(CANE_PRESS);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CanePressBlockEntity>> CANE_PRESS_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("cane_press",
                    () -> BlockEntityType.Builder.of(CanePressBlockEntity::new, CANE_PRESS.get()).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<CanePressingRecipe>> CANE_PRESSING_TYPE =
            ModRegistries.RECIPE_TYPES.register("cane_pressing", () -> RecipeType.simple(ReikosFarming.id("cane_pressing")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<CanePressingRecipe>> CANE_PRESSING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("cane_pressing", CanePressingRecipe.Serializer::new);

    // --- What it makes

    /** Thick, dark syrup that runs off the cane with the sugar. A sweetener in HarvestCraft's baking (in {@code c:sugar}). */
    public static final DeferredItem<Item> MOLASSES = ModRegistries.ITEMS.registerSimpleItem("molasses");
    /** Chewy, dark cookies baked with molasses: a little more filling than plain ones. */
    public static final DeferredItem<Item> MOLASSES_COOKIE = ModRegistries.ITEMS.register("molasses_cookie",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.2F).build())));

    /** The press, in the creative tab after the Oil Press, which a windmill turns the same way. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(CANE_PRESS_ITEM);
    /** What it makes, at the end of the tab with the other food. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(MOLASSES, MOLASSES_COOKIE);

    // --- Tags

    /** What the press squeezes: sugar cane, and any other mod's in {@code c:crops/sugarcane}. */
    public static final TagKey<Item> PRESSABLE_CANE = ItemTags.create(ReikosFarming.id("pressable_cane"));

    private CanePressing() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(CanePressing::registerCapabilities);
    }

    /** Hoppers feed the press with cane and take out the sugar and the molasses. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CANE_PRESS_BLOCK_ENTITY.get(), (press, side) -> press.getItemHandler());
    }
}
