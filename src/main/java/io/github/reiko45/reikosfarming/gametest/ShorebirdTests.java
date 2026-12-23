package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ShoreYard.YARD;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.sealife.SeaLife;
import io.github.reiko45.reikosfarming.shellfish.Shellfish;
import io.github.reiko45.reikosfarming.shorebird.DockPilingBlock;
import io.github.reiko45.reikosfarming.shorebird.FlamingoEntity;
import io.github.reiko45.reikosfarming.shorebird.HawkKiteBlock;
import io.github.reiko45.reikosfarming.shorebird.LawnFlamingoBlock;
import io.github.reiko45.reikosfarming.shorebird.PelicanEntity;
import io.github.reiko45.reikosfarming.shorebird.PuffinBurrowBlock;
import io.github.reiko45.reikosfarming.shorebird.PuffinEntity;
import io.github.reiko45.reikosfarming.shorebird.SeagullEntity;
import io.github.reiko45.reikosfarming.shorebird.ShoreBird;
import io.github.reiko45.reikosfarming.shorebird.Shorebirds;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the birds of the shore: a gull that takes scraps and food out of a hand but not near a Hawk Kite, and cracks oysters by
 * dropping them; pelicans that dive, scoop, fill their pouches and live on a Dock Piling; puffins that fly under water and bring the
 * eels home, and their burrow's eggs; flamingos that sift the shallows, go pink on krill, dance and come to a Lawn Flamingo.
 *
 * <p>They run in the 25 by 25 dog yard under the open sky. Birds see a long way and fly off further than the yard is wide, so each test
 * that waits for one to do something is a batch of its own, and the rest are over before anything can fly far.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ShorebirdTests {
    private static final String AT_ONCE = "shorebirds";
    private static final int POOL_FROM = 6;
    private static final int POOL_TO = 18;
    private static long timeBefore;

    private ShorebirdTests() {
    }

    @BeforeBatch(batch = AT_ONCE)
    public static void byDay(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = AT_ONCE)
    public static void afterTheDay(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    // ---- Seagulls

    @GameTest(template = YARD, batch = "shorebirds_scraps", timeoutTicks = 600, skyAccess = true)
    public static void aHungryGullSwoopsOnFoodLeftLyingAbout(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        ShoreYard.land(helper, Blocks.SAND);
        ItemEntity bread = drop(helper, new ItemStack(Items.BREAD, 3), 17.0, 12.0);
        ItemEntity bone = drop(helper, new ItemStack(Items.BONE), 9.0, 12.0);
        SeagullEntity[] flock = new SeagullEntity[1];
        helper.startSequence()
                .thenIdle(45) // gulls leave food alone till it has lain there for two seconds
                .thenExecute(() -> {
                    // It looks for food on its very first tick: given time, it might go up soaring, and come down out of sight of the bread.
                    flock[0] = helper.spawn(Shorebirds.SEAGULL.get(), new BlockPos(6, 2, 12));
                    flock[0].tickCount = 19 - flock[0].getId() % 20;
                })
                .thenWaitUntil(() -> {
                    SeagullEntity gull = flock[0];
                    helper.assertTrue(gull.getCarried().is(Items.BREAD), "the gull takes a piece of bread: " + doing(helper, gull));
                    helper.assertTrue(gull.getCarried().getCount() == 1 && bread.getItem().getCount() == 2, "just the one");
                    helper.assertTrue(gull.isFlying(), "and is off with it");
                    helper.assertTrue(bone.isAlive(), "it has no use for a bone");
                })
                .thenExecute(() -> {
                    flock[0].discard();
                    ShoreYard.setTime(level, before);
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aGullRobsWhoeverEatsInTheOpenUnlessTheyreCareful(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.SAND);
        BlockPos kite = new BlockPos(14, 2, 14);
        SeagullEntity gull = helper.spawnWithNoFreeWill(Shorebirds.SEAGULL.get(), new BlockPos(8, 2, 8));
        Player player = playerAt(helper, 6.5, 6.5);
        ItemStack bread = new ItemStack(Items.BREAD, 2);
        player.setItemInHand(InteractionHand.OFF_HAND, bread);
        helper.assertTrue(gull.canRob(player) == InteractionHand.OFF_HAND, "bread in either hand is fair game");
        player.setShiftKeyDown(true);
        helper.assertTrue(gull.canRob(player) == null, "but not if you crouch over it");
        player.setShiftKeyDown(false);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.WHEAT_SEEDS));
        helper.assertTrue(gull.canRob(player) == null, "seeds it leaves");
        player.setItemInHand(InteractionHand.OFF_HAND, bread);
        helper.setBlock(kite, Shorebirds.KITE.get());
        helper.startSequence()
                .thenIdle(1) // points of interest count a tick after they're set down
                .thenExecute(() -> {
                    helper.assertTrue(gull.canRob(player) == null, "and a Hawk Kite in the sky keeps your dinner safe");
                    ShoreYard.assertSays(helper, HawkKiteBlock.status(helper.getLevel(), helper.absolutePos(kite)), "block.reikosfarming.hawk_kite.status", "the kite says how far it reaches");
                    helper.setBlock(kite, Blocks.AIR);
                })
                .thenIdle(1)
                .thenExecute(() -> {
                    helper.assertTrue(gull.canRob(player) != null, "till it's taken down");
                    helper.setBlock(new BlockPos(6, 5, 6), Blocks.OAK_PLANKS);
                })
                .thenWaitUntil(() -> helper.assertTrue(gull.canRob(player) == null, "and under a roof you can eat in peace")) // once the light's gone
                .thenExecute(() -> {
                    helper.setBlock(new BlockPos(6, 5, 6), Blocks.AIR);
                    gull.rob(player, InteractionHand.OFF_HAND);
                    helper.assertTrue(bread.getCount() == 1 && gull.getCarried().is(Items.BREAD) && gull.thefts() == 1, "it takes one, and leaves the rest");
                    gull.hurt(gull.damageSources().generic(), 1.0F);
                    helper.assertTrue(gull.getCarried().isEmpty() && dropped(helper, Items.BREAD) == 1, "but it lets go if it's hit");
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "shorebirds_oyster", timeoutTicks = 900, skyAccess = true)
    public static void aGullDropsAnOysterToCrackIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        double pearl = Config.GULL_PEARL_CHANCE.get();
        Config.GULL_PEARL_CHANCE.set(1.0);
        ShoreYard.land(helper, Blocks.STONE);
        SeagullEntity gull = helper.spawn(Shorebirds.SEAGULL.get(), new BlockPos(12, 2, 12));
        ShoreYard.keepsToTheYard(gull);
        gull.carry(new ItemStack(Shellfish.OYSTER.get()));
        helper.succeedWhen(() -> {
            helper.assertTrue(gull.cracked() == 1, "the gull drops the oyster on the rocks: " + doing(helper, gull));
            helper.assertTrue(dropped(helper, Shellfish.OYSTER_SHELL.get()) == 1 && dropped(helper, Shellfish.OYSTER.get()) == 0, "and it breaks open");
            helper.assertTrue(dropped(helper, Shellfish.PEARL.get()) == 1, "with a pearl in it");
            helper.assertFalse(gull.isHungry(), "and the gull has had its dinner");
            gull.discard();
            Config.GULL_PEARL_CHANCE.set(pearl);
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = "shorebirds_kite", timeoutTicks = 300, skyAccess = true)
    public static void aHawkKitePutsGullsToFlight(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        ShoreYard.land(helper, Blocks.SAND);
        ItemEntity bread = drop(helper, new ItemStack(Items.BREAD), 14.0, 12.0);
        helper.setBlock(new BlockPos(12, 2, 12), Shorebirds.KITE.get());
        SeagullEntity gull = helper.spawn(Shorebirds.SEAGULL.get(), new BlockPos(6, 2, 12));
        ShoreYard.keepsToTheYard(gull); // up soaring already, it would have nothing to fly up from
        helper.succeedWhen(() -> {
            helper.assertTrue(gull.flushes() == 1 && gull.isFlying(), "the gull is off: " + doing(helper, gull));
            helper.assertTrue(gull.getLanding() != null && !Shorebirds.isKiteNear(level, BlockPos.containing(gull.getLanding())), "to somewhere the kite can't see");
            helper.assertTrue(bread.isAlive() && gull.getCarried().isEmpty(), "without the bread");
            gull.discard();
            helper.setBlock(new BlockPos(12, 2, 12), Blocks.AIR);
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    // ---- Pelicans

    @GameTest(template = YARD, batch = "shorebirds_dive", timeoutTicks = 900, skyAccess = true)
    public static void aBrownPelicanDivesForAFish(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        pool(helper, 2);
        Entity cod = helper.spawnWithNoFreeWill(EntityType.COD, new BlockPos(13, 0, 12));
        PelicanEntity pelican = pelican(helper, PelicanEntity.Kind.BROWN, new BlockPos(3, 2, 12));
        ShoreYard.keepsToTheYard(pelican);
        helper.succeedWhen(() -> {
            helper.assertTrue(pelican.dives() == 1 && pelican.caught() == 1, "the pelican dives on the cod: " + pelican.dives() + " dives, " + doing(helper, pelican));
            helper.assertFalse(cod.isAlive(), "and has it");
            helper.assertTrue(!pelican.isHungry() && pelican.pouchCount() == 0, "down it goes: it was hungry");
            pelican.discard();
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = "shorebirds_scoop", timeoutTicks = 900, skyAccess = true)
    public static void aWhitePelicanScoopsUpAFishAsItSwims(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        pool(helper, 2);
        Entity cod = helper.spawnWithNoFreeWill(EntityType.COD, new BlockPos(15, 1, 12));
        PelicanEntity pelican = pelican(helper, PelicanEntity.Kind.WHITE, new BlockPos(8, 1, 12));
        ShoreYard.keepsToTheYard(pelican);
        helper.succeedWhen(() -> {
            helper.assertTrue(pelican.caught() == 1 && !cod.isAlive(), "the pelican scoops up the cod: " + doing(helper, pelican));
            helper.assertTrue(pelican.dives() == 0, "without a dive");
            pelican.discard();
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aPelicanSavesFishInItsPouchAndEmptiesItForAFriend(GameTestHelper helper) {
        pool(helper, 2);
        PelicanEntity pelican = helper.spawnWithNoFreeWill(Shorebirds.PELICAN.get(), new BlockPos(3, 2, 3));
        pelican.fed();
        for (int i = 0; i < PelicanEntity.POUCH; i++) {
            pelican.catchFish(helper.spawnWithNoFreeWill(EntityType.SALMON, new BlockPos(12, 1, 12)));
        }
        helper.assertTrue(pelican.pouchCount() == PelicanEntity.POUCH && pelican.caught() == PelicanEntity.POUCH, "a pelican that's fed keeps what it catches: " + pelican.pouch());
        pelican.catchFish(helper.spawnWithNoFreeWill(EntityType.SALMON, new BlockPos(12, 1, 12)));
        helper.assertTrue(pelican.pouchCount() == PelicanEntity.POUCH, "till its pouch is full");

        CompoundTag saved = new CompoundTag();
        pelican.saveWithoutId(saved);
        PelicanEntity copy = Shorebirds.PELICAN.get().create(helper.getLevel());
        copy.load(saved);
        helper.assertTrue(copy.pouchCount() == PelicanEntity.POUCH && copy.getKind() == pelican.getKind(), "the fish keep when it's saved");

        Player player = playerAt(helper, 4.5, 4.5);
        pelican.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(pelican.pouchCount() == PelicanEntity.POUCH, "a stranger gets nothing");
        ItemStack cod = new ItemStack(Items.COD, 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, cod);
        helper.assertTrue(pelican.mobInteract(player, InteractionHand.MAIN_HAND).consumesAction() && pelican.isTrusting(), "feed it a fish");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        pelican.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(pelican.pouchCount() == 0 && dropped(helper, Items.SALMON) == PelicanEntity.POUCH, "and it empties its pouch for you: " + dropped(helper, Items.SALMON));
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aWildPelicanComesToLiveOnADockPiling(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        pool(helper, 2);
        BlockState post = Shorebirds.PILING.get().defaultBlockState();
        helper.setBlock(new BlockPos(12, 1, 12), post);
        helper.setBlock(new BlockPos(12, 2, 12), post);
        BlockPos top = helper.absolutePos(new BlockPos(12, 2, 12));
        helper.assertTrue(DockPilingBlock.isTop(level, top) && !DockPilingBlock.isTop(level, top.below()), "only the uppermost of a stack is the top");
        ShoreYard.assertSays(helper, DockPilingBlock.status(level, top.below()), "block.reikosfarming.dock_piling.empty", "with water round it, it's free");
        PelicanEntity pelican = Shorebirds.pelicanArrives(level, top, RandomSource.create(6L));
        helper.assertTrue(pelican != null && top.equals(pelican.getHome()) && pelican.isFlying(), "a wild pelican flies in to it");
        helper.assertTrue(Vec3.atBottomCenterOf(top.above()).distanceTo(pelican.getLanding()) < 0.1, "to land on it");
        ShoreYard.assertSays(helper, DockPilingBlock.status(level, top), "block.reikosfarming.dock_piling.lived_in", "and it's taken");
        helper.assertTrue(Shorebirds.pelicanArrives(level, top, RandomSource.create(7L)) == null, "so no other comes");
        pelican.discard();

        ShoreYard.land(helper, Blocks.STONE);
        helper.setBlock(new BlockPos(12, 2, 12), post);
        helper.assertTrue(DockPilingBlock.isTop(level, top), "a piling on dry land is a piling");
        helper.setBlock(new BlockPos(12, 2, 12), Blocks.AIR);
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- Puffins

    @GameTest(template = YARD, batch = "shorebirds_eels", timeoutTicks = 1500, skyAccess = true)
    public static void aPuffinFetchesEelsForThePuffling(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        pool(helper, 2);
        // On an island in the middle, from where only its own pool is within the 20 blocks it goes for eels: it can't get to the next yard's.
        BlockPos.betweenClosed(10, 0, 10, 14, 1, 14).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        BlockPos burrow = new BlockPos(10, 2, 12);
        helper.setBlock(burrow, Shorebirds.BURROW.get().defaultBlockState().setValue(PuffinBurrowBlock.FACING, Direction.EAST));
        PuffinEntity puffin = helper.spawn(Shorebirds.PUFFIN.get(), new BlockPos(12, 2, 12));
        ShoreYard.keepsToTheYard(puffin);
        puffin.setHome(helper.absolutePos(burrow));
        PuffinEntity puffling = helper.spawnWithNoFreeWill(Shorebirds.PUFFIN.get(), new BlockPos(11, 2, 13));
        puffling.setBaby(true);
        int age = puffling.getAge();
        int[] most = {0};
        boolean[] swam = {false};
        helper.onEachTick(() -> {
            most[0] = Math.max(most[0], puffin.getEels());
            swam[0] |= puffin.isDiving() && puffin.isInWater();
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(puffin.catches() == 1 && swam[0], "the puffin swims down after eels: " + doing(helper, puffin));
            helper.assertTrue(puffin.getEels() == 0 && !puffin.isHungry(), "and brings them home: " + doing(helper, puffin));
            helper.assertTrue(most[0] >= PuffinEntity.BILLFUL - 1, "a billful of them: " + most[0]);
            helper.assertTrue(puffling.getAge() >= age + PuffinEntity.GROWTH, "for the puffling, which grows on them: " + (puffling.getAge() - age));
            helper.setBlock(burrow, Blocks.AIR);
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aPuffinBurrowIsLivedInLaidInAndHatched(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        BlockPos at = new BlockPos(12, 2, 12);
        helper.setBlock(at, Shorebirds.BURROW.get().defaultBlockState().setValue(PuffinBurrowBlock.FACING, Direction.SOUTH));
        BlockPos burrow = helper.absolutePos(at);
        ShoreYard.assertSays(helper, PuffinBurrowBlock.status(level, burrow), "block.reikosfarming.puffin_burrow.inland", "the plains are no place for a puffin");
        double egg = Config.PUFFIN_EGG_CHANCE.get();
        double green = Config.PUFFIN_GREEN_CHANCE.get();
        try {
            Config.PUFFIN_EGG_CHANCE.set(1.0);
            Config.PUFFIN_GREEN_CHANCE.set(0.0);
            RandomSource random = RandomSource.create(2L);
            List<PuffinEntity> pair = Shorebirds.puffinsArrive(level, burrow, random);
            helper.assertTrue(pair.size() == 2 && pair.get(0).getKind() == pair.get(1).getKind(), "a pair of one kind flies in: " + pair.size());
            helper.assertTrue(Shorebirds.puffinsArrive(level, burrow, random).isEmpty(), "and then it's taken");
            ShoreYard.assertSays(helper, PuffinBurrowBlock.status(level, burrow), "block.reikosfarming.puffin_burrow.lived_in", "it says so");
            PuffinBurrowBlock.morning(level, burrow, random);
            helper.assertTrue(level.getBlockState(burrow).getValue(PuffinBurrowBlock.EGG), "one morning there's an egg");
            ShoreYard.assertSays(helper, PuffinBurrowBlock.status(level, burrow), "block.reikosfarming.puffin_burrow.egg", "which it says too");
            PuffinBurrowBlock.morning(level, burrow, random);
            helper.assertFalse(level.getBlockState(burrow).getValue(PuffinBurrowBlock.EGG), "and the next it has hatched");
            List<PuffinEntity> young = helper.getEntities(Shorebirds.PUFFIN.get(), at, 4.0).stream().filter(PuffinEntity::isBaby).toList();
            helper.assertTrue(young.size() == 1 && young.getFirst().getKind() == pair.getFirst().getKind(), "a puffling of the same kind is at the door: " + young.size());
            helper.assertTrue(level.getBlockStates(new net.minecraft.world.phys.AABB(burrow).inflate(4.0)).noneMatch(state -> state.is(Blocks.SHORT_GRASS)), "with the setting at 0 nothing grows");
            Config.PUFFIN_GREEN_CHANCE.set(1.0);
            helper.assertTrue(PuffinBurrowBlock.green(level, burrow, random) == PuffinBurrowBlock.GREENS, "but else the ground round it comes on");
            pair.forEach(Entity::discard);
        } finally {
            Config.PUFFIN_EGG_CHANCE.set(egg);
            Config.PUFFIN_GREEN_CHANCE.set(green);
        }
        helper.setBlock(at, Blocks.AIR);
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- Flamingos

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void krillMakesAFlamingoPinkAndItFadesWithout(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.STONE);
        FlamingoEntity flamingo = helper.spawnWithNoFreeWill(Shorebirds.FLAMINGO.get(), new BlockPos(5, 2, 5));
        flamingo.setPinkness(FlamingoEntity.PALEST);
        Player player = playerAt(helper, 6.5, 6.5);
        ItemStack krill = new ItemStack(SeaLife.KRILL.get(), 8);
        player.setItemInHand(InteractionHand.MAIN_HAND, krill);
        for (int shade = FlamingoEntity.PALEST + 1; shade <= FlamingoEntity.PINKEST; shade++) {
            flamingo.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(flamingo.getPinkness() == shade, "each krill makes it a shade pinker: " + flamingo.getPinkness());
        }
        helper.assertTrue(flamingo.isTrusting() && krill.getCount() == 8 - FlamingoEntity.PINKEST, "and it knows you now");
        CompoundTag saved = new CompoundTag();
        flamingo.saveWithoutId(saved);
        helper.assertTrue(saved.contains("FadeTicks"), "how long it's gone without is saved");
        saved.putInt("FadeTicks", FlamingoEntity.FADE_TIME - 1);
        flamingo.load(saved);
        double feather = Config.FLAMINGO_FEATHER_CHANCE.get();
        try {
            Config.FLAMINGO_FEATHER_CHANCE.set(0.0);
            helper.assertFalse(flamingo.moult(), "with the setting at 0 it sheds no feathers");
            Config.FLAMINGO_FEATHER_CHANCE.set(0.5);
            helper.assertTrue(flamingo.moult() && dropped(helper, Shorebirds.FLAMINGO_FEATHER.get()) == 1, "a scarlet one sheds them twice as often");
        } finally {
            Config.FLAMINGO_FEATHER_CHANCE.set(feather);
        }
        helper.startSequence()
                .thenIdle(2)
                .thenExecute(() -> {
                    helper.assertTrue(flamingo.getPinkness() == FlamingoEntity.PINKEST - 1, "after three days without, it fades: " + flamingo.getPinkness());
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "shorebirds_flamingos", timeoutTicks = 3000, skyAccess = true)
    public static void flamingosSiftTheShallowsAndDanceTogether(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        pool(helper, 1);
        FlamingoEntity first = helper.spawn(Shorebirds.FLAMINGO.get(), new BlockPos(10, 1, 12));
        FlamingoEntity second = helper.spawn(Shorebirds.FLAMINGO.get(), new BlockPos(12, 1, 12));
        ShoreYard.keepsToTheYard(first);
        helper.assertTrue(first.isHungry() && first.startDance() == 0, "two flamingos aren't enough for a dance");
        FlamingoEntity[] others = {null, null};
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(first.getAction() == FlamingoEntity.Action.FILTERING, "a hungry flamingo sifts the shallows: " + doing(helper, first)))
                .thenWaitUntil(() -> helper.assertFalse(first.isHungry() || first.isFlying(), "till it has had enough: " + doing(helper, first)))
                .thenExecute(() -> {
                    second.discard(); // it may be out flying by now
                    others[0] = helper.spawn(Shorebirds.FLAMINGO.get(), new BlockPos(12, 1, 12));
                    others[1] = helper.spawn(Shorebirds.FLAMINGO.get(), new BlockPos(14, 1, 12));
                    ShoreYard.keepsToTheYard(others[0]);
                    ShoreYard.keepsToTheYard(others[1]);
                    helper.assertTrue(first.startDance() == FlamingoEntity.DANCERS, "three will do for a dance");
                    helper.assertTrue(first.startDance() == 0, "once it's going no one starts another");
                })
                .thenWaitUntil(() -> {
                    for (FlamingoEntity bird : List.of(first, others[0], others[1])) {
                        helper.assertTrue(bird.getAction() == FlamingoEntity.Action.DANCING, "they all dance: " + doing(helper, bird));
                    }
                })
                .thenWaitUntil(() -> helper.assertTrue(!first.isDancing() && !others[0].isDancing() && !others[1].isDancing(), "for a while"))
                .thenExecute(() -> {
                    ShoreYard.setTime(level, before);
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aLawnFlamingoBringsAFlockToTheShallows(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.STONE);
        helper.setBlock(new BlockPos(4, 2, 12), Shorebirds.LAWN_FLAMINGO.get());
        BlockPos lawn = helper.absolutePos(new BlockPos(4, 2, 12));
        helper.assertTrue(LawnFlamingoBlock.isWarm(level, lawn), "the plains are warm enough");
        pool(helper, 1);
        helper.assertTrue(LawnFlamingoBlock.shallows(level, lawn) >= LawnFlamingoBlock.WATER_NEEDED, "and there's somewhere to wade");
        List<FlamingoEntity> flock = Shorebirds.flamingosArrive(level, lawn, RandomSource.create(3L));
        helper.assertTrue(flock.size() == LawnFlamingoBlock.FLOCK, "a flock flies in: " + flock.size());
        for (FlamingoEntity bird : flock) {
            helper.assertTrue(bird.isFlying() && FlamingoEntity.isWading(level, BlockPos.containing(bird.getLanding())), "to land in the shallows");
        }
        ShoreYard.assertSays(helper, LawnFlamingoBlock.status(level, lawn), "block.reikosfarming.lawn_flamingo.company", "it has company now");
        helper.assertTrue(Shorebirds.flamingosArrive(level, lawn, RandomSource.create(4L)).isEmpty(), "and that's enough");
        flock.forEach(Entity::discard);
        helper.setBlock(new BlockPos(4, 2, 12), Blocks.AIR);
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- All of them

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void shorebirdsFlyUpFromWhoeverWalksUpToThem(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.SAND);
        Player player = playerAt(helper, 6.5, 6.5);
        for (EntityType<? extends ShoreBird> type : List.of(Shorebirds.SEAGULL.get(), Shorebirds.PELICAN.get(), Shorebirds.PUFFIN.get(), Shorebirds.FLAMINGO.get())) {
            ShoreBird bird = helper.spawnWithNoFreeWill(type, new BlockPos(7, 2, 7));
            helper.assertTrue(bird.isWaryOf(player), type + " is wary of someone right by it");
            player.setShiftKeyDown(true);
            helper.assertFalse(bird.isWaryOf(player), "but not if they come up slowly");
            player.setShiftKeyDown(false);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(type == Shorebirds.FLAMINGO.get() ? SeaLife.KRILL.get() : Items.COD));
            helper.assertFalse(bird.isWaryOf(player), "or with something it likes");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            Vec3 from = bird.position();
            helper.assertTrue(bird.flush(player.position()) && bird.isFlying(), "else it's off");
            double far = bird.getLanding().subtract(from).horizontalDistance();
            helper.assertTrue(far >= ShoreBird.FLUSH_NEAR * 0.6 - 1.0 && far <= ShoreBird.FLUSH_FAR + 1.0, "a fair way: " + far);
            bird.setTrusting(true);
            helper.assertFalse(bird.isWaryOf(player), "one you've fed stays put");
            bird.discard();
        }

        SeagullEntity gull = Shorebirds.SEAGULL.get().create(level);
        gull.setKind(SeagullEntity.Kind.LAUGHING);
        gull.carry(new ItemStack(Items.COOKIE));
        CompoundTag saved = new CompoundTag();
        gull.saveWithoutId(saved);
        SeagullEntity same = Shorebirds.SEAGULL.get().create(level);
        same.load(saved);
        helper.assertTrue(same.getKind() == SeagullEntity.Kind.LAUGHING && same.getCarried().is(Items.COOKIE), "a gull stays the gull it is, cookie and all");
        PuffinEntity puffin = Shorebirds.PUFFIN.get().create(level);
        puffin.setKind(PuffinEntity.Kind.TUFTED);
        puffin.setEels(4);
        CompoundTag kept = new CompoundTag();
        puffin.saveWithoutId(kept);
        PuffinEntity again = Shorebirds.PUFFIN.get().create(level);
        again.load(kept);
        helper.assertTrue(again.getKind() == PuffinEntity.Kind.TUFTED && again.getEels() == 4, "and so does a puffin, with its eels");
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- helpers

    private static void pool(GameTestHelper helper, int depth) {
        ShoreYard.pool(helper, Blocks.STONE, POOL_FROM, POOL_TO, depth);
    }

    private static PelicanEntity pelican(GameTestHelper helper, PelicanEntity.Kind kind, BlockPos pos) {
        PelicanEntity pelican = helper.spawn(Shorebirds.PELICAN.get(), pos);
        pelican.setKind(kind);
        return pelican;
    }

    private static Player playerAt(GameTestHelper helper, double x, double z) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 at = helper.absoluteVec(new Vec3(x, 2.0, z));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        return player;
    }

    /** Something lying on the ground, as it has for a while. */
    private static ItemEntity drop(GameTestHelper helper, ItemStack stack, double x, double z) {
        Vec3 at = helper.absoluteVec(new Vec3(x, 2.1, z));
        ItemEntity item = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, stack, 0.0, 0.0, 0.0);
        helper.getLevel().addFreshEntity(item);
        return item;
    }

    private static int dropped(GameTestHelper helper, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(3.0), found -> found.isAlive() && found.getItem().is(item))
                .stream().mapToInt(found -> found.getItem().getCount()).sum();
    }

    private static String doing(GameTestHelper helper, ShoreBird bird) {
        return (bird.isFlying() ? "flying to " + (bird.getLanding() == null ? "its prey" : helper.relativeVec(bird.getLanding())) + ", " : "")
                + (bird.isHungry() ? "hungry, " : "") + "carrying " + bird.getCarried() + ", " + AnimalWatch.whatItIsDoing(helper, bird);
    }
}
