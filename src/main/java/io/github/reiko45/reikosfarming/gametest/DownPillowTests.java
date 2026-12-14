package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.goose.Geese;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.sewing.FabricBlockEntity;
import io.github.reiko45.reikosfarming.sewing.FabricColors;
import io.github.reiko45.reikosfarming.sewing.PillowBlock;
import io.github.reiko45.reikosfarming.sewing.Pillows;
import io.github.reiko45.reikosfarming.sewing.QuiltBlock;
import io.github.reiko45.reikosfarming.sewing.Quilts;
import io.github.reiko45.reikosfarming.sewing.Sewing;
import io.github.reiko45.reikosfarming.sewing.SewingMenu;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for goose down at the Sewing Table: Down Pillows (which need it) and down-filled quilts (which take it if it's there),
 * pillows on beds, under and out from under quilts, what drops when the bed goes, and waking up Well Rested and warmer.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DownPillowTests {
    private static final BlockPos TABLE = new BlockPos(2, 1, 2);
    private static final BlockPos FOOT = new BlockPos(2, 1, 3);
    private static final BlockPos HEAD = FOOT.north();

    private DownPillowTests() {
    }

    // --- Sewing

    @GameTest(template = "empty")
    public static void aDownPillowNeedsDown(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        SewingMenu menu = openTable(helper, player);
        menu.getSlot(SewingMenu.CLOTH).set(new ItemStack(Textiles.LINEN.get(), 2));
        menu.getSlot(SewingMenu.THREAD).set(new ItemStack(Items.STRING, 1));
        int pillow = pattern(helper, menu, Sewing.PILLOW_ITEM.get());
        helper.assertFalse(menu.canSew(pillow), "a pillow can't be sewn without down");
        menu.getSlot(SewingMenu.FILLING).set(new ItemStack(Geese.GOOSE_DOWN.get(), 1));
        helper.assertFalse(menu.canSew(pillow), "nor with too little");
        menu.getSlot(SewingMenu.FILLING).set(new ItemStack(Geese.GOOSE_DOWN.get(), 3));
        helper.assertTrue(menu.canSew(pillow), "two cloth, a thread and two down sew a pillow");
        menu.clickMenuButton(player, pillow);
        ItemStack sewn = take(menu, player);
        helper.assertTrue(sewn.is(Sewing.PILLOW_ITEM.get()), "a Down Pillow comes off the table, got " + sewn);
        helper.assertTrue(menu.getSlot(SewingMenu.FILLING).getItem().getCount() == 1, "using two of the down");
        helper.assertTrue(menu.getSlot(SewingMenu.CLOTH).getItem().isEmpty() && menu.getSlot(SewingMenu.THREAD).getItem().isEmpty(),
                "and the cloth and thread");
        helper.assertTrue(menu.isFilling(new ItemStack(Geese.GOOSE_DOWN.get())), "down goes in the filling slot");
        helper.assertFalse(menu.isFilling(new ItemStack(Items.STRING)), "string doesn't");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aQuiltTakesDownIfThereIsEnough(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        SewingMenu menu = openTable(helper, player);
        int quilt = pattern(helper, menu, Sewing.STAR_QUILT_ITEM.get());

        menu.getSlot(SewingMenu.CLOTH).set(new ItemStack(Textiles.LINEN.get(), 4));
        menu.getSlot(SewingMenu.THREAD).set(new ItemStack(Items.STRING, 2));
        menu.getSlot(SewingMenu.FILLING).set(new ItemStack(Geese.GOOSE_DOWN.get(), 5));
        helper.assertTrue(menu.canSew(quilt), "a quilt sews with down");
        menu.clickMenuButton(player, quilt);
        ItemStack warm = take(menu, player);
        helper.assertTrue(warm.is(Sewing.STAR_QUILT_ITEM.get()) && warm.has(Sewing.DOWN_FILLED.get()), "and comes out down-filled, got " + warm);
        helper.assertTrue(menu.getSlot(SewingMenu.FILLING).getItem().getCount() == 1, "using four of the down");

        menu.getSlot(SewingMenu.CLOTH).set(new ItemStack(Textiles.LINEN.get(), 4));
        menu.getSlot(SewingMenu.THREAD).set(new ItemStack(Items.STRING, 2));
        helper.assertTrue(menu.canSew(quilt), "a quilt sews with too little down too");
        menu.clickMenuButton(player, quilt);
        ItemStack plain = take(menu, player);
        helper.assertTrue(plain.is(Sewing.STAR_QUILT_ITEM.get()) && !plain.has(Sewing.DOWN_FILLED.get()), "but as a plain quilt, got " + plain);
        helper.assertTrue(menu.getSlot(SewingMenu.FILLING).getItem().getCount() == 1, "leaving the down where it is");
        helper.succeed();
    }

    // --- On beds

    @GameTest(template = "empty")
    public static void aPillowGoesOnABedAndComesOffAgain(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        placeBed(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack pillow = pillow(DyeColor.LIGHT_BLUE);
        helper.assertTrue(Pillows.putOn(level, helper.absolutePos(FOOT), pillow, player), "a pillow goes on a bed, clicked on either half");
        helper.assertTrue(pillow.isEmpty(), "using it up");
        BlockState on = helper.getBlockState(HEAD.above());
        helper.assertTrue(on.is(Sewing.PILLOW.get()) && PillowBlock.isOnBed(on) && on.getValue(PillowBlock.FACING) == Direction.NORTH,
                "it lies at the head of the bed, got " + on);
        helper.assertTrue(Pillows.hasPillow(level, helper.absolutePos(HEAD)), "the bed has a pillow");
        helper.assertFalse(Pillows.putOn(level, helper.absolutePos(HEAD), pillow(DyeColor.RED), player), "one pillow to a bed");

        ItemStack back = Pillows.takeOff(level, helper.absolutePos(FOOT));
        helper.assertTrue(back.is(Sewing.PILLOW_ITEM.get()) && FabricColors.of(back).main() == color(DyeColor.LIGHT_BLUE),
                "it comes back off in its colours, got " + back);
        helper.assertBlockNotPresent(Sewing.PILLOW.get(), HEAD.above());
        helper.assertTrue(drops(helper, Sewing.PILLOW_ITEM.get()) == 0, "nothing drops when it's taken off");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aQuiltSpreadsOverAPillowedBedAndLeavesThePillow(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        placeBed(helper);
        Pillows.putOn(level, helper.absolutePos(HEAD), pillow(DyeColor.YELLOW), null);
        ItemStack quilt = new ItemStack(Sewing.CHECKERED_QUILT_ITEM.get());
        quilt.set(Sewing.DOWN_FILLED.get(), net.minecraft.util.Unit.INSTANCE);
        helper.assertTrue(Quilts.spread(level, helper.absolutePos(FOOT), Sewing.CHECKERED_QUILT.get(), quilt, null),
                "a quilt spreads over a bed with a pillow on it");
        BlockState head = helper.getBlockState(HEAD.above());
        helper.assertTrue(head.is(Sewing.CHECKERED_QUILT.get()) && head.getValue(QuiltBlock.PILLOW), "with the pillow on its head half, got " + head);
        helper.assertTrue(Pillows.pillowOn(level, helper.absolutePos(HEAD)).main() == color(DyeColor.YELLOW), "in the pillow's colours");
        helper.assertTrue(Quilts.isDownQuilted(level, helper.absolutePos(HEAD)), "the down quilt is down-filled on the bed");

        ItemStack folded = Quilts.takeOff(level, helper.absolutePos(FOOT));
        helper.assertTrue(folded.is(Sewing.CHECKERED_QUILT_ITEM.get()) && folded.has(Sewing.DOWN_FILLED.get()), "the quilt folds up down and all");
        BlockState left = helper.getBlockState(HEAD.above());
        helper.assertTrue(left.is(Sewing.PILLOW.get()) && FabricBlockEntity.colorsAt(level, helper.absolutePos(HEAD.above())).main()
                == color(DyeColor.YELLOW), "and the pillow stays on the bed, got " + left);

        // A pillow can go on top of a quilt too.
        Pillows.takeOff(level, helper.absolutePos(HEAD));
        Quilts.spread(level, helper.absolutePos(FOOT), Sewing.CHECKERED_QUILT.get(), folded, null);
        helper.assertTrue(Pillows.putOn(level, helper.absolutePos(FOOT), pillow(DyeColor.PINK), null), "a pillow goes on a quilted bed");
        helper.assertTrue(helper.getBlockState(HEAD.above()).getValue(QuiltBlock.PILLOW), "on the quilt's head half");
        ItemStack pink = Pillows.takeOff(level, helper.absolutePos(FOOT));
        helper.assertTrue(FabricColors.of(pink).main() == color(DyeColor.PINK), "and comes off again");
        helper.assertFalse(helper.getBlockState(HEAD.above()).getValue(QuiltBlock.PILLOW), "leaving the quilt");
        helper.assertTrue(drops(helper, Sewing.PILLOW_ITEM.get()) == 0, "with nothing dropped");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void breakingTheBedDropsThePillowAndQuilt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        placeBed(helper);
        Pillows.putOn(level, helper.absolutePos(HEAD), pillow(DyeColor.GREEN), null);
        Quilts.spread(level, helper.absolutePos(FOOT), Sewing.STRIPED_QUILT.get(), new ItemStack(Sewing.STRIPED_QUILT_ITEM.get()), null);
        helper.destroyBlock(FOOT);
        helper.assertBlockNotPresent(Sewing.STRIPED_QUILT.get(), HEAD.above());
        helper.assertTrue(drops(helper, Sewing.PILLOW_ITEM.get()) == 1, "the pillow drops once, got " + drops(helper, Sewing.PILLOW_ITEM.get()));
        helper.assertTrue(drops(helper, Sewing.STRIPED_QUILT_ITEM.get()) == 1, "and the quilt once");
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, around(helper)).forEach(ItemEntity::discard);

        placeBed(helper);
        Pillows.putOn(level, helper.absolutePos(HEAD), pillow(DyeColor.GREEN), null);
        helper.destroyBlock(HEAD);
        helper.assertBlockNotPresent(Sewing.PILLOW.get(), HEAD.above());
        helper.assertTrue(drops(helper, Sewing.PILLOW_ITEM.get()) == 1, "a pillow on its own drops with the bed too");
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, around(helper)).forEach(ItemEntity::discard);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aPillowMakesACushionOnTheFloor(GameTestHelper helper) {
        BlockPos floor = new BlockPos(1, 1, 1);
        helper.setBlock(floor.below(), Blocks.OAK_PLANKS);
        BlockState cushion = Sewing.PILLOW.get().defaultBlockState();
        helper.assertFalse(PillowBlock.isOnBed(cushion), "a pillow put down is a floor cushion");
        helper.assertTrue(cushion.canSurvive(helper.getLevel(), helper.absolutePos(floor)), "it lies on the floor");
        helper.assertFalse(cushion.canSurvive(helper.getLevel(), helper.absolutePos(floor.above())), "but not in mid-air");
        BlockState onBed = cushion.setValue(PillowBlock.PART, PillowBlock.Part.BED);
        helper.assertFalse(onBed.canSurvive(helper.getLevel(), helper.absolutePos(floor)), "and only lies on a bed's head when there's a bed");
        helper.succeed();
    }

    // --- Waking up

    @GameTest(template = "empty")
    public static void aNightOnAPillowLeavesYouWellRested(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        double breakSpeed = player.getAttributeValue(Attributes.BLOCK_BREAK_SPEED);
        double walk = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
        helper.assertTrue(Pillows.rest(player, false), "sleeping on a Down Pillow rests you");
        helper.assertTrue(player.hasEffect(Sewing.WELL_RESTED), "you wake up Well Rested");
        helper.assertTrue(player.getAttributeValue(Attributes.BLOCK_BREAK_SPEED) > breakSpeed, "working faster");
        helper.assertTrue(player.getAttributeValue(Attributes.MOVEMENT_SPEED) > walk, "and a little quicker on your feet");

        Quilts.warmUp(player, true, false);
        var warmth = player.getEffect(Knitting.WARMTH);
        helper.assertTrue(warmth != null && warmth.getAmplifier() == 2, "a down quilt warms you a level more: Warmth III");
        helper.succeed();
    }

    // --- Helpers

    private static ItemStack pillow(DyeColor color) {
        ItemStack pillow = new ItemStack(Sewing.PILLOW_ITEM.get());
        pillow.set(Sewing.FABRIC_COLORS.get(), new FabricColors(color(color), color(color)));
        return pillow;
    }

    private static int color(DyeColor color) {
        return color.getTextureDiffuseColor() & 0xFFFFFF;
    }

    private static AABB around(GameTestHelper helper) {
        return new AABB(helper.absolutePos(FOOT)).inflate(3);
    }

    private static int drops(GameTestHelper helper, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, around(helper)).stream().filter(drop -> drop.getItem().is(item))
                .mapToInt(drop -> drop.getItem().getCount()).sum();
    }

    private static SewingMenu openTable(GameTestHelper helper, Player player) {
        helper.setBlock(TABLE, Sewing.SEWING_TABLE.get());
        return new SewingMenu(0, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(TABLE)));
    }

    /** The index of the pattern that makes {@code result}. */
    private static int pattern(GameTestHelper helper, SewingMenu menu, Item result) {
        for (int i = 0; i < menu.getRecipes().size(); i++) {
            if (menu.getRecipes().get(i).value().result().is(result)) {
                return i;
            }
        }
        helper.fail("no pattern for " + result);
        return -1;
    }

    /** Takes what's sewn off the table, as a click on the result slot does. */
    private static ItemStack take(SewingMenu menu, Player player) {
        menu.setCarried(ItemStack.EMPTY);
        menu.clicked(SewingMenu.RESULT, 0, ClickType.PICKUP, player);
        ItemStack taken = menu.getCarried();
        menu.setCarried(ItemStack.EMPTY);
        return taken;
    }

    private static void placeBed(GameTestHelper helper) {
        helper.setBlock(FOOT.below(), Blocks.STONE);
        helper.setBlock(HEAD.below(), Blocks.STONE);
        BlockState bed = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH);
        helper.setBlock(FOOT, bed.setValue(BedBlock.PART, BedPart.FOOT));
        helper.setBlock(HEAD, bed.setValue(BedBlock.PART, BedPart.HEAD));
    }
}
