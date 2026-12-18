package io.github.reiko45.reikosfarming.peafowl;

import io.github.reiko45.reikosfarming.bakery.BakeryOvenBlockEntity;
import io.github.reiko45.reikosfarming.hearth.HearthOvenBlockEntity;
import io.github.reiko45.reikosfarming.hearth.HeatLevel;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * A Peacock Fan: five train feathers on a stick. Fanning a lit Stone Hearth Oven or Bakery Oven drives its fire hotter, by
 * {@code fanHeat} hundredths of all the heat it can hold a wave; fanning the air is just a flourish.
 */
public class PeacockFanItem extends Item {
    /** Ticks between waves of the fan. */
    public static final int COOLDOWN = 10;

    public PeacockFanItem(Properties properties) {
        super(properties);
    }

    /** Whether there's a lit oven at this spot to fan. */
    public static boolean fannable(Level level, BlockPos pos) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        return blockEntity instanceof HearthOvenBlockEntity hearth && hearth.isLit()
                || blockEntity instanceof BakeryOvenBlockEntity bakery && bakery.isLit();
    }

    /** Fans the oven at this spot, if one's lit there; true if it did. */
    public static boolean fan(Level level, BlockPos pos) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof HearthOvenBlockEntity oven && oven.isLit()) {
            if (!level.isClientSide()) {
                oven.setHeat(oven.getHeat() + Math.max(1, Math.round(HeatLevel.MAX * Peafowl.fanHeat())));
            }
            return true;
        }
        if (blockEntity instanceof BakeryOvenBlockEntity oven && oven.isLit()) {
            if (!level.isClientSide()) {
                oven.setHeat(oven.getHeat() + Math.max(1, Math.round(BakeryOvenBlockEntity.maxHeat() * Peafowl.fanHeat())));
            }
            return true;
        }
        return false;
    }

    /** Before the oven opens its screen: a fan in hand fans it instead. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!fannable(level, pos)) {
            return InteractionResult.PASS;
        }
        if (player != null && player.getCooldowns().isOnCooldown(this)) {
            // Still swinging back: no wave, and no oven screen popping up either.
            return InteractionResult.FAIL;
        }
        fan(level, pos);
        wave(level, player, context.getHand());
        if (level instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 6, 0.25, 0.15, 0.25, 0.02);
            serverLevel.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 4, 0.2, 0.1, 0.2, 0.01);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Fanning the air: a flourish. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        wave(level, player, hand);
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    private void wave(Level level, Player player, InteractionHand hand) {
        if (player == null) {
            return;
        }
        player.swing(hand);
        player.getCooldowns().addCooldown(this, COOLDOWN);
        level.playSound(player, player.getX(), player.getEyeY(), player.getZ(), Peafowl.FAN_SWISH.get(), SoundSource.PLAYERS, 0.8F,
                0.9F + level.getRandom().nextFloat() * 0.2F);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.peacock_fan.hint").withStyle(ChatFormatting.GRAY));
    }
}
