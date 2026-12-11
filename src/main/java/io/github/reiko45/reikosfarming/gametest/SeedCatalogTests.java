package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.catalog.CatalogProgress;
import io.github.reiko45.reikosfarming.catalog.CornucopiaItem;
import io.github.reiko45.reikosfarming.catalog.SeedCatalog;
import io.github.reiko45.reikosfarming.crossbreeding.HybridCrops;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.fertilizer.Fertilizers;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the Seed Catalog: finding crops, its gifts, and the Cornucopia it rewards. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SeedCatalogTests {
    private SeedCatalogTests() {
    }

    @GameTest(template = "empty")
    public static void catalogListsTheAlmanacsCropsBySection(GameTestHelper helper) {
        List<Almanac.Entry> almanac = Almanac.entries(helper.getLevel());
        SeedCatalog.Catalog catalog = SeedCatalog.of(almanac);

        helper.assertTrue(catalog.size() == almanac.size(), "with nothing ignored, the catalog should hold all " + almanac.size()
                + " of the almanac's crops, but holds " + catalog.size());
        helper.assertTrue(catalog.sections().get(0).modId().equals("minecraft"), "vanilla's crops should come first");
        helper.assertTrue(catalog.sections().get(1).modId().equals(ReikosFarming.MOD_ID), "this mod's crops should come second");
        int bySection = catalog.sections().stream().mapToInt(section -> section.entries().size()).sum();
        helper.assertTrue(bySection == catalog.size(), "every crop should be in exactly one section");
        Set<ResourceLocation> ours = catalog.sections().get(1).entries().stream().map(SeedCatalog::key).collect(Collectors.toSet());
        for (HybridCrops.Hybrid hybrid : HybridCrops.ALL) {
            helper.assertTrue(ours.contains(BuiltInRegistries.ITEM.getKey(hybrid.seeds().get())),
                    hybrid.name() + " should be in this mod's section");
        }
        helper.assertTrue(catalog.keysFor(new ItemStack(Items.WHEAT)).contains(BuiltInRegistries.ITEM.getKey(Items.WHEAT_SEEDS)),
                "wheat should find the crop planted from wheat seeds");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void carryingASeedOrItsProduceFindsTheCrop(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        HybridCrops.Hybrid sunroot = HybridCrops.ALL.get(0);
        player.getInventory().add(new ItemStack(Items.WHEAT, 3));
        player.getInventory().add(new ItemStack(sunroot.shinySeeds().get()));

        int found = SeedCatalog.scan(player);

        Set<ResourceLocation> known = SeedCatalog.progress(player).found();
        helper.assertTrue(found == 2, "wheat and shiny sunroot seeds should find 2 crops, found " + found);
        helper.assertTrue(known.contains(BuiltInRegistries.ITEM.getKey(Items.WHEAT_SEEDS)), "carrying wheat should find wheat");
        helper.assertTrue(known.contains(BuiltInRegistries.ITEM.getKey(sunroot.seeds().get())),
                "a hybrid's shiny seeds should find the hybrid");
        helper.assertTrue(SeedCatalog.scan(player) == 0, "nothing new the second time");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fillingASectionGivesAGiftOnce(GameTestHelper helper) {
        SeedCatalog.Catalog catalog = SeedCatalog.current(helper.getLevel());
        SeedCatalog.Section vanilla = catalog.sections().get(0);
        List<Almanac.Entry> crops = vanilla.entries();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Set<ResourceLocation> allButOne = new HashSet<>();
        for (int i = 0; i < crops.size() - 1; i++) {
            allButOne.add(SeedCatalog.key(crops.get(i)));
        }
        player.setData(SeedCatalog.PROGRESS, new CatalogProgress(allButOne, Set.of()));
        helper.assertTrue(count(player, Fertilizers.GROWTH_FERTILIZER.get()) == 0, "no gift before the section is filled");

        Almanac.Entry last = crops.get(crops.size() - 1);
        player.getInventory().add(new ItemStack(last.seed()));
        SeedCatalog.scan(player);

        helper.assertTrue(vanilla.complete(SeedCatalog.progress(player).found()), "the vanilla section should be full");
        helper.assertTrue(SeedCatalog.progress(player).rewarded().contains("minecraft"), "the vanilla section's gift should be noted");
        for (var fertilizer : Fertilizers.ALL) {
            helper.assertTrue(count(player, fertilizer.get()) == 4, "the gift should be 4 " + fertilizer.getId() + ", got "
                    + count(player, fertilizer.get()));
        }
        helper.assertTrue(count(player, SeedCatalog.CORNUCOPIA.get()) == 0, "one section isn't the whole catalog");

        // Once only, even if the crops are found again.
        SeedCatalog.reward(player, catalog);
        helper.assertTrue(count(player, Fertilizers.GROWTH_FERTILIZER.get()) == 4, "the gift should be given once");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fillingTheWholeCatalogGivesTheCornucopia(GameTestHelper helper) {
        SeedCatalog.Catalog catalog = SeedCatalog.current(helper.getLevel());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Set<ResourceLocation> allButOne = new HashSet<>();
        for (int i = 0; i < catalog.size() - 1; i++) {
            allButOne.add(SeedCatalog.key(catalog.entries().get(i)));
        }
        player.setData(SeedCatalog.PROGRESS, new CatalogProgress(allButOne, Set.of()));

        Almanac.Entry last = catalog.entries().get(catalog.size() - 1);
        player.getInventory().add(new ItemStack(last.seed()));
        SeedCatalog.scan(player);

        CatalogProgress progress = SeedCatalog.progress(player);
        helper.assertTrue(catalog.complete(progress.found()), "the catalog should be full");
        helper.assertTrue(progress.rewarded().contains(SeedCatalog.WHOLE), "the whole catalog's reward should be noted");
        helper.assertTrue(count(player, SeedCatalog.CORNUCOPIA.get()) == 1, "the reward should be one Cornucopia");
        int sections = catalog.sections().size();
        helper.assertTrue(count(player, Fertilizers.YIELD_FERTILIZER.get()) == 4 * sections,
                "every section's gift should come too: " + sections + " sections");

        SeedCatalog.reward(player, catalog);
        helper.assertTrue(count(player, SeedCatalog.CORNUCOPIA.get()) == 1, "the Cornucopia should be given once");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cornucopiaGrowsAFiveByFivePatchAndIsNeverUsedUp(GameTestHelper helper) {
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND);
                helper.setBlock(new BlockPos(x, 1, z), Blocks.WHEAT);
            }
        }
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack horn = new ItemStack(SeedCatalog.CORNUCOPIA.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, horn);
        BlockPos center = helper.absolutePos(new BlockPos(2, 1, 2));

        horn.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(center), Direction.UP, center, false)));

        int side = CornucopiaItem.radius() * 2 + 1;
        int grown = 0;
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                if (helper.getBlockState(new BlockPos(x, 1, z)).getValue(CropBlock.AGE) > 0) {
                    grown++;
                }
            }
        }
        helper.assertTrue(grown == Math.min(5, side) * Math.min(5, side), "every crop in the " + side + "x" + side + " should grow, "
                + grown + " did");
        helper.assertTrue(player.getMainHandItem().is(SeedCatalog.CORNUCOPIA.get()) && player.getMainHandItem().getCount() == 1,
                "the Cornucopia should never be used up");
        helper.assertTrue(player.getCooldowns().isOnCooldown(SeedCatalog.CORNUCOPIA.get()), "it should rest after a use");
        helper.succeed();
    }

    private static int count(Player player, Item item) {
        int count = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }
}
