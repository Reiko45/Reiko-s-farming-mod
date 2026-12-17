package io.github.reiko45.reikosfarming.potato;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.core.component.DataComponentType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Potato varieties ({@link PotatoVariety}): russet, red and purple potatoes, grown like any potato, each the best for its own dishes
 * (see {@link PotatoDishes}); and chitting seed potatoes on a {@link ChittingTrayBlock Chitting Tray} for a head start.
 *
 * <ul>
 *   <li>Lifting ripe potatoes now and then turns up a russet, red or purple one among them ({@code potatoVarietyChance}), and
 *       wandering traders sell them, four to an emerald.</li>
 *   <li>A Chitting Tray holds six potatoes (any potato, plain ones too) in its cups. Somewhere bright (light
 *       {@code chittingLight} or more) and not out in the snow, each sprouts in {@code chittingTime} ticks into a chitted seed
 *       potato, which comes up {@code chittedHeadStart} steps grown when it's planted.</li>
 * </ul>
 */
public final class Potatoes {
    public static final DeferredBlock<PotatoCropBlock> RUSSET_POTATO_CROP = cropBlock(PotatoVariety.RUSSET);
    public static final DeferredBlock<PotatoCropBlock> RED_POTATO_CROP = cropBlock(PotatoVariety.RED);
    public static final DeferredBlock<PotatoCropBlock> PURPLE_POTATO_CROP = cropBlock(PotatoVariety.PURPLE);

    /** Eaten raw, a potato is a potato: the same little food as vanilla's. */
    private static final FoodProperties RAW_POTATO = new FoodProperties.Builder().nutrition(1).saturationModifier(0.3F).build();

    public static final DeferredItem<VarietyPotatoItem> RUSSET_POTATO = potato(PotatoVariety.RUSSET, RUSSET_POTATO_CROP);
    public static final DeferredItem<VarietyPotatoItem> RED_POTATO = potato(PotatoVariety.RED, RED_POTATO_CROP);
    public static final DeferredItem<VarietyPotatoItem> PURPLE_POTATO = potato(PotatoVariety.PURPLE, PURPLE_POTATO_CROP);

    /** A plain potato, chitted: it plants vanilla's potatoes. */
    public static final DeferredItem<ChittedPotatoItem> CHITTED_POTATO = ModRegistries.ITEMS.register("chitted_potato",
            () -> new ChittedPotatoItem(Blocks.POTATOES, new Item.Properties()));
    public static final DeferredItem<ChittedPotatoItem> CHITTED_RUSSET_POTATO = chitted(PotatoVariety.RUSSET, RUSSET_POTATO_CROP);
    public static final DeferredItem<ChittedPotatoItem> CHITTED_RED_POTATO = chitted(PotatoVariety.RED, RED_POTATO_CROP);
    public static final DeferredItem<ChittedPotatoItem> CHITTED_PURPLE_POTATO = chitted(PotatoVariety.PURPLE, PURPLE_POTATO_CROP);

    public static final DeferredBlock<ChittingTrayBlock> CHITTING_TRAY = ModRegistries.BLOCKS.register("chitting_tray",
            () -> new ChittingTrayBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.6F).sound(SoundType.WOOD)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> CHITTING_TRAY_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(CHITTING_TRAY);
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ChittingTrayBlockEntity>> CHITTING_TRAY_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("chitting_tray",
                    () -> BlockEntityType.Builder.of(ChittingTrayBlockEntity::new, CHITTING_TRAY.get()).build(null));

    /** Which potato a baked potato was baked from, when it was a russet, red or purple one. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<PotatoVariety>> VARIETY =
            ModRegistries.DATA_COMPONENTS.registerComponentType("potato_variety",
                    builder -> builder.persistent(PotatoVariety.CODEC).networkSynchronized(PotatoVariety.STREAM_CODEC));

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<PotatoVarietyModifier>> POTATO_VARIETIES =
            ModRegistries.LOOT_MODIFIERS.register("potato_varieties", () -> PotatoVarietyModifier.CODEC);

    /** What sprouts on a Chitting Tray: plain potatoes and the three varieties. */
    public static final TagKey<Item> CHITTABLE = ItemTags.create(ReikosFarming.id("chittable_potatoes"));

    /** The potatoes, the chitted potatoes, and the Chitting Tray, in that order, for the creative tab. */
    public static final List<DeferredItem<? extends Item>> POTATOES = List.of(RUSSET_POTATO, RED_POTATO, PURPLE_POTATO);
    public static final List<DeferredItem<? extends Item>> CHITTED = List.of(CHITTED_POTATO, CHITTED_RUSSET_POTATO, CHITTED_RED_POTATO,
            CHITTED_PURPLE_POTATO);

    /** Potatoes a wandering trader sells for an emerald. */
    public static final int TRADER_COUNT = 4;

    private Potatoes() {
    }

    private static DeferredBlock<PotatoCropBlock> cropBlock(PotatoVariety variety) {
        return ModRegistries.BLOCKS.register(variety.getSerializedName() + "_potato_crop",
                () -> new PotatoCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.POTATOES), variety));
    }

    private static DeferredItem<VarietyPotatoItem> potato(PotatoVariety variety, DeferredBlock<PotatoCropBlock> crop) {
        return ModRegistries.ITEMS.register(variety.getSerializedName() + "_potato",
                () -> new VarietyPotatoItem(crop.get(), new Item.Properties().food(RAW_POTATO)));
    }

    private static DeferredItem<ChittedPotatoItem> chitted(PotatoVariety variety, DeferredBlock<PotatoCropBlock> crop) {
        return ModRegistries.ITEMS.register("chitted_" + variety.getSerializedName() + "_potato",
                () -> new ChittedPotatoItem(crop.get(), new Item.Properties()));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        PotatoDishes.bootstrap();
        modEventBus.addListener(Potatoes::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(Potatoes::onWandererTrades);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CHITTING_TRAY_BLOCK_ENTITY.get(), (tray, side) -> tray.getItemHandler());
    }

    public static PotatoCropBlock crop(PotatoVariety variety) {
        return switch (variety) {
            case RUSSET -> RUSSET_POTATO_CROP.get();
            case RED -> RED_POTATO_CROP.get();
            case PURPLE -> PURPLE_POTATO_CROP.get();
        };
    }

    public static Item potato(PotatoVariety variety) {
        return switch (variety) {
            case RUSSET -> RUSSET_POTATO.get();
            case RED -> RED_POTATO.get();
            case PURPLE -> PURPLE_POTATO.get();
        };
    }

    public static Item chitted(PotatoVariety variety) {
        return switch (variety) {
            case RUSSET -> CHITTED_RUSSET_POTATO.get();
            case RED -> CHITTED_RED_POTATO.get();
            case PURPLE -> CHITTED_PURPLE_POTATO.get();
        };
    }

    /** What {@code stack} sprouts into on a Chitting Tray (one of it), or empty if it doesn't. */
    public static ItemStack chittedForm(ItemStack stack) {
        if (stack.isEmpty() || !stack.is(CHITTABLE)) {
            return ItemStack.EMPTY;
        }
        if (stack.is(Items.POTATO)) {
            return new ItemStack(CHITTED_POTATO.get());
        }
        PotatoVariety variety = PotatoVariety.of(stack);
        return variety == null || stack.is(variety.chitted()) ? ItemStack.EMPTY : new ItemStack(variety.chitted());
    }

    // --- Config

    public static double varietyChance() {
        return Config.SPEC.isLoaded() ? Config.POTATO_VARIETY_CHANCE.get() : Config.POTATO_VARIETY_CHANCE.getDefault();
    }

    public static int chittingTime() {
        return Config.SPEC.isLoaded() ? Config.CHITTING_TIME.get() : Config.CHITTING_TIME.getDefault();
    }

    public static int chittingLight() {
        return Config.SPEC.isLoaded() ? Config.CHITTING_LIGHT.get() : Config.CHITTING_LIGHT.getDefault();
    }

    public static int headStart() {
        return Config.SPEC.isLoaded() ? Config.CHITTED_HEAD_START.get() : Config.CHITTED_HEAD_START.getDefault();
    }

    // --- From traders

    /** Wandering traders sell four of one potato variety for an emerald. */
    private static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add((trader, random) -> {
            PotatoVariety variety = PotatoVariety.values()[random.nextInt(PotatoVariety.values().length)];
            return new MerchantOffer(new ItemCost(Items.EMERALD, 1), new ItemStack(variety.potato(), TRADER_COUNT), 8, 1, 0.05F);
        });
    }
}
