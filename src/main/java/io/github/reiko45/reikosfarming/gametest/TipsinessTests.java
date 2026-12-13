package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.drinks.Drinks;
import io.github.reiko45.reikosfarming.drinks.Tipsiness;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.liqueur.Liqueurs;
import io.github.reiko45.reikosfarming.tea.TeaAndCoffee;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for tipsiness: units of alcohol adding up into the Tipsy effect, wearing off, sobering drinks and the config switches. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TipsinessTests {
    private TipsinessTests() {
    }

    @GameTest(template = "empty")
    public static void drinksHaveTheirStrength(GameTestHelper helper) {
        helper.assertTrue(Tipsiness.units(new ItemStack(Brewing.ALE.get())) == 1, "an ale is one unit");
        helper.assertTrue(Tipsiness.units(new ItemStack(Fermentation.RED_WINE.get())) == 2, "a wine is two");
        helper.assertTrue(Tipsiness.units(new ItemStack(Brewing.MEAD.get())) == 2, "a mead is two");
        helper.assertTrue(Tipsiness.units(new ItemStack(Liqueurs.HONEY_LIQUEUR.get())) == 2, "a liqueur is two");
        helper.assertTrue(Tipsiness.units(new ItemStack(Distilling.MOONSHINE.get())) == 3, "a spirit is three");
        helper.assertTrue(Tipsiness.units(new ItemStack(Cocktails.OLD_FASHIONED.get())) == 3, "a cocktail is three");
        helper.assertTrue(Tipsiness.units(new ItemStack(TeaAndCoffee.TEA.get())) < 0, "tea sobers you up");
        helper.assertTrue(Tipsiness.units(new ItemStack(TeaAndCoffee.COFFEE.get())) < Tipsiness.units(new ItemStack(TeaAndCoffee.TEA.get())),
                "coffee more than tea");
        helper.assertTrue(Tipsiness.units(new ItemStack(Items.MILK_BUCKET)) <= -Tipsiness.MAX_UNITS, "a bucket of milk sobers you right up");
        helper.assertTrue(Tipsiness.units(new ItemStack(Items.APPLE)) == 0 && Tipsiness.units(new ItemStack(Items.POTION)) == 0,
                "apples and water are no alcohol");
        for (var liqueur : Liqueurs.ALL) {
            helper.assertTrue(new ItemStack(liqueur.get()).is(Drinks.ALCOHOLIC_DRINKS), liqueur.getId() + " should be alcoholic");
        }
        for (var cocktail : Cocktails.ALL) {
            helper.assertTrue(Tipsiness.isAlcoholic(new ItemStack(cocktail.get())), cocktail.getId() + " should be alcoholic");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void unitsAddUpIntoTipsyLevels(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        drink(player, new ItemStack(Distilling.BRANDY.get()));
        helper.assertTrue(Tipsiness.get(player) == 3 && !player.hasEffect(Drinks.TIPSY), "one Brandy isn't enough to be tipsy");
        drink(player, new ItemStack(Distilling.BRANDY.get()));
        assertTipsy(helper, player, 0);
        MobEffectInstance tipsy = player.getEffect(Drinks.TIPSY);
        helper.assertTrue(Math.abs(tipsy.getDuration() - Tipsiness.ticksUntilSober(6)) <= 1, "it lasts until it wears off, got " + tipsy);
        drink(player, new ItemStack(Fermentation.RED_WINE.get()));
        drink(player, new ItemStack(Fermentation.RED_WINE.get()));
        assertTipsy(helper, player, 1);
        helper.assertFalse(player.hasEffect(MobEffects.CONFUSION), "no Nausea at Tipsy II");
        drink(player, new ItemStack(Cocktails.SHANDY.get()));
        drink(player, new ItemStack(Liqueurs.BERRY_LIQUEUR.get()));
        assertTipsy(helper, player, 2);
        helper.assertTrue(player.hasEffect(MobEffects.CONFUSION), "Tipsy III makes you queasy");

        // Coffee brings it back down a level; a bucket of milk all the way.
        drink(player, new ItemStack(TeaAndCoffee.COFFEE.get()));
        assertTipsy(helper, player, 1);
        drink(player, new ItemStack(Items.MILK_BUCKET));
        helper.assertTrue(Tipsiness.get(player) == 0 && !player.hasEffect(Drinks.TIPSY), "milk should sober you up");

        // There's only so drunk you get.
        for (int i = 0; i < 20; i++) {
            drink(player, new ItemStack(Distilling.WHISKEY.get()));
        }
        helper.assertTrue(Tipsiness.get(player) == Tipsiness.MAX_UNITS, "units stop at " + Tipsiness.MAX_UNITS);
        assertTipsy(helper, player, Tipsiness.MAX_LEVEL);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tipsinessWearsOff(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Tipsiness.set(player, Tipsiness.TIPSY_AT + 0.01F);
        assertTipsy(helper, player, 0);
        player.tickCount = 19;
        Tipsiness.onPlayerTick(new PlayerTickEvent.Post(player));
        helper.assertTrue(Tipsiness.get(player) > Tipsiness.TIPSY_AT, "units only wear off once a second");
        player.tickCount = 20;
        Tipsiness.onPlayerTick(new PlayerTickEvent.Post(player));
        float expected = Tipsiness.TIPSY_AT + 0.01F - 20.0F / Tipsiness.soberingTime();
        helper.assertTrue(Math.abs(Tipsiness.get(player) - expected) < 0.001F, "a second's worth should wear off, got " + Tipsiness.get(player));
        helper.assertFalse(player.hasEffect(Drinks.TIPSY), "below " + Tipsiness.TIPSY_AT + " units you're sober");
        helper.assertTrue(Tipsiness.ticksUntilSober(Tipsiness.TIPSY_AT + 1) >= Tipsiness.soberingTime(), "a unit over takes a unit's time");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tipsinessAndTheWobbleCanBeTurnedOff(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Config.TIPSY_WOBBLE.set(false);
        try {
            Tipsiness.set(player, 20);
            assertTipsy(helper, player, 2);
            helper.assertFalse(player.hasEffect(MobEffects.CONFUSION), "with tipsyWobble off there's no Nausea");
        } finally {
            Config.TIPSY_WOBBLE.set(true);
        }
        Config.TIPSINESS.set(false);
        try {
            helper.assertFalse(Tipsiness.drink(player, new ItemStack(Distilling.WHISKEY.get())), "with tipsiness off drinks don't count");
            player.tickCount = 40;
            Tipsiness.onPlayerTick(new PlayerTickEvent.Post(player));
            helper.assertTrue(Tipsiness.get(player) == 0 && !player.hasEffect(Drinks.TIPSY), "turning it off sobers everyone up");
        } finally {
            Config.TIPSINESS.set(true);
        }
        helper.succeed();
    }

    /** Drinks {@code drink} as a player does: it's used up, and the use-finished event fires. */
    private static void drink(Player player, ItemStack drink) {
        ItemStack copy = drink.copy();
        ItemStack left = drink.finishUsingItem(player.level(), player);
        EventHooks.onItemUseFinish(player, copy, 0, left);
    }

    private static void assertTipsy(GameTestHelper helper, Player player, int level) {
        MobEffectInstance tipsy = player.getEffect(Drinks.TIPSY);
        helper.assertTrue(tipsy != null && tipsy.getAmplifier() == level, "at " + Tipsiness.get(player) + " units the player should be Tipsy "
                + (level + 1) + ", got " + tipsy);
    }
}
