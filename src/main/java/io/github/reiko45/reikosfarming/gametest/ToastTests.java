package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breadbox.BreadBoxes;
import io.github.reiko45.reikosfarming.breadbox.Staleness;
import io.github.reiko45.reikosfarming.canning.Canning;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.sandwich.SandwichContents;
import io.github.reiko45.reikosfarming.sandwich.SandwichItem;
import io.github.reiko45.reikosfarming.spice.SpiceGarden;
import io.github.reiko45.reikosfarming.toast.ToasterRackBlock;
import io.github.reiko45.reikosfarming.toast.ToasterRackBlockEntity;
import io.github.reiko45.reikosfarming.toast.ToastingRecipe;
import io.github.reiko45.reikosfarming.toast.Toasting;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for the Toaster Rack, toast and its toppings. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ToastTests {
    /** The rack stands on a campfire at the floor of the test. */
    private static final BlockPos RACK = new BlockPos(2, 2, 2);
    private static final BlockPos FIRE = RACK.below();

    private ToastTests() {
    }

    /** HarvestCraft's Toast when Food Core is there, otherwise this mod's. */
    static Item toastItem() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)
                ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "toastitem")
                : Toasting.TOAST.get();
    }

    private static ToasterRackBlockEntity placeRack(GameTestHelper helper, boolean lit) {
        helper.setBlock(FIRE, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, lit));
        helper.setBlock(RACK, Toasting.TOASTER_RACK.get());
        return helper.getBlockEntity(RACK);
    }

    @GameTest(template = "empty")
    public static void aLoafToastsIntoTwoSlicesOverACampfire(GameTestHelper helper) {
        ToasterRackBlockEntity rack = placeRack(helper, true);
        helper.assertTrue(rack.put(new ItemStack(Items.BREAD)), "a loaf should lean on the rack");
        helper.assertFalse(rack.put(new ItemStack(Items.STICK)), "a stick doesn't toast");
        helper.assertTrue(rack.canToast(new ItemStack(BreadBoxes.STALE_BREAD.get())), "stale bread toasts as well as fresh");
        helper.assertFalse(Staleness.goesStale(new ItemStack(toastItem())), "toast is dry already: it doesn't go stale");

        rack.toast(ToastingRecipe.DEFAULT_TIME - ToasterRackBlockEntity.STEP);
        helper.assertTrue(rack.isToasting(0), "the loaf should still be toasting");
        helper.assertTrue(helper.getBlockState(RACK).getValue(ToasterRackBlock.TOASTING), "the rack shows it's toasting");
        helper.assertTrue(rack.takeToasted().isEmpty(), "nothing has toasted yet, so nothing comes off");

        rack.toast(ToasterRackBlockEntity.STEP);
        List<ItemStack> taken = rack.takeToasted();
        helper.assertTrue(taken.size() == 1 && taken.get(0).is(toastItem()) && taken.get(0).getCount() == 2,
                "a loaf toasts into two slices of toast, got " + taken);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nothingToastsWithoutALitFire(GameTestHelper helper) {
        ToasterRackBlockEntity rack = placeRack(helper, false);
        rack.put(new ItemStack(Items.BREAD));
        rack.toast(ToastingRecipe.DEFAULT_TIME * 3);
        helper.assertTrue(rack.isToasting(0) && rack.items().get(0).is(Items.BREAD), "bread over a cold campfire shouldn't toast");
        helper.assertFalse(helper.getBlockState(RACK).getValue(ToasterRackBlock.TOASTING), "a rack over a cold fire isn't toasting");

        // A lit furnace below works as well as a campfire.
        helper.setBlock(FIRE, Blocks.FURNACE.defaultBlockState().setValue(AbstractFurnaceBlock.LIT, true));
        rack.toast(ToastingRecipe.DEFAULT_TIME);
        helper.assertTrue(rack.items().get(0).is(toastItem()), "the bread should toast over a lit furnace, got " + rack.items().get(0));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void toastLeftOverTheFireBurns(GameTestHelper helper) {
        ToasterRackBlockEntity rack = placeRack(helper, true);
        rack.put(new ItemStack(Items.BREAD));
        rack.toast(ToastingRecipe.DEFAULT_TIME);
        int burnTime = ToasterRackBlockEntity.burnTime();
        helper.assertTrue(burnTime > 0, "toast burns by default");

        rack.toast(burnTime - ToasterRackBlockEntity.STEP);
        helper.assertTrue(rack.items().get(0).is(toastItem()), "the toast hasn't burnt yet, got " + rack.items().get(0));
        rack.toast(ToasterRackBlockEntity.STEP);
        ItemStack burnt = rack.items().get(0);
        helper.assertTrue(burnt.is(Toasting.BURNT_TOAST.get()) && burnt.getCount() == 2, "both slices burn, got " + burnt);

        // Burnt toast stays burnt toast, and the rack stops working.
        rack.toast(burnTime * 2);
        helper.assertTrue(rack.items().get(0).is(Toasting.BURNT_TOAST.get()), "burnt toast doesn't change any more");
        helper.assertFalse(helper.getBlockState(RACK).getValue(ToasterRackBlock.TOASTING), "nothing left to toast or burn");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theRackHoldsFourAndRightClickTakesToastOff(GameTestHelper helper) {
        ToasterRackBlockEntity rack = placeRack(helper, true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD, 6));
        for (int i = 0; i < ToasterRackBlockEntity.SLOTS + 1; i++) {
            helper.useBlock(RACK, player);
        }
        helper.assertTrue(rack.toastingCount() == ToasterRackBlockEntity.SLOTS, "four loaves lean on the rack, one a side");
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "the fifth loaf stays in hand, got " + player.getMainHandItem());

        rack.toast(ToastingRecipe.DEFAULT_TIME);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(RACK, player);
        helper.assertTrue(rack.toastedCount() == 0 && rack.freeSlot() == 0, "right-click takes all the toast off");
        int slices = player.getInventory().countItem(toastItem());
        helper.assertTrue(slices == ToasterRackBlockEntity.SLOTS * 2, "the player gets two slices a loaf, got " + slices);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersLeanBreadOnAndTakeToastOff(GameTestHelper helper) {
        ToasterRackBlockEntity rack = placeRack(helper, true);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(RACK), Direction.UP);
        helper.assertTrue(handler != null, "hoppers should reach the rack");
        ItemStack rest = handler.insertItem(0, new ItemStack(Items.BREAD, 3), false);
        helper.assertTrue(rest.getCount() == 2 && rack.items().get(0).is(Items.BREAD), "one loaf per side goes in");
        helper.assertTrue(handler.insertItem(1, new ItemStack(Items.STICK), false).getCount() == 1, "a stick shouldn't go in");
        helper.assertTrue(handler.extractItem(0, 1, false).isEmpty(), "a hopper shouldn't take the bread before it toasts");

        rack.toast(ToastingRecipe.DEFAULT_TIME);
        ItemStack out = handler.extractItem(0, 2, false);
        helper.assertTrue(out.is(toastItem()) && out.getCount() == 2, "a hopper takes the toast off, got " + out);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aCheeseSandwichToastsIntoAGrilledCheese(GameTestHelper helper) {
        ToasterRackBlockEntity rack = placeRack(helper, true);
        Item cheese = Dairy.AGED_CHEESE.get();
        ItemStack sandwich = new SandwichContents(Items.BREAD, List.of(cheese, cheese), false).toStack();
        int nutrition = sandwich.get(DataComponents.FOOD).nutrition();
        helper.assertTrue(rack.put(sandwich), "a sandwich toasts on the rack");
        rack.toast(ToasterRackBlockEntity.SANDWICH_TIME);

        ItemStack grilled = rack.items().get(0);
        SandwichContents contents = SandwichItem.contentsOf(grilled);
        helper.assertTrue(contents != null && contents.toasted() && contents.fillings().equals(List.of(cheese, cheese)),
                "the sandwich is toasted with its fillings kept, got " + contents);
        helper.assertTrue(grilled.getHoverName().getContents() instanceof TranslatableContents name
                        && name.getKey().equals("item.reikosfarming.sandwich.grilled_cheese"),
                "a toasted cheese sandwich is a Grilled Cheese, got " + grilled.getHoverName());
        helper.assertTrue(grilled.get(DataComponents.FOOD).nutrition() == nutrition + 1, "toasting makes it a little more filling");
        helper.assertFalse(rack.canToast(grilled), "a toasted sandwich doesn't toast again");

        // Sandwiches don't burn: only toast does.
        rack.toast(ToasterRackBlockEntity.burnTime() * 2);
        helper.assertTrue(SandwichItem.contentsOf(rack.items().get(0)) != null, "the grilled cheese doesn't burn");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void toastIsButteredJammedOrHoneyed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack toast = new ItemStack(toastItem());
        ItemStack butter = new ItemStack(CulturedDairyTests.butterItem());
        assertCrafts(helper, level, Toasting.BUTTERED_TOAST.get(), toast, butter);
        assertCrafts(helper, level, Toasting.JAM_TOAST.get(), toast, new ItemStack(Canning.BERRY_JAM.get()));
        assertCrafts(helper, level, Toasting.HONEY_TOAST.get(), toast, new ItemStack(Items.HONEY_BOTTLE));
        Item cinnamonToast = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED)
                ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "cinnamontoastitem") : Toasting.CINNAMON_TOAST.get();
        assertCrafts(helper, level, cinnamonToast, toast, butter, new ItemStack(SpiceGarden.GROUND_CINNAMON.get()),
                new ItemStack(Items.SUGAR));
        helper.assertFalse(new ItemStack(Toasting.BURNT_TOAST.get()).is(Toasting.C_TOAST), "burnt toast isn't toast to spread on");
        helper.succeed();
    }

    private static void assertCrafts(GameTestHelper helper, ServerLevel level, Item result, ItemStack... ingredients) {
        ItemStack crafted = CulturedDairyTests.craft(level, ingredients);
        helper.assertTrue(crafted.is(result), "should make " + result + ", got " + crafted);
    }
}
