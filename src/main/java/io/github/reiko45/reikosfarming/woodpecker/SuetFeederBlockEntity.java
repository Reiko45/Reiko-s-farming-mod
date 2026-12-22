package io.github.reiko45.reikosfarming.woodpecker;

import io.github.reiko45.reikosfarming.wildbird.FeederBlockEntity;
import io.github.reiko45.reikosfarming.woodpecker.Woodpeckers.Trunk;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/** A Suet Feeder's cage: how much suet is left in it, the woodpeckers that come to it, and how many crops' bugs they've eaten. */
public class SuetFeederBlockEntity extends FeederBlockEntity {
    /** How many Suet Cakes it holds, and how many meals are in each. */
    public static final int CAKES = 4;
    public static final int MEALS_PER_CAKE = 8;
    /** How many woodpeckers come to one feeder. */
    public static final int MAX_VISITORS = 3;

    private final IItemHandler itemHandler = new CakeHandler();
    private int pestsEaten;

    public SuetFeederBlockEntity(BlockPos pos, BlockState state) {
        super(Woodpeckers.SUET_FEEDER_BLOCK_ENTITY.get(), pos, state);
    }

    @Override
    public int capacity() {
        return CAKES * MEALS_PER_CAKE;
    }

    @Override
    public int maxVisitors() {
        return MAX_VISITORS;
    }

    @Override
    protected BlockState shown(BlockState state) {
        return state.setValue(SuetFeederBlock.SUET, level(CAKES));
    }

    /** For hoppers and pipes: Suet Cakes go in. Nothing comes out. */
    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    /** Puts as many of {@code cakes} in as there's room for. Returns how many went in. */
    public int addCakes(int cakes) {
        int added = Math.min(cakes, (capacity() - servings()) / MEALS_PER_CAKE);
        if (added > 0) {
            add(added * MEALS_PER_CAKE);
        }
        return added;
    }

    /** Where a woodpecker takes hold: the front of the cage. */
    public Trunk hold() {
        Direction facing = getBlockState().getValue(SuetFeederBlock.FACING);
        return new Trunk(getBlockPos(), facing, SuetFeederBlock.DEPTH / 16.0 - 1.0);
    }

    /** One of its woodpeckers picked the bugs off a crop. */
    public void recordPests() {
        pestsEaten++;
        setChanged();
    }

    public int pestsEaten() {
        return pestsEaten;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("PestsEaten", pestsEaten);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        pestsEaten = tag.getInt("PestsEaten");
    }

    /** Suet Cakes go into slot 0; nothing comes out. */
    private final class CakeHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!isItemValid(slot, stack)) {
                return stack;
            }
            int added = simulate ? Math.min(stack.getCount(), (capacity() - servings()) / MEALS_PER_CAKE) : addCakes(stack.getCount());
            return added <= 0 ? stack : stack.copyWithCount(stack.getCount() - added);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return CAKES;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && stack.is(Woodpeckers.SUET_CAKE.get());
        }
    }
}
