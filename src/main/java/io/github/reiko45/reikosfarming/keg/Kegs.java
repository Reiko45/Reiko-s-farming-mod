package io.github.reiko45.reikosfarming.keg;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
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
 * Kegs and taps: beer, cider, mead, wine and sake kept by the barrel-load in a {@link KegBlock Keg}, racked straight from an
 * Ale Cask or poured in by the bottle, and pulled from a {@link KegTapBlock Keg Tap} on the bar into mugs and glasses. A keg in
 * the cold (a root cellar, an Ice Box beside it) pours its drinks chilled.
 */
public final class Kegs {
    public static final DeferredBlock<KegBlock> KEG = ModRegistries.BLOCKS.register("keg",
            () -> new KegBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .instrument(NoteBlockInstrument.IRON_XYLOPHONE)
                    .strength(2.5F)
                    .sound(SoundType.METAL)
                    .noOcclusion()));
    public static final DeferredItem<KegItem> KEG_ITEM = ModRegistries.ITEMS.register("keg",
            () -> new KegItem(KEG.get(), new Item.Properties()));

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<KegBlockEntity>> KEG_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("keg",
                    () -> BlockEntityType.Builder.of(KegBlockEntity::new, KEG.get()).build(null));

    public static final DeferredBlock<KegTapBlock> KEG_TAP = ModRegistries.BLOCKS.register("keg_tap",
            () -> new KegTapBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD)
                    .strength(1.0F)
                    .sound(SoundType.COPPER)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> KEG_TAP_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(KEG_TAP);

    /** What's in a Keg, kept on its item when it's broken. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<KegContents>> KEG_CONTENTS =
            ModRegistries.DATA_COMPONENTS.registerComponentType("keg_contents",
                    builder -> builder.persistent(KegContents.CODEC).networkSynchronized(KegContents.STREAM_CODEC));

    /** The keg and the tap, in the creative tab after the Bar Counter. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(KEG_ITEM, KEG_TAP_ITEM);

    /** What goes in a keg: beer, ale, cider, perry, mead, wine and sake. */
    public static final TagKey<Item> KEG_DRINKS = ItemTags.create(ReikosFarming.id("keg_drinks"));

    private Kegs() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Kegs::registerCapabilities);
    }

    /** Hoppers and pipes pour bottles into a keg, and take the empty bottles out from underneath. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, KEG_BLOCK_ENTITY.get(), (keg, side) -> keg.getItemHandler());
    }
}
