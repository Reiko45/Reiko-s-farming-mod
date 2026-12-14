package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.butchery.Butchery;
import io.github.reiko45.reikosfarming.canning.Canning;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.sandwich.SandwichBoardBlockEntity;
import io.github.reiko45.reikosfarming.sandwich.SandwichContents;
import io.github.reiko45.reikosfarming.sandwich.SandwichItem;
import io.github.reiko45.reikosfarming.sandwich.Sandwiches;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the Sandwich Board and the sandwiches built on it. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SandwichTests {
    /** The board sits on a stone block at the floor of the test. */
    private static final BlockPos BOARD = new BlockPos(2, 2, 2);

    private SandwichTests() {
    }

    private static SandwichBoardBlockEntity placeBoard(GameTestHelper helper) {
        helper.setBlock(BOARD.below(), Blocks.STONE);
        helper.setBlock(BOARD, Sandwiches.SANDWICH_BOARD.get());
        return helper.getBlockEntity(BOARD);
    }

    private static void use(GameTestHelper helper, Player player, ItemStack held) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        helper.useBlock(BOARD, player);
    }

    private static boolean named(Component name, String key) {
        return name.getContents() instanceof TranslatableContents contents && contents.getKey().equals("item.reikosfarming.sandwich." + key);
    }

    private static FoodProperties food(Item item) {
        return item.getDefaultInstance().get(DataComponents.FOOD);
    }

    @GameTest(template = "empty")
    public static void aSandwichIsBuiltLayerByLayer(GameTestHelper helper) {
        SandwichBoardBlockEntity board = placeBoard(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        use(helper, player, new ItemStack(Dairy.AGED_CHEESE.get()));
        helper.assertTrue(board.isEmpty(), "a sandwich starts with bread, not cheese");
        use(helper, player, new ItemStack(Items.BREAD));
        use(helper, player, new ItemStack(Canning.BERRY_JAM.get()));
        helper.assertTrue(board.layerCount() == 1, "jam is a spread for toast, not a sandwich filling");
        use(helper, player, new ItemStack(Dairy.AGED_CHEESE.get()));
        use(helper, player, new ItemStack(Butchery.COOKED_BACON.get()));
        helper.assertTrue(board.layerCount() == 3, "bread, cheese and bacon are on the board, got " + board.layerCount());

        use(helper, player, ItemStack.EMPTY);
        helper.assertTrue(board.isEmpty(), "an empty hand closes the sandwich and takes it");
        ItemStack sandwich = player.getInventory().items.stream().filter(stack -> stack.is(Sandwiches.SANDWICH.get())).findFirst()
                .orElse(ItemStack.EMPTY);
        SandwichContents contents = SandwichItem.contentsOf(sandwich);
        helper.assertTrue(contents != null && contents.bread() == Items.BREAD && !contents.toasted()
                        && contents.fillings().equals(List.of(Dairy.AGED_CHEESE.get(), Butchery.COOKED_BACON.get())),
                "the sandwich keeps what went in it, got " + contents);
        helper.assertTrue(named(sandwich.getHoverName(), "two"), "it's named after its two fillings, got " + sandwich.getHoverName());

        int nutrition = food(Items.BREAD).nutrition() + food(Dairy.AGED_CHEESE.get()).nutrition()
                + food(Butchery.COOKED_BACON.get()).nutrition() + 1;
        FoodProperties eaten = sandwich.get(DataComponents.FOOD);
        helper.assertTrue(eaten != null && eaten.nutrition() == nutrition,
                "it fills as much as its parts and one more for two fillings: " + nutrition + ", got " + eaten);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sneakingTakesTheTopLayerBack(GameTestHelper helper) {
        SandwichBoardBlockEntity board = placeBoard(helper);
        board.add(new ItemStack(Items.BREAD));
        board.add(new ItemStack(Items.CARROT));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        use(helper, player, ItemStack.EMPTY);
        helper.assertTrue(board.layerCount() == 1 && player.getInventory().countItem(Items.CARROT) == 1, "the carrot comes back off");

        // With only bread left, an empty hand takes the bread back even standing up.
        player.setShiftKeyDown(false);
        use(helper, player, ItemStack.EMPTY);
        helper.assertTrue(board.isEmpty() && player.getInventory().countItem(Items.BREAD) == 1, "the bread comes back off");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aBoardHoldsSixFillings(GameTestHelper helper) {
        SandwichBoardBlockEntity board = placeBoard(helper);
        board.add(new ItemStack(Items.BREAD));
        for (int i = 0; i < SandwichContents.MAX; i++) {
            helper.assertTrue(board.add(new ItemStack(Dairy.AGED_CHEESE.get())), "filling " + (i + 1) + " goes on");
        }
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        use(helper, player, new ItemStack(Items.COOKED_BEEF, 2));
        helper.assertTrue(board.fillingCount() == SandwichContents.MAX && player.getMainHandItem().getCount() == 2,
                "a seventh filling doesn't fit");

        FoodProperties food = board.contents().food();
        helper.assertTrue(food.nutrition() <= SandwichContents.MAX_NUTRITION && food.saturation() <= food.nutrition() * 2.0F,
                "even a tall sandwich has a limit, got " + food);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sandwichesAreNamedForWhatsInThem(GameTestHelper helper) {
        Item cheese = Dairy.AGED_CHEESE.get();
        Item bacon = Butchery.COOKED_BACON.get();
        helper.assertTrue(named(new SandwichContents(Items.BREAD, List.of(cheese), false).name(), "one"), "one filling, named after it");
        helper.assertTrue(named(new SandwichContents(Items.BREAD, List.of(cheese, Items.CARROT, Items.BEETROOT), false).name(), "stacked"),
                "three different fillings make a Stacked Sandwich");
        helper.assertTrue(named(new SandwichContents(Items.BREAD, List.of(cheese, cheese), true).name(), "grilled_cheese"),
                "toasted, just cheese, is a Grilled Cheese");
        helper.assertTrue(named(new SandwichContents(Items.BREAD, List.of(cheese, bacon, Items.CARROT), true).name(), "club"),
                "toasted with a meat and three fillings is a Club Sandwich");
        helper.assertTrue(named(new SandwichContents(Items.BREAD, List.of(Items.CARROT), true).name(), "toasted"),
                "other toasted sandwiches say so");
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            Item lettuce = MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "lettuceitem");
            Item tomato = MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "tomatoitem");
            helper.assertTrue(named(new SandwichContents(Items.BREAD, List.of(bacon, lettuce, tomato), false).name(), "blt"),
                    "bacon, lettuce and tomato make a BLT");
        }

        // A sandwich made on toast is a toasted one.
        SandwichBoardBlockEntity board = placeBoard(helper);
        board.add(new ItemStack(ToastTests.toastItem()));
        board.add(new ItemStack(cheese));
        helper.assertTrue(named(board.finish().getHoverName(), "grilled_cheese"), "cheese on toast is a Grilled Cheese");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void breakingTheBoardDropsWhatsOnIt(GameTestHelper helper) {
        SandwichBoardBlockEntity board = placeBoard(helper);
        board.add(new ItemStack(Items.BREAD));
        board.add(new ItemStack(Dairy.AGED_CHEESE.get()));
        helper.getLevel().destroyBlock(helper.absolutePos(BOARD), true);
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds());
        helper.assertTrue(drops.stream().anyMatch(drop -> drop.getItem().is(Items.BREAD)), "the bread should drop");
        helper.assertTrue(drops.stream().anyMatch(drop -> drop.getItem().is(Dairy.AGED_CHEESE.get())), "the cheese should drop");
        helper.assertTrue(drops.stream().anyMatch(drop -> drop.getItem().is(Sandwiches.SANDWICH_BOARD_ITEM.get())),
                "the board itself should drop");
        drops.forEach(ItemEntity::discard);
        helper.succeed();
    }
}
