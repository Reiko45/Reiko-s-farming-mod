package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.bakery.BakeryOvenBlockEntity;
import io.github.reiko45.reikosfarming.breadbox.BreadBoxes;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.drying.Drying;
import io.github.reiko45.reikosfarming.florist.Floristry;
import io.github.reiko45.reikosfarming.holiday.GarlandBlock;
import io.github.reiko45.reikosfarming.holiday.Holiday;
import io.github.reiko45.reikosfarming.holiday.HolidayBreads;
import io.github.reiko45.reikosfarming.holiday.KingCakeBlock;
import io.github.reiko45.reikosfarming.proofing.Proofing;
import io.github.reiko45.reikosfarming.sourdough.Sourdough;
import io.github.reiko45.reikosfarming.spice.SpiceGarden;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.time.LocalDate;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Tests for the holiday breads: their seasons by the calendar, festive decorations, the King Cake and its baby, and their doughs. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HolidayBreadTests {
    private static final BlockPos OVEN = new BlockPos(2, 1, 2);
    private static final LocalDate SUMMER = LocalDate.of(2026, 7, 14);

    private HolidayBreadTests() {
    }

    @GameTest(template = "empty")
    public static void theHolidaysFollowTheCalendar(GameTestHelper helper) {
        helper.assertTrue(Holiday.easter(2026).equals(LocalDate.of(2026, 4, 5)), "Easter 2026 is 5 April, got " + Holiday.easter(2026));
        helper.assertTrue(Holiday.easter(2027).equals(LocalDate.of(2027, 3, 28)), "Easter 2027 is 28 March, got " + Holiday.easter(2027));
        helper.assertTrue(Holiday.easter(2038).equals(LocalDate.of(2038, 4, 25)), "Easter 2038 is 25 April, got " + Holiday.easter(2038));
        helper.assertTrue(Holiday.mardiGras(2027).equals(LocalDate.of(2027, 2, 9)), "Mardi Gras 2027 is 9 February, got " + Holiday.mardiGras(2027));
        assertSeason(helper, Holiday.CHRISTMAS, LocalDate.of(2026, 11, 30), false);
        assertSeason(helper, Holiday.CHRISTMAS, LocalDate.of(2026, 12, 1), true);
        assertSeason(helper, Holiday.CHRISTMAS, LocalDate.of(2026, 12, 25), true);
        assertSeason(helper, Holiday.CHRISTMAS, LocalDate.of(2027, 1, 6), true);
        assertSeason(helper, Holiday.CHRISTMAS, LocalDate.of(2027, 1, 7), false);
        assertSeason(helper, Holiday.CARNIVAL, LocalDate.of(2027, 1, 5), false);
        assertSeason(helper, Holiday.CARNIVAL, LocalDate.of(2027, 1, 6), true);
        assertSeason(helper, Holiday.CARNIVAL, LocalDate.of(2027, 2, 9), true);
        assertSeason(helper, Holiday.CARNIVAL, LocalDate.of(2027, 2, 10), false);
        assertSeason(helper, Holiday.CARNIVAL, LocalDate.of(2026, 12, 14), false);
        assertSeason(helper, Holiday.EASTER, LocalDate.of(2027, 2, 9), false);
        assertSeason(helper, Holiday.EASTER, LocalDate.of(2027, 2, 10), true);
        assertSeason(helper, Holiday.EASTER, LocalDate.of(2027, 3, 29), true);
        assertSeason(helper, Holiday.EASTER, LocalDate.of(2027, 3, 30), false);
        assertSeason(helper, Holiday.EASTER, SUMMER, false);

        helper.assertTrue(Holiday.of(new ItemStack(HolidayBreads.STOLLEN.get())).orElse(null) == Holiday.CHRISTMAS, "stollen is for Christmas");
        helper.assertTrue(Holiday.of(new ItemStack(HolidayBreads.HOT_CROSS_BUN.get())).orElse(null) == Holiday.EASTER, "hot cross buns are for Easter");
        helper.assertTrue(Holiday.of(new ItemStack(HolidayBreads.KING_CAKE_ITEM.get())).orElse(null) == Holiday.CARNIVAL, "king cake is for Carnival");
        helper.assertTrue(Holiday.of(new ItemStack(Items.BREAD)).isEmpty(), "plain bread bakes any time");
        helper.succeed();
    }

    private static void assertSeason(GameTestHelper helper, Holiday holiday, LocalDate date, boolean expected) {
        helper.assertTrue(holiday.inSeason(date) == expected, holiday + " should " + (expected ? "" : "not ") + "be in season on " + date);
    }

    private static BakeryOvenBlockEntity oven(GameTestHelper helper, Item dough, int count) {
        helper.setBlock(OVEN, Bakery.BAKERY_OVEN.get());
        BakeryOvenBlockEntity oven = helper.getBlockEntity(OVEN);
        ItemStackHandler items = oven.getItems();
        helper.assertTrue(items.insertItem(0, new ItemStack(dough, count), false).isEmpty(), "the dough goes in");
        helper.assertTrue(items.insertItem(BakeryOvenBlockEntity.FUEL, new ItemStack(Items.COAL, 4), false).isEmpty(), "coal goes in the firebox");
        return oven;
    }

    private static void bake(BakeryOvenBlockEntity oven, int ticks) {
        for (int i = 0; i < ticks; i++) {
            oven.tick();
        }
    }

    private static int countOnShelves(BakeryOvenBlockEntity oven, Item item) {
        int count = 0;
        for (int slot = BakeryOvenBlockEntity.FIRST_OUTPUT; slot < BakeryOvenBlockEntity.SLOTS; slot++) {
            ItemStack stack = oven.getItems().getStackInSlot(slot);
            if (stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    @GameTest(template = "empty")
    public static void stollenBakesOnlyAtChristmas(GameTestHelper helper) {
        try {
            HolidayBreads.setToday(SUMMER);
            BakeryOvenBlockEntity oven = oven(helper, HolidayBreads.STOLLEN_DOUGH.get(), 2);
            bake(oven, 1);
            helper.assertTrue(!oven.isBaking() && oven.getStatus() == BakeryOvenBlockEntity.Status.OUT_OF_SEASON,
                    "stollen doesn't bake in July, is " + oven.getStatus());
            helper.assertTrue(oven.shownItem().is(HolidayBreads.STOLLEN.get()) && oven.shownItem().getCount() == 2,
                    "it shows what it would bake, shows " + oven.shownItem());
            helper.assertTrue(oven.getItems().getStackInSlot(0).getCount() == 2, "the dough waits in the grid");
            bake(oven, BakeryOvenBlockEntity.SEASON_CHECK_TICKS * 2);
            helper.assertFalse(oven.isBaking(), "and keeps waiting");

            // Then it's Christmastime: within a second the oven sees it and bakes.
            HolidayBreads.setToday(LocalDate.of(2026, 12, 14));
            bake(oven, BakeryOvenBlockEntity.SEASON_CHECK_TICKS);
            helper.assertTrue(oven.isBaking() && oven.bakingResult().is(HolidayBreads.STOLLEN.get()),
                    "in December the stollen bakes, is " + oven.getStatus() + " baking " + oven.bakingResult());
            bake(oven, oven.getBakeTime());
            helper.assertTrue(countOnShelves(oven, HolidayBreads.STOLLEN.get()) == 2, "two stollen come out");

            // Hot cross buns wait for Lent, then come out four from a dough.
            oven.getItems().insertItem(0, new ItemStack(HolidayBreads.HOT_CROSS_BUN_DOUGH.get()), false);
            bake(oven, 1);
            helper.assertTrue(oven.getStatus() == BakeryOvenBlockEntity.Status.OUT_OF_SEASON, "no hot cross buns at Christmas");
            HolidayBreads.setToday(LocalDate.of(2027, 3, 26));
            bake(oven, BakeryOvenBlockEntity.SEASON_CHECK_TICKS);
            helper.assertTrue(oven.isBaking() && oven.bakingResult().is(HolidayBreads.HOT_CROSS_BUN.get()) && oven.bakingResult().getCount() == 4,
                    "on Good Friday a dough bakes four hot cross buns, baking " + oven.bakingResult());
        } finally {
            HolidayBreads.setToday(null);
        }
        helper.succeed();
    }

    /** Hangs a garland of {@code holiday} on the wall at z 4, at {@code x}. */
    private static void hang(GameTestHelper helper, Holiday holiday, int x) {
        BlockState garland = HolidayBreads.GARLANDS.get(holiday).get().defaultBlockState().setValue(GarlandBlock.FACING, Direction.NORTH);
        helper.setBlock(new BlockPos(x, 2, 3), garland);
    }

    @GameTest(template = "empty")
    public static void festiveDecorationsBakeThemAnyTime(GameTestHelper helper) {
        try {
            HolidayBreads.setToday(SUMMER);
            for (int x = 0; x < 5; x++) {
                for (int y = 1; y < 4; y++) {
                    helper.setBlock(new BlockPos(x, y, 4), Blocks.STONE);
                }
            }
            BakeryOvenBlockEntity oven = oven(helper, HolidayBreads.KING_CAKE_RING.get(), 1);
            bake(oven, 1);
            helper.assertTrue(oven.getStatus() == BakeryOvenBlockEntity.Status.OUT_OF_SEASON, "no king cake in July, is " + oven.getStatus());
            helper.assertTrue(HolidayBreads.decorationsNeeded() == 3, "three decorations are needed by default");

            hang(helper, Holiday.CARNIVAL, 1);
            hang(helper, Holiday.CARNIVAL, 2);
            hang(helper, Holiday.CHRISTMAS, 3);
            helper.assertTrue(helper.getBlockState(new BlockPos(1, 2, 3)).is(HolidayBreads.CARNIVAL_GARLAND.get()), "the garland hangs on the wall");
            bake(oven, BakeryOvenBlockEntity.SEASON_CHECK_TICKS);
            helper.assertFalse(oven.isBaking(), "two Carnival garlands and an evergreen one aren't enough");
            helper.assertFalse(HolidayBreads.isDecorated(helper.getLevel(), helper.absolutePos(OVEN), Holiday.CHRISTMAS),
                    "one evergreen garland isn't Christmassy enough either");

            hang(helper, Holiday.CARNIVAL, 0);
            bake(oven, BakeryOvenBlockEntity.SEASON_CHECK_TICKS);
            helper.assertTrue(oven.isBaking() && oven.bakingResult().is(HolidayBreads.KING_CAKE_ITEM.get()),
                    "with a third Carnival garland the king cake bakes, is " + oven.getStatus());

            // A garland falls when its wall goes.
            helper.setBlock(new BlockPos(0, 2, 4), Blocks.AIR);
            helper.assertBlockNotPresent(HolidayBreads.CARNIVAL_GARLAND.get(), new BlockPos(0, 2, 3));
            // Wreaths count for Christmas too.
            helper.assertTrue(Floristry.WREATH.get().defaultBlockState().is(Holiday.CHRISTMAS.decorations()), "a Wreath is a Christmas decoration");
        } finally {
            HolidayBreads.setToday(null);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void whoeverFindsTheBabyIsKingForTheDay(GameTestHelper helper) {
        BlockPos cake = new BlockPos(2, 2, 2);
        helper.setBlock(cake.below(), Blocks.STONE);
        helper.setBlock(cake, HolidayBreads.KING_CAKE.get().defaultBlockState().setValue(KingCakeBlock.BABY, 2));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getFoodData().setFoodLevel(2);
        BlockPos at = helper.absolutePos(cake);

        // A hungry player eats a slice with a right-click.
        helper.useBlock(cake, player);
        helper.assertBlockProperty(cake, KingCakeBlock.BITES, 1);
        helper.assertTrue(player.getFoodData().getFoodLevel() == 2 + KingCakeBlock.NUTRITION, "a slice feeds " + KingCakeBlock.NUTRITION);
        KingCakeBlock.eatSlice(helper.getLevel(), at, helper.getBlockState(cake), player);
        Item crown = HolidayBreads.PAPER_CROWN.get();
        helper.assertTrue(player.getInventory().countItem(crown) == 0 && !player.hasEffect(MobEffects.LUCK), "no baby in the first two slices");
        KingCakeBlock.eatSlice(helper.getLevel(), at, helper.getBlockState(cake), player);
        helper.assertTrue(player.getInventory().countItem(crown) == 1, "the third slice has the baby: a paper crown");
        helper.assertTrue(player.hasEffect(MobEffects.LUCK), "and good luck");
        KingCakeBlock.eatSlice(helper.getLevel(), at, helper.getBlockState(cake), player);
        helper.assertBlockNotPresent(HolidayBreads.KING_CAKE.get(), cake);
        helper.assertTrue(player.getInventory().countItem(crown) == 1, "only one baby in a cake");

        // The crown is worn on the head.
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(crown));
        crown.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getItemBySlot(EquipmentSlot.HEAD).is(crown), "the paper crown goes on the head");
        helper.succeed();
    }

    private static ItemStack any(TagKey<Item> tag) {
        return Ingredient.of(tag).getItems()[0].copyWithCount(1);
    }

    @GameTest(template = "empty")
    public static void holidayDoughsAreMadeUp(GameTestHelper helper) {
        ItemStack dough = new ItemStack(BakeryOvenTests.dough());
        ItemStack sugar = new ItemStack(Items.SUGAR);
        ItemStack fruit = new ItemStack(Drying.DRIED_FRUIT.get());
        ItemStack butter = new ItemStack(Dairy.BUTTER.get());
        ItemStack cinnamon = any(SpiceGarden.SPICES_GROUND_CINNAMON);
        FryerTests.assertCrafts(helper, List.of(dough, fruit, cinnamon, sugar), HolidayBreads.HOT_CROSS_BUN_DOUGH.get(), 1);
        FryerTests.assertCrafts(helper, List.of(dough, butter, fruit, any(ModTags.Items.NUTS), sugar), HolidayBreads.STOLLEN_DOUGH.get(), 1);
        FryerTests.assertCrafts(helper, List.of(new ItemStack(Sourdough.LEVAIN.get()), new ItemStack(Items.EGG), butter,
                any(HolidayBreads.PANETTONE_CITRUS), fruit), HolidayBreads.PANETTONE_DOUGH.get(), 1);
        FryerTests.assertCrafts(helper, List.of(dough, dough, butter, cinnamon, sugar, new ItemStack(Items.PURPLE_DYE),
                new ItemStack(Items.GREEN_DYE), new ItemStack(Items.YELLOW_DYE)), HolidayBreads.KING_CAKE_RING.get(), 1);

        helper.assertTrue(new ItemStack(HolidayBreads.STOLLEN_DOUGH.get()).is(Proofing.PROOFABLE), "stollen dough rises in a Proofing Basket");
        helper.assertTrue(new ItemStack(HolidayBreads.STOLLEN.get()).is(BreadBoxes.NEVER_STALE), "stollen keeps for weeks");
        helper.assertTrue(new ItemStack(HolidayBreads.HOT_CROSS_BUN.get()).is(Tags.Items.FOODS_BREAD), "a hot cross bun is bread");
        helper.succeed();
    }
}
