package io.github.reiko45.reikosfarming.icehouse;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.cellar.RootCellars;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * The ice in an Ice Box, how fast it's melting, and the drinks chilling in it.
 *
 * <p>Ice is counted in blocks of ice, up to {@code iceBoxCapacity}. Each block lasts {@code iceBoxMeltTime} ticks in the
 * open in a temperate biome; {@link #meltRate} says how much faster or slower it melts where the box stands.
 *
 * <p>Four spots hold drinks. A drink that isn't chilled yet chills after {@code iceBoxChillTime} ticks while there's ice
 * in the box; every {@code iceBoxDrinksPerIce} drinks chilled use up a block of ice.
 */
public class IceBoxBlockEntity extends BlockEntity {
    public static final int SLOTS = 4;
    /** Ticks between melting and chilling steps. */
    public static final int STEP = 20;
    /** How much slower ice melts in a root cellar: an ice house. */
    public static final double CELLAR_RATE = 0.25;
    /** How much each side packed with insulation takes off the melting rate. */
    public static final double INSULATION_PER_SIDE = 0.15;

    private final NonNullList<ItemStack> drinks = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    /** Ticks each spot's drinks have chilled. */
    private final int[] chilling = new int[SLOTS];
    private final IItemHandler itemHandler = new IceBoxItemHandler();
    /** Blocks of ice in the box. */
    private int ice;
    /** How far the next block of ice has melted, in ticks at the temperate rate. */
    private double melted;
    /** Drinks the last block of ice taken can still chill. */
    private int chillsLeft;
    private int clock;

    public IceBoxBlockEntity(BlockPos pos, BlockState state) {
        super(IceHouse.ICE_BOX_BLOCK_ENTITY.get(), pos, state);
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    /** Blocks of ice in the box. */
    public int ice() {
        return ice;
    }

    public static int capacity() {
        return Config.ICE_BOX_CAPACITY.get();
    }

    /** The drinks in each spot. Don't change the stacks. */
    public NonNullList<ItemStack> drinks() {
        return drinks;
    }

    /** How many drinks are waiting to be chilled. */
    public int chillingCount() {
        int count = 0;
        for (ItemStack drink : drinks) {
            if (ChilledDrinks.needsChilling(drink)) {
                count += drink.getCount();
            }
        }
        return count;
    }

    /** How many chilled drinks are in the box. */
    public int chilledCount() {
        int count = 0;
        for (ItemStack drink : drinks) {
            if (ChilledDrinks.isChilled(drink)) {
                count += drink.getCount();
            }
        }
        return count;
    }

    // --- Ice

    /**
     * Puts in as much of {@code stack} as fits, as ice. Doesn't change {@code stack}: returns how many items went in (0 if it
     * isn't ice or there's no room for one).
     */
    public int addIce(ItemStack stack, boolean simulate) {
        int value = IceHouse.iceValue(stack);
        if (value <= 0) {
            return 0;
        }
        int fits = Math.min(stack.getCount(), (capacity() - ice) / value);
        if (fits <= 0) {
            return 0;
        }
        if (!simulate) {
            ice += fits * value;
            changed(true);
        }
        return fits;
    }

    /** Sets how much ice is in the box (for tests and commands). */
    public void setIce(int blocks) {
        ice = Mth.clamp(blocks, 0, capacity());
        changed(true);
    }

    /** Takes one block of ice out of the box, for an Ice Cream Maker beside it. Returns false if there's none. */
    public boolean takeIce() {
        if (ice <= 0) {
            return false;
        }
        ice--;
        changed(true);
        return true;
    }

    /**
     * How fast ice melts here, as a multiple of the temperate rate: 0 where it's cold enough to snow, half in a cool biome,
     * twice in a hot one and four times in the Nether; a quarter of that in a root cellar, and 15% less for each side packed
     * with hay, wool, snow or ice.
     */
    public double meltRate() {
        if (level == null) {
            return 1.0;
        }
        Holder<Biome> biome = level.getBiome(worldPosition);
        boolean cold = biome.value().coldEnoughToSnow(worldPosition);
        float temperature = biome.value().getBaseTemperature();
        int sides = 0;
        for (Direction side : Direction.values()) {
            if (level.getBlockState(worldPosition.relative(side)).is(IceHouse.ICE_INSULATION)) {
                sides++;
            }
        }
        return meltRate(climate(cold, temperature, level.dimensionType().ultraWarm()), RootCellars.isInCellar(level, worldPosition), sides);
    }

    /** How warm the place is for ice: 0 (snowy), 0.5 (cool), 1 (temperate), 2 (hot) or 4 (the Nether). */
    public static double climate(boolean coldEnoughToSnow, float baseTemperature, boolean ultraWarm) {
        if (ultraWarm) {
            return 4.0;
        }
        if (coldEnoughToSnow) {
            return 0.0;
        }
        if (baseTemperature >= 1.5F) {
            return 2.0;
        }
        return baseTemperature < 0.5F ? 0.5 : 1.0;
    }

    /** {@link #meltRate()} worked out from how warm it is, whether it's in a root cellar, and how many sides are insulated. */
    public static double meltRate(double climate, boolean inCellar, int insulatedSides) {
        double rate = climate * (inCellar ? CELLAR_RATE : 1.0);
        return rate * Math.max(0.0, 1.0 - INSULATION_PER_SIDE * Mth.clamp(insulatedSides, 0, 6));
    }

    /** Roughly how many ticks the ice in the box will last here, or -1 if it won't melt. */
    public long ticksLeft() {
        int meltTime = Config.ICE_BOX_MELT_TIME.get();
        double rate = meltRate();
        if (meltTime <= 0 || rate <= 0.0 || ice <= 0) {
            return ice <= 0 ? 0 : -1;
        }
        return (long) ((ice * (double) meltTime - melted) / rate);
    }

    // --- Drinks

    /**
     * Puts as much of {@code stack} as fits in a spot, if it's a drink that isn't chilled yet: the same drink first, then an
     * empty spot. Doesn't change {@code stack}: returns how many went in.
     */
    public int addDrink(ItemStack stack, boolean simulate) {
        if (!ChilledDrinks.needsChilling(stack)) {
            return 0;
        }
        ItemStack left = stack.copy();
        for (boolean same : new boolean[] {true, false}) {
            for (int slot = 0; slot < SLOTS && !left.isEmpty(); slot++) {
                ItemStack there = drinks.get(slot);
                if (there.isEmpty() == same) {
                    continue;
                }
                if (!there.isEmpty() && !ItemStack.isSameItemSameComponents(there, left)) {
                    continue;
                }
                int taken = Math.min(left.getCount(), left.getMaxStackSize() - there.getCount());
                if (taken <= 0) {
                    continue;
                }
                if (!simulate) {
                    // New drinks share the stack's progress: as if the whole stack had chilled that much less.
                    chilling[slot] = there.isEmpty() ? 0 : (int) ((long) chilling[slot] * there.getCount() / (there.getCount() + taken));
                    drinks.set(slot, left.copyWithCount(there.getCount() + taken));
                }
                left.shrink(taken);
            }
        }
        int added = stack.getCount() - left.getCount();
        if (added > 0 && !simulate) {
            changed(false);
        }
        return added;
    }

    /** Takes out all the chilled drinks, or with {@code everything}, every drink. */
    public List<ItemStack> takeDrinks(boolean everything) {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack drink = drinks.get(slot);
            if (!drink.isEmpty() && (everything || ChilledDrinks.isChilled(drink))) {
                taken.add(drink);
                drinks.set(slot, ItemStack.EMPTY);
                chilling[slot] = 0;
            }
        }
        if (!taken.isEmpty()) {
            changed(false);
        }
        return taken;
    }

    // --- Ticking

    public static void serverTick(Level level, BlockPos pos, BlockState state, IceBoxBlockEntity box) {
        if (++box.clock >= STEP) {
            box.clock = 0;
            box.step(STEP);
        }
    }

    /** Lets {@code ticks} pass: the ice melts a little and the drinks chill. */
    public void step(int ticks) {
        melt(ticks);
        chill(ticks);
    }

    /** Lets the ice melt for {@code ticks} at the rate it melts here. */
    public void melt(int ticks) {
        int meltTime = Config.ICE_BOX_MELT_TIME.get();
        if (ice <= 0 || meltTime <= 0) {
            melted = 0;
            return;
        }
        double rate = meltRate();
        if (rate <= 0.0) {
            return;
        }
        melted += ticks * rate;
        boolean changed = false;
        while (melted >= meltTime && ice > 0) {
            melted -= meltTime;
            ice--;
            changed = true;
        }
        if (ice <= 0) {
            melted = 0;
        }
        if (changed) {
            if (level != null && ice == 0) {
                level.playSound(null, worldPosition, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.4F, 1.4F);
            }
            changed(true);
        } else {
            setChanged();
        }
    }

    /** Lets the drinks chill for {@code ticks}, while there's ice; those that are done use up their share of it. */
    public void chill(int ticks) {
        int chillTime = Config.ICE_BOX_CHILL_TIME.get();
        boolean changed = false;
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack drink = drinks.get(slot);
            if (!ChilledDrinks.needsChilling(drink) || (ice <= 0 && chillsLeft <= 0)) {
                continue;
            }
            chilling[slot] = Math.min(chillTime, chilling[slot] + ticks);
            if (chilling[slot] < chillTime) {
                continue;
            }
            // Done: it uses up its share of the ice, if there's enough left.
            while (chillsLeft < drink.getCount() && ice > 0) {
                ice--;
                chillsLeft += Config.ICE_BOX_DRINKS_PER_ICE.get();
            }
            if (chillsLeft < drink.getCount()) {
                continue;
            }
            chillsLeft -= drink.getCount();
            drinks.set(slot, ChilledDrinks.chilled(drink));
            chilling[slot] = 0;
            changed = true;
        }
        if (changed) {
            if (level != null) {
                level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.5F, 1.6F);
            }
            changed(true);
        }
    }

    /** How far the drinks in {@code slot} have chilled, 0 to 1. */
    public float chilled(int slot) {
        ItemStack drink = drinks.get(slot);
        if (ChilledDrinks.isChilled(drink)) {
            return 1.0F;
        }
        return ChilledDrinks.needsChilling(drink) ? Mth.clamp((float) chilling[slot] / Config.ICE_BOX_CHILL_TIME.get(), 0.0F, 1.0F) : 0.0F;
    }

    /** The ice in the box as items, for when the box is broken: blue ice, packed ice and ice, as few as can be. */
    public List<ItemStack> iceAsItems() {
        List<ItemStack> items = new ArrayList<>();
        int left = ice;
        int[] values = {81, 9, 1};
        ItemStack[] kinds = {new ItemStack(Items.BLUE_ICE), new ItemStack(Items.PACKED_ICE), new ItemStack(Items.ICE)};
        for (int i = 0; i < values.length; i++) {
            int count = left / values[i];
            left -= count * values[i];
            while (count > 0) {
                int stack = Math.min(64, count);
                items.add(kinds[i].copyWithCount(stack));
                count -= stack;
            }
        }
        return items;
    }

    /** How full of ice the box looks: 0 (none) to 4 (full). */
    public int fillLevel() {
        if (ice <= 0) {
            return 0;
        }
        return Mth.clamp(1 + ice * 4 / Math.max(1, capacity()), 1, 4);
    }

    /** Saves, shows the ice level on the block, and lets players nearby see the drinks. */
    private void changed(boolean iceChanged) {
        setChanged();
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (iceChanged && state.hasProperty(IceBoxBlock.FILL) && state.getValue(IceBoxBlock.FILL) != fillLevel()) {
            level.setBlock(worldPosition, state.setValue(IceBoxBlock.FILL, fillLevel()), Block.UPDATE_CLIENTS);
        } else {
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, drinks, true, registries);
        tag.putIntArray("Chilling", chilling);
        tag.putInt("Ice", ice);
        tag.putDouble("Melted", melted);
        tag.putInt("ChillsLeft", chillsLeft);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        drinks.clear();
        ContainerHelper.loadAllItems(tag, drinks, registries);
        int[] saved = tag.getIntArray("Chilling");
        for (int slot = 0; slot < SLOTS; slot++) {
            chilling[slot] = slot < saved.length ? saved[slot] : 0;
        }
        ice = Math.max(0, tag.getInt("Ice"));
        melted = Math.max(0.0, tag.getDouble("Melted"));
        chillsLeft = Math.max(0, tag.getInt("ChillsLeft"));
    }

    /** Players nearby see the drinks standing in the ice. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ContainerHelper.saveAllItems(tag, drinks, true, registries);
        tag.putInt("Ice", ice);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /**
     * Slot 0 takes ice in (and shows nothing); slots 1 to 4 are the drink spots, which take drinks in and give only chilled
     * drinks out.
     */
    private final class IceBoxItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return SLOTS + 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == 0 ? ItemStack.EMPTY : drinks.get(slot - 1);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty()) {
                return stack;
            }
            int taken;
            if (slot == 0) {
                taken = addIce(stack, simulate);
            } else {
                taken = ChilledDrinks.needsChilling(stack) ? insertInto(slot - 1, stack, simulate) : 0;
            }
            return taken == 0 ? stack : stack.copyWithCount(stack.getCount() - taken);
        }

        private int insertInto(int spot, ItemStack stack, boolean simulate) {
            ItemStack there = drinks.get(spot);
            if (!there.isEmpty() && !ItemStack.isSameItemSameComponents(there, stack)) {
                return 0;
            }
            int taken = Math.min(stack.getCount(), stack.getMaxStackSize() - there.getCount());
            if (taken > 0 && !simulate) {
                chilling[spot] = there.isEmpty() ? 0 : (int) ((long) chilling[spot] * there.getCount() / (there.getCount() + taken));
                drinks.set(spot, stack.copyWithCount(there.getCount() + taken));
                changed(false);
            }
            return Math.max(0, taken);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot == 0 || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack there = drinks.get(slot - 1);
            if (!ChilledDrinks.isChilled(there)) {
                return ItemStack.EMPTY;
            }
            ItemStack taken = there.copyWithCount(Math.min(amount, there.getCount()));
            if (!simulate) {
                if (taken.getCount() >= there.getCount()) {
                    drinks.set(slot - 1, ItemStack.EMPTY);
                    chilling[slot - 1] = 0;
                } else {
                    drinks.set(slot - 1, there.copyWithCount(there.getCount() - taken.getCount()));
                }
                changed(false);
            }
            return taken;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 ? IceHouse.iceValue(stack) > 0 : ChilledDrinks.needsChilling(stack);
        }
    }
}
