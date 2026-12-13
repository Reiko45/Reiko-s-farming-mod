package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.drying.DryingRackBlockEntity;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.corn.CornCribBlock;
import io.github.reiko45.reikosfarming.corn.CornCribBlockEntity;
import io.github.reiko45.reikosfarming.corn.CornCropBlock;
import io.github.reiko45.reikosfarming.corn.CornDrying;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.mill.GrainMillBlockEntity;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;

/** Tests for corn, the Corn Crib that dries it in the wind, and what dried corn makes: kernels, cornmeal, cornbread, popcorn. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CornCribTests {
    private static final BlockPos CRIB = new BlockPos(2, 1, 2);
    private static final BlockPos MILL = new BlockPos(0, 1, 0);

    private CornCribTests() {
    }

    // --- The crib

    @GameTest(template = "empty")
    public static void cribFillsWithCornAndDriesIt(GameTestHelper helper) {
        CornCribBlockEntity crib = placeCrib(helper, CRIB);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        int capacity = CornCribBlockEntity.capacity();
        Component empty = CornCribBlock.status(helper.getLevel(), helper.absolutePos(CRIB), crib);
        helper.assertTrue(key(empty).endsWith(".empty"), "an empty crib should say so, says " + key(empty));

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CornDrying.CORN.get(), 20));
        helper.useBlock(CRIB, player);
        helper.assertTrue(crib.fresh() == 20 && player.getMainHandItem().isEmpty(), "the corn should go in, has " + crib.fresh());
        helper.assertBlockProperty(CRIB, CornCribBlock.FILL, CornCribBlockEntity.fillFor(20, capacity));
        helper.assertBlockProperty(CRIB, CornCribBlock.DRIED, false);

        // It takes only as much as there's room for.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(CornDrying.CORN.get(), capacity));
        helper.useBlock(CRIB, player);
        helper.assertTrue(crib.total() == capacity && player.getMainHandItem().getCount() == 20,
                "a full crib should leave the rest in the hand, has " + player.getMainHandItem());
        helper.assertBlockProperty(CRIB, CornCribBlock.FILL, CornCribBlock.MAX_FILL);
        helper.useBlock(CRIB, player);
        helper.assertTrue(player.getMainHandItem().getCount() == 20, "nothing more goes in");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT, 4));
        helper.useBlock(CRIB, player);
        helper.assertTrue(player.getMainHandItem().getCount() == 4, "wheat isn't corn");

        // Out in the open with all four sides in the wind it dries at full speed (in the weather and biome the test has).
        BlockPos at = helper.absolutePos(CRIB);
        ServerLevel level = helper.getLevel();
        helper.assertTrue(CornCribBlockEntity.openSides(level, at) == 4, "all four sides should be open");
        double expected = (CornCribBlockEntity.isDamp(level, at) ? 0.5 : 1.0) * (DryingRackBlockEntity.isHotAndDry(level, at) ? 2.0 : 1.0);
        helper.assertTrue(CornCribBlockEntity.speed(level, at) == expected, "the crib should dry at " + expected + "x, dries at "
                + CornCribBlockEntity.speed(level, at));
        int ticks = (int) Math.ceil(CornCribBlockEntity.dryTime() / expected);
        helper.assertTrue(Math.abs(crib.timeLeft() - ticks) <= 1, "it should need about " + ticks + " ticks, says " + crib.timeLeft());
        Component drying = CornCribBlock.status(level, at, crib);
        helper.assertTrue(key(drying).contains(".drying"), "it should say it's drying, says " + key(drying));

        helper.assertFalse(crib.dry(ticks / 2), "half the time shouldn't dry it");
        helper.assertTrue(Math.abs(crib.dryness() - 0.5F) < 0.01F, "it should be half dry, is " + crib.dryness());
        helper.assertTrue(crib.dry(ticks), "the rest of the time should");
        helper.assertTrue(crib.dried() == capacity && crib.fresh() == 0, "all the corn should dry at once, dried " + crib.dried());
        helper.assertBlockProperty(CRIB, CornCribBlock.DRIED, true);
        Component dried = CornCribBlock.status(level, at, crib);
        helper.assertTrue(key(dried).endsWith(".dried"), "it should say the corn is dry, says " + key(dried));

        // Empty-handed clicks take the dried corn out.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(CRIB, player);
        helper.assertTrue(player.getInventory().countItem(CornDrying.DRIED_CORN.get()) == capacity && crib.total() == 0,
                "the dried corn should be taken, has " + player.getInventory().countItem(CornDrying.DRIED_CORN.get()));
        helper.assertBlockProperty(CRIB, CornCribBlock.FILL, 0);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cornAddedLaterSharesTheDryingAndSneakingEmptiesTheCrib(GameTestHelper helper) {
        CornCribBlockEntity crib = placeCrib(helper, CRIB);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        double speed = CornCribBlockEntity.speed(helper.getLevel(), helper.absolutePos(CRIB));
        crib.addCorn(8, false);
        crib.dry((int) Math.ceil(CornCribBlockEntity.dryTime() / 2.0 / speed));
        float before = crib.dryness();
        helper.assertTrue(before >= 0.5F, "eight ears should be half dry, are " + before);
        helper.assertTrue(crib.addCorn(8, true) == 8 && crib.fresh() == 8, "simulating doesn't put corn in");
        crib.addCorn(8, false);
        helper.assertTrue(Math.abs(crib.dryness() - before / 2) < 0.01F,
                "doubling the corn should halve how dry it is, " + before + " -> " + crib.dryness());

        // Sneaking with an empty hand takes it all back out, fresh corn as fresh corn.
        player.setShiftKeyDown(true);
        helper.useBlock(CRIB, player);
        helper.assertTrue(crib.total() == 0, "sneaking should empty the crib");
        helper.assertTrue(player.getInventory().countItem(CornDrying.freshCorn()) == 16,
                "the corn should come back as " + CornDrying.freshCorn() + ", has " + player.getInventory().countItem(CornDrying.freshCorn()));
        helper.assertTrue(crib.dryness() == 0, "an empty crib has nothing drying");

        // Breaking a crib spills what's in it.
        crib.addCorn(3, false);
        crib.dry(CornCribBlockEntity.dryTime() * 8);
        crib.addCorn(2, false);
        helper.destroyBlock(CRIB);
        helper.assertItemEntityPresent(CornDrying.DRIED_CORN.get(), CRIB, 2.0);
        helper.assertItemEntityPresent(CornDrying.freshCorn(), CRIB, 2.0);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void shutSidesSlowTheCribAndCribsStackUnderOneRoof(GameTestHelper helper) {
        CornCribBlockEntity crib = placeCrib(helper, CRIB);
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(CRIB);
        double open = CornCribBlockEntity.speed(level, at);
        crib.addCorn(10, false);

        // Each full block beside it shuts a side, another crib too; the wind blows through a fence.
        helper.setBlock(CRIB.east(), Blocks.STONE);
        helper.assertTrue(CornCribBlockEntity.openSides(level, at) == 3, "a stone wall should shut one side");
        helper.assertTrue(CornCribBlockEntity.speed(level, at) == open * 0.75, "three open sides dry at three quarters");
        helper.setBlock(CRIB.west(), Blocks.OAK_FENCE);
        helper.assertTrue(CornCribBlockEntity.openSides(level, at) == 3, "the wind blows through a fence");
        helper.setBlock(CRIB.west(), CornDrying.CORN_CRIB.get());
        helper.assertTrue(CornCribBlockEntity.openSides(level, at) == 2, "a crib beside it shuts that side");
        helper.setBlock(CRIB.north(), Blocks.STONE);
        helper.setBlock(CRIB.south(), Blocks.STONE);
        helper.assertTrue(CornCribBlockEntity.openSides(level, at) == 0 && CornCribBlockEntity.speed(level, at) == 0,
                "with every side shut it can't dry");
        helper.assertTrue(crib.timeLeft() == -1, "and it never will, says " + crib.timeLeft());
        helper.assertFalse(crib.dry(CornCribBlockEntity.dryTime() * 10), "no amount of time dries it");
        Component status = CornCribBlock.status(level, at, crib);
        helper.assertTrue(key(status).endsWith(".no_air"), "it should say it needs air, says " + key(status));

        // A crib stacked on top takes the roof off the one below.
        helper.assertBlockProperty(CRIB, CornCribBlock.ROOF, true);
        helper.setBlock(CRIB.above(), CornDrying.CORN_CRIB.get());
        helper.assertBlockProperty(CRIB, CornCribBlock.ROOF, false);
        helper.assertBlockProperty(CRIB.above(), CornCribBlock.ROOF, true);
        helper.setBlock(CRIB.above(), Blocks.AIR);
        helper.assertBlockProperty(CRIB, CornCribBlock.ROOF, true);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersFillAndEmptyTheCrib(GameTestHelper helper) {
        CornCribBlockEntity crib = placeCrib(helper, CRIB);
        ServerLevel level = helper.getLevel();
        BlockPos at = helper.absolutePos(CRIB);
        IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, at, Direction.UP);
        helper.assertTrue(items != null, "hoppers should reach the crib");
        helper.assertTrue(items.insertItem(0, new ItemStack(CornDrying.CORN.get(), 6), false).isEmpty(), "corn should go in");
        helper.assertTrue(items.insertItem(0, new ItemStack(Items.DIRT), false).getCount() == 1, "dirt shouldn't");
        helper.assertTrue(items.insertItem(1, new ItemStack(CornDrying.CORN.get()), false).getCount() == 1,
                "nothing goes in where the dried corn comes out");
        helper.assertTrue(items.extractItem(0, 64, false).isEmpty(), "hoppers don't take the fresh corn");
        helper.assertTrue(items.extractItem(1, 64, false).isEmpty(), "and there's no dried corn yet");
        helper.assertTrue(level.getBlockState(at).getAnalogOutputSignal(level, at) == 0, "comparators read nothing until it's dry");

        crib.dry(CornCribBlockEntity.dryTime() * 8);
        helper.assertTrue(crib.dried() == 6, "the corn should dry");
        helper.assertTrue(level.getBlockState(at).getAnalogOutputSignal(level, at) > 0, "comparators read the dried corn");
        ItemStack out = items.extractItem(1, 4, false);
        helper.assertTrue(out.is(CornDrying.DRIED_CORN.get()) && out.getCount() == 4, "a hopper should take the dried corn, took " + out);
        helper.assertTrue(crib.dried() == 2, "two are left");

        // A full crib takes no more from a hopper.
        items.insertItem(0, new ItemStack(CornDrying.CORN.get(), 64), false);
        helper.assertTrue(crib.total() == CornCribBlockEntity.capacity(), "the hopper should fill it to the top");
        helper.assertTrue(items.insertItem(0, new ItemStack(CornDrying.CORN.get()), false).getCount() == 1, "a full crib takes no more");
        helper.succeed();
    }

    // --- What dried corn makes

    @GameTest(template = "empty")
    public static void driedCornShellsIntoKernelsForFeedMealAndPopcorn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var recipes = level.getRecipeManager();

        // Shelling a dried ear gives four kernels and leaves the cob in the grid.
        CraftingInput shell = grid(new ItemStack(CornDrying.DRIED_CORN.get()));
        var shelled = recipes.getRecipeFor(RecipeType.CRAFTING, shell, level);
        helper.assertTrue(shelled.isPresent(), "Dried Corn should shell in a crafting grid");
        ItemStack kernels = shelled.get().value().assemble(shell, level.registryAccess());
        helper.assertTrue(kernels.is(CornDrying.CORN_KERNELS.get()) && kernels.getCount() == 4, "into four Corn Kernels, got " + kernels);
        helper.assertTrue(shelled.get().value().getRemainingItems(shell).stream().anyMatch(stack -> stack.is(CornDrying.CORNCOB.get())),
                "leaving the Corncob behind");
        helper.assertTrue(new ItemStack(CornDrying.CORNCOB.get()).getBurnTime(RecipeType.SMELTING) == 300, "a corncob burns like a plank");

        // Kernels are feed.
        helper.assertTrue(new ItemStack(CornDrying.CORN_KERNELS.get()).is(ItemTags.CHICKEN_FOOD), "chickens eat kernels");
        helper.assertTrue(new ItemStack(CornDrying.CORN_KERNELS.get()).is(ItemTags.PIG_FOOD), "and so do pigs");
        CraftingInput feedInput = grid(new ItemStack(CornDrying.CORN_KERNELS.get()), new ItemStack(CornDrying.CORN_KERNELS.get()));
        var feed = recipes.getRecipeFor(RecipeType.CRAFTING, feedInput, level);
        helper.assertTrue(feed.isPresent() && feed.get().value().assemble(feedInput, level.registryAccess()).is(ModRegistries.ANIMAL_FEED.get())
                && feed.get().value().assemble(feedInput, level.registryAccess()).getCount() == 3, "two kernels make three Animal Feed");

        // The Grain Mill grinds kernels into cornmeal; this mod's corn on the cob too where HarvestCraft has no use for it.
        helper.setBlock(MILL, Milling.GRAIN_MILL.get());
        GrainMillBlockEntity mill = helper.getBlockEntity(MILL);
        assertGrinds(helper, mill, new ItemStack(CornDrying.CORN_KERNELS.get()), cornmeal());
        if (!HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)) {
            assertGrinds(helper, mill, new ItemStack(CornDrying.CORN.get()), cornmeal());
        }
        helper.assertTrue(new ItemStack(CornDrying.CORNMEAL.get()).is(CornDrying.CORNMEAL_TAG), "Cornmeal is in c:cornmeal");

        // Kernels pop in the furnace, and cornmeal bakes into cornbread.
        assertCooks(helper, new ItemStack(CornDrying.CORN_KERNELS.get()), popcorn());
        assertCooks(helper, new ItemStack(CornDrying.CORNMEAL.get()), cornbread());
        if (foodExtended()) {
            assertCooks(helper, new ItemStack(cornmeal()), cornbread());
        }
        var popped = recipes.getRecipeFor(RecipeType.CAMPFIRE_COOKING, new SingleRecipeInput(new ItemStack(CornDrying.CORN_KERNELS.get())), level);
        helper.assertTrue(popped.isPresent(), "kernels pop over a campfire too");

        // Popcorn tossed in sugar (or maple sugar) is caramel corn.
        for (Item sugar : List.of(Items.SUGAR, firstSugar())) {
            CraftingInput caramel = grid(new ItemStack(popcorn()), new ItemStack(popcorn()), new ItemStack(CornDrying.POPCORN.get()),
                    new ItemStack(sugar));
            var made = recipes.getRecipeFor(RecipeType.CRAFTING, caramel, level);
            helper.assertTrue(made.isPresent() && made.get().value().assemble(caramel, level.registryAccess()).is(CornDrying.CARAMEL_CORN.get())
                    && made.get().value().assemble(caramel, level.registryAccess()).getCount() == 3,
                    "three popcorn and " + sugar + " should make three Caramel Corn");
        }

        // The goods are food and compost.
        for (Item food : List.of(CornDrying.CORN.get(), CornDrying.CORNBREAD.get(), CornDrying.POPCORN.get(), CornDrying.CARAMEL_CORN.get())) {
            helper.assertTrue(new ItemStack(food).is(Tags.Items.FOODS), food + " should be in c:foods");
        }
        helper.assertTrue(new ItemStack(popcorn()).is(CornDrying.POPCORN_TAG), popcorn() + " should be in reikosfarming:popcorn");
        for (Item good : List.of(CornDrying.CORN.get(), CornDrying.CORNCOB.get(), CornDrying.CORN_KERNELS.get(), CornDrying.POPCORN.get())) {
            helper.assertTrue(new ItemStack(good).getItemHolder().getData(NeoForgeDataMaps.COMPOSTABLES) != null, good + " should compost");
        }
        helper.succeed();
    }

    // --- The crop

    @GameTest(template = "empty")
    public static void cornGrowsAndHarvestCraftsTakesOver(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        boolean replaced = CornDrying.harvestCraftReplaces();
        helper.assertTrue(replaced == (HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) && Config.HARVESTCRAFT_INTEGRATION.get()),
                "HarvestCraft's corn should replace this mod's exactly when HarvestCraft Crops is there");
        Item wild = CornDrying.wildCorn();
        helper.assertTrue(wild == (replaced ? MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "cornseeditem") : CornDrying.CORN.get()),
                "grass should drop " + (replaced ? "HarvestCraft's corn seeds" : "Corn") + ", drops " + wild);
        Item fresh = CornDrying.freshCorn();
        helper.assertTrue(fresh == (replaced ? MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "cornitem") : CornDrying.CORN.get()),
                "the crib should give back " + (replaced ? "HarvestCraft's corn" : "Corn") + ", gives " + fresh);
        helper.assertTrue(CornCribBlockEntity.isCorn(new ItemStack(fresh)), fresh + " should dry in the crib");
        helper.assertTrue(new ItemStack(CornDrying.CORN.get()).is(ModTags.Items.crop("corn")), "Corn is in c:crops/corn");

        // Grass drops corn now and then, but not when sheared.
        BlockPos pos = helper.absolutePos(CRIB);
        int found = 0;
        for (int i = 0; i < 1000; i++) {
            for (ItemStack stack : Block.getDrops(Blocks.SHORT_GRASS.defaultBlockState(), level, pos, null)) {
                if (stack.is(wild)) {
                    found += stack.getCount();
                }
            }
        }
        helper.assertTrue(found > 0 && found < 150, "1000 grass should give a few corn, gave " + found);

        // This mod's crop: Corn plants it, it grows like wheat and drops corn.
        helper.setBlock(CRIB.below(), Blocks.FARMLAND);
        helper.setBlock(CRIB, CornDrying.CORN_CROP.get().defaultBlockState().setValue(CropBlock.AGE, CropBlock.MAX_AGE));
        List<ItemStack> drops = Block.getDrops(level.getBlockState(pos), level, pos, null);
        int corn = drops.stream().filter(stack -> stack.is(CornDrying.CORN.get())).mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(corn >= 1, "a ripe corn plant should drop corn, dropped " + drops);
        helper.assertTrue(CornCropBlock.stage(0) == 0 && CornCropBlock.stage(CropBlock.MAX_AGE) == 3, "eight ages drawn in four stages");
        boolean listed = Almanac.entries(level).stream().anyMatch(entry -> entry.seed() == CornDrying.CORN.get());
        helper.assertTrue(listed != replaced, "the Almanac should list this mod's corn " + (replaced ? "only without HarvestCraft" : ""));
        helper.succeed();
    }

    // --- Helpers

    private static CornCribBlockEntity placeCrib(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, CornDrying.CORN_CRIB.get());
        if (!(helper.getBlockEntity(pos) instanceof CornCribBlockEntity crib)) {
            throw new IllegalStateException("no corn crib block entity");
        }
        return crib;
    }

    private static String key(Component component) {
        return component.getContents() instanceof TranslatableContents translatable ? translatable.getKey() : component.getString();
    }

    private static CraftingInput grid(ItemStack... stacks) {
        NonNullList<ItemStack> items = NonNullList.withSize(9, ItemStack.EMPTY);
        for (int i = 0; i < stacks.length; i++) {
            items.set(i, stacks[i]);
        }
        return CraftingInput.of(3, 3, items);
    }

    private static void assertGrinds(GameTestHelper helper, GrainMillBlockEntity mill, ItemStack grain, Item expected) {
        mill.takeAll();
        helper.assertTrue(mill.addGrain(grain) == grain.getCount(), grain + " should go in the mill");
        helper.assertTrue(mill.grind(GrainMillBlockEntity.grindTime()) == GrainMillBlockEntity.Grind.GROUND, grain + " should grind");
        helper.assertTrue(mill.getFlour().is(expected) && mill.getFlour().getCount() == 1,
                grain + " should grind into " + expected + ", got " + mill.getFlour());
        mill.takeAll();
    }

    private static void assertCooks(GameTestHelper helper, ItemStack input, Item expected) {
        ServerLevel level = helper.getLevel();
        var cooked = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(input), level);
        helper.assertTrue(cooked.isPresent() && cooked.get().value().getResultItem(level.registryAccess()).is(expected),
                input + " should cook into " + expected + ", cooks into "
                        + cooked.map(recipe -> recipe.value().getResultItem(level.registryAccess()).toString()).orElse("nothing"));
    }

    private static Item firstSugar() {
        return BuiltInRegistries.ITEM.getTag(ModTags.Items.SUGAR)
                .flatMap(set -> set.stream().findFirst()).map(holder -> holder.value()).orElse(Items.SUGAR);
    }

    private static boolean foodExtended() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED);
    }

    private static Item cornmeal() {
        return foodExtended() ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "cornmealitem") : CornDrying.CORNMEAL.get();
    }

    private static Item popcorn() {
        return foodExtended() ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "popcornitem") : CornDrying.POPCORN.get();
    }

    private static Item cornbread() {
        return foodExtended() ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "cornbreaditem") : CornDrying.CORNBREAD.get();
    }
}
