package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.critter.NightCritters;
import io.github.reiko45.reikosfarming.leather.Tanning;
import io.github.reiko45.reikosfarming.porcupine.PorcupineEntity;
import io.github.reiko45.reikosfarming.porcupine.Porcupines;
import io.github.reiko45.reikosfarming.porcupine.QuillMatBlock;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.pathfinder.Path;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for porcupines and Quill Mats: one climbing a tree by day to doze, and gnawing the bark off a wild tree (but not a post)
 * at night; bristling at a wolf and pricking what bites it; shedding a quill, and being brushed for more once a day; keeping its
 * coat; and what won't walk over a Quill Mat, and whom it pricks.
 *
 * <p>They run on the 25 by 25 dog yard with a grass floor. Each removes its own animals and blocks.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PorcupineTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final int YARD_SIZE = 25;
    private static final String DAY = "porcupines";
    private static final String NIGHT = "porcupines_at_night";
    private static final long NOON = 6000L;
    private static final long MIDNIGHT = 18000L;
    private static final BlockPos TREE = new BlockPos(9, 1, 9);
    private static long timeBefore;

    private PorcupineTests() {
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        timeBefore = level.getDayTime();
        atTime(level, NOON);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        atTime(level, timeBefore);
    }

    @BeforeBatch(batch = NIGHT)
    public static void atNight(ServerLevel level) {
        timeBefore = level.getDayTime();
        atTime(level, MIDNIGHT);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        atTime(level, timeBefore);
    }

    // ---- trees

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 700, skyAccess = true)
    public static void byDayAPorcupineClimbsATreeAndDozesThere(GameTestHelper helper) {
        ground(helper);
        tree(helper, false);
        PorcupineEntity porcupine = porcupine(helper, new BlockPos(13, 1, 11));
        helper.succeedWhen(() -> {
            helper.assertTrue(porcupine.getY() >= helper.absolutePos(TREE).getY() + Porcupines.MIN_CLIMB - 1.01,
                    "it climbs the trunk: " + AnimalWatch.whatItIsDoing(helper, porcupine));
            helper.assertTrue(porcupine.isClimbing() && porcupine.getAction() == PorcupineEntity.Action.DOZING,
                    "and dozes, clinging on: " + porcupine.getAction());
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 900, skyAccess = true)
    public static void atNightAPorcupineGnawsTheBarkOffAWildTree(GameTestHelper helper) {
        ground(helper);
        tree(helper, true);
        PorcupineEntity porcupine = porcupine(helper, new BlockPos(13, 1, 11));
        helper.succeedWhen(() -> {
            helper.assertTrue(porcupine.gnawedTonight() >= 1, "it gnaws the tree: " + AnimalWatch.whatItIsDoing(helper, porcupine));
            helper.assertBlockState(TREE, state -> state.is(Blocks.STRIPPED_OAK_LOG), () -> "which leaves the log at its foot stripped");
            helper.assertTrue(count(helper, Tanning.TANBARK.get()) >= 1, "and drops a piece of Tanbark");
            helper.assertBlockState(TREE.above(2), state -> state.is(Blocks.OAK_LOG), () -> "the rest of the tree stands");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY)
    public static void porcupinesLeavePostsAndStrippedLogsBe(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        tree(helper, false);
        BlockPos beside = helper.absolutePos(TREE.east(3));
        helper.assertTrue(Porcupines.findBark(level, beside, 6) == null, "a post with no leaves was built: no gnawing that");
        helper.assertTrue(Porcupines.findPerch(level, beside, 6) != null, "but it'll climb one");
        tree(helper, true);
        helper.assertTrue(helper.absolutePos(TREE).equals(Porcupines.findBark(level, beside, 6)), "a wild tree it gnaws at the foot");
        helper.assertTrue(Porcupines.gnaw(level, helper.absolutePos(TREE)), "off comes the bark");
        helper.assertFalse(Porcupines.gnaw(level, helper.absolutePos(TREE)), "and then there's none left there");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- quills

    @GameTest(template = YARD, batch = DAY)
    public static void aPorcupineBristlesAtAWolfAndPricksWhatBitesIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        PorcupineEntity porcupine = porcupine(helper, new BlockPos(12, 1, 12));
        helper.assertTrue(porcupine.nearestThreat() == null && !porcupine.isBristled(), "it's calm with no one about");
        Wolf wolf = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(14, 1, 12));
        helper.assertTrue(porcupine.nearestThreat() == wolf, "a wolf is a threat");
        helper.succeedWhen(() -> {
            helper.assertTrue(porcupine.isBristled(), "up go its quills: " + AnimalWatch.whatItIsDoing(helper, porcupine));
            float before = wolf.getHealth();
            wolf.setTarget(porcupine);
            porcupine.hurt(level.damageSources().mobAttack(wolf), 1.0F);
            helper.assertTrue(wolf.getHealth() < before, "a bite costs the wolf a hide full of quills");
            helper.assertTrue(wolf.getTarget() == null, "and it thinks better of it");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY)
    public static void aPorcupineShedsQuillsAndCanBeBrushedOnceADay(GameTestHelper helper) {
        ground(helper);
        PorcupineEntity porcupine = porcupine(helper, new BlockPos(12, 1, 12));
        porcupine.setQuillTime(2);
        helper.runAfterDelay(6, () -> {
            helper.assertTrue(count(helper, Porcupines.QUILL.get()) == 1, "it sheds a quill when it's due, found "
                    + count(helper, Porcupines.QUILL.get()));
            helper.assertTrue(porcupine.getQuillTime() > 100, "and starts on the next");

            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            ItemStack brush = new ItemStack(BuiltInRegistries.ITEM.getTag(AnimalCare.BRUSHES).orElseThrow().get(0));
            player.setItemInHand(InteractionHand.MAIN_HAND, brush);
            helper.assertFalse(porcupine.brushedToday(), "nobody has brushed it yet");
            porcupine.mobInteract(player, InteractionHand.MAIN_HAND);
            int brushed = count(helper, Porcupines.QUILL.get()) - 1;
            helper.assertTrue(brushed >= 1 && brushed <= 2, "brushing gives a quill or two, gave " + brushed);
            helper.assertTrue(porcupine.brushedToday(), "that's it for today");
            porcupine.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(count(helper, Porcupines.QUILL.get()) == brushed + 1, "no more the same day");

            porcupine.setCoat(PorcupineEntity.Coat.WHITE);
            CompoundTag saved = new CompoundTag();
            porcupine.saveWithoutId(saved);
            PorcupineEntity copy = Porcupines.ENTITY.get().create(helper.getLevel());
            copy.load(saved);
            helper.assertTrue(copy.getCoat() == PorcupineEntity.Coat.WHITE && copy.brushedToday(), "its coat keeps, and its brushing");
            copy.discard();
            cleanUp(helper);
            helper.succeed();
        });
    }

    // ---- Quill Mats

    @GameTest(template = YARD, batch = DAY)
    public static void wildRaidersWontCrossQuillMatsButTheFarmsAnimalsDo(GameTestHelper helper) {
        ground(helper);
        // A row of mats from wall to wall.
        for (int x = 0; x < YARD_SIZE; x++) {
            helper.setBlock(new BlockPos(x, 1, 12), Porcupines.QUILL_MAT.get());
        }
        Mob rabbit = helper.spawn(EntityType.RABBIT, new BlockPos(6, 1, 16));
        Mob raccoon = helper.spawn(NightCritters.RACCOON.get(), new BlockPos(10, 1, 16));
        Mob cow = helper.spawn(EntityType.COW, new BlockPos(18, 1, 16));
        helper.runAfterDelay(5, () -> {
            helper.assertFalse(reaches(helper, rabbit, new BlockPos(6, 1, 8)), "a rabbit won't set foot on the mats");
            helper.assertFalse(reaches(helper, raccoon, new BlockPos(10, 1, 8)), "nor will a raccoon");
            helper.assertTrue(reaches(helper, cow, new BlockPos(18, 1, 8)), "a cow steps over them");
            cleanUp(helper);
            helper.succeed();
        });
    }

    @GameTest(template = YARD, batch = DAY)
    public static void quillMatsPrickMonstersAndBareFeet(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        BlockPos mat = new BlockPos(12, 1, 12);
        helper.setBlock(mat, Porcupines.QUILL_MAT.get());
        LivingEntity husk = helper.spawnWithNoFreeWill(EntityType.HUSK, mat);
        LivingEntity cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(16, 1, 12));
        helper.assertTrue(QuillMatBlock.pricks(husk), "it pricks a monster");
        helper.assertFalse(QuillMatBlock.pricks(cow), "but not a cow");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(QuillMatBlock.pricks(player), "it pricks bare feet");
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
        helper.assertFalse(QuillMatBlock.pricks(player), "but not through boots");
        helper.succeedWhen(() -> {
            helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "the husk standing on it is hurt");
            cleanUp(helper);
        });
    }

    // ---- helpers

    private static void atTime(ServerLevel level, long time) {
        level.setDayTime(time);
        level.updateSkyBrightness();
    }

    private static void ground(GameTestHelper helper) {
        for (int x = 0; x < YARD_SIZE; x++) {
            for (int z = 0; z < YARD_SIZE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.GRASS_BLOCK);
            }
        }
    }

    /** An oak trunk six logs high, with leaves of its own round the top if {@code wild}, or else a bare post. */
    private static void tree(GameTestHelper helper, boolean wild) {
        for (int y = 0; y < 6; y++) {
            helper.setBlock(TREE.above(y), Blocks.OAK_LOG);
        }
        helper.setBlock(TREE.below(), Blocks.DIRT);
        if (wild) {
            var leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.DISTANCE, 1).setValue(LeavesBlock.PERSISTENT, false);
            for (BlockPos at : List.of(TREE.above(5).north(), TREE.above(5).south(), TREE.above(5).east(), TREE.above(5).west(), TREE.above(6))) {
                helper.setBlock(at, leaves);
            }
        }
    }

    private static PorcupineEntity porcupine(GameTestHelper helper, BlockPos pos) {
        PorcupineEntity porcupine = helper.spawn(Porcupines.ENTITY.get(), pos);
        porcupine.setCoat(PorcupineEntity.Coat.DARK);
        return porcupine;
    }

    private static boolean reaches(GameTestHelper helper, Mob mob, BlockPos to) {
        Path path = mob.getNavigation().createPath(helper.absolutePos(to), 0);
        return path != null && path.canReach();
    }

    private static int count(GameTestHelper helper, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2)).stream()
                .map(ItemEntity::getItem).filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    /** Removes the test's animals, items, mats and tree. */
    private static void cleanUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        level.getEntitiesOfClass(Mob.class, helper.getBounds().inflate(2)).forEach(Mob::discard);
        for (int x = 0; x < YARD_SIZE; x++) {
            for (int z = 0; z < YARD_SIZE; z++) {
                if (level.getBlockState(helper.absolutePos(new BlockPos(x, 1, z))).is(Porcupines.QUILL_MAT.get())) {
                    helper.setBlock(new BlockPos(x, 1, z), Blocks.AIR);
                }
            }
        }
        for (BlockPos at : BlockPos.betweenClosed(TREE.offset(-1, 0, -1), TREE.offset(1, 6, 1))) {
            helper.setBlock(at, Blocks.AIR);
        }
        level.getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2)).forEach(ItemEntity::discard);
    }
}
