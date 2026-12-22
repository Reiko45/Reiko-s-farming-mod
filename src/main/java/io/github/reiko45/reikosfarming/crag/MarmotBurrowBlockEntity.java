package io.github.reiko45.reikosfarming.crag;

import io.github.reiko45.reikosfarming.den.BurrowAnimal;
import io.github.reiko45.reikosfarming.den.BurrowBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;

/** A marmot burrow: a family of {@value #ROOM}. */
public class MarmotBurrowBlockEntity extends BurrowBlockEntity {
    public static final int ROOM = 5;

    public MarmotBurrowBlockEntity(BlockPos pos, BlockState state) {
        super(CragAnimals.MARMOT_BURROW_BLOCK_ENTITY.get(), pos, state);
    }

    @Override
    public EntityType<? extends BurrowAnimal> kind() {
        return CragAnimals.MARMOT.get();
    }

    @Override
    public int room() {
        return ROOM;
    }

    @Override
    protected double pupChance() {
        return CragAnimals.marmotPupChance();
    }

    @Override
    public boolean isTimeToBeOut(ServerLevel level) {
        return CragAnimals.isMarmotWeather(level);
    }
}
