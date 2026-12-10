package io.github.reiko45.reikosfarming.greenhouse;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Farming indoors: the Hydroponic Tray, which grows crops in water instead of soil, and the
 * Greenhouse Controller, which checks a whole greenhouse and runs its climate.
 *
 * <p>Trays drink from Irrigation Pipes, Rain Collectors and other tanks next to them, and pass
 * water on to the trays beside them, so one pipe can feed a whole bed of trays.
 */
public final class IndoorFarming {
    public static final DeferredBlock<HydroponicTrayBlock> HYDROPONIC_TRAY = ModRegistries.BLOCKS.register("hydroponic_tray",
            () -> new HydroponicTrayBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(1.5F, 6.0F)
                    .sound(SoundType.COPPER)));

    public static final DeferredItem<BlockItem> HYDROPONIC_TRAY_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(HYDROPONIC_TRAY);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HydroponicTrayBlockEntity>> HYDROPONIC_TRAY_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("hydroponic_tray",
                    () -> BlockEntityType.Builder.of(HydroponicTrayBlockEntity::new, HYDROPONIC_TRAY.get()).build(null));

    public static final DeferredBlock<GreenhouseControllerBlock> GREENHOUSE_CONTROLLER = ModRegistries.BLOCKS.register("greenhouse_controller",
            () -> new GreenhouseControllerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.METAL)));

    public static final DeferredItem<BlockItem> GREENHOUSE_CONTROLLER_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(GREENHOUSE_CONTROLLER);

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<GreenhouseControllerBlockEntity>> GREENHOUSE_CONTROLLER_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("greenhouse_controller",
                    () -> BlockEntityType.Builder.of(GreenhouseControllerBlockEntity::new, GREENHOUSE_CONTROLLER.get()).build(null));

    /**
     * Plants that grow on a Hydroponic Tray. Every crop ({@code #minecraft:crops}) and HarvestCraft's
     * crops by default; packs can add more. Each plant still checks its own light and so on.
     */
    public static final TagKey<Block> HYDROPONIC_PLANTS = BlockTags.create(ReikosFarming.id("hydroponic_plants"));

    /** The tray and the controller, in the order they go in the creative tab. */
    public static final List<DeferredItem<BlockItem>> ITEMS = List.of(HYDROPONIC_TRAY_ITEM, GREENHOUSE_CONTROLLER_ITEM);

    private IndoorFarming() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(IndoorFarming::registerCapabilities);
        // Climate control: crops in a sealed greenhouse get an extra growth roll.
        NeoForge.EVENT_BUS.addListener(GreenhouseControllerBlockEntity::onCropGrow);
        NeoForge.EVENT_BUS.addListener((LevelEvent.Unload event) -> GreenhouseControllerBlockEntity.forget(event.getLevel()));
        // Low priority, so a dry tray stops its crop whatever the greenhouse, bees or fertilizer decided.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, HydroponicTrayBlockEntity::onCropGrow);
    }

    /** Lets buckets, other mods' pipes and pumps pour water into trays. Nothing can take it back out. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, HYDROPONIC_TRAY_BLOCK_ENTITY.get(),
                (tray, side) -> tray.getInlet());
    }
}
