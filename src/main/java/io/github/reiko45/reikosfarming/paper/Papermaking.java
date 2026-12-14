package io.github.reiko45.reikosfarming.paper;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.storage.BulkContents;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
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
 * Hemp and papermaking.
 *
 * <ul>
 *   <li>Hemp is a tall fiber crop grown from Hemp Seeds on farmland, like wheat. The seeds turn up in the grass of plains,
 *       meadows and taigas ({@link WildHempModifier}), and wandering traders sell a packet of them. HarvestCraft 2 has no
 *       hemp, so it's always this mod's.</li>
 *   <li>Hemp stalks are fiber ({@code c:fiber/hemp}): they twist into Rope and spin into string like flax, and three weave on
 *       the Weaving Loom into Canvas, a heavy cloth for anything that takes cloth. They're a paper plant
 *       ({@code c:paper_plants/hemp}) too, so HarvestCraft's own paper recipe takes them. Hemp Seeds feed chickens and parrots
 *       and press into cooking oil with the other small seeds.</li>
 *   <li>The Paper Press ({@link PaperPressBlock}) beats hemp, sugar cane, bamboo or any paper plant with water into pulp and
 *       presses it in the frame that's fitted: sheets of Paper, a {@link SeedPacketItem Seed Packet} sealed round the seeds in
 *       it, or gummed {@link LabelBlock Labels} to stick on chests, barrels and crates.</li>
 * </ul>
 */
public final class Papermaking {
    /** Emeralds a wandering trader asks for a packet of Hemp Seeds. */
    public static final int TRADER_PRICE = 2;
    /** Seeds in the packet a wandering trader sells. */
    public static final int TRADER_SEEDS = 8;

    // --- Hemp

    public static final DeferredBlock<HempCropBlock> HEMP_CROP = ModRegistries.BLOCKS.register("hemp_crop",
            () -> new HempCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT)));
    public static final DeferredItem<ItemNameBlockItem> HEMP_SEEDS = ModRegistries.ITEMS.register("hemp_seeds",
            () -> new ItemNameBlockItem(HEMP_CROP.get(), new Item.Properties()));
    /** Hemp stalks: long, tough fiber, for rope, canvas and paper. */
    public static final DeferredItem<Item> HEMP = ModRegistries.ITEMS.registerSimpleItem("hemp");
    /** Heavy cloth woven from hemp. */
    public static final DeferredItem<Item> CANVAS = ModRegistries.ITEMS.registerSimpleItem("canvas");

    // --- The Paper Press

    public static final DeferredBlock<PaperPressBlock> PAPER_PRESS = ModRegistries.BLOCKS.register("paper_press",
            () -> new PaperPressBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> PAPER_PRESS_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(PAPER_PRESS);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PaperPressBlockEntity>> PAPER_PRESS_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("paper_press",
                    () -> BlockEntityType.Builder.of(PaperPressBlockEntity::new, PAPER_PRESS.get()).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<PaperPressingRecipe>> PAPER_PRESSING_TYPE =
            ModRegistries.RECIPE_TYPES.register("paper_pressing", () -> RecipeType.simple(ReikosFarming.id("paper_pressing")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<PaperPressingRecipe>> PAPER_PRESSING_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("paper_pressing", PaperPressingRecipe.Serializer::new);

    // --- What it presses

    /** A paper packet sealed round a handful of seeds of one kind. */
    public static final DeferredItem<SeedPacketItem> SEED_PACKET = ModRegistries.ITEMS.register("seed_packet",
            () -> new SeedPacketItem(new Item.Properties()));

    public static final DeferredBlock<LabelBlock> LABEL = ModRegistries.BLOCKS.register("label",
            () -> new LabelBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SNOW)
                    .strength(0.1F)
                    .sound(SoundType.WOOL)
                    .noCollission()
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> LABEL_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(LABEL);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LabelBlockEntity>> LABEL_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("label",
                    () -> BlockEntityType.Builder.of(LabelBlockEntity::new, LABEL.get()).build(null));

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<WildHempModifier>> WILD_HEMP_MODIFIER =
            ModRegistries.LOOT_MODIFIERS.register("wild_hemp", () -> WildHempModifier.CODEC);

    // --- Tags

    /** {@code c:crops/hemp}: hemp stalks, so the Seed Maker and the Almanac pair them with their seeds. */
    public static final TagKey<Item> CROPS_HEMP = common("crops/hemp");
    /** {@code c:seeds/hemp}. */
    public static final TagKey<Item> SEEDS_HEMP = common("seeds/hemp");
    /** {@code c:fiber/hemp}, HarvestCraft's kind of tag for one fiber: rope and string take any {@code c:fiber}. */
    public static final TagKey<Item> FIBER_HEMP = common("fiber/hemp");
    /** HarvestCraft's paper plants: papyrus, rice, kelp, mulberry and the like. Two make two paper by its recipe. */
    public static final TagKey<Item> PAPER_PLANTS = common("paper_plants");
    /** {@code c:paper_plants/hemp}. */
    public static final TagKey<Item> PAPER_PLANTS_HEMP = common("paper_plants/hemp");

    /** Biomes where grass sometimes drops Hemp Seeds: plains, meadows and taigas. */
    public static final TagKey<Biome> WILD_HEMP_BIOMES = TagKey.create(Registries.BIOME, ReikosFarming.id("wild_hemp_biomes"));

    // --- The creative tab

    /** Hemp Seeds and hemp, at the end with the other crops. */
    public static final List<DeferredItem<? extends Item>> CROPS = List.of(HEMP_SEEDS, HEMP);
    /** The press, after the Chocolate Grinder: the last of the machines a windmill turns. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(PAPER_PRESS_ITEM);

    private Papermaking() {
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Papermaking::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(Papermaking::onWandererTrades);
    }

    /** Hoppers fill the press with pulp and seeds and take out what it presses; pipes and buckets fill its vat with water. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, PAPER_PRESS_BLOCK_ENTITY.get(), (press, side) -> press.getItemHandler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, PAPER_PRESS_BLOCK_ENTITY.get(), (press, side) -> press.getFluidHandler());
    }

    /** A packet of {@link #TRADER_SEEDS} Hemp Seeds, as a wandering trader sells it. */
    public static ItemStack traderPacket() {
        return SeedPacketItem.packet(BulkContents.of(HEMP_SEEDS.get(), TRADER_SEEDS), 1);
    }

    /** Wandering traders sell a packet of Hemp Seeds, to start a field. */
    private static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add((trader, random) ->
                new MerchantOffer(new ItemCost(Items.EMERALD, TRADER_PRICE), traderPacket(), 6, 1, 0.05F));
    }
}
