package io.github.reiko45.reikosfarming.dog;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The herding breeds: the Border Collie ({@link BorderCollieEntity}), best with sheep and other flocks, and the Corgi
 * ({@link CorgiEntity}), best with cattle. Both are Farm Dogs in everything else: they tame with a bone, stay, follow and
 * work where they're told, answer the Farm Bell, chase pests and sniff bugs off crops. Each lives wild in its own country.
 */
public final class HerdingDogs {
    public static final DeferredHolder<EntityType<?>, EntityType<BorderCollieEntity>> BORDER_COLLIE =
            ModRegistries.ENTITY_TYPES.register("border_collie", () -> EntityType.Builder.of(BorderCollieEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 0.85F)
                    .eyeHeight(0.7F)
                    .clientTrackingRange(10)
                    .build("border_collie"));
    /** Low and long: a Corgi stands little more than half as tall as a Farm Dog. */
    public static final DeferredHolder<EntityType<?>, EntityType<CorgiEntity>> CORGI =
            ModRegistries.ENTITY_TYPES.register("corgi", () -> EntityType.Builder.of(CorgiEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 0.6F)
                    .eyeHeight(0.5F)
                    .clientTrackingRange(10)
                    .build("corgi"));

    /** Black with a white blaze and collar. */
    public static final DeferredItem<DeferredSpawnEggItem> BORDER_COLLIE_SPAWN_EGG = ModRegistries.ITEMS.register("border_collie_spawn_egg",
            () -> new DeferredSpawnEggItem(BORDER_COLLIE, 0x1C1A19, 0xF4F1EA, new Item.Properties()));
    /** Red-gold with a white bib. */
    public static final DeferredItem<DeferredSpawnEggItem> CORGI_SPAWN_EGG = ModRegistries.ITEMS.register("corgi_spawn_egg",
            () -> new DeferredSpawnEggItem(CORGI, 0xC9772E, 0xF6F0E4, new Item.Properties()));
    public static final List<DeferredItem<DeferredSpawnEggItem>> SPAWN_EGGS = List.of(BORDER_COLLIE_SPAWN_EGG, CORGI_SPAWN_EGG);

    /** What a Border Collie herds best: sheep, goats, alpacas and the waterfowl. Each must also be in {@link FarmDogs#HERDS}. */
    public static final TagKey<EntityType<?>> BORDER_COLLIE_HERDS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("border_collie_herds"));
    /** What a Corgi herds best: cattle of every kind, and ponies. Each must also be in {@link FarmDogs#HERDS}. */
    public static final TagKey<EntityType<?>> CORGI_HERDS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("corgi_herds"));
    /** Biomes Border Collies live wild in: the windswept sheep hills. */
    public static final TagKey<Biome> BORDER_COLLIES_SPAWN_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_border_collies"));
    /** Biomes Corgis live wild in: the woods, flower forests most of all. */
    public static final TagKey<Biome> CORGIS_SPAWN_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_corgis"));

    private HerdingDogs() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(BORDER_COLLIE.get(), BorderCollieEntity.createAttributes().build());
            event.put(CORGI.get(), CorgiEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            event.register(BORDER_COLLIE.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(CORGI.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        });
    }
}
