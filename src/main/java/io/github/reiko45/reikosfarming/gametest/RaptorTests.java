package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.mice.MouseEntity;
import io.github.reiko45.reikosfarming.mole.MoleEntity;
import io.github.reiko45.reikosfarming.mole.Moles;
import io.github.reiko45.reikosfarming.peafowl.Peafowl;
import io.github.reiko45.reikosfarming.raptor.NestingPlatformBlock;
import io.github.reiko45.reikosfarming.raptor.NestingPlatformBlockEntity;
import io.github.reiko45.reikosfarming.raptor.NestingPlatformBlockEntity.Catch;
import io.github.reiko45.reikosfarming.raptor.RaptorEntity;
import io.github.reiko45.reikosfarming.raptor.RaptorEntity.Kind;
import io.github.reiko45.reikosfarming.raptor.Raptors;
import io.github.reiko45.reikosfarming.raptor.Raptors.Site;
import io.github.reiko45.reikosfarming.swallow.SwallowNestBlock.Brood;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Salmon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for hawks and eagles and the Nesting Platform: which bird a spot suits; moving in, building the nest and soaring; laying,
 * hatching, feeding and fledging; hunting mice, moles and fish; keeping mice from moving in by day; diving at whoever climbs up;
 * and their feathers.
 *
 * <p>They run in a batch of their own, at noon on a fine day, with the birds' ground made small so that each yard is its own.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RaptorTests {
    private static final String BATCH = "raptors";
    private static final int SMALL_GROUND = 8;
    private static long timeBefore;
    private static int radiusBefore;
    private static boolean wasRaining;

    private RaptorTests() {
    }

    @BeforeBatch(batch = BATCH)
    public static void aFineDay(ServerLevel level) {
        timeBefore = level.getDayTime();
        wasRaining = level.isRaining();
        radiusBefore = Config.RAPTOR_RADIUS.get();
        level.setWeatherParameters(6000, 0, false, false);
        WildBirdYard.atTime(level, WildBirdYard.NOON);
        Config.RAPTOR_RADIUS.set(SMALL_GROUND);
    }

    @AfterBatch(batch = BATCH)
    public static void afterTheDay(ServerLevel level) {
        Config.RAPTOR_RADIUS.set(radiusBefore);
        WildBirdYard.atTime(level, timeBefore);
        if (wasRaining) {
            level.setWeatherParameters(0, 6000, true, false);
        }
    }

    // ---- the platform

    @GameTest(template = "dog_yard", batch = BATCH, skyAccess = true)
    public static void howHighAndWhereAPlatformStandsSaysWhoComes(GameTestHelper helper) {
        WildBirdYard yard = new WildBirdYard(helper);
        ServerLevel level = yard.level;
        helper.assertFalse(Raptors.NESTING_PLATFORM.get().defaultBlockState().canSurvive(level, yard.at(0, 2, 0)), "it needs a post under it");
        NestingPlatformBlockEntity low = platform(yard, 0, 0, 3);
        helper.assertTrue(Raptors.siteOf(level, low.getBlockPos()) == Site.TOO_LOW, "three blocks up is too low");
        yard.assertKey(NestingPlatformBlock.status(level, low), "block.reikosfarming.nesting_platform.site.too_low", "it says so");
        BlockPos hawks = platform(yard, 0, 0, Raptors.HAWK_HEIGHT).getBlockPos();
        helper.assertTrue(Raptors.siteOf(level, hawks) == Site.HAWK, "four blocks up suits a hawk");
        yard.set(hawks.above(3), Blocks.OAK_PLANKS.defaultBlockState());
        helper.assertTrue(Raptors.siteOf(level, hawks) == Site.COVERED, "but not under a roof");
        yard.set(hawks.above(3), Blocks.AIR.defaultBlockState());
        BlockPos high = platform(yard, 0, 0, Raptors.EAGLE_HEIGHT).getBlockPos();
        helper.assertTrue(Raptors.siteOf(level, high) == Site.HAWK, "eight blocks up with no water about, still a hawk");
        // Four pools round it, where it looks for them.
        for (BlockPos pool : List.of(yard.at(8, 0, 0), yard.at(-8, 0, 0), yard.at(0, 0, 8), yard.at(0, 0, -8))) {
            yard.set(pool, Blocks.WATER.defaultBlockState());
        }
        helper.assertTrue(Raptors.siteOf(level, high) == Site.BALD_EAGLE, "by the water, a bald eagle");
        helper.assertTrue(Raptors.isMountain(level, high.atY(Raptors.MOUNTAIN_HEIGHT)) && !Raptors.isMountain(level, high),
                "and in the mountains, a golden one");
        yard.done();
    }

    @GameTest(template = "dog_yard", batch = BATCH, skyAccess = true)
    public static void aWildHawkFliesInAndAMateJoinsIt(GameTestHelper helper) {
        WildBirdYard yard = new WildBirdYard(helper);
        ServerLevel level = yard.level;
        NestingPlatformBlockEntity nest = platform(yard, 0, 0, Raptors.HAWK_HEIGHT);
        yard.assertKey(NestingPlatformBlock.status(level, nest), "block.reikosfarming.nesting_platform.site.hawk", "it would suit a hawk");
        RaptorEntity hawk = Raptors.arrive(level, nest, level.getRandom());
        helper.assertTrue(hawk != null && hawk.kind() == Kind.RED_TAILED_HAWK, "a red-tailed hawk flies in");
        helper.assertTrue(nest.isHomeOf(hawk) && nest.getBlockPos().equals(hawk.getHome()) && hawk.isPersistenceRequired(), "it lives there");
        helper.assertTrue(hawk.distanceToSqr(nest.getBlockPos().getCenter()) > 18.0 * 18.0, "from well off");
        yard.bringIn(hawk);
        RaptorEntity eagle = yard.still(Raptors.EAGLE.get(), 0, 6, 0);
        helper.assertFalse(nest.takeIn(eagle), "an eagle can't share a hawk's nest");
        RaptorEntity mate = Raptors.arrive(level, nest, level.getRandom());
        helper.assertTrue(mate != null && mate.kind() == Kind.RED_TAILED_HAWK && nest.residentCount() == 2, "its mate comes after");
        yard.bringIn(mate);
        helper.assertTrue(Raptors.arrive(level, nest, level.getRandom()) == null, "a pair's enough");
        // A second platform within their ground stays empty (found a tick after it's put up).
        NestingPlatformBlockEntity near = platform(yard, 5, 0, Raptors.HAWK_HEIGHT);
        helper.runAfterDelay(1, () -> {
            helper.assertTrue(Raptors.isTaken(level, near.getBlockPos()) && !Raptors.isTaken(level, nest.getBlockPos()), "they hold the ground round it");
            helper.assertTrue(Raptors.arrive(level, near, level.getRandom()) == null, "so no one comes to the one next to it");
            yard.assertKey(NestingPlatformBlock.status(level, near), "block.reikosfarming.nesting_platform.too_near", "and it says so");
            hawk.hurt(level.damageSources().generic(), 100.0F);
            helper.assertTrue(nest.residentCount() == 1, "one that dies leaves room for another");
            yard.done();
        });
    }

    @GameTest(template = "dog_yard", batch = BATCH, skyAccess = true, timeoutTicks = 600)
    public static void aHawkSoarsInCirclesHighOverTheYard(GameTestHelper helper) {
        WildBirdYard yard = new WildBirdYard(helper);
        NestingPlatformBlockEntity nest = platform(yard, 0, 0, Raptors.HAWK_HEIGHT);
        nest.addSticks(NestingPlatformBlockEntity.MAX_STICKS);
        RaptorEntity hawk = yard.put(Raptors.HAWK.get(), 0, 6, 0);
        nest.takeIn(hawk);
        hawk.setHungry(false);
        helper.succeedWhen(() -> {
            double up = hawk.getY() - yard.middle.getY();
            double out = Math.sqrt(hawk.distanceToSqr(yard.middle.getX() + 0.5, hawk.getY(), yard.middle.getZ() + 0.5));
            helper.assertTrue(up > 11.0 && out > 3.0 && out < 20.0 && hawk.isGliding(), "it's " + up + " up and " + out + " out, "
                    + AnimalWatch.whatItIsDoing(helper, hawk));
            yard.done();
        });
    }

    @GameTest(template = "dog_yard", batch = BATCH, skyAccess = true, timeoutTicks = 1000)
    public static void aHawkBuildsItsNestWithSticks(GameTestHelper helper) {
        WildBirdYard yard = new WildBirdYard(helper);
        ServerLevel level = yard.level;
        NestingPlatformBlockEntity nest = platform(yard, 0, 0, Raptors.HAWK_HEIGHT);
        BlockPos pos = nest.getBlockPos();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack sticks = new ItemStack(Items.STICK, 5);
        for (int i = 0; i < 4; i++) {
            level.getBlockState(pos).useItemOn(sticks, level, player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(pos.getCenter(), Direction.UP, pos, false));
        }
        helper.assertTrue(nest.sticks() == 4 && sticks.getCount() == 1, "you can give them a hand, " + nest.sticks());
        helper.assertTrue(level.getBlockState(pos).getValue(NestingPlatformBlock.NEST) == NestingPlatformBlockEntity.nestLevel(4), "it shows");
        helper.assertTrue(NestingPlatformBlockEntity.nestLevel(0) == 0 && NestingPlatformBlockEntity.nestLevel(1) == 1
                && NestingPlatformBlockEntity.nestLevel(NestingPlatformBlockEntity.MAX_STICKS) == 3, "from bare boards to a great heap");
        RaptorEntity hawk = yard.put(Raptors.HAWK.get(), 0, 6, 0);
        nest.takeIn(hawk);
        hawk.setHungry(false);
        yard.assertKey(NestingPlatformBlock.status(level, nest).getSiblings().get(1), "block.reikosfarming.nesting_platform.building",
                "it says how the nest's coming on");
        helper.succeedWhen(() -> {
            helper.assertTrue(nest.sticks() >= 5, "it has brought no stick home, " + AnimalWatch.whatItIsDoing(helper, hawk));
            yard.done();
        });
    }

    // ---- the brood

    @GameTest(template = "dog_yard", batch = BATCH, skyAccess = true)
    public static void aPairLaysHatchesFeedsAndFledges(GameTestHelper helper) {
        WildBirdYard yard = new WildBirdYard(helper);
        ServerLevel level = yard.level;
        NestingPlatformBlockEntity nest = platform(yard, 0, 0, Raptors.HAWK_HEIGHT);
        RaptorEntity hawk = yard.still(Raptors.HAWK.get(), 0, 6, 0);
        RaptorEntity mate = yard.still(Raptors.HAWK.get(), 1, 6, 0);
        nest.takeIn(hawk);
        nest.addSticks(NestingPlatformBlockEntity.MAX_STICKS);
        helper.assertFalse(nest.layEggs(2), "one bird on its own lays nothing");
        nest.takeIn(mate);
        long today = level.getDayTime() / 24000L;
        nest.setLastMorning(today - 1);
        nest.setLastBroodDay(today - NestingPlatformBlockEntity.DAYS_BETWEEN_BROODS);
        nest.morning(level, WildBirdYard.UNLUCKY);
        helper.assertFalse(nest.hasBrood(), "not every morning");
        nest.setLastMorning(today - 1);
        nest.morning(level, WildBirdYard.LUCKY);
        helper.assertTrue(nest.brood() == Brood.EGGS && nest.broodSize() >= 2 && nest.broodSize() <= 3, "a hawk lays two or three eggs");
        helper.assertTrue(level.getBlockState(nest.getBlockPos()).getValue(NestingPlatformBlock.BROOD) == Brood.EGGS, "they show in the nest");
        nest.setLastMorning(today - 1);
        nest.morning(level, WildBirdYard.LUCKY);
        helper.assertTrue(nest.brood() == Brood.EGGS, "they don't hatch the day they're laid");
        nest.setLaidOn(today - 1);
        nest.setLastMorning(today - 1);
        nest.morning(level, WildBirdYard.UNLUCKY);
        helper.assertTrue(nest.hasChicks(), "but the next morning");
        int chicks = nest.broodSize();
        hawk.setCarryingCatch(true);
        hawk.deliver(nest);
        helper.assertTrue(!hawk.isCarrying() && nest.chickGrowth() > 0 && !nest.readyToFledge(), "a mouse goes to the chicks");
        hawk.setCarried(new ItemStack(Items.SALMON));
        int before = nest.chickGrowth();
        hawk.deliver(nest);
        helper.assertTrue(nest.chickGrowth() > before, "and a fish");
        nest.feed(chicks * NestingPlatformBlockEntity.FEEDS_PER_CHICK - 3);
        helper.assertTrue(nest.readyToFledge(), "fed enough, they're ready to fly");
        List<RaptorEntity> young = nest.fledge(level);
        helper.assertTrue(young.size() == chicks && young.stream().allMatch(bird -> bird.isYoung() && bird.kind() == Kind.RED_TAILED_HAWK),
                "each flies off as a brown young hawk");
        helper.assertFalse(nest.hasBrood(), "the nest's empty again");
        nest.setLastMorning(today - 1);
        nest.morning(level, WildBirdYard.LUCKY);
        helper.assertFalse(nest.hasBrood(), "and they rest a few days before the next brood");
        young.forEach(RaptorEntity::discard);
        yard.done();
    }

    // ---- hunting

    @GameTest(template = "dog_yard", batch = BATCH, skyAccess = true, timeoutTicks = 1000)
    public static void aHawkStoopsOnAMouse(GameTestHelper helper) {
        WildBirdYard yard = new WildBirdYard(helper);
        NestingPlatformBlockEntity nest = platform(yard, 0, 0, Raptors.HAWK_HEIGHT);
        nest.addSticks(NestingPlatformBlockEntity.MAX_STICKS);
        RaptorEntity hawk = yard.put(Raptors.HAWK.get(), 0, 6, 0);
        nest.takeIn(hawk);
        MouseEntity mouse = yard.still(Mice.ENTITY.get(), 5, 0, 4);
        MouseEntity pet = yard.still(Mice.ENTITY.get(), -5, 0, 4);
        pet.setCustomName(Component.literal("Squeak"));
        helper.assertTrue(hawk.isPrey(mouse) && !hawk.isPrey(pet), "it hunts mice, but no one's pet");
        helper.succeedWhen(() -> {
            helper.assertFalse(mouse.isAlive(), "it hasn't caught the mouse, " + AnimalWatch.whatItIsDoing(helper, hawk));
            helper.assertTrue(nest.caught(Catch.MOUSE) >= 1 && !hawk.isHungry(), "it's counted, and it has fed");
            helper.assertTrue(pet.isAlive(), "the pet's safe");
            yard.done();
        });
    }

    @GameTest(template = "dog_yard", batch = BATCH, skyAccess = true)
    public static void itPullsAMoleOutFromUnderTheTurf(GameTestHelper helper) {
        WildBirdYard yard = new WildBirdYard(helper);
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                yard.set(yard.at(x, 0, z), Blocks.DIRT.defaultBlockState());
                yard.set(yard.at(x, 1, z), Blocks.GRASS_BLOCK.defaultBlockState());
            }
        }
        MoleEntity mole = yard.still(Moles.ENTITY.get(), 0, 2, 0);
        RaptorEntity hawk = yard.still(Raptors.HAWK.get(), 0, 3, 0);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(mole.burrow() && mole.isBurrowed(), "the mole's under the turf");
            helper.assertTrue(hawk.isPrey(mole), "the hawk sees the turf move");
            double chance = Config.RAPTOR_MOLE_CHANCE.get();
            try {
                Config.RAPTOR_MOLE_CHANCE.set(0.0);
                helper.assertFalse(hawk.strike(mole), "it gets a clawful of earth");
                helper.assertTrue(mole.isAlive() && mole.isBurrowed() && !hawk.isHungry(), "and has to wait before it tries again");
                Config.RAPTOR_MOLE_CHANCE.set(1.0);
                helper.assertTrue(hawk.strike(mole) && !mole.isAlive(), "quicker, it has it");
            } finally {
                Config.RAPTOR_MOLE_CHANCE.set(chance);
            }
            yard.done();
        });
    }

    @GameTest(template = "dog_yard", batch = BATCH, skyAccess = true)
    public static void aBaldEagleCatchesAFishAndLeavesItOnTheNest(GameTestHelper helper) {
        WildBirdYard yard = new WildBirdYard(helper);
        NestingPlatformBlockEntity nest = platform(yard, 6, 0, Raptors.EAGLE_HEIGHT);
        // A tank of water two deep.
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                boolean wall = Math.abs(x) == 2 || Math.abs(z) == 2;
                for (int y = 0; y < 2; y++) {
                    yard.set(yard.at(x, y, z), (wall ? Blocks.STONE : Blocks.WATER).defaultBlockState());
                }
            }
        }
        Salmon salmon = yard.still(EntityType.SALMON, 0, 1, 0);
        RaptorEntity eagle = yard.still(Raptors.EAGLE.get(), 0, 3, 0);
        eagle.setKind(Kind.BALD_EAGLE);
        RaptorEntity golden = yard.still(Raptors.EAGLE.get(), 1, 3, 0);
        golden.setKind(Kind.GOLDEN_EAGLE);
        nest.takeIn(eagle);
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(eagle.isFish(salmon) && !golden.isFish(salmon), "a bald eagle fishes, a golden one doesn't");
            helper.assertTrue(eagle.strike(salmon) && salmon.isRemoved() && eagle.carried().is(Items.SALMON), "it carries the salmon off");
            helper.assertTrue(nest.caught(Catch.FISH) == 1, "that's counted");
            double share = Config.EAGLE_SHARE_CHANCE.get();
            try {
                Config.EAGLE_SHARE_CHANCE.set(1.0);
                eagle.deliver(nest);
            } finally {
                Config.EAGLE_SHARE_CHANCE.set(share);
            }
            helper.assertTrue(nest.litter().size() == 1 && nest.litter().getFirst().is(Items.SALMON) && !eagle.isCarrying(),
                    "with no chicks to feed, it leaves it on the nest");
            helper.assertTrue(nest.leaveFish(new ItemStack(Items.COD)) && nest.leaveFish(new ItemStack(Items.COD))
                    && !nest.leaveFish(new ItemStack(Items.COD)), "three fish at most");
            yard.done();
        });
    }

    // ---- guarding

    @GameTest(template = "dog_yard", batch = BATCH, skyAccess = true)
    public static void byDayNoMouseMovesInAtAStoreInTheOpen(GameTestHelper helper) {
        WildBirdYard yard = new WildBirdYard(helper);
        ServerLevel level = yard.level;
        NestingPlatformBlockEntity nest = platform(yard, 0, 0, Raptors.HAWK_HEIGHT);
        BlockPos store = yard.at(4, 0, 0);
        yard.set(store, Blocks.CHEST.defaultBlockState());
        RaptorEntity hawk = yard.still(Raptors.HAWK.get(), 0, 6, 0);
        helper.runAfterDelay(1, () -> {
            helper.assertFalse(Raptors.watchesOver(level, store), "an empty platform guards nothing");
            nest.takeIn(hawk);
            helper.assertTrue(Raptors.watchesOver(level, store), "a hawk watches the store");
            if (Mice.enabled()) {
                yard.assertKey(Mice.statusNote(level, store), "mice.reikosfarming.raptor_watch", "and the store says so");
            }
            long time = level.getDayTime();
            try {
                WildBirdYard.atTime(level, WildBirdYard.MIDNIGHT);
                helper.assertFalse(Raptors.watchesOver(level, store), "at night it sleeps");
            } finally {
                WildBirdYard.atTime(level, time);
            }
            for (int x = 3; x <= 5; x++) {
                for (int z = -1; z <= 1; z++) {
                    yard.set(yard.at(x, 3, z), Blocks.OAK_PLANKS.defaultBlockState());
                }
            }
            helper.assertFalse(Raptors.watchesOver(level, store), "and it can't see in under a roof");
            yard.done();
        });
    }

    @GameTest(template = "dog_yard", batch = BATCH, skyAccess = true)
    public static void aParentDivesAtABareHeadButAHatTakesTheBlow(GameTestHelper helper) {
        WildBirdYard yard = new WildBirdYard(helper);
        RaptorEntity hawk = yard.still(Raptors.HAWK.get(), 0, 6, 0);
        Player bare = helper.makeMockPlayer(GameType.SURVIVAL);
        Player hatted = helper.makeMockPlayer(GameType.SURVIVAL);
        yard.stand(bare, 1, 5, 0);
        yard.stand(hatted, -1, 5, 0);
        hatted.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        hawk.swoopAt(bare);
        hawk.swoopAt(hatted);
        helper.assertTrue(bare.getHealth() < bare.getMaxHealth(), "it smarts");
        helper.assertTrue(hatted.getHealth() == hatted.getMaxHealth(), "a hat takes the blow");
        helper.assertTrue(hatted.getItemBySlot(EquipmentSlot.HEAD).getDamageValue() == 1, "and a scratch");
        yard.done();
    }

    // ---- feathers

    @GameTest(template = "dog_yard", batch = BATCH, skyAccess = true)
    public static void moultedFeathersLieInTheNestAndFletchEightArrows(GameTestHelper helper) {
        WildBirdYard yard = new WildBirdYard(helper);
        ServerLevel level = yard.level;
        NestingPlatformBlockEntity nest = platform(yard, 0, 0, Raptors.HAWK_HEIGHT);
        RaptorEntity hawk = yard.still(Raptors.HAWK.get(), 0, 6, 0);
        nest.takeIn(hawk);
        for (int i = 0; i < NestingPlatformBlockEntity.MAX_FEATHERS; i++) {
            helper.assertTrue(nest.moult(), "a feather falls");
        }
        helper.assertFalse(nest.moult(), "four at most lie there");
        CompoundTag saved = nest.saveWithFullMetadata(level.registryAccess());
        NestingPlatformBlockEntity copy = new NestingPlatformBlockEntity(nest.getBlockPos(), nest.getBlockState());
        copy.loadWithComponents(saved, level.registryAccess());
        helper.assertTrue(copy.isHomeOf(hawk) && copy.litter().getFirst().getCount() == 4, "it all keeps through a save");
        List<ItemStack> taken = nest.takeLitter();
        ItemStack feather = new ItemStack(Raptors.HAWK_FEATHER.get());
        helper.assertTrue(taken.size() == 1 && ItemStack.isSameItem(taken.getFirst(), feather) && nest.litter().isEmpty(), "you take them");
        helper.assertTrue(feather.is(Tags.Items.FEATHERS) && feather.is(Peafowl.PLUMES), "a feather, and a plume for a hat");
        CraftingInput fletching = CraftingInput.of(1, 3, List.of(new ItemStack(Items.FLINT), new ItemStack(Items.STICK), feather));
        ItemStack arrows = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, fletching, level)
                .map(recipe -> recipe.value().assemble(fletching, level.registryAccess())).orElse(ItemStack.EMPTY);
        helper.assertTrue(arrows.is(Items.ARROW) && arrows.getCount() == 8, "it fletches eight arrows, " + arrows);
        yard.done();
    }

    /** A post {@code height} blocks tall with a Nesting Platform on the top, its morning's work done: no feather moults into it by luck. */
    private static NestingPlatformBlockEntity platform(WildBirdYard yard, int x, int z, int height) {
        yard.trunk(x, z, height);
        BlockPos pos = yard.at(x, height, z);
        yard.set(pos, Raptors.NESTING_PLATFORM.get().defaultBlockState());
        NestingPlatformBlockEntity nest = (NestingPlatformBlockEntity) yard.level.getBlockEntity(pos);
        nest.setLastMorning(yard.level.getDayTime() / 24000L);
        return nest;
    }
}
