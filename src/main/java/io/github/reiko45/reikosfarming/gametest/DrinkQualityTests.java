package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.distillery.CopperStillBlock;
import io.github.reiko45.reikosfarming.distillery.CopperStillBlockEntity;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.distillery.SpiritCaskBlockEntity;
import io.github.reiko45.reikosfarming.drinks.BottleRackBlock;
import io.github.reiko45.reikosfarming.drinks.BottleRackBlockEntity;
import io.github.reiko45.reikosfarming.drinks.DrinkQuality;
import io.github.reiko45.reikosfarming.drinks.Drinks;
import io.github.reiko45.reikosfarming.drinks.Tipsiness;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.ferment.FermentationCrockBlockEntity;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.vineyard.VineKind;
import io.github.reiko45.reikosfarming.vineyard.Vineyard;
import io.github.reiko45.reikosfarming.vineyard.WinePressBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for drink quality: silver and gold carried from the fruit through the press, crock, still and cask, bottles ageing up
 * to gold in a Bottle Rack, and the longer, stronger effects a quality drink gives.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DrinkQualityTests {
    private static final BlockPos MACHINE = new BlockPos(2, 1, 2);
    private static final BlockPos FIRE = new BlockPos(2, 1, 2);
    private static final BlockPos STILL = new BlockPos(2, 2, 2);
    private static final BlockPos CASK = new BlockPos(2, 2, 1);
    private static final int LONG_ENOUGH = 10_000;

    private DrinkQualityTests() {
    }

    @GameTest(template = "empty")
    public static void qualityFruitMakesQualityJuiceWineAndMash(GameTestHelper helper) {
        // Gold grapes press into gold juice.
        helper.setBlock(MACHINE, Vineyard.WINE_PRESS.get());
        WinePressBlockEntity press = helper.getBlockEntity(MACHINE);
        helper.assertTrue(press.addFruit(CropQuality.withQuality(new ItemStack(VineKind.RED.produce(), 3), Quality.GOLD)) == 3,
                "gold grapes should go in the press");
        WinePressBlockEntity.Turn turn = WinePressBlockEntity.Turn.TURNED;
        for (int i = 0; i < 20 && turn == WinePressBlockEntity.Turn.TURNED; i++) {
            turn = press.turn();
        }
        helper.assertTrue(turn == WinePressBlockEntity.Turn.PRESSED, "the grapes should press, got " + turn);
        ItemStack juice = press.takeJuice();
        helper.assertTrue(CropQuality.get(juice) == Quality.GOLD, "gold grapes should make gold juice, got " + juice);

        // Silver juice ferments into silver wine.
        helper.setBlock(MACHINE, Fermentation.CROCK.get());
        FermentationCrockBlockEntity crock = helper.getBlockEntity(MACHINE);
        helper.assertTrue(crock.addIngredient(CropQuality.withQuality(juice.copyWithCount(4), Quality.SILVER), false) == 4,
                "silver juice should go in the crock");
        crock.ferment(LONG_ENOUGH);
        ItemStack wine = crock.takeResults();
        helper.assertTrue(wine.getCount() == 4 && CropQuality.get(wine) == Quality.SILVER, "silver juice should make silver wine, got " + wine);

        // Gold apples and sugar ferment into gold Fruit Mash.
        crock.takeAll();
        crock.fillWithWater();
        crock.addIngredient(CropQuality.withQuality(new ItemStack(Items.APPLE, 8), Quality.GOLD), false);
        crock.addSeasoning(new ItemStack(Items.SUGAR), false);
        crock.ferment(LONG_ENOUGH);
        ItemStack mash = crock.takeResults();
        helper.assertTrue(mash.is(Distilling.FRUIT_MASH.get()) && CropQuality.get(mash) == Quality.GOLD,
                "gold apples should make gold Fruit Mash, got " + mash);
        helper.assertTrue(DrinkQuality.carriesQuality(Distilling.FRUIT_MASH.get()), "mash shows its quality though it isn't food");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void stillAndCaskKeepTheQualityOfTheSpirit(GameTestHelper helper) {
        helper.setBlock(FIRE, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        helper.setBlock(STILL, Distilling.COPPER_STILL.get().defaultBlockState().setValue(CopperStillBlock.FACING, Direction.NORTH));
        CopperStillBlockEntity still = helper.getBlockEntity(STILL);
        still.addWash(CropQuality.withQuality(new ItemStack(Fermentation.RED_WINE.get(), 6), Quality.GOLD), false);
        helper.assertTrue(still.distil(CopperStillBlockEntity.distilTime()) == CopperStillBlockEntity.Distil.DISTILLED, "gold wine distils");
        helper.assertTrue(still.getSpiritQuality() == Quality.GOLD, "gold wine should make gold Brandy");

        // Plain wine's Brandy doesn't mix with the gold waiting in the still.
        still.takeWash();
        still.addWash(new ItemStack(Fermentation.RED_WINE.get(), 3), false);
        helper.assertTrue(still.distil(CopperStillBlockEntity.distilTime()) == CopperStillBlockEntity.Distil.SPIRIT_WAITING,
                "plain Brandy should wait for the gold to be drawn off");
        ItemStack drawn = still.drawOff();
        helper.assertTrue(drawn.is(Distilling.BRANDY.get()) && CropQuality.get(drawn) == Quality.GOLD, "a gold Brandy comes off, got " + drawn);
        helper.assertTrue(still.distil(CopperStillBlockEntity.distilTime()) == CopperStillBlockEntity.Distil.DISTILLED, "now the plain one");
        helper.assertTrue(still.getSpiritQuality() == null, "plain wine makes plain Brandy");

        // The cask keeps the average of what went in: two gold and a plain make silver.
        helper.setBlock(CASK, Distilling.SPIRIT_CASK.get());
        SpiritCaskBlockEntity cask = helper.getBlockEntity(CASK);
        ItemStack gold = CropQuality.withQuality(new ItemStack(Distilling.BRANDY.get()), Quality.GOLD);
        cask.addSpirit(gold.copy());
        helper.assertTrue(cask.getQuality() == Quality.GOLD, "one gold bottle makes a gold cask");
        cask.addSpirit(gold.copy());
        helper.assertTrue(still.pourIntoCask(), "the still's plain Brandy runs in");
        helper.assertTrue(cask.getBottles() == 3 && cask.getQuality() == Quality.SILVER, "2 gold and 1 plain should make silver, got "
                + cask.getQuality());
        helper.assertTrue(cask.contents().quality() == 4, "a broken cask should keep the quality points");
        cask.age(SpiritCaskBlockEntity.agingTime() * 3);
        ItemStack aged = cask.drawOff();
        helper.assertTrue(aged.is(Distilling.AGED_BRANDY.get()) && CropQuality.get(aged) == Quality.SILVER,
                "the aged Brandy should come out silver, got " + aged);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bottleRackAgesBottlesUpToGold(GameTestHelper helper) {
        helper.setBlock(MACHINE, Drinks.BOTTLE_RACK.get().defaultBlockState().setValue(BottleRackBlock.FACING, Direction.NORTH));
        BottleRackBlockEntity rack = helper.getBlockEntity(MACHINE);
        helper.assertFalse(rack.add(0, new ItemStack(Items.WHEAT), false), "wheat doesn't age in a rack");
        helper.assertFalse(rack.add(0, new ItemStack(Cocktails.OLD_FASHIONED.get()), false), "cocktails are drunk fresh");
        helper.assertTrue(rack.add(0, new ItemStack(Fermentation.RED_WINE.get(), 5), false), "a wine should go in");
        helper.assertTrue(rack.bottles().get(0).getCount() == 1, "one bottle a cubby");
        helper.assertFalse(rack.add(0, new ItemStack(Brewing.ALE.get()), false), "the cubby is taken");
        helper.assertTrue(rack.addAnywhere(new ItemStack(Brewing.MEAD.get()), false) == 1, "mead goes in the next cubby");
        helper.assertTrue(rack.add(4, new ItemStack(Distilling.WHISKEY.get()), false), "whiskey goes in the middle");

        int step = (int) Math.ceil(BottleRackBlockEntity.agingTime() / rack.speed()) + 1;
        rack.age(step);
        helper.assertTrue(CropQuality.get(rack.bottles().get(0)) == Quality.SILVER, "after one ageing the wine should be silver");
        rack.age(step);
        helper.assertTrue(CropQuality.get(rack.bottles().get(1)) == Quality.GOLD && BottleRackBlockEntity.isDone(rack.bottles().get(4)),
                "after two the bottles should be gold");
        rack.age(step * 3);
        helper.assertTrue(CropQuality.get(rack.bottles().get(0)) == Quality.GOLD, "gold is as good as it gets");

        // Hoppers take only the gold bottles out.
        rack.add(8, new ItemStack(Brewing.ALE.get()), false);
        IItemHandler handler = rack.getItemHandler();
        helper.assertTrue(handler.extractItem(8, 1, false).isEmpty(), "a hopper leaves a plain ale to age");
        ItemStack taken = handler.extractItem(0, 1, false);
        helper.assertTrue(taken.is(Fermentation.RED_WINE.get()) && CropQuality.get(taken) == Quality.GOLD, "a hopper takes the gold wine");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.WHEAT), true).getCount() == 1, "hoppers don't put wheat in");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Fermentation.WHITE_WINE.get(), 2), false).getCount() == 1,
                "a hopper lays one bottle in an empty cubby");

        // Clicking the front of a cubby takes its bottle out.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(MACHINE);
        // The middle cubby: halfway across and up the north face.
        BlockHitResult hit = new BlockHitResult(new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ()), Direction.NORTH, pos, false);
        helper.assertTrue(BottleRackBlock.slotAt(helper.getBlockState(MACHINE), pos, hit.getLocation(), Direction.NORTH) == 4,
                "the middle of the front is the middle cubby");
        helper.getBlockState(MACHINE).useWithoutItem(helper.getLevel(), player, hit);
        helper.assertTrue(player.getInventory().countItem(Distilling.WHISKEY.get()) == 1 && rack.bottles().get(4).isEmpty(),
                "the whiskey should come out into the player's hands");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void qualityDrinksGiveLongerStrongerEffects(GameTestHelper helper) {
        int base = 200; // Brandy's Regeneration
        helper.assertTrue(effect(helper, new ItemStack(Distilling.BRANDY.get())).getDuration() == base, "plain Brandy as it was");
        MobEffectInstance silver = effect(helper, CropQuality.withQuality(new ItemStack(Distilling.BRANDY.get()), Quality.SILVER));
        helper.assertTrue(silver.getDuration() == Math.round(base * DrinkQuality.SILVER_DURATION) && silver.getAmplifier() == 0,
                "silver Brandy should last half as long again, got " + silver);
        MobEffectInstance gold = effect(helper, CropQuality.withQuality(new ItemStack(Distilling.BRANDY.get()), Quality.GOLD));
        helper.assertTrue(gold.getDuration() == Math.round(base * DrinkQuality.GOLD_DURATION) && gold.getAmplifier() == 1,
                "gold Brandy should last twice as long, a level up, got " + gold);

        // Turned off, quality only fills you up more.
        Config.QUALITY_DRINK_BOOST.set(false);
        try {
            MobEffectInstance off = effect(helper, CropQuality.withQuality(new ItemStack(Distilling.BRANDY.get()), Quality.GOLD));
            helper.assertTrue(off.getDuration() == base && off.getAmplifier() == 0, "with qualityDrinkBoost off, gold is as plain: " + off);
        } finally {
            Config.QUALITY_DRINK_BOOST.set(true);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void drinkingAQualityDrinkGoesThroughTheEvents(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack whiskey = CropQuality.withQuality(new ItemStack(Distilling.WHISKEY.get()), Quality.GOLD);
        ItemStack copy = whiskey.copy();
        ItemStack left = whiskey.finishUsingItem(helper.getLevel(), player);
        EventHooks.onItemUseFinish(player, copy, 0, left);
        MobEffectInstance strength = player.getEffect(MobEffects.DAMAGE_BOOST);
        helper.assertTrue(strength != null && strength.getAmplifier() == 1 && strength.getDuration() == 3600,
                "gold Whiskey should give Strength II for twice as long, got " + strength);
        helper.assertTrue(Tipsiness.get(player) == Tipsiness.units(copy) && Tipsiness.units(copy) == 3,
                "a Whiskey should be three units of alcohol, got " + Tipsiness.get(player));
        helper.assertTrue(List.of(Fermentation.RED_WINE.get(), Brewing.MEAD.get(), Distilling.BRANDY.get()).stream()
                .allMatch(item -> new ItemStack(item).is(Drinks.RACK_DRINKS)), "wine, mead and spirits go in a rack");
        helper.succeed();
    }

    /** Drinks {@code drink} (with the quality boost a real drink gets) and returns the first effect it gave. */
    private static MobEffectInstance effect(GameTestHelper helper, ItemStack drink) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack copy = drink.copy();
        drink.finishUsingItem(helper.getLevel(), player);
        DrinkQuality.boost(player, copy);
        MobEffectInstance effect = player.getEffect(MobEffects.REGENERATION);
        helper.assertTrue(effect != null, "the drink should give Regeneration");
        return effect;
    }
}
