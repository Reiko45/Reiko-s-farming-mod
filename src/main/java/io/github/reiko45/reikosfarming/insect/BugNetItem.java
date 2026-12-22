package io.github.reiko45.reikosfarming.insect;

import java.util.Comparator;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A Bug Net catches butterflies and fireflies, gently: swing it at one, right-click one, or just right-click with one a few
 * blocks off in front of you. A tarantula, a scorpion or a stick insect can be caught with it too, with a right-click. The catch goes in your inventory, to let go again where you like (see {@link CaughtInsectItem}).
 */
public class BugNetItem extends Item {
    /** How far the net reaches with a right-click, in blocks. */
    public static final double REACH = 4.0;
    /** How closely you must be looking at an insect to sweep it up: the cosine of the widest angle. */
    private static final double AIM = 0.9;

    public BugNetItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack net = player.getItemInHand(hand);
        GardenInsect insect = aimedAt(player);
        if (insect == null) {
            return InteractionResultHolder.pass(net);
        }
        if (!level.isClientSide()) {
            catchInsect(player, insect, hand);
        }
        player.getCooldowns().addCooldown(this, 8);
        return InteractionResultHolder.sidedSuccess(net, level.isClientSide());
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (target instanceof io.github.reiko45.reikosfarming.crawly.CrawlyEntity crawly) {
            // A tarantula, a scorpion or a stick insect goes in the net too, wild as it may be.
            if (!player.level().isClientSide() && crawly.isAlive()) {
                crawly.pickUp(player);
                if (player.level() instanceof ServerLevel) {
                    stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
                }
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide());
        }
        if (!(target instanceof GardenInsect insect)) {
            return InteractionResult.PASS;
        }
        if (!player.level().isClientSide()) {
            catchInsect(player, insect, hand);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide());
    }

    /** The nearest butterfly or firefly within {@value #REACH} blocks that {@code player} is looking at, or null. */
    @Nullable
    public static GardenInsect aimedAt(Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);
        return player.level().getEntitiesOfClass(GardenInsect.class, player.getBoundingBox().inflate(REACH), GardenInsect::isAlive)
                .stream()
                .filter(insect -> {
                    Vec3 to = insect.getBoundingBox().getCenter().subtract(eye);
                    double distance = to.length();
                    return distance <= REACH && (distance < 0.5 || to.scale(1.0 / distance).dot(look) >= AIM);
                })
                .min(Comparator.comparingDouble(insect -> insect.distanceToSqr(eye)))
                .orElse(null);
    }

    /** Catches {@code insect} into {@code player}'s inventory (or at their feet), wearing the net in {@code hand} a little. */
    public static void catchInsect(Player player, GardenInsect insect, InteractionHand hand) {
        if (!insect.isAlive()) {
            return;
        }
        ItemStack caught = insect.caughtItem();
        Level level = player.level();
        level.playSound(null, insect.getX(), insect.getY(), insect.getZ(), SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 0.8F,
                1.2F + level.getRandom().nextFloat() * 0.3F);
        insect.discard();
        if (!player.getInventory().add(caught)) {
            player.drop(caught, false);
        }
        ItemStack net = player.getItemInHand(hand);
        if (net.getItem() instanceof BugNetItem && level instanceof ServerLevel) {
            net.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        }
    }
}
