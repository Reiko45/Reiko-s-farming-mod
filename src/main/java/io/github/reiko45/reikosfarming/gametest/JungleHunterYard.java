package io.github.reiko45.reikosfarming.gametest;

import com.mojang.authlib.GameProfile;
import io.github.reiko45.reikosfarming.plains.Plains;
import io.github.reiko45.reikosfarming.plains.TermiteMoundBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/**
 * A yard of dirt under the open sky, 25 blocks across, for the tests of the jungle's animals and the small hunters: they need trees
 * taller than the test itself, so what's built in it is written down, and cleared away with the animals at the end. Places are counted
 * as in any other test; the ground is at y 0, so the animals stand at y 1.
 */
final class JungleHunterYard {
    /** Early enough that macaws are at the clay, weasels are still about and red pandas haven't had their nap. */
    static final long MORNING = 500L;
    static final long MIDNIGHT = 18000L;
    static final BlockPos MIDDLE = new BlockPos(12, 1, 12);
    private static final int SIZE = 25;

    final GameTestHelper helper;
    final ServerLevel level;
    private final List<BlockPos> built = new ArrayList<>();
    private final List<Entity> about = new ArrayList<>();
    private final List<FakePlayer> people = new ArrayList<>();

    JungleHunterYard(GameTestHelper helper) {
        this.helper = helper;
        this.level = helper.getLevel();
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.DIRT);
            }
        }
    }

    /** Sets the time of day, and clears away any rain an earlier test left. */
    static void atTime(ServerLevel level, long time) {
        level.setWeatherParameters(6000, 0, false, false);
        level.setRainLevel(0.0F); // it takes four seconds to clear up by itself
        level.setDayTime(time);
        level.updateSkyBrightness();
    }

    // ---- what's in it

    void set(BlockPos pos, BlockState state) {
        built.add(pos.immutable());
        helper.setBlock(pos, state);
    }

    void set(BlockPos pos, Block block) {
        set(pos, block.defaultBlockState());
    }

    BlockPos abs(BlockPos pos) {
        return helper.absolutePos(pos);
    }

    /** A bare trunk {@code height} logs tall. */
    void trunk(int x, int z, int height) {
        for (int y = 1; y <= height; y++) {
            set(new BlockPos(x, y, z), Blocks.JUNGLE_LOG);
        }
    }

    /** A tree: a trunk with a crown of leaves, three blocks across, round its top log and over it. */
    void tree(int x, int z, int height) {
        trunk(x, z, height);
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(x - 1, height, z - 1), new BlockPos(x + 1, height + 1, z + 1))) {
            if (pos.getX() != x || pos.getZ() != z || pos.getY() > height) {
                leaves(pos);
            }
        }
    }

    void leaves(BlockPos pos) {
        set(pos, Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
    }

    /** A Termite Mound, one block high to begin with, full of termites. */
    void mound(BlockPos pos) {
        set(pos, Plains.TERMITE_MOUND.get().defaultBlockState().setValue(TermiteMoundBlock.TERMITES, TermiteMoundBlock.FULL));
        for (int up = 1; up < TermiteMoundBlock.MAX_HEIGHT; up++) {
            mind(pos.above(up)); // they may build it higher
        }
    }

    /** A pen of oak fence, seven blocks across, round the middle of the yard, {@code high} blocks high. */
    void fence(int high) {
        for (int y = 0; y < high; y++) {
            for (int i = -3; i <= 3; i++) {
                for (BlockPos pos : List.of(MIDDLE.offset(i, y, -3), MIDDLE.offset(i, y, 3), MIDDLE.offset(-3, y, i), MIDDLE.offset(3, y, i))) {
                    set(pos, Blocks.OAK_FENCE);
                }
            }
        }
    }

    // ---- who's in it

    /** One that goes about its business, without leaving the yard. */
    <T extends Mob> T put(Supplier<EntityType<T>> type, BlockPos pos) {
        T mob = helper.spawn(type.get(), pos);
        mob.restrictTo(abs(MIDDLE), 11);
        about.add(mob);
        return mob;
    }

    /** One that stands where it is, with no mind of its own. */
    <T extends Mob> T still(Supplier<EntityType<T>> type, BlockPos pos) {
        T mob = helper.spawnWithNoFreeWill(type.get(), pos);
        about.add(mob);
        return mob;
    }

    <T extends Mob> T still(EntityType<T> type, BlockPos pos) {
        return still(() -> type, pos);
    }

    /** One that's come by itself, to be cleared away with the rest. */
    void mind(Entity entity) {
        about.add(entity);
    }

    /** A block that got there by itself, to be cleared away with the rest. */
    void mind(BlockPos pos) {
        built.add(pos.immutable());
    }

    /** Somebody at {@code pos} with {@code held} in their hand, whom the animals of this world can find. */
    FakePlayer person(BlockPos pos, ItemStack held) {
        return welcome(FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "jungle-visitor")), pos, held);
    }

    /** Puts {@code player} at {@code pos} with {@code held} in their hand, where the animals of this world can find them. */
    <T extends FakePlayer> T welcome(T player, BlockPos pos, ItemStack held) {
        player.setGameMode(GameType.SURVIVAL);
        Vec3 at = Vec3.atBottomCenterOf(abs(pos));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        player.setOnGround(true);
        player.setPose(Pose.STANDING);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        people.add(player);
        level.players().add(player);
        return player;
    }

    /** Somebody with {@code held} in their hand who only does what the test has them do. */
    Player hand(ItemStack held) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 at = Vec3.atBottomCenterOf(abs(MIDDLE));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        return player;
    }

    // ---- looking round

    /** How high {@code entity} is off the yard's ground, in blocks. */
    double height(Entity entity) {
        return entity.getY() - abs(MIDDLE).getY();
    }

    /** How many of {@code item} are lying in the yard. */
    int lying(Item item) {
        return level.getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2.0, 12.0, 2.0), found -> found.getItem().is(item))
                .stream().mapToInt(found -> found.getItem().getCount()).sum();
    }

    String doing(Mob mob) {
        return AnimalWatch.whatItIsDoing(helper, mob);
    }

    // ---- the end

    /** Clears the yard, so no other test finds what was in it. */
    void clear() {
        level.players().removeAll(people);
        about.forEach(Entity::discard);
        level.getEntitiesOfClass(Entity.class, helper.getBounds().inflate(2.0, 12.0, 2.0), entity -> !(entity instanceof Player))
                .forEach(Entity::discard);
        for (int i = built.size() - 1; i >= 0; i--) {
            BlockPos pos = abs(built.get(i));
            level.removeBlockEntity(pos);
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
        }
    }

    /** Clears it, and passes the test. */
    void done() {
        clear();
        helper.succeed();
    }
}
