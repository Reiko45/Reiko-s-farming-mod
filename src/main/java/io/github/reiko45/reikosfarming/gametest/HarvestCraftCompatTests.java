package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * In-game tests, run with {@code ./gradlew runGameTestServer}. They are only registered when the
 * {@code neoforge.enabledGameTestNamespaces} property includes this mod, which the dev runs set,
 * so players never see them. Tests that need HarvestCraft pass straight away when it is missing.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HarvestCraftCompatTests {
    private static final ResourceLocation TOMATO_CROP = ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "pamtomatocrop");
    private static final ResourceLocation TOMATO_SEEDS = ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "tomatoseeditem");
    private static final ResourceLocation BOK_CHOY_SEEDS = ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "bokchoyseeditem");
    private static final ResourceLocation AVOCADO = ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.TREES, "avocadoitem");
    private static final ResourceLocation CHERRY_FRUIT = ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.TREES, "pamcherry");

    private HarvestCraftCompatTests() {
    }

    /** HarvestCraft 2 crops and seeds show up in the shared c: tags this mod reads. */
    @GameTest(template = "empty")
    public static void harvestCraftCropsAreTagged(GameTestHelper helper) {
        if (!HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            helper.succeed();
            return;
        }
        helper.assertTrue(HarvestCraftCompat.tagSize(ModTags.Items.crop("tomato")) > 0,
                "c:crops/tomato should contain HarvestCraft's tomato");
        helper.assertTrue(HarvestCraftCompat.tagSize(ModTags.Items.seed("tomato")) > 0,
                "c:seeds/tomato should contain HarvestCraft's tomato seeds");
        // HarvestCraft leaves bok choy seeds out of c:seeds; the tag fix-up adds them back.
        helper.assertTrue(BuiltInRegistries.ITEM.get(BOK_CHOY_SEEDS).builtInRegistryHolder().is(ModTags.Items.SEEDS),
                BOK_CHOY_SEEDS + " should be in c:seeds");
        if (HarvestCraftCompat.isLoaded(HarvestCraftCompat.TREES)) {
            // Same for avocado in c:fruits.
            helper.assertTrue(BuiltInRegistries.ITEM.get(AVOCADO).builtInRegistryHolder().is(ModTags.Items.FRUITS),
                    AVOCADO + " should be in c:fruits");
        }
        helper.succeed();
    }

    /** HarvestCraft 2 Food Core cooking tools show up in their c: tags. */
    @GameTest(template = "empty")
    public static void harvestCraftToolsAreTagged(GameTestHelper helper) {
        if (!HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE)) {
            helper.succeed();
            return;
        }
        helper.assertTrue(HarvestCraftCompat.tagSize(ModTags.Items.TOOL_CUTTING_BOARD) > 0,
                "c:tool_cuttingboard should contain HarvestCraft's cutting board");
        helper.succeed();
    }

    /** Tag fix-up: every HarvestCraft crop block counts as a vanilla crop, so bees grow it and farmland stays. */
    @GameTest(template = "empty")
    public static void harvestCraftCropBlocksAreVanillaCrops(GameTestHelper helper) {
        if (!HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            helper.succeed();
            return;
        }
        List<Block> crops = blocksOf(HarvestCraftCompat.CROPS);
        helper.assertTrue(crops.size() > 50, "expected HarvestCraft's crop blocks, found " + crops.size());
        for (Block crop : crops) {
            String id = BuiltInRegistries.BLOCK.getKey(crop).toString();
            helper.assertTrue(crop.defaultBlockState().is(BlockTags.CROPS), id + " should be in #minecraft:crops");
            helper.assertTrue(crop.defaultBlockState().is(BlockTags.BEE_GROWABLES), id + " should be in #minecraft:bee_growables");
            helper.assertTrue(crop.defaultBlockState().is(BlockTags.MAINTAINS_FARMLAND), id + " should be in #minecraft:maintains_farmland");
        }
        helper.succeed();
    }

    /** Tag fix-up: fruit on HarvestCraft trees can be grown by bees. */
    @GameTest(template = "empty")
    public static void harvestCraftTreeFruitIsBeeGrowable(GameTestHelper helper) {
        if (!HarvestCraftCompat.isLoaded(HarvestCraftCompat.TREES)) {
            helper.succeed();
            return;
        }
        Block cherry = BuiltInRegistries.BLOCK.get(CHERRY_FRUIT);
        helper.assertTrue(cherry instanceof CropBlock, CHERRY_FRUIT + " should be a crop block");
        helper.assertTrue(cherry.defaultBlockState().is(BlockTags.BEE_GROWABLES), CHERRY_FRUIT + " should be in #minecraft:bee_growables");
        helper.succeed();
    }

    /** Tag fix-up: farmer villagers can plant HarvestCraft seeds, and only real seeds are in the list. */
    @GameTest(template = "empty")
    public static void harvestCraftSeedsArePlantableByVillagers(GameTestHelper helper) {
        if (!HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            helper.succeed();
            return;
        }
        Item tomatoSeeds = BuiltInRegistries.ITEM.get(TOMATO_SEEDS);
        helper.assertTrue(tomatoSeeds.builtInRegistryHolder().is(ItemTags.VILLAGER_PLANTABLE_SEEDS),
                TOMATO_SEEDS + " should be in #minecraft:villager_plantable_seeds");

        int count = 0;
        for (var holder : BuiltInRegistries.ITEM.getTagOrEmpty(ItemTags.VILLAGER_PLANTABLE_SEEDS)) {
            if (!holder.unwrapKey().orElseThrow().location().getNamespace().equals(HarvestCraftCompat.CROPS)) {
                continue;
            }
            count++;
            String id = holder.getRegisteredName();
            // Villagers can only plant items that place a block (see HarvestFarmland).
            helper.assertTrue(holder.value() instanceof BlockItem blockItem && blockItem.getBlock() instanceof CropBlock,
                    id + " should plant a crop");
            helper.assertTrue(holder.is(ModTags.Items.SEEDS), id + " should be one of HarvestCraft's c:seeds");
        }
        helper.assertTrue(count > 50, "expected HarvestCraft's seeds in #minecraft:villager_plantable_seeds, found " + count);
        helper.succeed();
    }

    /** Tag fix-up in action: dry farmland under a HarvestCraft crop stays farmland instead of turning to dirt. */
    @GameTest(template = "empty")
    public static void dryFarmlandUnderHarvestCraftCropStays(GameTestHelper helper) {
        if (!HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)) {
            helper.succeed();
            return;
        }
        BlockPos farmland = new BlockPos(1, 0, 1);
        helper.setBlock(farmland, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 0));
        helper.setBlock(farmland.above(), BuiltInRegistries.BLOCK.get(TOMATO_CROP));

        // Run the farmland's random tick directly: with no water nearby and moisture at 0, vanilla
        // turns farmland into dirt unless the block on top is in #minecraft:maintains_farmland.
        ServerLevel level = helper.getLevel();
        BlockPos absolute = helper.absolutePos(farmland);
        level.getBlockState(absolute).randomTick(level, absolute, level.getRandom());

        helper.assertBlockPresent(Blocks.FARMLAND, farmland);
        helper.assertBlockPresent(BuiltInRegistries.BLOCK.get(TOMATO_CROP), farmland.above());
        helper.succeed();
    }

    private static List<Block> blocksOf(String modId) {
        return BuiltInRegistries.BLOCK.entrySet().stream()
                .filter(entry -> entry.getKey().location().getNamespace().equals(modId))
                .map(java.util.Map.Entry::getValue)
                .filter(block -> block instanceof CropBlock)
                .toList();
    }
}
