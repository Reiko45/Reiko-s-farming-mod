package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.gamebird.GameBirdEntity;
import io.github.reiko45.reikosfarming.gamebird.GameBirds;
import io.github.reiko45.reikosfarming.gamebird.PartridgeEntity;
import io.github.reiko45.reikosfarming.gamebird.PheasantEntity;
import io.github.reiko45.reikosfarming.gamebird.ReleasePenBlockEntity;
import io.github.reiko45.reikosfarming.peafowl.Peafowl;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for pheasants, partridges and the Release Pen: flushing from someone walking up (not someone creeping or holding seeds,
 * nearer for pen-reared birds), from a dog, a whole covey at once, chicks that can't fly; the pen's nest, poults that grow only on
 * seeds and go out grown, hens laying in its tray, wild birds moving in, hoppers, breaking it; breeding and feathers.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GameBirdTests {
    private static final BlockPos PEN = new BlockPos(2, 1, 2);
    private static final BlockPos BIRD = new BlockPos(1, 1, 1);

    private GameBirdTests() {
    }

    private static PheasantEntity pheasant(GameTestHelper helper, BlockPos pos, boolean male) {
        PheasantEntity bird = helper.spawnWithNoFreeWill(GameBirds.PHEASANT.get(), pos);
        bird.setMale(male);
        bird.setVariant(PheasantEntity.Variant.RING_NECKED);
        return bird;
    }

    private static PartridgeEntity partridge(GameTestHelper helper, BlockPos pos) {
        PartridgeEntity bird = helper.spawnWithNoFreeWill(GameBirds.PARTRIDGE.get(), pos);
        bird.setVariant(PartridgeEntity.Variant.GREY);
        return bird;
    }

    private static ReleasePenBlockEntity pen(GameTestHelper helper) {
        helper.setBlock(PEN, GameBirds.RELEASE_PEN.get());
        return (ReleasePenBlockEntity) helper.getBlockEntity(PEN);
    }

    @GameTest(template = "empty")
    public static void gameBirdsFlushFromSomeoneWalkingUp(GameTestHelper helper) {
        PheasantEntity cock = pheasant(helper, new BlockPos(3, 1, 2), true);
        Player walker = helper.makeMockPlayer(GameType.SURVIVAL);
        walker.moveTo(helper.absoluteVec(new Vec3(0.5, 1, 2.5)));
        helper.assertTrue(cock.wouldFlush(walker), "someone walking up puts it up");
        walker.setPose(Pose.CROUCHING);
        helper.assertFalse(cock.wouldFlush(walker), "not someone creeping up");
        walker.setPose(Pose.STANDING);
        walker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT_SEEDS));
        helper.assertFalse(cock.wouldFlush(walker), "nor someone holding seeds");
        walker.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

        helper.assertTrue(cock.flushRadius() == GameBirds.flushRadius(), "a wild bird flushes at " + GameBirds.flushRadius());
        cock.setPenReared(true);
        helper.assertTrue(cock.flushRadius() == GameBirds.flushRadius() * 0.5, "a pen-reared one lets you twice as near");
        cock.setPenReared(false);

        helper.assertTrue(cock.flush(walker) && cock.isFlushing(), "up it goes");
        Vec3 motion = cock.getDeltaMovement();
        Vec3 away = cock.position().subtract(walker.position());
        helper.assertTrue(motion.y > 0 && motion.x * away.x + motion.z * away.z > 0, "up and away from the walker, " + motion);
        helper.assertFalse(cock.flush(walker), "it's already up");

        PheasantEntity chick = pheasant(helper, new BlockPos(1, 1, 3), false);
        chick.setAge(-24000);
        helper.assertFalse(chick.flush(walker), "a chick can't fly");

        PheasantEntity hen = pheasant(helper, new BlockPos(3, 1, 3), false);
        hen.hurt(helper.getLevel().damageSources().generic(), 1.0F);
        helper.assertTrue(hen.isFlushing(), "a hurt bird goes up too");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aDogFlushesThemAndAWholeCoveyGoesUp(GameTestHelper helper) {
        PheasantEntity pheasant = pheasant(helper, new BlockPos(1, 1, 1), true);
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(1, 1, 3));
        helper.assertTrue(pheasant.findFlusher() == null, "a cow grazing by doesn't put it up");
        Wolf wolf = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(3, 1, 1));
        helper.assertTrue(pheasant.findFlusher() == wolf, "a wolf (or dog, or fox) does");
        cow.discard();
        wolf.discard();
        pheasant.discard();

        PartridgeEntity first = partridge(helper, new BlockPos(1, 1, 3));
        PartridgeEntity second = partridge(helper, new BlockPos(2, 1, 3));
        PartridgeEntity third = partridge(helper, new BlockPos(3, 1, 3));
        PartridgeEntity chick = partridge(helper, new BlockPos(3, 1, 2));
        chick.setAge(-24000);
        helper.assertTrue(first.covey(10).size() == 3, "three others in its covey, " + first.covey(10).size());
        first.flush(null);
        helper.assertTrue(first.isFlushing() && second.isFlushing() && third.isFlushing(), "the whole covey goes up at once");
        helper.assertFalse(chick.isFlushing(), "but not the chick");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aReleasePenHatchesEggsIntoPoults(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ReleasePenBlockEntity pen = pen(helper);
        helper.assertTrue(pen.addEggs(new ItemStack(Items.EGG, 2)).getCount() == 2, "hen's eggs don't go in the nest");
        int capacity = GameBirds.penCapacity();
        ItemStack left = pen.addEggs(new ItemStack(GameBirds.PHEASANT_EGG.get(), capacity + 2));
        helper.assertTrue(left.isEmpty() && pen.clutchCount() == capacity + 2, "pheasant eggs do, " + pen.clutchCount());
        helper.assertTrue(pen.addEggs(new ItemStack(GameBirds.PARTRIDGE_EGG.get())).getCount() == 1, "one kind of egg at a time");

        pen.tick(level, GameBirds.hatchTime() - 20);
        helper.assertTrue(pen.poultCount() == 0, "not hatched before its time");
        pen.tick(level, 20);
        helper.assertTrue(pen.poultCount() == capacity && pen.clutchCount() == 2,
                "as many hatch as there's room for, " + pen.poultCount() + ", and the rest wait, " + pen.clutchCount());
        helper.assertTrue(pen.shown().stream().allMatch(shown -> shown.type().equals(EntityType.getKey(GameBirds.PHEASANT.get()))),
                "they're pheasant poults");
        pen.tick(level, GameBirds.hatchTime());
        helper.assertTrue(pen.poultCount() == capacity && pen.clutchCount() == 2, "the rest wait while the pen is full");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setShiftKeyDown(true);
        helper.useBlock(PEN, player);
        helper.assertTrue(player.getInventory().countItem(GameBirds.PHEASANT_EGG.get()) == 2 && pen.clutchCount() == 0,
                "sneaking, an empty hand takes the nest's eggs back");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void poultsGrowOnSeedsAndGoOutGrown(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ReleasePenBlockEntity pen = pen(helper);
        pen.addEggs(new ItemStack(GameBirds.PARTRIDGE_EGG.get(), 3));
        pen.tick(level, GameBirds.hatchTime());
        helper.assertTrue(pen.poultCount() == 3, "three partridge poults, " + pen.poultCount());

        pen.tick(level, GameBirds.growTime());
        helper.assertTrue(pen.poultCount() == 3 && pen.shown().stream().allMatch(shown -> shown.grown() == 0.0F),
                "with the feeder empty they don't grow");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT_SEEDS, 64));
        helper.useBlock(PEN, player);
        helper.assertTrue(pen.seedCount() == 64 && player.getMainHandItem().isEmpty(), "seeds go in the feeder, " + pen.seedCount());

        pen.tick(level, GameBirds.growTime() / 2);
        helper.assertTrue(pen.poultCount() == 3 && pen.seedCount() == 61, "half grown, having eaten a seed each, " + pen.seedCount());
        pen.tick(level, GameBirds.growTime() / 2);
        helper.assertTrue(pen.poultCount() == 0, "grown, they're let out");
        List<PartridgeEntity> out = level.getEntitiesOfClass(PartridgeEntity.class, helper.getBounds().inflate(2));
        helper.assertTrue(out.size() == 3, "three partridges out round the pen, " + out.size());
        for (PartridgeEntity bird : out) {
            helper.assertTrue(!bird.isBaby() && bird.isPenReared() && helper.absolutePos(PEN).equals(bird.getPen())
                    && bird.hasRestriction(), "a grown, pen-reared bird that lives round the pen");
            helper.assertFalse(bird.getBoundingBox().intersects(new AABB(helper.absolutePos(PEN))), "let out over the side");
        }
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aPenHenLaysInTheTrayAndWildBirdsMoveIn(GameTestHelper helper) {
        ReleasePenBlockEntity pen = pen(helper);
        PheasantEntity wild = pheasant(helper, new BlockPos(1, 1, 3), true);
        helper.assertFalse(wild.checkPen(), "no seeds in the pen: nothing to stay for");
        pen.addSeeds(new ItemStack(Items.WHEAT_SEEDS, 8));
        helper.assertTrue(wild.checkPen() && helper.absolutePos(PEN).equals(wild.getPen()), "with seeds in it, a wild bird moves in");
        helper.assertTrue(pen.feedBird() && pen.seedCount() == 7, "and eats from the feeder");

        PheasantEntity hen = pheasant(helper, BIRD, false);
        PartridgeEntity wildHen = partridge(helper, new BlockPos(3, 1, 3));
        wildHen.setMale(false);
        helper.assertTrue(wild.layEgg() == 0, "a cock lays nothing");
        helper.assertTrue(wildHen.layEgg() == 0 && items(helper, GameBirds.PARTRIDGE_EGG.get()).isEmpty(),
                "a wild hen with no pen or nest hides her egg");
        hen.setPen(helper.absolutePos(PEN));
        int laid = hen.layEgg();
        helper.assertTrue(laid >= 1 && pen.eggCount() == laid && pen.trayEgg().is(GameBirds.PHEASANT_EGG.get()),
                "a pen hen lays in the tray, " + pen.eggCount());

        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(PEN), Direction.DOWN);
        helper.assertTrue(handler != null && handler.insertItem(0, new ItemStack(Items.WHEAT_SEEDS, 4), false).isEmpty()
                && pen.seedCount() == 11, "a hopper fills the feeder");
        helper.assertTrue(handler.insertItem(1, new ItemStack(GameBirds.PARTRIDGE_EGG.get()), false).isEmpty() && pen.clutchCount() == 1,
                "and the nest");
        ItemStack eggs = handler.extractItem(2, 64, false);
        helper.assertTrue(eggs.is(GameBirds.PHEASANT_EGG.get()) && eggs.getCount() == laid, "and takes the laid eggs, took " + eggs);
        helper.assertTrue(handler.extractItem(0, 64, false).isEmpty(), "but not the seeds");

        hen.layEgg();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.useBlock(PEN, player);
        helper.assertTrue(player.getInventory().countItem(GameBirds.PHEASANT_EGG.get()) >= 1 && pen.eggCount() == 0,
                "an empty hand takes the laid eggs");

        // Broken, it lets its poults out and drops what's in it.
        pen.addPoult(poult(helper));
        helper.getLevel().destroyBlock(helper.absolutePos(PEN), true);
        helper.assertTrue(!items(helper, Items.WHEAT_SEEDS).isEmpty() && !items(helper, GameBirds.RELEASE_PEN_ITEM.get()).isEmpty(),
                "the seeds and the pen drop");
        long pheasants = helper.getLevel().getEntitiesOfClass(PheasantEntity.class, helper.getBounds().inflate(2),
                bird -> bird.isBaby()).size();
        helper.assertTrue(pheasants == 1, "and the poult is out, " + pheasants);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void gameBirdsBreedCockWithHenAndDropFeathers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PheasantEntity cock = pheasant(helper, BIRD, true);
        PheasantEntity hen = pheasant(helper, new BlockPos(3, 1, 1), false);
        PheasantEntity rival = pheasant(helper, new BlockPos(1, 1, 3), true);
        PartridgeEntity partridge = partridge(helper, new BlockPos(3, 1, 3));
        partridge.setMale(false);
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        for (GameBirdEntity bird : List.of(cock, hen, rival, partridge)) {
            bird.setInLove(player);
        }
        helper.assertTrue(cock.isFood(new ItemStack(Items.SWEET_BERRIES)) && cock.isFood(new ItemStack(Items.WHEAT_SEEDS)),
                "they eat seeds and berries");
        helper.assertTrue(cock.canMate(hen), "a cock and a hen mate");
        helper.assertFalse(cock.canMate(rival), "two cocks don't");
        helper.assertFalse(cock.canMate(partridge), "nor a pheasant with a partridge");
        GameBirdEntity chick = (GameBirdEntity) cock.getBreedOffspring(level, hen);
        helper.assertTrue(chick instanceof PheasantEntity, "a pheasant chick");
        chick.discard();

        int tails = 0;
        for (int i = 0; i < 40; i++) {
            cock.dropFeathers();
        }
        for (ItemEntity drop : items(helper, GameBirds.PHEASANT_TAIL_FEATHER.get())) {
            tails += drop.getItem().getCount();
        }
        helper.assertTrue(tails > 0 && !items(helper, Items.FEATHER).isEmpty(), "a cock drops feathers and now and then a tail feather");
        helper.assertTrue(new ItemStack(GameBirds.PHEASANT_TAIL_FEATHER.get()).is(Peafowl.PLUMES), "which goes on a hat");
        for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2))) {
            drop.discard();
        }
        for (int i = 0; i < 20; i++) {
            hen.dropFeathers();
        }
        helper.assertTrue(items(helper, GameBirds.PHEASANT_TAIL_FEATHER.get()).isEmpty(), "a hen never does");

        helper.assertTrue(ChickenCoop.hatchesInto(new ItemStack(GameBirds.PHEASANT_EGG.get())) == GameBirds.PHEASANT.get()
                && ChickenCoop.hatchesInto(new ItemStack(GameBirds.PARTRIDGE_EGG.get())) == GameBirds.PARTRIDGE.get(),
                "their eggs hatch into their chicks");
        var biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
        helper.assertTrue(biomes.getHolderOrThrow(Biomes.FOREST).is(GameBirds.SPAWNS_PHEASANTS)
                && biomes.getHolderOrThrow(Biomes.SAVANNA).is(GameBirds.SPAWNS_PARTRIDGES), "pheasants in woods, partridges on savanna");
        cleanUp(helper);
    }

    /** A pheasant poult, saved as a Release Pen keeps it. */
    private static net.minecraft.nbt.CompoundTag poult(GameTestHelper helper) {
        PheasantEntity poult = GameBirds.PHEASANT.get().create(helper.getLevel());
        poult.setAge(-GameBirds.growTime());
        poult.moveTo(helper.absoluteVec(Vec3.atBottomCenterOf(PEN)));
        net.minecraft.nbt.CompoundTag saved = new net.minecraft.nbt.CompoundTag();
        poult.save(saved);
        poult.discard();
        return saved;
    }

    private static List<ItemEntity> items(GameTestHelper helper, net.minecraft.world.item.Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2), drop -> drop.getItem().is(item));
    }

    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds().inflate(2);
        helper.getLevel().getEntitiesOfClass(Mob.class, bounds).forEach(Mob::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
