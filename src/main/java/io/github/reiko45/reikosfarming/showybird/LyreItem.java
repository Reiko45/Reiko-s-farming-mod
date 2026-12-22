package io.github.reiko45.reikosfarming.showybird;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * A Lyre, strung between two of a lyrebird's plumes. Play it, and everything within {@code lyreCalmRadius} blocks that has it in for
 * someone (a bull, a wolf, a swarm of bees; not a monster) thinks better of it. Cockatoos dance to it.
 */
public class LyreItem extends Item {
    /** How long a tune is, in ticks. */
    public static final int TUNE = 80;

    public LyreItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack lyre = player.getItemInHand(hand);
        player.getCooldowns().addCooldown(this, TUNE);
        if (level instanceof ServerLevel server) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), ShowyBirds.LYRE_TUNE.get(), SoundSource.PLAYERS, 1.2F, 1.0F);
            level.gameEvent(GameEvent.INSTRUMENT_PLAY, player.position(), GameEvent.Context.of(player));
            server.sendParticles(ParticleTypes.NOTE, player.getX(), player.getY() + 1.6, player.getZ(), 5, 0.5, 0.3, 0.5, 1.0);
            calm(server, player);
        }
        return InteractionResultHolder.sidedSuccess(lyre, level.isClientSide());
    }

    /** Everything angry round {@code player}, monsters aside, lets it go. Returns how many did. */
    public static int calm(ServerLevel level, Player player) {
        int radius = ShowyBirds.lyreCalmRadius();
        int calmed = 0;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(radius, 5.0, radius),
                mob -> mob.isAlive() && !(mob instanceof Enemy) && (mob.getTarget() != null || mob instanceof NeutralMob neutral && neutral.isAngry()))) {
            if (mob instanceof NeutralMob neutral) {
                neutral.stopBeingAngry();
            }
            mob.setTarget(null);
            mob.getNavigation().stop();
            level.sendParticles(ParticleTypes.HEART, mob.getX(), mob.getY() + mob.getBbHeight() + 0.2, mob.getZ(), 1, 0.2, 0.1, 0.2, 0.0);
            calmed++;
        }
        return calmed;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.lyre.hint").withStyle(ChatFormatting.GRAY));
    }
}
