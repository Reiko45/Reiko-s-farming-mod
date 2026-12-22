package io.github.reiko45.reikosfarming.reptile;

import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import io.github.reiko45.reikosfarming.den.Dens;
import io.github.reiko45.reikosfarming.pondturtle.PondTurtles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** A Rock Pile: lizards and garden snakes live in the gaps, and it counts what good they've done. */
public class RockPileBlockEntity extends DenBlockEntity {
    /** How many lizards and how many snakes live in one. */
    public static final int LIZARDS = 4;
    public static final int SNAKES = 2;

    private int bugsEaten;
    private int miceCaught;

    public RockPileBlockEntity(BlockPos pos, BlockState state) {
        super(Reptiles.ROCK_PILE_BLOCK_ENTITY.get(), pos, state);
    }

    @Override
    public int roomFor(EntityType<?> type) {
        return type == Reptiles.LIZARD.get() ? LIZARDS : type == Reptiles.GARDEN_SNAKE.get() ? SNAKES : 0;
    }

    @Override
    protected double doorHeight() {
        return RockPileBlock.TOP / 16.0;
    }

    public int bugsEaten() {
        return bugsEaten;
    }

    public int miceCaught() {
        return miceCaught;
    }

    void recordBugs() {
        bugsEaten++;
        setChanged();
    }

    void recordMouse() {
        miceCaught++;
        setChanged();
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, RockPileBlockEntity pile) {
        if (level instanceof ServerLevel server && (level.getGameTime() + pos.hashCode()) % 20 == 0) {
            pile.tickDen(server);
        }
    }

    /** Lets them out one at a time, on a fine day, with nothing scary about. */
    public void tickDen(ServerLevel level) {
        forgetTheLost(level);
        if (insideCount() > 0 && PondTurtles.fineDay(level) && doorIsClear(level) && !Dens.isScaryNear(level, doorway(), Reptiles.THREATS)) {
            releaseNext(level, doorway());
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("BugsEaten", bugsEaten);
        tag.putInt("MiceCaught", miceCaught);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        bugsEaten = tag.getInt("BugsEaten");
        miceCaught = tag.getInt("MiceCaught");
    }
}
