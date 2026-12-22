package io.github.reiko45.reikosfarming.gametest;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * What the tests of the arctic animals and of the reef and tide pool ones share, over and above the aquarium ({@link SeaTank}) and the
 * yard with a pool in it ({@link ShoreYard}): settings held at what a test needs, a yard in another biome, and looking for what's been
 * dropped.
 */
final class ColdAndSaltYard {
    private ColdAndSaltYard() {
    }

    /** Settings held at what a test needs, so that nothing in it hangs on a coin toss, till they're put {@link #back}. */
    static final class Settings {
        private final List<Runnable> before = new ArrayList<>();

        <T> Settings hold(ModConfigSpec.ConfigValue<T> setting, T value) {
            T was = setting.get();
            before.add(() -> setting.set(was));
            setting.set(value);
            return this;
        }

        void back() {
            before.reversed().forEach(Runnable::run);
            before.clear();
        }
    }

    /** Makes the test's yard part of {@code biome}, up to {@code high} blocks over its floor. Returns what undoes it. */
    static Runnable biome(GameTestHelper helper, ResourceKey<Biome> biome, int high) {
        ServerLevel level = helper.getLevel();
        Holder<Biome> before = level.getBiome(helper.absolutePos(new BlockPos(12, 1, 12)));
        fill(helper, level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(biome), high);
        return () -> fill(helper, before, high);
    }

    private static void fill(GameTestHelper helper, Holder<Biome> biome, int high) {
        AABB bounds = helper.getBounds();
        FillBiomeCommand.fill(helper.getLevel(), BlockPos.containing(bounds.minX, bounds.minY - 4, bounds.minZ),
                BlockPos.containing(bounds.maxX, bounds.minY + high, bounds.maxZ), biome).ifRight(error -> {
            throw new IllegalStateException("couldn't change the biome: " + error.getMessage());
        });
    }

    /** One in the yard at {@code x}, {@code y}, {@code z}, going about its day; {@code still} keeps it where it is. */
    static <T extends Mob> T put(GameTestHelper helper, EntityType<T> type, double x, double y, double z, boolean still) {
        T mob = type.create(helper.getLevel());
        helper.assertTrue(mob != null, "there's no " + type);
        Vec3 at = helper.absoluteVec(new Vec3(x, y, z));
        mob.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        mob.setPersistenceRequired();
        mob.setNoAi(still);
        helper.getLevel().addFreshEntity(mob);
        return mob;
    }

    /** What's lying about in the yard, up to {@code high} blocks over it. */
    static List<ItemEntity> lying(GameTestHelper helper, double high) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(1.0).expandTowards(0.0, high, 0.0));
    }

    /** How many of {@code item} are lying about in it. */
    static int lying(GameTestHelper helper, ItemLike item, double high) {
        return lying(helper, high).stream().filter(drop -> drop.getItem().is(item.asItem())).mapToInt(drop -> drop.getItem().getCount()).sum();
    }

    /** The yard under {@code block}, from corner to corner at {@code y}. */
    static void layer(GameTestHelper helper, int y, Block block) {
        for (int x = 0; x < ShoreYard.SIZE; x++) {
            for (int z = 0; z < ShoreYard.SIZE; z++) {
                helper.setBlock(new BlockPos(x, y, z), block);
            }
        }
    }

    /** Whether {@code biome} is where {@code type} turns up by itself. */
    static boolean turnsUpIn(ServerLevel level, EntityType<?> type, ResourceKey<Biome> biome) {
        return level.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(biome).getMobSettings().getMobs(type.getCategory()).unwrap().stream()
                .anyMatch(spawner -> spawner.type == type);
    }
}
