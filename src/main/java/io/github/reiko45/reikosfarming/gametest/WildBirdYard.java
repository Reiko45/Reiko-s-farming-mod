package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.wildbird.WildBird;
import io.github.reiko45.reikosfarming.wildbird.WildBirds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.SingleThreadedRandomSource;

/**
 * A wide yard under the open sky for the tests of hawks and eagles, hummingbirds and woodpeckers: what's built in it (up over the
 * test's own height, too) and what flies about it is cleared away at the end. Places are counted from the middle of the ground.
 */
final class WildBirdYard {
    static final long NOON = 6000L;
    static final long MIDNIGHT = 18000L;
    /** Dice that always come up, and dice that never do. */
    static final RandomSource LUCKY = dice(0.0);
    static final RandomSource UNLUCKY = dice(1.0);

    final GameTestHelper helper;
    final ServerLevel level;
    /** The first block over the ground in the middle of the yard. */
    final BlockPos middle;
    private final List<BlockPos> built = new ArrayList<>();
    private final List<Entity> about = new ArrayList<>();

    /** For tests in the {@code dog_yard} template, 25 blocks across. */
    WildBirdYard(GameTestHelper helper) {
        this.helper = helper;
        this.level = helper.getLevel();
        BlockPos centre = helper.absolutePos(new BlockPos(12, 1, 12));
        this.middle = centre.atY(WildBirds.groundHeight(level, centre.getX(), centre.getZ()));
    }

    private static RandomSource dice(double roll) {
        return new SingleThreadedRandomSource(0L) {
            @Override
            public double nextDouble() {
                return roll;
            }
        };
    }

    static void atTime(ServerLevel level, long time) {
        level.setDayTime(time);
        level.updateSkyBrightness();
    }

    BlockPos at(int x, int y, int z) {
        return middle.offset(x, y, z);
    }

    void set(BlockPos pos, BlockState state) {
        built.add(pos);
        level.setBlockAndUpdate(pos, state);
    }

    /** A post of logs (or a tree's bare trunk) {@code height} blocks tall. */
    void trunk(int x, int z, int height) {
        for (int y = 0; y < height; y++) {
            set(at(x, y, z), Blocks.OAK_LOG.defaultBlockState());
        }
    }

    /** One that keeps still, to be looked at and moved about. */
    <T extends Mob> T still(EntityType<T> type, double x, double y, double z) {
        T mob = put(type, x, y, z);
        mob.setNoAi(true);
        return mob;
    }

    /** One that goes about its day. */
    <T extends Mob> T put(EntityType<T> type, double x, double y, double z) {
        T mob = type.create(level);
        helper.assertTrue(mob != null, "there's no " + type);
        mob.moveTo(middle.getX() + 0.5 + x, middle.getY() + y, middle.getZ() + 0.5 + z, 0.0F, 0.0F);
        mob.setPersistenceRequired();
        level.addFreshEntity(mob);
        about.add(mob);
        return mob;
    }

    /** {@code bird}, flown in from outside the yard, is set down in it to keep still, clear of what goes on next door. */
    void bringIn(Mob bird) {
        bird.setNoAi(true);
        bird.moveTo(middle.getX() + 0.5, middle.getY() + 8.0, middle.getZ() + 0.5);
        about.add(bird);
    }

    /** {@code player} stands at a place in the yard (a mock player isn't in the world, so nothing finds them by itself). */
    void stand(Player player, double x, double y, double z) {
        player.moveTo(middle.getX() + 0.5 + x, middle.getY() + y, middle.getZ() + 0.5 + z, 0.0F, 0.0F);
    }

    void assertKey(Component message, String key, String what) {
        helper.assertTrue(message != null && message.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key),
                what + ", not " + message);
    }

    /** Clears the yard, and passes the test. */
    void done() {
        about.forEach(Entity::discard);
        level.getEntitiesOfClass(Entity.class, helper.getBounds().inflate(0.0, 32.0, 0.0), entity -> !(entity instanceof Player))
                .forEach(Entity::discard);
        // Birds that flew in from far off, or have flown over the wall.
        level.getEntitiesOfClass(WildBird.class, helper.getBounds().inflate(48.0),
                bird -> bird.getHome() != null && built.contains(bird.getHome())).forEach(Entity::discard);
        for (int i = built.size() - 1; i >= 0; i--) {
            level.setBlock(built.get(i), Blocks.AIR.defaultBlockState(), 2 | 16 | 32);
        }
        helper.succeed();
    }
}
