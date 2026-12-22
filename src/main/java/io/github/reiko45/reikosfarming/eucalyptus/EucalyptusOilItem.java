package io.github.reiko45.reikosfarming.eucalyptus;

import io.github.reiko45.reikosfarming.swallow.Flies;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;

/**
 * Eucalyptus Oil: rubbed into the coat of an animal that gets flies, it sends off any it has and keeps them off for a day. The
 * bottle comes back.
 */
public class EucalyptusOilItem extends Item {
    public EucalyptusOilItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Animal animal) || !Flies.enabled() || !Flies.getsFlies(animal)) {
            return InteractionResult.PASS;
        }
        if (animal.level() instanceof ServerLevel level) {
            if (EucalyptusTrees.isFlyProof(animal)) {
                return InteractionResult.FAIL;
            }
            Flies.remove(animal);
            animal.setData(EucalyptusTrees.FLY_PROOF, level.getGameTime() + EucalyptusTrees.FLY_PROOF_TIME);
            level.sendParticles(ParticleTypes.SPLASH, animal.getX(), animal.getY(0.8), animal.getZ(), 14, 0.35, 0.2, 0.35, 0.05);
            level.playSound(null, animal, SoundEvents.BOTTLE_EMPTY, animal.getSoundSource(), 0.7F, 1.2F);
            player.setItemInHand(hand, ItemUtils.createFilledResult(player.getItemInHand(hand), player, new ItemStack(Items.GLASS_BOTTLE)));
        }
        return InteractionResult.sidedSuccess(animal.level().isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.eucalyptus_oil.hint").withStyle(ChatFormatting.GRAY));
    }
}
