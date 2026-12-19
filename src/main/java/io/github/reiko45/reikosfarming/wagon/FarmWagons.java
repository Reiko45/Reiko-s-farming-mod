package io.github.reiko45.reikosfarming.wagon;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.plough.HorseImplementEntity;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The Farm Wagon (see {@link FarmWagonEntity}): its item and entity, the animals that pull it, and hitching it to one
 * straight from the item.
 */
public final class FarmWagons {
    /** The animals that can pull a Farm Wagon. */
    public static final TagKey<EntityType<?>> PULLERS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("wagon_pullers"));

    public static final DeferredItem<FarmWagonItem> ITEM = ModRegistries.ITEMS.register("farm_wagon",
            () -> new FarmWagonItem(new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<EntityType<?>, EntityType<FarmWagonEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("farm_wagon", () -> EntityType.Builder.<FarmWagonEntity>of(FarmWagonEntity::new, MobCategory.MISC)
                    .sized(1.5F, 1.4F)
                    .clientTrackingRange(10)
                    .updateInterval(5)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("farm_wagon"));

    private FarmWagons() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(FarmWagons::registerCapabilities);
    }

    /** Lets hoppers under a wagon empty it, hoppers into it fill it, and other mods' pipes do either. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerEntity(Capabilities.ItemHandler.ENTITY, ENTITY.get(), (wagon, context) -> wagon.itemHandler());
        event.registerEntity(Capabilities.ItemHandler.ENTITY_AUTOMATION, ENTITY.get(), (wagon, side) -> wagon.itemHandler());
    }

    /** Right-clicking a horse, donkey, mule or camel with a Farm Wagon hitches it on, instead of mounting or feeding it. */
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof FarmWagonItem) || !FarmWagonEntity.canPull(event.getTarget())) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (!event.getLevel().isClientSide) {
            hitch((Mob) event.getTarget(), event.getEntity(), stack);
        }
    }

    /** Hitches the wagon in {@code stack} to {@code animal}, if it can pull one and isn't pulling one already. */
    public static boolean hitch(Mob animal, Player player, ItemStack stack) {
        if (!FarmWagonEntity.canPull(animal)) {
            Component untrained = io.github.reiko45.reikosfarming.ox.Oxen.whyNot(animal); // an ox that isn't trained to pull yet
            player.displayClientMessage(untrained != null ? untrained
                    : Component.translatable("wagon.reikosfarming.not_a_puller", animal.getName()), true);
            return false;
        }
        FarmWagonEntity already = FarmWagonEntity.of(animal);
        if (already != null) {
            player.displayClientMessage(Component.translatable("wagon.reikosfarming.already", animal.getName()), true);
            return false;
        }
        HorseImplementEntity tool = HorseImplementEntity.pulledBy(animal);
        if (tool != null) {
            player.displayClientMessage(Component.translatable("implement.reikosfarming.already", animal.getName(), tool.getName()), true);
            return false;
        }
        Level level = animal.level();
        FarmWagonEntity wagon = ENTITY.get().create(level);
        if (wagon == null) {
            return false;
        }
        wagon.hitchTo(animal);
        wagon.loadFromItem(stack);
        level.addFreshEntity(wagon);
        stack.consume(1, player);
        level.playSound(null, wagon.getX(), wagon.getY(), wagon.getZ(), SoundEvents.LEASH_KNOT_PLACE, SoundSource.NEUTRAL, 1.0F, 0.9F);
        player.displayClientMessage(Component.translatable("wagon.reikosfarming.hitched", wagon.getName(), animal.getName()), true);
        return true;
    }
}
