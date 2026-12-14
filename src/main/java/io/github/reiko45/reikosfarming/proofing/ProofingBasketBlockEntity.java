package io.github.reiko45.reikosfarming.proofing;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.caskwood.CaskWoods;
import io.github.reiko45.reikosfarming.cellar.RootCellars;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * A Proofing Basket and the dough rising in it: up to {@value #CAPACITY} of one kind of dough or levain, and how far it has risen.
 *
 * <p>Dough rises for {@code proofingTime} ticks: twice as fast somewhere warm ({@link CaskWoods#isWarm}: a lit oven, furnace or
 * campfire beside or under the basket, or a hot biome), at a quarter speed somewhere cold (a root cellar or a snowy biome). Risen,
 * it comes out {@link Proof#PROOFED proofed}, or {@link Proof#WARM proofed in warmth} if it did at least half its rising in the
 * warm. Left {@code proofingOverproofTime} more, it sags and comes out {@link Proof#OVER over-proofed}. Dough taken out before it
 * has risen comes out as it went in.
 */
public class ProofingBasketBlockEntity extends BlockEntity {
    /** How many dough it holds: a batch for the Bakery Oven. */
    public static final int CAPACITY = 8;
    /** How often it rises, in ticks. */
    static final int INTERVAL = 20;

    private ItemStack dough = ItemStack.EMPTY;
    /** How far the dough has risen, in ticks at room warmth. */
    private int rise;
    /** How much of {@link #rise} it did somewhere warm. */
    private int warmRise;
    private int clock;
    private final IItemHandler itemHandler = new BasketItemHandler();

    public ProofingBasketBlockEntity(BlockPos pos, BlockState state) {
        super(Proofing.PROOFING_BASKET_BLOCK_ENTITY.get(), pos, state);
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    public static int proofingTime() {
        return Config.PROOFING_TIME.get();
    }

    /** Ticks risen dough can wait before it over-proofs, or 0 if it never does. */
    public static int overproofTime() {
        return Config.PROOFING_OVERPROOF_TIME.get();
    }

    /** Whether {@code stack} can go in a basket to rise: dough or levain that hasn't been proofed already. */
    public static boolean canProof(ItemStack stack) {
        return !stack.isEmpty() && stack.is(Proofing.PROOFABLE) && !stack.has(Proofing.PROOF.get());
    }

    // --- What's in it

    /** The dough in it, as it went in. */
    public ItemStack dough() {
        return dough;
    }

    public boolean isEmpty() {
        return dough.isEmpty();
    }

    public int rise() {
        return rise;
    }

    public int warmRise() {
        return warmRise;
    }

    /** How far it has risen, from 0 to 1. */
    public float risen() {
        return dough.isEmpty() ? 0.0F : Math.min(1.0F, (float) rise / proofingTime());
    }

    /** Whether the dough has risen and is ready to bake (or has over-proofed). */
    public boolean isRisen() {
        return !dough.isEmpty() && rise >= proofingTime();
    }

    /** How the dough in it would come out now: null while it's still rising (or there's none). */
    @Nullable
    public Proof proof() {
        if (!isRisen()) {
            return null;
        }
        int over = overproofTime();
        if (over > 0 && rise >= proofingTime() + over) {
            return Proof.OVER;
        }
        return warmRise * 2 >= proofingTime() ? Proof.WARM : Proof.PROOFED;
    }

    /** How the dough looks in the basket. */
    public ProofingBasketBlock.Look look() {
        if (dough.isEmpty()) {
            return ProofingBasketBlock.Look.EMPTY;
        }
        Proof proof = proof();
        if (proof == Proof.OVER) {
            return ProofingBasketBlock.Look.OVER;
        }
        if (proof != null) {
            return ProofingBasketBlock.Look.RISEN;
        }
        return risen() < 0.5F ? ProofingBasketBlock.Look.SHAPED : ProofingBasketBlock.Look.RISING;
    }

    /** What comes out now: the dough with how it proofed, if it has risen, or as it went in if it hasn't. */
    public ItemStack contents() {
        if (dough.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack out = dough.copy();
        Proof proof = proof();
        if (proof != null) {
            out.set(Proofing.PROOF.get(), proof);
        }
        return out;
    }

    // --- Putting dough in and taking it out

    /**
     * Puts as much of {@code stack} in as fits, and returns how many that is (without taking them from it). Dough goes in only
     * with the same dough, while it's still rising; the new dough's rise is shared out with the old, so the basket rises as one.
     */
    public int add(ItemStack stack, boolean simulate) {
        if (!canProof(stack)) {
            return 0;
        }
        int room;
        if (dough.isEmpty()) {
            room = CAPACITY;
        } else if (ItemStack.isSameItemSameComponents(dough, stack) && !isRisen()) {
            room = CAPACITY - dough.getCount();
        } else {
            return 0;
        }
        int added = Math.min(room, Math.min(stack.getCount(), stack.getMaxStackSize()));
        if (added <= 0 || simulate) {
            return Math.max(0, added);
        }
        int before = dough.getCount();
        int total = before + added;
        rise = before == 0 ? 0 : (int) ((long) rise * before / total);
        warmRise = before == 0 ? 0 : (int) ((long) warmRise * before / total);
        dough = stack.copyWithCount(total);
        changed();
        return added;
    }

    /** Takes all the dough out (see {@link #contents}), and empties the basket. */
    public ItemStack take() {
        ItemStack out = contents();
        dough = ItemStack.EMPTY;
        rise = 0;
        warmRise = 0;
        if (!out.isEmpty()) {
            changed();
        }
        return out;
    }

    /** Sets how far it has risen, and how much of that in the warm, as a test might. */
    public void setRise(int rise, int warmRise) {
        this.rise = Math.max(0, rise);
        this.warmRise = Mth.clamp(warmRise, 0, this.rise);
        changed();
    }

    // --- Rising

    /** Whether it's somewhere warm, where dough rises twice as fast and better. */
    public boolean isWarm() {
        return level != null && CaskWoods.isWarm(level, worldPosition);
    }

    /** Whether it's somewhere cold, where dough rises at a quarter speed: a root cellar, or a biome where it snows. */
    public boolean isCold() {
        return level != null && (RootCellars.isInCellar(level, worldPosition) || level.getBiome(worldPosition).value().coldEnoughToSnow(worldPosition));
    }

    /** Lets {@code ticks} pass: twice as many of rising if it's {@code warm}, a quarter as many if it's {@code cold}. */
    public void rise(int ticks, boolean warm, boolean cold) {
        if (dough.isEmpty() || ticks <= 0) {
            return;
        }
        int gained = warm ? ticks * 2 : cold ? Math.max(1, ticks / 4) : ticks;
        int limit = proofingTime() + Math.max(overproofTime(), 0) + 1;
        if (rise >= limit) {
            return;
        }
        int stillToRise = Math.max(0, proofingTime() - rise);
        rise = Math.min(limit, rise + gained);
        if (warm) {
            warmRise += Math.min(gained, stillToRise);
        }
        changed();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ProofingBasketBlockEntity basket) {
        if (++basket.clock >= INTERVAL) {
            basket.clock = 0;
            if (!basket.isEmpty()) {
                boolean warm = basket.isWarm();
                basket.rise(INTERVAL, warm, !warm && basket.isCold());
            }
        }
    }

    private void changed() {
        setChanged();
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (state.hasProperty(ProofingBasketBlock.LOOK) && state.getValue(ProofingBasketBlock.LOOK) != look()) {
            level.setBlock(worldPosition, state.setValue(ProofingBasketBlock.LOOK, look()), Block.UPDATE_ALL);
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!dough.isEmpty()) {
            tag.put("Dough", dough.save(registries));
        }
        tag.putInt("Rise", rise);
        tag.putInt("WarmRise", warmRise);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        dough = tag.contains("Dough") ? ItemStack.parse(registries, tag.getCompound("Dough")).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
        rise = tag.getInt("Rise");
        warmRise = tag.getInt("WarmRise");
    }

    /** Hoppers put dough in from any side, and take it out only once it has risen. */
    private final class BasketItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return contents();
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            int added = add(stack, simulate);
            return added <= 0 ? stack : stack.copyWithCount(stack.getCount() - added);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (amount <= 0 || !isRisen()) {
                return ItemStack.EMPTY;
            }
            ItemStack out = contents();
            int taken = Math.min(amount, out.getCount());
            if (!simulate) {
                if (taken >= dough.getCount()) {
                    take();
                } else {
                    dough.shrink(taken);
                    setChanged();
                }
            }
            return out.copyWithCount(taken);
        }

        @Override
        public int getSlotLimit(int slot) {
            return CAPACITY;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return canProof(stack);
        }
    }
}
