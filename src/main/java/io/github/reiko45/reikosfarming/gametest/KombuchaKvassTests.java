package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.drinks.Drinks;
import io.github.reiko45.reikosfarming.drinks.Hangovers;
import io.github.reiko45.reikosfarming.drinks.Tipsiness;
import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.ferment.FermentationCrockBlockEntity;
import io.github.reiko45.reikosfarming.icehouse.IceHouse;
import io.github.reiko45.reikosfarming.keg.Kegs;
import io.github.reiko45.reikosfarming.kombucha.KombuchaAndKvass;
import io.github.reiko45.reikosfarming.tavern.BarkeepTrades;
import io.github.reiko45.reikosfarming.tea.TeaAndCoffee;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the Kombucha Mother, kombucha and its flavours from the crock, and kvass from bread. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class KombuchaKvassTests {
    private static final BlockPos CROCK = new BlockPos(2, 1, 2);
    private static final int LONG_ENOUGH = 1_000_000;

    private KombuchaKvassTests() {
    }

    // --- Kombucha

    @GameTest(template = "empty")
    public static void motherIsStartedFromTeaSugarAndVinegar(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CraftingInput grid = CraftingInput.of(3, 1, List.of(new ItemStack(TeaAndCoffee.TEA.get()), new ItemStack(Items.SUGAR),
                new ItemStack(Fermentation.VINEGAR.get())));
        ItemStack mother = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level)
                .map(holder -> holder.value().assemble(grid, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(mother.is(KombuchaAndKvass.KOMBUCHA_MOTHER.get()), "tea, sugar and vinegar should start a Kombucha Mother, got " + mother);
        helper.assertTrue(new ItemStack(TeaAndCoffee.TEA.get()).is(KombuchaAndKvass.KOMBUCHA_TEAS), "Tea makes kombucha");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void motherFermentsTeaAndGrowsAnother(GameTestHelper helper) {
        helper.setBlock(CROCK, Fermentation.CROCK.get());
        FermentationCrockBlockEntity crock = helper.getBlockEntity(CROCK);
        helper.assertTrue(crock.addIngredient(new ItemStack(TeaAndCoffee.TEA.get(), 4), false) == 4, "tea goes in the crock");
        helper.assertTrue(crock.status() == FermentationCrockBlockEntity.Status.WAITING, "tea waits for a mother, got " + crock.status());
        helper.assertTrue(crock.addSeasoning(new ItemStack(KombuchaAndKvass.KOMBUCHA_MOTHER.get()), false) == 1, "the mother goes in");
        helper.assertTrue(crock.status() == FermentationCrockBlockEntity.Status.FERMENTING, "tea and a mother ferment, with no water");
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getContents().is(KombuchaAndKvass.KOMBUCHA.get()) && crock.getContents().getCount() == 4,
                "four teas should make four Kombucha, got " + crock.getContents());
        helper.assertTrue(crock.getSeasoning().is(KombuchaAndKvass.KOMBUCHA_MOTHER.get()) && crock.getSeasoning().getCount() == 2,
                "the mother isn't used up: it grows another, got " + crock.getSeasoning());
        crock.takeResults();

        // The next batch starts on the same mothers, and they grow again.
        crock.addIngredient(new ItemStack(TeaAndCoffee.TEA.get(), 2), false);
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getContents().is(KombuchaAndKvass.KOMBUCHA.get()), "the mothers ferment the next batch");
        helper.assertTrue(crock.getSeasoning().getCount() == 3, "and grow a third, got " + crock.getSeasoning());
        crock.takeAll();

        // A full seasoning slot stays full.
        crock.addIngredient(new ItemStack(TeaAndCoffee.TEA.get()), false);
        crock.addSeasoning(new ItemStack(KombuchaAndKvass.KOMBUCHA_MOTHER.get(), 16), false);
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getSeasoning().getCount() == 16, "mothers stop growing at 16, got " + crock.getSeasoning());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void kombuchaTakesBerriesOrHoneyForASecondFerment(GameTestHelper helper) {
        helper.setBlock(CROCK, Fermentation.CROCK.get());
        FermentationCrockBlockEntity crock = helper.getBlockEntity(CROCK);
        crock.addIngredient(new ItemStack(KombuchaAndKvass.KOMBUCHA.get(), 3), false);
        helper.assertTrue(crock.addSeasoning(new ItemStack(Items.SWEET_BERRIES, 2), false) == 2, "sweet berries flavour kombucha");
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getContents().is(KombuchaAndKvass.BERRY_KOMBUCHA.get()) && crock.getContents().getCount() == 3,
                "kombucha and berries make Berry Kombucha, got " + crock.getContents());
        helper.assertTrue(crock.getSeasoning().getCount() == 1, "using one berry");
        crock.takeAll();

        crock.addIngredient(new ItemStack(KombuchaAndKvass.KOMBUCHA.get(), 2), false);
        crock.addSeasoning(new ItemStack(Items.HONEY_BOTTLE), false);
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getContents().is(KombuchaAndKvass.HONEY_KOMBUCHA.get()) && crock.getContents().getCount() == 2,
                "kombucha and honey make Honey Kombucha, got " + crock.getContents());
        helper.succeed();
    }

    // --- Kvass

    @GameTest(template = "empty")
    public static void breadAndSugarFermentIntoKvassInWater(GameTestHelper helper) {
        helper.setBlock(CROCK, Fermentation.CROCK.get());
        FermentationCrockBlockEntity crock = helper.getBlockEntity(CROCK);
        helper.assertTrue(crock.addIngredient(new ItemStack(Items.BREAD, 4), false) == 4, "bread goes in the crock");
        helper.assertTrue(crock.addSeasoning(new ItemStack(Items.SUGAR, 2), false) == 2, "sugar goes in beside it");
        helper.assertTrue(crock.status() == FermentationCrockBlockEntity.Status.NEEDS_BRINE, "kvass needs water, got " + crock.status());
        crock.fillWithWater();
        helper.assertTrue(crock.status() == FermentationCrockBlockEntity.Status.FERMENTING, "with water it ferments");
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getContents().is(KombuchaAndKvass.KVASS.get()) && crock.getContents().getCount() == 4,
                "four bread should make four Kvass, got " + crock.getContents());
        helper.assertTrue(crock.getSeasoning().getCount() == 1, "using one sugar");
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED)) {
            Item raisins = MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "raisinsitem");
            helper.assertTrue(new ItemStack(raisins).is(KombuchaAndKvass.KVASS_SWEETENERS), "HarvestCraft's raisins sweeten kvass");
        }
        helper.succeed();
    }

    // --- The drinks

    @GameTest(template = "empty")
    public static void kombuchaSettlesTheStomachAndBothCureAHangover(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.addEffect(new MobEffectInstance(MobEffects.HUNGER, 600));
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 600));
        ItemStack left = new ItemStack(KombuchaAndKvass.BERRY_KOMBUCHA.get()).finishUsingItem(helper.getLevel(), player);
        helper.assertTrue(left.isEmpty(), "kombucha comes in no bottle, left " + left);
        helper.assertFalse(player.hasEffect(MobEffects.HUNGER) || player.hasEffect(MobEffects.POISON), "kombucha settles Hunger and Poison");
        helper.assertTrue(player.hasEffect(MobEffects.DIG_SPEED) && player.hasEffect(MobEffects.MOVEMENT_SPEED), "Berry Kombucha gives Haste and Speed");

        Player other = helper.makeMockPlayer(GameType.SURVIVAL);
        new ItemStack(KombuchaAndKvass.KVASS.get()).finishUsingItem(helper.getLevel(), other);
        helper.assertTrue(other.hasEffect(MobEffects.MOVEMENT_SPEED), "kvass gives Speed");

        for (var item : List.of(KombuchaAndKvass.KOMBUCHA, KombuchaAndKvass.BERRY_KOMBUCHA, KombuchaAndKvass.HONEY_KOMBUCHA, KombuchaAndKvass.KVASS)) {
            ItemStack stack = new ItemStack(item.get());
            helper.assertTrue(stack.is(KombuchaAndKvass.LOW_ALCOHOL_DRINKS) && stack.is(Drinkware.MUG_DRINKS) && stack.is(Kegs.KEG_DRINKS)
                    && stack.is(IceHouse.CHILLABLE_DRINKS), item.getId() + " should pour into a Mug, keep in a Keg and chill");
            helper.assertTrue(Hangovers.cures(stack), item.getId() + " should cure a hangover");
            helper.assertFalse(stack.is(Drinks.RACK_DRINKS) || stack.is(Drinks.ALCOHOLIC_DRINKS),
                    item.getId() + " is a light drink: it doesn't age on a rack and isn't counted with the alcohol");
        }
        helper.assertTrue(new ItemStack(KombuchaAndKvass.HONEY_KOMBUCHA.get()).is(KombuchaAndKvass.C_KOMBUCHA)
                && new ItemStack(KombuchaAndKvass.KVASS.get()).is(KombuchaAndKvass.C_KVASS), "the c:drinks tags");
        helper.assertTrue(Tipsiness.units(new ItemStack(KombuchaAndKvass.KVASS.get())) == 1, "kvass is one unit");
        helper.assertTrue(Tipsiness.units(new ItemStack(KombuchaAndKvass.KOMBUCHA.get())) == 0, "kombucha has no alcohol to speak of");
        helper.assertTrue(Drinkware.colorOf(KombuchaAndKvass.KVASS.get()) != Drinkware.colorOf(KombuchaAndKvass.KOMBUCHA.get()),
                "kvass and kombucha have colours of their own in a mug");
        helper.assertTrue(BarkeepTrades.wantedDrinks(helper.getLevel(), List.of(KombuchaAndKvass.LOW_ALCOHOL_DRINKS)).isEmpty(),
                "the Barkeep doesn't buy light drinks");
        helper.succeed();
    }
}
