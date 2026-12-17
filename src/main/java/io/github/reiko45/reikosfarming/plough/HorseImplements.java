package io.github.reiko45.reikosfarming.plough;

import io.github.reiko45.reikosfarming.ReikosFarming;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * What the horse-drawn tools (the Horse Plough, Horse Harrow and Horse Seeder, see {@link HorseImplementEntity}) share: the
 * animals that pull them, their slower pace at work, hitching one straight from its item, and the driver's key.
 */
public final class HorseImplements {
    /** The animals that pull the horse-drawn tools: by default the ones that pull a Farm Wagon. */
    public static final TagKey<EntityType<?>> PULLERS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("plough_pullers"));
    /** The slower pace of an animal leaning into the traces while its tool's at work. */
    public static final ResourceLocation DRAG = ReikosFarming.id("plough_drag");
    /** How often an animal checks it isn't still slowed by a tool it no longer pulls, in ticks. */
    private static final int DRAG_CHECK = 40;

    private HorseImplements() {
    }

    /** Called from {@link HorsePloughs#register}. */
    static void register() {
        NeoForge.EVENT_BUS.addListener(HorseImplements::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(HorseImplements::onEntityTick);
    }

    /** Whether {@code animal} is pulling a tool that's at work. */
    public static boolean isWorking(Entity animal) {
        if (!animal.getType().is(PULLERS)) {
            return false;
        }
        HorseImplementEntity tool = HorseImplementEntity.pulledBy(animal);
        return tool != null && tool.isLowered();
    }

    /** Whether {@code animal} is hard at work: pulling a plough or a harrow through the ground. It gets hungry twice as fast. */
    public static boolean isHardAtWork(Entity animal) {
        if (!animal.getType().is(PULLERS)) {
            return false;
        }
        HorseImplementEntity tool = HorseImplementEntity.pulledBy(animal);
        return tool != null && tool.isLowered() && tool.isHardWork();
    }

    /**
     * The driver's key (the tractor attachment key, J unless they change it), pressed in the saddle of an animal pulling a tool:
     * sets it to work or raises it. Returns false if {@code player} isn't riding one.
     */
    public static boolean toggleFromSaddle(Player player) {
        Entity mount = player.getVehicle();
        if (!(mount instanceof Mob animal) || animal.getControllingPassenger() != player) {
            return false;
        }
        HorseImplementEntity tool = HorseImplementEntity.pulledBy(animal);
        if (tool == null) {
            return false;
        }
        tool.toggle(player);
        return true;
    }

    /** Takes the slower pace off {@code animal}, if it has it. */
    static void clearDrag(@Nullable Entity animal) {
        if (animal instanceof LivingEntity living) {
            AttributeInstance speed = living.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null && speed.hasModifier(DRAG)) {
                speed.removeModifier(DRAG);
            }
        }
    }

    /** Hitches the tool in {@code stack} to {@code animal}, if it can pull one and isn't pulling anything already. */
    public static boolean hitch(Mob animal, Player player, ItemStack stack) {
        if (!(stack.getItem() instanceof HorseImplementItem implement)) {
            return false;
        }
        Component refusal = HorseImplementEntity.whyNot(animal, null, stack.getHoverName());
        if (refusal != null) {
            player.displayClientMessage(refusal, true);
            return false;
        }
        Level level = animal.level();
        HorseImplementEntity tool = implement.entityType().create(level);
        if (tool == null) {
            return false;
        }
        tool.loadFromItem(stack);
        tool.hitchTo(animal);
        level.addFreshEntity(tool);
        stack.consume(1, player);
        level.playSound(null, tool.getX(), tool.getY(), tool.getZ(), SoundEvents.LEASH_KNOT_PLACE, SoundSource.NEUTRAL, 1.0F, 0.9F);
        player.displayClientMessage(tool.hitchedMessage(animal), true);
        return true;
    }

    // ---- events

    /** Right-clicking a horse, donkey, mule or camel with a horse-drawn tool hitches it on, instead of mounting or feeding it. */
    static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof HorseImplementItem) || !(event.getTarget() instanceof Mob animal) || !animal.getType().is(PULLERS)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (!event.getLevel().isClientSide) {
            hitch(animal, event.getEntity(), stack);
        }
    }

    /** An animal still slowed by a tool it no longer has at work behind it (one that was lost, say) gets its pace back. */
    static void onEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (entity.tickCount % DRAG_CHECK != 0 || entity.level().isClientSide || !(entity instanceof LivingEntity living)
                || !entity.getType().is(PULLERS)) {
            return;
        }
        AttributeInstance speed = living.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && speed.hasModifier(DRAG) && !isWorking(entity)) {
            speed.removeModifier(DRAG);
        }
    }
}
