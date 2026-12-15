package io.github.reiko45.reikosfarming.pottery;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.capability.IFluidHandlerItem;

/**
 * A Clay Jug as other mods' tanks and pipes see it: a bucket's worth of water, all or nothing, like a bucket. Filling an empty jug
 * turns it into a Water Jug, and emptying a Water Jug turns it back. Only one jug at a time.
 */
public class JugFluidHandler implements IFluidHandlerItem {
    private ItemStack container;

    public JugFluidHandler(ItemStack container) {
        this.container = container;
    }

    @Override
    public ItemStack getContainer() {
        return container;
    }

    private boolean isFull() {
        return container.is(Pottery.WATER_JUG.get());
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return isFull() ? new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME) : FluidStack.EMPTY;
    }

    @Override
    public int getTankCapacity(int tank) {
        return FluidType.BUCKET_VOLUME;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return stack.is(Fluids.WATER);
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (container.getCount() != 1 || isFull() || !container.is(Pottery.CLAY_JUG.get()) || !resource.is(Fluids.WATER)
                || resource.getAmount() < FluidType.BUCKET_VOLUME) {
            return 0;
        }
        if (action.execute()) {
            container = new ItemStack(Pottery.WATER_JUG.get());
        }
        return FluidType.BUCKET_VOLUME;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        return resource.is(Fluids.WATER) ? drain(resource.getAmount(), action) : FluidStack.EMPTY;
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        if (container.getCount() != 1 || !isFull() || maxDrain < FluidType.BUCKET_VOLUME) {
            return FluidStack.EMPTY;
        }
        if (action.execute()) {
            container = new ItemStack(Pottery.CLAY_JUG.get());
        }
        return new FluidStack(Fluids.WATER, FluidType.BUCKET_VOLUME);
    }
}
