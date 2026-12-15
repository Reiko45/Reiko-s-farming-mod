package io.github.reiko45.reikosfarming.leather;

import io.github.reiko45.reikosfarming.Config;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * A Leather Apron: a heavy bib apron of tanned leather, tied behind with thongs, worn on the chest. It's dyeable like leather
 * armour. Sparks, flames, campfires and hot floors ({@link Leatherwork#APRON_GUARDS}) do {@code apronFireProtection} less harm
 * through it, and you can reach into a hot Stone Hearth Oven in one without burning your hands: its skirt makes a fine oven
 * cloth.
 */
public class LeatherApronItem extends ArmorItem {
    /** Plain tanned leather, before it's dyed. */
    public static final int TAN = 0x9A6236;

    public LeatherApronItem(Holder<ArmorMaterial> material, Properties properties) {
        super(material, Type.CHESTPLATE, properties);
    }

    /** Whether {@code entity} is wearing a Leather Apron. */
    public static boolean isWearing(Entity entity) {
        return entity instanceof LivingEntity living && living.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof LeatherApronItem;
    }

    /** How much of a burn an apron takes off: 0.5 halves it. */
    public static double protection() {
        return Config.SPEC.isLoaded() ? Config.APRON_FIRE_PROTECTION.get() : Config.APRON_FIRE_PROTECTION.getDefault();
    }

    /** Whether an apron guards against {@code source}. */
    public static boolean guards(DamageSource source) {
        return source.is(Leatherwork.APRON_GUARDS);
    }

    static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (guards(event.getSource()) && isWearing(event.getEntity())) {
            event.setAmount((float) (event.getAmount() * (1.0 - protection())));
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int percent = (int) Math.round(protection() * 100.0);
        if (percent > 0) {
            tooltip.add(Component.translatable("item.reikosfarming.leather_apron.burns", percent).withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("item.reikosfarming.leather_apron.oven").withStyle(ChatFormatting.GRAY));
    }
}
