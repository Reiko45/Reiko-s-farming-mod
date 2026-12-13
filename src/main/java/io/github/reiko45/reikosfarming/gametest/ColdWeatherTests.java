package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.chocolate.ChocolateMaking;
import io.github.reiko45.reikosfarming.coldframe.Frost;
import io.github.reiko45.reikosfarming.drying.Drying;
import io.github.reiko45.reikosfarming.icehouse.ChilledDrinks;
import io.github.reiko45.reikosfarming.knitting.ColdWeather;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.knitting.YarnKind;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the cold in snowy places: how cold, what keeps you warm, the frost creeping in, and warming up again. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ColdWeatherTests {
    private static final BlockPos STAND = new BlockPos(2, 1, 2);
    private static final int TICKS_TO_FREEZE = 140;

    private ColdWeatherTests() {
    }

    @GameTest(template = "empty")
    public static void eachPointOfColdPastYourWarmthLetsTheFrostInAQuarter(GameTestHelper helper) {
        int max = (int) Math.floor(Config.COLD_WEATHER_MAX_CHILL.get() * TICKS_TO_FREEZE);
        helper.assertTrue(ColdWeather.chillFor(0, 0, TICKS_TO_FREEZE) == 0, "no cold, no frost");
        helper.assertTrue(ColdWeather.chillFor(2, 2, TICKS_TO_FREEZE) == 0, "warm enough, no frost");
        helper.assertTrue(ColdWeather.chillFor(1, 0, TICKS_TO_FREEZE) == 35, "a point of cold, a quarter frozen");
        helper.assertTrue(ColdWeather.chillFor(3, 1, TICKS_TO_FREEZE) == 70, "two points past warmth, half frozen");
        helper.assertTrue(ColdWeather.chillFor(6, 0, TICKS_TO_FREEZE) == max, "never past " + max + " (three quarters)");
        helper.assertTrue(max < TICKS_TO_FREEZE, "the cold alone never freezes anyone solid, so it never hurts");

        // The frost creeps in a tick at a time, and thaws as usual down to the chill.
        helper.assertTrue(ColdWeather.nextFrost(0, 35, true) == 1, "it creeps up a tick");
        helper.assertTrue(ColdWeather.nextFrost(0, 35, false) == 0, "but only every few ticks");
        helper.assertTrue(ColdWeather.nextFrost(35, 35, true) == 35, "and stops at the chill");
        helper.assertTrue(ColdWeather.nextFrost(60, 35, true) == 58, "more frost than that thaws away");
        helper.assertTrue(ColdWeather.nextFrost(36, 35, true) == 35, "down to the chill");
        helper.succeed();
    }

    @GameTest(template = "empty", skyAccess = true)
    public static void itsColdOutInTheSnowButNotUnderARoof(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = playerAt(helper, STAND);
        Player sheltered = playerAt(helper, new BlockPos(0, 1, 0));
        helper.setBlock(new BlockPos(0, 4, 0), Blocks.STONE);
        helper.assertTrue(ColdWeather.coldness(player) == 0, "it's never cold in the plains");

        // A roof needs a moment before the sky light under it goes out.
        helper.runAfterDelay(10, () -> ColdFrameTests.withBiome(helper, Biomes.SNOWY_PLAINS, () -> {
            BlockPos head = BlockPos.containing(player.getEyePosition());
            int expected = 1 + (level.isNight() ? 1 : 0) + (Frost.isSnowing(level, head) ? 1 : 0);
            helper.assertTrue(ColdWeather.coldness(player) == expected, "out in the snowy plains the cold should be " + expected
                    + ", not " + ColdWeather.coldness(player));
            helper.assertTrue(ColdWeather.coldness(sheltered) == 0, "under a roof it isn't cold");

            int bare = ColdWeather.chillFor(player);
            helper.assertTrue(bare == ColdWeather.chillFor(expected, 0, player.getTicksRequiredToFreeze()) && bare > 0,
                    "the cold chills a player in nothing, " + bare);
            helper.assertTrue(ColdWeather.chillFor(helper.makeMockPlayer(GameType.CREATIVE)) == 0, "never one in creative");

            // Dressed for it: a sweater, a cap and socks keep out the cold of a snowy night.
            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Knitting.SWEATER.get()));
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Knitting.KNIT_CAP.get()));
            player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Knitting.SOCKS.get()));
            helper.assertTrue(ColdWeather.warmth(player) == 4, "a sweater, a cap and socks are warmth 4");
            helper.assertTrue(ColdWeather.chillFor(player) == 0, "which keeps out the cold");
        }));
        helper.runAfterDelay(11, () -> ColdFrameTests.withBiome(helper, Biomes.SNOWY_TAIGA, () -> {
            Player another = playerAt(helper, STAND);
            BlockPos head = BlockPos.containing(another.getEyePosition());
            int expected = 2 + (level.isNight() ? 1 : 0) + (Frost.isSnowing(level, head) ? 1 : 0);
            helper.assertTrue(ColdWeather.coldness(another) == expected, "a snowy taiga is colder still: " + expected + ", not "
                    + ColdWeather.coldness(another));
            helper.succeed();
        }));
    }

    @GameTest(template = "empty")
    public static void clothesAHotDrinkAndAFireKeepYouWarm(GameTestHelper helper) {
        Player player = playerAt(helper, STAND);
        helper.assertTrue(ColdWeather.warmth(player) == 0, "nothing on, no warmth");
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Knitting.SWEATER.get()));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.LEATHER_LEGGINGS));
        helper.assertTrue(ColdWeather.warmth(player) == 3, "a sweater and leather trousers are warmth 3, not " + ColdWeather.warmth(player));

        // The Warmth of a hot drink.
        player.addEffect(new MobEffectInstance(Knitting.WARMTH, 200, 0));
        helper.assertTrue(ColdWeather.warmth(player) == 3 + ColdWeather.WARMTH_PER_LEVEL, "a hot drink adds warmth");
        player.removeEffect(Knitting.WARMTH);

        // A lit campfire close by, but not a cold one, or one too far off.
        BlockPos fire = STAND.east(2);
        helper.setBlock(fire, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        helper.assertFalse(ColdWeather.isByAFire(helper.getLevel(), player.blockPosition()), "an unlit campfire is no help");
        helper.setBlock(fire, Blocks.CAMPFIRE.defaultBlockState());
        helper.assertTrue(ColdWeather.isByAFire(helper.getLevel(), player.blockPosition()), "a lit one is");
        helper.assertTrue(ColdWeather.warmth(player) == 3 + ColdWeather.FIRESIDE_WARMTH, "and warms whoever stands by it");
        Player farOff = playerAt(helper, STAND.west(2));
        helper.assertFalse(ColdWeather.isByAFire(helper.getLevel(), farOff.blockPosition()), "four blocks off is too far");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aHotDrinkThawsYouButAChilledOneDoesnt(GameTestHelper helper) {
        helper.assertTrue(ColdWeather.isWarming(new ItemStack(ChocolateMaking.HOT_COCOA.get())), "hot cocoa warms you");
        helper.assertTrue(ColdWeather.isWarming(new ItemStack(Items.MUSHROOM_STEW)), "so does a bowl of stew");
        helper.assertFalse(ColdWeather.isWarming(new ItemStack(Items.MILK_BUCKET)), "milk doesn't");
        ItemStack tea = new ItemStack(Drying.HERBAL_TEA.get());
        helper.assertTrue(ColdWeather.isWarming(tea), "herbal tea does");
        helper.assertFalse(ColdWeather.isWarming(ChilledDrinks.chilled(tea)), "but not iced");

        Player player = playerAt(helper, STAND);
        player.setTicksFrozen(100);
        drink(player, ChilledDrinks.chilled(tea), helper);
        helper.assertTrue(player.getTicksFrozen() == 100, "iced tea leaves the frost");
        helper.assertFalse(player.hasEffect(Knitting.WARMTH), "and gives no warmth");
        drink(player, tea, helper);
        helper.assertTrue(player.getTicksFrozen() == 0, "hot tea thaws it");
        MobEffectInstance warmth = player.getEffect(Knitting.WARMTH);
        helper.assertTrue(warmth != null && warmth.getDuration() == Config.WARMTH_TIME.get(), "and keeps you warm for a while");
        helper.succeed();
    }

    @GameTest(template = "empty", skyAccess = true)
    public static void theFrostCreepsInOnAPlayerOutInTheColdAndGoesWhenTheyWrapUp(GameTestHelper helper) {
        helper.setBlock(STAND.below(), Blocks.STONE);
        Player player = playerAt(helper, STAND);
        ColdFrameTests.withBiome(helper, Biomes.SNOWY_TAIGA, () -> {
            // Twenty-five seconds out in a snowy taiga in nothing: the frost creeps in, up to the chill and no further.
            tick(player, 500);
            int chill = player.getData(Knitting.CHILL);
            helper.assertTrue(chill > 0, "the cold should chill a player in nothing");
            helper.assertTrue(player.getTicksFrozen() == chill, "the frost creeps up to the chill: " + player.getTicksFrozen()
                    + " of " + chill);
            helper.assertFalse(player.isFullyFrozen(), "but never freezes them solid");
            helper.assertTrue(player.getHealth() == player.getMaxHealth(), "or hurts");

            // A llama sweater, a cap and socks of llama yarn (warmth 7) keep out any cold out of the water.
            for (var piece : List.of(Knitting.SWEATER, Knitting.KNIT_CAP, Knitting.SOCKS)) {
                ItemStack worn = new ItemStack(piece.get());
                worn.set(Knitting.KNIT_YARN.get(), YarnKind.LLAMA);
                player.setItemSlot(player.getEquipmentSlotForItem(worn), worn);
            }
            helper.assertTrue(ColdWeather.warmth(player) == 7, "llama knits are warmth 7, not " + ColdWeather.warmth(player));
            tick(player, 100);
            helper.assertTrue(player.getData(Knitting.CHILL) == 0, "wrapped up, the cold doesn't chill them");
            helper.assertTrue(player.getTicksFrozen() == 0, "and the frost thaws, " + player.getTicksFrozen());
        });
        helper.succeed();
    }

    // --- Helpers

    /** A survival player standing at {@code pos}. */
    private static Player playerAt(GameTestHelper helper, BlockPos pos) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 at = helper.absoluteVec(Vec3.atBottomCenterOf(pos));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        return player;
    }

    /** Ticks {@code player} {@code ticks} times, the way the level does. */
    private static void tick(Player player, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            player.tickCount++;
            player.tick();
        }
    }

    /** Drinks {@code drink} the way a player does, through the events. */
    private static void drink(Player player, ItemStack drink, GameTestHelper helper) {
        ItemStack copy = drink.copy();
        ItemStack left = drink.copy().finishUsingItem(helper.getLevel(), player);
        EventHooks.onItemUseFinish(player, copy, 0, left);
    }
}
