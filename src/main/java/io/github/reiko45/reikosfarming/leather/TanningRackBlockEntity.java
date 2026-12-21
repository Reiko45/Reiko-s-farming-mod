package io.github.reiko45.reikosfarming.leather;

import io.github.reiko45.reikosfarming.Config;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * What a Tanning Rack remembers beyond the hide its block state shows: how many strokes of the knife a raw hide has had, how
 * long a wet hide has been drying, and how much Leather is left to take down.
 */
public class TanningRackBlockEntity extends BlockEntity {
    /** How often it checks on a drying hide, in ticks. */
    private static final int INTERVAL = 20;

    private int strokes;
    private int drying;
    /** Leather left on the rack once a hide's dried, since a hopper may take it a piece at a time. */
    private int leatherLeft;
    private int clock;

    public TanningRackBlockEntity(BlockPos pos, BlockState state) {
        super(Tanning.TANNING_RACK_BLOCK_ENTITY.get(), pos, state);
    }

    /** Ticks of fair weather a wet hide takes to dry. */
    public static int dryingTime() {
        return Math.max(1, Config.HIDE_DRYING_MINUTES.get()) * 1200;
    }

    public RackHide hide() {
        BlockState state = getBlockState();
        return state.hasProperty(TanningRackBlock.HIDE) ? state.getValue(TanningRackBlock.HIDE) : RackHide.NONE;
    }

    public int strokes() {
        return strokes;
    }

    /** How long the hide on it has been drying, in ticks. */
    public int drying() {
        return drying;
    }

    /** Laces {@code hide} into the empty rack. */
    public void lace(RackHide hide) {
        strokes = 0;
        drying = 0;
        leatherLeft = hide == RackHide.LEATHER || hide == RackHide.ALLIGATOR_LEATHER ? hide.finishedCount() : 0;
        show(hide);
    }

    /** One stroke of the knife over a raw hide. Returns true if that scraped it clean. */
    public boolean scrape() {
        if (hide() != RackHide.RAW) {
            return false;
        }
        strokes++;
        setChanged();
        if (strokes < TanningRackBlock.STROKES) {
            return false;
        }
        strokes = 0;
        show(RackHide.SCRAPED);
        return true;
    }

    /** What's on the rack, as items. */
    public List<ItemStack> contents(RackHide on) {
        if (on == RackHide.NONE) {
            return List.of();
        }
        ItemStack stack = on.item();
        if (on == RackHide.LEATHER || on == RackHide.ALLIGATOR_LEATHER) {
            stack.setCount(Math.max(1, leatherLeft));
        }
        return List.of(stack);
    }

    /** Takes down whatever's on the rack, and returns it. */
    public List<ItemStack> takeDown() {
        List<ItemStack> taken = contents(hide());
        lace(RackHide.NONE);
        return taken;
    }

    /** How the hide on it is getting on. */
    public Component describe() {
        RackHide on = hide();
        return switch (on) {
            case RAW -> Component.translatable("block.reikosfarming.tanning_rack.raw", strokes, TanningRackBlock.STROKES);
            case TANNED, PELT, TANNED_ALLIGATOR -> {
                int percent = Math.min(99, drying * 100 / dryingTime());
                boolean rainedOn = level != null && level.isRainingAt(worldPosition.above());
                yield Component.translatable(rainedOn ? "block.reikosfarming.tanning_rack.rained_on"
                        : "block.reikosfarming.tanning_rack.drying", on.item().getHoverName(), percent);
            }
            default -> Component.translatable("block.reikosfarming.tanning_rack.ready", on.item().getHoverName());
        };
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TanningRackBlockEntity rack) {
        if (++rack.clock % INTERVAL == 0) {
            rack.dry(INTERVAL);
        }
    }

    /**
     * Dries a wet hide on the rack by {@code ticks}, unless it's being rained on. Returns true once it's dried into Leather or a
     * rug.
     */
    public boolean dry(int ticks) {
        RackHide into = hide().driesInto();
        if (into == null || level == null || level.isRainingAt(worldPosition.above())) {
            return false;
        }
        drying += ticks;
        setChanged();
        if (drying < dryingTime()) {
            return false;
        }
        lace(into);
        level.playSound(null, worldPosition, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.BLOCKS, 0.6F, 1.3F);
        return true;
    }

    /** Shows {@code hide} in the block state. */
    private void show(RackHide hide) {
        setChanged();
        if (level == null) {
            return;
        }
        BlockState state = getBlockState();
        if (state.hasProperty(TanningRackBlock.HIDE) && state.getValue(TanningRackBlock.HIDE) != hide) {
            level.setBlock(worldPosition, state.setValue(TanningRackBlock.HIDE, hide), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Strokes", strokes);
        tag.putInt("Drying", drying);
        tag.putInt("LeatherLeft", leatherLeft);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        strokes = tag.getInt("Strokes");
        drying = tag.getInt("Drying");
        leatherLeft = tag.getInt("LeatherLeft");
    }

    // --- Hoppers

    /**
     * A hopper can lace a wet Tanned Hide, Pelt or Tanned Alligator Hide into an empty rack, and take the Leather or rug off once
     * it's dry.
     */
    @Nullable
    public static IItemHandler itemHandler(TanningRackBlockEntity rack, @Nullable Direction side) {
        return rack.new RackItemHandler();
    }

    private final class RackItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            RackHide on = hide();
            return on.isFinished() ? contents(on).getFirst() : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!isItemValid(slot, stack) || hide() != RackHide.NONE) {
                return stack;
            }
            if (!simulate) {
                lace(RackHide.of(stack));
            }
            return stack.copyWithCount(stack.getCount() - 1);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            RackHide on = hide();
            if (amount <= 0 || !on.isFinished()) {
                return ItemStack.EMPTY;
            }
            if (on == RackHide.RUG) {
                if (!simulate) {
                    lace(RackHide.NONE);
                }
                return on.item();
            }
            int left = Math.max(1, leatherLeft);
            int taken = Math.min(amount, left);
            if (!simulate) {
                leatherLeft = left - taken;
                setChanged();
                if (leatherLeft <= 0) {
                    lace(RackHide.NONE);
                }
            }
            return on.item().copyWithCount(taken);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            RackHide hide = RackHide.of(stack);
            return hide != null && hide.isDrying();
        }
    }
}
