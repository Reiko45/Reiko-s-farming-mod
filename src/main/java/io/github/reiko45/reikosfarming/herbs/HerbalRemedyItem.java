package io.github.reiko45.reikosfarming.herbs;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * A Herbal Remedy: a bottle of chamomile and herbs steeped in water, given to farm animals.
 *
 * <p>It's in {@link AnimalCare#MEDICINE}, so it cures a sick animal (animal care listens for that tag and goes first).
 * Given to an animal that's hurt, it heals it over ten seconds (see {@link #onEntityInteract}). Either way the bottle comes back.
 */
public class HerbalRemedyItem extends Item {
    /** Regeneration II for this long heals a cow or sheep from nearly dead to full. */
    public static final int REGENERATION_TICKS = 200;

    public HerbalRemedyItem(Properties properties) {
        super(properties);
    }

    /**
     * Gives the remedy in a player's hand to a hurt farm animal they right-click. Listens at low priority and skips a cancelled
     * interaction, so animal care's cure for a sick animal (which takes anything in {@link AnimalCare#MEDICINE}) goes first.
     * It runs before the animal's own interaction, which also lets the bottle go back in the hand: given through
     * {@code interactLivingEntity}, vanilla would empty the hand after the last remedy was used.
     */
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof HerbalRemedyItem) || !(event.getTarget() instanceof LivingEntity target) || !heal(target)) {
            return;
        }
        Player player = event.getEntity();
        if (player.level() instanceof ServerLevel level) {
            level.playSound(null, target.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.NEUTRAL, 0.8F, 1.2F);
            level.sendParticles(ParticleTypes.HEART, target.getX(), target.getY() + target.getBbHeight(), target.getZ(),
                    4, 0.3, 0.2, 0.3, 0.0);
            player.setItemInHand(event.getHand(), ItemUtils.createFilledResult(stack, player, stack.getCraftingRemainingItem()));
            target.gameEvent(GameEvent.ENTITY_INTERACT, player);
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide()));
        event.setCanceled(true);
    }

    /**
     * Gives {@code target} the remedy, if it's a farm animal that's hurt and not already getting better: Regeneration II for
     * {@link #REGENERATION_TICKS}. Returns whether it took it.
     */
    public static boolean heal(LivingEntity target) {
        if (!(target instanceof Animal) || !target.isAlive() || target.getHealth() >= target.getMaxHealth()
                || target.hasEffect(MobEffects.REGENERATION)) {
            return false;
        }
        if (!target.level().isClientSide()) {
            target.addEffect(new MobEffectInstance(MobEffects.REGENERATION, REGENERATION_TICKS, 1));
        }
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
