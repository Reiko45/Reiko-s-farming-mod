package io.github.reiko45.reikosfarming.compost;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.soil.Soils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * What's in a Compost Tea Brewer: a tank of water, a tank of tea, and the Fertilizer (or
 * Vermicompost, in {@code reikosfarming:compost_tea_ingredients}) waiting to steep.
 *
 * <p>Once a second it tops its water up from any tank or Irrigation Pipe beside or under it (up
 * to {@value #PULL_PER_SECOND} mB), and steeps: with Fertilizer, a bucket of water and room for a
 * bucket of tea, it counts up to {@code compostTeaBrewTime}, then turns one Fertilizer and a
 * bucket of water into a bucket of tea.
 *
 * <p>To pipes, buckets and other mods it's one tank that takes water (or tea) in and gives tea out.
 * Water never comes back out, so a brewer on a run of pipes only drinks from it.
 */
public class CompostTeaBrewerBlockEntity extends BlockEntity {
    /** How much each tank holds, in mB: four buckets. */
    public static final int CAPACITY = 4000;
    /** Most Fertilizer it holds. */
    public static final int MAX_FERTILIZER = 16;
    /** Ticks between steps. */
    public static final int INTERVAL = 20;
    /** Most water it draws from its neighbours each second, in mB. */
    public static final int PULL_PER_SECOND = 250;

    private final FluidTank water = new FluidTank(CAPACITY, stack -> stack.is(Fluids.WATER)) {
        @Override
        protected void onContentsChanged() {
            changed();
        }
    };
    private final FluidTank tea = new FluidTank(CAPACITY, CompostTea::isTea) {
        @Override
        protected void onContentsChanged() {
            changed();
        }
    };
    private final ItemStackHandler fertilizer = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isIngredient(stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return MAX_FERTILIZER;
        }

        @Override
        protected void onContentsChanged(int slot) {
            changed();
        }
    };
    private final IFluidHandler fluidHandler = new BrewerFluidHandler();
    private final IItemHandler itemHandler = new InsertOnlyHandler();
    /** Ticks the current Fertilizer has steeped. */
    private int progress;
    private int clock;

    public CompostTeaBrewerBlockEntity(BlockPos pos, BlockState state) {
        super(CompostTea.BREWER_BLOCK_ENTITY.get(), pos, state);
    }

    public IFluidHandler getFluidHandler() {
        return fluidHandler;
    }

    /** Takes Fertilizer in (hoppers), and never gives anything out. */
    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    public int getWater() {
        return water.getFluidAmount();
    }

    public int getTea() {
        return tea.getFluidAmount();
    }

    public int getFertilizer() {
        return fertilizer.getStackInSlot(0).getCount();
    }

    /** What's waiting to steep: Fertilizer or Vermicompost. Don't change the stack. */
    public ItemStack getIngredient() {
        return fertilizer.getStackInSlot(0);
    }

    /** Whether the brewer steeps {@code stack} into tea: Fertilizer and Vermicompost, a bucket each. */
    public static boolean isIngredient(ItemStack stack) {
        return stack.is(Soils.COMPOST_TEA_INGREDIENTS);
    }

    /** Ticks the current Fertilizer has steeped, 0 when it isn't brewing. */
    public int getProgress() {
        return progress;
    }

    public void setWater(int amount) {
        water.setFluid(amount <= 0 ? FluidStack.EMPTY : new FluidStack(Fluids.WATER, Math.min(amount, CAPACITY)));
        changed();
    }

    public void setTea(int amount) {
        tea.setFluid(amount <= 0 ? FluidStack.EMPTY : CompostTea.stack(Math.min(amount, CAPACITY)));
        changed();
    }

    /**
     * Adds Fertilizer from {@code stack}, as much as fits. Doesn't change {@code stack}: returns how
     * many were taken.
     */
    public int addFertilizer(ItemStack stack) {
        ItemStack left = fertilizer.insertItem(0, stack.copy(), false);
        return stack.getCount() - left.getCount();
    }

    /** Takes all the Fertilizer out (when the brewer is broken). */
    public ItemStack takeFertilizer() {
        return fertilizer.extractItem(0, MAX_FERTILIZER, false);
    }

    /** Whether it has what it needs to brew: Fertilizer, a bucket of water and room for a bucket of tea. */
    public boolean canBrew() {
        return getFertilizer() > 0
                && water.getFluidAmount() >= CompostTea.TEA_PER_FERTILIZER
                && tea.getSpace() >= CompostTea.TEA_PER_FERTILIZER;
    }

    /** Called every tick on the server. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, CompostTeaBrewerBlockEntity brewer) {
        if (++brewer.clock >= INTERVAL) {
            brewer.clock = 0;
            brewer.step();
        }
    }

    /** One second of work: draw water, then steep. */
    public void step() {
        drawWater();
        if (!canBrew()) {
            if (progress != 0) {
                progress = 0;
                changed();
            }
            return;
        }
        progress += INTERVAL;
        if (progress >= Config.COMPOST_TEA_BREW_TIME.get()) {
            progress = 0;
            water.drain(CompostTea.TEA_PER_FERTILIZER, IFluidHandler.FluidAction.EXECUTE);
            tea.fill(CompostTea.stack(CompostTea.TEA_PER_FERTILIZER), IFluidHandler.FluidAction.EXECUTE);
            fertilizer.extractItem(0, 1, false);
        }
        changed();
    }

    /** Tops the water up from tanks and pipes beside and under the brewer. */
    private void drawWater() {
        if (level == null) {
            return;
        }
        for (Direction side : Direction.values()) {
            int room = Math.min(PULL_PER_SECOND, water.getSpace());
            if (room <= 0) {
                return;
            }
            BlockPos next = worldPosition.relative(side);
            if (!level.isLoaded(next)) {
                continue;
            }
            IFluidHandler source = level.getCapability(Capabilities.FluidHandler.BLOCK, next, side.getOpposite());
            if (source == null || source == fluidHandler) {
                continue;
            }
            FluidStack drawn = source.drain(new FluidStack(Fluids.WATER, room), IFluidHandler.FluidAction.EXECUTE);
            if (!drawn.isEmpty()) {
                water.fill(drawn, IFluidHandler.FluidAction.EXECUTE);
                return; // one source a second is plenty
            }
        }
    }

    private void changed() {
        setChanged();
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(CompostTeaBrewerBlock.LEVEL)) {
            return;
        }
        BlockState next = state
                .setValue(CompostTeaBrewerBlock.LEVEL, levelFor(Math.max(getWater(), getTea())))
                .setValue(CompostTeaBrewerBlock.TEA, getTea() > 0 && getTea() >= getWater())
                .setValue(CompostTeaBrewerBlock.BREWING, canBrew());
        if (next != state) {
            level.setBlock(worldPosition, next, Block.UPDATE_CLIENTS);
        }
    }

    /** 0 when empty, otherwise 1 to 4 quarters, rounded up so a little still shows. */
    public static int levelFor(int amount) {
        int max = CompostTeaBrewerBlock.MAX_LEVEL;
        return amount <= 0 ? 0 : Math.min(max, (amount * max + CAPACITY - 1) / CAPACITY);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Water", water.writeToNBT(registries, new CompoundTag()));
        tag.put("Tea", tea.writeToNBT(registries, new CompoundTag()));
        tag.put("Fertilizer", fertilizer.serializeNBT(registries));
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        water.readFromNBT(registries, tag.getCompound("Water"));
        tea.readFromNBT(registries, tag.getCompound("Tea"));
        fertilizer.deserializeNBT(registries, tag.getCompound("Fertilizer"));
        progress = tag.getInt("Progress");
    }

    /**
     * The brewer as one tank: tank 0 is the water, tank 1 the tea. Water and tea can be poured in;
     * only tea comes out.
     */
    private final class BrewerFluidHandler implements IFluidHandler {
        @Override
        public int getTanks() {
            return 2;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return tank == 0 ? water.getFluid() : tank == 1 ? tea.getFluid() : FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {
            return tank == 0 || tank == 1 ? CAPACITY : 0;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return tank == 0 ? stack.is(Fluids.WATER) : tank == 1 && CompostTea.isTea(stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.is(Fluids.WATER)) {
                return water.fill(resource, action);
            }
            return CompostTea.isTea(resource) ? tea.fill(resource, action) : 0;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return CompostTea.isTea(resource) ? tea.drain(resource, action) : FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return tea.drain(maxDrain, action);
        }
    }

    /** Hoppers and pipes can put Fertilizer in, and take nothing out. */
    private final class InsertOnlyHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return fertilizer.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return fertilizer.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return MAX_FERTILIZER;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return fertilizer.isItemValid(slot, stack);
        }
    }
}
