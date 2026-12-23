package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.ape.ApeNestBlock;
import io.github.reiko45.reikosfarming.ape.Apes;
import io.github.reiko45.reikosfarming.ape.ChimpanzeeEntity;
import io.github.reiko45.reikosfarming.ape.GorillaEntity;
import io.github.reiko45.reikosfarming.ape.LemurEntity;
import io.github.reiko45.reikosfarming.ape.OrangutanEntity;
import io.github.reiko45.reikosfarming.ape.PrimateEntity;
import io.github.reiko45.reikosfarming.ape.PrimateEntity.Action;
import io.github.reiko45.reikosfarming.bees.Pollination;
import io.github.reiko45.reikosfarming.guinea.Ticks;
import io.github.reiko45.reikosfarming.plains.TermiteMoundBlock;
import io.github.reiko45.reikosfarming.rainforest.Rainforest;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for gorillas, chimpanzees, orangutans and ring-tailed lemurs: a silverback's temper, and what he does for people he trusts; a
 * troop won over with one of them; nests; a chimpanzee's stick, and the ticks it picks off a cow; an orangutan copying a harvest and
 * sitting out the rain; lemurs in the sun, at their stink fights, on the lookout and in the flowers; babies on their mothers' backs; and
 * saving it all.
 *
 * <p>They run in a {@link JungleHunterYard}, in batches of their own for the time of day and the weather.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ApeTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final String DAY = "apes";
    private static final String SUNRISE = "apes_sunrise";
    private static final String RAIN = "apes_rain";
    private static final String NIGHT = "apes_night";
    private static final BlockPos MIDDLE = JungleHunterYard.MIDDLE;
    private static long timeBefore;

    private ApeTests() {
    }

    private static void begin(ServerLevel level, long time) {
        timeBefore = level.getDayTime();
        JungleHunterYard.atTime(level, time);
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        begin(level, 4000L);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        JungleHunterYard.atTime(level, timeBefore);
    }

    @BeforeBatch(batch = SUNRISE)
    public static void atSunrise(ServerLevel level) {
        begin(level, 1000L);
    }

    @AfterBatch(batch = SUNRISE)
    public static void afterSunrise(ServerLevel level) {
        JungleHunterYard.atTime(level, timeBefore);
    }

    @BeforeBatch(batch = RAIN)
    public static void inTheRain(ServerLevel level) {
        begin(level, 4000L);
        level.setWeatherParameters(0, 6000, true, false);
        level.setRainLevel(1.0F);
    }

    @AfterBatch(batch = RAIN)
    public static void afterTheRain(ServerLevel level) {
        JungleHunterYard.atTime(level, timeBefore);
    }

    @BeforeBatch(batch = NIGHT)
    public static void atNight(ServerLevel level) {
        begin(level, JungleHunterYard.MIDNIGHT);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        JungleHunterYard.atTime(level, timeBefore);
    }

    // ---- gorillas

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 1200)
    public static void aSilverbackWarnsThenBluffsThenMeansIt(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        FakePlayer somebody = yard.person(new BlockPos(12, 1, 8), ItemStack.EMPTY);
        GorillaEntity gorilla = yard.put(Apes.GORILLA, new BlockPos(12, 1, 13));
        gorilla.setMale(true);
        // after the bluff he'd now and then stroll off, and not come near them again in time
        gorilla.goalSelector.removeAllGoals(goal -> goal instanceof RandomStrollGoal);
        boolean[] beat = new boolean[1];
        int[] bluffsBefore = {-1};

        helper.onEachTick(() -> {
            beat[0] |= gorilla.getAction() == Action.BEAT;
            if (bluffsBefore[0] < 0 && gorilla.getTarget() == somebody) {
                bluffsBefore[0] = gorilla.bluffs();
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(gorilla.beats() >= 1 && beat[0], "he should beat his chest at somebody that close, " + yard.doing(gorilla));
            helper.assertTrue(gorilla.bluffs() >= 1, "charge, and pull up short, " + yard.doing(gorilla));
            helper.assertTrue(bluffsBefore[0] == 1, "and the second time go for them, after " + bluffsBefore[0] + " bluffs, " + yard.doing(gorilla));
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void whatASilverbackMinds(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        GorillaEntity gorilla = yard.still(Apes.GORILLA, new BlockPos(5, 1, 12));
        FakePlayer somebody = yard.person(new BlockPos(9, 1, 12), ItemStack.EMPTY);
        List<Player> them = List.of(somebody);
        gorilla.setMale(false);
        helper.assertTrue(gorilla.tooClose(them) == null, "a female leaves it to him");
        gorilla.setMale(true);
        helper.assertTrue(gorilla.isSilverback() && gorilla.tooClose(them) == somebody, "four blocks off is too close");
        somebody.setPose(Pose.CROUCHING);
        helper.assertTrue(gorilla.tooClose(them) == null, "crouching, they're no threat");
        somebody.setPose(Pose.STANDING);
        somebody.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BAMBOO));
        helper.assertTrue(gorilla.tooClose(them) == null, "nor with bamboo for him");
        somebody.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

        Vec3 far = Vec3.atBottomCenterOf(yard.abs(new BlockPos(17, 1, 12)));
        somebody.setPos(far);
        helper.assertTrue(gorilla.tooClose(them) == null, "twelve blocks off is fine");
        GorillaEntity baby = yard.still(Apes.GORILLA, new BlockPos(13, 1, 12));
        baby.setAge(-24000);
        helper.assertTrue(gorilla.tooClose(them) == somebody, "but not that near a baby");
        gorilla.setTrusting(true);
        helper.assertTrue(gorilla.tooClose(them) == null, "once he trusts people he doesn't mind them");
        yard.done();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void hurtOneAndTheSilverbackComesForYou(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        GorillaEntity back = yard.still(Apes.GORILLA, new BlockPos(6, 1, 6));
        back.setMale(true);
        GorillaEntity female = yard.still(Apes.GORILLA, new BlockPos(12, 1, 12));
        female.setMale(false);
        FakePlayer somebody = yard.person(new BlockPos(14, 1, 12), ItemStack.EMPTY);
        female.hurt(yard.level.damageSources().playerAttack(somebody), 1.0F);
        helper.assertTrue(back.getTarget() == somebody, "he goes for whoever hurt her");
        helper.assertTrue(female.getTarget() == null && female.isAlarmed() && !back.isAlarmed(), "she runs, and he doesn't");
        yard.done();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 900)
    public static void aSilverbackThatTrustsYouSeesAWolfOff(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        Mob wolf = yard.put(() -> EntityType.WOLF, new BlockPos(20, 1, 12));
        GorillaEntity gorilla = yard.put(Apes.GORILLA, new BlockPos(5, 1, 12));
        gorilla.setMale(true);
        helper.assertTrue(gorilla.intruder() == null, "a wild one only minds what comes near");
        gorilla.setTrusting(true);
        helper.assertTrue(gorilla.intruder() == wolf, "this one keeps an eye on the whole place");

        helper.succeedWhen(() -> {
            helper.assertTrue(gorilla.seenOff() == 1, "he should run at the wolf, " + yard.doing(gorilla));
            helper.assertTrue(gorilla.getAction() == Action.BEAT, "and beat his chest after it");
            helper.assertTrue(wolf.isAlive() && wolf.getHealth() == wolf.getMaxHealth(), "without laying a hand on it");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void aFamilyHasOneSilverback(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        SpawnGroupData group = null;
        List<GorillaEntity> family = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            GorillaEntity one = yard.still(Apes.GORILLA, new BlockPos(4 + i * 3, 1, 12));
            group = one.finalizeSpawn(yard.level, yard.level.getCurrentDifficultyAt(one.blockPosition()), MobSpawnType.NATURAL, group);
            one.setAge(0);
            family.add(one);
        }
        helper.assertTrue(family.stream().filter(GorillaEntity::isSilverback).count() == 1 && family.getFirst().isSilverback(), "one, and he's first");
        helper.assertTrue(family.stream().map(GorillaEntity::getCoat).distinct().count() == 1, "all of one colour");
        helper.assertTrue(family.get(3).leader() == family.getFirst() && family.get(3).troop().size() == 4, "and they follow him");
        yard.done();
    }

    // ---- trust

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void winOneOverAndTheTroopTrustsYou(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        ChimpanzeeEntity one = yard.still(Apes.CHIMPANZEE, MIDDLE);
        ChimpanzeeEntity other = yard.still(Apes.CHIMPANZEE, new BlockPos(20, 1, 12));
        OrangutanEntity ape = yard.still(Apes.ORANGUTAN, new BlockPos(12, 1, 18));
        ItemStack termites = new ItemStack(Rainforest.TERMITES.get(), 64);
        FakePlayer friend = yard.person(MIDDLE.north(2), termites);
        helper.assertFalse(one.canBeLeashed() || one.canFallInLove(), "a wild one won't be led, or bred");
        for (int i = 0; i < 64 && !one.isTrusting(); i++) {
            one.mobInteract(friend, InteractionHand.MAIN_HAND);
        }
        helper.assertTrue(one.isTrusting() && termites.getCount() < 64, "fed by hand it comes round");
        helper.assertTrue(other.isTrusting(), "and the rest of its troop with it");
        helper.assertFalse(ape.isTrusting(), "but nobody else");
        helper.assertTrue(one.canBeLeashed() && one.isPersistenceRequired(), "it can be led, and it'll stay");

        for (ChimpanzeeEntity chimp : List.of(one, other)) {
            chimp.mobInteract(friend, InteractionHand.MAIN_HAND);
            helper.assertTrue(chimp.isInLove(), "fed again, it's in love");
        }
        helper.assertTrue(one.getBreedOffspring(yard.level, other) instanceof ChimpanzeeEntity baby && baby.isTrusting(), "their baby trusts people from the start");
        yard.done();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 400)
    public static void aBabyRidesOnItsMothersBack(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        List<PrimateEntity> babies = new ArrayList<>();
        List<PrimateEntity> mothers = new ArrayList<>();
        int x = 4;
        for (EntityType<? extends PrimateEntity> kind : List.of(Apes.GORILLA.get(), Apes.CHIMPANZEE.get(), Apes.ORANGUTAN.get(), Apes.LEMUR.get())) {
            PrimateEntity mother = yard.still(kind, new BlockPos(x, 1, 12));
            mother.setMale(false);
            mothers.add(mother);
            PrimateEntity baby = yard.still(kind, new BlockPos(x, 1, 13));
            baby.setAge(-24000);
            babies.add(baby);
            x += 5;
        }

        helper.startSequence()
                .thenWaitUntil(() -> {
                    for (int i = 0; i < babies.size(); i++) {
                        helper.assertTrue(babies.get(i).getVehicle() == mothers.get(i), "the baby " + babies.get(i) + " should be on its mother's back");
                    }
                })
                .thenExecute(() -> babies.forEach(baby -> baby.setAge(-100)))
                .thenWaitUntil(() -> helper.assertTrue(babies.stream().noneMatch(PrimateEntity::isPassenger), "nearly grown, they walk"))
                .thenExecute(yard::clear)
                .thenSucceed();
    }

    // ---- nests

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true, timeoutTicks = 1200)
    public static void anApeMakesANestToSleepIn(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        List<PrimateEntity> apes = List.of(yard.put(Apes.CHIMPANZEE, new BlockPos(6, 1, 6)), yard.put(Apes.ORANGUTAN, new BlockPos(18, 1, 18)),
                yard.put(Apes.GORILLA, new BlockPos(18, 1, 6)));

        helper.startSequence()
                .thenWaitUntil(() -> {
                    for (PrimateEntity ape : apes) {
                        helper.assertTrue(ape.isAsleep(), "it should be asleep by now, " + yard.doing(ape));
                        helper.assertTrue(yard.level.getBlockState(ape.blockPosition()).is(Apes.NEST.get()), "in a nest, " + yard.doing(ape));
                        helper.assertTrue(ApeNestBlock.isSleptIn(yard.level, ape.blockPosition()), "that's taken");
                    }
                })
                .thenExecute(() -> apes.getFirst().hurt(yard.level.damageSources().generic(), 1.0F))
                .thenWaitUntil(() -> helper.assertFalse(apes.getFirst().isAsleep(), "a blow wakes it"))
                .thenExecute(yard::clear)
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void aNestRotsAwayAndSomethingMayComeUp(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        ServerLevel level = yard.level;
        BlockPos at = yard.abs(MIDDLE);
        int sprouts = 0;
        for (int i = 0; i < 60; i++) {
            yard.set(MIDDLE, Apes.NEST.get());
            for (int age = 1; age <= ApeNestBlock.WITHERED; age++) {
                ApeNestBlock.rot(level.getBlockState(at), level, at, level.getRandom());
                helper.assertBlockProperty(MIDDLE, ApeNestBlock.AGE, age);
            }
            ApeNestBlock.rot(level.getBlockState(at), level, at, level.getRandom());
            BlockState after = level.getBlockState(at);
            helper.assertTrue(after.isAir() || after.is(Apes.NEST_SPROUTS), "it's gone, not " + after);
            sprouts += after.isAir() ? 0 : 1;
        }
        // 35% of the time: never and always are each less likely than one in a hundred billion.
        helper.assertTrue(sprouts > 0 && sprouts < 60, "something should come up now and then, not " + sprouts + " times in 60");
        yard.done();
    }

    // ---- chimpanzees

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 1200)
    public static void aChimpanzeeWithAStickFishesTermitesForYou(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.mound(MIDDLE);
        ItemStack sticks = new ItemStack(Items.STICK, 2);
        FakePlayer friend = yard.person(new BlockPos(17, 1, 12), sticks);
        ChimpanzeeEntity chimp = yard.put(Apes.CHIMPANZEE, new BlockPos(16, 1, 14));
        chimp.setTrusting(true);
        chimp.mobInteract(friend, InteractionHand.MAIN_HAND);
        helper.assertTrue(chimp.stick() == ChimpanzeeEntity.STICK_USES && sticks.getCount() == 1, "it takes a stick");
        chimp.mobInteract(friend, InteractionHand.MAIN_HAND);
        helper.assertTrue(sticks.getCount() == 1, "one's enough");
        boolean[] sat = new boolean[1];

        helper.onEachTick(() -> sat[0] |= chimp.getAction() == Action.FISH && chimp.getCarried().is(Items.STICK));
        helper.succeedWhen(() -> {
            helper.assertTrue(chimp.caught() == TermiteMoundBlock.FULL, "it should fish the mound empty, not " + chimp.caught() + ", " + yard.doing(chimp));
            helper.assertTrue(sat[0], "sat by it with its stick");
            helper.assertTrue(TermiteMoundBlock.termites(yard.level, yard.abs(MIDDLE)) == 0, "there's nothing left in it");
            helper.assertTrue(yard.lying(Rainforest.TERMITES.get()) == TermiteMoundBlock.FULL, "it's all yours");
            helper.assertTrue(chimp.stick() == ChimpanzeeEntity.STICK_USES - TermiteMoundBlock.FULL, "and the stick's good for more");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 1200)
    public static void aWildChimpanzeeBreaksOffATwigAndEatsWhatItCatches(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        ChimpanzeeEntity chimp = yard.put(Apes.CHIMPANZEE, new BlockPos(16, 1, 14));
        helper.assertFalse(chimp.findTwig(), "with no leaves about there are no twigs");
        yard.leaves(new BlockPos(18, 3, 16));
        yard.mound(MIDDLE);

        helper.succeedWhen(() -> {
            helper.assertTrue(chimp.caught() >= 1, "it should make itself a stick and go fishing, " + yard.doing(chimp));
            helper.assertTrue(yard.lying(Rainforest.TERMITES.get()) == 0, "it keeps them for itself");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 2400)
    public static void aChimpanzeePicksTheTicksOffACow(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        Cow cow = yard.still(EntityType.COW, MIDDLE);
        helper.assertTrue(Ticks.infest(cow) && Ticks.hasTicks(cow), "the cow has ticks");
        ChimpanzeeEntity chimp = yard.put(Apes.CHIMPANZEE, new BlockPos(17, 1, 12));
        chimp.setTrusting(true);

        helper.succeedWhen(() -> {
            helper.assertFalse(Ticks.hasTicks(cow), "it should go through her coat, " + yard.doing(chimp));
            helper.assertTrue(chimp.groomed() == 1, "just the once");
            yard.clear();
        });
    }

    // ---- orangutans

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 900)
    public static void anOrangutanCopiesYourHarvest(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        CropBlock wheat = (CropBlock) Blocks.WHEAT;
        for (int x = 10; x <= 14; x++) {
            yard.set(new BlockPos(x, 0, 12), Blocks.FARMLAND);
            yard.set(new BlockPos(x, 1, 12), wheat.getStateForAge(wheat.getMaxAge()));
        }
        FakePlayer farmer = yard.person(new BlockPos(10, 1, 14), ItemStack.EMPTY);
        OrangutanEntity ape = yard.put(Apes.ORANGUTAN, new BlockPos(16, 1, 16));
        harvest(yard, farmer, new BlockPos(10, 1, 12));
        helper.assertTrue(ape.copies() == 0, "a wild one takes no notice");
        ape.setTrusting(true);
        harvest(yard, farmer, new BlockPos(11, 1, 12));
        helper.assertTrue(ape.copies() == 1, "one that trusts you was watching");

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(ape.picked() == 1, "it should pick one itself, " + yard.doing(ape)))
                .thenExecute(() -> {
                    int ripe = 0;
                    for (int x = 10; x <= 14; x++) {
                        BlockState state = helper.getBlockState(new BlockPos(x, 1, 12));
                        helper.assertTrue(state.is(wheat), "every one's replanted");
                        ripe += wheat.isMaxAge(state) ? 1 : 0;
                    }
                    helper.assertTrue(ripe == 2, "two harvested by you, one by the ape, two left: " + ripe);
                    helper.assertTrue(yard.lying(Items.WHEAT) >= 3, "and the wheat's yours");
                })
                .thenExecuteAfter(60, () -> {
                    helper.assertTrue(ape.picked() == 1 && ape.copies() == 0, "one for one, and no more");
                    yard.clear();
                })
                .thenSucceed();
    }

    /** Right-clicks the ripe crop at {@code pos}, as a farmer does. */
    private static void harvest(JungleHunterYard yard, FakePlayer farmer, BlockPos pos) {
        BlockPos at = yard.abs(pos);
        var click = new PlayerInteractEvent.RightClickBlock(farmer, InteractionHand.MAIN_HAND, at,
                new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
        NeoForge.EVENT_BUS.post(click);
        yard.helper.assertTrue(click.isCanceled(), "the wheat at " + pos + " is harvested");
    }

    @GameTest(template = YARD, batch = RAIN, skyAccess = true, timeoutTicks = 600)
    public static void anOrangutanSitsOutTheRainUnderALeaf(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        OrangutanEntity ape = yard.put(Apes.ORANGUTAN, MIDDLE);
        helper.succeedWhen(() -> {
            helper.assertTrue(ape.isGettingWet(), "it's out in the rain");
            helper.assertTrue(ape.getAction() == Action.SHELTER && ape.getCarried().is(Items.BIG_DRIPLEAF), "it should hold a leaf over its head, " + yard.doing(ape));
            helper.assertTrue(ape.getAction().isSitting() && ape.getNavigation().isDone(), "sat down");
            yard.clear();
        });
    }

    // ---- lemurs

    @GameTest(template = YARD, batch = SUNRISE, skyAccess = true, timeoutTicks = 600)
    public static void lemursSitInTheMorningSun(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        LemurEntity lemur = yard.put(Apes.LEMUR, MIDDLE);
        helper.assertTrue(LemurEntity.isBasking(yard.level, yard.abs(MIDDLE)), "it's a fine morning");
        helper.succeedWhen(() -> {
            helper.assertTrue(lemur.getAction() == Action.SUN, "it should sit in the sun, " + yard.doing(lemur));
            helper.assertTrue(Math.abs(Mth.wrapDegrees(lemur.yBodyRot + 90.0F)) < 1.0F, "facing east");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 600)
    public static void aStinkFightHurtsNobody(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        LemurEntity one = yard.put(Apes.LEMUR, new BlockPos(10, 1, 12));
        LemurEntity other = yard.put(Apes.LEMUR, new BlockPos(13, 1, 12));
        one.setMale(true);
        other.setMale(true);

        helper.startSequence()
                .thenExecuteAfter(20, () -> one.squareUp(other))
                .thenWaitUntil(() -> helper.assertTrue(one.getAction() == Action.WAFT && other.getAction() == Action.WAFT, "they should waft their tails, "
                        + yard.doing(one)))
                .thenWaitUntil(() -> helper.assertTrue(one.rival() == null && other.rival() == null && one.getAction() != Action.WAFT
                        && other.getAction() != Action.WAFT, "till one gives in, " + yard.doing(other)))
                .thenExecute(() -> {
                    helper.assertTrue(one.fights() == 1 && other.fights() == 1, "one fight");
                    helper.assertTrue(one.getHealth() == one.getMaxHealth() && other.getHealth() == other.getMaxHealth(), "and not a scratch");
                    yard.clear();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 400)
    public static void aTroopThatTrustsYouShowsYouWhatItYapsAt(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        LemurEntity wild = yard.still(Apes.LEMUR, new BlockPos(4, 1, 12));
        Mob near = yard.still(EntityType.CHICKEN, new BlockPos(9, 1, 12));
        helper.assertFalse(wild.isScary(near), "not everything's dangerous");
        near.discard();
        Mob fox = yard.still(EntityType.FOX, new BlockPos(9, 1, 12));
        LemurEntity[] tame = new LemurEntity[1];

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(wild.isAlarmed(), "it should see the fox, " + yard.doing(wild)))
                .thenExecute(() -> {
                    helper.assertFalse(fox.hasEffect(MobEffects.GLOWING), "a wild one keeps it to itself");
                    wild.discard();
                    tame[0] = yard.still(Apes.LEMUR, new BlockPos(14, 1, 12));
                    tame[0].setTrusting(true);
                })
                .thenWaitUntil(() -> helper.assertTrue(tame[0].isAlarmed() && fox.hasEffect(MobEffects.GLOWING), "it should show you the fox"))
                .thenExecute(yard::clear)
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void aLemurPollinatesTheCropsRoundIt(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        BlockPos near = yard.abs(new BlockPos(15, 1, 12));
        BlockPos far = yard.abs(new BlockPos(22, 1, 12));
        helper.assertFalse(Pollination.isPollinated(yard.level, near), "with nobody about there's no pollen");
        LemurEntity lemur = yard.still(Apes.LEMUR, MIDDLE);
        helper.assertTrue(Pollination.isPollinated(yard.level, near), "it goes from flower to flower");
        helper.assertFalse(Pollination.isPollinated(yard.level, far), "but not everywhere");
        lemur.setAsleep(true);
        helper.assertFalse(Pollination.isPollinated(yard.level, near), "nor in its sleep");
        yard.done();
    }

    // ---- saving

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void whatTheyAreIsSaved(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        ChimpanzeeEntity chimp = yard.still(Apes.CHIMPANZEE, MIDDLE);
        chimp.setCoat("grey");
        chimp.setMale(true);
        chimp.setTrusting(true);
        chimp.giveStick();
        ChimpanzeeEntity again = Apes.CHIMPANZEE.get().create(yard.level);
        again.load(chimp.saveWithoutId(new CompoundTag()));
        helper.assertTrue(again.getCoat().equals("grey") && again.isMale() && again.isTrusting(), "its coat, its sex and its trust");
        helper.assertTrue(again.stick() == ChimpanzeeEntity.STICK_USES, "and its stick");
        for (PrimateEntity ape : List.of(chimp, yard.still(Apes.GORILLA, new BlockPos(5, 1, 5)), yard.still(Apes.ORANGUTAN, new BlockPos(5, 1, 9)),
                yard.still(Apes.LEMUR, new BlockPos(5, 1, 14)))) {
            for (String coat : ape.coats()) {
                ape.setCoat(coat);
                helper.assertTrue(ape.getCoat().equals(coat), "a coat called " + coat);
            }
            ape.setCoat("tartan");
            helper.assertTrue(ape.getCoat().equals(ape.coats().getFirst()), "and its usual one if there's no such coat");
        }
        yard.done();
    }
}
