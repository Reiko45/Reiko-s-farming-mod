package io.github.reiko45.reikosfarming.mole;

import io.github.reiko45.reikosfarming.mini.MiniAnimals;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A Mole Trap's insides: the mole it has caught, saved (out of the world), or none while it's set. */
public class MoleTrapBlockEntity extends BlockEntity {
    /** The mole it holds, saved; null while it's set. */
    @Nullable
    private CompoundTag mole;

    public MoleTrapBlockEntity(BlockPos pos, BlockState state) {
        super(Moles.MOLE_TRAP_BLOCK_ENTITY.get(), pos, state);
    }

    /** Whether it has caught a mole. */
    public boolean hasMole() {
        return mole != null;
    }

    /** The mole it holds, saved, or null. */
    @Nullable
    public CompoundTag mole() {
        return mole == null ? null : mole.copy();
    }

    /** {@code caught} tunnels into it: the doors drop shut, and the mole is held, alive, out of the world. */
    public boolean trap(MoleEntity caught) {
        if (mole != null || level == null) {
            return false;
        }
        CompoundTag saved = new CompoundTag();
        if (!caught.save(saved)) {
            return false;
        }
        caught.discard();
        mole = saved;
        level.playSound(null, getBlockPos(), Moles.TRAP_SHUT.get(), SoundSource.BLOCKS, 0.8F, 1.0F);
        shown();
        return true;
    }

    /** A Mole Trap item holding the mole it caught (taking it out of this one), or an empty one if it caught none. */
    public ItemStack takeAsItem() {
        ItemStack stack = new ItemStack(Moles.MOLE_TRAP_ITEM.get());
        if (mole != null) {
            stack.set(MiniAnimals.CARRIED_ANIMAL.get(), CustomData.of(mole));
            mole = null;
            setChanged();
        }
        return stack;
    }

    /** Lets the mole it holds out on the ground beside it (a trap broken open, say). Returns it, or null if it held none. */
    @Nullable
    public MoleEntity letOut(ServerLevel level) {
        if (mole == null) {
            return null;
        }
        CompoundTag saved = mole;
        mole = null;
        setChanged();
        if (saved.hasUUID("UUID") && level.getEntity(saved.getUUID("UUID")) != null) {
            saved = saved.copy();
            saved.remove("UUID");
        }
        Entity entity = EntityType.loadEntityRecursive(saved, level, loaded -> loaded);
        if (!(entity instanceof MoleEntity caught)) {
            if (entity != null) {
                entity.discard();
            }
            return null;
        }
        Vec3 at = Vec3.atBottomCenterOf(getBlockPos());
        caught.moveTo(at.x, at.y, at.z, caught.getYRot(), 0.0F);
        caught.settleAt(getBlockPos().below());
        level.addFreshEntity(caught);
        return caught;
    }

    /** Shows whether it has caught a mole. Not while the trap is being broken. */
    private void shown() {
        setChanged();
        if (level == null || level.isClientSide() || isRemoved()) {
            return;
        }
        BlockState state = level.getBlockState(getBlockPos());
        if (state.is(Moles.MOLE_TRAP.get()) && state.getValue(MoleTrapBlock.CAUGHT) != hasMole()) {
            level.setBlock(getBlockPos(), state.setValue(MoleTrapBlock.CAUGHT, hasMole()), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (mole != null) {
            tag.put("Mole", mole);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        mole = tag.contains("Mole") ? tag.getCompound("Mole") : null;
    }
}
