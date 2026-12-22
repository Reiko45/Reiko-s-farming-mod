package io.github.reiko45.reikosfarming.nocturnal;

import io.github.reiko45.reikosfarming.den.Dens;
import io.github.reiko45.reikosfarming.den.MouthedDenBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * An Aardvark Burrow: {@value #ROOM} aardvarks sleep the day in it, and as many pangolins, who don't dig much themselves. Any other
 * aardvark in a fright may bolt in.
 */
public class AardvarkBurrowBlockEntity extends MouthedDenBlockEntity {
    public static final int ROOM = 3;
    /** How many can squeeze in at once. */
    public static final int CROWD = 7;

    public AardvarkBurrowBlockEntity(BlockPos pos, BlockState state) {
        super(Nocturnals.AARDVARK_BURROW_BLOCK_ENTITY.get(), pos, state);
    }

    @Override
    public int roomFor(EntityType<?> type) {
        return type == Nocturnals.AARDVARK.get() || type == Nocturnals.PANGOLIN.get() ? ROOM : 0;
    }

    @Override
    protected int roomInside() {
        return CROWD;
    }

    @Override
    protected boolean takesGuests(Animal animal) {
        return animal instanceof AardvarkEntity;
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, AardvarkBurrowBlockEntity burrow) {
        if (level instanceof ServerLevel server && (level.getGameTime() + pos.hashCode()) % 20 == 0) {
            burrow.tickDen(server);
        }
    }

    /** Lets out one at a time once it's dark, if there's nothing out there. */
    public void tickDen(ServerLevel level) {
        forgetTheLost(level);
        if (insideCount() > 0 && level.isNight() && doorIsClear(level) && !Dens.isScaryNear(level, doorway(), Nocturnals.THREATS)) {
            letOutNext(level);
        }
    }
}
