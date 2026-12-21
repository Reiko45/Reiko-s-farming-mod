package io.github.reiko45.reikosfarming.guineapig;

import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HayBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * A Guinea Pig Hutch: home to the guinea pigs round it, and the straw bedding they leave their manure in. See
 * {@link GuineaPigs}.
 *
 * <ul>
 *   <li>Every {@value #SCAN_INTERVAL} ticks it looks in on the guinea pigs within {@code guineaPigHutchRadius} blocks: wild ones
 *       move in, and those that live here are kept from wandering off. While it's bedded and not too dirty (less than
 *       {@value #MANURE_CAPACITY} manure in it), they're housed, which cheers them up.</li>
 *   <li>Every {@code guineaPigHutchTime} ticks the nearest {@code guineaPigsPerHutch} grown guinea pigs living at a housing
 *       hutch leave their droppings in its bedding ({@link GuineaPigs#manureFrom}), using up one straw.</li>
 *   <li>Hoppers and pipes take the manure out of slot 0 and put bedding in through slot 1; a shovel mucks it out by hand.</li>
 * </ul>
 */
public class GuineaPigHutchBlockEntity extends BlockEntity {
    /** How much bedding fits, in straws (a bale is {@value #STRAW_PER_BALE}). */
    public static final int BEDDING_CAPACITY = 18;
    /** Straw a hay or straw bale is worth. */
    public static final int STRAW_PER_BALE = 9;
    /** How much manure it holds before it's too dirty to cheer anyone up, and takes no more. */
    public static final int MANURE_CAPACITY = 16;
    /** From how much manure it looks soiled. */
    public static final int SOILED_FROM = 8;
    /** How often it looks in on its guinea pigs, in ticks. */
    public static final int SCAN_INTERVAL = 100;
    /** How far up and down it reaches. */
    public static final int HEIGHT = 2;
    /** How far, besides the hutch's reach, a guinea pig can stray (on a lead, say) and still live there. */
    public static final int STRAY_SLACK = 4;

    private int bedding;
    private int manure;
    /** Ticks since its guinea pigs last left their manure. */
    private int soilTimer;
    /** How many guinea pigs (and how many grown) it saw living here last time it looked. */
    private int residents;
    private int grownResidents;
    private final IItemHandler itemHandler = new HutchItemHandler();

    public GuineaPigHutchBlockEntity(BlockPos pos, BlockState state) {
        super(GuineaPigs.HUTCH_BLOCK_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, GuineaPigHutchBlockEntity hutch) {
        if (!(level instanceof ServerLevel serverLevel)
                || Math.floorMod(level.getGameTime() + Mth.getSeed(pos), SCAN_INTERVAL) != 0) {
            return;
        }
        hutch.lookIn(serverLevel, SCAN_INTERVAL);
    }

    // --- Bedding and manure

    public int bedding() {
        return bedding;
    }

    public int manure() {
        return manure;
    }

    /** How many guinea pigs lived here when it last looked in. */
    public int residents() {
        return residents;
    }

    /** How many grown guinea pigs lived here when it last looked in. */
    public int grownResidents() {
        return grownResidents;
    }

    /** Whether it houses its guinea pigs: it's bedded, and not too dirty. */
    public boolean isHousing() {
        return bedding > 0 && !isDirty();
    }

    /** Whether it's so full of manure it needs mucking out. */
    public boolean isDirty() {
        return manure >= MANURE_CAPACITY;
    }

    public void setBedding(int amount) {
        bedding = Mth.clamp(amount, 0, BEDDING_CAPACITY);
        changed();
    }

    public void setManure(int amount) {
        manure = Mth.clamp(amount, 0, MANURE_CAPACITY);
        changed();
    }

    /** Whether {@code stack} beds a hutch: straw (wheat) or a bale. */
    public static boolean isBedding(ItemStack stack) {
        return stack.is(GuineaPigs.BEDDING);
    }

    /** How many straws of bedding one of {@code stack} is: {@value #STRAW_PER_BALE} for a bale, else one. */
    public static int strawIn(ItemStack stack) {
        return stack.getItem() instanceof BlockItem block && block.getBlock() instanceof HayBlock ? STRAW_PER_BALE : 1;
    }

    /** Beds the hutch with as much of {@code stack} as fits, and only whole bales. Returns how many items went in. */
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

    /** Takes all the manure out, as when it's mucked out with a shovel. */
    public ItemStack muckOut() {
        if (manure <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack out = new ItemStack(GuineaPigs.MANURE.get(), manure);
        setManure(0);
        return out;
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    // --- Its guinea pigs

    /** The area the hutch looks after. */
    public AABB reach() {
        int radius = GuineaPigs.hutchRadius();
        return new AABB(worldPosition).inflate(radius, HEIGHT, radius);
    }

    /**
     * Looks in on the guinea pigs round it, {@code ticks} after it last did: wild ones in reach move in, those that live here are
     * kept near, and while it's housing them they're housed; then, when it's time, the grown ones leave their manure. Returns the
     * guinea pigs that live here, nearest first.
     */
    public List<GuineaPigEntity> lookIn(ServerLevel level, int ticks) {
        List<GuineaPigEntity> living = new ArrayList<>();
        for (GuineaPigEntity pig : level.getEntitiesOfClass(GuineaPigEntity.class, reach(), GuineaPigEntity::isAlive)) {
            BlockPos home = pig.getHutch();
            if (home == null) {
                pig.moveIntoHutch(worldPosition);
                living.add(pig);
            } else if (home.equals(worldPosition)) {
                pig.stayNearHutch();
                living.add(pig);
            }
        }
        living.sort(Comparator.comparingDouble(pig -> worldPosition.distToCenterSqr(pig.position())));
        residents = living.size();
        grownResidents = (int) living.stream().filter(pig -> !pig.isBaby()).count();
        if (isHousing()) {
            living.forEach(GuineaPigEntity::house);
        }
        if (grownResidents > 0 && isHousing()) {
            soilTimer += ticks;
            if (soilTimer >= GuineaPigs.hutchTime()) {
                soilTimer = 0;
                soil(level, living);
            }
        }
        setChanged();
        return living;
    }

    /**
     * The nearest {@code guineaPigsPerHutch} grown guinea pigs among {@code living} leave their manure in the bedding, using up a
     * straw (what doesn't fit is lost). Returns how much manure went in.
     */
    public int soil(ServerLevel level, List<GuineaPigEntity> living) {
        if (!isHousing()) {
            return 0;
        }
        int limit = GuineaPigs.pigsPerHutch();
        int counted = 0;
        int left = 0;
        for (GuineaPigEntity pig : living) {
            if (pig.isBaby()) {
                continue;
            }
            if (counted++ >= limit) {
                break;
            }
            left += GuineaPigs.manureFrom(pig, level.getRandom());
        }
        if (counted == 0) {
            return 0;
        }
        int added = Math.min(left, MANURE_CAPACITY - manure);
        manure += added;
        bedding = Math.max(0, bedding - 1);
        changed();
        if (added > 0) {
            // Left by the guinea pigs themselves, so it goes in the nearest farmer's Farm Ledger, like a rabbit's shed fur.
            FarmLedger.recordGoods(level, Vec3.atCenterOf(worldPosition), null, new ItemStack(GuineaPigs.MANURE.get(), added));
        }
        return added;
    }

    /** The guinea pigs that live here, nearest first. */
    public List<GuineaPigEntity> livingHere(ServerLevel level) {
        List<GuineaPigEntity> living = new ArrayList<>(level.getEntitiesOfClass(GuineaPigEntity.class, reach().inflate(STRAY_SLACK),
                pig -> pig.isAlive() && worldPosition.equals(pig.getHutch())));
        living.sort(Comparator.comparingDouble(pig -> worldPosition.distToCenterSqr(pig.position())));
        return living;
    }

    /** Saves, updates comparators, and shows the bedding (and how soiled it is). */
    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState state = getBlockState();
            int litter = bedding <= 0 && manure <= 0 ? 0 : manure >= SOILED_FROM ? 2 : 1;
            if (state.hasProperty(GuineaPigHutchBlock.LITTER) && state.getValue(GuineaPigHutchBlock.LITTER) != litter) {
                level.setBlock(worldPosition, state.setValue(GuineaPigHutchBlock.LITTER, litter), Block.UPDATE_ALL);
            }
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Bedding", bedding);
        tag.putInt("Manure", manure);
        tag.putInt("SoilTimer", soilTimer);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        bedding = Mth.clamp(tag.getInt("Bedding"), 0, BEDDING_CAPACITY);
        manure = Mth.clamp(tag.getInt("Manure"), 0, MANURE_CAPACITY);
        soilTimer = Math.max(0, tag.getInt("SoilTimer"));
    }

    /**
     * Slot 0 holds the manure, which hoppers and pipes can take out. Slot 1 takes bedding in and always looks empty, so a hopper
     * can keep the hutch bedded.
     */
    private final class HutchItemHandler implements IItemHandler {
        private static final int MANURE_SLOT = 0;
        private static final int BEDDING_SLOT = 1;

        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == MANURE_SLOT && manure > 0 ? new ItemStack(GuineaPigs.MANURE.get(), manure) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot != BEDDING_SLOT) {
                return stack;
            }
            int moved = insertBedding(stack, simulate);
            return moved <= 0 ? stack : stack.copyWithCount(stack.getCount() - moved);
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
            return new ItemStack(GuineaPigs.MANURE.get(), taken);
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
