package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.ShoreYard.MIDNIGHT;
import static io.github.reiko45.reikosfarming.gametest.ShoreYard.NOON;
import static io.github.reiko45.reikosfarming.gametest.ShoreYard.YARD;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.critter.NightCritters;
import io.github.reiko45.reikosfarming.critter.RaccoonEntity;
import io.github.reiko45.reikosfarming.dog.BloodhoundEntity;
import io.github.reiko45.reikosfarming.dog.DogCoat;
import io.github.reiko45.reikosfarming.dog.DogWhistleItem;
import io.github.reiko45.reikosfarming.dog.FarmDogEntity;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.dog.GreatPyreneesEntity;
import io.github.reiko45.reikosfarming.dog.JackRussellEntity;
import io.github.reiko45.reikosfarming.dog.Scent;
import io.github.reiko45.reikosfarming.dog.ScentRagItem;
import io.github.reiko45.reikosfarming.dog.WorkingDogs;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.mice.MouseEntity;
import io.github.reiko45.reikosfarming.mole.MoleEntity;
import io.github.reiko45.reikosfarming.mole.Moles;
import io.github.reiko45.reikosfarming.predator.CoyoteEntity;
import io.github.reiko45.reikosfarming.predator.Predators;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the working dogs: a Great Pyrenees that hunters won't touch its herd for, that lies down with it, moves on with it, barks a
 * coyote off and bites a wolf; a Jack Russell that catches the mouse and digs out the mole; and a Bloodhound that tracks down the very
 * animal a Scent Rag was rubbed on, and wakes the raccoon. And the Dog Whistle.
 *
 * <p>They run in the 25 by 25 dog yard under the open sky. Each test that waits for a dog to do something is a batch of its own.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WorkingDogTests {
    private static final String AT_ONCE = "working_dogs";
    private static final BlockPos MIDDLE = new BlockPos(12, 2, 12);
    private static long timeBefore;

    private WorkingDogTests() {
    }

    @BeforeBatch(batch = AT_ONCE)
    public static void byDay(ServerLevel level) {
        timeBefore = ShoreYard.setTime(level, NOON);
    }

    @AfterBatch(batch = AT_ONCE)
    public static void afterTheDay(ServerLevel level) {
        ShoreYard.setTime(level, timeBefore);
    }

    // ---- Great Pyrenees

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void huntersLeaveAGuardedHerdAlone(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        Sheep sheep = helper.spawnWithNoFreeWill(EntityType.SHEEP, MIDDLE);
        Wolf wolf = helper.spawnWithNoFreeWill(EntityType.WOLF, MIDDLE.offset(6, 0, 0));
        helper.assertTrue(Predators.isFairGame(sheep), "nobody's minding it");
        wolf.setTarget(sheep);
        helper.assertTrue(wolf.getTarget() == sheep, "so the wolf's after it");
        wolf.setTarget(null);

        GreatPyreneesEntity dog = working(helper, WorkingDogs.GREAT_PYRENEES.get(), MIDDLE.offset(-4, 0, 0), false);
        helper.assertTrue(WorkingDogs.isGuarded(sheep) && !Predators.isFairGame(sheep), "with the dog there, it's no longer fair game");
        wolf.setTarget(sheep);
        helper.assertTrue(wolf.getTarget() == null, "and the wolf thinks better of it");
        helper.assertTrue(dog.herd().equals(List.of(sheep)), "the sheep's its herd: " + dog.herd());
        ShoreYard.assertSays(helper, dog.status(), "dog.reikosfarming.status.guardian", "it says whom it's looking after");

        dog.setMode(FarmDogEntity.Mode.SIT);
        helper.assertTrue(!WorkingDogs.isGuarded(sheep), "told to stay, it isn't minding anything");
        dog.setMode(FarmDogEntity.Mode.WORK);
        dog.discard();
        helper.assertTrue(!WorkingDogs.isGuarded(sheep), "nor is one that isn't there");
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aGuardianMovesOnWithItsHerd(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        GreatPyreneesEntity dog = working(helper, WorkingDogs.GREAT_PYRENEES.get(), new BlockPos(3, 2, 12), false);
        dog.setOnGround(true);
        helper.assertTrue(!dog.followHerd(), "there's no herd to follow");
        BlockPos before = dog.getHome();
        for (int z = 10; z <= 14; z += 2) {
            helper.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(18, 2, z));
        }
        helper.assertTrue(dog.followHerd(), "the flock has moved on");
        helper.assertTrue(Objects.equals(dog.getHome(), helper.absolutePos(new BlockPos(18, 2, 12))), "so has its spot, to the middle of them: from " + before + " to " + dog.getHome());
        helper.assertTrue(!dog.followHerd(), "that will do");
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = "working_dogs_coyote", timeoutTicks = 800, skyAccess = true)
    public static void aGuardianBarksACoyoteOff(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, MIDNIGHT);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        Sheep lamb = helper.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(5, 2, 12));
        lamb.setBaby(true);
        GreatPyreneesEntity dog = working(helper, WorkingDogs.GREAT_PYRENEES.get(), new BlockPos(7, 2, 12), true);
        CoyoteEntity coyote = helper.spawnWithNoFreeWill(Predators.COYOTE.get(), new BlockPos(20, 2, 12));
        helper.succeedWhen(() -> {
            helper.assertTrue(dog.seenOff() == 1 && coyote.isSeenOff(), "it should have seen the coyote off: " + PlainsYard.doing(helper, dog));
            helper.assertTrue(PlainsYard.unhurt(coyote) && lamb.isAlive(), "barking was enough");
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = "working_dogs_wolf", timeoutTicks = 800, skyAccess = true)
    public static void aWolfHasToBeBitten(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, NOON);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        GreatPyreneesEntity dog = working(helper, WorkingDogs.GREAT_PYRENEES.get(), new BlockPos(7, 2, 12), true);
        Wolf wolf = helper.spawnWithNoFreeWill(EntityType.WOLF, new BlockPos(18, 2, 12));
        helper.succeedWhen(() -> {
            helper.assertTrue(dog.seenOff() == 1, "it should have seen the wolf off: " + PlainsYard.doing(helper, dog));
            helper.assertTrue(wolf.getHealth() < wolf.getMaxHealth(), "a wolf doesn't run from a bark");
            helper.assertTrue(WorkingDogs.isSeenOff(wolf), "it does now");
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = "working_dogs_lie_down", timeoutTicks = 1200, skyAccess = true)
    public static void aGuardianLiesDownAmongTheSheep(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, NOON);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        Sheep sheep = helper.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(15, 2, 12));
        GreatPyreneesEntity dog = working(helper, WorkingDogs.GREAT_PYRENEES.get(), new BlockPos(8, 2, 12), true);
        helper.succeedWhen(() -> {
            helper.assertTrue(dog.isLyingDown() && dog.distanceTo(sheep) < 5.0F, "it should be lying down by the sheep: " + PlainsYard.doing(helper, dog));
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    // ---- Jack Russells

    @GameTest(template = YARD, batch = "working_dogs_mouse", timeoutTicks = 800, skyAccess = true)
    public static void aTerrierCatchesTheMouse(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, NOON);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        JackRussellEntity dog = working(helper, WorkingDogs.JACK_RUSSELL.get(), new BlockPos(7, 2, 12), true);
        MouseEntity mouse = helper.spawnWithNoFreeWill(Mice.ENTITY.get(), new BlockPos(17, 2, 12));
        ShoreYard.assertSays(helper, dog.status(), "dog.reikosfarming.status.terrier.busy", "it knows there's a mouse");
        helper.succeedWhen(() -> {
            helper.assertTrue(dog.caught() == 1 && !mouse.isAlive(), "it should have caught the mouse: " + PlainsYard.doing(helper, dog));
            ShoreYard.assertSays(helper, dog.status(), "dog.reikosfarming.status.terrier", "and there's nothing more about");
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = "working_dogs_mole", timeoutTicks = 1200, skyAccess = true)
    public static void aTerrierDigsOutTheMole(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, NOON);
        ShoreYard.land(helper, Blocks.DIRT);
        MoleEntity mole = helper.spawnWithNoFreeWill(Moles.ENTITY.get(), new BlockPos(16, 2, 12));
        mole.setCoat(MoleEntity.Coat.VELVET);
        helper.assertTrue(mole.burrow(), "the mole digs in");
        JackRussellEntity dog = working(helper, WorkingDogs.JACK_RUSSELL.get(), new BlockPos(8, 2, 12), true);
        boolean[] dug = {false};
        helper.onEachTick(() -> dug[0] |= dog.isDigging());
        helper.succeedWhen(() -> {
            helper.assertTrue(dog.molesDugOut() == 1 && mole.isRemoved(), "the mole should be off to find another field: " + PlainsYard.doing(helper, dog));
            helper.assertTrue(dug[0] && dog.caught() == 0, "it had to dig for it, and it did it no harm");
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aTerrierLeavesMolesBeIfThatsSwitchedOff(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.DIRT);
        JackRussellEntity dog = working(helper, WorkingDogs.JACK_RUSSELL.get(), MIDDLE, false);
        MoleEntity mole = helper.spawnWithNoFreeWill(Moles.ENTITY.get(), MIDDLE.offset(3, 0, 0));
        MouseEntity pet = helper.spawnWithNoFreeWill(Mice.ENTITY.get(), MIDDLE.offset(0, 0, 3));
        pet.setCustomName(Component.literal("Gus"));
        helper.assertTrue(dog.vermin().equals(List.of(mole)), "it's after the mole, and leaves a mouse with a name alone: " + dog.vermin());
        Config.TERRIERS_DIG_OUT_MOLES.set(false);
        try {
            helper.assertTrue(dog.vermin().isEmpty(), "with that off, not the mole either");
        } finally {
            Config.TERRIERS_DIG_OUT_MOLES.set(true);
        }
        BlockPos store = helper.absolutePos(MIDDLE.offset(4, 0, 0));
        helper.assertTrue(WorkingDogs.terrierWatches(helper.getLevel(), store), "a store here is in its care");
        dog.setMode(FarmDogEntity.Mode.FOLLOW);
        helper.assertTrue(!WorkingDogs.terrierWatches(helper.getLevel(), store), "but not while it's off with its owner");
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- Bloodhounds

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aBloodhoundTakesUpTheScentItsGiven(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BloodhoundEntity hound = helper.spawnWithNoFreeWill(WorkingDogs.BLOODHOUND.get(), MIDDLE);
        hound.tame(player);
        Cow far = helper.spawnWithNoFreeWill(EntityType.COW, MIDDLE.offset(9, 0, 0));
        Cow near = helper.spawnWithNoFreeWill(EntityType.COW, MIDDLE.offset(3, 0, 0));
        Sheep sheep = helper.spawnWithNoFreeWill(EntityType.SHEEP, MIDDLE.offset(0, 0, 8));

        ItemStack rag = new ItemStack(WorkingDogs.SCENT_RAG.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, rag);
        player.interactOn(far, InteractionHand.MAIN_HAND);
        helper.assertTrue(ScentRagItem.scentOn(rag) != null && ScentRagItem.scentOn(rag).animal().equals(far.getUUID()), "the rag smells of that cow now");
        player.interactOn(hound, InteractionHand.MAIN_HAND);
        helper.assertTrue(hound.isOnTrail() && hound.quarry() == far, "and that's the one it's after, not the one that's nearer: " + hound.quarry());
        helper.assertTrue(hound.getMode() == FarmDogEntity.Mode.FOLLOW, "it's up and off");
        ShoreYard.assertSays(helper, hound.status(), "dog.reikosfarming.status.trail", "it says what it's after");

        hound.leaveTrail();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LEATHER));
        player.interactOn(hound, InteractionHand.MAIN_HAND);
        helper.assertTrue(hound.quarry() == near, "leather could be any cow's, so it goes for the nearest");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LIME_WOOL));
        player.interactOn(hound, InteractionHand.MAIN_HAND);
        helper.assertTrue(hound.quarry() == sheep, "and wool of any colour is a sheep's");
        hound.leaveTrail();

        int range = Config.BLOODHOUND_RANGE.get();
        Config.BLOODHOUND_RANGE.set(16);
        try {
            helper.assertTrue(hound.trackingRange() == 16, "it can follow a trail as far as the settings say, " + hound.trackingRange());
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.HONEYCOMB));
            player.interactOn(hound, InteractionHand.MAIN_HAND);
            helper.assertTrue(!hound.isOnTrail(), "there isn't a bee anywhere near");
        } finally {
            Config.BLOODHOUND_RANGE.set(range);
        }
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = "working_dogs_trail", timeoutTicks = 1200, skyAccess = true)
    public static void aBloodhoundFindsTheLostSheep(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, NOON);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        // A wall between them, with a way round it.
        for (int z = 6; z < ShoreYard.SIZE; z++) {
            for (int y = 2; y <= 4; y++) {
                helper.setBlock(new BlockPos(13, y, z), Blocks.COBBLESTONE);
            }
        }
        ServerPlayer owner = WetlandBirdTests.present(helper, 12.0, 11.0);
        BloodhoundEntity hound = helper.spawn(WorkingDogs.BLOODHOUND.get(), new BlockPos(6, 2, 16));
        hound.tame(owner);
        Sheep sheep = helper.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(20, 2, 17));
        helper.assertTrue(hound.track(Scent.of(sheep)) == sheep, "it has the scent");
        helper.succeedWhen(() -> {
            helper.assertTrue(hound.found() == 1 && !hound.isOnTrail(), "it should have found the sheep: " + PlainsYard.doing(helper, hound));
            helper.assertTrue(sheep.hasEffect(MobEffects.GLOWING) && hound.distanceTo(sheep) < 8.0F, "and there it is, for all to see");
            WetlandBirdTests.gone(level, owner);
            clearWalls(helper);
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = "working_dogs_raccoon", timeoutTicks = 800, skyAccess = true)
    public static void aBloodhoundAtWorkWakesTheRaccoon(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long before = ShoreYard.setTime(level, NOON);
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        BloodhoundEntity hound = working(helper, WorkingDogs.BLOODHOUND.get(), new BlockPos(7, 2, 12), true);
        RaccoonEntity raccoon = helper.spawnWithNoFreeWill(NightCritters.RACCOON.get(), new BlockPos(18, 2, 12));
        raccoon.setAsleep(true);
        helper.succeedWhen(() -> {
            helper.assertTrue(raccoon.isFleeing() && !raccoon.isAsleep(), "it should be up and running: " + PlainsYard.doing(helper, hound));
            helper.assertTrue(PlainsYard.unhurt(raccoon), "none the worse for it");
            ShoreYard.setTime(level, before);
            ShoreYard.cleanUp(helper);
        });
    }

    // ---- All of them

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void yourDogsComeToTheWhistleAndNobodyElses(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        Player player = PlainsYard.playerAt(helper, MIDDLE.getBottomCenter(), GameType.SURVIVAL);
        Player neighbour = helper.makeMockPlayer(GameType.SURVIVAL);
        GreatPyreneesEntity dog = working(helper, WorkingDogs.GREAT_PYRENEES.get(), MIDDLE.offset(5, 0, 0), false);
        dog.tame(player);
        FarmDogEntity theirs = helper.spawnWithNoFreeWill(FarmDogs.ENTITY.get(), MIDDLE.offset(-5, 0, 0));
        theirs.tame(neighbour);
        theirs.setMode(FarmDogEntity.Mode.SIT);
        Wolf wolf = helper.spawnWithNoFreeWill(EntityType.WOLF, MIDDLE.offset(0, 0, 5));
        wolf.tame(player);
        wolf.setOrderedToSit(true);

        List<TamableAnimal> heard = DogWhistleItem.blow(helper.getLevel(), player, false);
        helper.assertTrue(heard.size() == 2 && heard.contains(dog) && heard.contains(wolf), "yours hear it, " + heard);
        helper.assertTrue(dog.getMode() == FarmDogEntity.Mode.FOLLOW && !wolf.isOrderedToSit(), "and come");
        helper.assertTrue(theirs.getMode() == FarmDogEntity.Mode.SIT, "the neighbour's stays where it is");
        DogWhistleItem.blow(helper.getLevel(), player, true);
        helper.assertTrue(dog.getMode() == FarmDogEntity.Mode.SIT && wolf.isOrderedToSit(), "the other note, and they stay");
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = AT_ONCE, skyAccess = true)
    public static void aWorkingDogsPupsTakeAfterItAndHaveTheirCoats(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.GRASS_BLOCK);
        ServerLevel level = helper.getLevel();
        for (var type : List.<EntityType<? extends FarmDogEntity>>of(WorkingDogs.GREAT_PYRENEES.get(), WorkingDogs.JACK_RUSSELL.get(), WorkingDogs.BLOODHOUND.get())) {
            FarmDogEntity one = helper.spawnWithNoFreeWill(type, MIDDLE);
            FarmDogEntity other = helper.spawnWithNoFreeWill(type, MIDDLE.offset(2, 0, 0));
            helper.assertTrue(one.coats().contains(one.getCoat()), "it comes in one of its breed's coats: " + one.getCoat());
            String folder = EntityType.getKey(type).getPath();
            for (DogCoat coat : one.coats()) {
                String texture = "/assets/" + ReikosFarming.MOD_ID + "/textures/entity/" + folder + "/" + coat.getSerializedName() + ".png";
                helper.assertTrue(ReikosFarming.class.getResource(texture) != null, "there's no " + texture);
            }
            var pup = one.getBreedOffspring(level, other);
            helper.assertTrue(pup instanceof FarmDogEntity puppy && puppy.getType() == type && (puppy.getCoat() == one.getCoat() || puppy.getCoat() == other.getCoat()),
                    "their pup takes after one of them: " + pup);
            one.discard();
            other.discard();
        }
        ShoreYard.cleanUp(helper);
        helper.succeed();
    }

    // ---- helpers

    /** A tame dog at work at {@code pos}, whose field is kept to this test's yard. */
    private static <T extends FarmDogEntity> T working(GameTestHelper helper, EntityType<T> type, BlockPos pos, boolean freeWill) {
        T dog = freeWill ? helper.spawn(type, pos) : helper.spawnWithNoFreeWill(type, pos);
        dog.tame(helper.makeMockPlayer(GameType.SURVIVAL));
        dog.setFieldLimit(helper.getBounds());
        dog.setMode(FarmDogEntity.Mode.WORK);
        return dog;
    }

    private static void clearWalls(GameTestHelper helper) {
        BlockPos.betweenClosed(new BlockPos(0, 2, 0), new BlockPos(ShoreYard.SIZE - 1, 5, ShoreYard.SIZE - 1)).forEach(pos -> helper.setBlock(pos, Blocks.AIR));
    }
}
