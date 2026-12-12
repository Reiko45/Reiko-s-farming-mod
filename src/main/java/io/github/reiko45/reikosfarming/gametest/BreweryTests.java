package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.brewing.AleCaskBlock;
import io.github.reiko45.reikosfarming.brewing.AleCaskBlockEntity;
import io.github.reiko45.reikosfarming.brewing.BrewKettleBlock;
import io.github.reiko45.reikosfarming.brewing.BrewKettleBlockEntity;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.brewing.CaskContents;
import io.github.reiko45.reikosfarming.cellar.CellarThermometerBlock;
import io.github.reiko45.reikosfarming.cellar.CellarThermometerBlockEntity;
import io.github.reiko45.reikosfarming.cellar.RootCellars;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import io.github.reiko45.reikosfarming.mill.GrainMillBlockEntity;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.vineyard.GrapeTrellisBlock;
import io.github.reiko45.reikosfarming.vineyard.VineKind;
import io.github.reiko45.reikosfarming.vineyard.Vineyard;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for the brewery: hops on trellises, Sprouted Grain and Malt, the Brew Kettle and the Ale Cask. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BreweryTests {
    private static final BlockPos SOIL = new BlockPos(2, 0, 2);
    private static final BlockPos LOWER = new BlockPos(2, 1, 2);
    private static final BlockPos UPPER = new BlockPos(2, 2, 2);
    private static final BlockPos FIRE = new BlockPos(2, 1, 2);
    private static final BlockPos KETTLE = new BlockPos(2, 2, 2);
    private static final BlockPos CASK = new BlockPos(3, 2, 2);
    private static final BlockPos MILL = new BlockPos(2, 1, 2);
    /** The little root cellar of {@link #buildCellar}: its thermometer, and a corner inside it. */
    private static final BlockPos THERMOMETER = new BlockPos(2, 1, 1);
    private static final BlockPos CELLAR_CORNER = new BlockPos(3, 1, 3);
    private static final int SKY = 40;

    private BreweryTests() {
    }

    // --- Hops

    @GameTest(template = "empty")
    public static void hopsGrowOnATrellisLikeGrapes(GameTestHelper helper) {
        helper.setBlock(SOIL, Blocks.FARMLAND);
        helper.setBlock(LOWER, Vineyard.GRAPE_TRELLIS.get());
        helper.setBlock(UPPER, Vineyard.GRAPE_TRELLIS.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Brewing.HOPS.get(), 2));
        helper.useBlock(LOWER, player);
        helper.assertBlockProperty(LOWER, GrapeTrellisBlock.VINE, VineKind.HOPS);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "planting should use one hop");
        helper.assertTrue(VineKind.HOPS.produce() == Brewing.HOPS.get(), "a hop bine should give this mod's hops, HarvestCraft has none");

        ServerLevel level = helper.getLevel();
        GrapeTrellisBlock trellis = Vineyard.GRAPE_TRELLIS.get();
        BlockPos lower = helper.absolutePos(LOWER);
        for (int i = 0; i < GrapeTrellisBlock.MAX_AGE; i++) {
            trellis.performBonemeal(level, level.getRandom(), lower, level.getBlockState(lower));
        }
        helper.assertTrue(RightClickHarvest.isRipeHarvestableCrop(level.getBlockState(lower)), "ripe hops should be right-click harvestable");
        helper.assertTrue(GrapeTrellisBlock.climb(level, lower, level.getBlockState(lower)), "the bine should climb into the trellis above");
        helper.assertBlockProperty(UPPER, GrapeTrellisBlock.VINE, VineKind.HOPS);

        List<ItemStack> picked = new ArrayList<>();
        helper.assertTrue(GrapeTrellisBlock.harvest(level, lower, level.getBlockState(lower), null, picked::add), "ripe hops should come off");
        int hops = picked.stream().filter(stack -> stack.is(Brewing.HOPS.get())).mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(hops >= 2 && hops <= 3 && hops == picked.stream().mapToInt(ItemStack::getCount).sum(),
                "a picking should be 2 or 3 hops, got " + picked);
        helper.assertTrue(picked.stream().allMatch(ItemStack::isComponentsPatchEmpty), "hops aren't food, so they get no quality: " + picked);
        helper.assertBlockProperty(LOWER, GrapeTrellisBlock.VINE, VineKind.HOPS);
        helper.assertBlockProperty(LOWER, GrapeTrellisBlock.AGE, GrapeTrellisBlock.PICKED_AGE);

        helper.assertTrue(new ItemStack(Brewing.HOPS.get()).is(Vineyard.PLANTS_HOPS) && new ItemStack(Brewing.HOPS.get()).is(Brewing.BREWING_HOPS),
                "hops should plant bines and go in the kettle");
        helper.assertTrue(Almanac.entries(level).stream().anyMatch(entry -> entry.produce() == Brewing.HOPS.get() && entry.key().equals("hops")),
                "the Farmer's Almanac should have a page for hops");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fernsSometimesDropHopsButNotWhenSheared(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(LOWER);
        int hops = 0;
        for (int i = 0; i < 400; i++) {
            for (ItemStack stack : Block.getDrops(Blocks.FERN.defaultBlockState(), level, pos, null)) {
                if (stack.is(Brewing.HOPS.get())) {
                    hops += stack.getCount();
                }
            }
        }
        // About 32 times in 400 at the default 8%.
        helper.assertTrue(hops > 0, "400 ferns should give some hops");
        for (int i = 0; i < 200; i++) {
            for (ItemStack stack : Block.getDrops(Blocks.FERN.defaultBlockState(), level, pos, null, null, new ItemStack(Items.SHEARS))) {
                helper.assertFalse(stack.is(Brewing.HOPS.get()), "a fern cut with shears drops only the fern");
            }
        }
        for (int i = 0; i < 200; i++) {
            for (ItemStack stack : Block.getDrops(Blocks.SHORT_GRASS.defaultBlockState(), level, pos, null)) {
                helper.assertFalse(stack.is(Brewing.HOPS.get()), "grass shouldn't drop hops");
            }
        }
        helper.succeed();
    }

    // --- Malt

    @GameTest(template = "empty")
    public static void grainSproutsAndMillsIntoMalt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RecipeHolder<?> holder = level.getRecipeManager().byKey(ReikosFarming.id("sprouted_grain")).orElse(null);
        helper.assertTrue(holder != null && holder.value() instanceof CraftingRecipe, "there should be a Sprouted Grain crafting recipe");
        CraftingRecipe recipe = (CraftingRecipe) holder.value();
        List<ItemStack> grid = new ArrayList<>();
        grid.add(new ItemStack(Items.WATER_BUCKET));
        for (int i = 0; i < 8; i++) {
            grid.add(new ItemStack(Items.WHEAT));
        }
        CraftingInput input = CraftingInput.of(3, 3, grid);
        helper.assertTrue(recipe.matches(input, level), "a water bucket and eight wheat should sprout");
        ItemStack sprouted = recipe.assemble(input, level.registryAccess());
        helper.assertTrue(sprouted.is(Brewing.SPROUTED_GRAIN.get()) && sprouted.getCount() == 8, "it should make 8 Sprouted Grain, got " + sprouted);
        helper.assertTrue(recipe.getRemainingItems(input).stream().anyMatch(stack -> stack.is(Items.BUCKET)), "the bucket should come back");
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            for (String grain : List.of("barleyitem", "oatsitem", "ryeitem")) {
                Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, grain));
                helper.assertTrue(new ItemStack(item).is(Brewing.MALTING_GRAINS), "HarvestCraft's " + grain + " should sprout for malt");
            }
        }

        helper.setBlock(MILL, Milling.GRAIN_MILL.get());
        GrainMillBlockEntity mill = helper.getBlockEntity(MILL);
        helper.assertTrue(mill.addGrain(new ItemStack(Brewing.SPROUTED_GRAIN.get(), 2)) == 2, "Sprouted Grain should go in the mill");
        helper.assertTrue(mill.grind(GrainMillBlockEntity.grindTime()) == GrainMillBlockEntity.Grind.GROUND, "it should grind");
        helper.assertTrue(mill.getFlour().is(Brewing.MALT.get()) && mill.getFlour().getCount() == 1,
                "a Sprouted Grain should grind into a Malt, got " + mill.getFlour());
        helper.succeed();
    }

    // --- The Brew Kettle

    @GameTest(template = "empty")
    public static void kettleBoilsWaterMaltAndHopsIntoWort(GameTestHelper helper) {
        BrewKettleBlockEntity kettle = placeKettle(helper, true);
        helper.assertTrue(kettle.boil(20) == BrewKettleBlockEntity.Boil.EMPTY, "an empty kettle has nothing to boil");
        helper.assertTrue(kettle.addWater(BrewKettleBlockEntity.WATER_PER_BATCH), "a bucket of water should go in");
        helper.assertBlockProperty(KETTLE, BrewKettleBlock.LOOK, BrewKettleBlock.Look.WATER);
        helper.assertFalse(kettle.addWater(BrewKettleBlockEntity.BOTTLE), "it holds only a bucket");
        helper.assertTrue(kettle.boil(20) == BrewKettleBlockEntity.Boil.NEEDS_MALT, "water alone isn't enough");
        helper.assertTrue(kettle.addIngredient(new ItemStack(Brewing.MALT.get(), 20), false) == BrewKettleBlockEntity.MAX_INPUT,
                "only " + BrewKettleBlockEntity.MAX_INPUT + " Malt should fit");
        helper.assertTrue(kettle.boil(20) == BrewKettleBlockEntity.Boil.NEEDS_HOPS, "it needs hops too");
        helper.assertTrue(kettle.addIngredient(new ItemStack(Items.WHEAT), false) == 0, "plain wheat doesn't brew");
        helper.assertTrue(kettle.addIngredient(new ItemStack(Brewing.HOPS.get(), 3), false) == 3, "hops should go in");

        int time = BrewKettleBlockEntity.boilTime();
        helper.assertTrue(kettle.boil(time - 1) == BrewKettleBlockEntity.Boil.BOILING, "it should still be boiling");
        helper.assertBlockProperty(KETTLE, BrewKettleBlock.BOILING, true);
        helper.assertBlockProperty(KETTLE, BrewKettleBlock.LOOK, BrewKettleBlock.Look.MASH);
        helper.assertTrue(kettle.boil(1) == BrewKettleBlockEntity.Boil.BREWED, "the batch should be done");
        helper.assertTrue(kettle.hasWort() && kettle.getWater() == 0, "the water should have become wort");
        helper.assertTrue(kettle.getMalt().getCount() == BrewKettleBlockEntity.MAX_INPUT - BrewKettleBlockEntity.MALT_PER_BATCH
                && kettle.getHops().getCount() == 3 - BrewKettleBlockEntity.HOPS_PER_BATCH, "a batch should use 4 Malt and 1 Hops");
        helper.assertTrue(kettle.getSpentGrain().is(Brewing.SPENT_GRAIN.get()) && kettle.getSpentGrain().getCount() == 1,
                "it should leave a Spent Grain");
        helper.assertBlockProperty(KETTLE, BrewKettleBlock.LOOK, BrewKettleBlock.Look.WORT);
        helper.assertTrue(kettle.boil(time) == BrewKettleBlockEntity.Boil.WORT_WAITING, "the wort has to come out before the next batch");
        helper.assertFalse(kettle.addWater(BrewKettleBlockEntity.WATER_PER_BATCH), "no water on top of the wort");
        helper.assertTrue(signal(helper, KETTLE) == 15, "comparators read 15 while wort waits");

        // No fire, no boiling.
        kettle.takeWort();
        kettle.addWater(BrewKettleBlockEntity.WATER_PER_BATCH);
        helper.setBlock(FIRE, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        helper.assertTrue(kettle.boil(time) == BrewKettleBlockEntity.Boil.COLD, "an unlit campfire shouldn't boil it");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void playersFillTheKettleAndScoopOutTheWort(GameTestHelper helper) {
        BrewKettleBlockEntity kettle = placeKettle(helper, true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, PotionContents.createItemStack(Items.POTION, Potions.WATER));
        helper.useBlock(KETTLE, player);
        helper.assertTrue(kettle.getWater() == BrewKettleBlockEntity.BOTTLE && player.getMainHandItem().is(Items.GLASS_BOTTLE),
                "a water bottle should pour in a quarter bucket");
        kettle.addWater(BrewKettleBlockEntity.WATER_PER_BATCH - BrewKettleBlockEntity.BOTTLE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Brewing.MALT.get(), 4));
        helper.useBlock(KETTLE, player);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Brewing.HOPS.get(), 1));
        helper.useBlock(KETTLE, player);
        helper.assertTrue(player.getMainHandItem().isEmpty() && kettle.getMalt().getCount() == 4 && kettle.getHops().getCount() == 1,
                "the malt and hops should go in");
        helper.assertTrue(kettle.boil(BrewKettleBlockEntity.boilTime()) == BrewKettleBlockEntity.Boil.BREWED, "it should brew");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        helper.useBlock(KETTLE, player);
        helper.assertTrue(player.getMainHandItem().is(Brewing.WORT_BUCKET.get()), "an empty bucket should scoop out the wort");
        helper.assertFalse(kettle.hasWort(), "the wort should be gone");
        helper.assertBlockProperty(KETTLE, BrewKettleBlock.LOOK, BrewKettleBlock.Look.EMPTY);

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(KETTLE, player);
        helper.assertTrue(player.getInventory().countItem(Brewing.SPENT_GRAIN.get()) == 1 && kettle.getSpentGrain().isEmpty(),
                "an empty hand should take the Spent Grain");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersAndPipesFillTheKettle(GameTestHelper helper) {
        BrewKettleBlockEntity kettle = placeKettle(helper, true);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(KETTLE);
        IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
        IFluidHandler fluids = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.NORTH);
        helper.assertTrue(items != null && fluids != null, "the kettle should take items and water");

        helper.assertTrue(items.insertItem(BrewKettleBlockEntity.MALT, new ItemStack(Brewing.MALT.get(), 4), false).isEmpty(), "malt should go in");
        helper.assertTrue(items.insertItem(BrewKettleBlockEntity.HOPS, new ItemStack(Brewing.HOPS.get()), false).isEmpty(), "hops should go in");
        helper.assertTrue(items.insertItem(BrewKettleBlockEntity.MALT, new ItemStack(Items.WHEAT), false).getCount() == 1, "wheat shouldn't");
        helper.assertTrue(fluids.fill(new FluidStack(Fluids.LAVA, 1000), IFluidHandler.FluidAction.EXECUTE) == 0, "it takes only water");
        helper.assertTrue(fluids.fill(new FluidStack(Fluids.WATER, 1500), IFluidHandler.FluidAction.EXECUTE) == 1000, "it holds a bucket of water");
        helper.assertTrue(fluids.drain(1000, IFluidHandler.FluidAction.EXECUTE).isEmpty(), "nothing drains out");

        helper.assertTrue(kettle.boil(BrewKettleBlockEntity.boilTime()) == BrewKettleBlockEntity.Boil.BREWED, "it should brew");
        helper.assertTrue(items.extractItem(BrewKettleBlockEntity.MALT, 1, false).isEmpty(), "hoppers can't take the malt back");
        helper.assertTrue(items.extractItem(BrewKettleBlockEntity.SPENT, 1, false).is(Brewing.SPENT_GRAIN.get()), "hoppers take the Spent Grain");
        helper.succeed();
    }

    // --- The Ale Cask

    @GameTest(template = "empty")
    public static void wortRunsIntoACaskBesideTheKettle(GameTestHelper helper) {
        BrewKettleBlockEntity kettle = placeKettle(helper, true);
        brew(kettle);
        helper.assertFalse(kettle.pourIntoCask(), "with no cask beside it the wort stays put");
        helper.setBlock(CASK, Brewing.ALE_CASK.get());
        AleCaskBlockEntity cask = helper.getBlockEntity(CASK);
        helper.assertTrue(kettle.pourIntoCask(), "the wort should run into the cask");
        helper.assertFalse(kettle.hasWort(), "the kettle should be empty");
        helper.assertTrue(cask.getStage() == AleCaskBlock.Stage.FERMENTING && cask.getBottles() == AleCaskBlockEntity.BOTTLES_PER_BUCKET,
                "the cask should hold " + AleCaskBlockEntity.BOTTLES_PER_BUCKET + " bottles of fermenting wort");
        helper.assertBlockProperty(CASK, AleCaskBlock.STAGE, AleCaskBlock.Stage.FERMENTING);

        // A full cask takes no more: the wort waits in the kettle.
        while (cask.addWort()) {
            helper.assertTrue(cask.getBottles() <= AleCaskBlockEntity.capacity(), "the cask shouldn't overfill");
        }
        brew(kettle);
        helper.assertFalse(kettle.pourIntoCask(), "a full cask takes no more wort");
        helper.assertTrue(kettle.hasWort(), "the wort should wait in the kettle");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void caskFermentsAgesAndFillsBottles(GameTestHelper helper) {
        helper.setBlock(CASK, Brewing.ALE_CASK.get());
        AleCaskBlockEntity cask = helper.getBlockEntity(CASK);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        helper.useBlock(CASK, player);
        helper.assertTrue(player.getMainHandItem().is(Items.GLASS_BOTTLE), "there's nothing to draw from an empty cask");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Brewing.WORT_BUCKET.get()));
        helper.useBlock(CASK, player);
        helper.assertTrue(player.getMainHandItem().is(Items.BUCKET), "pouring the wort should give the bucket back");
        helper.assertTrue(cask.getStage() == AleCaskBlock.Stage.FERMENTING, "the wort should ferment");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        helper.useBlock(CASK, player);
        helper.assertTrue(player.getMainHandItem().is(Items.GLASS_BOTTLE), "fermenting wort isn't ale yet");

        cask.ferment(ticksFor(cask, AleCaskBlockEntity.fermentTime()));
        helper.assertTrue(cask.getStage() == AleCaskBlock.Stage.ALE, "the wort should have turned to ale, is " + cask.getStage());
        helper.assertBlockProperty(CASK, AleCaskBlock.STAGE, AleCaskBlock.Stage.ALE);
        helper.assertFalse(cask.addWort(), "no new wort on top of ale");
        helper.useBlock(CASK, player);
        helper.assertTrue(player.getMainHandItem().is(Brewing.ALE.get()), "a bottle should fill with Ale");
        helper.assertTrue(cask.getBottles() == AleCaskBlockEntity.BOTTLES_PER_BUCKET - 1, "three bottles should be left");

        cask.ferment(ticksFor(cask, AleCaskBlockEntity.agingTime()));
        helper.assertTrue(cask.getStage() == AleCaskBlock.Stage.AGED, "the ale should have aged, is " + cask.getStage());
        helper.assertBlockProperty(CASK, AleCaskBlock.STAGE, AleCaskBlock.Stage.AGED);
        for (int i = 0; i < AleCaskBlockEntity.BOTTLES_PER_BUCKET - 1; i++) {
            helper.assertTrue(cask.drawOff().is(Brewing.AGED_ALE.get()), "the rest should be Aged Ale");
        }
        helper.assertTrue(cask.getStage() == AleCaskBlock.Stage.EMPTY && cask.getBottles() == 0, "the last bottle empties the cask");
        helper.assertBlockProperty(CASK, AleCaskBlock.STAGE, AleCaskBlock.Stage.EMPTY);
        helper.assertTrue(cask.addWort(), "an empty cask takes new wort");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void caskWorksFasterInTheDarkAndFasterStillInARootCellar(GameTestHelper helper) {
        CellarThermometerBlockEntity thermometer = buildCellar(helper);
        helper.setBlock(CELLAR_CORNER, Brewing.ALE_CASK.get());
        AleCaskBlockEntity cask = helper.getBlockEntity(CELLAR_CORNER);
        cask.addWort();
        double speed = Config.ROOT_CELLAR_AGING_SPEED.get();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(cask.inCellar(), "waiting for the cellar to go dark"))
                .thenExecute(() -> {
                    helper.assertTrue(thermometer.rescan().working(), "the room should be a root cellar");
                    helper.assertTrue(cask.inRootCellar(), "the cask should know it's in a root cellar");
                    helper.assertTrue(cask.speed() == 2 * speed, "in a dark root cellar it should work " + 2 * speed + " times as fast, got "
                            + cask.speed());
                    float before = cask.getProgress();
                    cask.ferment(50);
                    helper.assertTrue(Math.abs(cask.getProgress() - before - 50 * 2 * speed) < 0.01, "50 ticks should count "
                            + 50 * 2 * speed + ", got " + (cask.getProgress() - before));
                    helper.setBlock(THERMOMETER, Blocks.AIR);
                    helper.assertFalse(cask.inRootCellar(), "with no thermometer it's just a dark room");
                    helper.assertTrue(cask.speed() == 2.0, "a dark room alone should double it, got " + cask.speed());
                })
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void aBrokenCaskKeepsItsAle(GameTestHelper helper) {
        helper.setBlock(CASK, Brewing.ALE_CASK.get());
        AleCaskBlockEntity cask = helper.getBlockEntity(CASK);
        cask.addWort();
        cask.addWort();
        cask.ferment(ticksFor(cask, AleCaskBlockEntity.fermentTime()));
        helper.assertTrue(signal(helper, CASK) == 8 * 15 / AleCaskBlockEntity.capacity(), "comparators read how full it is");
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(CASK);
        List<ItemStack> drops = Block.getDrops(level.getBlockState(pos), level, pos, cask);
        helper.assertTrue(drops.size() == 1 && drops.get(0).is(Brewing.ALE_CASK_ITEM.get()), "a cask should drop itself, got " + drops);
        CaskContents kept = drops.get(0).get(Brewing.CASK_CONTENTS.get());
        helper.assertTrue(kept != null && kept.stage() == AleCaskBlock.Stage.ALE && kept.bottles() == 8,
                "the cask should keep its 8 bottles of ale, got " + kept);

        // Placed again, it has its ale back and shows it.
        BlockPos ground = new BlockPos(0, 1, 0);
        helper.setBlock(ground, Blocks.STONE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack carried = drops.get(0);
        player.setItemInHand(InteractionHand.MAIN_HAND, carried);
        BlockPos groundAbs = helper.absolutePos(ground);
        carried.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(groundAbs).add(0, 0.5, 0), Direction.UP, groundAbs, false)));
        BlockPos placed = ground.above();
        helper.assertBlockPresent(Brewing.ALE_CASK.get(), placed);
        helper.assertBlockProperty(placed, AleCaskBlock.STAGE, AleCaskBlock.Stage.ALE);
        AleCaskBlockEntity moved = helper.getBlockEntity(placed);
        helper.assertTrue(moved.getStage() == AleCaskBlock.Stage.ALE && moved.getBottles() == 8, "the placed cask should hold the ale");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aleGivesHasteAndTheBottleBack(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack ale = new ItemStack(Brewing.ALE.get());
        ItemStack left = ale.finishUsingItem(helper.getLevel(), player);
        helper.assertTrue(left.is(Items.GLASS_BOTTLE), "drinking ale should leave the bottle, got " + left);
        helper.assertTrue(player.hasEffect(MobEffects.DIG_SPEED), "ale should give Haste");

        Player other = helper.makeMockPlayer(GameType.SURVIVAL);
        new ItemStack(Brewing.AGED_ALE.get()).finishUsingItem(helper.getLevel(), other);
        helper.assertTrue(other.hasEffect(MobEffects.DIG_SPEED) && other.hasEffect(MobEffects.ABSORPTION), "aged ale gives Haste and Absorption");
        helper.assertTrue(other.getEffect(MobEffects.DIG_SPEED).getDuration() > player.getEffect(MobEffects.DIG_SPEED).getDuration(),
                "aged ale's Haste should last longer");
        helper.assertTrue(new ItemStack(Brewing.ALE.get()).is(Brewing.ALES), "ale should be in the ales tag");
        helper.succeed();
    }

    // --- Helpers

    /** A Brew Kettle on a campfire, lit or not. */
    private static BrewKettleBlockEntity placeKettle(GameTestHelper helper, boolean lit) {
        helper.setBlock(FIRE, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, lit));
        helper.setBlock(KETTLE, Brewing.BREW_KETTLE.get().defaultBlockState().setValue(BrewKettleBlock.FACING, Direction.NORTH));
        return helper.getBlockEntity(KETTLE);
    }

    /** Fills the kettle and boils a batch of wort in it. */
    private static void brew(BrewKettleBlockEntity kettle) {
        kettle.addWater(BrewKettleBlockEntity.WATER_PER_BATCH);
        kettle.addIngredient(new ItemStack(Brewing.MALT.get(), BrewKettleBlockEntity.MALT_PER_BATCH), false);
        kettle.addIngredient(new ItemStack(Brewing.HOPS.get(), BrewKettleBlockEntity.HOPS_PER_BATCH), false);
        kettle.boil(BrewKettleBlockEntity.boilTime());
    }

    /** Ticks that make {@code time} at the cask's speed where it stands. */
    private static int ticksFor(AleCaskBlockEntity cask, int time) {
        return (int) Math.ceil(time / cask.speed()) + 1;
    }

    private static int signal(GameTestHelper helper, BlockPos relative) {
        BlockPos pos = helper.absolutePos(relative);
        BlockState state = helper.getLevel().getBlockState(pos);
        return state.getAnalogOutputSignal(helper.getLevel(), pos);
    }

    /**
     * A little root cellar filling the test area, like {@link RootCellarTests}: a 3x3 room two blocks high in stone, with a
     * Cellar Thermometer on the north wall.
     */
    private static CellarThermometerBlockEntity buildCellar(GameTestHelper helper) {
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                for (int y = 4; y <= SKY; y++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
                }
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                helper.setBlock(new BlockPos(x, 3, z), Blocks.STONE);
                boolean wall = x == 0 || x == 4 || z == 0 || z == 4;
                for (int y = 1; y <= 2; y++) {
                    helper.setBlock(new BlockPos(x, y, z), wall ? Blocks.STONE : Blocks.AIR);
                }
            }
        }
        helper.setBlock(THERMOMETER, RootCellars.THERMOMETER.get().defaultBlockState().setValue(CellarThermometerBlock.FACING, Direction.SOUTH));
        return helper.getBlockEntity(THERMOMETER);
    }
}
