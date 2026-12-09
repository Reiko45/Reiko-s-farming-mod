package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.disease.CropHealth;
import io.github.reiko45.reikosfarming.item.FertilizerItem;
import io.github.reiko45.reikosfarming.item.SprayerItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for crop diseases and pests, and the Sprayer that cures them. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CropDiseaseTests {
    private static final CropBlock WHEAT = (CropBlock) Blocks.WHEAT;
    private static final BlockPos MIDDLE = new BlockPos(2, 1, 2);

    private CropDiseaseTests() {
    }

    @GameTest(template = "empty")
    public static void sickCropsDoNotGrow(GameTestHelper helper) {
        plantField(helper, 1, 2);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(MIDDLE);

        helper.assertTrue(CropDiseases.infect(level, pos, Affliction.BLIGHT), "a healthy wheat crop should catch blight");
        helper.assertTrue(CropDiseases.getAffliction(level, pos) == Affliction.BLIGHT, "it should have blight");

        // Whatever the vanilla roll says, a sick crop does not grow. (Its growth roll is also a
        // chance to spread blight, so a neighbour may catch it here; that is checked below.)
        helper.assertFalse(CommonHooks.canCropGrow(level, pos, level.getBlockState(pos), true), "a crop with blight should not grow");

        // Neither bone meal nor fertilizer helps until it is cured.
        ItemStack boneMeal = new ItemStack(Items.BONE_MEAL, 4);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertFalse(BoneMealItem.applyBonemeal(boneMeal, level, pos, player), "bone meal should not work on a sick crop");
        helper.assertTrue(boneMeal.getCount() == 4, "the bone meal should not be used");
        for (int i = 0; i < 20; i++) {
            FertilizerItem.fertilize(level, pos, player);
        }
        helper.assertBlockState(MIDDLE, state -> WHEAT.getAge(state) == 2, () -> "the sick crop should not have grown");
        // Every healthy crop around it was fertilized to ripe; one that caught the spreading blight was not.
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos next = MIDDLE.relative(side);
            boolean sick = CropDiseases.isSick(level, helper.absolutePos(next));
            helper.assertBlockState(next, state -> WHEAT.isMaxAge(state) != sick,
                    () -> sick ? "the crop that caught blight should not have grown" : "the healthy crop next to it should have grown");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void crowdedCropsGetSickAndMixedOnesDoNot(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // A full 3x3 of wheat: the middle one has 8 wheat neighbours.
        plantField(helper, 1, 0);
        BlockPos middle = helper.absolutePos(MIDDLE);
        helper.assertTrue(CropDiseases.crowding(level, middle, level.getBlockState(middle)) == 1.0, "the middle wheat is fully crowded");
        helper.assertFalse(CropDiseases.tick(level, middle, level.getBlockState(middle), level.getRandom(), 0.0),
                "with no chance, nothing should happen");
        helper.assertTrue(CropDiseases.getAffliction(level, middle) == null, "the crop should still be healthy");
        helper.assertTrue(CropDiseases.tick(level, middle, level.getBlockState(middle), level.getRandom(), 1.0),
                "with a certain chance, a crowded crop should get sick");
        helper.assertTrue(CropDiseases.getAffliction(level, middle) != null, "the crop should now be sick");

        // Swap the corners and edges for carrots: two wheat neighbours is too few to get sick alone.
        for (BlockPos spot : new BlockPos[] {new BlockPos(1, 1, 1), new BlockPos(3, 1, 1), new BlockPos(1, 1, 3), new BlockPos(3, 1, 3),
                new BlockPos(1, 1, 2), new BlockPos(3, 1, 2)}) {
            helper.setBlock(spot, Blocks.CARROTS.defaultBlockState());
        }
        BlockPos top = helper.absolutePos(new BlockPos(2, 1, 1));
        helper.assertTrue(CropDiseases.crowding(level, top, level.getBlockState(top)) == 0.0,
                "a wheat with one wheat neighbour should not get sick by itself");
        for (int i = 0; i < 50; i++) {
            CropDiseases.tick(level, top, level.getBlockState(top), level.getRandom(), 1.0);
        }
        helper.assertTrue(CropDiseases.getAffliction(level, top) == null, "a wheat among carrots should stay healthy");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blightSpreadsButNotToSprayedCrops(GameTestHelper helper) {
        plantField(helper, 1, 0);
        ServerLevel level = helper.getLevel();
        BlockPos middle = helper.absolutePos(MIDDLE);
        BlockPos sprayed = helper.absolutePos(new BlockPos(1, 1, 1));
        CropDiseases.cureAndProtect(level, sprayed, 24000);
        CropDiseases.infect(level, middle, Affliction.BLIGHT);

        for (int i = 0; i < 500; i++) {
            CropDiseases.tick(level, middle, level.getBlockState(middle), level.getRandom(), 0.0);
        }

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos pos = middle.offset(dx, 0, dz);
                Affliction affliction = CropDiseases.getAffliction(level, pos);
                if (pos.equals(sprayed)) {
                    helper.assertTrue(affliction == null, "the sprayed crop should stay healthy");
                } else {
                    helper.assertTrue(affliction == Affliction.BLIGHT, "blight should have spread to " + pos + ", found " + affliction);
                }
            }
        }
        helper.assertBlockState(MIDDLE, state -> WHEAT.getAge(state) == 0, () -> "blight should not change the crop's stage");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pestsEatTheCropToNothing(GameTestHelper helper) {
        helper.setBlock(MIDDLE.below(), Blocks.FARMLAND);
        helper.setBlock(MIDDLE, WHEAT.getStateForAge(5));
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(MIDDLE);
        CropDiseases.infect(level, pos, Affliction.PESTS);

        CropDiseases.tick(level, pos, level.getBlockState(pos), level.getRandom(), 0.0);
        for (int i = 0; i < 300 && level.getBlockState(pos).is(Blocks.WHEAT); i++) {
            int before = WHEAT.getAge(level.getBlockState(pos));
            CropDiseases.tick(level, pos, level.getBlockState(pos), level.getRandom(), 0.0);
            if (level.getBlockState(pos).is(Blocks.WHEAT)) {
                int after = WHEAT.getAge(level.getBlockState(pos));
                helper.assertTrue(after == before || after == before - 1, "pests eat one stage at a time");
            }
        }

        helper.assertBlockPresent(Blocks.AIR, MIDDLE);
        helper.assertTrue(CropDiseases.getAffliction(level, pos) == null, "the empty spot should not stay sick");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sprayerCuresAndProtectsAPatch(GameTestHelper helper) {
        plantField(helper, 2, 0);
        ServerLevel level = helper.getLevel();
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                CropDiseases.infect(level, helper.absolutePos(new BlockPos(x, 1, z)), (x + z) % 2 == 0 ? Affliction.BLIGHT : Affliction.PESTS);
            }
        }
        Player player = playerLookingDownAt(helper, MIDDLE);
        ItemStack sprayer = new ItemStack(ModRegistries.SPRAYER.get());
        SprayerItem.setSpray(sprayer, SprayerItem.CAPACITY);
        player.setItemInHand(InteractionHand.MAIN_HAND, sprayer);

        sprayer.use(level, player, InteractionHand.MAIN_HAND);

        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                BlockPos pos = helper.absolutePos(new BlockPos(x, 1, z));
                boolean inPatch = Math.abs(x - 2) <= 1 && Math.abs(z - 2) <= 1;
                Affliction affliction = CropDiseases.getAffliction(level, pos);
                helper.assertTrue(inPatch == (affliction == null),
                        (inPatch ? "the sprayed crop at " : "the crop outside the patch at ") + pos + " has " + affliction);
                helper.assertTrue(inPatch == CropDiseases.isProtected(level, pos), "only the sprayed patch should be protected");
            }
        }
        helper.assertTrue(SprayerItem.getSpray(sprayer) == SprayerItem.CAPACITY - 1, "one spray should be used");

        // Sprayed crops can't catch anything, even from a sick neighbour.
        BlockPos middle = helper.absolutePos(MIDDLE);
        helper.assertFalse(CropDiseases.infect(level, middle, Affliction.BLIGHT), "a sprayed crop should not catch blight");
        helper.assertFalse(CropDiseases.tick(level, middle, level.getBlockState(middle), level.getRandom(), 1.0),
                "a sprayed crop should not get sick by itself");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sprayerRefillsFromCropSpray(GameTestHelper helper) {
        plantField(helper, 1, 0);
        ServerLevel level = helper.getLevel();
        CropDiseases.infect(level, helper.absolutePos(MIDDLE), Affliction.PESTS);
        Player player = playerLookingDownAt(helper, MIDDLE);
        ItemStack sprayer = new ItemStack(ModRegistries.SPRAYER.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, sprayer);

        // Empty, with no Crop Spray: nothing happens.
        sprayer.use(level, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(CropDiseases.getAffliction(level, helper.absolutePos(MIDDLE)) == Affliction.PESTS,
                "an empty sprayer should not cure anything");

        player.getInventory().add(new ItemStack(ModRegistries.CROP_SPRAY.get(), 2));
        player.getCooldowns().removeCooldown(sprayer.getItem());
        sprayer.use(level, player, InteractionHand.MAIN_HAND);

        helper.assertTrue(CropDiseases.getAffliction(level, helper.absolutePos(MIDDLE)) == null, "the refilled sprayer should cure the pests");
        helper.assertTrue(SprayerItem.getSpray(sprayer) == SprayerItem.CAPACITY - 1, "a bottle fills it, then one spray is used");
        helper.assertTrue(player.getInventory().countItem(ModRegistries.CROP_SPRAY.get()) == 1, "one bottle of Crop Spray should be used");
        helper.assertTrue(player.getInventory().countItem(Items.GLASS_BOTTLE) == 1, "the empty bottle should come back");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void replantedCropStartsHealthy(GameTestHelper helper) {
        plantField(helper, 1, 3);
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(MIDDLE);
        CropDiseases.infect(level, pos, Affliction.BLIGHT);

        level.destroyBlock(pos, false);
        helper.setBlock(MIDDLE, WHEAT.getStateForAge(0));

        helper.assertTrue(CropDiseases.getAffliction(level, pos) == null, "a crop planted where a sick one was broken should be healthy");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void onlyCropsGetSick(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.SWEET_BERRY_BUSH);
        helper.setBlock(new BlockPos(2, 1, 1), Blocks.OAK_SAPLING);
        helper.setBlock(new BlockPos(3, 1, 1), Blocks.STONE);

        helper.assertFalse(CropDiseases.infect(level, helper.absolutePos(new BlockPos(1, 1, 1)), Affliction.PESTS), "berry bushes are not crops");
        helper.assertFalse(CropDiseases.infect(level, helper.absolutePos(new BlockPos(2, 1, 1)), Affliction.BLIGHT), "saplings are not crops");
        helper.assertFalse(CropDiseases.infect(level, helper.absolutePos(new BlockPos(3, 1, 1)), Affliction.BLIGHT), "stone is not a crop");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cropHealthIsSavedWithTheChunk(GameTestHelper helper) {
        CropHealth health = new CropHealth();
        BlockPos sick = new BlockPos(10, 64, -3);
        BlockPos sprayed = new BlockPos(11, 64, -3);
        health.set(sick, Affliction.PESTS, 0);
        health.set(sprayed, null, 123456L);

        Tag saved = CropHealth.CODEC.encodeStart(NbtOps.INSTANCE, health).getOrThrow();
        CropHealth loaded = CropHealth.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();

        helper.assertTrue(loaded.getAffliction(sick) == Affliction.PESTS, "the sick crop should load as sick");
        helper.assertTrue(loaded.get(sprayed) != null && loaded.get(sprayed).protectedUntil() == 123456L,
                "the sprayed crop should keep its protection");
        helper.assertTrue(loaded.getAffliction(sprayed) == null, "the sprayed crop should load as healthy");
        helper.succeed();
    }

    // --- Helpers

    /** Wheat at {@code age} on farmland in a square of {@code radius} around the middle. */
    private static void plantField(GameTestHelper helper, int radius, int age) {
        for (int x = 2 - radius; x <= 2 + radius; x++) {
            for (int z = 2 - radius; z <= 2 + radius; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND);
                helper.setBlock(new BlockPos(x, 1, z), WHEAT.getStateForAge(age));
            }
        }
    }

    /** A survival player standing above {@code relative}, looking straight down at it. */
    private static Player playerLookingDownAt(GameTestHelper helper, BlockPos relative) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 above = Vec3.atBottomCenterOf(helper.absolutePos(relative)).add(0, 1.2, 0);
        player.moveTo(above.x, above.y, above.z, 0.0F, 90.0F);
        return player;
    }
}
