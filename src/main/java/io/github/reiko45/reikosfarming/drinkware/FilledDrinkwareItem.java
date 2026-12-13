package io.github.reiko45.reikosfarming.drinkware;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;

/**
 * A glass with a drink poured in it: a Mug of Ale, a Glass of Red Wine, a Shot of Whiskey. It drinks like the drink it holds
 * ({@link Drinkware#fill}), and is named and coloured for it. Sneak and right-click a table's top to set it down.
 */
public class FilledDrinkwareItem extends Item {
    private final DrinkwareKind kind;

    public FilledDrinkwareItem(DrinkwareKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public DrinkwareKind kind() {
        return kind;
    }

    /** "Mug of Aged Stout": named for what's in it (or "Chilled Mug of ..." once it's chilled, which names itself). */
    @Override
    public Component getName(ItemStack stack) {
        var named = stack.getComponentsPatch().get(DataComponents.ITEM_NAME);
        if (named != null && named.isPresent()) {
            return named.get();
        }
        Item poured = Drinkware.poured(stack);
        if (poured == null) {
            return super.getName(stack);
        }
        return Component.translatable(getDescriptionId() + ".of", poured.getName(poured.getDefaultInstance()));
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public SoundEvent getDrinkingSound() {
        return SoundEvents.GENERIC_DRINK;
    }

    @Override
    public SoundEvent getEatingSound() {
        return SoundEvents.GENERIC_DRINK;
    }
}
