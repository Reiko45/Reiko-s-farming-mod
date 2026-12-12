package io.github.reiko45.reikosfarming.textiles;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * The fiber on a Weaving Loom and the cloth rolled up under it. Each throw of the shuttle weaves a little more; after
 * as many passes as its {@link WeavingRecipe} asks for, one batch of fiber becomes cloth.
 */
public class WeavingLoomBlockEntity extends BlockEntity {
    public static final int FIBER = 0;
    public static final int CLOTH = 1;

    private final RecipeManager.CachedCheck<SingleRecipeInput, WeavingRecipe> recipes = RecipeManager.createCheck(Textiles.WEAVING_TYPE.get());
    private final ItemStackHandler items = new ItemStackHandler(2) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == CLOTH || canWeave(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (slot == FIBER) {
                updateLook();
            }
        }
    };
    private final IItemHandler automation = new AutomationHandler();
    /** Throws of the shuttle so far on this batch. */
    private int passes;

    public WeavingLoomBlockEntity(BlockPos pos, BlockState state) {
        super(Textiles.WEAVING_LOOM_BLOCK_ENTITY.get(), pos, state);
    }

    /** Hoppers and pipes put fiber in from any side and take cloth out. */
    public IItemHandler getItemHandler() {
        return automation;
    }

    public ItemStack getFiber() {
        return items.getStackInSlot(FIBER);
    }

    public ItemStack getCloth() {
        return items.getStackInSlot(CLOTH);
    }

    public int getPasses() {
        return passes;
    }

    /** The recipe that weaves {@code stack}, if there is one. */
    public Optional<RecipeHolder<WeavingRecipe>> recipeFor(ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return Optional.empty();
        }
        return recipes.getRecipeFor(new SingleRecipeInput(stack), level);
    }

    public boolean canWeave(ItemStack stack) {
        return recipeFor(stack).isPresent();
    }

    /** Passes the fiber on the loom takes to weave, or 0 if there's nothing to weave. */
    public int passesNeeded() {
        return recipeFor(getFiber()).map(recipe -> recipe.value().passes()).orElse(0);
    }

    /**
     * Puts as much of {@code stack} on the loom as fits: fiber that weaves, the same kind as what's there. Doesn't change
     * {@code stack}: returns how many were taken.
     */
    public int addFiber(ItemStack stack) {
        if (!canWeave(stack)) {
            return 0;
        }
        ItemStack left = items.insertItem(FIBER, stack.copy(), false);
        return stack.getCount() - left.getCount();
    }

    /** Takes the woven cloth. */
    public ItemStack takeCloth() {
        return items.extractItem(CLOTH, getCloth().getCount(), false);
    }

    /** Takes everything off: the cloth, then the fiber. Starts the batch over. */
    public List<ItemStack> takeAll() {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot : new int[] {CLOTH, FIBER}) {
            ItemStack stack = items.extractItem(slot, items.getStackInSlot(slot).getCount(), false);
            if (!stack.isEmpty()) {
                taken.add(stack);
            }
        }
        setPasses(0);
        return taken;
    }

    /** What one throw of the shuttle did. */
    public enum Pass {
        /** No fiber that weaves. */
        EMPTY,
        /** Not enough fiber for a batch yet. */
        NOT_ENOUGH,
        /** The cloth under the loom has no room for another batch, or is a different cloth. */
        FULL,
        /** The weft went across once more. */
        PASSED,
        /** That was the last pass: a batch of fiber became cloth. */
        WOVEN
    }

    /** Throws the shuttle once: by hand, or by a redstone pulse. */
    public Pass pass() {
        ItemStack fiber = getFiber();
        Optional<RecipeHolder<WeavingRecipe>> found = recipeFor(fiber);
        if (found.isEmpty()) {
            return Pass.EMPTY;
        }
        WeavingRecipe recipe = found.get().value();
        if (fiber.getCount() < recipe.count()) {
            return Pass.NOT_ENOUGH;
        }
        ItemStack result = recipe.assemble(new SingleRecipeInput(fiber), level.registryAccess());
        if (!fits(result)) {
            return Pass.FULL;
        }
        if (passes + 1 < recipe.passes()) {
            setPasses(passes + 1);
            level.playSound(null, worldPosition, SoundEvents.UI_LOOM_SELECT_PATTERN, SoundSource.BLOCKS, 0.8F,
                    0.9F + level.getRandom().nextFloat() * 0.2F);
            return Pass.PASSED;
        }
        items.extractItem(FIBER, recipe.count(), false);
        items.insertItem(CLOTH, result, false);
        setPasses(0);
        level.playSound(null, worldPosition, SoundEvents.UI_LOOM_TAKE_RESULT, SoundSource.BLOCKS, 1.0F, 1.0F);
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, result.copyWithCount(1)),
                    worldPosition.getX() + 0.5, worldPosition.getY() + 0.4, worldPosition.getZ() + 0.5, 8, 0.25, 0.1, 0.1, 0.05);
        }
        return Pass.WOVEN;
    }

    /** Whether {@code result} fits with the cloth already under the loom. */
    private boolean fits(ItemStack result) {
        ItemStack cloth = getCloth();
        return cloth.isEmpty()
                || ItemStack.isSameItemSameComponents(cloth, result) && cloth.getCount() + result.getCount() <= cloth.getMaxStackSize();
    }

    private void setPasses(int value) {
        passes = value;
        setChanged();
        updateLook();
    }

    /** Shows on the block what's being woven and how far along it is. */
    private void updateLook() {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(WeavingLoomBlock.CLOTH)) {
            return;
        }
        Optional<RecipeHolder<WeavingRecipe>> recipe = recipeFor(getFiber());
        LoomCloth cloth = recipe.map(found -> LoomCloth.of(found.value().result())).orElse(LoomCloth.NONE);
        int needed = recipe.map(found -> found.value().passes()).orElse(1);
        int progress = cloth == LoomCloth.NONE ? 0
                : Mth.clamp(1 + passes * WeavingLoomBlock.MAX_PROGRESS / Math.max(1, needed), 1, WeavingLoomBlock.MAX_PROGRESS);
        BlockState updated = state.setValue(WeavingLoomBlock.CLOTH, cloth).setValue(WeavingLoomBlock.PROGRESS, progress);
        if (updated != state) {
            level.setBlock(worldPosition, updated, Block.UPDATE_CLIENTS);
        }
    }

    /** Everything on it, for dropping when it's broken. */
    public List<ItemStack> contents() {
        return List.of(getFiber(), getCloth());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putInt("Passes", passes);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
        passes = tag.getInt("Passes");
    }

    /** Fiber goes in, cloth comes out; never the other way round. */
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
            return slot == CLOTH ? items.extractItem(CLOTH, amount, simulate) : ItemStack.EMPTY;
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
}
