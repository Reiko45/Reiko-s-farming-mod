package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ShoreYard.YARD;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.fertilizer.FertilizedFarmlandBlock;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.Fertilizers;
import io.github.reiko45.reikosfarming.penguin.PenguinEntity;
import io.github.reiko45.reikosfarming.penguin.PenguinNestBoxBlock;
import io.github.reiko45.reikosfarming.penguin.Penguins;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for penguins and the Penguin Nest Box: marching in line and tobogganing over the snow, going to sea to fish and coming
 * ashore again, huddling up at night, an egg minded till it hatches (quicker kept warm), a pair to a nest box and the guano they
 * leave in it, wild ones coming, what guano does for farmland, and kinds and saving.
 *
 * <p>They run on the 25 by 25 dog yard laid with snow, some with a 9 by 9 pool two blocks deep in the middle.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PenguinTests {
    private static final String DAY = "penguins";
    private static final String NIGHT = "penguins_night";
    private static final int POOL_FROM = 8;
    private static final int POOL_TO = 16;
    private static final BlockPos BOX = new BlockPos(12, 2, 4);
    private static long timeBefore;
    private static double guanoBefore;

    private PenguinTests() {
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
        guanoBefore = Config.PENGUIN_GUANO_CHANCE.get();
        Config.PENGUIN_GUANO_CHANCE.set(1.0);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
        Config.PENGUIN_GUANO_CHANCE.set(guanoBefore);
    }

    @BeforeBatch(batch = NIGHT)
    public static void atNight(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.MIDNIGHT);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    // ---- getting about

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 1200)
    public static void penguinsMarchInLineAndTobogganOverTheSnow(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.SNOW_BLOCK);
        PenguinEntity leader = penguin(helper, new BlockPos(5, 2, 12));
        PenguinEntity second = penguin(helper, new BlockPos(4, 2, 13));
        PenguinEntity third = penguin(helper, new BlockPos(3, 2, 11));
        List<PenguinEntity> all = List.of(leader, second, third);
        boolean[] there = {false};
        helper.onEachTick(() -> {
            if (leader.onGround() && leader.getNavigation().isDone() && leader.getAhead() == null) { // back and forth across the yard
                Vec3 to = helper.absoluteVec(new Vec3(there[0] ? 3.5 : 21.5, 2.0, 12.5));
                there[0] = !there[0];
                leader.getNavigation().moveTo(to.x, to.y, to.z, 1.0);
            }
        });
        helper.succeedWhen(() -> {
            String doing = doing(helper, leader) + "; " + doing(helper, second) + "; " + doing(helper, third);
            helper.assertTrue(all.stream().mapToInt(PenguinEntity::slides).sum() > 0, "the penguins toboggan: " + doing);
            helper.assertTrue(all.stream().mapToInt(PenguinEntity::marches).sum() > 1, "and march along behind each other: " + doing);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 3000)
    public static void aHungryPenguinCatchesAFishAndComesAshoreAgain(GameTestHelper helper) {
        pool(helper);
        PenguinEntity penguin = penguin(helper, new BlockPos(5, 2, 12));
        Entity cod = helper.spawnWithNoFreeWill(EntityType.COD, new BlockPos(14, 0, 12));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(!cod.isAlive() && penguin.caught() == 1 && penguin.eaten() == 1 && !penguin.isHungry(),
                        "the penguin swims out, catches the cod and eats it: " + doing(helper, penguin)))
                .thenWaitUntil(() -> helper.assertTrue(!penguin.isInWater() && penguin.onGround(), "and comes ashore: " + doing(helper, penguin)))
                .thenExecute(() -> ShoreYard.cleanUp(helper))
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 1200)
    public static void atNightPenguinsHuddleUp(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.SNOW_BLOCK);
        List<PenguinEntity> colony = List.of(penguin(helper, new BlockPos(9, 2, 9)), penguin(helper, new BlockPos(14, 2, 10)),
                penguin(helper, new BlockPos(10, 2, 15)), penguin(helper, new BlockPos(14, 2, 14)));
        helper.assertTrue(colony.get(0).isBedtime(), "at night it's bedtime");
        helper.assertFalse(colony.get(0).isInHuddle(), "they start apart");
        helper.succeedWhen(() -> {
            for (PenguinEntity penguin : colony) {
                helper.assertTrue(penguin.isInHuddle() && penguin.getAction() == PenguinEntity.Action.HUDDLING,
                        "all four huddle up close: " + doing(helper, penguin));
            }
            helper.assertTrue(colony.get(0).isEggWarm(), "warm enough for an egg");
            ShoreYard.cleanUp(helper);
        });
    }

    // ---- eggs

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 400)
    public static void aPairGetsAnEggAndMindsItTillItHatches(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.SNOW_BLOCK);
        PenguinEntity mother = penguin(helper, new BlockPos(11, 2, 12));
        PenguinEntity father = penguin(helper, new BlockPos(12, 2, 12));
        mother.setKind(PenguinEntity.Kind.EMPEROR);
        father.setKind(PenguinEntity.Kind.EMPEROR);
        mother.fed();
        father.fed();
        mother.spawnChildFromBreeding(level, father);
        helper.assertTrue(mother.isBrooding() && !father.isBrooding(), "one of them has an egg to mind");
        helper.assertTrue(mother.getEggTicks() == Penguins.broodTime(), "with the brood time to go");
        helper.assertTrue(helper.getEntities(Penguins.ENTITY.get()).size() == 2, "and there's no chick yet");
        helper.assertFalse(mother.canFallInLove(), "she won't have another meanwhile");
        mother.brood(PenguinEntity.Kind.EMPEROR, 100);
        helper.succeedWhen(() -> {
            helper.assertTrue(mother.hatched() == 1 && !mother.isBrooding(), "the egg hatches: " + mother.getEggTicks() + " to go");
            List<PenguinEntity> chicks = helper.getEntities(Penguins.ENTITY.get()).stream().filter(PenguinEntity::isBaby).toList();
            helper.assertTrue(chicks.size() == 1 && chicks.get(0).getKind() == PenguinEntity.Kind.EMPEROR, "into an emperor chick");
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 200)
    public static void anEggGoesTwiceAsFastAtTheNestBox(GameTestHelper helper) {
        pool(helper);
        BlockPos box = box(helper);
        PenguinEntity home = helper.spawnWithNoFreeWill(Penguins.ENTITY.get(), new BlockPos(12, 2, 5));
        PenguinEntity away = helper.spawnWithNoFreeWill(Penguins.ENTITY.get(), new BlockPos(3, 2, 20));
        helper.assertTrue(Penguins.takeIn(helper.getLevel(), box, home), "one lives at the nest box");
        home.brood(PenguinEntity.Kind.GENTOO, 4000);
        away.brood(PenguinEntity.Kind.GENTOO, 4000);
        helper.startSequence()
                .thenIdle(100)
                .thenExecute(() -> {
                    helper.assertTrue(home.isEggWarm() && !away.isEggWarm(), "at the nest box the egg's warm: " + doing(helper, home));
                    int warm = 4000 - home.getEggTicks();
                    int cold = 4000 - away.getEggTicks();
                    helper.assertTrue(cold >= 80 && cold <= 120 && warm >= 160 && warm <= 240, "and goes twice as fast: " + warm + " to " + cold);
                    cleanUp(helper);
                })
                .thenSucceed();
    }

    // ---- the nest box

    @GameTest(template = YARD, batch = DAY)
    public static void aNestBoxTakesAPairAndTheyLeaveGuanoInIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        pool(helper);
        BlockPos box = box(helper);
        ShoreYard.assertSays(helper, PenguinNestBoxBlock.status(level, box), "block.reikosfarming.penguin_nest_box.inland",
                "the test world's plains are no coast, and the box says so");
        PenguinEntity first = helper.spawnWithNoFreeWill(Penguins.ENTITY.get(), new BlockPos(9, 2, 5));
        PenguinEntity second = helper.spawnWithNoFreeWill(Penguins.ENTITY.get(), new BlockPos(15, 2, 5));
        PenguinEntity third = helper.spawnWithNoFreeWill(Penguins.ENTITY.get(), new BlockPos(17, 2, 5));
        helper.assertTrue(Penguins.takeIn(level, box, first) && Penguins.takeIn(level, box, second), "a pair moves in");
        helper.assertTrue(first.getSide() != second.getSide() && first.homeSpot().distanceTo(second.homeSpot()) > 0.5, "each to its own side of the door");
        helper.assertFalse(Penguins.takeIn(level, box, third), "a third is turned away");
        ShoreYard.assertSays(helper, PenguinNestBoxBlock.status(level, box), "block.reikosfarming.penguin_nest_box.lived_in", "a lived-in box says so");

        RandomSource random = RandomSource.create(2L);
        helper.assertTrue(Penguins.leaveGuano(level, box, random) == 2, "each of them leaves some guano");
        Penguins.leaveGuano(level, box, random);
        helper.assertTrue(Penguins.leaveGuano(level, box, random) == PenguinNestBoxBlock.MAX_GUANO, "till the box is full");
        helper.assertBlockProperty(BOX, PenguinNestBoxBlock.GUANO, PenguinNestBoxBlock.MAX_GUANO);

        IItemHandler hopper = level.getCapability(Capabilities.ItemHandler.BLOCK, box, Direction.DOWN);
        helper.assertTrue(hopper != null && hopper.extractItem(0, 1, false).is(Penguins.GUANO.get()), "a hopper can take it out");
        helper.assertBlockProperty(BOX, PenguinNestBoxBlock.GUANO, PenguinNestBoxBlock.MAX_GUANO - 1);
        helper.assertTrue(hopper.insertItem(0, new ItemStack(Penguins.GUANO.get()), false).getCount() == 1, "but not put any in");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.useBlock(BOX, player);
        helper.assertTrue(player.getInventory().countItem(Penguins.GUANO.get()) == PenguinNestBoxBlock.MAX_GUANO - 1, "an empty hand takes the rest");
        helper.assertBlockProperty(BOX, PenguinNestBoxBlock.GUANO, 0);
        Penguins.leaveGuano(level, box, random);
        level.destroyBlock(box, true);
        int dropped = level.getEntitiesOfClass(ItemEntity.class, helper.getBounds()).stream().map(ItemEntity::getItem)
                .filter(stack -> stack.is(Penguins.GUANO.get())).mapToInt(ItemStack::getCount).sum();
        helper.assertTrue(dropped == 2, "broken, it drops the guano in it: " + dropped);
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void aPairOfWildPenguinsComesToANestBox(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        pool(helper);
        BlockPos box = box(helper);
        RandomSource random = RandomSource.create(6L);
        List<PenguinEntity> pair = Penguins.arrive(level, box, random);
        helper.assertTrue(pair.size() == 2, "two penguins come: " + pair.size());
        helper.assertTrue(pair.get(0).getKind() == pair.get(1).getKind(), "of a kind");
        helper.assertTrue(pair.stream().allMatch(penguin -> box.equals(penguin.getHome()) && !penguin.isBaby()), "to live at the box");
        helper.assertTrue(Penguins.arrive(level, box, random).isEmpty(), "and no more after them");
        pair.forEach(Entity::discard);
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void penguinGuanoWorksLikeQualityFertilizer(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.DIRT);
        for (int x = 10; x <= 14; x++) {
            for (int z = 10; z <= 14; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.FARMLAND);
            }
        }
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack guano = new ItemStack(Penguins.GUANO.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, guano);
        BlockPos middle = helper.absolutePos(new BlockPos(12, 1, 12));
        guano.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(middle).add(0, 0.5, 0), Direction.UP, middle, false)));
        helper.assertTrue(guano.getCount() == 1, "it takes one");
        for (int x = 11; x <= 13; x++) {
            for (int z = 11; z <= 13; z++) {
                helper.assertBlockPresent(Fertilizers.FERTILIZED_FARMLAND.get(), new BlockPos(x, 1, z));
                helper.assertBlockProperty(new BlockPos(x, 1, z), FertilizedFarmlandBlock.FERTILIZER, FertilizerType.QUALITY);
            }
        }
        helper.assertBlockPresent(Blocks.FARMLAND, new BlockPos(10, 1, 12));
        helper.succeed();
    }

    // ---- kinds and saving

    @GameTest(template = YARD, batch = DAY)
    public static void aPenguinKeepsItsKindEggAndNestBoxWhenSaved(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.SNOW_BLOCK);
        BlockPos box = box(helper);
        PenguinEntity penguin = helper.spawnWithNoFreeWill(Penguins.ENTITY.get(), new BlockPos(12, 2, 6));
        penguin.setKind(PenguinEntity.Kind.EMPEROR);
        float emperor = penguin.getBbHeight();
        penguin.setHome(box, 1);
        penguin.brood(PenguinEntity.Kind.AFRICAN, 700);
        CompoundTag saved = new CompoundTag();
        penguin.saveWithoutId(saved);
        PenguinEntity copy = Penguins.ENTITY.get().create(level);
        copy.load(saved);
        helper.assertTrue(copy.getKind() == PenguinEntity.Kind.EMPEROR, "its kind keeps");
        helper.assertTrue(copy.isBrooding() && copy.getEggTicks() == 700, "and its egg");
        helper.assertTrue(box.equals(copy.getHome()) && copy.getSide() == 1, "and its nest box");
        copy.discard();
        PenguinEntity chick = penguin.hatch(level);
        helper.assertTrue(chick != null && chick.isBaby() && chick.getKind() == PenguinEntity.Kind.AFRICAN, "what's in the egg is what hatches");
        penguin.setKind(PenguinEntity.Kind.AFRICAN);
        penguin.refreshDimensions();
        helper.assertTrue(penguin.getBbHeight() < emperor, "an emperor stands taller than an African penguin");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- helpers

    private static void pool(GameTestHelper helper) {
        ShoreYard.pool(helper, Blocks.SNOW_BLOCK, POOL_FROM, POOL_TO, 2);
    }

    /** A nest box north of the pool, its way in to the water. Returns where it is in the level. */
    private static BlockPos box(GameTestHelper helper) {
        helper.setBlock(BOX, Penguins.NEST_BOX.get().defaultBlockState().setValue(PenguinNestBoxBlock.FACING, Direction.SOUTH));
        return helper.absolutePos(BOX);
    }

    private static PenguinEntity penguin(GameTestHelper helper, BlockPos pos) {
        PenguinEntity penguin = helper.spawn(Penguins.ENTITY.get(), pos);
        penguin.setKind(PenguinEntity.Kind.GENTOO);
        return penguin;
    }

    private static void cleanUp(GameTestHelper helper) {
        helper.setBlock(BOX, Blocks.AIR);
        ShoreYard.cleanUp(helper);
    }

    private static String doing(GameTestHelper helper, PenguinEntity penguin) {
        return penguin.getAction() + (penguin.isHungry() ? ", hungry" : "") + ", swum " + penguin.swimTicks() + ", marched "
                + penguin.marches() + ", slid " + penguin.slides() + ", " + AnimalWatch.whatItIsDoing(helper, penguin);
    }
}
