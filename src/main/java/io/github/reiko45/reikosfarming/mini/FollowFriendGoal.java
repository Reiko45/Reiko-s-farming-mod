package io.github.reiko45.reikosfarming.mini;

import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;

/**
 * A petted mini trots after whoever petted it for a minute or so ({@link MiniAnimals#FOLLOW_TIME}): when they get more than a
 * few blocks off it comes after them, and stops close by.
 */
public class FollowFriendGoal extends Goal {
    private final Animal animal;
    private final double speed;
    @Nullable
    private Player friend;
    private int recalculate;

    public FollowFriendGoal(Animal animal, double speed) {
        this.animal = animal;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        Player player = MiniAnimals.friendToFollow(animal);
        if (player == null || player.distanceToSqr(animal) < MiniAnimals.FOLLOW_START * MiniAnimals.FOLLOW_START) {
            return false;
        }
        friend = player;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        Player player = MiniAnimals.friendToFollow(animal);
        return player != null && player == friend
                && player.distanceToSqr(animal) > MiniAnimals.FOLLOW_CLOSE * MiniAnimals.FOLLOW_CLOSE;
    }

    @Override
    public void start() {
        recalculate = 0;
    }

    @Override
    public void stop() {
        friend = null;
        animal.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (friend == null) {
            return;
        }
        animal.getLookControl().setLookAt(friend, 10.0F, animal.getMaxHeadXRot());
        if (--recalculate <= 0) {
            recalculate = adjustedTickDelay(10);
            animal.getNavigation().moveTo(friend, speed);
        }
    }
}
