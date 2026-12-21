package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bell.FarmBells;
import io.github.reiko45.reikosfarming.dog.BorderCollieEntity;
import io.github.reiko45.reikosfarming.dog.CorgiEntity;
import io.github.reiko45.reikosfarming.dog.DogCoat;
import io.github.reiko45.reikosfarming.dog.FarmDogEntity;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.dog.Herding;
import io.github.reiko45.reikosfarming.dog.HerdingDogs;
import io.github.reiko45.reikosfarming.dog.Pens;
import io.github.reiko45.reikosfarming.livestock.Livestock;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Tests for the herding breeds, the Border Collie and the Corgi. Like the Farm Dog's, they run on a 25 by 25 yard of dirt
 * in a batch of their own, each working dog's field kept to its own yard.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HerdingDogTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final String BATCH = "herding_dog";
    private static final int SIZE = 25;
    /** The pen: a fence from (1, 1) to (7, 7), its trough in the middle and its gate on the east side. */
    private static final BlockPos PEN_CORNER = new BlockPos(1, 1, 1);
    private static final int PEN_SIZE = 7;
    private static final BlockPos TROUGH = new BlockPos(4, 1, 4);
    private static final BlockPos GATE = new BlockPos(7, 1, 4);

    private HerdingDogTests() {
    }

    // ---- herding

    @GameTest(template = YARD, batch = BATCH)
    public static void eachBreedIsBestWithItsOwnKind(GameTestHelper helper) {
        ground(helper);
        FarmDogEntity farmDog = helper.spawnWithNoFreeWill(FarmDogs.ENTITY.get(), new BlockPos(3, 1, 3));
        BorderCollieEntity collie = helper.spawnWithNoFreeWill(HerdingDogs.BORDER_COLLIE.get(), new BlockPos(6, 1, 3));
        CorgiEntity corgi = helper.spawnWithNoFreeWill(HerdingDogs.CORGI.get(), new BlockPos(9, 1, 3));
        Sheep sheep = helper.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(3, 1, 12));
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(8, 1, 12));
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(13, 1, 12));

        // The Farm Dog herds every kind alike.
        helper.assertTrue(farmDog.specialty() == null, "a Farm Dog has no special kind");
        for (PathfinderMob animal : List.of(sheep, cow, pig)) {
            helper.assertTrue(farmDog.herderFor(animal) == FarmDogEntity.Herder.FARM_DOG, "a Farm Dog herds " + animal.getType() + " as ever");
            helper.assertFalse(farmDog.nipsHeelsOf(animal), "a Farm Dog doesn't nip");
        }
        // A collie is best with sheep: a bigger flock, gathered from further, moved on faster. Cattle and pigs it herds as a Farm
        // Dog does.
        FarmDogEntity.Herder base = FarmDogEntity.Herder.FARM_DOG;
        FarmDogEntity.Herder withSheep = collie.herderFor(sheep);
        helper.assertTrue(collie.isBestWith(sheep) && !collie.isBestWith(cow) && !collie.isBestWith(pig), "a collie is best with sheep");
        helper.assertTrue(withSheep.flockSize() > base.flockSize() && withSheep.gatherRange() > base.gatherRange()
                && withSheep.drivenSpeed() > base.drivenSpeed(), "a collie should herd sheep better than a Farm Dog: " + withSheep);
        helper.assertTrue(collie.herderFor(cow) == base && collie.herderFor(pig) == base, "a collie herds cows and pigs as a Farm Dog does");
        helper.assertFalse(collie.nipsHeelsOf(sheep), "a collie holds sheep with its eye, it doesn't nip");
        // A corgi is best with cattle, and nips their heels.
        FarmDogEntity.Herder withCattle = corgi.herderFor(cow);
        helper.assertTrue(corgi.isBestWith(cow) && !corgi.isBestWith(sheep), "a corgi is best with cattle");
        helper.assertTrue(withCattle.flockSize() > base.flockSize() && withCattle.drivenSpeed() > base.drivenSpeed(),
                "a corgi should herd cattle better than a Farm Dog: " + withCattle);
        helper.assertTrue(corgi.herderFor(sheep) == base, "a corgi herds sheep as a Farm Dog does");
        helper.assertTrue(corgi.nipsHeelsOf(cow) && !corgi.nipsHeelsOf(sheep), "a corgi nips the heels of cattle only");

        // Every kind a breed is best with is one dogs herd at all.
        for (var tag : List.of(HerdingDogs.BORDER_COLLIE_HERDS, HerdingDogs.CORGI_HERDS)) {
            int kinds = 0;
            for (var holder : BuiltInRegistries.ENTITY_TYPE.getTagOrEmpty(tag)) {
                kinds++;
                helper.assertTrue(holder.is(FarmDogs.HERDS), holder.getRegisteredName() + " in " + tag.location() + " should be herded at all");
            }
            helper.assertTrue(kinds >= 5, tag.location() + " should hold its kinds, holds " + kinds);
        }
        helper.assertTrue(EntityType.SHEEP.is(HerdingDogs.BORDER_COLLIE_HERDS) && EntityType.COW.is(HerdingDogs.CORGI_HERDS),
                "sheep for collies, cows for corgis");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void herdingBreedsBringInTheirOwnKindFirst(GameTestHelper helper) {
        ground(helper);
        helper.setBlock(TROUGH, Livestock.FEEDING_TROUGH.get()); // an open pen
        BlockPos spot = new BlockPos(20, 1, 20);
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(18, 1, 18));
        Sheep sheep = helper.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(12, 1, 12));

        FarmDogEntity farmDog = workingDog(helper, FarmDogs.ENTITY.get(), spot, false);
        List<PathfinderMob> strays = farmDog.strays(farmDog.pens());
        helper.assertTrue(strays.size() == 2 && strays.getFirst() == cow, "a Farm Dog brings in the nearest first");
        BorderCollieEntity collie = workingDog(helper, HerdingDogs.BORDER_COLLIE.get(), spot, false);
        strays = collie.strays(collie.pens());
        helper.assertTrue(strays.size() == 2 && strays.getFirst() == sheep, "a collie brings in the sheep first, though it's further off");
        CorgiEntity corgi = workingDog(helper, HerdingDogs.CORGI.get(), spot, false);
        strays = corgi.strays(corgi.pens());
        helper.assertTrue(strays.size() == 2 && strays.getFirst() == cow, "a corgi brings in the cow first");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH, timeoutTicks = 1800)
    public static void aCollieBringsInABigFlockOfSheepAtOnce(GameTestHelper helper) {
        ground(helper);
        pen(helper);
        // Eight sheep grazing together, more than a Farm Dog drives at once.
        List<Sheep> flock = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            flock.add(helper.spawn(EntityType.SHEEP, new BlockPos(14 + (i % 4) * 2, 1, 6 + (i / 4) * 2)));
        }
        BorderCollieEntity collie = workingDog(helper, HerdingDogs.BORDER_COLLIE.get(), new BlockPos(18, 1, 20), true);
        AtomicInteger mostDrivenAtOnce = new AtomicInteger();
        helper.onEachTick(() -> mostDrivenAtOnce.accumulateAndGet((int) flock.stream().filter(Herding::isDriven).count(), Math::max));

        helper.succeedWhen(() -> {
            Pens.Pen pen = Pens.penAt(helper.getLevel(), helper.absolutePos(TROUGH));
            long in = flock.stream().filter(pen::contains).count();
            helper.assertTrue(in == flock.size(), "the collie should bring every sheep in: " + in + " of " + flock.size() + " are in, "
                    + flock.stream().filter(Herding::isDriven).count() + " driven now, most at once " + mostDrivenAtOnce.get()
                    + ", the collie " + (collie.isOnTheJob() ? "on the job" : "idle") + " at " + helper.relativePos(collie.blockPosition())
                    + ", strays " + collie.strays(collie.pens()).size());
            helper.assertBlockState(GATE, state -> state.is(Blocks.OAK_FENCE_GATE) && !state.getValue(FenceGateBlock.OPEN),
                    () -> "the collie should shut the gate behind them");
            helper.assertTrue(mostDrivenAtOnce.get() > FarmDogEntity.Herder.FARM_DOG.flockSize(),
                    "the collie should drive more sheep at once than a Farm Dog would, drove " + mostDrivenAtOnce.get());
        });
    }

    @GameTest(template = YARD, batch = BATCH, timeoutTicks = 1800)
    public static void aCorgiNipsTheHeelsOfCattleItDrives(GameTestHelper helper) {
        ground(helper);
        pen(helper);
        long start = helper.getLevel().getGameTime();
        List<Cow> herd = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            herd.add(helper.spawn(EntityType.COW, new BlockPos(15 + i * 2, 1, 8)));
        }
        CorgiEntity corgi = workingDog(helper, HerdingDogs.CORGI.get(), new BlockPos(18, 1, 20), true);

        helper.succeedWhen(() -> {
            Pens.Pen pen = Pens.penAt(helper.getLevel(), helper.absolutePos(TROUGH));
            long in = herd.stream().filter(pen::contains).count();
            helper.assertTrue(in == herd.size(), "the corgi should bring every cow in: " + in + " of " + herd.size() + " are in, the corgi "
                    + (corgi.isOnTheJob() ? "on the job" : "idle") + " at " + helper.relativePos(corgi.blockPosition()));
            helper.assertBlockState(GATE, state -> state.is(Blocks.OAK_FENCE_GATE) && !state.getValue(FenceGateBlock.OPEN),
                    () -> "the corgi should shut the gate behind them");
            helper.assertTrue(herd.stream().anyMatch(cow -> Herding.lastNipped(cow) >= start), "the corgi should nip at their heels");
        });
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void aCollieRangesWiderThanAFarmDog(GameTestHelper helper) {
        ground(helper);
        BlockPos spot = new BlockPos(12, 1, 12);
        FarmDogEntity farmDog = workingDog(helper, FarmDogs.ENTITY.get(), spot, false);
        BorderCollieEntity collie = workingDog(helper, HerdingDogs.BORDER_COLLIE.get(), spot, false);
        CorgiEntity corgi = workingDog(helper, HerdingDogs.CORGI.get(), spot, false);
        for (FarmDogEntity dog : List.of(farmDog, collie, corgi)) {
            dog.setFieldLimit(null);
        }
        int radius = FarmDogs.fieldRadius();
        helper.assertTrue(collie.fieldRadius() == Math.round(radius * BorderCollieEntity.FIELD_SCALE), "a collie's field is half as big again");
        helper.assertTrue(corgi.fieldRadius() == radius && farmDog.fieldRadius() == radius, "a corgi's field is a Farm Dog's");
        AABB field = collie.field();
        helper.assertTrue(field.getXsize() > farmDog.field().getXsize() && field.getZsize() > farmDog.field().getZsize(),
                "the collie's field should be wider than the Farm Dog's");
        helper.assertTrue(collie.modeMessage().getString().contains(String.valueOf(collie.fieldRadius())),
                "told to work, the collie should say how far it ranges: " + collie.modeMessage().getString());
        helper.succeed();
    }

    // ---- owners, puppies and coats

    @GameTest(template = YARD, batch = BATCH)
    public static void herdingDogsTameAndTakeOrdersLikeAFarmDog(GameTestHelper helper) {
        ground(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (EntityType<? extends FarmDogEntity> type : List.of(HerdingDogs.BORDER_COLLIE.get(), HerdingDogs.CORGI.get())) {
            FarmDogEntity dog = helper.spawnWithNoFreeWill(type, new BlockPos(12, 1, type == HerdingDogs.CORGI.get() ? 16 : 8));
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BONE, 64));
            for (int i = 0; i < 64 && !dog.isTame(); i++) {
                dog.mobInteract(player, InteractionHand.MAIN_HAND);
            }
            helper.assertTrue(dog.isTame() && dog.isOwnedBy(player), "a bone at a time should tame a " + type);
            helper.assertTrue(dog.getMode() == FarmDogEntity.Mode.SIT && dog.isInSittingPose(), "a newly tamed " + type + " stays");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            dog.mobInteract(player, InteractionHand.MAIN_HAND);
            dog.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(dog.isWorking(), "two clicks should set the " + type + " to work");
        }
        // A Farm Bell answers to them as it does to a Farm Dog.
        List<FarmDogEntity> dogs = FarmBells.dogs(helper.getLevel(), helper.getBounds());
        helper.assertTrue(dogs.stream().anyMatch(dog -> dog instanceof BorderCollieEntity) && dogs.stream().anyMatch(dog -> dog instanceof CorgiEntity),
                "a Farm Bell should call herding dogs too");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void aPuppyTakesAfterOneParentsBreedAndCoat(GameTestHelper helper) {
        ground(helper);
        ServerLevel level = helper.getLevel();
        Player owner = helper.makeMockPlayer(GameType.SURVIVAL);
        BorderCollieEntity collie = helper.spawnWithNoFreeWill(HerdingDogs.BORDER_COLLIE.get(), new BlockPos(10, 1, 12));
        FarmDogEntity farmDog = helper.spawnWithNoFreeWill(FarmDogs.ENTITY.get(), new BlockPos(14, 1, 12));
        collie.setCoat(DogCoat.BLUE_MERLE);
        farmDog.setCoat(DogCoat.TRICOLOUR);
        collie.tame(owner);
        farmDog.tame(owner);

        Set<EntityType<?>> kinds = new HashSet<>();
        for (int i = 0; i < 40; i++) {
            FarmDogEntity puppy = (FarmDogEntity) collie.getBreedOffspring(level, farmDog);
            helper.assertTrue(puppy != null, "the two dogs should have a puppy");
            kinds.add(puppy.getType());
            DogCoat expected = puppy instanceof BorderCollieEntity ? DogCoat.BLUE_MERLE : DogCoat.TRICOLOUR;
            helper.assertTrue(puppy.getCoat() == expected, "a puppy should have the coat of the parent whose breed it has, has " + puppy.getCoat());
            helper.assertTrue(puppy.isTame() && owner.getUUID().equals(puppy.getOwnerUUID()), "the puppy should be the owner's");
            puppy.discard();
        }
        helper.assertTrue(kinds.equals(Set.of(HerdingDogs.BORDER_COLLIE.get(), FarmDogs.ENTITY.get())),
                "a collie and a Farm Dog should have collie puppies and Farm Dog puppies, had " + kinds);

        CorgiEntity mum = helper.spawnWithNoFreeWill(HerdingDogs.CORGI.get(), new BlockPos(10, 1, 18));
        CorgiEntity dad = helper.spawnWithNoFreeWill(HerdingDogs.CORGI.get(), new BlockPos(14, 1, 18));
        for (int i = 0; i < 5; i++) {
            var puppy = mum.getBreedOffspring(level, dad);
            helper.assertTrue(puppy instanceof CorgiEntity, "two corgis have corgi puppies");
            puppy.discard();
        }
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void eachBreedKeepsToItsOwnCoats(GameTestHelper helper) {
        ground(helper);
        ServerLevel level = helper.getLevel();
        BlockPos at = new BlockPos(12, 1, 12);
        CorgiEntity corgi = helper.spawnWithNoFreeWill(HerdingDogs.CORGI.get(), at);
        corgi.setCoat(DogCoat.BLUE_MERLE);
        helper.assertTrue(corgi.getCoat() == DogCoat.RED_AND_WHITE, "a corgi never comes in blue merle: it keeps its usual red and white");
        corgi.setCoat(DogCoat.SABLE);
        helper.assertTrue(corgi.getCoat() == DogCoat.SABLE, "a corgi can be sable");

        // Its coat (and its breed) come back when it's loaded.
        CompoundTag saved = new CompoundTag();
        corgi.save(saved);
        CorgiEntity loaded = HerdingDogs.CORGI.get().create(level);
        loaded.load(saved);
        helper.assertTrue(loaded.getCoat() == DogCoat.SABLE, "a loaded corgi should keep its coat");

        // Born wild, each comes in one of its own coats.
        Set<DogCoat> collieCoats = new HashSet<>();
        for (int i = 0; i < 60; i++) {
            BorderCollieEntity collie = HerdingDogs.BORDER_COLLIE.get().create(level);
            collie.moveTo(helper.absolutePos(at), 0.0F, 0.0F);
            collie.finalizeSpawn(level, level.getCurrentDifficultyAt(helper.absolutePos(at)), MobSpawnType.NATURAL, null);
            collieCoats.add(collie.getCoat());
            CorgiEntity wildCorgi = HerdingDogs.CORGI.get().create(level);
            wildCorgi.moveTo(helper.absolutePos(at), 0.0F, 0.0F);
            wildCorgi.finalizeSpawn(level, level.getCurrentDifficultyAt(helper.absolutePos(at)), MobSpawnType.NATURAL, null);
            helper.assertTrue(wildCorgi.coats().contains(wildCorgi.getCoat()), "a wild corgi should wear a corgi's coat");
            helper.assertTrue(collie.coats().contains(collie.getCoat()), "a wild collie should wear a collie's coat");
        }
        helper.assertTrue(collieCoats.contains(DogCoat.BLACK_AND_WHITE) && collieCoats.contains(DogCoat.BLUE_MERLE),
                "wild collies should come in black and white and blue merle, came in " + collieCoats);
        helper.succeed();
    }

    // ---- the wild

    @GameTest(template = YARD, batch = BATCH)
    public static void herdingDogsLiveWildInTheirOwnCountry(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        for (var key : List.of(Biomes.WINDSWEPT_HILLS, Biomes.WINDSWEPT_GRAVELLY_HILLS, Biomes.WINDSWEPT_FOREST)) {
            helper.assertTrue(biomes.getHolderOrThrow(key).is(HerdingDogs.BORDER_COLLIES_SPAWN_IN), key.location() + " should be collie country");
            helper.assertTrue(spawns(biomes.getOrThrow(key), HerdingDogs.BORDER_COLLIE.get()), "collies should spawn in " + key.location());
        }
        for (var key : List.of(Biomes.FLOWER_FOREST, Biomes.FOREST, Biomes.BIRCH_FOREST)) {
            helper.assertTrue(biomes.getHolderOrThrow(key).is(HerdingDogs.CORGIS_SPAWN_IN), key.location() + " should be corgi country");
            helper.assertTrue(spawns(biomes.getOrThrow(key), HerdingDogs.CORGI.get()), "corgis should spawn in " + key.location());
        }
        Biome desert = biomes.getOrThrow(Biomes.DESERT);
        helper.assertFalse(spawns(desert, HerdingDogs.BORDER_COLLIE.get()) || spawns(desert, HerdingDogs.CORGI.get()),
                "no herding dogs in the desert");
        var modifiers = helper.getLevel().registryAccess().registryOrThrow(NeoForgeRegistries.Keys.BIOME_MODIFIERS);
        helper.assertTrue(modifiers.containsKey(ReikosFarming.id("border_collie_spawns")) && modifiers.containsKey(ReikosFarming.id("corgi_spawns")),
                "the spawn biome modifiers should load");
        helper.succeed();
    }

    private static boolean spawns(Biome biome, EntityType<?> type) {
        for (MobSpawnSettings.SpawnerData spawner : biome.getMobSettings().getMobs(MobCategory.CREATURE).unwrap()) {
            if (spawner.type == type) {
                return true;
            }
        }
        return false;
    }

    // ---- helpers

    private static void ground(GameTestHelper helper) {
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.DIRT);
            }
        }
    }

    /** Fences the pen, with a shut oak gate on its east side and a Feeding Trough in the middle. */
    private static void pen(GameTestHelper helper) {
        List<BlockPos> fence = new ArrayList<>();
        for (int i = 0; i < PEN_SIZE; i++) {
            fence.add(PEN_CORNER.offset(i, 0, 0));
            fence.add(PEN_CORNER.offset(i, 0, PEN_SIZE - 1));
            fence.add(PEN_CORNER.offset(0, 0, i));
            fence.add(PEN_CORNER.offset(PEN_SIZE - 1, 0, i));
        }
        for (BlockPos pos : fence) {
            helper.setBlock(pos, pos.equals(GATE)
                    ? Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, Direction.EAST)
                    : Blocks.OAK_FENCE.defaultBlockState());
        }
        ServerLevel level = helper.getLevel();
        for (BlockPos pos : fence) {
            BlockPos at = helper.absolutePos(pos);
            level.setBlock(at, Block.updateFromNeighbourShapes(level.getBlockState(at), level, at), Block.UPDATE_CLIENTS);
        }
        helper.setBlock(TROUGH, Livestock.FEEDING_TROUGH.get());
    }

    /** A tame dog of {@code type}, told to work at {@code pos}, whose field is kept to this test's yard. */
    private static <T extends FarmDogEntity> T workingDog(GameTestHelper helper, EntityType<T> type, BlockPos pos, boolean freeWill) {
        T dog = freeWill ? helper.spawn(type, pos) : helper.spawnWithNoFreeWill(type, pos);
        dog.tame(helper.makeMockPlayer(GameType.SURVIVAL));
        dog.setFieldLimit(helper.getBounds());
        dog.setMode(FarmDogEntity.Mode.WORK);
        return dog;
    }
}
