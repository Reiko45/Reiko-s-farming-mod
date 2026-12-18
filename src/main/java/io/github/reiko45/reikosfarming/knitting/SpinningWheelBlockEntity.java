package io.github.reiko45.reikosfarming.knitting;

import io.github.reiko45.reikosfarming.dyeing.Dyeing;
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
import net.minecraft.world.item.DyeColor;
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
 * The fiber on a Spinning Wheel's distaff and the yarn wound on its bobbin. Each turn of the wheel spins a little more;
 * after as many turns as its {@link SpinningRecipe} asks for, one batch of fiber becomes yarn.
 */
public class SpinningWheelBlockEntity extends BlockEntity {
    public static final int FIBER = 0;
    public static final int YARN = 1;
    /** The block event that sets the wheel turning on the client. */
    static final int SPIN_EVENT = 1;
    /** How far the wheel turns on the client for each turn it's given, and how fast, in degrees. */
    private static final float DEGREES_PER_SPIN = 360.0F;
    private static final float DEGREES_PER_TICK = 30.0F;

    private final RecipeManager.CachedCheck<SingleRecipeInput, SpinningRecipe> recipes = RecipeManager.createCheck(Knitting.SPINNING_TYPE.get());
    private final ItemStackHandler items = new ItemStackHandler(2) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == YARN || canSpin(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            changed();
        }
    };
    private final IItemHandler automation = new AutomationHandler();
    /** Turns of the wheel so far on this batch. */
    private int spins;

    // The wheel, on the client.
    private float angle;
    private float lastAngle;
    private float spinLeft;

    public SpinningWheelBlockEntity(BlockPos pos, BlockState state) {
        super(Knitting.SPINNING_WHEEL_BLOCK_ENTITY.get(), pos, state);
    }

    /** Hoppers and pipes put fiber in from any side and take yarn out. */
    public IItemHandler getItemHandler() {
        return automation;
    }

    public ItemStack getFiber() {
        return items.getStackInSlot(FIBER);
    }

    public ItemStack getYarn() {
        return items.getStackInSlot(YARN);
    }

    public int getSpins() {
        return spins;
    }

    /** The recipe that spins {@code stack}, if there is one. */
    public Optional<RecipeHolder<SpinningRecipe>> recipeFor(ItemStack stack) {
        if (level == null || stack.isEmpty()) {
            return Optional.empty();
        }
        return recipes.getRecipeFor(new SingleRecipeInput(stack), level);
    }

    public boolean canSpin(ItemStack stack) {
        return recipeFor(stack).isPresent();
    }

    /** Turns the fiber on the wheel takes to spin, or 0 if there's nothing to spin. */
    public int spinsNeeded() {
        return recipeFor(getFiber()).map(recipe -> recipe.value().spins()).orElse(0);
    }

    /**
     * Puts as much of {@code stack} on the distaff as fits: fiber that spins, the same kind as what's there. Doesn't change
     * {@code stack}: returns how many were taken.
     */
    public int addFiber(ItemStack stack) {
        if (!canSpin(stack)) {
            return 0;
        }
        ItemStack left = items.insertItem(FIBER, stack.copy(), false);
        return stack.getCount() - left.getCount();
    }

    /** Takes the yarn off the bobbin. */
    public ItemStack takeYarn() {
        return items.extractItem(YARN, getYarn().getCount(), false);
    }

    /** Takes everything off: the yarn, then the fiber. Starts the batch over. */
    public List<ItemStack> takeAll() {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot : new int[] {YARN, FIBER}) {
            ItemStack stack = items.extractItem(slot, items.getStackInSlot(slot).getCount(), false);
            if (!stack.isEmpty()) {
                taken.add(stack);
            }
        }
        spins = 0;
        changed();
        return taken;
    }

    /** What one turn of the wheel did. */
    public enum Spin {
        /** No fiber that spins. */
        EMPTY,
        /** Not enough fiber for a batch yet. */
        NOT_ENOUGH,
        /** The bobbin has no room for another batch, or holds a different yarn. */
        FULL,
        /** The wheel went round once more. */
        SPUN,
        /** That was the last turn: a batch of fiber became yarn. */
        FINISHED
    }

    /** Turns the wheel once: by hand, or by a redstone pulse. */
    public Spin spin() {
        ItemStack fiber = getFiber();
        Optional<RecipeHolder<SpinningRecipe>> found = recipeFor(fiber);
        if (found.isEmpty()) {
            return Spin.EMPTY;
        }
        SpinningRecipe recipe = found.get().value();
        if (fiber.getCount() < recipe.count()) {
            return Spin.NOT_ENOUGH;
        }
        ItemStack result = recipe.assemble(new SingleRecipeInput(fiber), level.registryAccess());
        if (!fits(result)) {
            return Spin.FULL;
        }
        level.blockEvent(worldPosition, getBlockState().getBlock(), SPIN_EVENT, 0);
        if (spins + 1 < recipe.spins()) {
            spins++;
            changed();
            level.playSound(null, worldPosition, SoundEvents.UI_LOOM_SELECT_PATTERN, SoundSource.BLOCKS, 0.7F,
                    1.3F + level.getRandom().nextFloat() * 0.2F);
            return Spin.SPUN;
        }
        spins = 0;
        items.extractItem(FIBER, recipe.count(), false);
        items.insertItem(YARN, result, false);
        level.playSound(null, worldPosition, SoundEvents.UI_LOOM_TAKE_RESULT, SoundSource.BLOCKS, 0.9F, 1.3F);
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, result.copyWithCount(1)),
                    worldPosition.getX() + 0.5, worldPosition.getY() + 0.6, worldPosition.getZ() + 0.5, 6, 0.2, 0.1, 0.2, 0.03);
        }
        return Spin.FINISHED;
    }

    /** Whether {@code result} fits with the yarn already on the bobbin. */
    private boolean fits(ItemStack result) {
        ItemStack yarn = getYarn();
        return yarn.isEmpty()
                || ItemStack.isSameItemSameComponents(yarn, result) && yarn.getCount() + result.getCount() <= yarn.getMaxStackSize();
    }

    /** Everything on it, for dropping when it's broken. */
    public List<ItemStack> contents() {
        return List.of(getFiber(), getYarn());
    }

    // --- What the wheel shows

    /** The colour of the yarn the fiber on the distaff spins into, or null with no fiber that spins. */
    @Nullable
    public Integer fiberColor() {
        return recipeFor(getFiber()).map(recipe -> colorOf(recipe.value().assemble(new SingleRecipeInput(getFiber()),
                level.registryAccess()))).orElse(null);
    }

    /** The colour of the yarn on the bobbin: what's waiting there, else what's being spun; null with neither. */
    @Nullable
    public Integer bobbinColor() {
        return getYarn().isEmpty() ? fiberColor() : Integer.valueOf(colorOf(getYarn()));
    }

    /**
     * How much yarn is wound on the bobbin, from 0 (bare) to 3 (full): some as soon as spinning starts, more as yarn piles
     * up.
     */
    public int bobbinFill() {
        int yarn = getYarn().getCount();
        if (yarn >= 32) {
            return 3;
        } else if (yarn >= 8) {
            return 2;
        }
        return yarn > 0 || spins > 0 ? 1 : 0;
    }

    /**
     * The colour {@code yarn} shows in: its dye, else its alpaca shade, else the natural colour of its kind (white for yarn a data
     * pack adds).
     */
    public static int colorOf(ItemStack yarn) {
        DyeColor dyed = Dyeing.colorOf(yarn);
        if (dyed != null) {
            return dyed.getTextureDiffuseColor() & 0xFFFFFF;
        }
        io.github.reiko45.reikosfarming.alpaca.AlpacaShade shade = io.github.reiko45.reikosfarming.alpaca.Alpacas.shadeOf(yarn);
        if (shade != null) {
            return shade.color();
        }
        YarnKind kind = YarnKind.of(yarn);
        return kind == null ? 0xFFFFFF : kind.naturalColor();
    }

    // --- The wheel turning, on the client

    public static void clientTick(Level level, BlockPos pos, BlockState state, SpinningWheelBlockEntity wheel) {
        wheel.lastAngle = wheel.angle;
        if (wheel.spinLeft > 0.0F) {
            float step = Math.min(wheel.spinLeft, DEGREES_PER_TICK);
            wheel.angle += step;
            wheel.spinLeft -= step;
        }
        if (wheel.angle >= 360.0F) {
            wheel.angle -= 360.0F;
            wheel.lastAngle -= 360.0F;
        }
    }

    /** The wheel's angle about its axle, in degrees. */
    public float getAngle(float partialTick) {
        return lastAngle + (angle - lastAngle) * partialTick;
    }

    @Override
    public boolean triggerEvent(int id, int type) {
        if (id == SPIN_EVENT) {
            spinLeft += DEGREES_PER_SPIN;
            return true;
        }
        return super.triggerEvent(id, type);
    }

    // --- Saving and syncing

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putInt("Spins", spins);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
        spins = tag.getInt("Spins");
    }

    /** The fiber, yarn and turns go to clients, which draw them. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Fiber goes in, yarn comes out; never the other way round. */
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
            return slot == YARN ? items.extractItem(YARN, amount, simulate) : ItemStack.EMPTY;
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
