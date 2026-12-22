package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ShoreYard.YARD;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.pond.FishFeederBlock;
import io.github.reiko45.reikosfarming.pond.FishPonds;
import io.github.reiko45.reikosfarming.seal.SealEntity;
import io.github.reiko45.reikosfarming.seal.SealRaftBlock;
import io.github.reiko45.reikosfarming.seal.Seals;
import io.github.reiko45.reikosfarming.shore.Shores;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for seals and the Seal Raft: a hungry seal chasing down a wild fish (and never one in a Fish Feeder's pond), one that's swum
 * enough hauling out onto a raft to bask, a fed one clapping and bringing something up off the bottom, one making for the water when a
 * wolf comes, one out of breath under the ice scraping a hole in it, a wild one coming to a raft, and kinds and saving.
 *
 * <p>They run on the 25 by 25 dog yard laid with stone, with a 13 by 13 pool two blocks deep in the middle. Every fed seal brings a
 * gift, so nothing hangs on a coin toss.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SealTests {
    private static final String DAY = "seals";
    private static final int POOL_FROM = 6;
    private static final int POOL_TO = 18;
    /** Afloat in the middle of the pool. */
    private static final BlockPos RAFT = new BlockPos(12, 2, 12);
    private static long timeBefore;
    private static double giftBefore;

    private SealTests() {
    }

    @BeforeBatch(batch = DAY)
    public static void byDay(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, ShoreYard.NOON);
        giftBefore = Config.SEAL_GIFT_CHANCE.get();
        Config.SEAL_GIFT_CHANCE.set(1.0);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
        Config.SEAL_GIFT_CHANCE.set(giftBefore);
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 600)
    public static void aHungrySealChasesDownAWildFishAndEatsIt(GameTestHelper helper) {
        pool(helper);
        SealEntity seal = seal(helper, new BlockPos(8, 1, 12));
        Entity cod = helper.spawnWithNoFreeWill(EntityType.COD, new BlockPos(15, 0, 12));
        helper.assertTrue(seal.isHungry(), "a new seal is hungry");
        helper.succeedWhen(() -> {
            helper.assertFalse(cod.isAlive(), "the seal catches the cod: " + doing(helper, seal));
            helper.assertTrue(seal.caught() == 1 && seal.eaten() == 1, "and eats it: " + doing(helper, seal));
            helper.assertFalse(seal.isHungry(), "and it's fed");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY)
    public static void sealsAndPenguinsLeaveAFishPondAlone(GameTestHelper helper) {
        pool(helper);
        BlockPos feeder = new BlockPos(12, 1, 6);
        Entity cod = helper.spawnWithNoFreeWill(EntityType.COD, new BlockPos(12, 1, 8));
        Entity ashore = helper.spawnWithNoFreeWill(EntityType.COD, new BlockPos(3, 2, 3));
        helper.startSequence()
                .thenIdle(1) // so the fish know whether they're in the water
                .thenExecute(() -> {
                    helper.assertTrue(Shores.isWildFish(cod), "a wild cod is fair game");
                    helper.assertFalse(Shores.isWildFish(ashore), "but not one out of the water");
                    helper.setBlock(feeder, FishPonds.FISH_FEEDER.get().defaultBlockState().setValue(FishFeederBlock.WATERLOGGED, true));
                })
                .thenIdle(1) // Fish Feeders are found as points of interest, which count a tick after they're set down.
                .thenExecute(() -> {
                    helper.assertFalse(Shores.isWildFish(cod), "a Fish Feeder's pond fish are left alone");
                    helper.setBlock(feeder, Blocks.WATER);
                    cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 2400)
    public static void aSealThatHasSwumEnoughBasksOnARaftAndKeepsIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        pool(helper);
        helper.setBlock(RAFT, Seals.RAFT.get());
        BlockPos raft = helper.absolutePos(RAFT);
        SealEntity seal = seal(helper, new BlockPos(8, 1, 8));
        seal.fed();
        helper.succeedWhen(() -> {
            helper.assertTrue(seal.haulOuts() == 1, "the seal hauls out: " + doing(helper, seal));
            helper.assertTrue(seal.getAction() == SealEntity.Action.BASKING, "and basks: " + doing(helper, seal));
            helper.assertTrue(seal.position().distanceTo(SealRaftBlock.top(raft)) < 1.0, "on the raft: " + doing(helper, seal));
            helper.assertTrue(raft.equals(seal.getHome()) && Seals.owner(level, raft) == seal, "which is its own from now on");
            ShoreYard.assertSays(helper, SealRaftBlock.status(level, raft), "block.reikosfarming.seal_raft.taken", "the raft says so");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 1500)
    public static void aSealGivenAFishClapsAndBringsSomethingUpFromTheBottom(GameTestHelper helper) {
        pool(helper);
        SealEntity seal = seal(helper, new BlockPos(4, 2, 12));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(new Vec3(3.5, 2.0, 12.5)));
        ItemStack cod = new ItemStack(Items.COD, 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, cod);
        helper.assertTrue(seal.mobInteract(player, InteractionHand.MAIN_HAND).consumesAction(), "the seal takes the fish");
        helper.assertTrue(cod.getCount() == 1 && !seal.isHungry(), "and eats it");
        helper.assertTrue(player.getUUID().equals(seal.getGiftFor()), "it means to bring something back");
        helper.assertFalse(seal.isGiftReady(), "and that's the last gift for a while");
        boolean[] seen = {false, false};
        helper.onEachTick(() -> {
            seen[0] |= seal.getAction() == SealEntity.Action.CLAPPING;
            seen[1] |= seal.getAction() == SealEntity.Action.DIVING && seal.isInWater();
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(seal.gifts() == 1, "it brings something up: " + doing(helper, seal));
            helper.assertTrue(seen[0] && seen[1], "after clapping, and diving for it");
            helper.assertTrue(seal.getGiftFor() == null && seal.getCarried().isEmpty(), "it has given it away");
            helper.assertFalse(helper.getLevel().getEntitiesOfClass(ItemEntity.class, seal.getBoundingBox().inflate(6.0)).isEmpty(), "and here it is");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 600)
    public static void aSealMakesForTheWaterWhenAWolfComes(GameTestHelper helper) {
        pool(helper);
        SealEntity seal = seal(helper, new BlockPos(3, 2, 12));
        seal.fed();
        seal.bask(2000);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(seal.getAction() == SealEntity.Action.BASKING, "the seal basks: " + doing(helper, seal)))
                .thenExecute(() -> helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(1, 2, 9)))
                .thenWaitUntil(() -> {
                    helper.assertTrue(seal.isInWater(), "with a wolf by it, it's off into the water: " + doing(helper, seal));
                    helper.assertTrue(seal.getAction() != SealEntity.Action.BASKING, "and done basking");
                })
                .thenExecute(() -> cleanUp(helper))
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 600)
    public static void aSealShortOfBreathUnderTheIceScrapesABreathingHole(GameTestHelper helper) {
        pool(helper);
        for (int x = POOL_FROM; x <= POOL_TO; x++) {
            for (int z = POOL_FROM; z <= POOL_TO; z++) {
                helper.setBlock(new BlockPos(x, 2, z), Blocks.ICE);
            }
        }
        SealEntity seal = seal(helper, new BlockPos(12, 0, 12));
        seal.fed();
        seal.setAirSupply(300);
        helper.succeedWhen(() -> {
            helper.assertTrue(seal.holes() == 1, "the seal scrapes one hole in the ice: " + seal.holes() + ", " + doing(helper, seal));
            helper.assertTrue(seal.getAirSupply() > 1000, "and breathes through it: " + seal.getAirSupply() + ", " + doing(helper, seal));
            helper.assertTrue(seal.getHealth() == seal.getMaxHealth(), "in good time");
            for (int x = POOL_FROM; x <= POOL_TO; x++) {
                for (int z = POOL_FROM; z <= POOL_TO; z++) {
                    helper.setBlock(new BlockPos(x, 2, z), Blocks.AIR);
                }
            }
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void aWildSealComesToLiveOnARaft(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        pool(helper);
        helper.setBlock(RAFT, Seals.RAFT.get());
        BlockPos raft = helper.absolutePos(RAFT);
        helper.assertFalse(Seals.isGoodSpot(level, raft), "the test world's plains are no coast");
        ShoreYard.assertSays(helper, SealRaftBlock.status(level, raft), "block.reikosfarming.seal_raft.inland", "and the raft says so");
        RandomSource random = RandomSource.create(5L);
        SealEntity seal = Seals.arrive(level, raft, random);
        helper.assertTrue(seal != null && raft.equals(seal.getHome()), "a wild seal comes to live on the raft");
        helper.assertTrue(level.getFluidState(seal.blockPosition()).is(FluidTags.WATER), "up out of the water");
        helper.assertTrue(Seals.arrive(level, raft, random) == null, "and no other after it");
        seal.discard();

        helper.setBlock(RAFT, Blocks.AIR);
        helper.assertTrue(Seals.RAFT.get().defaultBlockState().canSurvive(level, raft), "a raft floats on the water");
        helper.assertFalse(Seals.RAFT.get().defaultBlockState().canSurvive(level, raft.above()), "but not in the air");
        for (int i = 0; i < 40; i++) {
            helper.assertFalse(Seals.gift(level, seal).isEmpty(), "every dive finds something");
        }
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY)
    public static void harpSealsLikeTheColdAndASealKeepsItsKindAndRaftWhenSaved(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RandomSource random = RandomSource.create(3L);
        int harps = 0;
        for (int i = 0; i < 400; i++) {
            helper.assertTrue(SealEntity.Kind.wild(false, random) != SealEntity.Kind.HARP, "no harp seals where it's warm");
            harps += SealEntity.Kind.wild(true, random) == SealEntity.Kind.HARP ? 1 : 0;
        }
        helper.assertTrue(harps > 180, "but plenty in the cold: " + harps);

        pool(helper);
        helper.setBlock(RAFT, Seals.RAFT.get());
        BlockPos raft = helper.absolutePos(RAFT);
        SealEntity seal = helper.spawnWithNoFreeWill(Seals.ENTITY.get(), new BlockPos(4, 2, 4));
        seal.setKind(SealEntity.Kind.HARP);
        seal.setHome(raft);
        seal.fed();
        seal.carry(new ItemStack(Items.NAUTILUS_SHELL));
        seal.fetchGiftFor(helper.makeMockPlayer(GameType.SURVIVAL));
        CompoundTag saved = new CompoundTag();
        seal.saveWithoutId(saved);
        SealEntity copy = Seals.ENTITY.get().create(level);
        copy.load(saved);
        helper.assertTrue(copy.getKind() == SealEntity.Kind.HARP && !copy.isHungry(), "its kind and supper keep");
        helper.assertTrue(raft.equals(copy.getHome()), "and its raft");
        helper.assertTrue(copy.getCarried().is(Items.NAUTILUS_SHELL) && copy.getGiftFor() != null && !copy.isGiftReady(), "and the gift it's bringing");
        copy.discard();
        SealEntity pup = (SealEntity) seal.getBreedOffspring(level, seal);
        helper.assertTrue(pup != null && pup.getKind() == SealEntity.Kind.HARP, "a pup takes after its parents");
        pup.discard();
        cleanUp(helper);
        helper.succeed();
    }

    // ---- helpers

    private static void pool(GameTestHelper helper) {
        ShoreYard.pool(helper, Blocks.STONE, POOL_FROM, POOL_TO, 2);
    }

    private static SealEntity seal(GameTestHelper helper, BlockPos pos) {
        SealEntity seal = helper.spawn(Seals.ENTITY.get(), pos);
        seal.setKind(SealEntity.Kind.HARBOR);
        return seal;
    }

    private static void cleanUp(GameTestHelper helper) {
        helper.setBlock(RAFT, Blocks.AIR);
        ShoreYard.cleanUp(helper);
    }

    private static String doing(GameTestHelper helper, SealEntity seal) {
        return seal.getAction() + (seal.isHungry() ? ", hungry" : "") + (seal.isThreatened() ? ", threatened" : "") + ", swum "
                + seal.swimTicks() + ", air " + seal.getAirSupply() + ", " + AnimalWatch.whatItIsDoing(helper, seal);
    }
}
