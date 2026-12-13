package io.github.reiko45.reikosfarming.knitting;

import io.github.reiko45.reikosfarming.ReikosFarming;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A knitted piece of clothing, worn like armour: the Knit Cap and the Scarf on your head, the Sweater, and Socks on your feet.
 * Each keeps out some of the cold ({@link ColdWeather}), in the colour of the yarn it was knitted from; its yarn
 * ({@link Knitting#KNIT_YARN}) puts its name in front ("Llama Sweater") and changes how it wears (see {@link YarnKind}).
 */
public class KnitwearItem extends ArmorItem {
    /** Which piece it is, which picks the part of its texture drawn on the wearer. */
    public enum Look implements StringRepresentable {
        CAP("cap"),
        SCARF("scarf"),
        SWEATER("sweater"),
        SOCKS("socks");

        private final String name;

        Look(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    private final Look look;

    public KnitwearItem(Holder<ArmorMaterial> material, Type type, Look look, Properties properties) {
        super(material, type, properties);
        this.look = look;
    }

    public Look look() {
        return look;
    }

    /** The yarn {@code stack} was knitted from: wool unless it says otherwise. */
    public static YarnKind yarnOf(ItemStack stack) {
        return stack.getOrDefault(Knitting.KNIT_YARN.get(), YarnKind.WOOL);
    }

    /** "Wool Sweater", "Llama Scarf", "Silk Socks". */
    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.reikosfarming.knitwear", yarnOf(stack).displayName(), super.getName(stack));
    }

    /** {@code reikosfarming:textures/models/armor/knit_<piece>_<yarn>.png}: each piece and yarn draws its own. */
    @Override
    public ResourceLocation getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, ArmorMaterial.Layer layer, boolean innerModel) {
        return ReikosFarming.id("textures/models/armor/knit_" + look.getSerializedName() + "_" + yarnOf(stack).getSerializedName() + ".png");
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int warmth = ColdWeather.warmthOf(stack);
        if (warmth > 0) {
            tooltip.add(Component.translatable("item.reikosfarming.knitwear.warmth", warmth).withStyle(ChatFormatting.GOLD));
        }
        YarnKind yarn = yarnOf(stack);
        if (yarn != YarnKind.WOOL) {
            tooltip.add(Component.translatable("item.reikosfarming.knitwear." + yarn.getSerializedName()).withStyle(ChatFormatting.GRAY));
        }
    }
}
