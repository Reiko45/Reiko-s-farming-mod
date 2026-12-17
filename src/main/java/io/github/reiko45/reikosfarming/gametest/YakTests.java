package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.knitting.ColdWeather;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.knitting.YarnKind;
import io.github.reiko45.reikosfarming.livestock.FeedingTroughBlockEntity;
import io.github.reiko45.reikosfarming.livestock.Livestock;
import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import io.github.reiko45.reikosfarming.preserve.HerbPreserves;
import io.github.reiko45.reikosfarming.shearing.Shearing;
import io.github.reiko45.reikosfarming.shearing.ShearingStationBlockEntity;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.tea.TeaAndCoffee;
import io.github.reiko45.reikosfarming.teahouse.TeaHouse;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.yak.TeaChurnBlock;
import io.github.reiko45.reikosfarming.yak.TeaChurnBlockEntity;
import io.github.reiko45.reikosfarming.yak.YakEntity;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for yaks: their rich milk and Yak Butter, shearing them for fiber in their coat's colour (by hand and by the Shearing
 * Station) and its growing back, Yak Yarn and the warmest knitwear, the Tea Churn's Butter Tea, how they take to the cold and
 * the heat and to salt, and keeping all that through a save.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class YakTests {
    private static final BlockPos ANIMAL = new BlockPos(2, 1, 2);
    private static final BlockPos BLOCK = new BlockPos(1, 1, 3);

    private YakTests() {
    }

    private static YakEntity yak(GameTestHelper helper, YakEntity.Variant variant) {
        YakEntity yak = helper.spawnWithNoFreeWill(Yaks.ENTITY.get(), ANIMAL);
        yak.setVariant(variant);
        return yak;
    }

    // ---- milk and butter

    @GameTest(template = "empty")
    public static void aYakGivesRichMilkThatChurnsIntoYakButter(GameTestHelper helper) {
        YakEntity yak = yak(helper, YakEntity.Variant.BLACK);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        player.interactOn(yak, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().is(Yaks.YAK_MILK_BUCKET.get()),
                "a bucket on a yak fills with yak milk, got " + player.getMainHandItem());
        helper.assertTrue(MilkingParlor.milkFrom(yak, 0).is(Yaks.YAK_MILK_BUCKET.get())
                && MilkingParlor.milkFrom(yak, 2).is(Yaks.YAK_MILK_BOTTLE.get()), "the Milking Machine milks yak milk too");

        ItemStack bucket = new ItemStack(Yaks.YAK_MILK_BUCKET.get());
        helper.assertTrue(bucket.is(Tags.Items.BUCKETS_MILK) && bucket.is(ModTags.Items.MILK) && bucket.is(Dairy.DAIRY_MILK),
                "yak milk works wherever milk does");
        // Rich: three Yak Butter to a bucket, and cow's milk still churns into two butter.
        ServerLevel level = helper.getLevel();
        var yakButter = level.getRecipeManager().getRecipeFor(Dairy.CHURNING_TYPE.get(), new SingleRecipeInput(bucket), level);
        var cowButter = level.getRecipeManager().getRecipeFor(Dairy.CHURNING_TYPE.get(), new SingleRecipeInput(new ItemStack(Items.MILK_BUCKET)), level);
        helper.assertTrue(yakButter.isPresent() && yakButter.get().value().result().is(Yaks.YAK_BUTTER.get())
                && yakButter.get().value().result().getCount() == Yaks.BUTTER_PER_BUCKET,
                "a bucket of yak milk churns into 3 Yak Butter, got " + yakButter.map(r -> r.value().result()));
        helper.assertTrue(cowButter.isPresent() && cowButter.get().value().result().getCount() == 2
                && !cowButter.get().value().result().is(Yaks.YAK_BUTTER.get()), "a bucket of milk still churns into 2 butter");
        helper.assertTrue(new ItemStack(Yaks.YAK_BUTTER.get()).is(ModTags.Items.BUTTER), "Yak Butter is butter to recipes");
        cleanUp(helper);
    }

    // ---- fiber

    @GameTest(template = "empty")
    public static void shearingAYakCombsOutFiberInItsCoatsColour(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        YakEntity black = yak(helper, YakEntity.Variant.BLACK);
        helper.assertTrue(black.readyForShearing(), "a grown yak can be shorn");
        List<ItemStack> fiber = black.onSheared(null, new ItemStack(Items.SHEARS), level, black.blockPosition());
        int count = fiber.stream().mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(fiber.stream().allMatch(stack -> stack.is(Yaks.YAK_FIBER.get()) && Dyeing.colorOf(stack) == DyeColor.BLACK)
                && count >= 1, "a black yak gives black Yak Fiber, got " + fiber);
        helper.assertTrue(black.isShorn() && !black.readyForShearing() && black.ticksUntilFiber() > 0, "and is shorn for a while");
        helper.assertTrue(black.onSheared(null, new ItemStack(Items.SHEARS), level, black.blockPosition()).isEmpty(),
                "a shorn yak has no more to give");

        YakEntity white = helper.spawnWithNoFreeWill(Yaks.ENTITY.get(), new BlockPos(0, 1, 0));
        white.setVariant(YakEntity.Variant.WHITE);
        List<ItemStack> natural = white.onSheared(null, new ItemStack(Items.SHEARS), level, white.blockPosition());
        helper.assertTrue(!natural.isEmpty() && Dyeing.colorOf(natural.get(0)) == null, "a white yak's fiber is natural, got " + natural);
        YakEntity pied = helper.spawnWithNoFreeWill(Yaks.ENTITY.get(), new BlockPos(4, 1, 0));
        pied.setVariant(YakEntity.Variant.PIED);
        helper.assertTrue(Dyeing.colorOf(pied.onSheared(null, new ItemStack(Items.SHEARS), level, pied.blockPosition()).get(0)) == DyeColor.GRAY,
                "a pied yak's fiber comes out grey");
        YakEntity calf = helper.spawnWithNoFreeWill(Yaks.ENTITY.get(), new BlockPos(4, 1, 4));
        calf.setAge(-24000);
        helper.assertFalse(calf.readyForShearing(), "a calf has no long hair to shear yet");

        // Shears on a shorn yak say when its hair is back, and shear nothing.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        player.interactOn(black, InteractionHand.MAIN_HAND);
        helper.assertTrue(black.isShorn() && player.getMainHandItem().getDamageValue() == 0, "shears do nothing to a shorn yak");

        // A feed at a Feeding Trough grows it back at once.
        BlockPos troughPos = new BlockPos(3, 1, 4);
        helper.setBlock(troughPos, Livestock.FEEDING_TROUGH.get());
        FeedingTroughBlockEntity trough = helper.getBlockEntity(troughPos);
        trough.setFeed(10);
        AnimalCare.setFullness(black, 100.0F);
        AnimalCare.setFullness(white, 100.0F);
        AnimalCare.setFullness(pied, 100.0F);
        AnimalCare.setFullness(calf, 100.0F);
        Animal fed = trough.feedOne(level, helper.getBounds());
        helper.assertTrue(fed instanceof YakEntity grazed && !grazed.isShorn(), "a shorn yak grazes at the trough and its hair grows back");
        trough.setFeed(0);
        helper.setBlock(troughPos, Blocks.AIR);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void theShearingStationShearsYaks(GameTestHelper helper) {
        helper.setBlock(BLOCK, Shearing.SHEARING_STATION.get());
        ShearingStationBlockEntity station = helper.getBlockEntity(BLOCK);
        station.putShears(new ItemStack(Items.SHEARS));
        YakEntity yak = yak(helper, YakEntity.Variant.BROWN);

        helper.assertTrue(station.shearOne(helper.getLevel(), helper.getBounds()) == yak && yak.isShorn(), "the station shears the yak");
        helper.assertTrue(!station.wool().isEmpty() && station.wool().stream().allMatch(stack -> stack.is(Yaks.YAK_FIBER.get())
                && Dyeing.colorOf(stack) == DyeColor.BROWN), "brown Yak Fiber lands in its bin, got " + station.wool());
        helper.assertTrue(station.shearOne(helper.getLevel(), helper.getBounds()) == null, "a shorn yak has nothing more to give");
        station.takeShears();
        station.takeWool();
        helper.setBlock(BLOCK, Blocks.AIR);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void yakFiberSpinsIntoYarnThatKnitsTheWarmestClothes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack fiber = Dyeing.dyed(new ItemStack(Yaks.YAK_FIBER.get(), 2), DyeColor.BLACK);
        var spun = level.getRecipeManager().getRecipeFor(Knitting.SPINNING_TYPE.get(), new SingleRecipeInput(fiber), level);
        helper.assertTrue(spun.isPresent(), "Yak Fiber spins on the Spinning Wheel");
        ItemStack yarn = spun.get().value().assemble(new SingleRecipeInput(fiber), level.registryAccess());
        helper.assertTrue(yarn.is(Knitting.YAK_YARN.get()) && yarn.getCount() == 2 && Dyeing.colorOf(yarn) == DyeColor.BLACK,
                "two black fiber spin into two black Yak Yarn, got " + yarn);
        helper.assertTrue(YarnKind.of(new ItemStack(Knitting.YAK_YARN.get())) == YarnKind.YAK && yarn.is(Knitting.YARN), "it's yak yarn");

        // A yak sweater is the warmest of all: 2 for a sweater, and 2 more for yak yarn (llama only adds 1).
        ItemStack y = new ItemStack(Knitting.YAK_YARN.get());
        ItemStack n = new ItemStack(Knitting.KNITTING_NEEDLES.get());
        ItemStack sweater = craft(helper, Arrays.asList(y, n, y, y, y, y, y, y, y));
        helper.assertTrue(sweater.is(Knitting.SWEATER.get()) && sweater.get(Knitting.KNIT_YARN.get()) == YarnKind.YAK,
                "yak yarn knits a yak sweater, got " + sweater);
        helper.assertTrue(ColdWeather.warmthOf(sweater) == 4, "a yak sweater has warmth 4, not " + ColdWeather.warmthOf(sweater));

        // Four fiber make a block of wool in their colour, two weave a Woolen Cloth.
        ItemStack white = craft(helper, new ArrayList<>(Collections.nCopies(4, new ItemStack(Yaks.YAK_FIBER.get()))));
        helper.assertTrue(white.is(Items.WHITE_WOOL), "four natural fiber make white wool, got " + white);
        ItemStack blackWool = craft(helper, new ArrayList<>(Collections.nCopies(4, Dyeing.dyed(new ItemStack(Yaks.YAK_FIBER.get()), DyeColor.BLACK))));
        helper.assertTrue(blackWool.is(Items.BLACK_WOOL), "four black fiber make black wool, got " + blackWool);
        var woven = level.getRecipeManager().getRecipeFor(Textiles.WEAVING_TYPE.get(), new SingleRecipeInput(fiber), level);
        helper.assertTrue(woven.isPresent() && woven.get().value().assemble(new SingleRecipeInput(fiber), level.registryAccess())
                .is(Textiles.WOOLEN_CLOTH.get()), "Yak Fiber weaves into Woolen Cloth");
        helper.succeed();
    }

    // ---- butter tea

    @GameTest(template = "empty")
    public static void theTeaChurnChurnsTeaButterAndSaltIntoButterTea(GameTestHelper helper) {
        helper.setBlock(BLOCK, Yaks.TEA_CHURN.get());
        TeaChurnBlockEntity churn = helper.getBlockEntity(BLOCK);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TeaAndCoffee.TEA.get(), 5));
        for (int i = 0; i < 5; i++) {
            helper.useBlock(BLOCK, player);
        }
        helper.assertTrue(churn.tea() == TeaChurnBlockEntity.CAPACITY, "four cups of tea go in, not " + churn.tea());
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "and the fifth stays in hand");
        helper.assertTrue(helper.getBlockState(BLOCK).getValue(TeaChurnBlock.LIQUID) == TeaChurnBlock.Liquid.TEA, "the tea shows at the top");
        helper.assertTrue(churn.plunge() == TeaChurnBlockEntity.Result.NO_BUTTER, "it won't churn without butter");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Yaks.YAK_BUTTER.get(), 2));
        helper.useBlock(BLOCK, player);
        helper.useBlock(BLOCK, player);
        helper.assertTrue(churn.hasButter() && player.getMainHandItem().getCount() == 1, "one Yak Butter goes in");
        helper.assertTrue(churn.plunge() == TeaChurnBlockEntity.Result.NO_SALT, "nor without salt");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HerbPreserves.SALT.get()));
        helper.useBlock(BLOCK, player);
        helper.assertTrue(churn.hasSalt() && player.getMainHandItem().isEmpty(), "salt goes in");

        // Plunged with an empty hand, it churns.
        for (int i = 0; i < churn.plungesNeeded(); i++) {
            helper.useBlock(BLOCK, player);
        }
        helper.assertTrue(churn.butterTea() == TeaChurnBlockEntity.CAPACITY && churn.tea() == 0 && !churn.hasButter() && !churn.hasSalt(),
                "the tea is churned into four Butter Tea, got " + churn.butterTea());
        helper.assertTrue(helper.getBlockState(BLOCK).getValue(TeaChurnBlock.LIQUID) == TeaChurnBlock.Liquid.BUTTER_TEA, "pale at the top");

        // Poured into a bowl, or a Teacup.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOWL));
        helper.useBlock(BLOCK, player);
        helper.assertTrue(player.getMainHandItem().is(Yaks.BUTTER_TEA.get()), "a bowl takes a Butter Tea, got " + player.getMainHandItem());
        ItemStack cup = churn.pourOut(new ItemStack(TeaHouse.TEACUP.get()));
        helper.assertTrue(cup.is(TeaHouse.FILLED_TEACUP.get()) && Drinkware.drinkIn(cup) == Yaks.BUTTER_TEA.get(),
                "a Teacup takes a cup of it, got " + cup);
        helper.assertTrue(churn.butterTea() == 2, "two left");
        helper.assertTrue(churn.plunge() != TeaChurnBlockEntity.Result.CHURNING, "it won't churn again till it's poured out");

        ItemStack tea = new ItemStack(Yaks.BUTTER_TEA.get());
        helper.assertTrue(tea.is(TeaAndCoffee.TEA_DRINKS) && tea.is(Knitting.WARMING_FOODS) && tea.is(TeaHouse.TEACUP_DRINKS),
                "Butter Tea is a tea that warms you");
        helper.assertTrue(tea.getCraftingRemainingItem().is(Items.BOWL), "and leaves its bowl");
        helper.setBlock(BLOCK, Blocks.AIR);
        cleanUp(helper);
    }

    // ---- the cold, salt, breeding and saving

    @GameTest(template = "empty")
    public static void yaksLoveTheColdAndSulkInTheHeat(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        YakEntity yak = yak(helper, YakEntity.Variant.BROWN);
        AnimalCare.setFullness(yak, 100.0F);
        helper.assertFalse(yak.canFreeze(), "a yak never freezes in powder snow");
        float[] mood = new float[3];
        ColdFrameTests.withBiome(helper, Biomes.PLAINS, () -> mood[0] = AnimalCare.moodTarget(level, yak));
        ColdFrameTests.withBiome(helper, Biomes.SNOWY_SLOPES, () -> {
            helper.assertTrue(Yaks.climate(level, yak.blockPosition()) == Yaks.Climate.COLD, "snowy slopes are cold");
            mood[1] = AnimalCare.moodTarget(level, yak);
        });
        ColdFrameTests.withBiome(helper, Biomes.DESERT, () -> {
            helper.assertTrue(Yaks.climate(level, yak.blockPosition()) == Yaks.Climate.HOT, "a desert is hot");
            mood[2] = AnimalCare.moodTarget(level, yak);
        });
        helper.assertTrue(mood[1] > mood[0] && mood[2] < mood[0], "happier in the snow and glummer in the desert than on the plains: "
                + Arrays.toString(mood));
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aYakComesToSaltAndTakesItAsATreatOnceADay(GameTestHelper helper) {
        YakEntity yak = yak(helper, YakEntity.Variant.BLACK);
        ItemStack salt = new ItemStack(HerbPreserves.SALT.get(), 2);
        helper.assertTrue(Yaks.isSaltLick(salt) && !yak.isFood(salt), "salt draws a yak, but isn't food to breed it");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, salt);
        player.interactOn(yak, InteractionHand.MAIN_HAND);
        helper.assertTrue(AnimalCare.hadATreatToday(yak) && player.getMainHandItem().getCount() == 1, "it licks up the salt as a treat");
        player.interactOn(yak, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "but only once a day");
        helper.assertTrue(yak.isFood(new ItemStack(Items.WHEAT)), "it eats wheat");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aYakKeepsItsCoatAndShearingThroughASaveAndCalvesTakeAParentsCoat(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        YakEntity yak = yak(helper, YakEntity.Variant.PIED);
        yak.onSheared(null, new ItemStack(Items.SHEARS), level, yak.blockPosition());
        long wait = yak.ticksUntilFiber();
        CompoundTag saved = yak.saveWithoutId(new CompoundTag());
        YakEntity loaded = Yaks.ENTITY.get().create(level);
        helper.assertTrue(loaded != null, "a yak can be made");
        loaded.load(saved);
        helper.assertTrue(loaded.getVariant() == YakEntity.Variant.PIED && loaded.isShorn() && loaded.ticksUntilFiber() == wait,
                "the coat, the shearing and when the hair's back are kept");

        YakEntity mother = helper.spawnWithNoFreeWill(Yaks.ENTITY.get(), new BlockPos(0, 1, 0));
        mother.setVariant(YakEntity.Variant.WHITE);
        YakEntity father = helper.spawnWithNoFreeWill(Yaks.ENTITY.get(), new BlockPos(4, 1, 0));
        father.setVariant(YakEntity.Variant.WHITE);
        for (int i = 0; i < 8; i++) {
            YakEntity calf = mother.getBreedOffspring(level, father);
            helper.assertTrue(calf != null && calf.getVariant() == YakEntity.Variant.WHITE, "two white yaks have white calves");
        }
        cleanUp(helper);
    }

    // --- Helpers

    private static ItemStack craft(GameTestHelper helper, List<ItemStack> items) {
        List<ItemStack> grid = new ArrayList<>(items);
        while (grid.size() < 9) {
            grid.add(ItemStack.EMPTY);
        }
        CraftingInput input = CraftingInput.of(3, 3, grid);
        return helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .map(recipe -> recipe.value().assemble(input, helper.getLevel().registryAccess()))
                .orElse(ItemStack.EMPTY);
    }

    /** Removes the test's animals and any items, then passes. */
    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds();
        helper.getLevel().getEntitiesOfClass(Animal.class, bounds).forEach(Animal::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
