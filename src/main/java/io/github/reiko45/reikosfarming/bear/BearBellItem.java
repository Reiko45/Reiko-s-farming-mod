package io.github.reiko45.reikosfarming.bear;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * A Bear Bell: a little bell on a leather strap. Anywhere in your pack, it jingles as you walk, and bears that hear you coming
 * move off out of your way instead of being surprised (see {@link Bears#canBeHeard}). Crouch and it's still.
 */
public class BearBellItem extends Item {
    /** How often it jingles, walking, in ticks. */
    private static final int JINGLE_INTERVAL = 24;

    public BearBellItem(Properties properties) {
        super(properties);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        // On the client that's walking, softly; the server only needs to know it's there.
        if (level.isClientSide() && entity instanceof Player player && player.tickCount % JINGLE_INTERVAL == 0 && !player.isCrouching()
                && player.onGround() && player.getDeltaMovement().horizontalDistanceSqr() > 0.004) {
            level.playSound(player, player.getX(), player.getY(), player.getZ(), Bears.JINGLE.get(), SoundSource.PLAYERS, 0.35F,
                    0.95F + level.getRandom().nextFloat() * 0.1F);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.bear_bell.hint").withStyle(ChatFormatting.GRAY));
    }
}
