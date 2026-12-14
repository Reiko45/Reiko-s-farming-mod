package io.github.reiko45.reikosfarming.teahouse;

import io.github.reiko45.reikosfarming.cooking.DrinkItem;
import io.github.reiko45.reikosfarming.herbs.ChamomileTeaItem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * A cup of tea from the teapot: drunk like Herbal Tea, with its food's effects, and what's special about it ({@link Perk}). Its
 * tooltip says what it does.
 */
public class TeaItem extends DrinkItem {
    /** What a tea does besides its effects. */
    public enum Perk {
        NONE,
        /**
         * Soothes away harmful effects, as Chamomile Tea does, and leaves a player as rested as a night's sleep, so phantoms let
         * them be.
         */
        REST;

        /** Does this to {@code drinker}. */
        public void apply(LivingEntity drinker) {
            if (this == REST) {
                ChamomileTeaItem.soothe(drinker);
                if (drinker instanceof ServerPlayer player) {
                    player.resetStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
                }
            }
        }
    }

    private final Perk perk;

    public TeaItem(Perk perk, Properties properties) {
        super(properties);
        this.perk = perk;
    }

    public Perk perk() {
        return perk;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide()) {
            perk.apply(entity);
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.BLUE));
    }
}
