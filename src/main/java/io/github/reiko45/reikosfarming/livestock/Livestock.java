package io.github.reiko45.reikosfarming.livestock;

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
 * The livestock barn: the Feeding Trough, which hands out Animal Feed to the animals around it by
 * itself, and the Silo, a tower that slowly turns spare crops into Animal Feed.
 *
 * <p>Together with a hopper they make a feed line: crops go in the top of the silo, a hopper under
 * it carries the feed to a trough, and the trough feeds the pen.
 */
public final class Livestock {
    public static final DeferredBlock<FeedingTroughBlock> FEEDING_TROUGH = ModRegistries.BLOCKS.register("feeding_trough",
            () -> new FeedingTroughBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .ignitedByLava()));

    public static final DeferredItem<BlockItem> FEEDING_TROUGH_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(FEEDING_TROUGH);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FeedingTroughBlockEntity>> FEEDING_TROUGH_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("feeding_trough",
                    () -> BlockEntityType.Builder.of(FeedingTroughBlockEntity::new, FEEDING_TROUGH.get()).build(null));

    /** One block of a silo. Stacked, they make one tall silo. Not a tool block: broken by hand, it still keeps what it holds. */
    public static final DeferredBlock<SiloBlock> SILO = ModRegistries.BLOCKS.register("silo",
            () -> new SiloBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.5F, 6.0F)
                    .sound(SoundType.COPPER)));

    public static final DeferredItem<BlockItem> SILO_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(SILO);

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SiloBlockEntity>> SILO_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("silo",
                    () -> BlockEntityType.Builder.of(SiloBlockEntity::new, SILO.get()).build(null));

    /** The crops and feed in a silo block that was broken, kept on its item. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SiloContents>> SILO_CONTENTS =
            ModRegistries.DATA_COMPONENTS.registerComponentType("silo_contents",
                    builder -> builder.persistent(SiloContents.CODEC).networkSynchronized(SiloContents.STREAM_CODEC));

    /** Crops a silo takes and turns into feed. Every crop ({@code #c:crops}) by default. */
    public static final TagKey<Item> SILO_CROPS = ItemTags.create(ReikosFarming.id("silo_crops"));

    /** The trough and the silo, in the order they go in the creative tab. */
    public static final List<DeferredItem<BlockItem>> ITEMS = List.of(FEEDING_TROUGH_ITEM, SILO_ITEM);

    private Livestock() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Livestock::registerCapabilities);
    }

    /** Lets hoppers and pipes fill troughs, put crops into silos and take the feed out. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FEEDING_TROUGH_BLOCK_ENTITY.get(),
                (trough, side) -> trough.getItemHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, SILO_BLOCK_ENTITY.get(),
                (silo, side) -> silo.getItemHandler());
    }
}
