package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.smokehouse.Smokehouse;
import io.github.reiko45.reikosfarming.smokehouse.SmokehouseBlock;
import io.github.reiko45.reikosfarming.smokehouse.SmokehouseBlockEntity;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.ItemTags;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/** Tests for the Smokehouse, its recipes and the smoked food. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SmokehouseTests {
    /** The Smokehouse stands on a campfire at the floor of the test. */
    private static final BlockPos SMOKEHOUSE = new BlockPos(2, 2, 2);
    private static final BlockPos FIRE = SMOKEHOUSE.below();

    /** What each raw meat and fish smokes into. */
    private static Map<Item, Item> smokesInto() {
        return Map.of(
                Items.PORKCHOP, Smokehouse.SMOKED_HAM.get(),
                Items.BEEF, Smokehouse.SMOKED_BRISKET.get(),
                Items.CHICKEN, Smokehouse.SMOKED_CHICKEN.get(),
                Items.MUTTON, Smokehouse.SMOKED_MUTTON.get(),
                Items.RABBIT, Smokehouse.SMOKED_RABBIT.get(),
                Items.COD, Smokehouse.SMOKED_COD.get(),
                Items.SALMON, Smokehouse.SMOKED_SALMON.get(),
                Items.TROPICAL_FISH, Smokehouse.SMOKED_FISH.get());
    }

    /** The cooked food each smoked food should beat. */
    private static Map<Item, Item> cooked() {
        return Map.of(
                Smokehouse.SMOKED_HAM.get(), Items.COOKED_PORKCHOP,
                Smokehouse.SMOKED_BRISKET.get(), Items.COOKED_BEEF,
                Smokehouse.SMOKED_CHICKEN.get(), Items.COOKED_CHICKEN,
                Smokehouse.SMOKED_MUTTON.get(), Items.COOKED_MUTTON,
                Smokehouse.SMOKED_RABBIT.get(), Items.COOKED_RABBIT,
                Smokehouse.SMOKED_COD.get(), Items.COOKED_COD,
                Smokehouse.SMOKED_SALMON.get(), Items.COOKED_SALMON);
    }

    private SmokehouseTests() {
    }

    @GameTest(template = "empty")
    public static void porkSmokesIntoHamOverACampfire(GameTestHelper helper) {
        SmokehouseBlockEntity smokehouse = placeSmokehouse(helper, true);
        helper.assertTrue(smokehouse.hang(new ItemStack(Items.PORKCHOP)), "a porkchop should hang in the smokehouse");
        int time = smokingTime(helper, smokehouse, new ItemStack(Items.PORKCHOP));
        helper.assertTrue(time > 200, "smoking should take a while, not seconds like a Smoker: " + time);

        smokehouse.smoke(time - SmokehouseBlockEntity.STEP);
        helper.assertTrue(smokehouse.isSmoking(0), "the porkchop should still be smoking");
        helper.assertTrue(helper.getBlockState(SMOKEHOUSE).getValue(SmokehouseBlock.SMOKING), "smoke should rise while it smokes");
        helper.assertTrue(smokehouse.takeSmoked().isEmpty(), "nothing has smoked yet, so nothing comes down");

        smokehouse.smoke(SmokehouseBlockEntity.STEP);
        helper.assertTrue(smokehouse.items().get(0).is(Smokehouse.SMOKED_HAM.get()) && smokehouse.isSmoked(0), "the porkchop should be Smoked Ham now");
        helper.assertFalse(helper.getBlockState(SMOKEHOUSE).getValue(SmokehouseBlock.SMOKING), "the smoke should stop once nothing is left smoking");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyMeatAndPondFishSmokes(GameTestHelper helper) {
        SmokehouseBlockEntity smokehouse = placeSmokehouse(helper, true);
        smokesInto().forEach((raw, smoked) -> {
            helper.assertTrue(smokehouse.hang(new ItemStack(raw)), raw + " should hang in the smokehouse");
            smokehouse.smoke(smokingTime(helper, smokehouse, new ItemStack(raw)));
            List<ItemStack> down = smokehouse.takeSmoked();
            helper.assertTrue(down.size() == 1 && down.getFirst().is(smoked), raw + " should smoke into " + smoked + ", got " + down);
        });
        helper.assertFalse(smokehouse.canSmoke(new ItemStack(Items.PUFFERFISH)), "smoking doesn't make a pufferfish safe to eat");
        helper.assertFalse(smokehouse.canSmoke(new ItemStack(Items.COOKED_PORKCHOP)), "cooked meat doesn't go in the smokehouse");
        helper.assertFalse(smokehouse.canSmoke(new ItemStack(Smokehouse.SMOKED_HAM.get())), "Smoked Ham doesn't smoke again");
        helper.assertFalse(smokehouse.hang(new ItemStack(Items.DIRT)), "dirt shouldn't hang in the smokehouse");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nothingSmokesWithoutALitFire(GameTestHelper helper) {
        SmokehouseBlockEntity smokehouse = placeSmokehouse(helper, false);
        helper.assertTrue(smokehouse.hang(new ItemStack(Items.BEEF)), "beef should hang even with the fire out");
        int time = smokingTime(helper, smokehouse, new ItemStack(Items.BEEF));
        smokehouse.smoke(time);
        helper.assertTrue(smokehouse.isSmoking(0) && smokehouse.items().get(0).is(Items.BEEF), "beef over a cold campfire shouldn't smoke");
        helper.assertFalse(helper.getBlockState(SMOKEHOUSE).getValue(SmokehouseBlock.SMOKING), "no smoke should rise with the fire out");

        // A soul campfire two blocks down does it too.
        helper.setBlock(FIRE, Blocks.AIR);
        helper.setBlock(FIRE.below(), Blocks.SOUL_CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        helper.assertTrue(SmokehouseBlockEntity.hasSmoke(helper.getLevel(), helper.absolutePos(SMOKEHOUSE)),
                "a lit soul campfire two blocks down should fill the smokehouse with smoke");
        smokehouse.smoke(time);
        helper.assertTrue(smokehouse.items().get(0).is(Smokehouse.SMOKED_BRISKET.get()), "the beef should smoke once there's smoke");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void smokedFoodKeepsYouFullLongerThanCooked(GameTestHelper helper) {
        cooked().forEach((smoked, cooked) -> {
            FoodProperties smokedFood = smoked.getDefaultInstance().get(DataComponents.FOOD);
            FoodProperties cookedFood = cooked.getDefaultInstance().get(DataComponents.FOOD);
            helper.assertTrue(smokedFood != null && cookedFood != null, smoked + " and " + cooked + " should both be food");
            helper.assertTrue(smokedFood.nutrition() >= cookedFood.nutrition(), smoked + " should fill at least as much as " + cooked);
            helper.assertTrue(smokedFood.saturation() >= cookedFood.saturation() * 1.4F,
                    smoked + " should keep you full much longer than " + cooked + ": " + smokedFood.saturation() + " vs " + cookedFood.saturation());
        });
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void smokehouseHoldsSixAndRightClickHangsAndTakesDown(GameTestHelper helper) {
        SmokehouseBlockEntity smokehouse = placeSmokehouse(helper, true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SALMON, 8));
        for (int i = 0; i < SmokehouseBlockEntity.SLOTS + 1; i++) {
            helper.useBlock(SMOKEHOUSE, player);
        }
        helper.assertTrue(smokehouse.smokingCount() == SmokehouseBlockEntity.SLOTS, "six salmon should hang, " + smokehouse.smokingCount());
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "the seventh click shouldn't take a salmon, holding " + player.getMainHandItem());

        smokehouse.smoke(smokingTime(helper, smokehouse, new ItemStack(Items.SALMON)));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.getInventory().clearContent();
        helper.useBlock(SMOKEHOUSE, player);
        helper.assertTrue(player.getInventory().countItem(Smokehouse.SMOKED_SALMON.get()) == SmokehouseBlockEntity.SLOTS,
                "an empty hand should take down all six Smoked Salmon");
        helper.assertTrue(smokehouse.freeSlot() == 0, "the smokehouse should be empty again");

        // Sneaking with an empty hand takes down what is still smoking too.
        player.getInventory().clearContent();
        helper.assertTrue(smokehouse.hang(new ItemStack(Items.MUTTON)), "mutton should hang");
        player.setShiftKeyDown(true);
        helper.useBlock(SMOKEHOUSE, player);
        helper.assertTrue(smokehouse.smokingCount() == 0 && player.getInventory().countItem(Items.MUTTON) == 1,
                "sneaking should take the raw mutton back down");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersHangMeatAndTakeSmokedFoodOut(GameTestHelper helper) {
        SmokehouseBlockEntity smokehouse = placeSmokehouse(helper, true);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(SMOKEHOUSE), Direction.UP);
        helper.assertTrue(handler != null, "hoppers should reach the smokehouse");
        ItemStack rest = handler.insertItem(0, new ItemStack(Items.COD, 5), false);
        helper.assertTrue(rest.getCount() == 4 && smokehouse.items().get(0).is(Items.COD), "one cod per hook should go in");
        helper.assertTrue(handler.insertItem(1, new ItemStack(Items.STICK), false).getCount() == 1, "a stick shouldn't go in");
        helper.assertTrue(handler.extractItem(0, 1, false).isEmpty(), "a hopper shouldn't take the cod before it smokes");

        smokehouse.smoke(smokingTime(helper, smokehouse, new ItemStack(Items.COD)));
        ItemStack out = handler.extractItem(0, 1, false);
        helper.assertTrue(out.is(Smokehouse.SMOKED_COD.get()), "a hopper should take the Smoked Cod out, got " + out);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void breakingTheSmokehouseDropsWhatHangsInIt(GameTestHelper helper) {
        SmokehouseBlockEntity smokehouse = placeSmokehouse(helper, true);
        smokehouse.hang(new ItemStack(Items.RABBIT));
        smokehouse.hang(new ItemStack(Items.CHICKEN));
        helper.getLevel().destroyBlock(helper.absolutePos(SMOKEHOUSE), true);
        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds());
        helper.assertTrue(drops.stream().anyMatch(drop -> drop.getItem().is(Items.RABBIT)), "the rabbit should drop");
        helper.assertTrue(drops.stream().anyMatch(drop -> drop.getItem().is(Items.CHICKEN)), "the chicken should drop");
        helper.assertTrue(drops.stream().anyMatch(drop -> drop.getItem().is(Smokehouse.SMOKEHOUSE_ITEM.get())), "the smokehouse itself should drop");
        drops.forEach(ItemEntity::discard);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void smokedFoodJoinsCookedFoodTags(GameTestHelper helper) {
                Smokehouse.SMOKED_MEAT.forEach(item -> helper.assertTrue(item.toStack().is(Tags.Items.FOODS_COOKED_MEAT),
                item.getId() + " should count as cooked meat"));
                Smokehouse.SMOKED_FISHES.forEach(item -> helper.assertTrue(item.toStack().is(Tags.Items.FOODS_COOKED_FISH),
                item.getId() + " should count as cooked fish"));
        helper.assertTrue(Smokehouse.SMOKED_HAM.toStack().is(ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "cookedpork"))),
                "Smoked Ham should be in HarvestCraft's cooked pork tag");
        helper.succeed();
    }

    /** A smokehouse at {@link #SMOKEHOUSE} on a campfire, lit or not. */
    private static SmokehouseBlockEntity placeSmokehouse(GameTestHelper helper, boolean lit) {
        helper.setBlock(FIRE, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, lit));
        helper.setBlock(SMOKEHOUSE, Smokehouse.SMOKEHOUSE.get());
        return helper.getBlockEntity(SMOKEHOUSE);
    }

    private static int smokingTime(GameTestHelper helper, SmokehouseBlockEntity smokehouse, ItemStack stack) {
        return smokehouse.recipeFor(stack)
                .orElseThrow(() -> new AssertionError(stack + " should have a smokehouse recipe"))
                .value()
                .getCookingTime();
    }
}
