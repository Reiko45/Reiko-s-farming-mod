package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.butchery.Butchery;
import io.github.reiko45.reikosfarming.butchery.ButcheryBlockEntity;
import io.github.reiko45.reikosfarming.cellar.CellarThermometerBlock;
import io.github.reiko45.reikosfarming.cellar.CellarThermometerBlockEntity;
import io.github.reiko45.reikosfarming.cellar.RootCellars;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.curing.Curing;
import io.github.reiko45.reikosfarming.curing.CuringRackBlock;
import io.github.reiko45.reikosfarming.curing.CuringRackBlockEntity;
import io.github.reiko45.reikosfarming.drying.DryingRackBlockEntity;
import io.github.reiko45.reikosfarming.hearth.Hearth;
import io.github.reiko45.reikosfarming.preserve.HerbPreserves;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.sandwich.Sandwiches;
import io.github.reiko45.reikosfarming.spice.SpiceGarden;
import io.github.reiko45.reikosfarming.spread.SpreadCrop;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for the curing cellar: the Curing Rack hanging under a ceiling, hams and sausages curing only where it's cool and dark,
 * faster and better in a root cellar and ageing there to gold, slicing cured meat on the Butchery Block, and the recipes.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CuringTests {
    private static final BlockPos RACK = new BlockPos(2, 2, 2);
    private static final BlockPos CEILING = RACK.above();
    /** Where the root cellar's thermometer goes, and its rack (hanging from the cellar's ceiling). */
    private static final BlockPos THERMOMETER = new BlockPos(2, 1, 1);
    private static final BlockPos CELLAR_RACK = new BlockPos(2, 2, 3);
    private static final int SKY = 40;

    private CuringTests() {
    }

    private static CuringRackBlockEntity placeRack(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, Curing.CURING_RACK.get());
        return helper.getBlockEntity(pos);
    }

    // --- The rack

    @GameTest(template = "empty")
    public static void aRackHangsOnlyUnderACeiling(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos rack = helper.absolutePos(RACK);
        helper.assertFalse(Curing.CURING_RACK.get().defaultBlockState().canSurvive(level, rack), "a rack needs a ceiling to hang from");
        helper.setBlock(CEILING, Blocks.OAK_PLANKS);
        helper.assertTrue(Curing.CURING_RACK.get().defaultBlockState().canSurvive(level, rack), "a plank ceiling holds it up");

        CuringRackBlockEntity rackEntity = placeRack(helper, RACK);
        helper.assertTrue(rackEntity.place(new ItemStack(Curing.SALTED_HAM.get())), "a Salted Ham hangs up");
        helper.assertTrue(rackEntity.place(new ItemStack(Curing.RAW_SALAMI.get())), "so does a Raw Salami");
        helper.assertTrue(rackEntity.canDry(new ItemStack(Curing.RAW_PEPPERONI.get())), "and a Raw Pepperoni");
        helper.assertFalse(rackEntity.canDry(new ItemStack(Curing.FRESH_HAM.get())), "a Fresh Ham needs salting first");
        helper.assertFalse(rackEntity.canDry(new ItemStack(Items.PORKCHOP)), "a porkchop doesn't cure");
        helper.assertFalse(rackEntity.canDry(new ItemStack(Curing.PROSCIUTTO.get())), "prosciutto is cured already");

        // Taking the ceiling away drops the rack and what hangs on it.
        helper.setBlock(CEILING, Blocks.AIR);
        helper.assertBlockNotPresent(Curing.CURING_RACK.get(), RACK);
        helper.assertItemEntityPresent(Curing.SALTED_HAM.get(), RACK, 2.0);
        helper.assertItemEntityPresent(Curing.RAW_SALAMI.get(), RACK, 2.0);
        helper.assertItemEntityPresent(Curing.CURING_RACK_ITEM.get(), RACK, 2.0);
        level.getEntitiesOfClass(ItemEntity.class, helper.getBounds()).forEach(ItemEntity::discard);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void meatCuresOnlyWhereItsCoolAndDark(GameTestHelper helper) {
        // One rack out in the open under a plank roof, one walled in with stone.
        BlockPos brightPos = new BlockPos(1, 2, 1);
        BlockPos darkPos = new BlockPos(3, 2, 3);
        helper.setBlock(brightPos.above(), Blocks.OAK_PLANKS);
        for (Direction side : Direction.values()) {
            helper.setBlock(darkPos.relative(side), Blocks.STONE);
        }
        CuringRackBlockEntity bright = placeRack(helper, brightPos);
        CuringRackBlockEntity dark = placeRack(helper, darkPos);

        helper.startSequence().thenWaitUntil(() -> {
            dark.lookAgain();
            helper.assertTrue(dark.spot() == Curing.Spot.DARK, "waiting for the walled-in rack to go dark, " + dark.spot());
        }).thenExecute(() -> {
            helper.assertTrue(bright.spot() == Curing.Spot.TOO_BRIGHT && bright.currentSpeed() == 0,
                    "meat doesn't cure in the light, " + bright.spot());
            helper.assertTrue(dark.currentSpeed() == 1, "it does in the dark, speed " + dark.currentSpeed());

            // Hung now, so the racks' own ticking hasn't started on them.
            ItemStack ham = new ItemStack(Curing.SALTED_HAM.get());
            helper.assertTrue(bright.place(ham) && dark.place(ham), "a Salted Ham hangs on each rack");
            int time = dark.recipeFor(ham).orElseThrow().value().getCookingTime();
            helper.assertTrue(time == 48000, "a ham cures for two days, got " + time);
            bright.dry(time);
            helper.assertTrue(bright.dryingCount() == 1, "the ham in the light hasn't cured at all");

            dark.dry(time - DryingRackBlockEntity.STEP);
            helper.assertTrue(dark.dryingCount() == 1 && dark.takeReady().isEmpty(), "not cured yet");
            dark.dry(DryingRackBlockEntity.STEP);
            ItemStack prosciutto = dark.items().get(0);
            helper.assertTrue(prosciutto.is(Curing.PROSCIUTTO.get()), "the ham cures into Prosciutto, got " + prosciutto);
            helper.assertTrue(CropQuality.get(prosciutto) == null, "plain prosciutto in an ordinary dark room");
            helper.assertTrue(dark.readyCount() == 1 && dark.agingCount() == 0, "it's finished: only a root cellar ages it further");
            dark.dry(Config.CURED_MEAT_AGING_TIME.get());
            helper.assertTrue(CropQuality.get(dark.items().get(0)) == null, "it doesn't get better out of a root cellar");
            List<ItemStack> taken = dark.takeReady();
            helper.assertTrue(taken.size() == 1 && taken.get(0).is(Curing.PROSCIUTTO.get()) && dark.freeSlot() == 0, "it comes down");

            // A fire nearby makes it too warm.
            helper.assertTrue(dark.place(new ItemStack(Curing.RAW_PEPPERONI.get())), "a Raw Pepperoni hangs up");
            BlockPos fire = darkPos.east();
            helper.setBlock(fire, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
            dark.lookAgain();
            helper.assertTrue(dark.spot() == Curing.Spot.TOO_WARM && dark.currentSpeed() == 0, "a lit campfire is too warm, " + dark.spot());
            dark.dry(18000);
            helper.assertTrue(dark.dryingCount() == 1, "the pepperoni doesn't cure by a fire");
            helper.setBlock(fire, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
            helper.assertFalse(Curing.isNearHeat(helper.getLevel(), helper.absolutePos(darkPos)), "a campfire that's out isn't warm");
        }).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aRootCellarCuresFasterIntoSilverAndAgesItToGold(GameTestHelper helper) {
        CellarThermometerBlockEntity thermometer = buildCellar(helper);
        CuringRackBlockEntity rack = placeRack(helper, CELLAR_RACK);
        ServerLevel level = helper.getLevel();
        BlockPos rackPos = helper.absolutePos(CELLAR_RACK);
        helper.assertTrue(thermometer.rescan().working(), "the stone room is a root cellar");

        helper.startSequence().thenWaitUntil(() -> {
            rack.lookAgain();
            helper.assertTrue(rack.spot() == Curing.Spot.ROOT_CELLAR, "waiting for the cellar to go dark, " + rack.spot());
        }).thenExecute(() -> {
            helper.assertTrue(rack.currentSpeed() == 2, "meat cures twice as fast in a root cellar, " + rack.currentSpeed());
            helper.assertTrue(rack.place(new ItemStack(Curing.RAW_SALAMI.get())), "a Raw Salami hangs up");
            int half = 24000 / 2;
            rack.dry(half - DryingRackBlockEntity.STEP);
            helper.assertTrue(rack.dryingCount() == 1, "not cured yet");
            rack.dry(DryingRackBlockEntity.STEP);
            ItemStack salami = rack.items().get(0);
            helper.assertTrue(salami.is(Curing.SALAMI.get()) && CropQuality.get(salami) == Quality.SILVER,
                    "in half the time it cures into a silver Salami, got " + salami + " " + CropQuality.get(salami));

            // It stays up ageing: a plain click and hoppers leave it be, and comparators read nothing finished.
            helper.assertTrue(rack.isAging(0) && rack.readyCount() == 0, "the salami goes on ageing");
            IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, rackPos, Direction.UP);
            helper.assertTrue(handler != null && handler.extractItem(0, 1, false).isEmpty(), "a hopper leaves it to age");
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            helper.useBlock(CELLAR_RACK, player);
            helper.assertTrue(rack.items().get(0).is(Curing.SALAMI.get()) && player.getInventory().countItem(Curing.SALAMI.get()) == 0,
                    "an empty hand leaves it to age too");
            helper.assertTrue(key(CuringRackBlock.status(level, rack)).equals("block.reikosfarming.curing_rack.aging"),
                    "the rack says it's ageing, " + key(CuringRackBlock.status(level, rack)));
            helper.assertTrue(signal(helper) == 0, "comparators read nothing finished");

            int aging = Config.CURED_MEAT_AGING_TIME.get();
            rack.dry(aging - DryingRackBlockEntity.STEP);
            helper.assertTrue(CropQuality.get(rack.items().get(0)) == Quality.SILVER, "still silver");
            rack.dry(DryingRackBlockEntity.STEP);
            helper.assertTrue(CropQuality.get(rack.items().get(0)) == Quality.GOLD, "after curedMeatAgingTime more it's gold");
            helper.assertTrue(!rack.isAging(0) && rack.readyCount() == 1 && signal(helper) == 3, "gold is finished, comparators read 3");
            ItemStack out = handler.extractItem(0, 1, false);
            helper.assertTrue(out.is(Curing.SALAMI.get()) && CropQuality.get(out) == Quality.GOLD, "a hopper takes the gold salami, got " + out);

            // Sneaking takes it down sooner.
            helper.assertTrue(rack.place(new ItemStack(Curing.RAW_PEPPERONI.get())), "a Raw Pepperoni hangs up");
            rack.dry(9000);
            helper.assertTrue(rack.isAging(0) && CropQuality.get(rack.items().get(0)) == Quality.SILVER, "a silver Pepperoni, ageing");
            player.setShiftKeyDown(true);
            helper.useBlock(CELLAR_RACK, player);
            helper.assertTrue(rack.freeSlot() == 0 && player.getInventory().countItem(Curing.PEPPERONI.get()) == 1,
                    "sneaking takes it down silver");

            helper.setBlock(THERMOMETER, Blocks.AIR);
            helper.assertFalse(CellarThermometerBlockEntity.working(level).contains(thermometer), "a removed thermometer should stop");
            rack.lookAgain();
            helper.assertTrue(rack.spot() == Curing.Spot.DARK, "with no thermometer it's just a dark room, " + rack.spot());
        }).thenSucceed();
    }

    @GameTest(template = "empty")
    public static void rightClicksAndHoppersHangMeatAndTakeDownWhatsFinished(GameTestHelper helper) {
        helper.setBlock(CEILING, Blocks.OAK_PLANKS);
        CuringRackBlockEntity rack = placeRack(helper, RACK);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Curing.FRESH_HAM.get()));
        helper.useBlock(RACK, player);
        helper.assertTrue(player.getMainHandItem().getCount() == 1 && rack.freeSlot() == 0, "a Fresh Ham doesn't hang until it's salted");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Curing.SALTED_HAM.get(), 5));
        for (int click = 0; click < 5; click++) {
            helper.useBlock(RACK, player);
        }
        helper.assertTrue(player.getMainHandItem().getCount() == 1 && rack.dryingCount() == DryingRackBlockEntity.SLOTS,
                "four hams hang up and the fifth doesn't fit");

        // Nothing is finished yet: an empty hand leaves them, sneaking takes them all down.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(RACK, player);
        helper.assertTrue(rack.dryingCount() == DryingRackBlockEntity.SLOTS, "an empty hand leaves curing meat hanging");
        player.setShiftKeyDown(true);
        helper.useBlock(RACK, player);
        helper.assertTrue(rack.freeSlot() == 0 && player.getInventory().countItem(Curing.SALTED_HAM.get()) == DryingRackBlockEntity.SLOTS,
                "sneaking takes it all down");
        player.setShiftKeyDown(false);
        player.getInventory().clearContent();

        // Hoppers hang meat up, and take only what's finished down.
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(RACK), Direction.UP);
        helper.assertTrue(handler != null, "hoppers reach the rack");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Curing.FRESH_HAM.get()), false).getCount() == 1, "not a Fresh Ham");
        ItemStack rest = handler.insertItem(0, new ItemStack(Curing.RAW_SALAMI.get(), 2), false);
        helper.assertTrue(rest.getCount() == 1 && rack.items().get(0).is(Curing.RAW_SALAMI.get()), "one salami a hook");
        helper.assertTrue(handler.extractItem(0, 1, false).isEmpty(), "a hopper doesn't take it down before it's cured");

        // A cured salami (put straight on the hook: in daylight nothing cures) comes down with an empty hand.
        rack.takeAll();
        rack.items().set(1, new ItemStack(Curing.SALAMI.get()));
        helper.assertTrue(rack.readyCount() == 1, "a cured salami out of a root cellar is finished");
        helper.useBlock(RACK, player);
        helper.assertTrue(player.getInventory().countItem(Curing.SALAMI.get()) == 1 && rack.freeSlot() == 0, "an empty hand takes it down");
        helper.succeed();
    }

    // --- Slicing and recipes

    @GameTest(template = "empty")
    public static void curedMeatSlicesOnTheButcheryBlockKeepingItsQuality(GameTestHelper helper) {
        BlockPos blockPos = new BlockPos(2, 1, 2);
        helper.setBlock(blockPos, Butchery.BUTCHERY_BLOCK.get());
        ButcheryBlockEntity block = helper.getBlockEntity(blockPos);
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack cleaver = new ItemStack(Butchery.CLEAVER.get());

        ItemStack silver = CropQuality.withQuality(new ItemStack(Curing.PROSCIUTTO.get()), Quality.SILVER);
        helper.assertTrue(block.insert(silver, false).isEmpty(), "prosciutto goes on the block");
        helper.assertTrue(block.chop(level, cleaver, player, EquipmentSlot.MAINHAND).isEmpty(), "a ham takes two swings of a cleaver");
        List<ItemStack> slices = block.chop(level, cleaver, player, EquipmentSlot.MAINHAND);
        helper.assertTrue(slices.size() == 1 && slices.get(0).is(Curing.PROSCIUTTO_SLICES.get()) && slices.get(0).getCount() == 8,
                "a prosciutto slices into eight, got " + slices);
        helper.assertTrue(CropQuality.get(slices.get(0)) == Quality.SILVER, "silver prosciutto, silver slices");

        helper.assertTrue(block.insert(CropQuality.withQuality(new ItemStack(Curing.SALAMI.get()), Quality.GOLD), false).isEmpty(),
                "a salami goes on the block");
        slices = block.chop(level, cleaver, player, EquipmentSlot.MAINHAND);
        helper.assertTrue(slices.size() == 1 && slices.get(0).is(Curing.SALAMI_SLICES.get()) && slices.get(0).getCount() == 4
                && CropQuality.get(slices.get(0)) == Quality.GOLD, "a gold salami slices into four gold slices, got " + slices);

        helper.assertTrue(block.insert(new ItemStack(Curing.PEPPERONI.get()), false).isEmpty(), "a pepperoni goes on the block");
        slices = block.chop(level, cleaver, player, EquipmentSlot.MAINHAND);
        Item pepperoni = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED)
                ? BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_EXTENDED, "pepperoniitem"))
                : Curing.PEPPERONI_SLICES.get();
        helper.assertTrue(slices.size() == 1 && slices.get(0).is(pepperoni) && slices.get(0).getCount() == 4
                && CropQuality.get(slices.get(0)) == null, "a plain pepperoni slices into four plain " + pepperoni + ", got " + slices);

        // Where the slices go.
        ItemStack prosciuttoSlices = new ItemStack(Curing.PROSCIUTTO_SLICES.get());
        ItemStack salamiSlices = new ItemStack(Curing.SALAMI_SLICES.get());
        ItemStack pepperoniSlices = new ItemStack(Curing.PEPPERONI_SLICES.get());
        helper.assertTrue(prosciuttoSlices.is(Sandwiches.MEATS) && salamiSlices.is(Sandwiches.MEATS) && pepperoniSlices.is(Sandwiches.MEATS),
                "the slices go in sandwiches");
        helper.assertTrue(salamiSlices.is(Hearth.PIZZA_MEATS) && pepperoniSlices.is(Hearth.PIZZA_MEATS), "salami and pepperoni go on pizzas");
        helper.assertTrue(pepperoniSlices.is(ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "pepperoni"))), "pepperoni is c:pepperoni");
        helper.assertTrue(new ItemStack(Curing.PROSCIUTTO.get()).is(Curing.CURED_MEATS) && !new ItemStack(Curing.SALTED_HAM.get()).is(Curing.CURED_MEATS),
                "prosciutto is cured meat, a salted ham isn't yet");
        level.getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1.0)).forEach(ItemEntity::discard);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hamsSausagesAndBoardsAreMadeByHand(GameTestHelper helper) {
        ItemStack salt = new ItemStack(HerbPreserves.SALT.get());
        ItemStack meat = SpiceGardenTests.firstIn(Butchery.SAUSAGE_MEATS);
        ItemStack casing = new ItemStack(Butchery.SAUSAGE_CASING.get());
        ItemStack pork = new ItemStack(Items.PORKCHOP);
        SpiceGardenTests.assertCrafts(helper, List.of(pork, pork, pork, new ItemStack(Items.STRING)), Curing.FRESH_HAM.get(), 1);
        SpiceGardenTests.assertCrafts(helper, List.of(new ItemStack(Curing.FRESH_HAM.get()), salt, salt), Curing.SALTED_HAM.get(), 1);
        SpiceGardenTests.assertCrafts(helper, List.of(casing, meat, meat, salt, SpiceGardenTests.firstIn(SpreadCrop.GARLIC.cropTag())),
                Curing.RAW_SALAMI.get(), 1);
        SpiceGardenTests.assertCrafts(helper, List.of(casing, meat, meat, salt, SpiceGardenTests.firstIn(SpiceGarden.SPICES_BLACK_PEPPER)),
                Curing.RAW_SALAMI.get(), 1);
        SpiceGardenTests.assertCrafts(helper, List.of(casing, meat, meat, salt, SpiceGardenTests.firstIn(Curing.PEPPERONI_SPICES)),
                Curing.RAW_PEPPERONI.get(), 1);
        SpiceGardenTests.assertCrafts(helper, List.of(new ItemStack(Curing.PROSCIUTTO_SLICES.get()), new ItemStack(Curing.SALAMI_SLICES.get()),
                SpiceGardenTests.firstIn(ModTags.Items.CHEESE), new ItemStack(Items.BREAD), new ItemStack(Items.OAK_SLAB)),
                Curing.CHARCUTERIE_BOARD.get(), 1);
        helper.succeed();
    }

    // --- Helpers

    /** A sealed 3x3x2 stone room, its thermometer on the north wall: a root cellar once checked. Returns the thermometer. */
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

    /** What a comparator reads from the cellar rack. */
    private static int signal(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(CELLAR_RACK);
        return helper.getLevel().getBlockState(pos).getAnalogOutputSignal(helper.getLevel(), pos);
    }

    private static String key(Component line) {
        return line.getContents() instanceof TranslatableContents contents ? contents.getKey() : line.getString();
    }
}
