package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.coldframe.Frost;
import io.github.reiko45.reikosfarming.growlight.GrowLightBlock;
import io.github.reiko45.reikosfarming.growlight.GrowLightNetwork;
import io.github.reiko45.reikosfarming.growlight.GrowLights;
import io.github.reiko45.reikosfarming.mill.MillPower;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.mill.WindmillBlock;
import io.github.reiko45.reikosfarming.mill.WindmillBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for Grow Lights: where one shines, how a mill's power is shared along a string of them, and crops in the dark. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GrowLightTests {
    /** The light the windmill turns, in the middle of a floor of lights. */
    private static final BlockPos FED = new BlockPos(2, 1, 2);
    private static final BlockPos WINDMILL = new BlockPos(2, 4, 2);
    /** Switches a light on or off without telling the wheat under it, which would break off in the dark. */
    private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private GrowLightTests() {
    }

    @GameTest(template = "empty")
    public static void lightShinesOnTheCropsInFrontOfIt(GameTestHelper helper) {
        BlockPos light = new BlockPos(10, 20, 10);
        // Hung under a ceiling, it shines down: 1 to 6 blocks below, 2 to each side.
        helper.assertTrue(GrowLightNetwork.covers(light, Direction.DOWN, light.below(), 6, 2), "right under it");
        helper.assertTrue(GrowLightNetwork.covers(light, Direction.DOWN, light.below(6).offset(2, 0, -2), 6, 2), "far corner");
        helper.assertFalse(GrowLightNetwork.covers(light, Direction.DOWN, light.below(7), 6, 2), "too far below");
        helper.assertFalse(GrowLightNetwork.covers(light, Direction.DOWN, light.below().east(3), 6, 2), "too far to the side");
        helper.assertFalse(GrowLightNetwork.covers(light, Direction.DOWN, light.above(), 6, 2), "behind it");
        helper.assertFalse(GrowLightNetwork.covers(light, Direction.DOWN, light, 6, 2), "not itself");
        // On a wall, facing east, it shines east.
        helper.assertTrue(GrowLightNetwork.covers(light, Direction.EAST, light.east(4).below(2).north(1), 6, 2), "in front, on a wall");
        helper.assertFalse(GrowLightNetwork.covers(light, Direction.EAST, light.west(), 6, 2), "behind it, on a wall");
        helper.succeed();
    }

    @GameTest(template = "empty", skyAccess = true, timeoutTicks = 400)
    public static void windmillLightsAsManyLightsAsItsSpeedAllows(GameTestHelper helper) {
        // A floor of 25 lights facing up, a Windmill on two Mill Shafts above the middle one.
        BlockState up = GrowLights.GROW_LIGHT.get().defaultBlockState().setValue(GrowLightBlock.FACING, Direction.UP);
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                helper.setBlock(new BlockPos(x, 1, z), up);
            }
        }
        // The one in the corner is switched off with redstone.
        BlockPos switchedOff = new BlockPos(0, 1, 0);
        helper.setBlock(switchedOff, up.setValue(GrowLightBlock.POWERED, true));
        helper.setBlock(FED.above(), Milling.MILL_SHAFT.get());
        helper.setBlock(FED.above(2), Milling.MILL_SHAFT.get());
        helper.setBlock(WINDMILL, Milling.WINDMILL.get().defaultBlockState().setValue(WindmillBlock.FACING, Direction.NORTH));
        ServerLevel level = helper.getLevel();
        helper.succeedWhen(() -> {
            WindmillBlockEntity windmill = helper.getBlockEntity(WINDMILL);
            helper.assertTrue(windmill.getSpeed() > 0.0F, "the windmill should be turning");
            BlockPos fed = helper.absolutePos(FED);
            helper.assertTrue(MillPower.at(level, fed).turning(), "the windmill should turn the light under its shafts");
            GrowLightNetwork.Survey survey = GrowLightNetwork.survey(level, helper.absolutePos(new BlockPos(4, 1, 4)));
            helper.assertTrue(survey.size() == 25, "all 25 lights touch, so they're one string, not " + survey.size());
            helper.assertTrue(survey.feeds() == 1 && survey.source() == MillPower.Source.WINDMILL, "one light is fed, by the wind");
            int capacity = (int) Math.floor(windmill.getSpeed() * Config.GROW_LIGHTS_PER_MILL.get() + 1.0E-4);
            helper.assertTrue(survey.capacity() == capacity, "a windmill at " + windmill.getSpeed() + " should light " + capacity);
            helper.assertTrue(survey.switchedOff() == 1, "one light is switched off");
            helper.assertTrue(survey.lights().get(0).equals(fed), "the power starts at the light under the shafts");

            GrowLightNetwork.update(level, fed);
            int lit = 0;
            for (int x = 0; x <= 4; x++) {
                for (int z = 0; z <= 4; z++) {
                    if (helper.getBlockState(new BlockPos(x, 1, z)).getValue(GrowLightBlock.LIT)) {
                        lit++;
                    }
                }
            }
            helper.assertTrue(lit == Math.min(24, capacity), "it should light " + Math.min(24, capacity) + " lights, not " + lit);
            helper.assertBlockProperty(FED, GrowLightBlock.LIT, true);
            helper.assertBlockProperty(switchedOff, GrowLightBlock.LIT, false);
            if (capacity < 24) {
                // The far corner is the last the power reaches.
                helper.assertBlockProperty(new BlockPos(4, 1, 4), GrowLightBlock.LIT, false);
            }
            // A lit light shines on what's in front of it.
            helper.assertTrue(GrowLightNetwork.isLitOver(level, fed.above(3)), "the lit light should shine up the shafts");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void litLightGrowsCropsShutAwayFromTheSky(GameTestHelper helper) {
        // Two sealed cells side by side, a stalk of wheat in each: the west one with a Grow Light hung over it. The east one is a
        // block higher, level with the light, so out of its reach.
        BlockPos litCrop = new BlockPos(1, 1, 2);
        BlockPos darkCrop = new BlockPos(3, 2, 2);
        for (int x = 0; x <= 4; x++) {
            for (int z = 1; z <= 3; z++) {
                for (int y = 0; y <= 3; y++) {
                    // Stone under the farmland's sides too: it isn't a full block, and the day would get in through it.
                    boolean inside = z == 2 && (x == 1 && y < 3 || x == 3 && y >= 1 && y < 3);
                    if (!inside) {
                        helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
                    }
                }
            }
        }
        BlockPos light = litCrop.above();
        // The light first: wheat in the dark breaks at the next change beside it, so nothing changes beside it after it's in.
        helper.setBlock(light, GrowLights.GROW_LIGHT.get().defaultBlockState().setValue(GrowLightBlock.FACING, Direction.DOWN));
        for (BlockPos crop : new BlockPos[] {litCrop, darkCrop}) {
            helper.setBlock(crop.below(), Blocks.FARMLAND);
            helper.setBlock(crop, Blocks.WHEAT);
        }
        // Wait for the cells to go dark, then do the rest in one tick, before the unpowered light's own look at its string
        // switches it off again.
        helper.succeedWhen(() -> {
            ServerLevel level = helper.getLevel();
            helper.assertTrue(GrowLights.isSunless(level, helper.absolutePos(litCrop)), "waiting for the west cell to go dark");
            helper.assertTrue(GrowLights.isSunless(level, helper.absolutePos(darkCrop)), "waiting for the east cell to go dark");
            helper.assertBlockPresent(Blocks.WHEAT, litCrop);
            helper.assertBlockPresent(Blocks.WHEAT, darkCrop);
            BlockPos at = helper.absolutePos(light);
            level.setBlock(at, level.getBlockState(at).setValue(GrowLightBlock.LIT, true), QUIETLY);
            GrowLightNetwork.setLit(level, at, true);
            double growth = Config.GROW_LIGHT_GROWTH_CHANCE.get();
            double sunless = Config.SUNLESS_CROP_GROWTH.get();
            double disease = Config.CROP_DISEASE_CHANCE.get();
            Config.GROW_LIGHT_GROWTH_CHANCE.set(1.0);
            Config.SUNLESS_CROP_GROWTH.set(0.0);
            Config.CROP_DISEASE_CHANCE.set(0.0);
            try {
                helper.assertTrue(GrowLightNetwork.isLitOver(level, helper.absolutePos(litCrop)), "the light shines on the west crop");
                helper.assertFalse(GrowLightNetwork.isLitOver(level, helper.absolutePos(darkCrop)), "and not through the wall");
                helper.assertTrue(grow(helper, litCrop) == CropGrowEvent.Pre.Result.GROW, "the lit crop should get its extra growth");
                helper.assertTrue(grow(helper, darkCrop) == CropGrowEvent.Pre.Result.DO_NOT_GROW,
                        "a crop in the dark with no light should be held back");
                helper.assertTrue(Frost.isSheltered(level, helper.absolutePos(litCrop)), "a lit crop is out of the frost");
                // Switched off, the light no longer helps.
                level.setBlock(at, level.getBlockState(at).setValue(GrowLightBlock.LIT, false), QUIETLY);
                helper.assertFalse(GrowLightNetwork.isLitOver(level, helper.absolutePos(litCrop)), "an unlit light shines on nothing");
                helper.assertTrue(grow(helper, litCrop) == CropGrowEvent.Pre.Result.DO_NOT_GROW, "then the crop is held back too");
            } finally {
                Config.GROW_LIGHT_GROWTH_CHANCE.set(growth);
                Config.SUNLESS_CROP_GROWTH.set(sunless);
                Config.CROP_DISEASE_CHANCE.set(disease);
            }
        });
    }

    private static CropGrowEvent.Pre.Result grow(GameTestHelper helper, BlockPos crop) {
        BlockPos at = helper.absolutePos(crop);
        CropGrowEvent.Pre event = new CropGrowEvent.Pre(helper.getLevel(), at, helper.getLevel().getBlockState(at));
        NeoForge.EVENT_BUS.post(event);
        return event.getResult();
    }
}
