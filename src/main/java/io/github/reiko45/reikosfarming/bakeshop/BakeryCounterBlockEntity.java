package io.github.reiko45.reikosfarming.bakeshop;

import io.github.reiko45.reikosfarming.breadbox.Staleness;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * A Bakery Counter's display, and its shop: the till, what's been sold since it was last emptied, and the villager it has called
 * over. Once a second it looks after its customers (see {@link #tickCustomers}).
 */
public class BakeryCounterBlockEntity extends BakeryDisplayBlockEntity {
    /** The most emeralds the till holds. A full till stops sales until it's emptied. */
    public static final int TILL_SIZE = 64;
    /** Hundredths of an emerald make one. */
    public static final int CENTS = 100;
    /** How often the counter looks after its customers, in ticks. */
    private static final int CHECK_INTERVAL = 20;

    private int till;
    /** Hundredths of an emerald paid that don't yet make a whole one. */
    private int credit;
    private int sold;
    @Nullable
    private UUID customer;
    private long customerGivesUpAt;
    private long nextCustomerAt;
    private final IItemHandler tillHandler = new TillHandler();

    public BakeryCounterBlockEntity(BlockPos pos, BlockState state) {
        super(BakeShop.BAKERY_COUNTER_BLOCK_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BakeryCounterBlockEntity counter) {
        if (level instanceof ServerLevel server && level.getGameTime() % CHECK_INTERVAL == 0) {
            counter.tickCustomers(server, level.getGameTime());
        }
    }

    // --- The till

    /** Emeralds in the till. */
    public int till() {
        return till;
    }

    /** Hundredths of an emerald paid toward the next one. */
    public int credit() {
        return credit;
    }

    /** Things sold since the till was last emptied. */
    public int sold() {
        return sold;
    }

    public boolean tillFull() {
        return till >= TILL_SIZE;
    }

    /** Takes every emerald out of the till. */
    public ItemStack emptyTill() {
        ItemStack emeralds = new ItemStack(Items.EMERALD, till);
        till = 0;
        sold = 0;
        setChanged();
        return emeralds;
    }

    /** Pays {@code cents} hundredths of an emerald into the till, a whole emerald going in for every hundred. */
    public void pay(int cents) {
        credit += Math.max(0, cents);
        while (credit >= CENTS && till < TILL_SIZE) {
            credit -= CENTS;
            till++;
        }
        setChanged();
    }

    /** A hopper under the counter takes emeralds out of the till. */
    public IItemHandler getTillHandler() {
        return tillHandler;
    }

    // --- Customers

    /** The villager the counter has called over, if any. */
    @Nullable
    public UUID customer() {
        return customer;
    }

    /**
     * Looks after the counter's customers, at {@code now} (the game time): a villager called over buys once it reaches the counter,
     * or gives up after a while; and every {@code bakeryCustomerInterval} ticks in the daytime, while there's something to sell and
     * room in the till, the nearest villager who hasn't bought today is called over (or buys at once, if it's already there).
     */
    public void tickCustomers(ServerLevel level, long now) {
        tickCustomers(level, now, Customers.open(level));
    }

    /** {@link #tickCustomers(ServerLevel, long)}, with the shop {@code open} or not, for tests that can't change the time of day. */
    public void tickCustomers(ServerLevel level, long now, boolean open) {
        if (!Customers.enabled()) {
            customer = null;
            return;
        }
        if (customer != null) {
            Villager villager = level.getEntity(customer) instanceof Villager found ? found : null;
            int today = Staleness.today(level);
            if (villager == null || now >= customerGivesUpAt || !Customers.canShop(villager, today) || !open) {
                customer = null;
            } else if (Customers.atCounter(villager, worldPosition)) {
                customer = null;
                sellTo(level, villager);
            } else {
                Customers.callOver(villager, worldPosition);
            }
            return;
        }
        if (now < nextCustomerAt) {
            return;
        }
        nextCustomerAt = now + Customers.interval();
        if (!open || tillFull()) {
            return;
        }
        int today = Staleness.today(level);
        if (Customers.stock(level, this, today).isEmpty()) {
            return;
        }
        Villager villager = Customers.findCustomer(level, worldPosition, today);
        if (villager == null) {
            return;
        }
        if (Customers.atCounter(villager, worldPosition)) {
            sellTo(level, villager);
        } else {
            customer = villager.getUUID();
            customerGivesUpAt = now + Customers.GIVE_UP_TICKS;
            Customers.callOver(villager, worldPosition);
        }
    }

    /**
     * {@code villager} buys one thing, picked at random from what's in the counter and on the Bread Shelves near it, if it hasn't
     * bought anything today and the till has room. It pays into the till and carries what it bought off in its inventory, if
     * there's room there. Returns what it bought, or nothing.
     */
    public ItemStack sellTo(ServerLevel level, Villager villager) {
        int today = Staleness.today(level);
        if (tillFull() || !Customers.canShop(villager, today)) {
            return ItemStack.EMPTY;
        }
        List<Customers.Spot> stock = Customers.stock(level, this, today);
        if (stock.isEmpty()) {
            return ItemStack.EMPTY;
        }
        Customers.Spot spot = stock.get(level.getRandom().nextInt(stock.size()));
        ItemStack bought = spot.display().take(spot.slot(), 1);
        if (bought.isEmpty()) {
            return ItemStack.EMPTY;
        }
        pay(Customers.price(bought, today));
        sold++;
        villager.setData(BakeShop.LAST_BAKERY_PURCHASE, today);
        villager.getInventory().addItem(bought.copy());
        level.broadcastEntityEvent(villager, EntityEvent.VILLAGER_HAPPY);
        level.playSound(null, villager.getX(), villager.getY(), villager.getZ(), SoundEvents.VILLAGER_YES, villager.getSoundSource(), 1.0F, 1.0F);
        level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.6F, 1.6F);
        changed();
        return bought;
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Till", till);
        tag.putInt("Credit", credit);
        tag.putInt("Sold", sold);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        till = Math.clamp(tag.getInt("Till"), 0, TILL_SIZE);
        credit = Math.max(0, tag.getInt("Credit"));
        sold = Math.max(0, tag.getInt("Sold"));
    }

    /** The till, as one slot of emeralds that can only be taken out. */
    private final class TillHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return till > 0 ? new ItemStack(Items.EMERALD, till) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            int taken = Math.min(amount, till);
            if (taken <= 0) {
                return ItemStack.EMPTY;
            }
            if (!simulate) {
                till -= taken;
                if (till == 0) {
                    sold = 0;
                }
                setChanged();
            }
            return new ItemStack(Items.EMERALD, taken);
        }

        @Override
        public int getSlotLimit(int slot) {
            return TILL_SIZE;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    }
}
