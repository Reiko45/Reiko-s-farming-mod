package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.PlowTests.FIELD;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.leather.Harnesses;
import io.github.reiko45.reikosfarming.leather.Leatherwork;
import io.github.reiko45.reikosfarming.plough.HorseHarrowEntity;
import io.github.reiko45.reikosfarming.plough.HorseHarrows;
import io.github.reiko45.reikosfarming.plough.HorseImplementEntity;
import io.github.reiko45.reikosfarming.plough.HorseImplements;
import io.github.reiko45.reikosfarming.plough.HorsePloughs;
import io.github.reiko45.reikosfarming.plough.HorseSeederEntity;
import io.github.reiko45.reikosfarming.plough.HorseSeeders;
import io.github.reiko45.reikosfarming.soil.SoilReport;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.tractor.AttachmentHitching;
import io.github.reiko45.reikosfarming.wagon.FarmWagonEntity;
import io.github.reiko45.reikosfarming.wagon.FarmWagons;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the Horse Harrow and Horse Seeder, on the plow's field (9 wide, 22 long), laid with wet farmland. As in
 * {@link HorsePloughTests}, the horse is walked down the field (+z) a quarter block a tick; facing down the field, a tool's right
 * is -x, so a three-row strip down the middle line (x 4.5) is x 3, 4 and 5.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HorseHarrowSeederTests {
    private static final double LINE_X = 4.5;
    private static final double STEP = 0.25;

    private HorseHarrowSeederTests() {
    }

    @GameTest(template = FIELD)
    public static void harrowBreaksBareFarmlandIntoASeedbedThreeRowsWide(GameTestHelper helper) {
        field(helper);
        // Wheat already up in the middle row: the harrow rides over it.
        helper.setBlock(new BlockPos(4, 1, 7), ((CropBlock) Blocks.WHEAT).getStateForAge(2));
        Horse horse = horse(helper, 4.5);
        HorseHarrowEntity harrow = (HorseHarrowEntity) hitch(helper, horse, HorseHarrows.ITEM.get());
        Player rider = ride(helper, horse);
        helper.assertFalse(harrow.isLowered(), "it should come along with its tines laid back");
        AttachmentHitching.toggleFromSeat(rider);
        helper.assertTrue(harrow.isLowered(), "the driver's key should stand its tines up");

        helper.startSequence()
                .thenExecuteFor(40, () -> walk(horse))
                .thenExecute(() -> {
                    for (int z = 3; z <= 10; z++) {
                        for (int x = 3; x <= 5; x++) {
                            if (x != 4 || z != 7) {
                                helper.assertTrue(seedbed(helper, x, z), "harrowed to a seedbed at " + x + ", " + z);
                            }
                        }
                        helper.assertFalse(seedbed(helper, 2, z), "the row beyond its right edge is left alone");
                        helper.assertFalse(seedbed(helper, 6, z), "the row beyond its left edge is left alone");
                    }
                    helper.assertBlockPresent(Blocks.WHEAT, new BlockPos(4, 1, 7));
                    helper.assertFalse(seedbed(helper, 4, 7), "the wheat already growing is ridden over");
                    helper.assertFalse(seedbed(helper, 4, 16), "nor further than it went");
                    helper.assertTrue(HorseImplements.isHardAtWork(horse), "dragging a harrow is hard work");
                    rider.stopRiding();
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void tinesLaidBackOrNobodyDrivingItLeavesTheGroundAlone(GameTestHelper helper) {
        field(helper);
        Horse laidBack = horse(helper, 4.5);
        hitch(helper, laidBack, HorseHarrows.ITEM.get());
        Player rider = ride(helper, laidBack);
        Horse alone = horse(helper, 1.5, 4.5);
        HorseImplementEntity undriven = hitch(helper, alone, HorseHarrows.ITEM.get());
        undriven.setLowered(true);
        helper.startSequence()
                .thenExecuteFor(40, () -> {
                    walk(laidBack);
                    walk(alone);
                })
                .thenExecute(() -> {
                    for (int x = 0; x < 9; x++) {
                        for (int z = 0; z < 22; z++) {
                            helper.assertFalse(seedbed(helper, x, z), "nothing harrowed at " + x + ", " + z);
                        }
                    }
                    rider.stopRiding();
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void aSeedbedHelpsTheNextCropGrowUntilItIsHarvested(GameTestHelper helper) {
        field(helper);
        BlockPos crop = new BlockPos(4, 1, 4);
        BlockPos soil = helper.absolutePos(crop.below());
        BlockPos plain = new BlockPos(6, 1, 4);
        helper.setBlock(crop, ((CropBlock) Blocks.WHEAT).getStateForAge(1));
        helper.setBlock(plain, ((CropBlock) Blocks.WHEAT).getStateForAge(1));
        HorseHarrows.makeSeedbed(helper.getLevel(), soil);
        helper.assertTrue(HorseHarrows.isSeedbed(helper.getLevel(), soil), "the farmland should be a seedbed");
        helper.assertTrue(mentions(SoilReport.describe(helper.getLevel(), soil), "soil.reikosfarming.seedbed"),
                "the soil report should say it's harrowed");

        int grown = 0;
        int plainGrown = 0;
        int tries = 400;
        for (int i = 0; i < tries; i++) {
            if (grows(helper, crop)) {
                grown++;
            }
            if (grows(helper, plain)) {
                plainGrown++;
            }
        }
        double share = (double) grown / tries;
        helper.assertTrue(Math.abs(share - HorseHarrows.seedbedGrowth()) < 0.1,
                "a crop on a seedbed should get seedbedGrowthChance of extra growth, got " + share);
        helper.assertValueEqual(plainGrown, 0, "a crop on plain farmland gets none");

        Soils.useHarvest(helper.getLevel(), soil, ((CropBlock) Blocks.WHEAT).getStateForAge(7));
        helper.assertFalse(HorseHarrows.isSeedbed(helper.getLevel(), soil), "harvesting the crop uses the seedbed up");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void seederSowsThreeRowsFromItsBox(GameTestHelper helper) {
        field(helper);
        Horse horse = horse(helper, 4.5);
        HorseSeederEntity seeder = (HorseSeederEntity) hitch(helper, horse, HorseSeeders.ITEM.get());
        seeder.box().setItem(0, new ItemStack(Items.WHEAT_SEEDS, 64));
        Player rider = ride(helper, horse);
        AttachmentHitching.toggleFromSeat(rider);
        helper.assertTrue(seeder.isLowered(), "the driver's key should lower its openers");
        helper.assertFalse(HorseImplements.isHardAtWork(horse), "a seeder rolls on its wheels: no harder than a wagon");

        helper.startSequence()
                .thenExecuteFor(40, () -> walk(horse))
                .thenExecute(() -> {
                    int sown = 0;
                    for (int x = 0; x < 9; x++) {
                        for (int z = 0; z < 22; z++) {
                            if (helper.getBlockState(new BlockPos(x, 1, z)).is(Blocks.WHEAT)) {
                                sown++;
                                helper.assertTrue(x >= 3 && x <= 5, "only three rows sown, not x " + x);
                            }
                        }
                    }
                    for (int z = 3; z <= 10; z++) {
                        for (int x = 3; x <= 5; x++) {
                            helper.assertBlockPresent(Blocks.WHEAT, new BlockPos(x, 1, z));
                        }
                    }
                    helper.assertValueEqual(seeder.box().getItem(0).getCount(), 64 - sown, "a seed for every plant");
                    rider.stopRiding();
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void anEmptySeederSowsNothing(GameTestHelper helper) {
        field(helper);
        Horse horse = horse(helper, 4.5);
        HorseSeederEntity seeder = (HorseSeederEntity) hitch(helper, horse, HorseSeeders.ITEM.get());
        Player rider = ride(helper, horse);
        seeder.setLowered(true);
        helper.startSequence()
                .thenExecuteFor(30, () -> walk(horse))
                .thenExecute(() -> {
                    for (int x = 0; x < 9; x++) {
                        for (int z = 0; z < 22; z++) {
                            helper.assertBlockPresent(Blocks.AIR, new BlockPos(x, 1, z));
                        }
                    }
                    rider.stopRiding();
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void seedsGoInByHandAndStayInThePickedUpSeeder(GameTestHelper helper) {
        field(helper);
        Horse horse = horse(helper, 12.5);
        HorseSeederEntity seeder = (HorseSeederEntity) hitch(helper, horse, HorseSeeders.ITEM.get());
        Player player = player(helper, 6.0);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT_SEEDS, 40));
        player.interactOn(seeder, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "right-clicking it with seeds tips them all in");
        helper.assertFalse(seeder.isLowered(), "and doesn't lower it");
        helper.assertValueEqual(seeder.box().countItem(Items.WHEAT_SEEDS), 40, "seeds in the box");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIRT, 8));
        helper.assertFalse(seeder.box().canPlaceItem(0, player.getMainHandItem()), "the box only takes seeds");

        player.setShiftKeyDown(true);
        player.interactOn(seeder, InteractionHand.MAIN_HAND);
        helper.assertFalse(seeder.isHitched(), "sneak-right-clicking should unhitch it");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.interactOn(seeder, InteractionHand.MAIN_HAND);
        helper.assertTrue(seeder.isRemoved(), "and again picks it up");
        ItemStack item = player.getInventory().items.stream().filter(stack -> stack.is(HorseSeeders.ITEM.get())).findFirst()
                .orElse(ItemStack.EMPTY);
        helper.assertFalse(item.isEmpty(), "the seeder should be in the player's inventory");
        int kept = item.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyStream()
                .mapToInt(ItemStack::getCount).sum();
        helper.assertValueEqual(kept, 40, "the item keeps the seeds");

        player.setShiftKeyDown(false);
        player.setItemInHand(InteractionHand.MAIN_HAND, item);
        player.interactOn(horse, InteractionHand.MAIN_HAND);
        HorseSeederEntity again = HorseSeederEntity.of(horse);
        helper.assertTrue(again != null, "the seeder item hitches straight to the horse");
        helper.assertValueEqual(again.box().countItem(Items.WHEAT_SEEDS), 40, "with its seeds back in the box");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void aHorsePullsOneToolAtATime(GameTestHelper helper) {
        field(helper);
        Player player = player(helper, 14.5);
        Horse harrowing = horse(helper, 6.5);
        hitch(helper, harrowing, HorseHarrows.ITEM.get());
        helper.assertFalse(HorseImplements.hitch(harrowing, player, new ItemStack(HorseSeeders.ITEM.get())),
                "a horse at the harrow can't take a seeder too");
        helper.assertFalse(HorsePloughs.hitch(harrowing, player, new ItemStack(HorsePloughs.ITEM.get())),
                "nor a plough");
        helper.assertFalse(FarmWagons.hitch(harrowing, player, new ItemStack(FarmWagons.ITEM.get())), "nor a wagon");

        Horse hauling = horse(helper, 16.5);
        helper.assertTrue(FarmWagons.hitch(hauling, player, new ItemStack(FarmWagons.ITEM.get())), "the wagon should hitch");
        helper.assertFalse(HorseImplements.hitch(hauling, player, new ItemStack(HorseHarrows.ITEM.get())),
                "a horse in a wagon's shafts can't take a harrow");

        Horse foal = horse(helper, 19.5);
        foal.setAge(-24000);
        helper.assertFalse(HorseImplements.hitch(foal, player, new ItemStack(HorseSeeders.ITEM.get())), "a foal is too young");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void theHorseSlowsAWhileAtWorkAndAHarnessHelps(GameTestHelper helper) {
        field(helper);
        Horse horse = horse(helper, 4.5);
        HorseImplementEntity seeder = hitch(helper, horse, HorseSeeders.ITEM.get());
        Player player = player(helper, 2.0);
        AttributeInstance speed = horse.getAttribute(Attributes.MOVEMENT_SPEED);
        horse.setData(Leatherwork.HARNESSED, true);
        Harnesses.updatePulling(horse);
        helper.assertTrue(speed.hasModifier(Harnesses.PULLING), "a harness helps a horse pull a seeder too");
        player.interactOn(seeder, InteractionHand.MAIN_HAND);
        helper.assertTrue(seeder.isLowered(), "right-clicking a hitched seeder lowers its openers");

        helper.startSequence()
                .thenExecuteAfter(2, () -> {
                    helper.assertTrue(Mth.equal(speed.getModifier(HorsePloughs.DRAG).amount(), -HorseSeeders.drag()),
                            "with its openers down, it goes horseSeederDrag slower");
                    seeder.unhitch();
                    helper.assertFalse(speed.hasModifier(HorsePloughs.DRAG), "unhitched, it walks at its own pace");
                    HorseImplementEntity harrow = hitch(helper, horse, HorseHarrows.ITEM.get());
                    harrow.setLowered(true);
                })
                .thenExecuteAfter(2, () -> helper.assertTrue(
                        Mth.equal(speed.getModifier(HorsePloughs.DRAG).amount(), -HorseHarrows.drag()),
                        "with a harrow's tines up, horseHarrowDrag slower"))
                .thenSucceed();
    }

    // ---- helpers

    /** Lays wet farmland over the field (its template is empty), so it doesn't dry out while a test runs. */
    private static void field(GameTestHelper helper) {
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 22; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
            }
        }
    }

    private static boolean seedbed(GameTestHelper helper, int x, int z) {
        return HorseHarrows.isSeedbed(helper.getLevel(), helper.absolutePos(new BlockPos(x, 0, z)));
    }

    /** Whether the harrow's growth hook makes the crop at {@code crop} grow when it otherwise wouldn't. */
    private static boolean grows(GameTestHelper helper, BlockPos crop) {
        BlockPos pos = helper.absolutePos(crop);
        CropGrowEvent.Pre event = new CropGrowEvent.Pre(helper.getLevel(), pos, helper.getLevel().getBlockState(pos));
        HorseHarrows.onCropGrow(event);
        return event.getResult() == CropGrowEvent.Pre.Result.GROW;
    }

    /** Whether {@code component}, or anything in it, is the translation {@code key}. */
    private static boolean mentions(Component component, String key) {
        if (component.getContents() instanceof TranslatableContents translatable && translatable.getKey().equals(key)) {
            return true;
        }
        return component.getSiblings().stream().anyMatch(sibling -> mentions(sibling, key));
    }

    /** A tame, saddled horse on the line down the field at {@code z}, facing down it (+z), with its AI off. */
    private static Horse horse(GameTestHelper helper, double z) {
        return horse(helper, LINE_X, z);
    }

    private static Horse horse(GameTestHelper helper, double x, double z) {
        Horse horse = helper.spawn(EntityType.HORSE, new Vec3(x, 1.0, z));
        horse.setNoAi(true);
        horse.setTamed(true);
        horse.equipSaddle(new ItemStack(Items.SADDLE), null);
        horse.setYRot(0.0F);
        horse.yRotO = 0.0F;
        horse.yBodyRot = 0.0F;
        horse.yBodyRotO = 0.0F;
        horse.setYHeadRot(0.0F);
        return horse;
    }

    /** Walks the horse a step on down the field. */
    private static void walk(Horse horse) {
        Vec3 step = FarmWagonEntity.forward(horse.yBodyRot).scale(STEP);
        horse.setPos(horse.getX() + step.x, horse.getY(), horse.getZ() + step.z);
    }

    /** The tool {@code item} makes, hitched to {@code horse} straight from the item. */
    private static HorseImplementEntity hitch(GameTestHelper helper, Horse horse, net.minecraft.world.item.Item item) {
        Player player = player(helper, 2.0);
        helper.assertTrue(HorseImplements.hitch(horse, player, new ItemStack(item)), "the tool should hitch");
        HorseImplementEntity tool = HorseImplementEntity.pulledBy(horse);
        helper.assertTrue(tool != null && tool.toItem().is(item), "the horse should have the tool");
        return tool;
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
