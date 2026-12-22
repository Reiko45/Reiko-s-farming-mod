package io.github.reiko45.reikosfarming.smallpet;

import io.github.reiko45.reikosfarming.critter.KeptAnimal;
import io.github.reiko45.reikosfarming.showybird.LandBird;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/**
 * A budgie or a canary: a small seed-eater that's happy in a {@linkplain BirdcageBlock Birdcage}, and happier in an
 * {@linkplain AviaryFeederBlock aviary}. What it does for company it does in the cage as well: see {@link #performCaged}.
 */
public abstract class CageBird extends LandBird {
    protected CageBird(EntityType<? extends CageBird> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new FlyGoal());
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(5, new NapGoal());
        goalSelector.addGoal(6, new FlitGoal(350));
        goalSelector.addGoal(7, new ForageGoal(500));
        goalSelector.addGoal(8, new StrollGoal(0.8));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    @Override
    protected TagKey<Item> foodTag() {
        return SmallPets.BIRDSEED;
    }

    @Override
    protected int hungerTime() {
        return 4000;
    }

    @Override
    protected double flushRadius() {
        return 4.0;
    }

    @Override
    protected double cruise() {
        return 0.34;
    }

    @Override
    protected float perchShare() {
        return 0.85F;
    }

    // --- In a cage

    /** What it does to be let sing: whistles its tune, or trills. Called with the bird standing in the cage at {@code cage}, not in the world. */
    public abstract void performCaged(ServerLevel level, BlockPos cage, int tick);

    /** How long that takes, in ticks. */
    public abstract int performanceTime();

    /** A tick of it in its cage, for drawing it there: singing, asleep, or just sitting. Client side. */
    public void poseCaged(boolean singing) {
        setAction(singing ? Action.CALLING : KeptAnimal.isNight(level()) ? Action.RESTING : Action.NONE);
        tickCount++;
        tickPose();
    }
}
