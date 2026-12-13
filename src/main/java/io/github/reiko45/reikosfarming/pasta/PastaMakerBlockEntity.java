package io.github.reiko45.reikosfarming.pasta;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.mill.MillPower;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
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
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * The flour and eggs in a Pasta Maker, and the pasta it has cut. The rollers turn by hand, or by a Windmill on Mill Shafts
 * above or a Water Wheel beside (see {@link MillPower}): once they have turned {@code pastaMakerTime} ticks' worth at full
 * speed they roll one batch (as much flour and egg as its {@link PastaMakingRecipe} asks for) and cut it with the fitted
 * {@link PastaCutter}.
 */
public class PastaMakerBlockEntity extends BlockEntity {
    public static final int FLOUR = 0;
    public static final int EGG = 1;
    public static final int OUTPUT = 2;
    private static final int INTERVAL = 20;

    private final RecipeManager.CachedCheck<PastaMakingRecipe.Input, PastaMakingRecipe> recipes =
            RecipeManager.createCheck(PastaMaking.PASTA_MAKING_TYPE.get());
    private final ItemStackHandler items = new ItemStackHandler(3) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case FLOUR -> isFlour(stack);
                case EGG -> isEgg(stack);
                default -> true;
            };
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (slot == OUTPUT) {
                showPasta();
            }
        }
    };
    private final IItemHandler automation = new AutomationHandler();
    /** How far the current batch is rolled, in ticks of rolling at full speed. */
    private float progress;
    /** How fast the windmill above or a water wheel beside turns the rollers, measured once a second. */
    private float power;
    /** What turns the rollers, as last looked at. */
    private MillPower.Power drive = MillPower.Power.NONE;
    private int clock;

    public PastaMakerBlockEntity(BlockPos pos, BlockState state) {
        super(PastaMaking.PASTA_MAKER_BLOCK_ENTITY.get(), pos, state);
    }

    /** Hoppers put flour and eggs in from any side and take the pasta out. */
    public IItemHandler getItemHandler() {
        return automation;
    }

    public ItemStack getFlour() {
        return items.getStackInSlot(FLOUR);
    }

    public ItemStack getEggs() {
        return items.getStackInSlot(EGG);
    }

    public ItemStack getOutput() {
        return items.getStackInSlot(OUTPUT);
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

    /** The cutter fitted to the rollers. */
    public PastaCutter getCutter() {
        BlockState state = getBlockState();
        return state.hasProperty(PastaMakerBlock.CUTTER) ? state.getValue(PastaMakerBlock.CUTTER) : PastaCutter.PASTA;
    }

    public static int rollTime() {
        return Math.max(1, Config.PASTA_MAKER_TIME.get());
    }

    public static int handTurns() {
        return Math.max(1, Config.PASTA_MAKER_HAND_TURNS.get());
    }

    /** How much rolling a right-click on the crank adds. */
    public static float handTurn() {
        return (float) rollTime() / handTurns();
    }

    private PastaMakingRecipe.Input input() {
        return new PastaMakingRecipe.Input(getFlour(), getEggs(), getCutter());
    }

    /** The recipe for what's in the maker with the cutter fitted now, if there is one. */
    public Optional<RecipeHolder<PastaMakingRecipe>> recipe() {
        if (level == null || getFlour().isEmpty() || getEggs().isEmpty()) {
            return Optional.empty();
        }
        return recipes.getRecipeFor(input(), level);
    }

    /** Whether {@code stack} is flour to some pasta recipe. */
    public boolean isFlour(ItemStack stack) {
        return anyRecipe(stack, PastaMakingRecipe::flour);
    }

    /** Whether {@code stack} is the egg to some pasta recipe. */
    public boolean isEgg(ItemStack stack) {
        return anyRecipe(stack, PastaMakingRecipe::egg);
    }

    private boolean anyRecipe(ItemStack stack, Function<PastaMakingRecipe, Ingredient> part) {
        if (level == null || stack.isEmpty()) {
            return false;
        }
        for (RecipeHolder<PastaMakingRecipe> holder : level.getRecipeManager().getAllRecipesFor(PastaMaking.PASTA_MAKING_TYPE.get())) {
            if (part.apply(holder.value()).test(stack)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Puts as much of {@code stack} in as fits: flour in the flour hopper, eggs in the egg cup. Doesn't change {@code stack}:
     * returns how many were taken.
     */
    public int add(ItemStack stack) {
        int slot = isFlour(stack) ? FLOUR : isEgg(stack) ? EGG : -1;
        if (slot < 0) {
            return 0;
        }
        ItemStack left = items.insertItem(slot, stack.copy(), false);
        return stack.getCount() - left.getCount();
    }

    /** Takes the pasta out. */
    public ItemStack takeOutput() {
        return items.extractItem(OUTPUT, getOutput().getCount(), false);
    }

    /** Swaps the cutter for the other one, and starts the batch over. Returns the cutter now fitted. */
    public PastaCutter swapCutter() {
        PastaCutter cutter = getCutter().next();
        BlockState state = getBlockState();
        if (level != null && state.hasProperty(PastaMakerBlock.CUTTER)) {
            level.setBlock(worldPosition, state.setValue(PastaMakerBlock.CUTTER, cutter), Block.UPDATE_ALL);
        }
        progress = 0;
        setChanged();
        return cutter;
    }

    /** What turning the crank did. */
    public enum Roll {
        /** No flour in it. */
        NO_FLOUR,
        /** No eggs in it. */
        NO_EGG,
        /** Nothing this cutter makes from that flour and egg. */
        NO_RECIPE,
        /** Not enough flour or eggs for a batch. */
        NOT_ENOUGH,
        /** The tray has no room for another batch, or holds the other pasta. */
        FULL,
        /** The rollers turned, and the batch is further along. */
        TURNED,
        /** The batch is rolled and cut. */
        MADE
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PastaMakerBlockEntity maker) {
        if (++maker.clock >= INTERVAL) {
            maker.clock = 0;
            maker.drive = MillPower.at(level, pos);
            maker.power = maker.drive.speed();
        }
        if (maker.power > 0.0F) {
            maker.roll(maker.power);
        }
    }

    /** Turns the crank by hand: a right-click's worth. */
    public Roll turnByHand() {
        Roll result = roll(handTurn());
        if (result == Roll.TURNED && level != null) {
            level.playSound(null, worldPosition, SoundEvents.CHAIN_STEP, SoundSource.BLOCKS, 0.6F, 1.4F);
        }
        return result;
    }

    /** How many hand turns the current batch has had, for telling the player. */
    public int handTurnsDone() {
        return Mth.clamp(Math.round(progress / handTurn()), 0, handTurns());
    }

    /** Whether there's a batch to roll and room for it: {@link Roll#TURNED} if so. */
    public Roll ready() {
        if (getFlour().isEmpty()) {
            return Roll.NO_FLOUR;
        }
        if (getEggs().isEmpty()) {
            return Roll.NO_EGG;
        }
        Optional<RecipeHolder<PastaMakingRecipe>> found = recipe();
        if (found.isEmpty()) {
            return Roll.NO_RECIPE;
        }
        PastaMakingRecipe recipe = found.get().value();
        if (!recipe.enoughFor(input())) {
            return Roll.NOT_ENOUGH;
        }
        return fits(recipe.assemble(input(), level.registryAccess())) ? Roll.TURNED : Roll.FULL;
    }

    /** Turns the rollers {@code amount} ticks' worth at full speed, and cuts a batch once they have turned enough. */
    public Roll roll(float amount) {
        Roll ready = ready();
        if (ready != Roll.TURNED) {
            if (progress != 0) {
                progress = 0;
                setChanged();
            }
            return ready;
        }
        progress += amount;
        setChanged();
        if (progress < rollTime()) {
            return Roll.TURNED;
        }
        PastaMakingRecipe recipe = recipe().orElseThrow().value();
        ItemStack pasta = recipe.assemble(input(), level.registryAccess());
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, getFlour().copyWithCount(1)),
                    worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, 6, 0.2, 0.1, 0.2, 0.02);
        }
        items.extractItem(FLOUR, recipe.flourCount(), false);
        items.extractItem(EGG, recipe.eggCount(), false);
        items.insertItem(OUTPUT, pasta, false);
        progress = 0;
        if (level != null) {
            level.playSound(null, worldPosition, SoundEvents.SHEEP_SHEAR, SoundSource.BLOCKS, 0.5F, 1.3F);
        }
        return Roll.MADE;
    }

    /** Whether {@code result} fits in the tray with what's already there. */
    private boolean fits(ItemStack result) {
        if (result.isEmpty()) {
            return true;
        }
        ItemStack there = getOutput();
        return there.isEmpty()
                || ItemStack.isSameItemSameComponents(there, result) && there.getCount() + result.getCount() <= there.getMaxStackSize();
    }

    /** Shows pasta hanging from the rollers while there's some in the tray. */
    private void showPasta() {
        BlockState state = getBlockState();
        boolean filled = !getOutput().isEmpty();
        if (level != null && !level.isClientSide() && state.hasProperty(PastaMakerBlock.FILLED) && state.getValue(PastaMakerBlock.FILLED) != filled) {
            level.setBlock(worldPosition, state.setValue(PastaMakerBlock.FILLED, filled), Block.UPDATE_CLIENTS);
        }
    }

    /** Everything in it, for dropping when it's broken. */
    public List<ItemStack> contents() {
        return List.of(getFlour(), getEggs(), getOutput());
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

    /** Flour and eggs go in, pasta comes out; never the other way round. */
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
            return slot == OUTPUT ? stack : items.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == OUTPUT ? items.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot != OUTPUT && items.isItemValid(slot, stack);
        }
    }
}
