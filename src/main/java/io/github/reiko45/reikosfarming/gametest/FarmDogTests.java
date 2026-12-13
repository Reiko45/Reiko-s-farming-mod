package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.hutch.RabbitHutchBlockEntity;
import io.github.reiko45.reikosfarming.hutch.RabbitHutches;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.dog.DogCoat;
import io.github.reiko45.reikosfarming.dog.FarmDogEntity;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.dog.Herding;
import io.github.reiko45.reikosfarming.dog.Pens;
import io.github.reiko45.reikosfarming.livestock.Livestock;
import io.github.reiko45.reikosfarming.smokehouse.Smokehouse;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Tests for the Farm Dog. They run on a 25 by 25 yard of dirt, in a batch of their own so working dogs don't scare
 * other tests' rabbits. Each working dog's field is kept to its own yard.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FarmDogTests {
    static final String YARD = "dog_yard";
    static final String BATCH = "farm_dog";
    private static final int SIZE = 25;
    /** The pen used by most tests: a fence from (1, 1) to (7, 7), its trough in the middle and its gate on the east side. */
    private static final BlockPos PEN_CORNER = new BlockPos(1, 1, 1);
    private static final int PEN_SIZE = 7;
    private static final BlockPos TROUGH = new BlockPos(4, 1, 4);
    private static final BlockPos GATE = new BlockPos(7, 1, 4);

    private FarmDogTests() {
    }

    // ---- herding

    @GameTest(template = YARD, batch = BATCH, timeoutTicks = 1200)
    public static void dogHerdsAStrayIntoThePenAndShutsTheGate(GameTestHelper helper) {
        ground(helper);
        pen(helper, PEN_CORNER, PEN_SIZE, GATE);
        Sheep stray = helper.spawn(EntityType.SHEEP, new BlockPos(18, 1, 5));
        FarmDogEntity dog = workingDog(helper, new BlockPos(20, 1, 15));

        helper.succeedWhen(() -> {
            Pens.Pen pen = Pens.penAt(helper.getLevel(), helper.absolutePos(TROUGH));
            helper.assertTrue(pen.fenced(), "the pen should be fenced in");
            helper.assertTrue(pen.contains(stray), "the dog should drive the sheep into the pen");
            helper.assertBlockState(GATE, state -> state.is(Blocks.OAK_FENCE_GATE) && !state.getValue(FenceGateBlock.OPEN),
                    () -> "the dog should shut the gate behind the sheep");
            helper.assertFalse(pen.contains(dog), "the dog should stay out of the pen");
        });
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void dogLeavesPennedAndShutInAnimalsAlone(GameTestHelper helper) {
        ground(helper);
        pen(helper, PEN_CORNER, PEN_SIZE, GATE);
        // A fenced paddock with no trough: whatever is in it is shut in, so not a stray either.
        BlockPos paddock = new BlockPos(1, 1, 15);
        pen(helper, paddock, 5, null);

        Sheep penned = helper.spawn(EntityType.SHEEP, TROUGH.east(2));
        PathfinderMob shutIn = helper.spawn(EntityType.COW, paddock.offset(2, 0, 2));
        Sheep onALead = helper.spawn(EntityType.SHEEP, new BlockPos(15, 1, 15));
        Sheep stray = helper.spawn(EntityType.SHEEP, new BlockPos(15, 1, 5));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        onALead.setLeashedTo(player, true);
        FarmDogEntity dog = workingDog(helper, new BlockPos(20, 1, 20));

        List<Pens.Pen> pens = dog.pens();
        helper.assertTrue(pens.size() == 1, "the dog should find the one pen with a trough, found " + pens.size());
        helper.assertTrue(pens.getFirst().gates().size() == 1, "the pen should have its one gate");
        helper.assertTrue(Pens.isShutIn(shutIn), "the cow in the paddock is shut in");
        helper.assertFalse(Pens.isShutIn(stray), "the sheep in the open is not shut in");
        List<PathfinderMob> strays = dog.strays(pens);
        helper.assertTrue(strays.contains(stray), "the sheep in the open is a stray");
        helper.assertFalse(strays.contains(penned), "a sheep in a pen is not a stray");
        helper.assertFalse(strays.contains(shutIn), "a cow shut in a paddock is not a stray");
        helper.assertFalse(strays.contains(onALead), "a sheep on a lead is not a stray");
        onALead.dropLeash(true, false);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void straysGoToThePenWithTheirOwnKind(GameTestHelper helper) {
        ground(helper);
        // Two open pens (troughs with no fence): one with a sheep in it, one with a cow, and an empty one far off.
        BlockPos cowTrough = new BlockPos(6, 1, 6);
        BlockPos sheepTrough = new BlockPos(18, 1, 6);
        BlockPos emptyTrough = new BlockPos(18, 1, 20);
        for (BlockPos trough : List.of(cowTrough, sheepTrough, emptyTrough)) {
            helper.setBlock(trough, Livestock.FEEDING_TROUGH.get());
        }
        helper.spawnWithNoFreeWill(EntityType.COW, cowTrough.east());
        helper.spawnWithNoFreeWill(EntityType.SHEEP, sheepTrough.east());
        ServerLevel level = helper.getLevel();
        List<Pens.Pen> pens = List.of(Pens.penAt(level, helper.absolutePos(cowTrough)), Pens.penAt(level, helper.absolutePos(sheepTrough)),
                Pens.penAt(level, helper.absolutePos(emptyTrough)));
        helper.assertFalse(pens.getFirst().fenced(), "a trough with no fence is an open pen");

        // A sheep by the cows' pen still goes to the sheep.
        Vec3 byTheCows = Vec3.atBottomCenterOf(helper.absolutePos(cowTrough.south(8)));
        helper.assertTrue(Pens.choosePen(level, EntityType.SHEEP, pens, byTheCows) == pens.get(1),
                "a sheep should go to the pen that already has sheep in it");
        // A pig, with no pen of its own kind, goes to the empty pen, however far.
        helper.assertTrue(Pens.choosePen(level, EntityType.PIG, pens, byTheCows) == pens.get(2),
                "a pig should go to the empty pen");
        helper.succeed();
    }

    // ---- pests

    @GameTest(template = YARD, batch = BATCH, timeoutTicks = 600)
    public static void dogSniffsBugsOffCropsButLeavesBlight(GameTestHelper helper) {
        if (!CropDiseases.enabled()) {
            helper.succeed(); // crop diseases are turned off in this world's config
            return;
        }
        ground(helper);
        ServerLevel level = helper.getLevel();
        BlockPos buggy = new BlockPos(12, 1, 4);
        BlockPos blighted = new BlockPos(14, 1, 4);
        plant(helper, buggy, ((CropBlock) Blocks.WHEAT).getStateForAge(3));
        plant(helper, blighted, ((CropBlock) Blocks.WHEAT).getStateForAge(3));
        helper.assertTrue(CropDiseases.infect(level, helper.absolutePos(buggy), Affliction.PESTS), "the wheat should catch pests");
        helper.assertTrue(CropDiseases.infect(level, helper.absolutePos(blighted), Affliction.BLIGHT), "the wheat should catch blight");
        FarmDogEntity dog = workingDog(helper, new BlockPos(12, 1, 16));
        helper.assertTrue(dog.buggyCrops().equals(List.of(helper.absolutePos(buggy))), "the dog should only go after the bugs");

        helper.succeedWhen(() -> {
            helper.assertTrue(CropDiseases.getAffliction(level, helper.absolutePos(buggy)) == null, "the dog should shoo the bugs away");
            helper.assertBlockState(buggy, state -> state.is(Blocks.WHEAT), () -> "the wheat should still be there");
            helper.assertTrue(CropDiseases.getAffliction(level, helper.absolutePos(blighted)) == Affliction.BLIGHT,
                    "blight is the Sprayer's job, not the dog's");
        });
    }

    @GameTest(template = YARD, batch = BATCH, timeoutTicks = 600)
    public static void dogBarksRabbitsOffTheCrops(GameTestHelper helper) {
        ground(helper);
        for (int x = 10; x <= 14; x++) {
            plant(helper, new BlockPos(x, 1, 4), ((CropBlock) Blocks.CARROTS).getStateForAge(7));
        }
        Rabbit rabbit = helper.spawn(EntityType.RABBIT, new BlockPos(12, 1, 5));
        rabbit.setVariant(Rabbit.Variant.BROWN);
        long start = helper.getLevel().getGameTime();
        FarmDogEntity dog = workingDog(helper, new BlockPos(12, 1, 13));
        helper.assertTrue(dog.pests(dog.pens()).contains(rabbit), "a wild rabbit in the crops is a pest");

        helper.succeedWhen(() -> helper.assertTrue(Herding.lastScared(rabbit) >= start, "the dog should chase the rabbit and bark at it"));
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void rabbitsKeptInAPenAreNotPests(GameTestHelper helper) {
        ground(helper);
        pen(helper, PEN_CORNER, PEN_SIZE, GATE);
        helper.setBlock(TROUGH, Livestock.FEEDING_TROUGH.get());
        Rabbit kept = helper.spawnWithNoFreeWill(EntityType.RABBIT, TROUGH.east(2));
        Rabbit wild = helper.spawnWithNoFreeWill(EntityType.RABBIT, new BlockPos(16, 1, 16));
        FarmDogEntity dog = workingDog(helper, new BlockPos(20, 1, 20));
        List<PathfinderMob> pests = dog.pests(dog.pens());
        helper.assertTrue(pests.contains(wild), "a wild rabbit is a pest");
        helper.assertFalse(pests.contains(kept), "a rabbit kept in a pen is livestock");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void rabbitsLivingAtAHutchAreNotPests(GameTestHelper helper) {
        ground(helper);
        helper.setBlock(new BlockPos(4, 1, 4), RabbitHutches.RABBIT_HUTCH.get());
        Rabbit kept = helper.spawnWithNoFreeWill(EntityType.RABBIT, new BlockPos(6, 1, 4));
        Rabbit wild = helper.spawnWithNoFreeWill(EntityType.RABBIT, new BlockPos(16, 1, 16));
        ((RabbitHutchBlockEntity) helper.getBlockEntity(new BlockPos(4, 1, 4))).keepRabbits(helper.getLevel());
        FarmDogEntity dog = workingDog(helper, new BlockPos(20, 1, 20));
        List<PathfinderMob> pests = dog.pests(dog.pens());
        helper.assertTrue(pests.contains(wild), "a wild rabbit is a pest");
        helper.assertFalse(pests.contains(kept), "a rabbit that lives at a Rabbit Hutch is livestock");
        helper.succeed();
    }

    // ---- owners

    @GameTest(template = YARD, batch = BATCH)
    public static void aBoneTamesAWildDog(GameTestHelper helper) {
        ground(helper);
        FarmDogEntity dog = helper.spawnWithNoFreeWill(FarmDogs.ENTITY.get(), new BlockPos(12, 1, 12));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BONE, 64));
        for (int i = 0; i < 64 && !dog.isTame(); i++) {
            dog.mobInteract(player, InteractionHand.MAIN_HAND);
        }
        helper.assertTrue(dog.isTame(), "a bone at a time should tame a wild dog");
        helper.assertTrue(dog.isOwnedBy(player), "the player who tamed it should own it");
        helper.assertTrue(dog.getMode() == FarmDogEntity.Mode.SIT && dog.isOrderedToSit(), "a newly tamed dog sits");
        helper.assertTrue(player.getMainHandItem().getCount() < 64, "taming should use up bones");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void rightClickingSwitchesStayFollowAndWork(GameTestHelper helper) {
        ground(helper);
        BlockPos spot = new BlockPos(12, 1, 12);
        FarmDogEntity dog = helper.spawnWithNoFreeWill(FarmDogs.ENTITY.get(), spot);
        Player owner = helper.makeMockPlayer(GameType.SURVIVAL);
        Player stranger = helper.makeMockPlayer(GameType.SURVIVAL);
        dog.tame(owner);
        dog.setMode(FarmDogEntity.Mode.SIT);

        dog.mobInteract(stranger, InteractionHand.MAIN_HAND);
        helper.assertTrue(dog.getMode() == FarmDogEntity.Mode.SIT, "only its owner can tell it what to do");
        dog.mobInteract(owner, InteractionHand.MAIN_HAND);
        helper.assertTrue(dog.getMode() == FarmDogEntity.Mode.FOLLOW && !dog.isOrderedToSit(), "the first click: follow");
        dog.mobInteract(owner, InteractionHand.MAIN_HAND);
        helper.assertTrue(dog.getMode() == FarmDogEntity.Mode.WORK && dog.isWorking(), "the second click: work");
        helper.assertTrue(helper.absolutePos(spot).equals(dog.getHome()), "it works the field round where it was told");
        owner.setShiftKeyDown(true);
        dog.mobInteract(owner, InteractionHand.MAIN_HAND);
        helper.assertTrue(dog.getMode() == FarmDogEntity.Mode.WORK, "sneaking and clicking only asks how the farm is doing");
        owner.setShiftKeyDown(false);
        dog.mobInteract(owner, InteractionHand.MAIN_HAND);
        helper.assertTrue(dog.getMode() == FarmDogEntity.Mode.SIT && dog.isOrderedToSit(), "the third click: stay");
        helper.assertFalse(dog.isWorking(), "a sitting dog doesn't work");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void aDogOnALeadStopsWorkAndMovesItsSpot(GameTestHelper helper) {
        ground(helper);
        FarmDogEntity dog = workingDog(helper, new BlockPos(5, 1, 5));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        dog.setLeashedTo(player, true);
        helper.assertFalse(dog.isWorking(), "a dog on a lead doesn't work");
        BlockPos newSpot = new BlockPos(18, 1, 18);
        dog.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(newSpot)));
        dog.dropLeash(true, false);
        helper.assertTrue(dog.isWorking(), "off the lead it works again");
        helper.assertTrue(helper.absolutePos(newSpot).equals(dog.getHome()), "where the lead came off is its new spot");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void meatHealsItAndDyeColoursItsCollar(GameTestHelper helper) {
        ground(helper);
        FarmDogEntity dog = helper.spawnWithNoFreeWill(FarmDogs.ENTITY.get(), new BlockPos(12, 1, 12));
        Player owner = helper.makeMockPlayer(GameType.SURVIVAL);
        dog.tame(owner);
        helper.assertTrue(new ItemStack(Items.BEEF).is(FarmDogs.FOOD), "dogs eat raw meat");
        helper.assertTrue(new ItemStack(Smokehouse.SMOKED_HAM.get()).is(FarmDogs.FOOD), "dogs eat smoked meat");
        helper.assertFalse(new ItemStack(Items.WHEAT).is(FarmDogs.FOOD), "dogs don't eat wheat");

        dog.setHealth(5.0F);
        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COOKED_BEEF));
        dog.mobInteract(owner, InteractionHand.MAIN_HAND);
        helper.assertTrue(dog.getHealth() > 5.0F, "meat should heal it");
        helper.assertTrue(owner.getMainHandItem().isEmpty(), "the meat should be eaten");

        owner.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BLUE_DYE));
        dog.mobInteract(owner, InteractionHand.MAIN_HAND);
        helper.assertTrue(dog.getCollarColor() == DyeColor.BLUE, "dye should colour its collar");
        helper.assertTrue(dog.getMode() == FarmDogEntity.Mode.SIT, "feeding and dyeing it shouldn't change what it's doing");
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH, timeoutTicks = 400)
    public static void tameDogsHavePuppiesTheirOwnerKeeps(GameTestHelper helper) {
        ground(helper);
        Player owner = helper.makeMockPlayer(GameType.SURVIVAL);
        FarmDogEntity mum = helper.spawn(FarmDogs.ENTITY.get(), new BlockPos(11, 1, 12));
        FarmDogEntity dad = helper.spawn(FarmDogs.ENTITY.get(), new BlockPos(13, 1, 12));
        mum.setCoat(DogCoat.RED_AND_WHITE);
        dad.setCoat(DogCoat.TRICOLOUR);
        for (FarmDogEntity parent : List.of(mum, dad)) {
            parent.tame(owner);
            parent.setMode(FarmDogEntity.Mode.FOLLOW);
            parent.setInLove(owner);
        }

        helper.succeedWhen(() -> {
            List<FarmDogEntity> puppies = helper.getLevel().getEntitiesOfClass(FarmDogEntity.class, mum.getBoundingBox().inflate(8.0),
                    FarmDogEntity::isBaby);
            helper.assertTrue(puppies.size() == 1, "the two dogs should have a puppy");
            FarmDogEntity puppy = puppies.getFirst();
            helper.assertTrue(puppy.isTame() && owner.getUUID().equals(puppy.getOwnerUUID()), "the puppy should be the owner's");
            helper.assertTrue(puppy.getCoat() == DogCoat.RED_AND_WHITE || puppy.getCoat() == DogCoat.TRICOLOUR,
                    "the puppy should take after a parent");
            helper.assertFalse(puppy.isWorking(), "a puppy is too young to work");
        });
    }

    // ---- the wild

    @GameTest(template = YARD, batch = BATCH)
    public static void farmDogsLiveWildInPlainsAndMeadows(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        for (var key : List.of(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.MEADOW)) {
            var biome = biomes.getHolderOrThrow(key);
            helper.assertTrue(biome.is(FarmDogs.SPAWNS_IN), key.location() + " should be in the farm dog biome tag");
            helper.assertTrue(spawnsFarmDogs(biome.value()), "farm dogs should spawn in " + key.location());
        }
        helper.assertFalse(spawnsFarmDogs(biomes.getOrThrow(Biomes.DESERT)), "farm dogs shouldn't spawn in the desert");
        helper.assertTrue(helper.getLevel().registryAccess().registryOrThrow(NeoForgeRegistries.Keys.BIOME_MODIFIERS)
                .containsKey(ReikosFarming.id("farm_dog_spawns")), "the spawn biome modifier should load");
        helper.succeed();
    }

    private static boolean spawnsFarmDogs(Biome biome) {
        for (MobSpawnSettings.SpawnerData spawner : biome.getMobSettings().getMobs(MobCategory.CREATURE).unwrap()) {
            if (spawner.type == FarmDogs.ENTITY.get()) {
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

    private static void plant(GameTestHelper helper, BlockPos pos, BlockState crop) {
        helper.setBlock(pos.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
        helper.setBlock(pos, crop);
    }

    /**
     * Fences a square {@code size} blocks across from {@code corner}, with a shut oak gate at {@code gate} (in the east
     * or west side) if there is one, and a Feeding Trough in the middle when the square is the test's main pen.
     */
    private static void pen(GameTestHelper helper, BlockPos corner, int size, @Nullable BlockPos gate) {
        List<BlockPos> fence = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            fence.add(corner.offset(i, 0, 0));
            fence.add(corner.offset(i, 0, size - 1));
            fence.add(corner.offset(0, 0, i));
            fence.add(corner.offset(size - 1, 0, i));
        }
        for (BlockPos pos : fence) {
            helper.setBlock(pos, pos.equals(gate)
                    ? Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, Direction.EAST)
                    : Blocks.OAK_FENCE.defaultBlockState());
        }
        // Join the fence up, now all of it is there.
        ServerLevel level = helper.getLevel();
        for (BlockPos pos : fence) {
            BlockPos at = helper.absolutePos(pos);
            level.setBlock(at, Block.updateFromNeighbourShapes(level.getBlockState(at), level, at), Block.UPDATE_CLIENTS);
        }
        if (corner.equals(PEN_CORNER)) {
            helper.setBlock(TROUGH, Livestock.FEEDING_TROUGH.get());
        }
    }

    /** A tame Farm Dog, told to work at {@code pos}, whose field is kept to this test's yard. */
    private static FarmDogEntity workingDog(GameTestHelper helper, BlockPos pos) {
        FarmDogEntity dog = helper.spawn(FarmDogs.ENTITY.get(), pos);
        dog.tame(helper.makeMockPlayer(GameType.SURVIVAL));
        dog.setFieldLimit(helper.getBounds());
        dog.setMode(FarmDogEntity.Mode.WORK);
        return dog;
    }
}
