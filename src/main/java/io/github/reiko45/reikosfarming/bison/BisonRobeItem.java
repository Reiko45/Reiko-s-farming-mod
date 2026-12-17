package io.github.reiko45.reikosfarming.bison;

import io.github.reiko45.reikosfarming.knitting.ColdWeather;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A Bison Robe: tanned bison pelts, hair and all, lined with bison wool and worn over the shoulders like a cape. It guards
 * like a leather tunic, keeps out powder snow, and it's the warmest thing to wear in the cold (see {@link ColdWeather}).
 */
public class BisonRobeItem extends ArmorItem {
    public BisonRobeItem(Holder<ArmorMaterial> material, Properties properties) {
        super(material, Type.CHESTPLATE, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int warmth = ColdWeather.warmthOf(stack);
        if (warmth > 0) {
            tooltip.add(Component.translatable("item.reikosfarming.knitwear.warmth", warmth).withStyle(ChatFormatting.GOLD));
        }
    }
}
