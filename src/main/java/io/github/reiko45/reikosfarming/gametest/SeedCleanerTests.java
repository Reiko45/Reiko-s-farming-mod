package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.heirloom.HeirloomTraits;
import io.github.reiko45.reikosfarming.heirloom.Heirlooms;
import io.github.reiko45.reikosfarming.item.SeedBagItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.seedgrade.GradedPlantings;
import io.github.reiko45.reikosfarming.seedgrade.SeedCleanerBlock;
import io.github.reiko45.reikosfarming.seedgrade.SeedCleanerBlockEntity;
import io.github.reiko45.reikosfarming.seedgrade.SeedGrading;
import io.github.reiko45.reikosfarming.tractor.SeederEntity;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for the Seed Cleaner and Select seed: sorting seed into Select, plain and Seed Screenings, crops sown from Select seed by
 * hand or by the tractor's Seeder growing faster and yielding more, and screenings as chicken feed.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SeedCleanerTests {
    private static final BlockPos CLEANER = new BlockPos(2, 1, 2);
    private static final BlockPos FIELD = new BlockPos(1, 1, 1);
    private static final BlockPos PLAIN = new BlockPos(3, 1, 1);
    private static final CropBlock WHEAT = (CropBlock) Blocks.WHEAT;

    private SeedCleanerTests() {
    }

    @GameTest(template = "empty")
    public static void theCleanerSortsSeedIntoSelectPlainAndScreenings(GameTestHelper helper) {
        double selectShare = Config.SELECT_SEED_SHARE.get();
        double screeningsShare = Config.SEED_SCREENINGS_SHARE.get();
        try {
            helper.setBlock(CLEANER, SeedGrading.SEED_CLEANER.get());
            SeedCleanerBlockEntity cleaner = (SeedCleanerBlockEntity) helper.getBlockEntity(CLEANER);
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT_SEEDS, 24));
            helper.useBlock(CLEANER, player);
            helper.assertTrue(cleaner.getSeed().getCount() == 24 && player.getMainHandItem().isEmpty(), "the seed goes in the hopper");
            helper.assertBlockProperty(CLEANER, SeedCleanerBlock.FILLED, true);

            // Every seed big: all Select.
            Config.SELECT_SEED_SHARE.set(1.0);
            Config.SEED_SCREENINGS_SHARE.set(0.0);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            for (int turn = 1; turn < cleaner.handTurns(); turn++) {
                helper.useBlock(CLEANER, player);
                helper.assertFalse(cleaner.hasSorted(), "turn " + turn + " of " + cleaner.handTurns() + " doesn't sort a batch yet");
            }
            helper.useBlock(CLEANER, player);
            ItemStack select = cleaner.getSelect().copy();
            helper.assertTrue(select.is(Items.WHEAT_SEEDS) && select.getCount() == SeedCleanerBlockEntity.BATCH && SeedGrading.isSelect(select),
                    "a batch of eight comes out Select, got " + select);
            helper.assertTrue(SeedGrading.isPlainSelect(select), "plain Select seed");
            helper.assertTrue(select.getHoverName().getContents() instanceof TranslatableContents name
                    && name.getKey().equals("item.reikosfarming.select_seed"), "it's called Select Wheat Seeds, not " + select.getHoverName());

            // Every seed middling: all plain. Every seed small: all screenings.
            Config.SELECT_SEED_SHARE.set(0.0);
            cleaner.turn(1000);
            helper.assertTrue(cleaner.getPlain().getCount() == SeedCleanerBlockEntity.BATCH && !SeedGrading.isSelect(cleaner.getPlain()),
                    "with no Select share they're all plain, got " + cleaner.getPlain());
            Config.SEED_SCREENINGS_SHARE.set(1.0);
            cleaner.turn(1000);
            helper.assertTrue(cleaner.getScreenings().is(SeedGrading.SEED_SCREENINGS.get())
                    && cleaner.getScreenings().getCount() == SeedCleanerBlockEntity.BATCH, "or all screenings, got " + cleaner.getScreenings());
            helper.assertTrue(cleaner.getSeed().isEmpty(), "the hopper's empty");
            helper.assertBlockProperty(CLEANER, SeedCleanerBlock.FILLED, false);

            // Sneaking takes the lot out.
            player.setShiftKeyDown(true);
            helper.useBlock(CLEANER, player);
            int selects = 0;
            int plain = 0;
            for (ItemStack stack : player.getInventory().items) {
                if (stack.is(Items.WHEAT_SEEDS)) {
                    if (SeedGrading.isSelect(stack)) {
                        selects += stack.getCount();
                    } else {
                        plain += stack.getCount();
                    }
                }
            }
            helper.assertTrue(selects == 8 && plain == 8 && player.getInventory().countItem(SeedGrading.SEED_SCREENINGS.get()) == 8,
                    "Select and plain seed come out apart, with the screenings: " + selects + "/" + plain);
            player.setShiftKeyDown(false);

            // Select seed isn't sorted again, nor is what isn't seed; heirloom seed is, and stays heirloom.
            helper.assertTrue(cleaner.addSeed(select) == 0, "Select seed doesn't go back in");
            helper.assertTrue(cleaner.addSeed(new ItemStack(Items.DIRT)) == 0, "dirt doesn't go in");
            IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(CLEANER), Direction.UP);
            helper.assertTrue(handler != null && handler.insertItem(SeedCleanerBlockEntity.SEED, select.copy(), false).getCount() == select.getCount(),
                    "nor from a hopper");
            HeirloomTraits hardy = new HeirloomTraits(1, 0, 0);
            Config.SELECT_SEED_SHARE.set(1.0);
            Config.SEED_SCREENINGS_SHARE.set(0.0);
            helper.assertTrue(handler.insertItem(SeedCleanerBlockEntity.SEED, Heirlooms.seed(Items.WHEAT_SEEDS, 8, hardy), false).isEmpty(),
                    "heirloom seed goes in from a hopper");
            cleaner.turn(1000);
            ItemStack heirloom = handler.extractItem(SeedCleanerBlockEntity.SELECT, 64, false);
            helper.assertTrue(heirloom.getCount() == 8 && SeedGrading.isSelect(heirloom) && hardy.equals(Heirlooms.get(heirloom)),
                    "Select heirloom seed keeps its line, got " + heirloom);
            helper.assertFalse(SeedGrading.isPlainSelect(heirloom), "it isn't plain Select seed");
        } finally {
            Config.SELECT_SEED_SHARE.set(selectShare);
            Config.SEED_SCREENINGS_SHARE.set(screeningsShare);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void selectSeedGrowsFasterAndYieldsMore(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        plant(helper, FIELD, SeedGrading.select(new ItemStack(Items.WHEAT_SEEDS, 2)));
        plant(helper, PLAIN, new ItemStack(Items.WHEAT_SEEDS, 2));
        BlockPos field = helper.absolutePos(FIELD);
        BlockPos plain = helper.absolutePos(PLAIN);
        helper.assertBlockPresent(Blocks.WHEAT, FIELD);
        helper.assertTrue(SeedGrading.isSelectCropAt(level, field), "wheat planted from Select seed remembers it");
        helper.assertFalse(SeedGrading.isSelectCropAt(level, plain), "wheat from plain seed doesn't");

        double growth = Config.SELECT_SEED_GROWTH.get();
        double yield = Config.SELECT_SEED_YIELD.get();
        try {
            // Growth: another chance whenever it wouldn't grow.
            Config.SELECT_SEED_GROWTH.set(1.0);
            helper.assertTrue(grows(level, field) == CropGrowEvent.Pre.Result.GROW, "Select wheat grows");
            helper.assertTrue(grows(level, plain) == CropGrowEvent.Pre.Result.DEFAULT, "plain wheat grows as it would");
            Config.SELECT_SEED_GROWTH.set(0.0);
            helper.assertTrue(grows(level, field) == CropGrowEvent.Pre.Result.DEFAULT, "with no boost, Select wheat grows as it would too");

            // Growing on, it's still Select wheat.
            level.setBlock(field, WHEAT.getStateForAge(CropBlock.MAX_AGE), Block.UPDATE_ALL);
            helper.assertTrue(SeedGrading.isSelectCropAt(level, field), "a Select crop stays Select as it grows");

            // Yield: more of the produce, the seed as it is.
            Config.SELECT_SEED_YIELD.set(1.0);
            BlockState ripe = WHEAT.getStateForAge(CropBlock.MAX_AGE);
            ObjectArrayList<ItemStack> loot = ObjectArrayList.of(new ItemStack(Items.WHEAT, 3), new ItemStack(Items.WHEAT_SEEDS, 2));
            ObjectArrayList<ItemStack> more = SeedGrading.harvest(loot, level, field, ripe, new XoroshiroRandomSource(7L));
            helper.assertTrue(count(more, Items.WHEAT) == 6 && count(more, Items.WHEAT_SEEDS) == 2,
                    "Select wheat doubles its wheat with a yield of 1, gave " + more);
            helper.assertFalse(SeedGrading.isSelectCropAt(level, field), "and the spot forgets it once harvested");
            helper.assertTrue(SeedGrading.harvest(loot, level, plain, ripe, RandomSource.create(7L)) == loot, "plain wheat gives what it gives");

            // A real harvest of a ripe Select crop.
            SeedGrading.plant(level, field, Blocks.WHEAT);
            List<ItemStack> drops = Block.getDrops(ripe, level, field, null);
            helper.assertTrue(count(drops, Items.WHEAT) >= 2, "a ripe Select crop gives more wheat, gave " + drops);
            helper.assertFalse(SeedGrading.isSelectCropAt(level, field), "and is forgotten");
        } finally {
            Config.SELECT_SEED_GROWTH.set(growth);
            Config.SELECT_SEED_YIELD.set(yield);
        }

        // Broken, a Select crop is forgotten, so plain wheat planted after it isn't Select.
        SeedGrading.plant(level, plain, Blocks.WHEAT);
        helper.setBlock(PLAIN, Blocks.AIR);
        helper.succeedWhen(() -> {
            GradedPlantings plantings = level.getChunkAt(plain).getExistingDataOrNull(SeedGrading.PLANTINGS);
            helper.assertTrue(plantings == null || plantings.get(plain) == null, "a broken Select crop should be forgotten");
        });
    }

    @GameTest(template = "empty")
    public static void theSeederSowsSelectSeed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player driver = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack select = SeedGrading.select(new ItemStack(Items.WHEAT_SEEDS, 4));
        helper.assertTrue(SeederEntity.canSow(select), "Select seed goes in the seeder (and the Seed Drill)");
        helper.assertFalse(SeederEntity.canSow(SeedGrading.select(Heirlooms.seed(Items.WHEAT_SEEDS, 4, new HeirloomTraits(1, 0, 0)))),
                "heirloom seed is planted by hand");
        helper.assertFalse(SeedBagItem.canHold(select), "seed bags keep to plain seed");

        for (BlockPos at : new BlockPos[] {FIELD, PLAIN}) {
            helper.setBlock(at.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
        }
        SimpleContainer box = new SimpleContainer(select);
        helper.assertTrue(Boolean.TRUE.equals(SeederEntity.sowFrom(box, level, helper.absolutePos(FIELD), driver)), "the seeder sows");
        helper.assertBlockPresent(Blocks.WHEAT, FIELD);
        helper.assertTrue(SeedGrading.isSelectCropAt(level, helper.absolutePos(FIELD)), "a crop sown from Select seed is Select");
        helper.assertTrue(box.getItem(0).getCount() == 3, "one seed is used");
        SimpleContainer plainBox = new SimpleContainer(new ItemStack(Items.WHEAT_SEEDS, 4));
        SeederEntity.sowFrom(plainBox, level, helper.absolutePos(PLAIN), driver);
        helper.assertBlockPresent(Blocks.WHEAT, PLAIN);
        helper.assertFalse(SeedGrading.isSelectCropAt(level, helper.absolutePos(PLAIN)), "plain seed sows plain wheat");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void screeningsFeedChickensAndMakeAnimalFeed(GameTestHelper helper) {
        ItemStack screenings = new ItemStack(SeedGrading.SEED_SCREENINGS.get());
        helper.assertTrue(screenings.is(ItemTags.CHICKEN_FOOD), "screenings are chicken food");
        Chicken chicken = helper.spawnWithNoFreeWill(EntityType.CHICKEN, FIELD);
        helper.assertTrue(chicken.isFood(screenings), "a chicken eats them");
        ItemStack feed = HotPepperTests.craft(helper.getLevel(), List.of(screenings, screenings, screenings, screenings));
        helper.assertTrue(feed.is(ModRegistries.ANIMAL_FEED.get()), "four screenings make Animal Feed, got " + feed);
        helper.succeed();
    }

    private static CropGrowEvent.Pre.Result grows(ServerLevel level, BlockPos pos) {
        CropGrowEvent.Pre event = new CropGrowEvent.Pre(level, pos, level.getBlockState(pos));
        SeedGrading.onCropGrow(event);
        return event.getResult();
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

    private static int count(List<ItemStack> drops, net.minecraft.world.item.Item item) {
        return drops.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }
}
