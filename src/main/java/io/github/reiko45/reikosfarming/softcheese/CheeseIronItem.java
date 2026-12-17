package io.github.reiko45.reikosfarming.softcheese;

import io.github.reiko45.reikosfarming.dairy.AgedCheeseWheelBlock;
import io.github.reiko45.reikosfarming.dairy.CheeseWheelBlock;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Cheese Iron: the long, hollow skewer a cheesemaker pushes into a cheese to pull out a plug and see how it's coming on. On a
 * fresh soft cheese, a cheese wheel or a ripe one it tells how far along it is; on a Blue Cheese it pierces air holes right
 * through, which the blue mold needs to spread (see {@link SoftCheeseBlock}). Piercing wears it a little.
 */
public class CheeseIronItem extends Item {
    public CheeseIronItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Player player = context.getPlayer();
        Component message;
        if (state.getBlock() instanceof SoftCheeseBlock cheese) {
            if (cheese.isBlue() && !state.getValue(SoftCheeseBlock.PIERCED)) {
                if (level.isClientSide()) {
                    return InteractionResult.SUCCESS;
                }
                SoftCheeseBlock.pierce(level, pos, state);
                level.playSound(null, pos, SoundEvents.HONEY_BLOCK_HIT, SoundSource.BLOCKS, 0.8F, 1.6F);
                if (player != null) {
                    context.getItemInHand().hurtAndBreak(1, player, LivingEntity.getSlotForHand(context.getHand()));
                }
                message = Component.translatable("item.reikosfarming.cheese_iron.pierced");
            } else {
                message = level.isClientSide() ? null : SoftCheeseBlock.status(level, pos, state);
            }
        } else if (state.getBlock() instanceof CheeseWheelBlock) {
            message = level.isClientSide() ? null : CheeseWheelBlock.status(level, pos, state);
        } else if (state.getBlock() instanceof AgedCheeseWheelBlock) {
            message = Component.translatable("item.reikosfarming.cheese_iron.ripe");
        } else {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            level.playSound(null, pos, SoundEvents.SLIME_SQUISH_SMALL, SoundSource.BLOCKS, 0.5F, 1.5F);
            if (player != null && message != null) {
                player.displayClientMessage(message, true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.cheese_iron.hint").withStyle(ChatFormatting.GRAY));
    }
}
