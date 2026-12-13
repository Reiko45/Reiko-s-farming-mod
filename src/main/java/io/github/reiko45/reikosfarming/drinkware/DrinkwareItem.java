package io.github.reiko45.reikosfarming.drinkware;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

/**
 * An empty glass: a Mug, a Wine Glass, a Shot Glass or a Cocktail Glass. Fill it at a Keg, a Keg Tap or a Bar Counter, or
 * stand it on a table by right-clicking the table's top.
 */
public class DrinkwareItem extends Item {
    private final DrinkwareKind kind;

    public DrinkwareItem(DrinkwareKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public DrinkwareKind kind() {
        return kind;
    }

    /** Right-clicking the top of a block (one a Keg, a tap or a counter didn't take it for) stands the glass on it. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getPlayer() == null) {
            return InteractionResult.PASS;
        }
        return DrinkwareBlock.place(context.getLevel(), context.getPlayer(), context.getHand(), context.getItemInHand(),
                context.getClickedPos(), context.getClickedFace(), context.getClickLocation());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming." + kind.getSerializedName() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
