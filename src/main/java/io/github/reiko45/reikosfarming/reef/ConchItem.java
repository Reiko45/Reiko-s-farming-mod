package io.github.reiko45.reikosfarming.reef;

import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * A Conch: a big pink shell with a hole in the end. Blow it, and the sea animals that trust you, within {@code conchCallRadius} blocks,
 * come to you ({@link SeaAnimal#comeTo}): narwhals and belugas, manta rays, stingrays and the rest.
 */
public class ConchItem extends Item {
    /** How long they stay round you, and ticks before it can be blown again. */
    public static final int CALL_TIME = 600;
    public static final int COOLDOWN = 100;

    public ConchItem(Properties properties) {
        super(properties);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.TOOT_HORN;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 50;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        player.getCooldowns().addCooldown(this, COOLDOWN);
        if (level instanceof ServerLevel server) {
            int coming = blow(server, player).size();
            player.displayClientMessage(Component.translatable("item.reikosfarming.conch_shell." + (coming == 0 ? "nobody" : coming == 1 ? "one" : "coming"), coming), true);
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.consume(stack);
    }

    /** {@code who} blows the conch. Returns the animals that are coming. */
    public static List<SeaAnimal> blow(ServerLevel level, LivingEntity who) {
        level.playSound(null, who.getX(), who.getY(), who.getZ(), ReefLife.CONCH_CALL.get(), SoundSource.PLAYERS, 3.0F, 0.97F + level.getRandom().nextFloat() * 0.06F);
        double reach = ReefLife.conchRadius();
        List<SeaAnimal> coming = level.getEntitiesOfClass(SeaAnimal.class, who.getBoundingBox().inflate(reach),
                animal -> animal.isAlive() && animal.isTrusting() && !animal.isVehicle() && animal.distanceToSqr(who) <= reach * reach);
        coming.forEach(animal -> animal.comeTo(who, CALL_TIME));
        return coming;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.conch_shell.hint").withStyle(ChatFormatting.GRAY));
    }
}
