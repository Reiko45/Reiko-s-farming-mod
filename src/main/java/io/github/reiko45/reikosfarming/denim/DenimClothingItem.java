package io.github.reiko45.reikosfarming.denim;

import io.github.reiko45.reikosfarming.sewing.FarmOverallsItem;
import io.github.reiko45.reikosfarming.sewing.Sewing;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Jeans and the Work Jacket: work clothes sewn from Denim, with copper rivets and brass buttons. They're as hard-wearing as iron,
 * keep you warm in the cold, and fade as they wear in: the more worn they are, the paler the indigo. Jeans keep thorns out like
 * Farm Overalls do, and worn together with the jacket they spare your farm tools wear (see {@link WorkClothes}). They dye like
 * leather armour, and sewn from dyed Denim they come out in its colour.
 */
public class DenimClothingItem extends ArmorItem {
    /** Fresh indigo denim: the same blue as Farm Overalls. */
    public static final int INDIGO = FarmOverallsItem.DENIM;
    /** What a worn-out piece has faded toward: a pale, washed-out sky. */
    public static final int FADED = 0xC9D3DE;
    /** How far toward {@link #FADED} a piece fades by the time it's worn out. */
    public static final float MAX_FADE = 0.55F;

    public DenimClothingItem(Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties);
    }

    /** Whether {@code entity} is wearing Jeans. */
    public static boolean isWearingJeans(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.LEGS).is(Denim.JEANS.get());
    }

    /** Whether {@code entity} is wearing a Work Jacket. */
    public static boolean isWearingJacket(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.CHEST).is(Denim.WORK_JACKET.get());
    }

    /** Thorns can't scratch through Jeans, as through Farm Overalls: a berry bush's, a hedge's, anything in {@link Sewing#THORNY}. */
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (FarmOverallsItem.stopsThorns(event.getSource()) && isWearingJeans(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    /** How faded {@code stack} is, from 0 (new) to {@link #MAX_FADE} (worn out). */
    public static float fade(ItemStack stack) {
        if (!stack.isDamageableItem() || stack.getMaxDamage() <= 0) {
            return 0.0F;
        }
        return MAX_FADE * Mth.clamp((float) stack.getDamageValue() / stack.getMaxDamage(), 0.0F, 1.0F);
    }

    /** The colour {@code stack} shows: its dye (indigo if it has none), faded as far as it's worn. Opaque ARGB. */
    public static int shownColor(ItemStack stack) {
        int dyed = DyedItemColor.getOrDefault(stack, INDIGO) & 0xFFFFFF;
        float fade = fade(stack);
        int red = Math.round(Mth.lerp(fade, FastColor.ARGB32.red(dyed), FastColor.ARGB32.red(FADED)));
        int green = Math.round(Mth.lerp(fade, FastColor.ARGB32.green(dyed), FastColor.ARGB32.green(FADED)));
        int blue = Math.round(Mth.lerp(fade, FastColor.ARGB32.blue(dyed), FastColor.ARGB32.blue(FADED)));
        return FastColor.ARGB32.color(255, red, green, blue);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (stack.is(Denim.JEANS.get())) {
            tooltip.add(Component.translatable("item.reikosfarming.jeans.thorns").withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("item.reikosfarming.work_clothes.set").withStyle(ChatFormatting.GRAY));
        if (fade(stack) >= MAX_FADE / 2) {
            tooltip.add(Component.translatable("item.reikosfarming.work_clothes.faded").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
