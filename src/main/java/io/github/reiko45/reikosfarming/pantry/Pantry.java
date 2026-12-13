package io.github.reiko45.reikosfarming.pantry;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Pantry Shelves: kitchen shelves in every kind of wood, with a rail along each of their two boards, that keep and show off
 * what the farm puts by: jars of jam, jelly and canned vegetables, cheese wheels, bottles of wine, ale and spirits, honey,
 * flour, eggs and anything else to eat. See {@link PantryShelfBlock}.
 */
public final class Pantry {
    /** The woods the shelves come in, with the texture of the stripped log that frames each. */
    public enum Wood {
        OAK("stripped_oak_log"),
        SPRUCE("stripped_spruce_log"),
        BIRCH("stripped_birch_log"),
        JUNGLE("stripped_jungle_log"),
        ACACIA("stripped_acacia_log"),
        DARK_OAK("stripped_dark_oak_log"),
        MANGROVE("stripped_mangrove_log"),
        CHERRY("stripped_cherry_log"),
        BAMBOO("stripped_bamboo_block"),
        CRIMSON("stripped_crimson_stem"),
        WARPED("stripped_warped_stem");

        private final String frame;

        Wood(String frame) {
            this.frame = frame;
        }

        /** {@code oak}, {@code dark_oak} and so on, as vanilla names the wood. */
        public String woodName() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** The vanilla planks block of this wood, e.g. {@code minecraft:oak_planks}. */
        public ResourceLocation planks() {
            return ResourceLocation.withDefaultNamespace(woodName() + "_planks");
        }

        /** The vanilla slab of this wood, e.g. {@code minecraft:oak_slab}. */
        public ResourceLocation slab() {
            return ResourceLocation.withDefaultNamespace(woodName() + "_slab");
        }

        /** The texture of the stripped log (or stem, or bamboo block) that frames the shelf, e.g. {@code minecraft:block/stripped_oak_log}. */
        public ResourceLocation frameTexture() {
            return ResourceLocation.withDefaultNamespace("block/" + frame);
        }

        /** Whether it's a nether wood, which doesn't burn. */
        public boolean nether() {
            return this == CRIMSON || this == WARPED;
        }

        SoundType sound() {
            return switch (this) {
                case BAMBOO -> SoundType.BAMBOO_WOOD;
                case CHERRY -> SoundType.CHERRY_WOOD;
                case CRIMSON, WARPED -> SoundType.NETHER_WOOD;
                default -> SoundType.WOOD;
            };
        }
    }

    private static final List<DeferredBlock<PantryShelfBlock>> SHELF_BLOCKS = new ArrayList<>();
    private static final List<DeferredItem<BlockItem>> SHELF_ITEMS = new ArrayList<>();

    static {
        for (Wood wood : Wood.values()) {
            DeferredBlock<PantryShelfBlock> shelf = ModRegistries.BLOCKS.register(wood.woodName() + "_pantry_shelf", () -> {
                Block planks = BuiltInRegistries.BLOCK.get(wood.planks());
                BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
                        .mapColor(planks.defaultMapColor())
                        .instrument(NoteBlockInstrument.BASS)
                        .strength(1.5F)
                        .sound(wood.sound())
                        .noOcclusion();
                return new PantryShelfBlock(wood.nether() ? properties : properties.ignitedByLava());
            });
            SHELF_BLOCKS.add(shelf);
            SHELF_ITEMS.add(ModRegistries.ITEMS.registerSimpleBlockItem(shelf));
        }
    }

    /** Every Pantry Shelf, one for each {@link Wood}, in that order. */
    public static final List<DeferredBlock<PantryShelfBlock>> SHELVES = Collections.unmodifiableList(SHELF_BLOCKS);
    /** Their items, in the same order. */
    public static final List<DeferredItem<BlockItem>> SHELF_ITEM_LIST = Collections.unmodifiableList(SHELF_ITEMS);
    /** The oak shelf, the one most players make first. */
    public static final DeferredBlock<PantryShelfBlock> OAK_PANTRY_SHELF = SHELF_BLOCKS.get(Wood.OAK.ordinal());

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PantryShelfBlockEntity>> PANTRY_SHELF_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("pantry_shelf", () -> BlockEntityType.Builder.of(PantryShelfBlockEntity::new,
                    SHELF_BLOCKS.stream().map(DeferredBlock::get).toArray(Block[]::new)).build(null));

    /** The shelves, in the creative tab after the Cellar Shelf. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.copyOf(SHELF_ITEMS);

    /**
     * What goes on a Pantry Shelf besides anything to eat: jars and bottles (empty or full), drinks, cheese wheels, honey,
     * eggs, flour, sugar, salt, spices and cooking oil.
     */
    public static final TagKey<Item> PANTRY_GOODS = ItemTags.create(ReikosFarming.id("pantry_goods"));

    private Pantry() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Pantry::registerCapabilities);
    }

    /** Hoppers put things on the shelves and take them off. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, PANTRY_SHELF_BLOCK_ENTITY.get(), (shelf, side) -> shelf.getItemHandler());
    }
}
