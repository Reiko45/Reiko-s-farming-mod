package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.fertilizer.FertilizedFarmlandBlock;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.Fertilizers;
import io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.Settings;
import io.github.reiko45.reikosfarming.island.BoobyEntity;
import io.github.reiko45.reikosfarming.island.BoobyNestBlock;
import io.github.reiko45.reikosfarming.island.FrigatebirdEntity;
import io.github.reiko45.reikosfarming.island.Islands;
import io.github.reiko45.reikosfarming.shorebird.SeagullEntity;
import io.github.reiko45.reikosfarming.shorebird.ShoreBird;
import io.github.reiko45.reikosfarming.shorebird.Shorebirds;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cod;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the sea birds of the tropical islands: blue-footed boobies that dance, dive and make guano, and frigatebirds that rob the other
 * birds, keep gulls off and lead the way to land. The rest of the islands is in {@link IslandTests}.
 *
 * <p>They only leave the yard where that's what is tested, and then the country round it is kept loaded.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class IslandBirdTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final String AT_ONCE = "island_birds";
    private static final BlockPos MIDDLE = JungleHunterYard.MIDDLE;
    private static long timeBefore;

    private IslandBirdTests() {
    }

    @BeforeBatch(batch = AT_ONCE)
    public static void byDay(ServerLevel level) {
        timeBefore = level.getDayTime();
        JungleHunterYard.atTime(level, 1000L);
    }

    @AfterBatch(batch = AT_ONCE)
    public static void afterwards(ServerLevel level) {
        JungleHunterYard.atTime(level, timeBefore);
    }

    /** One that goes about its day, but doesn't go off by itself. */
    private static <T extends ShoreBird> T bird(JungleHunterYard yard, Supplier<EntityType<T>> type, BlockPos pos) {
        T bird = yard.put(type, pos);
        ShoreYard.keepsToTheYard(bird);
        bird.goalSelector.removeAllGoals(goal -> goal.getClass().getSimpleName().equals("CruiseGoal"));
        return bird;
    }

    private static BoobyEntity booby(JungleHunterYard yard, String kind, BlockPos pos) {
        BoobyEntity booby = bird(yard, Islands.BOOBY, pos);
        booby.setKind(kind);
        booby.fed();
        return booby;
    }

    private static void letGo(ServerLevel level, List<ChunkPos> kept) {
        kept.forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, false));
    }

    /** {@code bird} flies up and down the yard with {@code loot} in its bill, for as long as nobody has it off it. */
    private static void carriesItAbout(JungleHunterYard yard, ShoreBird bird, ItemStack loot, Supplier<Boolean> robbed) {
        yard.helper.onEachTick(() -> {
            if (robbed.get() || !bird.isAlive()) {
                return;
            }
            if (!bird.isFlying()) {
                bird.carry(loot.copy());
                double x = bird.getX() < yard.abs(MIDDLE).getX() ? 21.5 : 3.5;
                bird.flyTo(yard.helper.absoluteVec(new Vec3(x, 1.0, 12.5)), 8.0);
            }
        });
    }

    // ---- Boobies

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void theFeetOfABoobyAreAsBlueAsItsWellFed(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        BoobyEntity booby = yard.still(Islands.BOOBY, MIDDLE);
        booby.setKind(BoobyEntity.MALE);
        booby.setBlue(0.2F);
        booby.setOnGround(true);
        helper.assertFalse(booby.canDance(), "nobody would look at feet like that");
        ItemStack cod = new ItemStack(Items.COD, 3);
        Player player = yard.hand(cod);
        booby.mobInteract(player, InteractionHand.MAIN_HAND);
        booby.mobInteract(player, InteractionHand.MAIN_HAND);
        booby.resetLove();
        helper.assertTrue(cod.getCount() == 1 && Math.abs(booby.getBlue() - 0.7F) < 0.01F && booby.isTrusting(), "two fish make them a good deal bluer: " + booby.getBlue());
        helper.assertTrue(booby.canDance(), "and he feels like showing them off");
        booby.setDanceAt(yard.level.getGameTime() + 100);
        helper.assertFalse(booby.canDance(), "though not all day");
        booby.setDanceAt(0);
        booby.setKind(BoobyEntity.FEMALE);
        helper.assertFalse(booby.canDance(), "that's for him to do, not her");
        booby.setHome(yard.abs(MIDDLE.below()));
        BoobyEntity loaded = Islands.BOOBY.get().create(yard.level);
        helper.assertTrue(loaded != null, "a booby can be made");
        loaded.load(booby.saveWithoutId(new CompoundTag()));
        helper.assertTrue(loaded.getBlue() == booby.getBlue() && loaded.isTrusting() && !loaded.isMale() && yard.abs(MIDDLE.below()).equals(loaded.getHome()), "all of that's kept");
        yard.done();
    }

    @GameTest(template = YARD, batch = "island_birds_dance", skyAccess = true, timeoutTicks = 2400)
    public static void danceWithABoobyAndItGivesYouSomething(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        JungleHunterYard.atTime(yard.level, 1000L);
        Settings settings = new Settings().hold(Config.BOOBY_PRESENT_CHANCE, 1.0);
        BoobyEntity booby = booby(yard, BoobyEntity.MALE, MIDDLE);
        booby.setBlue(1.0F);
        Player player = yard.person(new BlockPos(12, 1, 16), new ItemStack(Items.COD));
        int[] ticks = new int[1];
        helper.onEachTick(() -> player.setShiftKeyDown(booby.getAction() == BoobyEntity.Action.DANCING && ++ticks[0] % 20 < 10));
        helper.succeedWhen(() -> {
            helper.assertTrue(booby.presents() == 1, "bob down when he does and he has something for you: " + booby.steps() + " steps, " + booby.getAction() + ", " + yard.doing(booby));
            helper.assertTrue(booby.isTrusting() && booby.steps() >= BoobyEntity.STEPS, "and he's a friend from then on");
            helper.assertTrue(!yard.level.getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2.0)).isEmpty(), "it's on the ground before you");
            settings.back();
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = "island_birds_nesting", skyAccess = true, timeoutTicks = 3000)
    public static void heDancesAndTheyNest(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        JungleHunterYard.atTime(yard.level, 1000L);
        BoobyEntity him = booby(yard, BoobyEntity.MALE, new BlockPos(11, 1, 12));
        BoobyEntity her = booby(yard, BoobyEntity.FEMALE, new BlockPos(14, 1, 12));
        him.setBlue(1.0F);
        helper.succeedWhen(() -> {
            BlockPos nest = her.nest();
            helper.assertTrue(nest != null && nest.equals(him.nest()), "once he has danced for her they have a nest: " + him.getAction() + ", " + yard.doing(him));
            helper.assertTrue(yard.level.getBlockState(nest).getValue(BoobyNestBlock.EGGS) == 1, "with an egg in it");
            helper.assertTrue(him.getAction() == BoobyEntity.Action.SITTING || her.getAction() == BoobyEntity.Action.SITTING, "and one of them on it: " + yard.doing(him) + ", " + yard.doing(her));
            yard.level.removeBlock(nest, false);
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aNestFillsUpWithGuanoAndChicks(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        ServerLevel level = yard.level;
        yard.set(MIDDLE, Islands.BOOBY_NEST.get().defaultBlockState().setValue(BoobyNestBlock.EGGS, 1));
        BlockPos nest = yard.abs(MIDDLE);
        BoobyNestBlock.tick(level, nest, true, true);
        helper.assertTrue(level.getBlockState(nest).getValue(BoobyNestBlock.GUANO) == 0, "nothing happens with nobody at home");
        BoobyEntity booby = yard.still(Islands.BOOBY, new BlockPos(12, 1, 13));
        booby.setTrusting(true);
        for (int i = 0; i < 5; i++) {
            BoobyNestBlock.tick(level, nest, false, true);
        }
        helper.assertTrue(level.getBlockState(nest).getValue(BoobyNestBlock.GUANO) == BoobyNestBlock.MAX_GUANO, "a ring of guano builds up round it");
        ItemStack shovel = new ItemStack(Items.IRON_SHOVEL);
        helper.useBlock(MIDDLE, yard.hand(shovel));
        BlockState scraped = level.getBlockState(nest);
        helper.assertTrue(yard.lying(Islands.SEABIRD_GUANO.get()) == 3 && shovel.getDamageValue() == 1 && scraped.getValue(BoobyNestBlock.GUANO) == 0 && scraped.getValue(BoobyNestBlock.EGGS) == 1,
                "a shovel gets it off, and leaves the egg be: " + scraped);
        BoobyNestBlock.tick(level, nest, true, false);
        List<BoobyEntity> chicks = level.getEntitiesOfClass(BoobyEntity.class, new AABB(nest).inflate(1.0), BoobyEntity::isBaby);
        helper.assertTrue(chicks.size() == 1 && chicks.getFirst().isTrusting() && nest.equals(chicks.getFirst().nest()), "the egg hatches, and the chick takes after its parents");
        helper.assertTrue(level.getBlockState(nest).getValue(BoobyNestBlock.EGGS) == 0, "that was the only one");
        yard.done();
    }

    @GameTest(template = YARD, batch = "island_birds_diving", skyAccess = true, timeoutTicks = 2400)
    public static void aBoobyDropsOnAFishFromOnHigh(GameTestHelper helper) {
        ShoreYard.setTime(helper.getLevel(), ShoreYard.NOON);
        SeaTank tank = new SeaTank(helper, 5);
        List<ChunkPos> kept = HighlandTests.keepLoadedAround(helper);
        for (int i = 0; i < 3; i++) {
            Cod cod = tank.still(EntityType.COD, 10.0 + i * 3.0, 3.5, 13.0);
            cod.setAirSupply(cod.getMaxAirSupply());
        }
        BoobyEntity booby = tank.put(Islands.BOOBY.get(), 12.0, 6.2, 8.0);
        ShoreYard.keepsToTheYard(booby);
        booby.setBlue(0.3F);
        double[] top = new double[1];
        helper.onEachTick(() -> top[0] = Math.max(top[0], booby.getY() - helper.absoluteVec(new Vec3(0.0, tank.top(), 0.0)).y));
        helper.succeedWhen(() -> {
            helper.assertTrue(booby.caught() >= 1, "it has one: " + booby.dives() + " dives from " + top[0] + " up, " + booby.getAction() + ", " + AnimalWatch.whatItIsDoing(helper, booby));
            helper.assertTrue(top[0] > BoobyEntity.DIVE_HEIGHT * 0.7 && booby.getBlue() > 0.5F, "straight down from high up, and its feet are the better for it: " + top[0] + ", " + booby.getBlue());
            letGo(helper.getLevel(), kept);
            tank.empty();
        });
    }

    @GameTest(template = YARD, batch = "island_birds_sharing", skyAccess = true, timeoutTicks = 1200)
    public static void aBoobyThatKnowsYouSharesItsCatch(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        JungleHunterYard.atTime(yard.level, 1000L);
        BoobyEntity booby = booby(yard, BoobyEntity.FEMALE, new BlockPos(6, 1, 6));
        booby.setTrusting(true);
        Player player = yard.person(new BlockPos(18, 1, 18), ItemStack.EMPTY);
        booby.carry(new ItemStack(Items.COD));
        helper.succeedWhen(() -> {
            helper.assertTrue(yard.lying(Items.COD) == 1 && booby.getCarried().isEmpty(), "here's a fish: " + yard.doing(booby));
            helper.assertTrue(booby.distanceToSqr(player) < 16.0, "right at your feet");
            yard.clear();
        });
    }

    @GameTest(template = "empty")
    public static void seabirdGuanoMakesTheFiveByFiveRoundItGrow(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 4, 0, 4)) {
            helper.setBlock(pos, Blocks.FARMLAND);
        }
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Islands.SEABIRD_GUANO.get(), 2));
        helper.useBlock(new BlockPos(2, 0, 2), player);
        for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 4, 0, 4)) {
            helper.assertBlockState(pos.immutable(), state -> state.is(Fertilizers.FERTILIZED_FARMLAND.get()) && state.getValue(FertilizedFarmlandBlock.FERTILIZER) == FertilizerType.GROWTH,
                    () -> "it works Growth fertilizer into the 5x5 round it");
        }
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "with one lot");
        helper.succeed();
    }

    // ---- Frigatebirds

    @GameTest(template = YARD, batch = "island_birds_swooping", skyAccess = true, timeoutTicks = 1600)
    public static void aFrigatebirdTakesAFishOutOfYourHand(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        JungleHunterYard.atTime(yard.level, 1000L);
        List<ChunkPos> kept = HighlandTests.keepLoadedAround(helper);
        FrigatebirdEntity bird = bird(yard, Islands.FRIGATEBIRD, new BlockPos(5, 1, 5));
        ItemStack cod = new ItemStack(Items.COD, 2);
        yard.person(MIDDLE, cod);
        helper.succeedWhen(() -> {
            helper.assertTrue(cod.getCount() == 1, "down it comes and it's gone: " + yard.doing(bird));
            helper.assertTrue(bird.isTrusting() && !bird.isHungry(), "that's how you make friends with one");
            letGo(yard.level, kept);
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = "island_birds_robbing", skyAccess = true, timeoutTicks = 2400)
    public static void aFrigatebirdLivesOffWhatOthersCatch(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        JungleHunterYard.atTime(yard.level, 1000L);
        List<ChunkPos> kept = HighlandTests.keepLoadedAround(helper);
        BoobyEntity booby = booby(yard, BoobyEntity.MALE, new BlockPos(5, 1, 12));
        booby.setBlue(0.2F);
        FrigatebirdEntity pirate = bird(yard, Islands.FRIGATEBIRD, new BlockPos(18, 1, 8));
        helper.assertFalse(pirate.isVictim(booby), "one that has nothing is left alone");
        carriesItAbout(yard, booby, new ItemStack(Items.COD), () -> pirate.robberies() > 0);
        helper.succeedWhen(() -> {
            helper.assertTrue(pirate.robberies() == 1 && booby.getCarried().isEmpty(), "it chases the booby till it has the fish: " + yard.doing(pirate) + ", " + yard.doing(booby));
            helper.assertTrue(!pirate.isHungry() && pirate.getCarried().isEmpty() && booby.getHealth() == booby.getMaxHealth(), "eats it, and that's all it wanted");
            letGo(yard.level, kept);
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = "island_birds_returning", skyAccess = true, timeoutTicks = 2400)
    public static void aFrigatebirdYouKnowBringsBackWhatAGullTook(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        JungleHunterYard.atTime(yard.level, 1000L);
        List<ChunkPos> kept = HighlandTests.keepLoadedAround(helper);
        SeagullEntity gull = bird(yard, Shorebirds.SEAGULL, new BlockPos(5, 1, 12));
        Player player = yard.person(new BlockPos(12, 1, 16), new ItemStack(Items.BREAD));
        helper.assertTrue(gull.canRob(player) == InteractionHand.MAIN_HAND, "lunch in the open");
        FrigatebirdEntity guard = bird(yard, Islands.FRIGATEBIRD, new BlockPos(18, 1, 8));
        guard.fed();
        helper.assertTrue(gull.canRob(player) == InteractionHand.MAIN_HAND, "a wild frigatebird doesn't care about that");
        guard.setTrusting(true);
        helper.assertTrue(gull.canRob(player) == null, "one that knows you does");
        Settings settings = new Settings().hold(Config.FRIGATEBIRD_GULL_RADIUS, 0);
        helper.assertTrue(gull.canRob(player) == InteractionHand.MAIN_HAND, "unless that's switched off");
        settings.back();
        carriesItAbout(yard, gull, new ItemStack(Items.BREAD), () -> guard.robberies() > 0);
        helper.succeedWhen(() -> {
            helper.assertTrue(guard.robberies() == 1 && guard.returned() == 1, "what a gull has got away with it fetches back: " + guard.robberies() + ", " + yard.doing(guard) + ", " + yard.doing(gull));
            List<ItemEntity> bread = yard.level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(4.0, 8.0, 4.0), item -> item.getItem().is(Items.BREAD));
            helper.assertTrue(bread.size() == 1, "and drops it where you are");
            letGo(yard.level, kept);
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = "island_birds_leading", skyAccess = true, timeoutTicks = 2400)
    public static void aFrigatebirdLeadsTheWayToLand(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        JungleHunterYard.atTime(yard.level, 1000L);
        List<ChunkPos> kept = HighlandTests.keepLoadedAround(helper);
        Player player = yard.person(new BlockPos(2, 1, 12), ItemStack.EMPTY);
        BlockPos island = yard.abs(new BlockPos(56, 1, 12));
        FrigatebirdEntity bird = Islands.visit(yard.level, player, island, yard.level.random);
        helper.assertTrue(bird != null && bird.isVisitor() && island.equals(bird.leadsTo()), "one turns up that knows where it's going");
        yard.mind(bird);
        FrigatebirdEntity loaded = Islands.FRIGATEBIRD.get().create(yard.level);
        helper.assertTrue(loaded != null, "a frigatebird can be made");
        loaded.load(bird.saveWithoutId(new CompoundTag()));
        helper.assertTrue(island.equals(loaded.leadsTo()) && loaded.isVisitor() && loaded.getKind().equals(bird.getKind()), "and doesn't forget over night");
        int[] ahead = new int[1];
        helper.startSequence()
                .thenWaitUntil(() -> {
                    Vec3 off = bird.position().subtract(player.position());
                    ahead[0] = bird.isFlying() && off.x > 6.0 && off.x < 22.0 && Math.abs(off.z) < 9.0 && off.y > 6.0 ? ahead[0] + 1 : 0;
                    helper.assertTrue(ahead[0] > 60, "it stays up ahead of you, on the island's side: " + off + ", " + yard.doing(bird));
                })
                .thenExecute(() -> {
                    helper.assertTrue(bird.led() == 0, "you aren't there yet");
                    Vec3 nearer = Vec3.atBottomCenterOf(yard.abs(new BlockPos(16, 1, 12)));
                    player.moveTo(nearer.x, nearer.y, nearer.z);
                })
                .thenWaitUntil(() -> helper.assertTrue(bird.led() == 1 && bird.leadsTo() == null && !bird.isVisitor(), "with land in sight it has done its part, and stays: " + yard.doing(bird)))
                .thenExecute(() -> {
                    letGo(yard.level, kept);
                    yard.clear();
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "island_birds_display", skyAccess = true, timeoutTicks = 4000)
    public static void heBlowsUpHisBalloonForHer(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        JungleHunterYard.atTime(yard.level, 1000L);
        FrigatebirdEntity him = bird(yard, Islands.FRIGATEBIRD, MIDDLE);
        him.setKind(FrigatebirdEntity.MALE);
        FrigatebirdEntity her = bird(yard, Islands.FRIGATEBIRD, new BlockPos(15, 1, 12));
        her.setKind(FrigatebirdEntity.FEMALE);
        boolean[] shown = new boolean[1];
        helper.onEachTick(() -> shown[0] |= him.getAction() == FrigatebirdEntity.Action.DISPLAYING);
        helper.succeedWhen(() -> {
            helper.assertTrue(shown[0], "up goes the balloon: " + yard.doing(him));
            helper.assertTrue(him.getAction() == FrigatebirdEntity.Action.NONE, "and down again");
            helper.assertTrue(her.getAction() == FrigatebirdEntity.Action.NONE, "she hasn't got one");
            yard.clear();
        });
    }
}
