package io.github.reiko45.reikosfarming.soy;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.mill.MillPower;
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
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * The soybeans, coagulant and water in a Tofu Press, and what it has made. The millstone turns by hand, or by a Windmill on
 * Mill Shafts above or a Water Wheel beside (see {@link MillPower}): once it has turned {@code tofuPressTime} ticks' worth at
 * full speed it grinds one batch (as many beans and as much water as its {@link TofuPressingRecipe} asks for) and pours it
 * into the {@link TofuMold} fitted, which makes it Soy Milk, Silken Tofu or Firm Tofu. Every batch leaves okara.
 */
public class TofuPressBlockEntity extends BlockEntity {
    public static final int BEANS = 0;
    public static final int COAGULANT = 1;
    public static final int OUTPUT = 2;
    public static final int OKARA = 3;
    /** The water a press holds: a bucket. */
    public static final int CAPACITY = 1000;
    /** What a water bottle pours in. */
    public static final int BOTTLE = 250;
    private static final int MAX_COAGULANT = 16;
    private static final int INTERVAL = 20;
    /** Water drawn from a pipe or tank beside it, a second. */
    private static final int PULL_PER_SECOND = 250;

    private final ItemStackHandler items = new ItemStackHandler(4) {
        @Override
        public int getSlotLimit(int slot) {
            return slot == COAGULANT ? MAX_COAGULANT : 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case BEANS -> isBean(stack);
                case COAGULANT -> isCoagulant(stack);
                default -> true;
            };
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (slot == OUTPUT) {
                showContent();
            }
        }
    };
    private final IItemHandler automation = new AutomationHandler();
    private final IFluidHandler fluidHandler = new WaterHandler();
    private int water;
    /** How far the current batch is ground, in ticks of grinding at full speed. */
    private float progress;
    /** How fast the windmill above or a water wheel beside turns the millstone, measured once a second. */
    private float power;
    /** What turns the millstone, as last looked at. */
    private MillPower.Power drive = MillPower.Power.NONE;
    private int clock;

    public TofuPressBlockEntity(BlockPos pos, BlockState state) {
        super(SoyFoods.TOFU_PRESS_BLOCK_ENTITY.get(), pos, state);
    }

    /** Hoppers put beans and coagulant in from any side and take what it made and the okara out. */
    public IItemHandler getItemHandler() {
        return automation;
    }

    /** Pipes and tanks pour water in; none comes out. */
    public IFluidHandler getFluidHandler() {
        return fluidHandler;
    }

    public ItemStack getBeans() {
        return items.getStackInSlot(BEANS);
    }

    public ItemStack getCoagulant() {
        return items.getStackInSlot(COAGULANT);
    }

    public ItemStack getOutput() {
        return items.getStackInSlot(OUTPUT);
    }

    public ItemStack getOkara() {
        return items.getStackInSlot(OKARA);
    }

    public int getWater() {
        return water;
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

    /** The mold fitted under the spout. */
    public TofuMold getMold() {
        BlockState state = getBlockState();
        return state.hasProperty(TofuPressBlock.MOLD) ? state.getValue(TofuPressBlock.MOLD) : TofuMold.NONE;
    }

    public static int pressTime() {
        return Math.max(1, Config.TOFU_PRESS_TIME.get());
    }

    public static int handTurns() {
        return Math.max(1, Config.TOFU_PRESS_HAND_TURNS.get());
    }

    /** How much grinding a right-click on the crank adds. */
    public static float handTurn() {
        return (float) pressTime() / handTurns();
    }

    private TofuPressingRecipe.Input input() {
        return new TofuPressingRecipe.Input(getBeans(), getCoagulant(), getMold());
    }

    /**
     * The recipe for the beans with the mold fitted now, if there is one: one whose coagulant is in the press if it has
     * one, otherwise one that takes the beans with that mold whatever the coagulant (so the press can say it needs one).
     */
    public Optional<RecipeHolder<TofuPressingRecipe>> recipe() {
        if (level == null || getBeans().isEmpty()) {
            return Optional.empty();
        }
        TofuPressingRecipe.Input input = input();
        RecipeHolder<TofuPressingRecipe> taker = null;
        for (RecipeHolder<TofuPressingRecipe> holder : level.getRecipeManager().getAllRecipesFor(SoyFoods.TOFU_PRESSING_TYPE.get())) {
            if (holder.value().matches(input, level)) {
                return Optional.of(holder);
            }
            if (taker == null && holder.value().takes(input)) {
                taker = holder;
            }
        }
        return Optional.ofNullable(taker);
    }

    /** Whether {@code stack} is the beans to some press recipe. */
    public boolean isBean(ItemStack stack) {
        return anyRecipe(stack, TofuPressingRecipe::ingredient);
    }

    /** Whether {@code stack} is the coagulant to some press recipe. */
    public boolean isCoagulant(ItemStack stack) {
        return anyRecipe(stack, recipe -> recipe.coagulant().orElse(Ingredient.EMPTY));
    }

    private boolean anyRecipe(ItemStack stack, Function<TofuPressingRecipe, Ingredient> part) {
        if (level == null || stack.isEmpty()) {
            return false;
        }
        for (RecipeHolder<TofuPressingRecipe> holder : level.getRecipeManager().getAllRecipesFor(SoyFoods.TOFU_PRESSING_TYPE.get())) {
            Ingredient ingredient = part.apply(holder.value());
            if (!ingredient.isEmpty() && ingredient.test(stack)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Puts as much of {@code stack} in as fits: beans in the hopper, coagulant in its cup. Doesn't change {@code stack}:
     * returns how many were taken.
     */
    public int add(ItemStack stack) {
        int slot = isBean(stack) ? BEANS : isCoagulant(stack) ? COAGULANT : -1;
        if (slot < 0) {
            return 0;
        }
        ItemStack left = items.insertItem(slot, stack.copy(), false);
        return stack.getCount() - left.getCount();
    }

    /** Pours in {@code amount} of water. False if it's already full. */
    public boolean addWater(int amount) {
        if (water >= CAPACITY) {
            return false;
        }
        water = Math.min(CAPACITY, water + amount);
        setChanged();
        return true;
    }

    /** Takes out what it made, or if there's none, the okara. */
    public ItemStack takeOutput() {
        int slot = getOutput().isEmpty() ? OKARA : OUTPUT;
        return items.extractItem(slot, items.getStackInSlot(slot).getCount(), false);
    }

    /** Fits the next mold under the spout, and starts the batch over. Returns the mold now fitted. */
    public TofuMold swapMold() {
        TofuMold mold = getMold().next();
        BlockState state = getBlockState();
        if (level != null && state.hasProperty(TofuPressBlock.MOLD)) {
            level.setBlock(worldPosition, state.setValue(TofuPressBlock.MOLD, mold), Block.UPDATE_ALL);
        }
        progress = 0;
        setChanged();
        return mold;
    }

    /** What turning the millstone did. */
    public enum Press {
        /** No beans in it. */
        NO_BEANS,
        /** Nothing this mold makes from those beans. */
        NO_RECIPE,
        /** Not enough beans for a batch. */
        NOT_ENOUGH,
        /** This mold sets tofu, and there's no coagulant (or the wrong one) in the press. */
        NO_COAGULANT,
        /** Not enough water for a batch. */
        NO_WATER,
        /** The tray has no room for another batch, or holds something else. */
        FULL,
        /** The millstone turned, and the batch is further along. */
        TURNED,
        /** The batch is ground and made. */
        PRESSED
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TofuPressBlockEntity press) {
        if (++press.clock >= INTERVAL) {
            press.clock = 0;
            press.drive = MillPower.at(level, pos);
            press.power = press.drive.speed();
            press.drawWater();
            press.showPressing(press.power > 0.0F && press.ready() == Press.TURNED);
        }
        if (press.power > 0.0F) {
            press.press(press.power);
        }
    }

    /** Turns the crank by hand: a right-click's worth. */
    public Press turnByHand() {
        Press result = press(handTurn());
        if (result == Press.TURNED && level != null) {
            level.playSound(null, worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.4F, 1.2F);
        }
        return result;
    }

    /** How many hand turns the current batch has had, for telling the player. */
    public int handTurnsDone() {
        return Mth.clamp(Math.round(progress / handTurn()), 0, handTurns());
    }

    /** Whether there's a batch to grind and room for it: {@link Press#TURNED} if so. */
    public Press ready() {
        if (getBeans().isEmpty()) {
            return Press.NO_BEANS;
        }
        Optional<RecipeHolder<TofuPressingRecipe>> found = recipe();
        if (found.isEmpty()) {
            return Press.NO_RECIPE;
        }
        TofuPressingRecipe recipe = found.get().value();
        TofuPressingRecipe.Input input = input();
        if (getBeans().getCount() < recipe.count()) {
            return Press.NOT_ENOUGH;
        }
        if (!recipe.matches(input, level) || !recipe.enoughFor(input)) {
            return Press.NO_COAGULANT;
        }
        if (water < recipe.water()) {
            return Press.NO_WATER;
        }
        boolean fits = fits(OUTPUT, recipe.assemble(input, level.registryAccess())) && fits(OKARA, recipe.byproduct());
        return fits ? Press.TURNED : Press.FULL;
    }

    /** Turns the millstone {@code amount} ticks' worth at full speed, and makes a batch once it has turned enough. */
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
        TofuPressingRecipe recipe = recipe().orElseThrow().value();
        ItemStack made = recipe.assemble(input(), level.registryAccess());
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, getBeans().copyWithCount(1)),
                    worldPosition.getX() + 0.5, worldPosition.getY() + 0.9, worldPosition.getZ() + 0.5, 6, 0.2, 0.05, 0.2, 0.02);
        }
        items.extractItem(BEANS, recipe.count(), false);
        if (recipe.coagulant().isPresent()) {
            items.extractItem(COAGULANT, 1, false);
        }
        water -= recipe.water();
        items.insertItem(OUTPUT, made, false);
        if (!recipe.byproduct().isEmpty()) {
            items.insertItem(OKARA, recipe.byproduct().copy(), false);
        }
        progress = 0;
        if (level != null) {
            level.playSound(null, worldPosition, recipe.mold() == TofuMold.FIRM ? SoundEvents.WOOD_PLACE : SoundEvents.BUCKET_EMPTY,
                    SoundSource.BLOCKS, 0.6F, 1.1F);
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

    /** Tops the water up from pipes and tanks beside and under the press. */
    private void drawWater() {
        if (level == null || water >= CAPACITY) {
            return;
        }
        for (Direction side : Direction.values()) {
            if (side == Direction.UP) {
                continue;
            }
            BlockPos next = worldPosition.relative(side);
            if (!level.isLoaded(next)) {
                continue;
            }
            IFluidHandler source = level.getCapability(Capabilities.FluidHandler.BLOCK, next, side.getOpposite());
            if (source == null || source instanceof WaterHandler) {
                continue;
            }
            int room = Math.min(PULL_PER_SECOND, CAPACITY - water);
            FluidStack drawn = source.drain(new FluidStack(Fluids.WATER, room), IFluidHandler.FluidAction.EXECUTE);
            if (!drawn.isEmpty() && drawn.getFluid().isSame(Fluids.WATER)) {
                water += drawn.getAmount();
                setChanged();
                return; // one source a second is plenty
            }
        }
    }

    /** Shows whey dripping while a windmill or water wheel turns it. */
    private void showPressing(boolean pressing) {
        BlockState state = getBlockState();
        if (level != null && state.hasProperty(TofuPressBlock.PRESSING) && state.getValue(TofuPressBlock.PRESSING) != pressing) {
            level.setBlock(worldPosition, state.setValue(TofuPressBlock.PRESSING, pressing), Block.UPDATE_CLIENTS);
        }
    }

    /** Shows what it made, soy milk or tofu, in the box under the spout. */
    private void showContent() {
        BlockState state = getBlockState();
        if (level == null || level.isClientSide() || !state.hasProperty(TofuPressBlock.CONTENT)) {
            return;
        }
        ItemStack output = getOutput();
        TofuPressBlock.Content content = output.isEmpty() ? TofuPressBlock.Content.NONE
                : output.is(SoyFoods.SOY_MILK_TAG) ? TofuPressBlock.Content.MILK : TofuPressBlock.Content.TOFU;
        if (state.getValue(TofuPressBlock.CONTENT) != content) {
            level.setBlock(worldPosition, state.setValue(TofuPressBlock.CONTENT, content), Block.UPDATE_CLIENTS);
        }
    }

    /** The Tofu Press a windmill at {@code pos} turns, down its column of Mill Shafts, or null. */
    @Nullable
    public static TofuPressBlockEntity pressBelow(Level level, BlockPos pos) {
        return MillPower.atEndOfShafts(level, pos, Direction.DOWN) instanceof TofuPressBlockEntity press ? press : null;
    }

    /** Everything in it, for dropping when it's broken. The water is lost. */
    public List<ItemStack> contents() {
        return List.of(getBeans(), getCoagulant(), getOutput(), getOkara());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putInt("Water", water);
        tag.putFloat("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
        water = Mth.clamp(tag.getInt("Water"), 0, CAPACITY);
        progress = tag.getFloat("Progress");
    }

    /** Beans and coagulant go in, what it made and the okara come out; never the other way round. */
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
            return slot == BEANS || slot == COAGULANT ? items.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == OUTPUT || slot == OKARA ? items.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return (slot == BEANS || slot == COAGULANT) && items.isItemValid(slot, stack);
        }
    }

    /** Water pours in, up to a bucket; nothing comes out. */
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
                water += filled;
                setChanged();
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
