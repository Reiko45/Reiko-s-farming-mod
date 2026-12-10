package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.livestock.FeedingTroughBlock;
import io.github.reiko45.reikosfarming.livestock.FeedingTroughBlockEntity;
import io.github.reiko45.reikosfarming.livestock.Livestock;
import io.github.reiko45.reikosfarming.livestock.SiloBlock;
import io.github.reiko45.reikosfarming.livestock.SiloBlockEntity;
import io.github.reiko45.reikosfarming.livestock.SiloColumn;
import io.github.reiko45.reikosfarming.livestock.SiloContents;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for the livestock barn: the Feeding Trough and the Silo.
 *
 * <p>Trough tests that check which animal gets fed call {@link FeedingTroughBlockEntity#feedOne}
 * with the test's own bounds and clean up in the same tick, so neither the trough's own timer nor
 * animals from neighbouring tests get in the way.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LivestockTests {
    private static final BlockPos TROUGH = new BlockPos(2, 1, 2);
    private static final BlockPos SILO = new BlockPos(2, 1, 2);

    private LivestockTests() {
    }

    // --- Feeding Trough

    @GameTest(template = "empty")
    public static void troughBreedsReadyAnimalsInPairs(GameTestHelper helper) {
        FeedingTroughBlockEntity trough = placeTrough(helper, 10);
        Cow first = helper.spawn(EntityType.COW, new BlockPos(1, 1, 1));
        Cow second = helper.spawn(EntityType.COW, new BlockPos(3, 1, 3));

        Animal fedFirst = trough.feedOne(helper.getLevel(), helper.getBounds());
        Animal fedSecond = trough.feedOne(helper.getLevel(), helper.getBounds());

        helper.assertTrue(fedFirst != null && fedSecond != null && fedFirst != fedSecond, "both cows should be fed, one each time");
        helper.assertTrue(first.isInLove() && second.isInLove(), "both cows should be in love, ready to breed");
        helper.assertTrue(trough.feed() == 8, "two feed should be used, " + trough.feed() + " left");
        helper.assertTrue(trough.feedOne(helper.getLevel(), helper.getBounds()) == null, "cows already in love should not eat more");
        cleanUp(helper, trough);
    }

    @GameTest(template = "empty")
    public static void troughLeavesALoneAnimalAlone(GameTestHelper helper) {
        FeedingTroughBlockEntity trough = placeTrough(helper, 10);
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(1, 1, 1));
        // A pig is no partner for a cow.
        helper.spawn(EntityType.PIG, new BlockPos(3, 1, 3));

        helper.assertTrue(trough.feedOne(helper.getLevel(), helper.getBounds()) == null,
                "an animal with nobody of its kind to breed with should not be fed");
        helper.assertFalse(cow.isInLove(), "the cow should not be in love");
        helper.assertTrue(trough.feed() == 10, "no feed should be used");
        cleanUp(helper, trough);
    }

    @GameTest(template = "empty")
    public static void troughFindsAPartnerForAnAnimalInLove(GameTestHelper helper) {
        FeedingTroughBlockEntity trough = placeTrough(helper, 10);
        Cow waiting = helper.spawn(EntityType.COW, new BlockPos(1, 1, 1));
        waiting.setInLove(null);
        Cow partner = helper.spawn(EntityType.COW, new BlockPos(3, 1, 3));

        helper.assertTrue(trough.feedOne(helper.getLevel(), helper.getBounds()) == partner,
                "the trough should feed the cow that can be a partner for the one in love");
        helper.assertTrue(partner.isInLove(), "the partner should be in love too");
        cleanUp(helper, trough);
    }

    @GameTest(template = "empty")
    public static void troughSkipsAnimalsWaitingToBreedAgain(GameTestHelper helper) {
        FeedingTroughBlockEntity trough = placeTrough(helper, 10);
        Cow tired = helper.spawn(EntityType.COW, new BlockPos(1, 1, 1));
        tired.setAge(6000);
        Cow other = helper.spawn(EntityType.COW, new BlockPos(3, 1, 3));
        other.setAge(6000);

        helper.assertTrue(trough.feedOne(helper.getLevel(), helper.getBounds()) == null,
                "cows that bred a moment ago should be left to wait, to save feed");
        helper.assertTrue(tired.getAge() == 6000 && trough.feed() == 10, "nothing should change");
        cleanUp(helper, trough);
    }

    @GameTest(template = "empty")
    public static void troughGrowsUpBabies(GameTestHelper helper) {
        FeedingTroughBlockEntity trough = placeTrough(helper, 10);
        Chicken chick = helper.spawn(EntityType.CHICKEN, new BlockPos(1, 1, 1));
        chick.setAge(AgeableMob.BABY_START_AGE);

        helper.assertTrue(trough.feedOne(helper.getLevel(), helper.getBounds()) == chick, "the chick should be fed");
        helper.assertTrue(chick.getAge() > AgeableMob.BABY_START_AGE, "the chick should grow up faster, age is " + chick.getAge());
        helper.assertTrue(trough.feed() == 9, "one feed should be used");
        cleanUp(helper, trough);
    }

    @GameTest(template = "empty")
    public static void troughStopsBreedingAtTheLimit(GameTestHelper helper) {
        FeedingTroughBlockEntity trough = placeTrough(helper, 10);
        int limit = Config.TROUGH_ANIMAL_LIMIT.get();
        List<Chicken> adults = new ArrayList<>();
        for (int i = 0; i < limit - 1; i++) {
            adults.add(helper.spawn(EntityType.CHICKEN, new BlockPos(1 + i % 3, 1, 1 + (i / 3) % 3)));
        }
        Chicken chick = helper.spawn(EntityType.CHICKEN, new BlockPos(3, 1, 3));
        chick.setAge(AgeableMob.BABY_START_AGE);

        // With the chick, there are as many chickens as the limit: no more breeding, but the chick still eats.
        helper.assertTrue(trough.feedOne(helper.getLevel(), helper.getBounds()) == chick,
                "at the limit, the trough should only feed the chick");
        helper.assertTrue(adults.stream().noneMatch(Animal::isInLove), "no grown chicken should be put in love at the limit");

        // One fewer, and the grown ones breed again.
        adults.getFirst().discard();
        Animal fed = trough.feedOne(helper.getLevel(), helper.getBounds());
        helper.assertTrue(fed != null && fed != chick && fed.isInLove(), "below the limit, a grown chicken should be bred first");
        cleanUp(helper, trough);
    }

    @GameTest(template = "empty")
    public static void troughFillsByHandAndFromHoppers(GameTestHelper helper) {
        FeedingTroughBlockEntity trough = placeTrough(helper, 0);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModRegistries.ANIMAL_FEED.get(), 40));

        helper.useBlock(TROUGH, player);
        helper.assertTrue(trough.feed() == 40 && player.getMainHandItem().isEmpty(), "the stack should go into the trough");
        helper.assertTrue(helper.getBlockState(TROUGH).getValue(FeedingTroughBlock.FEED) == 3,
                "40 of 64 should show the trough three quarters full");

        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(TROUGH), Direction.UP);
        helper.assertTrue(handler != null, "hoppers should be able to reach the trough");
        ItemStack rest = handler.insertItem(0, new ItemStack(ModRegistries.ANIMAL_FEED.get(), 40), false);
        helper.assertTrue(trough.feed() == FeedingTroughBlockEntity.CAPACITY && rest.getCount() == 16,
                "a hopper should fill it to the top and keep the rest, " + trough.feed() + " in and " + rest.getCount() + " left");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.WHEAT, 4), false).getCount() == 4, "only Animal Feed goes in");
        helper.assertTrue(handler.extractItem(0, 64, false).isEmpty(), "hoppers should not take the feed back out");
        helper.assertTrue(helper.getBlockState(TROUGH).getValue(FeedingTroughBlock.FEED) == FeedingTroughBlock.MAX_FEED_LEVEL,
                "a full trough should look full");
        cleanUp(helper, trough);
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void troughFeedsAnimalsByItself(GameTestHelper helper) {
        placeTrough(helper, 5);
        Cow first = helper.spawn(EntityType.COW, new BlockPos(1, 1, 1));
        Cow second = helper.spawn(EntityType.COW, new BlockPos(3, 1, 3));
        // Every two seconds it feeds one; after the second, both are in love.
        helper.succeedWhen(() -> {
            helper.assertTrue(first.isInLove() || first.getAge() > 0, "the first cow should be fed");
            helper.assertTrue(second.isInLove() || second.getAge() > 0, "the second cow should be fed");
        });
    }

    // --- Silo

    @GameTest(template = "empty")
    public static void siloTurnsCropsIntoFeed(GameTestHelper helper) {
        SiloBlockEntity silo = placeSilo(helper, SILO);
        IItemHandler handler = siloHandler(helper, SILO);
        helper.assertTrue(handler.insertItem(1, new ItemStack(Items.WHEAT, 10), false).isEmpty(), "the wheat should go in");
        helper.assertTrue(silo.crops() == 10 && silo.feed() == 0, "10 crops and no feed yet, got " + silo.contents());

        BlockPos pos = helper.absolutePos(SILO);
        int ticks = Config.SILO_FERMENT_TIME.get() * 3;
        for (int i = 0; i < ticks; i++) {
            SiloBlockEntity.serverTick(helper.getLevel(), pos, helper.getBlockState(SILO), silo);
        }
        helper.assertTrue(silo.crops() == 7 && silo.feed() == 3, "three crops should have turned into feed, got " + silo.contents());

        ItemStack feed = handler.extractItem(0, 64, false);
        helper.assertTrue(feed.is(ModRegistries.ANIMAL_FEED.get()) && feed.getCount() == 3, "the feed should come out, got " + feed);
        helper.assertTrue(handler.extractItem(1, 64, false).isEmpty(), "crops should not come back out");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void siloOnlyTakesCrops(GameTestHelper helper) {
        placeSilo(helper, SILO);
        IItemHandler handler = siloHandler(helper, SILO);
        helper.assertTrue(handler.insertItem(1, new ItemStack(Items.DIRT, 5), false).getCount() == 5, "dirt is no crop");
        helper.assertTrue(handler.insertItem(1, new ItemStack(Items.WHEAT_SEEDS, 5), false).getCount() == 5, "seeds are no crop");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.CARROT, 5), false).getCount() == 5,
                "the feed slot should not take crops");
        helper.assertTrue(handler.insertItem(1, new ItemStack(Items.CARROT, 5), false).isEmpty(), "carrots are a crop");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void stackedSiloBlocksWorkAsOneSilo(GameTestHelper helper) {
        SiloBlockEntity bottom = placeSilo(helper, SILO);
        SiloBlockEntity middle = placeSilo(helper, SILO.above());
        SiloBlockEntity top = placeSilo(helper, SILO.above(2));

        helper.assertTrue(helper.getBlockState(SILO).getValue(SiloBlock.BOTTOM) && !helper.getBlockState(SILO).getValue(SiloBlock.TOP),
                "the bottom block should have the footing and no roof");
        helper.assertTrue(!helper.getBlockState(SILO.above()).getValue(SiloBlock.BOTTOM)
                && !helper.getBlockState(SILO.above()).getValue(SiloBlock.TOP), "the middle block should have neither");
        helper.assertTrue(helper.getBlockState(SILO.above(2)).getValue(SiloBlock.TOP), "the top block should have the roof");

        // Crops put in at the top spread over all three blocks.
        IItemHandler topHandler = siloHandler(helper, SILO.above(2));
        helper.assertTrue(topHandler.insertItem(1, new ItemStack(Items.WHEAT, 30), false).isEmpty(), "the wheat should go in");
        helper.assertTrue(bottom.crops() == 10 && middle.crops() == 10 && top.crops() == 10,
                "each block should get a third, got " + bottom.crops() + ", " + middle.crops() + ", " + top.crops());
        SiloColumn column = SiloColumn.at(helper.getLevel(), helper.absolutePos(SILO.above()));
        helper.assertTrue(column.height() == 3 && column.capacity() == 3 * SiloBlockEntity.capacity(), "the silo should be three tall");

        // Feed from every block comes out at the bottom.
        bottom.setContents(bottom.crops(), 5);
        middle.setContents(middle.crops(), 20);
        helper.assertTrue(column.comparatorOutput() > 0, "a comparator should see the feed");
        ItemStack feed = siloHandler(helper, SILO).extractItem(0, 64, false);
        helper.assertTrue(feed.getCount() == 25 && bottom.feed() == 0 && middle.feed() == 0,
                "all 25 feed should come out of the bottom, got " + feed.getCount());

        // Taking the middle block away splits it into two silos, each with its own roof or footing.
        helper.setBlock(SILO.above(), Blocks.AIR);
        helper.assertTrue(helper.getBlockState(SILO).getValue(SiloBlock.TOP), "the bottom block should get a roof");
        helper.assertTrue(helper.getBlockState(SILO.above(2)).getValue(SiloBlock.BOTTOM), "the top block should get a footing");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void siloFillsByHandAndGivesFeed(GameTestHelper helper) {
        SiloBlockEntity silo = placeSilo(helper, SILO);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CARROT, 10));
        player.getInventory().setItem(20, new ItemStack(Items.CARROT, 30));
        player.getInventory().setItem(21, new ItemStack(Items.POTATO, 7));

        helper.useBlock(SILO, player);
        helper.assertTrue(silo.crops() == 10 && player.getMainHandItem().isEmpty(), "the carrots in hand should go in");
        // A quick second click puts in the other carrots, but not the potatoes.
        helper.useBlock(SILO, player);
        helper.assertTrue(silo.crops() == 40, "the second click should put in all the carrots, got " + silo.crops());
        helper.assertTrue(player.getInventory().getItem(21).getCount() == 7, "the potatoes should stay with the player");

        // Someone else clicking with an empty hand takes the feed.
        silo.setContents(silo.crops(), 70);
        Player farmer = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.useBlock(SILO, farmer);
        int taken = farmer.getInventory().countItem(ModRegistries.ANIMAL_FEED.get());
        helper.assertTrue(taken == 64 && silo.feed() == 6, "a stack of feed should come out, got " + taken);

        // Holding something else, like another silo block to stack on top, does what that item does.
        BlockPos pos = helper.absolutePos(SILO);
        var result = helper.getBlockState(SILO).useItemOn(new ItemStack(Livestock.SILO_ITEM.get()), helper.getLevel(), farmer,
                InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false));
        helper.assertTrue(result == ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION,
                "a silo block in hand should be placed, not used on the silo");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void siloKeepsItsContentsWhenBroken(GameTestHelper helper) {
        SiloBlockEntity silo = placeSilo(helper, SILO);
        silo.setContents(120, 33);
        BlockPos pos = helper.absolutePos(SILO);

        List<ItemStack> drops = Block.getDrops(helper.getBlockState(SILO), helper.getLevel(), pos, silo);
        helper.assertTrue(drops.size() == 1 && drops.getFirst().is(Livestock.SILO_ITEM.get()), "a silo should drop itself, got " + drops);
        ItemStack dropped = drops.getFirst();
        SiloContents kept = dropped.get(Livestock.SILO_CONTENTS.get());
        helper.assertTrue(kept != null && kept.crops() == 120 && kept.feed() == 33, "the dropped silo should keep its contents, got " + kept);

        helper.setBlock(SILO, Blocks.AIR);
        BlockPos floor = new BlockPos(1, 0, 1);
        helper.setBlock(floor, Blocks.STONE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, dropped);
        BlockPos absFloor = helper.absolutePos(floor);
        dropped.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absFloor).add(0, 0.5, 0), Direction.UP, absFloor, false)));

        BlockPos placed = floor.above();
        helper.assertBlockPresent(Livestock.SILO.get(), placed);
        SiloBlockEntity placedSilo = helper.getBlockEntity(placed);
        helper.assertTrue(placedSilo.crops() == 120 && placedSilo.feed() == 33, "the placed silo should hold the same, got "
                + placedSilo.contents());
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void siloFeedsATroughThroughAHopper(GameTestHelper helper) {
        // Silo on top of a hopper that points east into a trough.
        BlockPos hopper = new BlockPos(1, 1, 2);
        BlockPos silo = hopper.above();
        BlockPos trough = hopper.east();
        helper.setBlock(hopper, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
        placeSilo(helper, silo).setContents(0, 10);
        helper.setBlock(trough, Livestock.FEEDING_TROUGH.get());

        helper.succeedWhen(() -> {
            FeedingTroughBlockEntity troughEntity = helper.getBlockEntity(trough);
            helper.assertTrue(troughEntity.feed() >= 3, "feed should flow from the silo into the trough, has " + troughEntity.feed());
        });
    }

    // --- Helpers

    private static FeedingTroughBlockEntity placeTrough(GameTestHelper helper, int feed) {
        helper.setBlock(TROUGH, Livestock.FEEDING_TROUGH.get());
        FeedingTroughBlockEntity trough = helper.getBlockEntity(TROUGH);
        trough.setFeed(feed);
        return trough;
    }

    private static SiloBlockEntity placeSilo(GameTestHelper helper, BlockPos pos) {
        BlockPos abs = helper.absolutePos(pos);
        // Placed the way a player would, so the roof and footing match the blocks around it.
        helper.getLevel().setBlockAndUpdate(abs, Livestock.SILO.get().defaultBlockState()
                .setValue(SiloBlock.TOP, !helper.getLevel().getBlockState(abs.above()).is(Livestock.SILO.get()))
                .setValue(SiloBlock.BOTTOM, !helper.getLevel().getBlockState(abs.below()).is(Livestock.SILO.get())));
        return helper.getBlockEntity(pos);
    }

    private static IItemHandler siloHandler(GameTestHelper helper, BlockPos pos) {
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(pos), Direction.UP);
        if (handler == null) {
            throw new IllegalStateException("hoppers should be able to reach the silo");
        }
        return handler;
    }

    /** Removes the trough (without spilling its feed) and the test's animals, then passes the test. */
    private static void cleanUp(GameTestHelper helper, FeedingTroughBlockEntity trough) {
        trough.setFeed(0);
        helper.setBlock(TROUGH, Blocks.AIR);
        AABB bounds = helper.getBounds();
        helper.getLevel().getEntitiesOfClass(Animal.class, bounds).forEach(Animal::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
