package io.github.reiko45.reikosfarming.sewing;

import java.util.Comparator;
import java.util.List;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

/**
 * The Sewing Table's screen: the main cloth, the trim cloth and the thread on the left, every pattern the table knows in the
 * middle (pick one, like on a stonecutter), what it sews on the right, and the filling (Goose Down) under it. Taking it uses up
 * the cloth, thread and any filling it takes. Nothing stays on the table when the screen is closed.
 */
public class SewingMenu extends AbstractContainerMenu {
    public static final int CLOTH = 0;
    public static final int TRIM = 1;
    public static final int THREAD = 2;
    public static final int RESULT = 3;
    /** The filling slot: the menu's slot index (after the result), and its place in the table's own container. */
    public static final int FILLING = 4;
    private static final int FILLING_INPUT = 3;
    private static final int INVENTORY_START = 5;
    private static final int HOTBAR_START = INVENTORY_START + 27;
    private static final int INVENTORY_END = HOTBAR_START + 9;

    private final ContainerLevelAccess access;
    private final Level level;
    private final List<RecipeHolder<SewingRecipe>> recipes;
    private final DataSlot selected = DataSlot.standalone();
    private final Container input = new SimpleContainer(4) {
        @Override
        public void setChanged() {
            super.setChanged();
            slotsChanged(this);
        }
    };
    private final ResultContainer result = new ResultContainer();
    private long lastSoundTime;

    public SewingMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, ContainerLevelAccess.NULL);
    }

    public SewingMenu(int containerId, Inventory inventory, ContainerLevelAccess access) {
        super(Sewing.SEWING_TABLE_MENU.get(), containerId);
        this.access = access;
        this.level = inventory.player.level();
        this.recipes = level.getRecipeManager().getAllRecipesFor(Sewing.SEWING_TYPE.get()).stream()
                .sorted(Comparator.comparing(holder -> holder.id().toString()))
                .toList();
        addSlot(new Slot(input, CLOTH, 20, 17) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return isCloth(stack);
            }
        });
        addSlot(new Slot(input, TRIM, 20, 36) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return isCloth(stack);
            }
        });
        addSlot(new Slot(input, THREAD, 20, 55) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return isThread(stack);
            }
        });
        addSlot(new Slot(result, 0, 143, 33) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                stack.onCraftedBy(player.level(), player, stack.getCount());
                sewn();
                super.onTake(player, stack);
            }
        });
        addSlot(new Slot(input, FILLING_INPUT, 143, 58) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return isFilling(stack);
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 142));
        }
        addDataSlot(selected);
        selected.set(-1);
    }

    /** Every pattern the table knows, in order. */
    public List<RecipeHolder<SewingRecipe>> getRecipes() {
        return recipes;
    }

    /** The pattern picked, or -1. */
    public int getSelectedRecipeIndex() {
        return selected.get();
    }

    /** What's on the table now. */
    public SewingRecipe.Input currentInput() {
        return new SewingRecipe.Input(input.getItem(CLOTH), input.getItem(TRIM), input.getItem(THREAD), input.getItem(FILLING_INPUT));
    }

    /** Whether there's enough on the table to sew pattern {@code index}. */
    public boolean canSew(int index) {
        return isValid(index) && recipes.get(index).value().matches(currentInput(), level);
    }

    /** What pattern {@code index} would come out as, in the colours of the cloth on the table. */
    public ItemStack preview(int index) {
        return isValid(index) ? recipes.get(index).value().colored(currentInput()) : ItemStack.EMPTY;
    }

    public boolean isCloth(ItemStack stack) {
        return !stack.isEmpty() && recipes.stream().anyMatch(holder -> holder.value().cloth().test(stack));
    }

    public boolean isThread(ItemStack stack) {
        return !stack.isEmpty() && recipes.stream().anyMatch(holder -> holder.value().thread().test(stack));
    }

    public boolean isFilling(ItemStack stack) {
        return !stack.isEmpty() && recipes.stream().anyMatch(holder -> holder.value().takesFilling() && holder.value().filling().test(stack));
    }

    private boolean isValid(int index) {
        return index >= 0 && index < recipes.size();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (isValid(id)) {
            selected.set(id);
            setupResultSlot();
        }
        return true;
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        if (container == input) {
            setupResultSlot();
        }
    }

    private void setupResultSlot() {
        int index = selected.get();
        if (canSew(index)) {
            RecipeHolder<SewingRecipe> holder = recipes.get(index);
            result.setRecipeUsed(holder);
            result.setItem(0, holder.value().assemble(currentInput(), level.registryAccess()));
        } else {
            result.setItem(0, ItemStack.EMPTY);
        }
        broadcastChanges();
    }

    /** Uses up the cloth, trim and thread for what was just taken, with the sound of a sewing machine. */
    private void sewn() {
        int index = selected.get();
        if (!isValid(index)) {
            return;
        }
        SewingRecipe recipe = recipes.get(index).value();
        SewingRecipe.Input now = currentInput();
        int cloth = recipe.clothNeeded(now);
        boolean ownTrim = recipe.trimFromTrimSlot(now);
        input.removeItem(CLOTH, cloth);
        if (ownTrim) {
            input.removeItem(TRIM, recipe.trimCount());
        }
        if (recipe.threadCount() > 0) {
            input.removeItem(THREAD, recipe.threadCount());
        }
        if (recipe.fillingFromSlot(now)) {
            input.removeItem(FILLING_INPUT, recipe.fillingCount());
        }
        access.execute((level, pos) -> {
            long time = level.getGameTime();
            if (lastSoundTime != time) {
                level.playSound(null, pos, SoundEvents.UI_LOOM_TAKE_RESULT, SoundSource.BLOCKS, 1.0F, 1.0F);
                lastSoundTime = time;
            }
        });
        setupResultSlot();
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != result && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index == RESULT) {
            stack.getItem().onCraftedBy(stack, player.level(), player);
            if (!moveItemStackTo(stack, INVENTORY_START, INVENTORY_END, true)) {
                return ItemStack.EMPTY;
            }
            slot.onQuickCraft(stack, original);
        } else if (index < INVENTORY_START) {
            if (!moveItemStackTo(stack, INVENTORY_START, INVENTORY_END, false)) {
                return ItemStack.EMPTY;
            }
        } else if (isFilling(stack) && !isCloth(stack) && !isThread(stack)) {
            if (!moveItemStackTo(stack, FILLING, FILLING + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (isThread(stack) && !isCloth(stack)) {
            if (!moveItemStackTo(stack, THREAD, THREAD + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (isCloth(stack)) {
            if (!moveItemStackTo(stack, CLOTH, TRIM + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (index < HOTBAR_START) {
            if (!moveItemStackTo(stack, HOTBAR_START, INVENTORY_END, false)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, INVENTORY_START, HOTBAR_START, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        }
        slot.setChanged();
        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        slot.onTake(player, stack);
        broadcastChanges();
        return original;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        result.removeItemNoUpdate(0);
        access.execute((level, pos) -> clearContainer(player, input));
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, Sewing.SEWING_TABLE.get());
    }
}
