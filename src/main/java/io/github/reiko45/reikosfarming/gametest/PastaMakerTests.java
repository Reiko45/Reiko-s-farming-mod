package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.mill.MillPower;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.mill.WindmillBlock;
import io.github.reiko45.reikosfarming.pasta.PastaCutter;
import io.github.reiko45.reikosfarming.pasta.PastaMakerBlock;
import io.github.reiko45.reikosfarming.pasta.PastaMakerBlockEntity;
import io.github.reiko45.reikosfarming.pasta.PastaMaking;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for the Pasta Maker: by hand, by cutter, by windmill, by hopper, and the dishes its pasta goes into. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PastaMakerTests {
    private static final BlockPos MAKER = new BlockPos(2, 1, 2);
    private static final BlockPos WINDMILL = new BlockPos(2, 4, 2);
    private static final TagKey<Item> PASTA_TAG = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "pasta"));

    private PastaMakerTests() {
    }

    /** HarvestCraft's Pasta when Food Core is there (its recipes ask for it), otherwise this mod's. */
    static Item pasta() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)
                ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "pastaitem")
                : PastaMaking.PASTA.get();
    }

    @GameTest(template = "empty")
    public static void crankRollsFlourAndEggsIntoPasta(GameTestHelper helper) {
        helper.setBlock(MAKER, PastaMaking.PASTA_MAKER.get());
        PastaMakerBlockEntity maker = helper.getBlockEntity(MAKER);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MillTests.flour(), 3));
        helper.useBlock(MAKER, player);
        helper.assertTrue(maker.getFlour().getCount() == 3 && player.getMainHandItem().isEmpty(), "the flour should go in the bin");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.EGG, 3));
        helper.useBlock(MAKER, player);
        helper.assertTrue(maker.getEggs().getCount() == 3 && player.getMainHandItem().isEmpty(), "the eggs should go in the cup");
        // Things that are neither stay out.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        helper.useBlock(MAKER, player);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "a stick shouldn't go in");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        int turns = PastaMakerBlockEntity.handTurns();
        for (int i = 1; i < turns; i++) {
            helper.useBlock(MAKER, player);
            helper.assertTrue(maker.getOutput().isEmpty(), "turn " + i + " of " + turns + " shouldn't cut it yet");
        }
        helper.useBlock(MAKER, player);
        helper.assertTrue(maker.getOutput().is(pasta()) && maker.getOutput().getCount() == 2,
                "the last turn should cut two " + pasta() + " from a flour and an egg, has " + maker.getOutput());
        helper.assertTrue(maker.getFlour().getCount() == 2 && maker.getEggs().getCount() == 2, "one flour and one egg should be used");
        helper.assertBlockProperty(MAKER, PastaMakerBlock.FILLED, true);

        // An empty-handed click takes the pasta.
        helper.useBlock(MAKER, player);
        helper.assertTrue(maker.getOutput().isEmpty() && player.getInventory().countItem(pasta()) == 2, "the pasta should be taken");
        helper.assertBlockProperty(MAKER, PastaMakerBlock.FILLED, false);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void thinCutterCutsNoodlesFromDuckEggsToo(GameTestHelper helper) {
        helper.setBlock(MAKER, PastaMaking.PASTA_MAKER.get());
        PastaMakerBlockEntity maker = helper.getBlockEntity(MAKER);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        helper.useBlock(MAKER, player);
        helper.assertBlockProperty(MAKER, PastaMakerBlock.CUTTER, PastaCutter.NOODLES);
        helper.assertTrue(maker.add(new ItemStack(MillTests.flour(), 2)) == 2, "flour should go in");
        helper.assertTrue(maker.add(new ItemStack(Ducks.DUCK_EGG.get(), 2)) == 2, "duck eggs are eggs");
        helper.assertTrue(maker.roll(PastaMakerBlockEntity.rollTime()) == PastaMakerBlockEntity.Roll.MADE, "a full turn's worth should cut");
        helper.assertTrue(maker.getOutput().is(PastaMaking.NOODLES.get()) && maker.getOutput().getCount() == 2,
                "the thin cutter cuts two noodles, has " + maker.getOutput());
        helper.assertTrue(maker.getOutput().is(PASTA_TAG), "noodles should be pasta to HarvestCraft's noodle dishes");

        // With noodles in the tray, the wide cutter's pasta can't go on top of them.
        helper.useBlock(MAKER, player);
        helper.assertBlockProperty(MAKER, PastaMakerBlock.CUTTER, PastaCutter.PASTA);
        helper.assertTrue(maker.roll(PastaMakerBlockEntity.rollTime()) == PastaMakerBlockEntity.Roll.FULL, "the tray holds the noodles");
        helper.assertTrue(maker.takeOutput().getCount() == 2, "the noodles come out");
        helper.assertTrue(maker.roll(PastaMakerBlockEntity.rollTime()) == PastaMakerBlockEntity.Roll.MADE, "then pasta can be cut");
        helper.assertTrue(maker.roll(PastaMakerBlockEntity.rollTime()) == PastaMakerBlockEntity.Roll.NO_FLOUR, "and the flour is used up");
        helper.assertTrue(maker.add(new ItemStack(MillTests.flour())) == 1, "more flour goes in");
        helper.assertTrue(maker.roll(PastaMakerBlockEntity.rollTime()) == PastaMakerBlockEntity.Roll.NO_EGG, "but there are no eggs left");
        helper.succeed();
    }

    @GameTest(template = "empty", skyAccess = true, timeoutTicks = 1200)
    public static void windmillTurnsThePastaMaker(GameTestHelper helper) {
        helper.setBlock(MAKER, PastaMaking.PASTA_MAKER.get());
        helper.setBlock(MAKER.above(), Milling.MILL_SHAFT.get());
        helper.setBlock(MAKER.above(2), Milling.MILL_SHAFT.get());
        helper.setBlock(WINDMILL, Milling.WINDMILL.get().defaultBlockState().setValue(WindmillBlock.FACING, Direction.NORTH));
        PastaMakerBlockEntity maker = helper.getBlockEntity(MAKER);
        helper.assertTrue(MillPower.atEndOfShafts(helper.getLevel(), helper.absolutePos(WINDMILL), Direction.DOWN) == maker,
                "the windmill should find the pasta maker down its shafts");
        helper.assertTrue(maker.add(new ItemStack(MillTests.flour())) == 1 && maker.add(new ItemStack(Items.EGG)) == 1, "flour and an egg go in");
        helper.succeedWhen(() -> {
            helper.assertTrue(maker.getPower() > 0, "the windmill should be turning the rollers");
            helper.assertTrue(maker.getOutput().getCount() == 2, "the wind should roll the pasta, has " + maker.getOutput());
        });
    }

    @GameTest(template = "empty")
    public static void hoppersFeedTheMakerAndTakeThePasta(GameTestHelper helper) {
        helper.setBlock(MAKER, PastaMaking.PASTA_MAKER.get());
        PastaMakerBlockEntity maker = helper.getBlockEntity(MAKER);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(MAKER), Direction.UP);
        helper.assertTrue(handler != null, "hoppers should reach the maker");
        helper.assertTrue(handler.insertItem(PastaMakerBlockEntity.FLOUR, new ItemStack(MillTests.flour(), 4), false).isEmpty(), "flour goes in");
        helper.assertTrue(handler.insertItem(PastaMakerBlockEntity.FLOUR, new ItemStack(Items.EGG), false).getCount() == 1,
                "eggs don't go in the flour bin");
        helper.assertTrue(handler.insertItem(PastaMakerBlockEntity.EGG, new ItemStack(Items.EGG, 4), false).isEmpty(), "eggs go in the cup");
        helper.assertTrue(handler.insertItem(PastaMakerBlockEntity.OUTPUT, new ItemStack(pasta()), false).getCount() == 1,
                "nothing goes in the tray");
        helper.assertTrue(handler.extractItem(PastaMakerBlockEntity.FLOUR, 64, false).isEmpty(), "hoppers don't take the flour");
        helper.assertTrue(maker.roll(PastaMakerBlockEntity.rollTime()) == PastaMakerBlockEntity.Roll.MADE, "a batch is cut");
        ItemStack taken = handler.extractItem(PastaMakerBlockEntity.OUTPUT, 64, false);
        helper.assertTrue(taken.is(pasta()) && taken.getCount() == 2, "a hopper takes the pasta, took " + taken);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pastaCooksIntoCarbonaraAndNoodlesIntoButteredNoodles(GameTestHelper helper) {
        helper.assertTrue(new ItemStack(PastaMaking.PASTA.get()).is(PASTA_TAG) && new ItemStack(pasta()).is(PASTA_TAG), "pasta is in c:pasta");
        var recipes = helper.getLevel().getRecipeManager();
        CraftingInput carbonara = CraftingInput.of(2, 2, List.of(new ItemStack(pasta()), new ItemStack(Items.EGG),
                new ItemStack(Items.COOKED_PORKCHOP), new ItemStack(Dairy.AGED_CHEESE.get())));
        helper.assertTrue(recipes.getRecipeFor(RecipeType.CRAFTING, carbonara, helper.getLevel())
                        .map(recipe -> recipe.value().assemble(carbonara, helper.getLevel().registryAccess()).is(PastaMaking.CARBONARA.get())).orElse(false),
                "pasta, an egg, pork and cheese should make Carbonara");
        CraftingInput noodles = CraftingInput.of(2, 1, List.of(new ItemStack(PastaMaking.NOODLES.get()), new ItemStack(Dairy.BUTTER.get())));
        boolean butterIsButter = new ItemStack(Dairy.BUTTER.get()).is(ModTags.Items.BUTTER);
        helper.assertTrue(butterIsButter, "our butter is butter");
        helper.assertTrue(recipes.getRecipeFor(RecipeType.CRAFTING, noodles, helper.getLevel())
                        .map(recipe -> recipe.value().assemble(noodles, helper.getLevel().registryAccess()).is(PastaMaking.BUTTERED_NOODLES.get())).orElse(false),
                "noodles and butter should make Buttered Noodles");
        helper.succeed();
    }
}
