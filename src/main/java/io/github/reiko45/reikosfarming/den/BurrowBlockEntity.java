package io.github.reiko45.reikosfarming.den;

import io.github.reiko45.reikosfarming.badger.Badgers;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * A burrow of {@link BurrowAnimal}s: a family lives in it, and any of its kind may bolt down it. They come up one at a time when
 * it's their time of day and there's nothing about to be afraid of. On a new morning a pair that slept in it may have young.
 */
public abstract class BurrowBlockEntity extends DenBlockEntity {
    /** How many can be down it at once, with visitors. */
    public static final int CROWD = 12;

    private long trustUntil;
    private long lastMorning = Long.MIN_VALUE;

    protected BurrowBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** The animal that lives here. */
    public abstract EntityType<? extends BurrowAnimal> kind();

    /** How many live here. */
    public abstract int room();

    /** The chance of a young one on a morning a pair slept here. */
    protected abstract double pupChance();

    /** Whether they'd be out and about just now. */
    public abstract boolean isTimeToBeOut(ServerLevel level);

    @Override
    public int roomFor(EntityType<?> type) {
        return type == kind() ? room() : 0;
    }

    @Override
    protected int roomInside() {
        return CROWD;
    }

    @Override
    protected boolean takesGuests(Animal animal) {
        return animal.getType() == kind();
    }

    @Override
    protected double doorHeight() {
        return BurrowBlock.TOP / 16.0;
    }

    /** They've been fed: they aren't afraid of people till {@code time}. */
    public void trustUntil(long time) {
        trustUntil = Math.max(trustUntil, time);
        setChanged();
    }

    public boolean isTrusting() {
        return level != null && level.getGameTime() < trustUntil;
    }

    static void serverTick(Level level, BlockPos pos, BlockEntity entity) {
        if (level instanceof ServerLevel server && entity instanceof BurrowBlockEntity burrow && (level.getGameTime() + pos.hashCode()) % 20 == 0) {
            burrow.tickDen(server);
        }
    }

    /** Once a second: a new morning, and one of them up if it's safe. */
    public void tickDen(ServerLevel level) {
        forgetTheLost(level);
        long day = Badgers.dayOf(level);
        if (level.isDay() && lastMorning != day) {
            if (lastMorning != Long.MIN_VALUE) {
                morning(level);
            }
            lastMorning = day;
            setChanged();
        }
        if (insideCount() > 0 && isTimeToBeOut(level) && doorIsClear(level) && !isDangerAbout(level)
                && releaseNext(level, doorway()) instanceof BurrowAnimal animal) {
            animal.cameUp();
        }
    }

    /** Whether there's something about that they'd not come up to. */
    private boolean isDangerAbout(ServerLevel level) {
        BurrowAnimal sample = kind().create(level);
        return sample != null && Dens.isScaryNear(level, doorway(), sample.threats())
                || !level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(doorway(), 2 * Dens.WATCH_RANGE, Dens.WATCH_RANGE, 2 * Dens.WATCH_RANGE),
                        entity -> entity instanceof Enemy && entity.isAlive() && (sample == null || !sample.isUnafraidOf(entity))).isEmpty();
    }

    /** A new day: perhaps a young one, if a pair slept here and there's room. Returns whether there is one. */
    public boolean morning(ServerLevel level) {
        if (grownInside() < 2 || !hasRoomFor(kind()) || level.getRandom().nextDouble() >= pupChance()) {
            return false;
        }
        BurrowAnimal pup = kind().create(level);
        if (pup == null) {
            return false;
        }
        List<CompoundTag> parents = grownSleepers();
        pup.setCoat(pup.coatNamed(parents.get(level.getRandom().nextInt(parents.size())).getString("Coat")));
        return addYoung(pup);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong("TrustUntil", trustUntil);
        if (lastMorning != Long.MIN_VALUE) {
            tag.putLong("LastMorning", lastMorning);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        trustUntil = tag.getLong("TrustUntil");
        lastMorning = tag.contains("LastMorning") ? tag.getLong("LastMorning") : Long.MIN_VALUE;
    }
}
