package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.MillTests.harvestCraftItem;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.distillery.CopperStillBlockEntity;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.ferment.FermentationCrockBlock;
import io.github.reiko45.reikosfarming.ferment.FermentationCrockBlockEntity;
import io.github.reiko45.reikosfarming.icehouse.IceHouse;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.vineyard.VineKind;
import io.github.reiko45.reikosfarming.vineyard.Vineyard;
import io.github.reiko45.reikosfarming.vineyard.WinePressBlockEntity;
import io.github.reiko45.reikosfarming.winery.Winery;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the winery: rosé and sparkling wines, a fruit wine from every juice, the press's own juices, Hard Cider and
 * Perry. They pass with and without HarvestCraft 2: with it, the juices are HarvestCraft's.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WineryTests {
    private static final BlockPos CROCK = new BlockPos(2, 1, 2);
    private static final BlockPos PRESS = new BlockPos(4, 1, 2);
    private static final BlockPos STILL = new BlockPos(2, 2, 4);
    /** Long enough for any batch, even out of a cellar. */
    private static final int LONG_ENOUGH = 10_000;

    private WineryTests() {
    }

    @GameTest(template = "empty")
    public static void aRedGrapeBlushesGreenGrapeJuiceIntoRose(GameTestHelper helper) {
        FermentationCrockBlockEntity crock = placeCrock(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(greenGrapeJuice(), 4));
        helper.useBlock(CROCK, player);
        // The red grapes would sour into vinegar on their own, but with juice in already they go in as the seasoning.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(VineKind.RED.produce(), 3));
        helper.useBlock(CROCK, player);
        helper.assertTrue(crock.getContents().is(greenGrapeJuice()) && crock.getContents().getCount() == 4, "the juice should stay in");
        helper.assertTrue(crock.getSeasoning().is(VineKind.RED.produce()) && crock.getSeasoning().getCount() == 3,
                "the red grapes should go in as the seasoning, got " + crock.getSeasoning());
        helper.assertTrue(crock.status() == FermentationCrockBlockEntity.Status.FERMENTING, "juice needs no brine");
        // Clicking the crock says what it's turning into, since the red grape changes that.
        String message = FermentationCrockBlock.statusMessage(crock).getString();
        helper.assertTrue(message.contains(new ItemStack(Winery.ROSE_WINE.get()).getHoverName().getString()),
                "the crock should say it's making Rosé, said: " + message);
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getContents().is(Winery.ROSE_WINE.get()) && crock.getContents().getCount() == 4,
                "four green grape juices and a red grape should make four Rosé, got " + crock.getContents());
        helper.assertTrue(crock.getSeasoning().getCount() == 2, "one red grape should be used up");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sugarMakesWhiteWineAndRoseSparkle(GameTestHelper helper) {
        FermentationCrockBlockEntity crock = placeCrock(helper);
        helper.assertTrue(crock.addIngredient(new ItemStack(Fermentation.WHITE_WINE.get(), 3), false) == 3, "white wine should go in");
        helper.assertTrue(crock.addSeasoning(new ItemStack(Items.SUGAR, 2), false) == 2, "sugar should go in as the seasoning");
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getContents().is(Winery.SPARKLING_WINE.get()) && crock.getContents().getCount() == 3,
                "white wine and a sugar should make Sparkling Wine, got " + crock.getContents());
        helper.assertTrue(crock.getSeasoning().getCount() == 1, "one sugar is used up");
        crock.takeResults();

        crock.addIngredient(new ItemStack(Winery.ROSE_WINE.get(), 2), false);
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getContents().is(Winery.SPARKLING_ROSE.get()) && crock.getContents().getCount() == 2,
                "rosé and a sugar should make Sparkling Rosé, got " + crock.getContents());
        crock.takeResults();

        // Without sugar, a wine left to ferment again only sours, sparkling or not.
        crock.addIngredient(new ItemStack(Winery.SPARKLING_WINE.get()), false);
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getContents().is(vinegar()), "sparkling wine without sugar should sour into vinegar");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pressedApplesMakeHardCiderAndPearsPerry(GameTestHelper helper) {
        WinePressBlockEntity press = placePress(helper);
        press.addFruit(new ItemStack(Items.APPLE, 3));
        pressOnce(press);
        Item appleJuice = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)
                ? harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "applejuiceitem")
                : Winery.APPLE_JUICE.get();
        helper.assertTrue(press.getJuice().is(appleJuice) && press.getJuice().getCount() == 2,
                "three apples should press into two of " + appleJuice + ", got " + press.getJuice());

        FermentationCrockBlockEntity crock = placeCrock(helper);
        helper.assertTrue(crock.addIngredient(press.takeJuice(), false) == 2, "apple juice should go in");
        helper.assertTrue(crock.status() == FermentationCrockBlockEntity.Status.FERMENTING, "juice needs no brine");
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getContents().is(Winery.CIDER.get()) && crock.getContents().getCount() == 2,
                "apple juice should ferment into Hard Cider, got " + crock.getContents());
        ItemStack cider = crock.takeResults();

        // Pears come from HarvestCraft 2 Trees; Food Extended presses them into its pear juice, else the press makes its own.
        Item pearJuice = Winery.PEAR_JUICE.get();
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.TREES)) {
            press.addFruit(new ItemStack(harvestCraftItem(HarvestCraftCompat.TREES, "pearitem"), 3));
            pressOnce(press);
            pearJuice = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED)
                    ? harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "pearjuiceitem")
                    : Winery.PEAR_JUICE.get();
            helper.assertTrue(press.getJuice().is(pearJuice), "pears should press into " + pearJuice + ", got " + press.getJuice());
        }
        crock.addIngredient(new ItemStack(pearJuice, 3), false);
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getContents().is(Winery.PERRY.get()) && crock.getContents().getCount() == 3,
                "pear juice should ferment into Perry, got " + crock.getContents());
        crock.takeResults();

        // HarvestCraft's sweet Apple Cider (only apples and sugar) ferments into Hard Cider too.
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED)) {
            crock.addIngredient(new ItemStack(harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "applecideritem")), false);
            crock.ferment(LONG_ENOUGH);
            helper.assertTrue(crock.getContents().is(Winery.CIDER.get()), "HarvestCraft's Apple Cider should ferment into Hard Cider");
            crock.takeResults();
        }

        // Cider left to ferment again sours into vinegar, like wine.
        crock.addIngredient(cider, false);
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getContents().is(vinegar()) && crock.getContents().getCount() == 2, "cider should sour into vinegar");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void thePressSqueezesVanillasFruitIntoJuice(GameTestHelper helper) {
        WinePressBlockEntity press = placePress(helper);
        boolean foodCore = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE);
        List<List<Item>> pressed = List.of(
                List.of(Items.SWEET_BERRIES, foodCore ? harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "sweetberryjuiceitem") : Winery.SWEET_BERRY_JUICE.get()),
                List.of(Items.GLOW_BERRIES, foodCore ? harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "glowberryjuiceitem") : Winery.GLOW_BERRY_JUICE.get()),
                List.of(Items.MELON_SLICE, foodCore ? harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "melonjuiceitem") : Winery.MELON_JUICE.get()));
        for (List<Item> pair : pressed) {
            press.addFruit(new ItemStack(pair.get(0), 3));
            pressOnce(press);
            helper.assertTrue(press.getJuice().is(pair.get(1)) && press.getJuice().getCount() == 2,
                    pair.get(0) + " should press into two of " + pair.get(1) + ", got " + press.getJuice());
            press.takeJuice();
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyJuiceFermentsIntoItsFruitWine(GameTestHelper helper) {
        FermentationCrockBlockEntity crock = placeCrock(helper);
        int fermented = 0;
        for (Winery.FruitWine wine : Winery.FRUIT_WINES) {
            Optional<Item> juice = BuiltInRegistries.ITEM.getTag(wine.juiceTag())
                    .flatMap(tag -> tag.stream().findFirst()).map(holder -> holder.value());
            helper.assertTrue(juice.isPresent() == wine.available(),
                    wine.name() + " juice should be in the game exactly when its wine shows in the tab");
            helper.assertTrue(Winery.hiddenFromTab(wine.item().get()) != wine.available(), wine.name() + " wine shows only when it can be made");
            if (juice.isEmpty()) {
                continue;
            }
            crock.addIngredient(new ItemStack(juice.get(), 2), false);
            crock.ferment(LONG_ENOUGH);
            helper.assertTrue(crock.getContents().is(wine.item().get()) && crock.getContents().getCount() == 2,
                    juice.get() + " should ferment into " + wine.item().getId() + ", got " + crock.getContents());
            crock.takeResults();
            fermented++;
        }
        int expected = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED) ? Winery.FRUIT_WINES.size() : 3;
        helper.assertTrue(fermented >= expected, "expected at least " + expected + " fruit wines, made " + fermented);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fruitWinesDistilIntoBrandyButCiderDoesNot(GameTestHelper helper) {
        helper.setBlock(STILL.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        helper.setBlock(STILL, Distilling.COPPER_STILL.get());
        CopperStillBlockEntity still = helper.getBlockEntity(STILL);
        for (Item wine : List.of(Winery.ROSE_WINE.get(), Winery.SPARKLING_WINE.get(), Winery.FRUIT_WINES.get(0).item().get())) {
            helper.assertTrue(still.recipeFor(new ItemStack(wine), ItemStack.EMPTY).map(recipe -> recipe.result().is(Distilling.BRANDY.get())).orElse(false),
                    wine + " should distil into Brandy");
        }
        helper.assertFalse(still.distils(new ItemStack(Winery.CIDER.get())), "cider isn't wine, so it doesn't make Brandy");
        helper.assertFalse(still.distils(new ItemStack(Winery.PERRY.get())), "nor does perry");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theDrinksAreTaggedForOtherModsAndMachines(GameTestHelper helper) {
        for (var item : Winery.WINES) {
            ItemStack wine = new ItemStack(item.get());
            helper.assertTrue(wine.is(Fermentation.WINES) && wine.is(common("drinks/wine")) && wine.is(Tags.Items.DRINKS),
                    item.getId() + " should be a wine and a drink");
            helper.assertTrue(wine.is(IceHouse.CHILLABLE_DRINKS), item.getId() + " should chill in an Ice Box");
            helper.assertTrue(wine.has(net.minecraft.core.component.DataComponents.FOOD), item.getId() + " should be drinkable");
        }
        for (Item sparkling : List.of(Winery.SPARKLING_WINE.get(), Winery.SPARKLING_ROSE.get())) {
            helper.assertTrue(new ItemStack(sparkling).is(common("drinks/sparkling_wine")), sparkling + " should be sparkling wine");
        }
        ItemStack cider = new ItemStack(Winery.CIDER.get());
        ItemStack perry = new ItemStack(Winery.PERRY.get());
        helper.assertTrue(cider.is(common("drinks/cider")) && perry.is(common("drinks/perry")), "cider and perry have their drink tags");
        helper.assertTrue(cider.is(Winery.CIDERS) && perry.is(Winery.CIDERS) && !cider.is(Fermentation.WINES),
                "cider and perry are ciders, not wines");
        helper.assertTrue(cider.is(IceHouse.CHILLABLE_DRINKS) && perry.is(Tags.Items.DRINKS), "cider chills, and perry is a drink");
        for (var juice : Winery.JUICES) {
            helper.assertTrue(new ItemStack(juice.get()).is(Tags.Items.DRINKS_JUICE) && new ItemStack(juice.get()).is(common("juices")),
                    juice.getId() + " should be a juice");
        }
        // Each wine's own effect is there.
        helper.assertTrue(hasEffect(Winery.ROSE_WINE.get(), MobEffects.LUCK), "Rosé brings Luck");
        helper.assertTrue(hasEffect(Winery.SPARKLING_WINE.get(), MobEffects.MOVEMENT_SPEED), "Sparkling Wine brings Speed");
        helper.assertTrue(hasEffect(Winery.CIDER.get(), MobEffects.ABSORPTION), "Hard Cider brings Absorption");
        helper.assertTrue(hasEffect(Winery.PERRY.get(), MobEffects.JUMP), "Perry brings Jump Boost");
        helper.assertTrue(ModRegistries.creativeTabItems().stream().anyMatch(item -> item.get() == Winery.SPARKLING_ROSE.get()),
                "the wines should be in the creative tab");
        helper.succeed();
    }

    // --- Helpers

    private static FermentationCrockBlockEntity placeCrock(GameTestHelper helper) {
        helper.setBlock(CROCK, Fermentation.CROCK.get());
        return helper.getBlockEntity(CROCK);
    }

    private static WinePressBlockEntity placePress(GameTestHelper helper) {
        helper.setBlock(PRESS, Vineyard.WINE_PRESS.get());
        return helper.getBlockEntity(PRESS);
    }

    /** Turns the press's screw until it squeezes a batch. */
    private static void pressOnce(WinePressBlockEntity press) {
        for (int i = 0; i < 64; i++) {
            if (press.turn() != WinePressBlockEntity.Turn.TURNED) {
                return;
            }
        }
    }

    /** Green grape juice: HarvestCraft's with Food Extended (the press makes that one then), otherwise this mod's. */
    private static Item greenGrapeJuice() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED)
                ? harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "greengrapejuiceitem")
                : Vineyard.GREEN_GRAPE_JUICE.get();
    }

    /** HarvestCraft's Vinegar when Food Core is there, otherwise this mod's. */
    private static Item vinegar() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)
                ? harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "vinegaritem")
                : Fermentation.VINEGAR.get();
    }

    private static boolean hasEffect(Item drink, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect) {
        var food = new ItemStack(drink).get(net.minecraft.core.component.DataComponents.FOOD);
        return food != null && food.effects().stream().anyMatch(possible -> possible.effect().is(effect));
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }
}
