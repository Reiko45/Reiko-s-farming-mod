package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizers;
import io.github.reiko45.reikosfarming.marsupial.MarsupialEntity;
import io.github.reiko45.reikosfarming.wombat.WombatCubesBlock;
import io.github.reiko45.reikosfarming.wombat.WombatEntity;
import io.github.reiko45.reikosfarming.wombat.Wombats;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for wombats: digging a burrow and sleeping the day in it, not by a field, diving down one when they're frightened, a rump
 * that shrugs off a blow, the cubes they leave at night and what those do for a crop, and saving it all.
 *
 * <p>They run on the 25 by 25 dog yard. A wombat finds burrows up to 20 blocks away, and one with nowhere to live may dig one
 * anywhere, so each that has a wombat at its business has its batch to itself. They look for the
 * ground from above, so those that dig or leave cubes need the yard open to the sky.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WombatTests {
    private static final String DAY = "wombats";
    private static final String DIGGING = "wombats_digging";
    private static final String FRIGHT = "wombats_fright";
    private static final String NIGHT = "wombats_night";
    private static final BlockPos BURROW = new BlockPos(12, 2, 12);
    private static long timeBefore;
    private static double cubeChanceBefore;

    private WombatTests() {
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @BeforeBatch(batch = DIGGING)
    public static void beforeDigging(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = DIGGING)
    public static void afterDigging(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @BeforeBatch(batch = FRIGHT)
    public static void beforeFright(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.MIDNIGHT);
    }

    @AfterBatch(batch = FRIGHT)
    public static void afterFright(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @BeforeBatch(batch = NIGHT)
    public static void atNight(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.MIDNIGHT);
        cubeChanceBefore = Config.WOMBAT_CUBE_CHANCE.get();
        Config.WOMBAT_CUBE_CHANCE.set(1.0);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
        Config.WOMBAT_CUBE_CHANCE.set(cubeChanceBefore);
    }

    // ---- burrows

    @GameTest(template = ShoreYard.YARD, batch = DIGGING, timeoutTicks = 2400, skyAccess = true)
    public static void aWombatDigsABurrowAndSleepsTheDayInIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        for (int x = 0; x < ShoreYard.SIZE; x++) {
            helper.setBlock(new BlockPos(x, 1, 8), Blocks.FARMLAND);
        }
        WombatEntity wombat = wombat(helper, 12, 13);
        helper.succeedWhen(() -> {
            BlockPos pos = wombat.getDenPos();
            helper.assertTrue(pos != null && level.getBlockState(pos).is(Wombats.BURROW), "it digs a burrow: " + AnimalWatch.whatItIsDoing(helper, wombat));
            helper.assertTrue(level.getBlockEntity(pos) instanceof DenBlockEntity den && den.insideCount() == 1 && den.isResident(wombat.getUUID()),
                    "and goes to sleep in it");
            int fromField = Math.abs(helper.relativePos(pos).getZ() - 8);
            helper.assertTrue(fromField > 2, "well away from the field: " + fromField);
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = ShoreYard.YARD, batch = FRIGHT, timeoutTicks = 300)
    public static void aFrightenedWombatDivesDownTheNearestBurrow(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        DenBlockEntity burrow = burrow(helper);
        WombatEntity wombat = wombat(helper, 12, 6);
        helper.assertFalse(burrow.isResident(wombat.getUUID()), "it isn't its own");
        helper.startSequence()
                .thenExecuteAfter(5, () -> wombat.bolt(wombat.position().add(0.0, 0.0, -3.0), MarsupialEntity.BOLT_TIME))
                .thenWaitUntil(() -> helper.assertTrue(burrow.isInside(wombat.getUUID()), "down the hole it goes: " + AnimalWatch.whatItIsDoing(helper, wombat)))
                .thenExecute(() -> {
                    helper.setBlock(BURROW, Blocks.AIR);
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    // ---- its rump

    @GameTest(template = ShoreYard.YARD, batch = DAY, timeoutTicks = 40)
    public static void aBlowFromBehindHardlyHurtsIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        WombatEntity behind = helper.spawnWithNoFreeWill(Wombats.ENTITY.get(), new BlockPos(10, 2, 12));
        WombatEntity front = helper.spawnWithNoFreeWill(Wombats.ENTITY.get(), new BlockPos(14, 2, 12));
        Mob husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(12, 2, 16));
        for (WombatEntity wombat : new WombatEntity[] {behind, front}) {
            wombat.setBaby(false);
            wombat.yBodyRot = 0.0F; // looking south
        }
        husk.setPos(behind.position().add(0.0, 0.0, -1.5));
        behind.hurt(level.damageSources().mobAttack(husk), 8.0F);
        husk.setPos(front.position().add(0.0, 0.0, 1.5));
        front.hurt(level.damageSources().mobAttack(husk), 8.0F);
        helper.assertTrue(front.getMaxHealth() - front.getHealth() == 8.0F, "from in front it takes the whole of it: " + front.getHealth());
        helper.assertTrue(behind.getMaxHealth() - behind.getHealth() == 8.0F * Wombats.RUMP_ARMOUR, "from behind, a quarter: " + behind.getHealth());
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- cubes

    @GameTest(template = ShoreYard.YARD, batch = NIGHT, timeoutTicks = 3000, skyAccess = true)
    public static void atNightAWombatLeavesCubesNearItsBurrow(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        DenBlockEntity burrow = burrow(helper);
        WombatEntity wombat = wombat(helper, 12, 8);
        burrow.settle(wombat);
        BlockPos home = helper.absolutePos(BURROW);
        helper.succeedWhen(() -> {
            helper.assertTrue(Wombats.pilesNear(helper.getLevel(), home) == 1, "a pile of cubes: " + AnimalWatch.whatItIsDoing(helper, wombat));
            helper.setBlock(BURROW, Blocks.AIR);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = ShoreYard.YARD, batch = DAY, timeoutTicks = 40)
    public static void cubesStackAndFeedTheSoil(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack cubes = new ItemStack(Wombats.CUBES_ITEM.get(), 8);
        player.setItemInHand(InteractionHand.MAIN_HAND, cubes);

        BlockPos ground = new BlockPos(5, 1, 5);
        for (int i = 0; i < WombatCubesBlock.MAX_CUBES; i++) {
            cubes.useOn(clickOn(helper, player, i == 0 ? ground : ground.above()));
        }
        BlockState pile = helper.getBlockState(ground.above());
        helper.assertTrue(pile.is(Wombats.CUBES) && pile.getValue(WombatCubesBlock.CUBES) == WombatCubesBlock.MAX_CUBES, "four to a pile: " + pile);
        int dropped = Block.getDrops(pile, level, helper.absolutePos(ground.above()), null).stream().mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(dropped == WombatCubesBlock.MAX_CUBES, "and four come back: " + dropped);

        BlockPos field = new BlockPos(15, 1, 15);
        for (int x = 14; x <= 16; x++) {
            for (int z = 14; z <= 16; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.FARMLAND);
            }
        }
        helper.setBlock(field.above(), Blocks.WHEAT);
        cubes.useOn(clickOn(helper, player, field.above()));
        helper.assertTrue(SoilFertilizers.get(level, helper.absolutePos(field)) == FertilizerType.GROWTH
                && SoilFertilizers.get(level, helper.absolutePos(field.offset(1, 0, 1))) == FertilizerType.GROWTH, "worked into the field round the crop");
        helper.assertTrue(cubes.getCount() == 8 - WombatCubesBlock.MAX_CUBES - 1, "one was enough: " + cubes);
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- saving

    @GameTest(template = ShoreYard.YARD, batch = DAY, timeoutTicks = 40)
    public static void wombatsKeepTheirBurrowsWhenSaved(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        DenBlockEntity burrow = burrow(helper);
        WombatEntity wombat = helper.spawnWithNoFreeWill(Wombats.ENTITY.get(), new BlockPos(12, 2, 10));
        wombat.setCoat(1);
        helper.assertTrue(burrow.settle(wombat), "it moves in");
        WombatEntity loaded = Wombats.ENTITY.get().create(helper.getLevel());
        loaded.load(wombat.saveWithoutId(new CompoundTag()));
        helper.assertTrue(helper.absolutePos(BURROW).equals(loaded.getDenPos()) && loaded.getCoat() == 1, "it knows where it lives: " + loaded.getDenPos());
        helper.assertTrue(loaded.isRestTime(), "and by day, it sleeps");
        helper.setBlock(BURROW, Blocks.AIR);
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- helpers

    private static WombatEntity wombat(GameTestHelper helper, int x, int z) {
        WombatEntity wombat = helper.spawn(Wombats.ENTITY.get(), new BlockPos(x, 2, z));
        wombat.setBaby(false);
        return wombat;
    }

    /** An empty burrow in the middle of the yard. */
    private static DenBlockEntity burrow(GameTestHelper helper) {
        helper.setBlock(BURROW, Wombats.BURROW.get());
        return helper.getBlockEntity(BURROW);
    }

    private static UseOnContext clickOn(GameTestHelper helper, Player player, BlockPos pos) {
        BlockPos at = helper.absolutePos(pos);
        return new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at).add(0.0, 0.5, 0.0), Direction.UP, at, false));
    }
}
