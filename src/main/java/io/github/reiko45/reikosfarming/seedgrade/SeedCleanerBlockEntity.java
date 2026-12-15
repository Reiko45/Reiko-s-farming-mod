package io.github.reiko45.reikosfarming.seedgrade;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.mill.CrankMachineBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * The seed in a Seed Cleaner's hopper, and the seed it has sorted: Select seed, plain seed and Seed Screenings, each in its own
 * spout. Each batch sorts up to {@value #BATCH} seeds, one by one: with {@code selectSeedShare} a seed is big and plump enough to be
 * Select, with {@code seedScreeningsShare} it's too small or broken to sow, and otherwise it's plain seed again.
 */
public class SeedCleanerBlockEntity extends CrankMachineBlockEntity {
    public static final int SEED = 0;
    public static final int SELECT = 1;
    public static final int PLAIN = 2;
    public static final int SCREENINGS = 3;
    /** Seeds sorted in one batch. */
    public static final int BATCH = 8;

    private final ItemStackHandler items = new ItemStackHandler(4) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot != SEED || SeedGrading.canGrade(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (slot == SEED) {
                updateLook();
            }
        }
    };
    private final IItemHandler automation = new AutomationHandler();

    public SeedCleanerBlockEntity(BlockPos pos, BlockState state) {
        super(SeedGrading.SEED_CLEANER_BLOCK_ENTITY.get(), pos, state);
    }

    /** Hoppers put seed in from any side and take the sorted seed out. */
    public IItemHandler getItemHandler() {
        return automation;
    }

    public ItemStack getSeed() {
        return items.getStackInSlot(SEED);
    }

    public ItemStack getSelect() {
        return items.getStackInSlot(SELECT);
    }

    public ItemStack getPlain() {
        return items.getStackInSlot(PLAIN);
    }

    public ItemStack getScreenings() {
        return items.getStackInSlot(SCREENINGS);
    }

    /** Whether anything sorted is waiting in the spouts. */
    public boolean hasSorted() {
        return !getSelect().isEmpty() || !getPlain().isEmpty() || !getScreenings().isEmpty();
    }

    /** Puts as much of {@code stack} in the hopper as fits. Doesn't change {@code stack}: returns how many were taken. */
    public int addSeed(ItemStack stack) {
        if (!SeedGrading.canGrade(stack)) {
            return 0;
        }
        ItemStack left = items.insertItem(SEED, stack.copy(), false);
        return stack.getCount() - left.getCount();
    }

    /** Takes out everything it has sorted: the Select seed, the plain seed and the screenings. */
    public List<ItemStack> takeSorted() {
        List<ItemStack> taken = new ArrayList<>(3);
        for (int slot : new int[] {SELECT, PLAIN, SCREENINGS}) {
            ItemStack stack = items.extractItem(slot, items.getStackInSlot(slot).getCount(), false);
            if (!stack.isEmpty()) {
                taken.add(stack);
            }
        }
        return taken;
    }

    @Override
    protected int batchTime() {
        return Math.max(1, Config.SEED_CLEANER_TIME.get());
    }

    @Override
    public int handTurns() {
        return Math.max(1, Config.SEED_CLEANER_HAND_TURNS.get());
    }

    /** How many seeds the next batch takes. */
    private int batchSize() {
        return Math.min(BATCH, getSeed().getCount());
    }

    @Override
    public Turn ready() {
        ItemStack seed = getSeed();
        if (seed.isEmpty()) {
            return Turn.EMPTY;
        }
        int count = batchSize();
        boolean fits = fits(getSelect(), SeedGrading.select(seed.copyWithCount(1)), count)
                && fits(getPlain(), seed.copyWithCount(1), count)
                && fits(getScreenings(), new ItemStack(SeedGrading.SEED_SCREENINGS.get()), count);
        return fits ? Turn.TURNED : Turn.FULL;
    }

    /** Whether {@code count} more of {@code made} fit with {@code there}. */
    private static boolean fits(ItemStack there, ItemStack made, int count) {
        return there.isEmpty()
                || ItemStack.isSameItemSameComponents(there, made) && there.getCount() + count <= there.getMaxStackSize();
    }

    @Override
    protected void finish() {
        ItemStack seed = getSeed().copyWithCount(1);
        int count = batchSize();
        double select = Config.SELECT_SEED_SHARE.get();
        double screened = Math.min(1.0 - select, Config.SEED_SCREENINGS_SHARE.get());
        int selects = 0;
        int screenings = 0;
        for (int i = 0; i < count; i++) {
            double roll = level.getRandom().nextDouble();
            if (roll < select) {
                selects++;
            } else if (roll < select + screened) {
                screenings++;
            }
        }
        int plain = count - selects - screenings;
        items.extractItem(SEED, count, false);
        if (selects > 0) {
            items.insertItem(SELECT, SeedGrading.select(seed.copyWithCount(selects)), false);
        }
        if (plain > 0) {
            items.insertItem(PLAIN, seed.copyWithCount(plain), false);
        }
        if (screenings > 0) {
            items.insertItem(SCREENINGS, new ItemStack(SeedGrading.SEED_SCREENINGS.get(), screenings), false);
        }
        if (level instanceof ServerLevel serverLevel) {
            // Chaff blowing out of the fan.
            serverLevel.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(SeedGrading.SEED_SCREENINGS.get())),
                    worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, 6, 0.3, 0.1, 0.3, 0.03);
        }
        level.playSound(null, worldPosition, SoundEvents.GRAVEL_HIT, SoundSource.BLOCKS, 0.7F, 1.3F);
    }

    @Override
    protected void playCrankSound() {
        if (level != null) {
            level.playSound(null, worldPosition, SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.4F, 1.6F);
        }
    }

    /** Shows seed in the hopper while there is some. */
    private void updateLook() {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        boolean filled = !getSeed().isEmpty();
        if (state.hasProperty(SeedCleanerBlock.FILLED) && state.getValue(SeedCleanerBlock.FILLED) != filled) {
            level.setBlock(worldPosition, state.setValue(SeedCleanerBlock.FILLED, filled), Block.UPDATE_CLIENTS);
        }
    }

    /** Everything in it, for dropping when it's broken. */
    public List<ItemStack> contents() {
        return List.of(getSeed(), getSelect(), getPlain(), getScreenings());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
    }

    /** Seed goes in, sorted seed and screenings come out; never the other way round. */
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
            return slot == SEED ? items.insertItem(SEED, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == SEED ? ItemStack.EMPTY : items.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == SEED && SeedGrading.canGrade(stack);
        }
    }
}
