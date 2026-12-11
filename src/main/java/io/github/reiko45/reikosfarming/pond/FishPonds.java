package io.github.reiko45.reikosfarming.pond;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.village.poi.PoiType;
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
 * Fishing ponds: a Fish Feeder by a pond full of crops breeds the fish living in it, and fishing
 * there catches them.
 *
 * <p>The pond is any water around the feeder. Let two fish of a kind into it from buckets, fill the
 * feeder with crops or seeds, and a new fish hatches every so often until the pond is full (one
 * fish for every four water blocks). See {@link PondFishing}.
 */
public final class FishPonds {
    public static final DeferredBlock<FishFeederBlock> FISH_FEEDER = ModRegistries.BLOCKS.register("fish_feeder",
            () -> new FishFeederBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));

    public static final DeferredItem<BlockItem> FISH_FEEDER_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(FISH_FEEDER);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FishFeederBlockEntity>> FISH_FEEDER_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("fish_feeder",
                    () -> BlockEntityType.Builder.of(FishFeederBlockEntity::new, FISH_FEEDER.get()).build(null));

    /** Lets a fishing hook find the feeder of the pond it lands in without scanning every block. */
    public static final DeferredHolder<PoiType, PoiType> FISH_FEEDER_POI = ModRegistries.POI_TYPES.register("fish_feeder",
            () -> new PoiType(ImmutableSet.copyOf(FISH_FEEDER.get().getStateDefinition().getPossibleStates()), 0, 1));

    /** What a Fish Feeder takes: crops, seeds and Animal Feed. */
    public static final TagKey<Item> FISH_FOOD = ItemTags.create(ReikosFarming.id("fish_food"));
    /** Fish that breed in a pond with a Fish Feeder: cod, salmon, tropical fish and pufferfish. */
    public static final TagKey<EntityType<?>> POND_FISH = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("pond_fish"));

    private FishPonds() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(FishPonds::registerCapabilities);
    }

    /** Lets hoppers and pipes fill feeders. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FISH_FEEDER_BLOCK_ENTITY.get(), (feeder, side) -> feeder.getItemHandler());
    }
}
