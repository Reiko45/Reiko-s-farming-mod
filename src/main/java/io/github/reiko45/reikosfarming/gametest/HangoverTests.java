package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.drinks.Drinks;
import io.github.reiko45.reikosfarming.drinks.Hangovers;
import io.github.reiko45.reikosfarming.drinks.Tipsiness;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.tea.TeaAndCoffee;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for hangovers: too much to drink, the morning after, the cures, and the config switch. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HangoverTests {
    private HangoverTests() {
    }

    @GameTest(template = "empty")
    public static void tooMuchLeavesAHangoverOnceItWearsOff(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        double mining = player.getAttributeValue(Attributes.BLOCK_BREAK_SPEED);
        for (int i = 0; i < 4; i++) {
            drink(player, new ItemStack(Distilling.WHISKEY.get()));
        }
        helper.assertTrue(Tipsiness.get(player) == 12 && Hangovers.peak(player) == 12, "four whiskeys are twelve units");
        tick(player);
        helper.assertFalse(player.hasEffect(Drinks.HANGOVER), "no hangover while it hasn't worn off");

        Tipsiness.set(player, 0.0F); // as if it had all worn off
        tick(player);
        MobEffectInstance hangover = player.getEffect(Drinks.HANGOVER);
        helper.assertTrue(hangover != null && hangover.getAmplifier() == 0, "twelve units should leave Hungover I, got " + hangover);
        helper.assertTrue(hangover.getDuration() == Config.HANGOVER_TIME.get(), "it lasts hangoverTime, got " + hangover.getDuration());
        helper.assertTrue(player.getAttributeValue(Attributes.MOVEMENT_SPEED) < speed, "Hungover, you walk slower");
        helper.assertTrue(player.getAttributeValue(Attributes.BLOCK_BREAK_SPEED) < mining, "and break blocks slower");
        helper.assertTrue(Hangovers.peak(player) == 0, "and then you start afresh");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aDrinkOrTwoLeavesNoHangover(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        drink(player, new ItemStack(Distilling.WHISKEY.get()));
        drink(player, new ItemStack(Distilling.WHISKEY.get()));
        drink(player, new ItemStack(Brewing.ALE.get()));
        helper.assertTrue(player.hasEffect(Drinks.TIPSY), "seven units is tipsy");
        Tipsiness.set(player, 0.0F);
        tick(player);
        helper.assertFalse(player.hasEffect(Drinks.HANGOVER), "seven units shouldn't leave a hangover");
        helper.assertTrue(Hangovers.peak(player) == 0, "once you're sober it's forgotten");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void farTooMuchIsHungoverII(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Tipsiness.set(player, Config.HANGOVER_UNITS.get() + Hangovers.LEVEL_STEP);
        Tipsiness.set(player, 0.0F);
        tick(player);
        MobEffectInstance hangover = player.getEffect(Drinks.HANGOVER);
        helper.assertTrue(hangover != null && hangover.getAmplifier() == 1, "eight units more should be Hungover II, got " + hangover);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sleepingItOffWakesYouHungover(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Tipsiness.set(player, 12.0F);
        // Getting out of bed in the night doesn't count.
        Hangovers.onWakeUp(new PlayerWakeUpEvent(player, true, true));
        helper.assertTrue(Tipsiness.get(player) == 12 && !player.hasEffect(Drinks.HANGOVER), "being woken doesn't sober you up");
        // The night is skipped and everyone in bed wakes up.
        Hangovers.onWakeUp(new PlayerWakeUpEvent(player, false, false));
        helper.assertTrue(Tipsiness.get(player) == 0 && !player.hasEffect(Drinks.TIPSY), "a night's sleep sobers you right up");
        helper.assertTrue(player.hasEffect(Drinks.HANGOVER), "and you wake up Hungover");

        // A sober night's sleep is just a night's sleep.
        Player sober = helper.makeMockPlayer(GameType.SURVIVAL);
        Hangovers.onWakeUp(new PlayerWakeUpEvent(sober, false, false));
        helper.assertFalse(sober.hasEffect(Drinks.HANGOVER), "no drink, no hangover");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void coffeeOrAHeartyMealCuresIt(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        hungover(player);
        drink(player, new ItemStack(TeaAndCoffee.TEA.get()));
        helper.assertTrue(player.hasEffect(Drinks.HANGOVER), "tea isn't strong enough");
        drink(player, new ItemStack(TeaAndCoffee.COFFEE.get()));
        helper.assertFalse(player.hasEffect(Drinks.HANGOVER), "coffee should cure it");

        hungover(player);
        drink(player, new ItemStack(Items.BREAD));
        helper.assertTrue(player.hasEffect(Drinks.HANGOVER), "bread isn't a hearty meal");
        drink(player, new ItemStack(Items.COOKED_BEEF));
        helper.assertFalse(player.hasEffect(Drinks.HANGOVER), "a steak should cure it");

        // A gold stout fills a lot, but drink is no cure for a hangover.
        ItemStack stout = CropQuality.withQuality(new ItemStack(Brewing.AGED_STOUT.get()), Quality.GOLD);
        helper.assertFalse(Hangovers.cures(stout), "a drink with alcohol in it is no cure");
        helper.assertTrue(Hangovers.cures(CropQuality.withQuality(new ItemStack(Items.BAKED_POTATO), Quality.GOLD)),
                "a gold baked potato fills enough to count as a hearty meal");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void soberingUpEarlySparesYou(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Tipsiness.set(player, 12.0F);
        for (int i = 0; i < 3; i++) {
            drink(player, new ItemStack(TeaAndCoffee.COFFEE.get()));
        }
        helper.assertTrue(Tipsiness.get(player) == 0, "three coffees sober you up from twelve units");
        tick(player);
        helper.assertFalse(player.hasEffect(Drinks.HANGOVER), "sobering up with coffee spares you the hangover");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hangoversCanBeTurnedOff(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Config.HANGOVERS.set(false);
        try {
            Tipsiness.set(player, 20.0F);
            Tipsiness.set(player, 0.0F);
            tick(player);
            helper.assertFalse(player.hasEffect(Drinks.HANGOVER), "with hangovers off there are none");
            helper.assertTrue(Hangovers.peak(player) == 0, "and nothing waits to come back when they're on again");
        } finally {
            Config.HANGOVERS.set(true);
        }
        helper.succeed();
    }

    /** Gives {@code player} a hangover the usual way: twelve units, worn off. */
    private static void hungover(Player player) {
        Tipsiness.set(player, 12.0F);
        Tipsiness.set(player, 0.0F);
        tick(player);
        if (!player.hasEffect(Drinks.HANGOVER)) {
            throw new IllegalStateException("the player should be Hungover");
        }
    }

    /** A second passes for {@code player}, as far as hangovers go. */
    private static void tick(Player player) {
        player.tickCount = 20;
        Hangovers.onPlayerTick(new PlayerTickEvent.Post(player));
    }

    /** Eats or drinks {@code stack} as a player does: it's used up, and the use-finished event fires. */
    private static void drink(Player player, ItemStack stack) {
        ItemStack copy = stack.copy();
        ItemStack left = stack.finishUsingItem(player.level(), player);
        EventHooks.onItemUseFinish(player, copy, 0, left);
    }
}
