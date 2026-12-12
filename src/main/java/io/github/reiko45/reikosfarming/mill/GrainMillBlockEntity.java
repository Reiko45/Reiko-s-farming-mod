package io.github.reiko45.reikosfarming.mill;

import io.github.reiko45.reikosfarming.Config;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * The grain in a Grain Mill's hopper and the flour in its tray. The millstones turn by the wind,
 * when a Windmill stands on a column of Mill Shafts above, or by hand: once they have turned
 * {@code millGrindTime} ticks' worth at full speed they grind one batch (as much grain as its
 * {@link MillingRecipe} asks for).
 */
public class GrainMillBlockEntity extends BlockEntity {
    public static final int GRAIN = 0;
    public static final int FLOUR = 1;
    private static final int INTERVAL = 20;

    private final RecipeManager.CachedCheck<SingleRecipeInput, MillingRecipe> recipes = RecipeManager.createCheck(Milling.MILLING_TYPE.get());
    private final ItemStackHandler items = new ItemStackHandler(2) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == FLOUR || canMill(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final IItemHandler automation = new AutomationHandler();
    /** How far the current batch is ground, in ticks of grinding at full speed. */
    private float progress;
    /** How fast the windmill above turns the stones, measured once a second. */
    private float power;
    private int clock;

    public GrainMillBlockEntity(BlockPos pos, BlockState state) {
        super(Milling.GRAIN_MILL_BLOCK_ENTITY.get(), pos, state);
    }

    /** Hoppers and pipes put grain in from any side and take the flour out. */
    public IItemHandler getItemHandler() {
        return automation;
    }

    public ItemStack getGrain() {
        return items.getStackInSlot(GRAIN);
    }

    public ItemStack getFlour() {
        return items.getStackInSlot(FLOUR);
    }

    public float getProgress() {
        return progress;
    }

    /** How fast the windmill above turned the stones when last looked at, 0 when there's none or it's still. */
    public float getPower() {
        return power;
    }

    public static int grindTime() {
        return Math.max(1, Config.MILL_GRIND_TIME.get());
    }

    /** Grinding a right-click by hand adds. */
    public static float handTurn() {
        return (float) grindTime() / Math.max(1, Config.MILL_HAND_TURNS.get());
    }

    /** The recipe that grinds {@code stack}, if there is one. */
    public Optional<RecipeHolder<MillingRecipe>> recipeFor(ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return Optional.empty();
        }
        return recipes.getRecipeFor(new SingleRecipeInput(stack), level);
    }

    public boolean canMill(ItemStack stack) {
        return recipeFor(stack).isPresent();
    }

    /**
     * Puts as much of {@code stack} in the hopper as fits: grain that grinds, the same kind as
     * what's there. Doesn't change {@code stack}: returns how many were taken.
     */
    public int addGrain(ItemStack stack) {
        if (!canMill(stack)) {
            return 0;
        }
        ItemStack left = items.insertItem(GRAIN, stack.copy(), false);
        return stack.getCount() - left.getCount();
    }

    /** Takes the flour from the tray. */
    public ItemStack takeFlour() {
        return items.extractItem(FLOUR, getFlour().getCount(), false);
    }

    /** Takes everything out: the flour, then the grain. Starts the batch over. */
    public List<ItemStack> takeAll() {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot : new int[] {FLOUR, GRAIN}) {
            ItemStack stack = items.extractItem(slot, items.getStackInSlot(slot).getCount(), false);
            if (!stack.isEmpty()) {
                taken.add(stack);
            }
        }
        progress = 0;
        setChanged();
        return taken;
    }

    /** What turning the stones did. */
    public enum Grind {
        /** No grain that grinds. */
        EMPTY,
        /** Not enough grain for a batch. */
        NOT_ENOUGH,
        /** The tray has no room for another batch, or holds something else. */
        FULL,
        /** The stones turned, and the batch is further along. */
        TURNED,
        /** The batch is ground. */
        GROUND
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GrainMillBlockEntity mill) {
        if (++mill.clock >= INTERVAL) {
            mill.clock = 0;
            WindmillBlockEntity windmill = windmillAbove(level, pos);
            mill.power = windmill != null ? windmill.getSpeed() : 0.0F;
            mill.showGrinding(mill.power > 0.0F && mill.ready() == Grind.TURNED);
        }
        if (mill.power > 0.0F) {
            mill.grind(mill.power);
        }
    }

    /** Turns the stones by hand: a right-click's worth. */
    public Grind turnByHand() {
        Grind result = grind(handTurn());
        if (result == Grind.TURNED && level != null) {
            level.playSound(null, worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.5F, 0.8F);
        }
        return result;
    }

    /** How many hand turns the current batch has had, for telling the player. */
    public int handTurnsDone() {
        return Mth.clamp(Math.round(progress / handTurn()), 0, Math.max(1, Config.MILL_HAND_TURNS.get()));
    }

    /** Whether there's a batch to grind and room for its flour: {@link Grind#TURNED} if so. */
    private Grind ready() {
        ItemStack grain = getGrain();
        Optional<RecipeHolder<MillingRecipe>> found = recipeFor(grain);
        if (found.isEmpty()) {
            return Grind.EMPTY;
        }
        MillingRecipe recipe = found.get().value();
        if (grain.getCount() < recipe.count()) {
            return Grind.NOT_ENOUGH;
        }
        return fits(recipe.assemble(new SingleRecipeInput(grain), level.registryAccess())) ? Grind.TURNED : Grind.FULL;
    }

    /** Turns the stones {@code amount} ticks' worth at full speed, and grinds a batch once they've turned enough. */
    public Grind grind(float amount) {
        Grind ready = ready();
        if (ready != Grind.TURNED) {
            if (progress != 0) {
                progress = 0;
                setChanged();
            }
            return ready;
        }
        progress += amount;
        setChanged();
        if (progress < grindTime()) {
            return Grind.TURNED;
        }
        ItemStack grain = getGrain();
        MillingRecipe recipe = recipeFor(grain).orElseThrow().value();
        ItemStack flour = recipe.assemble(new SingleRecipeInput(grain), level.registryAccess());
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, grain.copyWithCount(1)),
                    worldPosition.getX() + 0.5, worldPosition.getY() + 0.9, worldPosition.getZ() + 0.5, 6, 0.2, 0.05, 0.2, 0.02);
        }
        items.extractItem(GRAIN, recipe.count(), false);
        items.insertItem(FLOUR, flour, false);
        progress = 0;
        return Grind.GROUND;
    }

    /** Whether {@code result} fits in the tray with the flour already there. */
    private boolean fits(ItemStack result) {
        ItemStack flour = getFlour();
        return flour.isEmpty()
                || ItemStack.isSameItemSameComponents(flour, result) && flour.getCount() + result.getCount() <= flour.getMaxStackSize();
    }

    /** Shows the stones turning (dust and sound, see {@link GrainMillBlock#animateTick}). */
    private void showGrinding(boolean grinding) {
        BlockState state = getBlockState();
        if (level != null && state.hasProperty(GrainMillBlock.GRINDING) && state.getValue(GrainMillBlock.GRINDING) != grinding) {
            level.setBlock(worldPosition, state.setValue(GrainMillBlock.GRINDING, grinding), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * The Windmill turning the mill at {@code pos}: on top of the mill, or of a straight column of
     * up to {@code millShaftLength} Mill Shafts on it. Null if there's none.
     */
    @Nullable
    public static WindmillBlockEntity windmillAbove(Level level, BlockPos pos) {
        BlockPos.MutableBlockPos cursor = pos.mutable();
        int shafts = 0;
        while (true) {
            cursor.move(0, 1, 0);
            if (!level.isLoaded(cursor)) {
                return null;
            }
            BlockState state = level.getBlockState(cursor);
            if (state.is(Milling.MILL_SHAFT.get()) && shafts < Config.MILL_SHAFT_LENGTH.get()) {
                shafts++;
                continue;
            }
            return level.getBlockEntity(cursor) instanceof WindmillBlockEntity windmill ? windmill : null;
        }
    }

    /** The Grain Mill a windmill at {@code pos} turns, down its column of shafts, or null. */
    @Nullable
    public static GrainMillBlockEntity millBelow(Level level, BlockPos pos) {
        BlockPos.MutableBlockPos cursor = pos.mutable();
        int shafts = 0;
        while (true) {
            cursor.move(0, -1, 0);
            if (!level.isLoaded(cursor)) {
                return null;
            }
            BlockState state = level.getBlockState(cursor);
            if (state.is(Milling.MILL_SHAFT.get()) && shafts < Config.MILL_SHAFT_LENGTH.get()) {
                shafts++;
                continue;
            }
            return level.getBlockEntity(cursor) instanceof GrainMillBlockEntity mill ? mill : null;
        }
    }

    /** Everything in it, for dropping when it's broken. */
    public List<ItemStack> contents() {
        return List.of(getGrain(), getFlour());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putFloat("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
        progress = tag.getFloat("Progress");
    }

    /** Grain goes in, flour comes out; never the other way round. */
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
            return slot == GRAIN ? items.insertItem(GRAIN, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == FLOUR ? items.extractItem(FLOUR, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == GRAIN && items.isItemValid(GRAIN, stack);
        }
    }
}
