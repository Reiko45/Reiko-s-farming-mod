package io.github.reiko45.reikosfarming.harvestdecor;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.fruit.TrellisSeedsItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HayBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Harvest decorations for autumn.
 *
 * <ul>
 *   <li>A {@link CarvingKnifeItem Carving Knife} carves a face of your own in a pumpkin, a square at a time, in a carving screen
 *       (or starts from a ready-made {@link PumpkinFace}). The {@link CarvedPumpkinBlock Carved Pumpkin} lights with a torch or a
 *       soul torch, and can be worn.</li>
 *   <li>Ornamental gourds ({@link GourdKind}) grow on a Trellis from Gourd Seeds, like melons, and set out in little piles.</li>
 *   <li>Ripe corn gives Corn Stalks now and then ({@link CornStalksModifier}); six tie into a two-block {@link CornShockBlock Corn
 *       Shock}.</li>
 *   <li>Straw Bales, sheaves of grain stalks tied with twine: golden blocks to sit pumpkins on, as soft to land on as hay.</li>
 * </ul>
 */
public final class HarvestDecor {
    // --- Pumpkin carving

    /** The face carved in a Carved Pumpkin item. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Carving>> CARVING =
            ModRegistries.DATA_COMPONENTS.registerComponentType("carving",
                    builder -> builder.persistent(Carving.CODEC).networkSynchronized(Carving.STREAM_CODEC.cast()));

    public static final DeferredBlock<CarvedPumpkinBlock> CARVED_PUMPKIN = ModRegistries.BLOCKS.register("carved_pumpkin",
            () -> new CarvedPumpkinBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CARVED_PUMPKIN)
                    .lightLevel(state -> state.getValue(CarvedPumpkinBlock.LIGHT).lightLevel())));
    public static final DeferredItem<CarvedPumpkinItem> CARVED_PUMPKIN_ITEM = ModRegistries.ITEMS.register("carved_pumpkin",
            () -> new CarvedPumpkinItem(CARVED_PUMPKIN.get(), new Item.Properties()));

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CarvedPumpkinBlockEntity>> CARVED_PUMPKIN_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("carved_pumpkin",
                    () -> BlockEntityType.Builder.of(CarvedPumpkinBlockEntity::new, CARVED_PUMPKIN.get()).build(null));

    public static final DeferredItem<CarvingKnifeItem> CARVING_KNIFE = ModRegistries.ITEMS.register("carving_knife",
            () -> new CarvingKnifeItem(new Item.Properties().durability(128)));

    // --- Gourds

    public static final Map<GourdKind, DeferredBlock<GourdBlock>> GOURDS;
    public static final Map<GourdKind, DeferredItem<BlockItem>> GOURD_ITEMS;

    static {
        Map<GourdKind, DeferredBlock<GourdBlock>> blocks = new EnumMap<>(GourdKind.class);
        Map<GourdKind, DeferredItem<BlockItem>> items = new EnumMap<>(GourdKind.class);
        for (GourdKind kind : GourdKind.values()) {
            DeferredBlock<GourdBlock> block = ModRegistries.BLOCKS.register(kind.blockName(),
                    () -> new GourdBlock(kind, BlockBehaviour.Properties.of()
                            .mapColor(kind == GourdKind.MINI_PUMPKIN || kind == GourdKind.TURBAN ? MapColor.COLOR_ORANGE
                                    : kind == GourdKind.PATTYPAN ? MapColor.QUARTZ
                                    : kind == GourdKind.BOTTLE ? MapColor.SAND : MapColor.COLOR_GREEN)
                            .strength(0.5F)
                            .sound(SoundType.WOOD)
                            .noOcclusion()
                            .pushReaction(PushReaction.DESTROY)));
            blocks.put(kind, block);
            items.put(kind, ModRegistries.ITEMS.registerSimpleBlockItem(block));
        }
        GOURDS = Collections.unmodifiableMap(blocks);
        GOURD_ITEMS = Collections.unmodifiableMap(items);
    }

    /** Seeds of ornamental gourds: planted on a Trellis, they grow a vine that bears gourds of every kind. */
    public static final DeferredItem<Item> GOURD_SEEDS = ModRegistries.ITEMS.register("gourd_seeds",
            () -> new TrellisSeedsItem(new Item.Properties()));

    // --- Corn shocks and straw bales

    /** A bundle of dried corn stalks, from ripe corn. */
    public static final DeferredItem<Item> CORN_STALKS = ModRegistries.ITEMS.registerSimpleItem("corn_stalks");

    public static final DeferredBlock<CornShockBlock> CORN_SHOCK = ModRegistries.BLOCKS.register("corn_shock",
            () -> new CornShockBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SAND)
                    .strength(0.5F)
                    .sound(SoundType.GRASS)
                    .noOcclusion()
                    .ignitedByLava()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<DoubleHighBlockItem> CORN_SHOCK_ITEM = ModRegistries.ITEMS.register("corn_shock",
            () -> new DoubleHighBlockItem(CORN_SHOCK.get(), new Item.Properties()));

    public static final DeferredBlock<HayBlock> STRAW_BALE = ModRegistries.BLOCKS.register("straw_bale",
            () -> new HayBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SAND)
                    .instrument(NoteBlockInstrument.BANJO)
                    .strength(0.5F)
                    .sound(SoundType.GRASS)
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> STRAW_BALE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(STRAW_BALE);

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<CornStalksModifier>> CORN_STALKS_MODIFIER =
            ModRegistries.LOOT_MODIFIERS.register("corn_stalks", () -> CornStalksModifier.CODEC);

    // --- Tags

    /** Ornamental gourds, every kind. */
    public static final TagKey<Item> GOURD_ITEMS_TAG = ItemTags.create(ReikosFarming.id("gourds"));
    /** What plants a gourd vine on a Trellis. */
    public static final TagKey<Item> PLANTS_GOURDS = ItemTags.create(ReikosFarming.id("plants_gourds"));
    /** Grain whose stalks tie into a Straw Bale: wheat, and any mod's rye, barley, oats, spelt or rice. */
    public static final TagKey<Item> STRAW_GRAINS = ItemTags.create(ReikosFarming.id("straw_grains"));
    /** Ripe corn plants that give Corn Stalks: this mod's corn, and HarvestCraft's. */
    public static final TagKey<Block> CORN_STALK_CROPS = BlockTags.create(ReikosFarming.id("corn_stalk_crops"));

    /** Price of four Gourd Seeds from a wandering trader, in emeralds. */
    private static final int SEED_PRICE = 2;

    private HarvestDecor() {
    }

    /** Every gourd item, in {@link GourdKind} order. */
    public static List<DeferredItem<BlockItem>> gourdItems() {
        List<DeferredItem<BlockItem>> items = new ArrayList<>();
        for (GourdKind kind : GourdKind.values()) {
            items.add(GOURD_ITEMS.get(kind));
        }
        return items;
    }

    /** The knife and the decorations, in the creative tab right after the scarecrows' outfits. */
    public static List<DeferredItem<? extends Item>> tabItems() {
        List<DeferredItem<? extends Item>> items = new ArrayList<>(List.of(CARVING_KNIFE, CARVED_PUMPKIN_ITEM, GOURD_SEEDS));
        items.addAll(gourdItems());
        items.addAll(List.of(CORN_STALKS, CORN_SHOCK_ITEM, STRAW_BALE_ITEM));
        return items;
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(PumpkinCarving::register);
        NeoForge.EVENT_BUS.addListener(HarvestDecor::onWandererTrades);
    }

    /** Wandering traders sell Gourd Seeds. */
    private static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add(new BasicItemListing(SEED_PRICE, new ItemStack(GOURD_SEEDS.get(), 4), 8, 1));
    }
}
