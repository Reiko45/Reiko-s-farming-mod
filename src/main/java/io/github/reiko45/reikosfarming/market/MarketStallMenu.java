package io.github.reiko45.reikosfarming.market;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * A Market Stall's screen: its nine spots in a three-by-three grid, each with its price and the buttons that change it, the till
 * under them, and the player's inventory. The prices, what sold and what was turned down today, and when the next market day is
 * come from the stall through {@link ContainerData} (see {@link MarketStallBlockEntity}'s {@code DATA_} indices).
 *
 * <p>Price buttons are menu buttons: {@code spot * ACTIONS + action}, where the action is one of {@link #DOWN_1} to
 * {@link #FAIR}.
 */
public class MarketStallMenu extends AbstractContainerMenu {
    /** Where the first spot's card is, and how big each is. A card holds a spot (top left), its price and three buttons. */
    public static final int CARD_X = 8;
    public static final int CARD_Y = 18;
    public static final int CARD_WIDTH = 54;
    public static final int CARD_HEIGHT = 24;
    /** Where the till's slot is. */
    public static final int TILL_X = 152;
    public static final int TILL_Y = 95;
    public static final int INVENTORY_Y = 126;

    // --- Price buttons: each spot has these actions.
    public static final int DOWN_1 = 0;
    public static final int DOWN_10 = 1;
    public static final int DOWN_100 = 2;
    public static final int UP_1 = 3;
    public static final int UP_10 = 4;
    public static final int UP_100 = 5;
    /** Back to the fair price. */
    public static final int FAIR = 6;
    public static final int ACTIONS = 7;

    private static final int GOODS = MarketStallBlockEntity.GOODS;
    private static final int STALL_SLOTS = MarketStallBlockEntity.SIZE;
    private static final int PLAYER_SLOTS_END = STALL_SLOTS + 36;

    private final Container stall;
    private final ContainerData data;

    /** On the client, which only needs stand-ins: what it shows comes from the server. */
    public MarketStallMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, new SimpleContainer(STALL_SLOTS), new SimpleContainerData(MarketStallBlockEntity.DATA_SIZE));
    }

    public MarketStallMenu(int containerId, Inventory playerInventory, Container stall, ContainerData data) {
        super(Market.MARKET_STALL_MENU.get(), containerId);
        checkContainerSize(stall, STALL_SLOTS);
        checkContainerDataCount(data, MarketStallBlockEntity.DATA_SIZE);
        this.stall = stall;
        this.data = data;
        stall.startOpen(playerInventory.player);
        for (int spot = 0; spot < GOODS; spot++) {
            addSlot(new Slot(stall, spot, cardX(spot) + 1, cardY(spot) + 1) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return MarketStallBlockEntity.accepts(stack);
                }
            });
        }
        addSlot(new Slot(stall, MarketStallBlockEntity.TILL, TILL_X, TILL_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(playerInventory, column + row * 9 + 9, 8 + column * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(playerInventory, column, 8 + column * 18, INVENTORY_Y + 58));
        }
        addDataSlots(data);
    }

    /** The left edge of {@code spot}'s card. */
    public static int cardX(int spot) {
        return CARD_X + spot % 3 * CARD_WIDTH;
    }

    /** The top edge of {@code spot}'s card. */
    public static int cardY(int spot) {
        return CARD_Y + spot / 3 * CARD_HEIGHT;
    }

    /** The button for {@code action} on {@code spot}. */
    public static int button(int spot, int action) {
        return spot * ACTIONS + action;
    }

    // --- What the stall says

    /** What villagers pay for one of what's on {@code spot}, in hundredths of an emerald; 0 when it's empty. */
    public int price(int spot) {
        return data.get(MarketStallBlockEntity.DATA_PRICE + spot);
    }

    /** What one of what's on {@code spot} is worth to villagers. */
    public int fair(int spot) {
        return data.get(MarketStallBlockEntity.DATA_FAIR + spot);
    }

    public boolean fairPriced(int spot) {
        return (data.get(MarketStallBlockEntity.DATA_FAIR_PRICED) & (1 << spot)) != 0;
    }

    public int soldToday(int spot) {
        return data.get(MarketStallBlockEntity.DATA_SOLD + spot);
    }

    public int refusedToday(int spot) {
        return data.get(MarketStallBlockEntity.DATA_REFUSED + spot);
    }

    /** Days to the next market day: 0 on market day. */
    public int daysUntilMarket() {
        return data.get(MarketStallBlockEntity.DATA_DAYS_UNTIL);
    }

    /** Whether the stall's open now: market day, in the daytime. */
    public boolean open() {
        return data.get(MarketStallBlockEntity.DATA_OPEN) != 0;
    }

    public int soldToday() {
        return data.get(MarketStallBlockEntity.DATA_SOLD_TODAY);
    }

    /** Hundredths of an emerald taken today. */
    public int takingsToday() {
        return data.get(MarketStallBlockEntity.DATA_TAKINGS);
    }

    /** What's on {@code spot}. */
    public ItemStack goods(int spot) {
        return stall.getItem(spot);
    }

    // --- Changing prices

    @Override
    public boolean clickMenuButton(Player player, int id) {
        int spot = id / ACTIONS;
        int action = id % ACTIONS;
        if (id < 0 || spot >= GOODS) {
            return false;
        }
        if (stall instanceof MarketStallBlockEntity stallEntity) {
            switch (action) {
                case DOWN_1 -> stallEntity.changePrice(spot, -1);
                case DOWN_10 -> stallEntity.changePrice(spot, -10);
                case DOWN_100 -> stallEntity.changePrice(spot, -100);
                case UP_1 -> stallEntity.changePrice(spot, 1);
                case UP_10 -> stallEntity.changePrice(spot, 10);
                case UP_100 -> stallEntity.changePrice(spot, 100);
                default -> stallEntity.setPrice(spot, 0);
            }
        }
        return true;
    }

    // --- Moving things

    @Override
    public boolean stillValid(Player player) {
        return stall.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < STALL_SLOTS) {
            if (!moveItemStackTo(stack, STALL_SLOTS, PLAYER_SLOTS_END, true)) {
                return ItemStack.EMPTY;
            }
        } else if (!MarketStallBlockEntity.accepts(stack) || !moveItemStackTo(stack, 0, GOODS, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        stall.stopOpen(player);
    }
}
