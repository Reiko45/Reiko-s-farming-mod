package io.github.reiko45.reikosfarming.dairy;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The milk in a Cheese Press and how long it has been pressed.
 *
 * <p>Once {@value #CAPACITY} buckets of milk are in, the press squeezes the curds for
 * {@code cheesePressTime} ticks into one fresh Cheese Wheel, which waits in the mould until it is
 * taken out. The press doesn't start on the next wheel while one is waiting.
 *
 * <p>Four buckets of goat milk make a Goat Cheese Wheel instead, and four of sheep milk a Pecorino Wheel; any mix
 * makes a Cheese Wheel. Creamy milk from happy animals presses faster (see {@link #pressTimeHere}).
 */
public class CheesePressBlockEntity extends MilkMachineBlockEntity {
    /** Ticks pressed so far. */
    private int pressed;

    public CheesePressBlockEntity(BlockPos pos, BlockState state) {
        super(Dairy.CHEESE_PRESS_BLOCK_ENTITY.get(), pos, state);
    }

    @Override
    public boolean accepts(ItemStack stack) {
        return stack.is(Dairy.DAIRY_MILK);
    }

    @Override
    protected int outputLimit() {
        return 1;
    }

    /** Whether the mould is full and the curds are being pressed (or will be, once the wheel waiting is taken). */
    public boolean isPressing() {
        return milkCount() >= CAPACITY;
    }

    /** Whether a finished wheel waits in the mould, so pressing the next one has to wait. */
    public boolean isBlocked() {
        return isPressing() && !output().isEmpty();
    }

    /** Ticks of pressing left on the curds in the mould. */
    public int timeLeft() {
        return Math.max(0, pressTimeHere() - pressed);
    }

    /** How long a wheel takes to press, in ticks, from plain milk. */
    public static int pressTime() {
        return Config.CHEESE_PRESS_TIME.get();
    }

    /**
     * How long the milk in the mould takes to press: creamy milk (silver or gold quality, from happy animals) sets
     * faster. Each silver bucket takes an eighth off, each gold bucket a quarter, down to half the time.
     */
    public int pressTimeHere() {
        int creaminess = 0;
        for (int slot = 0; slot < milkCount(); slot++) {
            creaminess += AnimalCare.creaminess(slots.get(slot));
        }
        double share = Math.max(0.5, 1.0 - creaminess / 8.0);
        return Math.max(1, (int) Math.round(pressTime() * share));
    }

    /** Called every tick on the server. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, CheesePressBlockEntity press) {
        press.press(1);
    }

    /** Presses the curds in the mould for {@code ticks} ticks, and turns them into a wheel when they're done. */
    public void press(int ticks) {
        if (!isPressing() || isBlocked()) {
            return;
        }
        pressed += ticks;
        if (pressed >= pressTimeHere()) {
            pressed = 0;
            ItemStack wheel = new ItemStack(isAllGoatMilk() ? Dairy.GOAT_CHEESE_WHEEL_ITEM.get()
                    : isAllSheepMilk() ? io.github.reiko45.reikosfarming.dairysheep.DairySheep.PECORINO_WHEEL_ITEM.get()
                    : Dairy.CHEESE_WHEEL_ITEM.get());
            useAllMilk();
            addOutput(wheel);
            changed();
        } else {
            setChanged();
        }
    }

    /** Whether every bucket in the mould is goat milk, so it presses into Goat Cheese. */
    public boolean isAllGoatMilk() {
        return isAll(Dairy.GOAT_MILK);
    }

    /** Whether every bucket in the mould is sheep milk, so it presses into Pecorino. */
    public boolean isAllSheepMilk() {
        return isAll(io.github.reiko45.reikosfarming.dairysheep.DairySheep.SHEEP_MILK);
    }

    private boolean isAll(net.minecraft.tags.TagKey<net.minecraft.world.item.Item> milk) {
        int count = milkCount();
        for (int slot = 0; slot < count; slot++) {
            if (!slots.get(slot).is(milk)) {
                return false;
            }
        }
        return count > 0;
    }

    @Override
    protected void contentsChanged() {
        if (level == null) {
            return;
        }
        BlockState state = getBlockState();
        CheesePressBlock.Stage stage = !output().isEmpty() ? CheesePressBlock.Stage.READY
                : isPressing() ? CheesePressBlock.Stage.PRESSING
                : milkCount() > 0 ? CheesePressBlock.Stage.FILLING
                : CheesePressBlock.Stage.EMPTY;
        if (state.hasProperty(CheesePressBlock.STAGE) && state.getValue(CheesePressBlock.STAGE) != stage) {
            level.setBlock(worldPosition, state.setValue(CheesePressBlock.STAGE, stage), Block.UPDATE_CLIENTS);
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Pressed", pressed);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        pressed = Math.max(0, tag.getInt("Pressed"));
    }
}
