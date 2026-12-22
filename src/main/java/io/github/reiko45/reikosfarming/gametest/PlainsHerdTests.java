package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.PlainsYard.MIDDLE;
import static io.github.reiko45.reikosfarming.gametest.PlainsYard.WATER;
import static io.github.reiko45.reikosfarming.gametest.PlainsYard.YARD;
import static io.github.reiko45.reikosfarming.gametest.PlainsYard.cleanUp;
import static io.github.reiko45.reikosfarming.gametest.PlainsYard.doing;
import static io.github.reiko45.reikosfarming.gametest.PlainsYard.land;
import static io.github.reiko45.reikosfarming.gametest.PlainsYard.lying;
import static io.github.reiko45.reikosfarming.gametest.PlainsYard.playerAt;
import static io.github.reiko45.reikosfarming.gametest.PlainsYard.pool;
import static io.github.reiko45.reikosfarming.gametest.PlainsYard.unhurt;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bigcat.BigCats;
import io.github.reiko45.reikosfarming.bigcat.LionEntity;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import io.github.reiko45.reikosfarming.den.MouthedDenBlock;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizers;
import io.github.reiko45.reikosfarming.plains.GazelleEntity;
import io.github.reiko45.reikosfarming.plains.HippoEntity;
import io.github.reiko45.reikosfarming.plains.Plains;
import io.github.reiko45.reikosfarming.plains.TermiteMoundBlock;
import io.github.reiko45.reikosfarming.plains.WarthogBurrowBlockEntity;
import io.github.reiko45.reikosfarming.plains.WarthogEntity;
import io.github.reiko45.reikosfarming.plains.WildebeestEntity;
import io.github.reiko45.reikosfarming.savanna.HerdAnimal;
import io.github.reiko45.reikosfarming.savanna.Savanna;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the herds of the wider savanna: hippos lying and floating in a pool by day, the melon that wins one over, their charge, and
 * boats; wildebeest that stampede and move on to other water; gazelles that show off, jump clear and leap fences; warthogs that dig,
 * wallow, and go down a burrow by night and in a fright, with the tusks last; and Termite Mounds and the soil in them.
 *
 * <p>They run on {@link PlainsYard}, in batches in which no two kinds that mind each other are out at once: the yards are only a few
 * blocks apart, and a herd reaches farther than that. Each test clears up after itself.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PlainsHerdTests {
    /** Tests over in one tick, so they don't get to meet. */
    private static final String QUICK = "plains";
    private static final String NOON = "plains_noon";
    private static final String AFTERNOON = "plains_afternoon";
    private static final String FRIGHT = "plains_fright";
    private static final String NIGHT = "plains_night";
    private static final String MOVING_ON = "plains_moving_on";
    private static final BlockPos BURROW = MIDDLE;
    private static long timeBefore;
    private static double stotChanceBefore;

    private PlainsHerdTests() {
    }

    @BeforeBatch(batch = QUICK)
    public static void beforeTheQuickOnes(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = QUICK)
    public static void afterTheQuickOnes(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @BeforeBatch(batch = NOON)
    public static void beforeNoon(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
        stotChanceBefore = Config.GAZELLE_STOT_CHANCE.get();
        Config.GAZELLE_STOT_CHANCE.set(1.0);
    }

    @AfterBatch(batch = NOON)
    public static void afterNoon(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
        Config.GAZELLE_STOT_CHANCE.set(stotChanceBefore);
    }

    @BeforeBatch(batch = AFTERNOON)
    public static void beforeTheAfternoon(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = AFTERNOON)
    public static void afterTheAfternoon(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @BeforeBatch(batch = FRIGHT)
    public static void beforeTheFright(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = FRIGHT)
    public static void afterTheFright(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @BeforeBatch(batch = NIGHT)
    public static void beforeTheNight(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.MIDNIGHT);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @BeforeBatch(batch = MOVING_ON)
    public static void beforeMovingOn(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = MOVING_ON)
    public static void afterMovingOn(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    // ---- hippos

    @GameTest(template = YARD, batch = NOON, timeoutTicks = 1200, skyAccess = true)
    public static void aHippoLiesInTheShallowsByDay(GameTestHelper helper) {
        pool(helper, 1);
        HippoEntity hippo = helper.spawn(Plains.HIPPO.get(), new BlockPos(3, 2, 12));
        hippo.setWateringHole(helper.absolutePos(WATER));
        helper.assertTrue(hippo.isBathTime(), "noon's the time for it");
        helper.succeedWhen(() -> {
            helper.assertTrue(hippo.isInWater() && hippo.isLying(), "it should lie down in the pool, " + doing(helper, hippo));
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = AFTERNOON, timeoutTicks = 1400, skyAccess = true)
    public static void aHippoFloatsWithItsEyesOut(GameTestHelper helper) {
        pool(helper, 2);
        HippoEntity hippo = helper.spawn(Plains.HIPPO.get(), MIDDLE);
        hippo.setWateringHole(helper.absolutePos(WATER));
        int[] ticks = new int[2];
        helper.onEachTick(() -> {
            if (hippo.isInWater() && hippo.tickCount > 100) {
                ticks[0]++;
                ticks[1] += hippo.isEyeInFluid(FluidTags.WATER) ? 0 : 1;
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(ticks[0] >= 300, "it should stay in the water, " + doing(helper, hippo));
            helper.assertTrue(ticks[1] >= ticks[0] * 9 / 10, "with its eyes out of it: only " + ticks[1] + " of " + ticks[0] + " ticks");
            helper.assertTrue(helper.relativeVec(hippo.position()).y < 1.0, "and the rest of it under: " + doing(helper, hippo));
            helper.assertTrue(unhurt(hippo), "and it doesn't drown");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = FRIGHT, timeoutTicks = 600)
    public static void aHippoThatIsNotHeededCharges(GameTestHelper helper) {
        land(helper);
        HippoEntity hippo = helper.spawn(Plains.HIPPO.get(), new BlockPos(12, 2, 5));
        LivingEntity golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(12, 2, 13));
        hippo.chargeAfterWarning(golem);
        helper.succeedWhen(() -> {
            helper.assertTrue(!unhurt(golem), "it should go for the golem, " + doing(helper, hippo));
            helper.assertTrue(hippo.getTarget() == null, "a blow or two, and it lets it be");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = QUICK)
    public static void aHippoWantsRoomInTheWaterAndRoundItsCalf(GameTestHelper helper) {
        land(helper);
        HippoEntity hippo = helper.spawnWithNoFreeWill(Plains.HIPPO.get(), new BlockPos(12, 2, 6));
        Player near = playerAt(helper, new Vec3(12.5, 2.0, 11.0), GameType.SURVIVAL);
        Player far = playerAt(helper, new Vec3(12.5, 2.0, 12.0), GameType.SURVIVAL);
        Player away = playerAt(helper, new Vec3(12.5, 2.0, 15.0), GameType.SURVIVAL);
        helper.assertTrue(hippo.tooClose(List.of(far, near)) == near && hippo.tooClose(List.of(far)) == null, "five blocks, on land");
        HippoEntity calf = helper.spawnWithNoFreeWill(Plains.HIPPO.get(), new BlockPos(12, 2, 8));
        calf.setBaby(true);
        helper.assertTrue(hippo.tooClose(List.of(away)) == away, "and a good deal more from its calf");
        near.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MELON));
        helper.assertTrue(hippo.tooClose(List.of(near)) == null, "someone with a melon may come nearer");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = QUICK)
    public static void aHippoTipsBoatsOver(GameTestHelper helper) {
        pool(helper, 1);
        HippoEntity hippo = helper.spawnWithNoFreeWill(Plains.HIPPO.get(), MIDDLE);
        Boat boat = helper.spawn(EntityType.BOAT, new BlockPos(14, 2, 12));
        Mob husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(14, 2, 12));
        husk.startRiding(boat, true);
        hippo.setTarget(husk);
        helper.assertTrue(hippo.doHurtTarget(husk) && hippo.boatsTipped() == 1, "it goes for the boat");
        helper.assertTrue(!husk.isPassenger() && unhurt(husk) && boat.isAlive(), "and whoever was in it is in the water, wet but whole");
        helper.assertTrue(hippo.getTarget() == null, "that's enough for the hippo");
        boolean tips = Config.HIPPOS_TIP_BOATS.get();
        try {
            Config.HIPPOS_TIP_BOATS.set(false);
            husk.startRiding(boat, true);
            hippo.doHurtTarget(husk);
            helper.assertTrue(hippo.boatsTipped() == 1 && !unhurt(husk), "with that turned off it goes for them instead");
        } finally {
            Config.HIPPOS_TIP_BOATS.set(tips);
        }
        boat.discard();
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = QUICK)
    public static void aWholeMelonWinsAHippoOver(GameTestHelper helper) {
        land(helper);
        HippoEntity hippo = helper.spawnWithNoFreeWill(Plains.HIPPO.get(), MIDDLE);
        Player player = playerAt(helper, new Vec3(12.5, 2.0, 10.5), GameType.SURVIVAL);
        double chance = Config.SAFARI_TRUST_CHANCE.get();
        try {
            Config.SAFARI_TRUST_CHANCE.set(0.0);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MELON, 2));
            hippo.interact(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(!hippo.isTrusting() && player.getMainHandItem().getCount() == 1, "down it goes, in one crunch");
            Config.SAFARI_TRUST_CHANCE.set(1.0 / HippoEntity.MELON_BONUS + 0.01);
            hippo.interact(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(hippo.isTrusting() && hippo.canBeLeashed(), "a melon's worth three of anything else");
        } finally {
            Config.SAFARI_TRUST_CHANCE.set(chance);
        }
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = QUICK)
    public static void aHippoLeavesManureInTheMorning(GameTestHelper helper) {
        land(helper);
        HippoEntity hippo = helper.spawnWithNoFreeWill(Plains.HIPPO.get(), MIDDLE);
        double chance = Config.HIPPO_MANURE_CHANCE.get();
        try {
            Config.HIPPO_MANURE_CHANCE.set(0.0);
            hippo.newDay(helper.getLevel());
            helper.assertTrue(lying(helper, Composting.MANURE.get()) == 0, "not every day");
            Config.HIPPO_MANURE_CHANCE.set(1.0);
            hippo.newDay(helper.getLevel());
            helper.assertTrue(lying(helper, Composting.MANURE.get()) == 1, "but there it is");
        } finally {
            Config.HIPPO_MANURE_CHANCE.set(chance);
        }
        cleanUp(helper);
        helper.succeed();
    }

    // ---- wildebeest

    @GameTest(template = YARD, batch = NOON, timeoutTicks = 400)
    public static void aStampedeGoesOverWhateverIsInTheWay(GameTestHelper helper) {
        land(helper);
        List<WildebeestEntity> herd = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            herd.add(helper.spawn(Plains.WILDEBEEST.get(), new BlockPos(5 + i % 3 * 7, 2, 4 + i / 3 * 2)));
        }
        List<LivingEntity> husks = new ArrayList<>();
        List<LivingEntity> cows = new ArrayList<>();
        for (int x = 1; x < ShoreYard.SIZE; x += 2) {
            husks.add(helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(x, 2, 11)));
            cows.add(helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(x, 2, 15)));
        }
        boolean[] stampeded = new boolean[1];
        helper.onEachTick(() -> stampeded[0] |= herd.stream().anyMatch(WildebeestEntity::isStampeding));
        helper.startSequence()
                .thenExecuteAfter(5, () -> {
                    helper.assertTrue(herd.stream().noneMatch(WildebeestEntity::isStampeding), "at peace, they aren't");
                    herd.getFirst().alarmHerd(helper.absoluteVec(new Vec3(12.5, 2.0, 0.5)));
                })
                .thenWaitUntil(() -> helper.assertTrue(husks.stream().anyMatch(husk -> !unhurt(husk)),
                        "a husk should be trampled, " + doing(helper, herd.getFirst())))
                .thenExecute(() -> {
                    helper.assertTrue(stampeded[0], "six on the run are a stampede");
                    helper.assertTrue(cows.stream().allMatch(PlainsYard::unhurt), "they go round the cows");
                    cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = QUICK)
    public static void theyOnlyTramplePeopleMonstersAndHunters(GameTestHelper helper) {
        land(helper);
        LionEntity lion = helper.spawnWithNoFreeWill(BigCats.LION.get(), MIDDLE);
        HerdAnimal zebra = helper.spawnWithNoFreeWill(Savanna.ZEBRA.get(), new BlockPos(6, 2, 6));
        LivingEntity dog = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(18, 2, 6));
        helper.assertTrue(WildebeestEntity.isTrampled(lion) && !WildebeestEntity.isTrampled(zebra) && !WildebeestEntity.isTrampled(dog),
                "a lion, but not a zebra or a wolf");
        helper.assertTrue(WildebeestEntity.isTrampled(playerAt(helper, new Vec3(3.0, 2.0, 3.0), GameType.SURVIVAL))
                && !WildebeestEntity.isTrampled(playerAt(helper, new Vec3(3.0, 2.0, 3.0), GameType.CREATIVE)), "people, but not in creative");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = AFTERNOON, timeoutTicks = 1200)
    public static void aHerdWalksToItsNewWateringHole(GameTestHelper helper) {
        land(helper);
        helper.setBlock(new BlockPos(22, 1, 22), Blocks.WATER);
        BlockPos hole = helper.absolutePos(new BlockPos(22, 1, 22));
        List<WildebeestEntity> herd = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            herd.add(helper.spawn(Plains.WILDEBEEST.get(), new BlockPos(2 + i % 2 * 2, 2, 2 + i / 2 * 2)));
        }
        WildebeestEntity tame = herd.getLast();
        tame.setTrusting(true);
        ZebraEntity zebra = helper.spawn(Savanna.ZEBRA.get(), new BlockPos(6, 2, 6));
        herd.getFirst().migrateTo(hole);
        helper.assertTrue(tame.pasture() == null && herd.stream().filter(one -> one != tame).allMatch(one -> hole.equals(one.pasture())),
                "the wild ones all set off; the one that trusts people stays");
        helper.assertTrue(hole.equals(zebra.wateringHole()), "and the zebra goes along");
        helper.succeedWhen(() -> {
            for (WildebeestEntity one : herd) {
                helper.assertTrue(one.pasture() == null, "it should get there, " + doing(helper, one));
                helper.assertTrue(one == tame || one.distanceToSqr(Vec3.atCenterOf(hole)) < 17.0 * 17.0, "and be there, " + doing(helper, one));
            }
            cleanUp(helper);
        });
    }

    /** The other watering hole is out over the empty land past the yards, so this has a batch to itself. */
    @GameTest(template = YARD, batch = MOVING_ON, skyAccess = true)
    public static void aWildHerdMovesOnEveryFewDays(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        pool(helper, 1);
        WildebeestEntity cow = helper.spawnWithNoFreeWill(Plains.WILDEBEEST.get(), new BlockPos(4, 2, 4));
        cow.setWateringHole(helper.absolutePos(WATER));
        BlockPos other = helper.absolutePos(WATER).offset(64, 0, 0);
        for (BlockPos pos : BlockPos.betweenClosed(other.offset(-3, -1, -3), other.offset(3, 0, 3))) {
            boolean water = pos.getY() == other.getY() && Math.max(Math.abs(pos.getX() - other.getX()), Math.abs(pos.getZ() - other.getZ())) < 3;
            level.setBlock(pos, (water ? Blocks.WATER : Blocks.DIRT).defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        long now = level.getDayTime();
        try {
            cow.newDay(level);
            helper.assertTrue(cow.pasture() == null, "a herd that has just come stays a while");
            level.setDayTime(now + 24000L * Config.WILDEBEEST_MIGRATION_DAYS.get());
            BlockPos found = cow.findPasture(level);
            helper.assertTrue(found != null && found.distSqr(other) <= 32.0, "there's another watering hole over there: " + found);
            cow.newDay(level);
            helper.assertTrue(cow.pasture() != null && cow.pasture().distSqr(other) <= 32.0 && cow.pasture().equals(cow.wateringHole()),
                    "and off they go: " + cow.pasture());
        } finally {
            level.setDayTime(now);
            for (BlockPos pos : BlockPos.betweenClosed(other.offset(-3, -1, -3), other.offset(3, 0, 3))) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        cleanUp(helper);
        helper.succeed();
    }

    // ---- gazelles

    @GameTest(template = YARD, batch = NOON, timeoutTicks = 400, skyAccess = true)
    public static void aGazelleShowsOffAndTheLionGivesUp(GameTestHelper helper) {
        land(helper);
        GazelleEntity gazelle = helper.spawn(Plains.GAZELLE.get(), new BlockPos(12, 2, 4));
        LionEntity lion = helper.spawnWithNoFreeWill(BigCats.LION.get(), new BlockPos(12, 2, 16));
        lion.goAfter(gazelle);
        double[] highest = new double[1];
        helper.onEachTick(() -> highest[0] = Math.max(highest[0], gazelle.isStotting() ? helper.relativeVec(gazelle.position()).y : 0.0));
        helper.succeedWhen(() -> {
            helper.assertTrue(gazelle.stots() == 1 && !gazelle.isStotting(), "it should spring up and down, " + doing(helper, gazelle));
            helper.assertTrue(highest[0] > 2.8, "a good way up: " + highest[0]);
            helper.assertTrue(lion.prey() == null && lion.isWinded(), "and the lion thinks better of it");
            helper.assertTrue(!gazelle.isFleeing(), "so there's no need to run");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = QUICK)
    public static void aGazelleOnTheRunJumpsClear(GameTestHelper helper) {
        land(helper);
        GazelleEntity gazelle = helper.spawnWithNoFreeWill(Plains.GAZELLE.get(), MIDDLE);
        LionEntity lion = helper.spawnWithNoFreeWill(BigCats.LION.get(), new BlockPos(12, 2, 10));
        for (int i = 0; i < 50; i++) {
            helper.assertTrue(!gazelle.slips(lion), "one that's standing still doesn't");
        }
        gazelle.startle(lion.position(), 100);
        for (int i = 0; i < 200 && gazelle.dodges() == 0; i++) {
            gazelle.slips(lion);
        }
        helper.assertTrue(gazelle.dodges() == 1 && gazelle.getDeltaMovement().y > 0.3
                && Math.abs(gazelle.getDeltaMovement().x) > Math.abs(gazelle.getDeltaMovement().z), "one on the run jumps aside");
        double chance = Config.GAZELLE_STOT_CHANCE.get();
        try {
            GazelleEntity other = helper.spawnWithNoFreeWill(Plains.GAZELLE.get(), new BlockPos(18, 2, 18));
            Config.GAZELLE_STOT_CHANCE.set(0.0);
            helper.assertTrue(!other.showOff(lion) && other.isFleeing(), "and if showing off doesn't work, they run");
        } finally {
            Config.GAZELLE_STOT_CHANCE.set(chance);
        }
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = AFTERNOON, timeoutTicks = 800, skyAccess = true)
    public static void aGazelleLeapsAFenceToGetAway(GameTestHelper helper) {
        land(helper);
        for (int i = -3; i <= 3; i++) {
            for (BlockPos pos : List.of(MIDDLE.offset(i, 0, -3), MIDDLE.offset(i, 0, 3), MIDDLE.offset(-3, 0, i), MIDDLE.offset(3, 0, i))) {
                helper.setBlock(pos, Blocks.OAK_FENCE);
            }
        }
        GazelleEntity gazelle = helper.spawn(Plains.GAZELLE.get(), MIDDLE);
        helper.onEachTick(() -> {
            if (gazelle.fenceLeaper().leaps() == 0 && gazelle.tickCount % 40 == 20) {
                gazelle.startle(helper.absoluteVec(new Vec3(12.5, 2.0, 10.0)), HerdAnimal.BOLT_TIME);
            }
        });
        helper.succeedWhen(() -> {
            Vec3 at = helper.relativeVec(gazelle.position());
            helper.assertTrue(gazelle.fenceLeaper().leaps() > 0 && Math.max(Math.abs(at.x - 12.5), Math.abs(at.z - 12.5)) > 3.5,
                    "it should be over the fence, " + doing(helper, gazelle));
            cleanUp(helper);
        });
    }

    // ---- warthogs

    @GameTest(template = YARD, batch = NOON, timeoutTicks = 2400, skyAccess = true)
    public static void aWarthogDigsABurrowAwayFromTheField(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        land(helper);
        for (int x = 0; x < ShoreYard.SIZE; x++) {
            helper.setBlock(new BlockPos(x, 1, 8), Blocks.FARMLAND);
        }
        WarthogEntity warthog = helper.spawn(Plains.WARTHOG.get(), new BlockPos(12, 2, 14));
        helper.succeedWhen(() -> {
            BlockPos pos = warthog.getDenPos();
            helper.assertTrue(pos != null && level.getBlockState(pos).is(Plains.WARTHOG_BURROW), "it digs a burrow: " + doing(helper, warthog));
            helper.assertTrue(level.getBlockEntity(pos) instanceof WarthogBurrowBlockEntity den && den.isResident(warthog.getUUID()), "and lives in it");
            helper.assertTrue(Math.abs(helper.relativePos(pos).getZ() - 8) > 2, "well away from the field: " + helper.relativePos(pos));
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = AFTERNOON, timeoutTicks = 1200)
    public static void aWarthogWallowsInTheHeatOfTheDay(GameTestHelper helper) {
        land(helper);
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(11, 1, 11), new BlockPos(13, 1, 13))) {
            helper.setBlock(pos.immutable(), Blocks.MUD);
        }
        WarthogEntity warthog = helper.spawn(Plains.WARTHOG.get(), new BlockPos(5, 2, 12));
        warthog.setTrusting(true); // so it isn't off digging
        boolean[] rolled = new boolean[1];
        helper.onEachTick(() -> rolled[0] |= warthog.isWallowing());
        helper.succeedWhen(() -> {
            helper.assertTrue(rolled[0] && warthog.isMuddy() && !warthog.wantsMud(), "it should have its wallow, " + doing(helper, warthog));
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = FRIGHT, timeoutTicks = 300)
    public static void aFrightenedWarthogBoltsDownTheNearestBurrow(GameTestHelper helper) {
        land(helper);
        WarthogBurrowBlockEntity burrow = burrow(helper);
        WarthogEntity warthog = helper.spawn(Plains.WARTHOG.get(), new BlockPos(12, 2, 5));
        helper.assertTrue(!burrow.isResident(warthog.getUUID()), "it isn't its own");
        helper.startSequence()
                .thenExecuteAfter(5, () -> warthog.bolt(warthog.position().add(0.0, 0.0, -3.0)))
                .thenWaitUntil(() -> helper.assertTrue(burrow.isInside(warthog.getUUID()), "down the hole it goes: " + doing(helper, warthog)))
                .thenExecute(() -> {
                    helper.setBlock(BURROW, Blocks.AIR);
                    cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 600)
    public static void warthogsSleepInTheirBurrow(GameTestHelper helper) {
        land(helper);
        WarthogBurrowBlockEntity burrow = burrow(helper);
        List<WarthogEntity> family = List.of(helper.spawn(Plains.WARTHOG.get(), new BlockPos(12, 2, 5)), helper.spawn(Plains.WARTHOG.get(), new BlockPos(8, 2, 6)));
        family.forEach(burrow::settle);
        helper.succeedWhen(() -> {
            helper.assertTrue(burrow.insideCount() == 2, "they should both go in for the night, " + doing(helper, family.getFirst()));
            helper.setBlock(BURROW, Blocks.AIR);
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = QUICK)
    public static void aWarthogDownItsHoleHasItsTusksInTheDoor(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        land(helper);
        WarthogBurrowBlockEntity burrow = burrow(helper);
        WarthogEntity warthog = helper.spawnWithNoFreeWill(Plains.WARTHOG.get(), new BlockPos(12, 2, 5));
        LionEntity lion = helper.spawnWithNoFreeWill(BigCats.LION.get(), MIDDLE);
        LivingEntity cow = helper.spawnWithNoFreeWill(EntityType.COW, MIDDLE);
        lion.setPos(burrow.doorway());
        cow.setPos(burrow.doorway());
        helper.assertTrue(!burrow.goreIntruder(level) && unhurt(lion), "an empty hole's no trouble");
        helper.assertTrue(burrow.admit(warthog, 0L) && burrow.insideCount() == 1, "in it goes");
        burrow.tickDen(level);
        helper.assertTrue(burrow.insideCount() == 1, "it doesn't come out with a lion at the door");
        helper.assertTrue(burrow.goreIntruder(level) && !unhurt(lion) && lion.isFleeing() && unhurt(cow), "the lion gets the tusks, and runs; not the cow");
        helper.assertTrue(!burrow.goreIntruder(level), "it takes a moment to get ready for the next");
        lion.discard();
        cow.discard();
        burrow.tickDen(level);
        helper.assertTrue(burrow.insideCount() == 0, "with nobody about, out it comes");
        helper.setBlock(BURROW, Blocks.AIR);
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = QUICK)
    public static void aWarthogGoresWhatIsNearEnough(GameTestHelper helper) {
        land(helper);
        WarthogEntity warthog = helper.spawnWithNoFreeWill(Plains.WARTHOG.get(), MIDDLE);
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(12, 2, 14));
        LivingEntity far = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(12, 2, 17));
        helper.assertTrue(warthog.gore(husk) && !unhurt(husk), "that's near enough");
        helper.assertTrue(!warthog.gore(far) && unhurt(far), "and that isn't");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- Termite Mounds

    @GameTest(template = YARD, batch = QUICK, skyAccess = true)
    public static void termitesBuildTheirMoundUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        land(helper);
        TermiteMoundBlock mound = Plains.TERMITE_MOUND.get();
        helper.setBlock(MIDDLE, mound);
        for (int height = 2; height <= TermiteMoundBlock.MAX_HEIGHT; height++) {
            helper.assertTrue(mound.build(level, helper.absolutePos(MIDDLE.above(height - 2))), "up it goes, to " + height);
        }
        helper.assertTrue(!mound.build(level, helper.absolutePos(MIDDLE.above(TermiteMoundBlock.MAX_HEIGHT - 1))), "that's high enough");
        helper.assertBlockProperty(MIDDLE, TermiteMoundBlock.PART, TermiteMoundBlock.Part.BASE);
        helper.assertBlockProperty(MIDDLE.above(), TermiteMoundBlock.PART, TermiteMoundBlock.Part.MIDDLE);
        helper.assertBlockProperty(MIDDLE.above(2), TermiteMoundBlock.PART, TermiteMoundBlock.Part.MIDDLE);
        helper.assertBlockProperty(MIDDLE.above(3), TermiteMoundBlock.PART, TermiteMoundBlock.Part.TIP);
        helper.setBlock(MIDDLE.above(), Blocks.AIR);
        helper.assertBlockProperty(MIDDLE, TermiteMoundBlock.PART, TermiteMoundBlock.Part.TIP);

        BlockPos rock = new BlockPos(5, 2, 5);
        helper.setBlock(rock.below(), Blocks.STONE);
        helper.setBlock(rock, mound);
        helper.assertTrue(!mound.build(level, helper.absolutePos(rock)), "there's nothing to build with on bare rock");

        int soil = Block.getDrops(helper.getBlockState(MIDDLE), level, helper.absolutePos(MIDDLE), null).stream()
                .filter(drop -> drop.is(Plains.TERMITE_SOIL.get())).mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(soil >= 1 && soil <= 2, "it crumbles to its soil: " + soil);
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = QUICK)
    public static void termiteSoilFeedsAField(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        land(helper);
        for (BlockPos pos : BlockPos.betweenClosed(WATER.offset(-1, 0, -1), WATER.offset(1, 0, 1))) {
            helper.setBlock(pos.immutable(), Blocks.FARMLAND);
        }
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack soil = new ItemStack(Plains.TERMITE_SOIL.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, soil);
        BlockPos field = helper.absolutePos(WATER);
        soil.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(field).add(0.0, 0.5, 0.0), Direction.UP, field, false)));
        helper.assertTrue(SoilFertilizers.get(level, field) == FertilizerType.YIELD && SoilFertilizers.get(level, field.offset(1, 0, 1)) == FertilizerType.YIELD,
                "it's as good as Yield Fertilizer");
        helper.assertTrue(soil.getCount() == 1, "one was enough");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = QUICK, skyAccess = true)
    public static void moundsStandAboutOnTheSavanna(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        land(helper);
        var feature = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(ReikosFarming.id("termite_mound"));
        for (int seed = 0; seed < 6; seed++) {
            BlockPos at = new BlockPos(3 + seed * 3, 2, 12);
            helper.assertTrue(feature.place(level, level.getChunkSource().getGenerator(), RandomSource.create(seed), helper.absolutePos(at)), "there's room for one");
            int height = 0;
            while (helper.getBlockState(at.above(height)).is(Plains.TERMITE_MOUND)) {
                TermiteMoundBlock.Part part = helper.getBlockState(at.above(height)).getValue(TermiteMoundBlock.PART);
                boolean top = !helper.getBlockState(at.above(height + 1)).is(Plains.TERMITE_MOUND);
                helper.assertTrue(part == (height == 0 ? TermiteMoundBlock.Part.BASE : top ? TermiteMoundBlock.Part.TIP : TermiteMoundBlock.Part.MIDDLE),
                        "the parts are in order: " + part + " at " + height);
                height++;
            }
            helper.assertTrue(height >= 2 && height <= TermiteMoundBlock.MAX_HEIGHT, "it's " + height + " high");
        }
        cleanUp(helper);
        helper.succeed();
    }

    // ---- saving

    @GameTest(template = YARD, batch = QUICK)
    public static void theyRememberWhereTheyLiveAndWhereTheyWereGoing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        land(helper);
        WarthogBurrowBlockEntity burrow = burrow(helper);
        WarthogEntity warthog = helper.spawnWithNoFreeWill(Plains.WARTHOG.get(), new BlockPos(12, 2, 5));
        warthog.setCoat("rusty");
        warthog.getMuddy();
        helper.assertTrue(burrow.settle(warthog), "it moves in");
        WarthogEntity same = Plains.WARTHOG.get().create(level);
        same.load(warthog.saveWithoutId(new CompoundTag()));
        helper.assertTrue(helper.absolutePos(BURROW).equals(same.getDenPos()) && same.isMuddy() && same.getCoat().equals("rusty"), "it knows its hole");

        WildebeestEntity wildebeest = helper.spawnWithNoFreeWill(Plains.WILDEBEEST.get(), new BlockPos(5, 2, 5));
        BlockPos far = helper.absolutePos(WATER).offset(60, 0, 0);
        wildebeest.migrateTo(far);
        WildebeestEntity again = Plains.WILDEBEEST.get().create(level);
        again.load(wildebeest.saveWithoutId(new CompoundTag()));
        helper.assertTrue(far.equals(again.pasture()) && far.equals(again.wateringHole()), "and it knows where it was off to");
        helper.setBlock(BURROW, Blocks.AIR);
        cleanUp(helper);
        helper.succeed();
    }

    // ---- helpers

    /** An empty burrow in the middle of the yard, facing north. */
    private static WarthogBurrowBlockEntity burrow(GameTestHelper helper) {
        helper.setBlock(BURROW, Plains.WARTHOG_BURROW.get().defaultBlockState().setValue(MouthedDenBlock.FACING, Direction.NORTH));
        DenBlockEntity burrow = helper.getBlockEntity(BURROW);
        return (WarthogBurrowBlockEntity) burrow;
    }
}
