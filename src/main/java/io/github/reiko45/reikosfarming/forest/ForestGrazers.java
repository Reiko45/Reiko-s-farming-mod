package io.github.reiko45.reikosfarming.forest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizerItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The shy grazers of the jungle and its edge.
 *
 * <ul>
 *   <li>{@link OkapiEntity Okapis} hear everything, and turn charcoal into Dark Earth.</li>
 *   <li>{@link BongoEntity Bongos} wallow, love salt, and dye wool.</li>
 *   <li>{@link DuikerEntity Duikers} dive into the undergrowth, and spread mushrooms.</li>
 * </ul>
 */
public final class ForestGrazers {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> OKAPI_CHUFF = sound("entity.okapi.chuff");
    public static final DeferredHolder<SoundEvent, SoundEvent> OKAPI_ALARM = sound("entity.okapi.alarm");
    public static final DeferredHolder<SoundEvent, SoundEvent> OKAPI_HURT = sound("entity.okapi.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> OKAPI_DEATH = sound("entity.okapi.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> BONGO_GRUNT = sound("entity.bongo.grunt");
    public static final DeferredHolder<SoundEvent, SoundEvent> BONGO_BLEAT = sound("entity.bongo.bleat");
    public static final DeferredHolder<SoundEvent, SoundEvent> BONGO_HURT = sound("entity.bongo.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> BONGO_DEATH = sound("entity.bongo.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUIKER_SNIFF = sound("entity.duiker.sniff");
    /** A shrill whistle through its nose, and it's gone. */
    public static final DeferredHolder<SoundEvent, SoundEvent> DUIKER_WHISTLE = sound("entity.duiker.whistle");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUIKER_HURT = sound("entity.duiker.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUIKER_DEATH = sound("entity.duiker.death");

    public static final DeferredHolder<EntityType<?>, EntityType<OkapiEntity>> OKAPI =
            ModRegistries.ENTITY_TYPES.register("okapi", () -> EntityType.Builder.of(OkapiEntity::new, MobCategory.CREATURE)
                    .sized(1.1F, 1.9F)
                    .eyeHeight(1.8F)
                    .clientTrackingRange(10)
                    .build("okapi"));
    public static final DeferredHolder<EntityType<?>, EntityType<BongoEntity>> BONGO =
            ModRegistries.ENTITY_TYPES.register("bongo", () -> EntityType.Builder.of(BongoEntity::new, MobCategory.CREATURE)
                    .sized(1.1F, 1.5F)
                    .eyeHeight(1.35F)
                    .clientTrackingRange(10)
                    .build("bongo"));
    public static final DeferredHolder<EntityType<?>, EntityType<DuikerEntity>> DUIKER =
            ModRegistries.ENTITY_TYPES.register("duiker", () -> EntityType.Builder.of(DuikerEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 0.75F)
                    .eyeHeight(0.65F)
                    .clientTrackingRange(10)
                    .build("duiker"));

    /** An okapi's chocolate and the white of its stripes. */
    public static final DeferredItem<DeferredSpawnEggItem> OKAPI_SPAWN_EGG = ModRegistries.ITEMS.register("okapi_spawn_egg",
            () -> new DeferredSpawnEggItem(OKAPI, 0x4A2A20, 0xEDE6DA, new Item.Properties()));
    /** A bongo's chestnut and its thin white stripes. */
    public static final DeferredItem<DeferredSpawnEggItem> BONGO_SPAWN_EGG = ModRegistries.ITEMS.register("bongo_spawn_egg",
            () -> new DeferredSpawnEggItem(BONGO, 0xA8461E, 0xF2DFC4, new Item.Properties()));
    /** A blue duiker's slate and the rust of a red-flanked one. */
    public static final DeferredItem<DeferredSpawnEggItem> DUIKER_SPAWN_EGG = ModRegistries.ITEMS.register("duiker_spawn_egg",
            () -> new DeferredSpawnEggItem(DUIKER, 0x6E6A72, 0xB5622E, new Item.Properties()));
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(OKAPI_SPAWN_EGG, BONGO_SPAWN_EGG, DUIKER_SPAWN_EGG);

    /** Black earth with charcoal in it, that people in the rainforest made long ago to farm on: a Quality fertilizer. */
    public static final DeferredItem<SoilFertilizerItem> DARK_EARTH = ModRegistries.ITEMS.register("dark_earth",
            () -> new SoilFertilizerItem(FertilizerType.QUALITY, new Item.Properties()));
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(DARK_EARTH);

    // --- Tags

    /** What each eats, breeds on, follows and is won over with. */
    public static final TagKey<Item> OKAPI_FOOD = ItemTags.create(ReikosFarming.id("okapi_food"));
    public static final TagKey<Item> BONGO_FOOD = ItemTags.create(ReikosFarming.id("bongo_food"));
    public static final TagKey<Item> DUIKER_FOOD = ItemTags.create(ReikosFarming.id("duiker_food"));
    /** What an okapi has for its stomach. */
    public static final TagKey<Item> OKAPI_CHARCOAL = ItemTags.create(ReikosFarming.id("okapi_charcoal"));
    /** Undergrowth a duiker can hide in, and mushrooms it nibbles and spreads. */
    public static final TagKey<Block> DUIKER_COVER = BlockTags.create(ReikosFarming.id("duiker_cover"));
    public static final TagKey<Block> DUIKER_MUSHROOMS = BlockTags.create(ReikosFarming.id("duiker_mushrooms"));
    /** Biomes they live wild in. */
    public static final TagKey<Biome> OKAPIS_SPAWN_IN = biomes("spawns_okapis");
    public static final TagKey<Biome> BONGOS_SPAWN_IN = biomes("spawns_bongos");
    public static final TagKey<Biome> DUIKERS_SPAWN_IN = biomes("spawns_duikers");

    private ForestGrazers() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static TagKey<Biome> biomes(String name) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id(name));
    }

    // --- Config

    public static int okapiHearing() {
        return Config.SPEC.isLoaded() ? Config.OKAPI_HEARING.get() : Config.OKAPI_HEARING.getDefault();
    }

    public static double okapiBrowseDropChance() {
        return Config.SPEC.isLoaded() ? Config.OKAPI_BROWSE_DROP_CHANCE.get() : Config.OKAPI_BROWSE_DROP_CHANCE.getDefault();
    }

    public static int okapiEarthTime() {
        return Config.SPEC.isLoaded() ? Config.OKAPI_EARTH_TIME.get() : Config.OKAPI_EARTH_TIME.getDefault();
    }

    public static int bongoDyeUses() {
        return Config.SPEC.isLoaded() ? Config.BONGO_DYE_USES.get() : Config.BONGO_DYE_USES.getDefault();
    }

    public static boolean duikersHide() {
        return Config.SPEC.isLoaded() ? Config.DUIKERS_HIDE.get() : Config.DUIKERS_HIDE.getDefault();
    }

    public static double duikerMushroomChance() {
        return Config.SPEC.isLoaded() ? Config.DUIKER_MUSHROOM_CHANCE.get() : Config.DUIKER_MUSHROOM_CHANCE.getDefault();
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(OKAPI.get(), OkapiEntity.createAttributes().build());
            event.put(BONGO.get(), BongoEntity.createAttributes().build());
            event.put(DUIKER.get(), DuikerEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            for (EntityType<? extends Animal> type : List.of(OKAPI.get(), BONGO.get(), DUIKER.get())) {
                event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
        });
    }
}
