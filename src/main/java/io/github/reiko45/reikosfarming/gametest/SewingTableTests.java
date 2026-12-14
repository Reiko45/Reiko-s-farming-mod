package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.knitting.ColdWeather;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.sewing.CurtainBlock;
import io.github.reiko45.reikosfarming.sewing.FabricBlockEntity;
import io.github.reiko45.reikosfarming.sewing.FabricColors;
import io.github.reiko45.reikosfarming.sewing.FarmOverallsItem;
import io.github.reiko45.reikosfarming.sewing.QuiltBlock;
import io.github.reiko45.reikosfarming.sewing.Quilts;
import io.github.reiko45.reikosfarming.sewing.RugBlock;
import io.github.reiko45.reikosfarming.sewing.Sewing;
import io.github.reiko45.reikosfarming.sewing.SewingMenu;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the Sewing Table and what it sews: quilts in the colours of their cloth, spread over beds and warm in the morning;
 * curtains that draw together and keep out the light; rugs that join up; and Farm Overalls.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SewingTableTests {
    private static final BlockPos TABLE = new BlockPos(2, 1, 2);

    private SewingTableTests() {
    }

    @GameTest(template = "empty")
    public static void aQuiltIsSewnInTheColoursOfItsClothAndTrim(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        SewingMenu menu = openTable(helper, player);
        ItemStack red = Dyeing.dyed(new ItemStack(Textiles.WOOLEN_CLOTH.get(), 3), DyeColor.RED);
        ItemStack blue = Dyeing.dyed(new ItemStack(Textiles.COTTON_CLOTH.get(), 2), DyeColor.BLUE);
        menu.getSlot(SewingMenu.CLOTH).set(red);
        menu.getSlot(SewingMenu.TRIM).set(blue);
        menu.getSlot(SewingMenu.THREAD).set(new ItemStack(Items.STRING, 2));
        int quilt = pattern(helper, menu, Sewing.CHECKERED_QUILT_ITEM.get().getDefaultInstance());
        helper.assertTrue(menu.canSew(quilt), "two cloth, two trim and two thread sew a quilt");
        menu.clickMenuButton(player, quilt);

        ItemStack sewn = take(menu, player);
        helper.assertTrue(sewn.is(Sewing.CHECKERED_QUILT_ITEM.get()), "a Checkered Quilt comes off the table, got " + sewn);
        FabricColors colors = FabricColors.of(sewn);
        helper.assertTrue(colors.main() == (DyeColor.RED.getTextureDiffuseColor() & 0xFFFFFF)
                && colors.trim() == (DyeColor.BLUE.getTextureDiffuseColor() & 0xFFFFFF), "red with blue patches, got " + colors);
        helper.assertTrue(menu.getSlot(SewingMenu.CLOTH).getItem().getCount() == 1 && menu.getSlot(SewingMenu.TRIM).getItem().isEmpty()
                && menu.getSlot(SewingMenu.THREAD).getItem().isEmpty(), "two of the cloth, the trim and the thread are used up");
        helper.assertTrue(menu.getSlot(SewingMenu.RESULT).getItem().isEmpty(), "and there's not enough left for another");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void withoutTrimAQuiltIsAllOneClothAndYarnSewsToo(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        SewingMenu menu = openTable(helper, player);
        menu.getSlot(SewingMenu.CLOTH).set(new ItemStack(Textiles.LINEN.get(), 4));
        menu.getSlot(SewingMenu.THREAD).set(new ItemStack(Knitting.WOOL_YARN.get(), 2));
        int quilt = pattern(helper, menu, Sewing.STAR_QUILT_ITEM.get().getDefaultInstance());
        menu.clickMenuButton(player, quilt);
        ItemStack sewn = take(menu, player);
        FabricColors colors = FabricColors.of(sewn);
        helper.assertTrue(sewn.is(Sewing.STAR_QUILT_ITEM.get()) && colors.main() == colors.trim(),
                "four linen and yarn sew a Star Quilt all of linen, got " + sewn + " " + colors);
        helper.assertTrue(menu.getSlot(SewingMenu.CLOTH).getItem().isEmpty(), "the patches came out of the same cloth");

        // Three cloth isn't enough for a quilt without trim. Four make curtains (two make two) and rugs (one and one, the trim from
        // the same cloth, make four).
        menu.getSlot(SewingMenu.CLOTH).set(new ItemStack(Textiles.LINEN.get(), 3));
        menu.getSlot(SewingMenu.THREAD).set(new ItemStack(Items.STRING, 4));
        helper.assertFalse(menu.canSew(quilt), "three cloth won't make a quilt");
        menu.getSlot(SewingMenu.CLOTH).set(new ItemStack(Textiles.LINEN.get(), 4));
        int curtain = pattern(helper, menu, Sewing.CURTAIN_ITEM.get().getDefaultInstance());
        menu.clickMenuButton(player, curtain);
        ItemStack curtains = take(menu, player);
        helper.assertTrue(curtains.is(Sewing.CURTAIN_ITEM.get()) && curtains.getCount() == 2, "two curtains, got " + curtains);
        int rug = pattern(helper, menu, Sewing.RUG_ITEM.get().getDefaultInstance());
        menu.clickMenuButton(player, rug);
        ItemStack rugs = take(menu, player);
        helper.assertTrue(rugs.is(Sewing.RUG_ITEM.get()) && rugs.getCount() == 4, "four rag rugs, got " + rugs);
        helper.assertTrue(menu.getSlot(SewingMenu.CLOTH).getItem().isEmpty(), "every cloth is used");

        // Wool and leather aren't cloth.
        helper.assertFalse(menu.isCloth(new ItemStack(Items.WHITE_WOOL)) || menu.isCloth(new ItemStack(Items.LEATHER)), "only cloth goes on the table");
        helper.assertTrue(menu.isThread(new ItemStack(Items.STRING)) && menu.isThread(new ItemStack(Knitting.SILK_YARN.get())), "string and yarn thread it");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void overallsComeInDenimOrTheColourOfDyedCloth(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        SewingMenu menu = openTable(helper, player);
        menu.getSlot(SewingMenu.CLOTH).set(new ItemStack(Textiles.COTTON_CLOTH.get(), 4));
        menu.getSlot(SewingMenu.THREAD).set(new ItemStack(Items.STRING, 4));
        int overalls = pattern(helper, menu, Sewing.FARM_OVERALLS.get().getDefaultInstance());
        menu.clickMenuButton(player, overalls);
        ItemStack plain = take(menu, player);
        helper.assertTrue(plain.is(Sewing.FARM_OVERALLS.get()) && (DyedItemColor.getOrDefault(plain, 0) & 0xFFFFFF) == FarmOverallsItem.DENIM,
                "plain cloth sews denim overalls, got " + plain);
        menu.getSlot(SewingMenu.CLOTH).set(Dyeing.dyed(new ItemStack(Textiles.COTTON_CLOTH.get(), 4), DyeColor.GREEN));
        ItemStack green = take(menu, player);
        helper.assertTrue((DyedItemColor.getOrDefault(green, 0) & 0xFFFFFF) == (DyeColor.GREEN.getTextureDiffuseColor() & 0xFFFFFF),
                "green cloth sews green overalls, got " + green.get(DataComponents.DYED_COLOR));
        helper.assertTrue(green.is(ItemTags.DYEABLE) && green.is(ItemTags.LEG_ARMOR), "they dye like leather and are worn on the legs");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void overallsStopTramplingAndThorns(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos field = new BlockPos(1, 1, 1);
        BlockPos otherField = new BlockPos(3, 1, 1);
        helper.setBlock(field, Blocks.FARMLAND);
        helper.setBlock(otherField, Blocks.FARMLAND);
        Player wearing = helper.makeMockPlayer(GameType.SURVIVAL);
        wearing.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Sewing.FARM_OVERALLS.get()));
        Player bare = helper.makeMockPlayer(GameType.SURVIVAL);
        Blocks.FARMLAND.fallOn(level, level.getBlockState(helper.absolutePos(field)), helper.absolutePos(field), wearing, 10.0F);
        Blocks.FARMLAND.fallOn(level, level.getBlockState(helper.absolutePos(otherField)), helper.absolutePos(otherField), bare, 10.0F);
        helper.assertBlockPresent(Blocks.FARMLAND, field);
        helper.assertBlockPresent(Blocks.DIRT, otherField);

        wearing.setHealth(20.0F);
        bare.setHealth(20.0F);
        wearing.invulnerableTime = 0;
        bare.invulnerableTime = 0;
        wearing.hurt(level.damageSources().sweetBerryBush(), 2.0F);
        bare.hurt(level.damageSources().sweetBerryBush(), 2.0F);
        helper.assertTrue(wearing.getHealth() == 20.0F, "a berry bush doesn't scratch through overalls");
        helper.assertTrue(bare.getHealth() < 20.0F, "but does without them");
        wearing.invulnerableTime = 0;
        wearing.hurt(level.damageSources().generic(), 2.0F);
        helper.assertTrue(wearing.getHealth() < 20.0F, "overalls are no armour against anything else");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aQuiltSpreadsOverABedAndFoldsUpAgain(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos foot = new BlockPos(2, 1, 3);
        BlockPos head = foot.north();
        placeBed(helper, foot, head);
        ItemStack quilt = new ItemStack(Sewing.STRIPED_QUILT_ITEM.get());
        quilt.set(Sewing.FABRIC_COLORS.get(), new FabricColors(0xAA3322, 0x2233AA));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(Quilts.spread(level, helper.absolutePos(head), Sewing.STRIPED_QUILT.get(), quilt, player),
                "a quilt spreads over a bed, clicked on either half");
        helper.assertTrue(quilt.isEmpty(), "using the quilt up");
        BlockState over = helper.getBlockState(foot.above());
        helper.assertTrue(over.is(Sewing.STRIPED_QUILT.get()) && over.getValue(QuiltBlock.PART) == QuiltBlock.Part.FOOT
                && over.getValue(QuiltBlock.FACING) == Direction.NORTH, "its foot over the bed's foot, got " + over);
        helper.assertTrue(helper.getBlockState(head.above()).getValue(QuiltBlock.PART) == QuiltBlock.Part.HEAD, "its head over the head");
        helper.assertTrue(FabricBlockEntity.colorsAt(level, helper.absolutePos(head.above())).trim() == 0x2233AA, "in its colours");
        helper.assertTrue(Quilts.isQuilted(level, helper.absolutePos(foot)), "the bed is quilted");
        helper.assertFalse(Quilts.spread(level, helper.absolutePos(foot), Sewing.STAR_QUILT.get(), new ItemStack(Sewing.STAR_QUILT_ITEM.get()), player),
                "one quilt to a bed");

        ItemStack back = Quilts.takeOff(level, helper.absolutePos(foot));
        helper.assertTrue(back.is(Sewing.STRIPED_QUILT_ITEM.get()) && FabricColors.of(back).main() == 0xAA3322, "it folds back up, got " + back);
        helper.assertBlockNotPresent(Sewing.STRIPED_QUILT.get(), foot.above());
        helper.assertBlockNotPresent(Sewing.STRIPED_QUILT.get(), head.above());
        helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(foot)).inflate(3)).isEmpty(),
                "nothing drops when it's folded up");

        // Breaking the bed drops the quilt, once.
        Quilts.spread(level, helper.absolutePos(foot), Sewing.STRIPED_QUILT.get(), back, null);
        helper.destroyBlock(foot);
        helper.assertBlockNotPresent(Sewing.STRIPED_QUILT.get(), foot.above());
        helper.assertBlockNotPresent(Sewing.STRIPED_QUILT.get(), head.above());
        long quilts = level.getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(foot)).inflate(3)).stream()
                .filter(item -> item.getItem().is(Sewing.QUILTS)).mapToInt(item -> item.getItem().getCount()).sum();
        helper.assertTrue(quilts == 1, "one quilt drops with the bed, got " + quilts);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wakingUnderAQuiltKeepsYouWarm(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Quilts.warmUp(player);
        var warmth = player.getEffect(Knitting.WARMTH);
        helper.assertTrue(warmth != null && warmth.getAmplifier() == 1, "Warmth II after a night under a quilt");
        helper.assertTrue(ColdWeather.warmth(player) >= 4, "worth two warm pieces of clothing, got " + ColdWeather.warmth(player));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void curtainsDrawTogetherAndKeepOutTheLight(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockState curtain = Sewing.CURTAIN.get().defaultBlockState().setValue(CurtainBlock.FACING, Direction.NORTH);
        BlockPos[] panels = {new BlockPos(1, 2, 2), new BlockPos(2, 2, 2), new BlockPos(1, 1, 2), new BlockPos(2, 1, 2)};
        for (BlockPos panel : panels) {
            helper.setBlock(panel, curtain);
        }
        helper.assertTrue(helper.getBlockState(new BlockPos(1, 2, 2)).getValue(CurtainBlock.SHAPE) == CurtainBlock.Shape.TOP
                && helper.getBlockState(new BlockPos(1, 1, 2)).getValue(CurtainBlock.SHAPE) == CurtainBlock.Shape.BOTTOM,
                "a curtain two high hangs from a rod at the top");
        helper.assertTrue(curtain.getLightBlock(level, helper.absolutePos(panels[0])) == 15, "closed curtains keep out the light");
        int drawn = CurtainBlock.draw(level, helper.absolutePos(panels[3]), true, null);
        helper.assertTrue(drawn == 4, "all four panels draw open together, drew " + drawn);
        for (BlockPos panel : panels) {
            helper.assertBlockProperty(panel, CurtainBlock.OPEN, true);
        }
        helper.assertTrue(helper.getBlockState(panels[0]).getLightBlock(level, helper.absolutePos(panels[0])) == 0, "open ones let it in");

        // Drawn shut by hand, a redstone signal opens them again, like a door; a curtain facing the other way isn't part of the set.
        CurtainBlock.draw(level, helper.absolutePos(panels[0]), false, null);
        for (BlockPos panel : panels) {
            helper.assertBlockProperty(panel, CurtainBlock.OPEN, false);
        }
        helper.setBlock(new BlockPos(3, 1, 2), curtain.setValue(CurtainBlock.FACING, Direction.SOUTH));
        helper.setBlock(new BlockPos(2, 1, 1), Blocks.REDSTONE_BLOCK);
        for (BlockPos panel : panels) {
            helper.assertBlockProperty(panel, CurtainBlock.OPEN, true);
        }
        helper.assertBlockProperty(new BlockPos(3, 1, 2), CurtainBlock.OPEN, false);
        helper.setBlock(new BlockPos(2, 1, 1), Blocks.AIR);
        helper.assertBlockProperty(panels[0], CurtainBlock.OPEN, false);
        helper.assertTrue(CurtainBlock.group(level, helper.absolutePos(panels[3])).size() == 4, "the other way round is another curtain");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rugsJoinIntoOneBigRug(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos left = new BlockPos(1, 1, 2);
        BlockPos right = new BlockPos(2, 1, 2);
        helper.setBlock(left.below(), Blocks.STONE);
        helper.setBlock(right.below(), Blocks.STONE);
        helper.setBlock(left, Sewing.RUG.get());
        helper.setBlock(right, net.minecraft.world.level.block.Block.updateFromNeighbourShapes(Sewing.RUG.get().defaultBlockState(), level,
                helper.absolutePos(right)));
        helper.assertBlockProperty(left, RugBlock.EAST, true);
        helper.assertBlockProperty(right, RugBlock.WEST, true);
        helper.assertBlockProperty(left, RugBlock.WEST, false);
        helper.assertTrue(helper.getBlockState(left).is(BlockTags.DAMPENS_VIBRATIONS), "rugs muffle footsteps");
        helper.setBlock(left.below(), Blocks.AIR);
        helper.assertBlockNotPresent(Sewing.RUG.get(), left);
        helper.assertBlockProperty(right, RugBlock.WEST, false);
        helper.succeed();
    }

    private static SewingMenu openTable(GameTestHelper helper, Player player) {
        helper.setBlock(TABLE, Sewing.SEWING_TABLE.get());
        return new SewingMenu(0, player.getInventory(), ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(TABLE)));
    }

    /** The index of the pattern that makes {@code result}'s item. */
    private static int pattern(GameTestHelper helper, SewingMenu menu, ItemStack result) {
        for (int i = 0; i < menu.getRecipes().size(); i++) {
            if (menu.getRecipes().get(i).value().result().is(result.getItem())) {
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

    private static void placeBed(GameTestHelper helper, BlockPos foot, BlockPos head) {
        helper.setBlock(foot.below(), Blocks.STONE);
        helper.setBlock(head.below(), Blocks.STONE);
        BlockState bed = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.NORTH);
        helper.setBlock(foot, bed.setValue(BedBlock.PART, BedPart.FOOT));
        helper.setBlock(head, bed.setValue(BedBlock.PART, BedPart.HEAD));
    }
}
