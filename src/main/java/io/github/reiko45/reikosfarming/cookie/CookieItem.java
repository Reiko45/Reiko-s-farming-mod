package io.github.reiko45.reikosfarming.cookie;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A cookie in the shape it was cut, named for it ("Heart Shortbread", "Gingerbread Man"): baked, or cut from its dough and ready to
 * bake ("Unbaked Star Shortbread"). The shape is a {@link Cookies#SHAPE} on the stack; none means round.
 */
public class CookieItem extends Item {
    private final CookieKind kind;
    private final boolean baked;

    public CookieItem(CookieKind kind, boolean baked, Properties properties) {
        super(properties);
        this.kind = kind;
        this.baked = baked;
    }

    public CookieKind kind() {
        return kind;
    }

    public boolean baked() {
        return baked;
    }

    @Override
    public Component getName(ItemStack stack) {
        Component cookie = Cookies.shapeOf(stack).name(Component.translatable("item.reikosfarming." + kind.id()));
        return baked ? cookie : Component.translatable("item.reikosfarming.unbaked_cookie", cookie);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (!baked) {
            tooltip.add(Component.translatable("item.reikosfarming.unbaked_cookie.hint").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
