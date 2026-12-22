package io.github.reiko45.reikosfarming.wombat;

import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import io.github.reiko45.reikosfarming.den.Dens;
import io.github.reiko45.reikosfarming.downunder.TasmanianDevilEntity;
import io.github.reiko45.reikosfarming.marsupial.Marsupials;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A Wombat Burrow: {@value #ROOM} wombats live in it, asleep inside by day, and any other in a fright may dive in. They come out one
 * at a time after dark, when there's nothing outside to be afraid of.
 */
public class WombatBurrowBlockEntity extends DenBlockEntity {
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

    @Override
    protected double doorHeight() {
        return 0.0;
    }

    private Direction facing() {
        return getBlockState().hasProperty(WombatBurrowBlock.FACING) ? getBlockState().getValue(WombatBurrowBlock.FACING) : Direction.NORTH;
    }

    /** Just outside the hole. */
    @Override
    public Vec3 doorway() {
        Direction facing = facing();
        return Vec3.atBottomCenterOf(getBlockPos()).add(facing.getStepX() * 0.95, 0.0, facing.getStepZ() * 0.95);
    }

    @Override
    public BlockPos approach() {
        return getBlockPos().relative(facing());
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
        Animal out = releaseNext(level, doorway());
        if (out != null) {
            float yaw = facing().toYRot();
            out.setYRot(yaw);
            out.setYBodyRot(yaw);
            out.setYHeadRot(yaw);
        }
    }
}
