package io.github.reiko45.reikosfarming.pony;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Ponies, and the Pony Cart they pull.
 *
 * <ul>
 *   <li>Ponies ({@link PonyEntity}) run wild in small bands in meadows and on windswept hills, in every horse colour. They're
 *       always of one of the pony breeds ({@link io.github.reiko45.reikosfarming.breed.AnimalBreed.Kind#PONY}): the tiny, shaggy
 *       Shetland, the lively Welsh, the big grey Connemara and the bay Exmoor with its mealy muzzle. Ponies eat what horses do,
 *       breed only with other ponies, and are tamed like horses: ride one until it gives in, or, for a Shetland, which is too
 *       small for a grown rider, feed it by hand until it trusts you.</li>
 *   <li>The {@link PonyCartEntity Pony Cart}: a little two-wheeled cart with a bench for two and a box behind holding a row of
 *       nine. Lead a tame pony up to it and right-click to put it in the shafts (or right-click a pony with the cart), then sit
 *       in and drive. A Shetland pulls it a quarter faster, and no pony goes faster than it can trot; a sick one won't pull.</li>
 *   <li>Ponies are farm animals like horses: cared for, stalled, shod, groomed and harnessed, and they leave manure.</li>
 * </ul>
 */
public final class Ponies {
    // --- The animal

    public static final DeferredHolder<EntityType<?>, EntityType<PonyEntity>> PONY =
            ModRegistries.ENTITY_TYPES.register("pony", () -> EntityType.Builder.of(PonyEntity::new, MobCategory.CREATURE)
                    .sized(1.1F, 1.3F)
                    .eyeHeight(1.22F)
                    .passengerAttachments(1.12F)
                    .clientTrackingRange(10)
                    .build("pony"));

    /** A bay pony's brown coat and black mane. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("pony_spawn_egg",
            () -> new DeferredSpawnEggItem(PONY, 0x7A4A2A, 0x1E1A18, new Item.Properties()));

    // --- The cart

    public static final DeferredItem<PonyCartItem> CART_ITEM = ModRegistries.ITEMS.register("pony_cart",
            () -> new PonyCartItem(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<EntityType<?>, EntityType<PonyCartEntity>> CART =
            ModRegistries.ENTITY_TYPES.register("pony_cart", () -> EntityType.Builder.<PonyCartEntity>of(PonyCartEntity::new, MobCategory.MISC)
                    .sized(1.25F, 1.0F)
                    .eyeHeight(0.6F)
                    .clientTrackingRange(10)
                    .build("pony_cart"));

    /** The spawn egg, after the other farm animals'. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    /** The cart, after the Reindeer Sled. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(CART_ITEM);

    // --- Tags

    /** Biomes ponies run wild in: meadows and windswept hills. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_ponies"));

    /** How much faster a Shetland pulls a Pony Cart than other ponies, as a share of the cart's speed. */
    public static final double SHETLAND_CART_BOOST = 0.25;

    private Ponies() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(PONY.get(), PonyEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(PONY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        modEventBus.addListener(Ponies::registerCapabilities);
    }

    /** Lets hoppers under a cart empty its box, hoppers into it fill it, and other mods' pipes do either. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerEntity(Capabilities.ItemHandler.ENTITY, CART.get(), (cart, context) -> cart.itemHandler());
        event.registerEntity(Capabilities.ItemHandler.ENTITY_AUTOMATION, CART.get(), (cart, side) -> cart.itemHandler());
    }

    /** Whether {@code entity} is a pony in a Pony Cart's shafts. */
    public static boolean isPullingACart(@Nullable Entity entity) {
        return entity instanceof PonyEntity pony && pony.isHitched();
    }

    // --- Config

    /** A Pony Cart's top speed behind a pony of average speed, in blocks a tick. */
    public static double cartSpeed() {
        return (Config.SPEC.isLoaded() ? Config.PONY_CART_SPEED.get() : Config.PONY_CART_SPEED.getDefault()) / 20.0;
    }
}
