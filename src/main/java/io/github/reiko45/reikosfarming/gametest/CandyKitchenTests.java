package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.candy.Candy;
import io.github.reiko45.reikosfarming.candy.CandyPotBlock;
import io.github.reiko45.reikosfarming.candy.CandyPotBlockEntity;
import io.github.reiko45.reikosfarming.candy.CandyRecipe;
import io.github.reiko45.reikosfarming.candy.CandyTrayBlock;
import io.github.reiko45.reikosfarming.candy.CandyTrayBlockEntity;
import io.github.reiko45.reikosfarming.candy.CottonCandyItem;
import io.github.reiko45.reikosfarming.candy.CottonCandySpinnerBlock;
import io.github.reiko45.reikosfarming.candy.CottonCandySpinnerBlockEntity;
import io.github.reiko45.reikosfarming.candy.TrayLook;
import io.github.reiko45.reikosfarming.chocolate.ChocolateMaking;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.maple.MapleTapping;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the candy kitchen: boiling candy to its temperature, pouring, setting and cutting it, and cotton candy. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CandyKitchenTests {
    /** The pot stands on a campfire at the floor of the test, with its tray to the east. */
    private static final BlockPos POT = new BlockPos(2, 2, 2);
    private static final BlockPos TRAY = new BlockPos(3, 2, 2);

    private CandyKitchenTests() {
    }

    private static boolean foodCore() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE);
    }

    /** HarvestCraft's Caramel when its Food Core is there, otherwise this mod's. */
    private static Item caramel() {
        return foodCore() ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "caramelitem") : Candy.CARAMEL.get();
    }

    /** A fresh, empty Candy Pot on a campfire. */
    private static CandyPotBlockEntity pot(GameTestHelper helper, boolean lit) {
        helper.setBlock(POT, Blocks.AIR);
        helper.setBlock(POT.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, lit));
        helper.setBlock(POT, Candy.CANDY_POT.get());
        return helper.getBlockEntity(POT);
    }

    private static CandyTrayBlockEntity tray(GameTestHelper helper) {
        helper.setBlock(TRAY.below(), Blocks.STONE);
        helper.setBlock(TRAY, Candy.CANDY_TRAY.get());
        return helper.getBlockEntity(TRAY);
    }

    private static void fill(GameTestHelper helper, CandyPotBlockEntity pot, Item... items) {
        for (Item item : items) {
            helper.assertTrue(pot.put(new ItemStack(item)), item + " should go in the pot");
        }
    }

    /** Boils the pot until it reads {@code degrees} (or burns), for at most ten minutes. */
    private static void boilTo(CandyPotBlockEntity pot, double degrees) {
        for (int i = 0; i < 20 * 600 && pot.temperature() < degrees && !pot.isBurnt(); i++) {
            pot.boil(1);
        }
    }

    @GameTest(template = "empty")
    public static void caramelBoilsToItsTemperatureAndPoursGold(GameTestHelper helper) {
        CandyPotBlockEntity pot = pot(helper, true);
        CandyTrayBlockEntity tray = tray(helper);
        fill(helper, pot, Items.SUGAR, Items.SUGAR, Dairy.BUTTER.get(), Items.MILK_BUCKET);
        Optional<RecipeHolder<CandyRecipe>> recipe = pot.recipe();
        helper.assertTrue(recipe.isPresent() && recipe.get().value().result().is(caramel()) && recipe.get().value().temperature() == 118,
                "sugar, butter and milk make caramel at 118°C, got " + recipe);

        boilTo(pot, 100);
        helper.assertTrue(pot.isBoiling(), "it boils at 100°C, at " + pot.temperature());
        helper.assertBlockProperty(POT, CandyPotBlock.BUBBLING, true);
        helper.assertFalse(pot.isReady(), "it isn't ready at 100°C");
        helper.assertTrue(pot.pour() == CandyPotBlockEntity.Pour.NOT_READY, "nor will it pour");
        helper.assertTrue(pot.signal() == 0, "a comparator reads nothing yet");

        boilTo(pot, 118);
        helper.assertTrue(pot.signal() == 15, "a comparator reads 15 right at its temperature, reads " + pot.signal());
        helper.assertTrue(pot.pour() == CandyPotBlockEntity.Pour.POURED, "it pours into the tray beside it");
        helper.assertTrue(pot.isEmpty() && pot.heat() == CandyPotBlockEntity.AMBIENT, "the pot is empty and cool again");
        helper.assertBlockProperty(TRAY, CandyTrayBlock.LOOK, TrayLook.CARAMEL);
        helper.assertBlockProperty(TRAY, CandyTrayBlock.SET, false);

        // It sets in its time, and cuts into eight gold caramels.
        helper.assertTrue(tray.cut().isEmpty(), "it won't cut before it has set");
        tray.setFor(CandyTrayBlockEntity.setTime() - 1);
        helper.assertFalse(tray.isSet(), "not set a tick early");
        tray.setFor(1);
        helper.assertBlockProperty(TRAY, CandyTrayBlock.SET, true);
        ItemStack pieces = tray.cut();
        helper.assertTrue(pieces.is(caramel()) && pieces.getCount() == 8, "eight caramels, got " + pieces);
        helper.assertTrue(pieces.get(ModRegistries.QUALITY.get()) == Quality.GOLD, "poured right on, they're gold, got "
                + pieces.get(ModRegistries.QUALITY.get()));
        helper.assertBlockProperty(TRAY, CandyTrayBlock.LOOK, TrayLook.NONE);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pouringEarlyIsBronzeAndBoilingOnBurnsIt(GameTestHelper helper) {
        helper.assertTrue(CandyPotBlockEntity.qualityAt(118.0, 118) == Quality.GOLD, "right on is gold");
        helper.assertTrue(CandyPotBlockEntity.qualityAt(116.0, 118) == Quality.SILVER, "two off is silver");
        helper.assertTrue(CandyPotBlockEntity.qualityAt(121.5, 118) == Quality.BRONZE, "3.5 over is bronze");
        helper.assertTrue(CandyPotBlockEntity.qualityAt(113.0, 118) == null, "five off is plain");

        CandyPotBlockEntity pot = pot(helper, true);
        tray(helper);
        fill(helper, pot, Items.SUGAR, Items.SUGAR, Dairy.BUTTER.get());
        helper.assertTrue(pot.recipe().map(holder -> holder.value().result().is(Candy.TOFFEE.get())).orElse(false),
                "sugar and butter make toffee");
        boilTo(pot, 146);
        helper.assertTrue(pot.isReady() && pot.signal() == 5, "four degrees early it would pour bronze, reads " + pot.signal());

        // Left on the fire, it burns 10 degrees past its temperature.
        boilTo(pot, 200);
        helper.assertTrue(pot.isBurnt() && pot.contents().isEmpty(), "toffee boiled on burns, at " + pot.temperature());
        helper.assertFalse(pot.put(new ItemStack(Items.SUGAR)), "nothing goes in a burnt pot");
        helper.assertTrue(pot.pour() == CandyPotBlockEntity.Pour.EMPTY, "and there's nothing to pour");
        helper.assertTrue(pot.scrape() && !pot.isBurnt(), "it scrapes clean");
        helper.assertTrue(pot.put(new ItemStack(Items.SUGAR)), "and takes sugar again");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void offTheFireItStaysCoolAndGivesBackWhatsTakenOut(GameTestHelper helper) {
        CandyPotBlockEntity pot = pot(helper, false);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SUGAR, 2));
        helper.useBlock(POT, player);
        helper.useBlock(POT, player);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MILK_BUCKET));
        helper.useBlock(POT, player);
        helper.assertTrue(player.getMainHandItem().is(Items.BUCKET), "the milk's bucket comes back, has " + player.getMainHandItem());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Dairy.BUTTER.get()));
        helper.useBlock(POT, player);
        helper.assertTrue(pot.contents().size() == 4, "four things went in, got " + pot.contents());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        helper.useBlock(POT, player);
        helper.assertTrue(pot.contents().size() == 4 && player.getMainHandItem().getCount() == 1, "a stick doesn't go in");

        pot.boil(20 * 60);
        helper.assertTrue(pot.heat() == CandyPotBlockEntity.AMBIENT, "off the fire it doesn't heat, at " + pot.temperature());
        helper.assertTrue(pot.pour() == CandyPotBlockEntity.Pour.NOT_READY, "and won't pour");

        // Sneaking with an empty hand takes the last thing back (the butter), but milk out of a bucket is mixed in for good.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        helper.useBlock(POT, player);
        helper.assertTrue(player.getMainHandItem().is(Dairy.BUTTER.get()), "the butter comes back out");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(POT, player);
        helper.assertTrue(pot.contents().size() == 3, "the milk stays in, has " + pot.contents());

        // Sugar on its own isn't a candy, so it doesn't heat even over a fire.
        CandyPotBlockEntity sugar = pot(helper, true);
        fill(helper, sugar, Items.SUGAR);
        sugar.boil(20 * 60);
        helper.assertTrue(sugar.heat() == CandyPotBlockEntity.AMBIENT && sugar.recipe().isEmpty(), "plain sugar just sits there");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aRedstonePulsePoursIt(GameTestHelper helper) {
        CandyPotBlockEntity pot = pot(helper, true);
        CandyTrayBlockEntity tray = tray(helper);
        fill(helper, pot, MapleTapping.MAPLE_SYRUP.get(), MapleTapping.MAPLE_SYRUP.get());
        helper.assertTrue(pot.recipe().map(holder -> holder.value().result().is(Candy.MAPLE_CANDY.get())).orElse(false),
                "two maple syrups make maple candy");
        boilTo(pot, 112);
        helper.setBlock(POT.west(), Blocks.REDSTONE_BLOCK);
        helper.assertBlockProperty(POT, CandyPotBlock.POWERED, true);
        helper.assertFalse(tray.isEmpty(), "the pulse poured it");
        helper.assertBlockProperty(TRAY, CandyTrayBlock.LOOK, TrayLook.MAPLE_CANDY);
        // Next to ice it sets twice as fast.
        helper.setBlock(TRAY.east(), Blocks.PACKED_ICE);
        tray.setFor((CandyTrayBlockEntity.setTime() + 1) / 2);
        helper.assertTrue(tray.isSet(), "beside ice it sets in half the time");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyCandyHasItsOwnIngredients(GameTestHelper helper) {
        List<RecipeHolder<CandyRecipe>> recipes = helper.getLevel().getRecipeManager().getAllRecipesFor(Candy.CANDY_TYPE.get());
        helper.assertTrue(recipes.size() == 8, "eight candies, got " + recipes.size());
        for (RecipeHolder<CandyRecipe> recipe : recipes) {
            CandyPotBlockEntity pot = pot(helper, false);
            List<ItemStack> put = new ArrayList<>();
            for (var ingredient : recipe.value().ingredients()) {
                ItemStack first = ingredient.getItems()[0];
                put.add(first);
                helper.assertTrue(pot.put(first), first + " should go in for " + recipe.id());
            }
            helper.assertTrue(pot.recipe().map(RecipeHolder::id).orElse(null) == recipe.id(),
                    put + " should make " + recipe.id() + ", makes " + pot.recipe().map(RecipeHolder::id));
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cottonCandySpinsInItsDyedColour(GameTestHelper helper) {
        helper.setBlock(POT.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        helper.setBlock(POT, Candy.COTTON_CANDY_SPINNER.get());
        CottonCandySpinnerBlockEntity spinner = helper.getBlockEntity(POT);
        helper.assertTrue(spinner.turn() == CottonCandySpinnerBlockEntity.Turn.NO_SUGAR, "nothing to spin");
        helper.assertTrue(spinner.addSugar(new ItemStack(Items.SUGAR)), "sugar goes in");
        helper.assertFalse(spinner.addSugar(new ItemStack(Items.WHEAT)), "wheat doesn't");
        helper.assertTrue(spinner.turn() == CottonCandySpinnerBlockEntity.Turn.NO_FIRE, "no fire, no floss");

        helper.setBlock(POT.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        int red = DyeColor.RED.getTextureDiffuseColor() & 0xFFFFFF;
        helper.assertTrue(spinner.dye(red), "red dye colours it");
        for (int i = 1; i < CottonCandySpinnerBlockEntity.turnsNeeded(); i++) {
            helper.assertTrue(spinner.turn() == CottonCandySpinnerBlockEntity.Turn.TURNED, "turn " + i + " spins");
        }
        helper.assertTrue(spinner.turn() == CottonCandySpinnerBlockEntity.Turn.SPUN, "the last turn spins a sugar's worth");
        helper.assertBlockProperty(POT, CottonCandySpinnerBlock.FLOSS, 1);
        helper.assertFalse(spinner.dye(DyeColor.BLUE.getTextureDiffuseColor() & 0xFFFFFF), "spun floss keeps its colour");

        // A stick twirls it up.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK, 2));
        helper.useBlock(POT, player);
        helper.assertTrue(player.getInventory().countItem(Candy.COTTON_CANDY.get()) == 1, "a stick twirls up one cotton candy");
        ItemStack candy = player.getInventory().items.stream().filter(stack -> stack.is(Candy.COTTON_CANDY.get())).findFirst().orElseThrow();
        helper.assertTrue(CottonCandyItem.color(candy) == red, "it's red, is " + Integer.toHexString(CottonCandyItem.color(candy)));
        helper.assertBlockProperty(POT, CottonCandySpinnerBlock.FLOSS, 0);
        helper.assertTrue(spinner.color() == CottonCandyItem.DEFAULT_COLOR, "empty, it's back to pink");
        helper.assertTrue(CottonCandyItem.color(new ItemStack(Candy.COTTON_CANDY.get())) == CottonCandyItem.DEFAULT_COLOR,
                "plain cotton candy is pink");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void marshmallowsToastIntoSmoresAndCaramelCoatsApples(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager();
        var level = helper.getLevel();
        ItemStack toasted = recipes.getRecipeFor(RecipeType.CAMPFIRE_COOKING, new SingleRecipeInput(new ItemStack(Candy.MARSHMALLOW.get())), level)
                .map(holder -> holder.value().getResultItem(level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(toasted.is(Candy.TOASTED_MARSHMALLOW.get()), "a marshmallow toasts over a campfire, got " + toasted);

        Item smore = foodCore() ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "smoresitem") : Candy.SMORE.get();
        CraftingInput smoreInput = CraftingInput.of(2, 2, List.of(new ItemStack(Items.COOKIE), new ItemStack(Candy.TOASTED_MARSHMALLOW.get()),
                new ItemStack(ChocolateMaking.MILK_CHOCOLATE.get()), new ItemStack(Items.COOKIE)));
        ItemStack made = recipes.getRecipeFor(RecipeType.CRAFTING, smoreInput, level)
                .map(holder -> holder.value().assemble(smoreInput, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(made.is(smore), "a toasted marshmallow, chocolate and two cookies make a s'more, got " + made);

        Item apple = foodCore() ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "caramelappleitem") : Candy.CARAMEL_APPLE.get();
        CraftingInput appleInput = CraftingInput.of(3, 1, List.of(new ItemStack(Items.APPLE), new ItemStack(Candy.CARAMEL.get()),
                new ItemStack(Items.STICK)));
        made = recipes.getRecipeFor(RecipeType.CRAFTING, appleInput, level)
                .map(holder -> holder.value().assemble(appleInput, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(made.is(apple), "an apple, caramel and a stick make a caramel apple, got " + made);
        helper.assertTrue(new ItemStack(Candy.CARAMEL.get()).is(Candy.C_CARAMEL), "this mod's caramel is any mod's caramel");
        helper.succeed();
    }
}
