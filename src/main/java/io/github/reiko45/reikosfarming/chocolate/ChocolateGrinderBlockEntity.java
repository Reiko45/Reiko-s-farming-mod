package io.github.reiko45.reikosfarming.chocolate;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.mill.MillPower;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * The roasted cocoa beans (or cocoa butter), sweetener and milk in a Chocolate Grinder, and what it has made. The stone wheels
 * turn by hand, or by a Windmill on Mill Shafts above or a Water Wheel beside (see {@link MillPower}): once they have turned
 * {@code chocolateGrinderTime} ticks' worth at full speed they grind one batch (as much as its {@link ChocolateGrindingRecipe}
 * asks for) into the {@link GrinderTray} fitted: the cocoa sieve makes Cocoa Powder with Cocoa Butter running off, the bar
 * mold makes chocolate bars.
 */
public class ChocolateGrinderBlockEntity extends BlockEntity {
    public static final int BEANS = 0;
    public static final int SWEETENER = 1;
    public static final int OUTPUT = 2;
    public static final int BUTTER = 3;
    /** The milk a grinder holds: a bucket. */
    public static final int MILK_CAPACITY = 1000;
    /** What a bottle of milk (rather than a bucket) pours in. */
    public static final int MILK_BOTTLE = 250;
    private static final int MAX_SWEETENER = 16;
    private static final int INTERVAL = 20;

    private final ItemStackHandler items = new ItemStackHandler(4) {
        @Override
        public int getSlotLimit(int slot) {
            return slot == SWEETENER ? MAX_SWEETENER : 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case BEANS -> isBean(stack);
                case SWEETENER -> isSweetener(stack);
                default -> true;
            };
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            showContents();
        }
    };
    private final IItemHandler automation = new AutomationHandler();
    private int milk;
    /** How far the current batch is ground, in ticks of grinding at full speed. */
    private float progress;
    /** How fast the windmill above or a water wheel beside turns the wheels, measured once a second. */
    private float power;
    /** What turns the wheels, as last looked at. */
    private MillPower.Power drive = MillPower.Power.NONE;
    private int clock;

    public ChocolateGrinderBlockEntity(BlockPos pos, BlockState state) {
        super(ChocolateMaking.CHOCOLATE_GRINDER_BLOCK_ENTITY.get(), pos, state);
    }

    /** Hoppers put beans and sweetener in from any side and take what it made and the cocoa butter out. */
    public IItemHandler getItemHandler() {
        return automation;
    }

    public ItemStack getBeans() {
        return items.getStackInSlot(BEANS);
    }

    public ItemStack getSweetener() {
        return items.getStackInSlot(SWEETENER);
    }

    public ItemStack getOutput() {
        return items.getStackInSlot(OUTPUT);
    }

    public ItemStack getButter() {
        return items.getStackInSlot(BUTTER);
    }

    public int getMilk() {
        return milk;
    }

    public float getProgress() {
        return progress;
    }

    public float getPower() {
        return power;
    }

    public MillPower.Power getDrive() {
        return drive;
    }

    /** The tray fitted under the spout. */
    public GrinderTray getTray() {
        BlockState state = getBlockState();
        return state.hasProperty(ChocolateGrinderBlock.TRAY) ? state.getValue(ChocolateGrinderBlock.TRAY) : GrinderTray.COCOA;
    }

    public static int grindTime() {
        return Math.max(1, Config.CHOCOLATE_GRINDER_TIME.get());
    }

    public static int handTurns() {
        return Math.max(1, Config.CHOCOLATE_GRINDER_HAND_TURNS.get());
    }

    /** How much grinding a right-click on the crank adds. */
    public static float handTurn() {
        return (float) grindTime() / handTurns();
    }

    private ChocolateGrindingRecipe.Input input() {
        return new ChocolateGrindingRecipe.Input(getBeans(), getSweetener(), milk, getTray());
    }

    private List<RecipeHolder<ChocolateGrindingRecipe>> allRecipes() {
        return level == null ? List.of() : level.getRecipeManager().getAllRecipesFor(ChocolateMaking.CHOCOLATE_GRINDING_TYPE.get());
    }

    /**
     * The recipe for what's in the grinder with the tray fitted now, if there is one: of those that take the beans, the one
     * that asks for the most and has it (milk chocolate over dark, say), otherwise the one that asks for the least (so the
     * grinder can say what it's missing).
     */
    public Optional<RecipeHolder<ChocolateGrindingRecipe>> recipe() {
        if (level == null || getBeans().isEmpty()) {
            return Optional.empty();
        }
        ChocolateGrindingRecipe.Input input = input();
        List<RecipeHolder<ChocolateGrindingRecipe>> takers = new ArrayList<>();
        for (RecipeHolder<ChocolateGrindingRecipe> holder : allRecipes()) {
            if (holder.value().takes(input)) {
                takers.add(holder);
            }
        }
        takers.sort(Comparator.comparingInt((RecipeHolder<ChocolateGrindingRecipe> holder) -> holder.value().demands()).reversed());
        for (RecipeHolder<ChocolateGrindingRecipe> holder : takers) {
            if (holder.value().matches(input, level)) {
                return Optional.of(holder);
            }
        }
        return takers.isEmpty() ? Optional.empty() : Optional.of(takers.getLast());
    }

    /** Whether {@code stack} is what some grinder recipe grinds: roasted cocoa beans, or cocoa butter. */
    public boolean isBean(ItemStack stack) {
        return anyRecipe(stack, ChocolateGrindingRecipe::ingredient);
    }

    /** Whether {@code stack} sweetens some grinder recipe. */
    public boolean isSweetener(ItemStack stack) {
        return anyRecipe(stack, recipe -> recipe.sweetener().orElse(Ingredient.EMPTY));
    }

    private boolean anyRecipe(ItemStack stack, Function<ChocolateGrindingRecipe, Ingredient> part) {
        if (stack.isEmpty()) {
            return false;
        }
        for (RecipeHolder<ChocolateGrindingRecipe> holder : allRecipes()) {
            Ingredient ingredient = part.apply(holder.value());
            if (!ingredient.isEmpty() && ingredient.test(stack)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Puts as much of {@code stack} in as fits: beans (or cocoa butter) between the wheels, sweetener in its bin. Doesn't
     * change {@code stack}: returns how many were taken.
     */
    public int add(ItemStack stack) {
        int slot = isBean(stack) ? BEANS : isSweetener(stack) ? SWEETENER : -1;
        if (slot < 0) {
            return 0;
        }
        ItemStack left = items.insertItem(slot, stack.copy(), false);
        return stack.getCount() - left.getCount();
    }

    /** Pours in {@code amount} mB of milk, if there's room for all of it. */
    public boolean addMilk(int amount) {
        if (milk + amount > MILK_CAPACITY) {
            return false;
        }
        milk += amount;
        setChanged();
        return true;
    }

    /** Takes out what it made, or if there's none, the cocoa butter. */
    public ItemStack takeOutput() {
        int slot = getOutput().isEmpty() ? BUTTER : OUTPUT;
        return items.extractItem(slot, items.getStackInSlot(slot).getCount(), false);
    }

    /** Swaps the tray under the spout, and starts the batch over. Returns the tray now fitted. */
    public GrinderTray swapTray() {
        GrinderTray tray = getTray().next();
        BlockState state = getBlockState();
        if (level != null && state.hasProperty(ChocolateGrinderBlock.TRAY)) {
            level.setBlock(worldPosition, state.setValue(ChocolateGrinderBlock.TRAY, tray), Block.UPDATE_ALL);
        }
        progress = 0;
        setChanged();
        return tray;
    }

    /** What turning the wheels did. */
    public enum Grind {
        /** Nothing between the wheels. */
        NO_BEANS,
        /** Nothing this tray makes from what's in it. */
        NO_RECIPE,
        /** Not enough beans for a batch. */
        NOT_ENOUGH,
        /** The batch needs a sweetener, and there's none (or the wrong one). */
        NO_SWEETENER,
        /** The batch needs milk, and there isn't enough. */
        NO_MILK,
        /** The tray (or the cocoa butter dish) has no room for another batch, or holds something else. */
        FULL,
        /** The wheels turned, and the batch is further along. */
        TURNED,
        /** The batch is ground and made. */
        GROUND
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ChocolateGrinderBlockEntity grinder) {
        if (++grinder.clock >= INTERVAL) {
            grinder.clock = 0;
            grinder.drive = MillPower.at(level, pos);
            grinder.power = grinder.drive.speed();
            grinder.showGrinding(grinder.power > 0.0F && grinder.ready() == Grind.TURNED);
        }
        if (grinder.power > 0.0F) {
            grinder.grind(grinder.power);
        }
    }

    /** Turns the crank by hand: a right-click's worth. */
    public Grind turnByHand() {
        Grind result = grind(handTurn());
        if (result == Grind.TURNED && level != null) {
            level.playSound(null, worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.4F, 0.9F);
        }
        return result;
    }

    /** How many hand turns the current batch has had, for telling the player. */
    public int handTurnsDone() {
        return Mth.clamp(Math.round(progress / handTurn()), 0, handTurns());
    }

    /** Whether there's a batch to grind and room for it: {@link Grind#TURNED} if so. */
    public Grind ready() {
        if (getBeans().isEmpty()) {
            return Grind.NO_BEANS;
        }
        Optional<RecipeHolder<ChocolateGrindingRecipe>> found = recipe();
        if (found.isEmpty()) {
            return Grind.NO_RECIPE;
        }
        ChocolateGrindingRecipe recipe = found.get().value();
        ChocolateGrindingRecipe.Input input = input();
        if (!recipe.enoughFor(input)) {
            return Grind.NOT_ENOUGH;
        }
        if (recipe.sweetener().isPresent() && !recipe.sweetener().get().test(getSweetener())) {
            return Grind.NO_SWEETENER;
        }
        if (milk < recipe.milk()) {
            return Grind.NO_MILK;
        }
        boolean fits = fits(OUTPUT, recipe.assemble(input, level.registryAccess())) && fits(BUTTER, recipe.byproduct());
        return fits ? Grind.TURNED : Grind.FULL;
    }

    /** Turns the wheels {@code amount} ticks' worth at full speed, and makes a batch once they have turned enough. */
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
        ChocolateGrindingRecipe recipe = recipe().orElseThrow().value();
        ItemStack made = recipe.assemble(input(), level.registryAccess());
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, getBeans().copyWithCount(1)),
                    worldPosition.getX() + 0.5, worldPosition.getY() + 0.8, worldPosition.getZ() + 0.5, 6, 0.2, 0.05, 0.2, 0.02);
        }
        items.extractItem(BEANS, recipe.count(), false);
        if (recipe.sweetener().isPresent()) {
            items.extractItem(SWEETENER, 1, false);
        }
        milk -= recipe.milk();
        items.insertItem(OUTPUT, made, false);
        if (!recipe.byproduct().isEmpty()) {
            items.insertItem(BUTTER, recipe.byproduct().copy(), false);
        }
        progress = 0;
        if (level != null) {
            level.playSound(null, worldPosition, recipe.tray() == GrinderTray.BARS ? SoundEvents.HONEY_BLOCK_PLACE : SoundEvents.SAND_PLACE,
                    SoundSource.BLOCKS, 0.7F, 1.1F);
        }
        return Grind.GROUND;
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

    /** Shows a little cocoa dust while a windmill or water wheel turns it. */
    private void showGrinding(boolean grinding) {
        BlockState state = getBlockState();
        if (level != null && state.hasProperty(ChocolateGrinderBlock.GRINDING) && state.getValue(ChocolateGrinderBlock.GRINDING) != grinding) {
            level.setBlock(worldPosition, state.setValue(ChocolateGrinderBlock.GRINDING, grinding), Block.UPDATE_CLIENTS);
        }
    }

    /** Shows what's between the wheels (dark cocoa or pale butter) and what's waiting in the tray. */
    private void showContents() {
        BlockState state = getBlockState();
        if (level == null || level.isClientSide() || !state.hasProperty(ChocolateGrinderBlock.MASS)) {
            return;
        }
        ItemStack beans = getBeans();
        ChocolateGrinderBlock.Mass mass = beans.isEmpty() ? ChocolateGrinderBlock.Mass.NONE
                : beans.is(ChocolateMaking.ROASTED_COCOA) ? ChocolateGrinderBlock.Mass.DARK : ChocolateGrinderBlock.Mass.WHITE;
        ChocolateGrinderBlock.Fill fill = ChocolateGrinderBlock.Fill.of(getOutput());
        if (state.getValue(ChocolateGrinderBlock.MASS) != mass || state.getValue(ChocolateGrinderBlock.FILL) != fill) {
            level.setBlock(worldPosition, state.setValue(ChocolateGrinderBlock.MASS, mass).setValue(ChocolateGrinderBlock.FILL, fill),
                    Block.UPDATE_CLIENTS);
        }
    }

    /** The Chocolate Grinder a windmill at {@code pos} turns, down its column of Mill Shafts, or null. */
    @Nullable
    public static ChocolateGrinderBlockEntity grinderBelow(Level level, BlockPos pos) {
        return MillPower.atEndOfShafts(level, pos, Direction.DOWN) instanceof ChocolateGrinderBlockEntity grinder ? grinder : null;
    }

    /** Everything in it, for dropping when it's broken. The milk is lost. */
    public List<ItemStack> contents() {
        return List.of(getBeans(), getSweetener(), getOutput(), getButter());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putInt("Milk", milk);
        tag.putFloat("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
        milk = Mth.clamp(tag.getInt("Milk"), 0, MILK_CAPACITY);
        progress = tag.getFloat("Progress");
    }

    /** Beans and sweetener go in, what it made and the cocoa butter come out; never the other way round. */
    private final class AutomationHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 4;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return slot == BEANS || slot == SWEETENER ? items.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == OUTPUT || slot == BUTTER ? items.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return (slot == BEANS || slot == SWEETENER) && items.isItemValid(slot, stack);
        }
    }
}
