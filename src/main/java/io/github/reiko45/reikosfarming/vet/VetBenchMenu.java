package io.github.reiko45.reikosfarming.vet;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.herbs.HerbalRemedyItem;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * A Vet Bench's screen: the herd health board (every farm animal within the bench's reach, the neediest first), the cabinet's
 * nine slots and the player's inventory.
 *
 * <p>The board is read from the animals themselves, on whichever side asks, so it stays up to date as they move and mend. A
 * patient's Treat button is a menu button whose id is the animal's entity id: the server treats it, if it's still at the bench.
 */
public class VetBenchMenu extends AbstractContainerMenu {
    /** Where the board is, and how big each of its rows is. */
    public static final int BOARD_X = 8;
    public static final int BOARD_Y = 18;
    public static final int BOARD_WIDTH = 160;
    public static final int ROW_HEIGHT = 20;
    public static final int ROWS = 4;
    /** Where the cabinet's slots and the player's inventory are. */
    public static final int CABINET_Y = 117;
    public static final int INVENTORY_Y = 149;

    private static final int CABINET_SLOTS = VetBenchBlockEntity.SIZE;
    private static final int PLAYER_SLOTS_END = CABINET_SLOTS + 36;

    private final Container cabinet;
    private final ContainerData data;
    private final BlockPos benchPos;
    private final Level level;

    /** On the client: the cabinet is a stand-in, filled from the server, and the bench's place comes with the screen. */
    public VetBenchMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, playerInventory, new SimpleContainer(CABINET_SLOTS), new SimpleContainerData(VetBenchBlockEntity.DATA_SIZE),
                extraData.readBlockPos());
    }

    VetBenchMenu(int containerId, Inventory playerInventory, VetBenchBlockEntity bench, ContainerData data) {
        this(containerId, playerInventory, bench, data, bench.getBlockPos());
    }

    private VetBenchMenu(int containerId, Inventory playerInventory, Container cabinet, ContainerData data, BlockPos benchPos) {
        super(Vet.VET_BENCH_MENU.get(), containerId);
        checkContainerSize(cabinet, CABINET_SLOTS);
        checkContainerDataCount(data, VetBenchBlockEntity.DATA_SIZE);
        this.cabinet = cabinet;
        this.data = data;
        this.benchPos = benchPos;
        this.level = playerInventory.player.level();
        cabinet.startOpen(playerInventory.player);
        for (int slot = 0; slot < CABINET_SLOTS; slot++) {
            addSlot(new Slot(cabinet, slot, 8 + slot * 18, CABINET_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return VetBenchBlockEntity.accepts(stack);
                }
            });
        }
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

    public BlockPos benchPos() {
        return benchPos;
    }

    /** How far round the bench the board reaches, as the server has it. */
    public int radius() {
        int radius = data.get(VetBenchBlockEntity.DATA_RADIUS);
        return radius > 0 ? radius : Vet.benchRadius();
    }

    // ---- the board

    /** The farm animals within the bench's reach, the ones that most need seeing to first, then the nearest. */
    public List<Animal> herd() {
        int radius = radius();
        AABB reach = new AABB(benchPos).inflate(radius, Vet.HEIGHT, radius);
        List<Animal> herd = new ArrayList<>(level.getEntitiesOfClass(Animal.class, reach,
                animal -> animal.isAlive() && AnimalCare.isCaredFor(animal)));
        herd.sort(Comparator.comparingInt((Animal animal) -> -HealthSigns.of(animal).need())
                .thenComparingDouble(animal -> benchPos.distToCenterSqr(animal.position())));
        return herd;
    }

    /** Whether {@code animal} has been brought to the bench. */
    public boolean isPatient(Animal animal) {
        if (level.getBlockEntity(benchPos) instanceof VetBenchBlockEntity bench) {
            return bench.isPatient(animal);
        }
        return false;
    }

    /**
     * Whether the cabinet has something the patient {@code animal} needs (or a vaccine it hasn't had), so its Treat button can
     * do something. Read from what the client knows, which is what the server goes by too.
     */
    public boolean canTreat(Animal animal) {
        HealthSigns signs = HealthSigns.of(animal);
        return signs.sick() && has(stack -> stack.is(AnimalCare.MEDICINE))
                || signs.openWound() && has(stack -> stack.is(Vet.BANDAGES))
                || signs.needsSplint() && has(stack -> stack.is(Vet.SPLINTS))
                || signs.worms() && has(stack -> stack.is(Vet.DEWORMERS))
                || signs.ticks() && has(stack -> stack.is(AnimalCare.BRUSHES))
                || signs.hurt() && !signs.openWound() && has(stack -> stack.getItem() instanceof HerbalRemedyItem)
                || AnimalCare.enabled() && !signs.vaccinated() && has(stack -> stack.is(Vet.VACCINES));
    }

    private boolean has(Predicate<ItemStack> fits) {
        for (int slot = 0; slot < CABINET_SLOTS; slot++) {
            ItemStack stack = cabinet.getItem(slot);
            if (!stack.isEmpty() && fits.test(stack)) {
                return true;
            }
        }
        return false;
    }

    /** A Treat button: {@code id} is the patient's entity id. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (!(player.level() instanceof ServerLevel serverLevel) || !(cabinet instanceof VetBenchBlockEntity bench)) {
            return true; // the client waits to hear from the server
        }
        Entity entity = serverLevel.getEntity(id);
        if (!(entity instanceof Animal animal) || !bench.isPatient(animal)) {
            return false;
        }
        VetBenchBlockEntity.Treatment treatment = bench.treat(serverLevel, animal);
        player.displayClientMessage(treatment.summary(animal), true);
        return true;
    }

    // ---- moving things

    @Override
    public boolean stillValid(Player player) {
        return cabinet.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < CABINET_SLOTS) {
            if (!moveItemStackTo(stack, CABINET_SLOTS, PLAYER_SLOTS_END, true)) {
                return ItemStack.EMPTY;
            }
        } else if (!VetBenchBlockEntity.accepts(stack) || !moveItemStackTo(stack, 0, CABINET_SLOTS, false)) {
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
        cabinet.stopOpen(player);
    }
}
