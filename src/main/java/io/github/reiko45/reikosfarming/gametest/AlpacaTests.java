package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.alpaca.AlpacaEntity;
import io.github.reiko45.reikosfarming.alpaca.AlpacaShade;
import io.github.reiko45.reikosfarming.alpaca.Alpacas;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.knitting.ColdWeather;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.knitting.SpinningWheelBlockEntity;
import io.github.reiko45.reikosfarming.knitting.YarnKind;
import io.github.reiko45.reikosfarming.livestock.FeedingTroughBlockEntity;
import io.github.reiko45.reikosfarming.livestock.Livestock;
import io.github.reiko45.reikosfarming.shearing.Shearing;
import io.github.reiko45.reikosfarming.shearing.ShearingStationBlockEntity;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for alpacas: shearing fiber in their natural shade (by hand and by the Shearing Station) and its growing back, fine
 * yarn that keeps the shade, soft knitwear in that shade, dyeing, the herd they need, crias blending their parents' shades,
 * and keeping all that through a save.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AlpacaTests {
    private static final BlockPos ANIMAL = new BlockPos(2, 1, 2);
    private static final BlockPos BLOCK = new BlockPos(1, 1, 3);

    private AlpacaTests() {
    }

    private static AlpacaEntity alpaca(GameTestHelper helper, BlockPos pos, AlpacaShade shade) {
        AlpacaEntity alpaca = helper.spawnWithNoFreeWill(Alpacas.ENTITY.get(), pos);
        alpaca.setShade(shade);
        return alpaca;
    }

    @GameTest(template = "empty")
    public static void shearingAnAlpacaGivesFiberInItsShade(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AlpacaEntity fawn = alpaca(helper, ANIMAL, AlpacaShade.FAWN);
        helper.assertTrue(fawn.readyForShearing(), "a grown alpaca can be shorn");
        List<ItemStack> fiber = fawn.onSheared(null, new ItemStack(Items.SHEARS), level, fawn.blockPosition());
        int count = fiber.stream().mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(fiber.stream().allMatch(stack -> stack.is(Alpacas.ALPACA_FIBER.get()) && Alpacas.shadeOf(stack) == AlpacaShade.FAWN)
                && count >= Alpacas.MIN_FIBER, "a fawn alpaca gives two or more fawn Alpaca Fiber, got " + fiber);
        helper.assertTrue(fawn.isShorn() && !fawn.readyForShearing() && fawn.ticksUntilFleece() > 0, "and is shorn for a while");
        helper.assertTrue(fawn.onSheared(null, new ItemStack(Items.SHEARS), level, fawn.blockPosition()).isEmpty(),
                "a shorn alpaca has no more to give");
        AlpacaEntity cria = alpaca(helper, new BlockPos(4, 1, 4), AlpacaShade.WHITE);
        cria.setAge(-24000);
        helper.assertFalse(cria.readyForShearing(), "a cria has no fleece to shear yet");

        // Shears on a shorn alpaca shear nothing; a hay bale grows its fleece back at once.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        player.interactOn(fawn, InteractionHand.MAIN_HAND);
        helper.assertTrue(fawn.isShorn() && player.getMainHandItem().getDamageValue() == 0, "shears do nothing to a shorn alpaca");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.HAY_BLOCK, 2));
        player.interactOn(fawn, InteractionHand.MAIN_HAND);
        helper.assertTrue(!fawn.isShorn() && player.getMainHandItem().getCount() == 1, "a hay bale by hand grows the fleece back");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void theShearingStationAndTheTroughLookAfterAlpacas(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(BLOCK, Shearing.SHEARING_STATION.get());
        ShearingStationBlockEntity station = helper.getBlockEntity(BLOCK);
        station.putShears(new ItemStack(Items.SHEARS));
        AlpacaEntity alpaca = alpaca(helper, ANIMAL, AlpacaShade.SILVER_GREY);
        helper.assertTrue(station.shearOne(level, helper.getBounds()) == alpaca && alpaca.isShorn(), "the station shears the alpaca");
        helper.assertTrue(!station.wool().isEmpty() && station.wool().stream().allMatch(stack -> stack.is(Alpacas.ALPACA_FIBER.get())
                && Alpacas.shadeOf(stack) == AlpacaShade.SILVER_GREY), "silver grey fiber lands in its bin, got " + station.wool());
        station.takeShears();
        station.takeWool();
        helper.setBlock(BLOCK, Blocks.AIR);

        // A feed at a Feeding Trough grows the fleece back.
        BlockPos troughPos = new BlockPos(3, 1, 4);
        helper.setBlock(troughPos, Livestock.FEEDING_TROUGH.get());
        FeedingTroughBlockEntity trough = helper.getBlockEntity(troughPos);
        trough.setFeed(10);
        AnimalCare.setFullness(alpaca, 100.0F);
        Animal fed = trough.feedOne(level, helper.getBounds());
        helper.assertTrue(fed == alpaca && !alpaca.isShorn(), "a shorn alpaca grazes at the trough and its fleece grows back");
        trough.setFeed(0);
        helper.setBlock(troughPos, Blocks.AIR);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void alpacaFiberSpinsIntoTwiceAsMuchYarnInItsShade(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack fiber = Alpacas.fiberFrom(AlpacaShade.BROWN, 1);
        var spun = level.getRecipeManager().getRecipeFor(Knitting.SPINNING_TYPE.get(), new SingleRecipeInput(fiber), level);
        helper.assertTrue(spun.isPresent(), "Alpaca Fiber spins on the Spinning Wheel");
        ItemStack yarn = spun.get().value().assemble(new SingleRecipeInput(fiber), level.registryAccess());
        helper.assertTrue(yarn.is(Knitting.ALPACA_YARN.get()) && yarn.getCount() == Alpacas.YARN_PER_FIBER
                        && Alpacas.shadeOf(yarn) == AlpacaShade.BROWN, "one brown fiber spins into two brown Alpaca Yarn, got " + yarn);
        helper.assertTrue(YarnKind.of(yarn) == YarnKind.ALPACA && yarn.is(Knitting.YARN), "it's alpaca yarn");
        helper.assertTrue(SpinningWheelBlockEntity.colorOf(yarn) == AlpacaShade.BROWN.color(), "in the brown of its fleece");

        // Dye takes the place of the shade, and dyed fiber spins dyed yarn.
        ItemStack dyed = Dyeing.dyed(Alpacas.fiberFrom(AlpacaShade.WHITE, 1), DyeColor.RED);
        helper.assertTrue(Dyeing.colorOf(dyed) == DyeColor.RED && Alpacas.shadeOf(dyed) == null, "dyed fiber is red, with no shade");
        ItemStack redYarn = spun.get().value().assemble(new SingleRecipeInput(dyed), level.registryAccess());
        helper.assertTrue(Dyeing.colorOf(redYarn) == DyeColor.RED && Alpacas.shadeOf(redYarn) == null, "and spins red yarn, got " + redYarn);
        helper.assertTrue(new ItemStack(Alpacas.ALPACA_FIBER.get()).is(Dyeing.VAT_DYEABLE), "the Dye Vat takes Alpaca Fiber");

        // Two weave a Woolen Cloth.
        ItemStack two = Alpacas.fiberFrom(AlpacaShade.BLACK, 2);
        var woven = level.getRecipeManager().getRecipeFor(Textiles.WEAVING_TYPE.get(), new SingleRecipeInput(two), level);
        helper.assertTrue(woven.isPresent() && woven.get().value().assemble(new SingleRecipeInput(two), level.registryAccess())
                .is(Textiles.WOOLEN_CLOTH.get()), "Alpaca Fiber weaves into Woolen Cloth");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void alpacaKnitwearIsSoftWarmAndInItsShade(GameTestHelper helper) {
        ItemStack y = new ItemStack(Knitting.ALPACA_YARN.get());
        y.set(Alpacas.SHADE.get(), AlpacaShade.FAWN);
        ItemStack n = new ItemStack(Knitting.KNITTING_NEEDLES.get());
        ItemStack sweater = craft(helper, Arrays.asList(y, n, y, y, y, y, y, y, y));
        helper.assertTrue(sweater.is(Knitting.SWEATER.get()) && sweater.get(Knitting.KNIT_YARN.get()) == YarnKind.ALPACA,
                "alpaca yarn knits an alpaca sweater, got " + sweater);
        helper.assertTrue(ColdWeather.warmthOf(sweater) == 3, "an alpaca sweater has warmth 3 (2, and 1 for alpaca), not "
                + ColdWeather.warmthOf(sweater));
        var color = sweater.get(DataComponents.DYED_COLOR);
        helper.assertTrue(color != null && color.rgb() == AlpacaShade.FAWN.color(), "it's fawn, without any dye, got " + color);
        ItemStack w = new ItemStack(Knitting.WOOL_YARN.get());
        ItemStack wool = craft(helper, Arrays.asList(w, n, w, w, w, w, w, w, w));
        helper.assertTrue(sweater.getMaxDamage() == wool.getMaxDamage() * 2, "and lasts twice as long as a wool one");
        helper.succeed();
    }

    /** In a batch of its own, so no other test's alpacas are near enough to count as its herd. */
    @GameTest(template = "empty", batch = "alpaca_herd")
    public static void anAlpacaWantsAHerd(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AlpacaEntity alone = alpaca(helper, ANIMAL, AlpacaShade.WHITE);
        AnimalCare.setFullness(alone, 100.0F);
        helper.assertTrue(Alpacas.herdMood(alone) == Alpacas.MOOD_ALONE, "an alpaca on its own is lonely");
        float lonely = AnimalCare.moodTarget(level, alone);
        alpaca(helper, new BlockPos(0, 1, 0), AlpacaShade.BLACK);
        helper.assertTrue(Alpacas.herdMood(alone) == Alpacas.MOOD_PAIR, "with one other it's uneasy");
        alpaca(helper, new BlockPos(4, 1, 0), AlpacaShade.FAWN);
        helper.assertTrue(Alpacas.herdMood(alone) == 0.0F && AnimalCare.moodTarget(level, alone) > lonely,
                "with two others it's content, and happier than alone");
        helper.assertTrue(alone.isFood(new ItemStack(Items.WHEAT)) && alone.isFood(new ItemStack(Items.HAY_BLOCK)), "alpacas eat wheat and hay");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void criasTakeAfterAParentOrBlendTheirShades(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AlpacaEntity white = alpaca(helper, ANIMAL, AlpacaShade.WHITE);
        AlpacaEntity black = alpaca(helper, new BlockPos(0, 1, 0), AlpacaShade.BLACK);
        Set<AlpacaShade> seen = EnumSet.noneOf(AlpacaShade.class);
        for (int i = 0; i < 60; i++) {
            AlpacaEntity cria = white.getBreedOffspring(level, black);
            helper.assertTrue(cria != null, "two alpacas have a cria");
            seen.add(cria.getShade());
        }
        helper.assertTrue(seen.contains(AlpacaShade.SILVER_GREY) && (seen.contains(AlpacaShade.WHITE) || seen.contains(AlpacaShade.BLACK))
                && EnumSet.of(AlpacaShade.WHITE, AlpacaShade.BLACK, AlpacaShade.SILVER_GREY).containsAll(seen),
                "white and black make white, black or now and then silver grey crias, got " + seen);
        helper.assertTrue(AlpacaShade.blend(AlpacaShade.WHITE, AlpacaShade.FAWN) == AlpacaShade.BEIGE
                && AlpacaShade.blend(AlpacaShade.BROWN, AlpacaShade.BLACK) == AlpacaShade.DARK_BROWN
                && AlpacaShade.blend(AlpacaShade.FAWN, AlpacaShade.SILVER_GREY) == AlpacaShade.ROSE_GREY
                && AlpacaShade.blend(AlpacaShade.FAWN, AlpacaShade.FAWN) == null, "shades blend as alpaca breeders know them");
        AlpacaEntity other = alpaca(helper, new BlockPos(4, 1, 0), AlpacaShade.FAWN);
        AlpacaEntity fawn = alpaca(helper, new BlockPos(4, 1, 4), AlpacaShade.FAWN);
        for (int i = 0; i < 10; i++) {
            helper.assertTrue(fawn.getBreedOffspring(level, other).getShade() == AlpacaShade.FAWN, "two fawns have fawn crias");
        }
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void anAlpacaKeepsItsShadeAndShearingThroughASave(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AlpacaEntity alpaca = alpaca(helper, ANIMAL, AlpacaShade.ROSE_GREY);
        alpaca.onSheared(null, new ItemStack(Items.SHEARS), level, alpaca.blockPosition());
        long wait = alpaca.ticksUntilFleece();
        CompoundTag saved = alpaca.saveWithoutId(new CompoundTag());
        AlpacaEntity loaded = Alpacas.ENTITY.get().create(level);
        helper.assertTrue(loaded != null, "an alpaca can be made");
        loaded.load(saved);
        helper.assertTrue(loaded.getShade() == AlpacaShade.ROSE_GREY && loaded.isShorn() && loaded.ticksUntilFleece() == wait,
                "the shade, the shearing and when the fleece is back are kept");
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
