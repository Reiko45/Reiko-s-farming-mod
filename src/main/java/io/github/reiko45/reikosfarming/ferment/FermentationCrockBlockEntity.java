package io.github.reiko45.reikosfarming.ferment;

import io.github.reiko45.reikosfarming.cellar.RootCellars;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.caskwood.CaskWoods;
import io.github.reiko45.reikosfarming.dairy.CulturedDairy;
import io.github.reiko45.reikosfarming.drinks.DrinkQuality;
import io.github.reiko45.reikosfarming.mushroom.MushroomCropBlock;
import io.github.reiko45.reikosfarming.tavern.RareYeast;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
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
 * What's in a Fermentation Crock: up to {@code crockCapacity} of one ingredient, a seasoning, and
 * brine. While there's something that ferments (and the brine it needs) the crock wears its lid;
 * once the {@link FermentingRecipe}'s time has passed (half that in a dark cellar) the whole batch
 * has turned, and stays in the crock until it's taken out.
 *
 * <p>Most seasonings are used up by the batch; a living culture (a {@link FermentingRecipe#culture()} recipe's, like a
 * Kombucha Mother) stays, and grows another.
 *
 * <p>A {@link RareYeast rare yeast} from the Barkeep can be pitched into a batch it suits: the batch
 * ferments faster, and turns into something a quality step or two better. The yeast is used up when
 * the batch is done, and comes back out if the batch is taken out before then.
 */
public class FermentationCrockBlockEntity extends BlockEntity {
    public static final int CONTENTS = 0;
    public static final int SEASONING = 1;
    /** A bucket of water: what the crock holds, and the brine a batch of vegetables takes. */
    public static final int BRINE = 1000;
    /** What a water bottle pours in. */
    public static final int BOTTLE = 250;
    private static final int MAX_SEASONING = 16;
    private static final int INTERVAL = 20;
    /** Water drawn from a pipe or tank beside it, a second. */
    private static final int PULL_PER_SECOND = 250;

    private final ItemStackHandler items = new ItemStackHandler(2) {
        @Override
        public int getSlotLimit(int slot) {
            return slot == SEASONING ? MAX_SEASONING : 64;
        }

        @Override
        protected void onContentsChanged(int slot) {
            if (slot == CONTENTS && getStackInSlot(CONTENTS).isEmpty()) {
                finished = false;
                progress = 0;
            }
            changed();
        }
    };
    private final IItemHandler automation = new AutomationHandler();
    private final IFluidHandler fluidHandler = new WaterHandler();
    private int water;
    /** Ticks the batch has fermented, sped up in a cellar. */
    private float progress;
    /** Whether the contents are what the batch fermented into, waiting to be taken out. */
    private boolean finished;
    /** The rare yeast pitched into this batch, if any. */
    @Nullable
    private RareYeast yeast;
    private int clock;

    public FermentationCrockBlockEntity(BlockPos pos, BlockState state) {
        super(Fermentation.CROCK_BLOCK_ENTITY.get(), pos, state);
    }

    public IItemHandler getItemHandler() {
        return automation;
    }

    public IFluidHandler getFluidHandler() {
        return fluidHandler;
    }

    public ItemStack getContents() {
        return items.getStackInSlot(CONTENTS);
    }

    public ItemStack getSeasoning() {
        return items.getStackInSlot(SEASONING);
    }

    public int getWater() {
        return water;
    }

    public float getProgress() {
        return progress;
    }

    public boolean isFinished() {
        return finished;
    }

    /** The rare yeast pitched into the batch, or null for none. */
    @Nullable
    public RareYeast getYeast() {
        return yeast;
    }

    public static int capacity() {
        return Config.CROCK_CAPACITY.get();
    }

    // --- Recipes

    private List<RecipeHolder<FermentingRecipe>> allRecipes() {
        return level == null ? List.of() : level.getRecipeManager().getAllRecipesFor(Fermentation.FERMENTING_TYPE.get());
    }

    /** The recipe for {@code ingredient} with {@code seasoning}: a seasoned one if the seasoning fits one, else a plain one. */
    public Optional<FermentingRecipe> recipeFor(ItemStack ingredient, ItemStack seasoning) {
        if (ingredient.isEmpty()) {
            return Optional.empty();
        }
        FermentingRecipe.Input input = new FermentingRecipe.Input(ingredient, seasoning);
        FermentingRecipe plain = null;
        for (RecipeHolder<FermentingRecipe> holder : allRecipes()) {
            FermentingRecipe recipe = holder.value();
            if (!recipe.matches(input, level)) {
                continue;
            }
            if (recipe.seasoning().isPresent()) {
                return Optional.of(recipe);
            }
            if (plain == null) {
                plain = recipe;
            }
        }
        return Optional.ofNullable(plain);
    }

    /** What the crock is fermenting now, if anything. */
    public Optional<FermentingRecipe> currentRecipe() {
        return finished ? Optional.empty() : recipeFor(getContents(), getSeasoning());
    }

    /** Whether {@code stack} ferments in a crock (with the right seasoning or brine). */
    public boolean ferments(ItemStack stack) {
        return !stack.isEmpty() && allRecipes().stream().anyMatch(holder -> holder.value().ingredient().test(stack));
    }

    /** Whether {@code stack} seasons something in a crock. */
    public boolean seasons(ItemStack stack) {
        return !stack.isEmpty() && allRecipes().stream()
                .anyMatch(holder -> holder.value().seasoning().map(seasoning -> seasoning.test(stack)).orElse(false));
    }

    // --- Filling and emptying

    /**
     * Puts as much of {@code stack} in as fits: an ingredient that ferments, the same kind as what's
     * there, up to {@code crockCapacity}, and not once a batch is done. Starts the batch over.
     * Doesn't change {@code stack}: returns how many were taken.
     */
    public int addIngredient(ItemStack stack, boolean simulate) {
        ItemStack contents = getContents();
        if (finished || !ferments(stack) || !contents.isEmpty() && !ItemStack.isSameItemSameComponents(contents, stack)) {
            return 0;
        }
        int taken = Math.min(stack.getCount(), capacity() - contents.getCount());
        if (taken <= 0) {
            return 0;
        }
        if (!simulate) {
            items.setStackInSlot(CONTENTS, stack.copyWithCount(contents.getCount() + taken));
            progress = 0;
            changed();
        }
        return taken;
    }

    /** Puts as much of {@code stack} in as a seasoning as fits. Doesn't change {@code stack}: returns how many were taken. */
    public int addSeasoning(ItemStack stack, boolean simulate) {
        if (!seasons(stack)) {
            return 0;
        }
        ItemStack left = items.insertItem(SEASONING, stack.copy(), simulate);
        return stack.getCount() - left.getCount();
    }

    /** Pours in {@code amount} mB of water, if there's room for all of it. */
    public boolean addWater(int amount) {
        if (water + amount > BRINE) {
            return false;
        }
        water += amount;
        changed();
        return true;
    }

    /** Fills the crock with brine, however much was in it. False if it was already full. */
    public boolean fillWithWater() {
        if (water >= BRINE) {
            return false;
        }
        water = BRINE;
        changed();
        return true;
    }

    /** Takes out what the batch fermented into. Empty while it's still fermenting. */
    public ItemStack takeResults() {
        if (!finished) {
            return ItemStack.EMPTY;
        }
        return items.extractItem(CONTENTS, getContents().getCount(), false);
    }

    /** Takes out everything: what's fermenting (or fermented) and the seasoning. The brine stays. */
    public List<ItemStack> takeAll() {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot : new int[] {CONTENTS, SEASONING}) {
            ItemStack stack = items.extractItem(slot, items.getStackInSlot(slot).getCount(), false);
            if (!stack.isEmpty()) {
                taken.add(stack);
            }
        }
        ItemStack yeastBack = takeYeast();
        if (!yeastBack.isEmpty()) {
            taken.add(yeastBack);
        }
        progress = 0;
        finished = false;
        changed();
        return taken;
    }

    // --- Rare yeasts

    /**
     * Pitches {@code rareYeast} into the batch, if there is one fermenting that it suits and none was pitched yet. The caller
     * takes the yeast from the player when it {@link RareYeast.Pitch#PITCHED went in}.
     */
    public RareYeast.Pitch pitchYeast(RareYeast rareYeast) {
        Optional<FermentingRecipe> recipe = currentRecipe();
        if (recipe.isEmpty()) {
            return RareYeast.Pitch.NOTHING_FERMENTING;
        }
        if (yeast != null) {
            return RareYeast.Pitch.ALREADY;
        }
        if (!rareYeast.suitsCrock(recipe.get().result())) {
            return RareYeast.Pitch.WRONG_BATCH;
        }
        yeast = rareYeast;
        changed();
        return RareYeast.Pitch.PITCHED;
    }

    /** Takes back the rare yeast pitched into a batch that hasn't finished: its item, or empty if there's none. */
    private ItemStack takeYeast() {
        if (yeast == null) {
            return ItemStack.EMPTY;
        }
        ItemStack back = new ItemStack(yeast.item());
        yeast = null;
        return back;
    }

    /** Whether the rare yeast in the crock (if any) works on what {@code recipe} makes. */
    private boolean yeastWorks(FermentingRecipe recipe) {
        return yeast != null && yeast.suitsCrock(recipe.result());
    }

    // --- Fermenting

    /** How the crock is doing, for its look and for telling the player. */
    public enum Status {
        /** Nothing in it. */
        EMPTY,
        /** Brine and no vegetables yet. */
        BRINE,
        /** Vegetables that need brine, and not enough water. */
        NEEDS_BRINE,
        /** Something that ferments only somewhere warm (milk into yogurt), somewhere cool. It waits where it got to. */
        NEEDS_WARMTH,
        /** Something that doesn't ferment as it is (a seasoning without its vegetable, say). */
        WAITING,
        FERMENTING,
        /** The batch is done. */
        READY
    }

    public Status status() {
        if (finished) {
            return Status.READY;
        }
        Optional<FermentingRecipe> recipe = currentRecipe();
        if (recipe.isPresent()) {
            if (recipe.get().brine() && water < BRINE) {
                return Status.NEEDS_BRINE;
            }
            return needsWarmth(recipe.get()) && !isWarm() ? Status.NEEDS_WARMTH : Status.FERMENTING;
        }
        if (!getContents().isEmpty() || !getSeasoning().isEmpty()) {
            return Status.WAITING;
        }
        return water > 0 ? Status.BRINE : Status.EMPTY;
    }

    /** How far the batch is, from 0 to 1. */
    public float fraction() {
        return finished ? 1.0F : currentRecipe().map(recipe -> Mth.clamp(progress / recipe.time(), 0.0F, 1.0F)).orElse(0.0F);
    }

    /** Whether it's dark enough here to count as a cellar. Daylight always counts as bright. */
    public boolean inCellar() {
        return level != null && MushroomCropBlock.lightAt(level, worldPosition) <= Config.CROCK_CELLAR_MAX_LIGHT.get();
    }

    /**
     * Whether {@code recipe} ferments only somewhere warm: what it makes is in {@code reikosfarming:ferments_warm} (yogurt), and
     * the config wants it to.
     */
    public static boolean needsWarmth(FermentingRecipe recipe) {
        return Config.YOGURT_NEEDS_WARMTH.get() && recipe.result().is(CulturedDairy.FERMENTS_WARM);
    }

    /**
     * Whether the crock is somewhere warm: with something lit that warms a cask (a campfire, a furnace, the Bakery Oven) right
     * beside it, above or below, in a hot biome, or in the Nether. The same warmth Madeira wants.
     */
    public boolean isWarm() {
        return level != null && CaskWoods.isWarm(level, worldPosition);
    }

    /** Whether the crock stands in a working root cellar. */
    public boolean inRootCellar() {
        return level != null && RootCellars.isInCellar(level, worldPosition);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FermentationCrockBlockEntity crock) {
        if (++crock.clock >= INTERVAL) {
            crock.clock = 0;
            crock.drawWater();
            crock.ferment(INTERVAL);
        }
    }

    /**
     * Lets {@code ticks} pass: the batch ferments that long (twice that in a dark cellar, and faster again in a root cellar),
     * and turns once it's had its time.
     */
    public void ferment(int ticks) {
        Status status = status();
        if (status == Status.NEEDS_WARMTH) {
            // Yogurt gone cold just waits: it carries on where it got to once it's warm again.
            updateLook();
            return;
        }
        if (status != Status.FERMENTING) {
            if (progress != 0) {
                progress = 0;
                changed();
            }
            return;
        }
        FermentingRecipe recipe = currentRecipe().orElseThrow();
        progress += (float) (ticks * Config.FERMENTATION_SPEED.get() * (inCellar() ? 2 : 1) * RootCellars.agingSpeed(level, worldPosition)
                * (yeastWorks(recipe) ? RareYeast.crockSpeed() : 1.0));
        if (progress >= recipe.time()) {
            finish(recipe);
        }
        changed();
    }

    private void finish(FermentingRecipe recipe) {
        ItemStack contents = getContents();
        int total = recipe.result().getCount() * contents.getCount();
        // What it makes keeps the quality of what went in: silver juice ferments into silver wine.
        ItemStack made = DrinkQuality.carry(contents, recipe.result());
        // A rare yeast makes it a step or two better again, and is used up.
        if (yeastWorks(recipe)) {
            made = yeast.improve(made);
        }
        yeast = null;
        ItemStack result = made.copyWithCount(Math.min(total, recipe.result().getMaxStackSize()));
        if (recipe.brine()) {
            water = Math.max(0, water - BRINE);
        }
        if (recipe.seasoning().isPresent()) {
            if (recipe.culture()) {
                // A living culture isn't used up: it grows another beside it, for the next batch or to share.
                // A culture that's what the batch turns into (a spoonful of yogurt kept back) just stays.
                ItemStack culture = getSeasoning();
                if (!culture.isEmpty() && !culture.is(recipe.result().getItem())
                        && culture.getCount() < Math.min(MAX_SEASONING, culture.getMaxStackSize())) {
                    items.setStackInSlot(SEASONING, culture.copyWithCount(culture.getCount() + 1));
                }
            } else {
                items.extractItem(SEASONING, 1, false);
            }
        }
        finished = true;
        progress = 0;
        items.setStackInSlot(CONTENTS, result);
        if (level instanceof ServerLevel serverLevel) {
            // A batch bigger than a stack spills the rest out of the top.
            for (int left = total - result.getCount(); left > 0; left -= result.getMaxStackSize()) {
                Block.popResource(serverLevel, worldPosition.above(), made.copyWithCount(Math.min(left, result.getMaxStackSize())));
            }
            serverLevel.playSound(null, worldPosition, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.5F, 0.7F);
            serverLevel.sendParticles(ParticleTypes.BUBBLE_POP, worldPosition.getX() + 0.5, worldPosition.getY() + 0.95,
                    worldPosition.getZ() + 0.5, 8, 0.15, 0.02, 0.15, 0.0);
        }
    }

    /** Tops the brine up from pipes and tanks beside and under the crock. */
    private void drawWater() {
        if (level == null || water >= BRINE) {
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
            if (source == null || source == fluidHandler || source instanceof WaterHandler) {
                continue;
            }
            int room = Math.min(PULL_PER_SECOND, BRINE - water);
            FluidStack drawn = source.drain(new FluidStack(Fluids.WATER, room), IFluidHandler.FluidAction.EXECUTE);
            if (!drawn.isEmpty() && drawn.getFluid().isSame(Fluids.WATER)) {
                water += drawn.getAmount();
                changed();
                return; // one source a second is plenty
            }
        }
    }

    private void changed() {
        setChanged();
        updateLook();
    }

    /** Shows what the crock is doing: open and empty, brine, lidded while it ferments, or ready (creamy white for cultured milk). */
    private void updateLook() {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(FermentationCrockBlock.LOOK)) {
            return;
        }
        FermentationCrockBlock.Look look = switch (status()) {
            case READY -> CulturedDairy.isCreamy(getContents()) ? FermentationCrockBlock.Look.CREAMY : FermentationCrockBlock.Look.READY;
            case FERMENTING -> FermentationCrockBlock.Look.LIDDED;
            default -> water > 0 ? FermentationCrockBlock.Look.BRINE : FermentationCrockBlock.Look.EMPTY;
        };
        if (state.getValue(FermentationCrockBlock.LOOK) != look) {
            level.setBlock(worldPosition, state.setValue(FermentationCrockBlock.LOOK, look), Block.UPDATE_CLIENTS);
        }
    }

    /** Everything in it, for dropping when it's broken: the batch, the seasoning, and a rare yeast still waiting on the batch. */
    public List<ItemStack> contents() {
        return List.of(getContents(), getSeasoning(), yeastItem());
    }

    /** The rare yeast pitched into the batch as an item, or empty. */
    private ItemStack yeastItem() {
        return yeast == null ? ItemStack.EMPTY : new ItemStack(yeast.item());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putInt("Water", water);
        tag.putFloat("Progress", progress);
        tag.putBoolean("Finished", finished);
        if (yeast != null) {
            tag.putString("Yeast", yeast.getSerializedName());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
        water = tag.getInt("Water");
        progress = tag.getFloat("Progress");
        finished = tag.getBoolean("Finished");
        yeast = RareYeast.byName(tag.getString("Yeast"));
    }

    /**
     * Hoppers put ingredients (slot 0) and seasonings (slot 1) in, and take out only a finished batch.
     */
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
            int taken = slot == CONTENTS ? addIngredient(stack, simulate) : slot == SEASONING ? addSeasoning(stack, simulate) : 0;
            return taken == 0 ? stack : stack.copyWithCount(stack.getCount() - taken);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == CONTENTS && finished ? items.extractItem(CONTENTS, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == CONTENTS ? capacity() : MAX_SEASONING;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == CONTENTS ? ferments(stack) : slot == SEASONING && seasons(stack);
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
            return BRINE;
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
            int filled = Math.min(resource.getAmount(), BRINE - water);
            if (filled > 0 && action.execute()) {
                water += filled;
                changed();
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
