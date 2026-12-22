package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.HighAndDryYard.MIDDLE;
import static io.github.reiko45.reikosfarming.gametest.HighAndDryYard.YARD;
import static io.github.reiko45.reikosfarming.gametest.HighAndDryYard.cleanUp;
import static io.github.reiko45.reikosfarming.gametest.HighAndDryYard.lying;
import static io.github.reiko45.reikosfarming.gametest.HighAndDryYard.saved;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.badger.Badgers;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.crag.BighornEntity;
import io.github.reiko45.reikosfarming.crag.CragAnimal;
import io.github.reiko45.reikosfarming.crag.CragAnimals;
import io.github.reiko45.reikosfarming.crag.CragAnimals.Forecast;
import io.github.reiko45.reikosfarming.crag.LedgeLeapGoal;
import io.github.reiko45.reikosfarming.crag.MarmotBurrowBlockEntity;
import io.github.reiko45.reikosfarming.crag.MarmotEntity;
import io.github.reiko45.reikosfarming.crag.MountainGoatEntity;
import io.github.reiko45.reikosfarming.crag.RamBoutGoal;
import io.github.reiko45.reikosfarming.crag.ShepherdsHornItem;
import io.github.reiko45.reikosfarming.crag.SnowLeopardEntity;
import io.github.reiko45.reikosfarming.den.BurrowAnimal;
import io.github.reiko45.reikosfarming.den.BurrowBlockEntity;
import io.github.reiko45.reikosfarming.den.Burrows;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.knitting.YarnKind;
import io.github.reiko45.reikosfarming.predator.Predators;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the animals of the high mountains: bighorns springing up ledges but over no fence; winning them over; a herd bolting
 * together; rams cracking heads, and a horn tip growing back; a mountain goat rubbing its wool off, being brushed, and its yarn; the
 * Shepherd's Horn; marmots whistling at danger, diving down their burrow, going in before the rain, digging and having young; and a
 * snow leopard hunting, and not again till it's hungry.
 *
 * <p>They run in batches of their own, at noon, at noon with rain on the way, and at midnight. See {@link HighAndDryYard}.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MountainAnimalTests {
    private static final String DAY = "mountain_animals";
    private static final String RAIN = "mountain_animals_rain";
    private static final String NIGHT = "mountain_animals_night";
    /** How long before the rain it is in the rain batch, in ticks. */
    private static final int RAIN_IN = 500;
    private static long timeBefore;
    private static double hornChanceBefore;
    private static int hornRadiusBefore;
    private static int[] weatherBefore;

    private MountainAnimalTests() {
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        timeBefore = level.getDayTime();
        HighAndDryYard.atTime(level, HighAndDryYard.NOON);
        HighAndDryYard.weather(level, 6000, 0);
        // Every clash knocks a tip off, and a horn's only heard in its own yard.
        hornChanceBefore = Config.BIGHORN_HORN_CHANCE.get();
        Config.BIGHORN_HORN_CHANCE.set(1.0);
        hornRadiusBefore = Config.SHEPHERDS_HORN_RADIUS.get();
        Config.SHEPHERDS_HORN_RADIUS.set(12);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        Config.BIGHORN_HORN_CHANCE.set(hornChanceBefore);
        Config.SHEPHERDS_HORN_RADIUS.set(hornRadiusBefore);
        HighAndDryYard.atTime(level, timeBefore);
    }

    @BeforeBatch(batch = RAIN)
    public static void beforeTheRain(ServerLevel level) {
        timeBefore = level.getDayTime();
        HighAndDryYard.atTime(level, HighAndDryYard.NOON);
        ServerLevelData weather = (ServerLevelData) level.getLevelData();
        weatherBefore = new int[] {weather.getClearWeatherTime(), weather.getRainTime()};
        level.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(true, level.getServer());
    }

    @AfterBatch(batch = RAIN)
    public static void afterTheRain(ServerLevel level) {
        level.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, level.getServer());
        HighAndDryYard.weather(level, weatherBefore[0], weatherBefore[1]);
        HighAndDryYard.atTime(level, timeBefore);
    }

    @BeforeBatch(batch = NIGHT)
    public static void atNight(ServerLevel level) {
        timeBefore = level.getDayTime();
        HighAndDryYard.atTime(level, HighAndDryYard.MIDNIGHT);
        HighAndDryYard.weather(level, 6000, 0);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        HighAndDryYard.atTime(level, timeBefore);
    }

    // ---- bighorns and mountain goats

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 600, skyAccess = true)
    public static void aBighornInAFrightSpringsUpTheCliff(GameTestHelper helper) {
        HighAndDryYard.ground(helper, Blocks.GRASS_BLOCK);
        HighAndDryYard.fill(helper, new BlockPos(0, 1, 0), new BlockPos(24, 3, 8), Blocks.STONE);
        BighornEntity bighorn = helper.spawn(CragAnimals.BIGHORN.get(), new BlockPos(12, 1, 11));
        int top = helper.absolutePos(new BlockPos(0, 4, 0)).getY();
        BlockPos ledge = LedgeLeapGoal.findLedge(bighorn);
        helper.assertTrue(ledge != null && ledge.getY() == top, "it can spring three blocks up, and found " + ledge);
        helper.succeedWhen(() -> {
            if (!bighorn.isBolting() && bighorn.leaps() == 0) {
                bighorn.bolt(helper.absoluteVec(new Vec3(12.5, 1.0, 20.0)));
            }
            helper.assertTrue(bighorn.leaps() >= 1 && bighorn.onGround() && bighorn.getY() >= top - 0.01,
                    "in a fright it's up the cliff, " + AnimalWatch.whatItIsDoing(helper, bighorn));
            helper.assertTrue(bighorn.getHealth() == bighorn.getMaxHealth(), "none the worse for it");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void noBighornLeapsAFenceOrFourBlocksUp(GameTestHelper helper) {
        HighAndDryYard.ground(helper, Blocks.GRASS_BLOCK);
        BighornEntity bighorn = helper.spawnWithNoFreeWill(CragAnimals.BIGHORN.get(), MIDDLE);
        HighAndDryYard.fill(helper, new BlockPos(0, 1, 0), new BlockPos(24, 3, 8), Blocks.STONE);
        helper.assertTrue(LedgeLeapGoal.findLedge(bighorn) != null, "it can get up there");
        HighAndDryYard.fill(helper, new BlockPos(0, 1, 9), new BlockPos(24, 1, 9), Blocks.OAK_FENCE);
        helper.assertTrue(LedgeLeapGoal.findLedge(bighorn) == null, "but not over a fence");
        HighAndDryYard.fill(helper, new BlockPos(0, 1, 9), new BlockPos(24, 1, 9), Blocks.AIR);
        HighAndDryYard.fill(helper, new BlockPos(0, 4, 0), new BlockPos(24, 4, 8), Blocks.STONE);
        helper.assertTrue(LedgeLeapGoal.findLedge(bighorn) == null, "nor four blocks up");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void wildOnesAreWaryTillTheyAreWonOver(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        HighAndDryYard.ground(helper, Blocks.GRASS_BLOCK);
        MountainGoatEntity goat = helper.spawnWithNoFreeWill(CragAnimals.MOUNTAIN_GOAT.get(), MIDDLE);
        goat.setTame(false);
        Player player = HighAndDryYard.playerAt(helper, new Vec3(18.5, 1.0, 12.5));
        helper.assertTrue(goat.scares(player), "a wild one runs from people");
        player.setPose(Pose.CROUCHING);
        helper.assertFalse(goat.scares(player), "but not at six blocks if they tread softly");
        player.setPose(Pose.STANDING);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT, 5));
        helper.assertFalse(goat.scares(player), "nor if they've wheat in hand");
        helper.assertFalse(goat.canFallInLove(), "wild ones don't breed");
        double before = Config.MOUNTAIN_TAME_CHANCE.get();
        try {
            Config.MOUNTAIN_TAME_CHANCE.set(0.0);
            goat.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(!goat.isTame() && player.getMainHandItem().getCount() == 4, "it takes food and may still be wary");
            Config.MOUNTAIN_TAME_CHANCE.set(1.0);
            goat.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(goat.isTame() && player.getMainHandItem().getCount() == 3, "or be won over");
        } finally {
            Config.MOUNTAIN_TAME_CHANCE.set(before);
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.assertFalse(goat.scares(player), "then it trusts people");
        MountainGoatEntity other = helper.spawnWithNoFreeWill(CragAnimals.MOUNTAIN_GOAT.get(), MIDDLE.east(2));
        goat.setCoat(1);
        other.setCoat(1);
        helper.assertTrue(goat.getBreedOffspring(level, other) instanceof MountainGoatEntity kid && kid.isTame() && kid.coatName().equals("cream"),
                "and its kids are born trusting, and take after it");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void hitOneAndTheWholeHerdBolts(GameTestHelper helper) {
        HighAndDryYard.ground(helper, Blocks.GRASS_BLOCK);
        BighornEntity bighorn = helper.spawnWithNoFreeWill(CragAnimals.BIGHORN.get(), new BlockPos(8, 1, 12));
        MountainGoatEntity goat = helper.spawnWithNoFreeWill(CragAnimals.MOUNTAIN_GOAT.get(), new BlockPos(16, 1, 12));
        Mob coyote = helper.spawnWithNoFreeWill(Predators.COYOTE.get(), new BlockPos(8, 1, 16));
        Mob dog = helper.spawnWithNoFreeWill(FarmDogs.ENTITY.get(), new BlockPos(9, 1, 14));
        helper.assertTrue(bighorn.scares(coyote), "a coyote's to be run from");
        helper.assertFalse(bighorn.scares(dog), "a Farm Dog isn't: it herds them");
        helper.assertFalse(bighorn.isBolting() || goat.isBolting(), "all's quiet");
        bighorn.hurt(helper.getLevel().damageSources().mobAttack(coyote), 1.0F);
        helper.assertTrue(bighorn.isBolting() && goat.isBolting(), "hurt one, and they all bolt, bighorns and goats together");
        helper.assertTrue(coyote.position().equals(goat.boltingFrom()), "from what did it");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 1500)
    public static void twoRamsCrackHeadsAndKnockTheirHornTipsOff(GameTestHelper helper) {
        HighAndDryYard.ground(helper, Blocks.GRASS_BLOCK);
        BighornEntity one = ram(helper, new BlockPos(9, 1, 12));
        BighornEntity two = ram(helper, new BlockPos(15, 1, 12));
        // Nothing on their minds but the fight.
        one.goalSelector.removeAllGoals(goal -> !(goal instanceof RamBoutGoal));
        two.goalSelector.removeAllGoals(goal -> !(goal instanceof RamBoutGoal));
        RamBoutGoal.begin(one, two);
        int[] bouts = {1};
        String[] upset = {"by nothing"};
        boolean[] seen = new boolean[BighornEntity.Action.values().length];
        helper.onEachTick(() -> {
            seen[one.getAction().ordinal()] = true;
            if (one.isBolting() || two.isBolting()) {
                upset[0] = "by a fright from " + (one.isBolting() ? one : two).boltingFrom() + " at " + helper.getTick();
            }
            // A fright calls a bout off, and the other animals' yards aren't far away: then they start over.
            if (helper.getTick() % 100 == 99 && one.clashes() < 2 && one.getAction() == BighornEntity.Action.NONE && two.getAction() == BighornEntity.Action.NONE) {
                RamBoutGoal.begin(one, two);
                bouts[0]++;
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(one.clashes() >= 2 && one.clashes() == two.clashes(), "they crack heads two to four times, " + one.clashes()
                    + " so far in " + bouts[0] + " bouts, upset " + upset[0] + ": " + AnimalWatch.whatItIsDoing(helper, one) + "; the other " + AnimalWatch.whatItIsDoing(helper, two));
            helper.assertTrue(one.getAction() == BighornEntity.Action.NONE && two.getAction() == BighornEntity.Action.NONE, "and then they're done");
            for (BighornEntity.Action action : BighornEntity.Action.values()) {
                helper.assertTrue(seen[action.ordinal()], "with everything that goes with it, but no " + action);
            }
            helper.assertTrue(one.clashes() <= 4 * bouts[0], "four times at the most");
            helper.assertTrue(one.getHealth() == one.getMaxHealth() && two.getHealth() == two.getMaxHealth(), "it does neither any harm");
            helper.assertTrue(one.isBroomed() && two.isBroomed() && lying(helper, CragAnimals.BIGHORN_HORN.get()) == 2,
                    "each loses the tip of a horn, and only once");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY)
    public static void aHornTipGrowsBackAndTheyAreSaved(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        HighAndDryYard.ground(helper, Blocks.GRASS_BLOCK);
        BighornEntity ram = helper.spawnWithNoFreeWill(CragAnimals.BIGHORN.get(), MIDDLE);
        ram.setRam(true);
        ram.setCoat(2);
        ram.setTame(true);
        CompoundTag data = saved(ram);
        data.putInt("HornRegrow", 5);
        BighornEntity copy = CragAnimals.BIGHORN.get().create(level);
        helper.assertTrue(copy != null, "a bighorn can be made");
        copy.load(data);
        helper.assertTrue(copy.isRam() && copy.isTame() && copy.coatName().equals("dark") && copy.isBroomed(), "it's all still so when it's loaded");
        ram.load(data);
        helper.assertTrue(ram.isBroomed(), "the tip's off");

        MountainGoatEntity goat = helper.spawnWithNoFreeWill(CragAnimals.MOUNTAIN_GOAT.get(), MIDDLE.east(3));
        goat.setWoolly(false);
        MountainGoatEntity kid = CragAnimals.MOUNTAIN_GOAT.get().create(level);
        helper.assertTrue(kid != null, "a mountain goat can be made");
        kid.load(saved(goat));
        helper.assertFalse(kid.isWoolly(), "a goat that's lost its wool stays without it");
        helper.startSequence().thenExecuteAfter(12, () -> {
            helper.assertFalse(ram.isBroomed(), "and in time the tip's back");
            cleanUp(helper);
        }).thenSucceed();
    }

    // ---- wool

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 3000)
    public static void aMountainGoatRubsItsWoolOffOnABush(GameTestHelper helper) {
        HighAndDryYard.ground(helper, Blocks.GRASS_BLOCK);
        HighAndDryYard.ring(helper, MIDDLE, 1, Blocks.COBBLESTONE_WALL); // so it doesn't wander off
        helper.setBlock(MIDDLE, Blocks.OAK_LOG);
        MountainGoatEntity goat = helper.spawn(CragAnimals.MOUNTAIN_GOAT.get(), MIDDLE.south(2));
        goat.setWoolly(true);
        boolean[] rubbing = new boolean[1];
        helper.onEachTick(() -> rubbing[0] |= goat.isRubbing());
        helper.succeedWhen(() -> {
            helper.assertFalse(goat.isWoolly(), "it should rub its wool off, " + AnimalWatch.whatItIsDoing(helper, goat));
            helper.assertTrue(rubbing[0], "on the log");
            int tufts = lying(helper, CragAnimals.MOUNTAIN_GOAT_WOOL.get());
            helper.assertTrue(tufts == 1 || tufts == 2, "and leave a tuft or two there, not " + tufts);
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY)
    public static void aTrustingGoatStandsToBeBrushedAndItsWoolSpinsAndKnits(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        HighAndDryYard.ground(helper, Blocks.GRASS_BLOCK);
        MountainGoatEntity goat = helper.spawnWithNoFreeWill(CragAnimals.MOUNTAIN_GOAT.get(), MIDDLE);
        goat.setWoolly(true);
        goat.setTame(false);
        Player player = HighAndDryYard.playerAt(helper, new Vec3(14.0, 1.0, 12.5));
        ItemStack brush = new ItemStack(AnimalCare.GROOMING_BRUSH.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, brush);
        goat.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(goat.isWoolly(), "a wild one won't have it");
        goat.setTame(true);
        goat.mobInteract(player, InteractionHand.MAIN_HAND);
        int tufts = lying(helper, CragAnimals.MOUNTAIN_GOAT_WOOL.get());
        helper.assertTrue(!goat.isWoolly() && tufts >= 1 && tufts <= 2, "one that trusts you gives a tuft or two, not " + tufts);
        helper.assertTrue(brush.getDamageValue() == 1, "it wears the brush");
        goat.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(lying(helper, CragAnimals.MOUNTAIN_GOAT_WOOL.get()) == tufts, "and that's all till it's grown back");

        SingleRecipeInput wool = new SingleRecipeInput(new ItemStack(CragAnimals.MOUNTAIN_GOAT_WOOL.get()));
        ItemStack yarn = level.getRecipeManager().getRecipeFor(Knitting.SPINNING_TYPE.get(), wool, level)
                .map(recipe -> recipe.value().assemble(wool, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(yarn.is(Knitting.MOUNTAIN_GOAT_YARN.get()) && yarn.getCount() == 2, "the wool spins into two yarn, not " + yarn);
        helper.assertTrue(yarn.is(Knitting.YARN) && YarnKind.of(yarn) == YarnKind.MOUNTAIN_GOAT, "a yarn of its own to knit with");

        // With hardly any time to go, it's soon ready again.
        CompoundTag data = saved(goat);
        data.putInt("WoolTime", 3);
        goat.load(data);
        helper.startSequence().thenExecuteAfter(10, () -> {
            helper.assertTrue(goat.isWoolly(), "its wool grows back");
            cleanUp(helper);
        }).thenSucceed();
    }

    // ---- the Shepherd's Horn

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 500)
    public static void theHornCallsTheStockWhereverYouGo(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        HighAndDryYard.ground(helper, Blocks.GRASS_BLOCK);
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(4, 1, 12));
        Sheep sheep = helper.spawn(EntityType.SHEEP, new BlockPos(12, 1, 20));
        BighornEntity tame = helper.spawn(CragAnimals.BIGHORN.get(), new BlockPos(18, 1, 16));
        tame.setTame(true);
        BighornEntity wild = helper.spawnWithNoFreeWill(CragAnimals.BIGHORN.get(), new BlockPos(20, 1, 12));
        wild.setTame(false);
        Chicken chicken = helper.spawnWithNoFreeWill(EntityType.CHICKEN, new BlockPos(16, 1, 9));
        Player player = HighAndDryYard.playerAt(helper, new Vec3(12.5, 1.0, 12.5));
        ItemStack horn = new ItemStack(CragAnimals.SHEPHERDS_HORN.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, horn);
        horn.use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(horn.getDamageValue() == 1 && player.getCooldowns().isOnCooldown(horn.getItem()), "blowing it wears it, and takes a breath");
        List<PathfinderMob> coming = ShepherdsHornItem.blow(level, player);
        helper.assertTrue(coming.size() == 3 && coming.containsAll(List.of(cow, sheep, tame)), "the grazing stock comes, not wild ones: " + coming);
        helper.assertFalse(coming.contains(wild) || coming.contains(chicken), "nor chickens");
        helper.startSequence()
                .thenWaitUntil(() -> coming.forEach(mob -> helper.assertTrue(mob.distanceToSqr(player) < 25.0,
                        "they all come: " + AnimalWatch.whatItIsDoing(helper, mob))))
                .thenExecute(() -> player.setPos(helper.absoluteVec(new Vec3(3.5, 1.0, 3.5))))
                .thenWaitUntil(() -> coming.forEach(mob -> helper.assertTrue(mob.distanceToSqr(player) < 25.0,
                        "and follow: " + AnimalWatch.whatItIsDoing(helper, mob))))
                .thenExecute(() -> {
                    player.discard();
                    cleanUp(helper);
                })
                .thenSucceed();
    }

    // ---- marmots

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 1200)
    public static void aMarmotWhistlesAndEveryoneTakesCover(GameTestHelper helper) {
        HighAndDryYard.ground(helper, Blocks.GRASS_BLOCK);
        BurrowBlockEntity burrow = HighAndDryYard.burrow(helper, MIDDLE, CragAnimals.MARMOT_BURROW.get());
        MarmotEntity one = helper.spawn(CragAnimals.MARMOT.get(), new BlockPos(10, 1, 13));
        MarmotEntity two = helper.spawn(CragAnimals.MARMOT.get(), new BlockPos(14, 1, 11));
        helper.assertTrue(burrow.settle(one) && burrow.settle(two), "two marmots live in the burrow");
        BighornEntity bighorn = helper.spawnWithNoFreeWill(CragAnimals.BIGHORN.get(), new BlockPos(12, 1, 3));
        SnowLeopardEntity leopard = helper.spawnWithNoFreeWill(CragAnimals.SNOW_LEOPARD.get(), new BlockPos(12, 1, 18));
        boolean[] bolted = new boolean[1];
        helper.onEachTick(() -> bolted[0] |= bighorn.isBolting());
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(burrow.insideCount() == 2, "both go down the burrow, " + burrow.insideCount()
                        + " are in: " + AnimalWatch.whatItIsDoing(helper, one) + "; " + AnimalWatch.whatItIsDoing(helper, two)))
                .thenExecute(() -> {
                    helper.assertTrue(one.alarms() + two.alarms() >= 1, "with a whistle");
                    helper.assertTrue(bolted[0], "that sends the bighorns up the mountain");
                    helper.assertTrue(leopard.isSeenOff(), "and gives the snow leopard away");
                    leopard.discard();
                    bighorn.discard();
                })
                .thenWaitUntil(() -> helper.assertTrue(HighAndDryYard.out(helper, MarmotEntity.class).size() == 2, "they come up again when it's gone"))
                .thenExecute(() -> cleanUp(helper))
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = RAIN, timeoutTicks = 400)
    public static void marmotsGoInBeforeTheRain(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // Not before the batch: hundreds of ticks can fly by while the yard's chunks load, and it would be raining already.
        HighAndDryYard.weather(level, 0, RAIN_IN);
        HighAndDryYard.ground(helper, Blocks.GRASS_BLOCK);
        BurrowBlockEntity burrow = HighAndDryYard.burrow(helper, MIDDLE, CragAnimals.MARMOT_BURROW.get());
        MarmotEntity marmot = helper.spawn(CragAnimals.MARMOT.get(), new BlockPos(9, 1, 13));
        burrow.settle(marmot);
        int rain = CragAnimals.rainIn(level);
        helper.assertTrue(!level.isRaining() && rain > 0 && rain <= RAIN_IN, "it's dry, with rain in " + rain + " ticks");
        helper.assertTrue(marmot.wantsIn() && !burrow.isTimeToBeOut(level), "and a marmot knows it");
        helper.assertTrue(Forecast.of(level) == Forecast.SOON, "and will tell you");
        helper.succeedWhen(() -> {
            helper.assertTrue(burrow.insideCount() == 1, "it goes in, " + AnimalWatch.whatItIsDoing(helper, marmot));
            helper.assertFalse(level.isRaining(), "before a drop has fallen");
            cleanUp(helper);
        });
    }

    @GameTest(template = "empty")
    public static void theForecastIsRight(GameTestHelper helper) {
        int noon = 6000;
        helper.assertTrue(Forecast.of(-1, noon) == Forecast.FAIR && Forecast.of(0, noon) == Forecast.RAINING, "fair, or raining now");
        helper.assertTrue(Forecast.of(Forecast.SOON_TIME, noon) == Forecast.SOON, "rain in two minutes is soon");
        helper.assertTrue(Forecast.of(5000, noon) == Forecast.TODAY, "rain before dark");
        helper.assertTrue(Forecast.of(9000, noon) == Forecast.TONIGHT, "rain in the night");
        helper.assertTrue(Forecast.of(20000, noon) == Forecast.FAIR, "and tomorrow's rain doesn't count");
        for (Forecast forecast : Forecast.values()) {
            Component message = forecast.message();
            helper.assertFalse(message.getString().isEmpty(), "it has something to say for " + forecast);
        }
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 900, skyAccess = true)
    public static void aHomelessMarmotDigsABurrow(GameTestHelper helper) {
        HighAndDryYard.ground(helper, Blocks.GRASS_BLOCK);
        MarmotEntity marmot = helper.spawn(CragAnimals.MARMOT.get(), MIDDLE);
        // Strolling about, it finds the burrow in the next yard, and moves in there.
        marmot.goalSelector.removeAllGoals(goal -> goal instanceof WaterAvoidingRandomStrollGoal);
        helper.succeedWhen(() -> {
            List<BurrowBlockEntity> burrows = HighAndDryYard.burrowsHere(helper);
            helper.assertTrue(burrows.size() == 1, "it digs one burrow, there are " + burrows.size() + ": " + AnimalWatch.whatItIsDoing(helper, marmot));
            helper.assertTrue(burrows.getFirst() instanceof MarmotBurrowBlockEntity && burrows.getFirst().isResident(marmot.getUUID()),
                    "a marmot burrow, and lives in it");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY)
    public static void aPairMovesInAndMayHaveAPup(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        HighAndDryYard.ground(helper, Blocks.GRASS_BLOCK);
        BurrowBlockEntity burrow = HighAndDryYard.burrow(helper, MIDDLE, CragAnimals.MARMOT_BURROW.get());
        List<BurrowAnimal> pair = Burrows.arrive(level, burrow);
        helper.assertTrue(pair.size() == 2 && burrow.residentCount() == 2, "a wild pair moves in");
        helper.assertTrue(Burrows.arrive(level, burrow).isEmpty(), "but no more once it's lived in");
        pair.forEach(marmot -> marmot.setCoat(1));
        double before = Config.MARMOT_PUP_CHANCE.get();
        try {
            Config.MARMOT_PUP_CHANCE.set(1.0);
            helper.assertTrue(burrow.admit(pair.get(0), 0L), "one goes down");
            helper.assertFalse(burrow.morning(level), "no pup with only one of them home");
            helper.assertTrue(burrow.admit(pair.get(1), 0L), "so does the other");
            helper.assertTrue(burrow.morning(level) && burrow.residentCount() == 3 && burrow.insideCount() == 3 && burrow.grownInside() == 2,
                    "with both, there's a pup in the morning");
            while (burrow.residentCount() < MarmotBurrowBlockEntity.ROOM) {
                helper.assertTrue(burrow.morning(level), "and more, while there's room");
            }
            helper.assertFalse(burrow.morning(level), "but no more than that");
        } finally {
            Config.MARMOT_PUP_CHANCE.set(before);
        }
        List<MarmotEntity> out = burrow.releaseAll(level).stream().map(MarmotEntity.class::cast).toList();
        helper.assertTrue(out.stream().filter(MarmotEntity::isBaby).count() == 3 && out.stream().allMatch(marmot -> marmot.coatName().equals("hoary")),
                "and they take after their parents");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- the snow leopard

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 1500)
    public static void aSnowLeopardStalksASheepAndSprings(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        HighAndDryYard.ground(helper, Blocks.GRASS_BLOCK);
        Sheep sheep = helper.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(12, 1, 8));
        SnowLeopardEntity leopard = helper.spawn(CragAnimals.SNOW_LEOPARD.get(), new BlockPos(12, 1, 19));
        boolean[] stalked = new boolean[1];
        helper.onEachTick(() -> stalked[0] |= leopard.isStalking());
        helper.succeedWhen(() -> {
            helper.assertTrue(leopard.kills() == 1 && !sheep.isAlive(), "it should take the sheep, " + AnimalWatch.whatItIsDoing(helper, leopard)
                    + ", having sprung " + leopard.pounces() + " times");
            helper.assertTrue(stalked[0] && leopard.pounces() >= 1, "creeping up on it, and springing");
            helper.assertFalse(leopard.hunts(), "that's it for now");
            // For three days.
            long today = Badgers.dayOf(level);
            helper.assertFalse(leopardThatKilled(helper, today - 2).hunts(), "two days later it isn't hungry yet");
            helper.assertTrue(leopardThatKilled(helper, today - 3).hunts(), "and the day after it is");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = NIGHT)
    public static void whatASnowLeopardHuntsAndWhatStopsIt(GameTestHelper helper) {
        HighAndDryYard.ground(helper, Blocks.GRASS_BLOCK);
        SnowLeopardEntity still = helper.spawnWithNoFreeWill(CragAnimals.SNOW_LEOPARD.get(), new BlockPos(3, 1, 3));
        Sheep sheep = helper.spawnWithNoFreeWill(EntityType.SHEEP, MIDDLE);
        for (Mob prey : List.of(sheep, helper.spawnWithNoFreeWill(CragAnimals.BIGHORN.get(), new BlockPos(20, 1, 3)),
                helper.spawnWithNoFreeWill(CragAnimals.MOUNTAIN_GOAT.get(), new BlockPos(20, 1, 5)),
                helper.spawnWithNoFreeWill(CragAnimals.MARMOT.get(), new BlockPos(20, 1, 7)))) {
            helper.assertTrue(still.isPrey(prey), "it hunts " + prey.getName().getString());
            prey.setCustomName(Component.literal("Clover"));
            helper.assertFalse(still.isPrey(prey), "but not one with a name");
            prey.setCustomName(null);
            if (prey != sheep) {
                prey.discard();
            }
        }
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(20, 1, 9));
        helper.assertFalse(still.isPrey(cow) || still.isPrey(HighAndDryYard.playerAt(helper, new Vec3(5.0, 1.0, 5.0))), "nor cows, nor people");
        cow.discard();

        CragAnimal goat = helper.spawnWithNoFreeWill(CragAnimals.MOUNTAIN_GOAT.get(), new BlockPos(3, 1, 8));
        helper.assertTrue(goat.scares(still), "a mountain goat sees it five blocks off");
        goat.discard();

        HighAndDryYard.ring(helper, MIDDLE, 1, Blocks.OAK_FENCE);
        SnowLeopardEntity leopard = helper.spawn(CragAnimals.SNOW_LEOPARD.get(), new BlockPos(18, 1, 12));
        helper.startSequence().thenExecuteAfter(10, () -> {
            helper.assertTrue(leopard.isInside() || leopard.isLeaping() || leopard.leaper().isBusy()
                    || leopard.findPrey() == sheep && leopard.leapToward(sheep) != null, "it can leap a fence, "
                    + AnimalWatch.whatItIsDoing(helper, leopard));
            leopard.discard();
            HighAndDryYard.ring(helper, MIDDLE, 2, Blocks.OAK_FENCE);
            SnowLeopardEntity another = helper.spawn(CragAnimals.SNOW_LEOPARD.get(), new BlockPos(18, 1, 6));
            another.setOnGround(true);
            helper.assertTrue(another.leapToward(sheep) == null && another.findPrey() == null, "but not one two high");
            helper.assertTrue(sheep.isAlive(), "the sheep's still there");
            cleanUp(helper);
        }).thenSucceed();
    }

    // ---- helpers

    private static BighornEntity ram(GameTestHelper helper, BlockPos pos) {
        BighornEntity ram = helper.spawn(CragAnimals.BIGHORN.get(), pos);
        ram.setRam(true);
        return ram;
    }

    /** A snow leopard whose last kill was on {@code day}. */
    private static SnowLeopardEntity leopardThatKilled(GameTestHelper helper, long day) {
        SnowLeopardEntity leopard = helper.spawnWithNoFreeWill(CragAnimals.SNOW_LEOPARD.get(), new BlockPos(20, 1, 20));
        CompoundTag data = saved(leopard);
        data.putLong("LastKillDay", day);
        leopard.load(data);
        return leopard;
    }
}
