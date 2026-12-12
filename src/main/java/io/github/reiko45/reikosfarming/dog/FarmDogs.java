package io.github.reiko45.reikosfarming.dog;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.ItemTags;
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
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The Farm Dog (see {@link FarmDogEntity}): a sheepdog that lives wild in plains and meadows. Tamed with a bone and told to
 * work, it looks after the farm round where it was told: it herds stray farm animals into pens with a Feeding Trough,
 * shoos bugs off the crops, and chases rabbits and foxes out of the field.
 */
public final class FarmDogs {
    public static final DeferredHolder<EntityType<?>, EntityType<FarmDogEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("farm_dog", () -> EntityType.Builder.of(FarmDogEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 0.85F)
                    .eyeHeight(0.68F)
                    .clientTrackingRange(10)
                    .build("farm_dog"));

    /** Black and white, like the commonest coat. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("farm_dog_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x24211F, 0xEDE6D6, new Item.Properties()));

    /** Farm animals a working Farm Dog herds into pens. They must walk with goals (goats, which think with a brain, can't be driven). */
    public static final TagKey<EntityType<?>> HERDS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("farm_dog_herds"));
    /** Animals that raid the crops, which a working Farm Dog chases out of its field. Any kept in a pen are left alone. */
    public static final TagKey<EntityType<?>> CHASES = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("farm_dog_chases"));
    /** What Farm Dogs eat: it heals them, grows puppies up and breeds them. Meat, smoked meat included. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("farm_dog_food"));
    /** Biomes Farm Dogs live wild in. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_farm_dogs"));

    private FarmDogs() {
    }

    /** How far a working dog's field reaches from where it was told to work, to each side. */
    public static int fieldRadius() {
        return Config.SPEC.isLoaded() ? Config.FARM_DOG_RADIUS.get() : Config.FARM_DOG_RADIUS.getDefault();
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityAttributeCreationEvent event) ->
                event.put(ENTITY.get(), FarmDogEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        // Farm animals learn to be driven by a dog, and rabbits and foxes to keep away from a working one.
        NeoForge.EVENT_BUS.addListener(Herding::onEntityJoinLevel);
    }
}
