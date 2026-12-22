package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * An aquarium the size of the dog yard for the tests of whales, sharks, manta rays and seahorses: sand at y 0, water from y 1 up to
 * {@code depth}, and glass round it that stands well clear of the top, so nothing leaps out. Nothing in it hangs on a coin toss: no
 * whale leaps unasked, no bait brings in strangers, and what may be left behind always is. {@link #empty} puts everything back.
 *
 * <p>Whales and sharks notice things a long way off, so each test that waits for one to do something is a batch of its own.
 */
final class SeaTank {
    static final int SIZE = 25;
    /** How far the glass stands above the water. */
    private static final int RIM = 7;
    private static final int QUIETLY = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    final GameTestHelper helper;
    final ServerLevel level;
    private final int depth;
    private final Runnable restore;
    private Holder<Biome> biomeBefore;

    SeaTank(GameTestHelper helper, int depth) {
        this.helper = helper;
        this.level = helper.getLevel();
        this.depth = depth;
        double lure = Config.SEA_BAIT_LURE_CHANCE.get();
        double breach = Config.WHALE_BREACH_CHANCE.get();
        double ambergris = Config.AMBERGRIS_CHANCE.get();
        double tooth = Config.SHARK_TOOTH_CHANCE.get();
        double brood = Config.SEAHORSE_BROOD_CHANCE.get();
        int broodTime = Config.SEAHORSE_BROOD_TIME.get();
        this.restore = () -> {
            Config.SEA_BAIT_LURE_CHANCE.set(lure);
            Config.WHALE_BREACH_CHANCE.set(breach);
            Config.AMBERGRIS_CHANCE.set(ambergris);
            Config.SHARK_TOOTH_CHANCE.set(tooth);
            Config.SEAHORSE_BROOD_CHANCE.set(brood);
            Config.SEAHORSE_BROOD_TIME.set(broodTime);
        };
        Config.SEA_BAIT_LURE_CHANCE.set(0.0);
        Config.WHALE_BREACH_CHANCE.set(0.0);
        Config.AMBERGRIS_CHANCE.set(1.0);
        Config.SHARK_TOOTH_CHANCE.set(1.0);
        Config.SEAHORSE_BROOD_CHANCE.set(1.0);
        Config.SEAHORSE_BROOD_TIME.set(100);
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                set(x, 0, z, Blocks.SAND);
                if (isWall(x, z)) {
                    for (int y = 1; y <= depth + RIM; y++) {
                        set(x, y, z, Blocks.GLASS);
                    }
                }
            }
        }
        for (int x = 1; x < SIZE - 1; x++) {
            for (int z = 1; z < SIZE - 1; z++) {
                for (int y = 1; y <= depth; y++) {
                    set(x, y, z, Blocks.WATER);
                }
            }
        }
    }

    private static boolean isWall(int x, int z) {
        return x == 0 || z == 0 || x == SIZE - 1 || z == SIZE - 1;
    }

    private void set(int x, int y, int z, Block block) {
        level.setBlock(helper.absolutePos(new BlockPos(x, y, z)), block.defaultBlockState(), QUIETLY);
    }

    /** Where the top of the water is, in the test's own heights. */
    double top() {
        return depth + 8.0 / 9.0;
    }

    /** Makes the tank, and the ground under it, part of {@code biome}. */
    void biome(ResourceKey<Biome> biome) {
        if (biomeBefore == null) {
            biomeBefore = level.getBiome(helper.absolutePos(new BlockPos(12, 1, 12)));
        }
        fill(level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(biome));
    }

    private void fill(Holder<Biome> biome) {
        AABB bounds = helper.getBounds();
        FillBiomeCommand.fill(level, BlockPos.containing(bounds.minX, bounds.minY - 4, bounds.minZ),
                BlockPos.containing(bounds.maxX, bounds.minY + depth + 4, bounds.maxZ), biome).ifRight(error -> {
            throw new IllegalStateException("couldn't change the biome: " + error.getMessage());
        });
    }

    /** One that goes about its day. */
    <T extends Mob> T put(EntityType<T> type, double x, double y, double z) {
        T mob = type.create(level);
        helper.assertTrue(mob != null, "there's no " + type);
        Vec3 at = helper.absoluteVec(new Vec3(x, y, z));
        mob.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        mob.setPersistenceRequired();
        level.addFreshEntity(mob);
        return mob;
    }

    /** One that keeps still. */
    <T extends Mob> T still(EntityType<T> type, double x, double y, double z) {
        T mob = put(type, x, y, z);
        mob.setNoAi(true);
        return mob;
    }

    /** Somebody in the water, really there for the animals to find, who doesn't drown, sink or drift. */
    Player swimmer(double x, double y, double z) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 at = helper.absoluteVec(new Vec3(x, y, z));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        player.setNoGravity(true);
        player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 24000));
        level.addFreshEntity(player);
        return player;
    }

    /** Looks at a spot in the tank. */
    void look(Player player, double x, double y, double z) {
        player.lookAt(EntityAnchorArgument.Anchor.EYES, helper.absoluteVec(new Vec3(x, y, z)));
    }

    /** Everything out of it, the water first, and the settings and the biome back as they were. */
    void empty() {
        restore.run();
        AABB all = helper.getBounds().inflate(2.0).expandTowards(0.0, depth + 10.0, 0.0);
        level.getEntitiesOfClass(Entity.class, all, entity -> !(entity instanceof LivingEntity) || !(entity instanceof net.minecraft.server.level.ServerPlayer))
                .forEach(Entity::discard);
        for (int y = depth + RIM; y >= 1; y--) {
            for (int x = 1; x < SIZE - 1; x++) {
                for (int z = 1; z < SIZE - 1; z++) {
                    set(x, y, z, Blocks.AIR);
                }
            }
        }
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                if (isWall(x, z)) {
                    for (int y = depth + RIM; y >= 1; y--) {
                        set(x, y, z, Blocks.AIR);
                    }
                }
            }
        }
        if (biomeBefore != null) {
            fill(biomeBefore);
        }
    }
}
