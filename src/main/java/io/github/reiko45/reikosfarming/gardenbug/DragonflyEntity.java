package io.github.reiko45.reikosfarming.gardenbug;

import io.github.reiko45.reikosfarming.swallow.Flies;
import java.util.Comparator;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/**
 * A dragonfly: it darts over the water, stops dead in the air, and is off again, or sits on a reed with its wings out in the sun.
 * It hunts flies: if any livestock near it has them, it's there in a flash and has them off it.
 */
public class DragonflyEntity extends GardenBug {
    /** How far it sees flies, in blocks. */
    public static final double FLY_SIGHT = 14.0;
    /** How long between one animal's flies and the next, in ticks. */
    public static final int HUNT_COOLDOWN = 100;

    @Nullable
    private Animal pestered;
    private int huntIn;
    private int chase;
    private int hover;
    /** How many animals it's rid of flies since it was loaded, for tests. */
    private int swarmsCaught;

    public DragonflyEntity(EntityType<? extends DragonflyEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public GardenBugs.Family family() {
        return GardenBugs.DRAGONFLIES;
    }

    @Override
    protected int wildKind(ServerLevelAccessor level, RandomSource random) {
        return random.nextInt(family().kinds().size());
    }

    /** On dry days. */
    @Override
    public boolean isOut() {
        return level().isDay() && !level().isRainingAt(blockPosition());
    }

    @Override
    protected TagKey<Block> perches() {
        return GardenBugs.DRAGONFLY_PERCHES;
    }

    @Override
    protected int perchTime() {
        return 80 + random.nextInt(160);
    }

    @Override
    protected double flySpeed() {
        return 0.36;
    }

    public int swarmsCaught() {
        return swarmsCaught;
    }

    @Override
    protected void live(ServerLevel level) {
        if (huntFlies(level)) {
            return;
        }
        if (hover > 0) {
            // Hanging in the air in one place, as if on a string.
            hover--;
            setDeltaMovement(getDeltaMovement().scale(0.6).add(0.0, Math.sin(tickCount * 0.6) * 0.004, 0.0));
            if (hover == 0) {
                target = null;
            }
            return;
        }
        if (!isSettled() && target != null && perch == null && position().distanceToSqr(target) < 0.25) {
            hover = 12 + random.nextInt(40);
            return;
        }
        super.live(level);
    }

    /** After the flies on some animal near it. Returns whether it's busy with that. */
    private boolean huntFlies(ServerLevel level) {
        if (huntIn > 0) {
            huntIn--;
            return false;
        }
        if (pestered == null) {
            if ((tickCount + getId()) % 20 != 0) {
                return false;
            }
            pestered = level.getEntitiesOfClass(Animal.class, getBoundingBox().inflate(FLY_SIGHT, 6.0, FLY_SIGHT), animal -> animal.isAlive() && Flies.hasFlies(animal))
                    .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
            if (pestered == null) {
                return false;
            }
            chase = 200;
            hover = 0;
            perch = null;
            setSettled(false);
        }
        if (!pestered.isAlive() || !Flies.hasFlies(pestered) || --chase <= 0) {
            pestered = null;
            target = null;
            huntIn = HUNT_COOLDOWN;
            return false;
        }
        Vec3 over = pestered.position().add(0.0, pestered.getBbHeight() + 0.3, 0.0);
        flyTowards(over, flySpeed());
        if (position().distanceToSqr(over) < 1.0) {
            Flies.remove(pestered);
            swarmsCaught++;
            playSound(GardenBugs.WINGS.get(), 0.7F, 1.0F);
            pestered = null;
            target = null;
            huntIn = HUNT_COOLDOWN;
        }
        return true;
    }
}
