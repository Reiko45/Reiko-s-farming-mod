package io.github.reiko45.reikosfarming.wildcat;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A feather on a string on a stick. Twitch it, and every cat within {@value #REACH} blocks that isn't asleep wants it: wild ones come and play
 * ({@link SmallCatEntity#tease}), and are easier won over for it; house cats, barn cats and ocelots come running and jump for it too.
 */
public class FeatherLureItem extends Item {
    /** How far off cats see it, in blocks. */
    public static final int REACH = 12;
    private static final int COOLDOWN = 30;

    public FeatherLureItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), WildCats.LURE_SWISH.get(), player.getSoundSource(), 0.6F,
                0.9F + level.getRandom().nextFloat() * 0.2F);
        player.getCooldowns().addCooldown(this, COOLDOWN);
        if (!level.isClientSide()) {
            if (twitch(level, player) > 0) {
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            }
            player.awardStat(Stats.ITEM_USED.get(this));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** Every cat near {@code player} sees it. Returns how many come. */
    public static int twitch(Level level, Player player) {
        int come = 0;
        for (PathfinderMob cat : level.getEntitiesOfClass(PathfinderMob.class, player.getBoundingBox().inflate(REACH, 4.0, REACH),
                mob -> mob.isAlive() && mob.distanceToSqr(player) <= REACH * REACH && mob.hasLineOfSight(player))) {
            if (cat instanceof SmallCatEntity wild ? wild.tease(player) : cat.getType().is(WildCats.PLAYS_WITH_LURE) && comes(cat, player)) {
                come++;
            }
        }
        return come;
    }

    /** A house cat runs up to it; and one that's there already jumps for it. */
    private static boolean comes(PathfinderMob cat, Player player) {
        if (cat.isPassenger() || cat.isLeashed() || cat.isSleeping()) {
            return false;
        }
        Vec3 lure = player.position().add(Vec3.directionFromRotation(0.0F, player.getYRot()).scale(1.2));
        cat.getLookControl().setLookAt(player, 60.0F, 60.0F);
        if (cat.distanceToSqr(lure) > 2.5 * 2.5) {
            return cat.getNavigation().moveTo(lure.x, lure.y, lure.z, 1.3);
        }
        cat.getJumpControl().jump();
        if (cat instanceof AgeableMob kitten && kitten.isBaby()) {
            kitten.ageUp(10, true);
        }
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.feather_lure.hint").withStyle(ChatFormatting.GRAY));
    }
}
