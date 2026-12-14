package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.block.ProduceCrateBlock;
import io.github.reiko45.reikosfarming.block.ProduceCrateBlockEntity;
import io.github.reiko45.reikosfarming.canning.Canning;
import io.github.reiko45.reikosfarming.cellar.CellarShelfBlock;
import io.github.reiko45.reikosfarming.cellar.CellarShelfBlockEntity;
import io.github.reiko45.reikosfarming.cellar.RootCellars;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.livestock.Livestock;
import io.github.reiko45.reikosfarming.livestock.SiloBlock;
import io.github.reiko45.reikosfarming.livestock.SiloBlockEntity;
import io.github.reiko45.reikosfarming.mice.Larders;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.mice.MouseEntity;
import io.github.reiko45.reikosfarming.pantry.Pantry;
import io.github.reiko45.reikosfarming.pantry.PantryShelfBlock;
import io.github.reiko45.reikosfarming.pantry.PantryShelfBlockEntity;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.turkey.Turkeys;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for mice: moving in at food stores, what they nibble, moving on and leaving, and cats keeping them away. The
 * tests that finish in the tick they start share a batch and clear away their stores, mice and cats before they end, so
 * none of them sees another's; they run a mouse's ticks straight away where they need time to pass. The one that waits
 * for a mouse to walk over and take a bite has a batch of its own.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MiceTests {
    private static final String BATCH = "mice";
    private static final BlockPos STORE = new BlockPos(2, 1, 2);
    private static final BlockPos BESIDE = new BlockPos(1, 1, 2);
    private static final BlockPos CORNER = new BlockPos(0, 1, 0);
    private static final BlockPos OTHER = new BlockPos(4, 1, 2);

    private MiceTests() {
    }

    // --- Moving in

    @GameTest(template = "empty", batch = BATCH)
    public static void miceMoveInAtAStoreWithFood(GameTestHelper helper) {
        if (miceAreOff(helper)) {
            return;
        }
        ServerLevel level = helper.getLevel();
        BlockPos store = helper.absolutePos(STORE);
        placeSilo(helper, STORE).setContents(10, 0);
        helper.assertTrue(Mice.statusNote(level, store) == null, "with no mice or cats about, the silo has nothing to say about mice");
        for (int i = 0; i < Mice.limit(); i++) {
            MouseEntity mouse = Mice.tryMoveIn(level, store, level.getRandom(), 1.0);
            helper.assertTrue(mouse != null, "a mouse should move in at a silo with crops in it");
            helper.assertTrue(store.equals(mouse.getHome()), "the mouse should live at the silo, it lives at " + mouse.getHome());
            helper.assertTrue(mouse.blockPosition().closerThan(store, 3.5), "the mouse should turn up beside the silo");
        }
        helper.assertTrue(Mice.tryMoveIn(level, store, level.getRandom(), 1.0) == null,
                "no more than " + Mice.limit() + " mice should move in near each other");
        assertKey(helper, Mice.statusNote(level, store), "mice.reikosfarming.nibbling", "the silo should say mice are nibbling");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void noMiceMoveInWhereACatKeepsWatch(GameTestHelper helper) {
        if (miceAreOff(helper)) {
            return;
        }
        ServerLevel level = helper.getLevel();
        BlockPos store = helper.absolutePos(STORE);
        placeSilo(helper, STORE).setContents(10, 0);
        Cat cat = helper.spawn(EntityType.CAT, CORNER);
        helper.assertTrue(Mice.isGuarded(level, store), "a cat three blocks away keeps watch over the silo");
        helper.assertTrue(Mice.tryMoveIn(level, store, level.getRandom(), 1.0) == null, "no mouse should move in with a cat about");
        assertKey(helper, Mice.statusNote(level, store), "mice.reikosfarming.guarded", "the silo should say a cat keeps the mice away");

        cat.setPos(cat.getX(), cat.getY() + Mice.guardRadius() + 4, cat.getZ());
        helper.assertFalse(Mice.isGuarded(level, store), "a cat out of reach keeps no watch");
        cat.discard();
        helper.assertTrue(Mice.tryMoveIn(level, store, level.getRandom(), 1.0) != null, "with the cat gone a mouse should move in");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void noMiceWithoutFoodOrWhenTheyreTurnedOff(GameTestHelper helper) {
        if (miceAreOff(helper)) {
            return;
        }
        ServerLevel level = helper.getLevel();
        BlockPos store = helper.absolutePos(STORE);
        SiloBlockEntity silo = placeSilo(helper, STORE);
        helper.assertFalse(Larders.hasFood(level, store), "an empty silo has nothing for a mouse");
        helper.assertTrue(Mice.tryMoveIn(level, store, level.getRandom(), 1.0) == null, "no mouse should move in at an empty silo");
        silo.setContents(0, 4);
        helper.assertTrue(Larders.hasFood(level, store), "a silo with feed in it has food for a mouse");
        helper.assertTrue(Mice.tryMoveIn(level, store, level.getRandom(), 0.0) == null, "with no chance, no mouse should move in");

        Config.MICE.set(false);
        try {
            helper.assertTrue(Mice.tryMoveIn(level, store, level.getRandom(), 1.0) == null, "with mice turned off, none should move in");
            helper.assertTrue(Mice.statusNote(level, store) == null, "with mice turned off, stores say nothing about them");
        } finally {
            Config.MICE.set(true);
        }
        cleanUp(helper);
        helper.succeed();
    }

    // --- Nibbling

    @GameTest(template = "empty", batch = BATCH)
    public static void miceGetIntoATallSiloAtTheBottom(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        placeSilo(helper, STORE);
        SiloBlockEntity middle = placeSilo(helper, STORE.above());
        SiloBlockEntity top = placeSilo(helper, STORE.above(2));
        middle.setContents(2, 0);
        top.setContents(0, 5);
        BlockPos topPos = helper.absolutePos(STORE.above(2));
        helper.assertTrue(Larders.entrance(level, topPos).equals(helper.absolutePos(STORE)), "mice get into a silo at the bottom");
        helper.assertTrue(Larders.nibble(level, topPos, level.getRandom()).is(Items.WHEAT), "a mouse should eat a crop first");
        helper.assertTrue(Larders.nibble(level, topPos, level.getRandom()).is(Items.WHEAT) && middle.crops() == 0,
                "the crops should go one bite at a time");
        helper.assertTrue(Larders.nibble(level, topPos, level.getRandom()).is(ModRegistries.ANIMAL_FEED.get()) && top.feed() == 4,
                "with the crops gone, a mouse eats the feed");
        if (Mice.enabled()) {
            MouseEntity mouse = Mice.tryMoveIn(level, topPos, level.getRandom(), 1.0);
            helper.assertTrue(mouse != null && helper.absolutePos(STORE).equals(mouse.getHome()),
                    "a mouse moving in at a tall silo lives at its bottom block");
        }
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void miceNibbleShelvesAndCratesButLeaveJars(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(CORNER, RootCellars.SHELF.get().defaultBlockState().setValue(CellarShelfBlock.FACING, Direction.NORTH));
        CellarShelfBlockEntity cellarShelf = helper.getBlockEntity(CORNER);
        cellarShelf.add(0, new ItemStack(Items.POTATO, 5), false);
        BlockPos cellarPos = helper.absolutePos(CORNER);
        helper.assertTrue(Larders.hasFood(level, cellarPos), "potatoes on a Cellar Shelf are food for a mouse");
        helper.assertTrue(Larders.nibble(level, cellarPos, level.getRandom()).is(Items.POTATO), "a mouse should eat a potato");
        helper.assertTrue(cellarShelf.items().get(0).getCount() == 4, "one potato should be gone, four left");

        PantryShelfBlockEntity pantry = placePantry(helper, STORE);
        pantry.add(0, new ItemStack(Canning.BERRY_JAM.get(), 2), false);
        pantry.add(1, new ItemStack(Items.BREAD), false);
        BlockPos pantryPos = helper.absolutePos(STORE);
        helper.assertTrue(Larders.nibble(level, pantryPos, level.getRandom()).is(Items.BREAD), "a mouse should eat the bread, not the jam");
        helper.assertTrue(pantry.items().get(1).isEmpty() && pantry.items().get(0).getCount() == 2,
                "the bread should be gone and the jars of jam untouched");
        helper.assertFalse(Larders.hasFood(level, pantryPos), "a mouse can't get into a sealed jar");
        helper.assertTrue(Larders.nibble(level, pantryPos, level.getRandom()).isEmpty(), "there's nothing more for a mouse on the shelf");
        pantry.add(1, new ItemStack(Dairy.AGED_CHEESE_WHEEL_ITEM.get()), false);
        helper.assertTrue(Larders.hasFood(level, pantryPos), "a cheese wheel on a Pantry Shelf is food for a mouse");

        ProduceCrateBlockEntity crate = placeCrate(helper, OTHER);
        crate.insert(new ItemStack(Items.CARROT, 10), false);
        BlockPos cratePos = helper.absolutePos(OTHER);
        helper.assertTrue(Larders.nibble(level, cratePos, level.getRandom()).is(Items.CARROT), "a mouse should eat a carrot from a crate");
        helper.assertTrue(crate.extract(64, true).getCount() == 9, "one carrot should be gone, nine left");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void miceEatFoodButNotJarsOrMeat(GameTestHelper helper) {
        for (ItemStack food : List.of(new ItemStack(Items.WHEAT), new ItemStack(Items.BREAD), new ItemStack(Items.POTATO),
                new ItemStack(Items.WHEAT_SEEDS), new ItemStack(Items.APPLE), new ItemStack(ModRegistries.ANIMAL_FEED.get()),
                new ItemStack(Dairy.CHEESE_WHEEL_ITEM.get()))) {
            helper.assertTrue(Larders.isMouseFood(food), food + " should be food for a mouse");
        }
        for (ItemStack notFood : List.of(new ItemStack(Canning.BERRY_JAM.get()), new ItemStack(Canning.GLASS_JAR.get()),
                new ItemStack(Items.ROTTEN_FLESH), new ItemStack(Turkeys.RAW_TURKEY.get()), new ItemStack(Items.STONE))) {
            helper.assertFalse(Larders.isMouseFood(notFood), notFood + " shouldn't be food for a mouse");
        }
        helper.assertTrue(Mice.ENTITY.get().is(FarmDogs.CHASES), "the Farm Dog should chase mice too");
        helper.succeed();
    }

    // --- Moving on and leaving

    @GameTest(template = "empty", batch = BATCH)
    public static void aMouseMovesOnWhenItsStoreIsBare(GameTestHelper helper) {
        PantryShelfBlockEntity pantry = placePantry(helper, STORE);
        pantry.add(0, new ItemStack(Items.BREAD), false);
        ProduceCrateBlockEntity crate = placeCrate(helper, OTHER);
        crate.insert(new ItemStack(Items.CARROT, 3), false);
        MouseEntity mouse = helper.spawn(Mice.ENTITY.get(), BESIDE);
        mouse.setHome(helper.absolutePos(STORE));

        helper.assertTrue(mouse.nibble().is(Items.BREAD), "the mouse should eat the bread on its shelf");
        helper.assertTrue(mouse.nibbles() == 1 && mouse.nibbleCooldown() == Mice.nibbleTime(),
                "it should count the bite and wait before the next");
        helper.assertTrue(mouse.nibble().isEmpty(), "with the shelf bare, the mouse finds nothing to eat there");
        helper.assertTrue(helper.absolutePos(OTHER).equals(mouse.getHome()), "it should move on to the crate nearby");
        helper.assertFalse(mouse.isLeaving(), "it has somewhere to go, so it stays");

        helper.setBlock(OTHER, Blocks.AIR);
        helper.assertTrue(mouse.nibble().isEmpty() && mouse.isLeaving(), "with no food anywhere near, the mouse should leave");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aMouseLeavesAfterADay(GameTestHelper helper) {
        MouseEntity mouse = helper.spawn(Mice.ENTITY.get(), BESIDE);
        mouse.setLived(MouseEntity.STAY_TIME);
        mouse.aiStep();
        helper.assertTrue(mouse.isLeaving(), "a mouse should leave after a day");
        for (int i = 0; i < MouseEntity.LEAVE_TIME && !mouse.isRemoved(); i++) {
            mouse.aiStep();
        }
        helper.assertTrue(mouse.isRemoved(), "a leaving mouse should be gone a few seconds later");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aMouseRemembersItsStore(GameTestHelper helper) {
        PantryShelfBlockEntity pantry = placePantry(helper, STORE);
        pantry.add(0, new ItemStack(Items.BREAD, 3), false);
        MouseEntity mouse = helper.spawn(Mice.ENTITY.get(), BESIDE);
        mouse.setHome(helper.absolutePos(STORE));
        mouse.setVariant(MouseEntity.Variant.BROWN);
        mouse.nibble();
        CompoundTag tag = new CompoundTag();
        mouse.saveWithoutId(tag);
        MouseEntity loaded = Mice.ENTITY.get().create(helper.getLevel());
        helper.assertTrue(loaded != null, "a mouse should be made");
        loaded.load(tag);
        helper.assertTrue(helper.absolutePos(STORE).equals(loaded.getHome()), "a reloaded mouse should still live at its shelf");
        helper.assertTrue(loaded.nibbles() == 1 && loaded.getVariant() == MouseEntity.Variant.BROWN,
                "it should remember its bites and its coat");
        helper.assertTrue(loaded.getRestrictCenter().equals(helper.absolutePos(STORE)), "and keep near the shelf");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aMouseLeavesWhenACatKeepsWatch(GameTestHelper helper) {
        ProduceCrateBlockEntity crate = placeCrate(helper, STORE);
        crate.insert(new ItemStack(Items.CARROT, 10), false);
        MouseEntity mouse = helper.spawn(Mice.ENTITY.get(), BESIDE);
        mouse.setHome(helper.absolutePos(STORE));
        mouse.setNibbleCooldown(100000);
        live(mouse, 2 * MouseEntity.SCARE_TIME);
        helper.assertFalse(mouse.isLeaving(), "with no cat about, the mouse should stay");

        // A pet told to sit: it keeps watch but doesn't hunt, so the mouse has to leave by itself.
        Cat cat = helper.spawn(EntityType.CAT, new BlockPos(4, 1, 4));
        cat.setTame(true, false);
        cat.setOrderedToSit(true);
        live(mouse, MouseEntity.SCARE_TIME / 2);
        helper.assertFalse(mouse.isLeaving(), "a mouse should put up with a cat for a few seconds");
        live(mouse, MouseEntity.SCARE_TIME);
        helper.assertTrue(mouse.isLeaving(), "the mouse should leave once a cat has kept watch a few seconds");
        helper.assertFalse(mouse.hasRestriction(), "a leaving mouse no longer keeps near its store");
        mouse.discard(); // it may have run off past the test's edge by now
        cleanUp(helper);
        helper.succeed();
    }

    // --- Waiting for a mouse (a batch of its own)

    @GameTest(template = "empty", batch = "mice_nibbling", timeoutTicks = 300)
    public static void aMouseNibblesFromTheCrateItLivesBy(GameTestHelper helper) {
        ProduceCrateBlockEntity crate = placeCrate(helper, STORE);
        crate.insert(new ItemStack(Items.CARROT, 10), false);
        MouseEntity mouse = helper.spawn(Mice.ENTITY.get(), CORNER);
        mouse.setHome(helper.absolutePos(STORE));
        mouse.setNibbleCooldown(0);
        helper.succeedWhen(() -> {
            helper.assertTrue(mouse.nibbles() == 1, "the mouse should go to the crate and take a bite");
            helper.assertTrue(crate.extract(64, true).getCount() == 9, "one carrot should be gone");
            cleanUp(helper);
        });
    }

    // --- Helpers

    /** {@code ticks} of a mouse's life, run straight away. */
    private static void live(MouseEntity mouse, int ticks) {
        for (int i = 0; i < ticks; i++) {
            mouse.tickCount++;
            mouse.aiStep();
        }
    }

    private static boolean miceAreOff(GameTestHelper helper) {
        if (!Mice.enabled()) {
            helper.succeed(); // mice are turned off in this world's config
            return true;
        }
        return false;
    }

    private static void assertKey(GameTestHelper helper, Component note, String key, String message) {
        helper.assertTrue(note != null && note.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key),
                message + ", it says " + note);
    }

    static SiloBlockEntity placeSilo(GameTestHelper helper, BlockPos pos) {
        BlockPos abs = helper.absolutePos(pos);
        helper.getLevel().setBlockAndUpdate(abs, Livestock.SILO.get().defaultBlockState()
                .setValue(SiloBlock.TOP, !helper.getLevel().getBlockState(abs.above()).is(Livestock.SILO.get()))
                .setValue(SiloBlock.BOTTOM, !helper.getLevel().getBlockState(abs.below()).is(Livestock.SILO.get())));
        return helper.getBlockEntity(pos);
    }

    private static PantryShelfBlockEntity placePantry(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, Pantry.OAK_PANTRY_SHELF.get().defaultBlockState().setValue(PantryShelfBlock.FACING, Direction.NORTH));
        return helper.getBlockEntity(pos);
    }

    static ProduceCrateBlockEntity placeCrate(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, ModRegistries.PRODUCE_CRATE.get().defaultBlockState().setValue(ProduceCrateBlock.FACING, Direction.NORTH));
        return helper.getBlockEntity(pos);
    }

    /**
     * Clears the test away before it ends: its mice, cats, loose items and every food store in it, so no other test in
     * the batch finds them.
     */
    static void cleanUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var bounds = helper.getBounds().inflate(1);
        // Mice run, so look for them as far off as they count as crowding a store.
        level.getEntitiesOfClass(MouseEntity.class, helper.getBounds().inflate(Mice.CROWD_RADIUS)).forEach(MouseEntity::discard);
        level.getEntitiesOfClass(Cat.class, bounds).forEach(Cat::discard);
        BlockPos.betweenClosedStream(bounds).forEach(pos -> {
            if (level.getBlockEntity(pos) != null && Larders.isStore(level.getBlockEntity(pos))) {
                level.removeBlockEntity(pos);
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            }
        });
        level.getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
    }
}
