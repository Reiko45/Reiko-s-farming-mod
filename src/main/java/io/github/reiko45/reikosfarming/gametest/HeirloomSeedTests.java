package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizers;
import io.github.reiko45.reikosfarming.heirloom.HeirloomTrait;
import io.github.reiko45.reikosfarming.heirloom.HeirloomTraits;
import io.github.reiko45.reikosfarming.heirloom.Heirlooms;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for heirloom seeds: saving seed with Paper, crops that remember their line and save their seed again, traits gained
 * over the generations (and which ones, for how a crop was grown), and what Hardiness, Size and Flavor do.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HeirloomSeedTests {
    private static final BlockPos FIELD = new BlockPos(1, 1, 1);
    private static final BlockPos PLAIN = new BlockPos(3, 1, 1);
    private static final CropBlock WHEAT = (CropBlock) Blocks.WHEAT;

    private HeirloomSeedTests() {
    }

    @GameTest(template = "empty")
    public static void paperSavesSeedAsHeirloomSeed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack paper = new ItemStack(Items.PAPER);
        ItemStack seeds = new ItemStack(Items.WHEAT_SEEDS);
        ItemStack saved = HotPepperTests.craft(level, List.of(seeds, seeds, seeds, seeds, paper));
        helper.assertTrue(saved.is(Items.WHEAT_SEEDS) && saved.getCount() == 4, "four wheat seeds and paper save four, got " + saved);
        helper.assertTrue(HeirloomTraits.NONE.equals(Heirlooms.get(saved)), "newly saved seed has no traits yet, has " + Heirlooms.get(saved));
        helper.assertTrue(saved.getHoverName().getContents() instanceof TranslatableContents name && name.getKey().equals("item.reikosfarming.heirloom_seed"),
                "it's called heirloom seed, not " + saved.getHoverName());

        // A carrot plants itself, so it's saved as it is.
        ItemStack carrot = new ItemStack(Items.CARROT);
        ItemStack carrots = HotPepperTests.craft(level, List.of(carrot, carrot, paper));
        helper.assertTrue(carrots.is(Items.CARROT) && carrots.getCount() == 2 && Heirlooms.isHeirloom(carrots),
                "carrots are saved as heirloom carrots, got " + carrots);

        // Seeds of two kinds, two sheets of paper, or no paper at all: nothing.
        helper.assertFalse(Heirlooms.isHeirloom(HotPepperTests.craft(level, List.of(seeds, new ItemStack(Items.BEETROOT_SEEDS), paper))),
                "two kinds of seed at once can't be saved");
        helper.assertFalse(Heirlooms.isHeirloom(HotPepperTests.craft(level, List.of(seeds, paper, paper))), "one sheet of paper, not two");
        helper.assertFalse(Heirlooms.isHeirloom(HotPepperTests.craft(level, List.of(seeds, seeds))), "it needs paper");
        // Saved seed isn't saved again (and gains nothing by it).
        helper.assertFalse(Heirlooms.isHeirloom(HotPepperTests.craft(level, List.of(saved.copyWithCount(1), paper))),
                "heirloom seed can't be saved over again");

        // A gold-quality crop gives two seeds that are a little Flavorful already.
        ItemStack goldWheat = CropQuality.withQuality(new ItemStack(Items.WHEAT), Quality.GOLD);
        ItemStack fromGold = HotPepperTests.craft(level, List.of(goldWheat, paper));
        helper.assertTrue(fromGold.is(Items.WHEAT_SEEDS) && fromGold.getCount() == 2, "gold wheat saves two wheat seeds, got " + fromGold);
        helper.assertTrue(HeirloomTraits.NONE.with(HeirloomTrait.FLAVOR, 1).equals(Heirlooms.get(fromGold)),
                "seed from a gold crop starts with a star of Flavor, has " + Heirlooms.get(fromGold));
        helper.assertFalse(Heirlooms.isHeirloom(HotPepperTests.craft(level, List.of(new ItemStack(Items.WHEAT), paper))),
                "plain wheat isn't good enough to save seed from");

        // The same line stacks; different lines don't.
        HeirloomTraits hardy = HeirloomTraits.NONE.with(HeirloomTrait.HARDINESS, 2);
        helper.assertTrue(ItemStack.isSameItemSameComponents(Heirlooms.seed(Items.WHEAT_SEEDS, 1, hardy), Heirlooms.seed(Items.WHEAT_SEEDS, 3, hardy)),
                "heirloom seeds of the same line stack");
        helper.assertFalse(ItemStack.isSameItemSameComponents(Heirlooms.seed(Items.WHEAT_SEEDS, 1, hardy), saved),
                "heirloom seeds of different lines don't");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void heirloomCropRemembersItsLineAndSavesItsSeed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        double chance = Config.HEIRLOOM_TRAIT_CHANCE.get();
        Config.HEIRLOOM_TRAIT_CHANCE.set(1.0);
        try {
            HeirloomTraits hardy = HeirloomTraits.NONE.with(HeirloomTrait.HARDINESS, 1);
            plant(helper, FIELD, Heirlooms.seed(Items.WHEAT_SEEDS, 2, hardy));
            plant(helper, PLAIN, new ItemStack(Items.WHEAT_SEEDS, 2));
            BlockPos pos = helper.absolutePos(FIELD);
            helper.assertBlockPresent(Blocks.WHEAT, FIELD);
            helper.assertTrue(hardy.equals(Heirlooms.traitsAt(level, pos)), "the crop remembers its line, got " + Heirlooms.traitsAt(level, pos));
            helper.assertTrue(Heirlooms.traitsAt(level, helper.absolutePos(PLAIN)) == null, "a crop from plain seed has no line");

            // Broken before it's ripe, it gives its one seed back, as heirloom seed.
            List<ItemStack> young = Block.getDrops(WHEAT.getStateForAge(3), level, pos, null);
            helper.assertTrue(heirlooms(young, hardy) == 1 && plain(young, Items.WHEAT_SEEDS) == 0,
                    "an unripe heirloom crop gives its heirloom seed back, gave " + young);

            // Ripe, it saves its seed again (up to heirloomSavedSeeds of what it drops), a generation on.
            List<ItemStack> ripe = Block.getDrops(WHEAT.getStateForAge(CropBlock.MAX_AGE), level, pos, null);
            List<ItemStack> saved = ripe.stream().filter(Heirlooms::isHeirloom).toList();
            int count = saved.stream().mapToInt(ItemStack::getCount).sum();
            helper.assertTrue(count >= 1 && count <= Config.HEIRLOOM_SAVED_SEEDS.get() && saved.stream().allMatch(stack -> stack.is(Items.WHEAT_SEEDS)),
                    "a ripe heirloom crop saves its seed, gave " + ripe);
            HeirloomTraits next = Heirlooms.get(saved.getFirst());
            helper.assertTrue(next.total() == 2 && next.hardiness() >= 1, "the saved seed gained a trait, has " + next);
            helper.assertTrue(plain(ripe, Items.WHEAT) >= 1, "and the wheat comes off as usual, gave " + ripe);
            // Still standing (as if picked and replanted), the crop carries on the new generation.
            helper.assertTrue(next.equals(Heirlooms.traitsAt(level, pos)), "the replanted crop carries on the line");

            // Picked by hand, it replants itself and carries on the line too.
            level.setBlock(pos, WHEAT.getStateForAge(CropBlock.MAX_AGE), Block.UPDATE_ALL);
            List<ItemStack> picked = new ArrayList<>();
            helper.assertTrue(RightClickHarvest.harvest(level, pos, level.getBlockState(pos), null, ItemStack.EMPTY, picked::add), "it's picked");
            helper.assertBlockState(FIELD, state -> state.is(Blocks.WHEAT) && WHEAT.getAge(state) == 0, () -> "the wheat is replanted");
            HeirloomTraits third = Heirlooms.traitsAt(level, pos);
            helper.assertTrue(third != null && third.total() == 3, "and the line goes on a generation, has " + third);
        } finally {
            Config.HEIRLOOM_TRAIT_CHANCE.set(chance);
        }

        // Broken for good, it's forgotten.
        helper.setBlock(FIELD, Blocks.AIR);
        helper.succeedWhen(() -> helper.assertTrue(Heirlooms.traitsOf(level, helper.absolutePos(FIELD), Blocks.WHEAT.defaultBlockState()) == null,
                "a broken heirloom crop should be forgotten"));
    }

    @GameTest(template = "empty")
    public static void traitsComeFromHowTheCropWasGrown(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(FIELD);
        // Dry farmland favours Hardiness.
        helper.setBlock(FIELD.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 0));
        helper.setBlock(FIELD, WHEAT.getStateForAge(CropBlock.MAX_AGE));
        helper.assertTrue(Heirlooms.favours(level, pos, HeirloomTrait.HARDINESS, List.of()), "dry farmland makes for hardy seed");
        // Fertilized soil favours Size.
        SoilFertilizers.fertilizeSoil(level, pos.below(), FertilizerType.YIELD, true, 0);
        helper.assertTrue(Heirlooms.favours(level, pos, HeirloomTrait.SIZE, List.of()), "fertilized soil makes for big crops");
        helper.assertFalse(Heirlooms.favours(level, pos, HeirloomTrait.HARDINESS, List.of()),
                "warm, watered, healthy ground doesn't make for hardy seed (soil " + level.getBlockState(pos.below()) + ")");
        // A silver or gold harvest favours Flavor.
        List<ItemStack> gold = List.of(CropQuality.withQuality(new ItemStack(Items.WHEAT), Quality.GOLD));
        helper.assertTrue(Heirlooms.favours(level, pos, HeirloomTrait.FLAVOR, gold), "a gold harvest makes for flavorful seed");

        double chance = Config.HEIRLOOM_TRAIT_CHANCE.get();
        try {
            Config.HEIRLOOM_TRAIT_CHANCE.set(1.0);
            RandomSource random = new XoroshiroRandomSource(5L);
            // Only one trait left to gain: it's that one.
            HeirloomTraits almost = new HeirloomTraits(3, 3, 1);
            helper.assertTrue(new HeirloomTraits(3, 3, 2).equals(Heirlooms.nextGeneration(level, pos, almost, List.of(), random)),
                    "the one trait not at its best goes up");
            HeirloomTraits best = new HeirloomTraits(3, 3, 3);
            helper.assertTrue(best.equals(Heirlooms.nextGeneration(level, pos, best, List.of(), random)), "a line at its best stays so");
            // The traits it was grown for come up more often, in proportion to their weights.
            int[] weights = new int[HeirloomTrait.values().length];
            int total = 0;
            for (HeirloomTrait trait : HeirloomTrait.values()) {
                weights[trait.ordinal()] = 1 + (Heirlooms.favours(level, pos, trait, gold) ? Heirlooms.FAVOURED_WEIGHT : 0);
                total += weights[trait.ordinal()];
            }
            int[] gained = new int[HeirloomTrait.values().length];
            for (int i = 0; i < 400; i++) {
                HeirloomTraits next = Heirlooms.nextGeneration(level, pos, HeirloomTraits.NONE, gold, random);
                helper.assertTrue(next.total() == 1, "one trait a generation, got " + next);
                for (HeirloomTrait trait : HeirloomTrait.values()) {
                    gained[trait.ordinal()] += next.level(trait);
                }
            }
            for (HeirloomTrait trait : HeirloomTrait.values()) {
                double expected = 400.0 * weights[trait.ordinal()] / total;
                helper.assertTrue(Math.abs(gained[trait.ordinal()] - expected) < 45, trait + " should come up about " + expected
                        + " times in 400, came up " + gained[trait.ordinal()] + " (weights " + java.util.Arrays.toString(weights) + ")");
            }
            Config.HEIRLOOM_TRAIT_CHANCE.set(0.0);
            helper.assertTrue(HeirloomTraits.NONE.equals(Heirlooms.nextGeneration(level, pos, HeirloomTraits.NONE, gold, random)),
                    "with no chance, no trait");
        } finally {
            Config.HEIRLOOM_TRAIT_CHANCE.set(chance);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hardinessSizeAndFlavorDoWhatTheySay(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(FIELD.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
        helper.setBlock(PLAIN.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
        helper.setBlock(FIELD, WHEAT.getStateForAge(4));
        helper.setBlock(PLAIN, WHEAT.getStateForAge(4));
        BlockPos hardy = helper.absolutePos(FIELD);
        BlockPos plain = helper.absolutePos(PLAIN);
        Heirlooms.plant(level, hardy, Blocks.WHEAT, new HeirloomTraits(HeirloomTraits.MAX_LEVEL, 0, 0));

        // Hardiness: a share of the blight, pests and frost that would have got it, a level.
        RandomSource random = RandomSource.create(11);
        int shrugged = 0;
        for (int i = 0; i < 400; i++) {
            if (Heirlooms.shrugsOff(level, hardy, random)) {
                shrugged++;
            }
            helper.assertFalse(Heirlooms.shrugsOff(level, plain, random), "a plain crop never shrugs it off");
        }
        double expected = 400 * Math.min(1.0, HeirloomTraits.MAX_LEVEL * Config.HEIRLOOM_HARDINESS.get());
        helper.assertTrue(Math.abs(shrugged - expected) < 40, "a hardy crop should shrug off about " + expected + " of 400, did " + shrugged);
        double hardiness = Config.HEIRLOOM_HARDINESS.get();
        Config.HEIRLOOM_HARDINESS.set(1.0 / 3.0);
        try {
            helper.assertFalse(CropDiseases.infect(level, hardy, Affliction.BLIGHT), "the hardiest crop doesn't catch blight");
            helper.assertTrue(CropDiseases.infect(level, plain, Affliction.BLIGHT), "but the plain crop beside it does");
        } finally {
            Config.HEIRLOOM_HARDINESS.set(hardiness);
            CropDiseases.forget(level, plain);
        }

        // Size: more produce, seeds as they were.
        ObjectArrayList<ItemStack> loot = ObjectArrayList.of(new ItemStack(Items.WHEAT, 10), new ItemStack(Items.WHEAT_SEEDS, 3));
        ObjectArrayList<ItemStack> bigger = Heirlooms.addSize(loot, new HeirloomTraits(0, HeirloomTraits.MAX_LEVEL, 0), RandomSource.create(3));
        int more = (int) Math.floor(10 * HeirloomTraits.MAX_LEVEL * Config.HEIRLOOM_SIZE.get() + 1.0E-9);
        int wheat = plain(bigger, Items.WHEAT);
        helper.assertTrue(wheat == 10 + more || wheat == 11 + more, "10 wheat of Size 3 should come to " + (10 + more) + ", came to " + wheat);
        helper.assertTrue(plain(bigger, Items.WHEAT_SEEDS) == 3, "seeds aren't any bigger");
        helper.assertTrue(Heirlooms.addSize(loot, null, RandomSource.create(3)) == loot, "a plain crop gives what it gives");

        // Flavor: silver and gold likelier.
        helper.assertTrue(Heirlooms.flavorMultiplier(null) == 1.0 && Heirlooms.flavorMultiplier(HeirloomTraits.NONE) == 1.0, "no Flavor, no change");
        helper.assertTrue(Heirlooms.flavorMultiplier(new HeirloomTraits(0, 0, 2)) == 1.0 + 2 * Config.HEIRLOOM_FLAVOR.get(),
                "each level of Flavor makes silver and gold likelier");
        helper.succeed();
    }

    /** Plants {@code seeds} by hand on fresh farmland at {@code at}. */
    private static void plant(GameTestHelper helper, BlockPos at, ItemStack seeds) {
        helper.setBlock(at, Blocks.AIR);
        helper.setBlock(at.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, seeds);
        BlockPos farmland = helper.absolutePos(at.below());
        seeds.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(farmland).add(0, 0.5, 0), Direction.UP, farmland, false)));
    }

    private static int heirlooms(List<ItemStack> drops, HeirloomTraits traits) {
        return drops.stream().filter(stack -> traits.equals(Heirlooms.get(stack))).mapToInt(ItemStack::getCount).sum();
    }

    private static int plain(List<ItemStack> drops, net.minecraft.world.item.Item item) {
        return drops.stream().filter(stack -> stack.is(item) && !Heirlooms.isHeirloom(stack)).mapToInt(ItemStack::getCount).sum();
    }
}
