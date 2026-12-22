package io.github.reiko45.reikosfarming.sealife;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * Perfume, from ambergris and cut flowers. A puff of it and villagers are charmed: they knock something off their prices for
 * {@value #CHARM_TIME} ticks. There are {@value #USES} puffs in a bottle, and the glass bottle's left at the end.
 */
public class PerfumeItem extends HintItem {
    public static final int USES = 6;
    /** How long a puff lasts, in ticks: five minutes. */
    public static final int CHARM_TIME = 6000;

    public PerfumeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SeaLife.SPRITZ.get(), SoundSource.PLAYERS, 0.7F, 1.0F);
        player.getCooldowns().addCooldown(this, 20);
        if (level instanceof ServerLevel server) {
            player.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, CHARM_TIME, 0, false, true));
            server.sendParticles(ParticleTypes.CHERRY_LEAVES, player.getX(), player.getEyeY(), player.getZ(), 14, 0.5, 0.3, 0.5, 0.02);
            player.awardStat(Stats.ITEM_USED.get(this));
            if (!player.hasInfiniteMaterials()) {
                if (stack.getDamageValue() + 1 >= stack.getMaxDamage()) {
                    return InteractionResultHolder.consume(ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE)));
                }
                stack.setDamageValue(stack.getDamageValue() + 1);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** It's drawn by how much is left, not mended. */
    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }
}
