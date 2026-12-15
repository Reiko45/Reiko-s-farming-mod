package io.github.reiko45.reikosfarming.breed;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A coloured egg laid by a hen of one breed: it cooks and bakes like any egg (it's in {@code c:eggs}), and hatches in an
 * Incubator into a chick of that breed.
 */
public class BreedEggItem extends Item {
    private final AnimalBreed breed;

    public BreedEggItem(Properties properties, AnimalBreed breed) {
        super(properties);
        this.breed = breed;
    }

    /** The breed of hen that lays it, and of the chick that hatches from it. */
    public AnimalBreed breed() {
        return breed;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
