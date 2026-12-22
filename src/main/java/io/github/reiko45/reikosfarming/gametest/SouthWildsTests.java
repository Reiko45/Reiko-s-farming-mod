package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.turnsUpIn;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.gametest.ColdAndSaltYard.Settings;
import io.github.reiko45.reikosfarming.guinea.Ticks;
import io.github.reiko45.reikosfarming.rainforest.JaguarEntity;
import io.github.reiko45.reikosfarming.rainforest.Rainforest;
import io.github.reiko45.reikosfarming.southwilds.CoatiEntity;
import io.github.reiko45.reikosfarming.southwilds.GiantOtterEntity;
import io.github.reiko45.reikosfarming.southwilds.MaraDenBlockEntity;
import io.github.reiko45.reikosfarming.southwilds.MaraEntity;
import io.github.reiko45.reikosfarming.southwilds.PeccaryEntity;
import io.github.reiko45.reikosfarming.southwilds.SouthWilds;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the animals of the South American wilds: coatis that dig, clean crops and smell of mint; peccaries that eat cactus, wallow, and
 * stand up to a jaguar together; maras, their mates and their nursery; and giant otters that see trouble off and share their fish.
 *
 * <p>They run in a {@link JungleHunterYard}, or a {@link SeaTank} for the otters.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SouthWildsTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final String AT_ONCE = "south_wilds";
    private static final String DAY = "south_wilds_day";
    private static final String NIGHT = "south_wilds_night";
    private static final BlockPos MIDDLE = JungleHunterYard.MIDDLE;
    private static long timeBefore;

    private SouthWildsTests() {
    }

    private static void begin(ServerLevel level, long time) {
        timeBefore = level.getDayTime();
        JungleHunterYard.atTime(level, time);
    }

    @BeforeBatch(batch = AT_ONCE)
    public static void quickly(ServerLevel level) {
        begin(level, 4000L);
    }

    @AfterBatch(batch = AT_ONCE)
    public static void afterwards(ServerLevel level) {
        JungleHunterYard.atTime(level, timeBefore);
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        begin(level, 4000L);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        JungleHunterYard.atTime(level, timeBefore);
    }

    @BeforeBatch(batch = NIGHT)
    public static void atNight(ServerLevel level) {
        begin(level, JungleHunterYard.MIDNIGHT);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        JungleHunterYard.atTime(level, timeBefore);
    }

    private static <T extends Mob> T settled(T mob) {
        mob.goalSelector.removeAllGoals(goal -> goal instanceof RandomStrollGoal);
        return mob;
    }

    // ---- Where they live

    @GameTest(template = "empty", batch = AT_ONCE)
    public static void eachLivesInItsOwnCountry(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(turnsUpIn(level, SouthWilds.COATI.get(), Biomes.JUNGLE) && turnsUpIn(level, SouthWilds.COATI.get(), Biomes.WOODED_BADLANDS), "coatis");
        helper.assertTrue(turnsUpIn(level, SouthWilds.PECCARY.get(), Biomes.JUNGLE) && turnsUpIn(level, SouthWilds.PECCARY.get(), Biomes.DESERT), "peccaries");
        helper.assertTrue(turnsUpIn(level, SouthWilds.MARA.get(), Biomes.PLAINS) && !turnsUpIn(level, SouthWilds.MARA.get(), Biomes.JUNGLE), "maras");
        helper.assertTrue(turnsUpIn(level, SouthWilds.GIANT_OTTER.get(), Biomes.JUNGLE) && turnsUpIn(level, SouthWilds.GIANT_OTTER.get(), Biomes.MANGROVE_SWAMP), "giant otters");
        helper.succeed();
    }

    // ---- Coatis

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aTameCoatiFindsYouThings(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        CoatiEntity coati = yard.still(SouthWilds.COATI, MIDDLE);
        coati.finishHole(yard.level);
        helper.assertTrue(coati.holes() == 1 && coati.finds() == 0, "what a wild one digs up it has itself");
        coati.befriend(yard.person(new BlockPos(12, 1, 10), ItemStack.EMPTY));
        coati.setNextFind(0L);
        coati.finishHole(yard.level);
        helper.assertTrue(coati.finds() == 1, "a tame one leaves you something");
        coati.finishHole(yard.level);
        helper.assertTrue(coati.finds() == 1, "but not out of every hole");
        yard.done();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void fruitWinsACoatiOver(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        CoatiEntity coati = yard.still(SouthWilds.COATI, MIDDLE);
        ItemStack apples = new ItemStack(Items.APPLE, 64);
        FakePlayer friend = yard.person(new BlockPos(12, 1, 10), apples);
        for (int i = 0; i < 60 && !coati.isTame(); i++) {
            helper.assertTrue(coati.mobInteract(friend, InteractionHand.MAIN_HAND).consumesAction(), "it eats an apple");
        }
        helper.assertTrue(coati.isTame() && coati.isOwnedBy(friend) && apples.getCount() < 64, "sooner or later it's yours");
        friend.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        coati.mobInteract(friend, InteractionHand.MAIN_HAND);
        helper.assertTrue(coati.isOrderedToSit(), "and does as it's told");
        yard.done();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 1200)
    public static void aTameCoatiHasTheBugsOffTheCrops(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        CropBlock wheat = (CropBlock) Blocks.WHEAT;
        for (BlockPos pos : BlockPos.betweenClosed(MIDDLE.offset(-1, 0, -1), MIDDLE.offset(1, 0, 1))) {
            yard.set(pos.below(), Blocks.FARMLAND);
            yard.set(pos.immutable(), wheat.getStateForAge(3));
        }
        helper.assertTrue(CropDiseases.infect(yard.level, yard.abs(MIDDLE), Affliction.PESTS), "the wheat has bugs");
        CoatiEntity coati = settled(yard.put(SouthWilds.COATI, new BlockPos(12, 1, 8)));
        coati.befriend(yard.person(new BlockPos(12, 1, 6), ItemStack.EMPTY));
        coati.setNextFind(Long.MAX_VALUE);
        helper.succeedWhen(() -> {
            helper.assertTrue(CropDiseases.getAffliction(yard.level, yard.abs(MIDDLE)) != Affliction.PESTS && coati.cropsCleaned() == 1,
                    "it should have them off: " + yard.doing(coati));
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 500)
    public static void mintKeepsTicksOffEverybody(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        CoatiEntity coati = settled(yard.put(SouthWilds.COATI, MIDDLE));
        BlockPos beside = yard.abs(new BlockPos(12, 1, 17));
        ItemStack mint = new ItemStack(BuiltInRegistries.ITEM.stream().filter(item -> new ItemStack(item).is(SouthWilds.COATI_RUBS)).findFirst().orElseThrow(), 2);
        FakePlayer somebody = yard.person(new BlockPos(12, 1, 10), mint);
        helper.assertFalse(Ticks.guarded(yard.level, beside), "ticks go where they like");
        helper.assertTrue(coati.mobInteract(somebody, InteractionHand.MAIN_HAND).consumesAction() && mint.getCount() == 1, "it takes the mint, tame or not");
        boolean[] rubbed = new boolean[1];
        helper.onEachTick(() -> rubbed[0] |= coati.getAction() == CoatiEntity.Action.RUBBING);
        helper.succeedWhen(() -> {
            helper.assertTrue(rubbed[0] && coati.isMinty(), "and rubs it in: " + yard.doing(coati));
            helper.assertTrue(Ticks.guarded(yard.level, beside) && !Ticks.guarded(yard.level, yard.abs(new BlockPos(1, 1, 1))), "nobody near it gets a tick");
            helper.assertFalse(coati.mobInteract(somebody, InteractionHand.MAIN_HAND).consumesAction() && mint.getCount() == 0, "once is enough");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 600)
    public static void aFrightenedCoatiGoesUpATree(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.tree(12, 14, 7);
        CoatiEntity coati = settled(yard.put(SouthWilds.COATI, new BlockPos(12, 1, 10)));
        Mob wolf = yard.still(EntityType.WOLF, new BlockPos(12, 1, 6));
        helper.assertTrue(coati.isScary(wolf), "a wolf's no friend of theirs");
        helper.succeedWhen(() -> {
            helper.assertTrue(yard.height(coati) > 2.0, "up it goes: " + yard.doing(coati));
            yard.clear();
        });
    }

    // ---- Peccaries

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void onePeccaryRunsAndThreeDont(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        JaguarEntity jaguar = yard.still(Rainforest.JAGUAR, new BlockPos(12, 1, 6));
        PeccaryEntity first = yard.still(SouthWilds.PECCARY, new BlockPos(12, 1, 11));
        helper.assertTrue(first.seesHunter() == jaguar && first.hunter() == null, "by itself it's off");
        PeccaryEntity second = yard.still(SouthWilds.PECCARY, new BlockPos(14, 1, 11));
        helper.assertTrue(first.seesHunter() == jaguar, "two are no better");
        PeccaryEntity third = yard.still(SouthWilds.PECCARY, new BlockPos(10, 1, 11));
        helper.assertTrue(first.seesHunter() == null, "but three stay where they are");
        helper.assertTrue(List.of(first, second, third).stream().allMatch(one -> one.hunter() == jaguar), "and all of them turn to face it");
        yard.done();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 600)
    public static void aHerdOfPeccariesSeesAJaguarOff(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        JaguarEntity jaguar = yard.still(Rainforest.JAGUAR, new BlockPos(12, 1, 4));
        List<PeccaryEntity> herd = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            herd.add(settled(yard.put(SouthWilds.PECCARY, new BlockPos(10 + i * 2, 1, 10))));
        }
        boolean[] clacked = new boolean[1];
        helper.onEachTick(() -> clacked[0] |= herd.stream().allMatch(PeccaryEntity::isClacking));
        helper.succeedWhen(() -> {
            helper.assertTrue(clacked[0], "bristles up and tusks going, every one: " + yard.doing(herd.getFirst()));
            helper.assertTrue(jaguar.isFleeing() && herd.stream().allMatch(one -> one.stands() == 1), "till it's the jaguar that runs: "
                    + (jaguar.isFleeing() ? "it does, " : "it stays, ") + herd.stream().map(one -> one.stands() + " " + yard.doing(one)).toList());
            helper.assertTrue(herd.stream().allMatch(one -> one.getHealth() == one.getMaxHealth()) && jaguar.getHealth() == jaguar.getMaxHealth(), "and nobody's hurt");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = "south_wilds_cactus", skyAccess = true, timeoutTicks = 1200)
    public static void aPeccaryEatsTheTopOffACactus(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        JungleHunterYard.atTime(yard.level, 1000L);
        Settings settings = new Settings().hold(Config.PECCARY_CACTUS_CHANCE, 1.0);
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(6, 0, 6), new BlockPos(18, 0, 18))) {
            yard.set(pos.immutable(), Blocks.SAND);
        }
        for (int y = 1; y <= 3; y++) {
            yard.set(new BlockPos(12, y, 14), Blocks.CACTUS);
        }
        yard.set(new BlockPos(15, 1, 10), Blocks.CACTUS);
        PeccaryEntity peccary = settled(yard.put(SouthWilds.PECCARY, new BlockPos(12, 1, 9)));
        helper.succeedWhen(() -> {
            helper.assertTrue(peccary.cactusEaten() == 1, "spines and all: " + yard.doing(peccary));
            helper.assertTrue(helper.getBlockState(new BlockPos(12, 3, 14)).isAir() && helper.getBlockState(new BlockPos(12, 2, 14)).is(Blocks.CACTUS), "only the top of it");
            helper.assertTrue(helper.getBlockState(new BlockPos(15, 1, 10)).is(Blocks.CACTUS), "a small one's left to grow");
            int growing = 0;
            for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(6, 1, 6), new BlockPos(18, 1, 18))) {
                if (helper.getBlockState(pos).is(Blocks.CACTUS)) {
                    growing++;
                    yard.mind(pos.immutable());
                }
            }
            helper.assertTrue(peccary.cactusSown() == 1 && growing == 3, "and there's another coming up: " + growing);
            helper.assertTrue(peccary.getHealth() == peccary.getMaxHealth(), "it doesn't mind the thorns");
            settings.back();
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 1400)
    public static void aPeccaryWallows(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(10, 0, 14), new BlockPos(14, 0, 17))) {
            yard.set(pos.immutable(), Blocks.MUD);
        }
        PeccaryEntity peccary = settled(yard.put(SouthWilds.PECCARY, new BlockPos(12, 1, 9)));
        boolean[] rolled = new boolean[1];
        helper.onEachTick(() -> rolled[0] |= peccary.isWallowing());
        helper.succeedWhen(() -> {
            helper.assertTrue(rolled[0] && peccary.isMuddy() && !peccary.wantsMud(), "it should have its wallow: " + yard.doing(peccary));
            yard.clear();
        });
    }

    // ---- Maras

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 900)
    public static void marasPairAndStayTogether(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        MaraEntity her = yard.put(SouthWilds.MARA, new BlockPos(12, 1, 12));
        her.setMale(false);
        MaraEntity him = yard.put(SouthWilds.MARA, new BlockPos(13, 1, 13));
        him.setMale(true);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(her.mate() == him && him.mate() == her, "they find each other"))
                .thenExecute(() -> {
                    MaraEntity late = yard.put(SouthWilds.MARA, new BlockPos(12, 1, 14));
                    late.setMale(true);
                    helper.assertTrue(!late.hasMate() && !her.canMate(late), "and that's that for life");
                    late.discard();
                    settled(her).setPos(Vec3.atBottomCenterOf(yard.abs(new BlockPos(3, 1, 3))));
                    him.setPos(Vec3.atBottomCenterOf(yard.abs(new BlockPos(20, 1, 20))));
                })
                .thenWaitUntil(() -> helper.assertTrue(him.distanceTo(her) < 5.0F, "he comes after her: " + yard.doing(him)))
                .thenExecute(yard::clear)
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true, timeoutTicks = 1600)
    public static void aMotherDigsANursery(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        MaraEntity her = yard.put(SouthWilds.MARA, MIDDLE);
        her.setMale(false);
        MaraEntity pup = yard.still(SouthWilds.MARA, new BlockPos(13, 1, 12));
        pup.setAge(-24000);
        helper.succeedWhen(() -> {
            BlockPos den = her.getDenPos();
            helper.assertTrue(den != null && yard.level.getBlockState(den).is(SouthWilds.MARA_DEN.get()), "she digs one: " + yard.doing(her));
            yard.level.removeBlockEntity(den);
            yard.level.setBlock(den, Blocks.AIR.defaultBlockState(), 2);
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true, timeoutTicks = 900)
    public static void allThePupsSleepInTheNursery(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.set(MIDDLE, SouthWilds.MARA_DEN.get());
        MaraDenBlockEntity den = (MaraDenBlockEntity) yard.level.getBlockEntity(yard.abs(MIDDLE));
        helper.assertTrue(den != null, "there's a den");
        List<MaraEntity> pups = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            MaraEntity pup = yard.put(SouthWilds.MARA, new BlockPos(10 + i * 2, 1, 8));
            pup.setAge(-24000);
            pups.add(pup);
        }
        MaraEntity grown = yard.still(SouthWilds.MARA, new BlockPos(16, 1, 9));
        helper.succeedWhen(() -> {
            helper.assertTrue(den.insideCount() == 3, "whoever's they are, they all go in: " + pups.stream().filter(MaraEntity::isAlive).map(yard::doing).toList());
            helper.assertFalse(den.canAdmit(grown), "it's too small for a grown one");
            helper.assertTrue(den.isWatched(yard.level), "she sits outside");
            den.tickDen(yard.level);
            helper.assertTrue(den.insideCount() == 3, "and they stay down at night");
            yard.clear();
        });
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void pupsComeOutWhenSomebodysWatching(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        yard.set(MIDDLE, SouthWilds.MARA_DEN.get());
        MaraDenBlockEntity den = (MaraDenBlockEntity) yard.level.getBlockEntity(yard.abs(MIDDLE));
        MaraEntity pup = yard.still(SouthWilds.MARA, new BlockPos(12, 1, 9));
        pup.setAge(-24000);
        helper.assertTrue(den != null && den.admit(pup, 0L) && den.insideCount() == 1, "in it goes");
        den.tickDen(yard.level);
        helper.assertTrue(den.insideCount() == 1, "with nobody out there it stays put");
        yard.still(SouthWilds.MARA, new BlockPos(16, 1, 9));
        Mob wolf = yard.still(EntityType.WOLF, new BlockPos(12, 1, 7));
        den.tickDen(yard.level);
        helper.assertTrue(den.insideCount() == 1, "with a wolf about, too");
        wolf.discard();
        den.tickDen(yard.level);
        helper.assertTrue(den.insideCount() == 0, "all clear, and out it comes");
        yard.done();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void marasKeepTheGrassShort(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        Settings settings = new Settings().hold(Config.MARA_MANURE_CHANCE, 1.0);
        yard.set(MIDDLE.below(), Blocks.GRASS_BLOCK);
        MaraEntity mara = yard.still(SouthWilds.MARA, MIDDLE);
        helper.assertFalse(mara.graze(yard.level), "there's nothing there to eat");
        yard.set(MIDDLE, Blocks.SHORT_GRASS);
        helper.assertTrue(mara.graze(yard.level) && mara.grazed() == 1 && helper.getBlockState(MIDDLE).isAir(), "that's gone");
        helper.assertTrue(yard.lying(Composting.MANURE.get()) == 1, "and here's something for the field");
        settings.back();
        yard.done();
    }

    // ---- Giant otters

    @GameTest(template = ShoreYard.YARD, batch = "south_wilds_otters", timeoutTicks = 900, skyAccess = true)
    public static void aFamilyOfGiantOttersClearsTheWater(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 4);
        List<GiantOtterEntity> family = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            family.add(tank.put(SouthWilds.GIANT_OTTER.get(), 8.0 + i * 3, 3.5, 16.0));
        }
        Mob drowned = tank.still(EntityType.DROWNED, 12.0, 1.5, 8.0);
        helper.startSequence()
                .thenIdle(80)
                .thenExecute(() -> {
                    helper.assertTrue(family.getFirst().findIntruder() == drowned && family.stream().allMatch(one -> one.intruder() == null), "two of them keep out of its way");
                    helper.assertTrue(drowned.getHealth() == drowned.getMaxHealth(), "and leave it be");
                    family.add(tank.put(SouthWilds.GIANT_OTTER.get(), 14.0, 3.5, 16.0));
                })
                .thenWaitUntil(() -> helper.assertTrue(family.stream().allMatch(one -> one.seenOff() >= 1),
                        "three go for it together: " + PlainsYard.doing(helper, family.getFirst())))
                .thenExecute(() -> {
                    helper.assertTrue(!drowned.isAlive() || drowned.getHealth() < drowned.getMaxHealth(), "with their teeth");
                    helper.assertTrue(family.stream().allMatch(one -> one.isAlive() && one.intruder() == null), "and that's that: " + drowned.getHealth() + " "
                            + family.stream().map(one -> one.seenOff() + " " + one.getHealth() + " " + one.intruder()).toList());
                    tank.empty();
                })
                .thenSucceed();
    }

    @GameTest(template = ShoreYard.YARD, batch = "south_wilds_otter_gift", timeoutTicks = 900, skyAccess = true)
    public static void aGiantOtterSharesItsFish(GameTestHelper helper) {
        SeaTank tank = new SeaTank(helper, 3);
        Settings settings = new Settings().hold(Config.GIANT_OTTER_GIFT_CHANCE, 1.0);
        GiantOtterEntity otter = tank.put(SouthWilds.GIANT_OTTER.get(), 12.0, 3.0, 16.0);
        otter.setTrusting(true);
        otter.setNextMeal(0L);
        Mob salmon = tank.still(EntityType.SALMON, 8.0, 1.5, 12.0);
        FakePlayer friend = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "otter-friend"));
        friend.setPos(helper.absoluteVec(new Vec3(12.0, 3.0, 8.0)));
        friend.baseTick(); // so it's in the water
        helper.getLevel().players().add(friend);
        boolean[] carried = new boolean[1];
        helper.onEachTick(() -> carried[0] |= otter.getCatch().is(Items.SALMON));
        helper.succeedWhen(() -> {
            helper.assertTrue(otter.fish() == 1 && !salmon.isAlive() && carried[0], "it should catch the fish: " + PlainsYard.doing(helper, otter));
            helper.assertTrue(otter.shared() == 1 && otter.getCatch().isEmpty(), "and bring it over: " + PlainsYard.doing(helper, otter));
            helper.getLevel().players().remove(friend);
            settings.back();
            tank.empty();
        });
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void noTwoOttersInAFamilyLookAlike(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        SpawnGroupData group = null;
        List<GiantOtterEntity> family = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            GiantOtterEntity one = yard.still(SouthWilds.GIANT_OTTER, new BlockPos(4 + i * 3, 1, 12));
            group = one.finalizeSpawn(yard.level, yard.level.getCurrentDifficultyAt(one.blockPosition()), MobSpawnType.NATURAL, group);
            family.add(one);
        }
        helper.assertTrue(family.stream().map(GiantOtterEntity::getCoat).distinct().count() == 4, "each has a throat of its own: " + family.stream().map(GiantOtterEntity::getCoat).toList());
        yard.done();
    }

    // ---- Keeping it all

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void theyKeepWhatTheyHave(GameTestHelper helper) {
        JungleHunterYard yard = new JungleHunterYard(helper);
        CoatiEntity coati = yard.still(SouthWilds.COATI, new BlockPos(4, 1, 4));
        coati.setCoat("white_nosed");
        coati.rubIn(yard.level.getGameTime() + 5000L);
        coati.befriend(yard.person(new BlockPos(4, 1, 6), ItemStack.EMPTY));
        CoatiEntity same = SouthWilds.COATI.get().create(yard.level);
        helper.assertTrue(same != null, "another");
        same.load(coati.saveWithoutId(new CompoundTag()));
        helper.assertTrue(same.coat().equals("white_nosed") && same.isMinty() && same.isTame(), "its nose, its mint and whose it is");

        PeccaryEntity peccary = yard.still(SouthWilds.PECCARY, new BlockPos(8, 1, 4));
        peccary.setCoat("chacoan");
        peccary.getMuddy();
        PeccaryEntity again = SouthWilds.PECCARY.get().create(yard.level);
        helper.assertTrue(again != null, "another");
        again.load(peccary.saveWithoutId(new CompoundTag()));
        helper.assertTrue(again.getCoat().equals("chacoan") && again.isMuddy(), "its kind and its mud");

        MaraEntity her = yard.still(SouthWilds.MARA, new BlockPos(12, 1, 4));
        MaraEntity him = yard.still(SouthWilds.MARA, new BlockPos(14, 1, 4));
        her.pairWith(him);
        her.setDenPos(yard.abs(MIDDLE));
        MaraEntity she = SouthWilds.MARA.get().create(yard.level);
        helper.assertTrue(she != null, "another");
        she.load(her.saveWithoutId(new CompoundTag()));
        helper.assertTrue(she.mate() == him && yard.abs(MIDDLE).equals(she.getDenPos()), "her mate and her den");

        GiantOtterEntity otter = yard.still(SouthWilds.GIANT_OTTER, new BlockPos(18, 1, 4));
        otter.setCoat("scarf");
        otter.setCatch(new ItemStack(Items.COD));
        GiantOtterEntity one = SouthWilds.GIANT_OTTER.get().create(yard.level);
        helper.assertTrue(one != null, "another");
        one.load(otter.saveWithoutId(new CompoundTag()));
        helper.assertTrue(one.getCoat().equals("scarf") && one.getCatch().is(Items.COD), "its throat and its fish");
        yard.done();
    }
}
