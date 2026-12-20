package io.github.reiko45.reikosfarming.gametest;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.ledger.LedgerData;
import io.github.reiko45.reikosfarming.ledger.LedgerData.Kind;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the Farm Ledger: what goes in it, whose it goes in, and how it keeps its days.
 *
 * <p>What happens by itself goes in the ledger of the nearest player in the level. Test players aren't in the level, so
 * those tests stand a fake player in its list of players for a few ticks, and take it out again before they check
 * anything, so it's never left there. (Anything nearby in other tests may go in its ledger too: they only check at least
 * what they did themselves went in.)
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FarmLedgerTests {
    private static final BlockPos CROP = new BlockPos(1, 1, 1);
    private static final ResourceLocation WHEAT = id(Items.WHEAT);

    private FarmLedgerTests() {
    }

    // ---- crops

    @GameTest(template = "empty")
    public static void rightClickHarvestsGoInThePlayersLedger(GameTestHelper helper) {
        if (ledgerIsOff(helper)) {
            return;
        }
        CropBlock wheat = (CropBlock) Blocks.WHEAT;
        helper.setBlock(CROP.below(), Blocks.FARMLAND);
        helper.setBlock(CROP, wheat.getStateForAge(wheat.getMaxAge()));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(CROP);

        helper.assertTrue(RightClickHarvest.harvest(helper.getLevel(), pos, helper.getBlockState(CROP), player, ItemStack.EMPTY),
                "the ripe wheat should be harvested");
        LedgerData ledger = FarmLedger.of(player);
        long dropped = droppedCount(helper, Items.WHEAT);
        helper.assertTrue(dropped > 0, "wheat should have come off");
        helper.assertValueEqual(ledger.total(Kind.CROPS, WHEAT), dropped, "wheat harvested in the ledger");
        helper.assertValueEqual(ledger.total(Kind.CROPS, id(Items.WHEAT_SEEDS)), 0L, "seeds don't count as a harvest");
        long today = FarmLedger.today(helper.getLevel());
        helper.assertValueEqual((long) ledger.onDay(today, Kind.CROPS, WHEAT), dropped, "and written down for today");
        helper.assertValueEqual(ledger.firstDay(), today, "the ledger begins today");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void breakingRipeCropsByHandCountsButYoungOnesDont(GameTestHelper helper) {
        if (ledgerIsOff(helper)) {
            return;
        }
        CropBlock carrots = (CropBlock) Blocks.CARROTS;
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.setBlock(CROP.below(), Blocks.FARMLAND);
        helper.setBlock(CROP, carrots.getStateForAge(2));
        helper.getLevel().destroyBlock(helper.absolutePos(CROP), true, player);
        helper.assertValueEqual(FarmLedger.of(player).total(Kind.CROPS), 0L, "a young crop broken isn't a harvest");
        discardDrops(helper);

        helper.setBlock(CROP, carrots.getStateForAge(carrots.getMaxAge()));
        helper.getLevel().destroyBlock(helper.absolutePos(CROP), true, player);
        long dropped = droppedCount(helper, Items.CARROT);
        helper.assertTrue(dropped > 0, "carrots should have come off");
        helper.assertValueEqual(FarmLedger.of(player).total(Kind.CROPS, id(Items.CARROT)), dropped, "broken ripe, it's a harvest");

        // A melon has no age: broken, its slices are a harvest too (it's in reikosfarming:ledger_crops).
        discardDrops(helper);
        helper.setBlock(CROP, Blocks.MELON);
        helper.getLevel().destroyBlock(helper.absolutePos(CROP), true, player);
        long slices = droppedCount(helper, Items.MELON_SLICE);
        helper.assertTrue(slices > 0 && FarmLedger.of(player).total(Kind.CROPS, id(Items.MELON_SLICE)) == slices,
                "melon slices should be written down");

        // Cocoa only once it's grown.
        discardDrops(helper);
        helper.setBlock(CROP.north(), Blocks.JUNGLE_LOG);
        helper.setBlock(CROP, Blocks.COCOA.defaultBlockState().setValue(CocoaBlock.AGE, 0));
        helper.getLevel().destroyBlock(helper.absolutePos(CROP), true, player);
        helper.assertValueEqual(FarmLedger.of(player).total(Kind.CROPS, id(Items.COCOA_BEANS)), 0L, "unripe cocoa isn't a harvest");
        discardDrops(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void silverAndGoldCropsAreCountedApart(GameTestHelper helper) {
        if (ledgerIsOff(helper)) {
            return;
        }
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(CROP);
        FarmLedger.recordHarvest(level, pos, player, new ItemStack(Items.WHEAT, 5));
        FarmLedger.recordHarvest(level, pos, player, CropQuality.withQuality(new ItemStack(Items.WHEAT, 2), Quality.SILVER));
        FarmLedger.recordHarvest(level, pos, player, CropQuality.withQuality(new ItemStack(Items.WHEAT, 3), Quality.GOLD));
        FarmLedger.recordHarvest(level, pos, player, new ItemStack(Items.BEETROOT_SEEDS, 4));
        LedgerData ledger = FarmLedger.of(player);
        helper.assertValueEqual(ledger.total(Kind.CROPS, WHEAT), 10L, "all the wheat");
        helper.assertValueEqual(ledger.silver(WHEAT), 2L, "silver wheat");
        helper.assertValueEqual(ledger.gold(WHEAT), 3L, "gold wheat");
        helper.assertValueEqual(ledger.total(Kind.CROPS), 10L, "seeds aren't written down");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aMachinesHarvestGoesToNoOneWithNoFarmerNear(GameTestHelper helper) {
        // No player is in the test level: an Auto-Harvester's crops (no player) go in no one's ledger, and nothing breaks.
        helper.assertTrue(FarmLedger.creditFor(helper.getLevel(), helper.absoluteVec(Vec3.ZERO), null) == null,
                "there's no farmer here to credit");
        FakePlayer machine = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "ledger-machine"));
        helper.assertTrue(FarmLedger.creditFor(helper.getLevel(), helper.absoluteVec(Vec3.ZERO), machine) == null,
                "a fake player (another mod's machine) is no one, not a farmer");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(FarmLedger.creditFor(helper.getLevel(), helper.absoluteVec(Vec3.ZERO), player) == player,
                "a player who does it themselves gets it");
        helper.succeed();
    }

    // ---- animals

    @GameTest(template = "empty")
    public static void milkingCowsAndGoatsGoesInTheLedger(GameTestHelper helper) {
        if (ledgerIsOff(helper)) {
            return;
        }
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        Cow cow = helper.spawn(EntityType.COW, CROP);
        player.interactOn(cow, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().is(Items.MILK_BUCKET), "the cow should have been milked");
        helper.assertValueEqual(FarmLedger.of(player).total(Kind.GOODS, id(Items.MILK_BUCKET)), 1L, "one bucket of milk, written down once");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        Goat goat = helper.spawn(EntityType.GOAT, CROP.east());
        player.interactOn(goat, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().is(Dairy.GOAT_MILK_BUCKET.get()), "the goat should have been milked");
        helper.assertValueEqual(FarmLedger.of(player).total(Kind.GOODS, id(Dairy.GOAT_MILK_BUCKET.get())), 1L, "and its milk");
        cow.discard();
        goat.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void eggsWoolAndBabiesGoToTheNearestFarmer(GameTestHelper helper) {
        if (ledgerIsOff(helper) || Config.FARM_LEDGER_RANGE.get() < 4) {
            helper.succeed();
            return;
        }
        ServerLevel level = helper.getLevel();
        FakePlayer farmer = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "ledger-farmer"));
        Vec3 at = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        farmer.moveTo(at.x, at.y, at.z);
        FarmLedger.of(farmer).clear();
        level.players().add(farmer);

        Chicken hen = helper.spawn(EntityType.CHICKEN, CROP);
        hen.setNoAi(true);
        hen.eggTime = 1;
        Sheep sheep = helper.spawn(EntityType.SHEEP, CROP.east());
        sheep.setNoAi(true);
        sheep.setColor(DyeColor.WHITE);
        sheep.shear(SoundSource.PLAYERS);
        Cow mother = helper.spawn(EntityType.COW, CROP.south());
        Cow father = helper.spawn(EntityType.COW, CROP.south().east());
        // Of a breed, so the calf is a cow: two plain cows now and then have a mini calf instead.
        Breeds.setBreed(mother, AnimalBreed.JERSEY);
        Breeds.setBreed(father, AnimalBreed.JERSEY);
        mother.spawnChildFromBreeding(level, father);

        helper.runAfterDelay(5, () -> {
            level.players().remove(farmer); // out again before anything's checked, so it's never left there
            LedgerData ledger = FarmLedger.of(farmer);
            AABB area = helper.getBounds().inflate(2);
            level.getEntitiesOfClass(net.minecraft.world.entity.animal.Animal.class, area).forEach(net.minecraft.world.entity.Entity::discard);
            level.getEntitiesOfClass(ItemEntity.class, area).forEach(ItemEntity::discard);
            helper.assertTrue(ledger.total(Kind.GOODS, id(Items.EGG)) >= 1, "the hen's egg should be the farmer's");
            helper.assertTrue(ledger.total(Kind.GOODS, id(Items.WHITE_WOOL)) >= 1, "and the sheep's wool");
            helper.assertTrue(ledger.total(Kind.RAISED, BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.COW)) >= 1, "and the calf");
            helper.succeed();
        });
    }

    // ---- the book itself

    @GameTest(template = "empty")
    public static void ledgerKeepsItsTotalsButOnlyRecentDays(GameTestHelper helper) {
        LedgerData ledger = new LedgerData();
        for (long day = 0; day < 40; day++) {
            ledger.add(Kind.CROPS, WHEAT, 2, day, day % 10 == 0 ? Quality.GOLD : null, 28);
            ledger.add(Kind.GOODS, id(Items.EGG), 1, day, null, 28);
        }
        helper.assertValueEqual(ledger.days().size(), 28, "only the last 28 days kept day by day");
        helper.assertValueEqual(ledger.days().firstKey(), 12L, "the oldest kept is day 12");
        helper.assertValueEqual(ledger.total(Kind.CROPS, WHEAT), 80L, "but the total keeps everything");
        helper.assertValueEqual(ledger.gold(WHEAT), 8L, "gold too");
        helper.assertValueEqual(ledger.firstDay(), 0L, "and when it began");
        helper.assertValueEqual(ledger.dayTotal(39, Kind.GOODS), 1, "a day's count");

        LedgerData copy = LedgerData.fromTag(ledger.toTag());
        helper.assertValueEqual(copy.total(Kind.CROPS, WHEAT), 80L, "saved and loaded: totals");
        helper.assertValueEqual(copy.gold(WHEAT), 8L, "quality");
        helper.assertValueEqual(copy.days().keySet(), ledger.days().keySet(), "days");
        helper.assertValueEqual(copy.onDay(30, Kind.GOODS, id(Items.EGG)), 1, "day counts");
        helper.assertValueEqual(copy.firstDay(), 0L, "and the first day");
        helper.succeed();
    }

    // ---- helpers

    private static ResourceLocation id(Item item) {
        return BuiltInRegistries.ITEM.getKey(item);
    }

    /** With the ledger switched off in the config, nothing is written down: the test passes without checking. */
    private static boolean ledgerIsOff(GameTestHelper helper) {
        if (!FarmLedger.enabled()) {
            helper.succeed();
            return true;
        }
        return false;
    }

    private static long droppedCount(GameTestHelper helper, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1), drop -> drop.getItem().is(item))
                .stream().mapToLong(drop -> drop.getItem().getCount()).sum();
    }

    private static void discardDrops(GameTestHelper helper) {
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1)).forEach(ItemEntity::discard);
    }
}
