package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.maple.MapleTapping;
import io.github.reiko45.reikosfarming.maple.SapBoilerBlock;
import io.github.reiko45.reikosfarming.maple.SapBoilerBlockEntity;
import io.github.reiko45.reikosfarming.maple.TreeTapBlock;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for Tree Taps, the Sap Boiler, and the syrup and sugar they make. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MapleTests {
    /** A small oak: three logs up from here, with leaves round the top. */
    private static final BlockPos TRUNK = new BlockPos(2, 1, 2);
    /** The tap, on the north side of the middle log. */
    private static final BlockPos TAP = new BlockPos(2, 2, 1);
    /** The boiler, on a campfire at the floor. */
    private static final BlockPos BOILER = new BlockPos(2, 2, 2);
    private static final BlockPos FIRE = BOILER.below();

    private MapleTests() {
    }

    @GameTest(template = "empty")
    public static void tapFillsABucketWithSapFromALivingTree(GameTestHelper helper) {
        growTree(helper, Blocks.OAK_LOG, false);
        placeTap(helper);
        var level = helper.getLevel();
        TreeTapBlock.Tree tree = TreeTapBlock.treeAt(level, helper.absolutePos(TRUNK.above()));
        helper.assertTrue(tree.alive() && !tree.maple(), "an oak with its own leaves should be a living tree, not a maple: " + tree);
        float expected = (float) Math.min(1.0, Config.SAP_FLOW_CHANCE.get() * (TreeTapBlock.isCold(level, helper.absolutePos(TAP)) ? 2 : 1));
        float chance = TreeTapBlock.flowChance(level, helper.absolutePos(TAP), helper.getBlockState(TAP));
        helper.assertTrue(chance > 0 && Math.abs(chance - expected) < 1.0E-6F, "sap should run at the configured chance, got " + chance);

        // Nothing runs until a bucket hangs there.
        helper.assertFalse(helper.getBlockState(TAP).isRandomlyTicking(), "a tap without a bucket shouldn't tick");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        helper.useBlock(TAP, player);
        helper.assertBlockProperty(TAP, TreeTapBlock.BUCKET, true);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the bucket should be hung on the tap");

        fill(helper);
        helper.assertBlockProperty(TAP, TreeTapBlock.SAP, TreeTapBlock.MAX_SAP);
        helper.assertFalse(helper.getBlockState(TAP).isRandomlyTicking(), "a full bucket should stop filling");

        // Another empty bucket takes the sap and leaves the hung one to fill again.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        helper.useBlock(TAP, player);
        helper.assertTrue(player.getMainHandItem().is(MapleTapping.SAP_BUCKET.get()), "the player's bucket should fill with sap");
        helper.assertBlockProperty(TAP, TreeTapBlock.BUCKET, true);
        helper.assertBlockProperty(TAP, TreeTapBlock.SAP, 0);

        // An empty hand takes the full bucket down.
        fill(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(TAP, player);
        helper.assertTrue(player.getInventory().countItem(MapleTapping.SAP_BUCKET.get()) == 1, "the player should take the full bucket");
        helper.assertBlockProperty(TAP, TreeTapBlock.BUCKET, false);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void noSapRunsWithoutALivingTree(GameTestHelper helper) {
        // Leaves a player placed don't make a tree.
        growTree(helper, Blocks.OAK_LOG, true);
        placeTap(helper);
        helper.setBlock(TAP, helper.getBlockState(TAP).setValue(TreeTapBlock.BUCKET, true));
        var level = helper.getLevel();
        helper.assertFalse(TreeTapBlock.treeAt(level, helper.absolutePos(TRUNK.above())).alive(), "placed leaves shouldn't count");
        helper.assertTrue(TreeTapBlock.flowChance(level, helper.absolutePos(TAP), helper.getBlockState(TAP)) == 0.0F, "no sap should run");
        RandomSource random = RandomSource.create(7);
        for (int i = 0; i < 50; i++) {
            helper.getBlockState(TAP).randomTick(level, helper.absolutePos(TAP), random);
        }
        helper.assertBlockProperty(TAP, TreeTapBlock.SAP, 0);

        // Nor does a bare log wall.
        for (BlockPos leaf : leaves()) {
            helper.setBlock(leaf, Blocks.AIR);
        }
        helper.assertFalse(TreeTapBlock.treeAt(level, helper.absolutePos(TRUNK.above())).alive(), "logs with no leaves aren't alive");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tapGoesOnTappableLogsAndFallsOffWithThem(GameTestHelper helper) {
        BlockPos log = TRUNK.above();
        BlockState tap = MapleTapping.TREE_TAP.get().defaultBlockState().setValue(TreeTapBlock.FACING, Direction.NORTH);
        var level = helper.getLevel();
        helper.setBlock(log, Blocks.STONE);
        helper.assertFalse(tap.canSurvive(level, helper.absolutePos(TAP)), "a tap can't go in stone");
        helper.setBlock(log, Blocks.JUNGLE_LOG);
        helper.assertFalse(tap.canSurvive(level, helper.absolutePos(TAP)), "jungle trees aren't tapped");
        for (Block wood : List.of(Blocks.OAK_LOG, Blocks.BIRCH_LOG, Blocks.DARK_OAK_LOG, Blocks.SPRUCE_LOG)) {
            helper.setBlock(log, wood);
            helper.assertTrue(tap.canSurvive(level, helper.absolutePos(TAP)), "a tap should go in " + BuiltInRegistries.BLOCK.getKey(wood));
        }

        // Full, it drops itself and the Bucket of Sap when the log goes.
        helper.setBlock(TAP, tap.setValue(TreeTapBlock.BUCKET, true).setValue(TreeTapBlock.SAP, TreeTapBlock.MAX_SAP));
        helper.setBlock(log, Blocks.AIR);
        helper.assertBlockNotPresent(MapleTapping.TREE_TAP.get(), TAP);
        helper.assertItemEntityPresent(MapleTapping.TREE_TAP_ITEM.get(), TAP, 2.0);
        helper.assertItemEntityPresent(MapleTapping.SAP_BUCKET.get(), TAP, 2.0);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void mapleTreesRunFaster(GameTestHelper helper) {
        Block mapleLog = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.TREES, "pammaple"));
        if (!HarvestCraftCompat.isLoaded(HarvestCraftCompat.TREES) || mapleLog == Blocks.AIR) {
            // Without HarvestCraft 2 Trees (or another mod's maples) nothing marks a tree as a maple.
            growTree(helper, Blocks.SPRUCE_LOG, false);
            helper.assertFalse(TreeTapBlock.treeAt(helper.getLevel(), helper.absolutePos(TRUNK.above())).maple(), "a spruce isn't a maple");
            helper.succeed();
            return;
        }
        // HarvestCraft's maple: a spruce trunk with its maple syrup log in it.
        growTree(helper, Blocks.SPRUCE_LOG, false);
        placeTap(helper);
        var level = helper.getLevel();
        float plain = TreeTapBlock.flowChance(level, helper.absolutePos(TAP), helper.getBlockState(TAP));
        helper.setBlock(TRUNK, mapleLog);
        TreeTapBlock.Tree tree = TreeTapBlock.treeAt(level, helper.absolutePos(TRUNK.above()));
        helper.assertTrue(tree.alive() && tree.maple(), "a trunk with HarvestCraft's maple syrup log should be a maple: " + tree);
        float maple = TreeTapBlock.flowChance(level, helper.absolutePos(TAP), helper.getBlockState(TAP));
        helper.assertTrue(Math.abs(maple - Math.min(1.0F, plain * 2)) < 1.0E-6F, "maple sap should run twice as fast: " + plain + " -> " + maple);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersHangBucketsOnTapsAndTakeTheSap(GameTestHelper helper) {
        growTree(helper, Blocks.BIRCH_LOG, false);
        placeTap(helper);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(TAP), Direction.UP);
        helper.assertTrue(handler != null, "hoppers should reach the tap");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.DIRT), false).getCount() == 1, "dirt shouldn't go on a tap");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.BUCKET, 3), false).getCount() == 2, "one bucket should be hung");
        helper.assertBlockProperty(TAP, TreeTapBlock.BUCKET, true);
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.BUCKET), false).getCount() == 1, "only one bucket hangs at a time");
        helper.assertTrue(handler.extractItem(0, 1, false).isEmpty(), "a bucket that isn't full stays");

        helper.setBlock(TAP, helper.getBlockState(TAP).setValue(TreeTapBlock.SAP, TreeTapBlock.MAX_SAP));
        helper.assertTrue(handler.extractItem(0, 1, true).is(MapleTapping.SAP_BUCKET.get()), "a hopper should see the full bucket");
        helper.assertBlockProperty(TAP, TreeTapBlock.BUCKET, true);
        helper.assertTrue(handler.extractItem(0, 1, false).is(MapleTapping.SAP_BUCKET.get()), "a hopper should take the full bucket");
        helper.assertBlockProperty(TAP, TreeTapBlock.BUCKET, false);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void boilerBoilsSapIntoSyrupOverAFire(GameTestHelper helper) {
        SapBoilerBlockEntity boiler = placeBoiler(helper, true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MapleTapping.SAP_BUCKET.get()));
        helper.useBlock(BOILER, player);
        helper.assertTrue(boiler.getSap() == 1, "the sap should be poured in");
        helper.assertTrue(player.getMainHandItem().is(Items.BUCKET), "the player should get the bucket back");
        helper.assertBlockProperty(BOILER, SapBoilerBlock.LOOK, SapBoilerBlock.Look.SAP);

        int time = Config.SAP_BOIL_TIME.get();
        helper.assertTrue(boiler.boil(time - 1) == SapBoilerBlockEntity.Boil.BOILING, "it should still be boiling");
        helper.assertTrue(boiler.getOutput().isEmpty(), "no syrup yet");
        helper.assertBlockProperty(BOILER, SapBoilerBlock.BOILING, true);
        helper.assertTrue(boiler.boil(1) == SapBoilerBlockEntity.Boil.SYRUP, "the bucket should boil down");
        helper.assertTrue(boiler.getOutput().is(MapleTapping.syrup()) && boiler.getOutput().getCount() == 1,
                "one bucket should make one syrup, got " + boiler.getOutput());
        helper.assertTrue(boiler.getSap() == 0, "the sap should be used up");
        helper.assertBlockProperty(BOILER, SapBoilerBlock.LOOK, SapBoilerBlock.Look.SYRUP);

        // An empty hand takes the syrup.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(BOILER, player);
        helper.assertTrue(player.getInventory().countItem(MapleTapping.syrup()) == 1, "the player should take the syrup");

        // No fire, no boiling; the pan holds only so much.
        helper.setBlock(FIRE, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        helper.assertTrue(boiler.addSap(), "sap should go in");
        helper.assertTrue(boiler.boil(time) == SapBoilerBlockEntity.Boil.COLD, "an unlit campfire shouldn't boil it");
        for (int i = 1; i < SapBoilerBlockEntity.capacity(); i++) {
            boiler.addSap();
        }
        helper.assertFalse(boiler.addSap(), "a full pan should take no more sap");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void syrupBoilsOnIntoMapleSugar(GameTestHelper helper) {
        SapBoilerBlockEntity boiler = placeBoiler(helper, true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MapleTapping.syrup(), 2));
        helper.useBlock(BOILER, player);
        helper.assertTrue(boiler.getSyrupIn().getCount() == 2 && player.getMainHandItem().isEmpty(), "the syrup should go in");
        // This mod's syrup goes in too, even when the boiler makes HarvestCraft's.
        helper.assertTrue(SapBoilerBlockEntity.isSyrup(new ItemStack(MapleTapping.MAPLE_SYRUP.get())), "our syrup should sugar off too");

        int time = Config.SYRUP_SUGAR_TIME.get();
        helper.assertTrue(boiler.boil(time) == SapBoilerBlockEntity.Boil.SUGAR, "the syrup should boil into sugar");
        helper.assertTrue(boiler.getOutput().is(MapleTapping.MAPLE_SUGAR.get()) && boiler.getOutput().getCount() == 2,
                "a syrup should make two sugar, got " + boiler.getOutput());
        helper.assertBlockProperty(BOILER, SapBoilerBlock.LOOK, SapBoilerBlock.Look.SYRUP);

        // Sap comes first; its syrup has to be taken out before the rest turns to sugar.
        boiler.takeOutput();
        boiler.addSap();
        helper.assertTrue(boiler.boil(Config.SAP_BOIL_TIME.get()) == SapBoilerBlockEntity.Boil.SYRUP, "sap boils before syrup sugars");
        helper.assertTrue(boiler.boil(time) == SapBoilerBlockEntity.Boil.FULL, "sugar can't go in with the syrup waiting");
        boiler.takeOutput();
        helper.assertTrue(boiler.boil(time) == SapBoilerBlockEntity.Boil.SUGAR, "then the last syrup turns to sugar");
        helper.assertBlockProperty(BOILER, SapBoilerBlock.LOOK, SapBoilerBlock.Look.SUGAR);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersPourSapIntoTheBoiler(GameTestHelper helper) {
        SapBoilerBlockEntity boiler = placeBoiler(helper, true);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(BOILER), Direction.UP);
        helper.assertTrue(handler != null, "hoppers should reach the boiler");
        helper.assertTrue(handler.insertItem(SapBoilerBlockEntity.SYRUP_IN, new ItemStack(MapleTapping.SAP_BUCKET.get()), false).isEmpty(),
                "a Bucket of Sap should pour in");
        helper.assertTrue(boiler.getSap() == 1, "the sap should be in the pan");
        helper.assertTrue(handler.insertItem(SapBoilerBlockEntity.SYRUP_IN, new ItemStack(Items.DIRT), false).getCount() == 1, "dirt shouldn't");
        helper.assertTrue(handler.extractItem(SapBoilerBlockEntity.SYRUP_IN, 64, false).isEmpty(), "nothing comes out of the input");
        ItemStack bucket = handler.extractItem(SapBoilerBlockEntity.BUCKETS, 64, false);
        helper.assertTrue(bucket.is(Items.BUCKET) && bucket.getCount() == 1, "the empty bucket should come out, got " + bucket);

        boiler.boil(Config.SAP_BOIL_TIME.get());
        ItemStack syrup = handler.extractItem(SapBoilerBlockEntity.OUTPUT, 64, false);
        helper.assertTrue(syrup.is(MapleTapping.syrup()) && syrup.getCount() == 1, "the syrup should come out, got " + syrup);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void syrupAndSugarGoInHarvestCraftRecipes(GameTestHelper helper) {
        var level = helper.getLevel();
        Item syrup = MapleTapping.syrup();
        boolean trees = HarvestCraftCompat.isLoaded(HarvestCraftCompat.TREES);
        helper.assertTrue(trees != (syrup == MapleTapping.MAPLE_SYRUP.get()),
                "the boiler should make HarvestCraft's syrup only with HarvestCraft 2 Trees, makes " + BuiltInRegistries.ITEM.getKey(syrup));
        helper.assertTrue(new ItemStack(MapleTapping.MAPLE_SYRUP.get()).is(ModTags.Items.crop("maple")), "our syrup should be in c:crops/maple");
        helper.assertTrue(new ItemStack(syrup).is(MapleTapping.MAPLE_SYRUPS), "either syrup should count as maple syrup");
        helper.assertTrue(new ItemStack(MapleTapping.MAPLE_SUGAR.get()).is(ModTags.Items.SUGAR), "Maple Sugar should be in c:sugar");

        // Syrup on snow sets into taffy, and Maple Sugar crafts into sugar.
        var taffy = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,
                CraftingInput.of(2, 1, List.of(new ItemStack(syrup), new ItemStack(Items.SNOWBALL))), level);
        helper.assertTrue(taffy.isPresent() && taffy.get().value().getResultItem(level.registryAccess()).is(MapleTapping.MAPLE_TAFFY.get()),
                "syrup and a snowball should make Maple Taffy");
        var sugar = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,
                CraftingInput.of(1, 1, List.of(new ItemStack(MapleTapping.MAPLE_SUGAR.get()))), level);
        helper.assertTrue(sugar.isPresent() && sugar.get().value().getResultItem(level.registryAccess()).is(Items.SUGAR),
                "Maple Sugar should craft into sugar");
        helper.succeed();
    }

    // --- Helpers

    /** Leaves round the top of the trunk: on top, and on all four sides of the top log. */
    private static List<BlockPos> leaves() {
        BlockPos top = TRUNK.above(2);
        return List.of(top.above(), top.north(), top.south(), top.east(), top.west());
    }

    /** A three-log tree of {@code log}, with natural leaves, or ones a player placed if {@code placedLeaves}. */
    private static void growTree(GameTestHelper helper, Block log, boolean placedLeaves) {
        for (int y = 0; y < 3; y++) {
            helper.setBlock(TRUNK.above(y), log);
        }
        BlockState leaf = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE, 1).setValue(LeavesBlock.PERSISTENT, placedLeaves);
        for (BlockPos at : leaves()) {
            helper.setBlock(at, leaf);
        }
    }

    private static void placeTap(GameTestHelper helper) {
        helper.setBlock(TAP, MapleTapping.TREE_TAP.get().defaultBlockState().setValue(TreeTapBlock.FACING, Direction.NORTH));
    }

    /** Random ticks until the bucket is full (each has a good chance on a living tree). */
    private static void fill(GameTestHelper helper) {
        RandomSource random = RandomSource.create(42);
        for (int i = 0; i < 500 && helper.getBlockState(TAP).getValue(TreeTapBlock.SAP) < TreeTapBlock.MAX_SAP; i++) {
            helper.getBlockState(TAP).randomTick(helper.getLevel(), helper.absolutePos(TAP), random);
        }
        helper.assertBlockProperty(TAP, TreeTapBlock.SAP, TreeTapBlock.MAX_SAP);
    }

    private static SapBoilerBlockEntity placeBoiler(GameTestHelper helper, boolean lit) {
        helper.setBlock(FIRE, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, lit));
        helper.setBlock(BOILER, MapleTapping.SAP_BOILER.get());
        return helper.getBlockEntity(BOILER);
    }
}
