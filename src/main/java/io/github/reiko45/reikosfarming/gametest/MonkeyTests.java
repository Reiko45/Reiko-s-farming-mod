package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.JungleHunterYard.MIDDLE;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.jungle.FruitTableBlockEntity;
import io.github.reiko45.reikosfarming.jungle.Jungles;
import io.github.reiko45.reikosfarming.jungle.MonkeyEntity;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for monkeys: a fruit stolen and eaten up a tree; a Fruit Table and a scarecrow saving the crops, and a fence two high; fruit
 * snatched from a hand; a dog sending them up a tree; one tamed, and picking fruit for its owner; babies, troops and howls; and a
 * night in the trees. They run in a {@link JungleHunterYard}, in batches of their own.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MonkeyTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final String DAY = "monkeys";
    private static final String NIGHT = "monkeys_night";
    /** Up a tree, off the ground: a little under {@link MonkeyEntity#SAFE_HEIGHT}. */
    private static final double UP = MonkeyEntity.SAFE_HEIGHT - 0.2;
    private static long timeBefore;

    private MonkeyTests() {
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        timeBefore = level.getDayTime();
        JungleHunterYard.atTime(level, JungleHunterYard.MORNING);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        JungleHunterYard.atTime(level, timeBefore);
    }

    @BeforeBatch(batch = NIGHT)
    public static void atNight(ServerLevel level) {
        timeBefore = level.getDayTime();
        JungleHunterYard.atTime(level, JungleHunterYard.MIDNIGHT);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        JungleHunterYard.atTime(level, timeBefore);
    }

    // ---- stealing

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 1500)
    public static void aMonkeyStealsABerryAndEatsItUpATree(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        BlockPos bush = new BlockPos(14, 1, 14);
        yard.tree(8, 8, 7);
        ripeBush(yard, bush);
        MonkeyEntity monkey = yard.put(Jungles.MONKEY, new BlockPos(18, 1, 18));
        boolean[] ateUpThere = new boolean[1];

        helper.onEachTick(() -> ateUpThere[0] |= monkey.isEating() && monkey.isClimbing() && yard.height(monkey) >= UP);
        helper.succeedWhen(() -> {
            helper.assertTrue(age(helper, bush) == 1, "it should pick the ripe bush, and leave the bush to grow more, " + yard.doing(monkey));
            helper.assertTrue(monkey.mealsToday() >= 1, "eat a berry, " + yard.doing(monkey));
            helper.assertTrue(ateUpThere[0], "up the tree, " + yard.doing(monkey));
            helper.assertTrue(monkey.getHealth() == monkey.getMaxHealth(), "without pricking itself");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 2400)
    public static void monkeysThatFindEnoughOnAFruitTableLeaveTheCropsAlone(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        BlockPos bush = new BlockPos(16, 1, 16);
        ripeBush(yard, bush);
        yard.set(MIDDLE, Jungles.FRUIT_TABLE.get());
        FruitTableBlockEntity table = helper.getBlockEntity(MIDDLE);
        table.add(new ItemStack(Items.APPLE, 8));
        MonkeyEntity monkey = yard.put(Jungles.MONKEY, new BlockPos(18, 1, 18));

        helper.succeedWhen(() -> {
            helper.assertTrue(monkey.mealsToday() == Jungles.monkeyAppetite(), "it should eat its fill, not " + monkey.mealsToday() + ", "
                    + yard.doing(monkey));
            helper.assertTrue(table.taken() == Jungles.monkeyAppetite() && table.count() == 8 - table.taken(), "all of it off the table: "
                    + table.taken());
            helper.assertTrue(age(helper, bush) == SweetBerryBushBlock.MAX_AGE, "with the ripe bush next to it left alone");
            helper.assertFalse(monkey.isHungry() || monkey.isForaging(), "and that's enough for today");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 1500)
    public static void overAFenceButNotOneTwoHigh(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        ripeBush(yard, MIDDLE);
        yard.fence(2);
        MonkeyEntity outside = yard.put(Jungles.MONKEY, new BlockPos(12, 1, 20));

        helper.startSequence()
                .thenExecuteAfter(250, () -> {
                    helper.assertTrue(age(helper, MIDDLE) == SweetBerryBushBlock.MAX_AGE && outside.mealsToday() == 0,
                            "a fence two high keeps a monkey out, " + yard.doing(outside));
                    outside.discard();
                    for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-3, 1, -3), MIDDLE.offset(3, 1, 3))) {
                        helper.setBlock(pos, Blocks.AIR);
                    }
                    ripeBush(yard, MIDDLE);
                    yard.put(Jungles.MONKEY, new BlockPos(20, 1, 12));
                })
                .thenWaitUntil(() -> helper.assertTrue(age(helper, MIDDLE) == 1, "one block high, and it's over it"))
                .thenExecute(yard::clear)
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 1200)
    public static void aScarecrowKeepsThemOffTheCrops(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        BlockPos scarecrow = new BlockPos(12, 1, 9);
        ripeBush(yard, MIDDLE);
        yard.set(scarecrow, ModRegistries.SCARECROW.get());
        MonkeyEntity monkey = yard.put(Jungles.MONKEY, new BlockPos(12, 1, 18));

        helper.startSequence()
                .thenExecuteAfter(200, () -> {
                    helper.assertTrue(age(helper, MIDDLE) == SweetBerryBushBlock.MAX_AGE && monkey.mealsToday() == 0,
                            "it won't go near a scarecrow, " + yard.doing(monkey));
                    helper.setBlock(scarecrow, Blocks.AIR);
                })
                .thenWaitUntil(() -> helper.assertTrue(age(helper, MIDDLE) == 1, "with the scarecrow gone, it helps itself, " + yard.doing(monkey)))
                .thenExecute(yard::clear)
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 800)
    public static void aMonkeySnatchesFruitFromAHandButNotFromSomebodyCrouching(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        ItemStack apples = new ItemStack(Items.APPLE, 3);
        FakePlayer somebody = yard.person(MIDDLE, apples);
        somebody.setPose(Pose.CROUCHING);
        MonkeyEntity monkey = yard.put(Jungles.MONKEY, new BlockPos(12, 1, 17));

        helper.startSequence()
                .thenExecuteAfter(120, () -> {
                    helper.assertTrue(apples.getCount() == 3 && monkey.getCarried().isEmpty(), "it takes nothing from somebody crouching");
                    helper.assertTrue(monkey.distanceTo(somebody) < 4.0F, "though it comes up for a look, " + yard.doing(monkey));
                    somebody.setPose(Pose.STANDING);
                })
                .thenWaitUntil(() -> helper.assertTrue(apples.getCount() == 2, "standing up, they've one apple less, " + yard.doing(monkey)))
                .thenExecute(() -> {
                    helper.assertTrue(monkey.getCarried().is(Items.APPLE) && monkey.getCarried().getCount() == 1, "and the monkey has it");
                    helper.assertFalse(monkey.isForaging(), "it won't be back for another just yet");
                    yard.clear();
                })
                .thenSucceed();
    }

    // ---- fear

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 1200)
    public static void aDogSendsAMonkeyUpATreeTillItsGone(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.tree(8, 8, 7);
        MonkeyEntity monkey = yard.put(Jungles.MONKEY, new BlockPos(11, 1, 11));
        LivingEntity dog = yard.still(FarmDogs.ENTITY, new BlockPos(14, 1, 14));
        helper.assertTrue(monkey.isScary(dog) && Jungles.MONKEY.get().is(FarmDogs.CHASES), "a Farm Dog scares monkeys, and chases them");

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(monkey.isClimbing() && yard.height(monkey) >= UP, "up the tree with it, " + yard.doing(monkey)))
                .thenExecuteAfter(100, () -> {
                    helper.assertTrue(monkey.isClimbing() && yard.height(monkey) >= UP, "where it holds on, " + yard.doing(monkey));
                    dog.discard();
                })
                .thenWaitUntil(() -> helper.assertTrue(monkey.onGround() && yard.height(monkey) < 0.6, "till the dog's gone, " + yard.doing(monkey)))
                .thenExecute(() -> {
                    helper.assertTrue(monkey.getHealth() == monkey.getMaxHealth() && !monkey.isNoGravity(), "and it comes down none the worse");
                    yard.clear();
                })
                .thenSucceed();
    }

    // ---- friends

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void fedFruitAMonkeyIsWonOver(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        MonkeyEntity monkey = yard.still(Jungles.MONKEY, MIDDLE);
        ItemStack apples = new ItemStack(Items.APPLE, 64);
        FakePlayer friend = yard.person(MIDDLE.north(), apples);
        helper.assertTrue(monkey.isForaging(), "a wild one's after fruit");
        for (int i = 0; i < 64 && !monkey.isTame(); i++) {
            monkey.mobInteract(friend, InteractionHand.MAIN_HAND);
        }
        helper.assertTrue(monkey.isTame() && monkey.isOwnedBy(friend), "with enough apples it's theirs");
        helper.assertTrue(monkey.mealsToday() == 64 - apples.getCount(), "having eaten every one: " + monkey.mealsToday());
        helper.assertFalse(monkey.isForaging(), "it doesn't steal any more");

        friend.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        monkey.mobInteract(friend, InteractionHand.MAIN_HAND);
        helper.assertTrue(monkey.isOrderedToSit(), "it sits when it's told");
        monkey.mobInteract(friend, InteractionHand.MAIN_HAND);
        helper.assertFalse(monkey.isOrderedToSit(), "and gets up again");

        MonkeyEntity thief = yard.still(Jungles.MONKEY, new BlockPos(16, 1, 12));
        thief.carry(new ItemStack(Items.APPLE));
        thief.hurt(yard.level.damageSources().playerAttack(friend), 1.0F);
        helper.assertTrue(thief.getCarried().isEmpty() && yard.lying(Items.APPLE) == 1, "caught red-handed, one lets go of what it stole");
        yard.done();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 800)
    public static void aTameMonkeyPicksFruitForItsOwner(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        BlockPos bush = new BlockPos(17, 1, 12);
        ripeBush(yard, bush);
        FakePlayer owner = yard.person(MIDDLE, ItemStack.EMPTY);
        MonkeyEntity monkey = yard.put(Jungles.MONKEY, new BlockPos(12, 1, 15));
        monkey.befriend(owner);

        helper.succeedWhen(() -> {
            helper.assertTrue(age(helper, bush) == 1, "it should pick the ripe bush near its owner, " + yard.doing(monkey));
            helper.assertTrue(yard.level.getEntitiesOfClass(ItemEntity.class, new AABB(yard.abs(MIDDLE)).inflate(3.0),
                    item -> item.getItem().is(Items.SWEET_BERRIES)).size() > 0, "and toss them the berries");
            helper.assertTrue(monkey.getCarried().isEmpty() && monkey.mealsToday() == 0, "keeping none for itself");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 400)
    public static void aTroopIsOneKindAndABabyRidesOnItsMother(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        ServerLevel level = yard.level;
        SpawnGroupData group = null;
        MonkeyEntity.Kind kind = null;
        for (int i = 0; i < 4; i++) {
            MonkeyEntity one = Jungles.MONKEY.get().create(level);
            helper.assertTrue(one != null, "a monkey can be made");
            group = one.finalizeSpawn(level, level.getCurrentDifficultyAt(yard.abs(MIDDLE)), MobSpawnType.NATURAL, group);
            helper.assertTrue(kind == null || kind == one.getKind(), "a troop is all one kind");
            kind = one.getKind();
        }

        MonkeyEntity mother = yard.still(Jungles.MONKEY, MIDDLE);
        mother.setKind(MonkeyEntity.Kind.HOWLER);
        mother.howl();
        helper.assertTrue(mother.isHowling(), "a howler howls");
        MonkeyEntity baby = (MonkeyEntity) mother.getBreedOffspring(level, mother);
        helper.assertTrue(baby != null && baby.getKind() == MonkeyEntity.Kind.HOWLER, "its baby's a howler too");
        baby.setBaby(true);
        baby.moveTo(mother.getX() + 0.6, mother.getY(), mother.getZ(), 0.0F, 0.0F);
        level.addFreshEntity(baby);
        yard.mind(baby);

        MonkeyEntity spider = yard.still(Jungles.MONKEY, new BlockPos(18, 1, 18));
        spider.setKind(MonkeyEntity.Kind.SPIDER);
        spider.carry(new ItemStack(Items.MELON_SLICE));
        spider.countMeal();
        CompoundTag saved = new CompoundTag();
        spider.saveWithoutId(saved);
        MonkeyEntity copy = Jungles.MONKEY.get().create(level);
        helper.assertTrue(copy != null, "a monkey can be made");
        copy.load(saved);
        helper.assertTrue(copy.getKind() == MonkeyEntity.Kind.SPIDER && copy.getCarried().is(Items.MELON_SLICE) && copy.mealsToday() == 1,
                "it's the same monkey after it's been saved");

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(baby.getVehicle() == mother, "the baby climbs on its mother's back"))
                .thenWaitUntil(() -> helper.assertFalse(mother.isHowling(), "and the howl's soon over"))
                .thenExecute(() -> baby.setAge(-100))
                .thenWaitUntil(() -> helper.assertTrue(baby.getVehicle() == null, "bigger, it goes on its own feet"))
                .thenExecute(yard::clear)
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true, timeoutTicks = 1200)
    public static void aTroopSleepsInATree(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.tree(9, 9, 7);
        BlockPos bush = new BlockPos(15, 1, 15);
        ripeBush(yard, bush);
        MonkeyEntity one = yard.put(Jungles.MONKEY, new BlockPos(13, 1, 12));
        MonkeyEntity two = yard.put(Jungles.MONKEY, new BlockPos(12, 1, 14));

        helper.succeedWhen(() -> {
            for (MonkeyEntity monkey : new MonkeyEntity[] {one, two}) {
                helper.assertTrue(monkey.isAsleep() && yard.height(monkey) >= UP, "both should be asleep up the tree, " + yard.doing(monkey));
            }
            helper.assertTrue(age(helper, bush) == SweetBerryBushBlock.MAX_AGE && one.mealsToday() == 0, "nobody steals at night");
            yard.clear();
        });
    }

    // ---- helpers

    private static void ripeBush(JungleHunterYard yard, BlockPos pos) {
        yard.set(pos, Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(SweetBerryBushBlock.AGE, SweetBerryBushBlock.MAX_AGE));
    }

    /** How far the berry bush at {@code pos} has grown: 3 when it's ripe, 1 when it's been picked. */
    private static int age(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockState(pos).getValue(SweetBerryBushBlock.AGE);
    }
}
