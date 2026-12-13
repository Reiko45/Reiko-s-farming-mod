package io.github.reiko45.reikosfarming.shearing;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The Shearing Station: a wool bin with a pair of shears on a hook, which shears the grown sheep (and
 * llamas) around it by itself and drops their wool (and fiber) into whatever is under it (a chest, a
 * hopper, a Weaving Loom or a Dye Vat), or keeps it in its bin.
 *
 * <p>Sheared sheep grow their wool back by eating grass, or right away by grazing at a Feeding
 * Trough, so a pen with a trough and a station keeps giving wool with no grass in it.
 */
public final class Shearing {
    public static final DeferredBlock<ShearingStationBlock> SHEARING_STATION = ModRegistries.BLOCKS.register("shearing_station",
            () -> new ShearingStationBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> SHEARING_STATION_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(SHEARING_STATION);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ShearingStationBlockEntity>> SHEARING_STATION_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("shearing_station",
                    () -> BlockEntityType.Builder.of(ShearingStationBlockEntity::new, SHEARING_STATION.get()).build(null));

    /** Animals a Shearing Station shears: sheep and llamas. Packs can add other mods' woolly animals. */
    public static final TagKey<EntityType<?>> SHEARS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("shearing_station_shears"));

    private Shearing() {
    }

    /** Whether {@code stack} is a pair of shears that can shear animals (vanilla's, or any other mod's). */
    public static boolean isShears(ItemStack stack) {
        return !stack.isEmpty() && stack.canPerformAction(ItemAbilities.SHEARS_HARVEST);
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Shearing::registerCapabilities);
    }

    /** Lets hoppers put shears in and take the wool out. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, SHEARING_STATION_BLOCK_ENTITY.get(),
                (station, side) -> station.getItemHandler());
    }
}
