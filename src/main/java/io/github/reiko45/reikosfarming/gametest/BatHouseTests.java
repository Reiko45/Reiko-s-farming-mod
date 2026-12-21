package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bat.BatGuanoItem;
import io.github.reiko45.reikosfarming.bat.BatHouseBlock;
import io.github.reiko45.reikosfarming.bat.BatHouseBlockEntity;
import io.github.reiko45.reikosfarming.bat.BatHouses;
import io.github.reiko45.reikosfarming.bat.BrownBatEntity;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.fertilizer.FertilizedFarmlandBlock;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.Fertilizers;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.levelgen.SingleThreadedRandomSource;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for bat houses and brown bats: a bat moving in, eating the bugs off a crop and coming home with guano, roosting by day
 * and dropping out to hunt at night, a house hung too low, room for so many, wild bats moving in and pups being born, a lived-in
 * house's bats eating pests before they settle at night, a broken house letting its bats go, keeping it all through a save, and
 * Bat Guano fertilizing a 5x5. The bats in them have no will of their own: the tests do what bats do.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BatHouseTests {
    /** The house, up on a post (the post is behind it, to the south), over a pit dug down through the ground. */
    private static final BlockPos HOUSE = new BlockPos(2, 2, 2);
    private static final BlockPos BAT = new BlockPos(3, 1, 1);
    private static final BlockPos CROP = new BlockPos(0, 1, 0);
    /** Dice that never come up, for a morning without a pup. */
    private static final RandomSource NO_PUP = new SingleThreadedRandomSource(0L) {
        @Override
        public double nextDouble() {
            return 1.0;
        }
    };

    private BatHouseTests() {
    }

    // ---- moving in, hunting and coming home

    @GameTest(template = "empty")
    public static void aBatEatsTheBugsOffACropAndComesHomeWithGuano(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BatHouseBlockEntity house = placeHouse(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        long time = level.getDayTime();
        try {
            atTime(level, 6000L);
            assertKey(helper, BatHouseBlock.use(level, house, player), "block.reikosfarming.bat_house.empty", "an empty house says so");
            helper.setBlock(HOUSE.below(), Blocks.STONE);
            helper.assertFalse(house.isHungHigh(level), "with a block under it, the house is hung too low");
            assertKey(helper, BatHouseBlock.use(level, house, player), "block.reikosfarming.bat_house.too_low", "and says so");
            helper.setBlock(HOUSE.below(), Blocks.AIR);

            BrownBatEntity bat = helper.spawnWithNoFreeWill(BatHouses.ENTITY.get(), BAT);
            helper.assertTrue(house.takeIn(bat) && house.isHomeOf(bat) && helper.absolutePos(HOUSE).equals(bat.getHome()),
                    "the bat moves into the house");
            helper.assertTrue(bat.isPersistenceRequired(), "a bat with a house doesn't wander off for good");
            assertKey(helper, BatHouseBlock.use(level, house, player), "block.reikosfarming.bat_house.out", "with its bat out, it says so");

            // A crop with pests on it: the bat finds it and eats the bugs off.
            BlockPos at = plantCrop(helper);
            helper.assertTrue(CropDiseases.infect(level, at, Affliction.PESTS), "the wheat gets bugs (by day no bats are about)");
            helper.assertTrue(at.equals(bat.findPrey(level)), "the bat finds the buggy wheat");
            helper.assertTrue(bat.eatBugs(level, at), "and eats the bugs");
            helper.assertTrue(CropDiseases.getAffliction(level, at) == null, "the wheat is clean");
            helper.assertTrue(bat.findPrey(level) == null, "with no more bugs, there's nothing to go for");
            helper.assertTrue(bat.pestsEatenTonight() == 1 && house.pestsEaten() == 1, "the bat and its house count the meal");

            // Home after a short flight: no night's guano, but one for the bugs.
            helper.assertTrue(house.admit(bat) && bat.isRemoved() && house.insideCount() == 1, "the bat goes in to roost");
            helper.assertBlockProperty(HOUSE, BatHouseBlock.BATS, true);
            helper.assertTrue(house.guanoCount() == 1, "it leaves a guano for the bugs it ate, " + house.guanoCount());
            assertKey(helper, BatHouseBlock.use(level, house, player), "block.reikosfarming.bat_house.guano", "right-clicking takes it");
            helper.assertTrue(player.getInventory().countItem(BatHouses.BAT_GUANO.get()) == 1 && house.guanoCount() == 0,
                    "the player has the guano");
            assertKey(helper, BatHouseBlock.use(level, house, player), "block.reikosfarming.bat_house.roosting", "then it says bats roost");

            // Out a whole night (a minute or more), eating nothing: one guano for the night.
            atTime(level, 18000L);
            house.tick(level, true);
            BrownBatEntity out = batsAround(helper).stream().filter(house::isHomeOf).findFirst().orElse(null);
            helper.assertTrue(out != null && out.pestsEatenTonight() == 0, "the bat comes out at night, its last night forgotten");
            CompoundTag saved = house.saveWithFullMetadata(level.registryAccess());
            for (Tag member : saved.getList("Members", Tag.TAG_COMPOUND)) {
                ((CompoundTag) member).putLong("Since", level.getGameTime() - BatHouseBlockEntity.NIGHT_OUT);
            }
            house.loadWithComponents(saved, level.registryAccess());
            helper.assertTrue(house.admit(out) && house.guanoCount() == 1, "home from a night's hunting it leaves a guano, "
                    + house.guanoCount());
            house.addGuano(100);
            helper.assertTrue(house.guanoCount() == BatHouseBlockEntity.MAX_GUANO, "the guano heaps up to " + BatHouseBlockEntity.MAX_GUANO);
            helper.assertTrue(house.getItemHandler().extractItem(0, 64, false).getCount() == BatHouseBlockEntity.MAX_GUANO
                    && house.guanoCount() == 0, "pipes can pull the guano out");
        } finally {
            atTime(level, time);
        }
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void byDayTheBatsRoostAndAtNightTheyDropOutToHunt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BatHouseBlockEntity house = placeHouse(helper);
        for (int i = 0; i < 2; i++) {
            BrownBatEntity bat = helper.spawnWithNoFreeWill(BatHouses.ENTITY.get(), BAT);
            house.admit(bat);
        }
        helper.assertTrue(house.colonySize() == 2 && house.insideCount() == 2, "two bats roost in the house");
        long time = level.getDayTime();
        try {
            atTime(level, 6000L);
            // A colony of two may have a pup by day (a quarter of the time), which would throw the count off: this morning's try
            // is used up first with dice that never come up. Pups have their own test.
            helper.assertFalse(house.morning(level, NO_PUP), "no pup this morning");
            house.tick(level, false);
            helper.assertTrue(house.insideCount() == 2, "by day they stay in");
            atTime(level, 18000L);
            helper.setBlock(HOUSE.below(), Blocks.OAK_PLANKS);
            house.tick(level, true);
            helper.assertTrue(house.insideCount() == 2, "with the way out under it blocked, none come out");
            helper.setBlock(HOUSE.below(), Blocks.AIR);
            house.tick(level, true);
            helper.assertTrue(house.insideCount() == 1, "at night one drops out");
            house.tick(level, true);
            helper.assertTrue(house.insideCount() == 1, "and the next a little after, not all at once");
            BrownBatEntity out = batsAround(helper).stream().findFirst().orElse(null);
            helper.assertTrue(out != null && house.isHomeOf(out) && helper.absolutePos(HOUSE).equals(out.getHome()),
                    "the bat that came out still lives in the house");
            helper.assertTrue(out.getY() < helper.absolutePos(HOUSE).getY(), "it drops out of the bottom");
            helper.assertTrue(out.isOut() && !out.isResting(), "and is out hunting, awake");
            helper.assertBlockProperty(HOUSE, BatHouseBlock.BATS, true);
        } finally {
            atTime(level, time);
        }
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aHouseHoldsSixBatsAndWildOnesMoveIn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BatHouseBlockEntity house = placeHouse(helper);
        BrownBatEntity wild = BatHouses.arrive(level, house, level.getRandom());
        helper.assertTrue(wild != null && house.isHomeOf(wild) && helper.absolutePos(HOUSE).equals(wild.getHome()),
                "a wild bat flutters in to live in the house");
        double distance = Math.sqrt(wild.distanceToSqr(helper.absolutePos(HOUSE).getCenter()));
        helper.assertTrue(distance >= 10.0, "from off in the dark, " + Math.round(distance) + " blocks away");
        helper.assertTrue(BatHouses.houseWithRoomNear(level, helper.absolutePos(BAT), 16).isPresent(), "the house has room for more");
        for (int i = 1; i < BatHouseBlockEntity.MAX_BATS; i++) {
            helper.assertTrue(house.takeIn(helper.spawnWithNoFreeWill(BatHouses.ENTITY.get(), BAT)), "bat " + (i + 1) + " moves in");
        }
        BrownBatEntity stranger = helper.spawnWithNoFreeWill(BatHouses.ENTITY.get(), BAT);
        helper.assertFalse(house.takeIn(stranger), "a house holds " + BatHouseBlockEntity.MAX_BATS + " bats");
        helper.assertTrue(BatHouses.arrive(level, house, level.getRandom()) == null, "and no more come to a full house");
        helper.assertFalse(BatHouses.houseWithRoomNear(level, helper.absolutePos(BAT), 16).isPresent(), "a full house has no room");

        // Dying leaves room.
        wild.kill();
        helper.assertTrue(house.hasRoom() && !house.isHomeOf(wild), "a bat that dies leaves room in its house");
        helper.assertTrue(house.takeIn(stranger), "so another can move in");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void batsRoostingTogetherRaisePups(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BatHouseBlockEntity house = placeHouse(helper);
        house.admit(helper.spawnWithNoFreeWill(BatHouses.ENTITY.get(), BAT));
        long time = level.getDayTime();
        try {
            atTime(level, 1000L);
            helper.assertFalse(house.morning(level, level.getRandom()), "a bat on its own has no pups");
            house.admit(helper.spawnWithNoFreeWill(BatHouses.ENTITY.get(), BAT));
            boolean born = false;
            for (int day = 1; day <= 60 && !born; day++) {
                atTime(level, day * 24000L + 1000L);
                born = house.morning(level, level.getRandom());
                helper.assertFalse(house.morning(level, level.getRandom()), "only one try a morning");
            }
            helper.assertTrue(born && house.colonySize() == 3 && house.insideCount() == 3, "two bats roosting together have a pup");
            helper.assertTrue(house.bearPup(level) != null && house.colonySize() == 4, "and more, while there's room");
        } finally {
            atTime(level, time);
        }
        cleanUp(helper);
    }

    // ---- keeping the bugs off the crops

    @GameTest(template = "empty")
    public static void aLivedInHousesBatsEatPestsBeforeTheySettleAtNight(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        if (!CropDiseases.enabled()) {
            helper.succeed(); // crop diseases are turned off in this world's config
            return;
        }
        BlockPos at = plantCrop(helper);
        double chance = Config.BAT_PEST_CHANCE.get();
        long time = level.getDayTime();
        try {
            Config.BAT_PEST_CHANCE.set(1.0);
            atTime(level, 18000L);
            BatHouseBlockEntity house = placeHouse(helper);
            helper.assertFalse(BatHouses.watchOver(level, at), "an empty house watches over nothing");
            helper.assertTrue(CropDiseases.infect(level, at, Affliction.PESTS), "pests settle with no bats about");

            house.takeIn(helper.spawnWithNoFreeWill(BatHouses.ENTITY.get(), BAT));
            helper.assertTrue(BatHouses.watchOver(level, at), "at night a lived-in house's bats watch over the crops round it");
            helper.assertFalse(CropDiseases.tick(level, at, level.getBlockState(at), level.random, 0.0), "the crop grows on");
            helper.assertTrue(CropDiseases.getAffliction(level, at) == null, "the bats ate the pests on it");
            helper.assertFalse(CropDiseases.infect(level, at, Affliction.PESTS), "and new pests don't settle");
            helper.assertTrue(CropDiseases.infect(level, at, Affliction.BLIGHT), "bats do nothing about blight");
            CropDiseases.forget(level, at);

            atTime(level, 6000L);
            helper.assertFalse(BatHouses.watchOver(level, at), "by day the bats sleep");
            helper.assertTrue(CropDiseases.infect(level, at, Affliction.PESTS), "and pests settle");
        } finally {
            Config.BAT_PEST_CHANCE.set(chance);
            atTime(level, time);
            CropDiseases.forget(level, at);
        }
        cleanUp(helper);
    }

    // ---- breaking, saving and the guano

    @GameTest(template = "empty")
    public static void breakingTheHouseLetsTheBatsGoAndDropsTheGuano(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BatHouseBlockEntity house = placeHouse(helper);
        for (int i = 0; i < 2; i++) {
            house.admit(helper.spawnWithNoFreeWill(BatHouses.ENTITY.get(), BAT));
        }
        house.addGuano(5);
        helper.setBlock(HOUSE, Blocks.AIR);
        List<BrownBatEntity> out = batsAround(helper);
        helper.assertTrue(out.size() == 2 && out.stream().allMatch(bat -> bat.getHome() == null), "both bats fly out, homeless now");
        int guano = level.getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(HOUSE)).inflate(2),
                item -> item.getItem().is(BatHouses.BAT_GUANO.get())).stream().mapToInt(item -> item.getItem().getCount()).sum();
        helper.assertTrue(guano == 5, "the guano drops out of the broken house, " + guano);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aBatHouseKeepsItsColonyThroughASave(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BatHouseBlockEntity house = placeHouse(helper);
        BrownBatEntity bat = helper.spawnWithNoFreeWill(BatHouses.ENTITY.get(), BAT);
        house.takeIn(bat);
        BrownBatEntity loaded = BatHouses.ENTITY.get().create(level);
        helper.assertTrue(loaded != null, "a bat can be made");
        loaded.load(bat.saveWithoutId(new CompoundTag()));
        helper.assertTrue(helper.absolutePos(HOUSE).equals(loaded.getHome()), "a bat remembers its house");
        loaded.discard();

        house.admit(bat);
        house.admit(helper.spawnWithNoFreeWill(BatHouses.ENTITY.get(), BAT));
        house.addGuano(3);
        house.recordMeal();
        CompoundTag saved = house.saveWithFullMetadata(level.registryAccess());
        ListTag inside = saved.getList("Inside", Tag.TAG_COMPOUND);
        helper.assertTrue(inside.size() == 2, "both roosting bats are saved");
        helper.setBlock(HOUSE, Blocks.AIR);
        batsAround(helper).forEach(BrownBatEntity::discard);
        level.getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2)).forEach(ItemEntity::discard);
        BatHouseBlockEntity fresh = placeHouse(helper);
        fresh.loadWithComponents(saved, level.registryAccess());
        helper.assertTrue(fresh.colonySize() == 2 && fresh.insideCount() == 2 && fresh.guanoCount() == 3 && fresh.pestsEaten() == 1,
                "the house keeps its bats, guano and count");
        long time = level.getDayTime();
        try {
            atTime(level, 18000L);
            fresh.tick(level, true);
            helper.assertTrue(fresh.insideCount() == 1, "and lets a bat out at night");
        } finally {
            atTime(level, time);
        }
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void batGuanoFertilizesTheFiveByFiveRoundIt(GameTestHelper helper) {
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND);
            }
        }
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BatHouses.BAT_GUANO.get(), 2));
        helper.useBlock(new BlockPos(2, 0, 2), player);
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                helper.assertBlockState(new BlockPos(x, 0, z), state -> state.is(Fertilizers.FERTILIZED_FARMLAND.get())
                        && state.getValue(FertilizedFarmlandBlock.FERTILIZER) == FertilizerType.YIELD,
                        () -> "guano works Yield fertilizer into the 5x5 round it");
            }
        }
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "using one");
        helper.assertTrue(BatHouses.BAT_GUANO.get().radius() == BatGuanoItem.RADIUS && BatGuanoItem.RADIUS == 2, "its reach is 2");
        helper.assertTrue(ComposterBlock.getValue(new ItemStack(BatHouses.BAT_GUANO.get())) > 0.0F, "and it composts");
        helper.succeed();
    }

    // --- Helpers

    private static void atTime(ServerLevel level, long time) {
        level.setDayTime(time);
        level.updateSkyBrightness();
    }

    /** A Bat House on a post, facing north, with two blocks of open air under it (the ground dug out). */
    private static BatHouseBlockEntity placeHouse(GameTestHelper helper) {
        for (int y = 0; y <= 2; y++) {
            helper.setBlock(HOUSE.south().atY(y), Blocks.OAK_PLANKS);
        }
        helper.setBlock(HOUSE.below(), Blocks.AIR);
        helper.setBlock(HOUSE.below(2), Blocks.AIR);
        helper.setBlock(HOUSE, BatHouses.BAT_HOUSE.get().defaultBlockState().setValue(BatHouseBlock.FACING, Direction.NORTH));
        return helper.getBlockEntity(HOUSE);
    }

    /** Ripe-ish wheat on farmland in the corner. Returns where it is. */
    private static BlockPos plantCrop(GameTestHelper helper) {
        helper.setBlock(CROP.below(), Blocks.FARMLAND);
        helper.setBlock(CROP, ((CropBlock) Blocks.WHEAT).getStateForAge(5));
        return helper.absolutePos(CROP);
    }

    private static List<BrownBatEntity> batsAround(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(BrownBatEntity.class, helper.getBounds().inflate(3));
    }

    private static void assertKey(GameTestHelper helper, Component note, String key, String message) {
        helper.assertTrue(note != null && note.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key),
                message + ", it says " + note);
    }

    private static void cleanUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AABB bounds = helper.getBounds().inflate(3);
        BlockPos house = helper.absolutePos(HOUSE);
        if (level.getBlockEntity(house) instanceof BatHouseBlockEntity entity) {
            entity.takeGuano();
            level.removeBlockEntity(house);
            level.setBlock(house, Blocks.AIR.defaultBlockState(), 2);
        }
        level.getEntitiesOfClass(BrownBatEntity.class, bounds).forEach(BrownBatEntity::discard);
        level.getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
