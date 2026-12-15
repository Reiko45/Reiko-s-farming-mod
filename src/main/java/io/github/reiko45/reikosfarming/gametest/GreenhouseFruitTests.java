package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import io.github.reiko45.reikosfarming.fruit.CitrusKind;
import io.github.reiko45.reikosfarming.fruit.CitrusPotBlock;
import io.github.reiko45.reikosfarming.fruit.GreenhouseFruits;
import io.github.reiko45.reikosfarming.fruit.StrawberryPlantBlock;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.vineyard.GrapeTrellisBlock;
import io.github.reiko45.reikosfarming.vineyard.VineKind;
import io.github.reiko45.reikosfarming.vineyard.Vineyard;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for greenhouse fruit: strawberry plants from runners, melons and cantaloupes on the Grape Trellis, dwarf citrus trees in
 * Citrus Pots, and how all of them grow indoors, outdoors and in the snow.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GreenhouseFruitTests {
    private static final BlockPos BED = new BlockPos(2, 1, 2);
    private static final BlockPos ROOFED = new BlockPos(0, 1, 0);
    private static final BlockPos POT = new BlockPos(2, 1, 2);
    private static final int TRIES = 400;

    private GreenhouseFruitTests() {
    }

    // --- Strawberries

    @GameTest(template = "empty")
    public static void strawberryRunnersGrowIntoPlantsThatFruitAndSpread(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND);
            }
        }
        // A runner plants on farmland.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack runner = new ItemStack(GreenhouseFruits.STRAWBERRY_RUNNER.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, runner);
        BlockPos soil = helper.absolutePos(BED.below());
        runner.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(soil).add(0, 0.5, 0), Direction.UP, soil, false)));
        helper.assertBlockPresent(GreenhouseFruits.STRAWBERRY_PLANT.get(), BED);
        helper.assertTrue(runner.isEmpty(), "planting should use the runner");

        // It grows leaves, flowers and berries.
        BlockPos pos = helper.absolutePos(BED);
        StrawberryPlantBlock plant = GreenhouseFruits.STRAWBERRY_PLANT.get();
        for (int age = 0; age < StrawberryPlantBlock.MAX_AGE; age++) {
            helper.assertFalse(StrawberryPlantBlock.isRipe(level.getBlockState(pos)), "not ripe at stage " + age);
            helper.assertTrue(plant.isValidBonemealTarget(level, pos, level.getBlockState(pos)), "bone meal should grow it");
            plant.performBonemeal(level, level.getRandom(), pos, level.getBlockState(pos));
        }
        helper.assertTrue(RightClickHarvest.isRipeHarvestableCrop(level.getBlockState(pos)), "a ripe plant should be right-click harvestable");

        // Picked, it gives two or three strawberries (HarvestCraft's, with it) and goes back to its leaves.
        List<ItemStack> picked = new ArrayList<>();
        helper.assertTrue(RightClickHarvest.harvest(level, pos, level.getBlockState(pos), null, ItemStack.EMPTY, picked::add), "ripe berries should come off");
        int berries = count(picked, GreenhouseFruits.strawberries());
        helper.assertTrue(berries >= 2 && berries <= 3, "a plant should give 2 or 3 " + GreenhouseFruits.strawberries() + ", got " + picked);
        helper.assertBlockProperty(BED, StrawberryPlantBlock.AGE, StrawberryPlantBlock.LEAFY_AGE);
        helper.assertTrue(GreenhouseFruits.harvestCraftCropsReplace() != (GreenhouseFruits.strawberries() == GreenhouseFruits.STRAWBERRY.get()),
                "this mod's strawberries without HarvestCraft, HarvestCraft's with it");
        helper.assertTrue(new ItemStack(GreenhouseFruits.STRAWBERRY.get()).is(ModTags.Items.fruit("strawberry")), "strawberries are c:fruits/strawberry");

        // Shears snip a runner off a flowering plant.
        helper.setBlock(BED, plant.defaultBlockState().setValue(StrawberryPlantBlock.AGE, StrawberryPlantBlock.FLOWERING_AGE));
        ItemStack shears = new ItemStack(Items.SHEARS);
        player.setItemInHand(InteractionHand.MAIN_HAND, shears);
        helper.getBlockState(BED).useItemOn(shears, level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        helper.assertBlockProperty(BED, StrawberryPlantBlock.AGE, StrawberryPlantBlock.LEAFY_AGE);
        helper.assertItemEntityPresent(GreenhouseFruits.STRAWBERRY_RUNNER.get(), BED, 2.0);

        // A runner roots in the empty farmland beside it, but not on grass.
        BlockPos rooted = null;
        for (int i = 0; i < 20 && rooted == null; i++) {
            rooted = StrawberryPlantBlock.sendRunner(level, pos, level.getRandom());
        }
        helper.assertTrue(rooted != null && level.getBlockState(rooted).is(plant) && level.getBlockState(rooted).getValue(StrawberryPlantBlock.AGE) == 0,
                "a runner should root beside the plant");
        for (Direction side : Direction.Plane.HORIZONTAL) {
            helper.setBlock(BED.relative(side), Blocks.AIR);
            helper.setBlock(BED.relative(side).below(), Blocks.GRASS_BLOCK);
        }
        for (int i = 0; i < 20; i++) {
            helper.assertTrue(StrawberryPlantBlock.sendRunner(level, pos, level.getRandom()) == null, "runners shouldn't creep across a lawn");
        }

        // Broken, a plant gives its runner back.
        List<ItemStack> drops = Block.getDrops(plant.defaultBlockState(), level, pos, null);
        helper.assertTrue(count(drops, GreenhouseFruits.STRAWBERRY_RUNNER.get()) == 1, "a broken plant should drop its runner, dropped " + drops);
        helper.succeed();
    }

    @GameTest(template = "empty", skyAccess = true)
    public static void greenhouseFruitGrowsFastIndoorsSlowOutsideAndNotInTheSnow(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockState strawberry = GreenhouseFruits.STRAWBERRY_PLANT.get().defaultBlockState().setValue(StrawberryPlantBlock.AGE, 1);
        helper.setBlock(BED.below(), Blocks.FARMLAND);
        helper.setBlock(BED, strawberry);
        helper.setBlock(ROOFED.below(), Blocks.FARMLAND);
        helper.setBlock(ROOFED, strawberry);
        helper.setBlock(ROOFED.above(2), Blocks.STONE);
        helper.assertTrue(GreenhouseFruits.isGreenhouseFruit(strawberry), "strawberries are greenhouse fruit");
        helper.assertTrue(GreenhouseFruits.isGreenhouseFruit(GreenhouseFruits.CITRUS_POT.get().defaultBlockState()), "so are citrus trees");
        helper.assertTrue(GreenhouseFruits.isGreenhouseFruit(Vineyard.GRAPE_TRELLIS.get().defaultBlockState()
                .setValue(GrapeTrellisBlock.VINE, VineKind.MELON)), "and melon vines");
        helper.assertFalse(GreenhouseFruits.isGreenhouseFruit(Vineyard.GRAPE_TRELLIS.get().defaultBlockState()
                .setValue(GrapeTrellisBlock.VINE, VineKind.RED)), "but not grape vines");
        // Sky light reaches the roofed plant until the light engine catches up with the stone, which can take a while when
        // many tests run at once, so wait for it rather than for a set number of ticks.
        BlockPos open = helper.absolutePos(BED);
        BlockPos roofed = helper.absolutePos(ROOFED);
        helper.startSequence().thenWaitUntil(() -> helper.assertTrue(GreenhouseFruits.outlook(level, roofed) == GreenhouseFruits.Outlook.INDOORS,
                "the roofed one is indoors")).thenExecute(() -> {
            helper.assertTrue(GreenhouseFruits.outlook(level, open) == GreenhouseFruits.Outlook.OUTDOORS, "the open plant is outdoors");
            helper.assertTrue(growRolls(helper, ROOFED) == TRIES, "indoors it grows at full pace");
            int outside = growRolls(helper, BED);
            double expected = Config.GREENHOUSE_FRUIT_OUTDOOR_GROWTH.get() * TRIES;
            helper.assertTrue(Math.abs(outside - expected) < TRIES * 0.15, "outdoors it should grow about " + expected + " of " + TRIES + ", grew " + outside);
            helper.assertTrue(key(GreenhouseFruits.status(level, open, 2, 4, true)).endsWith(".outdoors"), "and says so");

            ColdFrameTests.withBiome(helper, Biomes.SNOWY_PLAINS, () -> {
                helper.assertTrue(GreenhouseFruits.outlook(level, open) == GreenhouseFruits.Outlook.TOO_COLD, "out in the snow it's too cold");
                helper.assertTrue(growRolls(helper, BED) == 0, "so it doesn't grow at all");
                helper.assertTrue(key(GreenhouseFruits.status(level, open, 2, 4, true)).endsWith(".too_cold"), "and says so");
                helper.assertTrue(growRolls(helper, ROOFED) == TRIES, "under a roof it still grows all year");
            });
        }).thenSucceed();
    }

    // --- Melons and cantaloupes

    @GameTest(template = "empty")
    public static void melonsAndCantaloupesClimbTrellises(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (VineKind kind : List.of(VineKind.MELON, VineKind.CANTALOUPE)) {
            helper.setBlock(BED.below(), Blocks.DIRT);
            helper.setBlock(BED, Vineyard.GRAPE_TRELLIS.get());
            BlockPos pos = helper.absolutePos(BED);
            ItemStack seeds = new ItemStack(kind == VineKind.MELON ? Items.MELON_SEEDS : GreenhouseFruits.CANTALOUPE_SEEDS.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, seeds);
            helper.getBlockState(BED).useItemOn(seeds, level, player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
            helper.assertBlockProperty(BED, GrapeTrellisBlock.VINE, kind);
            helper.assertTrue(seeds.isEmpty(), kind + " seeds should be used");
            GrapeTrellisBlock trellis = Vineyard.GRAPE_TRELLIS.get();
            for (int i = 0; i < GrapeTrellisBlock.MAX_AGE; i++) {
                trellis.performBonemeal(level, level.getRandom(), pos, level.getBlockState(pos));
            }
            List<ItemStack> picked = new ArrayList<>();
            helper.assertTrue(RightClickHarvest.harvest(level, pos, level.getBlockState(pos), null, ItemStack.EMPTY, picked::add),
                    "ripe " + kind.getSerializedName() + " should come off");
            int fruit = count(picked, kind.produce());
            int[] range = kind == VineKind.MELON ? new int[] {3, 5} : new int[] {2, 3};
            helper.assertTrue(fruit >= range[0] && fruit <= range[1], kind + " should give " + range[0] + " to " + range[1] + " " + kind.produce() + ", got " + picked);
            helper.assertBlockProperty(BED, GrapeTrellisBlock.VINE, kind);
        }
        helper.assertTrue(VineKind.MELON.produce() == Items.MELON_SLICE, "melon vines give melon slices");
        helper.assertTrue(VineKind.CANTALOUPE.produce() == GreenhouseFruits.cantaloupes(), "cantaloupe vines give cantaloupes");
        ItemStack seeds = craft(level, CraftingInput.of(1, 1, List.of(new ItemStack(GreenhouseFruits.CANTALOUPE.get()))));
        helper.assertTrue(seeds.is(GreenhouseFruits.CANTALOUPE_SEEDS.get()), "a cantaloupe gives its seeds, got " + seeds);
        helper.succeed();
    }

    // --- Citrus

    @GameTest(template = "empty")
    public static void citrusTreesGrowInPotsAndFruitAgain(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack pot = craft(level, CraftingInput.of(3, 2, List.of(new ItemStack(Items.TERRACOTTA), new ItemStack(Items.DIRT), new ItemStack(Items.TERRACOTTA),
                ItemStack.EMPTY, new ItemStack(Items.TERRACOTTA), ItemStack.EMPTY)));
        helper.assertTrue(pot.is(GreenhouseFruits.CITRUS_POT_ITEM.get()), "terracotta round some dirt makes a Citrus Pot, got " + pot);

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (CitrusKind kind : CitrusKind.TREES) {
            helper.setBlock(POT, GreenhouseFruits.CITRUS_POT.get());
            BlockPos pos = helper.absolutePos(POT);
            // A seedling plants a tree, and so does a fruit (any mod's).
            ItemStack planting = kind.ordinal() % 2 == 0 ? new ItemStack(kind.seedling()) : new ItemStack(kind.produce());
            helper.assertTrue(CitrusPotBlock.planting(planting) == kind, planting + " should plant a " + kind + " tree");
            player.setItemInHand(InteractionHand.MAIN_HAND, planting);
            helper.getBlockState(POT).useItemOn(planting, level, player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
            helper.assertBlockProperty(POT, CitrusPotBlock.TREE, kind);
            helper.assertBlockProperty(POT, CitrusPotBlock.AGE, 0);
            helper.assertTrue(planting.isEmpty(), "planting should use the " + planting.getItem());

            // It grows, blossoms and fruits; picked, it gives two to four fruit and rests, grown, to fruit again.
            CitrusPotBlock block = GreenhouseFruits.CITRUS_POT.get();
            for (int i = 0; i < CitrusPotBlock.MAX_AGE; i++) {
                helper.assertFalse(CitrusPotBlock.isRipe(level.getBlockState(pos)), "not in fruit yet");
                block.performBonemeal(level, level.getRandom(), pos, level.getBlockState(pos));
            }
            helper.assertTrue(CitrusPotBlock.isInBlossom(level.getBlockState(pos)) && RightClickHarvest.isRipeHarvestableCrop(level.getBlockState(pos)),
                    "a tree in fruit should be ready to pick");
            List<ItemStack> picked = new ArrayList<>();
            helper.assertTrue(RightClickHarvest.harvest(level, pos, level.getBlockState(pos), null, ItemStack.EMPTY, picked::add), "the fruit should come off");
            int fruit = count(picked, kind.produce());
            helper.assertTrue(fruit >= 2 && fruit <= 4, "a " + kind + " tree should give 2 to 4 " + kind.produce() + ", got " + picked);
            helper.assertBlockProperty(POT, CitrusPotBlock.AGE, CitrusPotBlock.GROWN_AGE);
            helper.assertTrue(new ItemStack(kind.ownFruit()).is(kind.fruitTag()), kind + " is in " + kind.fruitTag().location());

            // Broken, the pot gives itself and the seedling back.
            List<ItemStack> drops = Block.getDrops(level.getBlockState(pos), level, pos, null);
            helper.assertTrue(count(drops, GreenhouseFruits.CITRUS_POT_ITEM.get()) == 1 && count(drops, kind.seedling()) == 1,
                    "a broken pot should drop itself and its seedling, dropped " + drops);
        }
        List<ItemStack> empty = Block.getDrops(GreenhouseFruits.CITRUS_POT.get().defaultBlockState(), level, helper.absolutePos(POT), null);
        helper.assertTrue(empty.size() == 1 && count(empty, GreenhouseFruits.CITRUS_POT_ITEM.get()) == 1, "an empty pot drops just itself, dropped " + empty);
        helper.assertTrue(CitrusPotBlock.planting(new ItemStack(Items.APPLE)) == CitrusKind.NONE, "an apple plants nothing");
        helper.assertTrue(new ItemStack(CitrusKind.LEMON.ownFruit()).is(ModTags.Items.crop("lemon"))
                && new ItemStack(CitrusKind.LIME.ownFruit()).is(ModTags.Items.crop("lime")), "lemons and limes go in cocktails (c:crops/lemon, lime)");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void greenhouseFruitIsSoldAndListed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<VillagerTrades.ItemListing> generic = new ArrayList<>();
        NeoForge.EVENT_BUS.post(new WandererTradesEvent(generic, new ArrayList<>(), level.registryAccess()));
        List<Item> sold = generic.stream().map(listing -> listing.getOffer(null, level.getRandom()))
                .filter(offer -> offer != null).map(offer -> offer.getResult().getItem()).toList();
        helper.assertTrue(sold.contains(GreenhouseFruits.STRAWBERRY_RUNNER.get()), "wandering traders should sell strawberry runners");
        helper.assertTrue(sold.contains(GreenhouseFruits.CANTALOUPE_SEEDS.get()), "and cantaloupe seeds");
        helper.assertTrue(sold.stream().anyMatch(item -> CitrusKind.ofSeedling(item) != null), "and citrus seedlings");
        for (var item : GreenhouseFruits.CROPS) {
            helper.assertTrue(ModRegistries.creativeTabItems().stream().anyMatch(listed -> listed.get() == item.get()), item.getId() + " should be in the tab");
        }
        helper.assertTrue(level.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME).getHolderOrThrow(Biomes.FOREST)
                .is(GreenhouseFruits.HAS_WILD_STRAWBERRIES), "wild strawberries grow in forests");
        helper.succeed();
    }

    // --- Helpers

    /** Asks the game {@value #TRIES} times whether the plant grows, with its own roll always succeeding. */
    private static int growRolls(GameTestHelper helper, BlockPos plant) {
        BlockPos pos = helper.absolutePos(plant);
        BlockState state = helper.getLevel().getBlockState(pos);
        int grew = 0;
        for (int i = 0; i < TRIES; i++) {
            if (CommonHooks.canCropGrow(helper.getLevel(), pos, state, true)) {
                grew++;
            }
        }
        return grew;
    }

    private static String key(Component message) {
        return message.getContents() instanceof TranslatableContents translatable ? translatable.getKey() : "";
    }

    private static int count(List<ItemStack> stacks, Item item) {
        return stacks.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static ItemStack craft(ServerLevel level, CraftingInput grid) {
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level)
                .map(holder -> holder.value().assemble(grid, level.registryAccess())).orElse(ItemStack.EMPTY);
    }
}
