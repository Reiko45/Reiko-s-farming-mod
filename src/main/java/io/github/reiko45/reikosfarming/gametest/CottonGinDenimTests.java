package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.denim.CottonGinBlock;
import io.github.reiko45.reikosfarming.denim.CottonGinBlockEntity;
import io.github.reiko45.reikosfarming.denim.Denim;
import io.github.reiko45.reikosfarming.denim.DenimClothingItem;
import io.github.reiko45.reikosfarming.denim.WorkClothes;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.knitting.SpinningWheelBlock;
import io.github.reiko45.reikosfarming.knitting.SpinningWheelBlockEntity;
import io.github.reiko45.reikosfarming.mill.CrankMachineBlockEntity.Turn;
import io.github.reiko45.reikosfarming.mill.MillPower;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.mill.WindmillBlock;
import io.github.reiko45.reikosfarming.sewing.FarmOverallsItem;
import io.github.reiko45.reikosfarming.sewing.Sewing;
import io.github.reiko45.reikosfarming.sewing.SewingMenu;
import io.github.reiko45.reikosfarming.textiles.LoomCloth;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.textiles.WeavingLoomBlock;
import io.github.reiko45.reikosfarming.textiles.WeavingLoomBlockEntity;
import io.github.reiko45.reikosfarming.textiles.WeavingRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.FastColor;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for the Cotton Gin and denim: ginning raw cotton into lint and seed by hand or by windmill, lint weaving and spinning,
 * blue cotton thread weaving into Denim, Jeans and the Work Jacket off the Sewing Table, what they do and how they fade.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CottonGinDenimTests {
    private static final BlockPos MACHINE = new BlockPos(2, 1, 2);
    private static final BlockPos WINDMILL = new BlockPos(2, 4, 2);

    private CottonGinDenimTests() {
    }

    @GameTest(template = "empty")
    public static void theGinCleansCottonIntoLintAndSeedByHand(GameTestHelper helper) {
        double chance = Config.COTTON_GIN_SEED_CHANCE.get();
        Config.COTTON_GIN_SEED_CHANCE.set(1.0);
        try {
            CottonGinBlockEntity gin = placeGin(helper);
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            helper.assertFalse(CottonGinBlockEntity.isCotton(new ItemStack(Items.WHITE_WOOL)), "wool isn't raw cotton");
            helper.assertTrue(gin.ready() == Turn.EMPTY, "an empty gin has nothing to clean");

            // Raw cotton goes in the hopper from the hand.
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Textiles.COTTON.get(), 6));
            helper.useBlock(MACHINE, player);
            helper.assertTrue(gin.getCotton().getCount() == 6 && player.getMainHandItem().isEmpty(), "six bolls go in, has " + gin.getCotton());
            helper.assertBlockProperty(MACHINE, CottonGinBlock.COTTON, true);

            // An empty hand turns the crank: so many turns gin a batch of four.
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            for (int turn = 1; turn < gin.handTurns(); turn++) {
                helper.useBlock(MACHINE, player);
                helper.assertTrue(gin.getLint().isEmpty(), "turn " + turn + " of " + gin.handTurns() + " doesn't finish the batch yet");
            }
            helper.useBlock(MACHINE, player);
            helper.assertTrue(gin.getLint().is(Denim.COTTON_LINT.get()) && gin.getLint().getCount() == CottonGinBlockEntity.BATCH,
                    "four bolls gin into four Cotton Lint, has " + gin.getLint());
            helper.assertTrue(gin.getSeeds().is(Textiles.COTTON_SEEDS.get()) && gin.getSeeds().getCount() == CottonGinBlockEntity.BATCH,
                    "and give their cotton seed back, has " + gin.getSeeds());
            helper.assertTrue(gin.getCotton().getCount() == 2, "two bolls are left");
            helper.assertBlockProperty(MACHINE, CottonGinBlock.LINT, true);

            // The last two make a smaller batch.
            for (int turn = 0; turn < gin.handTurns(); turn++) {
                gin.turnByHand();
            }
            helper.assertTrue(gin.getLint().getCount() == 6 && gin.getCotton().isEmpty(), "the last two bolls are ginned too");
            helper.assertBlockProperty(MACHINE, CottonGinBlock.COTTON, false);

            // Sneaking takes it all out.
            player.setShiftKeyDown(true);
            helper.useBlock(MACHINE, player);
            helper.assertTrue(player.getInventory().countItem(Denim.COTTON_LINT.get()) == 6
                    && player.getInventory().countItem(Textiles.COTTON_SEEDS.get()) == 6, "the lint and seed come out");
            helper.assertBlockProperty(MACHINE, CottonGinBlock.LINT, false);

            // With no chance of seed, only lint.
            Config.COTTON_GIN_SEED_CHANCE.set(0.0);
            gin.addCotton(new ItemStack(Textiles.COTTON.get(), 4));
            for (int turn = 0; turn < gin.handTurns(); turn++) {
                gin.turnByHand();
            }
            helper.assertTrue(gin.getLint().getCount() == 4 && gin.getSeeds().isEmpty(), "no seed with no chance of it");
        } finally {
            Config.COTTON_GIN_SEED_CHANCE.set(chance);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersFeedTheGinAndTakeTheLint(GameTestHelper helper) {
        CottonGinBlockEntity gin = placeGin(helper);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(MACHINE), Direction.UP);
        helper.assertTrue(handler != null, "hoppers reach the gin");
        helper.assertTrue(handler.insertItem(CottonGinBlockEntity.COTTON, new ItemStack(Textiles.COTTON.get(), 4), false).isEmpty(), "cotton goes in");
        helper.assertTrue(handler.insertItem(CottonGinBlockEntity.COTTON, new ItemStack(Items.WHEAT, 4), false).getCount() == 4, "wheat doesn't");
        helper.assertTrue(handler.insertItem(CottonGinBlockEntity.LINT, new ItemStack(Denim.COTTON_LINT.get()), false).getCount() == 1,
                "nothing goes in the lint box");
        helper.assertTrue(handler.extractItem(CottonGinBlockEntity.COTTON, 4, false).isEmpty(), "hoppers don't take the raw cotton back");
        helper.assertTrue(gin.turn(1000) == Turn.DONE, "a batch is ginned");
        ItemStack lint = handler.extractItem(CottonGinBlockEntity.LINT, 64, false);
        helper.assertTrue(lint.is(Denim.COTTON_LINT.get()) && lint.getCount() == 4, "a hopper takes the lint, took " + lint);
        helper.succeed();
    }

    @GameTest(template = "empty", skyAccess = true, timeoutTicks = 1200)
    public static void aWindmillTurnsTheGin(GameTestHelper helper) {
        helper.setBlock(MACHINE, Denim.COTTON_GIN.get());
        helper.setBlock(MACHINE.above(), Milling.MILL_SHAFT.get());
        helper.setBlock(MACHINE.above(2), Milling.MILL_SHAFT.get());
        helper.setBlock(WINDMILL, Milling.WINDMILL.get().defaultBlockState().setValue(WindmillBlock.FACING, Direction.NORTH));
        CottonGinBlockEntity gin = (CottonGinBlockEntity) helper.getBlockEntity(MACHINE);
        helper.assertTrue(MillPower.isMachine(gin) && MillPower.machineKey(gin).equals("cotton_gin"), "the gin is a machine windmills turn");
        helper.assertTrue(gin.addCotton(new ItemStack(Textiles.COTTON.get(), 4)) == 4, "four bolls go in");
        helper.succeedWhen(() -> {
            helper.assertTrue(gin.getPower() > 0, "the windmill should be turning the gin");
            helper.assertTrue(gin.getLint().getCount() == 4, "the wind should gin the cotton, has " + gin.getLint());
        });
    }

    @GameTest(template = "empty")
    public static void lintWeavesFasterAndSpinsIntoThread(GameTestHelper helper) {
        helper.setBlock(MACHINE, Textiles.WEAVING_LOOM.get());
        WeavingLoomBlockEntity loom = (WeavingLoomBlockEntity) helper.getBlockEntity(MACHINE);
        WeavingRecipe fromBolls = loom.recipeFor(new ItemStack(Textiles.COTTON.get())).orElseThrow().value();
        WeavingRecipe fromLint = loom.recipeFor(new ItemStack(Denim.COTTON_LINT.get())).orElseThrow().value();
        helper.assertTrue(fromLint.result().is(Textiles.COTTON_CLOTH.get()), "lint weaves Cotton Cloth");
        helper.assertTrue(fromLint.count() < fromBolls.count() && fromLint.passes() < fromBolls.passes(),
                "clean lint takes less and fewer passes than raw bolls: " + fromLint.count() + "/" + fromLint.passes() + " against "
                        + fromBolls.count() + "/" + fromBolls.passes());
        loom.addFiber(new ItemStack(Denim.COTTON_LINT.get(), fromLint.count()));
        helper.assertBlockProperty(MACHINE, WeavingLoomBlock.CLOTH, LoomCloth.COTTON);
        for (int pass = 1; pass < fromLint.passes(); pass++) {
            helper.assertTrue(loom.pass() == WeavingLoomBlockEntity.Pass.PASSED, "pass " + pass);
        }
        helper.assertTrue(loom.pass() == WeavingLoomBlockEntity.Pass.WOVEN && loom.getCloth().is(Textiles.COTTON_CLOTH.get()),
                "the lint is woven into Cotton Cloth");

        BlockPos wheelPos = MACHINE.east(2);
        helper.setBlock(wheelPos, Knitting.SPINNING_WHEEL.get().defaultBlockState().setValue(SpinningWheelBlock.FACING, Direction.SOUTH));
        SpinningWheelBlockEntity wheel = (SpinningWheelBlockEntity) helper.getBlockEntity(wheelPos);
        helper.assertTrue(wheel.addFiber(new ItemStack(Denim.COTTON_LINT.get())) == 1, "lint goes on the distaff");
        SpinningWheelBlockEntity.Spin spin = SpinningWheelBlockEntity.Spin.SPUN;
        for (int turn = 0; turn < 10 && spin == SpinningWheelBlockEntity.Spin.SPUN; turn++) {
            spin = wheel.spin();
        }
        helper.assertTrue(spin == SpinningWheelBlockEntity.Spin.FINISHED, "the wheel spins the lint, ended " + spin);
        helper.assertTrue(wheel.getYarn().is(Denim.COTTON_THREAD.get()) && wheel.getYarn().getCount() == 2,
                "one lint spins two Cotton Thread, has " + wheel.getYarn());
        helper.assertTrue(wheel.getYarn().is(Sewing.SEWING_THREAD), "Cotton Thread sews");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blueCottonThreadWeavesDenim(GameTestHelper helper) {
        helper.setBlock(MACHINE, Textiles.WEAVING_LOOM.get());
        WeavingLoomBlockEntity loom = (WeavingLoomBlockEntity) helper.getBlockEntity(MACHINE);
        helper.assertFalse(loom.canWeave(new ItemStack(Denim.COTTON_THREAD.get())), "plain thread doesn't weave denim");
        helper.assertFalse(loom.canWeave(Dyeing.dyed(new ItemStack(Denim.COTTON_THREAD.get()), DyeColor.RED)), "nor does red thread");
        ItemStack blue = Dyeing.dyed(new ItemStack(Denim.COTTON_THREAD.get(), 3), DyeColor.BLUE);
        helper.assertTrue(loom.canWeave(blue), "blue thread does");
        WeavingRecipe recipe = loom.recipeFor(blue).orElseThrow().value();
        helper.assertTrue(loom.addFiber(blue) == 3, "three blue threads go on");
        helper.assertBlockProperty(MACHINE, WeavingLoomBlock.CLOTH, LoomCloth.DENIM);
        for (int pass = 1; pass < recipe.passes(); pass++) {
            helper.assertTrue(loom.pass() == WeavingLoomBlockEntity.Pass.PASSED, "pass " + pass);
        }
        helper.assertTrue(loom.pass() == WeavingLoomBlockEntity.Pass.WOVEN, "the last pass weaves the denim");
        ItemStack denim = loom.getCloth();
        helper.assertTrue(denim.is(Denim.DENIM.get()) && denim.getCount() == 1, "three blue threads weave a Denim, got " + denim);
        helper.assertTrue(Dyeing.colorOf(denim) == null, "denim is its own indigo, not blue-dyed cloth");
        helper.assertTrue(denim.is(Textiles.CLOTH_TAG), "denim is cloth");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void jeansAndAWorkJacketAreSewnFromDenim(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.setBlock(MACHINE, Sewing.SEWING_TABLE.get());
        SewingMenu menu = new SewingMenu(0, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(MACHINE)));

        menu.getSlot(SewingMenu.CLOTH).set(new ItemStack(Denim.DENIM.get(), 4));
        menu.getSlot(SewingMenu.THREAD).set(new ItemStack(Denim.COTTON_THREAD.get(), 2));
        menu.clickMenuButton(player, pattern(helper, menu, Denim.JEANS.get().getDefaultInstance()));
        ItemStack jeans = take(menu, player);
        helper.assertTrue(jeans.is(Denim.JEANS.get()), "four Denim and two thread sew Jeans, got " + jeans);
        helper.assertTrue((DyedItemColor.getOrDefault(jeans, 0) & 0xFFFFFF) == DenimClothingItem.INDIGO, "jeans come out indigo");
        helper.assertTrue(jeans.is(ItemTags.LEG_ARMOR) && jeans.is(ItemTags.DYEABLE), "they're worn on the legs and dye like leather");
        helper.assertTrue(menu.getSlot(SewingMenu.CLOTH).getItem().isEmpty() && menu.getSlot(SewingMenu.THREAD).getItem().isEmpty(),
                "the denim and thread are used");

        menu.getSlot(SewingMenu.CLOTH).set(new ItemStack(Denim.DENIM.get(), 5));
        menu.getSlot(SewingMenu.THREAD).set(new ItemStack(Items.STRING, 3));
        menu.clickMenuButton(player, pattern(helper, menu, Denim.WORK_JACKET.get().getDefaultInstance()));
        ItemStack jacket = take(menu, player);
        helper.assertTrue(jacket.is(Denim.WORK_JACKET.get()) && jacket.is(ItemTags.CHEST_ARMOR), "five Denim sew a Work Jacket, got " + jacket);

        // Denim dyed black sews black jeans; plain cloth won't sew jeans at all.
        menu.getSlot(SewingMenu.CLOTH).set(Dyeing.dyed(new ItemStack(Denim.DENIM.get(), 4), DyeColor.BLACK));
        menu.getSlot(SewingMenu.THREAD).set(new ItemStack(Items.STRING, 2));
        menu.clickMenuButton(player, pattern(helper, menu, Denim.JEANS.get().getDefaultInstance()));
        ItemStack black = take(menu, player);
        helper.assertTrue((DyedItemColor.getOrDefault(black, 0) & 0xFFFFFF) == (DyeColor.BLACK.getTextureDiffuseColor() & 0xFFFFFF),
                "black denim sews black jeans, got " + black.get(DataComponents.DYED_COLOR));
        menu.getSlot(SewingMenu.CLOTH).set(new ItemStack(Textiles.COTTON_CLOTH.get(), 4));
        helper.assertFalse(menu.canSew(pattern(helper, menu, Denim.JEANS.get().getDefaultInstance())), "cotton cloth isn't denim");

        // Overalls sewn from denim are denim blue.
        menu.getSlot(SewingMenu.CLOTH).set(new ItemStack(Denim.DENIM.get(), 4));
        menu.clickMenuButton(player, pattern(helper, menu, Sewing.FARM_OVERALLS.get().getDefaultInstance()));
        ItemStack overalls = take(menu, player);
        helper.assertTrue((DyedItemColor.getOrDefault(overalls, FarmOverallsItem.DENIM) & 0xFFFFFF) == FarmOverallsItem.DENIM,
                "denim overalls are denim blue");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void jeansKeepOffThornsAndFadeWithWear(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player wearing = helper.makeMockPlayer(GameType.SURVIVAL);
        wearing.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Denim.JEANS.get()));
        Player bare = helper.makeMockPlayer(GameType.SURVIVAL);
        for (Player player : new Player[] {wearing, bare}) {
            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
        }
        wearing.hurt(level.damageSources().sweetBerryBush(), 2.0F);
        bare.hurt(level.damageSources().sweetBerryBush(), 2.0F);
        helper.assertTrue(wearing.getHealth() == wearing.getMaxHealth(), "a berry bush doesn't scratch through jeans");
        helper.assertTrue(bare.getHealth() < bare.getMaxHealth(), "but does without them");

        ItemStack jeans = new ItemStack(Denim.JEANS.get());
        helper.assertTrue(DenimClothingItem.shownColor(jeans) == FastColor.ARGB32.opaque(DenimClothingItem.INDIGO), "new jeans are dark indigo");
        jeans.setDamageValue(jeans.getMaxDamage() / 2);
        int half = DenimClothingItem.shownColor(jeans);
        jeans.setDamageValue(jeans.getMaxDamage() - 1);
        int worn = DenimClothingItem.shownColor(jeans);
        helper.assertTrue(FastColor.ARGB32.red(half) > FastColor.ARGB32.red(DenimClothingItem.INDIGO)
                && FastColor.ARGB32.red(worn) > FastColor.ARGB32.red(half), "they fade paler as they're worn");
        helper.assertTrue(DenimClothingItem.fade(jeans) <= DenimClothingItem.MAX_FADE, "but never quite to white");
        helper.assertTrue(jeans.getMaxDamage() > new ItemStack(Sewing.FARM_OVERALLS.get()).getMaxDamage(), "jeans outlast overalls");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void workClothesSpareFarmTools(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        double saving = Config.WORK_CLOTHES_TOOL_SAVING.get();
        Config.WORK_CLOTHES_TOOL_SAVING.set(1.0);
        try {
            Player farmer = helper.makeMockPlayer(GameType.SURVIVAL);
            farmer.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Denim.JEANS.get()));
            helper.assertFalse(WorkClothes.isWearing(farmer), "jeans alone aren't work clothes");
            ItemStack hoe = new ItemStack(Items.IRON_HOE);
            hoe.hurtAndBreak(1, level, farmer, item -> { });
            helper.assertTrue(hoe.getDamageValue() == 1, "without the jacket the hoe wears as usual");

            farmer.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Denim.WORK_JACKET.get()));
            helper.assertTrue(WorkClothes.isWearing(farmer), "jeans and a work jacket are");
            hoe.hurtAndBreak(3, level, farmer, item -> { });
            helper.assertTrue(hoe.getDamageValue() == 1, "in work clothes the hoe is spared, has " + hoe.getDamageValue());
            ItemStack shears = new ItemStack(Items.SHEARS);
            shears.hurtAndBreak(2, level, farmer, item -> { });
            helper.assertTrue(shears.getDamageValue() == 0, "shears too");
            ItemStack sword = new ItemStack(Items.IRON_SWORD);
            sword.hurtAndBreak(2, level, farmer, item -> { });
            helper.assertTrue(sword.getDamageValue() == 2, "a sword isn't a farm tool");

            Config.WORK_CLOTHES_TOOL_SAVING.set(0.0);
            hoe.hurtAndBreak(2, level, farmer, item -> { });
            helper.assertTrue(hoe.getDamageValue() == 3, "with no saving the hoe wears as usual");
        } finally {
            Config.WORK_CLOTHES_TOOL_SAVING.set(saving);
        }
        helper.succeed();
    }

    private static CottonGinBlockEntity placeGin(GameTestHelper helper) {
        helper.setBlock(MACHINE, Denim.COTTON_GIN.get());
        return (CottonGinBlockEntity) helper.getBlockEntity(MACHINE);
    }

    private static int pattern(GameTestHelper helper, SewingMenu menu, ItemStack result) {
        for (int i = 0; i < menu.getRecipes().size(); i++) {
            if (menu.getRecipes().get(i).value().result().is(result.getItem())) {
                return i;
            }
        }
        helper.fail("no pattern for " + result);
        return -1;
    }

    private static ItemStack take(SewingMenu menu, Player player) {
        menu.setCarried(ItemStack.EMPTY);
        menu.clicked(SewingMenu.RESULT, 0, ClickType.PICKUP, player);
        ItemStack taken = menu.getCarried();
        menu.setCarried(ItemStack.EMPTY);
        return taken;
    }
}
