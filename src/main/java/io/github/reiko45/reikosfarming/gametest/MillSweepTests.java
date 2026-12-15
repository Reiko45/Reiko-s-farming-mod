package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.mill.GrainMillBlockEntity;
import io.github.reiko45.reikosfarming.mill.MillPower;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.pack.MillSweepBlockEntity;
import io.github.reiko45.reikosfarming.pack.MillSweeps;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.horse.Donkey;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.animal.horse.Mule;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the Mill Sweep: a donkey, mule or horse hitched to it walks it round and turns the machine under or over it,
 * at its own pace, slower hungry and not at all sick or with something in the way.
 *
 * <p>The sweep stands in the middle of the field one block up, so its animal walks the ring three blocks out on the floor.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MillSweepTests {
    private static final String FIELD = "golem_field";
    private static final String BATCH = "mill_sweep";
    private static final int SIZE = 15;
    private static final BlockPos SWEEP = new BlockPos(7, 2, 7);
    private static final BlockPos BELOW = SWEEP.below();
    /** A spot on the ring the animal walks. */
    private static final BlockPos RING = new BlockPos(10, 1, 7);

    private MillSweepTests() {
    }

    // ---- turning machines

    @GameTest(template = FIELD, batch = BATCH, timeoutTicks = 800)
    public static void aMuleTurnsTheGrainMillUnderItAtFullSpeed(GameTestHelper helper) {
        MillSweepBlockEntity sweep = build(helper);
        helper.setBlock(BELOW, Milling.GRAIN_MILL.get());
        GrainMillBlockEntity mill = helper.getBlockEntity(BELOW);
        helper.assertTrue(mill.addGrain(new ItemStack(Items.WHEAT, 2)) == 2, "wheat should go in");
        Mule mule = helper.spawnWithNoFreeWill(EntityType.MULE, RING);
        helper.assertTrue(sweep.hitch(mule), "the mule should hitch on");
        helper.assertTrue(sweep.getTurn().status() == MillSweepBlockEntity.Status.TURNING && sweep.getSpeed() == MillSweepBlockEntity.MULE_SPEED,
                "a mule should walk it round at full speed, got " + sweep.getTurn());
        helper.assertTrue(sweep.machine() == mill, "the sweep should find the mill under it");
        MillPower.Power power = MillPower.at(helper.getLevel(), helper.absolutePos(BELOW));
        helper.assertTrue(power.source() == MillPower.Source.SWEEP && power.speed() == 1.0F, "the sweep should turn the mill, got " + power);
        Item flour = MillTests.flour();
        helper.succeedWhen(() -> {
            helper.assertTrue(mill.getDrive().source() == MillPower.Source.SWEEP, "the sweep should be turning the mill, got " + mill.getDrive());
            helper.assertTrue(mill.getFlour().is(flour) && mill.getFlour().getCount() == 2, "the mule should grind two flour, has " + mill.getFlour());
        });
    }

    @GameTest(template = FIELD, batch = BATCH)
    public static void aSweepTurnsTheMachineOverItOrDownItsShafts(GameTestHelper helper) {
        MillSweepBlockEntity sweep = build(helper);
        sweep.hitch(helper.spawnWithNoFreeWill(EntityType.DONKEY, RING));
        ServerLevel level = helper.getLevel();
        // A press over the sweep.
        BlockPos above = SWEEP.above();
        helper.setBlock(above, Milling.GRAIN_MILL.get());
        helper.assertTrue(sweep.machine() == helper.getBlockEntity(above), "the sweep should find the mill over it");
        MillPower.Power over = MillPower.at(level, helper.absolutePos(above));
        helper.assertTrue(over.source() == MillPower.Source.SWEEP && over.speed() == MillSweepBlockEntity.DONKEY_SPEED,
                "a donkey should turn the mill over the sweep at three quarters, got " + over);
        helper.setBlock(above, Blocks.AIR);

        // A mill sunk in the floor, a shaft up to the sweep.
        BlockPos sunk = new BlockPos(7, 0, 7);
        helper.setBlock(sunk, Milling.GRAIN_MILL.get());
        helper.setBlock(BELOW, Milling.MILL_SHAFT.get());
        helper.assertTrue(sweep.machine() == helper.getBlockEntity(sunk), "the sweep should find the mill down its shaft");
        MillPower.Power down = MillPower.at(level, helper.absolutePos(sunk));
        helper.assertTrue(down.source() == MillPower.Source.SWEEP && down.speed() > 0.7F, "the shaft should carry the turning down, got " + down);
        helper.succeed();
    }

    // ---- how fast

    @GameTest(template = FIELD, batch = BATCH)
    public static void hungerSlowsItAndSicknessStopsIt(GameTestHelper helper) {
        MillSweepBlockEntity sweep = build(helper);
        Donkey donkey = helper.spawnWithNoFreeWill(EntityType.DONKEY, RING);
        sweep.hitch(donkey);
        helper.assertTrue(sweep.getSpeed() == MillSweepBlockEntity.DONKEY_SPEED, "a donkey walks it at three quarters, got " + sweep.getTurn());
        if (AnimalCare.enabled()) {
            AnimalCare.setFullness(donkey, AnimalCare.HUNGRY - 10.0F);
            sweep.update();
            helper.assertTrue(Math.abs(sweep.getSpeed() - MillSweepBlockEntity.DONKEY_SPEED / 2.0F) < 1.0E-4F,
                    "a hungry donkey should walk it at half its pace, got " + sweep.getTurn());
            AnimalCare.setFullness(donkey, 80.0F);
            AnimalCare.setSick(donkey, true);
            sweep.update();
            helper.assertTrue(sweep.getTurn().status() == MillSweepBlockEntity.Status.SICK && sweep.getSpeed() == 0.0F,
                    "a sick donkey shouldn't turn it, got " + sweep.getTurn());
            AnimalCare.setSick(donkey, false);
            sweep.update();
            helper.assertTrue(sweep.getSpeed() == MillSweepBlockEntity.DONKEY_SPEED, "it should walk again once well, got " + sweep.getTurn());
        }
        // A horse walks a sweep too, at a donkey's pace.
        sweep.unhitch(null);
        Horse horse = helper.spawnWithNoFreeWill(EntityType.HORSE, new BlockPos(7, 1, 10));
        helper.assertTrue(sweep.hitch(horse) && sweep.getSpeed() == MillSweepBlockEntity.DONKEY_SPEED, "a horse should walk it too, got " + sweep.getTurn());
        helper.assertFalse(sweep.hitch(helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(4, 1, 7))), "a cow can't walk a sweep");
        helper.succeed();
    }

    @GameTest(template = FIELD, batch = BATCH)
    public static void somethingInTheWayStopsTheSweep(GameTestHelper helper) {
        MillSweepBlockEntity sweep = build(helper);
        helper.setBlock(BELOW, Milling.GRAIN_MILL.get());
        sweep.hitch(helper.spawnWithNoFreeWill(EntityType.MULE, RING));
        ServerLevel level = helper.getLevel();
        // A fence post across the ring.
        BlockPos onTheRing = new BlockPos(7, 1, 10);
        helper.setBlock(onTheRing, Blocks.OAK_FENCE);
        sweep.update();
        helper.assertTrue(sweep.getTurn().status() == MillSweepBlockEntity.Status.BLOCKED, "a fence on the ring should stop it, got " + sweep.getTurn());
        helper.assertTrue(MillPower.at(level, helper.absolutePos(BELOW)).source() == MillPower.Source.NONE, "and the mill with it");
        helper.setBlock(onTheRing, Blocks.AIR);
        // A log where the arm swings.
        BlockPos inTheArm = new BlockPos(5, 2, 7);
        helper.setBlock(inTheArm, Blocks.OAK_LOG);
        sweep.update();
        helper.assertTrue(sweep.getTurn().status() == MillSweepBlockEntity.Status.BLOCKED, "a log in the arm's way should stop it, got " + sweep.getTurn());
        helper.setBlock(inTheArm, Blocks.AIR);
        // A hopper beside the mill, inside the ring, is no trouble.
        helper.setBlock(new BlockPos(7, 1, 8), Blocks.HOPPER);
        sweep.update();
        helper.assertTrue(sweep.getTurn().turning(), "a hopper beside the mill, inside the ring, shouldn't stop it, got " + sweep.getTurn());
        helper.succeed();
    }

    // ---- hitching

    @GameTest(template = FIELD, batch = BATCH)
    public static void leadingAnAnimalToTheSweepHitchesItAndSneakingTakesItBack(GameTestHelper helper) {
        MillSweepBlockEntity sweep = build(helper);
        Donkey donkey = helper.spawnWithNoFreeWill(EntityType.DONKEY, RING);
        Player player = PackAnimalTests.player(helper, new Vec3(11.5, 1, 7.5));
        donkey.setLeashedTo(player, true);
        helper.useBlock(SWEEP, player);
        helper.assertFalse(donkey.isLeashed(), "the lead should come off the player's hand");
        helper.assertTrue(MillSweeps.isHitched(donkey) && MillSweeps.sweepOf(donkey) == sweep && sweep.walker() == donkey,
                "right-clicking the sweep leading a donkey should hitch it");

        // One animal to a sweep.
        Mule mule = helper.spawnWithNoFreeWill(EntityType.MULE, new BlockPos(7, 1, 10));
        mule.setLeashedTo(player, true);
        helper.useBlock(SWEEP, player);
        helper.assertTrue(mule.getLeashHolder() == player && sweep.walker() == donkey, "the sweep should keep its donkey, the mule its lead");
        mule.dropLeash(true, false);

        // Sneaking takes the donkey back on the lead.
        player.setShiftKeyDown(true);
        helper.useBlock(SWEEP, player);
        helper.assertTrue(donkey.getLeashHolder() == player, "sneaking should put the donkey back on the player's lead");
        helper.assertFalse(MillSweeps.isHitched(donkey) || sweep.hasWalker(), "and unhitch it");

        // Breaking the sweep lets its animal go, dropping the lead.
        helper.assertTrue(sweep.hitch(mule), "the mule should hitch on now");
        helper.setBlock(SWEEP, Blocks.AIR);
        helper.assertFalse(MillSweeps.isHitched(mule), "breaking the sweep should free the mule");
        helper.assertTrue(leadsNear(helper, mule) == 1, "and drop its lead");
        helper.succeed();
    }

    @GameTest(template = FIELD, batch = BATCH)
    public static void anAnimalTakenFarFromTheSweepIsFreed(GameTestHelper helper) {
        MillSweepBlockEntity sweep = build(helper);
        Donkey donkey = helper.spawnWithNoFreeWill(EntityType.DONKEY, RING);
        sweep.hitch(donkey);
        Vec3 far = helper.absoluteVec(new Vec3(0.5, 1, 0.5));
        donkey.moveTo(far.x, far.y, far.z);
        sweep.update();
        helper.assertFalse(sweep.hasWalker() || MillSweeps.isHitched(donkey), "a donkey that far off should be free of the sweep");
        helper.assertTrue(sweep.getTurn().status() == MillSweepBlockEntity.Status.NO_ANIMAL, "and the sweep stand still, got " + sweep.getTurn());
        helper.assertTrue(leadsNear(helper, donkey) == 1, "its lead should drop");
        helper.succeed();
    }

    // ---- the walk

    @GameTest(template = FIELD, batch = BATCH, timeoutTicks = 400)
    public static void aHitchedDonkeyWalksTheSweepRound(GameTestHelper helper) {
        MillSweepBlockEntity sweep = build(helper);
        Donkey donkey = helper.spawn(EntityType.DONKEY, RING);
        helper.assertTrue(sweep.hitch(donkey), "the donkey should hitch on");
        Vec3 centre = helper.absoluteVec(new Vec3(SWEEP.getX() + 0.5, 0, SWEEP.getZ() + 0.5));
        double[] last = {angle(donkey, centre)};
        double[] travelled = {0.0};
        helper.onEachTick(() -> {
            double now = angle(donkey, centre);
            travelled[0] += Mth.wrapDegrees(Math.toDegrees(now - last[0]));
            last[0] = now;
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(Math.abs(travelled[0]) > 180.0, "the donkey should walk half way round, went " + Math.round(travelled[0]) + " degrees");
            double out = Math.hypot(donkey.getX() - centre.x, donkey.getZ() - centre.z);
            helper.assertTrue(out > 2.0 && out < 4.2, "it should keep to the ring, is " + out + " out");
            helper.assertTrue(MillSweeps.isHitched(donkey), "and stay hitched");
        });
    }

    @GameTest(template = FIELD, batch = BATCH)
    public static void walkingTheSweepIsHungryWork(GameTestHelper helper) {
        MillSweepBlockEntity sweep = build(helper);
        Donkey worker = helper.spawnWithNoFreeWill(EntityType.DONKEY, RING);
        Donkey idle = helper.spawnWithNoFreeWill(EntityType.DONKEY, new BlockPos(1, 1, 1));
        sweep.hitch(worker);
        ServerLevel level = helper.getLevel();
        AnimalCare.setFullness(worker, 80.0F);
        AnimalCare.setFullness(idle, 80.0F);
        AnimalCare.checkOn(level, worker);
        AnimalCare.checkOn(level, idle);
        float worked = 80.0F - AnimalCare.state(worker).fullness();
        float rested = 80.0F - AnimalCare.state(idle).fullness();
        helper.assertTrue(rested > 0.0F && Math.abs(worked - MillSweepBlockEntity.HUNGER_RATE * rested) < 1.0E-3F,
                "the working donkey should get hungry twice as fast, lost " + worked + " to " + rested);
        helper.succeed();
    }

    // ---- helpers

    /** A floor, and a Mill Sweep in the middle of the field one block up. */
    private static MillSweepBlockEntity build(GameTestHelper helper) {
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.SMOOTH_STONE);
            }
        }
        helper.setBlock(SWEEP, MillSweeps.MILL_SWEEP.get());
        return helper.getBlockEntity(SWEEP);
    }

    private static double angle(Entity entity, Vec3 centre) {
        return Math.atan2(entity.getZ() - centre.z, entity.getX() - centre.x);
    }

    private static int leadsNear(GameTestHelper helper, Entity entity) {
        List<ItemEntity> leads = helper.getLevel().getEntitiesOfClass(ItemEntity.class, entity.getBoundingBox().inflate(2.0),
                item -> item.getItem().is(Items.LEAD));
        return leads.stream().mapToInt(item -> item.getItem().getCount()).sum();
    }
}
