package io.github.reiko45.reikosfarming.platypus;

import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import io.github.reiko45.reikosfarming.den.Dens;
import io.github.reiko45.reikosfarming.shore.Shores;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A Platypus Burrow: a pair and their young live in it, asleep through the middle of the day. A mated female lays her eggs in here,
 * and they hatch after {@code platypusEggTime}.
 */
public class PlatypusBurrowBlockEntity extends DenBlockEntity {
    public static final int ROOM = 4;
    public static final int MAX_EGGS = 2;

    private int eggs;
    private int eggCoat;
    private long hatchAt;

    public PlatypusBurrowBlockEntity(BlockPos pos, BlockState state) {
        super(Platypuses.BURROW_BLOCK_ENTITY.get(), pos, state);
    }

    @Override
    public int roomFor(EntityType<?> type) {
        return type == Platypuses.ENTITY.get() ? ROOM : 0;
    }

    @Override
    protected double doorHeight() {
        return 0.0;
    }

    private Direction facing() {
        return getBlockState().hasProperty(PlatypusBurrowBlock.FACING) ? getBlockState().getValue(PlatypusBurrowBlock.FACING) : Direction.NORTH;
    }

    /** Just outside the hole. */
    @Override
    public Vec3 doorway() {
        Direction facing = facing();
        return Vec3.atBottomCenterOf(getBlockPos()).add(facing.getStepX() * 0.85, 0.0, facing.getStepZ() * 0.85);
    }

    @Override
    public BlockPos approach() {
        return getBlockPos().relative(facing());
    }

    // --- Eggs

    public int eggs() {
        return eggs;
    }

    /** Lays {@code count} eggs in here, to hatch into young with the coat {@code coat}. Returns whether there was room. */
    public boolean lay(int count, int coat) {
        if (eggs > 0 || level == null) {
            return false;
        }
        eggs = Math.min(count, MAX_EGGS);
        eggCoat = coat;
        hatchAt = level.getGameTime() + Platypuses.eggTime();
        level.playSound(null, getBlockPos(), SoundEvents.TURTLE_LAY_EGG, SoundSource.BLOCKS, 0.5F, 1.3F);
        setChanged();
        return true;
    }

    /** Hatches the eggs. As many of the young as there's room for live here. */
    public void hatch(ServerLevel level) {
        int young = eggs;
        eggs = 0;
        for (int i = 0; i < young; i++) {
            PlatypusEntity puggle = Platypuses.ENTITY.get().create(level);
            if (puggle != null) {
                puggle.setCoat(eggCoat);
                puggle.setMale(level.getRandom().nextBoolean());
                puggle.setPersistenceRequired();
                addYoung(puggle);
            }
        }
        level.playSound(null, getBlockPos(), SoundEvents.TURTLE_EGG_HATCH, SoundSource.BLOCKS, 0.5F, 1.3F);
        setChanged();
    }

    /** One that's carrying eggs lays them as it goes in. */
    @Override
    protected void onEnter(Animal animal) {
        if (animal instanceof PlatypusEntity platypus && platypus.eggsToLay() > 0 && lay(platypus.eggsToLay(), platypus.eggCoat())) {
            platypus.setEggsToLay(0, 0);
        }
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, PlatypusBurrowBlockEntity burrow) {
        if (level instanceof ServerLevel server && (level.getGameTime() + pos.hashCode()) % 20 == 0) {
            burrow.tickDen(server);
        }
    }

    /** Hatches its eggs in their time, and lets one out at a time when it's time to be about and it's safe. */
    public void tickDen(ServerLevel level) {
        forgetTheLost(level);
        if (eggs > 0 && level.getGameTime() >= hatchAt) {
            hatch(level);
        }
        if (insideCount() == 0 || !Platypuses.isOutTime(level) || !doorIsClear(level) || Dens.isScaryNear(level, doorway(), Shores.THREATS)) {
            return;
        }
        if (releaseNext(level, doorway()) instanceof PlatypusEntity platypus) {
            float yaw = facing().toYRot();
            platypus.setYRot(yaw);
            platypus.setYBodyRot(yaw);
            platypus.setYHeadRot(yaw);
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Eggs", eggs);
        tag.putInt("EggCoat", eggCoat);
        tag.putLong("HatchAt", hatchAt);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        eggs = tag.getInt("Eggs");
        eggCoat = tag.getInt("EggCoat");
        hatchAt = tag.getLong("HatchAt");
    }
}
