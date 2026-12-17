package io.github.reiko45.reikosfarming.felt;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.knitting.YarnKind;
import io.github.reiko45.reikosfarming.leather.Harnesses;
import io.github.reiko45.reikosfarming.pack.PackAnimals;
import io.netty.buffer.ByteBuf;
import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Saddle Pads on horses, donkeys and mules ({@link Felting#SADDLE_PAD_ANIMALS}). Right-click a tame, grown one with a Saddle
 * Pad to put it on, under its saddle; sneak and right-click it with shears to take it off (a harness or saddlebags come off
 * first). An animal with a pad on is comfortable, and happier for it (see
 * {@link io.github.reiko45.reikosfarming.care.AnimalCare}); a happy horse runs faster. It drops its pad when it dies.
 */
public final class SaddlePads {
    /** The pad an animal wears: its colour and its felt. {@link #NONE} when it wears none. */
    public record Pad(int color, YarnKind fiber) {
        public static final Pad NONE = new Pad(-1, YarnKind.WOOL);
        public static final Codec<Pad> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.INT.fieldOf("color").forGetter(Pad::color),
                YarnKind.CODEC.optionalFieldOf("fiber", YarnKind.WOOL).forGetter(Pad::fiber)
        ).apply(instance, Pad::new));
        public static final StreamCodec<ByteBuf, Pad> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.INT, Pad::color,
                YarnKind.STREAM_CODEC, Pad::fiber,
                Pad::new);

        public boolean worn() {
            return color >= 0;
        }

        /** The pad as an item again. */
        public ItemStack toItem() {
            ItemStack stack = new ItemStack(Felting.SADDLE_PAD.get());
            stack.set(Felting.FELT_FIBER.get(), fiber);
            stack.set(DataComponents.DYED_COLOR, new DyedItemColor(color & 0xFFFFFF, false));
            return stack;
        }

        /** What putting {@code stack} on an animal puts on it. */
        public static Pad of(ItemStack stack) {
            return new Pad(Felting.pieceColor(stack), Felting.fiberOf(stack));
        }
    }

    private SaddlePads() {
    }

    public static boolean canWear(Entity entity) {
        return entity instanceof LivingEntity && entity.getType().is(Felting.SADDLE_PAD_ANIMALS);
    }

    /** The pad {@code entity} wears, or {@link Pad#NONE}. */
    public static Pad padOf(Entity entity) {
        return canWear(entity) ? entity.getData(Felting.WORN_SADDLE_PAD) : Pad.NONE;
    }

    public static boolean isPadded(Entity entity) {
        return padOf(entity).worn();
    }

    /** Why {@code animal} can't take a pad, or null if it can. */
    @Nullable
    public static Component whyNot(Entity animal) {
        if (!canWear(animal)) {
            return Component.translatable("item.reikosfarming.saddle_pad.not_horse");
        } else if (isPadded(animal)) {
            return Component.translatable("item.reikosfarming.saddle_pad.already", animal.getDisplayName());
        } else if (animal instanceof AbstractHorse horse && horse.isBaby()) {
            return Component.translatable("item.reikosfarming.saddle_pad.too_young", animal.getDisplayName());
        } else if (animal instanceof AbstractHorse horse && !horse.isTamed()) {
            return Component.translatable("item.reikosfarming.saddle_pad.untamed", animal.getDisplayName());
        }
        return null;
    }

    /** Puts the pad {@code stack} is on {@code animal}. Doesn't change the stack. Returns false if it can't take one. */
    public static boolean putOn(Entity animal, ItemStack stack) {
        if (whyNot(animal) != null) {
            return false;
        }
        animal.setData(Felting.WORN_SADDLE_PAD, Pad.of(stack));
        animal.level().playSound(null, animal, SoundEvents.WOOL_PLACE, SoundSource.NEUTRAL, 1.0F, 0.9F);
        animal.gameEvent(GameEvent.EQUIP);
        return true;
    }

    /** Takes {@code animal}'s pad off and returns it, or empty if it had none. */
    public static ItemStack takeOff(Entity animal) {
        Pad pad = padOf(animal);
        if (!pad.worn()) {
            return ItemStack.EMPTY;
        }
        animal.setData(Felting.WORN_SADDLE_PAD, Pad.NONE);
        animal.level().playSound(null, animal, SoundEvents.WOOL_BREAK, SoundSource.NEUTRAL, 1.0F, 0.9F);
        return pad.toItem();
    }

    /** Putting a pad on, or taking it off with shears once the harness and saddlebags are off. */
    static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        Entity target = event.getTarget();
        Player player = event.getEntity();
        ItemStack held = event.getItemStack();
        if (!canWear(target)) {
            return;
        }
        if (held.getItem() instanceof SaddlePadItem) {
            if (!player.level().isClientSide()) {
                Component refused = whyNot(target);
                if (refused != null) {
                    player.displayClientMessage(refused, true);
                } else if (putOn(target, held)) {
                    held.consume(1, player);
                }
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide()));
        } else if (player.isSecondaryUseActive() && held.canPerformAction(ItemAbilities.SHEARS_HARVEST) && isPadded(target)
                && !Harnesses.isHarnessed(target) && !PackAnimals.hasBags(target)) {
            if (!player.level().isClientSide()) {
                ItemStack pad = takeOff(target);
                if (!player.getInventory().add(pad)) {
                    player.drop(pad, false);
                }
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide()));
        }
    }

    /** An animal with a pad on that dies drops its pad. */
    static void onLivingDrops(LivingDropsEvent event) {
        LivingEntity animal = event.getEntity();
        if (animal.level().isClientSide() || !isPadded(animal)) {
            return;
        }
        ItemEntity pad = new ItemEntity(animal.level(), animal.getX(), animal.getY(), animal.getZ(), takeOff(animal));
        pad.setDefaultPickUpDelay();
        event.getDrops().add(pad);
    }
}
