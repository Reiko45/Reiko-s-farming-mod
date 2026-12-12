package io.github.reiko45.reikosfarming.soil;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.block.CompostBinBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * What's in a Worm Composter: its worms, the scraps they have to eat, and the Vermicompost they
 * have made.
 *
 * <p>With at least one worm, {@value #SCRAPS_PER_VERMICOMPOST} scraps' worth of food and room for
 * more, the worms work: with all {@value #MAX_WORMS} it takes {@code vermicompostTime} to make one
 * Vermicompost, and fewer worms take longer in proportion. Each time two or more worms make one,
 * there's a new worm, until the bin is full of them.
 *
 * <p>Each item fed to it is worth 1 to 4 scraps, from its chance in a composter: a seed 1, a carrot
 * 3, a pie 4 (see {@link #scrapValue}).
 */
public class WormComposterBlockEntity extends BlockEntity {
    public static final int MAX_WORMS = 16;
    public static final int MAX_SCRAPS = 64;
    public static final int SCRAPS_PER_VERMICOMPOST = 8;
    public static final int MAX_VERMICOMPOST = 16;
    /** Worms it takes to breed: with this many or more, each Vermicompost they make adds a worm. */
    public static final int WORMS_TO_BREED = 2;

    private final IItemHandler itemHandler = new Handler();
    private int worms;
    private int scraps;
    private int vermicompost;
    /** Work done towards the next Vermicompost: each worm adds 1 a tick. */
    private int progress;

    public WormComposterBlockEntity(BlockPos pos, BlockState state) {
        super(Soils.WORM_COMPOSTER_BLOCK_ENTITY.get(), pos, state);
    }

    /** How many scraps an item is worth to the worms: 0 if they won't eat it, else 1 to 4. */
    public static int scrapValue(ItemStack stack) {
        float chance = CompostBinBlock.compostChance(stack);
        return chance <= 0 ? 0 : Mth.clamp(Math.round(chance * 4), 1, 4);
    }

    /** Hoppers and pipes put worms and scraps in, and take Vermicompost out. */
    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    public int getWorms() {
        return worms;
    }

    public int getScraps() {
        return scraps;
    }

    public int getVermicompost() {
        return vermicompost;
    }

    /** Work it takes to make one Vermicompost: {@code vermicompostTime} ticks for a full bin of worms. */
    public static int workPerVermicompost() {
        return Config.VERMICOMPOST_TIME.get() * MAX_WORMS;
    }

    /** Whether the worms have what they need to work: themselves, food, and room for what they make. */
    public boolean isWorking() {
        return worms > 0 && scraps >= SCRAPS_PER_VERMICOMPOST && vermicompost < MAX_VERMICOMPOST;
    }

    /** Ticks until the next Vermicompost at this many worms, or -1 when they aren't working. */
    public int ticksToNext() {
        return isWorking() ? Mth.positiveCeilDiv(Math.max(0, workPerVermicompost() - progress), worms) : -1;
    }

    // --- Changing what's inside

    /** Puts up to {@code count} worms in. Returns how many went in. */
    public int addWorms(int count) {
        int added = Math.max(0, Math.min(count, MAX_WORMS - worms));
        if (added > 0) {
            worms += added;
            changed();
        }
        return added;
    }

    /** Takes one worm out. Returns whether there was one. */
    public boolean takeWorm() {
        if (worms <= 0) {
            return false;
        }
        worms--;
        changed();
        return true;
    }

    /** Feeds the worms one of {@code stack}. Returns whether they took it: it's food, and they aren't full. */
    public boolean addScraps(ItemStack stack) {
        int value = scrapValue(stack);
        if (value <= 0 || scraps >= MAX_SCRAPS) {
            return false;
        }
        scraps = Math.min(MAX_SCRAPS, scraps + value);
        changed();
        return true;
    }

    /** Takes out up to {@code max} Vermicompost. */
    public ItemStack takeVermicompost(int max) {
        int taken = Math.min(max, vermicompost);
        if (taken <= 0) {
            return ItemStack.EMPTY;
        }
        vermicompost -= taken;
        changed();
        return new ItemStack(Soils.VERMICOMPOST.get(), taken);
    }

    /** Sets everything at once, for tests and for placing a filled composter. */
    public void setContents(int worms, int scraps, int vermicompost) {
        this.worms = Mth.clamp(worms, 0, MAX_WORMS);
        this.scraps = Mth.clamp(scraps, 0, MAX_SCRAPS);
        this.vermicompost = Mth.clamp(vermicompost, 0, MAX_VERMICOMPOST);
        changed();
    }

    // --- Working

    public static void serverTick(Level level, BlockPos pos, BlockState state, WormComposterBlockEntity composter) {
        composter.tick(level, pos);
    }

    private void tick(Level level, BlockPos pos) {
        if (!isWorking()) {
            return;
        }
        progress += worms;
        if (progress < workPerVermicompost()) {
            setChanged();
            return;
        }
        progress = 0;
        scraps -= SCRAPS_PER_VERMICOMPOST;
        vermicompost++;
        if (worms >= WORMS_TO_BREED && worms < MAX_WORMS) {
            worms++;
        }
        level.playSound(null, pos, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.BLOCKS, 0.6F, 0.8F + level.getRandom().nextFloat() * 0.3F);
        changed();
    }

    /** Saves, tells comparators, and shows the new contents on the block. */
    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide() && !isRemoved()) {
            BlockState state = level.getBlockState(worldPosition);
            if (!state.is(Soils.WORM_COMPOSTER.get())) {
                return; // being broken
            }
            BlockState shown = WormComposterBlock.showing(state, worms, scraps, vermicompost);
            if (shown != state) {
                level.setBlock(worldPosition, shown, Block.UPDATE_CLIENTS);
            }
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Worms", worms);
        tag.putInt("Scraps", scraps);
        tag.putInt("Vermicompost", vermicompost);
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        worms = Mth.clamp(tag.getInt("Worms"), 0, MAX_WORMS);
        scraps = Mth.clamp(tag.getInt("Scraps"), 0, MAX_SCRAPS);
        vermicompost = Mth.clamp(tag.getInt("Vermicompost"), 0, MAX_VERMICOMPOST);
        progress = Math.max(0, tag.getInt("Progress"));
    }

    /**
     * Slot 0 takes Earthworms and anything the worms eat, and always looks empty. Slot 1 holds the
     * Vermicompost, which can only be taken out.
     */
    private final class Handler implements IItemHandler {
        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == 1 && vermicompost > 0 ? new ItemStack(Soils.VERMICOMPOST.get(), vermicompost) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot != 0 || stack.isEmpty()) {
                return stack;
            }
            if (stack.is(Soils.EARTHWORM.get())) {
                int fits = Math.min(stack.getCount(), MAX_WORMS - worms);
                if (fits <= 0) {
                    return stack;
                }
                if (!simulate) {
                    addWorms(fits);
                }
                return stack.copyWithCount(stack.getCount() - fits);
            }
            if (scrapValue(stack) <= 0 || scraps >= MAX_SCRAPS) {
                return stack;
            }
            if (!simulate) {
                addScraps(stack);
            }
            return stack.copyWithCount(stack.getCount() - 1);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != 1 || amount <= 0 || vermicompost <= 0) {
                return ItemStack.EMPTY;
            }
            if (simulate) {
                return new ItemStack(Soils.VERMICOMPOST.get(), Math.min(amount, vermicompost));
            }
            return takeVermicompost(amount);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == 0 ? 64 : MAX_VERMICOMPOST;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && (stack.is(Soils.EARTHWORM.get()) || scrapValue(stack) > 0);
        }
    }
}
