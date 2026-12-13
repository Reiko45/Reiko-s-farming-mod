package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.brewing.AleCaskBlock;
import io.github.reiko45.reikosfarming.brewing.AleCaskBlockEntity;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.brewing.CaskContents;
import io.github.reiko45.reikosfarming.brewing.Wort;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.ferment.FermentationCrockBlock;
import io.github.reiko45.reikosfarming.ferment.FermentationCrockBlockEntity;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.tavern.RareYeast;
import io.github.reiko45.reikosfarming.tavern.Tavern;
import io.github.reiko45.reikosfarming.winery.Winery;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the Barkeep's rare yeasts: pitched into a Fermentation Crock or an Ale Cask, they make the batch faster and better.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RareYeastTests {
    private static final BlockPos CROCK = new BlockPos(2, 1, 2);
    private static final BlockPos OTHER_CROCK = new BlockPos(4, 1, 2);
    private static final BlockPos CASK = new BlockPos(2, 1, 4);
    private static final int LONG_ENOUGH = 20_000;

    private RareYeastTests() {
    }

    @GameTest(template = "empty")
    public static void champagneYeastMakesBetterSparklingWineFaster(GameTestHelper helper) {
        FermentationCrockBlockEntity crock = sparklingWineCrock(helper, CROCK);
        FermentationCrockBlockEntity plain = sparklingWineCrock(helper, OTHER_CROCK);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Tavern.CHAMPAGNE_YEAST.get(), 2));
        helper.useBlock(CROCK, player);
        helper.assertTrue(crock.getYeast() == RareYeast.CHAMPAGNE, "the Champagne Yeast should go in");
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "one yeast should be used");
        helper.useBlock(CROCK, player);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "a batch takes only one rare yeast");
        helper.assertTrue(crock.pitchYeast(RareYeast.HEIRLOOM) == RareYeast.Pitch.ALREADY, "nor a second kind");
        helper.assertTrue(FermentationCrockBlock.statusMessage(crock).getString()
                        .contains(new ItemStack(Tavern.CHAMPAGNE_YEAST.get()).getHoverName().getString()),
                "clicking the crock should say the yeast is in it");

        // Side by side, the crock with the yeast finishes when the one without is about half way.
        int ticks = 0;
        while (!crock.isFinished() && ticks < LONG_ENOUGH) {
            crock.ferment(20);
            plain.ferment(20);
            ticks += 20;
        }
        helper.assertTrue(crock.isFinished(), "the batch with the yeast should finish");
        helper.assertFalse(plain.isFinished(), "the batch without it should still be fermenting");
        helper.assertTrue(plain.fraction() > 0.4F && plain.fraction() < 0.6F, "it should be about half way, got " + plain.fraction());
        ItemStack wine = crock.getContents();
        helper.assertTrue(wine.is(Winery.SPARKLING_WINE.get()) && wine.getCount() == 3, "it should make 3 Sparkling Wine, got " + wine);
        helper.assertTrue(CropQuality.get(wine) == Quality.SILVER, "plain white wine with Champagne Yeast should come out silver");
        helper.assertTrue(crock.getYeast() == null, "the yeast is used up by its batch");
        plain.ferment(LONG_ENOUGH);
        helper.assertTrue(CropQuality.get(plain.getContents()) == null, "without the yeast it stays plain");

        // Silver in, gold out.
        crock.takeResults();
        crock.addIngredient(CropQuality.withQuality(new ItemStack(Fermentation.WHITE_WINE.get(), 2), Quality.SILVER), false);
        crock.addSeasoning(new ItemStack(Items.SUGAR, 2), false);
        helper.assertTrue(crock.pitchYeast(RareYeast.CHAMPAGNE) == RareYeast.Pitch.PITCHED, "another batch takes another yeast");
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(CropQuality.get(crock.getContents()) == Quality.GOLD, "silver wine with Champagne Yeast should come out gold");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void eachRareYeastGoesIntoItsOwnBatch(GameTestHelper helper) {
        FermentationCrockBlockEntity crock = placeCrock(helper, CROCK);
        helper.assertTrue(crock.pitchYeast(RareYeast.CHAMPAGNE) == RareYeast.Pitch.NOTHING_FERMENTING, "an empty crock takes no yeast");
        // Apples and sugar in brine ferment into Fruit Mash for the still.
        crock.fillWithWater();
        crock.addIngredient(new ItemStack(Items.APPLE, 4), false);
        crock.addSeasoning(new ItemStack(Items.SUGAR), false);
        helper.assertTrue(crock.currentRecipe().map(recipe -> recipe.result().is(Distilling.FRUIT_MASH.get())).orElse(false),
                "apples and sugar should make Fruit Mash");
        helper.assertTrue(crock.pitchYeast(RareYeast.CHAMPAGNE) == RareYeast.Pitch.WRONG_BATCH, "Champagne Yeast isn't for mash");
        helper.assertTrue(crock.pitchYeast(RareYeast.ABBEY) == RareYeast.Pitch.WRONG_BATCH, "Abbey Yeast is for wort, not a crock");
        helper.assertTrue(crock.pitchYeast(RareYeast.DISTILLERS) == RareYeast.Pitch.PITCHED, "Distiller's Yeast is for mash");
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(crock.getContents().is(Distilling.FRUIT_MASH.get()) && CropQuality.get(crock.getContents()) == Quality.SILVER,
                "the mash should come out silver, got " + crock.getContents());

        // Plain white wine left alone only sours into vinegar: no rare yeast is for that.
        FermentationCrockBlockEntity souring = placeCrock(helper, OTHER_CROCK);
        souring.addIngredient(new ItemStack(Fermentation.WHITE_WINE.get()), false);
        for (RareYeast yeast : RareYeast.values()) {
            helper.assertTrue(souring.pitchYeast(yeast) == RareYeast.Pitch.WRONG_BATCH, yeast + " isn't for vinegar");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void heirloomYeastMakesItTwoStepsBetter(GameTestHelper helper) {
        FermentationCrockBlockEntity crock = sparklingWineCrock(helper, CROCK);
        helper.assertTrue(crock.pitchYeast(RareYeast.HEIRLOOM) == RareYeast.Pitch.PITCHED, "Heirloom Yeast goes into wine");
        crock.ferment(LONG_ENOUGH);
        helper.assertTrue(CropQuality.get(crock.getContents()) == Quality.GOLD, "plain wine with Heirloom Yeast should come out gold");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aRareYeastComesBackIfTheBatchIsTakenOut(GameTestHelper helper) {
        FermentationCrockBlockEntity crock = sparklingWineCrock(helper, CROCK);
        crock.pitchYeast(RareYeast.CHAMPAGNE);
        helper.assertTrue(crock.saveWithoutMetadata(helper.getLevel().registryAccess()).getString("Yeast").equals("champagne_yeast"),
                "the crock should save its yeast");
        List<ItemStack> taken = crock.takeAll();
        helper.assertTrue(taken.stream().anyMatch(stack -> stack.is(Tavern.CHAMPAGNE_YEAST.get())),
                "taking the batch out early should give the yeast back, got " + taken);
        helper.assertTrue(crock.getYeast() == null, "the yeast should be out of the crock");

        // Breaking the crock drops it too.
        crock = sparklingWineCrock(helper, OTHER_CROCK);
        crock.pitchYeast(RareYeast.CHAMPAGNE);
        helper.assertTrue(crock.contents().stream().anyMatch(stack -> stack.is(Tavern.CHAMPAGNE_YEAST.get())),
                "a broken crock should drop the yeast");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void abbeyYeastMakesEveryBottleOfBeerBetter(GameTestHelper helper) {
        helper.setBlock(CASK, Brewing.ALE_CASK.get());
        AleCaskBlockEntity cask = helper.getBlockEntity(CASK);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Tavern.ABBEY_YEAST.get()));
        helper.useBlock(CASK, player);
        helper.assertTrue(player.getMainHandItem().getCount() == 1 && cask.getYeastSteps() == 0, "an empty cask takes no yeast");
        cask.addWort(Wort.DARK);
        helper.assertTrue(cask.pitch(false) == AleCaskBlockEntity.Pitch.PITCHED, "Brewer's Yeast should go in");
        helper.useBlock(CASK, player);
        helper.assertTrue(player.getMainHandItem().isEmpty() && cask.getYeastSteps() == 1,
                "Abbey Yeast should go in beside the Brewer's Yeast");
        helper.assertTrue(cask.pitchRareYeast(RareYeast.HEIRLOOM) == RareYeast.Pitch.ALREADY, "one rare yeast a batch");
        helper.assertTrue(cask.pitchRareYeast(RareYeast.CHAMPAGNE) == RareYeast.Pitch.WRONG_BATCH, "Champagne Yeast is for a crock");
        helper.assertTrue(AleCaskBlock.status(cask).getString().contains("better"), "clicking the cask should mention the rare yeast");

        // It's kept with the cask's contents when the cask is broken.
        CaskContents contents = cask.contents();
        helper.assertTrue(contents.yeastSteps() == 1, "the cask's contents should keep the yeast");
        CaskContents roundTrip = CaskContents.CODEC.parse(NbtOps.INSTANCE,
                CaskContents.CODEC.encodeStart(NbtOps.INSTANCE, contents).getOrThrow()).getOrThrow();
        helper.assertTrue(roundTrip.equals(contents), "the cask's contents should save and load, got " + roundTrip);

        cask.ferment(LONG_ENOUGH);
        ItemStack porter = cask.drawOff();
        helper.assertTrue(porter.is(Brewing.PORTER.get()) && CropQuality.get(porter) == Quality.SILVER, "it should draw off silver Porter, got "
                + porter);
        cask.ferment(LONG_ENOUGH);
        ItemStack aged = cask.drawOff();
        helper.assertTrue(aged.is(Brewing.AGED_PORTER.get()) && CropQuality.get(aged) == Quality.SILVER, "and silver Aged Porter, got " + aged);
        while (!cask.drawOff().isEmpty()) {
            helper.assertTrue(cask.getBottles() >= 0, "drawing it all off");
        }
        helper.assertTrue(cask.getYeastSteps() == 0, "an empty cask forgets the yeast");

        // Heirloom Yeast makes it gold; mead isn't wort.
        cask.addWort(Wort.PALE);
        helper.assertTrue(cask.pitchRareYeast(RareYeast.HEIRLOOM) == RareYeast.Pitch.PITCHED, "Heirloom Yeast goes into wort too");
        cask.ferment(LONG_ENOUGH);
        helper.assertTrue(CropQuality.get(cask.drawOff()) == Quality.GOLD, "plain wort with Heirloom Yeast should draw off gold");
        while (!cask.drawOff().isEmpty()) {
            helper.assertTrue(cask.getBottles() >= 0, "drawing it all off");
        }
        cask.addMead();
        helper.assertTrue(cask.pitchRareYeast(RareYeast.ABBEY) == RareYeast.Pitch.NOTHING_FERMENTING, "mead takes no yeast");
        helper.succeed();
    }

    // --- Helpers

    private static FermentationCrockBlockEntity placeCrock(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, Fermentation.CROCK.get());
        return helper.getBlockEntity(pos);
    }

    /** A crock of three White Wine and sugar, fermenting into Sparkling Wine. */
    private static FermentationCrockBlockEntity sparklingWineCrock(GameTestHelper helper, BlockPos pos) {
        FermentationCrockBlockEntity crock = placeCrock(helper, pos);
        crock.addIngredient(new ItemStack(Fermentation.WHITE_WINE.get(), 3), false);
        crock.addSeasoning(new ItemStack(Items.SUGAR, 2), false);
        helper.assertTrue(crock.status() == FermentationCrockBlockEntity.Status.FERMENTING, "white wine and sugar should be fermenting");
        return crock;
    }
}
