package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.PlainsYard.MIDDLE;
import static io.github.reiko45.reikosfarming.gametest.PlainsYard.WATER;
import static io.github.reiko45.reikosfarming.gametest.PlainsYard.YARD;
import static io.github.reiko45.reikosfarming.gametest.PlainsYard.cleanUp;
import static io.github.reiko45.reikosfarming.gametest.PlainsYard.creep;
import static io.github.reiko45.reikosfarming.gametest.PlainsYard.doing;
import static io.github.reiko45.reikosfarming.gametest.PlainsYard.land;
import static io.github.reiko45.reikosfarming.gametest.PlainsYard.lying;
import static io.github.reiko45.reikosfarming.gametest.PlainsYard.playerAt;
import static io.github.reiko45.reikosfarming.gametest.PlainsYard.pool;
import static io.github.reiko45.reikosfarming.gametest.PlainsYard.unhurt;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bigcat.BigCats;
import io.github.reiko45.reikosfarming.bigcat.LeopardEntity;
import io.github.reiko45.reikosfarming.bigcat.LionEntity;
import io.github.reiko45.reikosfarming.plains.CheetahEntity;
import io.github.reiko45.reikosfarming.plains.CrocodileEntity;
import io.github.reiko45.reikosfarming.plains.HyenaEntity;
import io.github.reiko45.reikosfarming.plains.Plains;
import io.github.reiko45.reikosfarming.plains.WildebeestEntity;
import io.github.reiko45.reikosfarming.savanna.HerdAnimal;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for crocodiles, hyenas and cheetahs: a crocodile basking with a plover for company, dragging a gazelle in, letting go when it's
 * hit, and whom it spares; hyenas running down their prey, whooping, cracking bones, and taking a leopard's kill off it; a cheetah's
 * sprint and the panting after, and its lookout on a Termite Mound; and where all seven of the plains' animals live.
 *
 * <p>They run on {@link PlainsYard}, in batches in which no two kinds that mind each other are out at once. Each test clears up after
 * itself.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PlainsHunterTests {
    /** Tests over in one tick, so they don't get to meet. */
    private static final String QUICK = "plains_hunters";
    private static final String DAY = "plains_hunters_day";
    private static final String NOON = "plains_hunters_noon";
    private static final String NIGHT = "plains_hunters_night";
    private static final String LATE = "plains_hunters_late";
    private static final String MIDNIGHT = "plains_hunters_midnight";
    private static long timeBefore;

    private PlainsHunterTests() {
    }

    @BeforeBatch(batch = QUICK)
    public static void beforeTheQuickOnes(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = QUICK)
    public static void afterTheQuickOnes(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @BeforeBatch(batch = DAY)
    public static void beforeTheDay(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @BeforeBatch(batch = NOON)
    public static void beforeNoon(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = NOON)
    public static void afterNoon(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @BeforeBatch(batch = NIGHT)
    public static void beforeTheNight(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.MIDNIGHT);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @BeforeBatch(batch = LATE)
    public static void beforeItIsLate(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.MIDNIGHT);
    }

    @AfterBatch(batch = LATE)
    public static void afterItIsLate(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @BeforeBatch(batch = MIDNIGHT)
    public static void beforeMidnight(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.MIDNIGHT);
    }

    @AfterBatch(batch = MIDNIGHT)
    public static void afterMidnight(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    // ---- crocodiles

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 2400, skyAccess = true)
    public static void aCrocodileBasksUntilItsPloverSeesSomeone(GameTestHelper helper) {
        pool(helper, 1);
        CrocodileEntity crocodile = helper.spawn(Plains.CROCODILE.get(), new BlockPos(12, 1, 10));
        crocodile.setWateringHole(helper.absolutePos(WATER));
        crocodile.feed();
        Player player = playerAt(helper, new Vec3(12.5, 2.0, 12.5), GameType.SURVIVAL);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(crocodile.isBasking() && !crocodile.isInWater(),
                        "it should lie out on the bank, " + doing(helper, crocodile)))
                .thenWaitUntil(() -> helper.assertTrue(crocodile.hasPlover(), "and a plover comes, " + doing(helper, crocodile)))
                .thenExecute(() -> {
                    Vec3 near = crocodile.position().add(CrocodileEntity.PLOVER_RANGE - 2.0, 0.0, 0.0);
                    player.moveTo(near.x, near.y, near.z, 0.0F, 0.0F);
                    creep(player, true);
                    helper.assertTrue(crocodile.ploverSees(List.of(player)) == null, "it doesn't see someone creeping");
                    creep(player, false);
                    helper.assertTrue(crocodile.ploverSees(List.of(player)) == player, "but it does see someone walking up");
                    crocodile.flushPlover();
                    helper.assertTrue(!crocodile.hasPlover() && !crocodile.isBasking(), "and that's the end of that");
                })
                .thenWaitUntil(() -> helper.assertTrue(crocodile.isInWater(), "it goes back in the water, " + doing(helper, crocodile)))
                .thenExecute(() -> cleanUp(helper))
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 1200, skyAccess = true)
    public static void aCrocodileDragsInWhatComesDownToDrink(GameTestHelper helper) {
        pool(helper, 2);
        CrocodileEntity crocodile = helper.spawn(Plains.CROCODILE.get(), new BlockPos(12, 1, 12));
        crocodile.setWateringHole(helper.absolutePos(WATER));
        Mob drinker = helper.spawnWithNoFreeWill(Plains.GAZELLE.get(), new BlockPos(12, 2, 7));
        List<Mob> others = List.of(helper.spawnWithNoFreeWill(Plains.GAZELLE.get(), new BlockPos(2, 2, 2)),
                helper.spawnWithNoFreeWill(Plains.GAZELLE.get(), new BlockPos(22, 2, 2)));
        boolean[] did = new boolean[2];
        helper.onEachTick(() -> {
            did[0] |= crocodile.caught() == drinker;
            did[1] |= crocodile.isRolling() && crocodile.isInWater();
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(crocodile.catches() == 1, "it should lunge at the gazelle, once, not " + crocodile.catches() + " times, " + doing(helper, crocodile));
            helper.assertTrue(crocodile.meals() == 1 && !drinker.isAlive(), "and have it, " + doing(helper, crocodile));
            helper.assertTrue(did[0] && did[1], "dragging it in, and rolling");
            helper.assertTrue(others.stream().allMatch(PlainsYard::unhurt) && !crocodile.isHungry(), "the one's enough");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = QUICK, skyAccess = true)
    public static void crocodilesSpareSomebodysAnimalsAndSmallHerds(GameTestHelper helper) {
        pool(helper, 1);
        CrocodileEntity crocodile = helper.spawnWithNoFreeWill(Plains.CROCODILE.get(), new BlockPos(12, 1, 10));
        HerdAnimal first = helper.spawnWithNoFreeWill(Plains.WILDEBEEST.get(), new BlockPos(12, 2, 6));
        helper.spawnWithNoFreeWill(Plains.WILDEBEEST.get(), new BlockPos(6, 2, 3));
        helper.assertTrue(CrocodileEntity.isAtWater(first) && crocodile.findPrey() == null, "a herd of two is left to grow");
        LivingEntity third = helper.spawnWithNoFreeWill(Plains.WILDEBEEST.get(), new BlockPos(18, 2, 3));
        helper.assertTrue(crocodile.findPrey() == first && !CrocodileEntity.isAtWater(third), "three's a herd, and one of them is at the water");
        first.setTrusting(true);
        first.setCustomName(Component.literal("Gnorman"));
        helper.assertTrue(crocodile.findPrey() == null, "one with a name is somebody's");
        crocodile.feed();
        helper.assertTrue(!crocodile.isHungry() && !crocodile.hunts(), "and once it has eaten, it doesn't hunt");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = QUICK)
    public static void aCrocodileLetsGoWhenItIsHit(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        pool(helper, 1);
        CrocodileEntity crocodile = helper.spawnWithNoFreeWill(Plains.CROCODILE.get(), new BlockPos(12, 1, 10));
        LivingEntity villager = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new BlockPos(12, 2, 8));
        helper.assertTrue(crocodile.seize(villager) && crocodile.caught() == villager && !unhurt(villager), "it has hold of him");
        crocodile.hurt(level.damageSources().mobAttack(villager), CrocodileEntity.LET_GO_DAMAGE - 1.0F);
        helper.assertTrue(crocodile.caught() == villager, "a tap doesn't do it");
        crocodile.invulnerableTime = 0;
        crocodile.hurt(level.damageSources().mobAttack(villager), CrocodileEntity.LET_GO_DAMAGE * 3.0F);
        helper.assertTrue(crocodile.caught() == null && villager.isAlive() && crocodile.isFleeing(), "a good blow does");
        LivingEntity hippo = helper.spawnWithNoFreeWill(Plains.HIPPO.get(), new BlockPos(16, 2, 8));
        helper.assertTrue(!crocodile.seize(hippo) && crocodile.caught() == null, "it can't get its jaws round a hippo");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = QUICK)
    public static void aCrocodileHissesAtPeopleAndHasHatchlings(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        land(helper);
        CrocodileEntity mother = helper.spawnWithNoFreeWill(Plains.CROCODILE.get(), new BlockPos(12, 2, 6));
        mother.setMale(false);
        mother.setCoat("dark");
        Player player = playerAt(helper, new Vec3(12.5, 2.0, 13.0), GameType.SURVIVAL); // 6.5 blocks off
        helper.assertTrue(mother.tooClose(List.of(player)) == null, "that's far enough");
        double chance = Config.WILD_HERD_BIRTH_CHANCE.get();
        try {
            Config.WILD_HERD_BIRTH_CHANCE.set(1.0);
            helper.assertTrue(mother.newDay(level) == 0, "on her own she has none");
            CrocodileEntity father = helper.spawnWithNoFreeWill(Plains.CROCODILE.get(), new BlockPos(16, 2, 6));
            father.setMale(true);
            father.setCoat("dark");
            int hatched = mother.newDay(level);
            helper.assertTrue(hatched >= 2 && hatched <= 3 && mother.young().size() == hatched, "a nest of them: " + hatched);
            helper.assertTrue(mother.young().stream().allMatch(young -> young.getCoat().equals("dark")), "that take after them");
            helper.assertTrue(mother.newDay(level) == 0, "and no more till they've grown");
            helper.assertTrue(mother.tooClose(List.of(player)) == player && father.tooClose(List.of(player)) == null, "now she keeps people farther off");
        } finally {
            Config.WILD_HERD_BIRTH_CHANCE.set(chance);
        }
        cleanUp(helper);
        helper.succeed();
    }

    // ---- hyenas

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 1800)
    public static void hyenasRunTheirPreyDown(GameTestHelper helper) {
        land(helper);
        List<Mob> herd = new ArrayList<>();
        for (int x = 8; x <= 16; x += 4) {
            Mob warthog = helper.spawnWithNoFreeWill(Plains.WARTHOG.get(), new BlockPos(x, 2, 4));
            warthog.setHealth(4.0F); // so the first bite does it
            herd.add(warthog);
        }
        List<HyenaEntity> clan = List.of(helper.spawn(Plains.HYENA.get(), new BlockPos(11, 2, 21)), helper.spawn(Plains.HYENA.get(), new BlockPos(13, 2, 21)));
        boolean[] crept = new boolean[1];
        helper.onEachTick(() -> crept[0] |= clan.stream().anyMatch(hyena -> hyena.isCrouched() || hyena.isPouncing()));
        helper.succeedWhen(() -> {
            helper.assertTrue(clan.stream().mapToInt(HyenaEntity::kills).sum() >= 1, "they should catch one, " + doing(helper, clan.getFirst()));
            helper.assertTrue(clan.stream().allMatch(hyena -> hyena.meals() == 1), "and both eat, " + doing(helper, clan.getLast()));
            helper.assertTrue(!crept[0], "they don't creep or pounce");
            helper.assertTrue(herd.stream().anyMatch(LivingEntity::isAlive), "and they don't take them all");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = LATE, timeoutTicks = 600)
    public static void aHyenaCracksABoneIntoBoneMeal(GameTestHelper helper) {
        land(helper);
        HyenaEntity hyena = helper.spawn(Plains.HYENA.get(), new BlockPos(12, 2, 8));
        hyena.feed();
        helper.spawnItem(Items.BONE, new Vec3(12.5, 2.0, 13.5));
        helper.succeedWhen(() -> {
            helper.assertTrue(hyena.bones() == 1, "it should crack the bone, " + doing(helper, hyena));
            helper.assertTrue(lying(helper, Items.BONE) == 0 && lying(helper, Items.BONE_MEAL) == Config.HYENA_BONE_MEAL.get(), "and leave the crumbs");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = MIDNIGHT, timeoutTicks = 300)
    public static void aClanAnswersAWhoopAndIsBold(GameTestHelper helper) {
        land(helper);
        List<HyenaEntity> clan = new ArrayList<>();
        for (int x = 6; x <= 18; x += 6) {
            clan.add(helper.spawnWithNoFreeWill(Plains.HYENA.get(), new BlockPos(x, 2, 12)));
        }
        HyenaEntity first = clan.getFirst();
        Player player = playerAt(helper, new Vec3(6.5, 2.0, 15.0), GameType.SURVIVAL);
        helper.assertTrue(first.isBold() && first.tooClose(List.of(player)) == player, "three of them stand up to people");
        int before = first.whoops();
        first.whoop();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(clan.stream().skip(1).allMatch(hyena -> hyena.laughs() >= 1), "the others laugh back"))
                .thenExecute(() -> {
                    helper.assertTrue(first.whoops() > before, "it whooped");
                    clan.get(1).discard();
                    clan.get(2).discard();
                })
                .thenExecuteAfter(25, () -> {
                    helper.assertTrue(!first.isBold() && first.keepsClearOf(player) && first.tooClose(List.of(player)) == null, "on its own it runs from them");
                    cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = QUICK)
    public static void aClanTakesALeopardsKillButNotAPrides(GameTestHelper helper) {
        land(helper);
        List<HyenaEntity> clan = new ArrayList<>();
        for (int x = 6; x <= 18; x += 6) {
            clan.add(helper.spawnWithNoFreeWill(Plains.HYENA.get(), new BlockPos(x, 2, 18)));
        }
        HyenaEntity first = clan.getFirst();
        List<LionEntity> pride = new ArrayList<>();
        Vec3 kill = helper.absoluteVec(new Vec3(12.5, 2.0, 5.5));
        for (int x = 9; x <= 15; x += 3) {
            LionEntity lion = helper.spawnWithNoFreeWill(BigCats.LION.get(), new BlockPos(x, 2, 6));
            lion.callToKill(kill);
            pride.add(lion);
        }
        helper.assertTrue(pride.getFirst().killSpot() != null && first.findVictim() == null, "they leave a pride of lions to it");
        pride.forEach(LionEntity::discard);
        LeopardEntity leopard = helper.spawnWithNoFreeWill(BigCats.LEOPARD.get(), new BlockPos(12, 2, 6));
        helper.assertTrue(first.findVictim() == null, "a leopard that has nothing is no use to them");
        leopard.callToKill(kill);
        helper.assertTrue(first.findVictim() == leopard, "but one that has is another thing");
        first.steal(leopard);
        helper.assertTrue(leopard.isFleeing() && leopard.killSpot() == null && first.stolen() == 1, "off it goes");
        helper.assertTrue(clan.stream().allMatch(hyena -> kill.equals(hyena.killSpot())), "and the clan sits down to it");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- cheetahs

    @GameTest(template = YARD, batch = NOON, timeoutTicks = 2400)
    public static void aCheetahSprintsAndThenPants(GameTestHelper helper) {
        land(helper);
        List<Mob> herd = new ArrayList<>();
        for (int x = 8; x <= 16; x += 4) {
            Mob warthog = helper.spawnWithNoFreeWill(Plains.WARTHOG.get(), new BlockPos(x, 2, 3));
            warthog.setHealth(4.0F);
            herd.add(warthog);
        }
        CheetahEntity cheetah = helper.spawn(Plains.CHEETAH.get(), new BlockPos(12, 2, 22));
        helper.assertTrue(cheetah.hunts(), "it hunts by day");
        boolean[] did = new boolean[2];
        helper.onEachTick(() -> {
            did[0] |= cheetah.isAtFullStretch();
            did[1] |= cheetah.isPanting();
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(cheetah.kills() == 1 && cheetah.meals() == 1, "it should catch one and eat, " + doing(helper, cheetah));
            helper.assertTrue(did[0] && did[1] && !cheetah.isAtFullStretch(), "at a sprint, and it's out of breath after");
            helper.assertTrue(herd.stream().filter(LivingEntity::isAlive).count() == 2, "just the one");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 2400, skyAccess = true)
    public static void aCheetahClimbsATermiteMoundForALookRound(GameTestHelper helper) {
        land(helper);
        for (int up = 0; up < 3; up++) {
            helper.setBlock(MIDDLE.above(up), Plains.TERMITE_MOUND.get());
        }
        CheetahEntity cheetah = helper.spawn(Plains.CHEETAH.get(), new BlockPos(12, 2, 18));
        helper.assertTrue(helper.absolutePos(MIDDLE.above(2)).equals(cheetah.findLookout()), "there's a good place");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(cheetah.isOnLookout() && cheetah.lookouts() == 1, "it should get up there, " + doing(helper, cheetah)))
                .thenExecuteAfter(60, () -> {
                    helper.assertTrue(cheetah.isOnLookout() && helper.relativeVec(cheetah.position()).y > 4.5, "and stay a while, " + doing(helper, cheetah));
                    cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = QUICK)
    public static void aCheetahKnowsWhatItCanManage(GameTestHelper helper) {
        land(helper);
        CheetahEntity cheetah = helper.spawnWithNoFreeWill(Plains.CHEETAH.get(), MIDDLE);
        cheetah.setOnGround(true);
        List<WildebeestEntity> herd = new ArrayList<>();
        for (int x = 8; x <= 16; x += 4) {
            herd.add(helper.spawnWithNoFreeWill(Plains.WILDEBEEST.get(), new BlockPos(x, 2, 4)));
        }
        helper.assertTrue(cheetah.findPrey() == null, "a grown wildebeest is too much for it");
        herd.getFirst().setBaby(true);
        helper.assertTrue(cheetah.findPrey() == herd.getFirst(), "a calf isn't");
        LionEntity lion = helper.spawnWithNoFreeWill(BigCats.LION.get(), new BlockPos(20, 2, 20));
        LivingEntity other = helper.spawnWithNoFreeWill(Plains.CHEETAH.get(), new BlockPos(4, 2, 20));
        helper.assertTrue(CheetahEntity.isRival(lion) && !CheetahEntity.isRival(other), "it keeps out of a lion's way");
        lion.setAsleep(true);
        helper.assertTrue(!CheetahEntity.isRival(lion), "unless that's asleep");
        Player player = playerAt(helper, new Vec3(12.5, 2.0, 14.0), GameType.SURVIVAL);
        helper.assertTrue(cheetah.tooClose(List.of(player)) == null && cheetah.keepsClearOf(player), "and out of people's");
        cleanUp(helper);
        helper.succeed();
    }

    // ---- the wild

    @GameTest(template = YARD, batch = QUICK)
    public static void theyLiveOnTheSavanna(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        List<EntityType<?>> all = List.of(Plains.HIPPO.get(), Plains.CROCODILE.get(), Plains.WARTHOG.get(), Plains.WILDEBEEST.get(), Plains.GAZELLE.get(),
                Plains.HYENA.get(), Plains.CHEETAH.get());
        for (EntityType<?> type : all) {
            helper.assertTrue(spawns(biomes.getOrThrow(Biomes.SAVANNA), type), type.toShortString() + " should live on the savanna");
            helper.assertTrue(!spawns(biomes.getOrThrow(Biomes.PLAINS), type), type.toShortString() + " shouldn't live on the plains");
        }
        helper.assertTrue(spawns(biomes.getOrThrow(Biomes.WINDSWEPT_SAVANNA), Plains.HYENA.get()), "hyenas live in the hills as well");
        var mounds = ReikosFarming.id("termite_mound");
        helper.assertTrue(biomes.getOrThrow(Biomes.SAVANNA).getGenerationSettings().features().stream()
                .anyMatch(step -> step.stream().anyMatch(feature -> feature.is(mounds))), "and there are Termite Mounds");
        helper.succeed();
    }

    private static boolean spawns(Biome biome, EntityType<?> type) {
        return biome.getMobSettings().getMobs(MobCategory.CREATURE).unwrap().stream().anyMatch(spawner -> spawner.type == type);
    }

    @GameTest(template = YARD, batch = MIDNIGHT, skyAccess = true)
    public static void hippoCountryIsByTheWater(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        land(helper);
        helper.setBlock(new BlockPos(12, 1, 12), Blocks.WATER);
        helper.setBlock(new BlockPos(13, 1, 12), Blocks.WATER);
        helper.assertTrue(Plains.isByWater(level, helper.absolutePos(MIDDLE)), "that's by the water");
        cleanUp(helper);
        helper.assertTrue(!Plains.isByWater(level, helper.absolutePos(MIDDLE)), "and that isn't");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = QUICK)
    public static void theyRememberTheirLastMealWhenSaved(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        land(helper);
        CrocodileEntity crocodile = helper.spawnWithNoFreeWill(Plains.CROCODILE.get(), MIDDLE);
        crocodile.starve();
        crocodile.setCoat("bronze");
        CrocodileEntity hungry = Plains.CROCODILE.get().create(level);
        hungry.load(crocodile.saveWithoutId(new CompoundTag()));
        crocodile.feed();
        CrocodileEntity full = Plains.CROCODILE.get().create(level);
        full.load(crocodile.saveWithoutId(new CompoundTag()));
        helper.assertTrue(hungry.isHungry() && !full.isHungry() && full.getCoat().equals("bronze"), "a crocodile knows when it last ate");
        CheetahEntity cheetah = helper.spawnWithNoFreeWill(Plains.CHEETAH.get(), new BlockPos(5, 2, 5));
        cheetah.setCoat("king");
        cheetah.feed();
        CheetahEntity king = Plains.CHEETAH.get().create(level);
        king.load(cheetah.saveWithoutId(new CompoundTag()));
        helper.assertTrue(king.getCoat().equals("king") && !king.isHungry(), "and a king's a king");
        cleanUp(helper);
        helper.succeed();
    }
}
