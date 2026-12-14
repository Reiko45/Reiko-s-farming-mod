package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.drinks.Hangovers;
import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import io.github.reiko45.reikosfarming.drinkware.DrinkwareBlockEntity;
import io.github.reiko45.reikosfarming.drinkware.DrinkwareKind;
import io.github.reiko45.reikosfarming.drying.Drying;
import io.github.reiko45.reikosfarming.herbs.HerbDrying;
import io.github.reiko45.reikosfarming.knitting.ColdWeather;
import io.github.reiko45.reikosfarming.planter.KitchenHerbs;
import io.github.reiko45.reikosfarming.tea.Caffeine;
import io.github.reiko45.reikosfarming.tea.TeaAndCoffee;
import io.github.reiko45.reikosfarming.teahouse.KettleWater;
import io.github.reiko45.reikosfarming.teahouse.SteepingRecipe;
import io.github.reiko45.reikosfarming.teahouse.TeaGuests;
import io.github.reiko45.reikosfarming.teahouse.TeaHouse;
import io.github.reiko45.reikosfarming.teahouse.TeaKettleBlock;
import io.github.reiko45.reikosfarming.teahouse.TeaKettleBlockEntity;
import io.github.reiko45.reikosfarming.teahouse.TeaKettleItem;
import io.github.reiko45.reikosfarming.teahouse.TeapotBlockEntity;
import io.github.reiko45.reikosfarming.teahouse.TeapotContents;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the tea house: the Tea Kettle, the Teapot, what steeps into what, Teacups, and villagers who come for tea. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TeaHouseTests {
    private static final BlockPos FIRE = new BlockPos(1, 1, 1);
    private static final BlockPos KETTLE = new BlockPos(1, 2, 1);
    private static final BlockPos TABLE = new BlockPos(3, 1, 2);
    private static final BlockPos POT = new BlockPos(3, 2, 2);
    private static final BlockPos CUPS = new BlockPos(3, 2, 3);
    private static final int LONG_ENOUGH = 100_000;

    private TeaHouseTests() {
    }

    @GameTest(template = "empty")
    public static void kettleBoilsOverAFireAndLiftsOffHot(GameTestHelper helper) {
        helper.setBlock(KETTLE, TeaHouse.TEA_KETTLE.get());
        TeaKettleBlockEntity kettle = helper.getBlockEntity(KETTLE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        helper.useBlock(KETTLE, player);
        helper.assertTrue(kettle.pours() == TeaKettleBlockEntity.MAX_POURS && player.getMainHandItem().is(Items.BUCKET),
                "a bucket fills the kettle for four teapots");
        kettle.heat(LONG_ENOUGH);
        helper.assertFalse(kettle.isHot(), "without a fire under it, it stays cold");

        helper.setBlock(FIRE, Blocks.CAMPFIRE);
        kettle.heat(TeaKettleBlockEntity.boilTime() / 2);
        helper.assertTrue(kettle.fraction() > 0.0F && !kettle.isBoiling(), "on a campfire it heats up");
        kettle.heat(TeaKettleBlockEntity.boilTime());
        helper.assertTrue(kettle.isBoiling() && kettle.isHot(), "and comes to the boil");
        helper.assertBlockProperty(KETTLE, TeaKettleBlock.BOILING, true);

        // Lifted off, the water stays hot a while.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        helper.useBlock(KETTLE, player);
        ItemStack lifted = player.getMainHandItem();
        helper.assertTrue(lifted.is(TeaHouse.TEA_KETTLE_ITEM.get()) && TeaKettleItem.water(lifted).pours() == TeaKettleBlockEntity.MAX_POURS,
                "the kettle lifts off with its water, got " + lifted);
        helper.assertTrue(TeaKettleItem.isHot(lifted, helper.getLevel()), "the water is still hot");
        helper.assertBlockState(KETTLE, state -> state.isAir(), () -> "the kettle is gone from the fire");
        long boiled = TeaKettleItem.water(lifted).boiledAt();
        helper.assertFalse(KettleWater.isHot(boiled, boiled + Config.KETTLE_STAYS_HOT.get() + 1), "it goes cold in the end");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void teapotSteepsLooseTeaIntoFourCups(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(POT, TeaHouse.TEAPOT.get());
        TeapotBlockEntity pot = helper.getBlockEntity(POT);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        // Cold water won't do; the tea goes in first, then hot water from the kettle.
        ItemStack hotKettle = new ItemStack(TeaHouse.TEA_KETTLE_ITEM.get());
        hotKettle.set(TeaHouse.KETTLE_WATER.get(), new KettleWater(2, level.getGameTime()));
        player.setItemInHand(InteractionHand.MAIN_HAND, hotKettle);
        helper.useBlock(POT, player);
        helper.assertTrue(pot.status() == TeapotBlockEntity.Status.EMPTY, "no water before the tea");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TeaAndCoffee.DRIED_TEA_LEAVES.get(), 3));
        helper.useBlock(POT, player);
        helper.assertTrue(pot.status() == TeapotBlockEntity.Status.LEAVES && player.getMainHandItem().getCount() == 2,
                "one helping of tea goes in");
        ItemStack coldKettle = new ItemStack(TeaHouse.TEA_KETTLE_ITEM.get());
        coldKettle.set(TeaHouse.KETTLE_WATER.get(), new KettleWater(1, -1L));
        player.setItemInHand(InteractionHand.MAIN_HAND, coldKettle);
        helper.useBlock(POT, player);
        helper.assertTrue(pot.status() == TeapotBlockEntity.Status.LEAVES, "cold water doesn't steep tea");
        player.setItemInHand(InteractionHand.MAIN_HAND, hotKettle);
        helper.useBlock(POT, player);
        helper.assertTrue(pot.status() == TeapotBlockEntity.Status.STEEPING, "hot water steeps it");
        helper.assertTrue(TeaKettleItem.water(player.getMainHandItem()).pours() == 1, "the kettle has one teapot's worth left");
        helper.assertTrue(player.getUUID().equals(pot.host()), "whoever poured is the host");

        pot.steep(LONG_ENOUGH);
        Item tea = HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) ? MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "hotteaitem")
                : TeaAndCoffee.TEA.get();
        helper.assertTrue(pot.status() == TeapotBlockEntity.Status.READY && pot.getTea().is(tea) && pot.cups() == 4,
                "four cups of " + tea + ", got " + pot.getTea());

        // A Teacup pours a cup into it; an empty hand takes the tea as it is.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TeaHouse.TEACUP.get()));
        helper.useBlock(POT, player);
        ItemStack cup = player.getMainHandItem();
        helper.assertTrue(cup.is(TeaHouse.FILLED_TEACUP.get()) && Drinkware.poured(cup) == tea, "a cup of tea, got " + cup);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(POT, player);
        helper.assertTrue(player.getInventory().countItem(tea) == 1 && pot.cups() == 2, "a cup straight from the pot");

        // Left sitting, black tea stews; picked up, the pot keeps what's in it.
        pot.steep(Config.TEA_STEW_TIME.get());
        helper.assertTrue(pot.getTea().is(TeaHouse.STEWED_TEA.get()) && pot.cups() == 2, "left too long it stews, got " + pot.getTea());
        player.getInventory().clearContent();
        player.setShiftKeyDown(true);
        helper.useBlock(POT, player);
        TeapotContents carried = player.getMainHandItem().get(TeaHouse.TEAPOT_CONTENTS.get());
        helper.assertTrue(carried != null && carried.tea().is(TeaHouse.STEWED_TEA.get()) && carried.tea().getCount() == 2,
                "the teapot is carried off with its tea");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blendsAndHerbsSteepIntoTheirTeas(GameTestHelper helper) {
        boolean foodExtended = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED);
        expect(helper, TeaHouse.CHAI_BLEND.get(), foodExtended ? fe("chaiteaitem") : TeaHouse.CHAI.get(), false);
        expect(helper, TeaHouse.EARL_GREY_BLEND.get(), foodExtended ? fe("earlgreyteaitem") : TeaHouse.EARL_GREY.get(), true);
        expect(helper, TeaAndCoffee.TEA_LEAVES.get(), foodExtended ? fe("greenteaitem") : TeaHouse.GREEN_TEA.get(), true);
        expect(helper, TeaHouse.GARDEN_BLEND.get(), TeaHouse.GARDEN_TEA.get(), false);
        expect(helper, TeaHouse.BEDTIME_BLEND.get(), TeaHouse.BEDTIME_TEA.get(), false);
        expect(helper, HerbDrying.DRIED_CHAMOMILE.get(), HerbDrying.CHAMOMILE_TEA.get(), false);
        expect(helper, KitchenHerbs.MINT.herb().get(), KitchenHerbs.MINT_TEA.get(), false);
        expect(helper, Drying.DRIED_HERBS.get(), Drying.HERBAL_TEA.get(), false);
        helper.assertTrue(TeapotBlockEntity.recipeFor(helper.getLevel(), new ItemStack(Items.WHEAT)).isEmpty(), "wheat isn't tea");
        for (var blend : TeaHouse.BLENDS) {
            helper.assertTrue(helper.getLevel().getRecipeManager().byKey(blend.getId()).isPresent(), blend.getId() + " should be craftable");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aCupOfTeaWorksLikeTheTea(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack chai = Drinkware.fill(DrinkwareKind.TEACUP, new ItemStack(TeaHouse.CHAI.get()));
        helper.assertTrue(chai.is(TeaHouse.FILLED_TEACUP.get()), "chai goes in a teacup");
        helper.assertTrue(Drinkware.fill(DrinkwareKind.TEACUP, new ItemStack(TeaAndCoffee.COFFEE.get())).is(TeaHouse.FILLED_TEACUP.get()),
                "so does coffee");
        helper.assertTrue(Drinkware.glassFor(new ItemStack(Items.HONEY_BOTTLE)) != DrinkwareKind.TEACUP, "honey doesn't");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(Caffeine.perkUp(player, chai), "a cup of chai perks you up");
        helper.assertTrue(ColdWeather.isWarming(chai), "and warms you");
        helper.assertTrue(ColdWeather.isWarming(Drinkware.fill(DrinkwareKind.TEACUP, new ItemStack(TeaHouse.GARDEN_TEA.get()))),
                "a cup of Garden Tea warms you");
        helper.assertTrue(Hangovers.cures(Drinkware.fill(DrinkwareKind.TEACUP, new ItemStack(TeaAndCoffee.COFFEE.get()))),
                "a cup of coffee cures a hangover");

        // Drinking a cup of Garden Tea gives its Resistance and leaves the cup; a cup of Bedtime Tea soothes like chamomile.
        ItemStack garden = Drinkware.fill(DrinkwareKind.TEACUP, new ItemStack(TeaHouse.GARDEN_TEA.get()));
        player.getFoodData().setFoodLevel(10);
        ItemStack left = garden.finishUsingItem(level, player);
        helper.assertTrue(left.is(TeaHouse.TEACUP.get()), "the teacup is left, got " + left);
        helper.assertTrue(player.hasEffect(MobEffects.DAMAGE_RESISTANCE), "Garden Tea gives Resistance");
        player.addEffect(new MobEffectInstance(MobEffects.POISON, 600));
        ItemStack bedtime = Drinkware.fill(DrinkwareKind.TEACUP, new ItemStack(TeaHouse.BEDTIME_TEA.get()));
        NeoForge.EVENT_BUS.post(new LivingEntityUseItemEvent.Finish(player, bedtime, 0, new ItemStack(TeaHouse.TEACUP.get())));
        helper.assertFalse(player.hasEffect(MobEffects.POISON), "a cup of Bedtime Tea soothes the poison away");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void villagersComeForTea(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(TABLE, Blocks.OAK_PLANKS);
        helper.setBlock(TABLE.south(), Blocks.OAK_PLANKS);
        helper.setBlock(POT, TeaHouse.TEAPOT.get());
        TeapotBlockEntity pot = helper.getBlockEntity(POT);
        UUID host = UUID.randomUUID();
        pot.addLeaves(new ItemStack(TeaHouse.CHAI_BLEND.get()));
        pot.addHotWater(host);
        pot.steep(LONG_ENOUGH);
        Villager villager = helper.spawn(EntityType.VILLAGER, new BlockPos(4, 1, 2));
        villager.setNoAi(true);

        // No cup set out, no guest.
        TeaGuests.tick(level, pot, true);
        TeaGuests.tick(level, pot, true);
        helper.assertTrue(pot.cups() == 4, "without a teacup set out nobody comes");

        helper.setBlock(CUPS, Drinkware.DRINKWARE.get());
        DrinkwareBlockEntity cups = helper.getBlockEntity(CUPS);
        cups.set(0, new ItemStack(TeaHouse.TEACUP.get()));
        TeaGuests.tick(level, pot, true); // calls the villager over
        TeaGuests.tick(level, pot, true); // they're close enough: served
        helper.assertTrue(pot.cups() == 3, "the guest has a cup");
        int gossip = villager.getGossips().getReputation(host, type -> type == GossipType.MINOR_POSITIVE);
        int expected = Config.TEA_GUEST_GOSSIP.get() + Config.TEA_GUEST_GOSSIP.get() / 2;
        helper.assertTrue(gossip == expected, "a blend pleases them: gossip " + expected + ", got " + gossip);
        helper.assertTrue(TeaGuests.hadTeaToday(villager) && !TeaGuests.canBeGuest(villager), "once a day");

        TeaGuests.tick(level, pot, true);
        TeaGuests.tick(level, pot, true);
        helper.assertTrue(pot.cups() == 3, "they don't come back the same day");
        helper.succeed();
    }

    // --- Helpers

    private static Item fe(String name) {
        return MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, name);
    }

    /** Checks the teapot steeps {@code loose} into four cups of {@code tea}, and whether that stews. */
    private static void expect(GameTestHelper helper, Item loose, Item tea, boolean stews) {
        SteepingRecipe recipe = TeapotBlockEntity.recipeFor(helper.getLevel(), new ItemStack(loose)).orElse(null);
        helper.assertTrue(recipe != null && recipe.result().is(tea) && recipe.result().getCount() == 4,
                loose + " should steep into four " + tea + ", got " + (recipe == null ? "nothing" : recipe.result()));
        helper.assertTrue(recipe.stewed().isPresent() == stews, tea + (stews ? " should" : " shouldn't") + " stew");
        helper.assertTrue(new ItemStack(tea).is(TeaHouse.TEACUP_DRINKS), tea + " should go in a teacup");
    }
}
