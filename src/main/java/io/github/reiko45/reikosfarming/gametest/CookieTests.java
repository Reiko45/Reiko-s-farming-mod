package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.bakery.BakeryOvenBlockEntity;
import io.github.reiko45.reikosfarming.bakery.OvenRecipes;
import io.github.reiko45.reikosfarming.cookie.CookieKind;
import io.github.reiko45.reikosfarming.cookie.CookieShape;
import io.github.reiko45.reikosfarming.cookie.Cookies;
import io.github.reiko45.reikosfarming.cookie.GingerbreadHouseBlock;
import io.github.reiko45.reikosfarming.hearth.Hearth;
import io.github.reiko45.reikosfarming.hearth.HearthOvenBlock;
import io.github.reiko45.reikosfarming.hearth.HearthOvenBlockEntity;
import io.github.reiko45.reikosfarming.hearth.HeatLevel;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Tests for cookie doughs, the Cookie Cutter's shapes, cookies baking in their shape, and the Gingerbread House. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CookieTests {
    private static final BlockPos OVEN = new BlockPos(2, 2, 2);

    private CookieTests() {
    }

    @GameTest(template = "empty")
    public static void theCutterTurnsThroughShapesAndCutsDoughIntoFour(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack cutter = new ItemStack(Cookies.COOKIE_CUTTER.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, cutter);
        // Used in the air it turns to its next shape, round again after the person.
        CookieShape[] shapes = {CookieShape.HEART, CookieShape.STAR, CookieShape.PERSON, CookieShape.ROUND};
        for (CookieShape shape : shapes) {
            cutter.use(level, player, InteractionHand.MAIN_HAND);
            helper.assertTrue(Cookies.shapeOf(cutter) == shape, "the cutter should turn to " + shape + ", is " + Cookies.shapeOf(cutter));
        }
        helper.assertFalse(cutter.has(Cookies.SHAPE.get()), "a round cutter carries no shape, so it stacks with a new one");
        cutter.use(level, player, InteractionHand.MAIN_HAND);
        cutter.use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(cutter.getHoverName().getContents() instanceof TranslatableContents name
                        && name.getKey().equals("item.reikosfarming.cookie_cutter.shaped"),
                "a star cutter is named for its shape: " + cutter.getHoverName().getString());

        // Flour, butter and sugar make shortbread dough; the star cutter cuts it into four star cookies and comes back out.
        ItemStack dough = CulturedDairyTests.craft(level, new ItemStack(MillTests.flour()), new ItemStack(CulturedDairyTests.butterItem()),
                new ItemStack(Items.SUGAR));
        helper.assertTrue(dough.is(CookieKind.SHORTBREAD.dough().get()), "flour, butter and sugar make shortbread dough, got " + dough);
        CraftingInput grid = CraftingInput.of(2, 1, List.of(dough, cutter));
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level);
        ItemStack cut = recipe.map(holder -> holder.value().assemble(grid, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(cut.is(CookieKind.SHORTBREAD.unbaked().get()) && cut.getCount() == 4 && Cookies.shapeOf(cut) == CookieShape.STAR,
                "four star shortbreads, got " + cut + " " + Cookies.shapeOf(cut));
        NonNullList<ItemStack> left = recipe.get().value().getRemainingItems(grid);
        helper.assertTrue(left.get(1).is(Cookies.COOKIE_CUTTER.get()) && Cookies.shapeOf(left.get(1)) == CookieShape.STAR,
                "the star cutter stays in the grid, got " + left);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cookiesBakeInTheShapeTheyWereCut(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // In the Bakery Oven: gingerbread men come out gingerbread men.
        helper.setBlock(OVEN, Bakery.BAKERY_OVEN.get());
        BakeryOvenBlockEntity oven = helper.getBlockEntity(OVEN);
        ItemStackHandler items = oven.getItems();
        items.insertItem(BakeryOvenBlockEntity.FUEL, new ItemStack(Items.COAL, 4), false);
        items.insertItem(0, Cookies.cookie(CookieKind.GINGERBREAD, false, CookieShape.PERSON, 4), false);
        oven.tick();
        ItemStack baking = oven.bakingResult();
        helper.assertTrue(baking.is(CookieKind.GINGERBREAD.baked().get()) && Cookies.shapeOf(baking) == CookieShape.PERSON,
                "gingerbread men bake, got " + baking + " " + Cookies.shapeOf(baking));
        for (int i = 0; i < oven.getBakeTime(); i++) {
            oven.tick();
        }
        ItemStack out = items.getStackInSlot(BakeryOvenBlockEntity.FIRST_OUTPUT);
        helper.assertTrue(out.is(CookieKind.GINGERBREAD.baked().get()) && Cookies.shapeOf(out) == CookieShape.PERSON,
                "gingerbread men come out, got " + out);

        // Two shapes at once don't go in together: each batch is one shape.
        var mixed = OvenRecipes.find(level, CulturedDairyTests.ovenSlots(Cookies.cookie(CookieKind.OAT, false, CookieShape.STAR, 1),
                Cookies.cookie(CookieKind.OAT, false, CookieShape.HEART, 1)), 1);
        helper.assertTrue(mixed.isEmpty(), "stars and hearts don't bake in one batch, got " + mixed.map(match -> match.bake().id()));

        // On a warm hearth: an oat heart bakes into an oat cookie heart.
        BlockPos hearthPos = OVEN.east(2);
        helper.setBlock(hearthPos, Hearth.HEARTH_OVEN.get().defaultBlockState().setValue(HearthOvenBlock.FACING, Direction.NORTH));
        HearthOvenBlockEntity hearth = helper.getBlockEntity(hearthPos);
        helper.assertTrue(hearth.putOnHearth(Cookies.cookie(CookieKind.OAT, false, CookieShape.HEART, 1), false), "a cut oat cookie goes on");
        hearth.setHeat(HeatLevel.MAX);
        for (int i = 0; i < 300; i++) {
            hearth.tick();
        }
        ItemStack baked = hearth.spot(0);
        helper.assertTrue(hearth.isDone(0) && baked.is(CookieKind.OAT.baked().get()) && Cookies.shapeOf(baked) == CookieShape.HEART,
                "an oat cookie heart, got " + baked + " " + Cookies.shapeOf(baked));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aGingerbreadHouseIsLitAndNibbledAway(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // Built of gingerbread of any shape, frosting and sprinkles.
        ItemStack man = Cookies.cookie(CookieKind.GINGERBREAD, true, CookieShape.PERSON, 1);
        ItemStack star = Cookies.cookie(CookieKind.GINGERBREAD, true, CookieShape.STAR, 1);
        ItemStack frosting = new ItemStack(io.github.reiko45.reikosfarming.cake.Cakes.FROSTING.get());
        ItemStack sprinkles = new ItemStack(io.github.reiko45.reikosfarming.cake.Cakes.SPRINKLES.get());
        CraftingInput grid = CraftingInput.of(3, 3, List.of(ItemStack.EMPTY, frosting, ItemStack.EMPTY, man, sprinkles, star, star, man, man));
        ItemStack house = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level)
                .map(holder -> holder.value().assemble(grid, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(house.is(Cookies.GINGERBREAD_HOUSE_ITEM.get()), "five gingerbreads, frosting and sprinkles build a house, got " + house);

        BlockPos pos = OVEN;
        helper.setBlock(pos.below(), Blocks.STONE);
        helper.setBlock(pos, Cookies.GINGERBREAD_HOUSE.get().defaultBlockState().setValue(GingerbreadHouseBlock.FACING, Direction.SOUTH));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT_AND_STEEL));
        helper.useBlock(pos, player);
        helper.assertBlockProperty(pos, GingerbreadHouseBlock.LIT, true);
        int light = helper.getBlockState(pos).getLightEmission(level, helper.absolutePos(pos));
        helper.assertTrue(light == 8, "the candle inside lights it up, got " + light);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        helper.useBlock(pos, player);
        player.setShiftKeyDown(false);
        helper.assertBlockProperty(pos, GingerbreadHouseBlock.LIT, false);

        // Four pieces and it's gone.
        player.getFoodData().setFoodLevel(2);
        for (int piece = 0; piece < GingerbreadHouseBlock.PIECES; piece++) {
            helper.assertBlockPresent(Cookies.GINGERBREAD_HOUSE.get(), pos);
            helper.useBlock(pos, player);
        }
        helper.assertBlockNotPresent(Cookies.GINGERBREAD_HOUSE.get(), pos);
        helper.assertTrue(player.getFoodData().getFoodLevel() == 2 + GingerbreadHouseBlock.PIECES * GingerbreadHouseBlock.NUTRITION,
                "each piece fills " + GingerbreadHouseBlock.NUTRITION + ", food is " + player.getFoodData().getFoodLevel());
        helper.succeed();
    }
}
