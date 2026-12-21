package io.github.reiko45.reikosfarming.crayfish;

import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

/**
 * A crayfish wandering the bottom. It picks somewhere under water to walk to, so it keeps to its pond; one that has
 * climbed out onto the bank heads back to the nearest water.
 */
public class CrayfishStrollGoal extends RandomStrollGoal {
    /** How many spots it tries before it gives up looking for one under water. */
    private static final int TRIES = 10;
    /** How far it looks for water to go back to from the bank. */
    private static final int BANK_SEARCH = 8;

    private final CrayfishEntity crayfish;

    public CrayfishStrollGoal(CrayfishEntity crayfish, double speed) {
        super(crayfish, speed, 60);
        this.crayfish = crayfish;
    }

    @Nullable
    @Override
    protected Vec3 getPosition() {
        for (int i = 0; i < TRIES; i++) {
            Vec3 pos = DefaultRandomPos.getPos(crayfish, 8, 3);
            if (pos != null && isWater(BlockPos.containing(pos))) {
                return pos;
            }
        }
        if (crayfish.isInWater()) {
            return null; // nowhere else under water to go: stay put rather than wander onto the bank
        }
        Optional<BlockPos> water = BlockPos.findClosestMatch(crayfish.blockPosition(), BANK_SEARCH, 3, this::isWater);
        return water.map(Vec3::atBottomCenterOf).orElseGet(() -> DefaultRandomPos.getPos(crayfish, 8, 3));
    }

    private boolean isWater(BlockPos pos) {
        return crayfish.level().getFluidState(pos).is(FluidTags.WATER);
    }
}
