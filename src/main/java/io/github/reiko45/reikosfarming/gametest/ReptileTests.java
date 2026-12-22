package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.block.ProduceCrateBlockEntity;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.mice.MouseEntity;
import io.github.reiko45.reikosfarming.reptile.GardenSnakeEntity;
import io.github.reiko45.reikosfarming.reptile.LizardEntity;
import io.github.reiko45.reikosfarming.reptile.ReptileEntity;
import io.github.reiko45.reikosfarming.reptile.Reptiles;
import io.github.reiko45.reikosfarming.reptile.RockPileBlockEntity;
import io.github.reiko45.reikosfarming.reptile.SnakeskinBlock;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for lizards, garden snakes and the Rock Pile: basking till they're warm, a warm lizard clearing a crop of pests and those
 * living in a pile keeping more from settling, dropping its tail and growing another, going in at night; a snake swallowing a
 * mouse, keeping mice from a store by living near it or by its shed skin, and shedding it; who moves into a pile, and kinds.
 *
 * <p>They run on the 25 by 25 dog yard with a grass floor, open to the sky, on a fine day, in batches of their own: a pile with
 * lizards guards crops, and one with a snake guards stores. Each has its pile in the middle of its yard, too far from the next
 * yard to matter there, and removes it and its animals.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ReptileTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final int YARD_SIZE = 25;
    private static final String DAY = "reptiles";
    private static final String NIGHT = "reptiles_at_night";
    private static final BlockPos PILE = new BlockPos(12, 1, 12);
    private static final BlockPos CROP = new BlockPos(12, 1, 7);
    private static final long NOON = 6000L;
    private static final long MIDNIGHT = 18000L;
    private static long timeBefore;
    private static boolean wasRaining;

    private ReptileTests() {
    }

    @BeforeBatch(batch = DAY)
    public static void onAFineDay(ServerLevel level) {
        timeBefore = level.getDayTime();
        wasRaining = level.isRaining();
        level.setWeatherParameters(6000, 0, false, false);
        atTime(level, NOON);
    }

    @AfterBatch(batch = DAY)
    public static void afterTheDay(ServerLevel level) {
        atTime(level, timeBefore);
        if (wasRaining) {
            level.setWeatherParameters(0, 6000, true, false);
        }
    }

    @BeforeBatch(batch = NIGHT)
    public static void atNight(ServerLevel level) {
        timeBefore = level.getDayTime();
        atTime(level, MIDNIGHT);
    }

    @AfterBatch(batch = NIGHT)
    public static void afterTheNight(ServerLevel level) {
        atTime(level, timeBefore);
    }

    // ---- basking

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 1200, skyAccess = true)
    public static void aColdLizardBasksOnItsPileTillItsWarm(GameTestHelper helper) {
        ground(helper);
        RockPileBlockEntity pile = pile(helper);
        LizardEntity lizard = lizard(helper, new BlockPos(14, 1, 14));
        pile.settle(lizard);
        helper.assertFalse(lizard.isWarm(), "it's cold to begin with");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(lizard.isBasking(), "it lies down to bask: " + AnimalWatch.whatItIsDoing(helper, lizard)))
                .thenExecute(() -> helper.assertTrue(lizard.position().distanceTo(pile.doorway()) < 1.2,
                        "on top of its pile, at " + helper.relativeVec(lizard.position())))
                .thenWaitUntil(() -> helper.assertTrue(lizard.isWarm() && !lizard.isBasking(), "and gets up warm: "
                        + AnimalWatch.whatItIsDoing(helper, lizard)))
                .thenExecute(() -> cleanUp(helper))
                .thenSucceed();
    }

    // ---- lizards

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 900, skyAccess = true)
    public static void aWarmLizardSnapsThePestsOffACrop(GameTestHelper helper) {
        if (!CropDiseases.enabled()) {
            helper.succeed(); // crop diseases are turned off in this world's config
            return;
        }
        ServerLevel level = helper.getLevel();
        ground(helper);
        plant(helper);
        BlockPos crop = helper.absolutePos(CROP);
        helper.assertTrue(CropDiseases.infect(level, crop, Affliction.PESTS), "the wheat should catch pests");
        RockPileBlockEntity pile = pile(helper);
        LizardEntity lizard = lizard(helper, new BlockPos(14, 1, 14));
        pile.settle(lizard);
        lizard.warmUp();
        helper.succeedWhen(() -> {
            helper.assertTrue(CropDiseases.getAffliction(level, crop) == null, "the lizard eats the bugs: "
                    + AnimalWatch.whatItIsDoing(helper, lizard));
            helper.assertBlockState(CROP, state -> state.is(Blocks.WHEAT), () -> "the wheat should still be there");
            helper.assertTrue(lizard.mealsLeft() == Reptiles.lizardAppetite() - 1, "that's one off its appetite");
            helper.assertTrue(pile.bugsEaten() == 1, "its pile keeps count");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void lizardsInAPileKeepPestsFromSettling(GameTestHelper helper) {
        if (!CropDiseases.enabled()) {
            helper.succeed(); // crop diseases are turned off in this world's config
            return;
        }
        ServerLevel level = helper.getLevel();
        ground(helper);
        plant(helper);
        BlockPos crop = helper.absolutePos(CROP);
        RockPileBlockEntity pile = pile(helper);
        double before = Config.LIZARD_PEST_CHANCE.get();
        try {
            Config.LIZARD_PEST_CHANCE.set(1.0);
            helper.assertFalse(Reptiles.eatBugs(level, crop, level.getRandom()), "an empty pile is no help");
            LizardEntity lizard = lizard(helper, new BlockPos(14, 1, 14));
            pile.settle(lizard);
            helper.assertFalse(CropDiseases.infect(level, crop, Affliction.PESTS), "with a lizard living there, the bugs are eaten as they land");
            Config.LIZARD_PEST_CHANCE.set(0.0);
            helper.assertTrue(CropDiseases.infect(level, crop, Affliction.PESTS), "but not with the chance turned down to nothing");
        } finally {
            Config.LIZARD_PEST_CHANCE.set(before);
        }
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void aGrabbedLizardLeavesItsTailAndGrowsAnother(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        LizardEntity lizard = lizard(helper, PILE);
        Mob cat = helper.spawnWithNoFreeWill(EntityType.CAT, new BlockPos(18, 1, 18));
        helper.assertTrue(lizard.hasTail() && lizard.hurt(level.damageSources().mobAttack(cat), 20.0F), "the cat grabs it");
        helper.assertTrue(lizard.isAlive(), "a grab that would have killed it");
        helper.assertFalse(lizard.hasTail(), "gets only its tail");
        cat.discard();
        CompoundTag saved = new CompoundTag();
        lizard.setKind(LizardEntity.Kind.SKINK);
        lizard.saveWithoutId(saved);
        LizardEntity copy = Reptiles.LIZARD.get().create(level);
        copy.load(saved);
        helper.assertTrue(!copy.hasTail() && copy.getKind() == LizardEntity.Kind.SKINK, "it stays the lizard it is, without a tail");
        copy.discard();
        lizard.setTailTime(3);
        helper.succeedWhen(() -> {
            helper.assertTrue(lizard.hasTail(), "in time it grows another");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = NIGHT, timeoutTicks = 600, skyAccess = true)
    public static void lizardsAndSnakesGoInAtNight(GameTestHelper helper) {
        ground(helper);
        RockPileBlockEntity pile = pile(helper);
        LizardEntity lizard = lizard(helper, new BlockPos(14, 1, 14));
        GardenSnakeEntity snake = snake(helper, new BlockPos(10, 1, 10));
        pile.settle(lizard);
        pile.settle(snake);
        UUID lizardId = lizard.getUUID();
        UUID snakeId = snake.getUUID();
        helper.succeedWhen(() -> {
            helper.assertTrue(pile.isInside(lizardId), "the lizard goes in: " + AnimalWatch.whatItIsDoing(helper, lizard));
            helper.assertTrue(pile.isInside(snakeId), "so does the snake: " + AnimalWatch.whatItIsDoing(helper, snake));
            cleanUp(helper);
        });
    }

    // ---- garden snakes

    @GameTest(template = YARD, batch = DAY, timeoutTicks = 900, skyAccess = true)
    public static void aWarmSnakeSwallowsAMouse(GameTestHelper helper) {
        ground(helper);
        RockPileBlockEntity pile = pile(helper);
        GardenSnakeEntity snake = snake(helper, new BlockPos(14, 1, 14));
        pile.settle(snake);
        snake.warmUp();
        MouseEntity mouse = helper.spawnWithNoFreeWill(Mice.ENTITY.get(), new BlockPos(18, 1, 16));
        helper.assertFalse(snake.isFull(), "it hasn't eaten");
        helper.succeedWhen(() -> {
            helper.assertFalse(mouse.isAlive(), "it catches the mouse: " + AnimalWatch.whatItIsDoing(helper, snake));
            helper.assertTrue(snake.isFull(), "and it shows");
            helper.assertTrue(pile.miceCaught() == 1, "its pile keeps count");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void aSnakeOrItsSkinKeepsMiceFromAStore(GameTestHelper helper) {
        if (!Mice.enabled()) {
            helper.succeed(); // mice are turned off in this world's config
            return;
        }
        ServerLevel level = helper.getLevel();
        ground(helper);
        BlockPos at = new BlockPos(16, 1, 12);
        BlockPos store = helper.absolutePos(at);
        ProduceCrateBlockEntity crate = MiceTests.placeCrate(helper, at);
        crate.insert(new ItemStack(Items.CARROT, 10), false);
        RockPileBlockEntity pile = pile(helper);
        GardenSnakeEntity snake = snake(helper, new BlockPos(8, 1, 8));
        pile.settle(snake);
        helper.assertTrue(Mice.tryMoveIn(level, store, level.getRandom(), 1.0) == null, "no mouse moves in with a snake living near");
        assertKey(helper, Mice.statusNote(level, store), "mice.reikosfarming.snake_watch");
        pile.leave(snake.getUUID());
        snake.discard();

        helper.setBlock(at.above(), Blocks.OAK_PLANKS);
        BlockPos skin = at.above().relative(Direction.NORTH);
        helper.setBlock(skin, Reptiles.SNAKESKIN.get().defaultBlockState().setValue(SnakeskinBlock.FACING, Direction.NORTH));
        helper.assertTrue(level.getBlockState(helper.absolutePos(skin)).is(Reptiles.SNAKESKIN.get()), "the skin hangs on the planks");
        helper.assertTrue(Mice.tryMoveIn(level, store, level.getRandom(), 1.0) == null, "nor with a snakeskin hanging there");
        assertKey(helper, Mice.statusNote(level, store), "mice.reikosfarming.snakeskin");

        helper.setBlock(at.above(), Blocks.AIR);
        helper.assertFalse(level.getBlockState(helper.absolutePos(skin)).is(Reptiles.SNAKESKIN.get()), "it falls with what it hung on");
        helper.assertTrue(Mice.tryMoveIn(level, store, level.getRandom(), 1.0) != null, "and with neither, a mouse moves in");
        helper.setBlock(at, Blocks.AIR);
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void aSnakeShedsItsSkin(GameTestHelper helper) {
        ground(helper);
        GardenSnakeEntity snake = snake(helper, PILE);
        snake.setShedTime(2);
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2)).stream()
                    .anyMatch(item -> item.getItem().is(Reptiles.SNAKESKIN.asItem())), "it leaves its skin behind");
            helper.assertTrue(snake.getShedTime() > 100, "and won't again for a good while");
            cleanUp(helper);
        });
    }

    // ---- moving in, and kinds

    @GameTest(template = YARD, batch = DAY, skyAccess = true)
    public static void wildOnesMoveIntoAPileInTheSun(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ground(helper);
        RockPileBlockEntity pile = pile(helper);
        helper.setBlock(PILE.above(3), Blocks.STONE);
        helper.assertTrue(Reptiles.arrive(level, pile, level.getRandom()) == null, "none come to a pile in the shade");
        helper.setBlock(PILE.above(3), Blocks.AIR);
        int lizards = 0;
        int snakes = 0;
        for (int i = 0; i < 40; i++) {
            ReptileEntity wild = Reptiles.arrive(level, pile, level.getRandom());
            lizards += wild instanceof LizardEntity ? 1 : 0;
            snakes += wild instanceof GardenSnakeEntity ? 1 : 0;
        }
        helper.assertTrue(lizards == 2 && snakes == 1, "two lizards and a snake move in, and no more: " + lizards + " and " + snakes);
        helper.assertTrue(pile.residentCount(Reptiles.LIZARD.get()) == 2 && pile.residentCount(Reptiles.GARDEN_SNAKE.get()) == 1,
                "and live there");
        for (int i = 0; i < 20; i++) {
            helper.assertTrue(LizardEntity.Kind.wild(biome(level, Biomes.DESERT), level.getRandom()) == LizardEntity.Kind.COLLARED,
                    "collared lizards in the desert");
            helper.assertTrue(LizardEntity.Kind.wild(biome(level, Biomes.JUNGLE), level.getRandom()) == LizardEntity.Kind.ANOLE,
                    "anoles in the jungle");
            LizardEntity.Kind plains = LizardEntity.Kind.wild(biome(level, Biomes.PLAINS), level.getRandom());
            helper.assertTrue(plains == LizardEntity.Kind.FENCE || plains == LizardEntity.Kind.SKINK, "fence lizards and skinks on the plains");
        }
        cleanUp(helper);
        helper.succeed();
    }

    // ---- helpers

    private static void atTime(ServerLevel level, long time) {
        level.setDayTime(time);
        level.updateSkyBrightness();
    }

    private static Holder<Biome> biome(ServerLevel level, ResourceKey<Biome> key) {
        return level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(key);
    }

    private static void ground(GameTestHelper helper) {
        for (int x = 0; x < YARD_SIZE; x++) {
            for (int z = 0; z < YARD_SIZE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.GRASS_BLOCK);
            }
        }
    }

    private static void plant(GameTestHelper helper) {
        helper.setBlock(CROP.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
        helper.setBlock(CROP, ((CropBlock) Blocks.WHEAT).getStateForAge(3));
    }

    private static RockPileBlockEntity pile(GameTestHelper helper) {
        helper.setBlock(PILE, Reptiles.ROCK_PILE.get());
        return helper.getBlockEntity(PILE);
    }

    private static LizardEntity lizard(GameTestHelper helper, BlockPos pos) {
        LizardEntity lizard = helper.spawn(Reptiles.LIZARD.get(), pos);
        lizard.setKind(LizardEntity.Kind.FENCE);
        return lizard;
    }

    private static GardenSnakeEntity snake(GameTestHelper helper, BlockPos pos) {
        GardenSnakeEntity snake = helper.spawn(Reptiles.GARDEN_SNAKE.get(), pos);
        snake.setKind(GardenSnakeEntity.Kind.GARTER);
        return snake;
    }

    private static void assertKey(GameTestHelper helper, Component note, String key) {
        helper.assertTrue(note != null && note.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key),
                "the store should say " + key + ", it says " + note);
    }

    private static void cleanUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CropDiseases.forget(level, helper.absolutePos(CROP));
        helper.setBlock(CROP, Blocks.AIR);
        helper.setBlock(PILE, Blocks.AIR);
        level.getEntitiesOfClass(Mob.class, helper.getBounds().inflate(2)).forEach(Mob::discard);
        level.getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2)).forEach(ItemEntity::discard);
    }
}
