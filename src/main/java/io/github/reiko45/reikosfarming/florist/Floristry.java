package io.github.reiko45.reikosfarming.florist;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * Flower farming: cut flowers, the Florist's Bench, and pressed flowers.
 *
 * <ul>
 *   <li>Six {@link CutFlowerKind cut flowers} (dahlias, marigolds, lilies, carnations, delphiniums and sweet peas) grow on
 *       farmland from seeds, bulbs or tubers, which picking a wild flower of the same colour now and then gives
 *       ({@link WildCutFlowerSeedsModifier}) and wandering traders sell. Shears cut a plant in bloom for three blooms and leave
 *       it to bud again.</li>
 *   <li>On the {@link FloristBenchBlock Florist's Bench} three to six flowers (any flowers, the wild ones too) are tied with
 *       paper or string into a {@link BouquetItem Bouquet}, or four to six bound onto vines or leaves into a
 *       {@link WreathBlock Wreath} to hang on a wall. A bouquet stands in a {@link FlowerVaseBlock Flower Vase}, or makes a
 *       villager's day: they trade with you more cheaply for a while.</li>
 *   <li>A {@link FlowerPressBlock Flower Press} flattens flowers into {@link PressedFlowerItem Pressed Flowers}, kept under glass
 *       in a {@link FlowerFrameBlock Flower Frame}, up to three to a frame.</li>
 * </ul>
 */
public final class Floristry {
    /** Emeralds a wandering trader asks for four seeds, bulbs or tubers. */
    public static final int TRADER_PRICE = 1;
    /** The colour of a flower with no {@code reikosfarming:flower_color}: a soft pink. */
    public static final int DEFAULT_COLOR = 0xE8A0C0;

    /** One cut flower: its plant, what it's grown from, and its bloom. */
    public record CutFlower(CutFlowerKind kind, DeferredBlock<CutFlowerCropBlock> crop, DeferredItem<ItemNameBlockItem> seeds,
            DeferredItem<Item> bloom) {
    }

    public static final CutFlower DAHLIA = cutFlower(CutFlowerKind.DAHLIA);
    public static final CutFlower MARIGOLD = cutFlower(CutFlowerKind.MARIGOLD);
    public static final CutFlower LILY = cutFlower(CutFlowerKind.LILY);
    public static final CutFlower CARNATION = cutFlower(CutFlowerKind.CARNATION);
    public static final CutFlower DELPHINIUM = cutFlower(CutFlowerKind.DELPHINIUM);
    public static final CutFlower SWEET_PEA = cutFlower(CutFlowerKind.SWEET_PEA);
    /** The cut flowers, in the order of {@link CutFlowerKind}. */
    public static final List<CutFlower> CUT_FLOWERS = List.of(DAHLIA, MARIGOLD, LILY, CARNATION, DELPHINIUM, SWEET_PEA);

    // --- Components

    /** The flowers in a bouquet or a wreath. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Arrangement>> ARRANGEMENT =
            ModRegistries.DATA_COMPONENTS.registerComponentType("arrangement",
                    builder -> builder.persistent(Arrangement.CODEC).networkSynchronized(Arrangement.STREAM_CODEC));
    /** The flower a Pressed Flower was pressed from. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Item>> PRESSED_FLOWER =
            ModRegistries.DATA_COMPONENTS.registerComponentType("pressed_flower",
                    builder -> builder.persistent(BuiltInRegistries.ITEM.byNameCodec())
                            .networkSynchronized(ByteBufCodecs.registry(Registries.ITEM)));

    // --- The Florist's Bench and what it makes

    public static final DeferredBlock<FloristBenchBlock> FLORIST_BENCH = ModRegistries.BLOCKS.register("florist_bench",
            () -> new FloristBenchBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> FLORIST_BENCH_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(FLORIST_BENCH);

    /** A bouquet, wrapped in paper. A default of dahlias, lilies and delphiniums, for the creative tab. */
    public static final DeferredItem<BouquetItem> BOUQUET = ModRegistries.ITEMS.register("bouquet",
            () -> new BouquetItem(new Item.Properties().stacksTo(1)
                    .component(ARRANGEMENT.get(), example(CutFlowerKind.DAHLIA, CutFlowerKind.LILY, CutFlowerKind.DELPHINIUM))));

    public static final DeferredBlock<WreathBlock> WREATH = ModRegistries.BLOCKS.register("wreath",
            () -> new WreathBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PLANT)
                    .strength(0.2F)
                    .sound(SoundType.AZALEA_LEAVES)
                    .noCollission()
                    .noOcclusion()
                    .ignitedByLava()
                    .pushReaction(PushReaction.DESTROY)));
    /** A wreath, hung on a wall. A default of marigolds, carnations and sweet peas, for the creative tab. */
    public static final DeferredItem<WreathItem> WREATH_ITEM = ModRegistries.ITEMS.register("wreath",
            () -> new WreathItem(WREATH.get(), new Item.Properties().stacksTo(16)
                    .component(ARRANGEMENT.get(), example(CutFlowerKind.MARIGOLD, CutFlowerKind.CARNATION, CutFlowerKind.SWEET_PEA))));

    public static final DeferredBlock<FlowerVaseBlock> FLOWER_VASE = ModRegistries.BLOCKS.register("flower_vase",
            () -> new FlowerVaseBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_ORANGE)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .strength(0.6F)
                    .sound(SoundType.DECORATED_POT)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> FLOWER_VASE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(FLOWER_VASE);

    // --- Pressed flowers

    public static final DeferredBlock<FlowerPressBlock> FLOWER_PRESS = ModRegistries.BLOCKS.register("flower_press",
            () -> new FlowerPressBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> FLOWER_PRESS_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(FLOWER_PRESS);

    /** A flower pressed flat and dry. A pressed cornflower by default. */
    public static final DeferredItem<PressedFlowerItem> PRESSED_FLOWER_ITEM = ModRegistries.ITEMS.register("pressed_flower",
            () -> new PressedFlowerItem(new Item.Properties().component(PRESSED_FLOWER.get(), Items.CORNFLOWER)));

    public static final DeferredBlock<FlowerFrameBlock> FLOWER_FRAME = ModRegistries.BLOCKS.register("flower_frame",
            () -> new FlowerFrameBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(0.5F)
                    .sound(SoundType.WOOD)
                    .noCollission()
                    .noOcclusion()
                    .ignitedByLava()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> FLOWER_FRAME_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(FLOWER_FRAME);

    // --- Block entities

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FloristBenchBlockEntity>> FLORIST_BENCH_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("florist_bench",
                    () -> BlockEntityType.Builder.of(FloristBenchBlockEntity::new, FLORIST_BENCH.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WreathBlockEntity>> WREATH_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("wreath",
                    () -> BlockEntityType.Builder.of(WreathBlockEntity::new, WREATH.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FlowerVaseBlockEntity>> FLOWER_VASE_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("flower_vase",
                    () -> BlockEntityType.Builder.of(FlowerVaseBlockEntity::new, FLOWER_VASE.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FlowerPressBlockEntity>> FLOWER_PRESS_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("flower_press",
                    () -> BlockEntityType.Builder.of(FlowerPressBlockEntity::new, FLOWER_PRESS.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FlowerFrameBlockEntity>> FLOWER_FRAME_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("flower_frame",
                    () -> BlockEntityType.Builder.of(FlowerFrameBlockEntity::new, FLOWER_FRAME.get()).build(null));

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<WildCutFlowerSeedsModifier>> WILD_SEEDS_MODIFIER =
            ModRegistries.LOOT_MODIFIERS.register("wild_cut_flower_seeds", () -> WildCutFlowerSeedsModifier.CODEC);

    // --- Colours

    /** A flower's colour in a bouquet or a wreath: {@code {"color": "#C4233A"}}. */
    public record FlowerColor(int rgb) {
        private static final Codec<Integer> HEX = Codec.STRING.comapFlatMap(FlowerColor::parse, rgb -> String.format("#%06X", rgb));
        public static final Codec<FlowerColor> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                HEX.fieldOf("color").forGetter(FlowerColor::rgb)
        ).apply(instance, FlowerColor::new));

        private static DataResult<Integer> parse(String hex) {
            try {
                return DataResult.success(Integer.parseInt(hex.startsWith("#") ? hex.substring(1) : hex, 16) & 0xFFFFFF);
            } catch (NumberFormatException e) {
                return DataResult.error(() -> "Not a colour: " + hex);
            }
        }
    }

    /**
     * The colour each flower brings to a bouquet or a wreath: data map {@code reikosfarming:flower_color}, in
     * {@code data/<namespace>/data_maps/item/flower_color.json}. The mod gives every vanilla flower, its wildflowers and its cut
     * flowers one. Any other flower is {@link #DEFAULT_COLOR}.
     */
    public static final DataMapType<Item, FlowerColor> FLOWER_COLOR = DataMapType.builder(ReikosFarming.id("flower_color"),
            Registries.ITEM, FlowerColor.CODEC).synced(FlowerColor.CODEC, false).build();

    // --- Tags

    /** What can go on a Florist's Bench: the cut flowers, every small and tall flower, and pink petals. */
    public static final TagKey<Item> FLORIST_FLOWERS = ItemTags.create(ReikosFarming.id("florist_flowers"));
    /** The six cut flowers' blooms. */
    public static final TagKey<Item> CUT_FLOWERS_TAG = ItemTags.create(ReikosFarming.id("cut_flowers"));
    /** What ties flowers into a bouquet: paper or string. */
    public static final TagKey<Item> BOUQUET_WRAPS = ItemTags.create(ReikosFarming.id("bouquet_wraps"));
    /** What flowers are bound onto for a wreath: vines or leaves. */
    public static final TagKey<Item> WREATH_BASES = ItemTags.create(ReikosFarming.id("wreath_bases"));

    /** The bench, vase, press and frame, in the creative tab right after the Sewing Table. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(FLORIST_BENCH_ITEM, FLOWER_VASE_ITEM, FLOWER_PRESS_ITEM,
            FLOWER_FRAME_ITEM);
    /** The seeds and blooms, at the end of the creative tab with the other crops. */
    public static final List<DeferredItem<? extends Item>> CROPS;
    /** What the bench and the press make, right after the blooms. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(BOUQUET, WREATH_ITEM, PRESSED_FLOWER_ITEM);

    static {
        List<DeferredItem<? extends Item>> crops = new ArrayList<>();
        for (CutFlower flower : CUT_FLOWERS) {
            crops.add(flower.seeds());
            crops.add(flower.bloom());
        }
        CROPS = List.copyOf(crops);
    }

    private Floristry() {
    }

    private static CutFlower cutFlower(CutFlowerKind kind) {
        String name = kind.getSerializedName();
        DeferredItem<ItemNameBlockItem>[] seeds = new DeferredItem[1];
        DeferredItem<Item>[] bloom = new DeferredItem[1];
        DeferredBlock<CutFlowerCropBlock> crop = ModRegistries.BLOCKS.register(name + "_crop",
                () -> new CutFlowerCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT), kind, () -> seeds[0].get(), () -> bloom[0].get()));
        seeds[0] = ModRegistries.ITEMS.register(kind.seedName(), () -> new ItemNameBlockItem(crop.get(), new Item.Properties()));
        bloom[0] = ModRegistries.ITEMS.register(name, () -> new Item(new Item.Properties()));
        return new CutFlower(kind, crop, seeds[0], bloom[0]);
    }

    /** An arrangement of two of each of {@code kinds}, for an item's default. */
    private static Arrangement example(CutFlowerKind... kinds) {
        List<Item> flowers = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            for (CutFlowerKind kind : kinds) {
                flowers.add(of(kind).bloom().get());
            }
        }
        return new Arrangement(flowers);
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((RegisterDataMapTypesEvent event) -> event.register(FLOWER_COLOR));
        NeoForge.EVENT_BUS.addListener(Bouquets::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(Floristry::onWandererTrades);
    }

    public static CutFlower of(CutFlowerKind kind) {
        return CUT_FLOWERS.get(kind.ordinal());
    }

    /** The crop blocks, in the order of {@link CutFlowerKind}. */
    public static List<CutFlowerCropBlock> cropBlocks() {
        return CUT_FLOWERS.stream().map(flower -> (CutFlowerCropBlock) flower.crop().get()).toList();
    }

    /** {@code flower}'s colour in a bouquet or a wreath, as 0xRRGGBB. */
    public static int colorOf(Item flower) {
        FlowerColor color = flower.builtInRegistryHolder().getData(FLOWER_COLOR);
        return color != null ? color.rgb() : DEFAULT_COLOR;
    }

    /** Whether {@code stack} can be laid on a Florist's Bench. */
    public static boolean isFloristFlower(ItemStack stack) {
        return !stack.isEmpty() && stack.is(FLORIST_FLOWERS);
    }

    /** Wandering traders sell four seeds, a bulb or a tuber of one of the cut flowers. */
    private static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add((trader, random) -> {
            CutFlower flower = CUT_FLOWERS.get(random.nextInt(CUT_FLOWERS.size()));
            return new MerchantOffer(new ItemCost(Items.EMERALD, TRADER_PRICE), new ItemStack(flower.seeds().get(), 4), 8, 1, 0.05F);
        });
    }
}
