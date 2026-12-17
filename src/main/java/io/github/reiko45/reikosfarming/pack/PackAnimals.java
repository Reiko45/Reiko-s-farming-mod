package io.github.reiko45.reikosfarming.pack;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Leashable;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.horse.AbstractChestedHorse;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Donkeys and mules as pack animals (anything in {@code reikosfarming:pack_animals}).
 *
 * <ul>
 *   <li><b>Saddlebags.</b> Right-click a tamed, grown donkey or mule with Saddlebags to buckle them on: two leather bags of
 *       {@value #BAG_SLOTS} slots, more than a chest holds. Sneak and right-click it with an empty hand to look inside; sneak
 *       and right-click it with shears to unbuckle them, and they come off with everything still in them. An animal carries
 *       a chest or saddlebags, not both. Hoppers and pipes reach into the bags too.</li>
 *   <li><b>Picking up the harvest.</b> While a donkey or mule with saddlebags is led (on a lead, in a pack string or
 *       ridden), it picks up the crops, seeds, eggs, wool and the like ({@code reikosfarming:saddlebag_pickup}) lying on the
 *       ground it walks over ({@code saddlebagPickup}).</li>
 *   <li><b>Pack strings.</b> Already leading a donkey or mule? Put a lead on another and it's tied on behind the last one
 *       in your string instead of to you, so they follow nose to tail, up to {@code packStringLength} long. Right-click one
 *       in the string with shears to cut it loose.</li>
 * </ul>
 *
 * <p>Pack animals can also walk a Mill Sweep round to turn a mill when there's no wind ({@link MillSweeps}).
 */
public final class PackAnimals {
    /** Slots in a pair of saddlebags: two rows, one bag each side. A donkey's chest holds 15. */
    public static final int BAG_SLOTS = 18;
    /** How often a led pack animal looks for things to pick up, in ticks. */
    public static final int PICKUP_INTERVAL = 10;
    /** How far round a pack animal's feet it picks things up, in blocks. */
    public static final double PICKUP_REACH = 1.0;
    /** How far round the player to look for the pack animals they're leading, in blocks. */
    public static final double STRING_REACH = 12.0;

    /** The animals that carry saddlebags and go in pack strings: donkeys and mules. */
    public static final TagKey<EntityType<?>> PACK_ANIMALS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("pack_animals"));
    /** What a led pack animal with saddlebags picks up off the ground. */
    public static final TagKey<Item> PICKUP = ItemTags.create(ReikosFarming.id("saddlebag_pickup"));

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Saddlebags>> SADDLEBAGS =
            ModRegistries.ATTACHMENT_TYPES.register("saddlebags",
                    () -> AttachmentType.builder(() -> Saddlebags.NONE).serialize(Saddlebags.CODEC, Saddlebags::worn)
                            .sync(Saddlebags.STREAM_CODEC).build());

    public static final DeferredItem<SaddlebagsItem> SADDLEBAGS_ITEM = ModRegistries.ITEMS.register("saddlebags",
            () -> new SaddlebagsItem(new Item.Properties().stacksTo(1)));

    /** The live inside of each pack animal's bags, on the server (see {@link SaddlebagContainer}). */
    private static final Map<Entity, SaddlebagContainer> OPEN_BAGS = new WeakHashMap<>();

    private PackAnimals() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(PackAnimals::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, PackAnimals::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(PackAnimals::onEntityTick);
        NeoForge.EVENT_BUS.addListener(PackAnimals::onLivingDeath);
        MillSweeps.register(modEventBus);
    }

    /** Hoppers, pipes and other mods' machines reach into the bags of a donkey, mule or camel that carries them. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        for (EntityType<? extends AbstractHorse> type : List.of(EntityType.DONKEY, EntityType.MULE, EntityType.CAMEL)) {
            event.registerEntity(Capabilities.ItemHandler.ENTITY, type, (animal, context) -> hasBags(animal) ? new InvWrapper(bags(animal)) : null);
            event.registerEntity(Capabilities.ItemHandler.ENTITY_AUTOMATION, type, (animal, side) -> hasBags(animal) ? new InvWrapper(bags(animal)) : null);
        }
    }

    public static boolean isPackAnimal(Entity entity) {
        return entity instanceof AbstractHorse && entity.getType().is(PACK_ANIMALS);
    }

    // ---- saddlebags

    /** Whether {@code entity} carries saddlebags. */
    public static boolean hasBags(Entity entity) {
        return entity instanceof AbstractHorse && entity.getData(SADDLEBAGS).worn();
    }

    /** What's in {@code animal}'s saddlebags, to change (server side). Every change is saved with it. */
    public static SaddlebagContainer bags(AbstractHorse animal) {
        return OPEN_BAGS.computeIfAbsent(animal, entity -> new SaddlebagContainer(animal));
    }

    /** Why {@code animal} can't take saddlebags right now, or null if it can. */
    @Nullable
    public static Component whyNoBags(AbstractHorse animal) {
        if (!isPackAnimal(animal)) {
            return Component.translatable("item.reikosfarming.saddlebags.not_pack_animal");
        } else if (hasBags(animal)) {
            return Component.translatable("item.reikosfarming.saddlebags.already", animal.getDisplayName());
        } else if (animal.isBaby()) {
            return Component.translatable("item.reikosfarming.saddlebags.too_young", animal.getDisplayName());
        } else if (!animal.isTamed()) {
            return Component.translatable("item.reikosfarming.saddlebags.untamed", animal.getDisplayName());
        } else if (animal instanceof AbstractChestedHorse chested && chested.hasChest()) {
            return Component.translatable("item.reikosfarming.saddlebags.has_chest", animal.getDisplayName());
        }
        return null;
    }

    /** Buckles the saddlebags {@code stack} onto {@code animal}, with what's in them. Returns false if it can't take them. */
    public static boolean putOn(AbstractHorse animal, ItemStack stack) {
        if (whyNoBags(animal) != null || !stack.is(SADDLEBAGS_ITEM.get())) {
            return false;
        }
        ItemContainerContents contents = stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        animal.setData(SADDLEBAGS, new Saddlebags(true, contents));
        OPEN_BAGS.remove(animal);
        animal.level().playSound(null, animal, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.NEUTRAL, 1.0F, 1.0F);
        animal.gameEvent(GameEvent.EQUIP);
        return true;
    }

    /** Unbuckles {@code animal}'s saddlebags: the bags as an item, with what was in them; empty if it had none. */
    public static ItemStack takeOff(AbstractHorse animal) {
        if (!hasBags(animal)) {
            return ItemStack.EMPTY;
        }
        SaddlebagContainer open = OPEN_BAGS.remove(animal);
        Saddlebags worn = open != null
                ? new Saddlebags(true, ItemContainerContents.fromItems(open.getItems()))
                : animal.getData(SADDLEBAGS);
        animal.setData(SADDLEBAGS, Saddlebags.NONE);
        animal.level().playSound(null, animal, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.NEUTRAL, 1.0F, 0.8F);
        return worn.toItem();
    }

    /** Opens {@code animal}'s saddlebags for {@code player} to look in. */
    public static void open(Player player, AbstractHorse animal) {
        SaddlebagContainer bags = bags(animal);
        player.openMenu(new SimpleMenuProvider((id, inventory, who) -> new ChestMenu(MenuType.GENERIC_9x2, id, inventory, bags, 2),
                Component.translatable("container.reikosfarming.saddlebags", animal.getDisplayName())));
        animal.level().playSound(null, animal, SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.NEUTRAL, 0.6F, 1.3F);
    }

    // ---- picking up the harvest

    /** Whether {@code animal} is being led: on a lead (not just tied to a fence post), in a pack string, or ridden. */
    public static boolean isLed(AbstractHorse animal) {
        Entity holder = animal.getLeashHolder();
        return holder != null && !(holder instanceof LeashFenceKnotEntity) || animal.getControllingPassenger() instanceof Player;
    }

    private static boolean pickupEnabled() {
        return Config.SPEC.isLoaded() ? Config.SADDLEBAG_PICKUP.get() : Config.SADDLEBAG_PICKUP.getDefault();
    }

    /**
     * Picks up what {@code animal} is walking over that its bags take ({@code reikosfarming:saddlebag_pickup}), as far as
     * they have room. Returns how many items it picked up.
     */
    public static int pickUp(ServerLevel level, AbstractHorse animal) {
        if (!hasBags(animal)) {
            return 0;
        }
        AABB reach = animal.getBoundingBox().inflate(PICKUP_REACH, 0.5, PICKUP_REACH);
        List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, reach,
                item -> item.isAlive() && !item.hasPickUpDelay() && item.getItem().is(PICKUP));
        int picked = 0;
        SaddlebagContainer bags = bags(animal);
        for (ItemEntity item : items) {
            ItemStack stack = item.getItem();
            int before = stack.getCount();
            ItemStack left = bags.addItem(stack.copy());
            int taken = before - left.getCount();
            if (taken <= 0) {
                continue;
            }
            animal.take(item, taken);
            if (left.isEmpty()) {
                item.discard();
            } else {
                item.setItem(left);
            }
            picked += taken;
        }
        if (picked > 0) {
            level.playSound(null, animal, SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.3F,
                    1.4F + animal.getRandom().nextFloat() * 0.3F);
        }
        return picked;
    }

    /** A led pack animal with saddlebags picks up the harvest it walks over. */
    private static void onEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if ((entity.tickCount + entity.getId()) % PICKUP_INTERVAL != 0 || !(entity.level() instanceof ServerLevel level)
                || !(entity instanceof AbstractHorse animal) || !hasBags(animal) || !animal.isAlive() || !isLed(animal) || !pickupEnabled()) {
            return;
        }
        pickUp(level, animal);
    }

    /** A donkey or mule that dies drops its saddlebags, with everything still in them. */
    private static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof AbstractHorse animal && !animal.level().isClientSide() && hasBags(animal)) {
            animal.spawnAtLocation(takeOff(animal));
        }
    }

    // ---- pack strings

    /** The pack animals {@code player} is leading themselves, nearest first. */
    public static List<Mob> ledBy(Player player) {
        List<Mob> led = new ArrayList<>(player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(STRING_REACH),
                mob -> mob.isAlive() && isPackAnimal(mob) && mob.getLeashHolder() == player));
        led.sort(Comparator.comparingDouble(player::distanceToSqr));
        return led;
    }

    /** The pack animal tied on behind {@code leader} in a string, or null. */
    @Nullable
    public static Mob follower(Mob leader) {
        List<Mob> behind = leader.level().getEntitiesOfClass(Mob.class, leader.getBoundingBox().inflate(Leashable.LEASH_TOO_FAR_DIST),
                mob -> mob.isAlive() && isPackAnimal(mob) && mob.getLeashHolder() == leader);
        return behind.isEmpty() ? null : behind.getFirst();
    }

    /** The whole string from {@code leader} back: the leader first, then each animal tied on behind. */
    public static List<Mob> string(Mob leader) {
        List<Mob> string = new ArrayList<>();
        Mob at = leader;
        while (at != null && !string.contains(at) && string.size() < 64) {
            string.add(at);
            at = follower(at);
        }
        return string;
    }

    private static int stringLength() {
        return Config.SPEC.isLoaded() ? Config.PACK_STRING_LENGTH.get() : Config.PACK_STRING_LENGTH.getDefault();
    }

    /**
     * Ties {@code animal} on behind the last pack animal in the string {@code player} leads, with one of their leads. Returns
     * the animal it's tied to, or null if the player leads no pack animal (so the lead goes on the usual way) or the string
     * is already as long as it can be.
     */
    @Nullable
    public static Mob tieOn(Player player, Mob animal) {
        if (!isPackAnimal(animal) || !animal.canHaveALeashAttachedToIt()) {
            return null;
        }
        for (Mob leader : ledBy(player)) {
            if (leader == animal) {
                continue;
            }
            List<Mob> string = string(leader);
            if (string.contains(animal) || string.size() >= stringLength()) {
                continue;
            }
            Mob last = string.getLast();
            if (!animal.level().isClientSide()) {
                animal.setLeashedTo(last, true);
            }
            return last;
        }
        return null;
    }

    /** Cuts {@code animal} loose from the pack animal it's tied to, dropping the lead. Returns whether it was tied in a string. */
    public static boolean cutLoose(Mob animal, @Nullable Player player) {
        Entity holder = animal.getLeashHolder();
        if (holder == null || holder instanceof Player || holder instanceof LeashFenceKnotEntity) {
            return false;
        }
        if (!animal.level().isClientSide()) {
            animal.dropLeash(true, player == null || !player.hasInfiniteMaterials());
            animal.level().playSound(null, animal, SoundEvents.LEASH_KNOT_BREAK, SoundSource.NEUTRAL, 1.0F, 1.0F);
        }
        return true;
    }

    // ---- players

    /**
     * Saddlebags buckled on, opened (sneak, empty hand) or taken off (sneak, shears); a chest refused while it carries bags; a
     * lead tying it into the string you're leading; shears cutting it loose from a string.
     */
    private static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof AbstractHorse animal) || !isPackAnimal(animal) || event.getHand() != InteractionHand.MAIN_HAND
                && event.getItemStack().isEmpty()) {
            return;
        }
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        boolean client = event.getLevel().isClientSide();
        InteractionResult done = InteractionResult.sidedSuccess(client);
        if (stack.is(SADDLEBAGS_ITEM.get())) {
            Component why = whyNoBags(animal);
            if (why == null) {
                if (!client) {
                    putOn(animal, stack);
                    stack.consume(1, player);
                }
            } else if (!client) {
                player.displayClientMessage(why, true);
            }
            cancel(event, why == null ? done : InteractionResult.CONSUME);
        } else if (hasBags(animal) && stack.isEmpty() && player.isSecondaryUseActive() && !animal.isVehicle()) {
            if (!client) {
                open(player, animal);
            }
            cancel(event, done);
        } else if (hasBags(animal) && stack.is(Tags.Items.TOOLS_SHEAR) && player.isSecondaryUseActive()) {
            if (!client) {
                ItemStack bags = takeOff(animal);
                if (!player.addItem(bags)) {
                    player.drop(bags, false);
                }
            }
            cancel(event, done);
        } else if (hasBags(animal) && stack.is(Items.CHEST)) {
            if (!client) {
                player.displayClientMessage(Component.translatable("item.reikosfarming.saddlebags.no_chest", animal.getDisplayName()), true);
            }
            cancel(event, InteractionResult.CONSUME);
        } else if (stack.is(Items.LEAD) && animal.canHaveALeashAttachedToIt()) {
            Mob behind = tieOn(player, animal);
            if (behind != null) {
                if (!client) {
                    stack.consume(1, player);
                    player.displayClientMessage(Component.translatable("entity.reikosfarming.pack_string.tied", animal.getDisplayName(),
                            behind.getDisplayName()), true);
                }
                cancel(event, done);
            }
        } else if (stack.is(Tags.Items.TOOLS_SHEAR) && !player.isSecondaryUseActive() && cutLoose(animal, player)) {
            cancel(event, done);
        }
    }

    private static void cancel(PlayerInteractEvent.EntityInteract event, InteractionResult result) {
        event.setCanceled(true);
        event.setCancellationResult(result);
    }
}
