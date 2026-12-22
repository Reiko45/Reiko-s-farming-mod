package io.github.reiko45.reikosfarming.southwilds;

import io.github.reiko45.reikosfarming.den.Dens;
import io.github.reiko45.reikosfarming.den.MouthedDenBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * The nursery in a Mara Den. The pairs that share it only ever stand outside: it's their pups that go in, whoever's they are, for the night
 * or when there's something about. They come out by day, once there's a grown one there to keep an eye on them.
 */
public class MaraDenBlockEntity extends MouthedDenBlockEntity {
    /** How many maras, big and small, share one, and how many pups fit in it. */
    public static final int ROOM = 24;
    public static final int PUPS = 12;
    /** How near a grown one has to be for the pups to come out, in blocks. */
    public static final double WATCHED = 12.0;

    public MaraDenBlockEntity(BlockPos pos, BlockState state) {
        super(SouthWilds.MARA_DEN_BLOCK_ENTITY.get(), pos, state);
    }

    @Override
    public int roomFor(EntityType<?> type) {
        return type == SouthWilds.MARA.get() ? ROOM : 0;
    }

    @Override
    protected int roomInside() {
        return PUPS;
    }

    @Override
    protected boolean takesGuests(Animal animal) {
        return animal instanceof MaraEntity && animal.isBaby();
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, MaraDenBlockEntity den) {
        if (level instanceof ServerLevel server && (level.getGameTime() + pos.hashCode()) % 20 == 0) {
            den.tickDen(server);
        }
    }

    /** Whether there's a grown mara near enough to look after them. */
    public boolean isWatched(ServerLevel level) {
        return !level.getEntitiesOfClass(MaraEntity.class, new AABB(getBlockPos()).inflate(WATCHED, 4.0, WATCHED),
                mara -> mara.isAlive() && !mara.isBaby() && !mara.isFleeing()).isEmpty();
    }

    /** Lets out one at a time by day, if there's nothing out there and somebody's watching. */
    public void tickDen(ServerLevel level) {
        forgetTheLost(level);
        if (insideCount() > 0 && !level.isNight() && doorIsClear(level) && isWatched(level) && !Dens.isScaryNear(level, doorway(), SouthWilds.MARA_THREATS)) {
            letOutNext(level);
        }
    }
}
