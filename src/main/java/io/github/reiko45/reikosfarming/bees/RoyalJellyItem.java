package io.github.reiko45.reikosfarming.bees;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * Royal Jelly, found now and then on a Hive Frame as it fills. Fed to a grown bee it makes her a Bee Queen, to put in an
 * Apiary; given to an Apiary that has a queen, its bees raise a young queen on it. People can eat it too: it's filling,
 * and heals a little.
 */
public class RoyalJellyItem extends Item {
    public RoyalJellyItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Bee bee) || bee.isBaby() || !bee.isAlive()) {
            return InteractionResult.PASS;
        }
        if (player.level() instanceof ServerLevel level) {
            makeQueen(level, bee, player);
            stack.consume(1, player);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide());
    }

    /** Raises {@code bee} into a Bee Queen with wild traits, and hands her to {@code player}. Returns the queen. */
    public static ItemStack makeQueen(ServerLevel level, Bee bee, Player player) {
        ItemStack queen = BeeQueens.queenItem(QueenGenes.wild(level.getRandom(), 1));
        level.sendParticles(ParticleTypes.WAX_ON, bee.getX(), bee.getY() + 0.3, bee.getZ(), 10, 0.25, 0.25, 0.25, 0.0);
        level.playSound(null, bee.getX(), bee.getY(), bee.getZ(), SoundEvents.BEE_POLLINATE, SoundSource.NEUTRAL, 1.0F, 1.3F);
        bee.gameEvent(GameEvent.ENTITY_INTERACT, player);
        bee.discard();
        if (!player.getInventory().add(queen.copy())) {
            player.drop(queen.copy(), false);
        }
        player.displayClientMessage(Component.translatable("item.reikosfarming.royal_jelly.queen"), true);
        return queen;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.royal_jelly.hint").withStyle(ChatFormatting.GRAY));
    }
}
