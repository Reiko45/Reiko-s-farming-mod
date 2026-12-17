package io.github.reiko45.reikosfarming.leather;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.wagon.FarmWagonEntity;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Harnesses on horses, donkeys and mules ({@link Leatherwork#HARNESS_ANIMALS}). Right-click a tame, grown one with a Harness to
 * put it on; sneak and right-click it with shears to take it off (its Saddlebags, if it has them, come off first). A harnessed
 * animal pulls a Farm Wagon or a Horse Plough, Harrow or Seeder {@code harnessBoost} faster than its own pace, and walks a Mill Sweep round that much faster too. It
 * drops its harness when it dies.
 */
public final class Harnesses {
    /** The speed a harnessed animal gets while it pulls a wagon. */
    public static final ResourceLocation PULLING = ReikosFarming.id("harness_pulling");
    /** How often a harnessed animal checks whether it's pulling a wagon, in ticks. */
    private static final int INTERVAL = 10;

    private Harnesses() {
    }

    /** How much faster a harnessed animal pulls and walks a sweep: 0.25 is a quarter faster. */
    public static double boost() {
        return Config.SPEC.isLoaded() ? Config.HARNESS_BOOST.get() : Config.HARNESS_BOOST.getDefault();
    }

    public static boolean canWear(Entity entity) {
        return entity instanceof LivingEntity && entity.getType().is(Leatherwork.HARNESS_ANIMALS);
    }

    public static boolean isHarnessed(Entity entity) {
        return canWear(entity) && entity.getData(Leatherwork.HARNESSED);
    }

    /** How much faster than its own pace {@code animal} walks a Mill Sweep round: 1 + {@code harnessBoost} with a harness on. */
    public static float sweepFactor(Entity animal) {
        return isHarnessed(animal) ? 1.0F + (float) boost() : 1.0F;
    }

    /** Why {@code animal} can't take a harness, or null if it can. */
    @Nullable
    public static Component whyNot(Entity animal) {
        if (!canWear(animal)) {
            return Component.translatable("item.reikosfarming.harness.not_draft_animal");
        } else if (isHarnessed(animal)) {
            return Component.translatable("item.reikosfarming.harness.already", animal.getDisplayName());
        } else if (animal instanceof AbstractHorse horse && horse.isBaby()) {
            return Component.translatable("item.reikosfarming.harness.too_young", animal.getDisplayName());
        } else if (animal instanceof AbstractHorse horse && !horse.isTamed()) {
            return Component.translatable("item.reikosfarming.harness.untamed", animal.getDisplayName());
        }
        return null;
    }

    /** Puts a harness on {@code animal}. Returns false if it can't take one. */
    public static boolean putOn(Entity animal) {
        if (whyNot(animal) != null) {
            return false;
        }
        animal.setData(Leatherwork.HARNESSED, true);
        animal.level().playSound(null, animal, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.NEUTRAL, 1.0F, 0.9F);
        animal.gameEvent(GameEvent.EQUIP);
        if (animal instanceof LivingEntity living) {
            updatePulling(living);
        }
        return true;
    }

    /** Takes {@code animal}'s harness off and returns it, or empty if it had none. */
    public static ItemStack takeOff(Entity animal) {
        if (!isHarnessed(animal)) {
            return ItemStack.EMPTY;
        }
        animal.setData(Leatherwork.HARNESSED, false);
        animal.level().playSound(null, animal, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.NEUTRAL, 1.0F, 0.7F);
        if (animal instanceof LivingEntity living) {
            updatePulling(living);
        }
        return new ItemStack(Leatherwork.HARNESS.get());
    }

    /** Gives {@code animal} its harness's speed while it pulls a wagon or a horse-drawn tool, and takes it away when it doesn't. */
    public static void updatePulling(LivingEntity animal) {
        AttributeInstance speed = animal.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        boolean pulling = isHarnessed(animal) && boost() > 0.0
                && (FarmWagonEntity.of(animal) != null || io.github.reiko45.reikosfarming.plough.HorseImplementEntity.pulledBy(animal) != null);
        if (!pulling) {
            if (speed.hasModifier(PULLING)) {
                speed.removeModifier(PULLING);
            }
        } else if (!speed.hasModifier(PULLING) || speed.getModifier(PULLING).amount() != boost()) {
            speed.addOrUpdateTransientModifier(new AttributeModifier(PULLING, boost(), AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    /** Putting a harness on, or taking it off with shears. */
    static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        Entity target = event.getTarget();
        Player player = event.getEntity();
        ItemStack held = event.getItemStack();
        if (!canWear(target)) {
            return;
        }
        if (held.getItem() instanceof HarnessItem) {
            if (!player.level().isClientSide()) {
                Component refused = whyNot(target);
                if (refused != null) {
                    player.displayClientMessage(refused, true);
                } else if (putOn(target)) {
                    held.consume(1, player);
                }
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide()));
        } else if (player.isSecondaryUseActive() && held.canPerformAction(ItemAbilities.SHEARS_HARVEST) && isHarnessed(target)) {
            if (!player.level().isClientSide()) {
                ItemStack harness = takeOff(target);
                if (!player.getInventory().add(harness)) {
                    player.drop(harness, false);
                }
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide()));
        }
    }

    /** A harnessed animal keeps checking whether it's pulling a wagon. */
    static void onEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if ((entity.tickCount + entity.getId()) % INTERVAL != 0 || !(entity.level() instanceof ServerLevel)
                || !(entity instanceof LivingEntity living) || !canWear(living)) {
            return;
        }
        if (isHarnessed(living) || hasPullingSpeed(living)) {
            updatePulling(living);
        }
    }

    private static boolean hasPullingSpeed(LivingEntity animal) {
        AttributeInstance speed = animal.getAttribute(Attributes.MOVEMENT_SPEED);
        return speed != null && speed.hasModifier(PULLING);
    }

    /** A harnessed animal that dies drops its harness. */
    static void onLivingDrops(LivingDropsEvent event) {
        LivingEntity animal = event.getEntity();
        if (animal.level().isClientSide() || !isHarnessed(animal)) {
            return;
        }
        animal.setData(Leatherwork.HARNESSED, false);
        ItemEntity harness = new ItemEntity(animal.level(), animal.getX(), animal.getY(), animal.getZ(),
                new ItemStack(Leatherwork.HARNESS.get()));
        harness.setDefaultPickUpDelay();
        event.getDrops().add(harness);
    }
}
