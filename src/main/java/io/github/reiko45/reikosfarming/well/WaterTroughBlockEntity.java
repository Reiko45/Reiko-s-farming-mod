package io.github.reiko45.reikosfarming.well;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.irrigation.PipedWaterSource;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * The water in a Water Trough: up to {@value #CAPACITY} mB. Once a second it draws water through any Irrigation Pipe joined to
 * it from the Hand Pumps, Rain Collectors and Water Towers the pipes reach; every {@value #DRINK_INTERVAL} ticks the farm animals
 * near it that haven't had a drink today have one.
 */
public class WaterTroughBlockEntity extends BlockEntity {
    public static final int CAPACITY = 4000;
    /** The most it draws through pipes in a second, in mB. */
    public static final int PIPE_INFLOW = 250;
    private static final int INTERVAL = 20;
    /** Ticks between the animals' drinks. */
    public static final int DRINK_INTERVAL = 100;

    private final FluidTank tank = new FluidTank(CAPACITY, stack -> stack.is(Fluids.WATER)) {
        @Override
        protected void onContentsChanged() {
            setChanged();
            updateLevel();
        }
    };
    private int clock;
    /** How many animals drank since the day began, and which day that was. */
    private int watered;
    private long wateredDay = -1;

    public WaterTroughBlockEntity(BlockPos pos, BlockState state) {
        super(Wells.WATER_TROUGH_BLOCK_ENTITY.get(), pos, state);
    }

    public IFluidHandler getTank() {
        return tank;
    }

    public int getWater() {
        return tank.getFluidAmount();
    }

    public void setWater(int amount) {
        tank.setFluid(amount <= 0 ? FluidStack.EMPTY : new FluidStack(Fluids.WATER, Math.min(amount, CAPACITY)));
        setChanged();
        updateLevel();
    }

    /** How many animals have had a drink here today. */
    public int wateredToday() {
        return level != null && level.getDayTime() / AnimalCare.DAY == wateredDay ? watered : 0;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, WaterTroughBlockEntity trough) {
        if (++trough.clock % INTERVAL != 0) {
            return;
        }
        if (trough.getWater() < CAPACITY) {
            PipedWaterSource.drawThroughPipes(level, pos, Math.min(PIPE_INFLOW, CAPACITY - trough.getWater()), true, trough.tank);
        }
        if (trough.clock >= DRINK_INTERVAL) {
            trough.clock = 0;
            if (level instanceof ServerLevel serverLevel) {
                trough.waterAnimals(serverLevel, new AABB(pos).inflate(Config.TROUGH_RADIUS.get(), 2.0, Config.TROUGH_RADIUS.get()));
            }
        }
    }

    /**
     * The farm animals in {@code area} that haven't had a drink today have one, {@code waterTroughDrink} mB each, while the water
     * lasts. Returns how many drank.
     */
    public int waterAnimals(ServerLevel level, AABB area) {
        int drink = Config.WATER_TROUGH_DRINK.get();
        if (!AnimalCare.enabled() || getWater() < drink) {
            return 0;
        }
        List<Animal> thirsty = level.getEntitiesOfClass(Animal.class, area, animal -> animal.isAlive() && AnimalCare.wantsADrink(animal));
        int drank = 0;
        for (Animal animal : thirsty) {
            if (getWater() < drink) {
                break;
            }
            tank.drain(drink, IFluidHandler.FluidAction.EXECUTE);
            AnimalCare.drink(animal);
            drank++;
        }
        if (drank > 0) {
            long day = level.getDayTime() / AnimalCare.DAY;
            if (day != wateredDay) {
                wateredDay = day;
                watered = 0;
            }
            watered += drank;
            setChanged();
            level.playSound(null, worldPosition, SoundEvents.GENERIC_DRINK, SoundSource.NEUTRAL, 0.5F, 0.9F);
            level.sendParticles(ParticleTypes.SPLASH, worldPosition.getX() + 0.5, worldPosition.getY() + 0.6, worldPosition.getZ() + 0.5,
                    4 * drank, 0.35, 0.05, 0.35, 0.0);
        }
        return drank;
    }

    /** Shows how full it is (0 to 4 quarters, rounded up so a little water still shows) in its block state. */
    private void updateLevel() {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(WaterTroughBlock.LEVEL)) {
            return;
        }
        int shown = levelFor(tank.getFluidAmount());
        if (state.getValue(WaterTroughBlock.LEVEL) != shown) {
            level.setBlock(worldPosition, state.setValue(WaterTroughBlock.LEVEL, shown), Block.UPDATE_CLIENTS);
        }
    }

    public static int levelFor(int amount) {
        return amount <= 0 ? 0 : Math.min(WaterTroughBlock.MAX_LEVEL, (amount * WaterTroughBlock.MAX_LEVEL + CAPACITY - 1) / CAPACITY);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Tank", tank.writeToNBT(registries, new CompoundTag()));
        tag.putInt("Watered", watered);
        tag.putLong("WateredDay", wateredDay);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tank.readFromNBT(registries, tag.getCompound("Tank"));
        watered = tag.getInt("Watered");
        wateredDay = tag.contains("WateredDay") ? tag.getLong("WateredDay") : -1;
    }
}
