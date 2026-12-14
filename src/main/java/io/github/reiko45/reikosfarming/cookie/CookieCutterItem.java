package io.github.reiko45.reikosfarming.cookie;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * A Cookie Cutter: a ring of bent iron in one of the {@link CookieShape}s. Right-click to turn it to the next shape. Crafted with a
 * cookie dough, it cuts four cookies of its shape, and comes back out of the grid to cut again.
 */
public class CookieCutterItem extends Item {
    public CookieCutterItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        CookieShape shape = Cookies.shapeOf(stack).next();
        Cookies.setShape(stack, shape);
        level.playSound(player, player.getX(), player.getY(), player.getZ(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.6F, 1.6F);
        if (level.isClientSide()) {
            player.displayClientMessage(Component.translatable("item.reikosfarming.cookie_cutter.turned", shape.displayName()), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** It isn't used up cutting cookies: it comes back out of the crafting grid. */
    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return true;
    }

    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        return stack.copyWithCount(1);
    }

    @Override
    public Component getName(ItemStack stack) {
        CookieShape shape = Cookies.shapeOf(stack);
        return shape == CookieShape.ROUND ? super.getName(stack)
                : Component.translatable("item.reikosfarming.cookie_cutter.shaped", shape.displayName());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.cookie_cutter.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
