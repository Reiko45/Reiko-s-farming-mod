package io.github.reiko45.reikosfarming.deepsea;

import io.github.reiko45.reikosfarming.ReikosFarming;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** An Angler Cap: a leather cap with an anglerfish's light hung over the eyes. With your head under water, you see as well as she does. */
public class AnglerCapItem extends ArmorItem {
    /** How long you go on seeing once you're out of the water, in ticks: more than ten seconds, or the screen would flicker. */
    public static final int GLOW_TIME = 230;

    public AnglerCapItem(Holder<ArmorMaterial> material, Properties properties) {
        super(material, Type.HELMET, properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!level.isClientSide() && level.getGameTime() % 10 == 0 && entity instanceof LivingEntity wearer) {
            light(stack, wearer);
        }
    }

    /** Lights {@code wearer}'s way, if it's on their head and their head's under water. Returns whether it did. */
    public static boolean light(ItemStack stack, LivingEntity wearer) {
        if (wearer.getItemBySlot(EquipmentSlot.HEAD) != stack || !wearer.isEyeInFluid(FluidTags.WATER)) {
            return false;
        }
        return wearer.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, GLOW_TIME, 0, true, false, true));
    }

    @Override
    public ResourceLocation getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, ArmorMaterial.Layer layer, boolean innerModel) {
        return ReikosFarming.id("textures/models/armor/angler_cap.png");
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
