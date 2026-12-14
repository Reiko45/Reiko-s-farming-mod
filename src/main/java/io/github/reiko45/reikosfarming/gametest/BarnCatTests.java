package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.mice.BarnCats;
import io.github.reiko45.reikosfarming.mice.CatBasketBlock;
import io.github.reiko45.reikosfarming.mice.CatBasketBlockEntity;
import io.github.reiko45.reikosfarming.mice.CatBasketNapGoal;
import io.github.reiko45.reikosfarming.mice.CatHuntMouseGoal;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.mice.MouseEntity;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for barn cats and the Cat Basket: who moves in, staying near it instead of following the owner, calling a cat
 * back, strays adopting a basket, and a barn cat catching a mouse. The tests that finish in the tick they start share a
 * batch and take their cats away before they end; the hunt has a batch of its own.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BarnCatTests {
    private static final String BATCH = "barn_cats";
    private static final BlockPos BASKET = new BlockPos(2, 1, 2);

    private BarnCatTests() {
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void theOwnersNearestCatMovesIntoTheBasket(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CatBasketBlockEntity basket = placeBasket(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Cat near = petOf(helper, player, new BlockPos(1, 1, 2));
        Cat far = petOf(helper, player, new BlockPos(0, 1, 0));
        Cat stray = helper.spawn(EntityType.CAT, new BlockPos(3, 1, 2));
        Cat someoneElses = helper.spawn(EntityType.CAT, new BlockPos(2, 1, 3));
        someoneElses.setTame(true, false);
        someoneElses.setOwnerUUID(UUID.randomUUID());
        near.setOrderedToSit(true);

        assertKey(helper, CatBasketBlock.use(level, basket, player), "block.reikosfarming.cat_basket.moved_in",
                "the player's nearest cat should move in");
        helper.assertTrue(BarnCats.isHoused(near) && basket.isFor(near), "the nearest of the player's cats should live in the basket");
        helper.assertFalse(BarnCats.isHoused(far) || BarnCats.isHoused(stray) || BarnCats.isHoused(someoneElses),
                "only that one cat should move in: not a cat further off, a stray, or someone else's");
        helper.assertFalse(near.isOrderedToSit(), "a cat moving in gets up");
        helper.assertTrue(near.getRestrictCenter().equals(helper.absolutePos(BASKET)) && near.getRestrictRadius() == BarnCats.basketRadius(),
                "a barn cat should keep within " + BarnCats.basketRadius() + " blocks of its basket");
        helper.assertTrue(near.unableToMoveToOwner(), "a barn cat should stay at its post instead of following its owner");
        helper.assertFalse(far.unableToMoveToOwner(), "the owner's other cat still follows them");

        assertKey(helper, CatBasketBlock.use(level, basket, player), "block.reikosfarming.cat_basket.status",
                "with the cat in, right-clicking says who lives there");
        player.setShiftKeyDown(true);
        assertKey(helper, CatBasketBlock.use(level, basket, player), "block.reikosfarming.cat_basket.called_back",
                "sneaking, the owner calls the cat back");
        helper.assertFalse(BarnCats.isHoused(near) || basket.hasOccupant(), "the cat should have left the basket");
        helper.assertFalse(near.hasRestriction(), "it no longer keeps near the basket");
        helper.assertFalse(near.unableToMoveToOwner(), "it follows its owner again");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aStrayMovesIntoAnEmptyBasketButAPetWaitsToBeAsked(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CatBasketBlockEntity basket = placeBasket(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Cat pet = petOf(helper, player, new BlockPos(1, 1, 1));
        basket.check(level);
        helper.assertFalse(basket.hasOccupant(), "a pet doesn't move into a basket until its owner asks");

        Cat kitten = helper.spawn(EntityType.CAT, new BlockPos(3, 1, 3));
        kitten.setBaby(true);
        basket.check(level);
        helper.assertFalse(basket.hasOccupant(), "a kitten is too young for a barn cat's work");

        Cat stray = helper.spawn(EntityType.CAT, new BlockPos(3, 1, 1));
        basket.check(level);
        helper.assertTrue(basket.isFor(stray) && BarnCats.isHoused(stray), "a stray that comes by should move into an empty basket");
        helper.assertFalse(BarnCats.isHoused(pet), "the pet still hasn't moved in");
        assertKey(helper, CatBasketBlock.use(level, basket, player), "block.reikosfarming.cat_basket.status",
                "the basket should say who lives there");
        player.setShiftKeyDown(true);
        assertKey(helper, CatBasketBlock.use(level, basket, player), "block.reikosfarming.cat_basket.status",
                "only a cat's owner can call it back, and a stray has none");
        helper.assertTrue(BarnCats.isHoused(stray), "the stray should stay in its basket");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void anEmptyBasketSaysSoWhenNoCatComes(GameTestHelper helper) {
        CatBasketBlockEntity basket = placeBasket(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        assertKey(helper, CatBasketBlock.use(helper.getLevel(), basket, player), "block.reikosfarming.cat_basket.empty",
                "with no cat of the player's about, the basket stays empty");
        helper.assertFalse(basket.hasOccupant(), "the basket should be empty");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void breakingTheBasketLetsTheCatGo(GameTestHelper helper) {
        CatBasketBlockEntity basket = placeBasket(helper);
        Cat cat = helper.spawn(EntityType.CAT, new BlockPos(1, 1, 1));
        BarnCats.moveIn(cat, basket);
        helper.getLevel().destroyBlock(helper.absolutePos(BASKET), true);
        helper.assertFalse(BarnCats.isHoused(cat), "with its basket broken, the cat should live nowhere");
        helper.assertFalse(cat.hasRestriction(), "and roam free again");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1),
                drop -> drop.getItem().is(BarnCats.CAT_BASKET_ITEM.get())).size() == 1, "the basket should drop");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aCatThatWandersFarOffLeavesItsBasket(GameTestHelper helper) {
        CatBasketBlockEntity basket = placeBasket(helper);
        Cat cat = helper.spawn(EntityType.CAT, new BlockPos(1, 1, 1));
        BarnCats.moveIn(cat, basket);
        helper.assertTrue(helper.absolutePos(BASKET).equals(BarnCats.home(cat)), "the cat lives in the basket");
        int tooFar = BarnCats.basketRadius() + BarnCats.STRAY_SLACK + 2;
        cat.setPos(cat.getX() + tooFar, cat.getY(), cat.getZ());
        helper.assertTrue(BarnCats.home(cat) == null, "a cat carried " + tooFar + " blocks off should leave its basket");
        helper.assertFalse(basket.hasOccupant(), "and the basket should be empty again");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void catsLearnToHuntAndTheBasketCountsTheirCatches(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CatBasketBlockEntity basket = placeBasket(helper);
        Cat cat = helper.spawn(EntityType.CAT, new BlockPos(1, 1, 1));
        helper.assertTrue(cat.goalSelector.getAvailableGoals().stream().anyMatch(goal -> goal.getGoal() instanceof CatHuntMouseGoal),
                "every cat should learn to hunt mice");
        helper.assertTrue(cat.goalSelector.getAvailableGoals().stream().anyMatch(goal -> goal.getGoal() instanceof CatBasketNapGoal),
                "and to nap in its basket");
        BarnCats.moveIn(cat, basket);
        BarnCats.caughtMouse(cat);
        BarnCats.caughtMouse(cat);
        helper.assertTrue(basket.catches() == 2, "the basket should count the cat's two mice, it counts " + basket.catches());

        CompoundTag tag = basket.saveWithFullMetadata(level.registryAccess());
        BlockEntity loaded = BlockEntity.loadStatic(basket.getBlockPos(), basket.getBlockState(), tag, level.registryAccess());
        helper.assertTrue(loaded instanceof CatBasketBlockEntity again && again.isFor(cat) && again.catches() == 2,
                "a reloaded basket should remember its cat and its catches");
        cleanUp(helper);
        helper.succeed();
    }

    // --- The hunt (a batch of its own)

    @GameTest(template = "empty", batch = "barn_cat_hunt", timeoutTicks = 400)
    public static void aBarnCatCatchesAMouse(GameTestHelper helper) {
        CatBasketBlockEntity basket = placeBasket(helper);
        Cat cat = helper.spawn(EntityType.CAT, new BlockPos(1, 1, 1));
        BarnCats.moveIn(cat, basket);
        MouseEntity mouse = helper.spawn(Mice.ENTITY.get(), new BlockPos(4, 1, 3));
        // A mouse that can't run, so the test is of the cat's hunting and not of a chase.
        mouse.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
        helper.succeedWhen(() -> {
            helper.assertTrue(!mouse.isAlive(), "the barn cat should catch the mouse");
            helper.assertTrue(basket.catches() == 1, "its basket should count the catch, it counts " + basket.catches());
            cleanUp(helper);
        });
    }

    // --- Helpers

    private static CatBasketBlockEntity placeBasket(GameTestHelper helper) {
        helper.setBlock(BASKET, BarnCats.CAT_BASKET.get());
        return helper.getBlockEntity(BASKET);
    }

    private static Cat petOf(GameTestHelper helper, Player owner, BlockPos pos) {
        Cat cat = helper.spawn(EntityType.CAT, pos);
        cat.setTame(true, false);
        cat.setOwnerUUID(owner.getUUID());
        return cat;
    }

    private static void assertKey(GameTestHelper helper, Component message, String key, String what) {
        helper.assertTrue(message.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key),
                what + ", it says " + message);
    }

    /** Takes the test's cats, mice and loose items away, and the basket with them. */
    private static void cleanUp(GameTestHelper helper) {
        helper.getLevel().getEntitiesOfClass(Cat.class, helper.getBounds().inflate(BarnCats.basketRadius() + BarnCats.STRAY_SLACK + 4))
                .forEach(Cat::discard);
        MiceTests.cleanUp(helper);
    }
}
