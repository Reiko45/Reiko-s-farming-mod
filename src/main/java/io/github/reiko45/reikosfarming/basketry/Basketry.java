package io.github.reiko45.reikosfarming.basketry;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Willow and basketry.
 *
 * <ul>
 *   <li>Willow Cuttings turn up in grass in swamps and by rivers, and wandering traders sell them. Planted near water (within four
 *       blocks), a cutting grows into a {@link WillowStoolBlock willow stool}: a stump that sends up a crown of long, whippy
 *       withies, again and again. Shears or an axe cut them, and the stool grows more.</li>
 *   <li>Willow Withies weave into a {@link WickerBasketBlock Wicker Basket} (nine slots, carried off with what's in it), a
 *       lidded {@link WickerHamperBlock Wicker Hamper} (a chest's worth), a {@link WickerChairBlock Wicker Chair} to sit in, and
 *       an {@link EggBasketBlock Egg Basket}.</li>
 *   <li>Eggs go off: after {@code eggFreshDays} days in a player's pocket or a chest they turn into Rotten Eggs, which are good
 *       for throwing and the compost (see {@link EggFreshness}). In an Egg Basket the days stand still, and an Egg Basket
 *       gathers the eggs from a Nesting Box, Duck House or Quail Cage in one go.</li>
 * </ul>
 */
public final class Basketry {
    // --- Willow

    public static final DeferredBlock<WillowStoolBlock> WILLOW_STOOL = ModRegistries.BLOCKS.register("willow_stool",
            () -> new WillowStoolBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_GREEN)
                    .strength(1.0F)
                    .sound(SoundType.AZALEA)
                    .noOcclusion()
                    .isViewBlocking((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)
                    .ignitedByLava()
                    .pushReaction(PushReaction.DESTROY)
                    .randomTicks()));
    /** A cut length of willow, which roots and grows into a willow stool where it's planted. */
    public static final DeferredItem<ItemNameBlockItem> WILLOW_CUTTING = ModRegistries.ITEMS.register("willow_cutting",
            () -> new ItemNameBlockItem(WILLOW_STOOL.get(), new Item.Properties()));
    /** A long, whippy willow rod: what baskets are woven from. */
    public static final DeferredItem<Item> WILLOW_WITHY = ModRegistries.ITEMS.register("willow_withy",
            () -> new Item(new Item.Properties()));

    // --- Wicker

    public static final DeferredBlock<WickerBasketBlock> WICKER_BASKET = ModRegistries.BLOCKS.register("wicker_basket",
            () -> new WickerBasketBlock(wicker().pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<WickerBasketItem> WICKER_BASKET_ITEM = ModRegistries.ITEMS.register("wicker_basket",
            () -> new WickerBasketItem(WICKER_BASKET.get(), new Item.Properties().stacksTo(1)));
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WickerBasketBlockEntity>> WICKER_BASKET_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("wicker_basket",
                    () -> BlockEntityType.Builder.of(WickerBasketBlockEntity::new, WICKER_BASKET.get()).build(null));

    public static final DeferredBlock<WickerHamperBlock> WICKER_HAMPER = ModRegistries.BLOCKS.register("wicker_hamper",
            () -> new WickerHamperBlock(wicker()));
    public static final DeferredItem<BlockItem> WICKER_HAMPER_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(WICKER_HAMPER);
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WickerHamperBlockEntity>> WICKER_HAMPER_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("wicker_hamper",
                    () -> BlockEntityType.Builder.of(WickerHamperBlockEntity::new, WICKER_HAMPER.get()).build(null));

    public static final DeferredBlock<WickerChairBlock> WICKER_CHAIR = ModRegistries.BLOCKS.register("wicker_chair",
            () -> new WickerChairBlock(wicker()));
    public static final DeferredItem<BlockItem> WICKER_CHAIR_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(WICKER_CHAIR);
    /** The invisible seat a player sits on in a Wicker Chair. */
    public static final DeferredHolder<EntityType<?>, EntityType<SeatEntity>> SEAT =
            ModRegistries.ENTITY_TYPES.register("seat", () -> EntityType.Builder.<SeatEntity>of(SeatEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.0625F)
                    .noSummon()
                    .clientTrackingRange(8)
                    .updateInterval(Integer.MAX_VALUE)
                    .build("seat"));

    public static final DeferredBlock<EggBasketBlock> EGG_BASKET = ModRegistries.BLOCKS.register("egg_basket",
            () -> new EggBasketBlock(wicker().pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<EggBasketItem> EGG_BASKET_ITEM = ModRegistries.ITEMS.register("egg_basket",
            () -> new EggBasketItem(EGG_BASKET.get(), new Item.Properties().stacksTo(1)));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EggBasketBlockEntity>> EGG_BASKET_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("egg_basket",
                    () -> BlockEntityType.Builder.of(EggBasketBlockEntity::new, EGG_BASKET.get()).build(null));

    // --- Eggs going off

    /** The day an egg was laid, or first seen fresh. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> LAID_DAY =
            ModRegistries.DATA_COMPONENTS.registerComponentType("laid_day",
                    builder -> builder.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));
    /** The day an Egg Basket's eggs were last brought up to date: the days since then don't count against them. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> BASKET_DAY =
            ModRegistries.DATA_COMPONENTS.registerComponentType("basket_day",
                    builder -> builder.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** An egg gone bad: throw it at something, or put it on the compost. */
    public static final DeferredItem<RottenEggItem> ROTTEN_EGG = ModRegistries.ITEMS.register("rotten_egg",
            () -> new RottenEggItem(new Item.Properties().stacksTo(16)));
    public static final DeferredHolder<EntityType<?>, EntityType<RottenEggEntity>> ROTTEN_EGG_ENTITY =
            ModRegistries.ENTITY_TYPES.register("rotten_egg", () -> EntityType.Builder.<RottenEggEntity>of(RottenEggEntity::new,
                            MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
                    .build("rotten_egg"));

    // --- Tags

    /** Eggs that go off (and that an Egg Basket keeps fresh): {@code #c:eggs}, less {@link #EGGS_NEVER_GO_OFF}. */
    public static final TagKey<Item> EGGS_GO_OFF = ItemTags.create(ReikosFarming.id("eggs_go_off"));
    /** Eggs that never go off even though they're in {@link #EGGS_GO_OFF}. */
    public static final TagKey<Item> EGGS_NEVER_GO_OFF = ItemTags.create(ReikosFarming.id("eggs_never_go_off"));
    /** What an Egg Basket holds: eggs. */
    public static final TagKey<Item> EGG_BASKET_EGGS = ItemTags.create(ReikosFarming.id("egg_basket_eggs"));
    /** Where hens and other birds lay, that an Egg Basket gathers eggs from in one go. */
    public static final TagKey<Block> EGG_NESTS = BlockTags.create(ReikosFarming.id("egg_nests"));
    /** Biomes where Willow Cuttings turn up in the grass: swamps and rivers. */
    public static final TagKey<Biome> WILD_WILLOW_BIOMES = TagKey.create(Registries.BIOME, ReikosFarming.id("wild_willow_biomes"));

    static {
        ModRegistries.LOOT_MODIFIERS.register("wild_willow", () -> WildWillowModifier.CODEC);
    }

    /** The willow, then the wicker, in the order they go in the creative tab. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(WILLOW_CUTTING, WILLOW_WITHY, WICKER_BASKET_ITEM,
            WICKER_HAMPER_ITEM, WICKER_CHAIR_ITEM, EGG_BASKET_ITEM, ROTTEN_EGG);

    private Basketry() {
    }

    private static BlockBehaviour.Properties wicker() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.TERRACOTTA_YELLOW)
                .strength(0.8F)
                .sound(SoundType.BAMBOO_WOOD)
                .noOcclusion()
                .ignitedByLava();
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Basketry::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(EggFreshness::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(EggFreshness::onContainerOpen);
        NeoForge.EVENT_BUS.addListener(EggBasketItem::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(Basketry::onWandererTrades);
    }

    /** Hoppers and pipes fill and empty baskets and hampers, and an Egg Basket's eggs (in from above and the sides, out below). */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, WICKER_BASKET_BLOCK_ENTITY.get(), (basket, side) -> new InvWrapper(basket));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, WICKER_HAMPER_BLOCK_ENTITY.get(), (hamper, side) -> new InvWrapper(hamper));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, EGG_BASKET_BLOCK_ENTITY.get(), EggBasketBlockEntity::getItemHandler);
    }

    /** Wandering traders sell Willow Cuttings, for worlds where the swamps and rivers are far off. */
    private static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add(new BasicItemListing(1, new ItemStack(WILLOW_CUTTING.get(), 2), 8, 1));
    }
}
