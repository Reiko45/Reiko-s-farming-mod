package io.github.reiko45.reikosfarming.plains;

import io.github.reiko45.reikosfarming.den.Dens;
import io.github.reiko45.reikosfarming.den.MouthedDenBlockEntity;
import io.github.reiko45.reikosfarming.savanna.SafariAnimal;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A Warthog Burrow: a family of {@value #ROOM} lives in it and sleeps the night inside, and any other in a fright may bolt in. While a
 * grown one's inside, whatever comes sniffing at the hole gets its tusks.
 */
public class WarthogBurrowBlockEntity extends MouthedDenBlockEntity {
    public static final int ROOM = 5;
    /** How many can squeeze in at once. */
    public static final int CROWD = 7;
    /** How near the hole a hunter gets gored, how often at most, in ticks, and how long it runs after. */
    public static final double GORE_RANGE = 1.8;
    private static final int GORE_INTERVAL = 40;
    private static final int RUN_TIME = 160;

    private long nextGore;

    public WarthogBurrowBlockEntity(BlockPos pos, BlockState state) {
        super(Plains.WARTHOG_BURROW_BLOCK_ENTITY.get(), pos, state);
    }

    @Override
    public int roomFor(EntityType<?> type) {
        return type == Plains.WARTHOG.get() ? ROOM : 0;
    }

    @Override
    protected int roomInside() {
        return CROWD;
    }

    @Override
    protected boolean takesGuests(Animal animal) {
        return animal instanceof WarthogEntity;
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, WarthogBurrowBlockEntity burrow) {
        if (level instanceof ServerLevel server && (level.getGameTime() + pos.hashCode()) % 10 == 0) {
            burrow.goreIntruder(server);
            if ((level.getGameTime() + pos.hashCode()) % 20 == 0) {
                burrow.tickDen(server);
            }
        }
    }

    /** Lets out one at a time, by day, if there's nothing out there. */
    public void tickDen(ServerLevel level) {
        forgetTheLost(level);
        if (insideCount() > 0 && !level.isNight() && doorIsClear(level) && !Dens.isScaryNear(level, doorway(), Plains.WARTHOG_THREATS)) {
            letOutNext(level);
        }
    }

    /** A grown warthog inside goes for a hunter or a monster at the hole. Returns whether it got one. */
    public boolean goreIntruder(ServerLevel level) {
        if (grownInside() == 0 || level.getGameTime() < nextGore) {
            return false;
        }
        Vec3 door = doorway();
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(door.add(0.0, 0.5, 0.0), GORE_RANGE * 2.0, 2.0, GORE_RANGE * 2.0),
                other -> other.isAlive() && other.getType().is(Plains.WARTHOG_THREATS))) {
            nextGore = level.getGameTime() + GORE_INTERVAL;
            level.playSound(null, getBlockPos(), Plains.WARTHOG_SQUEAL.get(), SoundSource.NEUTRAL, 1.2F, 0.9F);
            if (one.hurt(level.damageSources().generic(), WarthogEntity.GORE_DAMAGE)) {
                one.knockback(1.2, getBlockPos().getX() + 0.5 - one.getX(), getBlockPos().getZ() + 0.5 - one.getZ());
                if (one instanceof SafariAnimal hunter) {
                    hunter.startle(door, RUN_TIME);
                }
                return true;
            }
        }
        return false;
    }
}
