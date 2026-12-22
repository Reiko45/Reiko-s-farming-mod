package io.github.reiko45.reikosfarming.savanna;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.PoiTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The herds of the savanna: elephants, giraffes, zebras and rhinos.
 *
 * <ul>
 *   <li>Each morning and evening they come down to the watering holes to drink ({@link WateringHoles}): shallow, muddy pools that
 *       lie about the savanna ({@link WateringHoleFeature}), or any pond or river near them, dug by hand or not. Several herds
 *       share one, and stay in the country round it.</li>
 *   <li>{@link ElephantEntity Elephants} carry water off in their trunks, and raid gardens beehives don't guard.
 *       {@link GiraffeEntity Giraffes} browse the treetops and warn everyone of big cats. {@link ZebraEntity Zebras} bolt together
 *       and dazzle whatever's after them. {@link RhinoEntity Rhinos} wallow, and charge.</li>
 *   <li>All can be won over by hand with food ({@code safariTrustChance}), and bred then.</li>
 * </ul>
 */
public final class Savanna {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A deep rumble, as much felt as heard. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ELEPHANT_RUMBLE = sound("entity.elephant.rumble");
    public static final DeferredHolder<SoundEvent, SoundEvent> ELEPHANT_TRUMPET = sound("entity.elephant.trumpet");
    /** A trunkful of water going over something. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ELEPHANT_SPRAY = sound("entity.elephant.spray");
    public static final DeferredHolder<SoundEvent, SoundEvent> ELEPHANT_HURT = sound("entity.elephant.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> ELEPHANT_DEATH = sound("entity.elephant.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> GIRAFFE_HUM = sound("entity.giraffe.hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> GIRAFFE_SNORT = sound("entity.giraffe.snort");
    public static final DeferredHolder<SoundEvent, SoundEvent> GIRAFFE_HURT = sound("entity.giraffe.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> GIRAFFE_DEATH = sound("entity.giraffe.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZEBRA_AMBIENT = sound("entity.zebra.ambient");
    /** The yelping bark a herd of zebras bolts at. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ZEBRA_ALARM = sound("entity.zebra.alarm");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZEBRA_HURT = sound("entity.zebra.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> ZEBRA_DEATH = sound("entity.zebra.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> RHINO_AMBIENT = sound("entity.rhino.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> RHINO_SNORT = sound("entity.rhino.snort");
    public static final DeferredHolder<SoundEvent, SoundEvent> RHINO_HURT = sound("entity.rhino.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> RHINO_DEATH = sound("entity.rhino.death");
    /** The hissing scold of the little bird on a rhino's back. */
    public static final DeferredHolder<SoundEvent, SoundEvent> OXPECKER_CALL = sound("entity.oxpecker.call");

    // --- The animals

    /** Just under two blocks across, so two are enough for it to pass between. */
    public static final DeferredHolder<EntityType<?>, EntityType<ElephantEntity>> ELEPHANT =
            ModRegistries.ENTITY_TYPES.register("elephant", () -> EntityType.Builder.of(ElephantEntity::new, MobCategory.CREATURE)
                    .sized(1.95F, 3.2F)
                    .eyeHeight(2.7F)
                    .clientTrackingRange(12)
                    .build("elephant"));
    public static final DeferredHolder<EntityType<?>, EntityType<GiraffeEntity>> GIRAFFE =
            ModRegistries.ENTITY_TYPES.register("giraffe", () -> EntityType.Builder.of(GiraffeEntity::new, MobCategory.CREATURE)
                    .sized(1.3F, 4.8F)
                    .eyeHeight(4.6F)
                    .clientTrackingRange(12)
                    .build("giraffe"));
    public static final DeferredHolder<EntityType<?>, EntityType<ZebraEntity>> ZEBRA =
            ModRegistries.ENTITY_TYPES.register("zebra", () -> EntityType.Builder.of(ZebraEntity::new, MobCategory.CREATURE)
                    .sized(1.1F, 1.6F)
                    .eyeHeight(1.5F)
                    .clientTrackingRange(10)
                    .build("zebra"));
    public static final DeferredHolder<EntityType<?>, EntityType<RhinoEntity>> RHINO =
            ModRegistries.ENTITY_TYPES.register("rhino", () -> EntityType.Builder.of(RhinoEntity::new, MobCategory.CREATURE)
                    .sized(1.7F, 1.95F)
                    .eyeHeight(1.4F)
                    .clientTrackingRange(10)
                    .build("rhino"));

    public static final DeferredItem<DeferredSpawnEggItem> ELEPHANT_SPAWN_EGG = ModRegistries.ITEMS.register("elephant_spawn_egg",
            () -> new DeferredSpawnEggItem(ELEPHANT, 0x7D7A78, 0xF1E8D2, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> GIRAFFE_SPAWN_EGG = ModRegistries.ITEMS.register("giraffe_spawn_egg",
            () -> new DeferredSpawnEggItem(GIRAFFE, 0xE8D3A2, 0x9A5526, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> ZEBRA_SPAWN_EGG = ModRegistries.ITEMS.register("zebra_spawn_egg",
            () -> new DeferredSpawnEggItem(ZEBRA, 0xF2EFE8, 0x1C1A1B, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> RHINO_SPAWN_EGG = ModRegistries.ITEMS.register("rhino_spawn_egg",
            () -> new DeferredSpawnEggItem(RHINO, 0x8E8A84, 0x5C4A3A, new Item.Properties()));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS =
            List.of(ELEPHANT_SPAWN_EGG, GIRAFFE_SPAWN_EGG, ZEBRA_SPAWN_EGG, RHINO_SPAWN_EGG);

    // --- The watering holes

    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, ReikosFarming.MOD_ID);
    public static final DeferredHolder<Feature<?>, WateringHoleFeature> WATERING_HOLE =
            FEATURES.register("watering_hole", () -> new WateringHoleFeature(NoneFeatureConfiguration.CODEC));

    // --- Tags

    /** What each eats, breeds on, follows and is won over with. */
    public static final TagKey<Item> ELEPHANT_FOOD = ItemTags.create(ReikosFarming.id("elephant_food"));
    public static final TagKey<Item> GIRAFFE_FOOD = ItemTags.create(ReikosFarming.id("giraffe_food"));
    public static final TagKey<Item> ZEBRA_FOOD = ItemTags.create(ReikosFarming.id("zebra_food"));
    public static final TagKey<Item> RHINO_FOOD = ItemTags.create(ReikosFarming.id("rhino_food"));
    /** What wild elephants raid gardens for: melons, pumpkins, sugar cane, and crops, once they're ripe. */
    public static final TagKey<Block> ELEPHANT_TREATS = BlockTags.create(ReikosFarming.id("elephant_treats"));
    /** What a rhino wallows in: mud. */
    public static final TagKey<Block> WALLOWS = BlockTags.create(ReikosFarming.id("rhino_wallows"));
    /** Biomes each lives wild in, and those with watering holes. */
    public static final TagKey<Biome> ELEPHANTS_SPAWN_IN = biomes("spawns_elephants");
    public static final TagKey<Biome> GIRAFFES_SPAWN_IN = biomes("spawns_giraffes");
    public static final TagKey<Biome> ZEBRAS_SPAWN_IN = biomes("spawns_zebras");
    public static final TagKey<Biome> RHINOS_SPAWN_IN = biomes("spawns_rhinos");
    public static final TagKey<Biome> HAS_WATERING_HOLES = biomes("has_watering_holes");

    /** How near a beehive elephants won't come. */
    public static final int BEE_SCARE = 8;

    private Savanna() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static TagKey<Biome> biomes(String name) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id(name));
    }

    // --- Config

    /** How far from it a thirsty animal looks for water, 0 for never. */
    public static int wateringHoleRadius() {
        return Config.SPEC.isLoaded() ? Config.WATERING_HOLE_RADIUS.get() : Config.WATERING_HOLE_RADIUS.getDefault();
    }

    public static double trustChance() {
        return Config.SPEC.isLoaded() ? Config.SAFARI_TRUST_CHANCE.get() : Config.SAFARI_TRUST_CHANCE.getDefault();
    }

    public static double birthChance() {
        return Config.SPEC.isLoaded() ? Config.WILD_HERD_BIRTH_CHANCE.get() : Config.WILD_HERD_BIRTH_CHANCE.getDefault();
    }

    public static boolean elephantRaids() {
        return Config.SPEC.isLoaded() ? Config.ELEPHANT_RAIDS.get() : Config.ELEPHANT_RAIDS.getDefault();
    }

    public static int elephantRaidRadius() {
        return Config.SPEC.isLoaded() ? Config.ELEPHANT_RAID_RADIUS.get() : Config.ELEPHANT_RAID_RADIUS.getDefault();
    }

    public static boolean bigOnesCharge() {
        return Config.SPEC.isLoaded() ? Config.ELEPHANTS_AND_RHINOS_CHARGE.get() : Config.ELEPHANTS_AND_RHINOS_CHARGE.getDefault();
    }

    // --- Elephants in the garden

    /**
     * Whether there's something at {@code pos} an elephant would raid a garden for. A crop has to be ripe, and the foot of a sugar
     * cane is left to grow again.
     */
    public static boolean isTreat(BlockGetter level, BlockPos pos, BlockState state) {
        if (!state.is(ELEPHANT_TREATS)) {
            return false;
        }
        if (state.getBlock() instanceof CropBlock crop) {
            return crop.isMaxAge(state);
        }
        return !(state.getBlock() instanceof SugarCaneBlock) || level.getBlockState(pos.below()).is(state.getBlock());
    }

    /** Whether there's a beehive, a bee nest or an Apiary within {@value #BEE_SCARE} blocks of {@code pos}: no place for an elephant. */
    public static boolean beesNear(ServerLevel level, BlockPos pos) {
        return level.getPoiManager().findClosest(type -> type.is(PoiTypeTags.BEE_HOME), pos, BEE_SCARE, PoiManager.Occupancy.ANY).isPresent();
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        FEATURES.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(ELEPHANT.get(), ElephantEntity.createAttributes().build());
            event.put(GIRAFFE.get(), GiraffeEntity.createAttributes().build());
            event.put(ZEBRA.get(), ZebraEntity.createAttributes().build());
            event.put(RHINO.get(), RhinoEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            for (EntityType<? extends Animal> type : List.of(ELEPHANT.get(), GIRAFFE.get(), ZEBRA.get(), RHINO.get())) {
                event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
        });
    }
}
