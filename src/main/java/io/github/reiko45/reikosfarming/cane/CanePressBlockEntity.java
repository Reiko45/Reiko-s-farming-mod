package io.github.reiko45.reikosfarming.cane;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.mill.GrainMillBlockEntity;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.mill.WindmillBlockEntity;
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
 * The cane fed into a Cane Press, the sugar in its tray and the molasses in its jar. The rollers turn by the wind, when a
 * Windmill stands on a column of Mill Shafts above, or by hand: once they have turned {@code canePressTime} ticks' worth
 * at full speed they press one batch (as many canes as its {@link CanePressingRecipe} asks for).
 */
public class CanePressBlockEntity extends BlockEntity {
    public static final int CANE = 0;
    public static final int SUGAR = 1;
    public static final int MOLASSES = 2;
    private static final int INTERVAL = 20;

    private final RecipeManager.CachedCheck<SingleRecipeInput, CanePressingRecipe> recipes =
            RecipeManager.createCheck(CanePressing.CANE_PRESSING_TYPE.get());
    private final ItemStackHandler items = new ItemStackHandler(3) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot != CANE || canPress(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (slot == CANE) {
                showCane();
            }
        }
    };
    private final IItemHandler automation = new AutomationHandler();
    /** How far the current batch is pressed, in ticks of pressing at full speed. */
    private float progress;
    /** How fast the windmill above turns the rollers, measured once a second. */
    private float power;
    private int clock;

    public CanePressBlockEntity(BlockPos pos, BlockState state) {
        super(CanePressing.CANE_PRESS_BLOCK_ENTITY.get(), pos, state);
    }

    /** Hoppers and pipes put cane in from any side and take the sugar and the molasses out. */
    public IItemHandler getItemHandler() {
        return automation;
    }

    public ItemStack getCane() {
        return items.getStackInSlot(CANE);
    }

    public ItemStack getSugar() {
        return items.getStackInSlot(SUGAR);
    }

    public ItemStack getMolasses() {
        return items.getStackInSlot(MOLASSES);
    }

    public float getProgress() {
        return progress;
    }

    /** How fast the windmill above turned the rollers when last looked at, 0 when there's none or it's still. */
    public float getPower() {
        return power;
    }

    public static int pressTime() {
        return Math.max(1, Config.CANE_PRESS_TIME.get());
    }

    /** How much pressing a right-click by hand adds. */
    public static float handTurn() {
        return (float) pressTime() / Math.max(1, Config.CANE_PRESS_HAND_TURNS.get());
    }

    /** The recipe that presses {@code stack}, if there is one. */
    public Optional<RecipeHolder<CanePressingRecipe>> recipeFor(ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return Optional.empty();
        }
        return recipes.getRecipeFor(new SingleRecipeInput(stack), level);
    }

    public boolean canPress(ItemStack stack) {
        return recipeFor(stack).isPresent();
    }

    /**
     * Feeds as much of {@code stack} into the rollers as fits: cane that presses, the same kind as what's there. Doesn't
     * change {@code stack}: returns how many were taken.
     */
    public int addCane(ItemStack stack) {
        if (!canPress(stack)) {
            return 0;
        }
        ItemStack left = items.insertItem(CANE, stack.copy(), false);
        return stack.getCount() - left.getCount();
    }

    /** Takes the sugar out, or if there's none, the molasses. */
    public ItemStack takeOutput() {
        int slot = getSugar().isEmpty() ? MOLASSES : SUGAR;
        return items.extractItem(slot, items.getStackInSlot(slot).getCount(), false);
    }

    /** Takes everything out: the sugar, the molasses, then the cane. Starts the batch over. */
    public List<ItemStack> takeAll() {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot : new int[] {SUGAR, MOLASSES, CANE}) {
            ItemStack stack = items.extractItem(slot, items.getStackInSlot(slot).getCount(), false);
            if (!stack.isEmpty()) {
                taken.add(stack);
            }
        }
        progress = 0;
        setChanged();
        return taken;
    }

    /** What turning the rollers did. */
    public enum Press {
        /** Nothing in it that presses. */
        EMPTY,
        /** Not enough cane for a batch. */
        NOT_ENOUGH,
        /** The sugar tray (or the molasses jar) has no room for another batch, or holds something else. */
        FULL,
        /** The rollers turned, and the batch is further along. */
        TURNED,
        /** The batch is pressed. */
        PRESSED
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CanePressBlockEntity press) {
        if (++press.clock >= INTERVAL) {
            press.clock = 0;
            WindmillBlockEntity windmill = GrainMillBlockEntity.windmillAbove(level, pos);
            press.power = windmill != null ? windmill.getSpeed() : 0.0F;
            press.showPressing(press.power > 0.0F && press.ready() == Press.TURNED);
        }
        if (press.power > 0.0F) {
            press.press(press.power);
        }
    }

    /** Turns the rollers by hand: a right-click's worth. */
    public Press turnByHand() {
        Press result = press(handTurn());
        if (result == Press.TURNED && level != null) {
            level.playSound(null, worldPosition, SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.5F, 0.7F);
        }
        return result;
    }

    /** How many hand turns the current batch has had, for telling the player. */
    public int handTurnsDone() {
        return Mth.clamp(Math.round(progress / handTurn()), 0, Math.max(1, Config.CANE_PRESS_HAND_TURNS.get()));
    }

    /** Whether there's a batch to press and room for its sugar and molasses: {@link Press#TURNED} if so. */
    private Press ready() {
        ItemStack cane = getCane();
        Optional<RecipeHolder<CanePressingRecipe>> found = recipeFor(cane);
        if (found.isEmpty()) {
            return Press.EMPTY;
        }
        CanePressingRecipe recipe = found.get().value();
        if (cane.getCount() < recipe.count()) {
            return Press.NOT_ENOUGH;
        }
        boolean fits = fits(SUGAR, recipe.assemble(new SingleRecipeInput(cane), level.registryAccess()))
                && fits(MOLASSES, recipe.byproduct());
        return fits ? Press.TURNED : Press.FULL;
    }

    /** Turns the rollers {@code amount} ticks' worth at full speed, and presses a batch once they have turned enough. */
    public Press press(float amount) {
        Press ready = ready();
        if (ready != Press.TURNED) {
            if (progress != 0) {
                progress = 0;
                setChanged();
            }
            return ready;
        }
        progress += amount;
        setChanged();
        if (progress < pressTime()) {
            return Press.TURNED;
        }
        ItemStack cane = getCane();
        CanePressingRecipe recipe = recipeFor(cane).orElseThrow().value();
        ItemStack sugar = recipe.assemble(new SingleRecipeInput(cane), level.registryAccess());
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, cane.copyWithCount(1)),
                    worldPosition.getX() + 0.5, worldPosition.getY() + 0.6, worldPosition.getZ() + 0.5, 8, 0.2, 0.1, 0.2, 0.03);
        }
        items.extractItem(CANE, recipe.count(), false);
        items.insertItem(SUGAR, sugar, false);
        if (!recipe.byproduct().isEmpty()) {
            items.insertItem(MOLASSES, recipe.byproduct().copy(), false);
        }
        progress = 0;
        if (level != null) {
            level.playSound(null, worldPosition, SoundEvents.BAMBOO_BREAK, SoundSource.BLOCKS, 0.9F, 0.8F);
        }
        return Press.PRESSED;
    }

    /** Whether {@code result} fits in {@code slot} with what's already there. */
    private boolean fits(int slot, ItemStack result) {
        if (result.isEmpty()) {
            return true;
        }
        ItemStack there = items.getStackInSlot(slot);
        return there.isEmpty()
                || ItemStack.isSameItemSameComponents(there, result) && there.getCount() + result.getCount() <= there.getMaxStackSize();
    }

    /** Shows the rollers turning (molasses drips and creaks, see {@link CanePressBlock#animateTick}). */
    private void showPressing(boolean pressing) {
        BlockState state = getBlockState();
        if (level != null && state.hasProperty(CanePressBlock.PRESSING) && state.getValue(CanePressBlock.PRESSING) != pressing) {
            level.setBlock(worldPosition, state.setValue(CanePressBlock.PRESSING, pressing), Block.UPDATE_CLIENTS);
        }
    }

    /** Shows cane between the rollers while there's some in the press. */
    private void showCane() {
        BlockState state = getBlockState();
        boolean cane = !getCane().isEmpty();
        if (level != null && !level.isClientSide() && state.hasProperty(CanePressBlock.CANE) && state.getValue(CanePressBlock.CANE) != cane) {
            level.setBlock(worldPosition, state.setValue(CanePressBlock.CANE, cane), Block.UPDATE_CLIENTS);
        }
    }

    /** The Cane Press a windmill at {@code pos} turns, down its column of Mill Shafts, or null. */
    @Nullable
    public static CanePressBlockEntity pressBelow(Level level, BlockPos pos) {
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
            return level.getBlockEntity(cursor) instanceof CanePressBlockEntity press ? press : null;
        }
    }

    /** Everything in it, for dropping when it's broken. */
    public List<ItemStack> contents() {
        return List.of(getCane(), getSugar(), getMolasses());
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

    /** Cane goes in, sugar and molasses come out; never the other way round. */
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
            return slot == CANE ? items.insertItem(CANE, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == CANE ? ItemStack.EMPTY : items.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == CANE && items.isItemValid(CANE, stack);
        }
    }
}
