package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.feature.Almanac;
import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import io.github.reiko45.reikosfarming.mushroomlog.LogMushrooms;
import io.github.reiko45.reikosfarming.mushroomlog.LogWood;
import io.github.reiko45.reikosfarming.mushroomlog.MushroomLogBlock;
import io.github.reiko45.reikosfarming.mushroomlog.MushroomLogItem;
import io.github.reiko45.reikosfarming.mushroomlog.WildLogMushroomModifier;
import io.github.reiko45.reikosfarming.oil.OilPressing;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;

/** Tests for Shiitake and Oyster Logs: inoculating logs, the shade and damp they fruit in, picking them, and wild finds. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MushroomLogTests {
    private static final BlockPos LOG = new BlockPos(2, 1, 2);
    private static final BlockPos FLOOR = new BlockPos(2, 0, 2);
    private static final int TICKS = 200;

    private MushroomLogTests() {
    }

    // --- Inoculating

    @GameTest(template = "empty")
    public static void spawnInoculatesALogAndItKeepsItsWood(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.setBlock(LOG, Blocks.BIRCH_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        ItemStack spawn = new ItemStack(LogMushrooms.OYSTER_MUSHROOM.get(), 3);
        useOn(helper, player, spawn, LOG, Direction.UP);
        BlockState log = level.getBlockState(helper.absolutePos(LOG));
        helper.assertTrue(log.is(LogMushrooms.OYSTER_LOG.get()), "an Oyster Mushroom pushed into a birch log should make an Oyster Log, made " + log);
        helper.assertTrue(log.getValue(MushroomLogBlock.WOOD) == LogWood.BIRCH, "it should still be birch");
        helper.assertTrue(log.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.X, "and lie the way it lay");
        helper.assertTrue(log.getValue(MushroomLogBlock.FRUIT) == 0, "with nothing growing on it yet");
        helper.assertTrue(spawn.getCount() == 2, "one mushroom is used, " + spawn.getCount() + " left");

        // Already inoculated, and not a log at all: nothing happens.
        useOn(helper, player, spawn, LOG, Direction.UP);
        helper.assertTrue(spawn.getCount() == 2, "an inoculated log takes no more spawn");
        helper.setBlock(LOG.east(), Blocks.STONE);
        useOn(helper, player, spawn, LOG.east(), Direction.UP);
        helper.assertBlockPresent(Blocks.STONE, LOG.east());
        helper.setBlock(LOG.east(), Blocks.STRIPPED_OAK_LOG);
        useOn(helper, player, spawn, LOG.east(), Direction.UP);
        helper.assertBlockPresent(Blocks.STRIPPED_OAK_LOG, LOG.east());
        helper.assertTrue(spawn.getCount() == 2, "stone and stripped logs take no spawn");

        // Every log wood takes either mushroom.
        for (LogWood wood : LogWood.values()) {
            helper.assertTrue(LogWood.of(wood.log()) == wood, wood + " logs should take spawn");
        }
        helper.setBlock(LOG.west(), Blocks.CHERRY_LOG);
        ItemStack shiitake = new ItemStack(LogMushrooms.SHIITAKE.get());
        useOn(helper, player, shiitake, LOG.west(), Direction.UP);
        BlockState cherry = level.getBlockState(helper.absolutePos(LOG.west()));
        helper.assertTrue(cherry.is(LogMushrooms.SHIITAKE_LOG.get()) && cherry.getValue(MushroomLogBlock.WOOD) == LogWood.CHERRY,
                "a Shiitake makes a cherry Shiitake Log, made " + cherry);

        // Broken, it comes back as itself, its wood kept; set down again, it's still birch.
        BlockPos pos = helper.absolutePos(LOG);
        List<ItemStack> drops = Block.getDrops(log, level, pos, null);
        ItemStack item = drops.stream().filter(stack -> stack.is(LogMushrooms.OYSTER_LOG_ITEM.get())).findFirst().orElse(ItemStack.EMPTY);
        helper.assertTrue(!item.isEmpty() && MushroomLogItem.wood(item) == LogWood.BIRCH, "the log should drop as a birch Oyster Log, dropped " + drops);
        helper.assertTrue(drops.stream().noneMatch(stack -> stack.is(LogMushrooms.OYSTER_MUSHROOM.get())), "a resting log drops no mushrooms");
        helper.assertTrue(LogMushrooms.OYSTER_LOG.get().asItem(LogWood.OAK).getComponentsPatch().isEmpty(), "an oak one is a plain item");
        helper.setBlock(LOG, Blocks.AIR);
        helper.setBlock(FLOOR, Blocks.STONE);
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        useOn(helper, player, item, FLOOR, Direction.UP);
        BlockState placed = level.getBlockState(pos);
        helper.assertTrue(placed.is(LogMushrooms.OYSTER_LOG.get()) && placed.getValue(MushroomLogBlock.WOOD) == LogWood.BIRCH,
                "set down again it should be birch, is " + placed);

        // Broken while ripe, its mushrooms come with it.
        BlockState ripe = placed.setValue(MushroomLogBlock.FRUIT, MushroomLogBlock.RIPE);
        int mushrooms = Block.getDrops(ripe, level, pos, null).stream().filter(stack -> stack.is(LogMushrooms.OYSTER_MUSHROOM.get()))
                .mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(mushrooms >= 2 && mushrooms <= 3, "a ripe log broken should drop 2-3 mushrooms too, dropped " + mushrooms);
        helper.assertFalse(new ItemStack(LogMushrooms.SHIITAKE_LOG_ITEM.get()).is(ItemTags.LOGS),
                "mushroom logs aren't plain logs, so they don't burn into charcoal or make planks");
        helper.succeed();
    }

    // --- Shade and damp

    /**
     * Light takes a few ticks to settle after a block goes up or comes down, longer when the server is busy, so each change
     * waits until the log sees it rather than for a fixed time.
     */
    @GameTest(template = "empty", skyAccess = true, timeoutTicks = 200)
    public static void logsFruitOnlyInTheShade(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(LOG);
        helper.setBlock(LOG, LogMushrooms.SHIITAKE_LOG.get());
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(MushroomLogBlock.shadeAt(level, pos) == MushroomLogBlock.Shade.TOO_SUNNY,
                        "a log out in the open is too sunny, sky light " + MushroomLogBlock.skyLightOver(level, pos)))
                .thenExecute(() -> {
                    helper.assertTrue(MushroomLogBlock.growthChance(level, pos) == 0.0, "so it grows nothing");
                    helper.assertTrue(key(MushroomLogBlock.status(level, pos)).endsWith(".too_sunny"), "and says so");
                    helper.assertTrue(ticks(helper, LOG) == 0, "random ticks in the sun grow nothing");
                    // Leaves overhead give it shade.
                    helper.setBlock(LOG.above(2), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
                })
                .thenWaitUntil(() -> helper.assertTrue(MushroomLogBlock.shadeAt(level, pos) == MushroomLogBlock.Shade.SHADED,
                        "under leaves it's in the shade, sky light " + MushroomLogBlock.skyLightOver(level, pos)))
                .thenExecute(() -> {
                    double base = Config.MUSHROOM_LOG_GROWTH_CHANCE.get();
                    boolean damp = MushroomLogBlock.isDamp(level, pos);
                    helper.assertTrue(MushroomLogBlock.growthChance(level, pos) == Math.min(1.0, damp ? base * 2 : base),
                            "it grows at the set chance, or double while it rains");
                    helper.assertTrue(key(MushroomLogBlock.status(level, pos)).contains(".shaded"), "and says it's in the shade");
                    helper.assertTrue(ticks(helper, LOG) == MushroomLogBlock.RIPE, "random ticks in the shade grow it ripe");
                    helper.assertFalse(level.getBlockState(pos).isRandomlyTicking(), "a ripe log stops ticking until it's picked");

                    // Logs stacked under the leaves share their shade.
                    helper.setBlock(LOG, LogMushrooms.SHIITAKE_LOG.get());
                    helper.setBlock(LOG.above(), LogMushrooms.OYSTER_LOG.get());
                    helper.assertTrue(MushroomLogBlock.shadeAt(level, pos) == MushroomLogBlock.Shade.SHADED, "the bottom log of a stack is shaded");
                    helper.assertTrue(MushroomLogBlock.shadeAt(level, pos.above()) == MushroomLogBlock.Shade.SHADED, "and the top one");
                    helper.setBlock(LOG.above(), Blocks.AIR);

                    // Shut in under stone, no air reaches it.
                    helper.setBlock(LOG.above(), Blocks.STONE);
                })
                .thenWaitUntil(() -> helper.assertTrue(MushroomLogBlock.shadeAt(level, pos) == MushroomLogBlock.Shade.TOO_DARK,
                        "a log shut under stone is too dark, sky light " + MushroomLogBlock.skyLightOver(level, pos)))
                .thenExecute(() -> {
                    helper.setBlock(LOG, LogMushrooms.SHIITAKE_LOG.get());
                    helper.assertTrue(key(MushroomLogBlock.status(level, pos)).endsWith(".too_dark"), "and says so");
                    helper.assertTrue(ticks(helper, LOG) == 0, "it grows nothing");
                    // A roof just over it shades it too: light still comes in from the open sides.
                    helper.setBlock(LOG.above(), Blocks.AIR);
                    helper.setBlock(LOG.above(2), Blocks.AIR);
                    helper.setBlock(LOG.above(3), Blocks.OAK_PLANKS);
                })
                .thenWaitUntil(() -> helper.assertTrue(MushroomLogBlock.shadeAt(level, pos) == MushroomLogBlock.Shade.SHADED,
                        "under a roof it's in the shade, sky light " + MushroomLogBlock.skyLightOver(level, pos)))
                .thenSucceed();
    }

    @GameTest(template = "empty", skyAccess = true, timeoutTicks = 100)
    public static void waterBesideALogDoublesItsGrowth(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(LOG);
        helper.setBlock(LOG, LogMushrooms.OYSTER_LOG.get().defaultBlockState().setValue(MushroomLogBlock.WOOD, LogWood.BIRCH));
        helper.setBlock(LOG.above(2), Blocks.BIRCH_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        helper.runAfterDelay(10, () -> {
            double base = Config.MUSHROOM_LOG_GROWTH_CHANCE.get();
            if (!level.isRaining()) {
                helper.assertFalse(MushroomLogBlock.isDamp(level, pos), "a log with no water by it is dry");
                helper.assertTrue(MushroomLogBlock.growthChance(level, pos) == base, "and grows at the set chance");
            }
            // A waterlogged slab beside it keeps it damp.
            helper.setBlock(LOG.north(), Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.WATERLOGGED, true));
            helper.assertTrue(MushroomLogBlock.isDamp(level, pos), "water beside it keeps it damp");
            helper.assertTrue(MushroomLogBlock.growthChance(level, pos) == Math.min(1.0, base * 2), "which doubles its growth");
            helper.assertTrue(key(MushroomLogBlock.status(level, pos)).endsWith(".shaded_damp"), "and it says so");
            helper.succeed();
        });
    }

    // --- Picking

    @GameTest(template = "empty")
    public static void ripeLogsArePickedAndFruitAgain(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(LOG);
        BlockState ripe = LogMushrooms.SHIITAKE_LOG.get().defaultBlockState().setValue(MushroomLogBlock.WOOD, LogWood.DARK_OAK)
                .setValue(MushroomLogBlock.FRUIT, MushroomLogBlock.RIPE);
        helper.assertTrue(RightClickHarvest.isRipeHarvestableCrop(ripe), "a ripe log can be right-click harvested");
        helper.assertFalse(RightClickHarvest.isRipeHarvestableCrop(ripe.setValue(MushroomLogBlock.FRUIT, 2)), "an unripe one can't");

        // Right-click harvest picks it and leaves the log, its wood kept.
        helper.setBlock(LOG, ripe);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        PlayerInteractEvent.RightClickBlock event = CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, pos,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        helper.assertTrue(event.isCanceled(), "right-clicking a ripe log should pick it");
        BlockState picked = level.getBlockState(pos);
        helper.assertTrue(picked.is(LogMushrooms.SHIITAKE_LOG.get()) && picked.getValue(MushroomLogBlock.FRUIT) == 0
                && picked.getValue(MushroomLogBlock.WOOD) == LogWood.DARK_OAK, "the log should stay, resting, still dark oak: " + picked);
        helper.assertItemEntityPresent(LogMushrooms.SHIITAKE.get(), LOG, 2.0);

        // A machine or a golem picks it into its own store: two to four each time.
        for (int i = 0; i < 20; i++) {
            List<ItemStack> got = new ArrayList<>();
            helper.assertTrue(MushroomLogBlock.pick(level, pos, ripe, null, got::add), "a ripe log should pick");
            int count = got.stream().filter(stack -> stack.is(LogMushrooms.SHIITAKE.get())).mapToInt(ItemStack::getCount).sum();
            helper.assertTrue(count >= 2 && count <= 4, "picking gives 2-4 shiitake, gave " + count);
        }
        helper.assertFalse(MushroomLogBlock.pick(level, pos, level.getBlockState(pos), null, stack -> {
        }), "a resting log has nothing to pick");

        // An empty hand on a ripe log picks it too (the block's own click, with right-click harvest out of the way).
        helper.killAllEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class);
        helper.setBlock(LOG, ripe.setValue(MushroomLogBlock.WOOD, LogWood.OAK));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.useBlock(LOG, player);
        helper.assertBlockProperty(LOG, MushroomLogBlock.FRUIT, 0);
        helper.assertItemEntityPresent(LogMushrooms.SHIITAKE.get(), LOG, 2.0);
        // On an unripe log it only says how it's doing.
        helper.useBlock(LOG, player);
        helper.assertBlockProperty(LOG, MushroomLogBlock.FRUIT, 0);
        helper.succeed();
    }

    // --- Wild finds

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void choppingLivingTreesSometimesTurnsUpMushrooms(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(LOG);
        tree(helper, Blocks.OAK_LOG, Blocks.OAK_LEAVES, false);
        helper.assertTrue(WildLogMushroomModifier.isLivingTree(level, pos), "an oak with its own leaves is a living tree");
        int found = SakeTests.countDrops(level, pos, Blocks.OAK_LOG, LogMushrooms.SHIITAKE.get(), null, 1000);
        // About 20 times in 1000 at the default 2%.
        helper.assertTrue(found > 0 && found < 80, "1000 oak logs of a living tree should turn up a few shiitake, gave " + found);
        helper.assertTrue(SakeTests.countDrops(level, pos, Blocks.OAK_LOG, LogMushrooms.OYSTER_MUSHROOM.get(), null, 400) == 0,
                "oak never gives oyster mushrooms");

        tree(helper, Blocks.BIRCH_LOG, Blocks.BIRCH_LEAVES, false);
        helper.assertTrue(SakeTests.countDrops(level, pos, Blocks.BIRCH_LOG, LogMushrooms.OYSTER_MUSHROOM.get(), null, 1000) > 0,
                "birch gives oyster mushrooms");
        tree(helper, Blocks.SPRUCE_LOG, Blocks.SPRUCE_LEAVES, false);
        helper.assertTrue(SakeTests.countDrops(level, pos, Blocks.SPRUCE_LOG, LogMushrooms.SHIITAKE.get(), null, 400) == 0
                && SakeTests.countDrops(level, pos, Blocks.SPRUCE_LOG, LogMushrooms.OYSTER_MUSHROOM.get(), null, 400) == 0,
                "spruce gives neither");

        // A log a player set down under leaves they placed isn't a living tree.
        tree(helper, Blocks.OAK_LOG, Blocks.OAK_LEAVES, true);
        helper.assertFalse(WildLogMushroomModifier.isLivingTree(level, pos), "placed leaves don't make a living tree");
        helper.assertTrue(SakeTests.countDrops(level, pos, Blocks.OAK_LOG, LogMushrooms.SHIITAKE.get(), null, 400) == 0,
                "so its logs turn up nothing");
        helper.succeed();
    }

    // --- Goods

    @GameTest(template = "empty")
    public static void logMushroomsAreSoldCookedAndListed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<VillagerTrades.ItemListing> generic = new ArrayList<>();
        NeoForge.EVENT_BUS.post(new WandererTradesEvent(generic, new ArrayList<>(), level.registryAccess()));
        for (Item sold : List.of(LogMushrooms.SHIITAKE.get(), LogMushrooms.OYSTER_MUSHROOM.get())) {
            helper.assertTrue(generic.stream().map(listing -> listing.getOffer(null, level.getRandom()))
                    .anyMatch(offer -> offer != null && offer.getResult().is(sold)), "wandering traders should sell " + sold);
        }

        ItemStack shiitake = new ItemStack(LogMushrooms.SHIITAKE.get());
        ItemStack oyster = new ItemStack(LogMushrooms.OYSTER_MUSHROOM.get());
        helper.assertTrue(shiitake.is(LogMushrooms.C_SHIITAKE) && shiitake.is(Tags.Items.MUSHROOMS), "Shiitake is in c:mushrooms/shiitake");
        helper.assertTrue(oyster.is(LogMushrooms.C_OYSTER) && oyster.is(Tags.Items.MUSHROOMS), "Oyster Mushrooms are in c:mushrooms/oyster");
        helper.assertTrue(shiitake.getItemHolder().getData(NeoForgeDataMaps.COMPOSTABLES) != null, "they compost");

        // Grilled: this mod's Grilled Mushrooms, or HarvestCraft's Roasted Mushrooms (its recipe takes any c:mushrooms).
        boolean crops = HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS);
        Item grilled = crops ? MillTests.harvestCraftItem(HarvestCraftCompat.CROPS, "roastedmushroomitem") : LogMushrooms.GRILLED_MUSHROOMS.get();
        for (ItemStack mushroom : List.of(shiitake, oyster)) {
            var cooked = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(mushroom), level);
            helper.assertTrue(cooked.isPresent() && cooked.get().value().getResultItem(level.registryAccess()).is(grilled),
                    mushroom + " should cook into " + grilled + ", cooks into "
                            + cooked.map(recipe -> recipe.value().getResultItem(level.registryAccess()).toString()).orElse("nothing"));
        }

        // A stir-fry: both mushrooms in a bowl with cooking oil.
        CraftingInput grid = CraftingInput.of(2, 2, List.of(new ItemStack(Items.BOWL), shiitake.copy(), oyster.copy(),
                new ItemStack(OilPressing.COOKING_OIL.get())));
        ItemStack stirFry = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level)
                .map(holder -> holder.value().assemble(grid, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(stirFry.is(LogMushrooms.MUSHROOM_STIR_FRY.get()), "shiitake, oyster mushrooms and oil in a bowl make a stir-fry, got " + stirFry);

        // The Almanac lists both logs.
        for (String key : List.of("shiitake_log", "oyster_log")) {
            helper.assertTrue(Almanac.entries(level).stream().anyMatch(entry -> entry.key().equals(key)), "the Almanac should list the " + key);
        }
        helper.succeed();
    }

    // --- Helpers

    private static void useOn(GameTestHelper helper, Player player, ItemStack stack, BlockPos relative, Direction face) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos pos = helper.absolutePos(relative);
        stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos).relative(face, 0.5), face, pos, false)));
    }

    /** Random-ticks the log at {@code relative} {@link #TICKS} times, and returns its fruit after. */
    private static int ticks(GameTestHelper helper, BlockPos relative) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(relative);
        for (int i = 0; i < TICKS; i++) {
            BlockState state = level.getBlockState(pos);
            if (state.isRandomlyTicking()) {
                state.randomTick(level, pos, level.getRandom());
            }
        }
        return level.getBlockState(pos).getValue(MushroomLogBlock.FRUIT);
    }

    /** A little tree: a trunk two logs high from {@link #LOG}, with leaves round its top. */
    private static void tree(GameTestHelper helper, Block log, Block leaves, boolean placedLeaves) {
        helper.setBlock(LOG, log);
        helper.setBlock(LOG.above(), log);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            helper.setBlock(LOG.above().relative(side), leaves.defaultBlockState().setValue(LeavesBlock.PERSISTENT, placedLeaves)
                    .setValue(BlockStateProperties.DISTANCE, 1));
        }
        helper.setBlock(LOG.above(2), leaves.defaultBlockState().setValue(LeavesBlock.PERSISTENT, placedLeaves)
                .setValue(BlockStateProperties.DISTANCE, 1));
    }

    private static String key(Component component) {
        return component.getContents() instanceof TranslatableContents translatable ? translatable.getKey() : component.getString();
    }
}
