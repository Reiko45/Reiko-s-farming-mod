package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.bakery.BakeryOvenBlock;
import io.github.reiko45.reikosfarming.proofing.Proof;
import io.github.reiko45.reikosfarming.proofing.Proofing;
import io.github.reiko45.reikosfarming.proofing.ProofingBasketBlock;
import io.github.reiko45.reikosfarming.proofing.ProofingBasketBlockEntity;
import io.github.reiko45.reikosfarming.sourdough.Sourdough;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for the Proofing Basket: dough rising, faster and better in the warm, over-proofing, and hoppers. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ProofingTests {
    private static final BlockPos BASKET = new BlockPos(2, 2, 2);

    private ProofingTests() {
    }

    static ProofingBasketBlockEntity basket(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos.below(), Blocks.STONE);
        helper.setBlock(pos, Proofing.PROOFING_BASKET.get());
        return helper.getBlockEntity(pos);
    }

    @GameTest(template = "empty")
    public static void doughRisesAndComesOutProofed(GameTestHelper helper) {
        ProofingBasketBlockEntity basket = basket(helper, BASKET);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BakeryOvenTests.dough(), 10));
        helper.useBlock(BASKET, player);
        helper.assertTrue(basket.dough().getCount() == ProofingBasketBlockEntity.CAPACITY && player.getMainHandItem().getCount() == 2,
                "eight dough go in and two stay in hand, has " + basket.dough());
        helper.assertBlockProperty(BASKET, ProofingBasketBlock.LOOK, ProofingBasketBlock.Look.SHAPED);
        helper.assertFalse(basket.isWarm(), "nothing warms it here");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(BASKET, player);
        helper.assertTrue(basket.dough().getCount() == 8 && player.getInventory().countItem(BakeryOvenTests.dough()) == 0,
                "an empty hand doesn't take it out before it has risen");

        int time = ProofingBasketBlockEntity.proofingTime();
        basket.rise(time / 2, false, false);
        helper.assertBlockProperty(BASKET, ProofingBasketBlock.LOOK, ProofingBasketBlock.Look.RISING);
        helper.assertTrue(basket.proof() == null, "half risen, it isn't proofed yet");
        basket.rise(time - time / 2, false, false);
        helper.assertBlockProperty(BASKET, ProofingBasketBlock.LOOK, ProofingBasketBlock.Look.RISEN);
        helper.assertTrue(basket.proof() == Proof.PROOFED, "risen at room warmth it's proofed, is " + basket.proof());

        helper.useBlock(BASKET, player);
        ItemStack taken = player.getInventory().getItem(player.getInventory().findSlotMatchingItem(
                withProof(new ItemStack(BakeryOvenTests.dough()), Proof.PROOFED)));
        helper.assertTrue(taken.getCount() == 8 && taken.get(Proofing.PROOF.get()) == Proof.PROOFED,
                "an empty hand takes the eight proofed dough, got " + taken);
        helper.assertTrue(basket.isEmpty(), "and the basket is empty");
        helper.assertBlockProperty(BASKET, ProofingBasketBlock.LOOK, ProofingBasketBlock.Look.EMPTY);

        player.setItemInHand(InteractionHand.MAIN_HAND, taken.copyWithCount(1));
        helper.useBlock(BASKET, player);
        helper.assertTrue(basket.isEmpty() && player.getMainHandItem().getCount() == 1, "proofed dough doesn't go back in");
        helper.succeed();
    }

    private static ItemStack withProof(ItemStack stack, Proof proof) {
        stack.set(Proofing.PROOF.get(), proof);
        return stack;
    }

    @GameTest(template = "empty")
    public static void warmthRisesItTwiceAsFastAndBetter(GameTestHelper helper) {
        ProofingBasketBlockEntity basket = basket(helper, BASKET);
        helper.setBlock(BASKET.east(), Bakery.BAKERY_OVEN.get().defaultBlockState().setValue(BakeryOvenBlock.LIT, false));
        helper.assertFalse(basket.isWarm(), "a cold oven doesn't warm it");
        helper.setBlock(BASKET.east(), Bakery.BAKERY_OVEN.get().defaultBlockState().setValue(BakeryOvenBlock.LIT, true));
        helper.assertTrue(basket.isWarm(), "a lit oven beside it warms it");

        helper.assertTrue(basket.add(new ItemStack(Sourdough.LEVAIN.get(), 3), false) == 3, "levain rises too");
        int time = ProofingBasketBlockEntity.proofingTime();
        basket.rise(time / 2, true, false);
        helper.assertTrue(basket.isRisen() && basket.proof() == Proof.WARM, "in the warm it rises in half the time, and proofed in warmth");
        ItemStack levain = basket.take();
        helper.assertTrue(levain.is(Sourdough.LEVAIN.get()) && levain.getCount() == 3 && levain.get(Proofing.PROOF.get()) == Proof.WARM,
                "the levain comes out proofed in warmth, got " + levain);

        // Mostly risen in the cold of the room, then finished in the warm: not proofed in warmth.
        basket.add(new ItemStack(Sourdough.LEVAIN.get(), 2), false);
        basket.rise(time * 3 / 4, false, false);
        basket.rise(time / 8, true, false);
        helper.assertTrue(basket.proof() == Proof.PROOFED, "only a quarter of its rise in the warm makes it just proofed, is " + basket.proof());

        // The basket rises by itself, beside the oven.
        basket.take();
        basket.add(new ItemStack(BakeryOvenTests.dough(), 4), false);
        helper.runAfterDelay(3 * 20 + 1, () -> {
            helper.assertTrue(basket.rise() >= 2 * 2 * 20 && basket.rise() <= 4 * 2 * 20 && basket.rise() % 40 == 0
                            && basket.warmRise() == basket.rise(),
                    "beside a lit oven it rises by itself, twice as fast: " + basket.rise() + " after three seconds");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void leftTooLongItOverproofs(GameTestHelper helper) {
        ProofingBasketBlockEntity basket = basket(helper, BASKET);
        basket.add(new ItemStack(BakeryOvenTests.dough(), 2), false);
        int time = ProofingBasketBlockEntity.proofingTime();
        int over = ProofingBasketBlockEntity.overproofTime();
        basket.rise(time + over - 20, false, false);
        helper.assertTrue(basket.proof() == Proof.PROOFED, "just before it over-proofs it's still good");
        helper.assertTrue(helper.getLevel().getBlockState(helper.absolutePos(BASKET)).getAnalogOutputSignal(helper.getLevel(),
                helper.absolutePos(BASKET)) == 15, "a comparator reads 15 for risen dough");
        basket.rise(40, false, false);
        helper.assertTrue(basket.proof() == Proof.OVER, "left too long it over-proofs");
        helper.assertBlockProperty(BASKET, ProofingBasketBlock.LOOK, ProofingBasketBlock.Look.OVER);
        helper.assertTrue(basket.take().get(Proofing.PROOF.get()) == Proof.OVER, "and comes out over-proofed");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void coldSlowsItAndTakingItEarlyGivesItBack(GameTestHelper helper) {
        ProofingBasketBlockEntity basket = basket(helper, BASKET);
        basket.add(new ItemStack(BakeryOvenTests.dough(), 4), false);
        int time = ProofingBasketBlockEntity.proofingTime();
        basket.rise(time, false, true);
        helper.assertTrue(Math.abs(basket.risen() - 0.25F) < 0.02F, "in the cold it rises at a quarter speed, risen " + basket.risen());

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        helper.useBlock(BASKET, player);
        helper.assertTrue(basket.isEmpty() && player.getInventory().countItem(BakeryOvenTests.dough()) == 4,
                "sneaking takes it out early");
        int slot = player.getInventory().findSlotMatchingItem(new ItemStack(BakeryOvenTests.dough()));
        helper.assertTrue(slot >= 0 && !player.getInventory().getItem(slot).has(Proofing.PROOF.get()), "as plain dough, as it went in");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void oneKindAtATimeAndMoreDoughSharesTheRise(GameTestHelper helper) {
        ProofingBasketBlockEntity basket = basket(helper, BASKET);
        int time = ProofingBasketBlockEntity.proofingTime();
        helper.assertTrue(basket.add(new ItemStack(BakeryOvenTests.dough(), 4), false) == 4, "four dough go in");
        basket.rise(time / 4, true, false); // half risen, in the warm
        helper.assertTrue(basket.add(new ItemStack(Sourdough.LEVAIN.get()), false) == 0, "levain doesn't go in with dough");
        helper.assertTrue(basket.add(new ItemStack(Items.BREAD), false) == 0, "bread doesn't rise");
        helper.assertTrue(basket.add(new ItemStack(BakeryOvenTests.dough(), 4), false) == 4, "four more of the same dough go in");
        helper.assertTrue(basket.rise() == time / 4 && basket.warmRise() == time / 4, "and share its rise: half of it, " + basket.rise());
        helper.assertTrue(basket.add(new ItemStack(BakeryOvenTests.dough()), false) == 0, "a full basket takes no more");
        basket.rise(time, false, false);
        helper.assertTrue(basket.add(new ItemStack(BakeryOvenTests.dough()), false) == 0, "risen dough waits to be taken out first");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersFillItAndTakeOnlyRisenDough(GameTestHelper helper) {
        ProofingBasketBlockEntity basket = basket(helper, BASKET);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(BASKET), Direction.UP);
        helper.assertTrue(handler != null, "hoppers reach the basket");
        helper.assertTrue(handler.insertItem(0, new ItemStack(BakeryOvenTests.dough(), 12), false).getCount() == 4,
                "eight of twelve dough go in");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.WHEAT), false).getCount() == 1, "wheat doesn't");
        helper.assertTrue(handler.extractItem(0, 64, false).isEmpty(), "rising dough stays in");
        basket.rise(ProofingBasketBlockEntity.proofingTime(), false, false);
        ItemStack taken = handler.extractItem(0, 64, false);
        helper.assertTrue(taken.getCount() == 8 && taken.get(Proofing.PROOF.get()) == Proof.PROOFED, "risen, it comes out proofed: " + taken);
        helper.assertTrue(basket.isEmpty(), "leaving the basket empty");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void caneOrBambooMakesABasket(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (ItemStack cane : List.of(new ItemStack(Items.SUGAR_CANE), new ItemStack(Items.BAMBOO))) {
            CraftingInput grid = CraftingInput.of(3, 2, List.of(cane, ItemStack.EMPTY, cane, cane, cane, cane));
            ItemStack made = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level)
                    .map(holder -> holder.value().assemble(grid, level.registryAccess())).orElse(ItemStack.EMPTY);
            helper.assertTrue(made.is(Proofing.PROOFING_BASKET_ITEM.get()), "five " + cane.getHoverName().getString()
                    + " make a Proofing Basket, got " + made);
        }
        helper.succeed();
    }
}
