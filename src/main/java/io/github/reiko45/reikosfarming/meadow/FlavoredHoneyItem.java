package io.github.reiko45.reikosfarming.meadow;

import io.github.reiko45.reikosfarming.drinks.Drinks;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.HoneyBottleItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * A bottle of flavoured honey, from a hive in a meadow. It's honey in every way (it cures poison, leaves its bottle, and is in
 * {@code c:honey} for every honey recipe), and each flavour does a little more:
 *
 * <ul>
 *   <li>Wildflower: a few seconds of Regeneration.</li>
 *   <li>Clover: more filling than other honey.</li>
 *   <li>Lavender: calms Nausea and Tipsiness, and cures a hangover.</li>
 *   <li>Heather: Resistance for half a minute.</li>
 *   <li>Buckwheat: Absorption for a minute.</li>
 *   <li>Fireweed: Fire Resistance for half a minute.</li>
 *   <li>Sunflower: Haste for half a minute.</li>
 *   <li>Citrus Blossom: Speed for half a minute.</li>
 * </ul>
 */
public class FlavoredHoneyItem extends HoneyBottleItem {
    /** How long the half-minute flavours last, in ticks. */
    public static final int SHORT = 600;

    private final HoneyFlavor flavor;

    public FlavoredHoneyItem(HoneyFlavor flavor, Properties properties) {
        super(properties);
        this.flavor = flavor;
    }

    public HoneyFlavor flavor() {
        return flavor;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide()) {
            switch (flavor) {
                case WILDFLOWER -> entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100));
                case LAVENDER -> {
                    entity.removeEffect(MobEffects.CONFUSION);
                    entity.removeEffect(Drinks.TIPSY);
                }
                case HEATHER -> entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, SHORT));
                case BUCKWHEAT -> entity.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, SHORT * 2));
                case FIREWEED -> entity.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, SHORT));
                case SUNFLOWER -> entity.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, SHORT));
                case CITRUS -> entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, SHORT));
                default -> {
                    // Clover Honey is just more filling: see its food.
                }
            }
        }
        return super.finishUsingItem(stack, level, entity);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
