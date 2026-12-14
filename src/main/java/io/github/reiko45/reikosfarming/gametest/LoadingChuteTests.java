package io.github.reiko45.reikosfarming.gametest;

import com.reiko.cars.registry.ModEntities;
import com.reiko.cars.trailer.Livestock;
import com.reiko.cars.trailer.TrailerEntity;
import com.reiko.cars.trailer.TrailerType;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.chute.LoadingChuteBlock;
import io.github.reiko45.reikosfarming.chute.LoadingChuteBlockEntity;
import io.github.reiko45.reikosfarming.chute.LoadingChutes;
import io.github.reiko45.reikosfarming.dog.Pens;
import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.goose.Geese;
import io.github.reiko45.reikosfarming.livestock.FeedingTroughBlockEntity;
import io.github.reiko45.reikosfarming.quail.Quails;
import io.github.reiko45.reikosfarming.turkey.Turkeys;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for the Loading Chute and the farm animals that ride in Reiko's Car Mod's Livestock Trailer. They run on a 25 by 25
 * yard of dirt, in a batch of their own, each with a fenced pen whose east side has the chute in it, its mouth facing east,
 * and the trailer (when there is one) standing east of it with its back to the mouth.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LoadingChuteTests {
    private static final String YARD = "dog_yard";
    private static final String BATCH = "loading_chute";
    private static final int SIZE = 25;
    /** The pen: a fence from (1, 1) to (7, 7), with the chute in the middle of its east side. */
    private static final BlockPos PEN_CORNER = new BlockPos(1, 1, 1);
    private static final int PEN_SIZE = 7;
    private static final BlockPos CHUTE = new BlockPos(7, 1, 4);
    private static final BlockPos BACK = CHUTE.west();
    /** Inside the pen, away from the chute. */
    private static final BlockPos FAR_CORNER = new BlockPos(3, 1, 3);

    private LoadingChuteTests() {
    }

    // ---- the car mod's trailer

    @GameTest(template = YARD, batch = BATCH)
    public static void farmAnimalsRideInTheCarModsTrailer(GameTestHelper helper) {
        ground(helper);
        TrailerEntity trailer = trailerAt(helper, 0.75, Direction.EAST.toYRot());
        List<EntityType<? extends Mob>> kinds = List.of(Ducks.ENTITY.get(), Turkeys.ENTITY.get(), Geese.ENTITY.get(), Quails.ENTITY.get(),
                EntityType.RABBIT);
        for (EntityType<? extends Mob> kind : kinds) {
            Mob animal = helper.spawn(kind, new BlockPos(20, 1, 20));
            helper.assertTrue(Livestock.is(animal), kind.getDescriptionId() + " should count as livestock");
            helper.assertTrue(Livestock.load(trailer, animal), kind.getDescriptionId() + " should get on the trailer");
            helper.assertTrue(animal.getVehicle() == trailer, kind.getDescriptionId() + " should ride in it");
        }
        helper.assertTrue(trailer.animals().size() == kinds.size(), "all five should be aboard");
        helper.succeed();
    }

    // ---- loading

    @GameTest(template = YARD, batch = BATCH, timeoutTicks = 700)
    public static void chuteLoadsThePenIntoTheTrailer(GameTestHelper helper) {
        ground(helper);
        pen(helper);
        TrailerEntity trailer = trailerAt(helper, 0.75, Direction.EAST.toYRot());
        List<Mob> penned = new ArrayList<>();
        penned.add(helper.spawn(EntityType.COW, FAR_CORNER));
        penned.add(helper.spawn(EntityType.COW, FAR_CORNER.south(2)));
        penned.add(helper.spawn(EntityType.SHEEP, FAR_CORNER.east(2)));
        penned.add(helper.spawn(EntityType.SHEEP, FAR_CORNER.north()));
        penned.add(helper.spawn(EntityType.PIG, FAR_CORNER.south()));
        Mob outside = helper.spawn(EntityType.COW, new BlockPos(3, 1, 12));
        LoadingChuteBlockEntity chute = chute(helper);

        helper.assertTrue(Pens.penFrom(helper.getLevel(), helper.absolutePos(BACK), LoadingChuteBlockEntity.radius()).fenced(),
                "the chute should close the pen in like the rest of the fence");
        helper.assertTrue(chute.trailerAtMouth() == trailer, "the chute should find the trailer at its mouth");
        helper.assertTrue(chute.startLoading(player(helper), ItemStack.EMPTY), "the chute should start loading");
        helper.assertTrue(helper.getBlockState(CHUTE).getValue(LoadingChuteBlock.OPEN), "its gate should be up");

        helper.succeedWhen(() -> {
            for (Mob animal : penned) {
                helper.assertTrue(animal.getVehicle() == trailer, animal.getType().getDescriptionId() + " should walk up into the trailer");
            }
            helper.assertFalse(chute.isBusy(), "the chute should be done");
            helper.assertFalse(helper.getBlockState(CHUTE).getValue(LoadingChuteBlock.OPEN), "its gate should be down again");
            helper.assertFalse(outside.isPassenger(), "the cow outside the pen should be left out");
        });
    }

    @GameTest(template = YARD, batch = BATCH, timeoutTicks = 700)
    public static void chuteLoadsOnlyTheAnimalsThatEatWhatYouHold(GameTestHelper helper) {
        ground(helper);
        pen(helper);
        TrailerEntity trailer = trailerAt(helper, 0.75, Direction.EAST.toYRot());
        Mob cow = helper.spawn(EntityType.COW, FAR_CORNER);
        Mob pig = helper.spawn(EntityType.PIG, FAR_CORNER.south(2));
        LoadingChuteBlockEntity chute = chute(helper);

        helper.assertFalse(chute.isFoodInPen(new ItemStack(Items.DIRT)), "nothing in the pen eats dirt");
        helper.assertTrue(chute.isFoodInPen(new ItemStack(Items.CARROT)), "the pig eats carrots");
        helper.assertTrue(chute.startLoading(player(helper), new ItemStack(Items.CARROT)), "the chute should start loading");

        helper.succeedWhen(() -> {
            helper.assertTrue(pig.getVehicle() == trailer, "the pig should go up the chute");
            helper.assertFalse(chute.isBusy(), "the chute should be done");
            helper.assertFalse(cow.isPassenger(), "the cow, which doesn't eat carrots, should stay in the pen");
        });
    }

    @GameTest(template = YARD, batch = BATCH, timeoutTicks = 700)
    public static void chuteFillsTheTrailerAndLeavesTheRest(GameTestHelper helper) {
        ground(helper);
        pen(helper);
        TrailerEntity trailer = trailerAt(helper, 0.75, Direction.EAST.toYRot());
        List<Mob> cows = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            cows.add(helper.spawn(EntityType.COW, new BlockPos(2 + i % 4, 1, 2 + i / 4 * 3)));
        }
        LoadingChuteBlockEntity chute = chute(helper);
        helper.assertTrue(chute.startLoading(player(helper), ItemStack.EMPTY), "the chute should start loading");

        helper.succeedWhen(() -> {
            helper.assertFalse(chute.isBusy(), "the chute should stop once the trailer is full");
            long aboard = cows.stream().filter(cow -> cow.getVehicle() == trailer).count();
            helper.assertTrue(aboard == 6, "six cows fill the trailer, but " + aboard + " went aboard");
            helper.assertTrue(cows.stream().filter(cow -> !cow.isPassenger()).count() == 2, "two should be left in the pen");
        });
    }

    @GameTest(template = YARD, batch = BATCH, timeoutTicks = 700)
    public static void goatsAndHorsesWalkUpTheChuteToo(GameTestHelper helper) {
        ground(helper);
        pen(helper);
        TrailerEntity trailer = trailerAt(helper, 0.75, Direction.EAST.toYRot());
        // A goat thinks with a brain, and a horse isn't one a Farm Dog herds: the chute walks each its own way.
        Mob goat = helper.spawn(EntityType.GOAT, FAR_CORNER);
        Mob horse = helper.spawn(EntityType.HORSE, FAR_CORNER.south(2));
        LoadingChuteBlockEntity chute = chute(helper);
        helper.assertTrue(chute.startLoading(player(helper), ItemStack.EMPTY), "the chute should start loading");

        helper.succeedWhen(() -> {
            helper.assertTrue(goat.getVehicle() == trailer, "the goat should walk up into the trailer");
            helper.assertTrue(horse.getVehicle() == trailer, "the horse should walk up into the trailer");
        });
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void chuteNeedsATrailerBackedUpToItsMouth(GameTestHelper helper) {
        ground(helper);
        pen(helper);
        helper.spawn(EntityType.SHEEP, FAR_CORNER);
        LoadingChuteBlockEntity chute = chute(helper);
        Player player = player(helper);
        helper.assertFalse(chute.startLoading(player, ItemStack.EMPTY), "no trailer, no loading");

        // A trailer facing into the pen has its front to the chute, not its ramp.
        TrailerEntity backwards = trailerAt(helper, 0.75, Direction.WEST.toYRot());
        helper.assertTrue(chute.trailerAtMouth() == null, "a trailer the wrong way round isn't at the mouth");
        backwards.discard();
        // One parked well off isn't either.
        TrailerEntity farOff = trailerAt(helper, 6.0, Direction.EAST.toYRot());
        helper.assertTrue(chute.trailerAtMouth() == null, "a trailer parked away from the chute isn't at its mouth");
        helper.assertFalse(chute.startLoading(player, ItemStack.EMPTY), "so the chute shouldn't load");
        helper.assertFalse(chute.isBusy(), "or be busy");
        farOff.discard();
        helper.succeed();
    }

    // ---- unloading

    @GameTest(template = YARD, batch = BATCH, timeoutTicks = 400)
    public static void chuteLetsTheTrailersAnimalsIntoThePen(GameTestHelper helper) {
        ground(helper);
        pen(helper);
        TrailerEntity trailer = trailerAt(helper, 0.75, Direction.EAST.toYRot());
        List<Mob> sheep = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            Mob one = helper.spawn(EntityType.SHEEP, new BlockPos(15 + i, 1, 15));
            helper.assertTrue(Livestock.load(trailer, one), "the sheep should get on the trailer");
            sheep.add(one);
        }
        LoadingChuteBlockEntity chute = chute(helper);
        helper.assertTrue(chute.startUnloading(player(helper)), "the chute should start unloading");

        helper.succeedWhen(() -> {
            Pens.Pen pen = Pens.penFrom(helper.getLevel(), helper.absolutePos(BACK), LoadingChuteBlockEntity.radius());
            for (Mob one : sheep) {
                helper.assertFalse(one.isPassenger(), "every sheep should come off the trailer");
                helper.assertTrue(pen.contains(one), "and down the chute into the pen");
            }
            helper.assertTrue(trailer.animals().isEmpty(), "the trailer should be empty");
            helper.assertFalse(chute.isBusy(), "the chute should be done");
        });
    }

    // ---- other farm things leave animals in a trailer be

    @GameTest(template = YARD, batch = BATCH)
    public static void troughDoesNotFeedAnimalsInATrailer(GameTestHelper helper) {
        ground(helper);
        BlockPos troughPos = new BlockPos(11, 1, 8);
        helper.setBlock(troughPos, io.github.reiko45.reikosfarming.livestock.Livestock.FEEDING_TROUGH.get());
        FeedingTroughBlockEntity trough = (FeedingTroughBlockEntity) helper.getBlockEntity(troughPos);
        trough.setFeed(16);
        TrailerEntity trailer = trailerAt(helper, 0.75, Direction.EAST.toYRot());
        List<Mob> cows = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            Mob cow = helper.spawn(EntityType.COW, new BlockPos(18 + i, 1, 18));
            helper.assertTrue(Livestock.load(trailer, cow), "the cow should get on the trailer");
            cows.add(cow);
        }
        ServerLevel level = helper.getLevel();
        helper.assertTrue(trough.feedOne(level, helper.getBounds()) == null, "the cows riding in the trailer shouldn't be fed");
        cows.forEach(Mob::discard);
        trailer.discard();
        helper.succeed();
    }

    // ---- helpers

    private static void ground(GameTestHelper helper) {
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.DIRT);
            }
        }
    }

    /** Fences the pen in, with the chute in its east side, mouth out. */
    private static void pen(GameTestHelper helper) {
        List<BlockPos> fence = new ArrayList<>();
        for (int i = 0; i < PEN_SIZE; i++) {
            fence.add(PEN_CORNER.offset(i, 0, 0));
            fence.add(PEN_CORNER.offset(i, 0, PEN_SIZE - 1));
            fence.add(PEN_CORNER.offset(0, 0, i));
            fence.add(PEN_CORNER.offset(PEN_SIZE - 1, 0, i));
        }
        fence.removeIf(CHUTE::equals);
        for (BlockPos pos : fence) {
            helper.setBlock(pos, Blocks.OAK_FENCE);
        }
        helper.setBlock(CHUTE, LoadingChutes.LOADING_CHUTE.get().defaultBlockState().setValue(LoadingChuteBlock.FACING, Direction.EAST));
        ServerLevel level = helper.getLevel();
        for (BlockPos pos : fence) {
            BlockPos at = helper.absolutePos(pos);
            level.setBlock(at, Block.updateFromNeighbourShapes(level.getBlockState(at), level, at), Block.UPDATE_CLIENTS);
        }
    }

    private static LoadingChuteBlockEntity chute(GameTestHelper helper) {
        return (LoadingChuteBlockEntity) helper.getBlockEntity(CHUTE);
    }

    /**
     * A Livestock Trailer heading {@code yaw}, its nearer end {@code gap} blocks east of the chute's mouth: its back, when it
     * heads east.
     */
    private static TrailerEntity trailerAt(GameTestHelper helper, double gap, float yaw) {
        TrailerEntity trailer = ModEntities.trailer(TrailerType.LIVESTOCK_TRAILER).create(helper.getLevel());
        Vec3 middle = helper.absoluteVec(new Vec3(CHUTE.getX() + 1.0 + gap + TrailerType.LIVESTOCK_TRAILER.length / 2.0, 1.0,
                CHUTE.getZ() + 0.5));
        trailer.moveTo(middle.x, middle.y, middle.z, yaw, 0.0F);
        helper.getLevel().addFreshEntity(trailer);
        return trailer;
    }

    private static Player player(GameTestHelper helper) {
        return helper.makeMockPlayer(GameType.SURVIVAL);
    }
}
