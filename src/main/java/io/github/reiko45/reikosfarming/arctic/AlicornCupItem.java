package io.github.reiko45.reikosfarming.arctic;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * An Alicorn Cup: gold set round the tip of a narwhal's tusk. Kings paid their weight for one, sure that no poison could harm whoever
 * drank from a unicorn's horn. Dip it in water and drink ({@link #isFull}): whatever ails you goes, and whatever does you good stays
 * (unlike with milk). It has {@value #USES} drinks in it.
 */
public class AlicornCupItem extends Item {
    public static final int USES = 64;
    private static final int DRINK_TIME = 32;

    private final boolean full;

    public AlicornCupItem(boolean full, Properties properties) {
        super(properties);
        this.full = full;
    }

    public boolean isFull() {
        return full;
    }

    /** {@code stack}, but full, or empty: as worn as it was, with its name and all. */
    public static ItemStack as(ItemStack stack, Item other) {
        ItemStack swapped = stack.transmuteCopy(other, 1);
        swapped.set(DataComponents.MAX_DAMAGE, USES);
        return swapped;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (full) {
            return ItemUtils.startUsingInstantly(level, player, hand);
        }
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        BlockPos pos = hit.getBlockPos();
        if (hit.getType() != HitResult.Type.BLOCK || !level.mayInteract(player, pos) || !level.getFluidState(pos).is(FluidTags.WATER)) {
            return InteractionResultHolder.pass(stack);
        }
        level.playSound(player, player.getX(), player.getY(), player.getZ(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 1.0F, 1.2F);
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(as(stack, ArcticLife.ALICORN_CUP_OF_WATER.get()), level.isClientSide());
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return full ? UseAnim.DRINK : UseAnim.NONE;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return full ? DRINK_TIME : 0;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity drinker) {
        if (!full) {
            return stack;
        }
        if (level instanceof ServerLevel server && cure(drinker) > 0) {
            server.sendParticles(ParticleTypes.END_ROD, drinker.getX(), drinker.getEyeY(), drinker.getZ(), 12, 0.3, 0.4, 0.3, 0.02);
            server.playSound(null, drinker.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.2F);
        }
        if (drinker instanceof Player player) {
            player.awardStat(Stats.ITEM_USED.get(this));
            if (player.hasInfiniteMaterials()) {
                return stack;
            }
        }
        ItemStack empty = as(stack, ArcticLife.ALICORN_CUP.get());
        if (level instanceof ServerLevel) {
            empty.hurtAndBreak(1, drinker, LivingEntity.getSlotForHand(drinker.getUsedItemHand()));
        }
        return empty;
    }

    /** Everything that does {@code drinker} harm wears off. Returns how much there was of it. */
    public static int cure(LivingEntity drinker) {
        int cured = 0;
        for (MobEffectInstance effect : new ArrayList<>(drinker.getActiveEffects())) {
            if (effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL && drinker.removeEffect(effect.getEffect())) {
                cured++;
            }
        }
        return cured;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.alicorn_cup." + (full ? "full_hint" : "hint")).withStyle(ChatFormatting.GRAY));
    }
}
