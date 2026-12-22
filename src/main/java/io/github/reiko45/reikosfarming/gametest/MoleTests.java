package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.mini.MiniAnimals;
import io.github.reiko45.reikosfarming.mole.MoleEntity;
import io.github.reiko45.reikosfarming.mole.MoleTrapBlock;
import io.github.reiko45.reikosfarming.mole.MoleTrapBlockEntity;
import io.github.reiko45.reikosfarming.mole.MoleTrapItem;
import io.github.reiko45.reikosfarming.mole.Moles;
import io.github.reiko45.reikosfarming.plough.HorseHarrows;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for moles: digging in and tunnelling about a patch out of reach, molehills (spacing, how many, Molehill Soil and the
 * seedbed it makes), uprooting seedlings but not grown crops, eating the grubs before pests settle, the Mole Trap catching
 * one alive and letting it go somewhere else, the Mole Chaser driving them off, and saving a mole underground.
 *
 * <p>They run by day (moles come up now and then at night) on the 25 by 25 dog yard with a dirt floor at y 0, the soil they
 * tunnel through. Each test removes its moles, traps, chasers and whatever was dropped.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MoleTests {
    private static final String YARD = FarmDogTests.YARD;
    private static final int YARD_SIZE = 25;
    private static final String BATCH = "moles";
    private static final BlockPos MIDDLE = new BlockPos(12, 1, 12);
    private static final long NOON = 6000L;
    private static long timeBefore;

    private MoleTests() {
    }

    @BeforeBatch(batch = BATCH)
    public static void byDay(ServerLevel level) {
        timeBefore = level.getDayTime();
        level.setDayTime(NOON);
        level.updateSkyBrightness();
    }

    @AfterBatch(batch = BATCH)
    public static void afterTheDay(ServerLevel level) {
        level.setDayTime(timeBefore);
        level.updateSkyBrightness();
    }

    @GameTest(template = YARD, batch = BATCH, timeoutTicks = 600)
    public static void aMoleDigsInAndTunnelsAboutItsPatchOutOfReach(GameTestHelper helper) {
        ground(helper);
        MoleEntity mole = helper.spawn(Moles.ENTITY.get(), MIDDLE);
        helper.succeedWhen(() -> {
            helper.assertTrue(mole.isBurrowed(), "the mole should dig in");
            helper.assertTrue(mole.tunnelled() >= 3, "and tunnel on, a block at a time");
            helper.assertTrue(mole.getTerritory() != null && mole.patchTakesIn(mole.blockPosition()), "about its own patch");
            helper.assertTrue(mole.blockPosition().getY() == helper.absolutePos(MIDDLE.below()).getY(), "through the topsoil");
            helper.assertFalse(mole.hurt(helper.getLevel().damageSources().generic(), 5.0F), "out of reach underground");
            helper.assertFalse(mole.isPickable(), "and out of sight");
            cleanUp(helper);
        });
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void aMolePushesUpMolehillsApartAndUpToItsFill(GameTestHelper helper) {
        ground(helper);
        ServerLevel level = helper.getLevel();
        MoleEntity mole = burrowed(helper, MIDDLE);
        int most = Moles.molehills();
        helper.assertTrue(mole.pushUpMolehill(level, soil(helper, 12, 12)), "it pushes up a molehill");
        helper.assertBlockState(MIDDLE, state -> state.is(Moles.MOLEHILL.get()), () -> "there should be a molehill");
        helper.assertFalse(mole.pushUpMolehill(level, soil(helper, 13, 12)), "not right beside another");
        BlockPos crop = new BlockPos(20, 1, 20);
        plant(helper, crop, 2);
        helper.assertFalse(mole.pushUpMolehill(level, helper.absolutePos(crop.below())), "nor under a crop");
        int pushed = 1;
        for (int x = 14; x <= 22 && pushed < most + 2; x += 2) {
            for (int z = 12; z <= 22 && pushed < most + 2; z += 2) {
                if (mole.pushUpMolehill(level, soil(helper, x, z))) {
                    pushed++;
                }
            }
        }
        helper.assertTrue(pushed == most, "it pushes up no more than " + most + " at once, not " + pushed);
        helper.assertTrue(mole.molehills().size() == most, "and keeps count of them");
        level.destroyBlock(helper.absolutePos(MIDDLE), true);
        helper.assertTrue(mole.molehills().size() == most, "it doesn't know one's gone until it looks");
        helper.assertTrue(mole.pushUpMolehill(level, soil(helper, 12, 22)), "flatten one, and it pushes up another");
        List<ItemEntity> soil = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(MIDDLE)).inflate(2),
                item -> item.getItem().is(Moles.MOLEHILL_SOIL.get()));
        helper.assertFalse(soil.isEmpty(), "a molehill gives Molehill Soil");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void aMoleUprootsSeedlingsButNotAHalfGrownCrop(GameTestHelper helper) {
        if (Moles.uprootChance() <= 0.0) {
            helper.succeed(); // moles never harm crops in this world's config
            return;
        }
        ground(helper);
        ServerLevel level = helper.getLevel();
        MoleEntity mole = burrowed(helper, MIDDLE);
        BlockPos seedling = new BlockPos(14, 1, 12);
        BlockPos grown = new BlockPos(10, 1, 12);
        plant(helper, grown, 4);
        boolean uprooted = false;
        for (int i = 0; i < 200 && !uprooted; i++) {
            plant(helper, seedling, 1);
            uprooted = mole.uproot(level, helper.absolutePos(seedling.below()));
            helper.assertFalse(mole.uproot(level, helper.absolutePos(grown.below())), "a crop half grown has its roots down");
        }
        helper.assertTrue(uprooted, "now and then it uproots a seedling");
        helper.assertBlockState(seedling, state -> state.isAir(), () -> "the seedling should pop out");
        helper.assertTrue(mole.uprooted() == 1, "it counts it");
        helper.assertBlockState(grown, state -> state.is(Blocks.WHEAT), () -> "the half-grown wheat stays");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void aMoleEatsTheGrubsBeforePestsSettleInItsPatch(GameTestHelper helper) {
        if (!CropDiseases.enabled() || Moles.guardChance() <= 0.0) {
            helper.succeed(); // crop diseases, or the moles' guard, are turned off in this world's config
            return;
        }
        ground(helper);
        ServerLevel level = helper.getLevel();
        // Dug in at one corner of the yard, with the far crop at the other: out of this mole's patch, and the next yard's too.
        burrowed(helper, new BlockPos(5, 1, 5));
        BlockPos near = helper.absolutePos(new BlockPos(8, 1, 5));
        BlockPos far = helper.absolutePos(new BlockPos(20, 1, 20));
        int eaten = 0;
        for (int i = 0; i < 200; i++) {
            if (Moles.eatGrubs(level, near, level.getRandom())) {
                eaten++;
            }
            helper.assertFalse(Moles.eatGrubs(level, far, level.getRandom()), "a crop outside its patch sees no help from it");
        }
        helper.assertTrue(eaten > 0 && eaten < 200, "a crop in its patch is spared the pests now and then, not always: " + eaten);
        BlockPos crop = new BlockPos(7, 1, 5);
        plant(helper, crop, 3);
        int spared = 0;
        for (int i = 0; i < 60; i++) {
            if (CropDiseases.infect(level, helper.absolutePos(crop), Affliction.PESTS)) {
                CropDiseases.forget(level, helper.absolutePos(crop));
            } else {
                spared++;
            }
        }
        helper.assertTrue(spared > 0, "the mole keeps the pests off the crop now and then");
        cleanUp(helper);
        helper.succeed();
    }

    // It goes to and fro about its patch before it heads for the trap: now and then for over 2400 ticks (1 time in 300).
    @GameTest(template = YARD, batch = BATCH, timeoutTicks = 8000)
    public static void aSetTrapCatchesAMoleAliveToLetGoSomewhereElse(GameTestHelper helper) {
        ground(helper);
        helper.setBlock(MIDDLE, Moles.MOLE_TRAP.get().defaultBlockState().setValue(MoleTrapBlock.FACING, Direction.NORTH));
        MoleTrapBlockEntity trap = helper.getBlockEntity(MIDDLE);
        burrowed(helper, new BlockPos(8, 1, 12));

        helper.startSequence().thenWaitUntil(() -> {
            helper.assertTrue(trap.hasMole(), "the mole should tunnel into the trap");
            helper.assertBlockState(MIDDLE, state -> state.getValue(MoleTrapBlock.CAUGHT), () -> "and the flag go up");
            helper.assertTrue(moles(helper).isEmpty(), "the mole is in the trap");
        }).thenExecute(() -> {
            ItemStack full = trap.takeAsItem();
            helper.assertTrue(MoleTrapItem.holdsMole(full), "a lifted trap holds its mole");
            helper.assertFalse(trap.hasMole(), "and the trap left behind is empty");
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, full);
            BlockPos ground = helper.absolutePos(new BlockPos(4, 0, 20));
            InteractionResult result = full.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(ground).add(0, 0.5, 0), Direction.UP, ground, false)));
            helper.assertTrue(result.consumesAction(), "the mole is let go");
            helper.assertFalse(MoleTrapItem.holdsMole(full), "out of the trap");
            List<MoleEntity> out = moles(helper);
            helper.assertTrue(out.size() == 1, "there's the mole");
            MoleEntity mole = out.getFirst();
            helper.assertFalse(mole.isBurrowed(), "above ground, for a look about");
            helper.assertTrue(mole.getTerritory() == null, "with a new patch to make where it digs in");
            helper.assertTrue(mole.position().distanceTo(Vec3.atBottomCenterOf(ground.above())) < 1.5, "where it was let go");
            cleanUp(helper);
        }).thenSucceed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void breakingAFullTrapLetsItsMoleOut(GameTestHelper helper) {
        ground(helper);
        helper.setBlock(MIDDLE, Moles.MOLE_TRAP.get().defaultBlockState());
        MoleTrapBlockEntity trap = helper.getBlockEntity(MIDDLE);
        MoleEntity mole = burrowed(helper, new BlockPos(6, 1, 6));
        mole.setCoat(MoleEntity.Coat.CREAM);
        helper.assertTrue(trap.trap(mole), "the trap catches it");
        helper.assertFalse(trap.trap(burrowed(helper, new BlockPos(18, 1, 18))), "a sprung trap catches no more");
        helper.setBlock(MIDDLE, Blocks.AIR);
        List<MoleEntity> out = moles(helper).stream().filter(m -> m.getCoat() == MoleEntity.Coat.CREAM).toList();
        helper.assertTrue(out.size() == 1, "the mole comes out");
        helper.assertFalse(out.getFirst().isBurrowed(), "above ground");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void aMoleChaserDrivesMolesOutOfEarshot(GameTestHelper helper) {
        ground(helper);
        ServerLevel level = helper.getLevel();
        helper.setBlock(MIDDLE, Moles.MOLE_CHASER.get().defaultBlockState());
        BlockPos chaser = helper.absolutePos(MIDDLE);
        int radius = Moles.chaserRadius();
        helper.assertTrue(chaser.equals(Moles.chaserNear(level, soil(helper, 14, 12))), "its rattle carries to the soil nearby");
        helper.assertTrue(Moles.chaserNear(level, chaser.offset(radius + 2, -1, 0)) == null, "but not far off");
        MoleEntity mole = burrowed(helper, new BlockPos(14, 1, 12));
        mole.tunnel(level);
        BlockPos patch = mole.getTerritory();
        helper.assertTrue(patch != null && Moles.horizontalDistanceSqr(patch, chaser) > (double) radius * radius,
                "the mole moves its patch out of earshot, to " + patch);
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void molehillSoilRakesFarmlandIntoAFineSeedbed(GameTestHelper helper) {
        ground(helper);
        ServerLevel level = helper.getLevel();
        BlockPos crop = new BlockPos(12, 1, 12);
        plant(helper, crop, 0);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack soil = new ItemStack(Moles.MOLEHILL_SOIL.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, soil);
        BlockPos dirt = helper.absolutePos(new BlockPos(4, 0, 4));
        helper.assertTrue(use(player, soil, dirt) == InteractionResult.PASS, "it does nothing on untilled ground");
        BlockPos farmland = helper.absolutePos(crop.below());
        helper.assertFalse(HorseHarrows.isSeedbed(level, farmland), "plain farmland");
        helper.assertTrue(use(player, soil, helper.absolutePos(crop)).consumesAction(), "used on the crop, it goes round it");
        helper.assertTrue(HorseHarrows.isSeedbed(level, farmland), "the farmland is a fine seedbed");
        helper.assertTrue(soil.getCount() == 1, "it takes one");
        use(player, soil, farmland);
        helper.assertTrue(soil.getCount() == 1, "a seedbed already needs no more");
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = YARD, batch = BATCH)
    public static void aMoleKeepsItsBurrowAndPatchWhenSaved(GameTestHelper helper) {
        ground(helper);
        MoleEntity mole = burrowed(helper, MIDDLE);
        mole.setCoat(MoleEntity.Coat.CREAM);
        helper.assertTrue(mole.getType().is(MiniAnimals.CARRIABLE), "a mole above ground goes in a Wicker Carrier");
        CompoundTag saved = mole.saveWithoutId(new CompoundTag());
        MoleEntity copy = Moles.ENTITY.get().create(helper.getLevel());
        copy.load(saved);
        helper.assertTrue(copy.isBurrowed(), "still underground");
        helper.assertTrue(mole.getTerritory().equals(copy.getTerritory()), "in the same patch");
        helper.assertTrue(copy.getCoat() == MoleEntity.Coat.CREAM, "in the same coat");
        copy.discard();
        cleanUp(helper);
        helper.succeed();
    }

    // ---- helpers

    /** A dirt floor over the whole yard: the topsoil moles tunnel through, at y 0. */
    private static void ground(GameTestHelper helper) {
        for (int x = 0; x < YARD_SIZE; x++) {
            for (int z = 0; z < YARD_SIZE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.DIRT);
            }
        }
    }

    private static BlockPos soil(GameTestHelper helper, int x, int z) {
        return helper.absolutePos(new BlockPos(x, 0, z));
    }

    private static void plant(GameTestHelper helper, BlockPos pos, int age) {
        helper.setBlock(pos.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE));
        helper.setBlock(pos, ((CropBlock) Blocks.WHEAT).getStateForAge(age));
    }

    /** A mole (with no will of its own, but tunnelling all the same) dug in under {@code pos}. */
    private static MoleEntity burrowed(GameTestHelper helper, BlockPos pos) {
        MoleEntity mole = helper.spawnWithNoFreeWill(Moles.ENTITY.get(), pos);
        mole.setCoat(MoleEntity.Coat.VELVET);
        helper.assertTrue(mole.burrow(), "the mole digs in");
        return mole;
    }

    private static InteractionResult use(Player player, ItemStack stack, BlockPos pos) {
        return stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false)));
    }

    private static List<MoleEntity> moles(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(MoleEntity.class, helper.getBounds().inflate(2, 4, 2), MoleEntity::isAlive);
    }

    /** Removes the test's moles, traps, chasers and drops, so no other test finds them. */
    private static void cleanUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AABB around = helper.getBounds().inflate(4);
        BlockPos.betweenClosedStream(helper.absolutePos(new BlockPos(0, 1, 0)), helper.absolutePos(new BlockPos(YARD_SIZE - 1, 1, YARD_SIZE - 1)))
                .filter(pos -> level.getBlockState(pos).is(Moles.MOLE_TRAP.get()) || level.getBlockState(pos).is(Moles.MOLE_CHASER.get()))
                .map(BlockPos::immutable)
                .toList()
                .forEach(pos -> level.removeBlock(pos, false));
        level.getEntitiesOfClass(MoleEntity.class, around).forEach(MoleEntity::discard);
        level.getEntitiesOfClass(ItemEntity.class, around).forEach(Entity::discard);
    }
}
