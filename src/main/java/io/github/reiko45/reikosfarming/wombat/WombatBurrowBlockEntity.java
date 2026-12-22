package io.github.reiko45.reikosfarming.wombat;

import io.github.reiko45.reikosfarming.den.Dens;
import io.github.reiko45.reikosfarming.den.MouthedDenBlockEntity;
import io.github.reiko45.reikosfarming.downunder.TasmanianDevilEntity;
import io.github.reiko45.reikosfarming.marsupial.Marsupials;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Wombat Burrow: {@value #ROOM} wombats live in it, asleep inside by day, and any other in a fright may dive in. They come out one
 * at a time after dark, when there's nothing outside to be afraid of.
 */
public class WombatBurrowBlockEntity extends MouthedDenBlockEntity {
    public static final int ROOM = 3;
    /** How many can squeeze in at once. */
    public static final int CROWD = 5;

    public WombatBurrowBlockEntity(BlockPos pos, BlockState state) {
        super(Wombats.BURROW_BLOCK_ENTITY.get(), pos, state);
    }

    @Override
    public int roomFor(EntityType<?> type) {
        return type == Wombats.ENTITY.get() ? ROOM : 0;
    }

    @Override
    protected int roomInside() {
        return CROWD;
    }

    /** Any wombat, and a Tasmanian devil that needs somewhere to sleep. */
    @Override
    protected boolean takesGuests(Animal animal) {
        return animal instanceof WombatEntity || animal instanceof TasmanianDevilEntity;
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, WombatBurrowBlockEntity burrow) {
        if (level instanceof ServerLevel server && (level.getGameTime() + pos.hashCode()) % 20 == 0) {
            burrow.tickDen(server);
        }
    }

    /** Lets out one at a time, after dark, if it's safe. */
    public void tickDen(ServerLevel level) {
        forgetTheLost(level);
        if (insideCount() == 0 || !level.isNight() || !doorIsClear(level) || Dens.isScaryNear(level, doorway(), Marsupials.THREATS)) {
            return;
        }
        letOutNext(level);
    }
}
