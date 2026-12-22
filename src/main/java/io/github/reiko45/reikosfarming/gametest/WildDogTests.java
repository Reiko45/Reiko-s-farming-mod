package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ShoreYard.MIDNIGHT;
import static io.github.reiko45.reikosfarming.gametest.ShoreYard.NOON;
import static io.github.reiko45.reikosfarming.gametest.ShoreYard.YARD;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bigcat.BigCatEntity;
import io.github.reiko45.reikosfarming.bigcat.BigCats;
import io.github.reiko45.reikosfarming.bigcat.LionEntity;
import io.github.reiko45.reikosfarming.bigcat.TigerEntity;
import io.github.reiko45.reikosfarming.deer.Deer;
import io.github.reiko45.reikosfarming.deer.FallowDeerEntity;
import io.github.reiko45.reikosfarming.jungle.FruitTableBlockEntity;
import io.github.reiko45.reikosfarming.jungle.Jungles;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.mice.MouseEntity;
import io.github.reiko45.reikosfarming.nocturnal.Nocturnals;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.spirits.JuniperBushBlock;
import io.github.reiko45.reikosfarming.wilddog.AfricanWildDogEntity;
import io.github.reiko45.reikosfarming.wilddog.DholeEntity;
import io.github.reiko45.reikosfarming.wilddog.JackalEntity;
import io.github.reiko45.reikosfarming.wilddog.ManedWolfEntity;
import io.github.reiko45.reikosfarming.wilddog.WildDogs;
import io.github.reiko45.reikosfarming.wilddog.WolfAppleBushBlock;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the wild dogs: African wild dogs that vote on a hunt by sneezing, run a deer down, let their pups eat first and have them at
 * an Aardvark Burrow; dholes that rob a tiger when there are enough of them, and lie in the water at noon; jackals that keep to their
 * mates, and wait for a lion's leavings; and maned wolves that spring on mice, come to Fruit Tables, sow Wolf Apples and put their
 * manes up at people.
 *
 * <p>They run in the 25 by 25 dog yard under the open sky. Each test that waits for an animal to do something is a batch of its own.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WildDogTests {
    private static final String AFTERNOON = "wild_dogs_afternoon";
    private static final String NIGHT = "wild_dogs_night";
    /** When African wild dogs and dholes are both up. */
    private static final long LATE = 10000L;
    private static final BlockPos MIDDLE = new BlockPos(12, 2, 12);
    private static long timeBefore;

    private WildDogTests() {
    }

    @BeforeBatch(batch = AFTERNOON)
    public static void inTheAfternoon(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, LATE);
    }

    @AfterBatch(batch = AFTERNOON)
    public static void afterTheAfternoon(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    @BeforeBatch(batch = NIGHT)
    public static void atNight(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, MIDNIGHT);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    // ---- African wild dogs

    @GameTest(template = YARD, batch = "wild_dogs_vote", timeoutTicks = 400, skyAccess = true)
    public static void wildDogsSneezeForAHunt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, LATE);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        List<AfricanWildDogEntity> pack = pack(helper, 5, false);
        AfricanWildDogEntity first = pack.getFirst();
        List<AfricanWildDogEntity> others = pack.subList(1, 5);
        helper.assertTrue(first.wantsToHunt() && !first.hunts(), "it's hungry, but it's not up to one dog");
        // Hungry as they are, most votes are carried, but not all.
        boolean turnedDown = false;
        for (int i = 0; i < 2000 && !turnedDown; i++) {
            turnedDown = !first.castVotes(others);
        }
        helper.assertTrue(turnedDown && pack.stream().noneMatch(AfricanWildDogEntity::hunts), "without a majority, nobody goes");
        boolean carried = false;
        for (int i = 0; i < 2000 && !carried; i++) {
            carried = first.castVotes(others);
        }
        helper.assertTrue(carried && pack.stream().allMatch(dog -> dog.hasMandate() && dog.hunts() && dog.isExcited()), "with one, they all do");
        helper.succeedWhen(() -> {
            int sneezes = pack.stream().mapToInt(AfricanWildDogEntity::sneezes).sum();
            helper.assertTrue(sneezes >= 3 && pack.stream().noneMatch(AfricanWildDogEntity::isExcited), "more than half of them sneezed for it: " + sneezes);
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = "wild_dogs_hunt", timeoutTicks = 2000, skyAccess = true)
    public static void wildDogsRunADeerDown(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, LATE);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        List<FallowDeerEntity> herd = new ArrayList<>();
        for (int x = 9; x <= 15; x += 3) {
            herd.add(helper.spawnWithNoFreeWill(Deer.ENTITY.get(), new BlockPos(x, 2, 4)));
        }
        List<AfricanWildDogEntity> pack = pack(helper, 3, true);
        for (int i = 0; i < 2000 && !pack.getFirst().hasMandate(); i++) {
            pack.getFirst().castVotes(pack.subList(1, 3));
        }
        helper.succeedWhen(() -> {
            helper.assertTrue(pack.stream().mapToInt(BigCatEntity::kills).sum() == 1, "they should have a deer: " + PlainsYard.doing(helper, pack.getFirst()));
            helper.assertTrue(pack.stream().allMatch(dog -> dog.meals() == 1), "and all have some of it");
            helper.assertTrue(herd.stream().filter(LivingEntity::isAlive).count() == 2, "one's enough");
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = "wild_dogs_pups", timeoutTicks = 400, skyAccess = true)
    public static void thePupsEatFirst(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, LATE);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        List<AfricanWildDogEntity> pack = pack(helper, 3, false);
        AfricanWildDogEntity hunter = pack.getFirst();
        AfricanWildDogEntity minder = pack.getLast();
        AfricanWildDogEntity pup = helper.spawnWithNoFreeWill(WildDogs.AFRICAN_WILD_DOG.get(), MIDDLE.offset(2, 0, 3));
        pup.setBaby(true);
        helper.assertTrue(!hunter.isMindingPups() && minder.isMindingPups() && !minder.wantsToHunt(), "the youngest stays home with the pup");
        Rabbit rabbit = helper.spawnWithNoFreeWill(EntityType.RABBIT, MIDDLE.offset(0, 0, 1));
        Vec3 spot = rabbit.position();
        helper.assertTrue(hunter.strike(rabbit) && !rabbit.isAlive(), "that's a rabbit");
        helper.assertTrue(spot.equals(pup.killSpot()), "the pup's called to it");
        helper.assertTrue(pack.stream().allMatch(dog -> dog.killSpot() == null && dog.isWaitingItsTurn()), "and the others stand back");
        pup.eatKill(level);
        helper.succeedWhen(() -> {
            helper.assertTrue(pack.stream().allMatch(dog -> spot.equals(dog.killSpot()) && !dog.isWaitingItsTurn()), "now it's their turn");
            hunter.eatKill(level);
            helper.assertTrue(!hunter.isHungry() && !minder.isHungry(), "what the hunter has, the one at home gets some of");
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = AFTERNOON, skyAccess = true)
    public static void wildDogsHaveTheirPupsAtABurrow(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        ServerLevel level = helper.getLevel();
        List<AfricanWildDogEntity> pack = pack(helper, 3, false);
        AfricanWildDogEntity mother = pack.getFirst();
        mother.setMale(false);
        mother.feed();
        pack.get(1).setMale(true);
        double chance = Config.BIG_CAT_CUB_CHANCE.get();
        Config.BIG_CAT_CUB_CHANCE.set(1.0);
        try {
            helper.assertTrue(mother.newDay(level) == 0 && mother.den() == null, "there's nowhere to have them");
            BlockPos burrow = MIDDLE.offset(6, 0, 6);
            helper.setBlock(burrow, Nocturnals.AARDVARK_BURROW.get());
            int pups = mother.newDay(level);
            helper.assertTrue(pups >= 1 && pups <= AfricanWildDogEntity.LITTER && mother.pups().size() == pups, "she has pups in the burrow: " + pups);
            helper.assertTrue(pack.stream().allMatch(dog -> helper.absolutePos(burrow).equals(dog.den())), "and that's where the whole pack lives now");
            helper.assertTrue(mother.newDay(level) == 0, "one litter at a time");
            helper.setBlock(burrow, Blocks.AIR);
        } finally {
            Config.BIG_CAT_CUB_CHANCE.set(chance);
        }
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- dholes

    @GameTest(template = YARD, batch = AFTERNOON, skyAccess = true)
    public static void itTakesFourDholesToFaceATiger(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        List<DholeEntity> pack = dholes(helper, 3, false);
        helper.assertTrue(!pack.getFirst().isBold(), "three of them wouldn't dare");
        DholeEntity fourth = helper.spawnWithNoFreeWill(WildDogs.DHOLE.get(), new BlockPos(3, 2, 15));
        helper.assertTrue(fourth.isBold(), "four would");

        LionEntity lion = helper.spawnWithNoFreeWill(BigCats.LION.get(), new BlockPos(20, 2, 5));
        lion.callToKill(lion.position());
        helper.assertTrue(lion.killSpot() != null && fourth.findVictim() == null, "but not to rob a lion");
        TigerEntity tiger = helper.spawnWithNoFreeWill(BigCats.TIGER.get(), new BlockPos(18, 2, 18));
        Vec3 spot = tiger.position();
        tiger.callToKill(spot);
        helper.assertTrue(fourth.findVictim() == tiger, "a tiger's another matter");
        fourth.steal(tiger);
        helper.assertTrue(tiger.isFleeing() && tiger.killSpot() == null, "off it goes");
        helper.assertTrue(fourth.stolen() == 1 && spot.equals(fourth.killSpot()) && pack.stream().allMatch(dhole -> spot.equals(dhole.killSpot())),
                "and they've all got its dinner");
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = "wild_dogs_dholes_rob", timeoutTicks = 1200, skyAccess = true)
    public static void dholesTakeATigersKill(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, LATE);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        List<DholeEntity> pack = dholes(helper, 4, true);
        TigerEntity tiger = helper.spawnWithNoFreeWill(BigCats.TIGER.get(), new BlockPos(19, 2, 12));
        tiger.callToKill(tiger.position());
        helper.succeedWhen(() -> {
            helper.assertTrue(pack.stream().mapToInt(DholeEntity::stolen).sum() == 1, "they should have seen the tiger off: " + PlainsYard.doing(helper, pack.getFirst()));
            helper.assertTrue(pack.stream().allMatch(dhole -> dhole.meals() == 1) && tiger.meals() == 0, "and had its dinner, all of them");
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = "wild_dogs_dhole_pool", timeoutTicks = 2400, skyAccess = true)
    public static void aDholeSpendsNoonInTheWater(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, NOON);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        ShoreYard.pool(helper, Blocks.GRASS_BLOCK, 8, 16, 1);
        DholeEntity dhole = helper.spawn(WildDogs.DHOLE.get(), new BlockPos(4, 2, 12));
        int[] lay = {0};
        helper.onEachTick(() -> {
            if (dhole.isAsleep() && dhole.isInWater()) {
                lay[0]++;
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(lay[0] >= 400 && dhole.isAsleep() && dhole.isInWater(), "it should be lying in the pool: " + PlainsYard.doing(helper, dhole));
            helper.assertTrue(!dhole.isEyeInFluid(FluidTags.WATER) && dhole.getAirSupply() == dhole.getMaxAirSupply() && PlainsYard.unhurt(dhole),
                    "with its head out of the water");
            ShoreYard.setTime(level, before);
            PlainsYard.cleanUp(helper);
        });
    }

    // ---- jackals

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true)
    public static void jackalsKeepToTheirMates(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        JackalEntity one = helper.spawnWithNoFreeWill(WildDogs.JACKAL.get(), MIDDLE);
        JackalEntity two = helper.spawnWithNoFreeWill(WildDogs.JACKAL.get(), MIDDLE.offset(2, 0, 0));
        JackalEntity three = helper.spawnWithNoFreeWill(WildDogs.JACKAL.get(), MIDDLE.offset(8, 0, 0));
        helper.assertTrue(one.findMate() && one.mate() == two && two.mate() == one, "they're a pair");
        helper.assertTrue(!three.findMate() && !three.hasMate(), "which leaves one over");
        helper.assertTrue(one.packmates().equals(List.of(two)), "it hunts with its mate and nobody else");
        helper.assertTrue(one.hunts() && two.hunts() && three.hunts(), "they're all hungry");
        one.eatScraps();
        helper.assertTrue(!one.hunts() && !two.hunts() && three.hunts(), "scraps for one are scraps for both");
        two.hurt(helper.getLevel().damageSources().genericKill(), 1000.0F);
        helper.assertTrue(!one.hasMate(), "it's on its own again");
        helper.assertTrue(three.findMate() && three.mate() == one, "but not for long");
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = "wild_dogs_jackal_scraps", timeoutTicks = 800, skyAccess = true)
    public static void aJackalClearsUpWhatsLyingAbout(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, MIDNIGHT);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        JackalEntity jackal = helper.spawn(WildDogs.JACKAL.get(), new BlockPos(6, 2, 12));
        helper.spawnItem(Items.ROTTEN_FLESH, new Vec3(16.5, 2.0, 12.5)).setItem(new ItemStack(Items.ROTTEN_FLESH, 2));
        helper.succeedWhen(() -> {
            helper.assertTrue(jackal.scraps() == 1, "it should have found the rotten flesh: " + PlainsYard.doing(helper, jackal));
            helper.assertTrue(PlainsYard.lying(helper, Items.ROTTEN_FLESH) == 1, "one's enough");
            helper.assertTrue(!jackal.hunts(), "and it won't trouble the hens tonight");
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = "wild_dogs_jackal_waits", timeoutTicks = 1200, skyAccess = true)
    public static void aJackalWaitsForTheLionToFinish(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, MIDNIGHT);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        LionEntity lion = helper.spawnWithNoFreeWill(BigCats.LION.get(), new BlockPos(18, 2, 12));
        Vec3 spot = lion.position();
        lion.callToKill(spot);
        JackalEntity jackal = helper.spawn(WildDogs.JACKAL.get(), new BlockPos(4, 2, 12));
        double[] nearest = {100.0};
        helper.onEachTick(() -> {
            if (lion.killSpot() != null) {
                nearest[0] = Math.min(nearest[0], Math.sqrt(jackal.position().distanceToSqr(spot)));
            }
        });
        helper.runAfterDelay(200, () -> {
            helper.assertTrue(nearest[0] > 6.0 && nearest[0] < 10.0 && jackal.scraps() == 0, "it hangs about, not too near: " + nearest[0] + ", " + PlainsYard.doing(helper, jackal));
            lion.eatKill(level);
            Vec3 away = helper.absoluteVec(new Vec3(22.0, 2.0, 22.0));
            lion.setPos(away.x, away.y, away.z);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(jackal.scraps() == 1, "it should have had what's left: " + PlainsYard.doing(helper, jackal));
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    // ---- maned wolves

    @GameTest(template = YARD, batch = "wild_dogs_maned_wolf_mouse", timeoutTicks = 1600, skyAccess = true)
    public static void aManedWolfSpringsOnAMouse(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, MIDNIGHT);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        ManedWolfEntity wolf = helper.spawn(WildDogs.MANED_WOLF.get(), new BlockPos(5, 2, 12));
        Chicken hen = helper.spawnWithNoFreeWill(EntityType.CHICKEN, new BlockPos(10, 2, 9));
        MouseEntity mouse = helper.spawnWithNoFreeWill(Mice.ENTITY.get(), new BlockPos(16, 2, 12));
        helper.assertTrue(wolf.isPrey(mouse) && !wolf.isPrey(hen), "it's after mice, and not after hens");
        boolean[] sprang = {false};
        helper.onEachTick(() -> sprang[0] |= wolf.isPouncing());
        helper.succeedWhen(() -> {
            helper.assertTrue(wolf.kills() == 1 && !mouse.isAlive(), "it should have the mouse: " + PlainsYard.doing(helper, wolf));
            helper.assertTrue(sprang[0], "it steals up on a mouse and springs, it doesn't run it down");
            helper.assertTrue(PlainsYard.unhurt(hen), "it went straight past the hen");
            helper.assertTrue(wolf.killsLeft() == Predators.killsPerNight(), "one mouse is no dinner");
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = "wild_dogs_maned_wolf_table", timeoutTicks = 1200, skyAccess = true)
    public static void aManedWolfComesToTheFruitTable(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, MIDNIGHT);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        helper.setBlock(MIDDLE, Jungles.FRUIT_TABLE.get());
        BlockPos table = helper.absolutePos(MIDDLE);
        if (level.getBlockEntity(table) instanceof FruitTableBlockEntity laid) {
            laid.add(new ItemStack(Items.APPLE));
        }
        ManedWolfEntity wolf = helper.spawn(WildDogs.MANED_WOLF.get(), new BlockPos(3, 2, 12));
        helper.assertTrue(!wolf.isRegular() && !WildDogs.manedWolfWatches(level, table), "it's never been here before");
        helper.succeedWhen(() -> {
            helper.assertTrue(wolf.fruitTonight() == 1, "it should have eaten the apple: " + PlainsYard.doing(helper, wolf));
            helper.assertTrue(wolf.isRegular() && WildDogs.manedWolfWatches(level, table), "and now no mouse will move in here at night");
            helper.setBlock(MIDDLE, Blocks.AIR);
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = "wild_dogs_maned_wolf_bristles", timeoutTicks = 800, skyAccess = true)
    public static void aManedWolfPutsItsManeUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, MIDNIGHT);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        ServerPlayer person = WetlandBirdTests.present(helper, 20.5, 12.5);
        ManedWolfEntity wolf = helper.spawn(WildDogs.MANED_WOLF.get(), new BlockPos(12, 2, 12));
        helper.succeedWhen(() -> {
            helper.assertTrue(wolf.isBristling() && wolf.roars() >= 1, "somebody's there: " + PlainsYard.doing(helper, wolf));
            helper.assertTrue(wolf.getTarget() == null, "but it means no harm");
            WetlandBirdTests.gone(level, person);
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = NIGHT, skyAccess = true)
    public static void aManedWolfSowsWolfApples(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        ServerLevel level = helper.getLevel();
        ManedWolfEntity wolf = helper.spawnWithNoFreeWill(WildDogs.MANED_WOLF.get(), MIDDLE);
        BlockPos pos = helper.absolutePos(MIDDLE);
        helper.setBlock(MIDDLE.below(), Blocks.STONE);
        helper.assertTrue(!wolf.sow(level), "nothing grows on stone");
        helper.setBlock(MIDDLE.below(), Blocks.GRASS_BLOCK);
        helper.assertTrue(wolf.sow(level) && wolf.sown() == 1 && level.getBlockState(pos).is(WildDogs.WOLF_APPLE_BUSH.get()), "there's a seedling where it was");

        BlockState ripe = WildDogs.WOLF_APPLE_BUSH.get().defaultBlockState().setValue(JuniperBushBlock.AGE, JuniperBushBlock.MAX_AGE);
        level.setBlockAndUpdate(pos, ripe);
        List<ItemStack> picked = new ArrayList<>();
        JuniperBushBlock.pick(level, pos, ripe, null, picked::add);
        helper.assertTrue(!picked.isEmpty() && picked.stream().allMatch(stack -> stack.is(WildDogs.WOLF_APPLE.get()) && stack.is(WildDogs.MANED_WOLF_FRUIT)),
                "Wolf Apples grow on it: " + picked);
        helper.assertTrue(!JuniperBushBlock.isRipe(level.getBlockState(pos)) && level.getBlockState(pos).getBlock() instanceof WolfAppleBushBlock, "and will again");

        for (int x = 1; x < ManedWolfEntity.BUSHES_FULL; x++) {
            helper.setBlock(MIDDLE.offset(x, 0, 2), WildDogs.WOLF_APPLE_BUSH.get());
        }
        helper.setBlock(MIDDLE, Blocks.AIR);
        helper.assertTrue(wolf.sow(level), "there's room for one more");
        helper.setBlock(MIDDLE.offset(-1, 0, 2), WildDogs.WOLF_APPLE_BUSH.get());
        helper.setBlock(MIDDLE, Blocks.AIR);
        helper.assertTrue(!wolf.sow(level), "that's plenty of them");
        PlainsYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- the wild

    @GameTest(template = YARD, batch = NIGHT)
    public static void eachLivesWhereItShould(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        lives(helper, WildDogs.AFRICAN_WILD_DOG.get(), Biomes.SAVANNA, Biomes.JUNGLE);
        lives(helper, WildDogs.DHOLE.get(), Biomes.JUNGLE, Biomes.SAVANNA);
        lives(helper, WildDogs.JACKAL.get(), Biomes.DESERT, Biomes.JUNGLE);
        lives(helper, WildDogs.MANED_WOLF.get(), Biomes.WINDSWEPT_SAVANNA, Biomes.PLAINS);
        helper.assertTrue(biomes.getHolderOrThrow(Biomes.DESERT).is(WildDogs.GOLDEN_JACKAL_COUNTRY) && !biomes.getHolderOrThrow(Biomes.SAVANNA).is(WildDogs.GOLDEN_JACKAL_COUNTRY),
                "the desert's jackals are the golden ones");
        var bushes = ReikosFarming.id("wild_wolf_apples");
        helper.assertTrue(biomes.getOrThrow(Biomes.SAVANNA).getGenerationSettings().features().stream()
                .anyMatch(step -> step.stream().anyMatch(feature -> feature.is(bushes))), "and Wolf Apples grow there");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = NIGHT)
    public static void everyCoatHasItsPicture(GameTestHelper helper) {
        pictures(helper, WildDogs.AFRICAN_WILD_DOG.get(), AfricanWildDogEntity.COATS);
        pictures(helper, WildDogs.DHOLE.get(), DholeEntity.COATS);
        pictures(helper, WildDogs.JACKAL.get(), JackalEntity.COATS);
        pictures(helper, WildDogs.MANED_WOLF.get(), ManedWolfEntity.COATS);
        helper.succeed();
    }

    // ---- helpers

    private static void lives(GameTestHelper helper, EntityType<?> type, ResourceKey<Biome> here, ResourceKey<Biome> notHere) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        helper.assertTrue(spawns(biomes.getOrThrow(here), type), type.toShortString() + " should live in the " + here.location().getPath());
        helper.assertTrue(!spawns(biomes.getOrThrow(notHere), type), type.toShortString() + " shouldn't live in the " + notHere.location().getPath());
    }

    private static boolean spawns(Biome biome, EntityType<?> type) {
        return biome.getMobSettings().getMobs(MobCategory.CREATURE).unwrap().stream().anyMatch(spawner -> spawner.type == type);
    }

    private static void pictures(GameTestHelper helper, EntityType<?> type, List<String> coats) {
        for (String coat : coats) {
            for (String asleep : List.of("", "_asleep")) {
                String texture = "/assets/" + ReikosFarming.MOD_ID + "/textures/entity/" + type.toShortString() + "/" + coat + asleep + ".png";
                helper.assertTrue(ReikosFarming.class.getResource(texture) != null, "there's no " + texture);
            }
        }
    }

    /** That many hungry African wild dogs in a row near the south side of the yard, oldest first. */
    private static List<AfricanWildDogEntity> pack(GameTestHelper helper, int many, boolean freeWill) {
        List<AfricanWildDogEntity> pack = new ArrayList<>();
        for (int i = 0; i < many; i++) {
            BlockPos pos = new BlockPos(8 + 2 * i, 2, 17);
            pack.add(freeWill ? helper.spawn(WildDogs.AFRICAN_WILD_DOG.get(), pos) : helper.spawnWithNoFreeWill(WildDogs.AFRICAN_WILD_DOG.get(), pos));
        }
        return pack;
    }

    private static List<DholeEntity> dholes(GameTestHelper helper, int many, boolean freeWill) {
        List<DholeEntity> pack = new ArrayList<>();
        for (int i = 0; i < many; i++) {
            BlockPos pos = new BlockPos(4, 2, 8 + 2 * i);
            pack.add(freeWill ? helper.spawn(WildDogs.DHOLE.get(), pos) : helper.spawnWithNoFreeWill(WildDogs.DHOLE.get(), pos));
        }
        return pack;
    }
}
