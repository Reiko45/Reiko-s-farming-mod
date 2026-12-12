package io.github.reiko45.reikosfarming.maple;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.cooking.DrinkItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Maple tapping: Tree Taps driven into living trees drip sap into a bucket hung under them, and a
 * Sap Boiler over a fire boils the sap down into Maple Syrup, and the syrup on into Maple Sugar.
 *
 * <p>Sap runs in oak, birch, dark oak and spruce trees ({@link #TAPPABLE_LOGS}), twice as fast in a
 * maple and in a cold biome. With HarvestCraft 2 Trees its maple trees (spruce trunks with a maple
 * syrup log in them) count as maples, and the boiler makes HarvestCraft's own Maple Syrup, so it goes
 * straight into its pancakes, waffles and candied bacon.
 */
public final class MapleTapping {
    // --- The tap and the sap

    public static final DeferredBlock<TreeTapBlock> TREE_TAP = ModRegistries.BLOCKS.register("tree_tap",
            () -> new TreeTapBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(0.5F)
                    .sound(SoundType.LANTERN)
                    .noOcclusion()
                    .randomTicks()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> TREE_TAP_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(TREE_TAP);

    /** A bucket of sap from a tap: watery and faintly sweet, for boiling down. */
    public static final DeferredItem<Item> SAP_BUCKET = ModRegistries.ITEMS.register("sap_bucket",
            () -> new Item(new Item.Properties().stacksTo(1).craftRemainder(Items.BUCKET)));

    // --- The boiler and what it makes

    public static final DeferredBlock<SapBoilerBlock> SAP_BOILER = ModRegistries.BLOCKS.register("sap_boiler",
            () -> new SapBoilerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .instrument(NoteBlockInstrument.IRON_XYLOPHONE)
                    .requiresCorrectToolForDrops()
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> SAP_BOILER_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(SAP_BOILER);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SapBoilerBlockEntity>> SAP_BOILER_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("sap_boiler",
                    () -> BlockEntityType.Builder.of(SapBoilerBlockEntity::new, SAP_BOILER.get()).build(null));

    /** Boiled down from sap: sweet, and a quick drink. In {@code c:crops/maple}, the tag HarvestCraft's recipes ask for it by. */
    public static final DeferredItem<DrinkItem> MAPLE_SYRUP = ModRegistries.ITEMS.register("maple_syrup",
            () -> new DrinkItem(new Item.Properties()
                    .food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.2F).build())));
    /** Syrup boiled until it crystallises. In {@code c:sugar}, so HarvestCraft's recipes take it, and it crafts into sugar. */
    public static final DeferredItem<Item> MAPLE_SUGAR = ModRegistries.ITEMS.register("maple_sugar",
            () -> new Item(new Item.Properties()
                    .food(new FoodProperties.Builder().nutrition(1).saturationModifier(0.1F).fast().build())));
    /** Hot syrup poured on snow: a chewy treat. */
    public static final DeferredItem<Item> MAPLE_TAFFY = ModRegistries.ITEMS.register("maple_taffy",
            () -> new Item(new Item.Properties()
                    .food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).fast().build())));

    /** The tap and the boiler, in the order they go in the creative tab. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(TREE_TAP_ITEM, SAP_BOILER_ITEM);
    /** The sap and what it boils into, at the end of the tab with the other food. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(SAP_BUCKET, MAPLE_SYRUP, MAPLE_SUGAR, MAPLE_TAFFY);

    // --- Tags

    /** Logs a Tree Tap can be driven into: oak, birch, dark oak and spruce. Sap only runs if the tree is alive. */
    public static final TagKey<Block> TAPPABLE_LOGS = BlockTags.create(ReikosFarming.id("tappable_logs"));
    /** Leaves that make a tree a maple, whose sap runs twice as fast. Biomes O' Plenty's maple leaves are in it. */
    public static final TagKey<Block> MAPLE_LEAVES = BlockTags.create(ReikosFarming.id("maple_leaves"));
    /** Blocks in a trunk that make it a maple: HarvestCraft 2's Maple Fruit Log. */
    public static final TagKey<Block> MAPLE_TRUNKS = BlockTags.create(ReikosFarming.id("maple_trunks"));
    /** What heats a Sap Boiler from right below it: a lit campfire, fire, magma or lava. */
    public static final TagKey<Block> BOILER_HEAT_SOURCES = BlockTags.create(ReikosFarming.id("sap_boiler_heat_sources"));
    /** Syrup a Sap Boiler boils on into Maple Sugar: this mod's and HarvestCraft's ({@code c:crops/maple}). */
    public static final TagKey<Item> MAPLE_SYRUPS = ItemTags.create(ReikosFarming.id("maple_syrups"));

    private MapleTapping() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(MapleTapping::registerCapabilities);
    }

    /** Hoppers hang empty buckets on taps and take the full ones; they fill boilers and take what they make. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlock(Capabilities.ItemHandler.BLOCK, (level, pos, state, blockEntity, side) -> new TreeTapBlock.BucketHandler(level, pos),
                TREE_TAP.get());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, SAP_BOILER_BLOCK_ENTITY.get(), (boiler, side) -> boiler.getItemHandler());
    }

    /**
     * What a Sap Boiler boils sap into: HarvestCraft 2's Maple Syrup when Trees is installed (and the
     * integration is on), so there's only one kind of syrup, otherwise this mod's.
     */
    public static Item syrup() {
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.TREES) && Config.HARVESTCRAFT_INTEGRATION.get()) {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.TREES, "maplesyrupitem"));
            if (item != Items.AIR) {
                return item;
            }
        }
        return MAPLE_SYRUP.get();
    }
}
