package io.github.reiko45.reikosfarming.ratite;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import javax.annotation.Nullable;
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
 * Rheas: the big flightless birds of the South American grasslands, to go with the ostriches and emus ({@link Ratites}).
 *
 * <ul>
 *   <li>Greater rheas ({@link RheaEntity}), grey-brown or now and then white, live wild on the plains; the smaller, spotted
 *       Darwin's rhea on the cold windswept hills. They breed on what the other big birds do: wheat, beetroot, melon and sweet
 *       berries.</li>
 *   <li>It's the cock who sits on the eggs. A hen lays her golden Rhea Egg every day or so, and gives it to a cock near her to
 *       brood if there is one with room ({@code rheaClutchSize}); he sits down on them, and the whole clutch hatches together
 *       after {@code rheaBroodTime}, the chicks following him about. A brooding cock hisses and pecks at anyone who comes too close
 *       ({@code rheaGuardsNest}); right-click him with an empty hand to take an egg from under him, if you don't mind a peck.</li>
 *   <li>With no cock to take it, a hen lays in a Nesting Box or on the ground, like an ostrich, and the egg hatches in an
 *       Incubator. A Rhea Egg does anything a giant egg does, Giant Omelettes included.</li>
 *   <li>Rheas shed soft grey Rhea Feathers, which make a Feather Duster as an ostrich's plumes do, or pull apart into
 *       feathers.</li>
 *   <li>Raw Rhea cooks into a Rhea Steak.</li>
 *   <li>Startled, a rhea runs in sharp zigzags, and like the other big birds it bounds over an ordinary fence when it's spooked
 *       or unhappy.</li>
 * </ul>
 *
 * <p>HarvestCraft 2 has no rhea, so ours join its tags: the egg goes in {@code c:egg} and the meat in {@code c:rawmeats}.
 */
public final class Rheas {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A cock's deep, booming two-note call. */
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT = sound("entity.rhea.ambient");
    /** The hiss of a cock guarding his eggs. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HISS = sound("entity.rhea.hiss");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.rhea.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.rhea.death");

    public static final DeferredHolder<EntityType<?>, EntityType<RheaEntity>> RHEA =
            ModRegistries.ENTITY_TYPES.register("rhea", () -> EntityType.Builder.of(RheaEntity::new, MobCategory.CREATURE)
                    .sized(0.8F, 1.7F)
                    .eyeHeight(1.55F)
                    .clientTrackingRange(10)
                    .build("rhea"));

    /** A greater rhea's grey-brown back and the pale grey of its neck. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("rhea_spawn_egg",
            () -> new DeferredSpawnEggItem(RHEA, 0x8A8276, 0xC9C3B8, new Item.Properties()));

    /** A golden-yellow egg that fades to cream as it sits. */
    public static final DeferredItem<Item> RHEA_EGG = ModRegistries.ITEMS.register("rhea_egg",
            () -> new GiantEggItem(new Item.Properties().stacksTo(16)));
    /** A long, soft grey feather. */
    public static final DeferredItem<Item> RHEA_FEATHER = ModRegistries.ITEMS.registerSimpleItem("rhea_feather", new Item.Properties());
    public static final DeferredItem<Item> RAW_RHEA = ModRegistries.ITEMS.registerSimpleItem("raw_rhea",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build()));
    public static final DeferredItem<Item> RHEA_STEAK = ModRegistries.ITEMS.registerSimpleItem("rhea_steak",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(7).saturationModifier(0.9F).build()));

    /** The spawn egg, after the emu's. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    /** The egg, feather and meat, after the emu's. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(RHEA_EGG, RHEA_FEATHER, RAW_RHEA, RHEA_STEAK);

    /** Biomes rheas live wild in: the plains for greater rheas, the windswept hills for Darwin's. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_rheas"));
    /** The plumes a Feather Duster is tied from: an ostrich's plumes and a rhea's feathers. */
    public static final TagKey<Item> DUSTER_PLUMES = ItemTags.create(ReikosFarming.id("duster_plumes"));

    private Rheas() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(RHEA.get(), RheaEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(RHEA.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
    }

    /** The brooding cock near {@code hen} who'll take her egg to sit on, or null if there's none with room. */
    @Nullable
    public static RheaEntity cockFor(RheaEntity hen) {
        RheaEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        double reach = RheaEntity.COCK_REACH;
        for (RheaEntity cock : hen.level().getEntitiesOfClass(RheaEntity.class, hen.getBoundingBox().inflate(reach),
                cock -> cock != hen && cock.canTakeAnEgg())) {
            double distance = cock.distanceToSqr(hen);
            if (distance > reach * reach) {
                continue;
            }
            // A cock already on a clutch is the one she looks for: she adds to his nest rather than start another.
            if (best == null || cock.isBrooding() && !best.isBrooding()
                    || cock.isBrooding() == best.isBrooding() && distance < bestDistance) {
                bestDistance = distance;
                best = cock;
            }
        }
        return best;
    }

    // --- Config

    public static int clutchSize() {
        return Config.SPEC.isLoaded() ? Config.RHEA_CLUTCH_SIZE.get() : Config.RHEA_CLUTCH_SIZE.getDefault();
    }

    public static int broodTime() {
        return Config.SPEC.isLoaded() ? Config.RHEA_BROOD_TIME.get() : Config.RHEA_BROOD_TIME.getDefault();
    }

    public static boolean guardsNest() {
        return Config.SPEC.isLoaded() ? Config.RHEA_GUARDS_NEST.get() : Config.RHEA_GUARDS_NEST.getDefault();
    }
}
