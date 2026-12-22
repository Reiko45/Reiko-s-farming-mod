package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.eucalyptus.EucalyptusTrees;
import io.github.reiko45.reikosfarming.koala.KoalaEntity;
import io.github.reiko45.reikosfarming.koala.Koalas;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.swallow.Flies;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for koalas and eucalyptus trees: climbing one and sleeping up it all day, munching and dropping sprigs at night, coming down
 * to a mate, falling with the tree, moving into a grove, and saving where they are; a sapling growing, and what the oil does.
 *
 * <p>They run on the 25 by 25 dog yard, open to the sky, with the trees near the middle of it: a koala looks for a tree up to 16
 * blocks away. The trees stand taller than the yard, so each test takes its own away.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class KoalaTests {
    private static final String DAY = "koalas";
    private static final String NIGHT = "koalas_night";
    private static final BlockPos TREE = new BlockPos(12, 2, 12);
    /** How many logs the test's trees have. */
    private static final int LOGS = 6;
    private static long timeBefore;
    private static double sprigChanceBefore;

    private KoalaTests() {
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @BeforeBatch(batch = NIGHT)
    public static void atNight(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.MIDNIGHT);
        sprigChanceBefore = Config.KOALA_SPRIG_CHANCE.get();
        Config.KOALA_SPRIG_CHANCE.set(1.0);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
        Config.KOALA_SPRIG_CHANCE.set(sprigChanceBefore);
    }

    // ---- up a tree

    @GameTest(template = ShoreYard.YARD, batch = DAY, timeoutTicks = 1000, skyAccess = true)
    public static void aKoalaClimbsATreeAndSleepsNearTheTop(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        tree(helper, TREE);
        KoalaEntity koala = helper.spawn(Koalas.ENTITY.get(), new BlockPos(8, 2, 12));
        koala.setBaby(false);
        double ground = koala.getY();
        helper.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertTrue(koala.isClimbing() && koala.isAsleep(), "asleep up its tree: " + AnimalWatch.whatItIsDoing(helper, koala));
                    helper.assertTrue(koala.getY() > ground + LOGS - 2.5, "near the top of it: " + (koala.getY() - ground));
                    helper.assertTrue(koala.perch().trunk().equals(helper.absolutePos(TREE)), "that one");
                })
                .thenIdle(40)
                .thenExecute(() -> {
                    helper.assertTrue(koala.isAsleep() && koala.getY() > ground + LOGS - 2.5, "it holds on in its sleep");
                    helper.assertTrue(Koalas.isTaken(helper.getLevel(), helper.absolutePos(TREE), null), "nobody else climbs that tree");
                    cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = ShoreYard.YARD, batch = NIGHT, timeoutTicks = 2000, skyAccess = true)
    public static void atNightItMunchesLeavesAndDropsSprigs(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        tree(helper, TREE);
        KoalaEntity koala = koalaUp(helper, TREE);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(koala.getAction() == KoalaEntity.Action.EATING, "it's awake, and has a meal: "
                        + AnimalWatch.whatItIsDoing(helper, koala)))
                .thenWaitUntil(() -> helper.assertTrue(sprigs(helper) == 1, "and drops a sprig: " + sprigs(helper)))
                .thenExecute(() -> {
                    helper.assertTrue(koala.isClimbing(), "still up there");
                    cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = ShoreYard.YARD, batch = DAY, timeoutTicks = 1500, skyAccess = true)
    public static void aPairComesDownAndTheJoeyRidesOnItsMothersBack(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        BlockPos other = TREE.offset(4, 0, 0);
        tree(helper, TREE);
        tree(helper, other);
        KoalaEntity one = koalaUp(helper, TREE);
        KoalaEntity two = koalaUp(helper, other);
        one.setInLove(null);
        two.setInLove(null);
        helper.assertTrue(one.wantsDown() && one.isClimbing(), "there's something to come down for");
        helper.succeedWhen(() -> {
            helper.assertTrue(one.isCarrying() != two.isCarrying(), "one of them has a joey on her back: " + AnimalWatch.whatItIsDoing(helper, one));
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(KoalaEntity.class, helper.getBounds()).size() == 2, "the joey's not on its own");
            cleanUp(helper);
        });
    }

    @GameTest(template = ShoreYard.YARD, batch = DAY, timeoutTicks = 200, skyAccess = true)
    public static void aKoalaComesDownWithItsTree(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        tree(helper, TREE);
        KoalaEntity koala = koalaUp(helper, TREE);
        helper.startSequence()
                .thenExecuteAfter(20, () -> {
                    helper.assertTrue(koala.isAsleep(), "fast asleep");
                    for (int y = 0; y < LOGS; y++) {
                        helper.setBlock(TREE.above(y), Blocks.AIR);
                    }
                })
                .thenWaitUntil(() -> helper.assertTrue(!koala.isClimbing() && koala.onGround() && !koala.isAsleep(), "it's on the ground, and awake: "
                        + AnimalWatch.whatItIsDoing(helper, koala)))
                .thenExecute(() -> {
                    helper.assertTrue(koala.isAlive(), "and none the worse for it");
                    cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = ShoreYard.YARD, batch = DAY, timeoutTicks = 60, skyAccess = true)
    public static void koalasMoveIntoAGroveOfThreeTrees(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        List<BlockPos> trees = List.of(new BlockPos(9, 2, 9), new BlockPos(15, 2, 9), new BlockPos(12, 2, 14));
        tree(helper, trees.get(0));
        tree(helper, trees.get(1));
        BlockPos first = helper.absolutePos(trees.getFirst());
        helper.assertTrue(Koalas.treesNear(level, first, Koalas.GROVE_REACH).size() == 2, "two trees: " + Koalas.treesNear(level, first, Koalas.GROVE_REACH));
        helper.assertTrue(Koalas.moveIn(level, first, level.getRandom()) == null, "two trees aren't a grove");
        tree(helper, trees.get(2));
        KoalaEntity koala = Koalas.moveIn(level, first, level.getRandom());
        helper.assertTrue(koala != null && koala.isClimbing() && !koala.isBaby(), "with three, a koala moves in, up a trunk already: " + koala);
        helper.assertTrue(Koalas.moveIn(level, first, level.getRandom()) == null, "one koala to three trees");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = ShoreYard.YARD, batch = DAY, timeoutTicks = 40, skyAccess = true)
    public static void koalasKeepTheirTreesWhenSaved(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        tree(helper, TREE);
        KoalaEntity koala = koalaUp(helper, TREE);
        koala.setCoat(2);
        helper.assertTrue(koala.isFood(new ItemStack(EucalyptusTrees.SPRIG.get())) && !koala.isFood(new ItemStack(Items.WHEAT)),
                "eucalyptus, and nothing else");
        CompoundTag saved = koala.saveWithoutId(new CompoundTag());
        KoalaEntity loaded = Koalas.ENTITY.get().create(helper.getLevel());
        loaded.load(saved);
        helper.assertTrue(loaded.isClimbing() && loaded.perch().equals(koala.perch()) && loaded.isNoGravity(), "still up its tree: " + loaded.perch());
        helper.assertTrue(loaded.getCoat() == 2, "in the same coat");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- the trees

    @GameTest(template = ShoreYard.YARD, batch = DAY, timeoutTicks = 40, skyAccess = true)
    public static void aSaplingGrowsIntoATallGumTree(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        helper.setBlock(TREE, EucalyptusTrees.SAPLING.get());
        BlockPos pos = helper.absolutePos(TREE);
        boolean grown = EucalyptusTrees.GROWER.growTree(level, level.getChunkSource().getGenerator(), pos, level.getBlockState(pos), level.getRandom());
        boolean log = level.getBlockState(pos).is(EucalyptusTrees.LOG);
        Koalas.Perch perch = Koalas.perchOn(level, pos);
        cleanUp(helper);
        helper.assertTrue(grown && log, "it grows");
        helper.assertTrue(perch != null, "with a trunk a koala can climb");
        helper.succeed();
    }

    @GameTest(template = ShoreYard.YARD, batch = DAY, timeoutTicks = 40, skyAccess = true)
    public static void eucalyptusOilKeepsFliesOffAndMakesCropSpray(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, TREE);
        helper.assertTrue(Flies.infest(cow), "a cow with flies");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack oil = new ItemStack(EucalyptusTrees.OIL.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, oil);
        helper.assertTrue(oil.interactLivingEntity(player, cow, InteractionHand.MAIN_HAND).consumesAction(), "the oil's rubbed in");
        helper.assertFalse(Flies.hasFlies(cow), "and the flies are gone");
        helper.assertTrue(EucalyptusTrees.isFlyProof(cow) && !Flies.infest(cow), "and stay away");
        helper.assertTrue(player.getMainHandItem().is(Items.GLASS_BOTTLE), "the bottle's left: " + player.getMainHandItem());

        ItemStack water = new ItemStack(Items.POTION);
        water.set(DataComponents.POTION_CONTENTS, new PotionContents(Potions.WATER));
        ItemStack spray = HotPepperTests.craft(level, List.of(water, new ItemStack(EucalyptusTrees.OIL.get())));
        helper.assertTrue(spray.is(ModRegistries.CROP_SPRAY.get()), "with water it's Crop Spray, not " + spray);
        cleanUp(helper);
        helper.succeed();
    }

    // ---- helpers

    /** A eucalyptus tree with {@value #LOGS} logs, its foot at {@code foot}, and a flat crown on top. */
    private static void tree(GameTestHelper helper, BlockPos foot) {
        for (int y = 0; y < LOGS; y++) {
            helper.setBlock(foot.above(y), EucalyptusTrees.LOG.get());
        }
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                helper.setBlock(foot.offset(x, LOGS, z), EucalyptusTrees.LEAVES.get().defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
            }
        }
    }

    /** A grown koala holding on near the top of the tree at {@code foot}. */
    private static KoalaEntity koalaUp(GameTestHelper helper, BlockPos foot) {
        KoalaEntity koala = helper.spawn(Koalas.ENTITY.get(), foot.west());
        koala.setBaby(false);
        Koalas.Perch perch = Koalas.perchOn(helper.getLevel(), helper.absolutePos(foot));
        helper.assertTrue(perch != null && perch.height() == LOGS, "a trunk to climb: " + perch);
        koala.putUp(perch, LOGS - 1);
        return koala;
    }

    /** Takes away the test's trees, right up to the top, and its animals and sprigs. */
    private static void cleanUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos.betweenClosedStream(helper.getBounds().expandTowards(0.0, 24.0, 0.0)).forEach(pos -> {
            if (level.getBlockState(pos).is(EucalyptusTrees.LEAVES) || level.getBlockState(pos).is(EucalyptusTrees.LOG)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        });
        ShoreYard.cleanUp(helper);
    }

    private static int sprigs(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds(), item -> item.getItem().is(EucalyptusTrees.SPRIG.get()))
                .stream().mapToInt(item -> item.getItem().getCount()).sum();
    }
}
