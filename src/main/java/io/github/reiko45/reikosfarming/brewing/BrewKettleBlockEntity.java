package io.github.reiko45.reikosfarming.brewing;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.woodlot.HotFires;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * What's in a Brew Kettle: up to a bucket of water, Malt and Hops waiting to go in, the Spent Grain it left, and, once
 * a batch has boiled, a bucket of wort. Over a fire, a bucket of water, {@value #MALT_PER_BATCH} Malt and
 * {@value #HOPS_PER_BATCH} Hops boil into a bucket of wort in {@code brewKettleTime} ticks. The malt picks the wort
 * ({@link Wort#ofMalt}): plain Malt boils pale wort, Wheat Malt wheat wort, Roasted Malt dark wort and Black Malt black wort.
 * The wort waits in the kettle until it's scooped out with a bucket, or runs into an Ale Cask standing beside the kettle.
 */
public class BrewKettleBlockEntity extends BlockEntity {
    public static final int MALT = 0;
    public static final int HOPS = 1;
    public static final int SPENT = 2;
    public static final int MALT_PER_BATCH = 4;
    public static final int HOPS_PER_BATCH = 1;
    /** A bucket of water: what the kettle holds, and what a batch takes. */
    public static final int WATER_PER_BATCH = 1000;
    /** What a water bottle pours in. */
    public static final int BOTTLE = 250;
    /** Most Malt or Hops it keeps waiting. */
    public static final int MAX_INPUT = 16;
    private static final int INTERVAL = 20;
    /** Water drawn from a pipe or tank beside it, a second. */
    private static final int PULL_PER_SECOND = 250;

    private final ItemStackHandler items = new ItemStackHandler(3) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case MALT -> isMalt(stack);
                case HOPS -> isHops(stack);
                default -> stack.is(Brewing.SPENT_GRAIN.get());
            };
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == SPENT ? 64 : MAX_INPUT;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final IItemHandler automation = new AutomationHandler();
    private final IFluidHandler fluidHandler = new WaterHandler();
    private int water;
    /** Whether a bucket of wort is waiting in the kettle. */
    private boolean wort;
    /** What kind of wort is waiting, or boiled last. */
    private Wort wortKind = Wort.PALE;
    /** How long the batch has boiled, in ticks. */
    private int progress;
    private int clock;

    public BrewKettleBlockEntity(BlockPos pos, BlockState state) {
        super(Brewing.BREW_KETTLE_BLOCK_ENTITY.get(), pos, state);
    }

    public IItemHandler getItemHandler() {
        return automation;
    }

    public IFluidHandler getFluidHandler() {
        return fluidHandler;
    }

    public int getWater() {
        return water;
    }

    public boolean hasWort() {
        return wort;
    }

    /** The kind of wort waiting in the kettle (or boiled last). */
    public Wort getWortKind() {
        return wortKind;
    }

    public ItemStack getMalt() {
        return items.getStackInSlot(MALT);
    }

    public ItemStack getHops() {
        return items.getStackInSlot(HOPS);
    }

    public ItemStack getSpentGrain() {
        return items.getStackInSlot(SPENT);
    }

    public static boolean isMalt(ItemStack stack) {
        return stack.is(Brewing.BREWING_MALTS);
    }

    public static boolean isHops(ItemStack stack) {
        return stack.is(Brewing.BREWING_HOPS);
    }

    public static int boilTime() {
        return Math.max(1, Config.BREW_KETTLE_TIME.get());
    }

    // --- Filling and emptying

    /** Pours in {@code amount} of water, if it all fits and there's no wort in the way: true if it did. */
    public boolean addWater(int amount) {
        if (wort || water + amount > WATER_PER_BATCH) {
            return false;
        }
        water += amount;
        changed(false);
        return true;
    }

    /**
     * Puts as much of {@code stack}, Malt or Hops, in as fits. Doesn't change {@code stack}: returns how many were (or,
     * simulating, would be) taken.
     */
    public int addIngredient(ItemStack stack, boolean simulate) {
        int slot = isMalt(stack) ? MALT : isHops(stack) ? HOPS : -1;
        if (slot < 0) {
            return 0;
        }
        ItemStack left = items.insertItem(slot, stack.copy(), simulate);
        int taken = stack.getCount() - left.getCount();
        if (taken > 0 && !simulate) {
            changed(false);
        }
        return taken;
    }

    /** Scoops out the wort, if there is some: true if it did (the caller hands out the Bucket of Wort). */
    public boolean takeWort() {
        if (!wort) {
            return false;
        }
        wort = false;
        changed(false);
        return true;
    }

    /** Takes out the Spent Grain. */
    public ItemStack takeSpentGrain() {
        ItemStack taken = items.extractItem(SPENT, getSpentGrain().getCount(), false);
        changed(false);
        return taken;
    }

    /** Takes out every item: the Spent Grain, and the Malt and Hops that haven't gone in yet. The water and wort stay. */
    public List<ItemStack> takeAll() {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot : new int[] {SPENT, MALT, HOPS}) {
            ItemStack stack = items.extractItem(slot, items.getStackInSlot(slot).getCount(), false);
            if (!stack.isEmpty()) {
                taken.add(stack);
            }
        }
        progress = 0;
        changed(false);
        return taken;
    }

    // --- Boiling

    /** What boiling did. */
    public enum Boil {
        /** No water, Malt or Hops in it. */
        EMPTY,
        /** Short of a bucket of water. */
        NEEDS_WATER,
        /** Short of Malt. */
        NEEDS_MALT,
        /** Short of Hops. */
        NEEDS_HOPS,
        /** Wort from the last batch is still in it: scoop it out, or stand an Ale Cask beside it. */
        WORT_WAITING,
        /** No room for the Spent Grain: take it out. */
        FULL,
        /** No fire under it. */
        COLD,
        /** It boiled, but the batch isn't done yet. */
        BOILING,
        /** A batch boiled into wort. */
        BREWED
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BrewKettleBlockEntity kettle) {
        if (++kettle.clock >= INTERVAL) {
            kettle.clock = 0;
            kettle.drawWater();
            kettle.pourIntoCask();
            kettle.boil(INTERVAL);
        }
    }

    /** Boils for {@code ticks} ticks, if there's a fire under it and all a batch needs in it. */
    public Boil boil(int ticks) {
        Boil result = boilOnce(ticks);
        changed(result == Boil.BOILING || result == Boil.BREWED);
        if (result == Boil.BREWED && level != null) {
            level.playSound(null, worldPosition, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.6F, 0.7F);
        }
        return result;
    }

    /** What's stopping the next batch, if anything, before the fire and the time it takes. */
    public Boil missing() {
        if (wort) {
            return Boil.WORT_WAITING;
        }
        if (water == 0 && getMalt().isEmpty() && getHops().isEmpty()) {
            return Boil.EMPTY;
        }
        if (water < WATER_PER_BATCH) {
            return Boil.NEEDS_WATER;
        }
        if (getMalt().getCount() < MALT_PER_BATCH) {
            return Boil.NEEDS_MALT;
        }
        if (getHops().getCount() < HOPS_PER_BATCH) {
            return Boil.NEEDS_HOPS;
        }
        if (!items.insertItem(SPENT, new ItemStack(Brewing.SPENT_GRAIN.get()), true).isEmpty()) {
            return Boil.FULL;
        }
        return Boil.BOILING;
    }

    private Boil boilOnce(int ticks) {
        Boil missing = missing();
        if (missing != Boil.BOILING) {
            if (progress != 0 && missing != Boil.FULL) {
                progress = 0;
                setChanged();
            }
            return missing;
        }
        if (level == null || !isHeated(level, worldPosition)) {
            return Boil.COLD;
        }
        progress += HotFires.heat(level, worldPosition, 1, ticks); // a Charcoal Brazier boils faster than a campfire
        setChanged();
        if (progress < boilTime()) {
            return Boil.BOILING;
        }
        progress = 0;
        water -= WATER_PER_BATCH;
        wortKind = Wort.ofMalt(getMalt());
        items.extractItem(MALT, MALT_PER_BATCH, false);
        items.extractItem(HOPS, HOPS_PER_BATCH, false);
        items.insertItem(SPENT, new ItemStack(Brewing.SPENT_GRAIN.get()), false);
        wort = true;
        return Boil.BREWED;
    }

    /** How far the batch boiling now is, from 0 to 1. */
    public float progressFraction() {
        return Mth.clamp((float) progress / boilTime(), 0.0F, 1.0F);
    }

    /** Whether something in {@link Brewing#KETTLE_HEAT_SOURCES} (a lit campfire, fire, magma, lava) is right under {@code pos}. */
    public static boolean isHeated(Level level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.is(Brewing.KETTLE_HEAT_SOURCES)
                && (!below.hasProperty(BlockStateProperties.LIT) || below.getValue(BlockStateProperties.LIT));
    }

    /** Lets the wort run into an Ale Cask standing right beside the kettle, if one has room for it. Returns whether it did. */
    public boolean pourIntoCask() {
        if (!wort || level == null) {
            return false;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos next = worldPosition.relative(side);
            if (level.isLoaded(next) && level.getBlockEntity(next) instanceof AleCaskBlockEntity cask && cask.addWort(wortKind)) {
                wort = false;
                changed(false);
                level.playSound(null, next, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.8F, 0.9F);
                return true;
            }
        }
        return false;
    }

    /** Tops the water up from pipes and tanks beside the kettle. */
    private void drawWater() {
        if (level == null || wort || water >= WATER_PER_BATCH) {
            return;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos next = worldPosition.relative(side);
            if (!level.isLoaded(next)) {
                continue;
            }
            IFluidHandler source = level.getCapability(Capabilities.FluidHandler.BLOCK, next, side.getOpposite());
            if (source == null || source instanceof WaterHandler) {
                continue;
            }
            int room = Math.min(PULL_PER_SECOND, WATER_PER_BATCH - water);
            FluidStack drawn = source.drain(new FluidStack(Fluids.WATER, room), IFluidHandler.FluidAction.EXECUTE);
            if (!drawn.isEmpty() && drawn.getFluid().isSame(Fluids.WATER)) {
                water += drawn.getAmount();
                changed(false);
                return; // one source a second is plenty
            }
        }
    }

    /** Shows what's in the kettle, and the steam while it boils. */
    private void changed(boolean boiling) {
        setChanged();
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(BrewKettleBlock.LOOK)) {
            return;
        }
        BrewKettleBlock.Look look = wort ? BrewKettleBlock.Look.of(wortKind)
                : water == 0 ? BrewKettleBlock.Look.EMPTY
                : boiling ? BrewKettleBlock.Look.MASH : BrewKettleBlock.Look.WATER;
        BlockState updated = state.setValue(BrewKettleBlock.LOOK, look).setValue(BrewKettleBlock.BOILING, boiling);
        if (updated != state) {
            level.setBlock(worldPosition, updated, Block.UPDATE_CLIENTS);
        }
    }

    /** Everything that drops when it's broken; the water and wort spill. */
    public List<ItemStack> contents() {
        return List.of(getSpentGrain(), getMalt(), getHops());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putInt("Water", water);
        tag.putBoolean("Wort", wort);
        tag.putString("WortKind", wortKind.getSerializedName());
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
        water = tag.getInt("Water");
        wort = tag.getBoolean("Wort");
        wortKind = Wort.byName(tag.getString("WortKind"));
        progress = tag.getInt("Progress");
    }

    /** Hoppers put Malt (slot 0) and Hops (slot 1) in, and take out the Spent Grain (slot 2). */
    private final class AutomationHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 3;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot == SPENT || stack.isEmpty() || !isItemValid(slot, stack)) {
                return stack;
            }
            int taken = addIngredient(stack, simulate);
            return taken == 0 ? stack : stack.copyWithCount(stack.getCount() - taken);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != SPENT) {
                return ItemStack.EMPTY;
            }
            ItemStack taken = items.extractItem(SPENT, amount, simulate);
            if (!simulate && !taken.isEmpty()) {
                setChanged();
            }
            return taken;
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == MALT ? isMalt(stack) : slot == HOPS && isHops(stack);
        }
    }

    /** Water pours in, up to a bucket, while there's no wort in the way; nothing comes out. */
    private final class WaterHandler implements IFluidHandler {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return water > 0 ? new FluidStack(Fluids.WATER, water) : FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {
            return WATER_PER_BATCH;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return stack.getFluid().isSame(Fluids.WATER);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || !isFluidValid(0, resource) || wort) {
                return 0;
            }
            int filled = Math.min(resource.getAmount(), WATER_PER_BATCH - water);
            if (filled > 0 && action.execute()) {
                water += filled;
                changed(false);
            }
            return filled;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
    }
}
