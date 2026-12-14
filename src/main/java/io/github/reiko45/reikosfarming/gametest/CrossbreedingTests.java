package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.block.ProduceCrateBlockEntity;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.crossbreeding.Crossbreeding;
import io.github.reiko45.reikosfarming.crossbreeding.CrossbreedingRecipe;
import io.github.reiko45.reikosfarming.crossbreeding.Discoveries;
import io.github.reiko45.reikosfarming.crossbreeding.HybridCropBlock;
import io.github.reiko45.reikosfarming.crossbreeding.HybridCrops;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import io.github.reiko45.reikosfarming.feature.SeedMaking;
import io.github.reiko45.reikosfarming.item.FertilizerItem;
import io.github.reiko45.reikosfarming.item.SeedBagItem;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;

/** Tests for crossbreeding and the hybrid crops. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CrossbreedingTests {
    // A row along x: parent, sticks, parent. Farmland under all three.
    private static final BlockPos LEFT = new BlockPos(1, 1, 2);
    private static final BlockPos STICKS = new BlockPos(2, 1, 2);
    private static final BlockPos RIGHT = new BlockPos(3, 1, 2);

    private CrossbreedingTests() {
    }

    @GameTest(template = "empty")
    public static void ripeParentsSproutAHybridOnTheSticks(GameTestHelper helper) {
        plot(helper, ripe(Blocks.WHEAT), ripe(Blocks.CARROTS));

        helper.assertTrue(Crossbreeding.tryCrossbreed(helper.getLevel(), helper.absolutePos(STICKS), helper.getLevel().getRandom(), 1, 1.0, 0.0),
                "ripe wheat and carrots should cross");
        helper.assertBlockState(STICKS, state -> state == HybridCrops.SUNROOT.crop().get().getStateForAge(0),
                () -> "a Sunroot seedling should replace the sticks");
        helper.assertBlockState(LEFT, state -> state == ripe(Blocks.WHEAT), () -> "the parents should be left as they were");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void everyCrossWorksEitherWayRound(GameTestHelper helper) {
        BlockState sunroot = ripe(HybridCrops.SUNROOT.crop().get());
        BlockState emberroot = ripe(HybridCrops.EMBERROOT.crop().get());
        checkCross(helper, ripe(Blocks.WHEAT), ripe(Blocks.CARROTS), HybridCrops.SUNROOT);
        checkCross(helper, ripe(Blocks.WHEAT), ripe(Blocks.POTATOES), HybridCrops.BUTTERSPUD);
        checkCross(helper, ripe(Blocks.POTATOES), ripe(Blocks.BEETROOTS), HybridCrops.ROSY_SPUD);
        checkCross(helper, ripe(Blocks.CARROTS), ripe(Blocks.BEETROOTS), HybridCrops.EMBERROOT);
        checkCross(helper, sunroot, emberroot, HybridCrops.GLOWROOT);
        checkCross(helper, emberroot, sunroot, HybridCrops.GLOWROOT);
        checkCross(helper, ripe(HybridCrops.GLOWROOT.crop().get()), ripe(HybridCrops.ROSY_SPUD.crop().get()), HybridCrops.MOONBERRY);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void unripeSickOrUnrelatedCropsDontCross(GameTestHelper helper) {
        // Not ripe yet.
        plot(helper, ((CropBlock) Blocks.WHEAT).getStateForAge(6), ripe(Blocks.CARROTS));
        helper.assertTrue(Crossbreeding.possibleCrosses(helper.getLevel(), helper.absolutePos(STICKS)).isEmpty(),
                "wheat that isn't ripe should not cross");
        helper.assertFalse(Crossbreeding.tryCrossbreed(helper.getLevel(), helper.absolutePos(STICKS), helper.getLevel().getRandom(), 10, 1.0),
                "nothing should sprout");
        helper.assertBlockPresent(ModRegistries.CROP_STICKS.get(), STICKS);

        // Two of the same crop.
        plot(helper, ripe(Blocks.WHEAT), ripe(Blocks.WHEAT));
        helper.assertTrue(Crossbreeding.possibleCrosses(helper.getLevel(), helper.absolutePos(STICKS)).isEmpty(),
                "a crop should not cross with itself");

        // Two crops that have no cross.
        plot(helper, ripe(Blocks.WHEAT), ripe(Blocks.BEETROOTS));
        helper.assertTrue(Crossbreeding.possibleCrosses(helper.getLevel(), helper.absolutePos(STICKS)).isEmpty(),
                "wheat and beetroot have no cross");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cropSticksOnlyStandOnFarmland(GameTestHelper helper) {
        BlockState sticks = ModRegistries.CROP_STICKS.get().defaultBlockState();
        helper.setBlock(new BlockPos(0, 1, 0), Blocks.FARMLAND);
        helper.setBlock(new BlockPos(1, 1, 0), Blocks.DIRT);
        helper.assertTrue(sticks.canSurvive(helper.getLevel(), helper.absolutePos(new BlockPos(0, 2, 0))), "sticks should stand on farmland");
        helper.assertFalse(sticks.canSurvive(helper.getLevel(), helper.absolutePos(new BlockPos(1, 2, 0))), "sticks should not stand on dirt");

        // Turning the farmland to dirt knocks the sticks off.
        helper.setBlock(new BlockPos(0, 2, 0), sticks);
        helper.setBlock(new BlockPos(0, 1, 0), Blocks.DIRT);
        helper.assertBlockNotPresent(ModRegistries.CROP_STICKS.get(), new BlockPos(0, 2, 0));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fertilizerWorksOnSticksThatCanCross(GameTestHelper helper) {
        plot(helper, ripe(Blocks.CARROTS), ((CropBlock) Blocks.BEETROOTS).getStateForAge(1));
        // The beetroot isn't ripe: fertilizer has nothing to do on the sticks, but grows the beetroot.
        helper.assertTrue(FertilizerItem.fertilize(helper.getLevel(), helper.absolutePos(STICKS), null), "the beetroot should take it");
        helper.assertBlockPresent(ModRegistries.CROP_STICKS.get(), STICKS);

        // Ripe pair: each fertilizer gives three tries at the configured chance.
        plot(helper, ripe(Blocks.CARROTS), ripe(Blocks.BEETROOTS));
        int sprouted = 0;
        for (int i = 0; i < 40 && sprouted == 0; i++) {
            helper.assertTrue(FertilizerItem.fertilize(helper.getLevel(), helper.absolutePos(STICKS), null),
                    "fertilizer should be used on sticks between ripe carrots and beetroot");
            if (HybridCrops.EMBERROOT.is(helper.getBlockState(STICKS))) { // plain, or now and then shiny
                sprouted++;
            }
        }
        helper.assertTrue(sprouted == 1 || Config.CROSSBREEDING_CHANCE.get() == 0.0,
                "40 fertilizers (120 tries) should sprout an Emberroot");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void discoveriesAreRecordedOncePerPlayer(GameTestHelper helper) {
        plot(helper, ripe(Blocks.WHEAT), ripe(Blocks.POTATOES));
        BlockPos sticks = helper.absolutePos(STICKS);
        RecipeHolder<CrossbreedingRecipe> cross = Crossbreeding.possibleCrosses(helper.getLevel(), sticks).get(0);
        helper.assertTrue(cross.id().equals(ReikosFarming.id("crossbreeding/butterspud")), "wheat and potato make Butterspud");

        // A stand-in player, like the ones machines use (a real mock player trips other mods' login code).
        FakePlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "crossbreeding-test"));
        helper.assertFalse(Discoveries.has(player, cross.id()), "a new player has found nothing");
        helper.assertTrue(Discoveries.discover(player, cross), "the first time counts as a discovery");
        helper.assertTrue(Discoveries.has(player, cross.id()), "the cross should be recorded");
        helper.assertFalse(Discoveries.discover(player, cross), "the second time is not news");

        Crossbreeding.sprout(helper.getLevel(), sticks, cross);
        helper.assertBlockState(STICKS, state -> state.is(HybridCrops.BUTTERSPUD.crop().get()), () -> "a Butterspud should sprout");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void harvestCraftCrossOnlyWithHarvestCraft(GameTestHelper helper) {
        List<RecipeHolder<CrossbreedingRecipe>> all =
                helper.getLevel().getRecipeManager().getAllRecipesFor(ModRegistries.CROSSBREEDING_TYPE.get());
        Optional<RecipeHolder<?>> harvestCraft = helper.getLevel().getRecipeManager().byKey(ReikosFarming.id("crossbreeding/moonberry_from_harvestcraft"));
        boolean loaded = HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS);
        helper.assertTrue(harvestCraft.isPresent() == loaded, "the HarvestCraft cross should load only with HarvestCraft");
        // Six hybrids, the ghost pepper (HotPepperTests), and the HarvestCraft Moonberry.
        helper.assertTrue(all.size() == (loaded ? 8 : 7), "expected " + (loaded ? 8 : 7) + " crosses, found " + all.size());
        if (loaded) {
            checkCross(helper, ripe(harvestCraftCrop("pamstrawberrycrop")), ripe(harvestCraftCrop("pamblueberrycrop")), HybridCrops.MOONBERRY);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ripeHybridsDropProduceAndSeeds(GameTestHelper helper) {
        for (HybridCrops.Hybrid hybrid : HybridCrops.ALL) {
            HybridCropBlock crop = hybrid.crop().get();
            BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
            List<ItemStack> ripeDrops = Block.getDrops(ripe(crop), helper.getLevel(), pos, null);
            helper.assertTrue(ripeDrops.stream().anyMatch(stack -> stack.is(hybrid.produce().get())), hybrid.name() + " should drop its produce");
            helper.assertTrue(ripeDrops.stream().anyMatch(stack -> stack.is(hybrid.seeds().get())), hybrid.name() + " should drop seeds");
            List<ItemStack> youngDrops = Block.getDrops(crop.getStateForAge(1), helper.getLevel(), pos, null);
            helper.assertTrue(youngDrops.size() == 1 && youngDrops.get(0).is(hybrid.seeds().get()) && youngDrops.get(0).getCount() == 1,
                    hybrid.name() + " should give back one seed before it is ripe, got " + youngDrops);
            helper.assertTrue(crop.getCloneItemStack(helper.getLevel(), pos, crop.defaultBlockState()).is(hybrid.seeds().get()),
                    hybrid.name() + " should be planted from its seeds");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hybridsWorkWithTheFarmTools(GameTestHelper helper) {
        for (HybridCrops.Hybrid hybrid : HybridCrops.ALL) {
            BlockState ripe = ripe(hybrid.crop().get());
            String name = hybrid.name();
            ItemStack produce = new ItemStack(hybrid.produce().get());
            ItemStack seeds = new ItemStack(hybrid.seeds().get());
            helper.assertTrue(ripe.is(BlockTags.CROPS) && RightClickHarvest.isRipeHarvestableCrop(ripe), name + " should be right-click harvestable");
            helper.assertTrue(ripe.is(ModTags.Blocks.WATERABLE) && ripe.is(ModTags.Blocks.DISEASE_PRONE) && CropQuality.isQualityCrop(ripe),
                    name + " should be watered, catch diseases and give quality produce");
            helper.assertTrue(ripe.is(BlockTags.MAINTAINS_FARMLAND), name + " should keep its farmland from drying out");
            helper.assertTrue(SeedMaking.seedFor(produce) == hybrid.seeds().get(), name + " should grind into its seeds");
            helper.assertTrue(ProduceCrateBlockEntity.isStorable(produce) && ProduceCrateBlockEntity.isStorable(seeds), name + " should go in crates");
            helper.assertTrue(SeedBagItem.canHold(seeds), name + " seeds should go in a seed bag");
            helper.assertTrue(produce.is(Tags.Items.CROPS) && seeds.is(Tags.Items.SEEDS) && produce.is(Tags.Items.FOODS),
                    name + " should be in c:crops, c:seeds and c:foods");
            helper.assertTrue(produce.getItemHolder().getData(NeoForgeDataMaps.COMPOSTABLES) != null
                    && seeds.getItemHolder().getData(NeoForgeDataMaps.COMPOSTABLES) != null, name + " should compost");
            // Glowroot gives night vision, and like other foods with an effect it gets no quality.
            helper.assertTrue(CropQuality.canHaveQuality(produce) == (hybrid != HybridCrops.GLOWROOT),
                    name + " quality eligibility is wrong");
        }

        // Right-click harvest replants it from one of its own seeds.
        BlockPos crop = new BlockPos(2, 1, 2);
        helper.setBlock(crop.below(), Blocks.FARMLAND);
        helper.setBlock(crop, ripe(HybridCrops.SUNROOT.crop().get()));
        List<ItemStack> drops = new ArrayList<>();
        helper.assertTrue(RightClickHarvest.harvest(helper.getLevel(), helper.absolutePos(crop), helper.getBlockState(crop), null,
                ItemStack.EMPTY, drops::add), "a ripe Sunroot should harvest");
        helper.assertBlockState(crop, state -> state == HybridCrops.SUNROOT.crop().get().getStateForAge(0), () -> "it should replant");
        helper.assertTrue(drops.stream().anyMatch(stack -> stack.is(HybridCrops.SUNROOT.produce().get())), "and give sunroots");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ripeGlowrootGlows(GameTestHelper helper) {
        HybridCropBlock glowroot = HybridCrops.GLOWROOT.crop().get();
        helper.assertTrue(ripe(glowroot).getLightEmission() == HybridCrops.GLOWROOT_LIGHT, "a ripe Glowroot should give off light");
        helper.assertTrue(glowroot.getStateForAge(2).getLightEmission() == 0, "a growing Glowroot should not");
        helper.assertTrue(ripe(HybridCrops.SUNROOT.crop().get()).getLightEmission() == 0, "other hybrids should not glow");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void almanacListsTheHybrids(GameTestHelper helper) {
        List<Almanac.Entry> entries = Almanac.entries(helper.getLevel());
        for (HybridCrops.Hybrid hybrid : HybridCrops.ALL) {
            Optional<Almanac.Entry> entry = entries.stream().filter(e -> e.seed() == hybrid.seeds().get()).findFirst();
            helper.assertTrue(entry.isPresent() && entry.get().produce() == hybrid.produce().get() && entry.get().stages() == 4,
                    hybrid.name() + " should be in the almanac: plant seeds, 4 stages, get produce; got " + entry);
        }
        helper.succeed();
    }

    // --- helpers

    /** Farmland under the row, the two parents either side, and Crop Sticks in the middle. */
    private static void plot(GameTestHelper helper, BlockState left, BlockState right) {
        for (BlockPos pos : List.of(LEFT, STICKS, RIGHT)) {
            helper.setBlock(pos.below(), Blocks.FARMLAND);
        }
        helper.setBlock(LEFT, left);
        helper.setBlock(RIGHT, right);
        helper.setBlock(STICKS, ModRegistries.CROP_STICKS.get());
    }

    private static void checkCross(GameTestHelper helper, BlockState left, BlockState right, HybridCrops.Hybrid expected) {
        plot(helper, left, right);
        List<RecipeHolder<CrossbreedingRecipe>> crosses = Crossbreeding.possibleCrosses(helper.getLevel(), helper.absolutePos(STICKS));
        helper.assertTrue(crosses.size() == 1 && crosses.get(0).value().result() == expected.crop().get(),
                left.getBlock() + " x " + right.getBlock() + " should make " + expected.name() + ", got " + crosses);
    }

    private static BlockState ripe(Block block) {
        CropBlock crop = (CropBlock) block;
        return crop.getStateForAge(crop.getMaxAge());
    }

    private static Block harvestCraftCrop(String path) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, path));
    }
}
