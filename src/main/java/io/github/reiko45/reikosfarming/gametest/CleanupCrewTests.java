package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ShoreYard.YARD;
import static io.github.reiko45.reikosfarming.gametest.ShowyBirdTests.doing;
import static io.github.reiko45.reikosfarming.gametest.ShowyBirdTests.lying;
import static io.github.reiko45.reikosfarming.gametest.ShowyBirdTests.says;
import static io.github.reiko45.reikosfarming.gametest.ShowyBirdTests.spawnHere;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.cleanup.CarrionSlabBlock;
import io.github.reiko45.reikosfarming.cleanup.CaughtBeetleItem;
import io.github.reiko45.reikosfarming.cleanup.CleanupCrew;
import io.github.reiko45.reikosfarming.cleanup.DungBeetleEntity;
import io.github.reiko45.reikosfarming.cleanup.SecretaryBirdEntity;
import io.github.reiko45.reikosfarming.cleanup.ThornNestBlock;
import io.github.reiko45.reikosfarming.cleanup.VultureEntity;
import io.github.reiko45.reikosfarming.desert.DesertAnimals;
import io.github.reiko45.reikosfarming.insect.BugNetItem;
import io.github.reiko45.reikosfarming.insect.GardenInsect;
import io.github.reiko45.reikosfarming.insect.GardenInsects;
import io.github.reiko45.reikosfarming.reptile.Reptiles;
import io.github.reiko45.reikosfarming.soil.Soils;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the cleanup crew: vultures that come to a Carrion Slab, clear up what's rotting, circle over the dead and the ailing, keep
 * sickness down and throw up on whoever hits them; secretary birds that stamp on rattlesnakes and drop a quill of a morning; and dung
 * beetles that turn up by the cows, roll their ball to poor farmland and make it rich.
 *
 * <p>They run in the 25 by 25 dog yard under the open sky. Each test that waits for an animal to do something is a batch of its own.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CleanupCrewTests {
    private static final String AT_ONCE = "cleanup_crew";
    private static long timeBefore;

    private CleanupCrewTests() {
    }

    @BeforeBatch(batch = AT_ONCE)
    public static void byDay(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
    }

    @AfterBatch(batch = AT_ONCE)
    public static void afterTheDay(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    // ---- Vultures

    @GameTest(template = YARD, batch = "cleanup_crew_slab", timeoutTicks = 400, skyAccess = true)
    public static void vulturesComeToASlabWithMeatOnIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.STONE);
        BlockPos slab = helper.absolutePos(new BlockPos(12, 2, 12));
        level.setBlockAndUpdate(slab, CleanupCrew.CARRION_SLAB.get().defaultBlockState());
        says(helper, slab, "carrion_slab.bare");
        helper.assertTrue(CleanupCrew.vulturesArrive(level, slab, RandomSource.create(1L)).isEmpty(), "no vulture comes for a bare stone");
        Player player = ShowyBirdTests.playerAt(helper, 12.5, 9.5);
        helper.assertTrue(ShowyBirdTests.use(level, slab, player, new ItemStack(Items.ROTTEN_FLESH, 6)) == 5, "a piece of rotten flesh goes on it");
        ShowyBirdTests.use(level, slab, player, new ItemStack(Items.BREAD));
        helper.assertTrue(CarrionSlabBlock.meatOn(level.getBlockState(slab)) == 1 && level.getBlockState(slab).getAnalogOutputSignal(level, slab) == 1, "but no bread");
        level.setBlockAndUpdate(slab.above(3), Blocks.STONE.defaultBlockState());
        helper.startSequence()
                .thenWaitUntil(() -> says(helper, slab, "carrion_slab.covered")) // it takes the light a moment
                .thenExecute(() -> level.setBlockAndUpdate(slab.above(3), Blocks.AIR.defaultBlockState()))
                .thenWaitUntil(() -> says(helper, slab, "carrion_slab.waiting"))
                .thenExecute(() -> {
                    List<VultureEntity> birds = CleanupCrew.vulturesArrive(level, slab, RandomSource.create(1L));
                    helper.assertTrue(birds.size() == CarrionSlabBlock.PARTY && birds.stream().allMatch(bird -> bird.isFlying() && slab.equals(bird.getHome())), "down they come: " + birds);
                    says(helper, slab, "carrion_slab.lived_in");
                    birds.forEach(VultureEntity::discard);
                    level.setBlockAndUpdate(slab, Blocks.AIR.defaultBlockState());
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "cleanup_crew_carrion", timeoutTicks = 2500, skyAccess = true)
    public static void aVultureClearsUpWhatIsRottingAndEatsOffItsSlab(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        double bones = Config.VULTURE_BONE_CHANCE.get();
        Config.VULTURE_BONE_CHANCE.set(1.0);
        ShoreYard.land(helper, Blocks.STONE);
        BlockPos slab = new BlockPos(6, 2, 6);
        helper.setBlock(slab, CleanupCrew.CARRION_SLAB.get().defaultBlockState().setValue(CarrionSlabBlock.MEAT, 1));
        ItemEntity flesh = drop(helper, new ItemStack(Items.ROTTEN_FLESH), 16.5, 16.5);
        ItemEntity fresh = drop(helper, new ItemStack(Items.BEEF), 18.5, 6.5);
        VultureEntity vulture = spawnHere(helper, CleanupCrew.VULTURE.get(), new BlockPos(12, 2, 12));
        vulture.setHome(helper.absolutePos(slab));
        vulture.fed();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(!flesh.isAlive() && vulture.meals() == 1, "it picks up the rotten flesh: " + doing(helper, vulture)))
                .thenExecute(() -> {
                    helper.assertTrue(lying(helper, Items.BONE_MEAL) == 1, "and leaves the bones, ground small");
                    helper.assertTrue(fresh.isAlive() && !VultureEntity.isCarrion(fresh), "beef that has just been dropped isn't carrion");
                    helper.assertTrue(CarrionSlabBlock.meatOn(helper.getBlockState(slab)) == 1, "and it isn't greedy");
                    fresh.discard();
                    CompoundTag starving = new CompoundTag();
                    vulture.saveWithoutId(starving);
                    starving.remove("LastMeal");
                    vulture.load(starving);
                    helper.assertTrue(vulture.isHungry(), "till it's hungry again");
                })
                .thenWaitUntil(() -> helper.assertTrue(CarrionSlabBlock.meatOn(helper.getBlockState(slab)) == 0 && vulture.meals() == 2, "it goes for what's on its slab: " + doing(helper, vulture)))
                .thenExecute(() -> {
                    Config.VULTURE_BONE_CHANCE.set(bones);
                    helper.setBlock(slab, Blocks.AIR);
                    ShoreYard.setTime(level, before);
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "cleanup_crew_circling", timeoutTicks = 2500, skyAccess = true)
    public static void vulturesCircleOverTheDeadTillTheirThingsAreGone(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        ShoreYard.land(helper, Blocks.STONE);
        BlockPos spot = helper.absolutePos(new BlockPos(16, 2, 16));
        VultureEntity vulture = spawnHere(helper, CleanupCrew.VULTURE.get(), new BlockPos(8, 2, 8));
        vulture.fed();
        ItemEntity sword = drop(helper, new ItemStack(Items.IRON_SWORD), 16.5, 16.5);
        CleanupCrew.someoneDied(level, spot);
        helper.assertTrue(spot.equals(CleanupCrew.whatsWrong(level, vulture.blockPosition())), "someone has died there");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(spot.equals(vulture.circlingOver()) && vulture.isFlying() && vulture.getY() > spot.getY() + 7.0,
                        "it circles high up over them: " + doing(helper, vulture)))
                .thenExecute(sword::discard)
                .thenWaitUntil(() -> helper.assertTrue(vulture.circlingOver() == null && CleanupCrew.whatsWrong(level, spot) == null, "till they've been back for their things: " + doing(helper, vulture)))
                .thenExecute(() -> {
                    ShoreYard.setTime(level, before);
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void withAVultureAboutAnimalsFallSickLessAndItSeesWhichAreAiling(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(12, 2, 12));
        double factor = Config.VULTURE_SICKNESS_FACTOR.get();
        int radius = Config.VULTURE_WATCH_RADIUS.get();
        try {
            Config.VULTURE_SICKNESS_FACTOR.set(0.5);
            Config.VULTURE_WATCH_RADIUS.set(8);
            helper.assertTrue(CleanupCrew.sicknessFactor(cow) == 1.0, "with no vulture she takes her chances");
            VultureEntity vulture = helper.spawnWithNoFreeWill(CleanupCrew.VULTURE.get(), new BlockPos(8, 2, 12));
            helper.assertTrue(CleanupCrew.sicknessFactor(cow) == 0.5, "with one about they're halved");
            helper.assertTrue(!CleanupCrew.isAiling(cow) && CleanupCrew.whatsWrong(level, vulture.blockPosition()) == null, "she's the picture of health");
            AnimalCare.setSick(cow, true);
            helper.assertTrue(CleanupCrew.isAiling(cow) && cow.blockPosition().equals(CleanupCrew.whatsWrong(level, vulture.blockPosition())), "when she's sick it sees that at once");
            Config.VULTURE_WATCH_RADIUS.set(0);
            helper.assertTrue(CleanupCrew.whatsWrong(level, vulture.blockPosition()) == null, "unless that's switched off");
        } finally {
            Config.VULTURE_SICKNESS_FACTOR.set(factor);
            Config.VULTURE_WATCH_RADIUS.set(radius);
        }
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void hittingAVultureIsAMistake(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.STONE);
        VultureEntity vulture = helper.spawnWithNoFreeWill(CleanupCrew.VULTURE.get(), new BlockPos(12, 2, 12));
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(14, 2, 12));
        vulture.hurt(level.damageSources().mobAttack(husk), 1.0F);
        helper.assertTrue(husk.hasEffect(MobEffects.CONFUSION) && husk.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "it throws up on whoever hits it");
        husk.removeAllEffects();
        vulture.invulnerableTime = 0;
        vulture.hurt(level.damageSources().mobAttack(husk), 1.0F);
        helper.assertFalse(husk.hasEffect(MobEffects.CONFUSION), "and then there's nothing left to throw up for a while");
        helper.assertFalse(vulture.addEffect(new MobEffectInstance(MobEffects.HUNGER, 200)), "bad meat never made one ill");
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- Secretary birds

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aThornNestUpHighBringsAPairOfSecretaryBirds(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        BlockPos low = helper.absolutePos(new BlockPos(5, 2, 12));
        level.setBlockAndUpdate(low, CleanupCrew.THORN_NEST.get().defaultBlockState());
        says(helper, low, "thorn_nest.too_low");
        for (int y = 2; y < 6; y++) {
            helper.setBlock(new BlockPos(12, y, 12), Blocks.ACACIA_LOG);
        }
        BlockPos nest = helper.absolutePos(new BlockPos(12, 6, 12));
        level.setBlockAndUpdate(nest, CleanupCrew.THORN_NEST.get().defaultBlockState());
        says(helper, nest, "thorn_nest.empty");
        List<SecretaryBirdEntity> pair = CleanupCrew.secretaryBirdsArrive(level, nest, RandomSource.create(5L));
        helper.assertTrue(pair.size() == ThornNestBlock.PAIR && ThornNestBlock.bed(nest).distanceTo(pair.getFirst().getLanding()) < 0.1, "a pair flies in to it: " + pair);
        says(helper, nest, "thorn_nest.lived_in");
        // From up there one sees a rattlesnake at the far end of the yard, and leaves the farmer's friends alone.
        SecretaryBirdEntity bird = pair.getFirst();
        LivingEntity friend = helper.spawnWithNoFreeWill(Reptiles.GARDEN_SNAKE.get(), new BlockPos(14, 2, 14));
        helper.assertTrue(bird.findPrey() == null, "a garden snake is let be");
        LivingEntity foe = helper.spawnWithNoFreeWill(DesertAnimals.RATTLESNAKE.get(), new BlockPos(21, 2, 21));
        helper.assertTrue(bird.findPrey() == foe && friend.isAlive(), "a rattlesnake isn't");
        for (int y = 6; y >= 2; y--) {
            helper.setBlock(new BlockPos(12, y, 12), Blocks.AIR);
        }
        level.setBlockAndUpdate(low, Blocks.AIR.defaultBlockState());
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = "cleanup_crew_snakes", timeoutTicks = 1500, skyAccess = true)
    public static void aSecretaryBirdStampsOnARattlesnake(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        SecretaryBirdEntity bird = spawnHere(helper, CleanupCrew.SECRETARY_BIRD.get(), new BlockPos(7, 2, 12));
        LivingEntity snake = helper.spawn(DesertAnimals.RATTLESNAKE.get(), new BlockPos(15, 2, 12));
        helper.assertFalse(bird.addEffect(new MobEffectInstance(MobEffects.POISON, 200)), "venom does nothing to it");
        helper.succeedWhen(() -> {
            helper.assertTrue(!snake.isAlive() && bird.kills() == 1, "it runs the snake down and kicks it to death: " + doing(helper, bird));
            helper.assertTrue(lying(helper, Reptiles.SNAKESKIN_ITEM.get()) >= 1, "which leaves its skin");
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = "cleanup_crew_quill", timeoutTicks = 1200, skyAccess = true)
    public static void aSecretaryBirdDropsAQuillOfAMorning(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        double chance = Config.SECRETARY_QUILL_CHANCE.get();
        Config.SECRETARY_QUILL_CHANCE.set(1.0);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        helper.spawnWithNoFreeWill(CleanupCrew.SECRETARY_BIRD.get(), new BlockPos(12, 2, 12));
        helper.startSequence()
                .thenIdle(210)
                .thenExecute(() -> {
                    helper.assertTrue(lying(helper, CleanupCrew.SECRETARY_QUILL.get()) == 0, "not the day it comes");
                    ShoreYard.setTime(level, ShoreYard.NOON + 24000L);
                })
                .thenWaitUntil(() -> helper.assertTrue(lying(helper, CleanupCrew.SECRETARY_QUILL.get()) == 1, "but the next morning there's a quill"))
                .thenIdle(210)
                .thenExecute(() -> {
                    helper.assertTrue(lying(helper, CleanupCrew.SECRETARY_QUILL.get()) == 1, "just the one: " + lying(helper, CleanupCrew.SECRETARY_QUILL.get()));
                    Config.SECRETARY_QUILL_CHANCE.set(chance);
                    ShoreYard.setTime(level, before);
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    // ---- Dung beetles

    @GameTest(template = YARD, batch = "cleanup_crew_dung", timeoutTicks = 3000, skyAccess = true)
    public static void aDungBeetleRollsItsBallToPoorSoilAndBuriesIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        BlockPos field = new BlockPos(16, 1, 12);
        helper.setBlock(field, Blocks.FARMLAND);
        BlockPos soil = helper.absolutePos(field);
        Soils.set(level, soil, Soils.get(level, soil).withRich(0));
        helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(9, 2, 12));
        DungBeetleEntity beetle = helper.spawn(CleanupCrew.DUNG_BEETLE.get(), new BlockPos(11, 2, 14));
        int[] biggest = {0};
        boolean[] dug = {false};
        helper.onEachTick(() -> {
            biggest[0] = Math.max(biggest[0], beetle.getBall());
            dug[0] |= beetle.isDigging();
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(beetle.buried() == 1, "it rolls its ball to the field and buries it: ball " + beetle.getBall() + (beetle.isDigging() ? ", digging" : "") + ", at "
                    + helper.relativeVec(beetle.position()));
            helper.assertTrue(biggest[0] == DungBeetleEntity.BALL && dug[0], "a great big one");
            helper.assertTrue(Soils.get(level, soil).rich() == CleanupCrew.dungBeetleHarvests(), "and the soil is rich: " + Soils.get(level, soil).rich());
            helper.setBlock(field, Blocks.GRASS_BLOCK);
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void dungBeetlesTurnUpByTheCowsAndGoIntoABugNet(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        BlockPos middle = helper.absolutePos(new BlockPos(12, 2, 12));
        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "beetle-catcher"));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GardenInsects.BUG_NET.get()));
        int limit = Config.DUNG_BEETLE_LIMIT.get();
        try {
            Config.DUNG_BEETLE_LIMIT.set(64);
            helper.assertTrue(CleanupCrew.beetleTurnsUp(level, middle, RandomSource.create(1L)) == null, "no cows, no dung, no beetles");
            Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(12, 2, 12));
            cow.setOnGround(true);
            Config.DUNG_BEETLE_LIMIT.set(0);
            helper.assertTrue(CleanupCrew.beetleTurnsUp(level, middle, RandomSource.create(1L)) == null, "nor where there are enough of them");
            Config.DUNG_BEETLE_LIMIT.set(64);
            DungBeetleEntity beetle = CleanupCrew.beetleTurnsUp(level, middle, RandomSource.create(1L));
            helper.assertTrue(beetle != null && beetle.distanceToSqr(cow) < 36.0, "but where cows graze, one turns up: " + beetle);
            beetle.discard();
        } finally {
            Config.DUNG_BEETLE_LIMIT.set(limit);
        }
        for (String kind : DungBeetleEntity.KINDS) {
            DungBeetleEntity beetle = helper.spawnWithNoFreeWill(CleanupCrew.DUNG_BEETLE.get(), new BlockPos(8, 2, 8));
            beetle.setKind(kind);
            beetle.setBall(3);
            CompoundTag saved = new CompoundTag();
            beetle.saveWithoutId(saved);
            DungBeetleEntity same = CleanupCrew.DUNG_BEETLE.get().create(level);
            same.load(saved);
            helper.assertTrue(same.getKind().equals(kind) && same.getBall() == 3, "it keeps its colour and its ball: " + same.getKind() + ", " + same.getBall());
            BugNetItem.catchInsect(player, beetle, InteractionHand.MAIN_HAND);
            helper.assertTrue(beetle.isRemoved() && player.getInventory().countItem(CleanupCrew.caught(kind)) == 1, "into the net it goes: " + kind);
            GardenInsect free = ((CaughtBeetleItem) CleanupCrew.caught(kind)).release(level, helper.absoluteVec(new Vec3(9.5, 2.0, 9.5)), middle, player);
            helper.assertTrue(free instanceof DungBeetleEntity out && out.getKind().equals(kind), "and out again the same: " + free);
        }
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- All of them

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void theCleanupCrewIsWaryAndKeepsItsKind(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        ShowyBirdTests.keepTheirKind(helper, ShowyBirdTests.playerAt(helper, 6.5, 6.5), List.of(CleanupCrew.VULTURE.get(), CleanupCrew.SECRETARY_BIRD.get()));
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- helpers

    /** {@code stack} lying in the yard, and staying where it's put. */
    private static ItemEntity drop(GameTestHelper helper, ItemStack stack, double x, double z) {
        Vec3 at = helper.absoluteVec(new Vec3(x, 2.0, z));
        ItemEntity item = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, stack, 0.0, 0.0, 0.0);
        item.setPickUpDelay(32767);
        helper.getLevel().addFreshEntity(item);
        return item;
    }
}
