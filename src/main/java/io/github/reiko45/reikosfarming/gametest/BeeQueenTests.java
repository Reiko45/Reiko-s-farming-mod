package io.github.reiko45.reikosfarming.gametest;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bees.ApiaryBlock;
import io.github.reiko45.reikosfarming.bees.ApiaryColony;
import io.github.reiko45.reikosfarming.bees.BeeQueens;
import io.github.reiko45.reikosfarming.bees.Bees;
import io.github.reiko45.reikosfarming.bees.QueenGenes;
import io.github.reiko45.reikosfarming.bees.RoyalJellyItem;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.ledger.LedgerData.Kind;
import io.github.reiko45.reikosfarming.ledger.LedgerData;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for Hive Frames, Royal Jelly and Bee Queens.
 *
 * <p>Like {@link BeeTests}, every test that has bees or an Apiary with bees sets them up, checks and takes them away
 * again in one go, so they never pollinate another test's crops. Tests that need room run on the 25 by 25 dog yard in
 * a batch of their own.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BeeQueenTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final String BATCH = "bee_queens";
    private static final BlockPos HIVE = new BlockPos(1, 1, 1);
    private static final BlockPos NEIGHBOUR = new BlockPos(3, 1, 3);
    private static final BlockPos FLOWER = new BlockPos(1, 1, 3);
    private static final int TRIES = 400;

    private BeeQueenTests() {
    }

    // ---- frames

    @GameTest(template = "empty")
    public static void framesGoInAnApiaryUpToThree(GameTestHelper helper) {
        helper.setBlock(HIVE, Bees.APIARY.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack frames = new ItemStack(BeeQueens.HIVE_FRAME.get(), 5);
        for (int i = 0; i < 4; i++) {
            use(helper, HIVE, player, frames);
        }
        ApiaryColony colony = BeeQueens.colony(hive(helper, HIVE));
        helper.assertTrue(colony.frames() == BeeQueens.MAX_FRAMES, "three frames should fit, got " + colony.frames());
        helper.assertTrue(frames.getCount() == 2, "the fourth frame should stay in hand, " + frames.getCount() + " left");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void filledFramesGoInTheNearestFarmersLedger(GameTestHelper helper) {
        if (!FarmLedger.enabled() || Config.FARM_LEDGER_RANGE.get() < 4) {
            helper.succeed();
            return;
        }
        helper.setBlock(HIVE, Bees.APIARY.get());
        BeehiveBlockEntity hive = hive(helper, HIVE);
        BeeQueens.addFrame(hive);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(HIVE);
        FakePlayer farmer = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "apiary-farmer"));
        Vec3 at = helper.absoluteVec(new Vec3(3.5, 1.0, 3.5));
        farmer.moveTo(at.x, at.y, at.z);
        FarmLedger.of(farmer).clear();
        level.players().add(farmer);
        try {
            for (int i = 0; i < BeeQueens.FRAME_TRIPS; i++) {
                BeeQueens.deliver(level, pos, hive, level.getRandom());
            }
        } finally {
            level.players().remove(farmer); // out again before anything's checked, so it's never left there
        }
        ApiaryColony colony = BeeQueens.colony(hive);
        LedgerData ledger = FarmLedger.of(farmer);
        helper.assertValueEqual(ledger.total(Kind.GOODS, BuiltInRegistries.ITEM.getKey(BeeQueens.HONEY_FRAME.get())), 1L,
                "the filled frame should go in the nearest farmer's Farm Ledger");
        helper.assertValueEqual(ledger.total(Kind.GOODS, BuiltInRegistries.ITEM.getKey(BeeQueens.ROYAL_JELLY.get())), (long) colony.jelly(),
                "and any Royal Jelly in it");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nectarTripsFillTheFramesOneAtATime(GameTestHelper helper) {
        helper.setBlock(HIVE, Bees.APIARY.get());
        BeehiveBlockEntity hive = hive(helper, HIVE);
        BeeQueens.addFrame(hive);
        BeeQueens.addFrame(hive);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(HIVE);
        for (int i = 0; i < BeeQueens.FRAME_TRIPS - 1; i++) {
            BeeQueens.deliver(level, pos, hive, level.getRandom());
        }
        ApiaryColony colony = BeeQueens.colony(hive);
        helper.assertTrue(colony.filledFrames() == 0 && colony.comb() == BeeQueens.FRAME_TRIPS - 1, "four trips shouldn't fill a frame yet");
        BeeQueens.deliver(level, pos, hive, level.getRandom());
        helper.assertTrue(colony.filledFrames() == 1 && colony.comb() == 0, "the fifth trip should fill the first frame");
        for (int i = 0; i < BeeQueens.FRAME_TRIPS * 2; i++) {
            BeeQueens.deliver(level, pos, hive, level.getRandom());
        }
        helper.assertTrue(colony.filledFrames() == 2 && colony.comb() == 0, "trips with every frame full should change nothing, got "
                + colony.filledFrames() + " full, comb " + colony.comb());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aBeeComingHomeWithNectarFillsTheFrames(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        if (level.isNight() || level.isRaining()) {
            helper.succeed(); // bees only come out by day in fine weather
            return;
        }
        helper.setBlock(HIVE, Bees.APIARY.get());
        BeehiveBlockEntity hive = hive(helper, HIVE);
        BeeQueens.addFrame(hive);
        // A bee that has been inside long enough to come out, having dropped off her nectar.
        Bee bee = EntityType.BEE.create(level);
        CompoundTag tag = new CompoundTag();
        bee.save(tag);
        tag.putBoolean("HasNectar", true);
        bee.discard();
        hive.storeBee(new BeehiveBlockEntity.Occupant(CustomData.of(tag), 0, 0));
        BlockPos pos = helper.absolutePos(HIVE);
        BlockState state = helper.getBlockState(HIVE);
        for (int i = 0; i < 3 && hive.getOccupantCount() > 0; i++) {
            ApiaryBlock.serverTick(level, pos, state, hive);
        }
        int comb = BeeQueens.colony(hive).comb();
        int honey = helper.getBlockState(HIVE).getValue(BeehiveBlock.HONEY_LEVEL);
        List<Bee> out = level.getEntitiesOfClass(Bee.class, new AABB(pos).inflate(3));
        out.forEach(Bee::discard);
        helper.setBlock(HIVE, Blocks.AIR);

        helper.assertTrue(honey >= 1, "vanilla adds the honey for the trip, got " + honey);
        helper.assertTrue(comb >= 1, "the trip should put comb in the frame as well, got " + comb);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fullFramesSometimesHaveRoyalJelly(GameTestHelper helper) {
        RandomSource random = helper.getLevel().getRandom();
        helper.setBlock(HIVE, Bees.APIARY.get());
        BeehiveBlockEntity hive = hive(helper, HIVE);
        BeeQueens.addFrame(hive);
        BeeQueens.addFrame(hive);
        ApiaryColony colony = BeeQueens.colony(hive);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(HIVE);
        // Fill both frames: royalJellyChance decides whether each has jelly on it.
        for (int i = 0; i < BeeQueens.FRAME_TRIPS * 2; i++) {
            BeeQueens.deliver(level, pos, hive, random);
        }
        double chance = Config.ROYAL_JELLY_CHANCE.get();
        helper.assertTrue(colony.filledFrames() == 2, "both frames should be full");
        helper.assertTrue(colony.jelly() >= 0 && colony.jelly() <= 2, "at most one jelly per frame, got " + colony.jelly());
        if (chance >= 1.0) {
            helper.assertTrue(colony.jelly() == 2, "with a chance of 1 every full frame has jelly");
        } else if (chance <= 0.0) {
            helper.assertTrue(colony.jelly() == 0, "with a chance of 0 no frame has jelly");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void honeyFramesCraftIntoHoneyAndGiveTheFrameBack(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        NonNullList<ItemStack> grid = NonNullList.withSize(9, ItemStack.EMPTY);
        grid.set(0, new ItemStack(BeeQueens.HONEY_FRAME.get()));
        grid.set(1, new ItemStack(Items.GLASS_BOTTLE));
        grid.set(2, new ItemStack(Items.GLASS_BOTTLE));
        CraftingInput input = CraftingInput.of(3, 3, grid);
        RecipeHolder<CraftingRecipe> recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).orElse(null);
        helper.assertTrue(recipe != null, "a Honey Frame and two bottles should craft");
        ItemStack honey = recipe.value().assemble(input, level.registryAccess());
        helper.assertTrue(honey.is(Items.HONEY_BOTTLE) && honey.getCount() == 2, "should make two honey bottles, got " + honey);
        helper.assertTrue(recipe.value().getRemainingItems(input).stream().anyMatch(stack -> stack.is(BeeQueens.HIVE_FRAME.get())),
                "the empty frame should come back");

        NonNullList<ItemStack> alone = NonNullList.withSize(9, ItemStack.EMPTY);
        alone.set(4, new ItemStack(BeeQueens.HONEY_FRAME.get()));
        CraftingInput frameOnly = CraftingInput.of(3, 3, alone);
        ItemStack comb = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, frameOnly, level)
                .map(found -> found.value().assemble(frameOnly, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(comb.is(Items.HONEYCOMB) && comb.getCount() == 3, "a Honey Frame alone should give three honeycomb, got " + comb);
        helper.succeed();
    }

    // ---- queens

    @GameTest(template = "empty")
    public static void royalJellyTurnsABeeIntoAQueen(GameTestHelper helper) {
        Bee bee = helper.spawn(EntityType.BEE, NEIGHBOUR);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack jelly = new ItemStack(BeeQueens.ROYAL_JELLY.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, jelly);
        InteractionResult result = jelly.interactLivingEntity(player, bee, InteractionHand.MAIN_HAND);
        ItemStack queen = find(player, BeeQueens.BEE_QUEEN.get().getDefaultInstance());
        boolean gone = bee.isRemoved();
        bee.discard();

        helper.assertTrue(result.consumesAction() && gone, "the bee should grow into a queen");
        helper.assertTrue(jelly.getCount() == 1, "it should use one Royal Jelly");
        helper.assertFalse(queen.isEmpty(), "the player should get a Bee Queen");
        QueenGenes genes = BeeQueens.genes(queen);
        helper.assertTrue(genes.pollination() <= QueenGenes.WILD_MAX && genes.honey() <= QueenGenes.WILD_MAX && genes.generation() == 1,
                "a queen raised from a wild bee should have wild traits, got " + genes);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aQueenMovesInAndShowsOnTheFront(GameTestHelper helper) {
        helper.setBlock(HIVE, Bees.APIARY.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        QueenGenes first = new QueenGenes(3, 1, 1);
        QueenGenes second = new QueenGenes(5, 7, 4);
        ItemStack queen = BeeQueens.queenItem(first);
        player.setItemInHand(InteractionHand.MAIN_HAND, queen);
        use(helper, HIVE, player, queen);
        helper.assertTrue(helper.getBlockState(HIVE).getValue(ApiaryBlock.QUEEN), "the Apiary's front should show a queen lives there");
        helper.assertTrue(first.equals(BeeQueens.colony(hive(helper, HIVE)).queen()), "she should be the Apiary's queen");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the queen should leave the player's hand");

        ItemStack better = BeeQueens.queenItem(second);
        player.setItemInHand(InteractionHand.MAIN_HAND, better);
        use(helper, HIVE, player, better);
        helper.assertTrue(second.equals(BeeQueens.colony(hive(helper, HIVE)).queen()), "the new queen should take over");
        helper.assertTrue(first.equals(BeeQueens.genes(player.getMainHandItem())), "the old queen should come back to the player");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void raisingAYoungQueenNeedsAQueenAndWorkers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(HIVE, Bees.APIARY.get());
        BeehiveBlockEntity hive = hive(helper, HIVE);
        BlockPos pos = helper.absolutePos(HIVE);
        BeeQueens.Rearing noQueen = BeeQueens.startRearing(level, pos, hive);
        BeeQueens.setQueen(hive, new QueenGenes(2, 2, 1));
        BeeQueens.Rearing noBees = BeeQueens.startRearing(level, pos, hive);
        hive.storeBee(BeehiveBlockEntity.Occupant.create(0));
        BeeQueens.Rearing started = BeeQueens.startRearing(level, pos, hive);
        BeeQueens.Rearing again = BeeQueens.startRearing(level, pos, hive);
        helper.setBlock(HIVE, Blocks.AIR);

        helper.assertTrue(noQueen == BeeQueens.Rearing.NO_QUEEN, "without a queen there's no one to raise a young one for, got " + noQueen);
        helper.assertTrue(noBees == BeeQueens.Rearing.NO_BEES, "without worker bees nobody raises her, got " + noBees);
        helper.assertTrue(started == BeeQueens.Rearing.STARTED, "with a queen and bees, the jelly starts a young queen, got " + started);
        helper.assertTrue(again == BeeQueens.Rearing.ALREADY_REARING, "one young queen at a time, got " + again);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aYoungQueenTakesAfterHerMotherAndTheNeighboursDrones(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        QueenGenes mother = new QueenGenes(6, 2, 3);
        QueenGenes father = new QueenGenes(2, 8, 5);
        helper.setBlock(HIVE, Bees.APIARY.get());
        helper.setBlock(NEIGHBOUR, Bees.APIARY.get());
        BeehiveBlockEntity hive = hive(helper, HIVE);
        BeehiveBlockEntity neighbour = hive(helper, NEIGHBOUR);
        BeeQueens.setQueen(hive, mother);
        BeeQueens.setQueen(neighbour, father);
        hive.storeBee(BeehiveBlockEntity.Occupant.create(0));
        neighbour.storeBee(BeehiveBlockEntity.Occupant.create(0));
        BlockPos pos = helper.absolutePos(HIVE);

        QueenGenes drones = BeeQueens.droneFather(level, pos);
        BeeQueens.Rearing rearing = BeeQueens.startRearing(level, pos, hive);
        BeeQueens.raise(level, pos, hive, BeeQueens.rearingTime() - 1);
        boolean notYet = BeeQueens.colony(hive).raised() == null;
        BeeQueens.raise(level, pos, hive, 1);
        QueenGenes young = BeeQueens.colony(hive).raised();
        ItemStack taken = BeeQueens.takeOne(hive);
        helper.setBlock(HIVE, Blocks.AIR);
        helper.setBlock(NEIGHBOUR, Blocks.AIR);

        helper.assertTrue(father.equals(drones), "the drones should come from the neighbouring Apiary's queen, got " + drones);
        helper.assertTrue(rearing == BeeQueens.Rearing.STARTED, "the bees should start raising a young queen, got " + rearing);
        helper.assertTrue(notYet, "she shouldn't be ready before queenRearingTime");
        helper.assertTrue(young != null, "she should be ready after queenRearingTime");
        helper.assertTrue(within(young.pollination(), mother.pollination(), father.pollination())
                && within(young.honey(), mother.honey(), father.honey()), "she should take after her parents, got " + young);
        helper.assertTrue(young.generation() == 6, "she's one generation on from the younger-line parent, got " + young.generation());
        helper.assertTrue(young.equals(BeeQueens.genes(taken)), "sneaking with an empty hand takes her out first");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void youngQueensTakeEachTraitFromAParentOrBetterIt(GameTestHelper helper) {
        RandomSource random = RandomSource.create(42L);
        QueenGenes mother = new QueenGenes(4, 9, 1);
        QueenGenes father = new QueenGenes(7, 3, 2);
        boolean sawMother = false;
        boolean sawFather = false;
        for (int i = 0; i < 200; i++) {
            QueenGenes plain = QueenGenes.breed(mother, father, random, 0.0);
            helper.assertTrue((plain.pollination() == 4 || plain.pollination() == 7) && (plain.honey() == 9 || plain.honey() == 3),
                    "without improving, each trait comes from a parent, got " + plain);
            sawMother |= plain.pollination() == 4;
            sawFather |= plain.pollination() == 7;
        }
        helper.assertTrue(sawMother && sawFather, "both parents should pass traits on");
        QueenGenes better = QueenGenes.breed(mother, father, random, 1.0);
        helper.assertTrue(better.pollination() == 8 && better.honey() == 10, "an improved trait is one better than the better parent, got " + better);
        QueenGenes best = QueenGenes.breed(new QueenGenes(10, 10, 9), new QueenGenes(10, 10, 9), random, 1.0);
        helper.assertTrue(best.pollination() == QueenGenes.MAX && best.honey() == QueenGenes.MAX && best.isPerfect(), "traits stop at 10");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aHoneyQueenMakesTripsCountTwice(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(HIVE, Bees.APIARY.get());
        BeehiveBlockEntity hive = hive(helper, HIVE);
        BlockPos pos = helper.absolutePos(HIVE);
        BeeQueens.addFrame(hive);
        BeeQueens.setQueen(hive, new QueenGenes(1, QueenGenes.MAX, 1));
        int trips = BeeQueens.deliver(level, pos, hive, level.getRandom());
        int honey = helper.getBlockState(HIVE).getValue(BeehiveBlock.HONEY_LEVEL);
        int comb = BeeQueens.colony(hive).comb();

        helper.assertTrue(trips == 2, "with 10 in honey every trip counts twice, got " + trips);
        helper.assertTrue(honey == 1, "the extra trip adds a level of honey, got " + honey);
        helper.assertTrue(comb == 2, "and fills the frame twice as fast, got " + comb);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aQueenDrawsWildBeesUntilHerHiveIsFull(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(FLOWER, Blocks.DANDELION);
        helper.setBlock(HIVE, Bees.APIARY.get());
        BeehiveBlockEntity hive = hive(helper, HIVE);
        BlockPos pos = helper.absolutePos(HIVE);
        BeeQueens.setQueen(hive, new QueenGenes(2, 2, 1));
        for (int i = 0; i < 5; i++) {
            ApiaryBlock.tryAttractBee(level, pos, hive, 1.0);
        }
        int bees = hive.getOccupantCount();
        helper.setBlock(HIVE, Blocks.AIR);
        helper.assertTrue(bees == BeehiveBlockEntity.MAX_OCCUPANTS, "a queen should draw bees until her hive is full, got " + bees);
        helper.succeed();
    }

    // ---- taking things out

    @GameTest(template = "empty")
    public static void sneakingTakesThingsOutOneKindAtATime(GameTestHelper helper) {
        helper.setBlock(HIVE, Bees.APIARY.get());
        BeehiveBlockEntity hive = hive(helper, HIVE);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(HIVE);
        QueenGenes queen = new QueenGenes(4, 4, 2);
        BeeQueens.addFrame(hive);
        BeeQueens.addFrame(hive);
        for (int i = 0; i < BeeQueens.FRAME_TRIPS; i++) {
            BeeQueens.deliver(level, pos, hive, level.getRandom());
        }
        BeeQueens.setQueen(hive, queen);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        ApiaryColony colony = BeeQueens.colony(hive);
        int jelly = colony.jelly();
        ItemStack first = BeeQueens.takeOne(hive);
        ItemStack second = jelly > 0 ? BeeQueens.takeOne(hive) : first;
        ItemStack frames = BeeQueens.takeOne(hive);
        ItemStack last = BeeQueens.takeOne(hive);
        ItemStack nothing = BeeQueens.takeOne(hive);

        if (jelly > 0) {
            helper.assertTrue(first.is(BeeQueens.ROYAL_JELLY.get()), "Royal Jelly comes out before frames, got " + first);
            helper.assertTrue(second.is(BeeQueens.HONEY_FRAME.get()), "then the Honey Frames, got " + second);
        } else {
            helper.assertTrue(first.is(BeeQueens.HONEY_FRAME.get()), "Honey Frames come out first, got " + first);
        }
        helper.assertTrue(frames.is(BeeQueens.HIVE_FRAME.get()) && frames.getCount() == 1, "then the empty frame, got " + frames);
        helper.assertTrue(last.is(BeeQueens.BEE_QUEEN.get()) && queen.equals(BeeQueens.genes(last)), "the queen comes out last, got " + last);
        helper.assertTrue(nothing.isEmpty(), "and then there's nothing left");
        helper.assertFalse(helper.getBlockState(HIVE).getValue(ApiaryBlock.QUEEN), "the crown goes with her");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hoppersTakeHoneyFramesAndPutEmptyOnesIn(GameTestHelper helper) {
        helper.setBlock(HIVE, Bees.APIARY.get());
        BeehiveBlockEntity hive = hive(helper, HIVE);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(HIVE);
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.DOWN);
        helper.assertTrue(handler != null, "an Apiary should have an item handler for hoppers");
        ItemStack left = ItemStack.EMPTY;
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            left = handler.insertItem(slot, new ItemStack(BeeQueens.HIVE_FRAME.get(), 5), false);
            if (left.getCount() < 5) {
                break;
            }
        }
        helper.assertTrue(left.getCount() == 2 && BeeQueens.colony(hive).frames() == 3, "hoppers should fill it with three frames");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.DIRT), false).getCount() == 1, "nothing else goes in");
        for (int i = 0; i < BeeQueens.FRAME_TRIPS; i++) {
            BeeQueens.deliver(level, pos, hive, level.getRandom());
        }
        ItemStack out = ItemStack.EMPTY;
        for (int slot = 0; slot < handler.getSlots() && out.isEmpty(); slot++) {
            ItemStack peek = handler.getStackInSlot(slot);
            if (peek.is(BeeQueens.HONEY_FRAME.get())) {
                out = handler.extractItem(slot, 64, false);
            }
        }
        boolean emptyFramesStay = true;
        for (int slot = 0; slot < handler.getSlots(); slot++) {
            if (handler.getStackInSlot(slot).is(BeeQueens.HIVE_FRAME.get()) && !handler.extractItem(slot, 64, true).isEmpty()) {
                emptyFramesStay = false;
            }
        }
        helper.assertTrue(out.is(BeeQueens.HONEY_FRAME.get()) && out.getCount() == 1, "hoppers should take the Honey Frame out, got " + out);
        helper.assertTrue(BeeQueens.colony(hive).frames() == 2, "two empty frames should be left in");
        helper.assertTrue(emptyFramesStay, "hoppers shouldn't take empty frames out");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aBrokenApiarySpillsItsFramesQueenAndJelly(GameTestHelper helper) {
        helper.setBlock(HIVE, Bees.APIARY.get());
        BeehiveBlockEntity hive = hive(helper, HIVE);
        BeeQueens.setQueen(hive, new QueenGenes(3, 3, 1));
        BeeQueens.addFrame(hive);
        BeeQueens.addFrame(hive);
        helper.setBlock(HIVE, Blocks.AIR);
        helper.assertItemEntityCountIs(BeeQueens.BEE_QUEEN.get(), HIVE, 2.0, 1);
        helper.assertItemEntityCountIs(BeeQueens.HIVE_FRAME.get(), HIVE, 2.0, 2);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(HIVE)).inflate(3)).forEach(ItemEntity::discard);
        helper.succeed();
    }

    // ---- pollination

    @GameTest(template = YARD, batch = BATCH)
    public static void aQueensColonyPollinatesFurtherAndMoreOften(GameTestHelper helper) {
        double chance = Config.POLLINATION_GROWTH_CHANCE.get();
        int radius = Config.POLLINATION_RADIUS.get();
        if (chance <= 0) {
            helper.succeed();
            return;
        }
        BlockPos crop = new BlockPos(12, 1, 12);
        helper.setBlock(crop.below(), Blocks.FARMLAND);
        helper.setBlock(crop, ((CropBlock) Blocks.WHEAT).getStateForAge(0));

        // Just out of a plain hive's reach, and within a 10-pollination queen's.
        BlockPos far = crop.west(radius + 3);
        helper.setBlock(far, Bees.APIARY.get());
        hive(helper, far).storeBee(BeehiveBlockEntity.Occupant.create(0));
        int plainFar = growRolls(helper, crop);
        BeeQueens.setQueen(hive(helper, far), new QueenGenes(QueenGenes.MAX, 1, 1));
        int queenFar = growRolls(helper, crop);
        helper.setBlock(far, Blocks.AIR);

        // Close by: the queen's colony makes the crop grow more often than plain bees do.
        BlockPos near = crop.north(3);
        helper.setBlock(near, Bees.APIARY.get());
        hive(helper, near).storeBee(BeehiveBlockEntity.Occupant.create(0));
        int plainNear = growRolls(helper, crop);
        BeeQueens.setQueen(hive(helper, near), new QueenGenes(QueenGenes.MAX, 1, 1));
        int queenNear = growRolls(helper, crop);
        helper.setBlock(near, Blocks.AIR);

        helper.assertTrue(plainFar == 0, "a plain hive " + (radius + 3) + " blocks off is out of reach, got " + plainFar);
        helper.assertTrue(queenFar > 0, "a queen with 10 in pollination reaches further, got " + queenFar);
        helper.assertTrue(plainNear > 0, "plain bees close by pollinate, got " + plainNear);
        if (chance < 0.4) {
            helper.assertTrue(queenNear > plainNear + TRIES / 10, "a queen's colony should pollinate far more often: "
                    + queenNear + " vs " + plainNear + " of " + TRIES);
        }
        helper.succeed();
    }

    // ---- helpers

    private static int growRolls(GameTestHelper helper, BlockPos crop) {
        BlockPos pos = helper.absolutePos(crop);
        BlockState state = helper.getLevel().getBlockState(pos);
        int grew = 0;
        for (int i = 0; i < TRIES; i++) {
            if (CommonHooks.canCropGrow(helper.getLevel(), pos, state, false)) {
                grew++;
            }
        }
        return grew;
    }

    private static boolean within(int value, int a, int b) {
        return value >= Math.min(a, b) && value <= Math.max(a, b) + 1;
    }

    private static BeehiveBlockEntity hive(GameTestHelper helper, BlockPos pos) {
        return (BeehiveBlockEntity) helper.getBlockEntity(pos);
    }

    private static void use(GameTestHelper helper, BlockPos at, Player player, ItemStack stack) {
        BlockPos pos = helper.absolutePos(at);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
        helper.getBlockState(at).useItemOn(stack, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
    }

    private static ItemStack find(Player player, ItemStack kind) {
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(kind.getItem())) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }
}
