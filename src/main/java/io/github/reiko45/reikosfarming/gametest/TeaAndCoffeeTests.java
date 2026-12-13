package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.datagen.ModBiomeModifierProvider;
import io.github.reiko45.reikosfarming.drying.Drying;
import io.github.reiko45.reikosfarming.drying.DryingRackBlockEntity;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.tea.BeverageBushBlock;
import io.github.reiko45.reikosfarming.tea.BushKind;
import io.github.reiko45.reikosfarming.tea.Caffeine;
import io.github.reiko45.reikosfarming.tea.TeaAndCoffee;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.RandomPatchConfiguration;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Tests for tea and coffee: the bushes, picking and snipping, drying, roasting and brewing, the drinks, and wild bushes. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TeaAndCoffeeTests {
    private static final BlockPos SOIL = new BlockPos(2, 0, 2);
    private static final BlockPos BUSH = new BlockPos(2, 1, 2);
    private static final BlockPos RACK = new BlockPos(0, 1, 0);

    private TeaAndCoffeeTests() {
    }

    // --- The bushes

    @GameTest(template = "empty")
    public static void cuttingsPlantOnSoilAndGrowIntoBushes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (BushKind kind : BushKind.values()) {
            helper.setBlock(BUSH, Blocks.AIR);
            helper.setBlock(SOIL, Blocks.STONE);
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(kind.cutting(), 2));
            plantOn(helper, player);
            helper.assertBlockPresent(Blocks.AIR, BUSH);

            helper.setBlock(SOIL, Blocks.GRASS_BLOCK);
            plantOn(helper, player);
            BlockState planted = helper.getBlockState(BUSH);
            helper.assertTrue(planted.getBlock() instanceof BeverageBushBlock bush && bush.kind() == kind,
                    "a " + kind.getSerializedName() + " cutting should plant its bush on grass, got " + planted);
            helper.assertBlockProperty(BUSH, BeverageBushBlock.AGE, 0);
            helper.assertTrue(player.getMainHandItem().getCount() == 1, "planting should use the cutting");

            // It grows, a stage at a time, up to ripe.
            BlockPos pos = helper.absolutePos(BUSH);
            BeverageBushBlock bush = (BeverageBushBlock) planted.getBlock();
            for (int age = 1; age <= BeverageBushBlock.MAX_AGE; age++) {
                helper.assertTrue(bush.isValidBonemealTarget(level, pos, level.getBlockState(pos)), "an unripe bush takes bone meal");
                bush.performBonemeal(level, level.getRandom(), pos, level.getBlockState(pos));
                helper.assertBlockProperty(BUSH, BeverageBushBlock.AGE, age);
            }
            helper.assertFalse(bush.isValidBonemealTarget(level, pos, level.getBlockState(pos)), "a ripe bush doesn't need bone meal");
            helper.assertTrue(BeverageBushBlock.isRipe(level.getBlockState(pos)), "it should be ripe");
            helper.assertFalse(level.getBlockState(pos).isRandomlyTicking(), "a ripe bush has nothing left to grow");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ripeBushesArePickedAndGrowMore(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(BUSH);
        for (BushKind kind : BushKind.values()) {
            helper.setBlock(SOIL, Blocks.GRASS_BLOCK);
            helper.setBlock(BUSH, bush(kind, BeverageBushBlock.MAX_AGE));
            clearItems(helper);

            // By hand: two or three of the bush's produce pop out, and the bush stays, grown but not ripe.
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            helper.useBlock(BUSH, player);
            int picked = droppedCount(helper, kind.produce());
            helper.assertTrue(picked >= 2 && picked <= 3, "picking a ripe " + kind.getSerializedName() + " bush should give 2 or 3 "
                    + kind.produce() + ", got " + picked);
            helper.assertBlockProperty(BUSH, BeverageBushBlock.AGE, BeverageBushBlock.PICKED_AGE);
            clearItems(helper);
            helper.useBlock(BUSH, player);
            helper.assertTrue(droppedCount(helper, kind.produce()) == 0, "a picked bush has nothing more to pick");

            // Right-click harvest, the sickle, the Auto-Harvester, the golem and the tractor all pick it the same way.
            helper.setBlock(BUSH, bush(kind, BeverageBushBlock.MAX_AGE));
            helper.assertTrue(RightClickHarvest.isRipeHarvestableCrop(level.getBlockState(pos)), "a ripe bush is a ripe crop to the harvesters");
            List<ItemStack> drops = new ArrayList<>();
            helper.assertTrue(RightClickHarvest.harvest(level, pos, level.getBlockState(pos), null, ItemStack.EMPTY, drops::add),
                    "the harvesters should pick a ripe bush");
            int harvested = drops.stream().filter(stack -> stack.is(kind.produce())).mapToInt(ItemStack::getCount).sum();
            helper.assertTrue(harvested >= 2 && harvested <= 3, "the harvesters should get 2 or 3, got " + drops);
            helper.assertTrue(level.getBlockState(pos).getBlock() instanceof BeverageBushBlock, "the bush should stay");
            helper.assertBlockProperty(BUSH, BeverageBushBlock.AGE, BeverageBushBlock.PICKED_AGE);
            helper.assertFalse(RightClickHarvest.isRipeHarvestableCrop(level.getBlockState(pos)), "a picked bush isn't ripe");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void shearsSnipCuttingsAndBreakingGivesThemBack(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (BushKind kind : BushKind.values()) {
            helper.setBlock(SOIL, Blocks.GRASS_BLOCK);
            helper.setBlock(BUSH, bush(kind, BeverageBushBlock.PICKED_AGE));
            clearItems(helper);
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
            helper.useBlock(BUSH, player);
            helper.assertTrue(droppedCount(helper, kind.cutting()) == 1, "shears should snip a cutting off a grown bush");
            helper.assertBlockProperty(BUSH, BeverageBushBlock.AGE, BeverageBushBlock.SNIPPED_AGE);
            helper.assertTrue(player.getMainHandItem().getDamageValue() == 1, "snipping should wear the shears");
            clearItems(helper);
            helper.useBlock(BUSH, player);
            helper.assertTrue(droppedCount(helper, kind.cutting()) == 0, "a young bush is too small to snip");

            // Broken, a bush gives its cutting back, and a ripe one what was on it too.
            helper.setBlock(BUSH, bush(kind, BeverageBushBlock.MAX_AGE));
            clearItems(helper);
            level.destroyBlock(helper.absolutePos(BUSH), true);
            helper.assertTrue(droppedCount(helper, kind.cutting()) == 1, "a broken bush should drop its cutting");
            helper.assertTrue(droppedCount(helper, kind.produce()) >= 1, "a broken ripe bush should drop what was on it");
            clearItems(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void harvestCraftsLeavesAndBeansTakeOver(GameTestHelper helper) {
        boolean crops = HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) && Config.HARVESTCRAFT_INTEGRATION.get();
        Item tealeaf = MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "tealeafitem");
        Item coffeebean = MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "coffeebeanitem");
        helper.assertTrue(BushKind.TEA.produce() == (crops ? tealeaf : TeaAndCoffee.TEA_LEAVES.get()),
                "a tea bush should give " + (crops ? "HarvestCraft's Tealeaf" : "Tea Leaves") + ", gives " + BushKind.TEA.produce());
        helper.assertTrue(BushKind.COFFEE.produce() == (crops ? coffeebean : TeaAndCoffee.COFFEE_CHERRIES.get()),
                "a coffee bush should give " + (crops ? "HarvestCraft's Coffeebean" : "Coffee Cherries") + ", gives " + BushKind.COFFEE.produce());
        // This mod's leaves and cherries share HarvestCraft's tags, so its tea and coffee recipes take them either way.
        helper.assertTrue(new ItemStack(TeaAndCoffee.TEA_LEAVES.get()).is(ModTags.Items.crop("tealeaf")), "Tea Leaves should be in c:crops/tealeaf");
        helper.assertTrue(new ItemStack(TeaAndCoffee.COFFEE_CHERRIES.get()).is(ModTags.Items.crop("coffeebean")),
                "Coffee Cherries should be in c:crops/coffeebean");
        // The Almanac lists both bushes, by the bush's name and planted from its cutting.
        List<Almanac.Entry> entries = Almanac.entries(helper.getLevel());
        for (BushKind kind : BushKind.values()) {
            helper.assertTrue(entries.stream().anyMatch(entry -> entry.seed() == kind.cutting() && entry.produce() == kind.produce()),
                    "the Almanac should list the " + kind.getSerializedName() + " bush");
        }
        helper.succeed();
    }

    // --- Drying, roasting and brewing

    @GameTest(template = "empty")
    public static void leavesAndCherriesDryRoastAndBrew(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(RACK, Drying.DRYING_RACK.get());
        DryingRackBlockEntity rack = helper.getBlockEntity(RACK);
        assertDriesInto(helper, rack, TeaAndCoffee.TEA_LEAVES.get(), TeaAndCoffee.DRIED_TEA_LEAVES.get());
        assertDriesInto(helper, rack, TeaAndCoffee.COFFEE_CHERRIES.get(), TeaAndCoffee.COFFEE_BEANS.get());
        boolean crops = HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS);
        if (crops) {
            assertDriesInto(helper, rack, MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "tealeafitem"), TeaAndCoffee.DRIED_TEA_LEAVES.get());
            assertDriesInto(helper, rack, MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "coffeebeanitem"), TeaAndCoffee.COFFEE_BEANS.get());
        }

        // Coffee beans roast like food cooks.
        for (RecipeType<?> type : List.of(RecipeType.SMELTING, RecipeType.SMOKING, RecipeType.CAMPFIRE_COOKING)) {
            @SuppressWarnings("unchecked")
            var cooking = (RecipeType<net.minecraft.world.item.crafting.AbstractCookingRecipe>) type;
            var roast = level.getRecipeManager().getRecipeFor(cooking, new SingleRecipeInput(new ItemStack(TeaAndCoffee.COFFEE_BEANS.get())), level);
            helper.assertTrue(roast.isPresent() && roast.get().value().getResultItem(level.registryAccess()).is(TeaAndCoffee.ROASTED_COFFEE_BEANS.get()),
                    "coffee beans should roast in a " + BuiltInRegistries.RECIPE_TYPE.getKey(type));
        }

        // Brewed with water into two cups: HarvestCraft's Hot Tea and Hot Coffee with HarvestCraft 2 Crops, else this mod's.
        Item tea = crops ? MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "hotteaitem") : TeaAndCoffee.TEA.get();
        Item coffee = crops ? MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "hotcoffeeitem") : TeaAndCoffee.COFFEE.get();
        assertBrews(helper, TeaAndCoffee.DRIED_TEA_LEAVES.get(), tea);
        assertBrews(helper, TeaAndCoffee.ROASTED_COFFEE_BEANS.get(), coffee);
        helper.succeed();
    }

    // --- The drinks

    @GameTest(template = "empty")
    public static void teaAndCoffeePerkYouUp(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        // Finishing a drink fires the event that gives the effects.
        EventHooks.onItemUseFinish(player, new ItemStack(TeaAndCoffee.TEA.get()), 0, ItemStack.EMPTY);
        helper.assertTrue(player.hasEffect(MobEffects.DIG_SPEED) && !player.hasEffect(MobEffects.MOVEMENT_SPEED),
                "tea should give Haste only");
        helper.assertTrue(player.getEffect(MobEffects.DIG_SPEED).getDuration() == Caffeine.TEA_TICKS, "for a minute");
        player.removeAllEffects();
        EventHooks.onItemUseFinish(player, new ItemStack(TeaAndCoffee.COFFEE.get()), 0, ItemStack.EMPTY);
        helper.assertTrue(player.hasEffect(MobEffects.DIG_SPEED) && player.hasEffect(MobEffects.MOVEMENT_SPEED),
                "coffee should give Haste and Speed");
        player.removeAllEffects();
        helper.assertFalse(Caffeine.perkUp(player, new ItemStack(Items.MILK_BUCKET)), "milk isn't tea or coffee");
        helper.assertFalse(Caffeine.perkUp(player, new ItemStack(Drying.HERBAL_TEA.get())), "herbal tea has no caffeine");
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            helper.assertTrue(Caffeine.perkUp(player, new ItemStack(MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "hotcoffeeitem"))),
                    "HarvestCraft's Hot Coffee should perk you up too");
            helper.assertTrue(Caffeine.perkUp(player, new ItemStack(MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "hotteaitem"))),
                    "and its Hot Tea");
        }
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED)) {
            helper.assertTrue(Caffeine.perkUp(player, new ItemStack(MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "espressoitem"))),
                    "and its Espresso");
        }
        helper.assertTrue(TeaAndCoffee.TEA.get().getFoodProperties(new ItemStack(TeaAndCoffee.TEA.get()), player).canAlwaysEat(),
                "a cup of tea can be drunk any time");
        helper.succeed();
    }

    // --- Where to find them

    @GameTest(template = "empty")
    public static void wildBushesGrowInTheirBiomesAndTradersSellCuttings(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
        helper.assertTrue(biomes.getHolderOrThrow(Biomes.CHERRY_GROVE).is(TeaAndCoffee.HAS_WILD_TEA_BUSHES), "tea grows wild in cherry groves");
        helper.assertTrue(biomes.getHolderOrThrow(Biomes.JUNGLE).is(TeaAndCoffee.HAS_WILD_COFFEE_BUSHES), "coffee grows wild in jungles");
        helper.assertFalse(biomes.getHolderOrThrow(Biomes.DESERT).is(TeaAndCoffee.HAS_WILD_COFFEE_BUSHES), "but not in deserts");
        var modifiers = level.registryAccess().registryOrThrow(NeoForgeRegistries.Keys.BIOME_MODIFIERS);
        helper.assertTrue(modifiers.containsKey(ModBiomeModifierProvider.WILD_TEA_BUSHES_MODIFIER)
                && modifiers.containsKey(ModBiomeModifierProvider.WILD_COFFEE_BUSHES_MODIFIER), "the wild bush biome modifiers should load");
        helper.assertTrue(level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE).containsKey(ModBiomeModifierProvider.WILD_TEA_BUSHES_PLACED),
                "the wild tea bush feature should load");

        // A patch puts ripe bushes on grass with air above, never on stone.
        var coffee = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                .getOrThrow(ModBiomeModifierProvider.WILD_COFFEE_BUSHES);
        var single = ((RandomPatchConfiguration) coffee.config()).feature().value();
        helper.setBlock(SOIL, Blocks.GRASS_BLOCK);
        helper.setBlock(SOIL.east(2), Blocks.STONE);
        var generator = level.getChunkSource().getGenerator();
        helper.assertTrue(single.place(level, generator, level.getRandom(), helper.absolutePos(BUSH)), "a wild bush should grow on grass");
        helper.assertBlockPresent(TeaAndCoffee.COFFEE_BUSH.get(), BUSH);
        helper.assertBlockProperty(BUSH, BeverageBushBlock.AGE, BeverageBushBlock.MAX_AGE);
        helper.assertFalse(single.place(level, generator, level.getRandom(), helper.absolutePos(BUSH.east(2))), "but not on stone");

        // Wandering traders sell cuttings of both.
        List<VillagerTrades.ItemListing> generic = new ArrayList<>();
        NeoForge.EVENT_BUS.post(new WandererTradesEvent(generic, new ArrayList<>(), level.registryAccess()));
        for (BushKind kind : BushKind.values()) {
            helper.assertTrue(generic.stream().map(listing -> listing.getOffer(null, level.getRandom()))
                    .anyMatch(offer -> offer != null && offer.getResult().is(kind.cutting())),
                    "wandering traders should sell " + kind.getSerializedName() + " cuttings");
        }
        helper.succeed();
    }

    // --- Helpers

    private static BlockState bush(BushKind kind, int age) {
        var block = kind == BushKind.TEA ? TeaAndCoffee.TEA_BUSH.get() : TeaAndCoffee.COFFEE_BUSH.get();
        return block.defaultBlockState().setValue(BeverageBushBlock.AGE, age);
    }

    /** Right-clicks the top of the soil with what the player holds, as planting a seed does. */
    private static void plantOn(GameTestHelper helper, Player player) {
        BlockPos soil = helper.absolutePos(SOIL);
        helper.useBlock(SOIL, player, new BlockHitResult(Vec3.atCenterOf(soil).add(0, 0.5, 0), Direction.UP, soil, false));
    }

    private static int droppedCount(GameTestHelper helper, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(BUSH)).inflate(2)).stream()
                .map(ItemEntity::getItem)
                .filter(stack -> stack.is(item))
                .mapToInt(ItemStack::getCount)
                .sum();
    }

    private static void clearItems(GameTestHelper helper) {
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(BUSH)).inflate(3)).forEach(ItemEntity::discard);
    }

    private static void assertDriesInto(GameTestHelper helper, DryingRackBlockEntity rack, Item input, Item expected) {
        rack.takeAll();
        ItemStack stack = new ItemStack(input);
        var recipe = rack.recipeFor(stack);
        helper.assertTrue(recipe.isPresent(), BuiltInRegistries.ITEM.getKey(input) + " should dry on the rack");
        helper.assertTrue(rack.place(stack), BuiltInRegistries.ITEM.getKey(input) + " should go on the rack");
        rack.dry(recipe.get().value().getCookingTime());
        ItemStack dried = rack.items().get(0);
        helper.assertTrue(dried.is(expected), BuiltInRegistries.ITEM.getKey(input) + " should dry into "
                + BuiltInRegistries.ITEM.getKey(expected) + ", got " + dried);
        rack.takeAll();
    }

    /** Checks {@code brewed} crafts with water (in HarvestCraft's pot, with Food Core) into two {@code cup}. */
    private static void assertBrews(GameTestHelper helper, Item brewed, Item cup) {
        ServerLevel level = helper.getLevel();
        NonNullList<ItemStack> grid = NonNullList.withSize(9, ItemStack.EMPTY);
        grid.set(0, new ItemStack(brewed));
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)) {
            grid.set(1, firstIn(ModTags.Items.TOOL_POT));
            grid.set(2, firstIn(ModTags.Items.WATER));
        } else {
            grid.set(1, new ItemStack(Items.WATER_BUCKET));
        }
        CraftingInput input = CraftingInput.of(3, 3, grid);
        var crafted = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        helper.assertTrue(crafted.isPresent(), BuiltInRegistries.ITEM.getKey(brewed) + " should brew with water");
        ItemStack result = crafted.get().value().assemble(input, level.registryAccess());
        helper.assertTrue(result.is(cup) && result.getCount() == 2, BuiltInRegistries.ITEM.getKey(brewed) + " should brew into two "
                + BuiltInRegistries.ITEM.getKey(cup) + ", got " + result);
    }

    private static ItemStack firstIn(TagKey<Item> tag) {
        return BuiltInRegistries.ITEM.getTag(tag).flatMap(set -> set.stream().findFirst()).map(holder -> new ItemStack(holder.value()))
                .orElse(ItemStack.EMPTY);
    }
}
