package io.github.reiko45.reikosfarming.candy;

import io.github.reiko45.reikosfarming.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Cotton Candy Spinner's sugar, the floss spun in its bowl, and the colour it's spun in. Each sugar takes
 * {@code cottonCandySpinnerTurns} turns of the crank over a fire to spin into one cotton candy's worth of floss; the bowl holds four.
 */
public class CottonCandySpinnerBlockEntity extends BlockEntity {
    public static final int MAX_SUGAR = 4;
    public static final int MAX_FLOSS = CottonCandySpinnerBlock.MAX_FLOSS;

    private int sugar;
    private int floss;
    private int turns;
    private int color = CottonCandyItem.DEFAULT_COLOR;

    public CottonCandySpinnerBlockEntity(BlockPos pos, BlockState state) {
        super(Candy.COTTON_CANDY_SPINNER_BLOCK_ENTITY.get(), pos, state);
    }

    public int sugar() {
        return sugar;
    }

    public int floss() {
        return floss;
    }

    public int turns() {
        return turns;
    }

    /** The colour it spins: a dye's, or pink. */
    public int color() {
        return color;
    }

    /** Turns of the crank each sugar takes ({@code cottonCandySpinnerTurns}). */
    public static int turnsNeeded() {
        return Config.SPEC.isLoaded() ? Config.COTTON_CANDY_SPINNER_TURNS.get() : Config.COTTON_CANDY_SPINNER_TURNS.getDefault();
    }

    public static boolean isSugar(ItemStack stack) {
        return stack.is(Candy.COTTON_CANDY_SUGARS);
    }

    /** Puts one sugar in, if there's room. */
    public boolean addSugar(ItemStack stack) {
        if (!isSugar(stack) || sugar >= MAX_SUGAR) {
            return false;
        }
        sugar++;
        changed();
        return true;
    }

    /** Sets the colour it spins, if the bowl is empty: floss already spun keeps its colour. */
    public boolean dye(int rgb) {
        if (floss > 0 || rgb == color) {
            return false;
        }
        color = rgb;
        changed();
        return true;
    }

    public enum Turn {
        /** The crank turned, and spun more of the sugar. */
        TURNED,
        /** The crank turned, and a sugar's worth of floss is done. */
        SPUN,
        /** Nothing to spin. */
        NO_SUGAR,
        /** No fire under it: the sugar won't melt. */
        NO_FIRE,
        /** The bowl is full of floss. */
        FULL
    }

    /** A turn of the crank: a right-click's worth. */
    public Turn turn() {
        if (level == null) {
            return Turn.NO_FIRE;
        }
        if (floss >= MAX_FLOSS) {
            return Turn.FULL;
        }
        if (sugar <= 0) {
            return Turn.NO_SUGAR;
        }
        if (!CandyPotBlockEntity.isHeated(level, worldPosition)) {
            return Turn.NO_FIRE;
        }
        turns++;
        if (turns < turnsNeeded()) {
            changed();
            return Turn.TURNED;
        }
        turns = 0;
        sugar--;
        floss++;
        changed();
        return Turn.SPUN;
    }

    /** Twirls one cotton candy's worth of floss off onto a stick. Returns nothing if the bowl is empty. */
    public ItemStack twirl() {
        if (floss <= 0) {
            return ItemStack.EMPTY;
        }
        floss--;
        int spunColor = color;
        if (floss == 0 && sugar == 0) {
            color = CottonCandyItem.DEFAULT_COLOR;
        }
        changed();
        return CottonCandyItem.of(spunColor);
    }

    private void changed() {
        setChanged();
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (state.hasProperty(CottonCandySpinnerBlock.FLOSS) && state.getValue(CottonCandySpinnerBlock.FLOSS) != floss) {
            level.setBlock(worldPosition, state.setValue(CottonCandySpinnerBlock.FLOSS, floss), Block.UPDATE_ALL);
        } else {
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Sugar", sugar);
        tag.putInt("Floss", floss);
        tag.putInt("Turns", turns);
        tag.putInt("Color", color);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        sugar = Math.clamp(tag.getInt("Sugar"), 0, MAX_SUGAR);
        floss = Math.clamp(tag.getInt("Floss"), 0, MAX_FLOSS);
        turns = Math.max(0, tag.getInt("Turns"));
        color = tag.contains("Color") ? tag.getInt("Color") : CottonCandyItem.DEFAULT_COLOR;
        if (level != null && level.isClientSide()) {
            // The floss in the bowl is tinted from here: redraw it in its new colour.
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
