package io.github.reiko45.reikosfarming.beekeeping;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * A piece of the beekeeper's suit, sewn of white cloth: the Veil (a hood with a fine black net over the face), the Jacket (with
 * elastic at the cuffs) or the Trousers (tucked in at the ankles). Each stops a share of bee stings ({@link #stingProtection}):
 * the veil {@value #VEIL_SHARE}, the jacket {@value #JACKET_SHARE}, the trousers {@value #TROUSERS_SHARE}. All three together
 * stop every sting, and a bee that finds no way in gives up and calms down. A sting that's stopped does no harm and brings no
 * poison, and the bee keeps its stinger.
 */
public class BeekeeperSuitItem extends ArmorItem {
    public static final float VEIL_SHARE = 0.4F;
    public static final float JACKET_SHARE = 0.35F;
    public static final float TROUSERS_SHARE = 0.25F;

    public BeekeeperSuitItem(Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties);
    }

    /** The share of stings this piece stops. */
    public float share() {
        return switch (getType()) {
            case HELMET -> VEIL_SHARE;
            case CHESTPLATE -> JACKET_SHARE;
            case LEGGINGS -> TROUSERS_SHARE;
            default -> 0.0F;
        };
    }

    /** The share of bee stings what {@code entity} is wearing stops, from 0 (none) to 1 (all of them). */
    public static float stingProtection(LivingEntity entity) {
        float protection = 0.0F;
        for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS}) {
            if (entity.getItemBySlot(slot).getItem() instanceof BeekeeperSuitItem piece && piece.getEquipmentSlot() == slot) {
                protection += piece.share();
            }
        }
        return Math.min(1.0F, protection);
    }

    /** Whether {@code entity} is wearing the whole suit: veil, jacket and trousers. */
    public static boolean wearsWholeSuit(LivingEntity entity) {
        return stingProtection(entity) >= 0.999F;
    }

    /** A sting the suit stops does nothing; against the whole suit, the bee gives up. */
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!event.getSource().is(DamageTypes.STING)) {
            return;
        }
        LivingEntity entity = event.getEntity();
        float protection = stingProtection(entity);
        if (protection <= 0.0F) {
            return;
        }
        boolean whole = protection >= 0.999F;
        if (whole || entity.getRandom().nextFloat() < protection) {
            event.setCanceled(true);
            if (whole && event.getSource().getEntity() instanceof Bee bee) {
                bee.stopBeingAngry();
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.beekeeper_suit.hint", Math.round(share() * 100))
                .withStyle(ChatFormatting.GRAY));
    }
}
