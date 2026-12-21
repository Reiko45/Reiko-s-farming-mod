package io.github.reiko45.reikosfarming.gametest;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bees.Pollination;
import io.github.reiko45.reikosfarming.coldframe.ColdFrameBlock;
import io.github.reiko45.reikosfarming.coldframe.ColdFrames;
import io.github.reiko45.reikosfarming.fruit.GreenhouseFruits;
import io.github.reiko45.reikosfarming.insect.BugNetItem;
import io.github.reiko45.reikosfarming.insect.GardenInsects;
import io.github.reiko45.reikosfarming.insect.InsectSpawning;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.wildbee.BumblebeeBoxBlock;
import io.github.reiko45.reikosfarming.wildbee.BumblebeeBoxBlockEntity;
import io.github.reiko45.reikosfarming.wildbee.BumblebeeColony;
import io.github.reiko45.reikosfarming.wildbee.BumblebeeEntity;
import io.github.reiko45.reikosfarming.wildbee.MasonBeeEntity;
import io.github.reiko45.reikosfarming.wildbee.WildBee;
import io.github.reiko45.reikosfarming.wildbee.WildBeePollination;
import io.github.reiko45.reikosfarming.wildbee.WildBeeSpawning;
import io.github.reiko45.reikosfarming.wildbee.WildBees;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for bumblebees: honeybees leaving crops under glass and in shut Cold Frames to them, the Bumblebee Box's colony (a queen,
 * workers raised on flowers or sugar water, young queens at the end), its foragers, buzz pollination's extra fruit, and wild
 * bumblebees and mason bees coming to flower beds.
 *
 * <p>Bumblebees, like honeybees, pollinate crops for {@code pollinationRadius} around, so (as in {@link BeeTests}) every test sets
 * up, checks and takes its bees and boxes away again in one go, in a batch of their own.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BumblebeeTests {
    private static final String BATCH = "bumblebees";
    private static final BlockPos BOX = new BlockPos(2, 1, 2);
    private static final BlockPos GLASS_CROP = new BlockPos(0, 1, 0);
    private static final BlockPos FRAME = new BlockPos(4, 1, 0);
    private static final BlockPos OPEN_CROP = new BlockPos(0, 1, 4);
    private static final BlockPos BEE_SPOT = new BlockPos(4, 1, 4);
    private static final int TRIES = 400;
    /** The middle of the 5×5 flower bed. */
    private static final BlockPos SPOT = new BlockPos(2, 1, 2);
    private static final List<BlockPos> BED = List.of(new BlockPos(0, 1, 0), new BlockPos(4, 1, 0), new BlockPos(0, 1, 4), new BlockPos(4, 1, 4),
            new BlockPos(2, 1, 0), new BlockPos(0, 1, 2), new BlockPos(4, 1, 2), new BlockPos(2, 1, 4), new BlockPos(1, 1, 1), new BlockPos(3, 1, 3));

    private BumblebeeTests() {
    }

    // --- Under glass

    @GameTest(template = "empty", batch = BATCH)
    public static void honeybeesLeaveCropsUnderCoverToBumblebees(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        plant(helper, GLASS_CROP);
        helper.setBlock(GLASS_CROP.above(), ModRegistries.GREENHOUSE_GLASS.get());
        helper.setBlock(FRAME, ColdFrames.COLD_FRAME.get());
        helper.setBlock(FRAME.above(), Blocks.WHEAT);
        plant(helper, OPEN_CROP);
        BlockPos underGlass = helper.absolutePos(GLASS_CROP);
        BlockPos inFrame = helper.absolutePos(FRAME.above());
        BlockPos open = helper.absolutePos(OPEN_CROP);
        boolean underGlassConfig = Config.HONEYBEES_UNDER_GLASS.get();
        Bee honeybee = helper.spawnWithNoFreeWill(EntityType.BEE, BEE_SPOT);
        BumblebeeEntity bumblebee = null;
        try {
            Config.HONEYBEES_UNDER_GLASS.set(false);
            helper.assertTrue(WildBeePollination.isUnderCover(level, underGlass), "a crop under Greenhouse Glass is under cover");
            helper.assertTrue(WildBeePollination.isUnderCover(level, inFrame), "and so is one in a shut Cold Frame");
            helper.assertFalse(WildBeePollination.isUnderCover(level, open), "but not one in the open");
            helper.assertTrue(Pollination.isPollinated(level, open), "a honeybee pollinates crops in the open");
            helper.assertFalse(Pollination.isPollinated(level, underGlass), "but not under Greenhouse Glass");
            helper.assertFalse(Pollination.isPollinated(level, inFrame), "nor in a shut Cold Frame");

            // An open Cold Frame lets honeybees in.
            BlockPos frame = helper.absolutePos(FRAME);
            helper.setBlock(FRAME, level.getBlockState(frame).setValue(ColdFrameBlock.OPEN, true));
            helper.assertTrue(Pollination.isPollinated(level, inFrame), "an open Cold Frame's crop is in the honeybees' reach");
            helper.setBlock(FRAME, level.getBlockState(frame).setValue(ColdFrameBlock.OPEN, false));

            // honeybeesUnderGlass puts them back to work there.
            Config.HONEYBEES_UNDER_GLASS.set(true);
            helper.assertTrue(Pollination.isPollinated(level, underGlass), "with honeybeesUnderGlass on, honeybees work under glass too");
            Config.HONEYBEES_UNDER_GLASS.set(false);

            // A bumblebee works under glass and in the frame.
            honeybee.discard();
            bumblebee = bumblebee(helper, BEE_SPOT);
            helper.assertTrue(Pollination.isPollinated(level, underGlass), "a bumblebee pollinates under Greenhouse Glass");
            helper.assertTrue(Pollination.isPollinated(level, inFrame), "and in a shut Cold Frame");
        } finally {
            Config.HONEYBEES_UNDER_GLASS.set(underGlassConfig);
            honeybee.discard();
            if (bumblebee != null) {
                bumblebee.discard();
            }
            clear(helper);
        }
        helper.succeed();
    }

    // --- The Bumblebee Box

    @GameTest(template = "empty", batch = BATCH)
    public static void aQueenStartsAColonyThatGrowsWhileThingsAreInFlower(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int radius = Config.BUMBLEBEE_RADIUS.get();
        int maxWorkers = Config.BUMBLEBEE_MAX_WORKERS.get();
        helper.setBlock(BOX, WildBees.BUMBLEBEE_BOX.get());
        BumblebeeBoxBlockEntity box = box(helper);
        // In reach of the box even with bumblebeeRadius cut to 2 below.
        BlockPos near = new BlockPos(2, 1, 0);
        plant(helper, near);
        helper.setBlock(near.above(), ModRegistries.GREENHOUSE_GLASS.get());
        BlockPos crop = helper.absolutePos(near);
        try {
            // Only this test's own blocks count as forage.
            Config.BUMBLEBEE_RADIUS.set(2);
            Config.BUMBLEBEE_MAX_WORKERS.set(8);
            helper.assertFalse(box.hasQueen() || box.isActive(), "a new box is empty");
            helper.assertFalse(WildBeePollination.bumblebeesReach(level, crop), "an empty box pollinates nothing");

            // A queen goes in from the hand; one to a box.
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            ItemStack queens = new ItemStack(WildBees.BUMBLEBEE_QUEEN.get(), 2);
            use(helper, player, queens);
            helper.assertTrue(box.hasQueen() && queens.getCount() == 1, "a Bumblebee Queen starts a colony");
            helper.assertBlockProperty(BOX, BumblebeeBoxBlock.OCCUPIED, true);
            use(helper, player, queens);
            helper.assertTrue(queens.getCount() == 1, "only one queen to a box");
            helper.assertFalse(box.isActive(), "she has no workers yet, so pollinates nothing");

            // With the wheat in flower she raises workers, up to bumblebeeMaxWorkers, and the box pollinates under glass.
            box.brood(level);
            helper.assertTrue(box.workers() == 1 && box.hasForage(), "her first worker hatches, with the wheat in flower");
            helper.assertTrue(WildBeePollination.bumblebeesReach(level, crop) && Pollination.isPollinated(level, crop),
                    "with workers, the box pollinates the crop under glass");
            for (int i = 0; i < 10; i++) {
                box.brood(level);
            }
            helper.assertTrue(box.workers() == 8, "no more workers than bumblebeeMaxWorkers, got " + box.workers());
            helper.assertTrue(box.signal() == 15, "a full colony gives a full comparator signal");

            // Nothing in flower and no sugar water: the workers die off, then the queen starves.
            helper.setBlock(near, Blocks.AIR);
            box.brood(level);
            helper.assertTrue(box.workers() == 7 && !box.hasForage(), "with nothing in flower a worker dies off");
            for (int i = 0; i < 7; i++) {
                box.brood(level);
            }
            helper.assertTrue(box.workers() == 0 && box.hasQueen(), "the queen outlives her workers a little");
            box.brood(level);
            box.brood(level);
            helper.assertFalse(box.hasQueen(), "with no workers and nothing to eat, the queen starves");
            helper.assertBlockProperty(BOX, BumblebeeBoxBlock.OCCUPIED, false);
        } finally {
            Config.BUMBLEBEE_RADIUS.set(radius);
            Config.BUMBLEBEE_MAX_WORKERS.set(maxWorkers);
            helper.setBlock(BOX, Blocks.AIR);
            helper.setBlock(near, Blocks.AIR);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void sugarWaterCarriesAColonyToItsYoungQueens(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int radius = Config.BUMBLEBEE_RADIUS.get();
        int maxWorkers = Config.BUMBLEBEE_MAX_WORKERS.get();
        int life = Config.BUMBLEBEE_COLONY_LIFE.get();
        helper.setBlock(BOX, WildBees.BUMBLEBEE_BOX.get());
        BumblebeeBoxBlockEntity box = box(helper);
        try {
            Config.BUMBLEBEE_RADIUS.set(2);
            Config.BUMBLEBEE_MAX_WORKERS.set(8);
            box.addQueen();
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);

            // Sugar fills the sugar water to the brim, two feeds a Sugar.
            ItemStack sugar = new ItemStack(Items.SUGAR, 64);
            use(helper, player, sugar);
            int full = BumblebeeBoxBlockEntity.MAX_FOOD;
            helper.assertTrue(box.food() == full && sugar.getCount() == 64 - full / BumblebeeBoxBlockEntity.FOOD_PER_SUGAR,
                    "Sugar should fill the sugar water, got " + box.food() + " feeds for " + (64 - sugar.getCount()) + " Sugar");

            // With nothing in flower, she raises workers on it.
            for (int i = 0; i < 5; i++) {
                box.brood(level);
            }
            helper.assertTrue(box.workers() == 5 && box.food() == full - 5, "fed, she raises a worker a brood with nothing in flower");

            // A honey bottle tops it up, and the bottle comes back.
            ItemStack honey = new ItemStack(Items.HONEY_BOTTLE);
            use(helper, player, honey);
            helper.assertTrue(box.food() == full - 5 + BumblebeeBoxBlockEntity.FOOD_PER_HONEY, "a honey bottle is four feeds");
            helper.assertTrue(player.getMainHandItem().is(Items.GLASS_BOTTLE), "and the glass bottle comes back");

            // Caught workers join it, up to the most it can have.
            ItemStack workers = new ItemStack(WildBees.BUMBLEBEE.get(), 4);
            for (int i = 0; i < 4; i++) {
                use(helper, player, workers);
            }
            helper.assertTrue(box.workers() == 8 && workers.getCount() == 1, "workers join up to bumblebeeMaxWorkers");

            // At the end of its life it leaves young queens: one for every three workers.
            Config.BUMBLEBEE_COLONY_LIFE.set(box.age() + Config.BUMBLEBEE_BROOD_TIME.get());
            box.tick(level, Config.BUMBLEBEE_BROOD_TIME.get());
            int expected = 8 / BumblebeeBoxBlockEntity.WORKERS_PER_QUEEN;
            helper.assertTrue(!box.hasQueen() && box.youngQueens() == expected,
                    "a colony at the end of its life leaves " + expected + " young queens, got " + box.youngQueens());
            helper.assertBlockProperty(BOX, BumblebeeBoxBlock.OCCUPIED, true);
            ItemStack queen = new ItemStack(WildBees.BUMBLEBEE_QUEEN.get());
            use(helper, player, queen);
            helper.assertFalse(box.hasQueen(), "no new queen goes in while the young ones wait");

            // Sneaking with an empty hand takes them out.
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.setShiftKeyDown(true);
            BlockPos pos = helper.absolutePos(BOX);
            helper.getBlockState(BOX).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
            helper.assertTrue(player.getInventory().countItem(WildBees.BUMBLEBEE_QUEEN.get()) == expected, "the young queens come out");
            helper.assertBlockProperty(BOX, BumblebeeBoxBlock.OCCUPIED, false);
        } finally {
            Config.BUMBLEBEE_RADIUS.set(radius);
            Config.BUMBLEBEE_MAX_WORKERS.set(maxWorkers);
            Config.BUMBLEBEE_COLONY_LIFE.set(life);
            helper.setBlock(BOX, Blocks.AIR);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aBrokenBoxKeepsItsColony(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(BOX, WildBees.BUMBLEBEE_BOX.get());
        BlockPos pos = helper.absolutePos(BOX);
        try {
            BumblebeeBoxBlockEntity box = box(helper);
            box.addQueen();
            for (int i = 0; i < 3; i++) {
                box.addWorker();
            }
            box.feed(new ItemStack(Items.SUGAR, 2), false);
            BumblebeeColony colony = box.colony();
            List<ItemStack> drops = Block.getDrops(helper.getBlockState(BOX), level, pos, box);
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(WildBees.BUMBLEBEE_BOX_ITEM.get()), "a broken box drops itself, got " + drops);
            ItemStack dropped = drops.getFirst();
            helper.assertTrue(colony.equals(dropped.get(WildBees.BUMBLEBEE_COLONY.get())), "with its colony in it");

            // Set down again, the colony carries on.
            helper.setBlock(BOX, Blocks.AIR);
            helper.setBlock(BOX, WildBees.BUMBLEBEE_BOX.get());
            BumblebeeBoxBlockEntity again = box(helper);
            again.applyComponentsFromItemStack(dropped);
            helper.assertTrue(again.hasQueen() && again.workers() == 3 && again.food() == 4, "a box set down again keeps its colony");

            // An empty box is a plain one.
            helper.setBlock(BOX, Blocks.AIR);
            helper.setBlock(BOX, WildBees.BUMBLEBEE_BOX.get());
            List<ItemStack> plain = Block.getDrops(helper.getBlockState(BOX), level, pos, box(helper));
            helper.assertTrue(plain.size() == 1 && !plain.getFirst().has(WildBees.BUMBLEBEE_COLONY.get()), "an empty box drops a plain box");
        } finally {
            helper.setBlock(BOX, Blocks.AIR);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void foragersFlyOutAndComeHomeOrGetCaught(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(BOX, WildBees.BUMBLEBEE_BOX.get());
        BumblebeeBoxBlockEntity box = box(helper);
        BlockPos pos = helper.absolutePos(BOX);
        try {
            box.addQueen();
            box.addWorker();
            box.addWorker();
            if (!level.isDay() || level.isThundering()) {
                // They stay in at night and in storms.
                helper.assertTrue(box.sendForager(level) == null, "no foragers fly at night or in a storm");
                helper.succeed();
                return;
            }
            BumblebeeEntity first = box.sendForager(level);
            BumblebeeEntity second = box.sendForager(level);
            BumblebeeEntity third = box.sendForager(level);
            helper.assertTrue(first != null && second != null && third == null, "no more foragers out than it has workers");
            helper.assertTrue(pos.equals(first.getNest()) && box.foragersOut(level) == 2, "they belong to the box");

            // Netted, a forager comes as a Bumblebee, and the box has a worker fewer.
            FakePlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "bumblebee-catcher"));
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GardenInsects.BUG_NET.get()));
            BugNetItem.catchInsect(player, first, InteractionHand.MAIN_HAND);
            helper.assertTrue(first.isRemoved() && player.getInventory().countItem(WildBees.BUMBLEBEE.get()) == 1,
                    "a netted forager comes as a Bumblebee");
            helper.assertTrue(box.workers() == 1, "and the box has a worker fewer, got " + box.workers());

            // The other, done with its flowers, flies home and in, still one of the colony.
            second.finishTrip();
            second.tick();
            helper.assertTrue(second.isRemoved() && box.foragersOut(level) == 0, "a forager done foraging goes back in");
            helper.assertTrue(box.workers() == 1, "and is still one of the colony");
        } finally {
            helper.setBlock(BOX, Blocks.AIR);
            clear(helper);
        }
        helper.succeed();
    }

    // --- Buzz pollination

    @GameTest(template = "empty", batch = BATCH)
    public static void bumblebeesMakeBuzzPollinatedCropsSetMoreFruit(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(GLASS_CROP);
        BlockState strawberries = GreenhouseFruits.STRAWBERRY_PLANT.get().defaultBlockState();
        helper.assertTrue(strawberries.is(WildBees.BUZZ_POLLINATED), "strawberries are buzz pollinated");
        RandomSource random = new XoroshiroRandomSource(4512L);
        int without = fruitSet(level, pos, strawberries, random);
        BumblebeeEntity bee = bumblebee(helper, BEE_SPOT);
        try {
            int with = fruitSet(level, pos, strawberries, random);
            int wheat = fruitSet(level, pos, Blocks.WHEAT.defaultBlockState(), random);
            double chance = Config.BUMBLEBEE_FRUIT_SET_CHANCE.get();
            helper.assertTrue(without == 0, "no extra fruit without bumblebees, got " + without);
            helper.assertTrue(wheat == 0, "nor for crops that aren't buzz pollinated, got " + wheat);
            if (chance > 0 && chance < 1) {
                double expected = chance * TRIES;
                double spread = 6 * Math.sqrt(TRIES * chance * (1 - chance));
                helper.assertTrue(Math.abs(with - expected) <= spread,
                        "with a bumblebee about, about " + expected + " of " + TRIES + " harvests should set an extra fruit, got " + with);
            }
        } finally {
            bee.discard();
        }
        helper.succeed();
    }

    // --- Wild bees

    @GameTest(template = "empty", batch = BATCH, skyAccess = true)
    public static void wildBeesComeToFlowerBedsAndQueensStartBoxes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos spot = helper.absolutePos(SPOT);
        int needed = Config.INSECT_FLOWERS.get();
        if (needed > BED.size()) {
            helper.succeed(); // more flowers needed than this bed has room for, in this world's config
            return;
        }
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.GRASS_BLOCK);
            }
        }
        float temperature = level.getBiome(spot).value().getBaseTemperature();
        int limit = Config.WILD_BEE_LIMIT.get();
        double queenChance = Config.BUMBLEBEE_QUEEN_CHANCE.get();
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "wild-bee-catcher"));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GardenInsects.BUG_NET.get()));
        try {
            helper.assertTrue(WildBeeSpawning.spawnAt(level, spot, spot, true) == null, "no wild bees without flowers");
            for (BlockPos pos : BED.subList(0, needed)) {
                helper.setBlock(pos, Blocks.POPPY);
            }
            if (temperature <= WildBeeSpawning.BUMBLEBEE_MAX_TEMPERATURE) {
                Config.WILD_BEE_LIMIT.set(InsectSpawning.wildNear(level, spot, BumblebeeEntity.class) + 1);
                Config.BUMBLEBEE_QUEEN_CHANCE.set(1.0);
                WildBee wild = WildBeeSpawning.spawnAt(level, spot, spot, true);
                helper.assertTrue(wild instanceof BumblebeeEntity bumblebee && bumblebee.isQueen(), "a flower bed draws a bumblebee, here a queen");
                helper.assertTrue(WildBeeSpawning.spawnAt(level, spot, spot, true) == null, "no more than wildBeeLimit about");

                // Netted, she's a Bumblebee Queen, who starts a colony in a box.
                BugNetItem.catchInsect(player, wild, InteractionHand.MAIN_HAND);
                helper.assertTrue(player.getInventory().countItem(WildBees.BUMBLEBEE_QUEEN.get()) == 1, "a netted queen is a Bumblebee Queen");
                helper.setBlock(BOX.above(), WildBees.BUMBLEBEE_BOX.get());
                ItemStack queen = new ItemStack(WildBees.BUMBLEBEE_QUEEN.get());
                use(helper, player, queen, BOX.above());
                helper.assertTrue(((BumblebeeBoxBlockEntity) helper.getBlockEntity(BOX.above())).hasQueen(), "and starts a colony");
                helper.setBlock(BOX.above(), Blocks.AIR);
            }
            if (temperature >= WildBeeSpawning.MASON_BEE_MIN_TEMPERATURE && temperature <= WildBeeSpawning.MASON_BEE_MAX_TEMPERATURE) {
                Config.WILD_BEE_LIMIT.set(InsectSpawning.wildNear(level, spot, MasonBeeEntity.class) + 1);
                WildBee wild = WildBeeSpawning.spawnAt(level, spot, spot, false);
                helper.assertTrue(wild instanceof MasonBeeEntity, "a flower bed draws a mason bee");
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GardenInsects.BUG_NET.get()));
                BugNetItem.catchInsect(player, wild, InteractionHand.MAIN_HAND);
                helper.assertTrue(player.getInventory().countItem(WildBees.MASON_BEE.get()) == 1, "a netted mason bee is a Mason Bee");
            }
        } finally {
            Config.WILD_BEE_LIMIT.set(limit);
            Config.BUMBLEBEE_QUEEN_CHANCE.set(queenChance);
            helper.setBlock(BOX.above(), Blocks.AIR);
            clear(helper);
        }
        helper.succeed();
    }

    // --- Helpers

    private static void plant(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos.below(), Blocks.FARMLAND);
        helper.setBlock(pos, Blocks.WHEAT);
    }

    /** A bumblebee with no nest, settled at {@code at}. */
    static BumblebeeEntity bumblebee(GameTestHelper helper, BlockPos at) {
        ServerLevel level = helper.getLevel();
        BumblebeeEntity bee = WildBees.BUMBLEBEE_ENTITY.get().create(level);
        bee.moveTo(Vec3.atCenterOf(helper.absolutePos(at)));
        bee.finalizeSpawn(level, level.getCurrentDifficultyAt(helper.absolutePos(at)), MobSpawnType.SPAWN_EGG, null);
        level.addFreshEntity(bee);
        return bee;
    }

    private static BumblebeeBoxBlockEntity box(GameTestHelper helper) {
        return (BumblebeeBoxBlockEntity) helper.getBlockEntity(BOX);
    }

    private static void use(GameTestHelper helper, Player player, ItemStack stack) {
        use(helper, player, stack, BOX);
    }

    private static void use(GameTestHelper helper, Player player, ItemStack stack, BlockPos at) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos pos = helper.absolutePos(at);
        helper.getBlockState(at).useItemOn(stack, helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
    }

    /** How many of {@value #TRIES} harvests of two of the plant's fruit set an extra one. */
    private static int fruitSet(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
        int extra = 0;
        for (int i = 0; i < TRIES; i++) {
            ObjectArrayList<ItemStack> loot = ObjectArrayList.of(new ItemStack(GreenhouseFruits.STRAWBERRY.get(), 2));
            for (ItemStack stack : WildBeePollination.addFruitSet(loot, level, pos, state, random)) {
                extra += stack.getCount();
            }
            extra -= 2;
        }
        return extra;
    }

    private static void clear(GameTestHelper helper) {
        AABB area = helper.getBounds().inflate(2);
        helper.getLevel().getEntitiesOfClass(WildBee.class, area).forEach(WildBee::discard);
        helper.getLevel().getEntitiesOfClass(Bee.class, area).forEach(Bee::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).forEach(ItemEntity::discard);
    }
}
