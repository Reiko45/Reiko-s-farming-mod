package io.github.reiko45.reikosfarming.highland;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.knitting.ColdWeather;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Fur Earmuffs: two puffs of chinchilla fur on a band over the head. The warmest thing there is to wear on it ({@link ColdWeather}). */
public class FurEarmuffsItem extends ArmorItem {
    public FurEarmuffsItem(Holder<ArmorMaterial> material, Properties properties) {
        super(material, Type.HELMET, properties);
    }

    @Override
    public ResourceLocation getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, ArmorMaterial.Layer layer, boolean innerModel) {
        return ReikosFarming.id("textures/models/armor/fur_earmuffs.png");
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(Highlands.CHINCHILLA_FUR.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int warmth = ColdWeather.warmthOf(stack);
        if (warmth > 0) {
            tooltip.add(Component.translatable("item.reikosfarming.knitwear.warmth", warmth).withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
