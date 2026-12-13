package io.github.reiko45.reikosfarming.cellar;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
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
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The root cellar: a cool room under the earth where the harvest keeps.
 *
 * <p>A Cellar Thermometer hung in a sealed room of earth and stone tells whether it's a root cellar (see
 * {@link CellarScan}). In one, Cheese Wheels age, Fermentation Crocks and Ale Casks ferment and Spirit Casks age faster
 * ({@code rootCellarAgingSpeed}), on top of the boost any dark place gives them, and root crops kept on Cellar Shelves
 * slowly cure to silver quality.
 */
public final class RootCellars {
    public static final DeferredBlock<CellarThermometerBlock> THERMOMETER = ModRegistries.BLOCKS.register("cellar_thermometer",
            () -> new CellarThermometerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(0.5F)
                    .sound(SoundType.WOOD)
                    .noCollission()
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> THERMOMETER_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(THERMOMETER);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CellarThermometerBlockEntity>> THERMOMETER_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("cellar_thermometer",
                    () -> BlockEntityType.Builder.of(CellarThermometerBlockEntity::new, THERMOMETER.get()).build(null));

    public static final DeferredBlock<CellarShelfBlock> SHELF = ModRegistries.BLOCKS.register("cellar_shelf",
            () -> new CellarShelfBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> SHELF_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(SHELF);

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CellarShelfBlockEntity>> SHELF_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("cellar_shelf",
                    () -> BlockEntityType.Builder.of(CellarShelfBlockEntity::new, SHELF.get()).build(null));

    /** Earth and stone: what a root cellar's walls, floor and ceiling should mostly be. */
    public static final TagKey<Block> CELLAR_WALLS = BlockTags.create(ReikosFarming.id("cellar_walls"));
    /** What warms a room too much for a root cellar: fires, lava, and campfires and furnaces while they're lit. */
    public static final TagKey<Block> CELLAR_HEAT_SOURCES = BlockTags.create(ReikosFarming.id("cellar_heat_sources"));
    /** Crops that cure on a Cellar Shelf in a root cellar: root vegetables, apples, squash and cabbage. */
    public static final TagKey<Item> CELLAR_PRODUCE = ItemTags.create(ReikosFarming.id("cellar_produce"));

    /** The thermometer and the shelf, in the order they go in the creative tab. */
    public static final List<DeferredItem<BlockItem>> ITEMS = List.of(THERMOMETER_ITEM, SHELF_ITEM);

    private RootCellars() {
    }

    /**
     * Whether {@code pos} is in a working root cellar: a block of its air, or something standing in it. Only the server
     * knows; on the client it's always false.
     */
    public static boolean isInCellar(LevelReader level, BlockPos pos) {
        if (!(level instanceof Level real) || real.isClientSide()) {
            return false;
        }
        for (CellarThermometerBlockEntity thermometer : CellarThermometerBlockEntity.working(real)) {
            if (thermometer.getScan().contains(pos)) {
                return true;
            }
        }
        return false;
    }

    /** How much faster cheese ages and crocks and casks ferment at {@code pos}: {@code rootCellarAgingSpeed} in a root cellar, else 1. */
    public static double agingSpeed(LevelReader level, BlockPos pos) {
        return isInCellar(level, pos) ? Config.ROOT_CELLAR_AGING_SPEED.get() : 1.0;
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(RootCellars::registerCapabilities);
        NeoForge.EVENT_BUS.addListener((LevelEvent.Unload event) -> CellarThermometerBlockEntity.forget(event.getLevel()));
    }

    /** Hoppers put things on Cellar Shelves and take off what's done curing. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, SHELF_BLOCK_ENTITY.get(), (shelf, side) -> shelf.getItemHandler());
    }
}
