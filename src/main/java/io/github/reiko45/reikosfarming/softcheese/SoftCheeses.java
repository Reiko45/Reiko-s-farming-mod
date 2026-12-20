package io.github.reiko45.reikosfarming.softcheese;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Blue and soft cheeses: Brie, Camembert and Blue Cheese, ripened by molds you grow.
 *
 * <ul>
 *   <li>Curds set in a Cheese Kettle are ladled out with a bowl as Cheese Curds (instead of being stretched into
 *       mozzarella).</li>
 *   <li>Molds grow on bread in a Mold Jar somewhere dark ({@link MoldJarBlockEntity}): Blue Mold on its own, White Mold with a
 *       little White Mold (bought from a farmer or a wandering trader) or a wedge of Brie or Camembert in with it.</li>
 *   <li>Two Cheese Curds and a mold make a fresh cheese: White Mold laid between the curds side by side makes a wide, flat Fresh
 *       Brie, stacked one above the other a small, deep Fresh Camembert; Blue Mold makes a Fresh Blue Cheese.</li>
 *   <li>Fresh cheeses ripen in the dark ({@link SoftCheeseBlock}); a blue one has to be pierced with a Cheese Iron partway for
 *       the blue to spread. Ripe, they're cut into wedges ({@link RipeSoftCheeseBlock}). A whole Camembert bakes in a furnace,
 *       smoker or over a campfire into a gooey Baked Camembert, and wedges of all three make a Cheese Board with bread.</li>
 *   <li>Sheep's Milk Curds (from a kettle of sheep milk, see {@link io.github.reiko45.reikosfarming.dairysheep.DairySheep}) and
 *       Blue Mold make a Fresh Roquefort, which ripens only in a cave: on natural stone, somewhere dark.</li>
 * </ul>
 */
public final class SoftCheeses {
    /** What White Mold costs from a wandering trader; an apprentice farmer asks one more. */
    public static final int WHITE_MOLD_PRICE = 3;

    // --- Curds and molds

    /** Fresh curds ladled from a Cheese Kettle: squeaky, mild and eaten from the bowl, or made into soft cheeses. */
    public static final DeferredItem<Item> CHEESE_CURDS = ModRegistries.ITEMS.register("cheese_curds",
            () -> new Item(new Item.Properties().stacksTo(16).craftRemainder(Items.BOWL)
                    .food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.4F).usingConvertsTo(Items.BOWL).build())));
    /** The downy white mold that grows the rind of a Brie or Camembert. */
    public static final DeferredItem<Item> WHITE_MOLD = ModRegistries.ITEMS.registerSimpleItem("white_mold");
    /** The blue-green mold of blue cheese, grown on bread. */
    public static final DeferredItem<Item> BLUE_MOLD = ModRegistries.ITEMS.registerSimpleItem("blue_mold");
    /** Reads how a cheese is coming on, and pierces a blue one. */
    public static final DeferredItem<CheeseIronItem> CHEESE_IRON = ModRegistries.ITEMS.register("cheese_iron",
            () -> new CheeseIronItem(new Item.Properties().durability(128)));

    // --- The cheeses, by the wedge

    public static final DeferredItem<Item> BRIE = food("brie", 4, 0.6F);
    public static final DeferredItem<Item> CAMEMBERT = food("camembert", 4, 0.6F);
    public static final DeferredItem<Item> BLUE_CHEESE = food("blue_cheese", 4, 0.8F);
    /** Sheep's milk blue cheese, ripened in a cave: the sharpest and richest of the blues. */
    public static final DeferredItem<Item> ROQUEFORT = food("roquefort", 4, 0.9F);
    /** A whole Camembert baked till it runs. */
    public static final DeferredItem<Item> BAKED_CAMEMBERT = food("baked_camembert", 8, 0.8F);
    /** Wedges of all three and bread, to share. */
    public static final DeferredItem<Item> CHEESE_BOARD = food("cheese_board", 14, 0.9F);

    // --- Ripe cheeses, cut into wedges

    public static final DeferredBlock<RipeSoftCheeseBlock> BRIE_WHEEL = ModRegistries.BLOCKS.register("brie_wheel",
            () -> new RipeSoftCheeseBlock(cheeseProperties(MapColor.SNOW), () -> BRIE.get(), CheeseShape.BRIE));
    public static final DeferredItem<BlockItem> BRIE_WHEEL_ITEM = blockItem(BRIE_WHEEL);
    public static final DeferredBlock<RipeSoftCheeseBlock> WHOLE_CAMEMBERT = ModRegistries.BLOCKS.register("whole_camembert",
            () -> new RipeSoftCheeseBlock(cheeseProperties(MapColor.SNOW), () -> CAMEMBERT.get(), CheeseShape.CAMEMBERT));
    public static final DeferredItem<BlockItem> WHOLE_CAMEMBERT_ITEM = blockItem(WHOLE_CAMEMBERT);
    public static final DeferredBlock<RipeSoftCheeseBlock> BLUE_CHEESE_WHEEL = ModRegistries.BLOCKS.register("blue_cheese_wheel",
            () -> new RipeSoftCheeseBlock(cheeseProperties(MapColor.TERRACOTTA_WHITE), () -> BLUE_CHEESE.get(), CheeseShape.BLUE));
    public static final DeferredItem<BlockItem> BLUE_CHEESE_WHEEL_ITEM = blockItem(BLUE_CHEESE_WHEEL);
    public static final DeferredBlock<RipeSoftCheeseBlock> ROQUEFORT_WHEEL = ModRegistries.BLOCKS.register("roquefort_wheel",
            () -> new RipeSoftCheeseBlock(cheeseProperties(MapColor.TERRACOTTA_WHITE), () -> ROQUEFORT.get(), CheeseShape.BLUE));
    public static final DeferredItem<BlockItem> ROQUEFORT_WHEEL_ITEM = blockItem(ROQUEFORT_WHEEL);

    // --- Fresh cheeses, ripening

    public static final DeferredBlock<SoftCheeseBlock> FRESH_BRIE = ModRegistries.BLOCKS.register("fresh_brie",
            () -> new SoftCheeseBlock(cheeseProperties(MapColor.TERRACOTTA_WHITE), () -> BRIE_WHEEL.get(), CheeseShape.BRIE, false));
    public static final DeferredItem<BlockItem> FRESH_BRIE_ITEM = blockItem(FRESH_BRIE);
    public static final DeferredBlock<SoftCheeseBlock> FRESH_CAMEMBERT = ModRegistries.BLOCKS.register("fresh_camembert",
            () -> new SoftCheeseBlock(cheeseProperties(MapColor.TERRACOTTA_WHITE), () -> WHOLE_CAMEMBERT.get(), CheeseShape.CAMEMBERT, false));
    public static final DeferredItem<BlockItem> FRESH_CAMEMBERT_ITEM = blockItem(FRESH_CAMEMBERT);
    public static final DeferredBlock<SoftCheeseBlock> FRESH_BLUE_CHEESE = ModRegistries.BLOCKS.register("fresh_blue_cheese",
            () -> new SoftCheeseBlock(cheeseProperties(MapColor.TERRACOTTA_WHITE), () -> BLUE_CHEESE_WHEEL.get(), CheeseShape.BLUE, true));
    public static final DeferredItem<BlockItem> FRESH_BLUE_CHEESE_ITEM = blockItem(FRESH_BLUE_CHEESE);
    /** Two Sheep's Milk Curds and Blue Mold: a blue cheese that ripens only in a cave. */
    public static final DeferredBlock<SoftCheeseBlock> FRESH_ROQUEFORT = ModRegistries.BLOCKS.register("fresh_roquefort",
            () -> new SoftCheeseBlock(cheeseProperties(MapColor.TERRACOTTA_WHITE), () -> ROQUEFORT_WHEEL.get(), CheeseShape.BLUE, true, true));
    public static final DeferredItem<BlockItem> FRESH_ROQUEFORT_ITEM = blockItem(FRESH_ROQUEFORT);

    // --- The Mold Jar

    public static final DeferredBlock<MoldJarBlock> MOLD_JAR = ModRegistries.BLOCKS.register("mold_jar",
            () -> new MoldJarBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.NONE)
                    .strength(0.3F)
                    .sound(SoundType.GLASS)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> MOLD_JAR_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(MOLD_JAR);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MoldJarBlockEntity>> MOLD_JAR_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("mold_jar",
                    () -> BlockEntityType.Builder.of(MoldJarBlockEntity::new, MOLD_JAR.get()).build(null));

    // --- Tags

    /** Bread that molds in a Mold Jar: {@code #c:foods/bread}. */
    public static final TagKey<Item> MOLD_BREADS = ItemTags.create(ReikosFarming.id("mold_breads"));
    /** Bread that molds twice as fast: rye bread and pumpernickel, as blue mold was grown on rye bread of old. */
    public static final TagKey<Item> QUICK_MOLDING_BREADS = ItemTags.create(ReikosFarming.id("quick_molding_breads"));
    /** What makes a Mold Jar's bread grow white mold: White Mold, and wedges of Brie and Camembert with their rind. */
    public static final TagKey<Item> WHITE_MOLD_STARTERS = ItemTags.create(ReikosFarming.id("white_mold_starters"));
    /** The natural stone a cave is made of, which a Roquefort has to sit on to ripen. */
    public static final TagKey<Block> CAVE_STONES = BlockTags.create(ReikosFarming.id("cheese_cave_stones"));

    /** Everything, in the creative tab right after the goat cheese. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(CHEESE_CURDS, MOLD_JAR_ITEM, BLUE_MOLD, WHITE_MOLD,
            CHEESE_IRON, FRESH_BRIE_ITEM, BRIE_WHEEL_ITEM, BRIE, FRESH_CAMEMBERT_ITEM, WHOLE_CAMEMBERT_ITEM, CAMEMBERT,
            BAKED_CAMEMBERT, FRESH_BLUE_CHEESE_ITEM, BLUE_CHEESE_WHEEL_ITEM, BLUE_CHEESE, FRESH_ROQUEFORT_ITEM, ROQUEFORT_WHEEL_ITEM, ROQUEFORT,
            CHEESE_BOARD);
    /** The wedges. */
    public static final List<DeferredItem<Item>> WEDGES = List.of(BRIE, CAMEMBERT, BLUE_CHEESE, ROQUEFORT);
    public static final List<DeferredBlock<SoftCheeseBlock>> FRESH = List.of(FRESH_BRIE, FRESH_CAMEMBERT, FRESH_BLUE_CHEESE, FRESH_ROQUEFORT);
    public static final List<DeferredBlock<RipeSoftCheeseBlock>> RIPE = List.of(BRIE_WHEEL, WHOLE_CAMEMBERT, BLUE_CHEESE_WHEEL, ROQUEFORT_WHEEL);

    private SoftCheeses() {
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.register(name, () -> new Item(new Item.Properties()
                .food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build())));
    }

    private static DeferredItem<BlockItem> blockItem(DeferredBlock<?> block) {
        return ModRegistries.ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), new Item.Properties().stacksTo(16)));
    }

    private static BlockBehaviour.Properties cheeseProperties(MapColor color) {
        return BlockBehaviour.Properties.of()
                .mapColor(color)
                .forceSolidOn()
                .strength(0.5F)
                .sound(SoundType.WOOL)
                .pushReaction(PushReaction.DESTROY);
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(SoftCheeses::onVillagerTrades);
        NeoForge.EVENT_BUS.addListener(SoftCheeses::onWandererTrades);
    }

    /** Apprentice farmers sell White Mold. */
    private static void onVillagerTrades(VillagerTradesEvent event) {
        if (event.getType() == VillagerProfession.FARMER) {
            event.getTrades().get(2).add(new BasicItemListing(WHITE_MOLD_PRICE + 1, new ItemStack(WHITE_MOLD.get(), 2), 6, 10));
        }
    }

    /** Wandering traders sell it too, from far away. */
    private static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add(new BasicItemListing(WHITE_MOLD_PRICE, new ItemStack(WHITE_MOLD.get(), 2), 4, 1));
    }
}
