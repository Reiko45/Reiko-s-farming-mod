package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bees.ApiaryBlock;
import io.github.reiko45.reikosfarming.bees.Bees;
import io.github.reiko45.reikosfarming.bees.Pollination;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.PoiTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the Apiary and pollination.
 *
 * <p>Bees and hives with bees make crops within {@code pollinationRadius} grow faster, and game
 * tests run side by side, so every test here sets up, checks and takes its bees and hives away
 * again in one go. That way they never speed up another test's crops.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BeeTests {
    private static final CropBlock WHEAT = (CropBlock) Blocks.WHEAT;
    private static final BlockPos CROP = new BlockPos(1, 1, 1);
    private static final BlockPos HIVE = new BlockPos(3, 1, 3);
    private static final int TRIES = 200;

    private BeeTests() {
    }

    // --- Pollination

    @GameTest(template = "empty")
    public static void cropsNearAHiveWithBeesGrowFaster(GameTestHelper helper) {
        plantWheat(helper);
        helper.setBlock(HIVE, Blocks.BEEHIVE);
        hive(helper, HIVE).storeBee(BeehiveBlockEntity.Occupant.create(0));

        int grew = growRolls(helper);
        helper.setBlock(HIVE, Blocks.AIR);

        assertBoosted(helper, grew, "with bees in a hive nearby");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void flyingBeesPollinateWithoutAHive(GameTestHelper helper) {
        plantWheat(helper);
        Bee bee = helper.spawn(EntityType.BEE, HIVE);

        int grew = growRolls(helper);
        bee.discard();

        assertBoosted(helper, grew, "with a bee flying nearby");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void emptyHivesDoNotPollinate(GameTestHelper helper) {
        plantWheat(helper);
        helper.setBlock(HIVE, Blocks.BEEHIVE);

        int grew = growRolls(helper);
        helper.setBlock(HIVE, Blocks.AIR);

        helper.assertTrue(grew == 0, "an empty hive should not help crops grow, got " + grew + "/" + TRIES);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void beesOutFlyingStillCountForTheirHive(GameTestHelper helper) {
        helper.setBlock(HIVE, Bees.APIARY.get());
        BlockPos hive = helper.absolutePos(HIVE);
        helper.assertFalse(Pollination.hasBees(helper.getLevel(), hive), "a new Apiary has no bees");

        // The hive is empty, but a bee that lives there is out collecting nectar.
        Bee bee = helper.spawn(EntityType.BEE, new BlockPos(0, 1, 0));
        bee.setHivePos(hive);
        boolean counted = Pollination.hasBees(helper.getLevel(), hive);
        int out = ApiaryBlock.beesOut(helper.getLevel(), hive);
        bee.discard();
        helper.setBlock(HIVE, Blocks.AIR);

        helper.assertTrue(counted && out == 1, "a bee out flying should still count as living in its hive");
        helper.succeed();
    }

    // --- Apiary

    @GameTest(template = "empty")
    public static void apiaryIsABeehiveToBees(GameTestHelper helper) {
        helper.setBlock(HIVE, Bees.APIARY.get());
        BlockPos pos = helper.absolutePos(HIVE);
        BlockState state = helper.getBlockState(HIVE);

        helper.assertTrue(state.is(BlockTags.BEEHIVES), "bees only fly home to blocks in #minecraft:beehives");
        boolean found = helper.getLevel().getPoiManager()
                .getInRange(type -> type.is(PoiTypeTags.BEE_HOME), pos, 2, PoiManager.Occupancy.ANY)
                .anyMatch(poi -> poi.getPos().equals(pos));
        helper.assertTrue(found, "bees looking for a home should find the Apiary");

        // A bee goes in like it goes into a beehive.
        Bee bee = helper.spawn(EntityType.BEE, new BlockPos(0, 1, 0));
        BeehiveBlockEntity hive = hive(helper, HIVE);
        hive.addOccupant(bee);
        int inside = hive.getOccupantCount();
        helper.setBlock(HIVE, Blocks.AIR);

        helper.assertTrue(inside == 1 && bee.isRemoved(), "the bee should be inside the Apiary");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aWildBeeMovesInWhenFlowersGrowNearby(GameTestHelper helper) {
        helper.setBlock(HIVE, Bees.APIARY.get());
        BlockPos pos = helper.absolutePos(HIVE);
        BeehiveBlockEntity hive = hive(helper, HIVE);

        boolean withoutFlowers = ApiaryBlock.tryAttractBee(helper.getLevel(), pos, hive, 1.0);
        helper.setBlock(new BlockPos(0, 1, 0), Blocks.DANDELION);
        boolean withFlowers = ApiaryBlock.tryAttractBee(helper.getLevel(), pos, hive, 1.0);
        int afterFirst = hive.getOccupantCount();
        boolean again = ApiaryBlock.tryAttractBee(helper.getLevel(), pos, hive, 1.0);
        helper.setBlock(HIVE, Blocks.AIR);

        helper.assertFalse(withoutFlowers, "no bee should move in without flowers nearby");
        helper.assertTrue(withFlowers && afterFirst == 1, "a bee should move in once a flower grows nearby");
        helper.assertFalse(again, "only one wild bee moves in; it raises its own after that");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void takingHoneyFromAnApiaryKeepsTheBeesCalm(GameTestHelper helper) {
        helper.setBlock(HIVE, Bees.APIARY.get().defaultBlockState().setValue(BeehiveBlock.HONEY_LEVEL, BeehiveBlock.MAX_HONEY_LEVELS));
        hive(helper, HIVE).storeBee(BeehiveBlockEntity.Occupant.create(0));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        ItemStack shears = new ItemStack(Items.SHEARS);
        ItemInteractionResult sheared = use(helper, player, shears);
        int honeyAfterShears = honey(helper);
        int beesAfterShears = hive(helper, HIVE).getOccupantCount();

        helper.setBlock(HIVE, helper.getBlockState(HIVE).setValue(BeehiveBlock.HONEY_LEVEL, BeehiveBlock.MAX_HONEY_LEVELS));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        use(helper, player, player.getMainHandItem());
        ItemStack bottled = player.getMainHandItem();
        int beesAfterBottle = hive(helper, HIVE).getOccupantCount();
        helper.setBlock(HIVE, Blocks.AIR);

        helper.assertTrue(sheared.consumesAction() && honeyAfterShears == 0, "shears should take the honeycomb and empty the Apiary");
        helper.assertItemEntityCountIs(Items.HONEYCOMB, HIVE, 2.0, 3);
        helper.assertTrue(beesAfterShears == 1, "the bees should stay inside, calm, without a campfire");
        helper.assertTrue(bottled.is(Items.HONEY_BOTTLE), "a glass bottle should fill with honey, got " + bottled);
        helper.assertTrue(beesAfterBottle == 1, "bottling honey should not drive the bees out either");
        helper.succeed();
    }

    // --- Helpers

    private static void plantWheat(GameTestHelper helper) {
        helper.setBlock(CROP.below(), Blocks.FARMLAND);
        helper.setBlock(CROP, WHEAT.getStateForAge(0));
    }

    /** Asks the crop 200 times whether it grows, with its own roll failing, so only boosts make it grow. */
    private static int growRolls(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(CROP);
        BlockState state = helper.getLevel().getBlockState(pos);
        int grew = 0;
        for (int i = 0; i < TRIES; i++) {
            if (CommonHooks.canCropGrow(helper.getLevel(), pos, state, false)) {
                grew++;
            }
        }
        return grew;
    }

    private static void assertBoosted(GameTestHelper helper, int grew, String when) {
        double chance = Config.POLLINATION_GROWTH_CHANCE.get();
        if (chance <= 0) {
            helper.assertTrue(grew == 0, "pollination is off in the config, so nothing should grow, got " + grew);
        } else if (chance < 1) {
            helper.assertTrue(grew > 0 && grew < TRIES, when + ", some extra rolls should succeed, got " + grew + "/" + TRIES);
        }
    }

    private static BeehiveBlockEntity hive(GameTestHelper helper, BlockPos pos) {
        return (BeehiveBlockEntity) helper.getBlockEntity(pos);
    }

    private static int honey(GameTestHelper helper) {
        return helper.getBlockState(HIVE).getValue(BeehiveBlock.HONEY_LEVEL);
    }

    private static ItemInteractionResult use(GameTestHelper helper, Player player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos pos = helper.absolutePos(HIVE);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
        return helper.getBlockState(HIVE).useItemOn(stack, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
    }
}
