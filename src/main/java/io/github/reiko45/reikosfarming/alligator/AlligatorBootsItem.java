package io.github.reiko45.reikosfarming.alligator;

import com.google.common.base.Suppliers;
import io.github.reiko45.reikosfarming.ReikosFarming;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/**
 * Alligator Leather Boots: as much protection as iron boots and a little tougher, light enough to swim in, and quick through the
 * water (as Depth Strider I).
 */
public class AlligatorBootsItem extends ArmorItem {
    /** How much more of its speed on land the wearer keeps in the water: a third, as Depth Strider I. */
    public static final double WATER_SPEED = 0.33;

    private final Supplier<ItemAttributeModifiers> modifiers;

    public AlligatorBootsItem(Holder<ArmorMaterial> material, Properties properties) {
        super(material, Type.BOOTS, properties);
        this.modifiers = Suppliers.memoize(() -> {
            ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
            for (ItemAttributeModifiers.Entry entry : super.getDefaultAttributeModifiers().modifiers()) {
                builder.add(entry.attribute(), entry.modifier(), entry.slot());
            }
            builder.add(Attributes.WATER_MOVEMENT_EFFICIENCY, new AttributeModifier(ReikosFarming.id("alligator_boots_swim"), WATER_SPEED,
                    AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.FEET);
            return builder.build();
        });
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers() {
        return modifiers.get();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
