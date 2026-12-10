package io.github.reiko45.reikosfarming.gametest;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import io.github.reiko45.reikosfarming.mushroom.MushroomCropBlock;
import io.github.reiko45.reikosfarming.mushroom.MushroomFarm;
import io.github.reiko45.reikosfarming.mushroom.SporeJarItem;
import io.github.reiko45.reikosfarming.mushroom.Spores;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for mushroom spores: ripe mushrooms spreading to empty Mushroom Beds nearby by themselves,
 * and the Spore Jar that carries spores to beds anywhere.
 *
 * <p>Like the mushroom farm tests, dark spots are sealed stone pockets, and the tests wait for the
 * light engine to catch up before ticking anything.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MushroomSporeTests {
    /** Random ticks to give a ripe crop: far more than it needs to spread at the default chance. */
    private static final int TICKS = 400;

    private MushroomSporeTests() {
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void ripeMushroomsSpreadToEmptyBedsNearbyInTheDark(GameTestHelper helper) {
        if (Config.MUSHROOM_SPREAD_CHANCE.get() <= 0.0) {
            helper.succeed();
            return;
        }
        MushroomCropBlock brown = MushroomFarm.BROWN_MUSHROOM_CROP.get();
        MushroomCropBlock red = MushroomFarm.RED_MUSHROOM_CROP.get();
        // Three dark pockets side by side, two blocks apart: a ripe brown mushroom, an empty bed, and
        // a bed that already has a young red mushroom on it.
        BlockPos ripe = new BlockPos(1, 1, 1);
        BlockPos empty = new BlockPos(3, 1, 1);
        BlockPos taken = new BlockPos(1, 1, 3);
        darkPocket(helper, ripe, brown.getStateForAge(MushroomCropBlock.MAX_AGE));
        darkPocket(helper, empty, Blocks.AIR.defaultBlockState());
        darkPocket(helper, taken, red.getStateForAge(0));

        helper.succeedWhen(() -> {
            helper.assertTrue(light(helper, ripe) == 0 && light(helper, empty) == 0 && light(helper, taken) == 0,
                    "waiting for the pockets to go dark");
            randomTicks(helper, ripe);
            helper.assertBlockState(empty, state -> state.is(brown) && brown.getAge(state) == 0,
                    () -> "a young brown mushroom should sprout on the empty bed nearby");
            helper.assertBlockState(taken, state -> state.is(red), () -> "spores should not push out what grows on a bed already");
            helper.assertBlockState(ripe, state -> state.is(brown) && brown.isMaxAge(state), () -> "the ripe mushroom should stay ripe");
        });
    }

    @GameTest(template = "empty")
    public static void sporesOnlySproutOnDarkBeds(GameTestHelper helper) {
        MushroomCropBlock brown = MushroomFarm.BROWN_MUSHROOM_CROP.get();
        BlockPos ripe = new BlockPos(1, 1, 1);
        BlockPos lit = new BlockPos(3, 1, 2);
        helper.setBlock(ripe.below(), MushroomFarm.MUSHROOM_BED.get());
        helper.setBlock(ripe, brown.getStateForAge(MushroomCropBlock.MAX_AGE));
        helper.setBlock(lit.below(), MushroomFarm.MUSHROOM_BED.get());
        helper.setBlock(lit.east(), Blocks.GLOWSTONE);

        helper.succeedWhen(() -> {
            helper.assertTrue(light(helper, lit) > Config.MUSHROOM_MAX_LIGHT.get(), "waiting for the glowstone to light the bed");
            BlockPos sprouted = brown.spread(helper.getLevel(), helper.absolutePos(ripe), helper.getLevel().random);
            helper.assertTrue(sprouted == null, "spores should not sprout on a bed too bright for them, but did at " + sprouted);
            helper.assertBlockPresent(Blocks.AIR, lit);
        });
    }

    @GameTest(template = "empty")
    public static void sporeJarCollectsFromRipeMushroomsAndSowsBeds(GameTestHelper helper) {
        MushroomCropBlock brown = MushroomFarm.BROWN_MUSHROOM_CROP.get();
        MushroomCropBlock red = MushroomFarm.RED_MUSHROOM_CROP.get();
        // A 3x3 patch of beds, one with a red mushroom on it already, and two ripe mushrooms outside it.
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                helper.setBlock(new BlockPos(x, 0, z), MushroomFarm.MUSHROOM_BED.get());
            }
        }
        BlockPos taken = new BlockPos(3, 1, 3);
        helper.setBlock(taken, red.getStateForAge(0));
        BlockPos ripeBrown = new BlockPos(0, 1, 0);
        BlockPos ripeRed = new BlockPos(4, 1, 4);
        helper.setBlock(ripeBrown.below(), MushroomFarm.MUSHROOM_BED.get());
        helper.setBlock(ripeBrown, brown.getStateForAge(MushroomCropBlock.MAX_AGE));
        helper.setBlock(ripeRed.below(), MushroomFarm.MUSHROOM_BED.get());
        helper.setBlock(ripeRed, red.getStateForAge(MushroomCropBlock.MAX_AGE));

        FakePlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "spore-test"));
        ItemStack jar = new ItemStack(MushroomFarm.SPORE_JAR.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, jar);

        // Right-click harvest leaves a ripe mushroom alone when the jar is in hand.
        PlayerInteractEvent.RightClickBlock click = new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND,
                helper.absolutePos(ripeBrown), hit(helper, ripeBrown));
        RightClickHarvest.onRightClickBlock(click);
        helper.assertFalse(click.isCanceled(), "right-clicking a ripe mushroom with a Spore Jar should not pick it");

        helper.assertTrue(use(helper, player, ripeBrown).consumesAction(), "the jar should collect spores from a ripe mushroom");
        assertSpores(helper, jar, brown, SporeJarItem.SPORES_PER_FILL);
        helper.assertBlockState(ripeBrown, state -> state.is(brown) && brown.getAge(state) == MushroomCropBlock.MAX_AGE - 1,
                () -> "the mushroom should drop back one stage, not be picked");

        helper.assertFalse(use(helper, player, ripeBrown).consumesAction(), "an unripe mushroom should give no spores");
        assertSpores(helper, jar, brown, SporeJarItem.SPORES_PER_FILL);

        helper.setBlock(ripeBrown, brown.getStateForAge(MushroomCropBlock.MAX_AGE));
        helper.assertTrue(use(helper, player, ripeBrown).consumesAction(), "the jar should take more of the same spores");
        assertSpores(helper, jar, brown, 2 * SporeJarItem.SPORES_PER_FILL);

        helper.assertFalse(use(helper, player, ripeRed).consumesAction(), "a jar of brown spores should not take red ones");
        assertSpores(helper, jar, brown, 2 * SporeJarItem.SPORES_PER_FILL);
        helper.assertBlockState(ripeRed, state -> red.isMaxAge(state), () -> "the red mushroom should be left as it was");

        // Sowing the middle bed sows the 8 empty beds of the patch, using all 8 spores.
        helper.assertTrue(use(helper, player, new BlockPos(2, 0, 2)).consumesAction(), "the jar should sow the beds");
        int sown = 0;
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                BlockState crop = helper.getBlockState(new BlockPos(x, 1, z));
                sown += crop.is(brown) && brown.getAge(crop) == 0 ? 1 : 0;
            }
        }
        helper.assertTrue(sown == 8, "8 empty beds should get a young brown mushroom, not " + sown);
        helper.assertBlockState(taken, state -> state.is(red), () -> "the bed with a red mushroom should keep it");
        helper.assertTrue(SporeJarItem.getSpores(jar) == null, "the jar should be empty after sowing 8 beds");
        helper.assertFalse(use(helper, player, new BlockPos(2, 0, 2)).consumesAction(), "an empty jar should sow nothing");

        // A full jar takes no more.
        SporeJarItem.setSpores(jar, red, SporeJarItem.CAPACITY);
        helper.assertFalse(use(helper, player, ripeRed).consumesAction(), "a full jar should take no more spores");
        assertSpores(helper, jar, red, SporeJarItem.CAPACITY);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sporeJarIsMadeFromAGlassBottleAndPaper(GameTestHelper helper) {
        CraftingInput input = CraftingInput.of(2, 1, List.of(new ItemStack(Items.GLASS_BOTTLE), new ItemStack(Items.PAPER)));
        Optional<RecipeHolder<CraftingRecipe>> recipe = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel());
        helper.assertTrue(recipe.isPresent(), "a glass bottle and paper should make a recipe");
        ItemStack jar = recipe.get().value().assemble(input, helper.getLevel().registryAccess());
        helper.assertTrue(jar.is(MushroomFarm.SPORE_JAR.get()) && SporeJarItem.getSpores(jar) == null,
                "they should make an empty Spore Jar, not " + jar);
        helper.succeed();
    }

    // --- Helpers

    /** A Mushroom Bed under {@code pos} with {@code crop} on it, closed in by stone on every side. */
    private static void darkPocket(GameTestHelper helper, BlockPos pos, BlockState crop) {
        helper.setBlock(pos.below(), MushroomFarm.MUSHROOM_BED.get());
        for (Direction side : Direction.values()) {
            if (side != Direction.DOWN) {
                helper.setBlock(pos.relative(side), Blocks.STONE);
            }
        }
        helper.setBlock(pos, crop);
    }

    private static void randomTicks(GameTestHelper helper, BlockPos pos) {
        ServerLevel level = helper.getLevel();
        BlockPos abs = helper.absolutePos(pos);
        for (int i = 0; i < TICKS; i++) {
            level.getBlockState(abs).randomTick(level, abs, level.random);
        }
    }

    private static int light(GameTestHelper helper, BlockPos pos) {
        return MushroomCropBlock.lightAt(helper.getLevel(), helper.absolutePos(pos));
    }

    private static BlockHitResult hit(GameTestHelper helper, BlockPos pos) {
        BlockPos abs = helper.absolutePos(pos);
        return new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false);
    }

    private static InteractionResult use(GameTestHelper helper, FakePlayer player, BlockPos pos) {
        return player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit(helper, pos)));
    }

    private static void assertSpores(GameTestHelper helper, ItemStack jar, MushroomCropBlock crop, int count) {
        Spores spores = SporeJarItem.getSpores(jar);
        helper.assertTrue(spores != null && spores.crop() == crop && spores.count() == count,
                "the jar should hold " + count + " " + crop + " spores, not " + spores);
    }
}
