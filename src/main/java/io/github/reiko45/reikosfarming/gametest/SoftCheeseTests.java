package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breadstyle.BreadStyles;
import io.github.reiko45.reikosfarming.buffalo.CheeseKettleBlockEntity;
import io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes;
import io.github.reiko45.reikosfarming.dairy.CheeseWheelBlock;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.softcheese.MoldJarBlock;
import io.github.reiko45.reikosfarming.softcheese.MoldJarBlockEntity;
import io.github.reiko45.reikosfarming.softcheese.RipeSoftCheeseBlock;
import io.github.reiko45.reikosfarming.softcheese.SoftCheeseBlock;
import io.github.reiko45.reikosfarming.softcheese.SoftCheeses;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for blue and soft cheeses: curds from the kettle, the Mold Jar, the fresh cheeses, ripening, piercing and cutting. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SoftCheeseTests {
    private SoftCheeseTests() {
    }

    /** Walls {@code pos} in with stone on every side, so it's dark. */
    private static void wallIn(GameTestHelper helper, BlockPos pos) {
        for (Direction side : Direction.values()) {
            helper.setBlock(pos.relative(side), Blocks.STONE);
        }
    }

    @GameTest(template = "empty")
    public static void kettleCurdsLadleIntoBowlsOfCheeseCurds(GameTestHelper helper) {
        BlockPos kettlePos = new BlockPos(1, 2, 1);
        helper.setBlock(kettlePos.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        helper.setBlock(kettlePos, WaterBuffaloes.CHEESE_KETTLE.get());
        CheeseKettleBlockEntity kettle = helper.getBlockEntity(kettlePos);
        kettle.pour(new ItemStack(Items.MILK_BUCKET));
        kettle.pour(new ItemStack(Items.MILK_BUCKET));
        kettle.sour(new ItemStack(Fermentation.VINEGAR.get()));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOWL));
        helper.useBlock(kettlePos, player);
        helper.assertTrue(player.getMainHandItem().is(Items.BOWL), "a bowl doesn't scoop milk before it sets");

        // Warm it over the fire tick by tick until it sets, here and now: changing the curd time for the test would hurry along (or,
        // set back, hold up) the other tests' kettles running beside it.
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(kettlePos);
        for (int tick = 0; tick <= WaterBuffaloes.curdTime() * 2 && !kettle.hasCurds(); tick++) {
            CheeseKettleBlockEntity.serverTick(level, at, level.getBlockState(at), kettle);
        }
        helper.assertTrue(kettle.hasCurds(), "over the fire the curds set, " + kettle.setPercent() + "%");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOWL));
        helper.useBlock(kettlePos, player);
        helper.assertTrue(player.getMainHandItem().is(SoftCheeses.CHEESE_CURDS.get()), "a bowl ladles out Cheese Curds");
        helper.assertTrue(kettle.hasCurds() && kettle.balls() == 1, "with curds left for one more bowl");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOWL));
        helper.useBlock(kettlePos, player);
        helper.assertTrue(player.getMainHandItem().is(SoftCheeses.CHEESE_CURDS.get()), "two buckets of cow's milk, two bowls");
        helper.assertTrue(!kettle.hasCurds() && kettle.buckets() == 0, "and the kettle is empty again");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void curdsAndMoldMakeFreshBrieCamembertAndBlueCheese(GameTestHelper helper) {
        ItemStack c = new ItemStack(SoftCheeses.CHEESE_CURDS.get());
        ItemStack w = new ItemStack(SoftCheeses.WHITE_MOLD.get());
        ItemStack b = new ItemStack(SoftCheeses.BLUE_MOLD.get());
        ItemStack o = ItemStack.EMPTY;
        CraftingInput brie = grid(3, c, w, c);
        helper.assertTrue(craft(helper, brie).is(SoftCheeses.FRESH_BRIE_ITEM.get()), "curds and white mold side by side make a Brie");
        NonNullList<ItemStack> left = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, brie, helper.getLevel())
                .orElseThrow().value().getRemainingItems(brie);
        helper.assertTrue(left.get(0).is(Items.BOWL) && left.get(2).is(Items.BOWL) && left.get(1).isEmpty(), "the bowls come back");
        helper.assertTrue(craft(helper, grid(1, c, w, c)).is(SoftCheeses.FRESH_CAMEMBERT_ITEM.get()), "one above the other, a Camembert");
        helper.assertTrue(craft(helper, grid(3, c, o, o, b, c, o)).is(SoftCheeses.FRESH_BLUE_CHEESE_ITEM.get()), "with blue mold, a Blue Cheese");

        ServerLevel level = helper.getLevel();
        ItemStack baked = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING,
                        new SingleRecipeInput(new ItemStack(SoftCheeses.WHOLE_CAMEMBERT_ITEM.get())), level)
                .map(holder -> holder.value().getResultItem(level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(baked.is(SoftCheeses.BAKED_CAMEMBERT.get()), "a whole Camembert bakes, got " + baked);
        ItemStack board = craft(helper, grid(3, new ItemStack(SoftCheeses.BRIE.get()), new ItemStack(SoftCheeses.CAMEMBERT.get()),
                new ItemStack(SoftCheeses.BLUE_CHEESE.get()), new ItemStack(Items.BREAD), new ItemStack(Items.OAK_SLAB), o));
        helper.assertTrue(board.is(SoftCheeses.CHEESE_BOARD.get()), "a wedge of each with bread on a board, got " + board);
        for (var wedge : SoftCheeses.WEDGES) {
            helper.assertTrue(new ItemStack(wedge.get()).is(ModTags.Items.CHEESE), wedge.getId() + " should be cheese");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void breadGrowsBlueMoldInTheDarkAndWhiteWithAStarter(GameTestHelper helper) {
        BlockPos blue = new BlockPos(1, 2, 1);
        BlockPos white = new BlockPos(4, 2, 1);
        BlockPos rye = new BlockPos(1, 2, 4);
        BlockPos lit = new BlockPos(4, 2, 4);
        for (BlockPos pos : List.of(blue, white, rye)) {
            wallIn(helper, pos);
        }
        helper.setBlock(lit.below(), Blocks.STONE);
        helper.setBlock(lit.east(), Blocks.GLOWSTONE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (BlockPos pos : List.of(blue, white, rye, lit)) {
            helper.setBlock(pos, SoftCheeses.MOLD_JAR.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(pos == rye ? BreadStyles.RYE_BREAD.get() : Items.BREAD, 2));
            helper.useBlock(pos, player);
            helper.assertTrue(player.getMainHandItem().getCount() == 1, "a slice of bread goes in the jar");
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SoftCheeses.BRIE.get()));
        helper.useBlock(white, player);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "a wedge of Brie goes in with the bread");
        MoldJarBlockEntity blueJar = helper.getBlockEntity(blue);
        MoldJarBlockEntity whiteJar = helper.getBlockEntity(white);
        MoldJarBlockEntity ryeJar = helper.getBlockEntity(rye);
        MoldJarBlockEntity litJar = helper.getBlockEntity(lit);
        helper.assertTrue(whiteJar.isWhite() && !blueJar.isWhite(), "so that jar grows white");

        int moldTime = Config.MOLD_JAR_TIME.get();
        Config.MOLD_JAR_TIME.set(60);
        boolean[] timed = {false};
        helper.succeedWhen(() -> {
            // Once the dark has settled, and before either jar has molded (a molded jar stops growing).
            if (!timed[0]) {
                helper.assertTrue(blueJar.speed() > 0 && Math.abs(ryeJar.speed() - blueJar.speed() * 2) < 1.0E-6,
                        "in the dark it molds, rye bread twice as fast: " + blueJar.speed() + ", " + ryeJar.speed());
                timed[0] = true;
            }
            helper.assertTrue(litJar.speed() == 0 && !litJar.isMolded(), "in the light it doesn't");
            helper.assertTrue(blueJar.isMolded() && whiteJar.isMolded(), "waiting for the mold, " + blueJar.percent() + "%");
            Config.MOLD_JAR_TIME.set(moldTime);
            helper.assertTrue(helper.getBlockState(blue).getValue(MoldJarBlock.LOOK) == MoldJarBlock.Look.BLUE
                    && helper.getBlockState(white).getValue(MoldJarBlock.LOOK) == MoldJarBlock.Look.WHITE, "the jars show their mold");
            player.getInventory().clearContent();
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            helper.useBlock(blue, player);
            helper.useBlock(white, player);
            helper.assertTrue(player.getInventory().countItem(SoftCheeses.BLUE_MOLD.get()) == MoldJarBlockEntity.MOLD_PER_JAR
                    && player.getInventory().countItem(SoftCheeses.WHITE_MOLD.get()) == MoldJarBlockEntity.MOLD_PER_JAR,
                    "each molded slice gives two mold");
            helper.assertTrue(blueJar.getBread().isEmpty() && !blueJar.isMolded(), "and the jar is empty again");
        });
    }

    @GameTest(template = "empty")
    public static void blueCheeseWaitsToBePiercedThenRipensIntoWedges(GameTestHelper helper) {
        BlockPos cellar = new BlockPos(1, 2, 1);
        BlockPos lit = new BlockPos(4, 2, 4);
        wallIn(helper, cellar);
        helper.setBlock(lit.below(), Blocks.STONE);
        helper.setBlock(lit.east(), Blocks.GLOWSTONE);
        helper.setBlock(cellar, SoftCheeses.FRESH_BLUE_CHEESE.get());
        helper.setBlock(lit, SoftCheeses.FRESH_BRIE.get());
        ServerLevel level = helper.getLevel();
        double base = Config.SOFT_CHEESE_RIPENING_CHANCE.get();
        helper.succeedWhen(() -> {
            BlockPos at = helper.absolutePos(cellar);
            helper.assertTrue(CheeseWheelBlock.isInCellar(level, at), "waiting for the cellar to go dark");
            helper.assertTrue(SoftCheeseBlock.ripeningChance(level, helper.absolutePos(lit), helper.getBlockState(lit)) == 0,
                    "a soft cheese doesn't ripen in the light");
            BlockState fresh = SoftCheeses.FRESH_BLUE_CHEESE.get().defaultBlockState();
            helper.assertTrue(SoftCheeseBlock.ripeningChance(level, at, fresh) == base, "it does in the dark");

            // Once the blue starts, it waits for air.
            level.setBlock(at, fresh.setValue(SoftCheeseBlock.AGE, SoftCheeseBlock.PIERCE_AGE), 3);
            helper.assertTrue(SoftCheeseBlock.needsPiercing(level.getBlockState(at)), "stage 2 needs piercing");
            helper.assertTrue(SoftCheeseBlock.ripeningChance(level, at, level.getBlockState(at)) == 0, "and waits until it is");
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(SoftCheeses.CHEESE_IRON.get()));
            helper.useBlock(cellar, player);
            BlockState pierced = level.getBlockState(at);
            helper.assertTrue(pierced.getValue(SoftCheeseBlock.PIERCED), "a Cheese Iron pierces it");
            helper.assertTrue(player.getMainHandItem().getDamageValue() == 1, "and wears a little");
            helper.assertTrue(SoftCheeseBlock.ripeningChance(level, at, pierced) == base, "now it ripens again");

            // Ripe, it cuts into four wedges.
            for (int stage = 0; stage < SoftCheeseBlock.MAX_AGE; stage++) {
                SoftCheeseBlock.ripen(level, at, level.getBlockState(at));
            }
            helper.assertTrue(level.getBlockState(at).is(SoftCheeses.BLUE_CHEESE_WHEEL.get()), "it ripens into a Blue Cheese Wheel");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            for (int wedge = 0; wedge < RipeSoftCheeseBlock.SLICES; wedge++) {
                helper.useBlock(cellar, player);
            }
            helper.assertTrue(player.getInventory().countItem(SoftCheeses.BLUE_CHEESE.get()) == RipeSoftCheeseBlock.SLICES,
                    "it cuts into " + RipeSoftCheeseBlock.SLICES + " wedges");
            helper.assertTrue(level.getBlockState(at).isAir(), "and the last wedge takes the wheel");
        });
    }

    // --- Crafting helpers

    private static CraftingInput grid(int width, ItemStack... items) {
        List<ItemStack> list = new ArrayList<>();
        for (ItemStack item : items) {
            list.add(item.copyWithCount(1));
        }
        return CraftingInput.of(width, items.length / width, list);
    }

    private static ItemStack craft(GameTestHelper helper, CraftingInput input) {
        ServerLevel level = helper.getLevel();
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(holder -> holder.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
    }
}
