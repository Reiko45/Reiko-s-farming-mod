package io.github.reiko45.reikosfarming.candy;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;

/**
 * Cotton Candy: a cloud of spun sugar on a stick, pink unless a dye in the spinner made it another colour (its
 * {@code minecraft:dyed_color}). Eating it gives a little burst of speed, and leaves the stick.
 */
public class CottonCandyItem extends Item {
    /** Classic carnival pink. */
    public static final int DEFAULT_COLOR = 0xF7A6C8;
    /** How long the sugar rush lasts. */
    public static final int SUGAR_RUSH_TICKS = 200;

    public CottonCandyItem(Properties properties) {
        super(properties);
    }

    /** The colour of the floss: its dye's, or pink. */
    public static int color(ItemStack stack) {
        DyedItemColor dyed = stack.get(DataComponents.DYED_COLOR);
        return dyed == null ? DEFAULT_COLOR : dyed.rgb();
    }

    /** Cotton Candy in {@code color}, or pink for {@link #DEFAULT_COLOR}. */
    public static ItemStack of(int color) {
        ItemStack stack = new ItemStack(Candy.COTTON_CANDY.get());
        if (color != DEFAULT_COLOR) {
            stack.set(DataComponents.DYED_COLOR, new DyedItemColor(color, false));
        }
        return stack;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide()) {
            entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, SUGAR_RUSH_TICKS, 0));
        }
        ItemStack left = super.finishUsingItem(stack, level, entity);
        if (left.isEmpty()) {
            return new ItemStack(Items.STICK);
        }
        if (entity instanceof net.minecraft.world.entity.player.Player player && !player.hasInfiniteMaterials()) {
            player.getInventory().placeItemBackInInventory(new ItemStack(Items.STICK));
        }
        return left;
    }
}
