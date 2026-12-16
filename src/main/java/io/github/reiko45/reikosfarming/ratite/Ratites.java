package io.github.reiko45.reikosfarming.ratite;

import io.github.reiko45.reikosfarming.Config;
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
 * Ostriches and emus: big flightless birds for giant eggs, feathers and lean red meat.
 *
 * <ul>
 *   <li>Ostriches ({@link OstrichEntity}) live wild on the savanna, emus ({@link EmuEntity}) in the windswept savanna and the
 *       badlands' scrub. Both breed on wheat, beetroot, melon and sweet berries.</li>
 *   <li>A hen lays a giant egg every day or two ({@code giantEggTime}; an emu a little more often): the cream Ostrich Egg or
 *       the dark green Emu Egg. A giant egg does anywhere an egg does, makes a Giant Omelette that feeds a family, and hatches
 *       into a chick in an Incubator.</li>
 *   <li>Ostriches drop an Ostrich Plume now and then, emus a feather. A plume makes a Feather Duster, which brushes the bugs off
 *       a patch of crops, or splits into feathers.</li>
 *   <li>Their meat is lean and red: Raw Ostrich and Raw Emu, seared into steaks.</li>
 *   <li>An ostrich kicks back at whatever hurts it; an emu runs. Spooked or unhappy, either leaps an ordinary fence, so they
 *       need a Game Fence (see {@link io.github.reiko45.reikosfarming.gamefence.GameFences}).</li>
 * </ul>
 *
 * <p>HarvestCraft 2 has neither bird, so ours join its tags: the eggs go in {@code c:egg} and the meat in {@code c:rawmeats}.
 */
public final class Ratites {
    /** The booms, drumming, hisses and cries, drawn up for this mod. */
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> OSTRICH_AMBIENT = sound("entity.ostrich.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> OSTRICH_HISS = sound("entity.ostrich.hiss");
    public static final DeferredHolder<SoundEvent, SoundEvent> OSTRICH_HURT = sound("entity.ostrich.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> OSTRICH_DEATH = sound("entity.ostrich.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> EMU_AMBIENT = sound("entity.emu.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> EMU_HURT = sound("entity.emu.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> EMU_DEATH = sound("entity.emu.death");

    public static final DeferredHolder<EntityType<?>, EntityType<OstrichEntity>> OSTRICH =
            ModRegistries.ENTITY_TYPES.register("ostrich", () -> EntityType.Builder.of(OstrichEntity::new, MobCategory.CREATURE)
                    .sized(0.9F, 2.5F)
                    .eyeHeight(2.3F)
                    .clientTrackingRange(10)
                    .build("ostrich"));
    public static final DeferredHolder<EntityType<?>, EntityType<EmuEntity>> EMU =
            ModRegistries.ENTITY_TYPES.register("emu", () -> EntityType.Builder.of(EmuEntity::new, MobCategory.CREATURE)
                    .sized(0.8F, 2.0F)
                    .eyeHeight(1.85F)
                    .clientTrackingRange(10)
                    .build("emu"));

    /** A cock ostrich's black body and white plumes. */
    public static final DeferredItem<DeferredSpawnEggItem> OSTRICH_SPAWN_EGG = ModRegistries.ITEMS.register("ostrich_spawn_egg",
            () -> new DeferredSpawnEggItem(OSTRICH, 0x2A2624, 0xF2EEE6, new Item.Properties()));
    /** An emu's shaggy grey-brown and the blue of its neck. */
    public static final DeferredItem<DeferredSpawnEggItem> EMU_SPAWN_EGG = ModRegistries.ITEMS.register("emu_spawn_egg",
            () -> new DeferredSpawnEggItem(EMU, 0x6E6256, 0x6F8FB0, new Item.Properties()));

    public static final DeferredItem<Item> OSTRICH_EGG = ModRegistries.ITEMS.register("ostrich_egg",
            () -> new GiantEggItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> EMU_EGG = ModRegistries.ITEMS.register("emu_egg",
            () -> new GiantEggItem(new Item.Properties().stacksTo(16)));
    /** A long white wing plume. */
    public static final DeferredItem<Item> OSTRICH_PLUME = ModRegistries.ITEMS.registerSimpleItem("ostrich_plume", new Item.Properties());
    /** A bundle of plumes on a stick: brushes the bugs off crops. */
    public static final DeferredItem<FeatherDusterItem> FEATHER_DUSTER = ModRegistries.ITEMS.register("feather_duster",
            () -> new FeatherDusterItem(new Item.Properties().durability(128)));
    public static final DeferredItem<Item> RAW_OSTRICH = ModRegistries.ITEMS.registerSimpleItem("raw_ostrich",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build()));
    public static final DeferredItem<Item> OSTRICH_STEAK = ModRegistries.ITEMS.registerSimpleItem("ostrich_steak",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.9F).build()));
    public static final DeferredItem<Item> RAW_EMU = ModRegistries.ITEMS.registerSimpleItem("raw_emu",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build()));
    public static final DeferredItem<Item> EMU_STEAK = ModRegistries.ITEMS.registerSimpleItem("emu_steak",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(7).saturationModifier(0.9F).build()));
    /** One giant egg beaten with milk and cooked flat: a meal for a whole family, in a bowl. */
    public static final DeferredItem<Item> GIANT_OMELETTE = ModRegistries.ITEMS.registerSimpleItem("giant_omelette",
            new Item.Properties().stacksTo(16)
                    .food(new FoodProperties.Builder().nutrition(14).saturationModifier(0.9F).usingConvertsTo(net.minecraft.world.item.Items.BOWL).build()));

    /** The spawn eggs, after the water buffalo's. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(OSTRICH_SPAWN_EGG, EMU_SPAWN_EGG);
    /** The eggs, plume and meat, after the goose's goods. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(OSTRICH_EGG, EMU_EGG, GIANT_OMELETTE, OSTRICH_PLUME,
            RAW_OSTRICH, OSTRICH_STEAK, RAW_EMU, EMU_STEAK);

    /** What ostriches and emus eat, breed on and follow: wheat, beetroot, melon and sweet berries. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("ratite_food"));
    /** The giant eggs: an ostrich's and an emu's. */
    public static final TagKey<Item> GIANT_EGGS = ItemTags.create(ReikosFarming.id("giant_eggs"));
    /** Biomes ostriches live wild in. */
    public static final TagKey<Biome> OSTRICH_SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_ostriches"));
    /** Biomes emus live wild in. */
    public static final TagKey<Biome> EMU_SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_emus"));

    private Ratites() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(OSTRICH.get(), OstrichEntity.createAttributes().build());
            event.put(EMU.get(), EmuEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            event.register(OSTRICH.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(EMU.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        });
    }

    /** The wait before an ostrich hen's next giant egg: {@code giantEggTime} to twice that. */
    public static int giantEggTime() {
        return Config.SPEC.isLoaded() ? Config.GIANT_EGG_TIME.get() : Config.GIANT_EGG_TIME.getDefault();
    }
}
