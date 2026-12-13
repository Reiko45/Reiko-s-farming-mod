package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.drinks.Drinks;
import io.github.reiko45.reikosfarming.liqueur.InfusingRecipe;
import io.github.reiko45.reikosfarming.liqueur.InfusionJarBlock;
import io.github.reiko45.reikosfarming.liqueur.InfusionJarBlockEntity;
import io.github.reiko45.reikosfarming.liqueur.LiqueurColor;
import io.github.reiko45.reikosfarming.liqueur.Liqueurs;
import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.tea.TeaAndCoffee;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for the Infusion Jar and the liqueurs steeped in it. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LiqueurTests {
    private static final BlockPos JAR = new BlockPos(2, 1, 2);
    /** Plenty of time to steep, whatever the light. */
    private static final int LONG_ENOUGH = 1_000_000;

    private LiqueurTests() {
    }

    @GameTest(template = "empty")
    public static void jarSteepsSpiritAndFlavorIntoLiqueur(GameTestHelper helper) {
        InfusionJarBlockEntity jar = placeJar(helper);
        helper.assertTrue(jar.status() == InfusionJarBlockEntity.Status.EMPTY, "a new jar is empty");
        helper.assertTrue(jar.add(new ItemStack(Items.DIRT), false) == InfusionJarBlockEntity.Added.NOT_USED, "dirt doesn't steep");
        helper.assertTrue(jar.add(new ItemStack(Items.SUGAR), false) == InfusionJarBlockEntity.Added.SWEETENER, "sugar goes in");
        helper.assertTrue(jar.status() == InfusionJarBlockEntity.Status.NEEDS_SPIRIT, "sugar alone needs a spirit");
        for (int i = 0; i < 2; i++) {
            helper.assertTrue(jar.add(new ItemStack(Distilling.BRANDY.get()), false) == InfusionJarBlockEntity.Added.SPIRIT, "Brandy goes in");
        }
        helper.assertTrue(jar.add(new ItemStack(Distilling.SCHNAPPS.get()), false) == InfusionJarBlockEntity.Added.NO_ROOM,
                "one spirit at a time");
        helper.assertTrue(jar.status() == InfusionJarBlockEntity.Status.WAITING, "spirit and sugar make nothing yet");
        helper.assertBlockProperty(JAR, InfusionJarBlock.FILL, 2);
        helper.assertBlockProperty(JAR, InfusionJarBlock.COLOR, LiqueurColor.CLEAR);

        helper.assertTrue(jar.add(new ItemStack(TeaAndCoffee.ROASTED_COFFEE_BEANS.get()), false) == InfusionJarBlockEntity.Added.FLAVOR,
                "roasted coffee beans are a flavor");
        helper.assertTrue(jar.status() == InfusionJarBlockEntity.Status.NEEDS_MORE, "one flavor for two bottles isn't enough");
        helper.assertBlockProperty(JAR, InfusionJarBlock.COLOR, LiqueurColor.DARK);
        jar.steep(LONG_ENOUGH);
        helper.assertFalse(jar.isFinished(), "it doesn't steep short of flavor");
        jar.add(new ItemStack(TeaAndCoffee.ROASTED_COFFEE_BEANS.get()), false);
        helper.assertTrue(jar.status() == InfusionJarBlockEntity.Status.NEEDS_MORE, "nor short of sugar");
        jar.add(new ItemStack(Items.SUGAR), false);
        helper.assertTrue(jar.status() == InfusionJarBlockEntity.Status.STEEPING, "now it steeps");
        InfusingRecipe recipe = jar.currentRecipe().orElseThrow();
        jar.steep(recipe.steepTime() / 2 - 1);
        helper.assertFalse(jar.isFinished(), "not done in half its time, even in the dark");
        jar.steep(LONG_ENOUGH);
        helper.assertTrue(jar.status() == InfusionJarBlockEntity.Status.READY, "the liqueur should be ready");
        helper.assertTrue(jar.add(new ItemStack(Distilling.BRANDY.get()), false) == InfusionJarBlockEntity.Added.FINISHED, "take it out first");
        helper.assertTrue(jar.getFlavor().isEmpty() && jar.getSweetener().isEmpty(), "the beans and sugar are used up");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.useBlock(JAR, player);
        helper.assertTrue(player.getInventory().countItem(Liqueurs.COFFEE_LIQUEUR.get()) == 2, "two Coffee Liqueur come out");
        helper.assertTrue(jar.status() == InfusionJarBlockEntity.Status.EMPTY, "and the jar is empty");
        helper.assertBlockProperty(JAR, InfusionJarBlock.FILL, 0);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void honeyAndMapleSweetenTheirOwnLiqueurs(GameTestHelper helper) {
        InfusionJarBlockEntity jar = placeJar(helper);
        jar.add(new ItemStack(Distilling.MOONSHINE.get()), false);
        jar.add(new ItemStack(Items.HONEY_BOTTLE), false);
        helper.assertTrue(jar.status() == InfusionJarBlockEntity.Status.STEEPING, "honey liqueur needs no sugar");
        helper.assertBlockProperty(JAR, InfusionJarBlock.COLOR, LiqueurColor.GOLD);
        jar.steep(LONG_ENOUGH);
        ItemStack liqueur = jar.takeLiqueur();
        helper.assertTrue(liqueur.is(Liqueurs.HONEY_LIQUEUR.get()) && liqueur.getCount() == 1, "Moonshine and honey make Honey Liqueur");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(JAR)).inflate(2)).stream()
                .anyMatch(item -> item.getItem().is(Items.GLASS_BOTTLE)), "the honey's bottle pops out of the jar");

        // Cream liqueur is whiskey and milk.
        jar.add(new ItemStack(Distilling.WHISKEY.get()), false);
        helper.assertTrue(jar.add(new ItemStack(Items.HONEY_BOTTLE), true) == InfusionJarBlockEntity.Added.FLAVOR, "honey would go in");
        jar.add(new ItemStack(MilkingParlor.MILK_BOTTLE.get()), false);
        jar.add(new ItemStack(Items.SUGAR), false);
        helper.assertTrue(jar.currentRecipe().map(recipe -> recipe.result().is(Liqueurs.CREAM_LIQUEUR.get())).orElse(false),
                "whiskey and milk make Cream Liqueur");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void liqueurIsAsGoodAsWhatWentIn(GameTestHelper helper) {
        // A gold spirit with gold berries steeps into gold liqueur; with plain berries into silver.
        helper.assertTrue(steep(helper, Quality.GOLD, Quality.GOLD) == Quality.GOLD, "gold and gold make gold");
        helper.assertTrue(steep(helper, Quality.GOLD, null) == Quality.SILVER, "gold and plain make silver");
        helper.assertTrue(steep(helper, null, null) == null, "plain stays plain");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersFillTheJarAndTakeOnlyFinishedLiqueur(GameTestHelper helper) {
        InfusionJarBlockEntity jar = placeJar(helper);
        IItemHandler handler = jar.getItemHandler();
        helper.assertTrue(handler.insertItem(0, new ItemStack(Distilling.SCHNAPPS.get(), 8), false).getCount() == 7,
                "a hopper puts one bottle in at a time");
        handler.insertItem(0, new ItemStack(Items.SWEET_BERRIES, 3), false);
        handler.insertItem(0, new ItemStack(Items.SUGAR, 3), false);
        helper.assertTrue(jar.getFlavor().is(Items.SWEET_BERRIES) && jar.getSweetener().is(Items.SUGAR), "berries and sugar go in");
        helper.assertTrue(handler.extractItem(InfusionJarBlockEntity.SPIRIT, 1, false).isEmpty(), "a hopper leaves the steeping spirit");
        jar.steep(LONG_ENOUGH);
        ItemStack out = handler.extractItem(InfusionJarBlockEntity.SPIRIT, 1, false);
        helper.assertTrue(out.is(Liqueurs.BERRY_LIQUEUR.get()), "a hopper takes the finished Berry Liqueur, got " + out);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyLiqueurHasARecipeAndEffects(GameTestHelper helper) {
        List<InfusingRecipe> recipes = helper.getLevel().getRecipeManager().getAllRecipesFor(Liqueurs.INFUSING_TYPE.get()).stream()
                .map(holder -> holder.value()).toList();
        for (var liqueur : Liqueurs.ALL) {
            Item item = liqueur.get();
            helper.assertTrue(recipes.stream().filter(recipe -> recipe.result().is(item)).count() == 1, "one recipe should make " + item);
            helper.assertTrue(new ItemStack(item).is(Liqueurs.LIQUEURS) && new ItemStack(item).is(Drinks.RACK_DRINKS),
                    item + " should be a liqueur that ages in a rack");
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            ItemStack left = new ItemStack(item).finishUsingItem(helper.getLevel(), player);
            helper.assertTrue(left.is(Items.GLASS_BOTTLE), item + " should leave its bottle");
            helper.assertTrue(player.getActiveEffects().size() == 2, item + " should give two effects");
        }
        helper.assertTrue(helper.getLevel().getRecipeManager().byKey(ReikosFarming.id("infusion_jar")).isPresent(), "the jar is craftable");
        helper.succeed();
    }

    // --- Helpers

    private static InfusionJarBlockEntity placeJar(GameTestHelper helper) {
        helper.setBlock(JAR, Liqueurs.INFUSION_JAR.get());
        return helper.getBlockEntity(JAR);
    }

    /** Steeps a Brandy of {@code spirit} quality with berries of {@code berries} quality, and returns the liqueur's quality. */
    private static Quality steep(GameTestHelper helper, Quality spirit, Quality berries) {
        InfusionJarBlockEntity jar = placeJar(helper);
        jar.takeAll();
        ItemStack brandy = new ItemStack(Distilling.BRANDY.get());
        ItemStack fruit = new ItemStack(Items.SWEET_BERRIES);
        jar.add(spirit == null ? brandy : CropQuality.withQuality(brandy, spirit), false);
        jar.add(berries == null ? fruit : CropQuality.withQuality(fruit, berries), false);
        jar.add(new ItemStack(Items.SUGAR), false);
        jar.steep(LONG_ENOUGH);
        ItemStack liqueur = jar.takeLiqueur();
        helper.assertTrue(liqueur.is(Liqueurs.BERRY_LIQUEUR.get()), "Brandy and berries should make Berry Liqueur, got " + liqueur);
        return CropQuality.get(liqueur);
    }
}
