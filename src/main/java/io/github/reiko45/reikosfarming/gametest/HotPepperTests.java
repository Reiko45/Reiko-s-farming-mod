package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.crossbreeding.Crossbreeding;
import io.github.reiko45.reikosfarming.crossbreeding.CrossbreedingRecipe;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.ferment.FermentationCrockBlockEntity;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.pepper.Heat;
import io.github.reiko45.reikosfarming.pepper.HotPeppers;
import io.github.reiko45.reikosfarming.pepper.PepperCropBlock;
import io.github.reiko45.reikosfarming.pepper.PepperKind;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;

/** Tests for hot peppers: the four crops, mash from the crock, bottled hot sauces, spicing food, and the crossbred ghost pepper. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HotPepperTests {
    private static final BlockPos FIELD = new BlockPos(2, 1, 2);
    private static final BlockPos CROCK = new BlockPos(2, 1, 2);
    // A row along x for crossbreeding: parent, sticks, parent.
    private static final BlockPos LEFT = new BlockPos(1, 1, 2);
    private static final BlockPos STICKS = new BlockPos(2, 1, 2);
    private static final BlockPos RIGHT = new BlockPos(3, 1, 2);

    private HotPepperTests() {
    }

    @GameTest(template = "empty")
    public static void peppersGrowFromSeedsAndGetHotter(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(FIELD);
        Heat previous = null;
        for (HotPeppers.Pepper pepper : HotPeppers.PEPPERS) {
            PepperKind kind = pepper.kind();
            // Seeds plant on farmland.
            helper.setBlock(FIELD, Blocks.AIR);
            helper.setBlock(FIELD.below(), Blocks.FARMLAND);
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            ItemStack seeds = new ItemStack(pepper.seeds().get(), 2);
            plantWith(helper, player, seeds);
            helper.assertBlockPresent(pepper.crop().get(), FIELD);
            helper.assertTrue(seeds.getCount() == 1, "planting should use one " + kind + " seed");

            // Ripe, it gives peppers and seeds; unripe, its seed back.
            CropBlock crop = pepper.crop().get();
            List<ItemStack> young = Block.getDrops(crop.getStateForAge(2), level, pos, null);
            helper.assertTrue(count(young, pepper.pepper().get()) == 0 && count(young, pepper.seeds().get()) == 1,
                    "an unripe " + kind + " gives its seed back, gave " + young);
            List<ItemStack> ripe = Block.getDrops(crop.getStateForAge(CropBlock.MAX_AGE), level, pos, null);
            helper.assertTrue(count(ripe, pepper.pepper().get()) >= 1 && count(ripe, pepper.seeds().get()) >= 1,
                    "a ripe " + kind + " should give peppers and seeds, gave " + ripe);
            helper.assertTrue(PepperCropBlock.stage(0) == 0 && PepperCropBlock.stage(CropBlock.MAX_AGE) == 3, "eight ages in four stages");
            helper.assertTrue(Almanac.entries(level).stream().anyMatch(entry -> entry.seed() == pepper.seeds().get()),
                    "the Almanac should list " + kind);

            // Each pepper is hotter than the last, and so are its mash and sauce.
            ItemStack fruit = new ItemStack(pepper.pepper().get());
            Heat heat = HotPeppers.heatOf(fruit);
            helper.assertTrue(heat == kind.heat(), kind + " should be " + kind.heat() + ", was " + heat);
            helper.assertTrue(previous == null || heat.level() == previous.level() + 1, "each pepper is a step hotter than the last");
            helper.assertTrue(HotPeppers.heatOf(new ItemStack(pepper.mash().get())) == heat
                    && HotPeppers.heatOf(new ItemStack(pepper.sauce().get())) == heat, "the mash and the sauce are as hot as the pepper");
            previous = heat;
            helper.assertTrue(fruit.is(kind.cropTag()) && fruit.is(HotPeppers.HOT_PEPPERS) && fruit.is(HotPeppers.PEPPERS_TAG)
                    && fruit.is(Tags.Items.FOODS_VEGETABLE) && fruit.is(Fermentation.KIMCHI_SEASONINGS),
                    kind + " should be in its c:crops tag, c:peppers, a vegetable and a kimchi seasoning");
            helper.assertTrue(new ItemStack(pepper.seeds().get()).getItemHolder().getData(NeoForgeDataMaps.COMPOSTABLES) != null,
                    "pepper seeds compost");

            // A pepper gives its seeds, except chili peppers when HarvestCraft makes chili seeds itself.
            ItemStack fromPepper = craft(level, List.of(new ItemStack(pepper.pepper().get())));
            if (kind == PepperKind.CHILI_PEPPER && HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
                helper.assertFalse(fromPepper.is(pepper.seeds().get()), "HarvestCraft makes chili seeds from chili peppers");
            } else {
                helper.assertTrue(fromPepper.is(pepper.seeds().get()), "a " + kind + " should give its seeds, gave " + fromPepper);
            }
        }
        helper.assertTrue(PepperKind.GHOST_PEPPER.wildBiomes() == null, "the ghost pepper never grows wild");

        // Eaten raw, an Extra Hot pepper warms you and keeps out the fire, but takes a moment to get over.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack ghost = new ItemStack(HotPeppers.GHOST_PEPPER.pepper().get());
        FoodProperties food = ghost.get(DataComponents.FOOD);
        helper.assertTrue(food != null && food.canAlwaysEat(), "you can always eat a ghost pepper, full or not");
        player.eat(level, ghost, food);
        helper.assertTrue(player.hasEffect(Knitting.WARMTH) && player.hasEffect(MobEffects.FIRE_RESISTANCE)
                && player.hasEffect(MobEffects.CONFUSION), "a raw ghost pepper gives Warmth, Fire Resistance and a dizzy spell");

        // HarvestCraft 2 Crops' chili pepper is as hot as this mod's, and its seeds are the wild ones.
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            Item theirs = MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "chilipepperitem");
            helper.assertTrue(HotPeppers.heatOf(new ItemStack(theirs)) == Heat.MEDIUM, "HarvestCraft's chili pepper is Medium");
            helper.assertTrue(HotPeppers.wildSeeds(PepperKind.CHILI_PEPPER) == MillTests.harvestCraftItem(HarvestCraftCompat.CROPS,
                    "chilipepperseeditem"), "with HarvestCraft, wild grass and traders give its chili seeds");
        } else {
            helper.assertTrue(HotPeppers.wildSeeds(PepperKind.CHILI_PEPPER) == HotPeppers.CHILI_PEPPER.seeds().get(),
                    "without HarvestCraft, this mod's chili seeds");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hotBiomeGrassDropsPepperSeeds(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(FIELD);
        Item jalapeno = HotPeppers.JALAPENO.seeds().get();
        Item habanero = HotPeppers.HABANERO.seeds().get();
        ColdFrameTests.withBiome(helper, Biomes.PLAINS, () -> helper.assertTrue(
                SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, jalapeno, null, 400) == 0
                        && SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, habanero, null, 400) == 0,
                "grass in the plains shouldn't drop pepper seeds"));
        ColdFrameTests.withBiome(helper, Biomes.JUNGLE, () -> {
            int found = SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, habanero, null, 2000);
            // About 30 times in 2000: 3%, and half of them habaneros (the other half chili peppers).
            helper.assertTrue(found > 0 && found < 120, "2000 jungle grass should give some habanero seeds, gave " + found);
            helper.assertTrue(SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, jalapeno, null, 1000) == 0, "jalapeños don't grow in jungles");
            helper.assertTrue(SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, habanero, new ItemStack(Items.SHEARS), 1000) == 0,
                    "grass cut with shears drops only the grass");
        });
        ColdFrameTests.withBiome(helper, Biomes.SAVANNA, () -> helper.assertTrue(
                SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, jalapeno, null, 2000) > 0, "savanna grass gives jalapeño seeds"));
        ColdFrameTests.withBiome(helper, Biomes.WOODED_BADLANDS, () -> helper.assertTrue(
                SakeTests.countDrops(level, pos, Blocks.SHORT_GRASS, jalapeno, null, 2000) > 0, "and so does badlands grass"));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void peppersFermentIntoMashAndBottleIntoSauce(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(CROCK, Fermentation.CROCK.get());
        FermentationCrockBlockEntity crock = helper.getBlockEntity(CROCK);
        // Eight habaneros in brine ferment into eight Habanero Mash.
        helper.assertTrue(crock.addIngredient(new ItemStack(HotPeppers.HABANERO.pepper().get(), 8), false) == 8, "habaneros go in");
        helper.assertTrue(crock.status() == FermentationCrockBlockEntity.Status.NEEDS_BRINE, "peppers need brine, got " + crock.status());
        crock.fillWithWater();
        crock.ferment(10_000);
        helper.assertTrue(crock.isFinished() && crock.getContents().is(HotPeppers.HABANERO.mash().get()) && crock.getContents().getCount() == 8,
                "eight habaneros should make eight Habanero Mash, got " + crock.getContents());
        // HarvestCraft's chili peppers ferment into chili mash too.
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            ItemStack theirs = new ItemStack(MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "chilipepperitem"));
            helper.assertTrue(crock.recipeFor(theirs, ItemStack.EMPTY).map(recipe -> recipe.result().is(HotPeppers.CHILI_PEPPER.mash().get()))
                    .orElse(false), "HarvestCraft's chili peppers ferment into Chili Mash");
        }

        // Two mash, a vinegar and two bottles make two bottles of sauce.
        Item vinegar = Fermentation.VINEGAR.get();
        List<ItemStack> grid = List.of(new ItemStack(HotPeppers.HABANERO.mash().get()), new ItemStack(HotPeppers.HABANERO.mash().get()),
                new ItemStack(vinegar), new ItemStack(Items.GLASS_BOTTLE), new ItemStack(Items.GLASS_BOTTLE));
        ItemStack sauce = craft(level, grid);
        helper.assertTrue(sauce.is(HotPeppers.HABANERO.sauce().get()) && sauce.getCount() == 2, "two Habanero Hot Sauce, got " + sauce);
        helper.assertTrue(sauce.is(HotPeppers.CONDIMENTS_HOTSAUCE) && sauce.is(HotPeppers.HOT_SAUCES) && sauce.is(HotPeppers.CONDIMENTS),
                "it's hot sauce to HarvestCraft's recipes (c:condiments/hotsauce)");
        helper.assertTrue(HotPeppers.sauceHeat(sauce) == Heat.HOT, "Habanero Hot Sauce is Hot");

        // Chili mash bottles into Food Extended's Hot Sauce when it's there, this mod's otherwise.
        boolean foodExtended = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED);
        Item chiliSauce = foodExtended ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "hotsauceitem")
                : HotPeppers.CHILI_PEPPER.sauce().get();
        ItemStack chili = craft(level, List.of(new ItemStack(HotPeppers.CHILI_PEPPER.mash().get()),
                new ItemStack(HotPeppers.CHILI_PEPPER.mash().get()), new ItemStack(vinegar), new ItemStack(Items.GLASS_BOTTLE),
                new ItemStack(Items.GLASS_BOTTLE)));
        helper.assertTrue(chili.is(chiliSauce) && chili.getCount() == 2, "chili mash should bottle into " + chiliSauce + ", got " + chili);
        helper.assertTrue(chili.is(HotPeppers.HOT_SAUCES) && HotPeppers.sauceHeat(chili) == Heat.MEDIUM, "chili sauce is Medium");

        // With honey, chili mash makes a mild sweet sauce.
        ItemStack sweet = craft(level, List.of(new ItemStack(HotPeppers.CHILI_PEPPER.mash().get()),
                new ItemStack(HotPeppers.CHILI_PEPPER.mash().get()), new ItemStack(Items.HONEY_BOTTLE), new ItemStack(vinegar),
                new ItemStack(Items.GLASS_BOTTLE), new ItemStack(Items.GLASS_BOTTLE)));
        helper.assertTrue(sweet.is(HotPeppers.SWEET_CHILI_SAUCE.get()) && sweet.getCount() == 2, "two Sweet Chili Sauce, got " + sweet);
        helper.assertTrue(HotPeppers.sauceHeat(sweet) == Heat.MILD, "Sweet Chili Sauce is Mild");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hotSauceSpicesFood(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack sauce = new ItemStack(HotPeppers.HABANERO.sauce().get());
        List<ItemStack> grid = new ArrayList<>(List.of(sauce, new ItemStack(Items.BREAD), new ItemStack(Items.BREAD), new ItemStack(Items.BREAD)));
        CraftingInput input = CraftingInput.of(2, 2, grid);
        RecipeHolder<CraftingRecipe> recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).orElse(null);
        helper.assertTrue(recipe != null && recipe.id().equals(ReikosFarming.id("spicing")), "a sauce and bread should match the spicing recipe");
        ItemStack spiced = recipe.value().assemble(input, level.registryAccess());
        helper.assertTrue(spiced.is(Items.BREAD) && spiced.getCount() == 3, "three bread spiced, got " + spiced);
        helper.assertTrue(spiced.get(HotPeppers.SPICED.get()) == Heat.HOT, "spiced Hot");
        FoodProperties plain = new ItemStack(Items.BREAD).get(DataComponents.FOOD);
        FoodProperties hot = spiced.get(DataComponents.FOOD);
        helper.assertTrue(hot.nutrition() == plain.nutrition() && hot.saturation() > plain.saturation(),
                "spiced food fills you for longer: saturation " + plain.saturation() + " -> " + hot.saturation());
        List<ItemStack> left = recipe.value().getRemainingItems(input);
        helper.assertTrue(left.stream().filter(stack -> stack.is(Items.GLASS_BOTTLE)).count() == 1, "the sauce's bottle comes back, left " + left);
        helper.assertTrue(HotPeppers.heatOf(spiced) == Heat.HOT, "spiced food is as hot as its sauce");

        // Eating it brings the sauce's effects.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getFoodData().setFoodLevel(10);
        player.eat(level, spiced.copyWithCount(1), hot);
        helper.assertTrue(player.hasEffect(Knitting.WARMTH) && player.hasEffect(MobEffects.MOVEMENT_SPEED) && player.hasEffect(MobEffects.DIG_SPEED),
                "Hot food gives Warmth, Speed and Haste");

        // Food can't be spiced twice, nor mixed, nor with two sauces, nor with nothing but sauce.
        helper.assertTrue(craft(level, List.of(sauce, spiced.copyWithCount(1))).isEmpty(), "spiced food can't be spiced again");
        helper.assertTrue(craft(level, List.of(sauce, new ItemStack(Items.BREAD), new ItemStack(Items.COOKED_BEEF))).isEmpty(),
                "two different foods don't spice together");
        helper.assertTrue(craft(level, List.of(sauce, new ItemStack(HotPeppers.JALAPENO.sauce().get()), new ItemStack(Items.BREAD))).isEmpty(),
                "one sauce at a time");
        helper.assertTrue(craft(level, List.of(sauce)).isEmpty(), "a sauce alone makes nothing");
        helper.assertTrue(craft(level, List.of(sauce, new ItemStack(Items.HONEY_BOTTLE))).isEmpty(), "drinks aren't spiced");
        List<ItemStack> nine = new ArrayList<>();
        nine.add(sauce);
        for (int i = 0; i < 8; i++) {
            nine.add(new ItemStack(Items.BAKED_POTATO));
        }
        ItemStack eight = craft(level, nine);
        helper.assertTrue(eight.is(Items.BAKED_POTATO) && eight.getCount() == 8, "a bottle spices up to eight, got " + eight);

        // An Extra Hot sauce adds Fire Resistance.
        ItemStack ghost = craft(level, List.of(new ItemStack(HotPeppers.GHOST_PEPPER.sauce().get()), new ItemStack(Items.COOKED_CHICKEN)));
        helper.assertTrue(ghost.get(DataComponents.FOOD).effects().stream()
                        .anyMatch(effect -> effect.effect().getEffect().value() == MobEffects.FIRE_RESISTANCE.value()),
                "Extra Hot food keeps out the fire");

        // Food Extended's Hot Sauce spices food too, as Medium.
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED)) {
            ItemStack theirs = new ItemStack(MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "hotsauceitem"));
            ItemStack spicedByTheirs = craft(level, List.of(theirs, new ItemStack(Items.BREAD)));
            helper.assertTrue(spicedByTheirs.get(HotPeppers.SPICED.get()) == Heat.MEDIUM, "Food Extended's Hot Sauce spices Medium");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ghostPepperIsCrossbredFromHabaneroAndChili(GameTestHelper helper) {
        BlockState habanero = ripe(HotPeppers.HABANERO.crop().get());
        checkGhostCross(helper, habanero, ripe(HotPeppers.CHILI_PEPPER.crop().get()));
        checkGhostCross(helper, ripe(HotPeppers.CHILI_PEPPER.crop().get()), habanero);
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            Block theirs = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "pamchilipeppercrop"));
            checkGhostCross(helper, habanero, ripe(theirs));
        }
        // Two habaneros don't cross.
        plot(helper, habanero, habanero);
        helper.assertTrue(Crossbreeding.possibleCrosses(helper.getLevel(), helper.absolutePos(STICKS)).isEmpty(), "habanero x habanero is nothing");
        helper.succeed();
    }

    private static void checkGhostCross(GameTestHelper helper, BlockState left, BlockState right) {
        plot(helper, left, right);
        List<RecipeHolder<CrossbreedingRecipe>> crosses = Crossbreeding.possibleCrosses(helper.getLevel(), helper.absolutePos(STICKS));
        helper.assertTrue(crosses.size() == 1 && crosses.get(0).value().result() == HotPeppers.GHOST_PEPPER.crop().get(),
                left.getBlock() + " x " + right.getBlock() + " should make a ghost pepper, got " + crosses);
        helper.assertTrue(Crossbreeding.tryCrossbreed(helper.getLevel(), helper.absolutePos(STICKS), helper.getLevel().getRandom(), 1, 1.0, 0.0),
                "the cross should take");
        helper.assertBlockState(STICKS, state -> state == HotPeppers.GHOST_PEPPER.crop().get().getStateForAge(0),
                () -> "a ghost pepper seedling should replace the sticks");
    }

    private static void plot(GameTestHelper helper, BlockState left, BlockState right) {
        for (BlockPos pos : List.of(LEFT, STICKS, RIGHT)) {
            helper.setBlock(pos.below(), Blocks.FARMLAND);
        }
        helper.setBlock(LEFT, left);
        helper.setBlock(RIGHT, right);
        helper.setBlock(STICKS, ModRegistries.CROP_STICKS.get());
    }

    private static BlockState ripe(Block block) {
        CropBlock crop = (CropBlock) block;
        return crop.getStateForAge(crop.getMaxAge());
    }

    static ItemStack craft(ServerLevel level, List<ItemStack> items) {
        CraftingInput input = CraftingInput.of(3, 3, padded(items));
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(holder -> holder.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
    }

    private static List<ItemStack> padded(List<ItemStack> items) {
        List<ItemStack> grid = new ArrayList<>(items);
        while (grid.size() < 9) {
            grid.add(ItemStack.EMPTY);
        }
        return grid;
    }

    private static void plantWith(GameTestHelper helper, Player player, ItemStack seed) {
        player.setItemInHand(InteractionHand.MAIN_HAND, seed);
        BlockPos farmland = helper.absolutePos(FIELD.below());
        seed.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(farmland).add(0, 0.5, 0), Direction.UP, farmland, false)));
    }

    private static int count(List<ItemStack> drops, Item item) {
        return drops.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

}
