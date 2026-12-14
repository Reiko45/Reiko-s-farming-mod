package io.github.reiko45.reikosfarming.sewing;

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
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Farm Overalls: bib-and-brace work trousers sewn from sturdy cloth, in its colour (dyeable like leather afterwards), with brass
 * buttons. Worn, they keep you from trampling farmland when you jump on it, and thorns can't scratch through them: not a sweet
 * berry bush's, nor a thorny hedge's when you push into it or pick its berries.
 */
public class FarmOverallsItem extends ArmorItem {
    /** Plain denim blue, before they're sewn from anything. */
    public static final int DENIM = 0x47638F;

    public FarmOverallsItem(Holder<ArmorMaterial> material, Properties properties) {
        super(material, Type.LEGGINGS, properties);
    }

    /** Whether {@code entity} is wearing Farm Overalls. */
    public static boolean isWearing(Entity entity) {
        return entity instanceof LivingEntity living && living.getItemBySlot(EquipmentSlot.LEGS).getItem() instanceof FarmOverallsItem;
    }

    /** Thorns can't scratch through overalls: a berry bush's, a hedge's, anything in {@link Sewing#THORNY}. */
    public static boolean stopsThorns(DamageSource source) {
        return source.is(Sewing.THORNY);
    }

    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (stopsThorns(event.getSource()) && isWearing(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    /** Nobody wearing overalls tramples farmland. */
    public static void onFarmlandTrample(BlockEvent.FarmlandTrampleEvent event) {
        if (isWearing(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.farm_overalls.trample").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.reikosfarming.farm_overalls.thorns").withStyle(ChatFormatting.GRAY));
    }
}
