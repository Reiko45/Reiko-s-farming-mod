package io.github.reiko45.reikosfarming.muskox;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A fine-toothed bone comb. Right-click a grown musk ox with it to comb its qiviut out from under the guard hair
 * ({@link MuskOxEntity#comb}): the Qiviut goes straight into your inventory. A musk ox that's been combed (or is too young,
 * poorly, or somewhere too hot to grow it) says so instead.
 */
public class QiviutCombItem extends Item {
    public QiviutCombItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof MuskOxEntity ox)) {
            return InteractionResult.PASS;
        }
        if (player.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        ItemStack qiviut = ox.comb(player);
        if (qiviut.isEmpty()) {
            player.displayClientMessage(ox.whyNotCombed(), true);
            return InteractionResult.CONSUME;
        }
        if (!player.getInventory().add(qiviut)) {
            player.drop(qiviut, false);
        }
        stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.qiviut_comb.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
