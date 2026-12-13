package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.cellar.CellarThermometerBlock;
import io.github.reiko45.reikosfarming.cellar.CellarThermometerBlockEntity;
import io.github.reiko45.reikosfarming.cellar.RootCellars;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.distillery.CopperStillBlock;
import io.github.reiko45.reikosfarming.distillery.CopperStillBlockEntity;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.distillery.DistillingRecipe;
import io.github.reiko45.reikosfarming.distillery.SpiritCaskBlock;
import io.github.reiko45.reikosfarming.distillery.SpiritCaskBlockEntity;
import io.github.reiko45.reikosfarming.distillery.SpiritContents;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.ferment.FermentationCrockBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for the distillery: Fruit and Grain Mash from the crock, the Copper Still, the Spirit Cask and the spirits. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DistilleryTests {
    private static final BlockPos FIRE = new BlockPos(2, 1, 2);
    private static final BlockPos STILL = new BlockPos(2, 2, 2);
    /** Right in front of the still's spout (it faces north). */
    private static final BlockPos CASK = new BlockPos(2, 2, 1);
    private static final BlockPos CROCK = new BlockPos(2, 1, 2);
    /** The little root cellar of {@link #buildCellar}: its thermometer, and a corner inside it. */
    private static final BlockPos THERMOMETER = new BlockPos(2, 1, 1);
    private static final BlockPos CELLAR_CORNER = new BlockPos(3, 1, 3);
    private static final int SKY = 40;
    private static final int LONG_ENOUGH = 10_000;

    private DistilleryTests() {
    }

    // --- Mash from the Fermentation Crock

    @GameTest(template = "empty")
    public static void crockFermentsSweetenedFruitAndMaltedGrainIntoMash(GameTestHelper helper) {
        helper.setBlock(CROCK, Fermentation.CROCK.get());
        FermentationCrockBlockEntity crock = helper.getBlockEntity(CROCK);
        crock.fillWithWater();
        helper.assertTrue(crock.addIngredient(new ItemStack(Items.APPLE, 8), false) == 8, "apples should go in");
        helper.assertTrue(crock.seasons(new ItemStack(Items.SUGAR)), "sugar should season fruit for mash");
        helper.assertTrue(crock.addSeasoning(new ItemStack(Items.SUGAR, 2), false) == 2, "sugar should go in as the seasoning");
        crock.ferment(LONG_ENOUGH);
        ItemStack mash = crock.takeResults();
        helper.assertTrue(mash.is(Distilling.FRUIT_MASH.get()) && mash.getCount() == 8, "8 apples and sugar should make 8 Fruit Mash, got " + mash);
        helper.assertTrue(crock.getSeasoning().getCount() == 1, "the batch should use one sugar");

        // Without the sugar, fruit only sours into vinegar as before.
        crock.takeAll();
        crock.fillWithWater();
        crock.addIngredient(new ItemStack(Items.SWEET_BERRIES, 4), false);
        crock.ferment(LONG_ENOUGH);
        helper.assertFalse(crock.takeResults().is(Distilling.FRUIT_MASH.get()), "unsweetened fruit shouldn't make mash");

        // Grain with a Malt in too ferments into Grain Mash.
        crock.takeAll();
        crock.fillWithWater();
        helper.assertTrue(crock.addIngredient(new ItemStack(Items.WHEAT, 8), false) == 8, "wheat should go in");
        helper.assertTrue(crock.addSeasoning(new ItemStack(Brewing.MALT.get()), false) == 1, "a Malt should go in as the seasoning");
        crock.ferment(LONG_ENOUGH);
        ItemStack grain = crock.takeResults();
        helper.assertTrue(grain.is(Distilling.GRAIN_MASH.get()) && grain.getCount() == 8, "8 wheat and a Malt should make 8 Grain Mash, got " + grain);
        helper.assertTrue(crock.getSeasoning().isEmpty(), "the Malt should be used");

        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            helper.assertTrue(new ItemStack(MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "cornitem")).is(Distilling.MASH_GRAINS),
                    "HarvestCraft's corn should make Grain Mash");
            helper.assertTrue(new ItemStack(MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "strawberryitem")).is(Distilling.MASH_FRUITS),
                    "HarvestCraft's strawberries should make Fruit Mash");
        }
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.TREES)) {
            helper.assertTrue(new ItemStack(MillTests.harvestCraftItem(HarvestCraftCompat.TREES, "cherryitem")).is(Distilling.MASH_FRUITS),
                    "HarvestCraft's cherries should make Fruit Mash");
        }
        helper.assertFalse(new ItemStack(Items.GOLDEN_APPLE).is(Distilling.MASH_FRUITS), "golden apples are too good for mash");
        helper.succeed();
    }

    // --- The Copper Still

    @GameTest(template = "empty")
    public static void stillDistilsWineIntoBrandyOverAFire(GameTestHelper helper) {
        CopperStillBlockEntity still = placeStill(helper, true);
        helper.assertTrue(still.distil(20) == CopperStillBlockEntity.Distil.EMPTY, "an empty still has nothing to distil");
        helper.assertTrue(still.addWash(new ItemStack(Items.WHEAT, 4), false) == 0, "plain wheat doesn't distil");
        helper.assertTrue(still.addWash(new ItemStack(Fermentation.RED_WINE.get(), 20), false) == CopperStillBlockEntity.MAX_WASH,
                "only " + CopperStillBlockEntity.MAX_WASH + " wine should fit");
        helper.assertTrue(still.addWash(new ItemStack(Fermentation.WHITE_WINE.get()), false) == 0, "one wash at a time");

        int time = CopperStillBlockEntity.distilTime();
        helper.assertTrue(still.distil(time - 1) == CopperStillBlockEntity.Distil.DISTILLING, "it should still be running");
        helper.assertBlockProperty(STILL, CopperStillBlock.DISTILLING, true);
        helper.assertTrue(still.distil(1) == CopperStillBlockEntity.Distil.DISTILLED, "a bottle should be done");
        helper.assertTrue(still.getSpirit() == Distilling.BRANDY.get() && still.getSpiritBottles() == 1, "it should hold a bottle of Brandy");
        helper.assertTrue(still.getWash().getCount() == CopperStillBlockEntity.MAX_WASH - 3, "a bottle should take 3 wine");
        helper.assertTrue(signal(helper, STILL) == Math.max(1, 15 / CopperStillBlockEntity.SPIRIT_CAPACITY), "comparators read the spirit");

        // Short of three wine, it waits for more.
        still.takeWash();
        still.addWash(new ItemStack(Fermentation.WHITE_WINE.get(), 2), false);
        helper.assertTrue(still.distil(time) == CopperStillBlockEntity.Distil.NEEDS_MORE, "two wine aren't enough for a bottle");
        helper.assertBlockProperty(STILL, CopperStillBlock.DISTILLING, false);
        still.addWash(new ItemStack(Fermentation.WHITE_WINE.get()), false);
        helper.assertTrue(still.distil(time) == CopperStillBlockEntity.Distil.DISTILLED, "white wine makes Brandy too");
        helper.assertTrue(still.getSpiritBottles() == 2, "the Brandy should add up");

        // No fire, no distilling.
        still.addWash(new ItemStack(Fermentation.WHITE_WINE.get(), 3), false);
        helper.setBlock(FIRE, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        helper.assertTrue(still.distil(time) == CopperStillBlockEntity.Distil.COLD, "an unlit campfire shouldn't run it");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void stillDistilsMashIntoSchnappsAndMoonshine(GameTestHelper helper) {
        CopperStillBlockEntity still = placeStill(helper, true);
        int time = CopperStillBlockEntity.distilTime();
        still.addWash(new ItemStack(Distilling.FRUIT_MASH.get(), 4), false);
        helper.assertTrue(still.distil(time) == CopperStillBlockEntity.Distil.DISTILLED, "4 Fruit Mash should distil");
        helper.assertTrue(still.getSpirit() == Distilling.SCHNAPPS.get() && still.getWash().isEmpty(), "into a bottle of Schnapps");

        // Moonshine can't run into a still holding Schnapps.
        still.addWash(new ItemStack(Distilling.GRAIN_MASH.get(), 8), false);
        helper.assertTrue(still.distil(time) == CopperStillBlockEntity.Distil.SPIRIT_WAITING, "the Schnapps has to come out first");
        helper.assertTrue(still.drawOff().is(Distilling.SCHNAPPS.get()), "the Schnapps should draw off");
        helper.assertTrue(still.drawOff().isEmpty(), "and then the still is empty");
        helper.assertTrue(still.distil(time) == CopperStillBlockEntity.Distil.DISTILLED, "now the Grain Mash should distil");
        helper.assertTrue(still.getSpirit() == Distilling.MOONSHINE.get() && still.getWash().getCount() == 4, "into Moonshine, 4 mash a bottle");

        // A full still stops until it's drawn off.
        for (int i = 1; i < CopperStillBlockEntity.SPIRIT_CAPACITY; i++) {
            still.addWash(new ItemStack(Distilling.GRAIN_MASH.get(), 4), false);
            still.distil(time);
        }
        helper.assertTrue(still.getSpiritBottles() == CopperStillBlockEntity.SPIRIT_CAPACITY, "it should fill up, has " + still.getSpiritBottles());
        still.addWash(new ItemStack(Distilling.GRAIN_MASH.get(), 4), false);
        helper.assertTrue(still.distil(time) == CopperStillBlockEntity.Distil.SPIRIT_WAITING, "a full still waits");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void playersFillTheStillAndDrawOffTheSpirit(GameTestHelper helper) {
        CopperStillBlockEntity still = placeStill(helper, true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Fermentation.RED_WINE.get(), 4));
        helper.useBlock(STILL, player);
        helper.assertTrue(player.getMainHandItem().isEmpty() && still.getWash().getCount() == 4, "the wine should go in");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        helper.useBlock(STILL, player);
        helper.assertTrue(player.getMainHandItem().is(Items.GLASS_BOTTLE), "there's no spirit to draw yet");
        still.distil(CopperStillBlockEntity.distilTime());
        helper.useBlock(STILL, player);
        helper.assertTrue(player.getMainHandItem().is(Distilling.BRANDY.get()), "a glass bottle should draw off the Brandy");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        helper.useBlock(STILL, player);
        helper.assertTrue(player.getInventory().countItem(Fermentation.RED_WINE.get()) == 1 && still.getWash().isEmpty(),
                "sneaking with an empty hand should take the wine left back");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersFillTheStill(GameTestHelper helper) {
        CopperStillBlockEntity still = placeStill(helper, true);
        ServerLevel level = helper.getLevel();
        IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(STILL), Direction.UP);
        helper.assertTrue(items != null, "the still should take items");
        helper.assertTrue(items.insertItem(0, new ItemStack(Distilling.GRAIN_MASH.get(), 6), false).isEmpty(), "mash should go in");
        helper.assertTrue(items.insertItem(0, new ItemStack(Items.WHEAT), false).getCount() == 1, "wheat shouldn't");
        helper.assertTrue(items.insertItem(0, new ItemStack(Distilling.FRUIT_MASH.get()), false).getCount() == 1, "nor another wash");
        helper.assertTrue(still.distil(CopperStillBlockEntity.distilTime()) == CopperStillBlockEntity.Distil.DISTILLED, "it should distil");
        helper.assertTrue(items.extractItem(0, 1, false).isEmpty(), "hoppers can't take the wash back out");
        helper.succeed();
    }

    // --- The Spirit Cask

    @GameTest(template = "empty")
    public static void spiritRunsIntoACaskBesideTheStill(GameTestHelper helper) {
        CopperStillBlockEntity still = placeStill(helper, true);
        still.addWash(new ItemStack(Fermentation.RED_WINE.get(), 6), false);
        still.distil(CopperStillBlockEntity.distilTime());
        still.distil(CopperStillBlockEntity.distilTime());
        helper.assertFalse(still.pourIntoCask(), "with no cask beside it the spirit stays put");
        helper.setBlock(CASK, Distilling.SPIRIT_CASK.get());
        SpiritCaskBlockEntity cask = helper.getBlockEntity(CASK);
        helper.assertTrue(still.pourIntoCask() && still.pourIntoCask(), "the Brandy should run into the cask, a bottle at a time");
        helper.assertFalse(still.pourIntoCask(), "until the still is empty");
        helper.assertTrue(cask.getSpirit() == Distilling.BRANDY.get() && cask.getBottles() == 2, "the cask should hold 2 Brandy");
        helper.assertTrue(cask.getStage() == SpiritCaskBlock.Stage.AGEING, "Brandy ages");
        helper.assertBlockProperty(CASK, SpiritCaskBlock.STAGE, SpiritCaskBlock.Stage.AGEING);

        // A cask of Brandy takes no Moonshine: it waits in the still.
        still.addWash(new ItemStack(Distilling.GRAIN_MASH.get(), 4), false);
        still.distil(CopperStillBlockEntity.distilTime());
        helper.assertFalse(still.pourIntoCask(), "Moonshine shouldn't run into a cask of Brandy");
        helper.assertTrue(still.getSpirit() == Distilling.MOONSHINE.get() && still.getSpiritBottles() == 1, "it should wait in the still");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void caskAgesMoonshineIntoWhiskey(GameTestHelper helper) {
        helper.setBlock(CASK, Distilling.SPIRIT_CASK.get());
        SpiritCaskBlockEntity cask = helper.getBlockEntity(CASK);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        helper.useBlock(CASK, player);
        helper.assertTrue(player.getMainHandItem().is(Items.GLASS_BOTTLE), "there's nothing to draw from an empty cask");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Distilling.MOONSHINE.get(), 3));
        helper.useBlock(CASK, player);
        helper.useBlock(CASK, player);
        helper.useBlock(CASK, player);
        helper.assertTrue(cask.getBottles() == 3 && player.getInventory().countItem(Items.GLASS_BOTTLE) == 3,
                "three Moonshine should go in and give their bottles back");
        helper.assertTrue(cask.getStage() == SpiritCaskBlock.Stage.AGEING, "Moonshine should age");

        cask.age(ticksFor(cask, SpiritCaskBlockEntity.agingTime()));
        helper.assertTrue(cask.getSpirit() == Distilling.WHISKEY.get() && cask.getStage() == SpiritCaskBlock.Stage.AGED,
                "the Moonshine should have aged into Whiskey, is " + cask.getSpirit());
        helper.assertBlockProperty(CASK, SpiritCaskBlock.STAGE, SpiritCaskBlock.Stage.AGED);
        cask.age(SpiritCaskBlockEntity.agingTime() * 4);
        helper.assertTrue(cask.getSpirit() == Distilling.WHISKEY.get(), "Whiskey doesn't age any further");

        helper.assertTrue(cask.refusal(new ItemStack(Distilling.MOONSHINE.get())) == SpiritCaskBlockEntity.Refusal.OTHER_SPIRIT,
                "no new Moonshine on top of Whiskey");
        helper.assertTrue(cask.refusal(new ItemStack(Distilling.WHISKEY.get())) == SpiritCaskBlockEntity.Refusal.NOT_YOUNG,
                "Whiskey doesn't go in to age");
        helper.assertTrue(cask.refusal(new ItemStack(Items.WHEAT)) == SpiritCaskBlockEntity.Refusal.NOT_YOUNG, "nor does wheat");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE, 3));
        for (int i = 0; i < 3; i++) {
            helper.useBlock(CASK, player);
        }
        helper.assertTrue(player.getInventory().countItem(Distilling.WHISKEY.get()) == 3, "three bottles of Whiskey should come out");
        helper.assertTrue(cask.getStage() == SpiritCaskBlock.Stage.EMPTY && cask.getBottles() == 0, "the last bottle empties the cask");
        helper.assertBlockProperty(CASK, SpiritCaskBlock.STAGE, SpiritCaskBlock.Stage.EMPTY);
        helper.assertTrue(cask.addSpirit(new ItemStack(Distilling.SCHNAPPS.get())), "an empty cask takes another spirit");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void toppingUpACaskWatersItsAgeDown(GameTestHelper helper) {
        helper.setBlock(CASK, Distilling.SPIRIT_CASK.get());
        SpiritCaskBlockEntity cask = helper.getBlockEntity(CASK);
        cask.addSpirit(new ItemStack(Distilling.BRANDY.get()));
        cask.age(ticksFor(cask, SpiritCaskBlockEntity.agingTime() / 2));
        float aged = cask.getProgress();
        helper.assertTrue(aged > 0 && cask.getSpirit() == Distilling.BRANDY.get(), "the Brandy should be half aged");
        helper.assertTrue(cask.addSpirit(new ItemStack(Distilling.BRANDY.get())), "more Brandy should go in");
        helper.assertTrue(Math.abs(cask.getProgress() - aged / 2) < 0.01, "two bottles share the age of one: " + cask.getProgress());
        helper.assertTrue(cask.refusal(new ItemStack(Distilling.SCHNAPPS.get())) == SpiritCaskBlockEntity.Refusal.OTHER_SPIRIT,
                "one spirit at a time");
        while (cask.addSpirit(new ItemStack(Distilling.BRANDY.get()))) {
            helper.assertTrue(cask.getBottles() <= SpiritCaskBlockEntity.capacity(), "the cask shouldn't overfill");
        }
        helper.assertTrue(cask.getBottles() == SpiritCaskBlockEntity.capacity()
                && cask.refusal(new ItemStack(Distilling.BRANDY.get())) == SpiritCaskBlockEntity.Refusal.FULL, "a full cask takes no more");
        helper.assertTrue(signal(helper, CASK) == 15, "comparators read a full cask as 15");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void caskAgesFasterInTheDarkAndFasterStillInARootCellar(GameTestHelper helper) {
        CellarThermometerBlockEntity thermometer = buildCellar(helper);
        helper.setBlock(CELLAR_CORNER, Distilling.SPIRIT_CASK.get());
        SpiritCaskBlockEntity cask = helper.getBlockEntity(CELLAR_CORNER);
        cask.addSpirit(new ItemStack(Distilling.SCHNAPPS.get()));
        double speed = Config.ROOT_CELLAR_AGING_SPEED.get();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(cask.inCellar(), "waiting for the cellar to go dark"))
                .thenExecute(() -> {
                    helper.assertTrue(thermometer.rescan().working(), "the room should be a root cellar");
                    helper.assertTrue(thermometer.rescan().casks() == 1, "the thermometer should count the Spirit Cask");
                    helper.assertTrue(cask.inRootCellar(), "the cask should know it's in a root cellar");
                    helper.assertTrue(cask.speed() == 2 * speed, "in a dark root cellar it should age " + 2 * speed + " times as fast, got "
                            + cask.speed());
                    float before = cask.getProgress();
                    cask.age(50);
                    helper.assertTrue(Math.abs(cask.getProgress() - before - 50 * 2 * speed) < 0.01, "50 ticks should count "
                            + 50 * 2 * speed + ", got " + (cask.getProgress() - before));
                    helper.setBlock(THERMOMETER, Blocks.AIR);
                    helper.assertFalse(cask.inRootCellar(), "with no thermometer it's just a dark room");
                    helper.assertTrue(cask.speed() == 2.0, "a dark room alone should double it, got " + cask.speed());
                })
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void aBrokenCaskKeepsItsSpirit(GameTestHelper helper) {
        helper.setBlock(CASK, Distilling.SPIRIT_CASK.get());
        SpiritCaskBlockEntity cask = helper.getBlockEntity(CASK);
        for (int i = 0; i < 5; i++) {
            cask.addSpirit(new ItemStack(Distilling.BRANDY.get()));
        }
        cask.age(ticksFor(cask, SpiritCaskBlockEntity.agingTime()));
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(CASK);
        List<ItemStack> drops = Block.getDrops(level.getBlockState(pos), level, pos, cask);
        helper.assertTrue(drops.size() == 1 && drops.get(0).is(Distilling.SPIRIT_CASK_ITEM.get()), "a cask should drop itself, got " + drops);
        SpiritContents kept = drops.get(0).get(Distilling.SPIRIT_CONTENTS.get());
        helper.assertTrue(kept != null && kept.spirit() == Distilling.AGED_BRANDY.get() && kept.bottles() == 5,
                "the cask should keep its 5 bottles of Aged Brandy, got " + kept);

        // Placed again, it has its spirit back and shows it.
        BlockPos ground = new BlockPos(0, 1, 0);
        helper.setBlock(ground, Blocks.STONE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack carried = drops.get(0);
        player.setItemInHand(InteractionHand.MAIN_HAND, carried);
        BlockPos groundAbs = helper.absolutePos(ground);
        carried.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(groundAbs).add(0, 0.5, 0), Direction.UP, groundAbs, false)));
        BlockPos placed = ground.above();
        helper.assertBlockPresent(Distilling.SPIRIT_CASK.get(), placed);
        helper.assertBlockProperty(placed, SpiritCaskBlock.STAGE, SpiritCaskBlock.Stage.AGED);
        SpiritCaskBlockEntity moved = helper.getBlockEntity(placed);
        helper.assertTrue(moved.getSpirit() == Distilling.AGED_BRANDY.get() && moved.getBottles() == 5, "the placed cask should hold the brandy");
        helper.succeed();
    }

    // --- The spirits

    @GameTest(template = "empty")
    public static void spiritsGiveTheirEffectsAndTheBottleBack(GameTestHelper helper) {
        drink(helper, Distilling.BRANDY.get(), MobEffects.REGENERATION);
        drink(helper, Distilling.AGED_BRANDY.get(), MobEffects.REGENERATION, MobEffects.DAMAGE_RESISTANCE);
        drink(helper, Distilling.SCHNAPPS.get(), MobEffects.MOVEMENT_SPEED);
        drink(helper, Distilling.AGED_SCHNAPPS.get(), MobEffects.MOVEMENT_SPEED, MobEffects.JUMP);
        drink(helper, Distilling.MOONSHINE.get(), MobEffects.DAMAGE_BOOST);
        drink(helper, Distilling.WHISKEY.get(), MobEffects.DAMAGE_BOOST, MobEffects.FIRE_RESISTANCE);
        for (Item spirit : List.of(Distilling.BRANDY.get(), Distilling.AGED_BRANDY.get(), Distilling.SCHNAPPS.get(),
                Distilling.AGED_SCHNAPPS.get(), Distilling.MOONSHINE.get(), Distilling.WHISKEY.get())) {
            helper.assertTrue(new ItemStack(spirit).is(Distilling.SPIRITS), spirit + " should be in the spirits tag");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyYoungSpiritHasARecipeAndAgesIntoAnother(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(Distilling.agesInto(Distilling.BRANDY.get()) == Distilling.AGED_BRANDY.get(), "Brandy ages into Aged Brandy");
        helper.assertTrue(Distilling.agesInto(Distilling.SCHNAPPS.get()) == Distilling.AGED_SCHNAPPS.get(), "Schnapps into Aged Schnapps");
        helper.assertTrue(Distilling.agesInto(Distilling.MOONSHINE.get()) == Distilling.WHISKEY.get(), "Moonshine into Whiskey");
        helper.assertTrue(Distilling.agesInto(Distilling.WHISKEY.get()) == null, "Whiskey is done");
        List<DistillingRecipe> recipes = level.getRecipeManager().getAllRecipesFor(Distilling.DISTILLING_TYPE.get()).stream()
                .map(holder -> holder.value()).toList();
        for (Item young : List.of(Distilling.BRANDY.get(), Distilling.SCHNAPPS.get(), Distilling.MOONSHINE.get())) {
            helper.assertTrue(recipes.stream().filter(recipe -> recipe.result().is(young)).count() == 1,
                    "there should be exactly one still recipe for " + young);
        }
        helper.assertTrue(recipes.stream().allMatch(recipe -> recipe.result().is(Distilling.SPIRITS)),
                "everything the still makes should be a spirit");
        helper.assertTrue(recipes.stream().filter(recipe -> recipe.botanical().isEmpty()).allMatch(recipe -> Distilling.ages(recipe.result())),
                "every spirit run without a botanical should age in a cask");
        helper.assertTrue(level.getRecipeManager().byKey(ReikosFarming.id("copper_still")).isPresent()
                && level.getRecipeManager().byKey(ReikosFarming.id("spirit_cask")).isPresent(), "the still and the cask should be craftable");
        helper.succeed();
    }

    // --- Helpers

    /** A Copper Still on a campfire, lit or not, its spout facing north. */
    private static CopperStillBlockEntity placeStill(GameTestHelper helper, boolean lit) {
        helper.setBlock(FIRE, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, lit));
        helper.setBlock(STILL, Distilling.COPPER_STILL.get().defaultBlockState().setValue(CopperStillBlock.FACING, Direction.NORTH));
        return helper.getBlockEntity(STILL);
    }

    /** Drinks {@code spirit}: it should leave its bottle and give each of {@code effects}. */
    @SafeVarargs
    private static void drink(GameTestHelper helper, Item spirit, Holder<MobEffect>... effects) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack left = new ItemStack(spirit).finishUsingItem(helper.getLevel(), player);
        helper.assertTrue(left.is(Items.GLASS_BOTTLE), "drinking " + spirit + " should leave the bottle, got " + left);
        for (var effect : effects) {
            helper.assertTrue(player.hasEffect(effect), spirit + " should give " + effect.getRegisteredName());
        }
        helper.assertTrue(player.getActiveEffects().size() == effects.length, spirit + " should give only " + effects.length + " effects");
    }

    /** Ticks that make {@code time} at the cask's speed where it stands. */
    private static int ticksFor(SpiritCaskBlockEntity cask, int time) {
        return (int) Math.ceil(time / cask.speed()) + 1;
    }

    private static int signal(GameTestHelper helper, BlockPos relative) {
        BlockPos pos = helper.absolutePos(relative);
        BlockState state = helper.getLevel().getBlockState(pos);
        return state.getAnalogOutputSignal(helper.getLevel(), pos);
    }

    /** A little root cellar filling the test area, like {@link BreweryTests}: a 3x3 room two blocks high in stone. */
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
