package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.basketry.Basketry;
import io.github.reiko45.reikosfarming.basketry.EggBasketBlock;
import io.github.reiko45.reikosfarming.basketry.EggBasketBlockEntity;
import io.github.reiko45.reikosfarming.basketry.EggBasketItem;
import io.github.reiko45.reikosfarming.basketry.EggFreshness;
import io.github.reiko45.reikosfarming.basketry.WickerBasketBlockEntity;
import io.github.reiko45.reikosfarming.basketry.WillowStoolBlock;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.coop.NestingBoxBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for willow and basketry: a willow stool growing only with wet feet and cut for withies, the Wicker Basket keeping what's
 * in it (but no other basket), eggs going off but not in an Egg Basket, and the Egg Basket gathering from a Nesting Box.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BasketryTests {
    private BasketryTests() {
    }

    @GameTest(template = "empty", skyAccess = true)
    public static void willowGrowsWithWetFeetAndIsCutForWithies(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // One stool on mud, one on dry dirt.
        BlockPos wet = new BlockPos(1, 1, 1);
        BlockPos dry = new BlockPos(3, 1, 3);
        helper.setBlock(wet.below(), Blocks.MUD);
        helper.setBlock(dry.below(), Blocks.DIRT);
        helper.setBlock(wet, Basketry.WILLOW_STOOL.get());
        helper.setBlock(dry, Basketry.WILLOW_STOOL.get());
        helper.assertTrue(WillowStoolBlock.isWet(level, helper.absolutePos(wet)), "a stool on mud has wet feet");
        helper.assertFalse(WillowStoolBlock.isWet(level, helper.absolutePos(dry)), "a stool on dirt with no water near is dry");

        double chance = Config.WILLOW_GROWTH_CHANCE.get();
        Config.WILLOW_GROWTH_CHANCE.set(1.0);
        try {
            for (int i = 0; i < WillowStoolBlock.GROWN; i++) {
                for (BlockPos stool : new BlockPos[] {wet, dry}) {
                    BlockPos at = helper.absolutePos(stool);
                    level.getBlockState(at).randomTick(level, at, level.getRandom());
                }
            }
        } finally {
            Config.WILLOW_GROWTH_CHANCE.set(chance);
        }
        helper.assertBlockProperty(wet, WillowStoolBlock.GROWTH, WillowStoolBlock.GROWN);
        helper.assertBlockProperty(dry, WillowStoolBlock.GROWTH, 0);

        // Shears cut the grown withies, and the stool starts again.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        helper.useBlock(wet, player);
        helper.assertBlockProperty(wet, WillowStoolBlock.GROWTH, 0);
        int withies = 0;
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(wet)).inflate(2.0))) {
            if (item.getItem().is(Basketry.WILLOW_WITHY.get())) {
                withies += item.getItem().getCount();
            }
        }
        helper.assertTrue(withies >= WillowStoolBlock.MIN_WITHIES && withies <= WillowStoolBlock.MAX_WITHIES,
                "the cut should give " + WillowStoolBlock.MIN_WITHIES + " to " + WillowStoolBlock.MAX_WITHIES + " withies, not " + withies);
        helper.killAllEntitiesOfClass(ItemEntity.class);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wickerBasketKeepsWhatsInItButNoOtherBasket(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = new BlockPos(2, 0, 2);
        helper.setBlock(pos, Basketry.WICKER_BASKET.get());
        WickerBasketBlockEntity basket = helper.getBlockEntity(pos);
        helper.assertFalse(basket.canPlaceItem(0, new ItemStack(Basketry.WICKER_BASKET_ITEM.get())), "a basket should not go in a basket");
        helper.assertFalse(basket.canPlaceItem(0, new ItemStack(Items.SHULKER_BOX)), "nor should a shulker box");
        IItemHandler hopper = level.getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(pos), Direction.UP);
        helper.assertTrue(hopper != null, "hoppers should reach into the basket");
        helper.assertTrue(hopper.insertItem(0, new ItemStack(Basketry.WICKER_BASKET_ITEM.get()), false).getCount() == 1,
                "a hopper should not put a basket in it either");
        helper.assertTrue(hopper.insertItem(0, new ItemStack(Items.WHEAT, 10), false).isEmpty(), "wheat should go in");

        // Broken, it drops itself with the wheat still in it.
        level.destroyBlock(helper.absolutePos(pos), true);
        List<ItemEntity> dropped = level.getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(pos)).inflate(2.0),
                item -> item.getItem().is(Basketry.WICKER_BASKET_ITEM.get()));
        helper.assertTrue(dropped.size() == 1, "the basket should drop itself, dropped " + dropped.size());
        ItemContainerContents contents = dropped.getFirst().getItem().getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        int wheat = 0;
        for (ItemStack stack : contents.nonEmptyItems()) {
            wheat += stack.is(Items.WHEAT) ? stack.getCount() : 0;
        }
        helper.assertTrue(wheat == 10, "the dropped basket should still hold 10 wheat, not " + wheat);
        helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(pos)).inflate(2.0),
                item -> item.getItem().is(Items.WHEAT)).isEmpty(), "the wheat should not spill out");
        helper.killAllEntitiesOfClass(ItemEntity.class);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void eggsGoOffButNotInAnEggBasket(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int today = EggFreshness.today(level);
        int keeps = EggFreshness.freshDays();
        helper.assertTrue(keeps > 0, "eggs should go off by default");

        // A new egg is marked with the day it was found; a week on, it has gone off.
        ItemStack marked = EggFreshness.checked(new ItemStack(Items.EGG, 3), today);
        helper.assertTrue(marked != null && marked.get(Basketry.LAID_DAY.get()) == today, "a new egg should be marked with today");
        helper.assertTrue(EggFreshness.checked(marked, today + keeps - 1) == null, "on its last day it's still an egg");
        ItemStack rotten = EggFreshness.checked(marked, today + keeps);
        helper.assertTrue(rotten != null && rotten.is(Basketry.ROTTEN_EGG.get()) && rotten.getCount() == 3,
                "after " + keeps + " days the eggs should be rotten, got " + rotten);

        // In a player's pockets too.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack old = new ItemStack(Items.EGG, 2);
        old.set(Basketry.LAID_DAY.get(), today - keeps);
        player.getInventory().setItem(0, old);
        EggFreshness.checkInventory(player, today);
        helper.assertTrue(player.getInventory().getItem(0).is(Basketry.ROTTEN_EGG.get()), "an old egg carried about should go off");

        // In an Egg Basket the days go by without them.
        BlockPos pos = new BlockPos(2, 0, 2);
        helper.setBlock(pos, Basketry.EGG_BASKET.get());
        EggBasketBlockEntity basket = helper.getBlockEntity(pos);
        helper.assertTrue(basket.add(new ItemStack(Items.WHEAT)).getCount() == 1, "wheat is no egg");
        ItemStack egg = new ItemStack(Items.EGG, 5);
        egg.set(Basketry.LAID_DAY.get(), today - 2);
        helper.assertTrue(basket.add(egg).isEmpty(), "the eggs should go in");
        helper.assertTrue(basket.count() == 5, "the basket should hold 5 eggs");
        helper.assertBlockProperty(pos, EggBasketBlock.EGGS, EggBasketBlockEntity.levelFor(5));
        int later = today + keeps + 3;
        basket.tickOn(later);
        ItemStack kept = basket.getEggs().getFirst();
        helper.assertTrue(EggFreshness.age(kept, later) == 2 && !EggFreshness.isOff(kept, later),
                "eggs in the basket should still be 2 days old " + (keeps + 3) + " days on, not " + EggFreshness.age(kept, later));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void eggBasketGathersFromANestingBox(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos nestPos = new BlockPos(2, 0, 2);
        helper.setBlock(nestPos, ChickenCoop.NESTING_BOX.get());
        BlockState nestState = helper.getBlockState(nestPos);
        helper.assertTrue(nestState.is(Basketry.EGG_NESTS), "a Nesting Box should be a nest the basket gathers from");
        NestingBoxBlockEntity nest = helper.getBlockEntity(nestPos);
        for (int i = 0; i < 3; i++) {
            nest.lay(new ItemStack(Items.EGG));
        }

        ItemStack basket = new ItemStack(Basketry.EGG_BASKET_ITEM.get());
        int gathered = EggBasketItem.gather(level, helper.absolutePos(nestPos), basket);
        int today = EggFreshness.today(level);
        helper.assertTrue(gathered == 3 && nest.eggCount() == 0, "the basket should gather all 3 eggs, gathered " + gathered);
        helper.assertTrue(EggBasketItem.count(basket) == 3, "the basket should hold 3 eggs");
        ItemStack egg = basket.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItems().iterator().next();
        helper.assertTrue(egg.is(Items.EGG) && egg.get(Basketry.LAID_DAY.get()) == today, "the eggs should be marked as laid today");
        helper.assertTrue(basket.get(Basketry.BASKET_DAY.get()) == today, "the basket should know the day");
        helper.succeed();
    }
}
