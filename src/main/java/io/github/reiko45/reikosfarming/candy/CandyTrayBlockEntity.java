package io.github.reiko45.reikosfarming.candy;

import io.github.reiko45.reikosfarming.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A batch of candy setting in a Candy Tray: what it cuts into, and how long it has set. It sets in {@code candyTraySetTime}
 * ticks, twice as fast beside ice or snow ({@link Candy#CANDY_COOLERS}) or anywhere it snows.
 */
public class CandyTrayBlockEntity extends BlockEntity {
    private ItemStack candy = ItemStack.EMPTY;
    private int setTicks;

    public CandyTrayBlockEntity(BlockPos pos, BlockState state) {
        super(Candy.CANDY_TRAY_BLOCK_ENTITY.get(), pos, state);
    }

    public boolean isEmpty() {
        return candy.isEmpty();
    }

    /** What the batch cuts into. */
    public ItemStack candy() {
        return candy.copy();
    }

    /** How long it takes to set ({@code candyTraySetTime}). */
    public static int setTime() {
        return Config.SPEC.isLoaded() ? Config.CANDY_TRAY_SET_TIME.get() : Config.CANDY_TRAY_SET_TIME.getDefault();
    }

    public boolean isSet() {
        return !candy.isEmpty() && setTicks >= setTime();
    }

    /** How far it has set, 0 to 1. */
    public float setProgress() {
        return candy.isEmpty() ? 0.0F : Math.min(1.0F, setTicks / (float) Math.max(1, setTime()));
    }

    /** Pours a batch in: {@code candy} once it's set, looking like {@code look} in the tray. */
    public void fill(ItemStack candy, TrayLook look) {
        this.candy = candy.copy();
        setTicks = 0;
        show(look, false);
        setChanged();
    }

    /** Whether it sets twice as fast where it is: beside ice or snow, or somewhere it snows. */
    public boolean isCold() {
        if (level == null) {
            return false;
        }
        for (Direction side : Direction.values()) {
            if (level.getBlockState(worldPosition.relative(side)).is(Candy.CANDY_COOLERS)) {
                return true;
            }
        }
        return level.getBiome(worldPosition).value().coldEnoughToSnow(worldPosition);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CandyTrayBlockEntity tray) {
        tray.setFor(1);
    }

    /** {@code ticks} ticks of the candy setting (twice that somewhere cold). */
    public void setFor(int ticks) {
        if (candy.isEmpty() || isSet()) {
            return;
        }
        setTicks = Math.min(setTime(), setTicks + (isCold() ? ticks * 2 : ticks));
        setChanged();
        if (isSet()) {
            show(getBlockState().getValue(CandyTrayBlock.LOOK), true);
        }
    }

    /** Takes the set candy out, cut in pieces, and empties the tray. Returns nothing if it hasn't set. */
    public ItemStack cut() {
        if (!isSet()) {
            return ItemStack.EMPTY;
        }
        ItemStack pieces = candy;
        candy = ItemStack.EMPTY;
        setTicks = 0;
        show(TrayLook.NONE, false);
        setChanged();
        return pieces;
    }

    private void show(TrayLook look, boolean set) {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(CandyTrayBlock.LOOK)) {
            return;
        }
        BlockState shown = state.setValue(CandyTrayBlock.LOOK, look).setValue(CandyTrayBlock.SET, set);
        if (shown != state) {
            level.setBlock(worldPosition, shown, Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!candy.isEmpty()) {
            tag.put("Candy", candy.save(registries));
        }
        tag.putInt("SetTicks", setTicks);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        candy = tag.contains("Candy") ? ItemStack.parse(registries, tag.getCompound("Candy")).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
        setTicks = tag.getInt("SetTicks");
    }
}
