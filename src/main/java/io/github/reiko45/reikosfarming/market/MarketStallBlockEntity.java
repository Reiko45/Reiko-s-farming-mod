package io.github.reiko45.reikosfarming.market;

import io.github.reiko45.reikosfarming.breadbox.Staleness;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.neoforged.neoforge.items.wrapper.RangedWrapper;

/**
 * A Market Stall's goods, prices and till, and the villagers it has called over.
 *
 * <ul>
 *   <li>Nine stacks of goods (slots 0 to 8), each with its own price in hundredths of an emerald. A price of 0 means "the fair
 *       price": it follows what the thing is worth ({@link MarketPrices#fairValue}). Setting a price fixes it; it stays when the
 *       spot sells out and is restocked with the same thing, and goes back to fair when something else goes there.</li>
 *   <li>The till (slot 9), which holds up to 64 emeralds; a full till closes the stall. Hundredths paid that don't make a whole
 *       emerald yet are kept as credit.</li>
 *   <li>On market day it calls villagers over and serves them once they reach it (see {@link #tickCustomers}).</li>
 *   <li>For its screen, what sold today and what villagers turned down, spot by spot, and the day's takings.</li>
 * </ul>
 */
public class MarketStallBlockEntity extends BaseContainerBlockEntity {
    /** Spots for goods. */
    public static final int GOODS = 9;
    /** The till's slot. */
    public static final int TILL = 9;
    public static final int SIZE = 10;
    /** The most emeralds the till holds. A full till closes the stall until it's emptied. */
    public static final int TILL_SIZE = 64;
    /** Hundredths of an emerald make one. */
    public static final int CENTS = 100;
    /** How often the stall looks after its customers, in ticks. */
    private static final int CHECK_INTERVAL = 20;

    // --- What the screen is told: see MarketStallMenu.
    public static final int DATA_PRICE = 0;
    public static final int DATA_FAIR = GOODS;
    public static final int DATA_SOLD = GOODS * 2;
    public static final int DATA_REFUSED = GOODS * 3;
    public static final int DATA_DAYS_UNTIL = GOODS * 4;
    public static final int DATA_OPEN = DATA_DAYS_UNTIL + 1;
    public static final int DATA_SOLD_TODAY = DATA_DAYS_UNTIL + 2;
    public static final int DATA_TAKINGS = DATA_DAYS_UNTIL + 3;
    public static final int DATA_FAIR_PRICED = DATA_DAYS_UNTIL + 4;
    public static final int DATA_SIZE = DATA_DAYS_UNTIL + 5;

    private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    /** Each spot's price, in hundredths of an emerald; 0 for the fair price. */
    private final int[] prices = new int[GOODS];
    /** What each spot's price was set for: something else going there puts it back to fair. */
    private final Item[] pricedFor = new Item[GOODS];
    /** Hundredths of an emerald paid that don't yet make a whole one. */
    private int credit;
    @Nullable
    private UUID owner;
    /** The day the counts below are for. */
    private int statsDay = -1;
    private final int[] sold = new int[GOODS];
    private final int[] refused = new int[GOODS];
    private int soldToday;
    private int takingsToday;
    /** The villagers called over, and when each gives up. Not saved. */
    private final List<Customer> customers = new ArrayList<>();
    private long nextCustomerAt;
    /** The prices last sent to the client, for the tags it draws. */
    private int[] shownPrices = new int[GOODS];

    private final IItemHandler goodsHandler = new RangedWrapper(new InvWrapper(this), 0, GOODS);
    private final IItemHandler tillHandler = new RangedWrapper(new InvWrapper(this), TILL, SIZE);

    private record Customer(UUID villager, long givesUpAt) {
    }

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            int today = today();
            if (index < DATA_FAIR) {
                return price(index - DATA_PRICE);
            }
            if (index < DATA_SOLD) {
                return fair(index - DATA_FAIR);
            }
            if (index < DATA_REFUSED) {
                return statsDay == today ? Math.min(Short.MAX_VALUE, sold[index - DATA_SOLD]) : 0;
            }
            if (index < DATA_DAYS_UNTIL) {
                return statsDay == today ? Math.min(Short.MAX_VALUE, refused[index - DATA_REFUSED]) : 0;
            }
            return switch (index) {
                case DATA_DAYS_UNTIL -> MarketDay.daysUntil(today);
                case DATA_OPEN -> level != null && MarketCustomers.enabled() && MarketDay.isOpen(level) ? 1 : 0;
                case DATA_SOLD_TODAY -> statsDay == today ? Math.min(Short.MAX_VALUE, soldToday) : 0;
                case DATA_TAKINGS -> statsDay == today ? Math.min(Short.MAX_VALUE, takingsToday) : 0;
                case DATA_FAIR_PRICED -> fairPricedMask();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return DATA_SIZE;
        }
    };

    public MarketStallBlockEntity(BlockPos pos, BlockState state) {
        super(Market.MARKET_STALL_BLOCK_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MarketStallBlockEntity stall) {
        if (level instanceof ServerLevel server && level.getGameTime() % CHECK_INTERVAL == 0) {
            stall.tick(server, level.getGameTime());
        }
    }

    /** Opens or shuts the stall with the market, and looks after its customers. */
    public void tick(ServerLevel level, long now) {
        boolean open = MarketCustomers.enabled() && MarketDay.isOpen(level);
        showOpen(level, open);
        tickCustomers(level, now, open);
    }

    private int today() {
        return level == null ? 0 : Staleness.today(level);
    }

    // --- Goods and prices

    /** Whether {@code stack} goes on a stall's spots: anything villagers buy. */
    public static boolean accepts(ItemStack stack) {
        return MarketPrices.sellable(stack);
    }

    public IItemHandler getGoodsHandler() {
        return goodsHandler;
    }

    public IItemHandler getTillHandler() {
        return tillHandler;
    }

    /** What villagers pay for one of what's on {@code slot}, in hundredths of an emerald: 0 when it's empty. */
    public int price(int slot) {
        if (slot < 0 || slot >= GOODS || items.get(slot).isEmpty()) {
            return 0;
        }
        return prices[slot] > 0 ? prices[slot] : fair(slot);
    }

    /** What one of what's on {@code slot} is worth to villagers today. */
    public int fair(int slot) {
        return slot < 0 || slot >= GOODS ? 0 : MarketPrices.fairValue(items.get(slot), today());
    }

    /** Whether {@code slot} sells at the fair price, whatever that is. */
    public boolean fairPriced(int slot) {
        return prices[slot] <= 0;
    }

    private int fairPricedMask() {
        int mask = 0;
        for (int slot = 0; slot < GOODS; slot++) {
            if (fairPriced(slot)) {
                mask |= 1 << slot;
            }
        }
        return mask;
    }

    /** Sets {@code slot}'s price, in hundredths of an emerald (1 to 64 emeralds); 0 or less puts it back to the fair price. */
    public void setPrice(int slot, int price) {
        if (slot < 0 || slot >= GOODS) {
            return;
        }
        prices[slot] = price <= 0 ? 0 : Math.min(price, MarketPrices.MAX_PRICE);
        if (!items.get(slot).isEmpty()) {
            pricedFor[slot] = items.get(slot).getItem();
        }
        setChanged();
    }

    /** Raises or lowers {@code slot}'s price by {@code delta} hundredths, from what it is now; never below one. */
    public void changePrice(int slot, int delta) {
        if (slot >= 0 && slot < GOODS && !items.get(slot).isEmpty()) {
            setPrice(slot, Math.max(1, price(slot) + delta));
        }
    }

    /** Something other than what the price was set for going on a spot puts its price back to fair. */
    private void checkPrice(int slot) {
        ItemStack stack = items.get(slot);
        if (!stack.isEmpty() && pricedFor[slot] != stack.getItem()) {
            pricedFor[slot] = stack.getItem();
            prices[slot] = 0;
        }
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        super.setItem(slot, stack);
        if (slot < GOODS) {
            checkPrice(slot);
        }
    }

    // --- The till

    /** Emeralds in the till. */
    public int till() {
        return items.get(TILL).getCount();
    }

    /** Hundredths of an emerald paid toward the next one. */
    public int credit() {
        return credit;
    }

    public boolean tillFull() {
        return till() >= TILL_SIZE;
    }

    /** Pays {@code cents} hundredths of an emerald into the till, a whole emerald going in for every hundred while there's room. */
    public void pay(int cents) {
        credit += Math.max(0, cents);
        int emeralds = till();
        while (credit >= CENTS && emeralds < TILL_SIZE) {
            credit -= CENTS;
            emeralds++;
        }
        items.set(TILL, emeralds > 0 ? new ItemStack(Items.EMERALD, emeralds) : ItemStack.EMPTY);
        setChanged();
    }

    /** Takes every emerald out of the till. */
    public ItemStack emptyTill() {
        ItemStack emeralds = items.get(TILL);
        items.set(TILL, ItemStack.EMPTY);
        setChanged();
        return emeralds;
    }

    // --- Today's counts

    private void rollDay(int today) {
        if (statsDay != today) {
            statsDay = today;
            java.util.Arrays.fill(sold, 0);
            java.util.Arrays.fill(refused, 0);
            soldToday = 0;
            takingsToday = 0;
        }
    }

    /** How many of what's on {@code slot} sold today. */
    public int soldToday(int slot) {
        return statsDay == today() ? sold[slot] : 0;
    }

    /** How many times villagers turned down what's on {@code slot} today, as too dear. */
    public int refusedToday(int slot) {
        return statsDay == today() ? refused[slot] : 0;
    }

    /** Hundredths of an emerald taken today. */
    public int takingsToday() {
        return statsDay == today() ? takingsToday : 0;
    }

    @Nullable
    public UUID owner() {
        return owner;
    }

    public void setOwner(@Nullable UUID owner) {
        this.owner = owner;
        setChanged();
    }

    // --- Customers

    /** The villagers the stall has called over. */
    public List<UUID> customers() {
        return customers.stream().map(Customer::villager).toList();
    }

    /** Whether anything on the stall would sell today, at some price. */
    public boolean hasStock() {
        for (int slot = 0; slot < GOODS; slot++) {
            if (fair(slot) > 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * Looks after the stall's customers at {@code now} (the game time), with the stall {@code open} or not: a villager called over
     * shops once it reaches the stall, or gives up after a while; and every {@code marketCustomerInterval} ticks while it's open,
     * with something on it and room in the till, the nearest villager with visits left (and not on its way to another stall) is
     * called over, up to {@code marketCrowd} at once. One already at the stall shops at once.
     */
    public void tickCustomers(ServerLevel level, long now, boolean open) {
        int today = Staleness.today(level);
        for (Iterator<Customer> it = customers.iterator(); it.hasNext(); ) {
            Customer customer = it.next();
            Villager villager = level.getEntity(customer.villager()) instanceof Villager found ? found : null;
            if (villager == null || !open || now >= customer.givesUpAt() || !MarketCustomers.canShop(villager, today)) {
                it.remove();
                if (villager != null) {
                    MarketCustomers.setErrand(villager, 0L);
                }
            } else if (MarketCustomers.atStall(villager, worldPosition)) {
                it.remove();
                serve(level, villager);
            } else {
                MarketCustomers.callOver(villager, worldPosition);
            }
        }
        if (!open || !MarketCustomers.enabled()) {
            return;
        }
        if (now < nextCustomerAt) {
            return;
        }
        nextCustomerAt = now + MarketCustomers.interval();
        if (customers.size() >= MarketCustomers.crowd() || tillFull() || !hasStock()) {
            return;
        }
        Set<UUID> already = new HashSet<>(customers());
        Villager villager = MarketCustomers.findCustomer(level, worldPosition, today, now, already);
        if (villager == null) {
            return;
        }
        if (MarketCustomers.atStall(villager, worldPosition)) {
            serve(level, villager);
        } else {
            long givesUpAt = now + MarketCustomers.GIVE_UP_TICKS;
            customers.add(new Customer(villager.getUUID(), givesUpAt));
            MarketCustomers.setErrand(villager, givesUpAt);
            MarketCustomers.callOver(villager, worldPosition);
        }
    }

    /**
     * {@code villager} looks over the stall, if it has a visit left to make today: everything on it in turn, in no order, buying
     * one of each thing it likes the price of (two of a bargain), up to {@code marketItemsPerVisit} in all, while the till has
     * room. It pays into the till and carries what it bought off, if it has room. Each spot it looks at and doesn't buy from is
     * counted as turned down. Returns what it bought.
     */
    public List<ItemStack> serve(ServerLevel level, Villager villager) {
        int today = Staleness.today(level);
        rollDay(today);
        MarketCustomers.setErrand(villager, 0L);
        if (!MarketCustomers.canShop(villager, today)) {
            return List.of();
        }
        MarketCustomers.noteVisit(villager, today);
        List<Integer> spots = new ArrayList<>();
        for (int slot = 0; slot < GOODS; slot++) {
            if (fair(slot) > 0) {
                spots.add(slot);
            }
        }
        Util.shuffle(spots, level.getRandom());
        int most = MarketCustomers.itemsPerVisit();
        int count = 0;
        boolean turnedDown = false;
        List<ItemStack> bought = new ArrayList<>();
        for (int slot : spots) {
            if (count >= most || tillFull()) {
                break;
            }
            int price = price(slot);
            int fair = fair(slot);
            if (level.getRandom().nextDouble() >= MarketPrices.buyChance(price, fair)) {
                refused[slot]++;
                turnedDown = true;
                continue;
            }
            int wanted = MarketPrices.bargain(price, fair) && count + 2 <= most ? 2 : 1;
            ItemStack taken = ContainerHelper.removeItem(items, slot, wanted);
            if (taken.isEmpty()) {
                continue;
            }
            int paid = price * taken.getCount();
            pay(paid);
            sold[slot] += taken.getCount();
            soldToday += taken.getCount();
            takingsToday += paid;
            count += taken.getCount();
            bought.add(taken.copy());
            FarmLedger.recordSale(level, owner, taken);
            villager.getInventory().addItem(taken);
        }
        if (!bought.isEmpty()) {
            level.broadcastEntityEvent(villager, EntityEvent.VILLAGER_HAPPY);
            level.playSound(null, villager.getX(), villager.getY(), villager.getZ(), SoundEvents.VILLAGER_YES, villager.getSoundSource(), 1.0F, 1.0F);
            level.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.6F, 1.6F);
        } else if (turnedDown) {
            // Too dear: it shakes its head.
            villager.setUnhappyCounter(40);
            level.playSound(null, villager.getX(), villager.getY(), villager.getZ(), SoundEvents.VILLAGER_NO, villager.getSoundSource(), 1.0F, 1.0F);
        }
        setChanged();
        return bought;
    }

    // --- Opening up

    /** Puts the bunting up on the stall when it opens (ringing a bell), and takes it down when it shuts. */
    private void showOpen(ServerLevel level, boolean open) {
        BlockState state = getBlockState();
        if (!state.hasProperty(MarketStallBlock.OPEN) || state.getValue(MarketStallBlock.OPEN) == open) {
            return;
        }
        level.setBlock(worldPosition, state.setValue(MarketStallBlock.OPEN, open), Block.UPDATE_ALL);
        BlockPos above = worldPosition.above();
        BlockState upper = level.getBlockState(above);
        if (upper.is(state.getBlock()) && upper.getValue(MarketStallBlock.HALF) == DoubleBlockHalf.UPPER) {
            level.setBlock(above, upper.setValue(MarketStallBlock.OPEN, open), Block.UPDATE_ALL);
        }
        if (open) {
            level.playSound(null, worldPosition, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 0.7F, 1.2F);
        }
    }

    // --- The container

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot < GOODS && accepts(stack);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("container.reikosfarming.market_stall");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new MarketStallMenu(id, inventory, this, data);
    }

    /** What's on display shows to players nearby, with its prices. */
    @Override
    public void setChanged() {
        super.setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.putIntArray("Prices", prices);
        ListTag priced = new ListTag();
        for (Item item : pricedFor) {
            priced.add(StringTag.valueOf(item == null ? "" : BuiltInRegistries.ITEM.getKey(item).toString()));
        }
        tag.put("PricedFor", priced);
        tag.putInt("Credit", credit);
        if (owner != null) {
            tag.putUUID("Owner", owner);
        }
        tag.putInt("StatsDay", statsDay);
        tag.putIntArray("Sold", sold);
        tag.putIntArray("Refused", refused);
        tag.putInt("SoldToday", soldToday);
        tag.putInt("TakingsToday", takingsToday);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        copyInto(tag.getIntArray("Prices"), prices);
        ListTag priced = tag.getList("PricedFor", Tag.TAG_STRING);
        for (int slot = 0; slot < GOODS; slot++) {
            ResourceLocation id = slot < priced.size() ? ResourceLocation.tryParse(priced.getString(slot)) : null;
            pricedFor[slot] = id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
            if (pricedFor[slot] == null && !items.get(slot).isEmpty()) {
                pricedFor[slot] = items.get(slot).getItem();
            }
        }
        credit = Math.max(0, tag.getInt("Credit"));
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        statsDay = tag.contains("StatsDay") ? tag.getInt("StatsDay") : -1;
        copyInto(tag.getIntArray("Sold"), sold);
        copyInto(tag.getIntArray("Refused"), refused);
        soldToday = tag.getInt("SoldToday");
        takingsToday = tag.getInt("TakingsToday");
        if (tag.contains("Shown")) {
            shownPrices = new int[GOODS];
            copyInto(tag.getIntArray("Shown"), shownPrices);
        }
    }

    private static void copyInto(int[] from, int[] to) {
        java.util.Arrays.fill(to, 0);
        System.arraycopy(from, 0, to, 0, Math.min(from.length, to.length));
    }

    /** The price on each spot's tag, as the server last sent it: for drawing. */
    public int shownPrice(int slot) {
        return slot >= 0 && slot < shownPrices.length ? shownPrices[slot] : 0;
    }

    /** Players nearby see the goods and their prices (not the till). */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        NonNullList<ItemStack> goods = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        int[] shown = new int[GOODS];
        for (int slot = 0; slot < GOODS; slot++) {
            goods.set(slot, items.get(slot));
            shown[slot] = price(slot);
        }
        ContainerHelper.saveAllItems(tag, goods, true, registries);
        tag.putIntArray("Shown", shown);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
