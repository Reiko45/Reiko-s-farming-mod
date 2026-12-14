package io.github.reiko45.reikosfarming.market;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * The farmers' market: the Market Stall, a counter of produce under a striped canopy, where you set your own prices and villagers
 * come by on market day to buy. See {@link MarketStallBlock}, {@link MarketStallBlockEntity}, {@link MarketPrices} (what things
 * are worth, and who buys at what price), {@link MarketDay} (when the market's on) and {@link MarketCustomers} (who comes).
 */
public final class Market {
    public static final DeferredBlock<MarketStallBlock> MARKET_STALL = ModRegistries.BLOCKS.register("market_stall",
            () -> new MarketStallBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PODZOL)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .pushReaction(PushReaction.BLOCK)
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> MARKET_STALL_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(MARKET_STALL);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MarketStallBlockEntity>> MARKET_STALL_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("market_stall",
                    () -> BlockEntityType.Builder.of(MarketStallBlockEntity::new, MARKET_STALL.get()).build(null));

    public static final DeferredHolder<MenuType<?>, MenuType<MarketStallMenu>> MARKET_STALL_MENU =
            ModRegistries.MENU_TYPES.register("market_stall", () -> new MenuType<>(MarketStallMenu::new, FeatureFlags.DEFAULT_FLAGS));

    /** How many stalls a villager has visited on which market day: each visits {@code marketVisits} a day. Saved on the villager. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<MarketCustomers.Visits>> MARKET_VISITS =
            ModRegistries.ATTACHMENT_TYPES.register("market_visits",
                    () -> AttachmentType.builder(() -> MarketCustomers.Visits.NONE)
                            .serialize(MarketCustomers.Visits.CODEC, visits -> visits.day() >= 0)
                            .build());

    /**
     * Until when (game time) a villager is on its way to a stall that called it over, so another stall doesn't call it away. Not
     * saved: after a reload it's free again.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> MARKET_ERRAND =
            ModRegistries.ATTACHMENT_TYPES.register("market_errand", () -> AttachmentType.builder(() -> 0L).build());

    /**
     * What villagers think things that aren't food are worth at market, in hundredths of an emerald: data map
     * {@code reikosfarming:market_value}, in {@code data/<namespace>/data_maps/item/market_value.json}, as
     * {@code {"price": 8}}. Wool, eggs, flowers, pumpkins, candles, cloth, yarn, knitwear and the like. A food with an entry
     * is worth whichever is more, the entry or what its hunger and saturation say (a golden apple is worth its gold).
     */
    public static final DataMapType<Item, MarketPrices.MarketValue> MARKET_VALUE = DataMapType.builder(ReikosFarming.id("market_value"),
            Registries.ITEM, MarketPrices.MarketValue.CODEC).synced(MarketPrices.MarketValue.CODEC, false).build();

    /** What villagers never buy at market, though it's food: rotten flesh, spider eyes, poisonous potatoes and pufferfish. */
    public static final TagKey<Item> NOT_MARKET_GOODS = ItemTags.create(ReikosFarming.id("not_market_goods"));

    /** The stall, in the creative tab after the Bakery Counters and Cake Stand. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(MARKET_STALL_ITEM);

    private Market() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Market::registerCapabilities);
        modEventBus.addListener((RegisterDataMapTypesEvent event) -> event.register(MARKET_VALUE));
    }

    /** Hoppers put goods on a stall from the sides and top and take them off; a hopper under it empties its till instead. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, MARKET_STALL_BLOCK_ENTITY.get(),
                (stall, side) -> side == Direction.DOWN ? stall.getTillHandler() : stall.getGoodsHandler());
    }
}
