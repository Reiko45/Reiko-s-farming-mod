package io.github.reiko45.reikosfarming.gametest;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bees.Pollination;
import io.github.reiko45.reikosfarming.insect.BugNetItem;
import io.github.reiko45.reikosfarming.insect.GardenInsects;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.wildbee.MasonBeeEntity;
import io.github.reiko45.reikosfarming.wildbee.MasonBeeHouseBlock;
import io.github.reiko45.reikosfarming.wildbee.MasonBeeHouseBlockEntity;
import io.github.reiko45.reikosfarming.wildbee.WildBee;
import io.github.reiko45.reikosfarming.wildbee.WildBeePollination;
import io.github.reiko45.reikosfarming.wildbee.WildBees;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for mason bees: the Mason Bee House's tubes walled up with mud near flowers, sealed tubes ripening into cocoons, cocoons
 * hatching, mason bees growing orchard blossoms faster (but not under cover), spreading small flowers, their foragers, and the
 * recipes.
 *
 * <p>Like the other bees, mason bees pollinate round them, so every test sets up, checks and takes its house away again in one go,
 * in a batch of their own.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MasonBeeTests {
    private static final String BATCH = "mason_bees";
    private static final BlockPos HOUSE = new BlockPos(2, 1, 2);
    private static final BlockPos FLOWER = new BlockPos(0, 1, 0);
    private static final BlockPos MUD = new BlockPos(4, 1, 4);
    private static final BlockPos BUSH = new BlockPos(4, 1, 0);
    private static final int TRIES = 400;

    private MasonBeeTests() {
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void masonBeesWallUpTubesWithMudNearFlowers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int radius = Config.MASON_BEE_RADIUS.get();
        int nestTime = Config.MASON_BEE_NEST_TIME.get();
        helper.setBlock(HOUSE, WildBees.MASON_BEE_HOUSE.get());
        MasonBeeHouseBlockEntity house = house(helper);
        BlockPos pos = helper.absolutePos(HOUSE);
        try {
            // Only this test's own blocks count.
            Config.MASON_BEE_RADIUS.set(2);
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            ItemStack tubes = new ItemStack(WildBees.NESTING_TUBE.get(), 8);
            for (int i = 0; i < 8; i++) {
                use(helper, player, tubes);
            }
            helper.assertTrue(house.tubes() == MasonBeeHouseBlockEntity.MAX_TUBES && tubes.getCount() == 2, "six Nesting Tubes to a house");
            helper.assertBlockProperty(HOUSE, MasonBeeHouseBlock.TUBES, MasonBeeHouseBlockEntity.MAX_TUBES);
            ItemStack bees = new ItemStack(WildBees.MASON_BEE.get(), 2);
            use(helper, player, bees);
            use(helper, player, bees);
            helper.assertTrue(house.bees() == 2 && bees.isEmpty(), "caught mason bees move in");

            // With nothing in flower and no mud, they can't nest.
            house.survey(level);
            helper.assertFalse(house.hasForage() || house.hasMud(), "nothing in flower, no mud");
            house.tick(level, nestTime, true);
            helper.assertTrue(house.sealedTubes() == 0, "no tubes walled up without mud and flowers");

            // With a flower and mud in reach, every nestTime of a bee's work walls up a tube.
            helper.setBlock(FLOWER.below(), Blocks.GRASS_BLOCK);
            helper.setBlock(FLOWER, Blocks.DANDELION);
            helper.setBlock(MUD, Blocks.MUD);
            house.survey(level);
            helper.assertTrue(house.hasForage() && house.hasMud(), "a dandelion in flower and mud in reach");
            house.tick(level, nestTime, true);
            helper.assertTrue(house.sealedTubes() == 2, "two bees wall up two tubes in a nestTime, got " + house.sealedTubes());
            helper.assertBlockProperty(HOUSE, MasonBeeHouseBlock.SEALED, 2);
            helper.assertTrue(house.readyTubes() == 0, "the sealed tubes aren't ready yet");

            // Ripe, a sealed tube comes out to a sneaking empty hand as a Sealed Nesting Tube, which opens to cocoons.
            house.ageSealedTubes(Config.MASON_BEE_COCOON_TIME.get());
            helper.assertTrue(house.readyTubes() == 2, "both sealed tubes have ripened");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.setShiftKeyDown(true);
            helper.getBlockState(HOUSE).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
            helper.assertTrue(player.getInventory().countItem(WildBees.SEALED_NESTING_TUBE.get()) == 1 && house.tubes() == 5,
                    "a ripe tube comes out as a Sealed Nesting Tube");
            ItemStack sealed = new ItemStack(WildBees.SEALED_NESTING_TUBE.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, sealed);
            sealed.use(level, player, InteractionHand.MAIN_HAND);
            int perTube = Config.MASON_BEE_COCOONS_PER_TUBE.get();
            helper.assertTrue(sealed.isEmpty() && player.getInventory().countItem(WildBees.MASON_BEE_COCOONS.get()) == perTube,
                    "a Sealed Nesting Tube opens to " + perTube + " Mason Bee Cocoons");

            // Broken, the house spills its empty tubes, its ripe sealed tube and its cocoons.
            house.addCocoons(4);
            helper.setBlock(HOUSE, Blocks.AIR);
            helper.assertItemEntityCountIs(WildBees.NESTING_TUBE.get(), HOUSE, 2.0, 4);
            helper.assertItemEntityCountIs(WildBees.SEALED_NESTING_TUBE.get(), HOUSE, 2.0, 1);
            helper.assertItemEntityCountIs(WildBees.MASON_BEE_COCOONS.get(), HOUSE, 2.0, 4);
        } finally {
            Config.MASON_BEE_RADIUS.set(radius);
            helper.setBlock(HOUSE, Blocks.AIR);
            clear(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void cocoonsHatchAndForgottenTubesHatchInPlace(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int radius = Config.MASON_BEE_RADIUS.get();
        helper.setBlock(HOUSE, WildBees.MASON_BEE_HOUSE.get());
        MasonBeeHouseBlockEntity house = house(helper);
        try {
            Config.MASON_BEE_RADIUS.set(2);
            int hatch = Config.MASON_BEE_HATCH_TIME.get();
            helper.assertTrue(house.addCocoons(3) == 3, "cocoons go in");
            house.tick(level, hatch - 1, false);
            helper.assertTrue(house.cocoons() == 3 && house.bees() == 0, "not hatched before masonBeeHatchTime");
            house.tick(level, 1, false);
            helper.assertTrue(house.cocoons() == 0 && house.bees() == 3, "after masonBeeHatchTime the cocoons hatch into bees");

            // The bees live out their lifespan.
            house.tick(level, Config.MASON_BEE_LIFESPAN.get(), false);
            helper.assertTrue(house.bees() == 0, "grown bees die at the end of masonBeeLifespan, " + house.bees() + " left");

            // A sealed tube left in the house a whole year hatches where it is.
            house.addTube();
            house.addBee();
            helper.setBlock(FLOWER.below(), Blocks.GRASS_BLOCK);
            helper.setBlock(FLOWER, Blocks.DANDELION);
            helper.setBlock(MUD, Blocks.CLAY);
            house.survey(level);
            house.tick(level, Config.MASON_BEE_NEST_TIME.get(), true);
            helper.assertTrue(house.sealedTubes() == 1, "clay will do for mud");
            house.ageSealedTubes(Config.MASON_BEE_COCOON_TIME.get() * 2 - 1);
            int before = house.bees();
            house.tick(level, 1, false);
            helper.assertTrue(house.tubes() == 0 && house.bees() == before + MasonBeeHouseBlockEntity.BEES_LEFT_TO_HATCH,
                    "a tube left too long hatches its bees in the house, and they chew it up");

            // A house holds so many cocoons, and bees hatch from them until it's full; the rest wait their turn.
            int housed = house.bees();
            helper.assertTrue(house.addCocoons(MasonBeeHouseBlockEntity.MAX_COCOONS + 4) == MasonBeeHouseBlockEntity.MAX_COCOONS,
                    "no more than " + MasonBeeHouseBlockEntity.MAX_COCOONS + " cocoons to a house");
            house.tick(level, hatch, false);
            helper.assertTrue(house.bees() == MasonBeeHouseBlockEntity.MAX_BEES, "bees hatch until it's full, got " + house.bees());
            helper.assertTrue(house.cocoons() == MasonBeeHouseBlockEntity.MAX_COCOONS - (MasonBeeHouseBlockEntity.MAX_BEES - housed),
                    "the other cocoons wait, got " + house.cocoons());
        } finally {
            Config.MASON_BEE_RADIUS.set(radius);
            helper.setBlock(HOUSE, Blocks.AIR);
            clear(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void masonBeesGrowOrchardBlossomsButNotUnderCover(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(BUSH.below(), Blocks.GRASS_BLOCK);
        helper.setBlock(BUSH, Blocks.SWEET_BERRY_BUSH);
        BlockPos bush = helper.absolutePos(BUSH);
        BlockState state = level.getBlockState(bush);
        helper.assertTrue(state.is(WildBees.ORCHARD_BLOSSOMS), "sweet berry bushes are orchard blossoms");
        int without = growRolls(level, bush);
        helper.setBlock(HOUSE, WildBees.MASON_BEE_HOUSE.get());
        MasonBeeHouseBlockEntity house = house(helper);
        try {
            helper.assertFalse(WildBeePollination.masonBeesReach(level, bush), "an empty house pollinates nothing");
            house.addBee();
            double orchard = Config.MASON_BEE_ORCHARD_CHANCE.get();
            helper.assertTrue(WildBeePollination.masonBeesReach(level, bush) && Pollination.isPollinated(level, bush),
                    "a house with bees pollinates the bush");
            helper.assertTrue(WildBeePollination.orchardChance(level, bush, state) == orchard, "orchard blossoms get masonBeeOrchardChance");
            int with = growRolls(level, bush);
            double chance = Math.max(orchard, Config.POLLINATION_GROWTH_CHANCE.get());
            if (chance > 0 && chance < 1) {
                helper.assertTrue(with - without > TRIES * chance * 0.6,
                        "the bush should grow on about " + chance * TRIES + " more of " + TRIES + " failed rolls, got " + without + " then " + with);
            }

            // Under glass they're no help: mason bees don't work there any more than honeybees do.
            helper.setBlock(BUSH.above(), ModRegistries.GREENHOUSE_GLASS.get());
            boolean honeybees = Config.HONEYBEES_UNDER_GLASS.get();
            try {
                Config.HONEYBEES_UNDER_GLASS.set(false);
                helper.assertTrue(WildBeePollination.orchardChance(level, bush, state) == 0.0, "no orchard bonus under glass");
                helper.assertFalse(Pollination.isPollinated(level, bush), "and no pollination either");
            } finally {
                Config.HONEYBEES_UNDER_GLASS.set(honeybees);
            }
        } finally {
            helper.setBlock(HOUSE, Blocks.AIR);
            helper.setBlock(BUSH, Blocks.AIR);
            helper.setBlock(BUSH.above(), Blocks.AIR);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void masonBeesSpreadSmallFlowers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int radius = Config.MASON_BEE_RADIUS.get();
        int limit = Config.MASON_BEE_FLOWER_LIMIT.get();
        int flowerTime = Config.MASON_BEE_FLOWER_TIME.get();
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.GRASS_BLOCK);
            }
        }
        helper.setBlock(HOUSE, WildBees.MASON_BEE_HOUSE.get());
        MasonBeeHouseBlockEntity house = house(helper);
        BlockPos poppy = new BlockPos(1, 1, 1);
        helper.setBlock(poppy, Blocks.POPPY);
        try {
            Config.MASON_BEE_RADIUS.set(2);
            Config.MASON_BEE_FLOWER_LIMIT.set(24);
            Config.MASON_BEE_FLOWER_TIME.set(1200);
            // An empty house spreads nothing.
            house.tick(level, 1200, true);
            helper.assertTrue(poppies(helper) == 1, "no bees, no new flowers");

            // With bees, a flower seeds itself next to itself.
            house.addBee();
            RandomSource random = new XoroshiroRandomSource(4512L);
            boolean spread = false;
            for (int i = 0; i < 10 && !spread; i++) {
                spread = house.spreadFlower(level, random);
            }
            helper.assertTrue(spread && poppies(helper) == 2, "the poppy should seed a second poppy, found " + poppies(helper));

            // Up to masonBeeFlowerLimit.
            Config.MASON_BEE_FLOWER_LIMIT.set(2);
            helper.assertFalse(house.spreadFlower(level, random), "no more once there are masonBeeFlowerLimit flowers");
        } finally {
            Config.MASON_BEE_RADIUS.set(radius);
            Config.MASON_BEE_FLOWER_LIMIT.set(limit);
            Config.MASON_BEE_FLOWER_TIME.set(flowerTime);
            helper.setBlock(HOUSE, Blocks.AIR);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void masonBeesForageAndCanBeCaught(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(HOUSE, WildBees.MASON_BEE_HOUSE.get());
        MasonBeeHouseBlockEntity house = house(helper);
        BlockPos pos = helper.absolutePos(HOUSE);
        try {
            house.addBee();
            if (!house.isFlyingWeather(level)) {
                helper.assertTrue(house.sendForager(level) == null, "mason bees stay in at night and in the rain");
                helper.succeed();
                return;
            }
            MasonBeeEntity first = house.sendForager(level);
            helper.assertTrue(first != null && house.sendForager(level) == null, "no more out than it has bees");
            helper.assertTrue(pos.equals(first.getNest()), "it belongs to the house");
            // Done with its flowers, it flies home and in.
            first.finishTrip();
            first.tick();
            helper.assertTrue(first.isRemoved() && house.bees() == 1, "it goes back in");

            // Netted out flying, it's a Mason Bee, and the house has one fewer.
            MasonBeeEntity second = house.sendForager(level);
            FakePlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "mason-bee-catcher"));
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GardenInsects.BUG_NET.get()));
            BugNetItem.catchInsect(player, second, InteractionHand.MAIN_HAND);
            helper.assertTrue(player.getInventory().countItem(WildBees.MASON_BEE.get()) == 1 && house.bees() == 0,
                    "a netted forager is a Mason Bee, and the house has one fewer");
        } finally {
            helper.setBlock(HOUSE, Blocks.AIR);
            clear(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void boxesHousesAndTubesAreCrafted(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack paper = new ItemStack(Items.PAPER);
        ItemStack cane = new ItemStack(Items.SUGAR_CANE);
        ItemStack none = ItemStack.EMPTY;
        ItemStack fromPaper = HotPepperTests.craft(level, List.of(paper, none, none, paper, none, none, paper));
        helper.assertTrue(fromPaper.is(WildBees.NESTING_TUBE.get()) && fromPaper.getCount() == 6, "three paper roll six Nesting Tubes, got " + fromPaper);
        ItemStack fromCane = HotPepperTests.craft(level, List.of(cane, none, none, cane, none, none, cane));
        helper.assertTrue(fromCane.is(WildBees.NESTING_TUBE.get()), "and so do three sugar cane, got " + fromCane);

        ItemStack slab = new ItemStack(Items.OAK_SLAB);
        ItemStack planks = new ItemStack(Items.OAK_PLANKS);
        ItemStack box = HotPepperTests.craft(level, List.of(slab, slab, slab, planks, new ItemStack(Items.WHITE_WOOL), planks, planks, planks, planks));
        helper.assertTrue(box.is(WildBees.BUMBLEBEE_BOX_ITEM.get()), "slabs over planks lined with wool make a Bumblebee Box, got " + box);
        ItemStack house = HotPepperTests.craft(level, List.of(slab, slab, slab, planks, new ItemStack(Items.BAMBOO), planks, planks, planks, planks));
        helper.assertTrue(house.is(WildBees.MASON_BEE_HOUSE_ITEM.get()), "slabs over planks round a bamboo cane make a Mason Bee House, got " + house);
        helper.succeed();
    }

    // --- Helpers

    private static MasonBeeHouseBlockEntity house(GameTestHelper helper) {
        return (MasonBeeHouseBlockEntity) helper.getBlockEntity(HOUSE);
    }

    private static void use(GameTestHelper helper, Player player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos pos = helper.absolutePos(HOUSE);
        helper.getBlockState(HOUSE).useItemOn(stack, helper.getLevel(), player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false));
    }

    /** Asks the plant {@value #TRIES} times whether it grows, with its own roll failing, so only boosts make it grow. */
    private static int growRolls(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        int grew = 0;
        for (int i = 0; i < TRIES; i++) {
            if (CommonHooks.canCropGrow(level, pos, state, false)) {
                grew++;
            }
        }
        return grew;
    }

    private static int poppies(GameTestHelper helper) {
        int count = 0;
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                if (helper.getBlockState(new BlockPos(x, 1, z)).is(Blocks.POPPY)) {
                    count++;
                }
            }
        }
        return count;
    }

    private static void clear(GameTestHelper helper) {
        AABB area = helper.getBounds().inflate(2);
        helper.getLevel().getEntitiesOfClass(WildBee.class, area).forEach(WildBee::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).forEach(ItemEntity::discard);
    }
}
