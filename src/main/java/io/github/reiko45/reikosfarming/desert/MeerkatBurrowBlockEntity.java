package io.github.reiko45.reikosfarming.desert;

import io.github.reiko45.reikosfarming.den.BurrowAnimal;
import io.github.reiko45.reikosfarming.den.BurrowBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;

/** A meerkat burrow: a family of {@value #ROOM}. */
public class MeerkatBurrowBlockEntity extends BurrowBlockEntity {
    public static final int ROOM = 6;

    public MeerkatBurrowBlockEntity(BlockPos pos, BlockState state) {
        super(DesertAnimals.MEERKAT_BURROW_BLOCK_ENTITY.get(), pos, state);
    }

    @Override
    public EntityType<? extends BurrowAnimal> kind() {
        return DesertAnimals.MEERKAT.get();
    }

    @Override
    public int room() {
        return ROOM;
    }

    @Override
    protected double pupChance() {
        return DesertAnimals.meerkatPupChance();
    }

    @Override
    public boolean isTimeToBeOut(ServerLevel level) {
        return level.isDay();
    }
}
