package io.github.reiko45.reikosfarming.mill;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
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
 * The windmill and grain mill: a Windmill up on a tower turns its sails in the wind and, through a
 * column of Mill Shafts, the millstones of the Grain Mill at the foot of the tower, which grind
 * wheat and other grain into Flour.
 *
 * <p>With HarvestCraft 2 Food Core the mill grinds HarvestCraft's own Flour, from everything its
 * grinder takes ({@code c:flour_plants}), and with Food Extended corn into its Cornmeal, so the
 * flour goes straight into HarvestCraft's dough and baking. Without it, Flour bakes into bread.
 *
 * <p>Down by a stream, a Water Wheel turns the mill instead, on its axle or along Mill Shafts laid on their side; it
 * turns the Oil Press, the Cane Press and the Turning Bin the same way (see {@link MillPower}).
 */
public final class Milling {
    public static final DeferredBlock<WindmillBlock> WINDMILL = ModRegistries.BLOCKS.register("windmill",
            () -> new WindmillBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> WINDMILL_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(WINDMILL);

    public static final DeferredBlock<WaterWheelBlock> WATER_WHEEL = ModRegistries.BLOCKS.register("water_wheel",
            () -> new WaterWheelBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> WATER_WHEEL_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(WATER_WHEEL);

    public static final DeferredBlock<MillShaftBlock> MILL_SHAFT = ModRegistries.BLOCKS.register("mill_shaft",
            () -> new MillShaftBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> MILL_SHAFT_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(MILL_SHAFT);

    public static final DeferredBlock<GrainMillBlock> GRAIN_MILL = ModRegistries.BLOCKS.register("grain_mill",
            () -> new GrainMillBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops()
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.STONE)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> GRAIN_MILL_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(GRAIN_MILL);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WindmillBlockEntity>> WINDMILL_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("windmill",
                    () -> BlockEntityType.Builder.of(WindmillBlockEntity::new, WINDMILL.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WaterWheelBlockEntity>> WATER_WHEEL_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("water_wheel",
                    () -> BlockEntityType.Builder.of(WaterWheelBlockEntity::new, WATER_WHEEL.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GrainMillBlockEntity>> GRAIN_MILL_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("grain_mill",
                    () -> BlockEntityType.Builder.of(GrainMillBlockEntity::new, GRAIN_MILL.get()).build(null));

    /** Ground from wheat. An ingredient (in {@code c:flour}) that bakes into bread. */
    public static final DeferredItem<Item> FLOUR = ModRegistries.ITEMS.register("flour", () -> new Item(new Item.Properties()));

    public static final DeferredHolder<RecipeType<?>, RecipeType<MillingRecipe>> MILLING_TYPE =
            ModRegistries.RECIPE_TYPES.register("milling", () -> RecipeType.simple(ReikosFarming.id("milling")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<MillingRecipe>> MILLING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("milling", MillingRecipe.Serializer::new);

    /** The windmill, the water wheel, their shaft and the mill, in the order they go in the creative tab. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(WINDMILL_ITEM, WATER_WHEEL_ITEM, MILL_SHAFT_ITEM, GRAIN_MILL_ITEM);

    private Milling() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Milling::registerCapabilities);
    }

    /** Hoppers pour grain into the mill and take the flour out. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, GRAIN_MILL_BLOCK_ENTITY.get(), (mill, side) -> mill.getItemHandler());
    }
}
