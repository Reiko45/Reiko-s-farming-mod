package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.bakery.BakeryOvenBlockEntity;
import io.github.reiko45.reikosfarming.butchery.Butchery;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.hearth.Hearth;
import io.github.reiko45.reikosfarming.hearth.HearthOvenBlock;
import io.github.reiko45.reikosfarming.hearth.HearthOvenBlockEntity;
import io.github.reiko45.reikosfarming.hearth.HeatLevel;
import io.github.reiko45.reikosfarming.hedge.Hedgerows;
import io.github.reiko45.reikosfarming.pastry.Pastries;
import io.github.reiko45.reikosfarming.pie.PieBlock;
import io.github.reiko45.reikosfarming.pie.PieBlockEntity;
import io.github.reiko45.reikosfarming.pie.PieFillings;
import io.github.reiko45.reikosfarming.pie.PieKind;
import io.github.reiko45.reikosfarming.pie.Pies;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Tests for pies and quiches: made up with any one filling, baked keeping it, and eaten a slice at a time. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PieTests {
    private static final BlockPos OVEN = new BlockPos(2, 1, 2);

    private PieTests() {
    }

    private static ItemStack raw(PieKind kind, Item filling) {
        ItemStack stack = new ItemStack(kind.raw().get());
        stack.set(Pies.FILLING.get(), filling);
        return stack;
    }

    private static ItemStack craft(GameTestHelper helper, List<ItemStack> grid) {
        CraftingInput input = CraftingInput.of(3, 3, grid);
        return helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .map(recipe -> recipe.value().assemble(input, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }

    private static List<ItemStack> grid(ItemStack... stacks) {
        List<ItemStack> grid = new java.util.ArrayList<>(List.of(stacks));
        while (grid.size() < 9) {
            grid.add(ItemStack.EMPTY);
        }
        return grid;
    }

    private static String nameKey(ItemStack stack) {
        return stack.getHoverName().getContents() instanceof TranslatableContents contents ? contents.getKey() : stack.getHoverName().getString();
    }

    @GameTest(template = "empty")
    public static void aPieTakesOneFillingAndIsNamedAfterIt(GameTestHelper helper) {
        ItemStack crust = new ItemStack(Pies.SHORTCRUST_PASTRY.get());
        ItemStack sloes = new ItemStack(Hedgerows.SLOES.get());
        ItemStack fruitPie = craft(helper, grid(crust, crust, new ItemStack(Items.SUGAR), sloes, sloes, sloes));
        helper.assertTrue(fruitPie.is(PieKind.FRUIT.raw().get()) && PieFillings.fillingOf(fruitPie) == Hedgerows.SLOES.get(),
                "three sloes make a raw sloe pie, got " + fruitPie + " of " + PieFillings.fillingOf(fruitPie));
        helper.assertTrue(nameKey(fruitPie).equals("item.reikosfarming.raw_fruit_pie.filled"), "named after its fruit, got " + nameKey(fruitPie));
        // Fruits don't mix in one pie.
        ItemStack mixed = craft(helper, grid(crust, crust, new ItemStack(Items.SUGAR), sloes, sloes, new ItemStack(Hedgerows.HAWS.get())));
        helper.assertFalse(mixed.is(PieKind.FRUIT.raw().get()), "two sloes and a haw make no pie, got " + mixed);

        // Puff pastry does as a crust; two of one meat and a vegetable make a meat pie.
        ItemStack puff = new ItemStack(Pastries.PUFF_PASTRY.get());
        ItemStack meatPie = craft(helper, grid(puff, puff, new ItemStack(Items.CARROT), new ItemStack(Items.PORKCHOP), new ItemStack(Items.PORKCHOP)));
        helper.assertTrue(meatPie.is(PieKind.MEAT.raw().get()) && PieFillings.fillingOf(meatPie) == Items.PORKCHOP,
                "a raw pork pie, got " + meatPie + " of " + PieFillings.fillingOf(meatPie));

        // A quiche with bacon is a Quiche Lorraine.
        ItemStack egg = new ItemStack(Items.EGG);
        ItemStack cheese = Ingredient.of(ModTags.Items.CHEESE).getItems()[0];
        ItemStack lorraine = craft(helper, grid(crust, egg, egg, cheese, new ItemStack(Butchery.RAW_BACON.get())));
        helper.assertTrue(lorraine.is(PieKind.QUICHE.raw().get()) && nameKey(lorraine).equals("item.reikosfarming.raw_quiche.lorraine"),
                "bacon makes a raw quiche lorraine, got " + lorraine + " named " + nameKey(lorraine));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theBakeryOvenBakesAPieKeepingItsFilling(GameTestHelper helper) {
        helper.setBlock(OVEN, Bakery.BAKERY_OVEN.get());
        BakeryOvenBlockEntity oven = helper.getBlockEntity(OVEN);
        ItemStackHandler items = oven.getItems();
        items.insertItem(BakeryOvenBlockEntity.FUEL, new ItemStack(Items.COAL, 4), false);
        items.insertItem(0, raw(PieKind.FRUIT, Hedgerows.SLOES.get()), false);
        oven.tick();
        ItemStack baking = oven.bakingResult();
        helper.assertTrue(baking.is(PieKind.FRUIT.item().get()) && PieFillings.fillingOf(baking) == Hedgerows.SLOES.get(),
                "a sloe pie bakes, is " + baking + " of " + PieFillings.fillingOf(baking));
        for (int i = 0; i < oven.getBakeTime(); i++) {
            oven.tick();
        }
        ItemStack out = items.getStackInSlot(BakeryOvenBlockEntity.FIRST_OUTPUT);
        helper.assertTrue(out.is(PieKind.FRUIT.item().get()) && PieFillings.fillingOf(out) == Hedgerows.SLOES.get(), "the sloe pie comes out, got " + out);

        // An apple pie is the apple pie there already is: HarvestCraft's, or the oven's own.
        Item applePie = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)
                ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "applepieitem") : Bakery.APPLE_PIE.get();
        ItemStack baked = PieFillings.baked(new ItemStack(PieKind.FRUIT.item().get()), List.of(raw(PieKind.FRUIT, Items.APPLE)));
        helper.assertTrue(baked.is(applePie), "a raw apple pie bakes into " + applePie + ", got " + baked);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aHotHearthBakesAPorkPieIntoHarvestCraftsPotPie(GameTestHelper helper) {
        helper.setBlock(OVEN, Hearth.HEARTH_OVEN.get().defaultBlockState().setValue(HearthOvenBlock.FACING, Direction.NORTH));
        HearthOvenBlockEntity oven = helper.getBlockEntity(OVEN);
        helper.assertTrue(oven.putOnHearth(raw(PieKind.MEAT, Items.PORKCHOP), false), "a raw pork pie goes on the hearth");
        oven.setHeat(HeatLevel.MAX);
        for (int i = 0; i < 700; i++) {
            oven.tick();
        }
        ItemStack baked = oven.spot(0);
        helper.assertTrue(oven.isDone(0), "baked in 700 ticks, got " + baked);
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)) {
            Item potPie = MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "porkpotpieitem");
            helper.assertTrue(baked.is(potPie), "HarvestCraft's pork pot pie takes over, got " + baked);
        } else {
            helper.assertTrue(baked.is(PieKind.MEAT.item().get()) && PieFillings.fillingOf(baked) == Items.PORKCHOP,
                    "a pork pie, got " + baked + " of " + PieFillings.fillingOf(baked));
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aPlacedPieKeepsItsFillingAndIsEatenASliceAtATime(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 2, 1);
        helper.setBlock(pos.below(), Blocks.STONE);
        helper.setBlock(pos, PieKind.FRUIT.block().get());
        PieBlockEntity pie = helper.getBlockEntity(pos);
        pie.setFilling(Hedgerows.SLOES.get());
        BlockState state = helper.getBlockState(pos);
        ItemStack picked = state.getBlock().getCloneItemStack(helper.getLevel(), helper.absolutePos(pos), state);
        helper.assertTrue(PieFillings.fillingOf(picked) == Hedgerows.SLOES.get(), "picking it keeps its filling, got " + picked);
        List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), helper.absolutePos(pos), pie);
        helper.assertTrue(drops.size() == 1 && drops.get(0).is(PieKind.FRUIT.item().get()) && PieFillings.fillingOf(drops.get(0)) == Hedgerows.SLOES.get(),
                "a whole pie drops itself, filling and all, got " + drops);

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getFoodData().setFoodLevel(0);
        for (int slice = 1; slice < PieBlock.SLICES; slice++) {
            helper.useBlock(pos, player);
            helper.assertBlockProperty(pos, PieBlock.BITES, slice);
        }
        BlockState bitten = helper.getBlockState(pos);
        helper.assertTrue(Block.getDrops(bitten, helper.getLevel(), helper.absolutePos(pos), helper.getBlockEntity(pos)).isEmpty(),
                "a bitten pie drops nothing");
        helper.useBlock(pos, player);
        helper.assertBlockNotPresent(PieKind.FRUIT.block().get(), pos);
        helper.assertTrue(player.getFoodData().getFoodLevel() == PieBlock.SLICES * PieKind.FRUIT.sliceNutrition(),
                "four slices eaten, food " + player.getFoodData().getFoodLevel());
        helper.succeed();
    }
}
