package io.github.reiko45.reikosfarming.pigfarm;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.compost.Composting;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HayBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * A Pigsty's straw bedding and the Manure the pigs living there make of it.
 *
 * <ul>
 *   <li>Every {@value #HOUSE_INTERVAL} ticks it looks round for pigs within {@code pigstyRadius} blocks. While it's bedded and
 *       not too filthy (less than {@value #MANURE_CAPACITY} Manure in it), they live there ({@link PigFarming#isHoused}).</li>
 *   <li>For every {@code pigstyBeddingTime} ticks grown pigs live there, they foul one straw of bedding into a Manure.</li>
 * </ul>
 */
public class PigstyBlockEntity extends BlockEntity {
    /** How much bedding fits, in straws (a bale is {@value #STRAW_PER_BALE}). */
    public static final int BEDDING_CAPACITY = 32;
    /** Straw a hay or straw bale is worth. */
    public static final int STRAW_PER_BALE = 9;
    /** How much Manure it holds before it's too filthy to live in. */
    public static final int MANURE_CAPACITY = 16;
    /** How often it looks round for the pigs living there, in ticks. */
    public static final int HOUSE_INTERVAL = 100;
    /** How far up and down it reaches. */
    public static final int HEIGHT = 2;

    private int bedding;
    private int manure;
    /** Ticks pigs have lived here since they last fouled a straw. */
    private int soiling;
    private int houseClock;
    /** How many grown pigs it saw living here last time it looked. */
    private int residents;
    private final IItemHandler itemHandler = new StyItemHandler();

    public PigstyBlockEntity(BlockPos pos, BlockState state) {
        super(PigFarming.PIGSTY_BLOCK_ENTITY.get(), pos, state);
    }

    public int bedding() {
        return bedding;
    }

    public int manure() {
        return manure;
    }

    /** How many grown pigs lived here when it last looked. */
    public int residents() {
        return residents;
    }

    /** Whether pigs can live here: it's bedded, and not too filthy. */
    public boolean isLivable() {
        return bedding > 0 && manure < MANURE_CAPACITY;
    }

    public void setBedding(int amount) {
        bedding = Math.max(0, Math.min(BEDDING_CAPACITY, amount));
        changed();
    }

    public void setManure(int amount) {
        manure = Math.max(0, Math.min(MANURE_CAPACITY, amount));
        changed();
    }

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState state = getBlockState();
            boolean bedded = bedding > 0;
            if (state.hasProperty(PigstyBlock.BEDDED) && state.getValue(PigstyBlock.BEDDED) != bedded) {
                level.setBlock(worldPosition, state.setValue(PigstyBlock.BEDDED, bedded), Block.UPDATE_CLIENTS);
            }
        }
    }

    /** Whether {@code stack} beds a sty: straw (wheat) or a bale. */
    public static boolean isBedding(ItemStack stack) {
        return stack.is(PigFarming.BEDDING);
    }

    /** How many straws of bedding one of {@code stack} is: {@value #STRAW_PER_BALE} for a bale, else one. */
    public static int strawIn(ItemStack stack) {
        return stack.getItem() instanceof BlockItem block && block.getBlock() instanceof HayBlock ? STRAW_PER_BALE : 1;
    }

    /** Beds the sty with as much of {@code stack} as fits, and only whole bales. Returns how many items went in. */
    public int insertBedding(ItemStack stack, boolean simulate) {
        if (!isBedding(stack)) {
            return 0;
        }
        int each = strawIn(stack);
        int count = Math.max(0, Math.min(stack.getCount(), (BEDDING_CAPACITY - bedding) / each));
        if (count > 0 && !simulate) {
            setBedding(bedding + count * each);
        }
        return count;
    }

    /** Takes all the Manure out, as when it's mucked out with a shovel. */
    public ItemStack muckOut() {
        if (manure <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack out = new ItemStack(Composting.MANURE.get(), manure);
        setManure(0);
        return out;
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    /** The space whose pigs live here. */
    public AABB reach() {
        int radius = Config.SPEC.isLoaded() ? Config.PIGSTY_RADIUS.get() : Config.PIGSTY_RADIUS.getDefault();
        return new AABB(worldPosition).inflate(radius, HEIGHT, radius);
    }

    /** Called every tick on the server. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, PigstyBlockEntity sty) {
        if (++sty.houseClock < HOUSE_INTERVAL) {
            return;
        }
        sty.houseClock = 0;
        sty.lookRound((ServerLevel) level, HOUSE_INTERVAL);
    }

    /**
     * Looks round for the pigs living here, {@code ticks} after it last did: while it's livable, they live here, and the grown
     * ones foul the bedding. Returns how many grown pigs live here.
     */
    public int lookRound(ServerLevel level, int ticks) {
        residents = 0;
        if (!isLivable()) {
            return 0;
        }
        List<Animal> pigs = level.getEntitiesOfClass(Animal.class, reach(), animal -> animal.isAlive() && PigFarming.isPig(animal));
        for (Animal pig : pigs) {
            PigFarming.house(pig);
            if (!pig.isBaby()) {
                residents++;
            }
        }
        if (residents > 0) {
            soiling += ticks;
            int every = Config.SPEC.isLoaded() ? Config.PIGSTY_BEDDING_TIME.get() : Config.PIGSTY_BEDDING_TIME.getDefault();
            if (soiling >= every) {
                soiling = 0;
                bedding = Math.max(0, bedding - 1);
                manure = Math.min(MANURE_CAPACITY, manure + 1);
                changed();
            }
        }
        setChanged();
        return residents;
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Bedding", bedding);
        tag.putInt("Manure", manure);
        tag.putInt("Soiling", soiling);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        bedding = Math.max(0, Math.min(BEDDING_CAPACITY, tag.getInt("Bedding")));
        manure = Math.max(0, Math.min(MANURE_CAPACITY, tag.getInt("Manure")));
        soiling = Math.max(0, tag.getInt("Soiling"));
    }

    /**
     * Slot 0 holds the Manure, which hoppers and pipes can take out. Slot 1 takes bedding in and always looks empty, so a
     * hopper can keep the sty bedded.
     */
    private final class StyItemHandler implements IItemHandler {
        private static final int MANURE_SLOT = 0;
        private static final int BEDDING_SLOT = 1;

        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == MANURE_SLOT && manure > 0 ? new ItemStack(Composting.MANURE.get(), manure) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot != BEDDING_SLOT) {
                return stack;
            }
            int moved = insertBedding(stack, simulate);
            return moved == 0 ? stack : stack.copyWithCount(stack.getCount() - moved);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != MANURE_SLOT || manure <= 0 || amount <= 0) {
                return ItemStack.EMPTY;
            }
            int taken = Math.min(amount, manure);
            if (!simulate) {
                setManure(manure - taken);
            }
            return new ItemStack(Composting.MANURE.get(), taken);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == MANURE_SLOT ? MANURE_CAPACITY : 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == BEDDING_SLOT && isBedding(stack);
        }
    }
}
