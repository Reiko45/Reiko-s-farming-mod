package io.github.reiko45.reikosfarming.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * What {@link PlainsHerdTests} and {@link PlainsHunterTests} share, on top of {@link ShoreYard}: the 25 by 25 dog yard with earth two
 * blocks deep, so animals stand on it at y 2, now and then with a pool in the middle.
 */
final class PlainsYard {
    static final String YARD = ShoreYard.YARD;
    /** The middle of the yard, where the pool is, and the top of the water in it. */
    static final BlockPos MIDDLE = new BlockPos(12, 2, 12);
    static final BlockPos WATER = MIDDLE.below();

    private PlainsYard() {
    }

    static void land(GameTestHelper helper) {
        ShoreYard.land(helper, Blocks.DIRT);
    }

    /** A pool nine blocks across in the middle of the yard, {@code depth} (1 or 2) blocks deep. */
    static void pool(GameTestHelper helper, int depth) {
        ShoreYard.pool(helper, Blocks.DIRT, 8, 16, depth);
    }

    /** A pretend player of {@code mode} standing at {@code at} in the yard, whom nothing there can see. */
    static Player playerAt(GameTestHelper helper, Vec3 at, GameType mode) {
        Player player = helper.makeMockPlayer(mode);
        Vec3 pos = helper.absoluteVec(at);
        player.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        return player;
    }

    static void creep(Player player, boolean creeping) {
        player.setShiftKeyDown(creeping);
        player.setPose(creeping ? Pose.CROUCHING : Pose.STANDING);
    }

    /** How many of {@code item} are lying about in the yard. */
    static int lying(GameTestHelper helper, ItemLike item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1.0), drop -> drop.getItem().is(item.asItem()))
                .stream().mapToInt(drop -> drop.getItem().getCount()).sum();
    }

    static String doing(GameTestHelper helper, Mob mob) {
        return AnimalWatch.whatItIsDoing(helper, mob);
    }

    static boolean unhurt(LivingEntity one) {
        return one.isAlive() && one.getHealth() == one.getMaxHealth();
    }

    /** Takes away the test's water, blocks, animals and dropped items, so no other test finds them. */
    static void cleanUp(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 0, 0), new BlockPos(ShoreYard.SIZE - 1, 8, ShoreYard.SIZE - 1))) {
            helper.getLevel().setBlock(helper.absolutePos(pos), (pos.getY() < 2 ? Blocks.DIRT : Blocks.AIR).defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        ShoreYard.cleanUp(helper);
    }
}
