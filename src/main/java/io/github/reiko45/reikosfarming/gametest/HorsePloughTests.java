package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.PlowTests.FIELD;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.leather.Harnesses;
import io.github.reiko45.reikosfarming.leather.Leatherwork;
import io.github.reiko45.reikosfarming.plough.HorsePloughEntity;
import io.github.reiko45.reikosfarming.plough.HorsePloughs;
import io.github.reiko45.reikosfarming.smithy.ForgeBlockEntity;
import io.github.reiko45.reikosfarming.tractor.AttachmentHitching;
import io.github.reiko45.reikosfarming.wagon.FarmWagonEntity;
import io.github.reiko45.reikosfarming.wagon.FarmWagons;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the Horse Plough, on the plow's field (9 wide, 22 long), laid with grass. The horse has no mind of its own here: it's walked
 * down the field (+z) by moving it a quarter block a tick, as a rider would. Facing down the field, the plough's right is -x.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HorsePloughTests {
    private static final double LINE_X = 4.5;
    private static final double STEP = 0.25;

    private HorsePloughTests() {
    }

    @GameTest(template = FIELD)
    public static void ridingUpToAPloughHitchesItTippedUp(GameTestHelper helper) {
        lawn(helper);
        Horse horse = horse(helper, 12.5);
        HorsePloughEntity plough = park(helper, 9.5);
        Player rider = ride(helper, horse);

        rider.interactOn(plough, InteractionHand.MAIN_HAND);
        helper.assertTrue(plough.isHitchedTo(horse), "right-clicking it from the saddle should hitch it");
        helper.assertTrue(HorsePloughEntity.of(horse) == plough, "the horse should know its plough");
        helper.assertFalse(plough.isLowered(), "it should come along tipped up, not ploughing the way to the field");
        helper.assertTrue(plough.getYRot() == horse.yBodyRot, "it should start out straight behind");
        helper.assertTrue(plough.getZ() < horse.getZ() - 2.0, "it should be behind the horse, on its traces");
        rider.stopRiding();
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void ploughItemHitchesStraightToAHorseButNotAFoal(GameTestHelper helper) {
        lawn(helper);
        Horse horse = horse(helper, 12.5);
        Player player = player(helper, 14.5);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HorsePloughs.ITEM.get()));
        player.interactOn(horse, InteractionHand.MAIN_HAND);
        helper.assertTrue(HorsePloughEntity.of(horse) != null, "right-clicking a horse with the plough should hitch one on");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the plough item should be used up");
        helper.assertFalse(horse.isVehicle(), "the player shouldn't have mounted the horse");
        helper.assertFalse(HorsePloughs.hitch(horse, player, new ItemStack(HorsePloughs.ITEM.get())), "a horse pulls one plough at a time");

        Horse foal = horse(helper, 18.5);
        foal.setAge(-24000);
        helper.assertFalse(HorsePloughs.hitch(foal, player, new ItemStack(HorsePloughs.ITEM.get())), "a foal is too young to pull a plough");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void anAnimalPullsAPloughOrAWagonNotBoth(GameTestHelper helper) {
        lawn(helper);
        Player player = player(helper, 14.5);
        Horse ploughing = horse(helper, 6.5);
        hitch(helper, ploughing);
        helper.assertFalse(FarmWagons.hitch(ploughing, player, new ItemStack(FarmWagons.ITEM.get())),
                "a horse at the plough can't take a wagon too");

        Horse hauling = horse(helper, 16.5);
        helper.assertTrue(FarmWagons.hitch(hauling, player, new ItemStack(FarmWagons.ITEM.get())), "the wagon should hitch");
        helper.assertFalse(HorsePloughs.hitch(hauling, player, new ItemStack(HorsePloughs.ITEM.get())),
                "a horse in a wagon's shafts can't take a plough too");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void shareInTheGroundPloughsTwoRows(GameTestHelper helper) {
        lawn(helper);
        Horse horse = horse(helper, 4.5);
        HorsePloughEntity plough = hitch(helper, horse);
        Player rider = ride(helper, horse);
        AttachmentHitching.toggleFromSeat(rider);
        helper.assertTrue(plough.isLowered(), "the driver's key should set the share in the ground");

        helper.startSequence()
                .thenExecuteFor(40, () -> walk(horse, 0.0F))
                .thenExecute(() -> {
                    // The share started at z 1.55 and went 10 blocks: the row it's in (x 4) and the one to its right (x 3).
                    for (int z = 2; z <= 11; z++) {
                        helper.assertBlockPresent(Blocks.FARMLAND, new BlockPos(4, 0, z));
                        helper.assertBlockPresent(Blocks.FARMLAND, new BlockPos(3, 0, z));
                        helper.assertBlockPresent(Blocks.GRASS_BLOCK, new BlockPos(5, 0, z));
                        helper.assertBlockPresent(Blocks.GRASS_BLOCK, new BlockPos(2, 0, z));
                    }
                    helper.assertBlockPresent(Blocks.GRASS_BLOCK, new BlockPos(4, 0, 14));
                    helper.assertTrue(plough.toItem().getDamageValue() >= 20, "every block ploughed wears the share");
                    helper.assertTrue(HorsePloughs.isPloughing(horse), "the horse is hard at work");
                    rider.stopRiding();
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void tippedUpOrUndrivenItLeavesTheGroundAlone(GameTestHelper helper) {
        lawn(helper);
        Horse tipped = horse(helper, 4.5);
        HorsePloughEntity up = hitch(helper, tipped);
        Player rider = ride(helper, tipped);
        Horse alone = new HorseAt(helper, 7.5, 4.5).horse;
        HorsePloughEntity unled = hitch(helper, alone);
        unled.setLowered(true);
        helper.startSequence()
                .thenExecuteFor(40, () -> {
                    walk(tipped, 0.0F);
                    walk(alone, 0.0F);
                })
                .thenExecute(() -> {
                    helper.assertFalse(up.isLowered(), "still tipped up");
                    for (int x = 0; x < 9; x++) {
                        for (int z = 0; z < 22; z++) {
                            helper.assertBlockNotPresent(Blocks.FARMLAND, new BlockPos(x, 0, z));
                        }
                    }
                    rider.stopRiding();
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void ploughTurnsGrassUnderButGoesRoundCrops(GameTestHelper helper) {
        lawn(helper);
        // In the plough's way: wheat on farmland, grass and a poppy to plough under, a sapling and a stone to leave be.
        helper.setBlock(new BlockPos(4, 0, 6), Blocks.FARMLAND);
        helper.setBlock(new BlockPos(4, 1, 6), ((CropBlock) Blocks.WHEAT).getStateForAge(3));
        helper.setBlock(new BlockPos(4, 1, 7), Blocks.SHORT_GRASS);
        helper.setBlock(new BlockPos(3, 1, 7), Blocks.POPPY);
        helper.setBlock(new BlockPos(4, 1, 8), Blocks.OAK_SAPLING);
        helper.setBlock(new BlockPos(3, 0, 8), Blocks.STONE);
        Horse horse = horse(helper, 4.5);
        HorsePloughEntity plough = hitch(helper, horse);
        Player leader = player(helper, 8.5);
        horse.setLeashedTo(leader, true);
        plough.setLowered(true);

        helper.startSequence()
                .thenExecuteFor(36, () -> {
                    walk(horse, 0.0F);
                    leader.moveTo(leader.getX(), leader.getY(), leader.getZ() + STEP);
                })
                .thenExecute(() -> {
                    helper.assertBlockPresent(Blocks.WHEAT, new BlockPos(4, 1, 6));
                    helper.assertBlockPresent(Blocks.AIR, new BlockPos(4, 1, 7));
                    helper.assertBlockPresent(Blocks.FARMLAND, new BlockPos(4, 0, 7));
                    helper.assertBlockPresent(Blocks.AIR, new BlockPos(3, 1, 7));
                    helper.assertBlockPresent(Blocks.FARMLAND, new BlockPos(3, 0, 7));
                    helper.assertBlockPresent(Blocks.OAK_SAPLING, new BlockPos(4, 1, 8));
                    helper.assertBlockPresent(Blocks.GRASS_BLOCK, new BlockPos(4, 0, 8));
                    helper.assertBlockPresent(Blocks.STONE, new BlockPos(3, 0, 8));
                    helper.assertBlockPresent(Blocks.FARMLAND, new BlockPos(4, 0, 9));
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void aBluntShareStopsAndIronMendsIt(GameTestHelper helper) {
        lawn(helper);
        Horse horse = horse(helper, 4.5);
        Player player = player(helper, 2.0);
        ItemStack worn = new ItemStack(HorsePloughs.ITEM.get());
        worn.setDamageValue(worn.getMaxDamage() - 3);
        helper.assertTrue(HorsePloughs.hitch(horse, player, worn), "the plough should hitch");
        HorsePloughEntity plough = HorsePloughEntity.of(horse);
        Player rider = ride(helper, horse);
        plough.setLowered(true);

        helper.startSequence()
                .thenExecuteFor(40, () -> walk(horse, 0.0F))
                .thenExecute(() -> {
                    int ploughed = 0;
                    for (int x = 0; x < 9; x++) {
                        for (int z = 0; z < 22; z++) {
                            if (helper.getBlockState(new BlockPos(x, 0, z)).is(Blocks.FARMLAND)) {
                                ploughed++;
                            }
                        }
                    }
                    helper.assertValueEqual(ploughed, 3, "blocks a share with 3 left in it ploughs");
                    helper.assertTrue(plough.isBlunt(), "and then it's blunt");
                    rider.stopRiding();
                    Player picker = player(helper, 1.0);
                    picker.setShiftKeyDown(true);
                    picker.interactOn(plough, InteractionHand.MAIN_HAND);
                    helper.assertFalse(plough.isHitched(), "sneak-right-clicking should unhitch it");
                    picker.interactOn(plough, InteractionHand.MAIN_HAND);
                    helper.assertTrue(plough.isRemoved(), "and again picks it up");
                    ItemStack item = picker.getInventory().items.stream().filter(stack -> stack.is(HorsePloughs.ITEM.get())).findFirst()
                            .orElse(ItemStack.EMPTY);
                    helper.assertValueEqual(item.getDamageValue(), item.getMaxDamage(), "the item keeps its blunt share");
                    helper.assertTrue(ForgeBlockEntity.canRepair(item, new ItemStack(Items.IRON_INGOT)), "a Blacksmith's Forge mends it with iron");
                    helper.assertTrue(item.getItem().isValidRepairItem(item, new ItemStack(Items.IRON_INGOT)), "so does an anvil");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void theHorseLeansIntoTheTracesWithTheShareIn(GameTestHelper helper) {
        lawn(helper);
        Horse horse = horse(helper, 4.5);
        HorsePloughEntity plough = hitch(helper, horse);
        Player player = player(helper, 2.0);
        AttributeInstance speed = horse.getAttribute(Attributes.MOVEMENT_SPEED);
        horse.setData(Leatherwork.HARNESSED, true);
        Harnesses.updatePulling(horse);
        helper.assertTrue(speed.hasModifier(Harnesses.PULLING), "a harness helps a horse pull a plough too");

        player.interactOn(plough, InteractionHand.MAIN_HAND);
        helper.assertTrue(plough.isLowered(), "right-clicking a hitched plough sets the share in the ground");
        helper.startSequence()
                .thenExecuteAfter(2, () -> {
                    helper.assertTrue(speed.hasModifier(HorsePloughs.DRAG), "with the share in, the horse goes slower");
                    helper.assertTrue(Mth.equal(speed.getModifier(HorsePloughs.DRAG).amount(), -HorsePloughs.drag()), "by horsePloughDrag");
                    player.interactOn(plough, InteractionHand.MAIN_HAND);
                    helper.assertFalse(plough.isLowered(), "and again tips it up");
                })
                .thenExecuteAfter(2, () -> {
                    helper.assertFalse(speed.hasModifier(HorsePloughs.DRAG), "tipped up, it walks at its own pace");
                    plough.setLowered(true);
                })
                .thenExecuteAfter(2, () -> {
                    helper.assertTrue(speed.hasModifier(HorsePloughs.DRAG), "share back in");
                    plough.unhitch();
                    helper.assertFalse(speed.hasModifier(HorsePloughs.DRAG), "unhitched, it walks at its own pace");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void ploughFollowsRoundABendAndIsLeftWhenItsHorseIsGone(GameTestHelper helper) {
        lawn(helper);
        // Starting by the east edge, the bend and the straight after it keep horse and plough on the field. Off its edge they can be
        // in a chunk the test doesn't keep ticking (it depends where the test is placed), and a plough there stops following.
        Horse horse = new HorseAt(helper, 7.5, 4.5).horse;
        HorsePloughEntity plough = hitch(helper, horse);
        helper.startSequence()
                .thenExecuteFor(15, () -> walk(horse, 4.0F))
                .thenExecuteFor(20, () -> walk(horse, 0.0F))
                .thenExecute(() -> {
                    helper.assertTrue(Math.abs(Mth.wrapDegrees(plough.getYRot() - horse.yBodyRot)) < 5.0F,
                            "going straight on, it should straighten up behind the horse: " + plough.getYRot() + " vs " + horse.yBodyRot);
                    Vec3 nose = HorsePloughEntity.noseFor(FarmWagonEntity.hitchPoint(horse, 1.0F), horse.yBodyRot);
                    helper.assertTrue(plough.nose().distanceTo(new Vec3(nose.x, plough.getY(), nose.z)) < 1.0E-6, "its nose is on the traces");
                    horse.discard();
                })
                .thenWaitUntil(() -> {
                    helper.assertFalse(plough.isRemoved(), "it should stay where it is");
                    helper.assertFalse(plough.isHitched(), "with its horse gone it should be left parked");
                })
                .thenSucceed();
    }

    // ---- helpers

    /** Lays grass over the field (its template is empty). */
    private static void lawn(GameTestHelper helper) {
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 22; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.GRASS_BLOCK);
            }
        }
    }

    /** A tame, saddled horse on the line down the field at {@code z}, facing down it (+z), with its AI off. */
    private static Horse horse(GameTestHelper helper, double z) {
        return new HorseAt(helper, z).horse;
    }

    /** A tame, saddled horse at {@code x}, {@code z}, facing down the field (+z), with its AI off. */
    private static final class HorseAt {
        final Horse horse;

        HorseAt(GameTestHelper helper, double z) {
            this(helper, LINE_X, z);
        }

        HorseAt(GameTestHelper helper, double x, double z) {
            horse = helper.spawn(EntityType.HORSE, new Vec3(x, 1.0, z));
            horse.setNoAi(true);
            horse.setTamed(true);
            horse.equipSaddle(new ItemStack(Items.SADDLE), null);
            face(horse, 0.0F);
        }
    }

    private static void face(Horse horse, float yaw) {
        horse.setYRot(yaw);
        horse.yRotO = yaw;
        horse.yBodyRot = yaw;
        horse.yBodyRotO = yaw;
        horse.setYHeadRot(yaw);
    }

    /** Walks the horse a step on, turning {@code turn} degrees first. */
    private static void walk(Horse horse, float turn) {
        float yaw = horse.yBodyRot + turn;
        face(horse, yaw);
        Vec3 step = FarmWagonEntity.forward(yaw).scale(STEP);
        horse.setPos(horse.getX() + step.x, horse.getY(), horse.getZ() + step.z);
    }

    /** A plough set down on the line at {@code z}, its nose pointing down the field (+z). */
    private static HorsePloughEntity park(GameTestHelper helper, double z) {
        HorsePloughEntity plough = HorsePloughs.ENTITY.get().create(helper.getLevel());
        Vec3 at = helper.absoluteVec(new Vec3(LINE_X, 1.0, z));
        plough.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(plough);
        return plough;
    }

    /** A plough hitched to {@code horse} straight from the item. */
    private static HorsePloughEntity hitch(GameTestHelper helper, Horse horse) {
        Player player = player(helper, 2.0);
        helper.assertTrue(HorsePloughs.hitch(horse, player, new ItemStack(HorsePloughs.ITEM.get())), "the plough should hitch");
        HorsePloughEntity plough = HorsePloughEntity.of(horse);
        helper.assertTrue(plough != null, "the horse should have a plough");
        return plough;
    }

    /** A player standing beside the line at {@code z}. */
    private static Player player(GameTestHelper helper, double z) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 at = helper.absoluteVec(new Vec3(LINE_X + 2.0, 1.0, z));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        return player;
    }

    private static Player ride(GameTestHelper helper, Horse horse) {
        Player rider = player(helper, 2.0);
        rider.startRiding(horse, true);
        helper.assertTrue(rider.getVehicle() == horse, "the player should be riding the horse");
        return rider;
    }
}
