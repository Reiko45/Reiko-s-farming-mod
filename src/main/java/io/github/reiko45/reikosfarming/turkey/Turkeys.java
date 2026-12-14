package io.github.reiko45.reikosfarming.turkey;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Turkeys: a big farm bird for eggs, feathers and a roast.
 *
 * <p>Turkeys (see {@link TurkeyEntity}) live wild in woods and meadows and breed on seeds and corn. They lay a big
 * speckled Turkey Egg now and then (in a Nesting Box, if there's one near, like hens), drop a feather every so often as
 * they go about, and puff up and fan their tails to gobble. Turkey Eggs cook and bake like eggs and hatch into poults in
 * an Incubator; Raw Turkey roasts into Roast Turkey, the heart of a Turkey Dinner.
 *
 * <p>HarvestCraft 2 has no turkey of its own, so ours joins its tags instead: Turkey Eggs go in {@code c:egg} (the tag its
 * egg recipes ask for) and Raw Turkey in {@code c:rawmeats} (its "any raw meat").
 */
public final class Turkeys {
    /** The gobble, the hurt squawk and the dying one, drawn up for this mod. */
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> TURKEY_AMBIENT = sound("entity.turkey.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> TURKEY_GOBBLE = sound("entity.turkey.gobble");
    public static final DeferredHolder<SoundEvent, SoundEvent> TURKEY_HURT = sound("entity.turkey.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> TURKEY_DEATH = sound("entity.turkey.death");

    public static final DeferredHolder<EntityType<?>, EntityType<TurkeyEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("turkey", () -> EntityType.Builder.of(TurkeyEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 0.95F)
                    .eyeHeight(0.85F)
                    .clientTrackingRange(10)
                    .build("turkey"));

    /** A bronze turkey's brown body and red wattle. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("turkey_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x5A4030, 0xC8302A, new Item.Properties()));

    public static final DeferredItem<Item> TURKEY_EGG = ModRegistries.ITEMS.register("turkey_egg",
            () -> new TurkeyEggItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> RAW_TURKEY = ModRegistries.ITEMS.registerSimpleItem("raw_turkey",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build()));
    public static final DeferredItem<Item> ROAST_TURKEY = ModRegistries.ITEMS.registerSimpleItem("roast_turkey",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.8F).build()));
    /** Roast turkey with a baked potato, carrots and bread: a feast on a plate. */
    public static final DeferredItem<Item> TURKEY_DINNER = ModRegistries.ITEMS.registerSimpleItem("turkey_dinner",
            new Item.Properties().stacksTo(16).food(new FoodProperties.Builder().nutrition(14).saturationModifier(0.9F).build()));

    /** What turkeys eat, breed on and follow: seeds and corn. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("turkey_food"));
    /** Biomes turkeys live wild in. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_turkeys"));

    /** The spawn egg goes with the other animals' in the creative tab; the egg and the meat go with the food. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(TURKEY_EGG, RAW_TURKEY, ROAST_TURKEY, TURKEY_DINNER);

    private Turkeys() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) ->
                event.put(ENTITY.get(), TurkeyEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
    }
}
