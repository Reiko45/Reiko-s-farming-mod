package io.github.reiko45.reikosfarming.desert;

import io.github.reiko45.reikosfarming.bear.BearSprayItem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A Snake Rattle, off the end of a rattlesnake. Everything knows that sound: shake it, and the wild raiders within {@value #RANGE}
 * blocks ({@link DesertAnimals#RATTLE_SCARES}) leave what they're at and run.
 */
public class SnakeRattleItem extends Item {
    public static final int SHAKES = 64;
    public static final double RANGE = 10.0;
    /** Ticks between shakes. */
    public static final int COOLDOWN = 160;

    public SnakeRattleItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.getCooldowns().addCooldown(this, COOLDOWN);
        if (level instanceof ServerLevel server) {
            shake(server, player.position(), player);
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** One shake at {@code at}. Returns the animals it sent running. */
    public static List<Mob> shake(ServerLevel level, Vec3 at, LivingEntity holder) {
        List<Mob> scared = level.getEntitiesOfClass(Mob.class, AABB.ofSize(at, 2 * RANGE, RANGE, 2 * RANGE),
                mob -> mob != holder && mob.isAlive() && mob.getType().is(DesertAnimals.RATTLE_SCARES)
                        && !(mob instanceof OwnableEntity pet && pet.getOwnerUUID() != null) && mob.position().distanceToSqr(at) <= RANGE * RANGE);
        scared.forEach(mob -> BearSprayItem.repel(mob, at));
        level.playSound(null, at.x, at.y + 1.0, at.z, DesertAnimals.RATTLESNAKE_RATTLE.get(), SoundSource.PLAYERS, 1.4F,
                0.95F + level.getRandom().nextFloat() * 0.1F);
        return scared;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.snake_rattle.hint").withStyle(ChatFormatting.GRAY));
    }
}
