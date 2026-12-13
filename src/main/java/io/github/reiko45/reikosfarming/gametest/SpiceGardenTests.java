package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bees.Pollination;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.datagen.ModBiomeModifierProvider;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import io.github.reiko45.reikosfarming.mill.GrainMillBlockEntity;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.spice.SpiceGarden;
import io.github.reiko45.reikosfarming.spice.SpiceKind;
import io.github.reiko45.reikosfarming.spice.SpicePlantBlock;
import io.github.reiko45.reikosfarming.spice.VanillaOrchidBlock;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.RandomPatchConfiguration;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Tests for the spice garden: the three plants, picking and snipping, the Vanilla Orchid's pollination, the warmth they need, the
 * Grain Mill grinding them into spices (HarvestCraft's with Food Extended), the dishes, and where to find them.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SpiceGardenTests {
    private static final BlockPos SOIL = new BlockPos(2, 0, 2);
    private static final BlockPos PLANT = new BlockPos(2, 1, 2);
    private static final BlockPos MILL = new BlockPos(0, 1, 0);

    private SpiceGardenTests() {
    }

    // --- The plants

    @GameTest(template = "empty")
    public static void cuttingsPlantAndGrowIntoRipePlants(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(PLANT);
        for (SpiceKind kind : SpiceKind.values()) {
            helper.setBlock(PLANT, Blocks.AIR);
            helper.setBlock(SOIL, Blocks.STONE);
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(kind.cutting(), 2));
            plantOn(helper, player);
            helper.assertBlockPresent(Blocks.AIR, PLANT);

            helper.setBlock(SOIL, Blocks.GRASS_BLOCK);
            plantOn(helper, player);
            BlockState planted = helper.getBlockState(PLANT);
            helper.assertTrue(planted.getBlock() instanceof SpicePlantBlock plant && plant.kind() == kind,
                    "a " + kind.getSerializedName() + " cutting should plant its plant on grass, got " + planted);
            helper.assertBlockProperty(PLANT, SpicePlantBlock.AGE, 0);
            helper.assertTrue(player.getMainHandItem().getCount() == 1, "planting should use the cutting");

            // Bone meal grows it a stage at a time. A Vanilla Orchid stops in flower until it's pollinated.
            SpicePlantBlock plant = (SpicePlantBlock) planted.getBlock();
            for (int age = 1; age <= SpicePlantBlock.MAX_AGE; age++) {
                if (kind == SpiceKind.VANILLA && age == SpicePlantBlock.MAX_AGE) {
                    helper.assertTrue(VanillaOrchidBlock.needsPollinating(level.getBlockState(pos)), "the orchid should be in flower");
                    helper.assertFalse(plant.isValidBonemealTarget(level, pos, level.getBlockState(pos)),
                            "bone meal can't set pods on flowers nobody pollinated");
                    Player hand = helper.makeMockPlayer(GameType.SURVIVAL);
                    helper.useBlock(PLANT, hand);
                    helper.assertBlockProperty(PLANT, VanillaOrchidBlock.POLLINATED, true);
                    helper.assertBlockProperty(PLANT, SpicePlantBlock.AGE, VanillaOrchidBlock.FLOWERING_AGE);
                }
                helper.assertTrue(plant.isValidBonemealTarget(level, pos, level.getBlockState(pos)), "an unripe plant takes bone meal");
                plant.performBonemeal(level, level.getRandom(), pos, level.getBlockState(pos));
                helper.assertBlockProperty(PLANT, SpicePlantBlock.AGE, age);
            }
            helper.assertTrue(SpicePlantBlock.isRipe(level.getBlockState(pos)), kind.getSerializedName() + " should be ripe");
            helper.assertFalse(level.getBlockState(pos).isRandomlyTicking(), "a ripe plant has nothing left to grow");
            if (kind == SpiceKind.VANILLA) {
                helper.assertBlockProperty(PLANT, VanillaOrchidBlock.POLLINATED, false);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ripePlantsArePickedAndGrowMore(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(PLANT);
        for (SpiceKind kind : SpiceKind.values()) {
            helper.setBlock(SOIL, Blocks.GRASS_BLOCK);
            helper.setBlock(PLANT, plant(kind, SpicePlantBlock.MAX_AGE));
            clearItems(helper);

            // By hand: two or three come off, and the plant stays, grown but not ripe (an orchid back in flower).
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            helper.useBlock(PLANT, player);
            int picked = droppedCount(helper, kind.produce());
            helper.assertTrue(picked >= 2 && picked <= 3, "picking a ripe " + kind.blockName() + " should give 2 or 3 " + kind.produce()
                    + ", got " + picked);
            helper.assertBlockProperty(PLANT, SpicePlantBlock.AGE, SpicePlantBlock.PICKED_AGE);
            if (kind == SpiceKind.VANILLA) {
                helper.assertTrue(VanillaOrchidBlock.needsPollinating(level.getBlockState(pos)), "a picked orchid needs pollinating again");
            }

            // Right-click harvest, the sickle, the Auto-Harvester, the golem and the tractor all pick it the same way.
            helper.setBlock(PLANT, plant(kind, SpicePlantBlock.MAX_AGE));
            helper.assertTrue(RightClickHarvest.isRipeHarvestableCrop(level.getBlockState(pos)), "a ripe plant is a ripe crop to the harvesters");
            List<ItemStack> drops = new ArrayList<>();
            helper.assertTrue(RightClickHarvest.harvest(level, pos, level.getBlockState(pos), null, ItemStack.EMPTY, drops::add),
                    "the harvesters should pick a ripe plant");
            int harvested = drops.stream().filter(stack -> stack.is(kind.produce())).mapToInt(ItemStack::getCount).sum();
            helper.assertTrue(harvested >= 2 && harvested <= 3, "the harvesters should get 2 or 3, got " + drops);
            helper.assertTrue(level.getBlockState(pos).getBlock() instanceof SpicePlantBlock, "the plant should stay");
            helper.assertFalse(RightClickHarvest.isRipeHarvestableCrop(level.getBlockState(pos)), "a picked plant isn't ripe");

            // Shears snip a cutting off a grown plant; broken, a ripe plant gives its cutting and what was on it.
            clearItems(helper);
            Player shearer = helper.makeMockPlayer(GameType.SURVIVAL);
            shearer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
            helper.useBlock(PLANT, shearer);
            helper.assertTrue(droppedCount(helper, kind.cutting()) == 1, "shears should snip a cutting off a grown " + kind.blockName());
            helper.assertBlockProperty(PLANT, SpicePlantBlock.AGE, SpicePlantBlock.SNIPPED_AGE);
            helper.setBlock(PLANT, plant(kind, SpicePlantBlock.MAX_AGE));
            clearItems(helper);
            level.destroyBlock(pos, true);
            helper.assertTrue(droppedCount(helper, kind.cutting()) == 1, "a broken plant should drop its cutting");
            helper.assertTrue(droppedCount(helper, kind.produce()) >= 1, "a broken ripe plant should drop what was on it");
            clearItems(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vanillaFlowersSetPodsOnlyOncePollinated(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(PLANT);
        helper.setBlock(SOIL, Blocks.GRASS_BLOCK);
        BlockState flowering = plant(SpiceKind.VANILLA, VanillaOrchidBlock.FLOWERING_AGE);
        helper.setBlock(PLANT, flowering);
        helper.assertTrue(SpicePlantBlock.isWarmEnough(level, pos), "the test world is warm enough for spices");
        // With no bees about, flowers nobody pollinated never set pods, however long it grows. (Bees in another test nearby would
        // pollinate it, so only check when there are none.)
        if (!Pollination.isPollinated(level, pos)) {
            for (int i = 0; i < 200; i++) {
                level.getBlockState(pos).randomTick(level, pos, level.getRandom());
            }
            helper.assertBlockProperty(PLANT, SpicePlantBlock.AGE, VanillaOrchidBlock.FLOWERING_AGE);
        }
        // Hand-pollinated, it sets pods as it grows.
        helper.useBlock(PLANT, helper.makeMockPlayer(GameType.SURVIVAL));
        helper.assertBlockProperty(PLANT, VanillaOrchidBlock.POLLINATED, true);
        growUntilRipe(helper, pos);
        helper.assertBlockProperty(PLANT, VanillaOrchidBlock.POLLINATED, false);

        // A bee flying nearby pollinates it too.
        helper.setBlock(PLANT, flowering);
        helper.spawn(EntityType.BEE, PLANT.above(2));
        helper.assertTrue(Pollination.isPollinated(level, pos), "a bee nearby should count");
        growUntilRipe(helper, pos);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void spicesNeedWarmthOrGreenhouseGlass(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(PLANT);
        helper.setBlock(SOIL, Blocks.GRASS_BLOCK);
        helper.setBlock(PLANT, plant(SpiceKind.PEPPER, 0));
        boolean cold = level.getBiome(pos).value().coldEnoughToSnow(pos);
        helper.assertTrue(SpicePlantBlock.isWarmEnough(level, pos) == !cold, "spices grow wherever it doesn't snow");
        // Greenhouse Glass overhead lets them grow even where it does.
        helper.setBlock(PLANT.above(3), ModRegistries.GREENHOUSE_GLASS.get());
        helper.assertTrue(SpicePlantBlock.isWarmEnough(level, pos), "greenhouse glass keeps spices warm");
        helper.assertTrue(Config.SPICE_NEEDS_WARMTH.get(), "spices need warmth by default");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void harvestCraftTreesSpicesTakeOver(GameTestHelper helper) {
        boolean trees = HarvestCraftCompat.isLoaded(HarvestCraftCompat.TREES) && Config.HARVESTCRAFT_INTEGRATION.get();
        String[] names = {"peppercornitem", "cinnamonitem", "vanillabeanitem"};
        for (SpiceKind kind : SpiceKind.values()) {
            Item expected = trees ? MillTests.harvestCraftItem(HarvestCraftCompat.TREES, names[kind.ordinal()]) : kind.ownProduce();
            helper.assertTrue(kind.produce() == expected, "a " + kind.blockName() + " should give " + expected + ", gives " + kind.produce());
            // This mod's produce shares HarvestCraft's tags, so its recipes (and its grinder) take it either way.
            helper.assertTrue(new ItemStack(kind.ownProduce()).is(ModTags.Items.crop(kind.cropTagName())),
                    kind.ownProduce() + " should be in c:crops/" + kind.cropTagName());
        }
        // The Almanac lists all three plants, by the plant's name, planted from its cutting.
        List<Almanac.Entry> entries = Almanac.entries(helper.getLevel());
        for (SpiceKind kind : SpiceKind.values()) {
            helper.assertTrue(entries.stream().anyMatch(entry -> entry.seed() == kind.cutting() && entry.produce() == kind.produce()),
                    "the Almanac should list the " + kind.blockName());
        }
        helper.succeed();
    }

    // --- Grinding and cooking

    @GameTest(template = "empty")
    public static void grainMillGrindsSpices(GameTestHelper helper) {
        helper.setBlock(MILL, Milling.GRAIN_MILL.get());
        GrainMillBlockEntity mill = helper.getBlockEntity(MILL);
        boolean foodExtended = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED);
        Item[] own = {SpiceGarden.BLACK_PEPPER.get(), SpiceGarden.GROUND_CINNAMON.get(), SpiceGarden.GROUND_VANILLA.get()};
        String[] harvestCraft = {"blackpepperitem", "groundcinnamonitem", "vanillaitem"};
        String[] treeItems = {"peppercornitem", "cinnamonitem", "vanillabeanitem"};
        for (SpiceKind kind : SpiceKind.values()) {
            Item expected = foodExtended ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, harvestCraft[kind.ordinal()])
                    : own[kind.ordinal()];
            assertGrinds(helper, mill, new ItemStack(kind.ownProduce()), expected);
            if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.TREES)) {
                assertGrinds(helper, mill, new ItemStack(MillTests.harvestCraftItem(HarvestCraftCompat.TREES, treeItems[kind.ordinal()])), expected);
            }
        }
        // The spices are in HarvestCraft's spice tags, so its recipes take them.
        helper.assertTrue(new ItemStack(SpiceGarden.BLACK_PEPPER.get()).is(SpiceGarden.SPICES_BLACK_PEPPER), "Black Pepper in c:spices/blackpepper");
        helper.assertTrue(new ItemStack(SpiceGarden.GROUND_CINNAMON.get()).is(SpiceGarden.SPICES_GROUND_CINNAMON),
                "Ground Cinnamon in c:spices/groundcinnamon");
        helper.assertTrue(new ItemStack(SpiceGarden.GROUND_VANILLA.get()).is(SpiceGarden.SPICES_VANILLA), "Ground Vanilla in c:spices/vanilla");
        helper.assertTrue(new ItemStack(SpiceGarden.GROUND_VANILLA.get()).is(SpiceGarden.SPICES), "and in c:spices");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void spicesSeasonDishes(GameTestHelper helper) {
        assertCrafts(helper, List.of(new ItemStack(Items.COOKED_BEEF), firstIn(SpiceGarden.SPICES_BLACK_PEPPER)), SpiceGarden.PEPPERED_STEAK.get(), 1);
        assertCrafts(helper, List.of(new ItemStack(Items.APPLE), firstIn(SpiceGarden.SPICES_GROUND_CINNAMON), new ItemStack(Items.SUGAR)),
                SpiceGarden.CINNAMON_APPLE.get(), 1);
        assertCrafts(helper, List.of(firstIn(tag("c", "flour")), firstIn(ModTags.Items.BUTTER), new ItemStack(Items.SUGAR),
                new ItemStack(SpiceGarden.GROUND_VANILLA.get())), SpiceGarden.VANILLA_SHORTBREAD.get(), 4);
        // This mod's own spices season them whether HarvestCraft is there or not.
        assertCrafts(helper, List.of(new ItemStack(Items.COOKED_BEEF), new ItemStack(SpiceGarden.BLACK_PEPPER.get())),
                SpiceGarden.PEPPERED_STEAK.get(), 1);
        helper.assertTrue(SpiceGarden.PEPPERED_STEAK.get().getFoodProperties(new ItemStack(SpiceGarden.PEPPERED_STEAK.get()), null).nutrition()
                > Items.COOKED_BEEF.getFoodProperties(new ItemStack(Items.COOKED_BEEF), null).nutrition(), "pepper makes a steak more filling");
        helper.succeed();
    }

    // --- Where to find them

    @GameTest(template = "empty")
    public static void wildSpicesGrowInTheirBiomesAndTradersSellCuttings(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
        helper.assertTrue(biomes.getHolderOrThrow(Biomes.JUNGLE).is(SpiceGarden.wildBiomes(SpiceKind.PEPPER)), "pepper grows wild in jungles");
        helper.assertTrue(biomes.getHolderOrThrow(Biomes.SAVANNA).is(SpiceGarden.wildBiomes(SpiceKind.CINNAMON)), "cinnamon in savannas");
        helper.assertTrue(biomes.getHolderOrThrow(Biomes.BAMBOO_JUNGLE).is(SpiceGarden.wildBiomes(SpiceKind.VANILLA)), "vanilla in bamboo jungles");
        helper.assertFalse(biomes.getHolderOrThrow(Biomes.SNOWY_PLAINS).is(SpiceGarden.wildBiomes(SpiceKind.PEPPER)), "but not in the snow");
        var modifiers = level.registryAccess().registryOrThrow(NeoForgeRegistries.Keys.BIOME_MODIFIERS);
        for (SpiceKind kind : SpiceKind.values()) {
            helper.assertTrue(modifiers.containsKey(ModBiomeModifierProvider.wildSpiceModifier(kind)),
                    "the wild " + kind.getSerializedName() + " biome modifier should load");
            helper.assertTrue(level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE).containsKey(ModBiomeModifierProvider.wildSpicePlaced(kind)),
                    "the wild " + kind.getSerializedName() + " feature should load");
        }

        // A patch puts ripe plants on grass with air above, never on stone.
        var vanilla = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                .getOrThrow(ModBiomeModifierProvider.wildSpice(SpiceKind.VANILLA));
        var single = ((RandomPatchConfiguration) vanilla.config()).feature().value();
        helper.setBlock(SOIL, Blocks.GRASS_BLOCK);
        helper.setBlock(SOIL.east(2), Blocks.STONE);
        var generator = level.getChunkSource().getGenerator();
        helper.assertTrue(single.place(level, generator, level.getRandom(), helper.absolutePos(PLANT)), "a wild orchid should grow on grass");
        helper.assertBlockPresent(SpiceGarden.VANILLA_ORCHID.get(), PLANT);
        helper.assertBlockProperty(PLANT, SpicePlantBlock.AGE, SpicePlantBlock.MAX_AGE);
        helper.assertFalse(single.place(level, generator, level.getRandom(), helper.absolutePos(PLANT.east(2))), "but not on stone");

        // Wandering traders sell cuttings of all three.
        List<VillagerTrades.ItemListing> generic = new ArrayList<>();
        NeoForge.EVENT_BUS.post(new WandererTradesEvent(generic, new ArrayList<>(), level.registryAccess()));
        for (SpiceKind kind : SpiceKind.values()) {
            helper.assertTrue(generic.stream().map(listing -> listing.getOffer(null, level.getRandom()))
                    .anyMatch(offer -> offer != null && offer.getResult().is(kind.cutting())),
                    "wandering traders should sell " + kind.getSerializedName() + " cuttings");
        }
        helper.succeed();
    }

    // --- Helpers

    private static BlockState plant(SpiceKind kind, int age) {
        return SpiceGarden.plant(kind).defaultBlockState().setValue(SpicePlantBlock.AGE, age);
    }

    /** Random-ticks the plant at {@code pos} until it's ripe, failing if it takes far longer than it should. */
    private static void growUntilRipe(GameTestHelper helper, BlockPos pos) {
        ServerLevel level = helper.getLevel();
        for (int i = 0; i < 500 && !SpicePlantBlock.isRipe(level.getBlockState(pos)); i++) {
            level.getBlockState(pos).randomTick(level, pos, level.getRandom());
        }
        helper.assertTrue(SpicePlantBlock.isRipe(level.getBlockState(pos)), "the pollinated orchid should set pods, is " + level.getBlockState(pos));
    }

    /** Right-clicks the top of the soil with what the player holds, as planting a seed does. */
    private static void plantOn(GameTestHelper helper, Player player) {
        BlockPos soil = helper.absolutePos(SOIL);
        helper.useBlock(SOIL, player, new BlockHitResult(Vec3.atCenterOf(soil).add(0, 0.5, 0), Direction.UP, soil, false));
    }

    private static int droppedCount(GameTestHelper helper, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(PLANT)).inflate(2)).stream()
                .map(ItemEntity::getItem)
                .filter(stack -> stack.is(item))
                .mapToInt(ItemStack::getCount)
                .sum();
    }

    private static void clearItems(GameTestHelper helper) {
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(PLANT)).inflate(3)).forEach(ItemEntity::discard);
    }

    private static void assertGrinds(GameTestHelper helper, GrainMillBlockEntity mill, ItemStack spice, Item expected) {
        mill.takeAll();
        helper.assertTrue(mill.addGrain(spice) == spice.getCount(), spice + " should go in the mill");
        helper.assertTrue(mill.grind(GrainMillBlockEntity.grindTime()) == GrainMillBlockEntity.Grind.GROUND, spice + " should grind");
        helper.assertTrue(mill.getFlour().is(expected) && mill.getFlour().getCount() == 2,
                spice + " should grind into 2 " + BuiltInRegistries.ITEM.getKey(expected) + ", got " + mill.getFlour());
        mill.takeAll();
    }

    /** Checks {@code ingredients} craft (shapeless, in any grid) into {@code count} of {@code expected}. */
    static void assertCrafts(GameTestHelper helper, List<ItemStack> ingredients, Item expected, int count) {
        ServerLevel level = helper.getLevel();
        NonNullList<ItemStack> grid = NonNullList.withSize(9, ItemStack.EMPTY);
        for (int i = 0; i < ingredients.size(); i++) {
            helper.assertFalse(ingredients.get(i).isEmpty(), "ingredient " + i + " for " + expected + " should exist");
            grid.set(i, ingredients.get(i));
        }
        CraftingInput input = CraftingInput.of(3, 3, grid);
        var crafted = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        helper.assertTrue(crafted.isPresent(), ingredients + " should craft into " + BuiltInRegistries.ITEM.getKey(expected));
        ItemStack result = crafted.get().value().assemble(input, level.registryAccess());
        helper.assertTrue(result.is(expected) && result.getCount() == count, ingredients + " should craft into " + count + " "
                + BuiltInRegistries.ITEM.getKey(expected) + ", got " + result);
    }

    static ItemStack firstIn(TagKey<Item> tag) {
        return BuiltInRegistries.ITEM.getTag(tag).flatMap(set -> set.stream().findFirst()).map(holder -> new ItemStack(holder.value()))
                .orElse(ItemStack.EMPTY);
    }

    private static TagKey<Item> tag(String namespace, String path) {
        return net.minecraft.tags.ItemTags.create(ResourceLocation.fromNamespaceAndPath(namespace, path));
    }
}
