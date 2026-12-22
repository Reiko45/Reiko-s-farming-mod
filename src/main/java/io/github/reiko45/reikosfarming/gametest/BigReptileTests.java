package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bigreptile.BigReptileEntity;
import io.github.reiko45.reikosfarming.bigreptile.BigReptiles;
import io.github.reiko45.reikosfarming.bigreptile.ChameleonEntity;
import io.github.reiko45.reikosfarming.bigreptile.HeatLampBlock;
import io.github.reiko45.reikosfarming.bigreptile.IguanaEntity;
import io.github.reiko45.reikosfarming.bigreptile.KomodoDragonEntity;
import io.github.reiko45.reikosfarming.bigreptile.PythonEntity;
import io.github.reiko45.reikosfarming.bigreptile.ReptileEggsBlock;
import io.github.reiko45.reikosfarming.bigreptile.ReptileEggsBlockEntity;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.deer.Deer;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.preserve.HerbPreserves;
import io.github.reiko45.reikosfarming.reptile.Reptiles;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the big reptiles: warmth and the Heat Lamp, the eggs that hatch by it, pythons at dinner, on their eggs and round your
 * shoulders, iguanas stiff with cold and after seaweed, chameleons and their colours and tongues, and Komodo dragons warning, biting,
 * clearing up and being won over.
 *
 * <p>They run in {@link JungleHunterYard}s, under the open sky, most of them at night, when there's no sun to warm anything. What's left
 * to chance is made certain, and eggs quick, for the whole night. A Komodo dragon smells meat from as far off as the next yard, so those
 * that are after some have a batch each.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BigReptileTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final String NIGHT = "big_reptiles_night";
    private static final String DAY = "big_reptiles_day";
    private static final String MEAT = "big_reptiles_meat";
    private static final String HUNT = "big_reptiles_hunt";
    private static final BlockPos MIDDLE = JungleHunterYard.MIDDLE;
    private static final int EGG_TIME = 200;
    private static long timeBefore;

    private BigReptileTests() {
    }

    @BeforeBatch(batch = NIGHT)
    public static void atNight(ServerLevel level) {
        begin(level, JungleHunterYard.MIDNIGHT);
        Config.REPTILE_EGG_TIME.set(EGG_TIME);
        Config.PYTHON_SHED_CHANCE.set(1.0);
        Config.IGUANA_SALT_CHANCE.set(1.0);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        level.setDayTime(timeBefore);
        Config.REPTILE_EGG_TIME.set(Config.REPTILE_EGG_TIME.getDefault());
        Config.PYTHON_SHED_CHANCE.set(Config.PYTHON_SHED_CHANCE.getDefault());
        Config.IGUANA_SALT_CHANCE.set(Config.IGUANA_SALT_CHANCE.getDefault());
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        begin(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        level.setDayTime(timeBefore);
    }

    @BeforeBatch(batch = MEAT)
    public static void beforeTheMeat(ServerLevel level) {
        begin(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = MEAT)
    public static void afterTheMeat(ServerLevel level) {
        level.setDayTime(timeBefore);
    }

    @BeforeBatch(batch = HUNT)
    public static void beforeTheHunt(ServerLevel level) {
        begin(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = HUNT)
    public static void afterTheHunt(ServerLevel level) {
        level.setDayTime(timeBefore);
    }

    private static void begin(ServerLevel level, long time) {
        timeBefore = level.getDayTime();
        JungleHunterYard.atTime(level, time);
    }

    // ---- warmth

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 100, skyAccess = true)
    public static void aHeatLampWarmsTheFloorUnderIt(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        BlockPos lamp = MIDDLE.above(4);
        hangLamp(yard, lamp);
        helper.startSequence()
                .thenExecuteAfter(2, () -> {
                    helper.assertTrue(warm(yard, MIDDLE) && warm(yard, MIDDLE.offset(2, 0, -2)), "the floor under it is warm, two blocks out");
                    helper.assertFalse(warm(yard, MIDDLE.offset(3, 0, 0)) || warm(yard, lamp.above(2)), "but no further, nor over it");
                    yard.level.getBlockState(yard.abs(lamp)).useWithoutItem(yard.level, yard.hand(ItemStack.EMPTY), hit(yard, lamp));
                })
                .thenExecuteAfter(2, () -> {
                    helper.assertFalse(yard.level.getBlockState(yard.abs(lamp)).getValue(HeatLampBlock.LIT), "a click turns it off");
                    helper.assertFalse(warm(yard, MIDDLE), "and then it warms nothing");
                    yard.level.setBlockAndUpdate(yard.abs(lamp.above()), Blocks.AIR.defaultBlockState());
                    helper.assertTrue(yard.level.getBlockState(yard.abs(lamp)).isAir(), "it falls when what it hangs from goes");
                    yard.done();
                });
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 1200, skyAccess = true)
    public static void aColdReptileIsSlowTillItHasLainInTheWarm(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        hangLamp(yard, MIDDLE.above(4));
        KomodoDragonEntity dragon = yard.put(BigReptiles.KOMODO_DRAGON, new BlockPos(12, 1, 18));
        double speed = dragon.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
        boolean[] slow = new boolean[1];
        helper.onEachTick(() -> slow[0] |= dragon.getAttributeValue(Attributes.MOVEMENT_SPEED) < speed * 0.7);
        helper.succeedWhen(() -> {
            helper.assertTrue(dragon.isWarm(), "it finds the lamp, lies down under it and warms through, " + yard.doing(dragon));
            helper.assertTrue(slow[0], "it was slow before");
            helper.assertTrue(dragon.getAttributeValue(Attributes.MOVEMENT_SPEED) >= speed, "and isn't any more");
            yard.clear();
        });
    }

    // ---- eggs

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 600, skyAccess = true)
    public static void eggsHatchInTheWarmAndWaitInTheCold(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        hangLamp(yard, MIDDLE.above(3));
        BlockPos out = MIDDLE.offset(8, 0, 0);
        clutch(yard, MIDDLE, BigReptiles.IGUANA_EGGS.get(), List.of(2, 1, 2));
        clutch(yard, out, BigReptiles.IGUANA_EGGS.get(), List.of(0));
        helper.succeedWhen(() -> {
            List<IguanaEntity> young = yard.level.getEntitiesOfClass(IguanaEntity.class, helper.getBounds());
            helper.assertTrue(young.size() == 3 && yard.level.getBlockState(yard.abs(MIDDLE)).isAir(), "the three under the lamp hatch");
            helper.assertTrue(young.stream().allMatch(IguanaEntity::isBaby) && young.stream().filter(iguana -> iguana.getCoat() == 2).count() == 2,
                    "with the coats that were in them");
            helper.assertTrue(yard.level.getBlockEntity(yard.abs(out)) instanceof ReptileEggsBlockEntity eggs && eggs.percent() == 0,
                    "the one out in the cold is no further along");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 40, skyAccess = true)
    public static void aClutchDugUpKeepsHowFarAlongItIs(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        ReptileEggsBlockEntity eggs = clutch(yard, MIDDLE, BigReptiles.CHAMELEON_EGGS.get(), List.of(1, 2));
        eggs.setWarmed(EGG_TIME / 2);
        List<ItemStack> drops = Block.getDrops(eggs.getBlockState(), yard.level, eggs.getBlockPos(), eggs);
        helper.assertTrue(drops.size() == 1 && drops.getFirst().is(BigReptiles.CHAMELEON_EGGS_ITEM.get()), "the clutch comes up: " + drops);
        BlockPos there = MIDDLE.offset(4, 0, 0);
        yard.set(there, BigReptiles.CHAMELEON_EGGS.get());
        ReptileEggsBlockEntity moved = helper.getBlockEntity(there);
        moved.applyComponentsFromItemStack(drops.getFirst());
        helper.assertTrue(moved.clutch().equals(List.of(1, 2)) && moved.percent() == 50, "and set down again it's the same clutch, " + moved.percent() + "% along");
        yard.done();
    }

    // ---- pythons

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 1200, skyAccess = true)
    public static void aPythonSqueezesARabbitAndSwallowsItWhole(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        PythonEntity python = yard.put(BigReptiles.PYTHON, MIDDLE);
        Rabbit rabbit = yard.still(EntityType.RABBIT, new BlockPos(12, 1, 16));
        boolean[] coiled = new boolean[1];
        helper.onEachTick(() -> coiled[0] |= rabbit.isAlive() && python.isCoiled() && python.distanceTo(rabbit) < 1.0F);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertFalse(rabbit.isAlive(), "it eats it, " + yard.doing(python)))
                .thenExecute(() -> {
                    helper.assertTrue(coiled[0], "with its coils round it first");
                    helper.assertTrue(python.getMeal() > 95, "there's a bulge in it now: " + python.getMeal());
                    helper.assertTrue(yard.lying(Items.RABBIT) + yard.lying(Items.RABBIT_HIDE) == 0, "it went down whole");
                    python.setMeal(1);
                })
                .thenWaitUntil(() -> helper.assertTrue(python.getMeal() == 0 && yard.lying(Reptiles.SNAKESKIN_ITEM.get()) == 1, "it goes down, and it sheds its skin"))
                .thenExecute(yard::done);
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 40, skyAccess = true)
    public static void aPythonThatTrustsPeopleKeepsTheMiceDown(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        PythonEntity python = yard.still(BigReptiles.PYTHON, MIDDLE);
        Rabbit rabbit = yard.still(EntityType.RABBIT, new BlockPos(16, 1, 12));
        var mouse = yard.still(Mice.ENTITY, new BlockPos(18, 1, 12));
        var sheep = yard.still(EntityType.SHEEP, new BlockPos(20, 1, 12));
        helper.assertTrue(python.isPrey(rabbit) && python.isPrey(mouse) && !python.isPrey(sheep), "a wild one takes what's small enough");
        helper.assertFalse(BigReptiles.pythonWatches(yard.level, yard.abs(MIDDLE)), "nobody's mice are afraid of a wild one");
        python.setTrusting(true);
        helper.assertTrue(!python.isPrey(rabbit) && python.isPrey(mouse), "one that trusts people takes only mice");
        BlockPos store = MIDDLE.offset(0, 0, 8);
        helper.assertTrue(BigReptiles.pythonWatches(yard.level, yard.abs(store)), "and keeps them from moving in");
        helper.assertFalse(BigReptiles.pythonWatches(yard.level, yard.abs(MIDDLE.offset(0, 0, 11))), "as far as 10 blocks off");
        yard.done();
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 1600, skyAccess = true)
    public static void aPythonHatchesHerOwnEggs(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        PythonEntity python = yard.put(BigReptiles.PYTHON, MIDDLE);
        python.setCoat(1);
        python.setMeal(100);
        python.conceive(null);
        helper.assertTrue(python.isCarryingEggs() && !python.canFallInLove(), "she has eggs to lay");
        boolean[] brooded = new boolean[1];
        helper.onEachTick(() -> brooded[0] |= python.isBrooding() && python.isCoiled());
        helper.succeedWhen(() -> {
            List<PythonEntity> young = yard.level.getEntitiesOfClass(PythonEntity.class, helper.getBounds(), PythonEntity::isBaby);
            helper.assertTrue(!python.isCarryingEggs() && brooded[0], "she lays them and coils round them, " + yard.doing(python));
            helper.assertTrue(!young.isEmpty() && young.size() <= 4 && young.stream().allMatch(baby -> baby.getCoat() == 1),
                    "and they hatch, though the night's cold and there's no lamp: " + young.size());
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 60, skyAccess = true)
    public static void aPythonRidesRoundYourShoulders(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        PythonEntity python = yard.still(BigReptiles.PYTHON, MIDDLE);
        Player player = yard.hand(ItemStack.EMPTY);
        player.setShiftKeyDown(true);
        python.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(BigReptileEntity.carriedBy(player) == null, "a wild one won't have it");
        python.setTrusting(true);
        python.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(BigReptileEntity.carriedBy(player) == python, "one that trusts you will");
        IguanaEntity iguana = yard.still(BigReptiles.IGUANA, MIDDLE.offset(2, 0, 0));
        iguana.setTrusting(true);
        helper.assertFalse(iguana.climbOnto(player), "one's enough");
        player.positionRider(python);
        double up = python.getY() - player.getY();
        helper.assertTrue(up > 1.2 && up < 1.5, "it's up on their shoulders: " + up);

        BlockPos wall = MIDDLE.offset(0, 0, 3);
        yard.set(wall, Blocks.STONE);
        yard.set(wall.above(), Blocks.STONE);
        clickOn(yard, player, wall);
        helper.assertTrue(python.isPassenger(), "there's no room for it in a wall");
        BlockPos floor = MIDDLE.offset(3, -1, 0);
        clickOn(yard, player, floor);
        helper.assertTrue(!python.isPassenger() && python.blockPosition().equals(yard.abs(floor.above())), "on the floor there is: " + python.position());
        yard.done();
    }

    // ---- iguanas

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 800, skyAccess = true)
    public static void anIguanaGoesStiffWithColdAndTrustsWhoeverThawsIt(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        BlockPos lamp = MIDDLE.offset(9, 4, 9);
        hangLamp(yard, lamp);
        IguanaEntity iguana = yard.still(BigReptiles.IGUANA, new BlockPos(3, 1, 3));
        var friend = yard.person(new BlockPos(3, 1, 4), ItemStack.EMPTY);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(iguana.isStiff(), "out in the open at night it goes stiff"))
                .thenExecute(() -> {
                    iguana.mobInteract(friend, InteractionHand.MAIN_HAND);
                    helper.assertFalse(iguana.isPassenger(), "you have to crouch to pick it up");
                    friend.setShiftKeyDown(true);
                    iguana.mobInteract(friend, InteractionHand.MAIN_HAND);
                    helper.assertTrue(BigReptileEntity.carriedBy(friend) == iguana && !iguana.isTrusting(), "anybody can carry it now");
                    clickOn(yard, friend, lamp.offset(1, -5, 0));
                    helper.assertTrue(iguana.isStiff() && !iguana.isPassenger(), "and set it down under a lamp");
                })
                .thenWaitUntil(() -> helper.assertFalse(iguana.isStiff(), "where it thaws"))
                .thenExecute(() -> {
                    helper.assertTrue(iguana.isWarm() && iguana.isTrusting(), "and it knows who to thank");
                    yard.done();
                });
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 60, skyAccess = true)
    public static void anIguanaWhipsItsTailAndLeavesManure(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        IguanaEntity iguana = yard.still(BigReptiles.IGUANA, MIDDLE);
        Player player = yard.hand(new ItemStack(Items.MELON_SLICE, 8));
        player.setPos(iguana.position().add(1.5, 0.0, 0.0));
        float health = player.getHealth();
        iguana.hurt(yard.level.damageSources().playerAttack(player), 1.0F);
        helper.assertTrue(player.getHealth() < health, "hit it, and its tail comes round");
        iguana.setHealth(iguana.getMaxHealth());
        for (int i = 0; i < IguanaEntity.MEALS_TO_MANURE; i++) {
            iguana.setTrusting(false);
            iguana.mobInteract(player, InteractionHand.MAIN_HAND);
        }
        helper.assertTrue(player.getMainHandItem().getCount() == 5 && yard.lying(Composting.MANURE.get()) == 1, "three meals in, there's manure");
        yard.done();
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 5000, skyAccess = true)
    public static void aMarineIguanaDivesForSeaweed(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        // A pool four blocks deep: the yard has to stand up round it.
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(5, 1, 5), new BlockPos(19, 4, 19))) {
            boolean water = pos.getX() >= 9 && pos.getX() <= 15 && pos.getZ() >= 8 && pos.getZ() <= 14;
            yard.set(pos, water ? Blocks.WATER : Blocks.SAND);
        }
        for (int x = 11; x <= 13; x++) {
            yard.set(new BlockPos(x, 1, 10), Blocks.SEAGRASS);
        }
        IguanaEntity iguana = yard.put(BigReptiles.IGUANA, new BlockPos(12, 5, 17));
        iguana.setCoat(IguanaEntity.MARINE);
        iguana.warmFor(BigReptileEntity.WARM_TIME);
        double[] lowest = {iguana.getY()};
        helper.onEachTick(() -> lowest[0] = Math.min(lowest[0], iguana.isDiving() ? iguana.getY() : lowest[0]));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(iguana.isDiving(), "it goes in, " + yard.doing(iguana)))
                .thenWaitUntil(() -> helper.assertFalse(iguana.isDiving(), "and comes up again, " + yard.doing(iguana)))
                .thenExecute(() -> {
                    helper.assertTrue(lowest[0] < helper.absolutePos(new BlockPos(0, 2, 0)).getY() + 0.5, "it was at the bottom");
                    helper.assertTrue(yard.level.getBlockState(yard.abs(new BlockPos(12, 1, 10))).is(Blocks.SEAGRASS), "where the seagrass grows on");
                    helper.assertFalse(iguana.isWarm(), "it's chilled through");
                    yard.done();
                });
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 60, skyAccess = true)
    public static void aMarineIguanaSneezesOutSalt(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        IguanaEntity iguana = yard.put(BigReptiles.IGUANA, MIDDLE);
        iguana.setCoat(IguanaEntity.MARINE);
        iguana.warmFor(BigReptileEntity.WARM_TIME);
        iguana.setSneezeIn(10);
        helper.succeedWhen(() -> {
            helper.assertTrue(yard.lying(HerbPreserves.SALT.get()) == 1, "a pinch of salt");
            yard.clear();
        });
    }

    // ---- chameleons

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 60, skyAccess = true)
    public static void aChameleonTakesOnTheColourOfWhatItSitsOn(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.set(MIDDLE, Blocks.RED_WOOL);
        yard.set(MIDDLE.offset(4, 0, 0), Blocks.BLUE_WOOL);
        ChameleonEntity onRed = yard.still(BigReptiles.CHAMELEON, MIDDLE.above());
        ChameleonEntity onBlue = yard.still(BigReptiles.CHAMELEON, MIDDLE.offset(4, 1, 0));
        onRed.warmFor(1000);
        onBlue.warmFor(1000);
        int red = onRed.rightColour();
        int blue = onBlue.rightColour();
        helper.assertTrue((red >> 16 & 255) > (blue >> 16 & 255) + 40 && (blue & 255) > (red & 255) + 40, "redder on red and bluer on blue: "
                + Integer.toHexString(red) + ", " + Integer.toHexString(blue));
        onBlue.warmFor(0);
        helper.assertTrue(brightness(onBlue.rightColour()) < brightness(blue), "darker when it's cold");
        onRed.hurt(yard.level.damageSources().generic(), 1.0F);
        helper.assertTrue(brightness(onRed.getSkin()) < brightness(red) - 40, "and darkest in a fright");
        yard.done();
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 1200, skyAccess = true)
    public static void aChameleonPicksThePestsOffTheCrops(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        ChameleonEntity chameleon = yard.put(BigReptiles.CHAMELEON, MIDDLE);
        chameleon.warmFor(BigReptileEntity.WARM_TIME);
        BlockPos near = new BlockPos(12, 1, 18);
        BlockPos far = new BlockPos(6, 1, 12);
        sicken(yard, near);
        sicken(yard, far);
        int meals = chameleon.mealsLeft();
        boolean[] trod = new boolean[1];
        helper.onEachTick(() -> trod[0] |= chameleon.blockPosition().equals(yard.abs(near)) || chameleon.blockPosition().equals(yard.abs(far)));
        helper.succeedWhen(() -> {
            helper.assertFalse(CropDiseases.isSick(yard.level, yard.abs(near)) || CropDiseases.isSick(yard.level, yard.abs(far)),
                    "it clears both of them, " + yard.doing(chameleon));
            helper.assertFalse(trod[0], "from where it stood");
            helper.assertTrue(chameleon.mealsLeft() == meals - 2, "and it has had two of the day's meals");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 400, skyAccess = true)
    public static void aChameleonOnYourHeadShootsAtWhatYouWalkPast(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        ChameleonEntity chameleon = yard.put(BigReptiles.CHAMELEON, MIDDLE);
        chameleon.setTrusting(true);
        Player player = yard.hand(ItemStack.EMPTY);
        yard.level.addFreshEntity(player);
        yard.mind(player);
        helper.assertTrue(chameleon.climbOnto(player), "up it gets");
        BlockPos crop = MIDDLE.offset(2, 0, 2);
        BlockPos outOfReach = MIDDLE.offset(8, 0, 0);
        sicken(yard, crop);
        sicken(yard, outOfReach);
        helper.succeedWhen(() -> {
            helper.assertFalse(CropDiseases.isSick(yard.level, yard.abs(crop)), "it gets the pests off the crop by you, " + yard.doing(chameleon));
            helper.assertTrue(CropDiseases.isSick(yard.level, yard.abs(outOfReach)) && chameleon.getVehicle() == player, "and stays where it is");
            chameleon.stopRiding();
            yard.clear();
        });
    }

    // ---- Komodo dragons

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 800, skyAccess = true)
    public static void aKomodoDragonWarnsYouAndThenItBites(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        KomodoDragonEntity dragon = yard.put(BigReptiles.KOMODO_DRAGON, MIDDLE);
        dragon.warmFor(BigReptileEntity.WARM_TIME);
        dragon.setHungryIn(5000);
        Player player = HighAndDryYard.playerInYard(helper, new Vec3(12.5, 1.0, 21.5));
        yard.mind(player);
        int[] warned = new int[1];
        helper.onEachTick(() -> warned[0] += dragon.isWarning() ? 1 : 0);
        helper.startSequence()
                .thenExecuteAfter(40, () -> helper.assertTrue(warned[0] == 0 && dragon.getTarget() == null, "it leaves you be at a distance"))
                .thenExecute(() -> player.setPos(dragon.position().add(0.0, 0.0, 4.0)))
                .thenWaitUntil(() -> helper.assertTrue(warned[0] > 20, "come closer and it blows up its throat, " + yard.doing(dragon)))
                .thenExecute(() -> helper.assertTrue(player.getHealth() == player.getMaxHealth(), "a warning, so far"))
                .thenWaitUntil(() -> helper.assertTrue(player.getHealth() < player.getMaxHealth(), "stay, and it bites, " + yard.doing(dragon)))
                .thenExecute(() -> {
                    helper.assertTrue(warned[0] >= KomodoDragonEntity.WARN_TIME - 2, "not before it's had its say: " + warned[0]);
                    helper.assertTrue(player.hasEffect(MobEffects.WEAKNESS) && player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && player.hasEffect(MobEffects.POISON),
                            "and there's venom in it");
                    yard.done();
                });
    }

    @GameTest(template = YARD, batch = MEAT, timeoutTicks = 1200, skyAccess = true)
    public static void aKomodoDragonClearsUpMeatWhileItsHungry(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        KomodoDragonEntity dragon = yard.put(BigReptiles.KOMODO_DRAGON, new BlockPos(12, 1, 3));
        dragon.warmFor(BigReptileEntity.WARM_TIME);
        Vec3 at = helper.absoluteVec(new Vec3(12.5, 1.1, 21.5));
        ItemEntity meat = new ItemEntity(yard.level, at.x, at.y, at.z, new ItemStack(Items.ROTTEN_FLESH, 6), 0.0, 0.0, 0.0);
        ItemEntity bread = new ItemEntity(yard.level, at.x + 2.0, at.y, at.z, new ItemStack(Items.BREAD), 0.0, 0.0, 0.0);
        yard.level.addFreshEntity(meat);
        yard.level.addFreshEntity(bread);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(meat.getItem().getCount() == 2, "it smells it right across the yard, and bolts down four at once, " + yard.doing(dragon)))
                .thenExecuteAfter(100, () -> {
                    helper.assertTrue(!dragon.isHungry() && meat.isAlive() && meat.getItem().getCount() == 2, "then it's had enough for a while");
                    helper.assertTrue(bread.isAlive(), "and it has no use for bread");
                    yard.done();
                });
    }

    @GameTest(template = YARD, batch = HUNT, timeoutTicks = 1200, skyAccess = true)
    public static void aHungryKomodoDragonBitesADeerAndWaits(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        KomodoDragonEntity dragon = yard.put(BigReptiles.KOMODO_DRAGON, MIDDLE);
        dragon.warmFor(BigReptileEntity.WARM_TIME);
        var pig = yard.still(EntityType.PIG, new BlockPos(12, 1, 15));
        var deer = yard.still(Deer.ENTITY, new BlockPos(12, 1, 19));
        helper.assertTrue(dragon.isPrey(deer) && !dragon.isPrey(pig), "it hunts deer, not pigs");
        helper.succeedWhen(() -> {
            helper.assertTrue(deer.getHealth() < deer.getMaxHealth() && deer.hasEffect(MobEffects.WEAKNESS), "it bites the deer, " + yard.doing(dragon));
            helper.assertTrue(pig.getHealth() == pig.getMaxHealth(), "and not the pig");
            dragon.setTrusting(true);
            helper.assertFalse(dragon.isPrey(deer), "used to people, it hunts nothing");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 60, skyAccess = true)
    public static void threeMealsWinAKomodoDragonOver(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        KomodoDragonEntity dragon = yard.still(BigReptiles.KOMODO_DRAGON, MIDDLE);
        Player player = yard.hand(new ItemStack(Items.BEEF, 8));
        helper.assertTrue(dragon.isHungry() && !dragon.isBotheredBy(player), "hungry, it minds the meat and not who's holding it");
        dragon.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(!dragon.isHungry() && dragon.isBotheredBy(player), "fed, it wants you gone again");
        dragon.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 7, "and it won't take more till it's hungry");
        dragon.setHungryIn(0);
        dragon.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertFalse(dragon.isTrusting(), "two aren't enough");
        dragon.setHungryIn(0);
        dragon.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(dragon.isTrusting() && !dragon.isBotheredBy(player) && player.getMainHandItem().getCount() == 5, "the third wins it over");
        helper.assertTrue(dragon.getType().is(Predators.THREATS), "and foxes and coyotes keep well away from it");
        yard.done();
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 900, skyAccess = true)
    public static void aLoneKomodoDragonLaysAllTheSame(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        KomodoDragonEntity dragon = yard.put(BigReptiles.KOMODO_DRAGON, MIDDLE);
        dragon.setCoat(2);
        dragon.setInLove(null);
        helper.succeedWhen(() -> {
            List<BlockPos> clutches = BlockPos.betweenClosedStream(helper.getBounds()).map(BlockPos::immutable)
                    .filter(pos -> yard.level.getBlockState(pos).is(BigReptiles.KOMODO_DRAGON_EGGS)).toList();
            helper.assertTrue(clutches.size() == 1, "with no other near, she lays by herself, " + yard.doing(dragon));
            helper.assertTrue(yard.level.getBlockEntity(clutches.getFirst()) instanceof ReptileEggsBlockEntity eggs && eggs.clutch().stream().allMatch(coat -> coat == 2),
                    "and they all take after her");
            helper.assertTrue(dragon.getAge() > 0, "she won't be at it again for a while");
            yard.level.removeBlock(clutches.getFirst(), false);
            yard.clear();
        });
    }

    // ---- saving

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 40, skyAccess = true)
    public static void bigReptilesAreSavedAsTheyAre(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        PythonEntity python = yard.still(BigReptiles.PYTHON, MIDDLE);
        python.setCoat(3);
        python.setTrusting(true);
        python.setMeal(40);
        python.warmFor(500);
        python.conceive(null);
        PythonEntity loaded = BigReptiles.PYTHON.get().create(yard.level);
        loaded.load(python.saveWithoutId(new CompoundTag()));
        helper.assertTrue(loaded.coatName().equals("albino") && loaded.isTrusting() && loaded.getMeal() == 40 && loaded.isWarm() && loaded.isCarryingEggs(),
                "the python's the same");
        IguanaEntity iguana = yard.still(BigReptiles.IGUANA, MIDDLE.offset(3, 0, 0));
        iguana.setCoat(1);
        iguana.setStiff(true);
        IguanaEntity stiff = BigReptiles.IGUANA.get().create(yard.level);
        stiff.load(iguana.saveWithoutId(new CompoundTag()));
        helper.assertTrue(stiff.isStiff() && stiff.getCoat() == 1, "and the iguana's still stiff");
        KomodoDragonEntity dragon = yard.still(BigReptiles.KOMODO_DRAGON, MIDDLE.offset(-4, 0, 0));
        dragon.setHungryIn(600);
        KomodoDragonEntity full = BigReptiles.KOMODO_DRAGON.get().create(yard.level);
        full.load(dragon.saveWithoutId(new CompoundTag()));
        helper.assertFalse(full.isHungry(), "and the Komodo dragon's still full");
        yard.done();
    }

    // ---- helpers

    private static void hangLamp(JungleHunterYard yard, BlockPos pos) {
        yard.set(pos.above(), Blocks.STONE);
        yard.set(pos, BigReptiles.HEAT_LAMP.get());
    }

    private static boolean warm(JungleHunterYard yard, BlockPos pos) {
        return BigReptiles.isWarmAt(yard.level, yard.abs(pos));
    }

    private static ReptileEggsBlockEntity clutch(JungleHunterYard yard, BlockPos pos, ReptileEggsBlock block, List<Integer> coats) {
        yard.set(pos, block);
        ReptileEggsBlockEntity eggs = yard.helper.getBlockEntity(pos);
        eggs.setClutch(coats);
        return eggs;
    }

    /** A crop with pests on it at {@code pos}, on ground of its own. */
    static void sicken(JungleHunterYard yard, BlockPos pos) {
        yard.helper.setBlock(pos.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
        yard.set(pos, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 3));
        yard.helper.assertTrue(CropDiseases.infect(yard.level, yard.abs(pos), Affliction.PESTS), "the crop should have got pests");
    }

    private static BlockHitResult hit(JungleHunterYard yard, BlockPos pos) {
        BlockPos at = yard.abs(pos);
        return new BlockHitResult(Vec3.atCenterOf(at).add(0.0, 0.5, 0.0), Direction.UP, at, false);
    }

    /** {@code player} clicks on the top of the block at {@code pos}. */
    private static void clickOn(JungleHunterYard yard, Player player, BlockPos pos) {
        NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND, yard.abs(pos), hit(yard, pos)));
    }

    private static int brightness(int colour) {
        return (colour >> 16 & 255) + (colour >> 8 & 255) + (colour & 255);
    }
}
