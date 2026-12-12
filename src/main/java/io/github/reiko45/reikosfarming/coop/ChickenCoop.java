package io.github.reiko45.reikosfarming.coop;

import com.google.common.collect.ImmutableSet;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * The chicken coop: Nesting Boxes that hens lay their eggs in, and the Incubator that hatches eggs
 * into chicks.
 *
 * <p>A hen within a few blocks of a Nesting Box lays her egg straight into it instead of dropping
 * it on the ground (see {@code ChickenMixin}), so eggs collect by themselves; hoppers can take them
 * out. Eggs put in an Incubator always hatch, after a couple of minutes, into a chick; what hatches
 * from which egg is set by the {@link #HATCHES_INTO} data map, so data packs can add other eggs.
 */
public final class ChickenCoop {
    public static final DeferredBlock<NestingBoxBlock> NESTING_BOX = ModRegistries.BLOCKS.register("nesting_box",
            () -> new NestingBoxBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> NESTING_BOX_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(NESTING_BOX);

    public static final DeferredBlock<IncubatorBlock> INCUBATOR = ModRegistries.BLOCKS.register("incubator",
            () -> new IncubatorBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .lightLevel(state -> state.getValue(IncubatorBlock.EGGS) > 0 ? IncubatorBlock.LAMP_LIGHT : 0)));
    public static final DeferredItem<BlockItem> INCUBATOR_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(INCUBATOR);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<NestingBoxBlockEntity>> NESTING_BOX_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("nesting_box",
                    () -> BlockEntityType.Builder.of(NestingBoxBlockEntity::new, NESTING_BOX.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<IncubatorBlockEntity>> INCUBATOR_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("incubator",
                    () -> BlockEntityType.Builder.of(IncubatorBlockEntity::new, INCUBATOR.get()).build(null));

    /** Lets a hen about to lay find the nearest Nesting Box without scanning every block around her. */
    public static final DeferredHolder<PoiType, PoiType> NESTING_BOX_POI = ModRegistries.POI_TYPES.register("nesting_box",
            () -> new PoiType(ImmutableSet.copyOf(NESTING_BOX.get().getStateDefinition().getPossibleStates()), 0, 1));

    /** The Nesting Box and the Incubator, in the order they go in the creative tab. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(NESTING_BOX_ITEM, INCUBATOR_ITEM);

    /** What hatches from an egg in an Incubator: {@code {"entity": "minecraft:chicken"}}. */
    public record Hatching(EntityType<?> entity) {
        public static final Codec<Hatching> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BuiltInRegistries.ENTITY_TYPE.byNameCodec().fieldOf("entity").forGetter(Hatching::entity)
        ).apply(instance, Hatching::new));
    }

    /**
     * Eggs that hatch in an Incubator, and what hatches from each: data map
     * {@code reikosfarming:hatches_into}, in {@code data/<namespace>/data_maps/item/hatches_into.json}.
     * The mod gives vanilla eggs chicks; data packs can add other eggs.
     */
    public static final DataMapType<Item, Hatching> HATCHES_INTO = DataMapType.builder(ReikosFarming.id("hatches_into"),
            Registries.ITEM, Hatching.CODEC).build();

    private ChickenCoop() {
    }

    /** What hatches from {@code stack} in an Incubator, or null if it doesn't hatch. */
    @Nullable
    public static EntityType<?> hatchesInto(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        Hatching hatching = stack.getItemHolder().getData(HATCHES_INTO);
        return hatching == null ? null : hatching.entity();
    }

    /**
     * Lays {@code egg}, which {@code hen} is about to drop, in the nearest Nesting Box within
     * {@link Config#NESTING_BOX_RADIUS} that has room for it. Returns whether it went in a box; if
     * not, the hen drops it on the ground as usual.
     */
    public static boolean layInNest(Entity hen, ItemStack egg) {
        if (!(hen.level() instanceof ServerLevel level) || egg.isEmpty()) {
            return false;
        }
        BlockPos at = hen.blockPosition();
        return level.getPoiManager()
                .findAllClosestFirstWithType(type -> type.is(NESTING_BOX_POI.getKey()), pos -> true, at, Config.NESTING_BOX_RADIUS.get(),
                        PoiManager.Occupancy.ANY)
                .map(found -> found.getSecond())
                .anyMatch(pos -> level.isLoaded(pos) && level.getBlockEntity(pos) instanceof NestingBoxBlockEntity box && box.lay(egg));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(ChickenCoop::registerCapabilities);
        modEventBus.addListener(ChickenCoop::registerDataMaps);
    }

    /** Lets hoppers take eggs out of Nesting Boxes and put eggs in Incubators. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, NESTING_BOX_BLOCK_ENTITY.get(), (box, side) -> box.getItemHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, INCUBATOR_BLOCK_ENTITY.get(), (incubator, side) -> incubator.getItemHandler());
    }

    private static void registerDataMaps(RegisterDataMapTypesEvent event) {
        event.register(HATCHES_INTO);
    }
}
