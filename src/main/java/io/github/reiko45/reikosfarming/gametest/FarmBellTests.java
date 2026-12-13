package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bell.BellCall;
import io.github.reiko45.reikosfarming.bell.FarmBellBlock;
import io.github.reiko45.reikosfarming.bell.FarmBells;
import io.github.reiko45.reikosfarming.dog.FarmDogEntity;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.golem.FarmGolemEntity;
import io.github.reiko45.reikosfarming.golem.FarmGolems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the Farm Bell. They run on the Farm Dog's 25 by 25 yard, each in a batch of its own: a bell is heard 32
 * blocks off, so it would call the golems and dogs of tests running beside it. Tests that ring it straight call
 * {@link FarmBells#ring} with their own space.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FarmBellTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final int SIZE = 25;
    private static final BlockPos BELL = new BlockPos(12, 1, 12);

    private FarmBellTests() {
    }

    @GameTest(template = YARD, batch = "farm_bell_calls")
    public static void oneRingCallsEveryoneHomeAndTheNextSendsThemToWork(GameTestHelper helper) {
        ground(helper);
        helper.setBlock(BELL, FarmBells.FARM_BELL.get());
        FarmGolemEntity golem = golem(helper, new BlockPos(4, 1, 4), false);
        BlockPos spot = new BlockPos(20, 1, 20);
        FarmDogEntity dog = workingDog(helper, spot, helper.makeMockPlayer(GameType.SURVIVAL), false);
        AABB area = helper.getBounds();

        helper.assertTrue(FarmBells.nextCall(helper.getLevel(), area) == BellCall.HOME, "with helpers at work, a ring calls them home");
        FarmBells.Ringing home = ring(helper, null);
        helper.assertTrue(home.call() == BellCall.HOME && home.golems() == 1 && home.dogs() == 1,
                "the golem and the dog should hear the call home: " + home);
        helper.assertTrue(golem.isResting(), "the golem should rest");
        helper.assertTrue(dog.getMode() == FarmDogEntity.Mode.HOME && !dog.isWorking(), "the dog should go home, " + dog.getMode());

        helper.assertTrue(FarmBells.nextCall(helper.getLevel(), area) == BellCall.WORK, "with everyone home, a ring sends them to work");
        FarmBells.Ringing work = ring(helper, null);
        helper.assertTrue(work.call() == BellCall.WORK, "the second ring should send them to work");
        helper.assertFalse(golem.isResting(), "the golem should go back to work");
        helper.assertTrue(dog.getMode() == FarmDogEntity.Mode.WORK && dog.isWorking(), "the dog should go back to work");
        helper.assertTrue(helper.absolutePos(spot).equals(dog.getHome()), "the dog should work its own spot again, not the bell's");
        discard(golem, dog);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = "farm_bell_golem", timeoutTicks = 600)
    public static void aGolemCalledHomeUnloadsAndPicksNothing(GameTestHelper helper) {
        ground(helper);
        BlockPos home = new BlockPos(12, 1, 12);
        BlockPos chest = new BlockPos(12, 1, 15);
        BlockPos crop = new BlockPos(5, 1, 5);
        helper.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH));
        helper.setBlock(crop.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
        CropBlock wheat = (CropBlock) Blocks.WHEAT;
        helper.setBlock(crop, wheat.getStateForAge(wheat.getMaxAge()));
        FarmGolemEntity golem = golem(helper, home, true);
        golem.basket().addItem(new ItemStack(Items.CARROT, 12));

        ring(helper, BellCall.HOME);
        helper.assertTrue(golem.isResting(), "the golem should rest");
        helper.runAfterDelay(300, () -> {
            helper.assertTrue(golem.basket().isEmpty(), "called home, the golem should still take its harvest to the chest");
            ChestBlockEntity box = helper.getBlockEntity(chest);
            helper.assertTrue(box.countItem(Items.CARROT) == 12, "the carrots should be in the chest");
            helper.assertTrue(wheat.isMaxAge(helper.getBlockState(crop)), "a resting golem shouldn't pick the ripe wheat");
            helper.assertTrue(golem.distanceToSqr(Vec3.atBottomCenterOf(helper.absolutePos(home))) <= 4.5 * 4.5,
                    "it should wait by its home");
            // Sent back to work, it picks the wheat.
            ring(helper, BellCall.WORK);
            helper.succeedWhen(() -> {
                helper.assertFalse(wheat.isMaxAge(helper.getBlockState(crop)), "back at work, the golem should pick the wheat");
                discard(golem);
            });
        });
    }

    @GameTest(template = YARD, batch = "farm_bell_dog", timeoutTicks = 800)
    public static void aDogCalledHomeWalksToItsSpotAndSits(GameTestHelper helper) {
        ground(helper);
        BlockPos spot = new BlockPos(5, 1, 5);
        Player owner = helper.makeMockPlayer(GameType.SURVIVAL);
        FarmDogEntity dog = workingDog(helper, spot, owner, true);
        dog.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(19, 1, 19))));

        ring(helper, BellCall.HOME);
        helper.succeedWhen(() -> {
            helper.assertTrue(dog.isAtHome(), "the dog should walk back to its spot");
            helper.assertTrue(dog.isOrderedToSit() && dog.isInSittingPose(), "home, it should sit down");
            helper.assertFalse(dog.isWorking(), "it doesn't work while home");
            // Its owner can still call it to follow.
            dog.mobInteract(owner, InteractionHand.MAIN_HAND);
            helper.assertTrue(dog.getMode() == FarmDogEntity.Mode.FOLLOW && !dog.isOrderedToSit(), "a click from home: follow");
            discard(dog);
        });
    }

    @GameTest(template = YARD, batch = "farm_bell_redstone")
    public static void redstonePowerSendsThemToWorkAndCallsThemHome(GameTestHelper helper) {
        ground(helper);
        helper.setBlock(BELL, FarmBells.FARM_BELL.get());
        FarmGolemEntity golem = golem(helper, new BlockPos(4, 1, 4), false);
        golem.callHome();

        helper.setBlock(BELL.east(), Blocks.REDSTONE_BLOCK);
        helper.assertBlockProperty(BELL, FarmBellBlock.POWERED, true);
        helper.assertFalse(golem.isResting(), "power coming on should send the golem to work");
        helper.setBlock(BELL.east(), Blocks.AIR);
        helper.assertBlockProperty(BELL, FarmBellBlock.POWERED, false);
        helper.assertTrue(golem.isResting(), "power going off should call the golem home");
        discard(golem);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = "farm_bell_ignored")
    public static void wildDogsAndHelpersOnALeadDontAnswer(GameTestHelper helper) {
        ground(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        FarmGolemEntity leashed = golem(helper, new BlockPos(4, 1, 4), false);
        leashed.setLeashedTo(player, true);
        FarmDogEntity wild = helper.spawnWithNoFreeWill(FarmDogs.ENTITY.get(), new BlockPos(20, 1, 20));

        FarmBells.Ringing ringing = ring(helper, BellCall.HOME);
        helper.assertFalse(ringing.heard(), "nobody should answer: " + ringing);
        helper.assertFalse(leashed.isResting(), "a golem on a lead doesn't hear the bell");
        helper.assertFalse(wild.isTame() || wild.getMode() == FarmDogEntity.Mode.HOME, "a wild dog doesn't answer");
        helper.assertTrue(ringing.message().getString().contains(String.valueOf(FarmBells.radius())), "it should say nobody heard");
        leashed.dropLeash(true, false);
        discard(leashed, wild);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = "farm_bell_hand")
    public static void rightClickingTheBellRingsIt(GameTestHelper helper) {
        ground(helper);
        helper.setBlock(BELL, FarmBells.FARM_BELL.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT));
        FarmGolemEntity golem = golem(helper, new BlockPos(6, 1, 6), false);
        BlockPos bell = helper.absolutePos(BELL);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(bell), Direction.NORTH, bell, false);

        helper.getBlockState(BELL).useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        helper.getBlockState(BELL).useWithoutItem(helper.getLevel(), player, hit);
        helper.assertTrue(golem.isResting(), "ringing the bell by hand should call the working golem home");
        discard(golem);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = "farm_bell_saved")
    public static void aRestingGolemAndAHomeDogStaySoWhenLoaded(GameTestHelper helper) {
        ground(helper);
        FarmGolemEntity golem = golem(helper, new BlockPos(4, 1, 4), false);
        FarmDogEntity dog = workingDog(helper, new BlockPos(20, 1, 20), helper.makeMockPlayer(GameType.SURVIVAL), false);
        golem.callHome();
        dog.callHome();

        FarmGolemEntity loadedGolem = FarmGolems.ENTITY.get().create(helper.getLevel());
        loadedGolem.load(golem.saveWithoutId(new CompoundTag()));
        helper.assertTrue(loadedGolem.isResting(), "a resting golem should still rest once loaded");
        FarmDogEntity loadedDog = FarmDogs.ENTITY.get().create(helper.getLevel());
        loadedDog.load(dog.saveWithoutId(new CompoundTag()));
        helper.assertTrue(loadedDog.getMode() == FarmDogEntity.Mode.HOME, "a dog called home should still be home once loaded");
        discard(golem, dog, loadedGolem, loadedDog);
        helper.succeed();
    }

    private static FarmBells.Ringing ring(GameTestHelper helper, BellCall call) {
        return FarmBells.ring(helper.getLevel(), helper.absolutePos(BELL), call, helper.getBounds());
    }

    private static void ground(GameTestHelper helper) {
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.DIRT);
            }
        }
    }

    private static FarmGolemEntity golem(GameTestHelper helper, BlockPos home, boolean freeWill) {
        FarmGolemEntity golem = freeWill ? helper.spawn(FarmGolems.ENTITY.get(), home) : helper.spawnWithNoFreeWill(FarmGolems.ENTITY.get(), home);
        golem.setHome(helper.absolutePos(home));
        return golem;
    }

    private static FarmDogEntity workingDog(GameTestHelper helper, BlockPos pos, Player owner, boolean freeWill) {
        FarmDogEntity dog = freeWill ? helper.spawn(FarmDogs.ENTITY.get(), pos) : helper.spawnWithNoFreeWill(FarmDogs.ENTITY.get(), pos);
        dog.tame(owner);
        dog.setFieldLimit(helper.getBounds());
        dog.setMode(FarmDogEntity.Mode.WORK);
        return dog;
    }

    private static void discard(Entity... entities) {
        for (Entity entity : entities) {
            entity.discard();
        }
    }
}
