package io.github.reiko45.reikosfarming.bakeshop;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.pantry.Pantry;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The bakery shop: Bread Shelves that show off loaves, pies and pastries, and the Bakery Counter, a glass case on a cabinet that
 * shows them too and sells them to the villagers who come by, for emeralds that pile up in its till. A counter sells what's on
 * Bread Shelves near it as well. Both come in every kind of wood. See {@link BreadShelfBlock}, {@link BakeryCounterBlock} and
 * {@link Customers}.
 */
public final class BakeShop {
    private static final List<DeferredBlock<BreadShelfBlock>> SHELF_BLOCKS = new ArrayList<>();
    private static final List<DeferredItem<BlockItem>> SHELF_ITEMS = new ArrayList<>();
    private static final List<DeferredBlock<BakeryCounterBlock>> COUNTER_BLOCKS = new ArrayList<>();
    private static final List<DeferredItem<BlockItem>> COUNTER_ITEMS = new ArrayList<>();

    static {
        for (Pantry.Wood wood : Pantry.Wood.values()) {
            DeferredBlock<BreadShelfBlock> shelf = ModRegistries.BLOCKS.register(wood.woodName() + "_bread_shelf",
                    () -> new BreadShelfBlock(properties(wood)));
            SHELF_BLOCKS.add(shelf);
            SHELF_ITEMS.add(ModRegistries.ITEMS.registerSimpleBlockItem(shelf));
            DeferredBlock<BakeryCounterBlock> counter = ModRegistries.BLOCKS.register(wood.woodName() + "_bakery_counter",
                    () -> new BakeryCounterBlock(properties(wood)));
            COUNTER_BLOCKS.add(counter);
            COUNTER_ITEMS.add(ModRegistries.ITEMS.registerSimpleBlockItem(counter));
        }
    }

    /** Every Bread Shelf, one for each {@link Pantry.Wood}, in that order. */
    public static final List<DeferredBlock<BreadShelfBlock>> SHELVES = Collections.unmodifiableList(SHELF_BLOCKS);
    /** Their items, in the same order. */
    public static final List<DeferredItem<BlockItem>> SHELF_ITEM_LIST = Collections.unmodifiableList(SHELF_ITEMS);
    /** Every Bakery Counter, one for each {@link Pantry.Wood}, in that order. */
    public static final List<DeferredBlock<BakeryCounterBlock>> COUNTERS = Collections.unmodifiableList(COUNTER_BLOCKS);
    /** Their items, in the same order. */
    public static final List<DeferredItem<BlockItem>> COUNTER_ITEM_LIST = Collections.unmodifiableList(COUNTER_ITEMS);
    public static final DeferredBlock<BreadShelfBlock> OAK_BREAD_SHELF = SHELF_BLOCKS.get(Pantry.Wood.OAK.ordinal());
    public static final DeferredBlock<BakeryCounterBlock> OAK_BAKERY_COUNTER = COUNTER_BLOCKS.get(Pantry.Wood.OAK.ordinal());

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BreadShelfBlockEntity>> BREAD_SHELF_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("bread_shelf", () -> BlockEntityType.Builder.of(BreadShelfBlockEntity::new,
                    SHELF_BLOCKS.stream().map(DeferredBlock::get).toArray(Block[]::new)).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BakeryCounterBlockEntity>> BAKERY_COUNTER_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("bakery_counter", () -> BlockEntityType.Builder.of(BakeryCounterBlockEntity::new,
                    COUNTER_BLOCKS.stream().map(DeferredBlock::get).toArray(Block[]::new)).build(null));

    /** The world day a villager last bought something at a Bakery Counter: each buys once a day. Saved on the villager. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> LAST_BAKERY_PURCHASE =
            ModRegistries.ATTACHMENT_TYPES.register("last_bakery_purchase",
                    () -> AttachmentType.builder(() -> -1).serialize(Codec.INT, day -> day >= 0).build());

    /**
     * What goes on a Bread Shelf or in a Bakery Counter: bread, pies, cakes, cookies, pastries, toast and sandwiches, and anything
     * else a data pack adds.
     */
    public static final TagKey<Item> BAKERY_GOODS = ItemTags.create(ReikosFarming.id("bakery_goods"));

    /** The shelves, then the counters, in the creative tab right after the Bread Boxes. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS;

    static {
        List<DeferredItem<? extends Item>> items = new ArrayList<>(SHELF_ITEMS);
        items.addAll(COUNTER_ITEMS);
        BLOCK_ITEMS = List.copyOf(items);
    }

    private BakeShop() {
    }

    private static BlockBehaviour.Properties properties(Pantry.Wood wood) {
        Block planks = BuiltInRegistries.BLOCK.get(wood.planks());
        return BlockBehaviour.Properties.ofFullCopy(planks)
                .instrument(NoteBlockInstrument.BASS)
                .strength(1.5F)
                .noOcclusion();
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(BakeShop::registerCapabilities);
    }

    /**
     * Hoppers put goods on a shelf or in a counter from any side and take them off. A hopper under a counter empties its till
     * instead.
     */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BREAD_SHELF_BLOCK_ENTITY.get(), (shelf, side) -> shelf.getItemHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BAKERY_COUNTER_BLOCK_ENTITY.get(),
                (counter, side) -> side == Direction.DOWN ? counter.getTillHandler() : counter.getItemHandler());
    }
}
