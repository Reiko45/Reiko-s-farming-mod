package io.github.reiko45.reikosfarming.plough;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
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
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The Horse Plough (see {@link HorsePloughEntity}): a walking plough a horse, donkey, mule or camel pulls on its traces, to break
 * ground into farmland before there's a Farm Tractor. Its item and entity, the animals that pull it, hitching it to one straight
 * from the item, the driver's key, and the config.
 */
public final class HorsePloughs {
    /** The animals that can pull a Horse Plough: by default the ones that pull a Farm Wagon. */
    public static final TagKey<EntityType<?>> PULLERS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("plough_pullers"));
    /** The slower pace of an animal leaning into the traces while the share's in the ground. */
    public static final ResourceLocation DRAG = ReikosFarming.id("plough_drag");
    /** How many blocks of ground a new share ploughs before it's worn blunt (unless {@code horsePloughWear} is below 1). */
    public static final int SHARE_LIFE = 1024;
    /** How often an animal checks it isn't still slowed by a plough it no longer pulls, in ticks. */
    private static final int DRAG_CHECK = 40;

    public static final DeferredItem<HorsePloughItem> ITEM = ModRegistries.ITEMS.register("horse_plough",
            () -> new HorsePloughItem(new Item.Properties().durability(SHARE_LIFE)));

    public static final DeferredHolder<EntityType<?>, EntityType<HorsePloughEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("horse_plough", () -> EntityType.Builder.<HorsePloughEntity>of(HorsePloughEntity::new, MobCategory.MISC)
                    .sized(1.2F, 0.9F)
                    .clientTrackingRange(10)
                    .updateInterval(5)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("horse_plough"));

    private HorsePloughs() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(HorsePloughs::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(HorsePloughs::onEntityTick);
    }

    // ---- config

    /** How many rows wide the strip it ploughs is: the row it's in, then the next to its right, then the next to its left. */
    public static int width() {
        return Config.SPEC.isLoaded() ? Config.HORSE_PLOUGH_WIDTH.get() : Config.HORSE_PLOUGH_WIDTH.getDefault();
    }

    /** How much slower an animal walks with the share in the ground: 0.3 is three tenths slower. */
    public static double drag() {
        return Config.SPEC.isLoaded() ? Config.HORSE_PLOUGH_DRAG.get() : Config.HORSE_PLOUGH_DRAG.getDefault();
    }

    /** The chance that ploughing a block wears the share: 1 wears it every block, 0 never. */
    public static double wear() {
        return Config.SPEC.isLoaded() ? Config.HORSE_PLOUGH_WEAR.get() : Config.HORSE_PLOUGH_WEAR.getDefault();
    }

    // ---- animals at the plough

    /** Whether {@code animal} is pulling a Horse Plough with its share in the ground: hard work, that makes it hungry. */
    public static boolean isPloughing(Entity animal) {
        if (!animal.getType().is(PULLERS)) {
            return false;
        }
        HorsePloughEntity plough = HorsePloughEntity.of(animal);
        return plough != null && plough.isLowered();
    }

    /**
     * The driver's key (the tractor attachment key, J unless they change it), pressed in the saddle of an animal pulling a Horse
     * Plough: sets the share in the ground or tips the plough up. Returns false if {@code player} isn't riding one.
     */
    public static boolean toggleFromSaddle(Player player) {
        Entity mount = player.getVehicle();
        if (!(mount instanceof Mob animal) || animal.getControllingPassenger() != player) {
            return false;
        }
        HorsePloughEntity plough = HorsePloughEntity.of(animal);
        if (plough == null) {
            return false;
        }
        plough.toggle(player);
        return true;
    }

    /** Takes the plough's slower pace off {@code animal}, if it has it. */
    static void clearDrag(@Nullable Entity animal) {
        if (animal instanceof LivingEntity living) {
            AttributeInstance speed = living.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null && speed.hasModifier(DRAG)) {
                speed.removeModifier(DRAG);
            }
        }
    }

    // ---- events

    /** Right-clicking a horse, donkey, mule or camel with a Horse Plough hitches it on, instead of mounting or feeding it. */
    static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof HorsePloughItem) || !(event.getTarget() instanceof Mob animal) || !animal.getType().is(PULLERS)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (!event.getLevel().isClientSide) {
            hitch(animal, event.getEntity(), stack);
        }
    }

    /** An animal still slowed by a plough it no longer has its share down behind (one that was lost, say) gets its pace back. */
    static void onEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (entity.tickCount % DRAG_CHECK != 0 || entity.level().isClientSide || !(entity instanceof LivingEntity living)
                || !entity.getType().is(PULLERS)) {
            return;
        }
        AttributeInstance speed = living.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && speed.hasModifier(DRAG) && !isPloughing(entity)) {
            speed.removeModifier(DRAG);
        }
    }

    /** Hitches the plough in {@code stack} to {@code animal}, if it can pull one and isn't pulling anything already. */
    public static boolean hitch(Mob animal, Player player, ItemStack stack) {
        Component refusal = HorsePloughEntity.whyNot(animal, null);
        if (refusal != null) {
            player.displayClientMessage(refusal, true);
            return false;
        }
        Level level = animal.level();
        HorsePloughEntity plough = ENTITY.get().create(level);
        if (plough == null) {
            return false;
        }
        plough.loadFromItem(stack);
        plough.hitchTo(animal);
        level.addFreshEntity(plough);
        stack.consume(1, player);
        level.playSound(null, plough.getX(), plough.getY(), plough.getZ(), SoundEvents.LEASH_KNOT_PLACE, SoundSource.NEUTRAL, 1.0F, 0.9F);
        player.displayClientMessage(HorsePloughEntity.hitchedMessage(plough, animal), true);
        return true;
    }
}
