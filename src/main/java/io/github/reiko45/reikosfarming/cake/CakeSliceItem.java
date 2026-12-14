package io.github.reiko45.reikosfarming.cake;

import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;

/**
 * A Slice of Cake, cut on a Cake Stand or from a Wedding Cake to carry off: named for the cake it came from ("Slice of Chocolate
 * Layer Cake"), drawn in its colours, and as filling as a slice of it eaten where it stood.
 */
public class CakeSliceItem extends Item {
    public CakeSliceItem(Properties properties) {
        super(properties);
    }

    /** A slice of {@code cake}, decorated as {@code decor} if it's a layer cake. */
    public static ItemStack of(Item cake, @Nullable CakeDecor decor) {
        ItemStack slice = new ItemStack(Cakes.CAKE_SLICE.get());
        slice.set(Cakes.SLICE_OF.get(), new CakeSlice(cake, Optional.ofNullable(decor)));
        slice.set(DataComponents.FOOD, foodOf(cake));
        return slice;
    }

    /** What a slice of {@code cake} fills: as much as eating one where it stands. */
    public static FoodProperties foodOf(Item cake) {
        if (cake instanceof BlockItem block && block.getBlock() instanceof SlicedCake sliced) {
            return new FoodProperties.Builder().nutrition(sliced.sliceNutrition()).saturationModifier(sliced.sliceSaturation()).build();
        }
        // Vanilla's cake, and any other.
        return new FoodProperties.Builder().nutrition(2).saturationModifier(0.1F).build();
    }

    /** What {@code slice} was cut from, or nothing for one from a command. */
    @Nullable
    public static CakeSlice sliceOf(ItemStack slice) {
        return slice.get(Cakes.SLICE_OF.get());
    }

    @Override
    public Component getName(ItemStack stack) {
        CakeSlice slice = sliceOf(stack);
        ItemStack cake = slice != null ? slice.cakeStack() : new ItemStack(Items.CAKE);
        return Component.translatable("item.reikosfarming.cake_slice.of", cake.getHoverName());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CakeSlice slice = sliceOf(stack);
        if (slice != null) {
            slice.decor().ifPresent(decor -> decor.description().forEach(line -> tooltip.add(line.copy().withStyle(ChatFormatting.GRAY))));
        }
    }
}
