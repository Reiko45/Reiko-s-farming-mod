package io.github.reiko45.reikosfarming.prairiedog;

import io.github.reiko45.reikosfarming.badger.Badgers;
import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import io.github.reiko45.reikosfarming.den.Dens;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A prairie dog mound: {@value #ROOM} prairie dogs live in it, any of the town may dive down it, and since the town's holes join up
 * underground, they may come up from another.
 */
public class PrairieDogMoundBlockEntity extends DenBlockEntity {
    /** How many prairie dogs live in a mound. */
    public static final int ROOM = 4;
    /** How many can be down it at once, with the rest of the town. */
    public static final int CROWD = 12;
    /** How far from a mound the grass comes back. */
    public static final int GREEN_REACH = 5;

    private long trustUntil;
    /** Whether those inside went down in a fright: the first one up tells the town it's safe. */
    private boolean alarmed;
    private long lastMorning = Long.MIN_VALUE;

    public PrairieDogMoundBlockEntity(BlockPos pos, BlockState state) {
        super(PrairieDogs.MOUND_BLOCK_ENTITY.get(), pos, state);
    }

    @Override
    public int roomFor(EntityType<?> type) {
        return type == PrairieDogs.ENTITY.get() ? ROOM : 0;
    }

    @Override
    protected int roomInside() {
        return CROWD;
    }

    @Override
    protected boolean takesGuests(Animal animal) {
        return animal instanceof PrairieDogEntity;
    }

    @Override
    protected double doorHeight() {
        return PrairieDogMoundBlock.TOP / 16.0;
    }

    // --- Trust

    public void trustUntil(long time) {
        trustUntil = Math.max(trustUntil, time);
        setChanged();
    }

    /** Whether the prairie dogs here have been fed in the last day, and aren't afraid of people. */
    public boolean isTrusting() {
        return level != null && level.getGameTime() < trustUntil;
    }

    // --- Going down and coming up

    @Override
    protected void onEnter(Animal animal) {
        if (animal instanceof PrairieDogEntity dog && dog.isFrightened()) {
            alarmed = true;
        }
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, PrairieDogMoundBlockEntity mound) {
        if (level instanceof ServerLevel server && (level.getGameTime() + pos.hashCode()) % 20 == 0) {
            mound.tickDen(server);
        }
    }

    /** Lets out one at a time, by day, from any safe mound of the town. */
    public void tickDen(ServerLevel level) {
        forgetTheLost(level);
        if (!level.isDay()) {
            return;
        }
        long day = Badgers.dayOf(level);
        if (lastMorning != day) {
            if (lastMorning != Long.MIN_VALUE) {
                morning(level, level.getRandom());
            }
            lastMorning = day;
            setChanged();
        }
        if (insideCount() == 0) {
            return;
        }
        PrairieDogMoundBlockEntity exit = findExit(level, level.getRandom());
        if (exit == null) {
            return;
        }
        if (releaseNext(level, exit.doorway()) instanceof PrairieDogEntity dog) {
            dog.calm();
            if (alarmed) {
                alarmed = false;
                PrairieDogs.townAt(level, getBlockPos()).forEach(mound -> mound.alarmed = false);
                dog.jumpYip();
            }
        }
    }

    /** A mound of this town to come up from, with nothing scary about it: this one, likely as not. Or null. */
    @Nullable
    public PrairieDogMoundBlockEntity findExit(ServerLevel level, RandomSource random) {
        List<PrairieDogMoundBlockEntity> exits = new ArrayList<>(PrairieDogs.townAt(level, getBlockPos()));
        if (!exits.contains(this)) {
            exits.add(this);
        }
        exits.removeIf(mound -> !mound.doorIsClear(level) || Dens.isScaryNear(level, mound.doorway(), PrairieDogs.THREATS)
                || PrairieDogEntity.isMonsterNear(level, mound.doorway()));
        if (exits.isEmpty()) {
            return null;
        }
        return exits.contains(this) && random.nextBoolean() ? this : exits.get(random.nextInt(exits.size()));
    }

    /** A new day: perhaps a pup, if a pair slept here and there's room, and a patch of bare earth nearby greens over. */
    public void morning(ServerLevel level, RandomSource random) {
        if (residentCount() == 0) {
            return;
        }
        PrairieDogs.greenOver(level, getBlockPos(), GREEN_REACH, random);
        if (grownInside() < 2 || !hasRoomFor(PrairieDogs.ENTITY.get()) || random.nextDouble() >= PrairieDogs.pupChance()) {
            return;
        }
        PrairieDogEntity pup = PrairieDogs.ENTITY.get().create(level);
        if (pup != null) {
            List<CompoundTag> parents = grownSleepers();
            pup.setCoat(PrairieDogEntity.Coat.byName(parents.get(random.nextInt(parents.size())).getString("Coat")));
            addYoung(pup);
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong("TrustUntil", trustUntil);
        tag.putBoolean("Alarmed", alarmed);
        if (lastMorning != Long.MIN_VALUE) {
            tag.putLong("LastMorning", lastMorning);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        trustUntil = tag.getLong("TrustUntil");
        alarmed = tag.getBoolean("Alarmed");
        lastMorning = tag.contains("LastMorning") ? tag.getLong("LastMorning") : Long.MIN_VALUE;
    }
}
