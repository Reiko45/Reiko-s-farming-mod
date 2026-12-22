package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bigcat.BigCats;
import io.github.reiko45.reikosfarming.bigcat.LionEntity;
import io.github.reiko45.reikosfarming.corn.CornDrying;
import io.github.reiko45.reikosfarming.savanna.ElephantEntity;
import io.github.reiko45.reikosfarming.savanna.GiraffeEntity;
import io.github.reiko45.reikosfarming.savanna.HerdAnimal;
import io.github.reiko45.reikosfarming.savanna.RhinoEntity;
import io.github.reiko45.reikosfarming.savanna.SafariAnimal;
import io.github.reiko45.reikosfarming.savanna.Savanna;
import io.github.reiko45.reikosfarming.savanna.WateringHoles;
import io.github.reiko45.reikosfarming.savanna.ZebraEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the herds of the savanna: elephants, giraffes, zebras and rhinos going down to a watering hole in the evening; the pools
 * themselves; an elephant's trunkful of water, and its raids on melons no bees guard; a giraffe seeing a lion the zebras haven't,
 * and the herd running; zebras kicking; how near each lets people come; a rhino's bird, its mud and its charge; winning them over;
 * calves; where they live; and saving it all.
 *
 * <p>They run on the 25 by 25 dog yard with a dirt floor, in batches of their own: one at noon, one in the evening, and one for the
 * giraffe, whose warning would set off the herds in the yards next to it. Each test removes its animals, water and dropped items.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SavannaTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final int YARD_SIZE = 25;
    private static final String DAY = "savanna";
    private static final String EVENING = "savanna_evening";
    private static final String LOOKOUT = "savanna_lookout";
    private static final long NOON = 6000L;
    private static final long DUSK = 13000L;
    private static final BlockPos MIDDLE = new BlockPos(12, 1, 12);
    private static long timeBefore;

    private SavannaTests() {
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        timeBefore = level.getDayTime();
        atTime(level, NOON);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        atTime(level, timeBefore);
    }

    @BeforeBatch(batch = EVENING)
    public static void inTheEvening(ServerLevel level) {
        timeBefore = level.getDayTime();
        atTime(level, DUSK);
    }

    @AfterBatch(batch = EVENING)
    public static void afterTheEvening(ServerLevel level) {
        atTime(level, timeBefore);
    }

    @BeforeBatch(batch = LOOKOUT)
    public static void onTheLookout(ServerLevel level) {
        timeBefore = level.getDayTime();
        atTime(level, DUSK);
    }

    @AfterBatch(batch = LOOKOUT)
    public static void afterTheLookout(ServerLevel level) {
        atTime(level, timeBefore);
    }

    // ---- watering holes

    @GameTest(template = YARD, batch = EVENING, timeoutTicks = 2400, skyAccess = true)
    public static void theHerdsGoDownToTheWateringHoleInTheEvening(GameTestHelper helper) {
        ground(helper);
        pool(helper);
        ElephantEntity elephant = helper.spawn(Savanna.ELEPHANT.get(), new BlockPos(4, 1, 4));
        GiraffeEntity giraffe = helper.spawn(Savanna.GIRAFFE.get(), new BlockPos(4, 1, 20));
        ZebraEntity zebra = helper.spawn(Savanna.ZEBRA.get(), new BlockPos(20, 1, 4));
        RhinoEntity rhino = helper.spawn(Savanna.RHINO.get(), new BlockPos(20, 1, 20));
        ElephantEntity near = helper.spawn(Savanna.ELEPHANT.get(), new Vec3(18.4, 1.0, 14.6));
        GiraffeEntity nearer = helper.spawn(Savanna.GIRAFFE.get(), new Vec3(10.4, 1.0, 17.6));
        List<SafariAnimal> all = List.of(elephant, giraffe, zebra, rhino, near, nearer);
        for (SafariAnimal animal : all) {
            helper.assertTrue(animal.isThirsty(), "it's time for a drink");
            BlockPos hole = WateringHoles.holeFor(animal);
            helper.assertTrue(hole != null && WateringHoles.isOpenWater(helper.getLevel(), hole)
                    && helper.getBounds().inflate(1.0).contains(Vec3.atCenterOf(hole)), "and it knows where there's water");
        }
        boolean[] sipped = new boolean[1];

        helper.onEachTick(() -> sipped[0] |= giraffe.isHeadDown());
        helper.succeedWhen(() -> {
            for (SafariAnimal animal : all) {
                helper.assertTrue(animal.drinks() == 1, "each should have its drink, " + animal.getType().toShortString() + " "
                        + AnimalWatch.whatItIsDoing(helper, animal));
                helper.assertTrue(!animal.isThirsty() && animal.wateringHole() != null, "that does it till morning, and it knows the way back");
            }
            helper.assertTrue(sipped[0], "the giraffe gets right down to it");
            helper.assertTrue(elephant.water() > 0, "the elephant takes a trunkful with it");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void aWateringHoleHoldsItsWater(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int top = 4;
        for (int y = 0; y <= top; y++) {
            for (int x = 0; x < YARD_SIZE; x++) {
                for (int z = 0; z < YARD_SIZE; z++) {
                    helper.setBlock(new BlockPos(x, y, z), y == top ? Blocks.GRASS_BLOCK : Blocks.DIRT);
                }
            }
        }
        BlockPos middle = helper.absolutePos(new BlockPos(12, top + 1, 12));
        for (int seed = 0; seed < 4; seed++) {
            boolean dug = Savanna.WATERING_HOLE.get().place(NoneFeatureConfiguration.INSTANCE, level, level.getChunkSource().getGenerator(),
                    RandomSource.create(seed), middle);
            helper.assertTrue(dug, "a watering hole fits on level ground");
            int water = 0;
            int mud = 0;
            for (BlockPos pos : BlockPos.betweenClosed(helper.absolutePos(new BlockPos(0, 0, 0)), helper.absolutePos(new BlockPos(24, top + 1, 24)))) {
                if (level.getBlockState(pos).is(Blocks.MUD)) {
                    mud++;
                }
                if (level.getBlockState(pos).is(Blocks.WATER)) {
                    water++;
                    helper.assertTrue(pos.getY() < middle.getY(), "the water's no higher than the ground");
                    for (Direction side : Direction.values()) {
                        helper.assertTrue(side == Direction.UP || !level.getBlockState(pos.relative(side)).isAir(), "it's held in on every side");
                    }
                }
            }
            helper.assertTrue(water >= 40 && mud > 0, "there's a pool with muddy edges, not " + water + " water and " + mud + " mud");
            helper.assertTrue(!Savanna.WATERING_HOLE.get().place(NoneFeatureConfiguration.INSTANCE, level, level.getChunkSource().getGenerator(),
                    RandomSource.create(seed), middle), "it isn't dug where there's water already");
            // Dry it out and level it off again.
            for (int y = 0; y <= top; y++) {
                for (int x = 0; x < YARD_SIZE; x++) {
                    for (int z = 0; z < YARD_SIZE; z++) {
                        BlockPos pos = helper.absolutePos(new BlockPos(x, y, z));
                        level.setBlock(pos, (y == top ? Blocks.GRASS_BLOCK : Blocks.DIRT).defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        cleanUp(helper);
        helper.succeed();
    }

    // ---- elephants

    @GameTest(template = YARD, batch = DAY)
    public static void anElephantsTrunkfulPutsOutFiresAndWatersFields(GameTestHelper helper) {
        ground(helper);
        ServerLevel level = helper.getLevel();
        ElephantEntity elephant = helper.spawnWithNoFreeWill(Savanna.ELEPHANT.get(), new BlockPos(6, 1, 12));
        BlockPos field = new BlockPos(12, 0, 12);
        BlockPos fire = new BlockPos(6, 1, 17);
        for (BlockPos pos : BlockPos.betweenClosed(field.offset(-1, 0, -1), field.offset(1, 0, 1))) {
            helper.setBlock(pos.immutable(), Blocks.FARMLAND);
        }
        helper.assertTrue(elephant.findThirstyGround(level) == null, "a wild one doesn't do the watering");
        helper.setBlock(fire, Blocks.FIRE);
        helper.assertTrue(helper.absolutePos(fire).equals(elephant.findThirstyGround(level)), "but it would put out a fire");
        helper.assertTrue(!elephant.spray(level, helper.absolutePos(fire)), "with nothing in its trunk, it can't");

        elephant.setWater(2);
        helper.assertTrue(elephant.spray(level, helper.absolutePos(fire)) && elephant.water() == 1, "a trunkful goes on it");
        helper.assertBlockNotPresent(Blocks.FIRE, fire);
        elephant.setTrusting(true);
        BlockPos dry = elephant.findThirstyGround(level);
        helper.assertTrue(dry != null && level.getBlockState(dry).is(Blocks.FARMLAND), "one that trusts people waters their fields");
        helper.assertTrue(elephant.spray(level, helper.absolutePos(field)) && elephant.water() == 0, "with the rest of it");
        helper.assertBlockProperty(field, FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE);
        helper.assertTrue(elephant.findThirstyGround(level) == null, "that's all of it wet");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 1500)
    public static void elephantsRaidTheMelonsNoBeesGuard(GameTestHelper helper) {
        ground(helper);
        ServerLevel level = helper.getLevel();
        BlockPos guarded = new BlockPos(5, 1, 12);
        BlockPos left = new BlockPos(20, 1, 12);
        BlockPos corn = new BlockPos(12, 1, 22);
        CropBlock crop = CornDrying.CORN_CROP.get();
        helper.setBlock(new BlockPos(3, 1, 12), Blocks.BEE_NEST);
        helper.setBlock(guarded, Blocks.MELON);
        // One in a pen just big enough for it, nearer than the one that's left for it.
        BlockPos fenced = new BlockPos(12, 1, 7);
        for (BlockPos pos : BlockPos.betweenClosed(fenced.offset(-1, 0, -2), fenced.offset(1, 0, 1))) {
            helper.setBlock(pos.immutable(), Blocks.OAK_FENCE);
        }
        helper.setBlock(fenced.north(), Blocks.AIR);
        helper.setBlock(fenced, Blocks.MELON);
        helper.setBlock(left, Blocks.MELON);
        helper.setBlock(corn.below(), Blocks.FARMLAND);
        helper.setBlock(corn, crop);
        helper.assertTrue(!Savanna.isTreat(level, helper.absolutePos(corn), helper.getBlockState(corn)), "green corn is no treat");
        ElephantEntity[] elephant = new ElephantEntity[1];

        helper.startSequence()
                .thenExecuteAfter(5, () -> elephant[0] = helper.spawn(Savanna.ELEPHANT.get(), new BlockPos(10, 1, 12)))
                .thenWaitUntil(() -> helper.assertTrue(helper.getBlockState(left).isAir(),
                        "the elephant should eat the melon, " + AnimalWatch.whatItIsDoing(helper, elephant[0])))
                .thenExecute(() -> {
                    helper.assertBlockPresent(Blocks.MELON, guarded);
                    helper.assertBlockPresent(Blocks.MELON, fenced);
                    helper.assertTrue(elephant[0].treatsLeft() == ElephantEntity.APPETITE - 1, "one down");
                    helper.setBlock(corn, crop.getStateForAge(crop.getMaxAge()));
                    helper.assertTrue(elephant[0].eatTreat(level, helper.absolutePos(corn)), "ripe corn is a treat too");
                    helper.assertTrue(helper.getBlockState(corn).equals(crop.getStateForAge(0)), "and it's left to grow again");
                    elephant[0].setTrusting(true);
                    helper.assertTrue(elephant[0].treatsLeft() == ElephantEntity.APPETITE - 2 && !elephant[0].raids(),
                            "it has room for more, but one that trusts people keeps out of the garden");
                    helper.setBlock(new BlockPos(3, 1, 12), Blocks.AIR);
                    cleanUp(helper);
                })
                .thenSucceed();
    }

    // ---- giraffes

    @GameTest(template = YARD, batch = LOOKOUT, timeoutTicks = 600, skyAccess = true)
    public static void aGiraffeSeesALionTheZebrasHaveNot(GameTestHelper helper) {
        ground(helper);
        LionEntity lion = helper.spawnWithNoFreeWill(BigCats.LION.get(), new BlockPos(12, 1, 3));
        ZebraEntity zebra = helper.spawn(Savanna.ZEBRA.get(), new BlockPos(12, 1, 9));
        lion.goAfter(zebra);
        lion.setCrouched(true);
        helper.assertTrue(lion.hunts(), "in the evening a hungry lion is out hunting");
        helper.assertTrue(zebra.seesHunter() == null, "a creeping lion is as good as invisible");
        lion.setCrouched(false);
        helper.assertTrue(zebra.seesHunter() == lion, "one on its feet isn't");
        lion.setCrouched(true);
        GiraffeEntity giraffe = helper.spawnWithNoFreeWill(Savanna.GIRAFFE.get(), new BlockPos(12, 1, 20));
        helper.assertTrue(giraffe.spotHunter() == lion, "but from up there you can see it");
        boolean[] ran = new boolean[1];

        helper.onEachTick(() -> ran[0] |= zebra.isFleeing());
        helper.succeedWhen(() -> {
            helper.assertTrue(ran[0], "the giraffe's snort sends the zebra running");
            helper.assertTrue(zebra.distanceTo(lion) > 11.0, "away from the lion, " + AnimalWatch.whatItIsDoing(helper, zebra));
            helper.assertTrue(!lion.isCrouched() && lion.prey() == null && !lion.hunts(), "and that's the hunt over");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void giraffesBrowseAndLeaveTheLeaves(GameTestHelper helper) {
        ground(helper);
        BlockPos leaves = new BlockPos(12, 5, 12);
        helper.setBlock(leaves, Blocks.ACACIA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        GiraffeEntity giraffe = helper.spawnWithNoFreeWill(Savanna.GIRAFFE.get(), new BlockPos(9, 1, 12));
        helper.assertTrue(helper.absolutePos(leaves).equals(giraffe.findLeaves(helper.getLevel())), "it can reach those");
        giraffe.browse(helper.getLevel(), helper.absolutePos(leaves));
        helper.assertTrue(giraffe.browsed() == 1, "it has a mouthful");
        helper.assertBlockPresent(Blocks.ACACIA_LEAVES, leaves);
        helper.setBlock(leaves, Blocks.AIR);
        helper.assertTrue(giraffe.findLeaves(helper.getLevel()) == null, "with none about it doesn't browse");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- zebras

    @GameTest(template = YARD, batch = DAY)
    public static void aHerdOfZebrasBoltsTogetherAndKicks(GameTestHelper helper) {
        ground(helper);
        List<ZebraEntity> herd = new ArrayList<>();
        for (int i = 0; i < ZebraEntity.DAZZLING_HERD; i++) {
            herd.add(helper.spawnWithNoFreeWill(Savanna.ZEBRA.get(), new BlockPos(8 + 2 * i, 1, 14)));
        }
        ZebraEntity first = herd.getFirst();
        LionEntity lion = helper.spawnWithNoFreeWill(BigCats.LION.get(), new BlockPos(8, 1, 12));
        lion.setAsleep(true);
        helper.assertTrue(first.seesHunter() == null, "let sleeping lions lie");
        lion.setAsleep(false);
        helper.assertTrue(first.seesHunter() == lion && !first.dazzles(), "a lion on its feet is another thing");
        helper.assertTrue(first.alarmHerd(lion.position()) >= herd.size() - 1, "the whole herd takes fright");
        helper.assertTrue(herd.stream().allMatch(HerdAnimal::isFleeing) && first.dazzles(), "and runs, a blur of stripes");
        float before = lion.getHealth();
        helper.assertTrue(first.kick(lion) && lion.getHealth() < before, "a lion that gets too close is kicked");
        helper.assertTrue(!herd.getLast().kick(lion), "from farther off they miss");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- rhinos

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 600)
    public static void aRhinoChargesStraightAndThenLetsThemBe(GameTestHelper helper) {
        ground(helper);
        RhinoEntity rhino = helper.spawn(Savanna.RHINO.get(), new BlockPos(12, 1, 5));
        LivingEntity golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(12, 1, 13));
        float before = golem.getHealth();
        Vec3 mark = rhino.aimAt(golem);
        helper.assertTrue(Math.abs(mark.distanceTo(golem.position()) - RhinoEntity.OVERSHOOT) < 0.01
                && mark.distanceTo(rhino.position()) > golem.distanceTo(rhino), "it charges right on past where they are");
        rhino.chargeAfterWarning(golem);
        boolean[] charged = new boolean[1];

        helper.onEachTick(() -> charged[0] |= rhino.isCharging());
        helper.succeedWhen(() -> {
            helper.assertTrue(charged[0] && golem.getHealth() < before, "it should hit the golem, " + AnimalWatch.whatItIsDoing(helper, rhino));
            helper.assertTrue(rhino.getTarget() == null && !rhino.isCharging(), "and then let it be");
            cleanUp(helper);
        });
    }

    /** Three of them, two setting out from just off the corners of the mud, where the way there ends a step short of it. */
    @GameTest(template = YARD, batch = DAY, timeoutTicks = 1200)
    public static void rhinosWallowInTheHeatOfTheDay(GameTestHelper helper) {
        ground(helper);
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(10, 0, 10), new BlockPos(13, 0, 13))) {
            helper.setBlock(pos.immutable(), Blocks.MUD);
        }
        List<RhinoEntity> rhinos = List.of(helper.spawn(Savanna.RHINO.get(), new Vec3(3.5, 1.0, 12.5)),
                helper.spawn(Savanna.RHINO.get(), new Vec3(14.8, 1.0, 15.6)), helper.spawn(Savanna.RHINO.get(), new Vec3(15.6, 1.0, 8.4)));
        helper.assertTrue(rhinos.stream().allMatch(RhinoEntity::wantsMud), "at noon they want some mud");
        boolean[] rolled = new boolean[1];

        helper.onEachTick(() -> rolled[0] |= rhinos.getFirst().isWallowing());
        helper.succeedWhen(() -> {
            for (RhinoEntity rhino : rhinos) {
                helper.assertTrue(rhino.isMuddy(), "it should have its wallow, " + AnimalWatch.whatItIsDoing(helper, rhino));
                helper.assertTrue(!rhino.wantsMud(), "and then it's had enough");
            }
            helper.assertTrue(rolled[0], "they roll about in it");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY)
    public static void aRhinosBirdSeesPeopleComing(GameTestHelper helper) {
        ground(helper);
        RhinoEntity rhino = helper.spawnWithNoFreeWill(Savanna.RHINO.get(), new BlockPos(12, 1, 4));
        Player player = playerAt(helper, new Vec3(12.5, 1.0, 12.5), GameType.SURVIVAL); // 8 blocks off
        helper.assertTrue(rhino.birdSees(List.of(player)) == null, "no bird, no warning");
        rhino.setBird(true);
        helper.assertTrue(rhino.tooClose(List.of(player)) == null, "a rhino can't see that far by itself");
        helper.assertTrue(rhino.birdSees(List.of(player)) == player, "but its bird can");
        creep(player, true);
        helper.assertTrue(rhino.birdSees(List.of(player)) == null, "unless they're creeping");
        creep(player, false);
        rhino.flushBird(player);
        helper.assertTrue(!rhino.hasBird() && rhino.isAlert(), "it flies up, and the rhino's on its guard");
        helper.assertTrue(rhino.tooClose(List.of(player)) == player, "and minds them from farther off");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- people

    @GameTest(template = YARD, batch = DAY)
    public static void theyWarnPeopleOffButNotTheirFriends(GameTestHelper helper) {
        ground(helper);
        ElephantEntity elephant = helper.spawnWithNoFreeWill(Savanna.ELEPHANT.get(), new BlockPos(12, 1, 6));
        Player near = playerAt(helper, new Vec3(12.5, 1.0, 11.5), GameType.SURVIVAL);
        Player far = playerAt(helper, new Vec3(12.5, 1.0, 15.0), GameType.SURVIVAL);
        Player creative = playerAt(helper, new Vec3(12.5, 1.0, 10.5), GameType.CREATIVE);
        helper.assertTrue(elephant.tooClose(List.of(far, creative)) == null, "that's far enough, and it doesn't mind creative players");
        helper.assertTrue(elephant.tooClose(List.of(far, near)) == near, "that isn't");
        near.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MELON_SLICE));
        helper.assertTrue(elephant.tooClose(List.of(near)) == null, "someone with a melon slice may come nearer");
        near.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        ElephantEntity calf = helper.spawnWithNoFreeWill(Savanna.ELEPHANT.get(), new BlockPos(12, 1, 8));
        calf.setBaby(true);
        helper.assertTrue(elephant.tooClose(List.of(far)) == far, "with a calf she keeps people farther off");
        elephant.spray(near.position());
        helper.assertTrue(elephant.isFleeing() && elephant.isSeenOff() && elephant.tooClose(List.of(near)) == null, "Bear Spray turns her");

        ElephantEntity friend = helper.spawnWithNoFreeWill(Savanna.ELEPHANT.get(), new BlockPos(16, 1, 11));
        friend.setTrusting(true);
        helper.assertTrue(friend.tooClose(List.of(near)) == null, "one that trusts people doesn't mind them at all");
        ZebraEntity zebra = helper.spawnWithNoFreeWill(Savanna.ZEBRA.get(), new BlockPos(18, 1, 18));
        helper.assertTrue(zebra.scares(near) && zebra.tooClose(List.of(near)) == null, "a wild zebra runs instead");
        near.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.APPLE));
        helper.assertTrue(!zebra.scares(near), "unless you've an apple for it");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void foodWinsThemOverInTheEnd(GameTestHelper helper) {
        ground(helper);
        ServerLevel level = helper.getLevel();
        ZebraEntity zebra = helper.spawnWithNoFreeWill(Savanna.ZEBRA.get(), MIDDLE);
        zebra.setCoat("grevys");
        Player player = playerAt(helper, new Vec3(12.5, 1.0, 10.5), GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT, 3));
        double chance = Config.SAFARI_TRUST_CHANCE.get();
        try {
            Config.SAFARI_TRUST_CHANCE.set(0.0);
            zebra.interact(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(!zebra.isTrusting() && !zebra.canBeLeashed() && player.getMainHandItem().getCount() == 2, "not the first time");
            Config.SAFARI_TRUST_CHANCE.set(1.0);
            zebra.interact(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(zebra.isTrusting() && zebra.canBeLeashed() && player.getMainHandItem().getCount() == 1, "but then it trusts them");
        } finally {
            Config.SAFARI_TRUST_CHANCE.set(chance);
        }
        zebra.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(zebra.isInLove() && player.getMainHandItem().isEmpty(), "the next one's for breeding");
        ZebraEntity stallion = helper.spawnWithNoFreeWill(Savanna.ZEBRA.get(), new BlockPos(14, 1, 12));
        stallion.setCoat("grevys");
        AgeableMob foal = zebra.getBreedOffspring(level, stallion);
        helper.assertTrue(foal instanceof ZebraEntity young && young.isTrusting() && young.getCoat().equals("grevys"),
                "their foal takes after them, and trusts people from the start");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- the wild

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void aWildHerdHasCalvesUntilItIsFull(GameTestHelper helper) {
        ground(helper);
        ServerLevel level = helper.getLevel();
        GiraffeEntity cow = helper.spawnWithNoFreeWill(Savanna.GIRAFFE.get(), MIDDLE);
        double chance = Config.WILD_HERD_BIRTH_CHANCE.get();
        try {
            Config.WILD_HERD_BIRTH_CHANCE.set(1.0);
            helper.assertTrue(cow.newDay(level) == null, "on her own she has none");
            GiraffeEntity bull = helper.spawnWithNoFreeWill(Savanna.GIRAFFE.get(), new BlockPos(15, 1, 12));
            bull.setMale(true);
            helper.assertTrue(bull.newDay(level) == null, "nor does he");
            for (int size = 3; size <= HerdAnimal.HERD_FULL; size++) {
                SafariAnimal calf = cow.newDay(level);
                helper.assertTrue(calf != null && calf.isBaby() && cow.herd().size() == size - 1, "there's a calf");
            }
            helper.assertTrue(cow.newDay(level) == null, "until there are enough of them");
            cow.herd().stream().filter(HerdAnimal::isBaby).forEach(Entity::discard);
            Config.WILD_HERD_BIRTH_CHANCE.set(0.0);
            helper.assertTrue(cow.newDay(level) == null, "or none at all, if whoever runs the world doesn't want them");
        } finally {
            Config.WILD_HERD_BIRTH_CHANCE.set(chance);
        }
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void theSavannaIsFullOfThem(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        Biome savanna = biomes.getOrThrow(Biomes.SAVANNA);
        for (EntityType<?> type : List.of(Savanna.ELEPHANT.get(), Savanna.GIRAFFE.get(), Savanna.ZEBRA.get(), Savanna.RHINO.get(),
                BigCats.LION.get())) {
            helper.assertTrue(spawns(savanna, type), type.toShortString() + " should live on the savanna");
            helper.assertTrue(!spawns(biomes.getOrThrow(Biomes.PLAINS), type), type.toShortString() + " shouldn't live on the plains");
        }
        helper.assertTrue(spawns(biomes.getOrThrow(Biomes.JUNGLE), BigCats.TIGER.get()), "tigers live in the jungle");
        helper.assertTrue(spawns(biomes.getOrThrow(Biomes.JUNGLE), BigCats.LEOPARD.get())
                && spawns(biomes.getOrThrow(Biomes.WINDSWEPT_SAVANNA), BigCats.LEOPARD.get()), "so do leopards, and on the high savanna");
        helper.assertTrue(spawns(biomes.getOrThrow(Biomes.WINDSWEPT_HILLS), BigCats.COUGAR.get()), "and cougars in the hills");
        helper.assertTrue(hasWateringHoles(savanna) && !hasWateringHoles(biomes.getOrThrow(Biomes.PLAINS)),
                "there are watering holes on the savanna, and only where the herds are");
        helper.succeed();
    }

    private static boolean spawns(Biome biome, EntityType<?> type) {
        return biome.getMobSettings().getMobs(MobCategory.CREATURE).unwrap().stream().anyMatch(spawner -> spawner.type == type);
    }

    private static boolean hasWateringHoles(Biome biome) {
        var hole = ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("watering_hole"));
        return biome.getGenerationSettings().features().stream().anyMatch(step -> step.stream().anyMatch(feature -> feature.is(hole)));
    }

    @GameTest(template = YARD, batch = DAY)
    public static void theyRememberWhoTheyAreWhenSaved(GameTestHelper helper) {
        ground(helper);
        ServerLevel level = helper.getLevel();
        ElephantEntity elephant = helper.spawnWithNoFreeWill(Savanna.ELEPHANT.get(), MIDDLE);
        elephant.setCoat("dusty");
        elephant.setMale(true);
        elephant.setTrusting(true);
        elephant.setWater(2);
        elephant.setWateringHole(helper.absolutePos(new BlockPos(1, 0, 1)));
        ElephantEntity again = Savanna.ELEPHANT.get().create(level);
        again.load(elephant.saveWithoutId(new CompoundTag()));
        helper.assertTrue(again.getCoat().equals("dusty") && again.isMale() && again.isTrusting() && again.water() == 2
                && helper.absolutePos(new BlockPos(1, 0, 1)).equals(again.wateringHole()), "an elephant never forgets");

        RhinoEntity rhino = helper.spawnWithNoFreeWill(Savanna.RHINO.get(), new BlockPos(5, 1, 5));
        rhino.setCoat("black");
        rhino.setBird(true);
        rhino.getMuddy();
        RhinoEntity same = Savanna.RHINO.get().create(level);
        same.load(rhino.saveWithoutId(new CompoundTag()));
        helper.assertTrue(same.getCoat().equals("black") && same.hasBird() && same.isMuddy() && !same.isTrusting(),
                "a rhino keeps its bird, and its mud");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- helpers

    /** Sets the time to {@code time} and the weather fair: rain from an earlier batch takes a while to stop by itself. */
    private static void atTime(ServerLevel level, long time) {
        level.setDayTime(time);
        level.setWeatherParameters(12000, 0, false, false);
        level.setRainLevel(0.0F);
        level.setThunderLevel(0.0F);
        level.updateSkyBrightness();
    }

    /** A dirt floor over the whole yard, so the animals stand at y 1. */
    private static void ground(GameTestHelper helper) {
        for (int x = 0; x < YARD_SIZE; x++) {
            for (int z = 0; z < YARD_SIZE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.DIRT);
            }
        }
    }

    /** A pool five blocks across in the middle of the yard. */
    private static void pool(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(10, 0, 10), new BlockPos(14, 0, 14))) {
            helper.setBlock(pos.immutable(), Blocks.WATER);
        }
    }

    /** A pretend player of {@code mode}, standing at {@code at} in the yard. */
    private static Player playerAt(GameTestHelper helper, Vec3 at, GameType mode) {
        Player player = helper.makeMockPlayer(mode);
        Vec3 pos = helper.absoluteVec(at);
        player.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        return player;
    }

    private static void creep(Player player, boolean creeping) {
        player.setShiftKeyDown(creeping);
        player.setPose(creeping ? Pose.CROUCHING : Pose.STANDING);
    }

    /** Takes away the test's water, melons, animals and dropped items, so no other test finds them. */
    private static void cleanUp(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 0, 0), new BlockPos(YARD_SIZE - 1, 6, YARD_SIZE - 1))) {
            helper.getLevel().setBlock(helper.absolutePos(pos), (pos.getY() == 0 ? Blocks.DIRT : Blocks.AIR).defaultBlockState(),
                    Block.UPDATE_CLIENTS);
        }
        AABB around = helper.getBounds().inflate(2.0, 4.0, 2.0);
        helper.getLevel().getEntitiesOfClass(Entity.class, around, entity -> entity instanceof LivingEntity || entity instanceof ItemEntity)
                .stream().filter(entity -> !(entity instanceof Player)).forEach(Entity::discard);
    }
}
