package io.github.reiko45.reikosfarming.felt;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.mill.CrankMachineBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * The fiber laid out on a Felting Table, the felt it has made, and the water wetting it. A batch is as much fiber as its
 * {@link FeltingRecipe} asks for, wetted with {@value #WATER_PER_BATCH} mB of water: rolled by hand {@code feltingTableRolls}
 * times, or driven {@code feltingTableTime} ticks by a Windmill, Water Wheel or Mill Sweep (see {@link CrankMachineBlockEntity}),
 * it mats into felt.
 */
public class FeltingTableBlockEntity extends CrankMachineBlockEntity {
    public static final int FIBER = 0;
    public static final int FELT = 1;
    /** Water the table holds, in mB: a bucketful. */
    public static final int CAPACITY = 1000;
    /** Water a batch of felt soaks up, in mB: a bottle. A bucket wets four batches. */
    public static final int WATER_PER_BATCH = 250;
    /** The block event that sets the rolling pin rolling on the client. */
    static final int ROLL_EVENT = 1;
    /** How long one roll of the pin takes on the client, in ticks. */
    public static final int ROLL_TICKS = 10;

    private final RecipeManager.CachedCheck<SingleRecipeInput, FeltingRecipe> recipes = RecipeManager.createCheck(Felting.FELTING_TYPE.get());
    private final ItemStackHandler items = new ItemStackHandler(2) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == FELT || canFelt(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            changed();
        }
    };
    private final IItemHandler automation = new AutomationHandler();
    private final IFluidHandler fluids = new WaterHandler();
    /** Water on the table, in mB. */
    private int water;
    private int millClock;

    // The rolling pin, on the client.
    private int rollTicks;

    public FeltingTableBlockEntity(BlockPos pos, BlockState state) {
        super(Felting.FELTING_TABLE_BLOCK_ENTITY.get(), pos, state);
    }

    /** Hoppers put fiber on from any side and take felt off. */
    public IItemHandler getItemHandler() {
        return automation;
    }

    /** Pipes, pumps and a Water Tower wet the table. */
    public IFluidHandler getFluidHandler() {
        return fluids;
    }

    public ItemStack getFiber() {
        return items.getStackInSlot(FIBER);
    }

    public ItemStack getFelt() {
        return items.getStackInSlot(FELT);
    }

    /** Water on the table, in mB. */
    public int getWater() {
        return water;
    }

    /** Pours {@code amount} mB of water on the table, up to a bucketful. Returns how much went on. */
    public int addWater(int amount) {
        int added = Mth.clamp(CAPACITY - water, 0, amount);
        if (added > 0) {
            water += added;
            changed();
        }
        return added;
    }

    /** Whether there's water enough on the table for a batch. */
    public boolean isWet() {
        return water >= WATER_PER_BATCH;
    }

    /** The recipe that felts {@code stack}, if there is one. */
    public Optional<RecipeHolder<FeltingRecipe>> recipeFor(ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return Optional.empty();
        }
        return recipes.getRecipeFor(new SingleRecipeInput(stack), level);
    }

    public boolean canFelt(ItemStack stack) {
        return recipeFor(stack).isPresent();
    }

    /** How many of the fiber on the table a batch takes, or 0 with no fiber that felts. */
    public int batchSize() {
        return recipeFor(getFiber()).map(recipe -> recipe.value().count()).orElse(0);
    }

    /**
     * Lays as much of {@code stack} on the table as fits: fiber that felts, the same kind as what's there. Doesn't change
     * {@code stack}: returns how many were taken.
     */
    public int addFiber(ItemStack stack) {
        if (!canFelt(stack)) {
            return 0;
        }
        ItemStack left = items.insertItem(FIBER, stack.copy(), false);
        return stack.getCount() - left.getCount();
    }

    /** Takes the felt off the table. */
    public ItemStack takeFelt() {
        return items.extractItem(FELT, getFelt().getCount(), false);
    }

    /** Takes everything off: the felt, then the fiber. Starts the batch over; the water stays. */
    public List<ItemStack> takeAll() {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot : new int[] {FELT, FIBER}) {
            ItemStack stack = items.extractItem(slot, items.getStackInSlot(slot).getCount(), false);
            if (!stack.isEmpty()) {
                taken.add(stack);
            }
        }
        changed();
        return taken;
    }

    /** Everything on it, for dropping when it's broken. */
    public List<ItemStack> contents() {
        return List.of(getFiber(), getFelt());
    }

    // --- Felting

    /** Why the table can't felt a batch now, for telling a player who rolls it. */
    public enum Problem {
        NONE,
        /** No fiber that felts. */
        EMPTY,
        /** Not enough fiber for a batch. */
        NOT_ENOUGH,
        /** The fiber needs wetting. */
        DRY,
        /** No room for more felt, or different felt is waiting. */
        FULL
    }

    public Problem problem() {
        ItemStack fiber = getFiber();
        Optional<RecipeHolder<FeltingRecipe>> found = recipeFor(fiber);
        if (found.isEmpty()) {
            return Problem.EMPTY;
        }
        FeltingRecipe recipe = found.get().value();
        if (fiber.getCount() < recipe.count()) {
            return Problem.NOT_ENOUGH;
        }
        if (!isWet()) {
            return Problem.DRY;
        }
        return fits(recipe.assemble(new SingleRecipeInput(fiber), level.registryAccess())) ? Problem.NONE : Problem.FULL;
    }

    @Override
    protected int batchTime() {
        return Math.max(1, Config.FELTING_TABLE_TIME.get());
    }

    @Override
    public int handTurns() {
        return Math.max(1, Config.FELTING_TABLE_ROLLS.get());
    }

    @Override
    public Turn ready() {
        return switch (problem()) {
            case NONE -> Turn.TURNED;
            case FULL -> Turn.FULL;
            default -> Turn.EMPTY;
        };
    }

    @Override
    protected void finish() {
        ItemStack fiber = getFiber();
        Optional<RecipeHolder<FeltingRecipe>> found = recipeFor(fiber);
        if (found.isEmpty()) {
            return;
        }
        FeltingRecipe recipe = found.get().value();
        ItemStack felt = recipe.assemble(new SingleRecipeInput(fiber), level.registryAccess());
        water -= WATER_PER_BATCH;
        items.extractItem(FIBER, recipe.count(), false);
        items.insertItem(FELT, felt, false);
        roll();
        level.playSound(null, worldPosition, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 1.0F, 0.8F);
        level.playSound(null, worldPosition, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.3F, 1.6F);
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, felt.copyWithCount(1)),
                    worldPosition.getX() + 0.5, worldPosition.getY() + 0.9, worldPosition.getZ() + 0.5, 6, 0.2, 0.05, 0.2, 0.03);
            serverLevel.sendParticles(ParticleTypes.SPLASH, worldPosition.getX() + 0.5, worldPosition.getY() + 0.9,
                    worldPosition.getZ() + 0.5, 8, 0.25, 0.05, 0.25, 0.0);
        }
        changed();
    }

    @Override
    protected void playCrankSound() {
        if (level != null) {
            roll();
            level.playSound(null, worldPosition, SoundEvents.WOOL_STEP, SoundSource.BLOCKS, 0.8F, 0.7F + level.getRandom().nextFloat() * 0.2F);
            level.playSound(null, worldPosition, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.BLOCKS, 0.25F, 1.4F);
        }
    }

    /** Sets the rolling pin rolling on the clients. */
    private void roll() {
        if (level != null && !level.isClientSide()) {
            level.blockEvent(worldPosition, getBlockState().getBlock(), ROLL_EVENT, 0);
        }
    }

    /** Whether {@code felt} fits with the felt already waiting. */
    private boolean fits(ItemStack felt) {
        ItemStack waiting = getFelt();
        return waiting.isEmpty()
                || ItemStack.isSameItemSameComponents(waiting, felt) && waiting.getCount() + felt.getCount() <= waiting.getMaxStackSize();
    }

    /** Mill power works the table like any crank machine; while it does, the pin rolls once a second to show it. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, FeltingTableBlockEntity table) {
        CrankMachineBlockEntity.serverTick(level, pos, state, table);
        if (++table.millClock >= 20) {
            table.millClock = 0;
            if (table.turningByItself()) {
                table.roll();
            }
        }
    }

    // --- What the table shows

    /** The colour of the fiber laid out on the table, or null with none that felts. */
    @Nullable
    public Integer fiberColor() {
        if (level == null || getFiber().isEmpty()) {
            return null;
        }
        return recipeFor(getFiber()).map(recipe -> Felting.colorOf(recipe.value().assemble(new SingleRecipeInput(getFiber()),
                level.registryAccess()))).orElse(null);
    }

    /** The colour of the felt waiting on the table, or null with none. */
    @Nullable
    public Integer feltColor() {
        return getFelt().isEmpty() ? null : Integer.valueOf(Felting.colorOf(getFelt()));
    }

    /** How far through a roll the pin is, from 0 (at rest, at the back) to 1 and back. */
    public float rollProgress(float partialTick) {
        if (rollTicks <= 0) {
            return 0.0F;
        }
        float done = (ROLL_TICKS - rollTicks + partialTick) / ROLL_TICKS;
        return Mth.sin(Mth.clamp(done, 0.0F, 1.0F) * Mth.PI);
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, FeltingTableBlockEntity table) {
        if (table.rollTicks > 0) {
            table.rollTicks--;
        }
    }

    @Override
    public boolean triggerEvent(int id, int type) {
        if (id == ROLL_EVENT) {
            rollTicks = ROLL_TICKS;
            return true;
        }
        return super.triggerEvent(id, type);
    }

    // --- Saving and syncing

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState state = getBlockState();
            if (state.hasProperty(FeltingTableBlock.WET) && state.getValue(FeltingTableBlock.WET) != isWet()) {
                level.setBlock(worldPosition, state.setValue(FeltingTableBlock.WET, isWet()), Block.UPDATE_CLIENTS);
            }
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putInt("Water", water);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
        water = tag.getInt("Water");
    }

    /** The fiber, felt and water go to clients, which draw them. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Fiber goes on, felt comes off; never the other way round. */
    private final class AutomationHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot == FIBER ? items.insertItem(FIBER, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == FELT ? items.extractItem(FELT, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == FIBER && items.isItemValid(FIBER, stack);
        }
    }

    /** Takes water in, up to a bucketful; gives none back. */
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
            return CAPACITY;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return stack.getFluid().isSame(Fluids.WATER);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty() || !isFluidValid(0, resource)) {
                return 0;
            }
            int filled = Math.min(resource.getAmount(), CAPACITY - water);
            if (filled > 0 && action.execute()) {
                addWater(filled);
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
