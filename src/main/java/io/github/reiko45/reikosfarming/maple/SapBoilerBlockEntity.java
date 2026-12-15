package io.github.reiko45.reikosfarming.maple;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.rootcrop.SugarBeets;
import io.github.reiko45.reikosfarming.woodlot.HotFires;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * The sap in a Sap Boiler's pan and what it has boiled down to. Over a fire, each bucket of sap
 * boils down into a Maple Syrup in {@code sapBoilTime} ticks; once the sap is gone, syrup put in the
 * pan boils on into two Maple Sugar in {@code syrupSugarTime}. A Beet Syrup from the Cane Press boils
 * on the same way, into two Beet Sugar.
 */
public class SapBoilerBlockEntity extends BlockEntity {
    /** Syrup put in to boil on into sugar. */
    public static final int SYRUP_IN = 0;
    /** Empty buckets left over from sap a hopper poured in. */
    public static final int BUCKETS = 1;
    /** The syrup or sugar it made. */
    public static final int OUTPUT = 2;
    /** Maple Sugar a syrup boils into. */
    public static final int SUGAR_PER_SYRUP = 2;
    private static final int INTERVAL = 20;

    private final ItemStackHandler items = new ItemStackHandler(3) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return switch (slot) {
                case SYRUP_IN -> isSyrup(stack);
                case BUCKETS -> stack.is(Items.BUCKET);
                default -> true;
            };
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final IItemHandler automation = new AutomationHandler();
    /** Buckets of sap in the pan. */
    private int sap;
    /** How long the current bucket (or syrup) has boiled, in ticks. */
    private int progress;
    private int clock;

    public SapBoilerBlockEntity(BlockPos pos, BlockState state) {
        super(MapleTapping.SAP_BOILER_BLOCK_ENTITY.get(), pos, state);
    }

    /** Hoppers pour sap and put syrup in, and other mods' pipes take out the syrup, sugar and buckets. */
    public IItemHandler getItemHandler() {
        return automation;
    }

    public int getSap() {
        return sap;
    }

    public static int capacity() {
        return Math.max(1, Config.SAP_BOILER_CAPACITY.get());
    }

    public ItemStack getSyrupIn() {
        return items.getStackInSlot(SYRUP_IN);
    }

    public ItemStack getBuckets() {
        return items.getStackInSlot(BUCKETS);
    }

    public ItemStack getOutput() {
        return items.getStackInSlot(OUTPUT);
    }

    /** Whether {@code stack} boils on into sugar: maple syrup, or a Beet Syrup. */
    public static boolean isSyrup(ItemStack stack) {
        return stack.is(MapleTapping.MAPLE_SYRUPS) || stack.is(SugarBeets.BEET_SYRUP.get());
    }

    /** Pours in a bucket of sap, if the pan has room: true if it did. */
    public boolean addSap() {
        if (sap >= capacity()) {
            return false;
        }
        sap++;
        setChanged();
        updateLook(false);
        return true;
    }

    /** Puts as much of {@code stack}, syrup, in to boil into sugar as fits. Doesn't change {@code stack}: returns how many were taken. */
    public int addSyrup(ItemStack stack) {
        if (!isSyrup(stack)) {
            return 0;
        }
        ItemStack left = items.insertItem(SYRUP_IN, stack.copy(), false);
        updateLook(false);
        return stack.getCount() - left.getCount();
    }

    /** Takes out what it made, or failing that, the empty buckets. */
    public ItemStack takeOutput() {
        int slot = getOutput().isEmpty() ? BUCKETS : OUTPUT;
        ItemStack taken = items.extractItem(slot, items.getStackInSlot(slot).getCount(), false);
        updateLook(false);
        return taken;
    }

    /** Takes everything out but the sap: what it made, the syrup waiting to turn to sugar and the buckets. */
    public List<ItemStack> takeAll() {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot : new int[] {OUTPUT, SYRUP_IN, BUCKETS}) {
            ItemStack stack = items.extractItem(slot, items.getStackInSlot(slot).getCount(), false);
            if (!stack.isEmpty()) {
                taken.add(stack);
            }
        }
        progress = 0;
        setChanged();
        updateLook(false);
        return taken;
    }

    /** What boiling did. */
    public enum Boil {
        /** No sap, and no syrup to turn to sugar. */
        EMPTY,
        /** What it would make has no room: take out the syrup or sugar first. */
        FULL,
        /** No fire under it. */
        COLD,
        /** It boiled, but hasn't finished a bucket (or a syrup) yet. */
        BOILING,
        /** A bucket of sap boiled down into a syrup. */
        SYRUP,
        /** A syrup boiled on into sugar. */
        SUGAR
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SapBoilerBlockEntity boiler) {
        if (++boiler.clock >= INTERVAL) {
            boiler.clock = 0;
            boiler.boil(INTERVAL);
        }
    }

    /** Boils for {@code ticks} ticks, if there's a fire under it and something to boil. */
    public Boil boil(int ticks) {
        Boil result = boilOnce(ticks);
        updateLook(result == Boil.BOILING || result == Boil.SYRUP || result == Boil.SUGAR);
        if ((result == Boil.SYRUP || result == Boil.SUGAR) && level != null) {
            level.playSound(null, worldPosition, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.6F, 0.8F);
        }
        return result;
    }

    private Boil boilOnce(int ticks) {
        boolean boilingSap = sap > 0;
        if (!boilingSap && getSyrupIn().isEmpty()) {
            if (progress != 0) {
                progress = 0;
                setChanged();
            }
            return Boil.EMPTY;
        }
        ItemStack result = boilingSap ? new ItemStack(MapleTapping.syrup()) : SugarBeets.sugarFrom(getSyrupIn());
        if (!fits(result)) {
            return Boil.FULL;
        }
        if (level == null || !isHeated(level, worldPosition)) {
            return Boil.COLD;
        }
        progress += HotFires.heat(level, worldPosition, 1, ticks); // a Charcoal Brazier boils faster than a campfire
        setChanged();
        if (progress < timeFor(boilingSap)) {
            return Boil.BOILING;
        }
        progress = 0;
        if (boilingSap) {
            sap--;
        } else {
            items.extractItem(SYRUP_IN, 1, false);
        }
        items.insertItem(OUTPUT, result, false);
        return boilingSap ? Boil.SYRUP : Boil.SUGAR;
    }

    private static int timeFor(boolean sap) {
        return Math.max(1, sap ? Config.SAP_BOIL_TIME.get() : Config.SYRUP_SUGAR_TIME.get());
    }

    /** How far the bucket (or syrup) boiling now is, from 0 to 1. */
    public float progressFraction() {
        return Mth.clamp((float) progress / timeFor(sap > 0), 0.0F, 1.0F);
    }

    /** Whether a lit campfire, fire, magma or lava ({@link MapleTapping#BOILER_HEAT_SOURCES}) is right under {@code pos}. */
    public static boolean isHeated(Level level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.is(MapleTapping.BOILER_HEAT_SOURCES)
                && (!below.hasProperty(BlockStateProperties.LIT) || below.getValue(BlockStateProperties.LIT));
    }

    /** Whether {@code result} fits with what it already made. */
    private boolean fits(ItemStack result) {
        ItemStack output = getOutput();
        return output.isEmpty()
                || ItemStack.isSameItemSameComponents(output, result) && output.getCount() + result.getCount() <= output.getMaxStackSize();
    }

    /** Shows the pan's contents, and steam while it boils. */
    private void updateLook(boolean boiling) {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(SapBoilerBlock.LOOK)) {
            return;
        }
        SapBoilerBlock.Look look;
        int fill = 0;
        if (sap > 0) {
            look = SapBoilerBlock.Look.SAP;
            fill = Mth.clamp(Mth.ceil(sap * (float) SapBoilerBlock.MAX_LEVEL / capacity()), 1, SapBoilerBlock.MAX_LEVEL);
        } else if (!getSyrupIn().isEmpty() || isSyrup(getOutput())) {
            look = SapBoilerBlock.Look.SYRUP;
        } else if (getOutput().is(MapleTapping.MAPLE_SUGAR.get()) || getOutput().is(SugarBeets.BEET_SUGAR.get())) {
            look = SapBoilerBlock.Look.SUGAR;
        } else {
            look = SapBoilerBlock.Look.EMPTY;
        }
        BlockState updated = state.setValue(SapBoilerBlock.LOOK, look).setValue(SapBoilerBlock.LEVEL, fill)
                .setValue(SapBoilerBlock.BOILING, boiling);
        if (updated != state) {
            level.setBlock(worldPosition, updated, Block.UPDATE_CLIENTS);
        }
    }

    /** Everything that drops when it's broken; the sap spills. */
    public List<ItemStack> contents() {
        return List.of(getOutput(), getSyrupIn(), getBuckets());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putInt("Sap", sap);
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
        sap = tag.getInt("Sap");
        progress = tag.getInt("Progress");
    }

    /**
     * Slot 0 takes Buckets of Sap (poured straight into the pan, leaving the bucket in slot 1) and
     * syrup to turn into sugar; slots 1 and 2 give out the empty buckets and what it made.
     */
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
            if (slot != SYRUP_IN || stack.isEmpty()) {
                return stack;
            }
            if (stack.is(MapleTapping.SAP_BUCKET.get())) {
                if (sap >= capacity() || !items.insertItem(BUCKETS, new ItemStack(Items.BUCKET), true).isEmpty()) {
                    return stack;
                }
                if (!simulate) {
                    items.insertItem(BUCKETS, new ItemStack(Items.BUCKET), false);
                    addSap();
                }
                return stack.copyWithCount(stack.getCount() - 1);
            }
            ItemStack left = items.insertItem(SYRUP_IN, stack, simulate);
            if (!simulate && left.getCount() != stack.getCount()) {
                updateLook(false);
            }
            return left;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot == SYRUP_IN) {
                return ItemStack.EMPTY;
            }
            ItemStack taken = items.extractItem(slot, amount, simulate);
            if (!simulate && !taken.isEmpty()) {
                updateLook(false);
            }
            return taken;
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == SYRUP_IN && (stack.is(MapleTapping.SAP_BUCKET.get()) || isSyrup(stack));
        }
    }
}
