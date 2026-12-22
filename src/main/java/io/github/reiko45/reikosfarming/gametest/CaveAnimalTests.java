package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ShoreYard.YARD;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cave.BlindCaveFishEntity;
import io.github.reiko45.reikosfarming.cave.CaveAnimals;
import io.github.reiko45.reikosfarming.cave.CaveCritter;
import io.github.reiko45.reikosfarming.cave.CaveFishItem;
import io.github.reiko45.reikosfarming.cave.GlowwormBlock;
import io.github.reiko45.reikosfarming.cave.OlmEntity;
import io.github.reiko45.reikosfarming.cave.SalamanderEntity;
import io.github.reiko45.reikosfarming.cave.SalamanderLogBlock;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.insect.GardenInsects;
import io.github.reiko45.reikosfarming.mushroom.MushroomFarm;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.swallow.Flies;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for what lives down in the caves: salamanders, fireproof, up the walls and in their log; the olm that feels monsters through
 * stone; blind cave fish that only grow in the dark; and glowworms, which go out at a noise, spread over water, catch flies and give
 * silk.
 *
 * <p>The glowworms and the fish have a cave of their own in the 25 by 25 dog yard: stone all round, and water on its floor.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CaveAnimalTests {
    private static final String AT_ONCE = "cave_animals";
    /** The cave is this wide inside, from here, and its roof is at {@link #ROOF}. */
    private static final int CAVE_FROM = 8;
    private static final int CAVE_TO = 16;
    private static final int ROOF = 7;

    private CaveAnimalTests() {
    }

    // ---- Salamanders

    @GameTest(template = YARD, batch = AT_ONCE)
    public static void aFireSalamanderMakesWhoeverFeedsItFireproof(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.STONE);
        SalamanderEntity fire = salamander(helper, SalamanderEntity.FIRE, new BlockPos(5, 2, 5), false);
        SalamanderEntity tiger = salamander(helper, SalamanderEntity.TIGER, new BlockPos(9, 2, 5), false);
        helper.assertTrue(fire.fireImmune() && !tiger.fireImmune(), "fire doesn't hurt a fire salamander, and only that kind");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Soils.EARTHWORM.get(), 3));
        helper.assertTrue(tiger.mobInteract(player, InteractionHand.MAIN_HAND).consumesAction() && !player.hasEffect(MobEffects.FIRE_RESISTANCE), "a tiger salamander just eats");
        helper.assertTrue(fire.mobInteract(player, InteractionHand.MAIN_HAND).consumesAction() && player.hasEffect(MobEffects.FIRE_RESISTANCE), "a fire salamander shares its secret");
        helper.assertTrue(fire.isKept() && fire.requiresCustomPersistence() && player.getMainHandItem().getCount() == 1, "and one that's been fed stays");
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = "cave_animals_campfire", timeoutTicks = 1500, skyAccess = true)
    public static void aFireSalamanderCurlsUpOnACampfire(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.MIDNIGHT); // up and about
        ShoreYard.land(helper, Blocks.STONE);
        BlockPos fire = new BlockPos(12, 2, 12);
        helper.setBlock(fire, Blocks.CAMPFIRE);
        SalamanderEntity salamander = salamander(helper, SalamanderEntity.FIRE, new BlockPos(8, 2, 12), true);
        salamander.goalSelector.removeAllGoals(goal -> goal instanceof RandomStrollGoal); // or it may stroll out of reach of the warmth first
        float health = salamander.getHealth();
        helper.succeedWhen(() -> {
            helper.assertTrue(salamander.isCurled() && helper.absolutePos(fire).equals(salamander.blockPosition()),
                    "it lies down on the fire: " + helper.relativeVec(salamander.position()) + " " + AnimalWatch.whatItIsDoing(helper, salamander));
            helper.assertTrue(salamander.getHealth() == health, "and likes it there");
            helper.setBlock(fire, Blocks.AIR);
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = "cave_animals_climb", timeoutTicks = 400, skyAccess = true)
    public static void aCaveSalamanderWalksUpAWall(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.STONE);
        for (int y = 2; y <= 6; y++) {
            for (int z = 0; z < ShoreYard.SIZE; z++) {
                helper.setBlock(new BlockPos(14, y, z), Blocks.STONE);
            }
        }
        SalamanderEntity cave = salamander(helper, SalamanderEntity.CAVE, new BlockPos(12, 2, 8), true);
        SalamanderEntity tiger = salamander(helper, SalamanderEntity.TIGER, new BlockPos(12, 2, 14), true);
        cave.goalSelector.removeAllGoals(goal -> true); // or they might curl up for a nap on the way
        tiger.goalSelector.removeAllGoals(goal -> true);
        double[] highest = {0.0};
        helper.onEachTick(() -> {
            for (SalamanderEntity each : new SalamanderEntity[] {cave, tiger}) {
                Vec3 wall = helper.absoluteVec(new Vec3(14.5, 2.0, each == cave ? 8.5 : 14.5));
                each.getMoveControl().setWantedPosition(wall.x, each.getY(), wall.z, 1.2);
            }
            highest[0] = Math.max(highest[0], helper.relativeVec(tiger.position()).y);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.relativeVec(cave.position()).y > 4.5, "the cave salamander goes straight up: " + helper.relativeVec(cave.position()));
            helper.assertTrue(highest[0] < 4.0, "the tiger salamander doesn't: " + highest[0]);
            for (int y = 2; y <= 6; y++) {
                for (int z = 0; z < ShoreYard.SIZE; z++) {
                    helper.setBlock(new BlockPos(14, y, z), Blocks.AIR);
                }
            }
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = AT_ONCE)
    public static void salamandersCreepIntoADampLogAndMushroomsLikeThem(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.STONE);
        BlockPos log = helper.absolutePos(new BlockPos(12, 2, 12));
        level.setBlockAndUpdate(log, CaveAnimals.SALAMANDER_LOG.get().defaultBlockState());
        ShoreYard.assertSays(helper, SalamanderLogBlock.status(level, log), "block.reikosfarming.salamander_log.dry", "on bare stone it's too dry");
        helper.assertTrue(CaveAnimals.salamanderArrives(level, log) == null, "so nobody comes");
        helper.setBlock(new BlockPos(13, 1, 12), Blocks.MOSS_BLOCK);
        ShoreYard.assertSays(helper, SalamanderLogBlock.status(level, log), "block.reikosfarming.salamander_log.empty", "with moss by it, it'll do");
        for (int i = 0; i < SalamanderLogBlock.ROOM; i++) {
            SalamanderEntity salamander = CaveAnimals.salamanderArrives(level, log);
            helper.assertTrue(salamander != null && log.equals(salamander.getHome()) && SalamanderLogBlock.isInside(log, salamander.position()), "one creeps in: " + i);
            salamander.setNoAi(true);
        }
        helper.assertTrue(CaveAnimals.salamanderArrives(level, log) == null, "three is a houseful");
        ShoreYard.assertSays(helper, SalamanderLogBlock.status(level, log), "block.reikosfarming.salamander_log.lived_in", "it says so");

        BlockPos crop = helper.absolutePos(new BlockPos(10, 2, 12));
        BlockState mushroom = MushroomFarm.RED_MUSHROOM_CROP.get().defaultBlockState();
        double bonus = Config.SALAMANDER_MUSHROOM_BONUS.get();
        try {
            Config.SALAMANDER_MUSHROOM_BONUS.set(1.0);
            helper.assertTrue(CommonHooks.canCropGrow(level, crop, mushroom, false), "a mushroom near them grows when it otherwise wouldn't");
            helper.assertFalse(CommonHooks.canCropGrow(level, crop, Blocks.WHEAT.defaultBlockState(), false), "wheat gets nothing from it");
            helper.getEntities(CaveAnimals.SALAMANDER.get()).forEach(Entity::discard);
            helper.assertFalse(CommonHooks.canCropGrow(level, crop, mushroom, false), "nor a mushroom with no salamander near");
        } finally {
            Config.SALAMANDER_MUSHROOM_BONUS.set(bonus);
        }
        level.setBlockAndUpdate(log, Blocks.AIR.defaultBlockState());
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = AT_ONCE)
    public static void salamandersAndOlmsGoInABucketAndComeOutTheSame(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ShoreYard.land(helper, Blocks.STONE);
        Player player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "cave-explorer"));
        for (EntityType<? extends CaveCritter> type : List.of(CaveAnimals.SALAMANDER.get(), CaveAnimals.OLM.get())) {
            Item full = type == CaveAnimals.OLM.get() ? CaveAnimals.OLM_BUCKET.get() : CaveAnimals.SALAMANDER_BUCKET.get();
            for (String kind : type.create(level).kinds()) {
                CaveCritter critter = helper.spawnWithNoFreeWill(type, new BlockPos(6, 2, 6));
                critter.setKind(kind);
                player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
                helper.assertTrue(critter.mobInteract(player, InteractionHand.MAIN_HAND).consumesAction() && !critter.isAlive(), "it goes in a bucket: " + type);
                ItemStack bucket = player.getMainHandItem();
                helper.assertTrue(bucket.is(full), "of its own: " + bucket);
                CaveCritter out = type.create(level);
                out.loadFromBucketTag(bucket.get(DataComponents.BUCKET_ENTITY_DATA).copyTag());
                helper.assertTrue(out.getKind().equals(kind), "and is the same when it comes out: " + kind + ", " + out.getKind());
            }
        }
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- Olms

    @GameTest(template = YARD, batch = "cave_animals_olm", timeoutTicks = 300)
    public static void anOlmFeelsAMonsterThroughSolidStone(GameTestHelper helper) {
        ShoreYard.pool(helper, Blocks.STONE, 6, 10, 2);
        for (int y = 2; y <= 3; y++) {
            for (int x = 15; x <= 17; x++) {
                for (int z = 7; z <= 9; z++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
                }
            }
        }
        OlmEntity olm = helper.spawnWithNoFreeWill(CaveAnimals.OLM.get(), new BlockPos(8, 1, 8));
        olm.setNoGravity(true);
        Entity[] zombie = {null};
        helper.startSequence()
                .thenIdle(25)
                .thenExecute(() -> {
                    helper.assertFalse(olm.isAlarmed(), "all is quiet");
                    helper.setBlock(new BlockPos(16, 2, 8), Blocks.AIR);
                    helper.setBlock(new BlockPos(16, 3, 8), Blocks.AIR);
                    zombie[0] = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(16, 2, 8));
                })
                .thenWaitUntil(() -> helper.assertTrue(olm.isAlarmed() && olm.feel() == zombie[0], "walls or no walls, it feels a zombie"))
                .thenExecute(() -> {
                    helper.assertFalse(olm.hasLineOfSight(zombie[0]), "that it can't see");
                    zombie[0].discard();
                })
                .thenWaitUntil(() -> helper.assertFalse(olm.isAlarmed(), "and settles when it's gone"))
                .thenExecute(() -> ShoreYard.cleanUp(helper))
                .thenSucceed();
    }

    // ---- Blind cave fish

    @GameTest(template = YARD, batch = "cave_animals_fish", timeoutTicks = 300, skyAccess = true)
    public static void caveFishFryOnlyEatInTheDark(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, ShoreYard.NOON);
        cave(helper);
        helper.setBlock(new BlockPos(3, 1, 3), Blocks.WATER);
        BlindCaveFishEntity bright = fry(helper, new BlockPos(3, 1, 3));
        BlindCaveFishEntity dark = fry(helper, new BlockPos(12, 1, 12));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack food = new ItemStack(FishFarming.FISH_FOOD.get(), 8);
        player.setItemInHand(InteractionHand.MAIN_HAND, food);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(bright.isTooBright() && !dark.isTooBright(), "it's bright in the sun and dark in the cave"))
                .thenExecute(() -> {
                    bright.interact(player, InteractionHand.MAIN_HAND);
                    helper.assertTrue(food.getCount() == 8 && !bright.canGrowHere(), "in the light a cave fish won't eat");
                    dark.interact(player, InteractionHand.MAIN_HAND);
                    helper.assertTrue(food.getCount() == 7 && dark.canGrowHere(), "in the dark it does");

                    Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(5, 2, 20));
                    helper.assertTrue(CaveFishItem.sense(level, bright) >= 2 && cow.hasEffect(MobEffects.GLOWING) && dark.hasEffect(MobEffects.GLOWING), "whoever eats one feels all that's alive");
                    helper.assertFalse(bright.hasEffect(MobEffects.GLOWING), "but themselves");
                    uncave(helper);
                    ShoreYard.setTime(level, before);
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    // ---- Glowworms

    @GameTest(template = YARD, batch = "cave_animals_glowworms", timeoutTicks = 900, skyAccess = true)
    public static void glowwormsGoOutAtANoiseAndLightUpAgain(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        cave(helper);
        BlockPos near = helper.absolutePos(new BlockPos(10, ROOF - 1, 12));
        BlockPos far = helper.absolutePos(new BlockPos(16, ROOF - 1, 12));
        BlockState worms = CaveAnimals.GLOWWORMS.get().defaultBlockState();
        int hearing = Config.GLOWWORM_HEARING.get();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(GlowwormBlock.isDark(level, near), "it's dark in the cave"))
                .thenExecute(() -> {
                    helper.assertTrue(worms.canSurvive(level, near) && !worms.canSurvive(level, near.below()), "they hang from a roof");
                    level.setBlockAndUpdate(near, worms);
                    level.setBlockAndUpdate(far, worms.setValue(GlowwormBlock.THREADS, GlowwormBlock.LONGEST));
                })
                .thenIdle(2) // points of interest count a tick after they're set down
                .thenExecute(() -> {
                    helper.assertTrue(isLit(level, near) && isLit(level, far) && GlowwormBlock.lightOf(level.getBlockState(far)) > 0, "they glow");
                    BlockPos noise = near.offset(-1, -4, 0);
                    Config.GLOWWORM_HEARING.set(5);
                    level.gameEvent(null, GameEvent.STEP, noise);
                    helper.assertTrue(isLit(level, near), "a footstep doesn't trouble them");
                    level.gameEvent(null, GameEvent.BLOCK_PLACE, noise);
                    Config.GLOWWORM_HEARING.set(hearing);
                    helper.assertFalse(isLit(level, near), "but knocking about does, and they go dark");
                    helper.assertTrue(GlowwormBlock.lightOf(level.getBlockState(near)) == 0, "altogether");
                    helper.assertTrue(isLit(level, far), "those farther off never heard");
                })
                .thenIdle(GlowwormBlock.DARK_TIME - 5)
                .thenExecute(() -> helper.assertFalse(isLit(level, near), "they stay out a while"))
                .thenWaitUntil(() -> helper.assertTrue(isLit(level, near), "and then they light up again"))
                .thenExecute(() -> {
                    uncave(helper);
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "cave_animals_silk", timeoutTicks = 400, skyAccess = true)
    public static void glowwormsGrowOverWaterCatchFliesAndGiveSilk(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        cave(helper);
        BlockPos at = helper.absolutePos(new BlockPos(12, ROOF - 1, 12));
        Block block = CaveAnimals.GLOWWORMS.get();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(GlowwormBlock.isDark(level, at), "it's dark in the cave"))
                .thenExecute(() -> {
                    level.setBlockAndUpdate(at, block.defaultBlockState());
                    RandomSource random = RandomSource.create(5L);
                    helper.assertTrue(GlowwormBlock.isDamp(level, at), "there's water under them");
                    for (int threads = 2; threads <= GlowwormBlock.LONGEST; threads++) {
                        helper.assertTrue(GlowwormBlock.grow(level.getBlockState(at), level, at, random) && level.getBlockState(at).getValue(GlowwormBlock.THREADS) == threads,
                                "they let their threads down");
                    }
                    for (int i = 0; i < 60; i++) {
                        GlowwormBlock.grow(level.getBlockState(at), level, at, random);
                    }
                    long spread = BlockPos.betweenClosedStream(at.offset(-1, 0, -1), at.offset(1, 0, 1)).filter(pos -> level.getBlockState(pos).is(block)).count();
                    helper.assertTrue(spread >= 4, "and spread along the roof: " + spread);

                    Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(12, 2, 12));
                    helper.assertTrue(Flies.infest(cow) && GlowwormBlock.snare(level, at) && !Flies.hasFlies(cow), "they catch the flies off a cow under them");
                    helper.assertFalse(GlowwormBlock.snare(level, at), "and then there's nothing to catch");

                    Player player = helper.makeMockPlayer(GameType.SURVIVAL);
                    use(level, at, player, new ItemStack(Items.SHEARS));
                    int silk = dropped(helper, CaveAnimals.GLOW_SILK.get());
                    helper.assertTrue(silk >= GlowwormBlock.LONGEST - 1 && level.getBlockState(at).getValue(GlowwormBlock.THREADS) == 1, "shears take their threads: " + silk);
                    use(level, at, player, new ItemStack(Items.SHEARS));
                    helper.assertTrue(dropped(helper, CaveAnimals.GLOW_SILK.get()) == silk, "short ones have none to give");
                    use(level, at, player, new ItemStack(GardenInsects.BUG_NET.get()));
                    helper.assertTrue(level.isEmptyBlock(at) && dropped(helper, CaveAnimals.GLOWWORMS_ITEM.get()) == 1, "a Bug Net takes them whole");
                    uncave(helper);
                    ShoreYard.cleanUp(helper);
                })
                .thenSucceed();
    }

    @GameTest(template = YARD, batch = "cave_animals_wild", timeoutTicks = 200, skyAccess = true)
    public static void wildGlowwormsCoverCeilingsOverWater(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        cave(helper);
        BlockPos middle = helper.absolutePos(new BlockPos(12, 3, 12));
        var generator = level.getChunkSource().getGenerator();
        helper.assertTrue(CaveAnimals.GLOWWORM_CEILING.get().place(FeatureConfiguration.NONE, level, generator, RandomSource.create(9L), middle), "they grow over a pool in a cave");
        long hanging = BlockPos.betweenClosedStream(helper.absolutePos(new BlockPos(CAVE_FROM, 2, CAVE_FROM)), helper.absolutePos(new BlockPos(CAVE_TO, ROOF - 1, CAVE_TO)))
                .filter(pos -> level.getBlockState(pos).is(CaveAnimals.GLOWWORMS.get())).peek(pos -> helper.assertTrue(level.getBlockState(pos.above()).is(Blocks.STONE), "each on the roof")).count();
        helper.assertTrue(hanging >= 8, "a good patch of them: " + hanging);
        uncave(helper);
        ShoreYard.land(helper, Blocks.STONE);
        helper.assertFalse(CaveAnimals.GLOWWORM_CEILING.get().place(FeatureConfiguration.NONE, level, generator, RandomSource.create(9L), middle), "but not under the open sky");
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- helpers

    /** A stone cave in the middle of the yard with a pool on its floor, but for a ledge along one side. */
    private static void cave(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.STONE);
        for (int x = CAVE_FROM - 1; x <= CAVE_TO + 1; x++) {
            for (int z = CAVE_FROM - 1; z <= CAVE_TO + 1; z++) {
                boolean wall = x < CAVE_FROM || x > CAVE_TO || z < CAVE_FROM || z > CAVE_TO;
                for (int y = 2; y <= ROOF; y++) {
                    helper.setBlock(new BlockPos(x, y, z), wall || y == ROOF ? Blocks.STONE : Blocks.AIR);
                }
                if (!wall) {
                    helper.setBlock(new BlockPos(x, 1, z), Blocks.WATER);
                }
            }
        }
    }

    private static void uncave(GameTestHelper helper) {
        for (int y = 2; y <= ROOF; y++) {
            for (int x = CAVE_FROM - 1; x <= CAVE_TO + 1; x++) {
                for (int z = CAVE_FROM - 1; z <= CAVE_TO + 1; z++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
                }
            }
        }
    }

    private static SalamanderEntity salamander(GameTestHelper helper, String kind, BlockPos pos, boolean free) {
        SalamanderEntity salamander = free ? helper.spawn(CaveAnimals.SALAMANDER.get(), pos) : helper.spawnWithNoFreeWill(CaveAnimals.SALAMANDER.get(), pos);
        salamander.setKind(kind);
        return salamander;
    }

    private static BlindCaveFishEntity fry(GameTestHelper helper, BlockPos pos) {
        BlindCaveFishEntity fry = helper.spawnWithNoFreeWill(CaveAnimals.BLIND_CAVE_FISH.get(), pos);
        fry.setNoGravity(true);
        fry.setFry(true);
        return fry;
    }

    private static boolean isLit(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(CaveAnimals.GLOWWORMS.get()) && state.getValue(GlowwormBlock.LIT);
    }

    private static void use(ServerLevel level, BlockPos pos, Player player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        level.getBlockState(pos).useItemOn(stack, level, player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.DOWN, pos, false));
    }

    private static int dropped(GameTestHelper helper, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(3.0), found -> found.isAlive() && found.getItem().is(item))
                .stream().mapToInt(found -> found.getItem().getCount()).sum();
    }
}
