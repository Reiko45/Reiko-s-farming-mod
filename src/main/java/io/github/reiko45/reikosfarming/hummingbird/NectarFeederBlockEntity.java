package io.github.reiko45.reikosfarming.hummingbird;

import io.github.reiko45.reikosfarming.wildbird.FeederBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A Nectar Feeder's bottle: how many sips of nectar are left, the hummingbirds that come to it, and the blossoms they've set. */
public class NectarFeederBlockEntity extends FeederBlockEntity {
    /** How many bottles of Nectar it holds, and how many sips are in each. */
    public static final int BOTTLES = 4;
    public static final int SIPS_PER_BOTTLE = 16;
    /** How many hummingbirds come to one feeder. */
    public static final int MAX_VISITORS = 4;

    private int blossoms;

    public NectarFeederBlockEntity(BlockPos pos, BlockState state) {
        super(Hummingbirds.NECTAR_FEEDER_BLOCK_ENTITY.get(), pos, state);
    }

    @Override
    public int capacity() {
        return BOTTLES * SIPS_PER_BOTTLE;
    }

    @Override
    public int maxVisitors() {
        return MAX_VISITORS;
    }

    @Override
    protected BlockState shown(BlockState state) {
        return state.setValue(NectarFeederBlock.NECTAR, level(BOTTLES));
    }

    /** Where a bird coming from {@code from} drinks: the flower-shaped port on the side of the dish nearest to it. */
    public Vec3 port(Vec3 from) {
        BlockPos pos = getBlockPos();
        Vec3 centre = new Vec3(pos.getX() + 0.5, pos.getY() + NectarFeederBlock.portHeight(getBlockState()), pos.getZ() + 0.5);
        double dx = from.x - centre.x;
        double dz = from.z - centre.z;
        return Math.abs(dx) > Math.abs(dz) ? centre.add(Math.signum(dx) * 0.32, 0.0, 0.0)
                : centre.add(0.0, 0.0, dz < 0.0 ? -0.32 : 0.32);
    }

    /** One of its hummingbirds set a blossom on a crop. */
    public void recordBlossom() {
        blossoms++;
        setChanged();
    }

    /** How many blossoms its hummingbirds have set, all told. */
    public int blossoms() {
        return blossoms;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Blossoms", blossoms);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        blossoms = tag.getInt("Blossoms");
    }
}
