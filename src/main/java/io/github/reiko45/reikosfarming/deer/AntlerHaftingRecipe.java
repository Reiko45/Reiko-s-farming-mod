package io.github.reiko45.reikosfarming.deer;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Re-hafting a tool with antler: a tool (anything in {@code reikosfarming:antler_haftable} that wears out) crafted with an
 * Antler Handle comes out with the handle on it. It keeps its wear and enchantments, but lasts {@code antlerHandleBonus} longer
 * ({@link #rehaft}). A tool is re-hafted only once.
 */
public class AntlerHaftingRecipe extends CustomRecipe {
    public AntlerHaftingRecipe(CraftingBookCategory category) {
        super(category);
    }

    /** Whether {@code stack} is a tool that can take an Antler Handle: one that wears out, and isn't re-hafted already. */
    public static boolean canRehaft(ItemStack stack) {
        return stack.is(Deer.HAFTABLE) && stack.getCount() == 1 && stack.isDamageableItem() && !stack.has(Deer.ANTLER_HAFTED.get());
    }

    /** {@code tool} with an Antler Handle: marked as re-hafted, and lasting {@code antlerHandleBonus} longer. A new stack. */
    public static ItemStack rehaft(ItemStack tool) {
        ItemStack hafted = tool.copyWithCount(1);
        int uses = hafted.getMaxDamage();
        hafted.set(DataComponents.MAX_DAMAGE, Math.max(uses + 1, (int) Math.round(uses * (1.0 + Deer.handleBonus()))));
        hafted.set(Deer.ANTLER_HAFTED.get(), Unit.INSTANCE);
        return hafted;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return !assembleFrom(input).isEmpty();
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        return assembleFrom(input);
    }

    private static ItemStack assembleFrom(CraftingInput input) {
        ItemStack tool = ItemStack.EMPTY;
        boolean handle = false;
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.is(Deer.ANTLER_HANDLE.get()) && !handle) {
                handle = true;
            } else if (canRehaft(stack) && tool.isEmpty()) {
                tool = stack;
            } else {
                return ItemStack.EMPTY;
            }
        }
        return handle && !tool.isEmpty() ? rehaft(tool) : ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return Deer.ANTLER_HAFTING.get();
    }
}
