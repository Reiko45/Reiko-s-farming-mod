package io.github.reiko45.reikosfarming.oil;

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
 * The seeds in an Oil Press's cage, the oil in its jar and the oil cake left behind. The screw turns
 * by the wind, when a Windmill stands on a column of Mill Shafts above, or by hand: once it has turned
 * {@code oilPressTime} ticks' worth at full speed it presses one batch (as many seeds as its
 * {@link OilPressingRecipe} asks for).
 */
public class OilPressBlockEntity extends BlockEntity {
    public static final int SEEDS = 0;
    public static final int OIL = 1;
    public static final int CAKE = 2;
    private static final int INTERVAL = 20;

    private final RecipeManager.CachedCheck<SingleRecipeInput, OilPressingRecipe> recipes =
            RecipeManager.createCheck(OilPressing.OIL_PRESSING_TYPE.get());
    private final ItemStackHandler items = new ItemStackHandler(3) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot != SEEDS || canPress(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final IItemHandler automation = new AutomationHandler();
    /** How far the current batch is pressed, in ticks of pressing at full speed. */
    private float progress;
    /** How fast the windmill above turns the screw, measured once a second. */
    private float power;
    private int clock;

    public OilPressBlockEntity(BlockPos pos, BlockState state) {
        super(OilPressing.OIL_PRESS_BLOCK_ENTITY.get(), pos, state);
    }

    /** Hoppers and pipes put seeds in from any side and take the oil and the cake out. */
    public IItemHandler getItemHandler() {
        return automation;
    }

    public ItemStack getSeeds() {
        return items.getStackInSlot(SEEDS);
    }

    public ItemStack getOil() {
        return items.getStackInSlot(OIL);
    }

    public ItemStack getCake() {
        return items.getStackInSlot(CAKE);
    }

    public float getProgress() {
        return progress;
    }

    /** How fast the windmill above turned the screw when last looked at, 0 when there's none or it's still. */
    public float getPower() {
        return power;
    }

    public static int pressTime() {
        return Math.max(1, Config.OIL_PRESS_TIME.get());
    }

    /** Pressing a right-click by hand adds. */
    public static float handTurn() {
        return (float) pressTime() / Math.max(1, Config.OIL_PRESS_HAND_TURNS.get());
    }

    /** The recipe that presses {@code stack}, if there is one. */
    public Optional<RecipeHolder<OilPressingRecipe>> recipeFor(ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return Optional.empty();
        }
        return recipes.getRecipeFor(new SingleRecipeInput(stack), level);
    }

    public boolean canPress(ItemStack stack) {
        return recipeFor(stack).isPresent();
    }

    /**
     * Puts as much of {@code stack} in the cage as fits: seeds that press, the same kind as what's
     * there. Doesn't change {@code stack}: returns how many were taken.
     */
    public int addSeeds(ItemStack stack) {
        if (!canPress(stack)) {
            return 0;
        }
        ItemStack left = items.insertItem(SEEDS, stack.copy(), false);
        return stack.getCount() - left.getCount();
    }

    /** Takes the oil out, or if there's none, the oil cake. */
    public ItemStack takeOutput() {
        int slot = getOil().isEmpty() ? CAKE : OIL;
        return items.extractItem(slot, items.getStackInSlot(slot).getCount(), false);
    }

    /** Takes everything out: the oil, the cake, then the seeds. Starts the batch over. */
    public List<ItemStack> takeAll() {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot : new int[] {OIL, CAKE, SEEDS}) {
            ItemStack stack = items.extractItem(slot, items.getStackInSlot(slot).getCount(), false);
            if (!stack.isEmpty()) {
                taken.add(stack);
            }
        }
        progress = 0;
        setChanged();
        return taken;
    }

    /** What turning the screw did. */
    public enum Press {
        /** Nothing in it that presses. */
        EMPTY,
        /** Not enough seeds for a batch. */
        NOT_ENOUGH,
        /** The jar (or the cake tray) has no room for another batch, or holds something else. */
        FULL,
        /** The screw turned, and the batch is further along. */
        TURNED,
        /** The batch is pressed. */
        PRESSED
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, OilPressBlockEntity press) {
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

    /** Turns the screw by hand: a right-click's worth. */
    public Press turnByHand() {
        Press result = press(handTurn());
        if (result == Press.TURNED && level != null) {
            level.playSound(null, worldPosition, SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.5F, 0.6F);
        }
        return result;
    }

    /** How many hand turns the current batch has had, for telling the player. */
    public int handTurnsDone() {
        return Mth.clamp(Math.round(progress / handTurn()), 0, Math.max(1, Config.OIL_PRESS_HAND_TURNS.get()));
    }

    /** Whether there's a batch to press and room for its oil and cake: {@link Press#TURNED} if so. */
    private Press ready() {
        ItemStack seeds = getSeeds();
        Optional<RecipeHolder<OilPressingRecipe>> found = recipeFor(seeds);
        if (found.isEmpty()) {
            return Press.EMPTY;
        }
        OilPressingRecipe recipe = found.get().value();
        if (seeds.getCount() < recipe.count()) {
            return Press.NOT_ENOUGH;
        }
        boolean fits = fits(OIL, recipe.assemble(new SingleRecipeInput(seeds), level.registryAccess()))
                && fits(CAKE, recipe.byproduct());
        return fits ? Press.TURNED : Press.FULL;
    }

    /** Turns the screw {@code amount} ticks' worth at full speed, and presses a batch once it has turned enough. */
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
        ItemStack seeds = getSeeds();
        OilPressingRecipe recipe = recipeFor(seeds).orElseThrow().value();
        ItemStack oil = recipe.assemble(new SingleRecipeInput(seeds), level.registryAccess());
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, seeds.copyWithCount(1)),
                    worldPosition.getX() + 0.5, worldPosition.getY() + 0.7, worldPosition.getZ() + 0.5, 6, 0.2, 0.05, 0.2, 0.02);
        }
        items.extractItem(SEEDS, recipe.count(), false);
        items.insertItem(OIL, oil, false);
        if (!recipe.byproduct().isEmpty()) {
            items.insertItem(CAKE, recipe.byproduct().copy(), false);
        }
        progress = 0;
        if (level != null) {
            level.playSound(null, worldPosition, SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.BLOCKS, 0.8F, 1.1F);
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

    /** Shows the screw turning (oil drips and sound, see {@link OilPressBlock#animateTick}). */
    private void showPressing(boolean pressing) {
        BlockState state = getBlockState();
        if (level != null && state.hasProperty(OilPressBlock.PRESSING) && state.getValue(OilPressBlock.PRESSING) != pressing) {
            level.setBlock(worldPosition, state.setValue(OilPressBlock.PRESSING, pressing), Block.UPDATE_CLIENTS);
        }
    }

    /** The Oil Press a windmill at {@code pos} turns, down its column of Mill Shafts, or null. */
    @Nullable
    public static OilPressBlockEntity pressBelow(Level level, BlockPos pos) {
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
            return level.getBlockEntity(cursor) instanceof OilPressBlockEntity press ? press : null;
        }
    }

    /** Everything in it, for dropping when it's broken. */
    public List<ItemStack> contents() {
        return List.of(getSeeds(), getOil(), getCake());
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

    /** Seeds go in, oil and cake come out; never the other way round. */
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
            return slot == SEEDS ? items.insertItem(SEEDS, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == SEEDS ? ItemStack.EMPTY : items.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == SEEDS && items.isItemValid(SEEDS, stack);
        }
    }
}
