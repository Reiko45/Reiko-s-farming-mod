package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.mice.MouseEntity;
import io.github.reiko45.reikosfarming.owl.BarnOwlEntity;
import io.github.reiko45.reikosfarming.owl.BarnOwls;
import io.github.reiko45.reikosfarming.owl.OwlBoxBlock;
import io.github.reiko45.reikosfarming.owl.OwlBoxBlockEntity;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for barn owls and the Owl Box: an owl coming home with its catch and leaving pellets, staying in by day and going
 * out at night (once it's eaten, and only with room at the door), wild owls moving into an empty box, a homeless owl
 * finding one, a broken box letting its owl go, a lived-in box keeping mice away at night, and keeping it all through a
 * save. The owls in them have no will of their own: the tests do what owls do.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BarnOwlTests {
    private static final BlockPos BOX = new BlockPos(2, 2, 3);
    private static final BlockPos OWL = new BlockPos(2, 1, 1);

    private BarnOwlTests() {
    }

    // ---- coming home and going out

    @GameTest(template = "empty")
    public static void anOwlBringsItsCatchHomeAndLeavesAPelletForEachMouse(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        OwlBoxBlockEntity box = placeBox(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        assertKey(helper, OwlBoxBlock.use(level, box, player), "block.reikosfarming.owl_box.empty", "an empty box says so");

        BarnOwlEntity owl = helper.spawnWithNoFreeWill(BarnOwls.ENTITY.get(), OWL);
        helper.assertTrue(box.takeIn(owl) && box.isHomeOf(owl) && helper.absolutePos(BOX).equals(owl.getHome()),
                "the owl moves into the box");
        BarnOwlEntity stranger = helper.spawnWithNoFreeWill(BarnOwls.ENTITY.get(), new BlockPos(0, 1, 0));
        helper.assertFalse(box.takeIn(stranger), "a box holds one owl");
        assertKey(helper, OwlBoxBlock.use(level, box, player), "block.reikosfarming.owl_box.out", "with its owl out, the box says so");

        // It catches two mice and brings them home: a pellet for each in the box.
        for (int i = 0; i < 2; i++) {
            MouseEntity mouse = helper.spawnWithNoFreeWill(Mice.ENTITY.get(), new BlockPos(1 + 2 * i, 1, 2));
            helper.assertTrue(owl.catchMouse(mouse) && !mouse.isAlive(), "the owl catches the mouse");
        }
        helper.assertTrue(owl.catchesToTakeHome() == 2 && box.catches() == 2, "it has two to take home, and the box counts them");
        helper.assertTrue(box.admit(owl) && box.isOwlInside() && owl.isRemoved(), "the owl goes into its box");
        helper.assertTrue(level.getBlockState(helper.absolutePos(BOX)).getValue(OwlBoxBlock.OWL), "its face shows in the hole");
        helper.assertTrue(box.pellets() == 2 && owl.catchesToTakeHome() == 0, "it leaves a pellet for each mouse, " + box.pellets());

        assertKey(helper, OwlBoxBlock.use(level, box, player), "block.reikosfarming.owl_box.pellets", "right-clicking takes the pellets");
        helper.assertTrue(player.getInventory().countItem(BarnOwls.OWL_PELLET.get()) == 2 && box.pellets() == 0,
                "the player has the two pellets");
        assertKey(helper, OwlBoxBlock.use(level, box, player), "block.reikosfarming.owl_box.roosting", "then it says the owl is in");

        // A pellet crumbles into bone meal, or goes in the composter.
        ItemStack pellet = new ItemStack(BarnOwls.OWL_PELLET.get());
        CraftingInput input = CraftingInput.of(3, 3, Arrays.asList(pellet, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY,
                ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY));
        ItemStack boneMeal = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(boneMeal.is(Items.BONE_MEAL) && boneMeal.getCount() == 2, "a pellet crumbles into two bone meal, got " + boneMeal);
        helper.assertTrue(ComposterBlock.getValue(pellet) > 0.0F, "a pellet goes in the composter");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void byDayTheOwlRoostsAndAtNightItGoesOutOnceItHasEaten(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        OwlBoxBlockEntity box = placeBox(helper);
        BarnOwlEntity owl = helper.spawnWithNoFreeWill(BarnOwls.ENTITY.get(), OWL);
        box.takeIn(owl);
        MouseEntity mouse = helper.spawnWithNoFreeWill(Mice.ENTITY.get(), new BlockPos(1, 1, 2));
        owl.catchMouse(mouse);
        box.admit(owl);

        box.tick(level, false);
        helper.assertTrue(box.isOwlInside(), "by day the owl stays in");
        box.tick(level, true);
        helper.assertTrue(box.isOwlInside(), "at night it stays in a while to eat what it brought home");
        box.wakeUp();
        helper.setBlock(BOX.north(), Blocks.OAK_PLANKS);
        box.tick(level, true);
        helper.assertTrue(box.isOwlInside(), "it can't come out with its door blocked");
        helper.setBlock(BOX.north(), Blocks.AIR);
        box.tick(level, true);
        helper.assertFalse(box.isOwlInside(), "once it's eaten, at night it comes out to hunt");
        helper.assertFalse(level.getBlockState(helper.absolutePos(BOX)).getValue(OwlBoxBlock.OWL), "its face is gone from the hole");
        BarnOwlEntity out = level.getEntitiesOfClass(BarnOwlEntity.class, new AABB(helper.absolutePos(BOX)).inflate(2)).stream()
                .filter(box::isHomeOf).findFirst().orElse(null);
        helper.assertTrue(out != null && out.getUUID().equals(box.resident()) && helper.absolutePos(BOX).equals(out.getHome()),
                "the same owl is out, and still lives in the box");
        helper.assertTrue(out.position().z < helper.absolutePos(BOX).getZ() + 0.5, "it comes out of the hole, on the north side");

        // Hearing: the nearest mouse within reach.
        MouseEntity near = helper.spawnWithNoFreeWill(Mice.ENTITY.get(), new BlockPos(3, 1, 1));
        helper.assertTrue(out.hearMouse() == near, "the owl hears the mouse nearby");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void anOwlWithNoBoxEatsWhereItIsAndDropsThePellet(GameTestHelper helper) {
        BarnOwlEntity owl = helper.spawnWithNoFreeWill(BarnOwls.ENTITY.get(), OWL);
        MouseEntity mouse = helper.spawnWithNoFreeWill(Mice.ENTITY.get(), new BlockPos(1, 1, 2));
        helper.assertTrue(owl.catchMouse(mouse) && owl.catchesToTakeHome() == 0, "a homeless owl eats its catch then and there");
        long pellets = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(owl.blockPosition()).inflate(2),
                item -> item.getItem().is(BarnOwls.OWL_PELLET.get())).size();
        helper.assertTrue(pellets == 1, "and drops its pellet there");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aWildOwlComesToLiveInAnEmptyBox(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        OwlBoxBlockEntity box = placeBox(helper);
        BarnOwlEntity owl = BarnOwls.arrive(level, box, level.getRandom());
        helper.assertTrue(owl != null && box.isHomeOf(owl) && helper.absolutePos(BOX).equals(owl.getHome()),
                "a wild owl flies in to live in the empty box");
        double distance = Math.sqrt(owl.distanceToSqr(helper.absolutePos(BOX).getCenter()));
        helper.assertTrue(distance >= 10.0, "it comes from off over the fields, " + Math.round(distance) + " blocks away");
        helper.assertTrue(owl.isPersistenceRequired(), "an owl with a box doesn't wander off for good");
        helper.assertTrue(BarnOwls.arrive(level, box, level.getRandom()) == null, "no other owl comes to a box that's taken");
        owl.discard();
        cleanUp(helper);
    }

    @GameTest(template = "empty", timeoutTicks = 160)
    public static void anOwlWithNoBoxFindsAnEmptyOneNearby(GameTestHelper helper) {
        OwlBoxBlockEntity box = placeBox(helper);
        BarnOwlEntity owl = helper.spawnWithNoFreeWill(BarnOwls.ENTITY.get(), OWL);
        helper.succeedWhen(() -> {
            helper.assertTrue(box.isHomeOf(owl) && helper.absolutePos(BOX).equals(owl.getHome()), "the owl should move into the box");
            removeOwlsAndBoxes(helper);
        });
    }

    @GameTest(template = "empty")
    public static void breakingTheBoxLetsTheOwlGoAndDropsThePellets(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        OwlBoxBlockEntity box = placeBox(helper);
        BarnOwlEntity owl = helper.spawnWithNoFreeWill(BarnOwls.ENTITY.get(), OWL);
        box.takeIn(owl);
        box.admit(owl);
        box.setPellets(3);
        helper.setBlock(BOX, Blocks.AIR);
        BarnOwlEntity out = level.getEntitiesOfClass(BarnOwlEntity.class, new AABB(helper.absolutePos(BOX)).inflate(2)).stream()
                .findFirst().orElse(null);
        helper.assertTrue(out != null && out.getHome() == null, "the owl flies out, with no home now");
        int pellets = level.getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(BOX)).inflate(2),
                item -> item.getItem().is(BarnOwls.OWL_PELLET.get())).stream().mapToInt(item -> item.getItem().getCount()).sum();
        helper.assertTrue(pellets == 3, "the pellets drop out of the broken box, " + pellets);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void anOwlBoxKeepsItsOwlThroughASave(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        OwlBoxBlockEntity box = placeBox(helper);
        BarnOwlEntity owl = helper.spawnWithNoFreeWill(BarnOwls.ENTITY.get(), OWL);
        box.takeIn(owl);
        MouseEntity mouse = helper.spawnWithNoFreeWill(Mice.ENTITY.get(), new BlockPos(1, 1, 2));
        owl.catchMouse(mouse);

        CompoundTag savedOwl = owl.saveWithoutId(new CompoundTag());
        BarnOwlEntity loadedOwl = BarnOwls.ENTITY.get().create(level);
        helper.assertTrue(loadedOwl != null, "an owl can be made");
        loadedOwl.load(savedOwl);
        helper.assertTrue(helper.absolutePos(BOX).equals(loadedOwl.getHome()) && loadedOwl.catchesToTakeHome() == 1,
                "an owl remembers its box and the catch it's carrying");
        loadedOwl.discard();

        box.admit(owl);
        CompoundTag savedBox = box.saveWithFullMetadata(level.registryAccess());
        helper.setBlock(BOX, Blocks.AIR);
        level.getEntitiesOfClass(BarnOwlEntity.class, helper.getBounds().inflate(2)).forEach(BarnOwlEntity::discard);
        OwlBoxBlockEntity fresh = placeBox(helper);
        fresh.loadWithComponents(savedBox, level.registryAccess());
        helper.assertTrue(fresh.isOwlInside() && fresh.pellets() == 1 && fresh.catches() == 1, "the box keeps its owl, pellets and count");
        fresh.wakeUp();
        fresh.tick(level, true);
        helper.assertFalse(fresh.isOwlInside(), "and lets the owl out at night");
        cleanUp(helper);
    }

    // ---- keeping the mice away

    @GameTest(template = "empty")
    public static void aLivedInOwlBoxKeepsMiceAwayAtNight(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        if (!Mice.enabled()) {
            helper.succeed(); // mice are turned off in this world's config
            return;
        }
        BlockPos store = helper.absolutePos(new BlockPos(4, 1, 4));
        MiceTests.placeSilo(helper, new BlockPos(4, 1, 4)).setContents(10, 0);
        OwlBoxBlockEntity box = placeBox(helper);
        BarnOwlEntity owl = helper.spawnWithNoFreeWill(BarnOwls.ENTITY.get(), OWL);
        box.takeIn(owl);
        helper.assertTrue(BarnOwls.livedInBoxNear(level, store), "the silo is within an owl's hunting ground");
        long time = level.getDayTime();
        try {
            atTime(level, 18000L);
            helper.assertTrue(BarnOwls.watchesOver(level, store), "at night the owl keeps watch");
            helper.assertTrue(Mice.tryMoveIn(level, store, level.getRandom(), 1.0) == null, "no mouse moves in at night");
            assertKey(helper, Mice.statusNote(level, store), "mice.reikosfarming.owl_watch", "the silo says an owl keeps the mice away");
            atTime(level, 6000L);
            helper.assertFalse(BarnOwls.watchesOver(level, store), "by day the owl sleeps");
            helper.assertTrue(Mice.tryMoveIn(level, store, level.getRandom(), 1.0) != null, "and a mouse may move in");
        } finally {
            atTime(level, time);
        }
        MiceTests.cleanUp(helper);
        cleanUp(helper);
    }

    // --- Helpers

    private static void atTime(ServerLevel level, long time) {
        level.setDayTime(time);
        level.updateSkyBrightness();
    }

    /** An Owl Box up on a post, its door facing north (towards the owls). */
    private static OwlBoxBlockEntity placeBox(GameTestHelper helper) {
        helper.setBlock(BOX.below(), Blocks.OAK_FENCE);
        helper.setBlock(BOX, BarnOwls.OWL_BOX.get().defaultBlockState().setValue(OwlBoxBlock.FACING, Direction.NORTH));
        return helper.getBlockEntity(BOX);
    }

    private static void assertKey(GameTestHelper helper, Component note, String key, String message) {
        helper.assertTrue(note != null && note.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key),
                message + ", it says " + note);
    }

    private static void removeOwlsAndBoxes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AABB bounds = helper.getBounds().inflate(2);
        if (level.getBlockEntity(helper.absolutePos(BOX)) instanceof OwlBoxBlockEntity box) {
            box.forgetResident();
            box.setPellets(0);
            level.removeBlockEntity(helper.absolutePos(BOX));
            level.setBlock(helper.absolutePos(BOX), Blocks.AIR.defaultBlockState(), 2);
        }
        level.getEntitiesOfClass(BarnOwlEntity.class, bounds).forEach(BarnOwlEntity::discard);
        level.getEntitiesOfClass(MouseEntity.class, bounds).forEach(MouseEntity::discard);
        level.getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
    }

    private static void cleanUp(GameTestHelper helper) {
        removeOwlsAndBoxes(helper);
        helper.succeed();
    }
}
