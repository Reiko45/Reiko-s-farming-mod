package io.github.reiko45.reikosfarming.critter;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Skunk Wash: vinegar and wood ash in a bottle, the old farm remedy for a skunk's spray. Right-click to scrub yourself with it,
 * or use it on an animal (a dog that went after a skunk, say): the smell ({@link SkunkedEffect}) is gone, and the bottle's
 * left.
 */
public class SkunkWashItem extends Item {
    public SkunkWashItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!SkunkedEffect.smellsOfSkunk(player)) {
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable("item.reikosfarming.skunk_wash.clean"), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide()) {
            washOff(player);
        }
        return InteractionResultHolder.sidedSuccess(used(stack, player), level.isClientSide());
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!SkunkedEffect.smellsOfSkunk(target)) {
            return InteractionResult.PASS;
        }
        if (!player.level().isClientSide()) {
            washOff(target);
            player.setItemInHand(hand, used(stack, player));
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide());
    }

    /** Scrubs the smell off {@code entity}, with a splash and some suds. */
    public static void washOff(LivingEntity entity) {
        SkunkedEffect.wash(entity);
        if (entity.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SPLASH, entity.getX(), entity.getY() + entity.getBbHeight() * 0.6, entity.getZ(), 16,
                    entity.getBbWidth() * 0.4, entity.getBbHeight() * 0.3, entity.getBbWidth() * 0.4, 0.1);
            level.sendParticles(ParticleTypes.BUBBLE_POP, entity.getX(), entity.getY() + entity.getBbHeight() * 0.6, entity.getZ(), 10,
                    entity.getBbWidth() * 0.4, entity.getBbHeight() * 0.3, entity.getBbWidth() * 0.4, 0.02);
            level.playSound(null, entity, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.6F, 1.2F);
        }
    }

    /** The stack once one wash is used: one fewer, and the empty bottle back (not in creative). */
    private static ItemStack used(ItemStack stack, Player player) {
        return ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE), false);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.skunk_wash.hint").withStyle(ChatFormatting.GRAY));
    }
}
