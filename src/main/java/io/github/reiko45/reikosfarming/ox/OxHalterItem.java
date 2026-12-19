package io.github.reiko45.reikosfarming.ox;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * A rope halter to train an ox. Right-click a cow calf with it and the calf becomes an ox calf in training, the halter on its
 * head (see {@link Oxen#halter}); a grown cow is too old to learn. Right-click an ox with one to see how its training is coming
 * on.
 */
public class OxHalterItem extends Item {
    public OxHalterItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (target instanceof OxEntity ox) {
            if (!player.level().isClientSide()) {
                player.displayClientMessage(ox.status(), true);
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide());
        }
        if (!(target instanceof Animal animal) || !target.getType().is(Oxen.TRAINABLE)) {
            return InteractionResult.PASS;
        }
        if (player.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!Oxen.isTrainableCalf(animal)) {
            player.displayClientMessage(Component.translatable("item.reikosfarming.ox_halter.too_old", animal.getName()), true);
            return InteractionResult.CONSUME;
        }
        OxEntity ox = Oxen.halter(animal);
        if (ox == null) {
            return InteractionResult.PASS;
        }
        stack.consume(1, player);
        player.displayClientMessage(Component.translatable("item.reikosfarming.ox_halter.haltered", ox.getName()), true);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.ox_halter.tooltip").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
