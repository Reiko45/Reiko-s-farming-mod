package io.github.reiko45.reikosfarming.gametest;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.block.ProduceCrateBlockEntity;
import io.github.reiko45.reikosfarming.crossbreeding.Crossbreeding;
import io.github.reiko45.reikosfarming.crossbreeding.Discoveries;
import io.github.reiko45.reikosfarming.crossbreeding.HybridCropBlock;
import io.github.reiko45.reikosfarming.crossbreeding.HybridCrops;
import io.github.reiko45.reikosfarming.crossbreeding.Mutations;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import io.github.reiko45.reikosfarming.feature.SeedMaking;
import io.github.reiko45.reikosfarming.item.SeedBagItem;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.vault.SeedVaultBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.core.component.DataComponents;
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

/** Tests for rare shiny mutations of the hybrid crops. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MutationTests {
    // A row along x: parent, sticks, parent. Farmland under all three.
    private static final BlockPos LEFT = new BlockPos(1, 1, 2);
    private static final BlockPos STICKS = new BlockPos(2, 1, 2);
    private static final BlockPos RIGHT = new BlockPos(3, 1, 2);

    private MutationTests() {
    }

    @GameTest(template = "empty")
    public static void aMutationSproutsTheShinyForm(GameTestHelper helper) {
        plot(helper, ripe(Blocks.WHEAT), ripe(Blocks.CARROTS));
        helper.assertTrue(Crossbreeding.tryCrossbreed(helper.getLevel(), helper.absolutePos(STICKS), helper.getLevel().getRandom(), 1, 1.0, 1.0),
                "ripe wheat and carrots should cross");
        helper.assertBlockState(STICKS, state -> state == HybridCrops.SUNROOT.shinyCrop().get().getStateForAge(0),
                () -> "a shiny Sunroot seedling should replace the sticks");
        helper.assertTrue(Mutations.isShiny(helper.getBlockState(STICKS)) && HybridCrops.SUNROOT.is(helper.getBlockState(STICKS)),
                "it should count as a shiny Sunroot");

        // With mutations off, the same cross is plain.
        plot(helper, ripe(Blocks.WHEAT), ripe(Blocks.CARROTS));
        Crossbreeding.tryCrossbreed(helper.getLevel(), helper.absolutePos(STICKS), helper.getLevel().getRandom(), 1, 1.0, 0.0);
        helper.assertBlockState(STICKS, state -> state == HybridCrops.SUNROOT.crop().get().getStateForAge(0),
                () -> "with no mutation chance the Sunroot should be plain");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void shinyParentsCrossLikePlainOnesAndRaiseTheChance(GameTestHelper helper) {
        BlockState shinySunroot = ripe(HybridCrops.SUNROOT.shinyCrop().get());
        BlockState shinyEmberroot = ripe(HybridCrops.EMBERROOT.shinyCrop().get());
        BlockPos sticks = helper.absolutePos(STICKS);

        plot(helper, shinySunroot, ripe(HybridCrops.EMBERROOT.crop().get()));
        List<Crossbreeding.Pairing> pairings = Crossbreeding.pairings(helper.getLevel(), sticks);
        helper.assertTrue(pairings.size() == 1 && pairings.get(0).cross().value().result() == HybridCrops.GLOWROOT.crop().get(),
                "a shiny Sunroot should cross with Emberroot into Glowroot, got " + pairings);
        helper.assertTrue(pairings.get(0).shinyParents() == 1, "one shiny parent");

        plot(helper, shinySunroot, shinyEmberroot);
        pairings = Crossbreeding.pairings(helper.getLevel(), sticks);
        helper.assertTrue(pairings.size() == 1 && pairings.get(0).shinyParents() == 2, "two shiny parents, got " + pairings);
        // Base 25%, doubled twice: always shiny.
        helper.assertTrue(Crossbreeding.tryCrossbreed(helper.getLevel(), sticks, helper.getLevel().getRandom(), 1, 1.0, 0.25),
                "two shiny parents should cross");
        helper.assertBlockState(STICKS, state -> state.is(HybridCrops.GLOWROOT.shinyCrop().get()),
                () -> "two shiny parents at a 25% base chance should always sprout a shiny Glowroot");

        helper.assertTrue(Mutations.chance(0.05, 0) == 0.05 && Mutations.chance(0.05, 1) == 0.1 && Mutations.chance(0.05, 2) == 0.2,
                "each shiny parent should double the chance");
        helper.assertTrue(Mutations.chance(0.05, 4) == 0.2, "a cross has two parents, so no more than two doublings");
        helper.assertTrue(Mutations.chance(0.6, 1) == 1.0, "the chance should stop at 1");
        helper.assertTrue(Mutations.chance(0.0, 2) == 0.0, "no base chance, no mutations");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void shinyCropsGrowTwiceAsFast(GameTestHelper helper) {
        RandomSource random = RandomSource.create(1234L);
        int rolls = 30_000;
        int plain = 0;
        int shiny = 0;
        for (int i = 0; i < rolls; i++) {
            plain += HybridCropBlock.growthTries(false, random);
            shiny += HybridCropBlock.growthTries(true, random);
        }
        double ratio = (double) shiny / plain;
        helper.assertTrue(ratio > 1.9 && ratio < 2.1, "a shiny crop should get twice the growth tries, got " + ratio);
        helper.assertTrue(Math.abs(plain / (double) rolls - 2.0 / 3.0) < 0.02, "a plain hybrid gets two tries in three");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void shinyCropsGiveMoreAndShinySeeds(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        for (HybridCrops.Hybrid hybrid : HybridCrops.ALL) {
            HybridCropBlock shiny = hybrid.shinyCrop().get();
            for (int i = 0; i < 20; i++) {
                List<ItemStack> drops = Block.getDrops(ripe(shiny), helper.getLevel(), pos, null);
                int produce = drops.stream().filter(stack -> stack.is(hybrid.produce().get())).mapToInt(ItemStack::getCount).sum();
                helper.assertTrue(produce >= 2 && produce <= 4, hybrid.name() + ": a shiny crop should give 2 to 4, got " + drops);
                helper.assertTrue(drops.stream().anyMatch(stack -> stack.is(hybrid.shinySeeds().get())),
                        hybrid.name() + ": a shiny crop should drop shiny seeds, got " + drops);
                helper.assertFalse(drops.stream().anyMatch(stack -> stack.is(hybrid.seeds().get())),
                        hybrid.name() + ": a shiny crop's seeds should all be shiny, got " + drops);
            }
            List<ItemStack> young = Block.getDrops(shiny.getStateForAge(1), helper.getLevel(), pos, null);
            helper.assertTrue(young.size() == 1 && young.get(0).is(hybrid.shinySeeds().get()) && young.get(0).getCount() == 1,
                    hybrid.name() + ": a young shiny crop should give back its shiny seed, got " + young);
            helper.assertTrue(shiny.getCloneItemStack(helper.getLevel(), pos, shiny.defaultBlockState()).is(hybrid.shinySeeds().get()),
                    hybrid.name() + ": a shiny crop is planted from shiny seeds");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void shinyCropsHaveBetterQualityOdds(GameTestHelper helper) {
        if (CropQuality.silverChance() <= 0 && CropQuality.goldChance() <= 0 || Mutations.qualityMultiplier() <= 1.0) {
            helper.succeed();
            return;
        }
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        double plain = qualityShare(helper, ripe(HybridCrops.SUNROOT.crop().get()), pos);
        double shiny = qualityShare(helper, ripe(HybridCrops.SUNROOT.shinyCrop().get()), pos);
        helper.assertTrue(shiny > plain * 1.5, "a shiny crop should give silver and gold more often: plain " + plain + ", shiny " + shiny);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rightClickHarvestKeepsAShinyCropShiny(GameTestHelper helper) {
        BlockPos crop = new BlockPos(2, 1, 2);
        helper.setBlock(crop.below(), Blocks.FARMLAND);
        helper.setBlock(crop, ripe(HybridCrops.MOONBERRY.shinyCrop().get()));
        List<ItemStack> drops = new ArrayList<>();
        helper.assertTrue(RightClickHarvest.harvest(helper.getLevel(), helper.absolutePos(crop), helper.getBlockState(crop), null,
                ItemStack.EMPTY, drops::add), "a ripe shiny Moonberry should harvest");
        helper.assertBlockState(crop, state -> state == HybridCrops.MOONBERRY.shinyCrop().get().getStateForAge(0),
                () -> "it should replant shiny, from one of its shiny seeds");
        helper.assertTrue(drops.stream().anyMatch(stack -> stack.is(HybridCrops.MOONBERRY.produce().get())), "and give moonberries");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void shinyCropsNeverGetSick(GameTestHelper helper) {
        BlockPos crop = new BlockPos(2, 1, 2);
        helper.setBlock(crop.below(), Blocks.FARMLAND);
        for (HybridCrops.Hybrid hybrid : HybridCrops.ALL) {
            BlockState shiny = hybrid.shinyCrop().get().getStateForAge(1);
            helper.assertFalse(shiny.is(ModTags.Blocks.DISEASE_PRONE), hybrid.name() + ": a shiny crop should not be disease prone");
            helper.assertTrue(hybrid.crop().get().defaultBlockState().is(ModTags.Blocks.DISEASE_PRONE),
                    hybrid.name() + ": the plain crop still is");
            helper.setBlock(crop, shiny);
            helper.assertFalse(CropDiseases.infect(helper.getLevel(), helper.absolutePos(crop), Affliction.BLIGHT),
                    hybrid.name() + ": a shiny crop should not catch blight");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void shinyCropsWorkWithTheFarmTools(GameTestHelper helper) {
        for (HybridCrops.Hybrid hybrid : HybridCrops.ALL) {
            String name = hybrid.name();
            BlockState ripe = ripe(hybrid.shinyCrop().get());
            ItemStack seeds = new ItemStack(hybrid.shinySeeds().get());
            helper.assertTrue(ripe.is(BlockTags.CROPS) && RightClickHarvest.isRipeHarvestableCrop(ripe) && CropQuality.isQualityCrop(ripe),
                    name + ": a shiny crop should be right-click harvestable and give quality produce");
            helper.assertTrue(ripe.is(ModTags.Blocks.WATERABLE) && ripe.is(BlockTags.MAINTAINS_FARMLAND) && ripe.is(BlockTags.BEE_GROWABLES),
                    name + ": a shiny crop should be watered, keep its farmland and be helped by bees");
            helper.assertTrue(seeds.is(Tags.Items.SEEDS) && SeedBagItem.canHold(seeds) && SeedVaultBlockEntity.isStorable(seeds)
                    && ProduceCrateBlockEntity.isStorable(seeds), name + ": shiny seeds should go in seed bags, the vault and crates");
            helper.assertTrue(seeds.getItemHolder().getData(NeoForgeDataMaps.COMPOSTABLES) != null, name + ": shiny seeds should compost");
            helper.assertTrue(seeds.hasFoil() && seeds.getRarity() == Rarity.RARE
                    && Boolean.TRUE.equals(seeds.get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE)), name + ": shiny seeds should glint");
            // Grinding produce must never make shiny seeds.
            helper.assertTrue(SeedMaking.seedFor(new ItemStack(hybrid.produce().get())) == hybrid.seeds().get(),
                    name + ": the Seed Maker should make plain seeds");
            helper.assertTrue(ripe.getLightEmission() == Math.max(HybridCrops.SHINY_LIGHT,
                    hybrid == HybridCrops.GLOWROOT ? HybridCrops.GLOWROOT_LIGHT : 0), name + ": a ripe shiny crop should glow");
            helper.assertTrue(hybrid.shinyCrop().get().getStateForAge(2).getLightEmission() == 0, name + ": a growing one should not");
        }
        // The almanac tells of shiny forms on the plain hybrid's page instead of giving them their own.
        List<Almanac.Entry> entries = Almanac.entries(helper.getLevel());
        for (HybridCrops.Hybrid hybrid : HybridCrops.ALL) {
            helper.assertFalse(entries.stream().anyMatch(entry -> entry.seed() == hybrid.shinySeeds().get()),
                    hybrid.name() + ": the shiny form should not have its own almanac entry");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void shinyDiscoveriesAreRecordedOncePerPlayer(GameTestHelper helper) {
        FakePlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "mutation-test"));
        Block shinyGlowroot = HybridCrops.GLOWROOT.shinyCrop().get();
        helper.assertFalse(Discoveries.hasShiny(player, shinyGlowroot), "a new player has seen no shiny crops");
        helper.assertTrue(Discoveries.discoverShiny(player, shinyGlowroot), "the first one counts");
        helper.assertTrue(Discoveries.hasShiny(player, shinyGlowroot), "it should be recorded");
        helper.assertFalse(Discoveries.discoverShiny(player, shinyGlowroot), "the second one is not new");
        helper.assertFalse(Discoveries.hasShiny(player, HybridCrops.SUNROOT.shinyCrop().get()), "other shiny crops are still unseen");
        helper.succeed();
    }

    // --- helpers

    /** The share of a crop's edible drops that come out silver or gold, over many harvests. */
    private static double qualityShare(GameTestHelper helper, BlockState ripe, BlockPos pos) {
        int all = 0;
        int quality = 0;
        for (int i = 0; i < 400; i++) {
            for (ItemStack stack : Block.getDrops(ripe, helper.getLevel(), pos, null)) {
                if (stack.has(DataComponents.FOOD)) {
                    all += stack.getCount();
                    if (CropQuality.get(stack) != null) {
                        quality += stack.getCount();
                    }
                }
            }
        }
        return all == 0 ? 0 : (double) quality / all;
    }

    /** Farmland under the row, the two parents either side, and Crop Sticks in the middle. */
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
}
