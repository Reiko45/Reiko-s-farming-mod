package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.brewing.AleCaskBlock;
import io.github.reiko45.reikosfarming.brewing.AleCaskBlockEntity;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.icehouse.IceHouse;
import io.github.reiko45.reikosfarming.keg.KegBlockEntity;
import io.github.reiko45.reikosfarming.keg.KegContents;
import io.github.reiko45.reikosfarming.keg.KegTapBlock;
import io.github.reiko45.reikosfarming.keg.Kegs;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** Tests for the Keg and the Keg Tap. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class KegTests {
    private static final BlockPos KEG = new BlockPos(2, 1, 2);

    private KegTests() {
    }

    private static KegBlockEntity placeKeg(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, Kegs.KEG.get());
        return helper.getBlockEntity(pos);
    }

    @GameTest(template = "empty")
    public static void aKegTakesBottlesAndPoursMugs(GameTestHelper helper) {
        KegBlockEntity keg = placeKeg(helper, KEG);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Brewing.ALE.get(), 5));
        helper.useBlock(KEG, player);
        helper.assertTrue(keg.getServings() == 5 && keg.getDrink() == Brewing.ALE.get(), "five bottles of ale should go in, got " + keg.getServings());
        helper.assertTrue(player.getInventory().countItem(Brewing.ALE.get()) == 0 && player.getInventory().countItem(Items.GLASS_BOTTLE) == 5,
                "the five glass bottles should come back");

        // Wine doesn't go in with the ale.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Fermentation.RED_WINE.get(), 2));
        helper.useBlock(KEG, player);
        helper.assertTrue(keg.getServings() == 5 && player.getMainHandItem().getCount() == 2, "a keg holds one drink at a time");

        // A mug pulls a serving: a Mug of Ale, a little more filling than the bottle.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Drinkware.MUG.get(), 2));
        helper.useBlock(KEG, player);
        helper.assertTrue(keg.getServings() == 4 && player.getMainHandItem().getCount() == 1, "one mug should be filled");
        ItemStack mug = player.getInventory().items.stream().filter(stack -> stack.is(Drinkware.FILLED_MUG.get())).findFirst()
                .orElseThrow();
        helper.assertTrue(Drinkware.poured(mug) == Brewing.ALE.get(), "it should be a mug of ale");
        FoodProperties ale = new ItemStack(Brewing.ALE.get()).get(DataComponents.FOOD);
        FoodProperties served = mug.get(DataComponents.FOOD);
        helper.assertTrue(served != null && served.nutrition() == ale.nutrition() + Drinkware.SERVED_NUTRITION
                        && served.usingConvertsTo().map(left -> left.is(Drinkware.MUG.get())).orElse(false),
                "a Mug of Ale should fill a little more than the bottle and leave the mug, got " + served);

        // Ale isn't served in a wine glass; a glass bottle takes anything.
        helper.assertTrue(keg.pour(new ItemStack(Drinkware.WINE_GLASS.get()), true).pour() == KegBlockEntity.Pour.WRONG_GLASS,
                "ale isn't poured into a Wine Glass");
        KegBlockEntity.Poured bottle = keg.pour(new ItemStack(Items.GLASS_BOTTLE), false);
        helper.assertTrue(bottle.pour() == KegBlockEntity.Pour.POURED && bottle.drink().is(Brewing.ALE.get()) && keg.getServings() == 3,
                "a glass bottle should get a bottle of ale back");
        helper.assertTrue(keg.pour(new ItemStack(Items.DIRT), true).pour() == KegBlockEntity.Pour.NOT_A_GLASS, "dirt isn't a glass");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aKegFillsUpAndEmptiesOut(GameTestHelper helper) {
        KegBlockEntity keg = placeKeg(helper, KEG);
        int capacity = KegBlockEntity.capacity();
        helper.assertTrue(keg.pourIn(new ItemStack(Brewing.STOUT.get(), capacity + 5), false) == capacity, "it fills to capacity");
        helper.assertTrue(keg.room(new ItemStack(Brewing.STOUT.get())) == 0, "and no more");
        helper.assertTrue(signal(helper) == 15, "a full keg reads 15 on a comparator, got " + signal(helper));
        for (int i = 0; i < capacity; i++) {
            keg.pour(new ItemStack(Items.GLASS_BOTTLE), false);
        }
        helper.assertTrue(keg.isEmpty() && keg.getDrink() == Items.AIR, "poured out, it's empty again");
        helper.assertTrue(keg.pour(new ItemStack(Items.GLASS_BOTTLE), true).pour() == KegBlockEntity.Pour.EMPTY, "nothing left to pour");
        helper.assertTrue(keg.pourIn(new ItemStack(Fermentation.WHITE_WINE.get(), 2), false) == 2, "now it takes another drink");
        helper.assertTrue(keg.pourIn(new ItemStack(Items.MILK_BUCKET), true) == 0 && keg.pourIn(new ItemStack(Distilling.WHISKEY.get()), true) == 0,
                "milk and spirits don't go in a keg");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aKegsQualityIsTheAverageRoundedDown(GameTestHelper helper) {
        KegBlockEntity keg = placeKeg(helper, KEG);
        keg.pourIn(CropQuality.withQuality(new ItemStack(Brewing.ALE.get()), Quality.GOLD), false);
        keg.pourIn(new ItemStack(Brewing.ALE.get()), false);
        helper.assertTrue(keg.quality() == Quality.SILVER, "gold and plain pour silver, got " + keg.quality());
        ItemStack first = keg.pour(new ItemStack(Items.GLASS_BOTTLE), false).drink();
        helper.assertTrue(CropQuality.get(first) == Quality.SILVER && keg.quality() == Quality.SILVER,
                "the one left pours silver too, so a keg makes no better than went in");
        keg.pour(new ItemStack(Items.GLASS_BOTTLE), false);

        keg.pourIn(CropQuality.withQuality(new ItemStack(Brewing.ALE.get()), Quality.GOLD), false);
        keg.pourIn(new ItemStack(Brewing.ALE.get(), 2), false);
        helper.assertTrue(keg.quality() == null, "one gold in three is still plain, got " + keg.quality());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aColdKegPoursChilled(GameTestHelper helper) {
        KegBlockEntity keg = placeKeg(helper, KEG);
        keg.pourIn(new ItemStack(Brewing.LAGER.get(), 4), false);
        helper.assertFalse(keg.isCold(), "out in the plain air the keg isn't cold");
        helper.assertFalse(keg.pour(new ItemStack(Items.GLASS_BOTTLE), false).drink().has(IceHouse.CHILLED.get()), "so it pours as it is");
        helper.setBlock(KEG.east(), Blocks.PACKED_ICE);
        helper.assertTrue(keg.isCold(), "ice beside it keeps it cold");
        ItemStack bottle = keg.pour(new ItemStack(Items.GLASS_BOTTLE), false).drink();
        helper.assertTrue(bottle.has(IceHouse.CHILLED.get()), "a cold keg pours chilled");
        ItemStack mug = keg.pour(new ItemStack(Drinkware.MUG.get()), false).drink();
        helper.assertTrue(mug.is(Drinkware.FILLED_MUG.get()) && mug.has(IceHouse.CHILLED.get()), "and its mugs come chilled too");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aTapPoursFromTheKegUnderTheCounter(GameTestHelper helper) {
        BlockPos keg = new BlockPos(2, 1, 2);
        BlockPos counter = keg.above();
        BlockPos tap = counter.above();
        placeKeg(helper, keg).pourIn(new ItemStack(Fermentation.RED_WINE.get(), 3), false);
        helper.setBlock(counter, Cocktails.BAR_COUNTER.get());
        helper.setBlock(tap, Kegs.KEG_TAP.get());
        helper.assertTrue(KegTapBlock.kegFor(helper.getLevel(), helper.absolutePos(tap)) != null, "the tap finds the keg under the counter");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Drinkware.WINE_GLASS.get(), 2));
        helper.useBlock(tap, player);
        ItemStack glass = player.getInventory().items.stream().filter(stack -> stack.is(Drinkware.FILLED_WINE_GLASS.get())).findFirst()
                .orElse(ItemStack.EMPTY);
        helper.assertTrue(Drinkware.poured(glass) == Fermentation.RED_WINE.get(), "the tap should pour a Glass of Red Wine");
        KegBlockEntity kegEntity = helper.getBlockEntity(keg);
        helper.assertTrue(kegEntity.getServings() == 2, "from the keg below");
        helper.assertBlockProperty(tap, KegTapBlock.OPEN, true);

        // A mug is the wrong glass for wine: nothing is poured.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Drinkware.MUG.get()));
        helper.useBlock(tap, player);
        helper.assertTrue(kegEntity.getServings() == 2 && player.getMainHandItem().is(Drinkware.MUG.get()), "wine isn't poured into a mug");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aTapReachesOnlySoFarDown(GameTestHelper helper) {
        BlockPos keg = new BlockPos(1, 1, 1);
        placeKeg(helper, keg);
        int reach = KegTapBlock.reach();
        BlockPos pillar = keg.above();
        for (int i = 0; i < reach; i++) {
            helper.setBlock(pillar.above(i), Blocks.STONE);
        }
        BlockPos far = pillar.above(reach);
        helper.setBlock(far, Kegs.KEG_TAP.get());
        helper.assertTrue(KegTapBlock.kegFor(helper.getLevel(), helper.absolutePos(far)) == null, "a keg too far down is out of reach");
        BlockPos near = pillar.above(reach - 1);
        helper.setBlock(near, Kegs.KEG_TAP.get());
        helper.assertTrue(KegTapBlock.kegFor(helper.getLevel(), helper.absolutePos(near)) != null, "one within reach is found");
        // With nothing under it to stand on, the tap breaks.
        helper.setBlock(near.below(), Blocks.AIR);
        helper.assertBlockNotPresent(Kegs.KEG_TAP.get(), near);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aKegRacksAnAleCaskAndKeepsItsBeer(GameTestHelper helper) {
        BlockPos caskPos = new BlockPos(1, 1, 1);
        helper.setBlock(caskPos, Brewing.ALE_CASK.get());
        AleCaskBlockEntity cask = helper.getBlockEntity(caskPos);
        cask.addWort();
        cask.addWort();
        cask.ferment(AleCaskBlockEntity.fermentTime());
        helper.assertTrue(cask.getStage() == AleCaskBlock.Stage.ALE, "the cask should hold ale");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Kegs.KEG_ITEM.get(), 2));
        helper.useBlock(caskPos, player);
        helper.assertTrue(cask.getStage() == AleCaskBlock.Stage.EMPTY, "all eight bottles should be racked off");
        ItemStack full = player.getInventory().items.stream().filter(stack -> stack.has(Kegs.KEG_CONTENTS.get())).findFirst()
                .orElse(ItemStack.EMPTY);
        KegContents contents = full.get(Kegs.KEG_CONTENTS.get());
        helper.assertTrue(contents != null && contents.drink() == Brewing.ALE.get() && contents.servings() == 8,
                "one keg should hold the eight servings of ale, got " + contents);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "the other keg stays empty in hand");

        // Set down, it has its ale; broken, it keeps it.
        BlockPos ground = new BlockPos(3, 1, 3);
        helper.setBlock(ground, Blocks.STONE);
        BlockPos groundAbs = helper.absolutePos(ground);
        player.setItemInHand(InteractionHand.MAIN_HAND, full);
        full.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(groundAbs).add(0, 0.5, 0), Direction.UP, groundAbs, false)));
        BlockPos placed = ground.above();
        KegBlockEntity keg = helper.getBlockEntity(placed);
        helper.assertTrue(keg.getServings() == 8 && keg.getDrink() == Brewing.ALE.get(), "the placed keg should hold the ale");
        ServerLevel level = helper.getLevel();
        BlockPos abs = helper.absolutePos(placed);
        List<ItemStack> drops = Block.getDrops(level.getBlockState(abs), level, abs, keg);
        helper.assertTrue(drops.size() == 1 && drops.get(0).getOrDefault(Kegs.KEG_CONTENTS.get(), KegContents.EMPTY).servings() == 8,
                "a broken keg should keep its ale, got " + drops);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersFillAKegAndTakeTheEmpties(GameTestHelper helper) {
        KegBlockEntity keg = placeKeg(helper, KEG);
        IItemHandler handler = keg.getItemHandler();
        ItemStack left = handler.insertItem(0, new ItemStack(Brewing.MEAD.get(), 3), false);
        helper.assertTrue(left.isEmpty() && keg.getServings() == 3 && keg.getEmpties() == 3, "three meads go in and leave their bottles");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.DIRT), true).getCount() == 1, "dirt doesn't");
        ItemStack empties = handler.extractItem(1, 64, false);
        helper.assertTrue(empties.is(Items.GLASS_BOTTLE) && empties.getCount() == 3 && keg.getEmpties() == 0, "a hopper takes the empties");
        helper.assertTrue(handler.extractItem(0, 1, true).isEmpty(), "but not the mead");
        helper.succeed();
    }

    private static int signal(GameTestHelper helper) {
        BlockPos abs = helper.absolutePos(KEG);
        return helper.getLevel().getBlockState(abs).getAnalogOutputSignal(helper.getLevel(), abs);
    }
}
