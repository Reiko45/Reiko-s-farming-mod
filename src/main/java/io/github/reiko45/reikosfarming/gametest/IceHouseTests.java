package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.herbs.HerbDrying;
import io.github.reiko45.reikosfarming.icehouse.ChilledDrinks;
import io.github.reiko45.reikosfarming.icehouse.IceBoxBlock;
import io.github.reiko45.reikosfarming.icehouse.IceBoxBlockEntity;
import io.github.reiko45.reikosfarming.icehouse.IceCreamMakerBlock;
import io.github.reiko45.reikosfarming.icehouse.IceCreamMakerBlockEntity;
import io.github.reiko45.reikosfarming.icehouse.IceHouse;
import io.github.reiko45.reikosfarming.maple.MapleTapping;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.tea.TeaAndCoffee;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for the ice house: the Ice Saw, the Ice Box and its chilled drinks, and the Ice Cream Maker. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class IceHouseTests {
    private static final BlockPos POND = new BlockPos(1, 2, 1);
    private static final BlockPos BOX = new BlockPos(2, 2, 2);
    /** Right beside the box, to the east. */
    private static final BlockPos MAKER = new BlockPos(3, 2, 2);
    private static final double CLOSE = 1.0E-6;

    private IceHouseTests() {
    }

    // --- The Ice Saw

    @GameTest(template = "empty")
    public static void iceSawCutsBlocksOutOfAFrozenPond(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(IceHouse.ICE_SAW.get()));

        // Ice over the ground: the pond's water is left behind, and the block of ice pops out.
        helper.setBlock(POND.below(), Blocks.STONE);
        helper.setBlock(POND, Blocks.ICE);
        helper.assertTrue(saw(helper, player, POND).consumesAction(), "the saw should cut ice");
        helper.assertBlockPresent(Blocks.WATER, POND);
        helper.assertItemEntityPresent(Items.ICE, POND, 2.0);
        helper.assertTrue(player.getMainHandItem().getDamageValue() == 1, "a cut should wear the saw by one");

        // Packed ice comes out whole too, leaving air.
        BlockPos packed = POND.east(2).above();
        helper.setBlock(packed, Blocks.PACKED_ICE);
        helper.assertTrue(saw(helper, player, packed).consumesAction(), "the saw should cut packed ice");
        helper.assertBlockPresent(Blocks.AIR, packed);
        helper.assertItemEntityPresent(Items.PACKED_ICE, packed, 2.0);

        // It's no use on anything else.
        helper.assertFalse(saw(helper, player, POND.below()).consumesAction(), "the saw shouldn't cut stone");
        helper.assertBlockPresent(Blocks.STONE, POND.below());
        helper.killAllEntitiesOfClass(ItemEntity.class);
        helper.succeed();
    }

    // --- The Ice Box

    @GameTest(template = "empty")
    public static void iceBoxPacksIceAndShowsHowFullItIs(GameTestHelper helper) {
        IceBoxBlockEntity box = placeBox(helper);
        helper.assertBlockProperty(BOX, IceBoxBlock.FILL, 0);
        helper.assertTrue(box.addIce(new ItemStack(Items.ICE, 10), false) == 10, "ten blocks of ice should go in");
        helper.assertTrue(box.addIce(new ItemStack(Items.PACKED_ICE, 2), false) == 2, "packed ice should go in");
        helper.assertTrue(box.addIce(new ItemStack(Items.BLUE_ICE), false) == 1, "blue ice should go in");
        helper.assertTrue(box.ice() == 10 + 2 * 9 + 81, "packed ice should count 9 and blue ice 81, got " + box.ice());
        helper.assertTrue(box.addIce(new ItemStack(Items.STONE, 4), false) == 0, "stone isn't ice");
        helper.assertTrue(box.addIce(new ItemStack(Items.SNOWBALL, 4), false) == 0, "snowballs aren't blocks of ice");
        helper.assertBlockProperty(BOX, IceBoxBlock.FILL, 2);

        int capacity = IceBoxBlockEntity.capacity();
        box.setIce(capacity - 5);
        helper.assertTrue(box.addIce(new ItemStack(Items.PACKED_ICE), false) == 0, "packed ice shouldn't fit in 5 blocks of room");
        helper.assertTrue(box.addIce(new ItemStack(Items.ICE, 10), false) == 5, "only 5 more ice should fit");
        helper.assertBlockProperty(BOX, IceBoxBlock.FILL, 4);
        helper.assertTrue(signal(helper, BOX) == 15, "comparators should read a full box as 15");
        box.setIce(1);
        helper.assertBlockProperty(BOX, IceBoxBlock.FILL, 1);
        helper.assertTrue(signal(helper, BOX) == 1, "comparators should read any ice as at least 1");

        // Right-clicking with ice puts it in; a hopper can feed it too.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.ICE, 3));
        helper.useBlock(BOX, player);
        helper.assertTrue(box.ice() == 4 && player.getMainHandItem().isEmpty(), "right-clicking should pack in the ice held");
        IItemHandler handler = handler(helper, BOX);
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.PACKED_ICE), false).isEmpty(), "a hopper should put ice in");
        helper.assertTrue(box.ice() == 13, "the hopper's packed ice should count 9");

        // Broken, it gives the ice back in as few blocks as it can.
        box.setIce(100);
        helper.assertTrue(box.iceAsItems().size() == 3, "100 ice should come back as blue, packed and plain ice");
        helper.getLevel().destroyBlock(helper.absolutePos(BOX), true);
        helper.assertItemEntityPresent(Items.BLUE_ICE, BOX, 2.0);
        helper.assertItemEntityPresent(Items.PACKED_ICE, BOX, 2.0);
        helper.assertItemEntityPresent(Items.ICE, BOX, 2.0);
        helper.assertItemEntityPresent(IceHouse.ICE_BOX_ITEM.get(), BOX, 2.0);
        helper.killAllEntitiesOfClass(ItemEntity.class);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void iceMeltsByClimateAndKeepsInCellarsAndInsulation(GameTestHelper helper) {
        // How warm it is: snowy biomes keep ice for good, the Nether melts it four times as fast.
        helper.assertTrue(IceBoxBlockEntity.climate(true, 0.0F, false) == 0.0, "ice shouldn't melt where it snows");
        helper.assertTrue(IceBoxBlockEntity.climate(false, 0.3F, false) == 0.5, "ice should melt at half speed somewhere cool");
        helper.assertTrue(IceBoxBlockEntity.climate(false, 0.8F, false) == 1.0, "plains are temperate");
        helper.assertTrue(IceBoxBlockEntity.climate(false, 2.0F, false) == 2.0, "deserts melt ice twice as fast");
        helper.assertTrue(IceBoxBlockEntity.climate(false, 2.0F, true) == 4.0, "the Nether melts ice four times as fast");
        // A root cellar keeps it four times as long; each insulated side takes off 15%.
        helper.assertTrue(Math.abs(IceBoxBlockEntity.meltRate(1.0, true, 0) - 0.25) < CLOSE, "a root cellar should quarter the melting");
        helper.assertTrue(Math.abs(IceBoxBlockEntity.meltRate(1.0, false, 4) - 0.4) < CLOSE, "four packed sides should leave 40%");
        helper.assertTrue(Math.abs(IceBoxBlockEntity.meltRate(2.0, true, 6) - 0.05) < CLOSE, "the best ice house in a desert");
        helper.assertTrue(IceBoxBlockEntity.meltRate(0.0, false, 0) == 0.0, "nothing melts in the snow");

        // In the world: the test area's own biome decides it.
        IceBoxBlockEntity box = placeBox(helper);
        BlockPos at = helper.absolutePos(BOX);
        Holder<Biome> biome = helper.getLevel().getBiome(at);
        double climate = IceBoxBlockEntity.climate(biome.value().coldEnoughToSnow(at), biome.value().getBaseTemperature(),
                helper.getLevel().dimensionType().ultraWarm());
        helper.assertTrue(Math.abs(box.meltRate() - climate) < CLOSE, "an open box should melt at the climate's rate, got " + box.meltRate());
        for (Direction side : Direction.Plane.HORIZONTAL) {
            helper.setBlock(BOX.relative(side), side.getAxis() == Direction.Axis.X ? Blocks.HAY_BLOCK : Blocks.WHITE_WOOL);
        }
        double insulated = box.meltRate();
        helper.assertTrue(Math.abs(insulated - climate * 0.4) < CLOSE, "hay and wool on four sides should leave 40%, got " + insulated);

        int meltTime = Config.ICE_BOX_MELT_TIME.get();
        box.setIce(3);
        if (climate > 0.0) {
            int oneBlock = (int) Math.ceil(meltTime / insulated);
            box.melt(oneBlock - IceBoxBlockEntity.STEP);
            helper.assertTrue(box.ice() == 3, "the first block shouldn't have melted yet");
            box.melt(IceBoxBlockEntity.STEP);
            helper.assertTrue(box.ice() == 2, "a block should melt after " + oneBlock + " ticks, " + box.ice() + " left");
            helper.assertTrue(box.ticksLeft() > 0, "the rest should last a while");
        } else {
            box.melt(meltTime * 100);
            helper.assertTrue(box.ice() == 3 && box.ticksLeft() == -1, "ice shouldn't melt in a snowy place");
        }
        box.setIce(0);
        helper.assertTrue(box.ticksLeft() == 0, "an empty box has nothing to last");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void iceBoxChillsDrinksWithItsIce(GameTestHelper helper) {
        IceBoxBlockEntity box = placeBox(helper);
        box.setIce(2);
        helper.assertTrue(box.addDrink(new ItemStack(Items.HONEY_BOTTLE, 10), false) == 10, "honey should go in to chill");
        helper.assertTrue(box.addDrink(new ItemStack(Items.MILK_BUCKET), false) == 1, "milk should go in to chill");
        helper.assertTrue(box.addDrink(new ItemStack(Items.WATER_BUCKET), false) == 0, "plain water isn't worth chilling");
        helper.assertTrue(box.addDrink(new ItemStack(Items.STONE), false) == 0, "stone isn't a drink");
        helper.assertTrue(box.chillingCount() == 11, "eleven drinks should be chilling");

        int chillTime = Config.ICE_BOX_CHILL_TIME.get();
        box.chill(chillTime - 1);
        helper.assertTrue(box.chilledCount() == 0, "nothing should be chilled yet");
        helper.assertTrue(box.chilled(0) > 0.9F, "the honey should be nearly chilled, at " + box.chilled(0));
        box.chill(1);
        helper.assertTrue(box.chilledCount() == 11, "all eleven drinks should be chilled, got " + box.chilledCount());
        int perIce = Config.ICE_BOX_DRINKS_PER_ICE.get();
        int iceUsed = (11 + perIce - 1) / perIce;
        helper.assertTrue(box.ice() == 2 - iceUsed, "eleven drinks should use " + iceUsed + " ice, " + box.ice() + " left");

        List<ItemStack> taken = box.takeDrinks(false);
        helper.assertTrue(taken.size() == 2, "both drinks should come out");
        ItemStack honey = taken.getFirst();
        helper.assertTrue(honey.is(Items.HONEY_BOTTLE) && honey.getCount() == 10 && ChilledDrinks.isChilled(honey), "chilled honey, got " + honey);
        helper.assertTrue(honey.getHoverName().getContents() instanceof TranslatableContents name && name.getKey().equals("item.reikosfarming.chilled"),
                "a chilled drink's name should say so");
        helper.assertTrue(box.addDrink(honey, false) == 0, "a chilled drink doesn't go back in");
        helper.assertFalse(ItemStack.isSameItemSameComponents(honey, new ItemStack(Items.HONEY_BOTTLE)), "chilled drinks don't stack with warm ones");

        // With no ice left over, drinks wait; ice in, they chill.
        box.setIce(0);
        box.addDrink(new ItemStack(Items.HONEY_BOTTLE, 16), false);
        box.chill(chillTime * 4);
        helper.assertTrue(box.chilledCount() == 0, "drinks shouldn't chill without ice");
        box.setIce(4);
        box.chill(IceBoxBlockEntity.STEP);
        helper.assertTrue(box.chilledCount() == 16, "with ice back, the waiting drinks should chill");

        // Hoppers put drinks in and take out only the chilled ones.
        IItemHandler handler = handler(helper, BOX);
        helper.assertTrue(handler.insertItem(2, new ItemStack(Brewing.ALE.get(), 4), false).isEmpty(), "a hopper should put ale in");
        helper.assertTrue(handler.extractItem(2, 64, false).isEmpty(), "warm ale shouldn't come out");
        helper.assertTrue(handler.insertItem(3, honey, false).getCount() == 10, "a hopper shouldn't put chilled drinks in");
        ItemStack out = handler.extractItem(1, 64, false);
        helper.assertTrue(ChilledDrinks.isChilled(out) && out.getCount() == 16, "a hopper should take the chilled honey, got " + out);
        box.chill(chillTime);
        helper.assertTrue(ChilledDrinks.isChilled(handler.extractItem(2, 64, false)), "the ale should come out once chilled");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void chilledDrinksFillMoreAndCoolYouDown(GameTestHelper helper) {
        helper.assertTrue(new ItemStack(Items.HONEY_BOTTLE).is(IceHouse.CHILLABLE_DRINKS), "honey should chill");
        helper.assertTrue(new ItemStack(Items.MILK_BUCKET).is(IceHouse.CHILLABLE_DRINKS), "milk should chill");
        helper.assertTrue(new ItemStack(Fermentation.RED_WINE.get()).is(IceHouse.CHILLABLE_DRINKS), "wine should chill");
        helper.assertTrue(new ItemStack(Brewing.ALE.get()).is(IceHouse.CHILLABLE_DRINKS), "ale should chill");
        helper.assertTrue(new ItemStack(TeaAndCoffee.TEA.get()).is(IceHouse.CHILLABLE_DRINKS), "iced tea, please");
        helper.assertTrue(new ItemStack(HerbDrying.CHAMOMILE_TEA.get()).is(IceHouse.CHILLABLE_DRINKS), "chamomile tea should chill");
        helper.assertFalse(new ItemStack(Items.POTION).is(IceHouse.CHILLABLE_DRINKS), "potions shouldn't chill");
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)) {
            for (String drink : List.of("applesmoothieitem", "applejuiceitem", "hotchocolateitem")) {
                helper.assertTrue(new ItemStack(MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, drink)).is(IceHouse.CHILLABLE_DRINKS),
                        "HarvestCraft's " + drink + " should chill");
            }
        }

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getFoodData().setFoodLevel(10);
        // A warm drink does only what it always does.
        EventHooks.onItemUseFinish(player, new ItemStack(Items.HONEY_BOTTLE), 0, new ItemStack(Items.GLASS_BOTTLE));
        helper.assertTrue(player.getFoodData().getFoodLevel() == 10 && !player.hasEffect(MobEffects.FIRE_RESISTANCE),
                "a warm drink shouldn't do anything extra");
        // A chilled one fills a little more and cools whoever drank it.
        EventHooks.onItemUseFinish(player, ChilledDrinks.chilled(new ItemStack(Items.HONEY_BOTTLE)), 0, new ItemStack(Items.GLASS_BOTTLE));
        helper.assertTrue(player.getFoodData().getFoodLevel() == 10 + ChilledDrinks.EXTRA_NUTRITION,
                "a chilled drink should fill " + ChilledDrinks.EXTRA_NUTRITION + " more, at " + player.getFoodData().getFoodLevel());
        var cool = player.getEffect(MobEffects.FIRE_RESISTANCE);
        helper.assertTrue(cool != null && cool.getDuration() == Config.CHILLED_DRINK_FIRE_RESISTANCE.get(), "a chilled drink should give fire resistance");
        helper.succeed();
    }

    // --- The Ice Cream Maker

    @GameTest(template = "empty")
    public static void iceCreamMakerChurnsMilkSugarAndIce(GameTestHelper helper) {
        IceCreamMakerBlockEntity maker = placeMaker(helper);
        helper.assertTrue(maker.crank() == IceCreamMakerBlockEntity.Result.NO_MILK, "no milk, no ice cream");
        helper.assertTrue(maker.pour(new ItemStack(Items.MILK_BUCKET)).map(left -> left.is(Items.BUCKET)).orElse(false),
                "milk should pour in, leaving the bucket");
        helper.assertTrue(maker.crank() == IceCreamMakerBlockEntity.Result.NO_SWEETENER, "it needs sugar");
        helper.assertTrue(maker.addSweetener(new ItemStack(Items.STONE), false) == 0, "stone doesn't sweeten");
        helper.assertTrue(maker.addSweetener(new ItemStack(Items.SUGAR, 20), false) == IceCreamMakerBlockEntity.MAX_SWEETENER,
                "only " + IceCreamMakerBlockEntity.MAX_SWEETENER + " sugar should fit");
        helper.assertTrue(maker.addSweetener(new ItemStack(MapleTapping.MAPLE_SYRUP.get()), false) == 0, "one sweetener at a time");
        helper.assertTrue(maker.crank() == IceCreamMakerBlockEntity.Result.NO_ICE, "it needs ice to freeze the milk");
        helper.assertTrue(maker.addIce(new ItemStack(Items.ICE, 2), false) == 2, "ice should pack in");
        helper.assertTrue(maker.addIce(new ItemStack(Items.BLUE_ICE), false) == 0, "blue ice is too much for the maker's bucket");

        int turns = maker.turnsNeeded();
        helper.assertTrue(turns == 8, "the milk should take 8 turns, needs " + turns);
        for (int turn = 1; turn < turns; turn++) {
            helper.assertTrue(maker.crank() == IceCreamMakerBlockEntity.Result.TURNING, "turn " + turn + " should keep churning");
        }
        helper.assertTrue(maker.crank() == IceCreamMakerBlockEntity.Result.MADE, "the last turn should make ice cream");
        ItemStack made = maker.output();
        helper.assertTrue(made.is(iceCream()) && made.getCount() == 3, "a bucket of milk should make 3 ice cream, got " + made);
        helper.assertTrue(made.is(IceHouse.C_ICECREAM), "it should count as ice cream for HarvestCraft's recipes");
        helper.assertTrue(maker.milkCount() == 0 && maker.sweetener().getCount() == 15 && maker.ice() == 1,
                "it should use the milk, a sugar and a block of ice");

        // Gold milk makes two more. Out of its own ice, it draws on an Ice Box beside it.
        maker.addIce(new ItemStack(Items.ICE), false);
        maker.pour(CropQuality.withQuality(new ItemStack(Items.MILK_BUCKET), Quality.GOLD));
        crankUntilDone(maker);
        helper.assertTrue(maker.output().getCount() == 3 + 5, "gold milk should make 5 ice cream, got " + maker.output());
        helper.assertTrue(maker.ice() == 1, "it should have used one of its own two ice");
        maker.addIce(new ItemStack(Items.ICE), false);
        maker.takeOutput();
        crankOnce(maker, 2);
        helper.assertTrue(maker.ice() == 0, "its own ice should be gone");
        maker.pour(new ItemStack(Items.MILK_BUCKET));
        helper.assertTrue(maker.crank() == IceCreamMakerBlockEntity.Result.NO_ICE, "no ice and no box beside it");
        IceBoxBlockEntity box = placeBox(helper);
        box.setIce(5);
        helper.assertTrue(crankUntilDone(maker) == IceCreamMakerBlockEntity.Result.MADE, "the box's ice should do");
        helper.assertTrue(box.ice() == 4, "it should take one block from the Ice Box, " + box.ice() + " left");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void iceCreamMakerWorksByHandHopperAndRedstone(GameTestHelper helper) {
        IceCreamMakerBlockEntity maker = placeMaker(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MILK_BUCKET));
        helper.useBlock(MAKER, player);
        helper.assertTrue(maker.milkCount() == 1 && player.getMainHandItem().is(Items.BUCKET), "right-clicking should pour in the milk");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SUGAR, 4));
        helper.useBlock(MAKER, player);
        helper.assertTrue(maker.sweetener().getCount() == 4 && player.getMainHandItem().isEmpty(), "right-clicking should put in the sugar");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.ICE));
        helper.useBlock(MAKER, player);
        helper.assertTrue(maker.ice() == 1, "right-clicking should pack in the ice");

        // An empty hand turns the crank; the last turn hands over the ice cream.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        boolean cranked = helper.getBlockState(MAKER).getValue(IceCreamMakerBlock.CRANKED);
        helper.useBlock(MAKER, player);
        helper.assertTrue(maker.turns() == 1, "a click should turn the crank once");
        helper.assertBlockProperty(MAKER, IceCreamMakerBlock.CRANKED, !cranked);
        for (int turn = 2; turn <= 8; turn++) {
            helper.useBlock(MAKER, player);
        }
        helper.assertTrue(player.getInventory().countItem(iceCream()) == 3, "the last turn should hand over 3 ice cream");

        // Hoppers feed it and take the ice cream out; a redstone pulse turns the crank.
        IItemHandler handler = handler(helper, MAKER);
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.MILK_BUCKET), false).isEmpty(), "a hopper should pour in milk");
        helper.assertTrue(handler.insertItem(3, new ItemStack(Items.SUGAR), false).isEmpty(), "a hopper should put in sugar");
        helper.assertTrue(handler.insertItem(4, new ItemStack(Items.ICE), false).isEmpty(), "a hopper should put in ice");
        helper.assertTrue(handler.insertItem(4, new ItemStack(Items.SUGAR), false).getCount() == 1, "sugar doesn't go in the ice slot");
        for (int turn = 0; turn < 8; turn++) {
            helper.setBlock(MAKER.north(), Blocks.REDSTONE_BLOCK);
            helper.setBlock(MAKER.north(), Blocks.AIR);
        }
        ItemStack out = handler.extractItem(1, 64, false);
        helper.assertTrue(out.is(iceCream()) && out.getCount() == 3, "eight pulses should churn ice cream for the hopper, got " + out);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void iceCreamTakesFlavours(GameTestHelper helper) {
        ItemStack plain = new ItemStack(iceCream());
        assertCrafts(helper, List.of(plain, new ItemStack(Items.HONEY_BOTTLE)), IceHouse.HONEY_ICE_CREAM.get());
        assertCrafts(helper, List.of(plain, new ItemStack(MapleTapping.MAPLE_SYRUP.get())), IceHouse.MAPLE_ICE_CREAM.get());
        assertCrafts(helper, List.of(plain, new ItemStack(Items.SWEET_BERRIES)), IceHouse.BERRY_ICE_CREAM.get());
        // Our chocolate and vanilla only when HarvestCraft doesn't bring its own.
        boolean ourChocolate = !HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE);
        helper.assertTrue(crafts(helper, List.of(plain, new ItemStack(Items.COCOA_BEANS))).map(made -> made.is(IceHouse.CHOCOLATE_ICE_CREAM.get()))
                .orElse(false) == ourChocolate, "our chocolate ice cream should be there only without HarvestCraft's");
        for (var item : IceHouse.GOODS) {
            helper.assertTrue(new ItemStack(item.get()).is(IceHouse.ICE_CREAMS) && new ItemStack(item.get()).is(IceHouse.C_ICECREAMS),
                    item.getId() + " should count as ice cream");
        }
        helper.succeed();
    }

    // --- Helpers

    private static InteractionResult saw(GameTestHelper helper, Player player, BlockPos pos) {
        BlockPos at = helper.absolutePos(pos);
        return player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)));
    }

    private static IceBoxBlockEntity placeBox(GameTestHelper helper) {
        helper.setBlock(BOX.below(), Blocks.STONE);
        helper.setBlock(BOX, IceHouse.ICE_BOX.get());
        return helper.getBlockEntity(BOX);
    }

    private static IceCreamMakerBlockEntity placeMaker(GameTestHelper helper) {
        helper.setBlock(MAKER.below(), Blocks.STONE);
        helper.setBlock(MAKER, IceHouse.ICE_CREAM_MAKER.get());
        return helper.getBlockEntity(MAKER);
    }

    private static IceCreamMakerBlockEntity.Result crankUntilDone(IceCreamMakerBlockEntity maker) {
        IceCreamMakerBlockEntity.Result result;
        int turns = 0;
        do {
            result = maker.crank();
        } while (result == IceCreamMakerBlockEntity.Result.TURNING && ++turns < 100);
        return result;
    }

    /** Pours in {@code batches} buckets of milk one at a time and churns each. */
    private static void crankOnce(IceCreamMakerBlockEntity maker, int batches) {
        for (int i = 0; i < batches; i++) {
            maker.pour(new ItemStack(Items.MILK_BUCKET));
            crankUntilDone(maker);
            maker.takeOutput();
        }
    }

    /** The plain ice cream the maker makes: HarvestCraft's when Food Core is loaded, else ours. */
    private static Item iceCream() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)
                ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "icecreamitem")
                : IceHouse.ICE_CREAM.get();
    }

    private static Optional<ItemStack> crafts(GameTestHelper helper, List<ItemStack> items) {
        CraftingInput input = CraftingInput.of(items.size(), 1, items);
        Optional<RecipeHolder<CraftingRecipe>> recipe = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel());
        return recipe.map(holder -> holder.value().assemble(input, helper.getLevel().registryAccess()));
    }

    private static void assertCrafts(GameTestHelper helper, List<ItemStack> items, Item expected) {
        Optional<ItemStack> made = crafts(helper, items);
        helper.assertTrue(made.isPresent() && made.get().is(expected), items + " should make " + expected + ", got " + made);
    }

    private static IItemHandler handler(GameTestHelper helper, BlockPos pos) {
        IItemHandler handler = helper.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                helper.absolutePos(pos), null);
        helper.assertTrue(handler != null, "the block should have an item handler");
        return handler;
    }

    private static int signal(GameTestHelper helper, BlockPos pos) {
        BlockPos at = helper.absolutePos(pos);
        return helper.getLevel().getBlockState(at).getAnalogOutputSignal(helper.getLevel(), at);
    }
}
