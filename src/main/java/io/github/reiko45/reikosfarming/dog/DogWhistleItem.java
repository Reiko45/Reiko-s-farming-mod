package io.github.reiko45.reikosfarming.dog;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * A Dog Whistle. Blow it, and all your own dogs within {@code dogWhistleRange} blocks, of any breed, and your wolves too, drop what they're at
 * and follow you; sneak as you blow it and they stay where they are. A dog that was at work remembers its field: a Farm Bell sends it back.
 */
public class DogWhistleItem extends Item {
    /** Ticks before it can be blown again. */
    public static final int COOLDOWN = 20;

    public DogWhistleItem(Properties properties) {
        super(properties);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.TOOT_HORN;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 12;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        player.getCooldowns().addCooldown(this, COOLDOWN);
        if (level instanceof ServerLevel server) {
            boolean stay = player.isSecondaryUseActive();
            int heard = blow(server, player, stay).size();
            player.displayClientMessage(heard == 0 ? Component.translatable("item.reikosfarming.dog_whistle.nobody", WorkingDogs.whistleRange())
                    : Component.translatable("item.reikosfarming.dog_whistle." + (stay ? "stay" : "follow") + (heard == 1 ? ".one" : ""), heard), true);
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.consume(stack);
    }

    /** {@code owner} blows the whistle, for their dogs to stay or to follow. Returns the dogs that heard it: any but those on a lead. */
    public static List<TamableAnimal> blow(ServerLevel level, LivingEntity owner, boolean stay) {
        level.playSound(null, owner.getX(), owner.getY(), owner.getZ(), WorkingDogs.WHISTLE.get(), SoundSource.PLAYERS, 1.5F, stay ? 0.85F : 1.0F);
        double reach = WorkingDogs.whistleRange();
        List<TamableAnimal> dogs = level.getEntitiesOfClass(TamableAnimal.class, owner.getBoundingBox().inflate(reach),
                dog -> (dog instanceof FarmDogEntity || dog instanceof Wolf) && dog.isAlive() && dog.isTame() && !dog.isLeashed() && !dog.isPassenger()
                        && owner.getUUID().equals(dog.getOwnerUUID()) && dog.distanceToSqr(owner) <= reach * reach);
        for (TamableAnimal dog : dogs) {
            if (dog instanceof FarmDogEntity farmDog) {
                farmDog.setMode(stay ? FarmDogEntity.Mode.SIT : FarmDogEntity.Mode.FOLLOW);
            } else {
                dog.setOrderedToSit(stay);
                dog.getNavigation().stop();
                dog.setTarget(null);
            }
        }
        return dogs;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.dog_whistle.hint").withStyle(ChatFormatting.GRAY));
    }
}
