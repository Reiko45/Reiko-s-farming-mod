package io.github.reiko45.reikosfarming.bigreptile;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** A clutch of eggs: the coats of the young in them, and how long they've been kept warm. See {@link ReptileEggsBlock}. */
public class ReptileEggsBlockEntity extends BlockEntity {
    private static final int TICK = 20;

    private List<Integer> coats = List.of();
    /** How long they've been warm, in ticks. */
    private int warmed;

    public ReptileEggsBlockEntity(BlockPos pos, BlockState state) {
        super(BigReptiles.EGGS_BLOCK_ENTITY.get(), pos, state);
    }

    public void setClutch(List<Integer> coats) {
        this.coats = List.copyOf(coats);
        setChanged();
    }

    /** The coats of the young in it, one for each egg. A clutch from nowhere has two, of whatever kind. */
    public List<Integer> clutch() {
        return coats;
    }

    public int count() {
        return coats.isEmpty() ? 2 : coats.size();
    }

    /** How far along they are, 0 to 100. */
    public int percent() {
        return Math.min(100, warmed * 100 / Math.max(1, BigReptiles.eggTime()));
    }

    public void setWarmed(int ticks) {
        warmed = ticks;
        setChanged();
    }

    /** Whether they're being kept warm: by the sun, a Heat Lamp, or a python coiled round them. */
    public boolean isWarm(ServerLevel level) {
        return BigReptiles.isWarmAt(level, getBlockPos())
                || !level.getEntitiesOfClass(PythonEntity.class, new AABB(getBlockPos()).inflate(0.6), PythonEntity::isBrooding).isEmpty();
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, ReptileEggsBlockEntity eggs) {
        if (level instanceof ServerLevel server && (level.getGameTime() + pos.hashCode()) % TICK == 0 && eggs.isWarm(server)) {
            eggs.setWarmed(eggs.warmed + TICK);
            if (eggs.warmed >= BigReptiles.eggTime()) {
                eggs.hatch(server);
            }
        }
    }

    /** They hatch: the young are out, and the shells gone. Returns the young. */
    public List<BigReptileEntity> hatch(ServerLevel level) {
        List<BigReptileEntity> young = new ArrayList<>();
        if (!(getBlockState().getBlock() instanceof ReptileEggsBlock eggs)) {
            return young;
        }
        BlockPos pos = getBlockPos();
        int count = count();
        for (int i = 0; i < count; i++) {
            BigReptileEntity baby = eggs.layer().create(level);
            if (baby == null) {
                continue;
            }
            baby.setCoat(i < coats.size() ? coats.get(i) : baby.wildCoat(level, level.getRandom()));
            baby.setAge(AgeableMob.BABY_START_AGE);
            baby.setPersistenceRequired();
            double angle = i * Math.TAU / count;
            baby.moveTo(pos.getX() + 0.5 + Math.cos(angle) * 0.25, pos.getY() + 0.05, pos.getZ() + 0.5 + Math.sin(angle) * 0.25,
                    level.getRandom().nextFloat() * 360.0F, 0.0F);
            level.addFreshEntity(baby);
            young.add(baby);
        }
        level.playSound(null, pos, SoundEvents.TURTLE_EGG_HATCH, SoundSource.BLOCKS, 0.8F, 0.9F);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 6, 0.3, 0.2, 0.3, 0.0);
        level.removeBlock(pos, false);
        return young;
    }

    // --- Saving, and moving house

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        coats = input.getOrDefault(BigReptiles.CLUTCH, List.of());
        warmed = input.getOrDefault(BigReptiles.CLUTCH_WARMED, 0);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (!coats.isEmpty()) {
            components.set(BigReptiles.CLUTCH, coats);
        }
        if (warmed > 0) {
            components.set(BigReptiles.CLUTCH_WARMED, warmed);
        }
    }

    @SuppressWarnings("deprecation") // As vanilla's own block entities do it.
    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        tag.remove("Clutch");
        tag.remove("Warmed");
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putIntArray("Clutch", coats);
        tag.putInt("Warmed", warmed);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        coats = java.util.Arrays.stream(tag.getIntArray("Clutch")).boxed().toList();
        warmed = tag.getInt("Warmed");
    }
}
