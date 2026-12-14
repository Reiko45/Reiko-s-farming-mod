package io.github.reiko45.reikosfarming.beekeeping;

import io.github.reiko45.reikosfarming.Config;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

/**
 * What a puff from a Bee Smoker does. Bees in the smoke stop being angry and stay calm for {@code smokerCalmTime}: they won't
 * pick a target in that time, whatever happens. Hives and bee nests in it (anything with a {@link BeehiveBlockEntity}) count as
 * smoked for as long, as though there were a lit campfire under them (see the mixins on {@code CampfireBlock#isSmokeyPos},
 * {@code BeehiveBlockEntity#isSedated} and {@code BeehiveBlock#playerDestroy}): taking their honey or comb, or breaking them,
 * doesn't anger the bees, and the bees inside stay in.
 */
public final class BeeSmoke {
    private BeeSmoke() {
    }

    /** What one puff reached. */
    public record Puff(int bees, int hives) {
    }

    /**
     * Puffs smoke at {@code center}: calms the bees and smokes the hives within {@code smokerRadius} of it, for
     * {@code smokerCalmTime}. Returns how many of each it reached.
     */
    public static Puff puff(ServerLevel level, Vec3 center) {
        int radius = Config.SMOKER_RADIUS.get();
        long until = level.getGameTime() + Config.SMOKER_CALM_TIME.get();
        AABB area = new AABB(center, center).inflate(radius);
        int bees = 0;
        for (Bee bee : level.getEntitiesOfClass(Bee.class, area, bee -> bee.position().distanceTo(center) <= radius + 0.5)) {
            calm(bee, until);
            level.sendParticles(ParticleTypes.WHITE_SMOKE, bee.getX(), bee.getY() + 0.2, bee.getZ(), 3, 0.15, 0.1, 0.15, 0.01);
            bees++;
        }
        int hives = 0;
        BlockPos middle = BlockPos.containing(center);
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-radius, -radius, -radius), middle.offset(radius, radius, radius))) {
            if (Vec3.atCenterOf(pos).distanceTo(center) > radius + 0.5
                    || !(level.getBlockEntity(pos) instanceof BeehiveBlockEntity hive)) {
                continue;
            }
            hive.setData(Beekeeping.SMOKED_UNTIL, until);
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 3, 0.25, 0.1,
                    0.25, 0.005);
            hives++;
        }
        return new Puff(bees, hives);
    }

    /** Calms {@code bee} down until {@code until} (in game time): it stops being angry now, and won't pick a target till then. */
    public static void calm(Bee bee, long until) {
        bee.setData(Beekeeping.SMOKED_UNTIL, Math.max(until, bee.getData(Beekeeping.SMOKED_UNTIL)));
        bee.stopBeingAngry();
    }

    /** Whether {@code bee} is calm from the smoke just now. */
    public static boolean isCalm(Entity bee) {
        return bee.hasData(Beekeeping.SMOKED_UNTIL) && bee.getData(Beekeeping.SMOKED_UNTIL) > bee.level().getGameTime();
    }

    /** Whether the hive (or bee nest) {@code blockEntity} is smoked just now. */
    public static boolean isSmoked(@Nullable BlockEntity blockEntity) {
        return blockEntity instanceof BeehiveBlockEntity hive && hive.getLevel() != null && hive.hasData(Beekeeping.SMOKED_UNTIL)
                && hive.getData(Beekeeping.SMOKED_UNTIL) > hive.getLevel().getGameTime();
    }

    /** Whether there's a smoked hive (or bee nest) at {@code pos}. */
    public static boolean isSmoked(Level level, BlockPos pos) {
        return isSmoked(level.getBlockEntity(pos));
    }

    /** A bee calmed by smoke can't pick anyone to sting till the smoke wears off. */
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof Bee bee && event.getNewAboutToBeSetTarget() != null && isCalm(bee)) {
            event.setCanceled(true);
        }
    }
}
