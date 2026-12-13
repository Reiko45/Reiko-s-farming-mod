package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.cane.CanePressing;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.datagen.ModBiomeModifierProvider;
import io.github.reiko45.reikosfarming.distillery.CopperStillBlock;
import io.github.reiko45.reikosfarming.distillery.CopperStillBlockEntity;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.distillery.SpiritCaskBlock;
import io.github.reiko45.reikosfarming.distillery.SpiritCaskBlockEntity;
import io.github.reiko45.reikosfarming.drying.Drying;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.ferment.FermentationCrockBlockEntity;
import io.github.reiko45.reikosfarming.spice.SpiceGarden;
import io.github.reiko45.reikosfarming.spirits.AgaveBlock;
import io.github.reiko45.reikosfarming.spirits.JuniperBushBlock;
import io.github.reiko45.reikosfarming.spirits.Spirits;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.levelgen.feature.configurations.RandomPatchConfiguration;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Tests for rum, vodka, gin and tequila: the washes from the crock, the Copper Still's basket of botanicals, the Spirit Cask,
 * the Juniper Bush and the Agave.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SpiritsTests {
    private static final BlockPos FIRE = new BlockPos(2, 1, 2);
    private static final BlockPos STILL = new BlockPos(2, 2, 2);
    private static final BlockPos CASK = new BlockPos(2, 2, 1);
    private static final BlockPos CROCK = new BlockPos(2, 1, 2);
    private static final BlockPos SOIL = new BlockPos(2, 0, 2);
    private static final BlockPos PLANT = new BlockPos(2, 1, 2);
    private static final int LONG_ENOUGH = 10_000;

    private SpiritsTests() {
    }

    // --- The washes from the Fermentation Crock

    @GameTest(template = "empty")
    public static void crockFermentsMolassesPotatoesAndAgaveForTheStill(GameTestHelper helper) {
        helper.setBlock(CROCK, Fermentation.CROCK.get());
        FermentationCrockBlockEntity crock = helper.getBlockEntity(CROCK);
        crock.fillWithWater();
        helper.assertTrue(crock.addIngredient(new ItemStack(CanePressing.MOLASSES.get(), 8), false) == 8, "molasses should go in");
        crock.ferment(LONG_ENOUGH);
        ItemStack wash = crock.takeResults();
        helper.assertTrue(wash.is(Spirits.MOLASSES_WASH.get()) && wash.getCount() == 8, "8 Molasses should make 8 Molasses Wash, got " + wash);

        crock.takeAll();
        crock.fillWithWater();
        helper.assertTrue(crock.addIngredient(new ItemStack(Items.POTATO, 8), false) == 8, "potatoes should go in");
        helper.assertTrue(crock.addSeasoning(new ItemStack(Brewing.MALT.get()), false) == 1, "a Malt should go in as the seasoning");
        crock.ferment(LONG_ENOUGH);
        ItemStack mash = crock.takeResults();
        helper.assertTrue(mash.is(Spirits.POTATO_MASH.get()) && mash.getCount() == 8, "8 potatoes and a Malt should make 8 Potato Mash, got " + mash);
        helper.assertTrue(crock.getSeasoning().isEmpty(), "the Malt should be used");

        crock.takeAll();
        crock.fillWithWater();
        crock.addIngredient(new ItemStack(Items.POTATO, 4), false);
        crock.ferment(LONG_ENOUGH);
        helper.assertFalse(crock.takeResults().is(Spirits.POTATO_MASH.get()), "potatoes without a Malt shouldn't make mash");

        crock.takeAll();
        crock.fillWithWater();
        helper.assertTrue(crock.addIngredient(new ItemStack(Spirits.ROASTED_AGAVE.get(), 4), false) == 4, "roasted agave should go in");
        crock.ferment(LONG_ENOUGH);
        ItemStack agave = crock.takeResults();
        helper.assertTrue(agave.is(Spirits.AGAVE_WASH.get()) && agave.getCount() == 4, "4 Roasted Agave should make 4 Agave Wash, got " + agave);
        helper.succeed();
    }

    // --- The Copper Still and its basket

    @GameTest(template = "empty")
    public static void stillRunsMolassesWashIntoWhiteRumOrWithSpiceIntoSpicedRum(GameTestHelper helper) {
        CopperStillBlockEntity still = placeStill(helper);
        helper.assertTrue(still.addWash(new ItemStack(Spirits.MOLASSES_WASH.get(), 8), false) == 8, "Molasses Wash should go in");
        helper.assertTrue(still.distil(CopperStillBlockEntity.distilTime()) == CopperStillBlockEntity.Distil.DISTILLED, "it should distil");
        helper.assertTrue(still.getSpirit() == Spirits.WHITE_RUM.get(), "four Molasses Wash should run off White Rum, got " + still.getSpirit());
        helper.assertTrue(still.drawOff().is(Spirits.WHITE_RUM.get()), "a bottle of White Rum should draw off");

        helper.assertTrue(still.isBotanical(new ItemStack(SpiceGarden.CINNAMON_BARK.get())), "cinnamon goes in the basket");
        helper.assertFalse(still.isBotanical(new ItemStack(Spirits.MOLASSES_WASH.get())), "the wash goes in the pot, not the basket");
        helper.assertFalse(still.distils(new ItemStack(Items.CHARCOAL)), "and Charcoal in the basket, not the pot");
        helper.assertTrue(still.addBotanical(new ItemStack(SpiceGarden.CINNAMON_BARK.get(), 2), false) == 2, "two cinnamon should go in");
        helper.assertTrue(still.addBotanical(new ItemStack(Items.CHARCOAL), false) == 0, "one botanical at a time");
        helper.assertTrue(still.distil(CopperStillBlockEntity.distilTime()) == CopperStillBlockEntity.Distil.DISTILLED, "it should distil");
        helper.assertTrue(still.getSpirit() == Spirits.SPICED_RUM.get(), "with cinnamon in the basket it should run off Spiced Rum, got "
                + still.getSpirit());
        helper.assertTrue(still.getBotanicals().getCount() == 1, "the bottle should use one cinnamon");
        helper.assertTrue(still.getWash().isEmpty(), "and the last of the wash");
        helper.assertTrue(new ItemStack(SpiceGarden.GROUND_VANILLA.get()).is(Spirits.RUM_SPICES), "vanilla spices rum too");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void charcoalInTheBasketFiltersMashIntoVodka(GameTestHelper helper) {
        CopperStillBlockEntity still = placeStill(helper);
        helper.assertTrue(still.addWash(new ItemStack(Spirits.POTATO_MASH.get(), 8), false) == 8, "Potato Mash should go in");
        helper.assertTrue(still.distil(CopperStillBlockEntity.distilTime()) == CopperStillBlockEntity.Distil.NEEDS_BOTANICAL,
                "Potato Mash needs Charcoal in the basket");
        helper.assertTrue(still.neededBotanical().map(needed -> needed.test(new ItemStack(Items.CHARCOAL))).orElse(false),
                "the still should say it needs Charcoal");
        helper.assertTrue(still.getSpiritBottles() == 0, "nothing runs off without it");

        // Right-clicking with Charcoal puts it in the basket.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CHARCOAL, 3));
        helper.useBlock(STILL, player);
        helper.assertTrue(still.getBotanicals().is(Items.CHARCOAL) && still.getBotanicals().getCount() == 3, "the Charcoal should go in the basket");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "and out of the hand");
        helper.assertTrue(still.distil(CopperStillBlockEntity.distilTime()) == CopperStillBlockEntity.Distil.DISTILLED, "now it should distil");
        helper.assertTrue(still.getSpirit() == Spirits.VODKA.get(), "Potato Mash through Charcoal should run off Vodka, got " + still.getSpirit());
        helper.assertTrue(still.getBotanicals().getCount() == 2, "using one Charcoal");
        still.drawOff();

        // Sneaking with an empty hand takes the wash out, then the botanicals.
        player.setShiftKeyDown(true);
        helper.useBlock(STILL, player);
        helper.assertTrue(player.getInventory().countItem(Spirits.POTATO_MASH.get()) == 4, "the Potato Mash left should come back first");
        player.getInventory().clearContent(); // it lands in the empty hand, which would put it back in
        helper.useBlock(STILL, player);
        helper.assertTrue(player.getInventory().countItem(Items.CHARCOAL) == 2 && still.getBotanicals().isEmpty(), "then the Charcoal");
        player.setShiftKeyDown(false);

        // Grain Mash runs into Moonshine plain, and into Vodka through Charcoal.
        still.addWash(new ItemStack(Distilling.GRAIN_MASH.get(), 8), false);
        still.distil(CopperStillBlockEntity.distilTime());
        helper.assertTrue(still.getSpirit() == Distilling.MOONSHINE.get(), "plain Grain Mash should still make Moonshine");
        still.drawOff();
        still.addBotanical(new ItemStack(Items.CHARCOAL), false);
        still.distil(CopperStillBlockEntity.distilTime());
        helper.assertTrue(still.getSpirit() == Spirits.VODKA.get(), "Grain Mash through Charcoal should make Vodka, got " + still.getSpirit());
        helper.assertTrue(still.getBotanicals().isEmpty(), "using the Charcoal");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ginBotanicalsRunTwoVodkaIntoTwoGin(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        NonNullList<ItemStack> grid = NonNullList.withSize(4, ItemStack.EMPTY);
        grid.set(0, new ItemStack(Spirits.JUNIPER_BERRIES.get()));
        grid.set(1, new ItemStack(Spirits.JUNIPER_BERRIES.get()));
        grid.set(2, new ItemStack(Spirits.JUNIPER_BERRIES.get()));
        grid.set(3, new ItemStack(Drying.DRIED_HERBS.get()));
        CraftingInput input = CraftingInput.of(2, 2, grid);
        ItemStack botanicals = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(botanicals.is(Spirits.GIN_BOTANICALS.get()) && botanicals.getCount() == 3,
                "three Juniper Berries and Dried Herbs should make three Gin Botanicals, got " + botanicals);
        for (Item herb : List.of(SpiceGarden.PEPPERCORNS.get(), SpiceGarden.CINNAMON_BARK.get(), SpiceGarden.BLACK_PEPPER.get())) {
            helper.assertTrue(new ItemStack(herb).is(Spirits.GIN_HERBS), herb + " should go in Gin Botanicals");
        }

        CopperStillBlockEntity still = placeStill(helper);
        helper.assertTrue(still.addWash(new ItemStack(Spirits.VODKA.get(), 4), false) == 4, "Vodka goes in the pot to run again");
        helper.assertTrue(still.missing() == CopperStillBlockEntity.Distil.NEEDS_BOTANICAL, "Vodka needs Gin Botanicals to run again");

        IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(STILL), Direction.UP);
        helper.assertTrue(items != null && items.getSlots() == 2, "hoppers should see the pot and the basket");
        helper.assertTrue(items.insertItem(0, botanicals.copyWithCount(1), false).getCount() == 1, "botanicals don't go in the pot");
        helper.assertTrue(items.insertItem(1, botanicals.copyWithCount(1), false).isEmpty(), "but in the basket");
        helper.assertTrue(items.extractItem(1, 1, false).isEmpty(), "and hoppers can't take them back out");

        helper.assertTrue(still.distil(CopperStillBlockEntity.distilTime()) == CopperStillBlockEntity.Distil.DISTILLED, "it should distil");
        helper.assertTrue(still.getSpirit() == Spirits.GIN.get() && still.getSpiritBottles() == 2, "two Vodka should run into two Gin, got "
                + still.getSpiritBottles() + " " + still.getSpirit());
        helper.assertTrue(still.getWash().getCount() == 2 && still.getBotanicals().isEmpty(), "using two Vodka and the botanicals");
        helper.assertTrue(still.distil(CopperStillBlockEntity.distilTime()) == CopperStillBlockEntity.Distil.NEEDS_BOTANICAL,
                "no more Gin without more botanicals");

        // Broken, the still gives back its wash and botanicals.
        still.addBotanical(botanicals.copyWithCount(1), false);
        clearItems(helper, STILL);
        level.destroyBlock(helper.absolutePos(STILL), false);
        helper.assertTrue(dropped(helper, STILL, Spirits.VODKA.get()) == 2 && dropped(helper, STILL, Spirits.GIN_BOTANICALS.get()) == 1,
                "a broken still should drop its Vodka and its botanicals");
        clearItems(helper, STILL);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void stillRunsAgaveWashIntoTequila(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (var type : List.of(RecipeType.SMELTING, RecipeType.SMOKING, RecipeType.CAMPFIRE_COOKING)) {
            var roasted = level.getRecipeManager().getRecipeFor(type, new SingleRecipeInput(new ItemStack(Spirits.AGAVE_HEART.get())), level);
            helper.assertTrue(roasted.isPresent() && roasted.get().value().getResultItem(level.registryAccess()).is(Spirits.ROASTED_AGAVE.get()),
                    "an Agave Heart should roast in " + type);
        }
        CopperStillBlockEntity still = placeStill(helper);
        still.addWash(new ItemStack(Spirits.AGAVE_WASH.get(), 3), false);
        helper.assertTrue(still.distil(CopperStillBlockEntity.distilTime()) == CopperStillBlockEntity.Distil.NEEDS_MORE, "three isn't enough");
        still.addWash(new ItemStack(Spirits.AGAVE_WASH.get()), false);
        // Charcoal left in the basket isn't wanted for tequila, and isn't used.
        still.addBotanical(new ItemStack(Items.CHARCOAL), false);
        helper.assertTrue(still.distil(CopperStillBlockEntity.distilTime()) == CopperStillBlockEntity.Distil.DISTILLED, "four should distil");
        helper.assertTrue(still.getSpirit() == Spirits.TEQUILA_BLANCO.get(), "Agave Wash should run off Tequila Blanco, got " + still.getSpirit());
        helper.assertTrue(still.getBotanicals().getCount() == 1, "a botanical no recipe asks for stays in the basket");

        // It runs into a cask in front of the spout like any spirit.
        helper.setBlock(CASK, Distilling.SPIRIT_CASK.get());
        helper.assertTrue(still.pourIntoCask(), "the Tequila should run into the cask");
        SpiritCaskBlockEntity cask = helper.getBlockEntity(CASK);
        helper.assertTrue(cask.getSpirit() == Spirits.TEQUILA_BLANCO.get() && cask.getStage() == SpiritCaskBlock.Stage.AGEING,
                "Tequila Blanco ages in the cask");
        helper.succeed();
    }

    // --- The Spirit Cask

    @GameTest(template = "empty")
    public static void caskAgesRumIntoDarkRumAndTequilaOnIntoAnejo(GameTestHelper helper) {
        helper.assertTrue(Distilling.agesInto(Spirits.WHITE_RUM.get()) == Spirits.DARK_RUM.get(), "White Rum ages into Dark Rum");
        helper.assertTrue(Distilling.agesInto(Spirits.TEQUILA_BLANCO.get()) == Spirits.TEQUILA_REPOSADO.get(), "Blanco into Reposado");
        helper.assertTrue(Distilling.agesInto(Spirits.TEQUILA_REPOSADO.get()) == Spirits.TEQUILA_ANEJO.get(), "Reposado into Anejo");
        for (Item done : List.of(Spirits.DARK_RUM.get(), Spirits.SPICED_RUM.get(), Spirits.VODKA.get(), Spirits.GIN.get(),
                Spirits.TEQUILA_ANEJO.get())) {
            helper.assertTrue(Distilling.agesInto(done) == null, done + " doesn't age");
        }

        helper.setBlock(CASK, Distilling.SPIRIT_CASK.get());
        SpiritCaskBlockEntity cask = helper.getBlockEntity(CASK);
        helper.assertTrue(cask.refusal(new ItemStack(Spirits.VODKA.get())) == SpiritCaskBlockEntity.Refusal.NOT_YOUNG, "Vodka doesn't age");
        helper.assertTrue(cask.addSpirit(new ItemStack(Spirits.WHITE_RUM.get())) && cask.addSpirit(new ItemStack(Spirits.WHITE_RUM.get())),
                "White Rum should go in");
        cask.age(ticksFor(cask));
        helper.assertTrue(cask.getSpirit() == Spirits.DARK_RUM.get() && cask.getStage() == SpiritCaskBlock.Stage.AGED,
                "the White Rum should age into Dark Rum, is " + cask.getSpirit());
        helper.assertTrue(cask.drawOff().is(Spirits.DARK_RUM.get()) && cask.drawOff().is(Spirits.DARK_RUM.get()), "two Dark Rum draw off");

        helper.assertTrue(cask.addSpirit(new ItemStack(Spirits.TEQUILA_BLANCO.get())), "Tequila Blanco should go in");
        cask.age(ticksFor(cask));
        helper.assertTrue(cask.getSpirit() == Spirits.TEQUILA_REPOSADO.get(), "it should rest into Reposado, is " + cask.getSpirit());
        helper.assertTrue(cask.getStage() == SpiritCaskBlock.Stage.AGEING, "and keep ageing");
        helper.assertTrue(cask.refusal(new ItemStack(Spirits.TEQUILA_REPOSADO.get())) == SpiritCaskBlockEntity.Refusal.NONE,
                "more Reposado can go in with it");
        cask.age(ticksFor(cask));
        helper.assertTrue(cask.getSpirit() == Spirits.TEQUILA_ANEJO.get() && cask.getStage() == SpiritCaskBlock.Stage.AGED,
                "left as long again it should age into Anejo, is " + cask.getSpirit());
        helper.assertBlockProperty(CASK, SpiritCaskBlock.STAGE, SpiritCaskBlock.Stage.AGED);
        helper.succeed();
    }

    // --- The plants

    @GameTest(template = "empty")
    public static void agaveGrowsOnSandAndHasItsHeartCutOut(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(PLANT);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Spirits.AGAVE_PUP.get(), 2));
        helper.setBlock(SOIL, Blocks.STONE);
        plantOn(helper, player);
        helper.assertBlockPresent(Blocks.AIR, PLANT);
        helper.setBlock(SOIL, Blocks.SAND);
        plantOn(helper, player);
        helper.assertBlockPresent(Spirits.AGAVE.get(), PLANT);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "planting should use the pup");
        helper.assertTrue(Spirits.AGAVE.get().defaultBlockState().canSurvive(level, pos), "an agave grows on sand");
        helper.setBlock(SOIL, Blocks.TERRACOTTA);
        helper.assertTrue(level.getBlockState(pos).canSurvive(level, pos), "and on terracotta");
        helper.setBlock(SOIL, Blocks.SAND);

        AgaveBlock agave = Spirits.AGAVE.get();
        for (int age = 1; age <= AgaveBlock.MAX_AGE; age++) {
            agave.performBonemeal(level, level.getRandom(), pos, level.getBlockState(pos));
            helper.assertBlockProperty(PLANT, AgaveBlock.AGE, age);
        }
        helper.assertTrue(AgaveBlock.isRipe(level.getBlockState(pos)), "it should be ripe");

        clearItems(helper, PLANT);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(PLANT, player);
        helper.assertTrue(dropped(helper, PLANT, Spirits.AGAVE_HEART.get()) == 1, "cutting it should give its Agave Heart");
        helper.assertBlockPresent(Spirits.AGAVE.get(), PLANT);
        helper.assertBlockProperty(PLANT, AgaveBlock.AGE, 0);
        clearItems(helper, PLANT);

        // The harvesters cut it the same way, and now and then there's a second pup.
        int pups = 0;
        int cuts = 200;
        for (int i = 0; i < cuts; i++) {
            helper.setBlock(PLANT, ripe(Spirits.AGAVE.get().defaultBlockState(), AgaveBlock.AGE, AgaveBlock.MAX_AGE));
            List<ItemStack> drops = new ArrayList<>();
            helper.assertTrue(RightClickHarvest.harvest(level, pos, level.getBlockState(pos), null, ItemStack.EMPTY, drops::add),
                    "the harvesters should cut a ripe agave");
            helper.assertTrue(drops.stream().filter(stack -> stack.is(Spirits.AGAVE_HEART.get())).count() == 1, "one heart a cut");
            pups += drops.stream().filter(stack -> stack.is(Spirits.AGAVE_PUP.get())).mapToInt(ItemStack::getCount).sum();
        }
        helper.assertTrue(pups > cuts / 4 && pups < cuts * 3 / 4, "about half the cuts should find a second pup, got " + pups);

        helper.setBlock(PLANT, ripe(Spirits.AGAVE.get().defaultBlockState(), AgaveBlock.AGE, AgaveBlock.MAX_AGE));
        level.destroyBlock(pos, true);
        helper.assertTrue(dropped(helper, PLANT, Spirits.AGAVE_PUP.get()) == 1 && dropped(helper, PLANT, Spirits.AGAVE_HEART.get()) == 1,
                "a broken ripe agave should drop its pup and its heart");
        clearItems(helper, PLANT);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void juniperBushesArePickedForBerries(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(PLANT);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Spirits.JUNIPER_CUTTING.get()));
        helper.setBlock(SOIL, Blocks.GRASS_BLOCK);
        plantOn(helper, player);
        helper.assertBlockPresent(Spirits.JUNIPER_BUSH.get(), PLANT);
        JuniperBushBlock bush = Spirits.JUNIPER_BUSH.get();
        for (int age = 1; age <= JuniperBushBlock.MAX_AGE; age++) {
            bush.performBonemeal(level, level.getRandom(), pos, level.getBlockState(pos));
        }
        helper.assertTrue(JuniperBushBlock.isRipe(level.getBlockState(pos)), "it should be ripe");

        clearItems(helper, PLANT);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(PLANT, player);
        int berries = dropped(helper, PLANT, Spirits.juniperBerries());
        helper.assertTrue(berries >= 2 && berries <= 3, "picking should give 2 or 3 juniper berries, got " + berries);
        helper.assertBlockProperty(PLANT, JuniperBushBlock.AGE, JuniperBushBlock.PICKED_AGE);

        helper.setBlock(PLANT, ripe(bush.defaultBlockState(), JuniperBushBlock.AGE, JuniperBushBlock.MAX_AGE));
        List<ItemStack> drops = new ArrayList<>();
        helper.assertTrue(RightClickHarvest.harvest(level, pos, level.getBlockState(pos), null, ItemStack.EMPTY, drops::add),
                "the harvesters should pick a ripe bush");
        helper.assertTrue(drops.stream().anyMatch(stack -> stack.is(Spirits.juniperBerries())), "the harvesters should get berries");

        clearItems(helper, PLANT);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        helper.useBlock(PLANT, player);
        helper.assertTrue(dropped(helper, PLANT, Spirits.JUNIPER_CUTTING.get()) == 1, "shears should snip a cutting");
        helper.assertBlockProperty(PLANT, JuniperBushBlock.AGE, JuniperBushBlock.SNIPPED_AGE);
        clearItems(helper, PLANT);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void juniperAndAgaveFollowHarvestCraftAndGrowWild(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        boolean crops = HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) && Config.HARVESTCRAFT_INTEGRATION.get();
        Item hcJuniper = MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "juniperberryitem");
        helper.assertTrue(Spirits.juniperBerries() == (crops ? hcJuniper : Spirits.JUNIPER_BERRIES.get()),
                "a bush should give " + (crops ? "HarvestCraft's juniper berries" : "Juniper Berries") + ", gives " + Spirits.juniperBerries());
        helper.assertTrue(new ItemStack(Spirits.JUNIPER_BERRIES.get()).is(Spirits.CROPS_JUNIPER_BERRY), "ours join c:crops/juniperberry");
        helper.assertTrue(new ItemStack(Spirits.AGAVE_HEART.get()).is(Spirits.ROASTABLE_AGAVE)
                && new ItemStack(Spirits.AGAVE_HEART.get()).is(Spirits.CROPS_AGAVE), "the heart roasts and joins c:crops/agave");
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            helper.assertTrue(new ItemStack(hcJuniper).is(Spirits.CROPS_JUNIPER_BERRY), "HarvestCraft's juniper makes Gin Botanicals");
            Item hcAgave = MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "agaveitem");
            helper.assertTrue(new ItemStack(hcAgave).is(Spirits.ROASTABLE_AGAVE), "HarvestCraft's agave roasts too");
        }

        List<Almanac.Entry> entries = Almanac.entries(level);
        helper.assertTrue(entries.stream().anyMatch(entry -> entry.seed() == Spirits.JUNIPER_CUTTING.get())
                && entries.stream().anyMatch(entry -> entry.seed() == Spirits.AGAVE_PUP.get()), "the Almanac should list juniper and agave");

        var biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
        helper.assertTrue(biomes.getHolderOrThrow(Biomes.TAIGA).is(Spirits.HAS_WILD_JUNIPER), "juniper grows wild in taigas");
        helper.assertTrue(biomes.getHolderOrThrow(Biomes.DESERT).is(Spirits.HAS_WILD_AGAVE), "agave in deserts");
        helper.assertFalse(biomes.getHolderOrThrow(Biomes.DESERT).is(Spirits.HAS_WILD_JUNIPER), "but no juniper there");
        var modifiers = level.registryAccess().registryOrThrow(NeoForgeRegistries.Keys.BIOME_MODIFIERS);
        helper.assertTrue(modifiers.containsKey(ModBiomeModifierProvider.WILD_JUNIPER_MODIFIER)
                && modifiers.containsKey(ModBiomeModifierProvider.WILD_AGAVE_MODIFIER), "the wild plant biome modifiers should load");
        var features = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        var agavePatch = ((RandomPatchConfiguration) features.getOrThrow(ModBiomeModifierProvider.WILD_AGAVE).config()).feature().value();
        helper.setBlock(SOIL, Blocks.SAND);
        helper.assertTrue(agavePatch.place(level, level.getChunkSource().getGenerator(), level.getRandom(), helper.absolutePos(PLANT)),
                "a wild agave should grow on sand");
        helper.assertBlockProperty(PLANT, AgaveBlock.AGE, AgaveBlock.MAX_AGE);
        helper.setBlock(PLANT, Blocks.AIR);
        var juniperPatch = ((RandomPatchConfiguration) features.getOrThrow(ModBiomeModifierProvider.WILD_JUNIPER).config()).feature().value();
        helper.setBlock(SOIL, Blocks.PODZOL);
        helper.assertTrue(juniperPatch.place(level, level.getChunkSource().getGenerator(), level.getRandom(), helper.absolutePos(PLANT)),
                "a wild juniper should grow on podzol");
        helper.assertBlockProperty(PLANT, JuniperBushBlock.AGE, JuniperBushBlock.MAX_AGE);

        List<VillagerTrades.ItemListing> generic = new ArrayList<>();
        NeoForge.EVENT_BUS.post(new WandererTradesEvent(generic, new ArrayList<>(), level.registryAccess()));
        for (Item sold : List.of(Spirits.JUNIPER_CUTTING.get(), Spirits.AGAVE_PUP.get())) {
            helper.assertTrue(generic.stream().map(listing -> listing.getOffer(null, level.getRandom()))
                    .anyMatch(offer -> offer != null && offer.getResult().is(sold)), "wandering traders should sell " + sold);
        }
        helper.succeed();
    }

    // --- The spirits

    @GameTest(template = "empty")
    public static void newSpiritsGiveTheirEffectsAndShareTheDrinkTags(GameTestHelper helper) {
        drink(helper, Spirits.WHITE_RUM.get(), MobEffects.DOLPHINS_GRACE);
        drink(helper, Spirits.DARK_RUM.get(), MobEffects.DOLPHINS_GRACE, MobEffects.WATER_BREATHING);
        drink(helper, Spirits.SPICED_RUM.get(), MobEffects.DOLPHINS_GRACE, MobEffects.FIRE_RESISTANCE);
        drink(helper, Spirits.VODKA.get(), MobEffects.DAMAGE_RESISTANCE);
        drink(helper, Spirits.GIN.get(), MobEffects.NIGHT_VISION);
        drink(helper, Spirits.TEQUILA_BLANCO.get(), MobEffects.JUMP);
        drink(helper, Spirits.TEQUILA_REPOSADO.get(), MobEffects.JUMP, MobEffects.SLOW_FALLING);
        drink(helper, Spirits.TEQUILA_ANEJO.get(), MobEffects.JUMP, MobEffects.SLOW_FALLING);
        String[][] tags = {
                {"rum", "white_rum", "dark_rum", "spiced_rum"}, {"vodka", "vodka"}, {"gin", "gin"},
                {"tequila", "tequila_blanco", "tequila_reposado", "tequila_anejo"}};
        for (String[] tag : tags) {
            var drinks = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "drinks/" + tag[0]));
            for (int i = 1; i < tag.length; i++) {
                ItemStack stack = new ItemStack(helper.getLevel().registryAccess().registryOrThrow(Registries.ITEM)
                        .get(ReikosFarming.id(tag[i])));
                helper.assertTrue(stack.is(drinks) && stack.is(Distilling.SPIRITS), tag[i] + " should be in c:drinks/" + tag[0] + " and the spirits");
            }
        }
        helper.succeed();
    }

    // --- Helpers

    /** A Copper Still on a lit campfire, its spout facing north. */
    private static CopperStillBlockEntity placeStill(GameTestHelper helper) {
        helper.setBlock(FIRE, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        helper.setBlock(STILL, Distilling.COPPER_STILL.get().defaultBlockState().setValue(CopperStillBlock.FACING, Direction.NORTH));
        return helper.getBlockEntity(STILL);
    }

    /** Ticks that age a spirit once at the cask's speed where it stands. */
    private static int ticksFor(SpiritCaskBlockEntity cask) {
        return (int) Math.ceil(SpiritCaskBlockEntity.agingTime() / cask.speed()) + 1;
    }

    private static BlockState ripe(BlockState state, IntegerProperty age, int max) {
        return state.setValue(age, max);
    }

    /** Drinks {@code spirit}: it should leave its bottle and give exactly {@code effects}. */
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

    private static void plantOn(GameTestHelper helper, Player player) {
        BlockPos soil = helper.absolutePos(SOIL);
        helper.useBlock(SOIL, player, new BlockHitResult(Vec3.atCenterOf(soil).add(0, 0.5, 0), Direction.UP, soil, false));
    }

    private static int dropped(GameTestHelper helper, BlockPos relative, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(relative)).inflate(2)).stream()
                .map(ItemEntity::getItem)
                .filter(stack -> stack.is(item))
                .mapToInt(ItemStack::getCount)
                .sum();
    }

    private static void clearItems(GameTestHelper helper, BlockPos relative) {
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(relative)).inflate(3)).forEach(ItemEntity::discard);
    }
}
