package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.ape.Apes;
import io.github.reiko45.reikosfarming.bigcat.BigCats;
import io.github.reiko45.reikosfarming.capybara.Capybaras;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.plains.Plains;
import io.github.reiko45.reikosfarming.plains.TermiteMoundBlock;
import io.github.reiko45.reikosfarming.rainforest.AnteaterEntity;
import io.github.reiko45.reikosfarming.rainforest.BromeliadBlock;
import io.github.reiko45.reikosfarming.rainforest.DartFrogEntity;
import io.github.reiko45.reikosfarming.rainforest.DartFrogEntity.Kind;
import io.github.reiko45.reikosfarming.rainforest.JaguarEntity;
import io.github.reiko45.reikosfarming.rainforest.Rainforest;
import io.github.reiko45.reikosfarming.rainforest.TapirEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Salmon;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.RandomPatchConfiguration;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the floor of the rainforest: a jaguar's taste for turtles, its bite and its pool; tapirs that plant trees, and hide with
 * their noses out of the water; giant anteaters at termite mounds, on crops, and out of patience; poison dart frogs, their arrows and
 * their tadpoles; the termites in Termite Mounds, and Bromeliads; and where it's all found.
 *
 * <p>They run in a {@link JungleHunterYard}, in batches of their own for the time of day.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RainforestTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final String DAY = "rainforest";
    private static final String NOON = "rainforest_noon";
    private static final String NIGHT = "rainforest_night";
    private static final BlockPos MIDDLE = JungleHunterYard.MIDDLE;
    private static long timeBefore;

    private RainforestTests() {
    }

    private static void begin(ServerLevel level, long time) {
        timeBefore = level.getDayTime();
        JungleHunterYard.atTime(level, time);
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        begin(level, 2500L);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        JungleHunterYard.atTime(level, timeBefore);
    }

    @BeforeBatch(batch = NOON)
    public static void atNoon(ServerLevel level) {
        begin(level, 6000L);
    }

    @AfterBatch(batch = NOON)
    public static void afterNoon(ServerLevel level) {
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

    /** Raises the yard's ground by {@code deep} blocks, but for a pool in the middle of it, five blocks across and that deep. */
    private static void pool(JungleHunterYard yard, int deep) {
        for (int y = 1; y <= deep; y++) {
            for (int x = 0; x < 25; x++) {
                for (int z = 0; z < 25; z++) {
                    boolean wet = Math.abs(x - 12) <= 2 && Math.abs(z - 12) <= 2;
                    yard.set(new BlockPos(x, y, z), wet ? Blocks.WATER : Blocks.DIRT);
                }
            }
        }
    }

    /** Three by three of wheat round {@code middle}, with bugs on the one in the middle. */
    private static void buggyWheat(JungleHunterYard yard, BlockPos middle) {
        CropBlock wheat = (CropBlock) Blocks.WHEAT;
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-1, 0, -1), middle.offset(1, 0, 1))) {
            yard.set(pos.below(), Blocks.FARMLAND);
            yard.set(pos.immutable(), wheat.getStateForAge(3));
        }
        yard.helper.assertTrue(CropDiseases.infect(yard.level, yard.abs(middle), Affliction.PESTS), "the wheat has bugs");
    }

    private static boolean isBuggy(JungleHunterYard yard, BlockPos pos) {
        return CropDiseases.getAffliction(yard.level, yard.abs(pos)) == Affliction.PESTS;
    }

    // ---- jaguars

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true, timeoutTicks = 2400)
    public static void aJaguarGoesInAfterATurtle(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        pool(yard, 1);
        List<Mob> turtles = new ArrayList<>();
        for (int x = 11; x <= 13; x++) {
            Mob turtle = yard.still(EntityType.TURTLE, new BlockPos(x, 1, 12));
            turtle.setHealth(4.0F);
            turtles.add(turtle);
        }
        JaguarEntity jaguar = yard.put(Rainforest.JAGUAR, new BlockPos(12, 2, 20));

        helper.succeedWhen(() -> {
            helper.assertTrue(jaguar.kills() == 1, "it should have a turtle, " + yard.doing(jaguar));
            helper.assertTrue(jaguar.meals() == 1 && !jaguar.isHungry(), "and eat it, " + yard.doing(jaguar));
            helper.assertTrue(turtles.stream().filter(LivingEntity::isAlive).count() == 2, "the others are left in peace");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void whatAJaguarGoesIntoTheWaterFor(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        JaguarEntity jaguar = yard.still(Rainforest.JAGUAR, MIDDLE);
        jaguar.setOnGround(true);
        Salmon salmon = EntityType.SALMON.create(yard.level);
        salmon.moveTo(yard.abs(new BlockPos(8, 1, 8)), 0.0F, 0.0F);
        helper.assertTrue(jaguar.isWaterPrey(salmon), "wild fish are fair game");
        salmon.setFromBucket(true);
        helper.assertFalse(jaguar.isWaterPrey(salmon), "somebody's fish aren't");
        TapirEntity tapir = yard.still(Rainforest.TAPIR, new BlockPos(16, 1, 8));
        helper.assertTrue(jaguar.isWaterPrey(tapir), "a wild tapir is");
        tapir.setTrusting(true);
        helper.assertFalse(jaguar.isWaterPrey(tapir), "one that trusts people isn't");
        Animal capybara = (Animal) yard.still(Capybaras.ENTITY.get(), new BlockPos(16, 1, 16));
        helper.assertTrue(jaguar.isWaterPrey(capybara), "a wild capybara is");
        capybara.setBaby(true);
        helper.assertFalse(jaguar.isWaterPrey(capybara), "a baby might be somebody's");
        helper.assertFalse(jaguar.isWaterPrey(yard.still(EntityType.COW, new BlockPos(8, 1, 16))), "and a cow has nothing to do with water");

        Mob one = yard.still(EntityType.TURTLE, new BlockPos(5, 1, 12));
        yard.still(EntityType.TURTLE, new BlockPos(4, 1, 14));
        helper.assertTrue(jaguar.isWaterPrey(one) && jaguar.findPrey() == null, "two turtles are left to make more");
        yard.still(EntityType.TURTLE, new BlockPos(4, 1, 10));
        helper.assertTrue(jaguar.findPrey() == one, "of three it takes the nearest");

        float before = one.getHealth();
        jaguar.strike(one);
        helper.assertTrue(Math.abs(before - one.getHealth() - 20.0F) < 0.1F, "it bites right through the shell, not " + (before - one.getHealth()));
        Mob golem = yard.still(EntityType.IRON_GOLEM, new BlockPos(20, 1, 12));
        before = golem.getHealth();
        jaguar.strike(golem);
        helper.assertTrue(Math.abs(before - golem.getHealth() - 10.0F) < 0.1F, "twice as hard as on land, not " + (before - golem.getHealth()));
        yard.done();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 1200)
    public static void aJaguarSleepsInAPool(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        pool(yard, 1);
        JaguarEntity jaguar = yard.put(Rainforest.JAGUAR, new BlockPos(12, 2, 18));
        helper.succeedWhen(() -> {
            helper.assertTrue(jaguar.isAsleep(), "it should lie down for the day, " + yard.doing(jaguar));
            helper.assertTrue(jaguar.isInWater(), "in the pool, " + yard.doing(jaguar));
            yard.clear();
        });
    }

    // ---- tapirs

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void aTapirPlantsTheTreeItsFruitCameFrom(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        TapirEntity tapir = yard.still(Rainforest.TAPIR, MIDDLE);
        helper.assertFalse(tapir.isFull(), "it hasn't had anything");
        tapir.swallow(new ItemStack(Items.APPLE));
        tapir.swallow(new ItemStack(Items.MELON_SLICE));
        helper.assertTrue(tapir.isFull() && tapir.getSwallowed().is(Items.APPLE), "what matters is the fruit with a tree in it");

        TapirEntity saved = Rainforest.TAPIR.get().create(yard.level);
        saved.load(tapir.saveWithoutId(new CompoundTag()));
        helper.assertTrue(saved.isFull() && saved.getSwallowed().is(Items.APPLE) && saved.getCoat().equals(tapir.getCoat()), "and it's saved");

        BlockPos at = tapir.leaveSeed(yard.level);
        helper.assertTrue(at != null && yard.level.getBlockState(at).is(Blocks.OAK_SAPLING) && tapir.planted() == 1, "an oak comes up out of an apple");
        helper.assertTrue(yard.lying(Composting.MANURE.get()) == 1, "with something to grow on");
        yard.level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());

        tapir.swallow(new ItemStack(Items.MELON_SLICE));
        helper.assertTrue(tapir.leaveSeed(yard.level) == null && tapir.planted() == 1, "there's no tree in a melon");
        helper.assertTrue(yard.lying(Composting.MANURE.get()) == 2, "just the manure");
        yard.done();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 600)
    public static void aTapirEatsFallenFruit(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        TapirEntity tapir = yard.put(Rainforest.TAPIR, new BlockPos(17, 1, 12));
        helper.spawnItem(Items.APPLE, new Vec3(12.5, 1.0, 12.5));
        helper.spawnItem(Items.STICK, new Vec3(14.5, 1.0, 12.5));
        helper.succeedWhen(() -> {
            helper.assertTrue(tapir.isFull() && tapir.getSwallowed().is(Items.APPLE), "it should have the apple, " + yard.doing(tapir));
            helper.assertTrue(yard.lying(Items.APPLE) == 0 && yard.lying(Items.STICK) == 1, "and nothing else");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 1500)
    public static void aFrightenedTapirHidesWithItsNoseOut(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        pool(yard, 2);
        TapirEntity tapir = yard.put(Rainforest.TAPIR, new BlockPos(12, 3, 19));
        helper.startSequence()
                .thenExecuteAfter(10, () -> tapir.startle(Vec3.atBottomCenterOf(yard.abs(new BlockPos(12, 3, 23))), 100))
                .thenWaitUntil(() -> helper.assertTrue(tapir.isSnorkeling() && tapir.isInWater(), "it should go under, " + yard.doing(tapir)))
                .thenWaitUntil(() -> {
                    helper.assertFalse(tapir.isSnorkeling(), "it should come up when all's quiet, " + yard.doing(tapir));
                    helper.assertTrue(tapir.isAlive() && tapir.getHealth() == tapir.getMaxHealth(), "none the worse for it");
                })
                .thenExecute(yard::clear)
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = NOON, skyAccess = true, timeoutTicks = 1200)
    public static void aTapirDozesThroughTheMiddleOfTheDay(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        TapirEntity tapir = yard.put(Rainforest.TAPIR, MIDDLE);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(tapir.isAsleep(), "it should have its nap, " + yard.doing(tapir)))
                .thenExecute(() -> tapir.startle(Vec3.atBottomCenterOf(yard.abs(new BlockPos(5, 1, 5))), 100))
                .thenExecuteAfter(5, () -> {
                    helper.assertTrue(!tapir.isAsleep() && tapir.isFleeing(), "a fright wakes it");
                    yard.clear();
                })
                .thenSucceed();
    }

    // ---- giant anteaters

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 1200)
    public static void anAnteaterLapsUpAMound(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.mound(MIDDLE);
        AnteaterEntity anteater = yard.put(Rainforest.GIANT_ANTEATER, new BlockPos(18, 1, 14));
        anteater.setHealth(20.0F);
        boolean[] lapped = new boolean[1];
        helper.onEachTick(() -> lapped[0] |= anteater.isLapping());
        helper.succeedWhen(() -> {
            helper.assertTrue(anteater.laps() == TermiteMoundBlock.FULL && lapped[0], "it should lap them all up, " + yard.doing(anteater));
            helper.assertTrue(TermiteMoundBlock.termites(yard.level, yard.abs(MIDDLE)) == 0, "there's nobody home now");
            helper.assertTrue(helper.getBlockState(MIDDLE).is(Plains.TERMITE_MOUND.get()), "but the mound still stands");
            helper.assertTrue(anteater.getHealth() > 24.0F && !anteater.isLapping(), "and the anteater's had enough");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 900)
    public static void anAnteaterLicksTheBugsOffACrop(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        buggyWheat(yard, MIDDLE);
        AnteaterEntity anteater = yard.put(Rainforest.GIANT_ANTEATER, new BlockPos(18, 1, 12));
        helper.succeedWhen(() -> {
            helper.assertTrue(!isBuggy(yard, MIDDLE) && anteater.cropsCleaned() == 1, "it should clean the wheat, " + yard.doing(anteater));
            helper.assertBlockPresent(Blocks.WHEAT, MIDDLE);
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 900)
    public static void silverfishAreJustBigTermites(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        Mob silverfish = yard.still(EntityType.SILVERFISH, MIDDLE);
        AnteaterEntity anteater = yard.put(Rainforest.GIANT_ANTEATER, new BlockPos(17, 1, 12));
        helper.assertTrue(anteater.isVermin(silverfish) && !anteater.isVermin(yard.still(EntityType.CHICKEN, new BlockPos(4, 1, 4))), "it knows its dinner");
        helper.succeedWhen(() -> {
            helper.assertTrue(!silverfish.isAlive() && anteater.verminEaten() == 1, "it should eat the silverfish, " + yard.doing(anteater));
            helper.assertTrue(anteater.getTarget() == null, "and be done with it");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 600)
    public static void anAnteatersOpenArmsAreNoHug(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        AnteaterEntity anteater = yard.put(Rainforest.GIANT_ANTEATER, MIDDLE);
        FakePlayer somebody = yard.person(new BlockPos(12, 1, 15), ItemStack.EMPTY);
        AnteaterEntity tame = yard.still(Rainforest.GIANT_ANTEATER, new BlockPos(12, 1, 18));
        tame.setTrusting(true);
        helper.assertTrue(anteater.tooClose(List.of(somebody)) == somebody && tame.tooClose(List.of(somebody)) == null, "only a wild one minds");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(anteater.isWarning(), "it should stand up, arms wide, " + yard.doing(anteater)))
                .thenExecute(() -> helper.assertTrue(anteater.getTarget() == null, "that's just a warning"))
                .thenWaitUntil(() -> helper.assertTrue(anteater.getTarget() == somebody, "then it means it, " + yard.doing(anteater)))
                .thenExecute(yard::clear)
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 200)
    public static void aBabyAnteaterRidesOnItsMother(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        AnteaterEntity mother = yard.still(Rainforest.GIANT_ANTEATER, MIDDLE);
        mother.setMale(false);
        AnteaterEntity baby = yard.still(Rainforest.GIANT_ANTEATER, MIDDLE.south());
        baby.setAge(-24000);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(baby.getVehicle() == mother, "it should climb on her back"))
                .thenExecute(() -> baby.setAge(-1000))
                .thenWaitUntil(() -> helper.assertFalse(baby.isPassenger(), "nearly grown, it walks"))
                .thenExecute(yard::clear)
                .thenSucceed();
    }

    // ---- poison dart frogs

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void youShouldNotPetAPoisonDartFrog(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        FakePlayer somebody = yard.person(MIDDLE, ItemStack.EMPTY);
        for (Kind kind : Kind.values()) {
            DartFrogEntity frog = yard.still(Rainforest.DART_FROG, new BlockPos(6 + kind.ordinal() * 3, 1, 12));
            frog.setKind(kind);
            frog.mobInteract(somebody, InteractionHand.MAIN_HAND);
            var poison = somebody.getEffect(MobEffects.POISON);
            helper.assertTrue(poison != null && poison.getDuration() == kind.poisonTime(), "a " + kind.getName() + " one is poisonous");
            somebody.removeAllEffects();
            frog.setToxic(false);
            frog.mobInteract(somebody, InteractionHand.MAIN_HAND);
            helper.assertFalse(somebody.hasEffect(MobEffects.POISON), "one that hasn't had any ants isn't");
            frog.eatBug();
            helper.assertTrue(frog.isToxic(), "till it has");
            frog.hurt(yard.level.damageSources().playerAttack(somebody), 1.0F);
            helper.assertTrue(somebody.hasEffect(MobEffects.POISON), "hitting it with a bare hand is no better");
            somebody.removeAllEffects();
        }
        DartFrogEntity frog = yard.still(Rainforest.DART_FROG, new BlockPos(6, 1, 18));
        somebody.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        frog.hurt(yard.level.damageSources().playerAttack(somebody), 1.0F);
        helper.assertTrue(frog.getHealth() < frog.getMaxHealth() && !somebody.hasEffect(MobEffects.POISON), "but a stick keeps you off it");
        yard.done();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void aFewArrowsCanBeRubbedOnItsBack(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        ItemStack arrows = new ItemStack(Items.ARROW, 6);
        FakePlayer hunter = yard.person(MIDDLE, arrows);
        DartFrogEntity frog = yard.still(Rainforest.DART_FROG, MIDDLE.north());
        frog.mobInteract(hunter, InteractionHand.MAIN_HAND);
        helper.assertTrue(arrows.getCount() == 6 - DartFrogEntity.ARROWS && poisoned(hunter) == DartFrogEntity.ARROWS, "four at a time");
        helper.assertTrue(frog.getHealth() == frog.getMaxHealth() && !hunter.hasEffect(MobEffects.POISON), "it does nobody any harm");
        helper.assertFalse(frog.hasPoisonToSpare(), "now it needs a while");
        frog.mobInteract(hunter, InteractionHand.MAIN_HAND);
        helper.assertTrue(arrows.getCount() == 2 && poisoned(hunter) == DartFrogEntity.ARROWS, "so there's no more for now");

        DartFrogEntity saved = Rainforest.DART_FROG.get().create(yard.level);
        frog.setKind(Kind.BUMBLEBEE);
        frog.setTadpole(true);
        saved.load(frog.saveWithoutId(new CompoundTag()));
        helper.assertTrue(saved.getKind() == Kind.BUMBLEBEE && saved.hasTadpole() && saved.isToxic() && !saved.hasPoisonToSpare(), "all that's saved");
        yard.done();
    }

    private static int poisoned(FakePlayer player) {
        return player.getInventory().items.stream().filter(stack -> stack.is(Items.TIPPED_ARROW)
                        && stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.POISON))
                .mapToInt(ItemStack::getCount).sum();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 1200)
    public static void aTadpoleRidesToABromeliadAndGrowsUpThere(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.set(MIDDLE, Rainforest.BROMELIAD.get());
        ItemStack termites = new ItemStack(Rainforest.TERMITES.get(), 2);
        FakePlayer keeper = yard.person(new BlockPos(20, 1, 20), termites);
        DartFrogEntity frog = yard.put(Rainforest.DART_FROG, new BlockPos(16, 1, 12));
        DartFrogEntity mate = yard.put(Rainforest.DART_FROG, new BlockPos(17, 1, 12));
        frog.setKind(Kind.GOLDEN);
        mate.setKind(Kind.GOLDEN);
        frog.mobInteract(keeper, InteractionHand.MAIN_HAND);
        mate.mobInteract(keeper, InteractionHand.MAIN_HAND);
        helper.assertTrue(frog.isInLove() && mate.isInLove() && termites.isEmpty(), "termites put them in the mood");
        keeper.setPos(Vec3.atBottomCenterOf(yard.abs(new BlockPos(2, 1, 2))));

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(frog.hasTadpole() || mate.hasTadpole(), "one should have a tadpole on its back, " + yard.doing(frog)))
                .thenExecute(() -> {
                    helper.assertTrue(frog.hasTadpole() != mate.hasTadpole() && frogs(yard) == 2, "just the one, and no froglet yet");
                    helper.assertFalse(frog.hasTadpole() ? frog.canFallInLove() : mate.canFallInLove(), "it has its hands full");
                })
                .thenWaitUntil(() -> helper.assertBlockProperty(MIDDLE, BromeliadBlock.TADPOLE, Kind.GOLDEN.ordinal() + 1))
                .thenExecuteAfter(1, () -> {
                    helper.assertFalse(frog.hasTadpole() || mate.hasTadpole(), "it's in the pool now");
                    BlockPos at = yard.abs(MIDDLE);
                    helper.assertFalse(BromeliadBlock.putIn(yard.level, at, Kind.BLUE), "which has room for one");
                    helper.getBlockState(MIDDLE).tick(yard.level, at, yard.level.getRandom());
                    helper.assertBlockProperty(MIDDLE, BromeliadBlock.TADPOLE, 0);
                    DartFrogEntity froglet = yard.level.getEntitiesOfClass(DartFrogEntity.class, helper.getBounds(), DartFrogEntity::isBaby).getFirst();
                    helper.assertTrue(froglet.getKind() == Kind.GOLDEN && !froglet.isToxic(), "a golden froglet climbs out, and it isn't poisonous");
                    yard.clear();
                })
                .thenSucceed();
    }

    private static int frogs(JungleHunterYard yard) {
        return yard.level.getEntitiesOfClass(DartFrogEntity.class, yard.helper.getBounds()).size();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 900)
    public static void aFrogLicksBugsOffACropAndTurnsPoisonous(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        buggyWheat(yard, MIDDLE);
        DartFrogEntity frog = yard.put(Rainforest.DART_FROG, new BlockPos(16, 1, 12));
        frog.setToxic(false);
        helper.succeedWhen(() -> {
            helper.assertTrue(!isBuggy(yard, MIDDLE) && frog.eaten() == 1, "it should have the bugs, " + yard.doing(frog));
            helper.assertTrue(frog.isToxic(), "that's where the poison comes from");
            yard.clear();
        });
    }

    // ---- Termite Mounds and Bromeliads

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 200)
    public static void aStickDownATermiteMound(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        ServerLevel level = yard.level;
        BlockPos at = yard.abs(MIDDLE);
        BlockState mound = Plains.TERMITE_MOUND.get().defaultBlockState().setValue(TermiteMoundBlock.TERMITES, 1);
        yard.set(MIDDLE.below(), Blocks.STONE); // with no earth to build with, it stays as high as it is
        yard.set(MIDDLE, mound.setValue(TermiteMoundBlock.TERMITES, TermiteMoundBlock.FULL));
        ItemStack stick = new ItemStack(Items.STICK);
        FakePlayer somebody = yard.person(MIDDLE.south(2), stick);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(at), Direction.SOUTH, at, false);
        for (int i = 1; i <= TermiteMoundBlock.FULL + 1; i++) {
            level.getBlockState(at).useItemOn(stick, level, somebody, InteractionHand.MAIN_HAND, hit);
            helper.assertTrue(yard.lying(Rainforest.TERMITES.get()) == Math.min(i, TermiteMoundBlock.FULL), "one helping a poke, while there are any");
        }
        helper.assertTrue(stick.getCount() == 1, "the stick's as good as new");
        helper.assertBlockProperty(MIDDLE, TermiteMoundBlock.TERMITES, 0);
        // Each has a chance of 15%: 600 of them without three is out of the question.
        for (int i = 0; i < 600 && TermiteMoundBlock.termites(level, at) < TermiteMoundBlock.FULL; i++) {
            level.getBlockState(at).randomTick(level, at, level.getRandom());
        }
        helper.assertBlockProperty(MIDDLE, TermiteMoundBlock.TERMITES, TermiteMoundBlock.FULL);

        yard.set(MIDDLE.above(), mound);
        helper.assertBlockProperty(MIDDLE, TermiteMoundBlock.PART, TermiteMoundBlock.Part.BASE);
        helper.assertBlockProperty(MIDDLE.above(), TermiteMoundBlock.PART, TermiteMoundBlock.Part.TIP);
        helper.setBlock(MIDDLE.above(), Blocks.AIR);
        helper.assertBlockProperty(MIDDLE, TermiteMoundBlock.PART, TermiteMoundBlock.Part.TIP);
        helper.assertTrue(TermiteMoundBlock.termites(level, at) == TermiteMoundBlock.FULL, "and the termites in it stay put");
        yard.set(MIDDLE.east(4), mound.setValue(TermiteMoundBlock.TERMITES, 0));
        yard.set(MIDDLE.west(6), mound);

        helper.succeedWhen(() -> {
            helper.assertTrue(Rainforest.moundsNear(level, at, 10).equals(List.of(at, yard.abs(MIDDLE.west(6)))), "animals know where those with termites are");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void whatAMoundBreaksInto(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        ItemStack silk = pick.copy();
        silk.enchant(yard.level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.SILK_TOUCH), 1);
        BlockState mound = Plains.TERMITE_MOUND.get().defaultBlockState();
        for (int termites = 0; termites <= TermiteMoundBlock.FULL; termites++) {
            List<ItemStack> drops = drops(yard, mound.setValue(TermiteMoundBlock.TERMITES, termites), pick);
            int soil = count(drops, new ItemStack(Plains.TERMITE_SOIL.get()));
            helper.assertTrue(soil >= 1 && soil <= 2, "its soil, not " + drops);
            helper.assertTrue(count(drops, new ItemStack(Rainforest.TERMITES.get())) == termites, "and " + termites + " termites, not " + drops);
        }
        List<ItemStack> whole = drops(yard, mound, silk);
        helper.assertTrue(whole.size() == 1 && whole.getFirst().is(Plains.TERMITE_MOUND_ITEM.get()), "Silk Touch takes it whole, not " + whole);
        List<ItemStack> nest = drops(yard, Apes.NEST.get().defaultBlockState(), new ItemStack(Items.SHEARS));
        helper.assertTrue(nest.size() == 1 && nest.getFirst().is(Apes.NEST.get().asItem()), "and shears an Ape Nest, not " + nest);
        RatiteTests.assertCooks(helper, Rainforest.TERMITES.get(), Rainforest.ROASTED_TERMITES.get());
        yard.done();
    }

    private static List<ItemStack> drops(JungleHunterYard yard, BlockState state, ItemStack tool) {
        return Block.getDrops(state, yard.level, yard.abs(MIDDLE), null, null, tool);
    }

    private static int count(List<ItemStack> stacks, ItemStack kind) {
        return stacks.stream().filter(stack -> ItemStack.isSameItem(stack, kind)).mapToInt(ItemStack::getCount).sum();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void whereTheyAllLive(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        ServerLevel level = yard.level;
        for (EntityType<?> type : List.of(Apes.GORILLA.get(), Apes.CHIMPANZEE.get(), Apes.ORANGUTAN.get(), Rainforest.JAGUAR.get(), Rainforest.TAPIR.get(),
                Rainforest.DART_FROG.get())) {
            helper.assertTrue(RatiteTests.spawns(biome(level, Biomes.JUNGLE), type), type + " should live in the jungle");
            helper.assertFalse(RatiteTests.spawns(biome(level, Biomes.PLAINS), type), type + " shouldn't live on the plains");
        }
        helper.assertTrue(RatiteTests.spawns(biome(level, Biomes.WINDSWEPT_SAVANNA), Apes.LEMUR.get()), "lemurs live where it's rocky and dry");
        helper.assertTrue(RatiteTests.spawns(biome(level, Biomes.SAVANNA), Rainforest.GIANT_ANTEATER.get()), "anteaters live where the mounds are");

        var placed = level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        var configured = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        var mounds = placed.getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("termite_mound")));
        var bromeliads = placed.getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE, ReikosFarming.id("wild_bromeliads")));
        helper.assertTrue(biome(level, Biomes.SAVANNA).getGenerationSettings().hasFeature(mounds), "Termite Mounds stand in savannas");
        helper.assertTrue(biome(level, Biomes.SPARSE_JUNGLE).getGenerationSettings().hasFeature(mounds), "and where the jungle opens out");
        helper.assertTrue(biome(level, Biomes.JUNGLE).getGenerationSettings().hasFeature(bromeliads), "Bromeliads grow in jungles");

        var generator = level.getChunkSource().getGenerator();
        var mound = configured.getOrThrow(ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id("termite_mound")));
        helper.assertTrue(mound.place(level, generator, level.getRandom(), yard.abs(MIDDLE)), "a mound can stand here, full of termites");
        helper.assertBlockProperty(MIDDLE, TermiteMoundBlock.TERMITES, TermiteMoundBlock.FULL);
        for (int up = 0; up < TermiteMoundBlock.MAX_HEIGHT; up++) {
            yard.mind(MIDDLE.above(up));
        }

        var patch = configured.getOrThrow(ResourceKey.create(Registries.CONFIGURED_FEATURE, ReikosFarming.id("wild_bromeliads")));
        var bromeliad = ((RandomPatchConfiguration) patch.config()).feature().value();
        BlockPos spot = new BlockPos(5, 1, 5);
        helper.assertFalse(bromeliad.place(level, generator, level.getRandom(), yard.abs(spot)), "not on bare dirt");
        helper.setBlock(spot.below(), Blocks.PODZOL);
        helper.assertTrue(bromeliad.place(level, generator, level.getRandom(), yard.abs(spot)), "but on the forest floor");
        helper.assertBlockPresent(Rainforest.BROMELIAD.get(), spot);
        yard.mind(spot);

        BlockState plant = Rainforest.BROMELIAD.get().defaultBlockState();
        for (Block ground : List.of(Blocks.JUNGLE_LOG, Blocks.DIRT, Blocks.STONE)) {
            yard.set(new BlockPos(18, 1, 18), ground);
            helper.assertTrue(plant.canSurvive(level, yard.abs(new BlockPos(18, 2, 18))) == (ground != Blocks.STONE), "planted on " + ground);
        }
        yard.done();
    }

    private static Biome biome(ServerLevel level, ResourceKey<Biome> key) {
        return level.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(key);
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void theirCoats(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        JaguarEntity jaguar = yard.still(Rainforest.JAGUAR, MIDDLE);
        jaguar.setCoat("black");
        JaguarEntity again = Rainforest.JAGUAR.get().create(yard.level);
        again.load(jaguar.saveWithoutId(new CompoundTag()));
        helper.assertTrue(again.getCoat().equals("black"), "a black one stays black");
        jaguar.setCustomName(Component.literal("Bagheera"));
        helper.assertTrue(BigCats.isSomebodys(jaguar), "and one with a name is somebody's");
        TapirEntity malayan = yard.still(Rainforest.TAPIR, new BlockPos(6, 1, 12));
        TapirEntity lowland = yard.still(Rainforest.TAPIR, new BlockPos(18, 1, 12));
        malayan.setCoat("malayan");
        lowland.setCoat("lowland");
        for (int i = 0; i < 10; i++) {
            TapirEntity calf = (TapirEntity) malayan.getBreedOffspring(yard.level, lowland);
            helper.assertTrue(calf != null && TapirEntity.COATS.contains(calf.getCoat()), "a calf takes after one of its parents");
        }
        yard.done();
    }
}
