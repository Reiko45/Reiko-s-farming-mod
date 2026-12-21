package io.github.reiko45.reikosfarming.gametest;

import java.util.Locale;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.phys.Vec3;

/**
 * For the failure messages of tests that wait on an animal's own doings: where it is, which of its goals it's busy with, and
 * what else is alive near it. A test like that fails by timing out, and without this a CI log only says what didn't happen.
 */
final class AnimalWatch {
    private AnimalWatch() {
    }

    /** Where {@code mob} is in the test's yard, what it's busy with, and what's near it. */
    static String whatItIsDoing(GameTestHelper helper, Mob mob) {
        String goals = mob.goalSelector.getAvailableGoals().stream().filter(WrappedGoal::isRunning)
                .map(goal -> goal.getGoal().getClass().getSimpleName()).filter(name -> !name.isEmpty())
                .collect(Collectors.joining(", "));
        String near = helper.getLevel().getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(10.0), other -> other != mob)
                .stream().map(other -> BuiltInRegistries.ENTITY_TYPE.getKey(other.getType()).getPath() + " "
                        + inYard(helper, other.position()))
                .collect(Collectors.joining(", "));
        return "at " + inYard(helper, mob.position()) + (mob.onGround() ? " on the ground" : "") + (mob.isInWater() ? " in water" : "")
                + ", busy with [" + goals + "], near [" + near + "]";
    }

    private static String inYard(GameTestHelper helper, Vec3 absolute) {
        Vec3 at = helper.relativeVec(absolute);
        return String.format(Locale.ROOT, "(%.1f, %.1f, %.1f)", at.x, at.y, at.z);
    }
}
