package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.den.BurrowAnimal;
import io.github.reiko45.reikosfarming.den.BurrowBlock;
import io.github.reiko45.reikosfarming.den.BurrowBlockEntity;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What {@link MountainAnimalTests} and {@link DesertAnimalTests} share. They run on the 25 by 25 dog yard, with a floor of their own
 * over it, so the animals stand at y 1.
 */
final class HighAndDryYard {
    static final String YARD = FarmDogTests.YARD;
    static final int SIZE = 25;
    static final long MORNING = 1000L;
    static final long NOON = 6000L;
    static final long MIDNIGHT = 18000L;
    static final BlockPos MIDDLE = new BlockPos(12, 1, 12);

    private HighAndDryYard() {
    }

    static void atTime(ServerLevel level, long time) {
        level.setDayTime(time);
        level.updateSkyBrightness();
    }

    /** Dry weather: rain is {@code rain} ticks off once {@code clear} ticks have gone by, and there is none left over from an earlier test. */
    static void weather(ServerLevel level, int clear, int rain) {
        level.setWeatherParameters(clear, rain, false, false);
        level.setRainLevel(0.0F); // it takes four seconds to clear up by itself
    }

    /** A floor of {@code block} over the whole yard. */
    static void ground(GameTestHelper helper, Block block) {
        fill(helper, new BlockPos(0, 0, 0), new BlockPos(SIZE - 1, 0, SIZE - 1), block);
    }

    static void fill(GameTestHelper helper, BlockPos from, BlockPos to, Block block) {
        BlockPos.betweenClosed(from, to).forEach(pos -> helper.setBlock(pos, block));
    }

    /** A square of {@code block} three blocks out round {@code middle}, {@code high} blocks high. */
    static void ring(GameTestHelper helper, BlockPos middle, int high, Block block) {
        for (int y = 0; y < high; y++) {
            for (int i = -3; i <= 3; i++) {
                for (BlockPos pos : List.of(middle.offset(i, y, -3), middle.offset(i, y, 3), middle.offset(-3, y, i), middle.offset(3, y, i))) {
                    helper.setBlock(pos, block);
                }
            }
        }
    }

    /** An empty burrow of the kind {@code block} at {@code pos}. */
    static BurrowBlockEntity burrow(GameTestHelper helper, BlockPos pos, Block block) {
        helper.setBlock(pos, block);
        return helper.getBlockEntity(pos);
    }

    /** The burrows there are in the yard. */
    static List<BurrowBlockEntity> burrowsHere(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        return BlockPos.betweenClosedStream(helper.getBounds()).filter(pos -> level.getBlockState(pos).getBlock() instanceof BurrowBlock)
                .map(pos -> (BurrowBlockEntity) level.getBlockEntity(pos)).toList();
    }

    /** The {@code BurrowAnimal}s of the class {@code type} out and about in the yard. */
    static <T extends BurrowAnimal> List<T> out(GameTestHelper helper, Class<T> type) {
        return helper.getLevel().getEntitiesOfClass(type, helper.getBounds().inflate(2.0));
    }

    /** A pretend player standing at {@code at} in the yard, whom nothing there can see: only for what's asked about them outright. */
    static Player playerAt(GameTestHelper helper, Vec3 at) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 pos = helper.absoluteVec(at);
        player.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        return player;
    }

    /** A pretend player who's really there, for the animals to see. */
    static Player playerInYard(GameTestHelper helper, Vec3 at) {
        Player player = playerAt(helper, at);
        helper.getLevel().addFreshEntity(player);
        return player;
    }

    /** How many of {@code item} are lying about in the yard. */
    static int lying(GameTestHelper helper, ItemLike item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1.0), drop -> drop.getItem().is(item.asItem()))
                .stream().mapToInt(drop -> drop.getItem().getCount()).sum();
    }

    static CompoundTag saved(Entity entity) {
        return entity.saveWithoutId(new CompoundTag());
    }

    /** Takes the test's burrows away and removes its animals, players and dropped items, so no other test finds them. */
    static void cleanUp(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AABB bounds = helper.getBounds();
        BlockPos.betweenClosedStream(bounds).forEach(pos -> {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof BurrowBlock) {
                level.setBlock(pos.immutable(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS);
            }
        });
        AABB around = bounds.inflate(2.0);
        level.getEntitiesOfClass(LivingEntity.class, around, entity -> entity instanceof Mob || entity instanceof Player).forEach(Entity::discard);
        level.getEntitiesOfClass(ItemEntity.class, around).forEach(Entity::discard);
    }
}
