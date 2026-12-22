package io.github.reiko45.reikosfarming.plains;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import io.github.reiko45.reikosfarming.den.Dens;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizerItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * More of the savanna's animals, on the plains and in the rivers: hippos, crocodiles, warthogs, wildebeest, gazelles, hyenas and
 * cheetahs. They share the watering holes and the ways of those in {@link io.github.reiko45.reikosfarming.savanna.Savanna} and
 * {@link io.github.reiko45.reikosfarming.bigcat.BigCats}.
 *
 * <ul>
 *   <li>{@link HippoEntity Hippos} spend the day in the water, and tip boats that come too close. {@link CrocodileEntity Crocodiles}
 *       bask on the bank, and lie in wait for whatever comes down to drink.</li>
 *   <li>{@link WildebeestEntity Wildebeest} stampede, and move on to new watering holes together. {@link GazelleEntity Gazelles} stot
 *       at hunters, and jump clear of them. {@link WarthogEntity Warthogs} dig burrows and bolt down them.</li>
 *   <li>{@link HyenaEntity Hyenas} hunt in clans at night, steal the big cats' kills and crack bones. {@link CheetahEntity Cheetahs}
 *       hunt by day, faster than anything, from the top of a {@link TermiteMoundBlock Termite Mound}, whose soil is good for crops.</li>
 * </ul>
 */
public final class Plains {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A string of deep, wheezing honks that carries for miles. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HIPPO_GRUNT = sound("entity.hippo.grunt");
    public static final DeferredHolder<SoundEvent, SoundEvent> HIPPO_ROAR = sound("entity.hippo.roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> HIPPO_HURT = sound("entity.hippo.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> HIPPO_DEATH = sound("entity.hippo.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> CROCODILE_HISS = sound("entity.crocodile.hiss");
    public static final DeferredHolder<SoundEvent, SoundEvent> CROCODILE_GROWL = sound("entity.crocodile.growl");
    /** What hatchlings call their mother with. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CROCODILE_CHIRP = sound("entity.crocodile.chirp");
    public static final DeferredHolder<SoundEvent, SoundEvent> CROCODILE_HURT = sound("entity.crocodile.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CROCODILE_DEATH = sound("entity.crocodile.death");
    /** The scolding of the little bird that picks a crocodile's teeth. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PLOVER_CALL = sound("entity.plover.call");
    public static final DeferredHolder<SoundEvent, SoundEvent> WARTHOG_GRUNT = sound("entity.warthog.grunt");
    public static final DeferredHolder<SoundEvent, SoundEvent> WARTHOG_SQUEAL = sound("entity.warthog.squeal");
    public static final DeferredHolder<SoundEvent, SoundEvent> WARTHOG_DEATH = sound("entity.warthog.death");
    /** The nasal "gnu" they get their other name from. */
    public static final DeferredHolder<SoundEvent, SoundEvent> WILDEBEEST_GNU = sound("entity.wildebeest.gnu");
    public static final DeferredHolder<SoundEvent, SoundEvent> WILDEBEEST_SNORT = sound("entity.wildebeest.snort");
    /** Hundreds of hooves on dry ground. */
    public static final DeferredHolder<SoundEvent, SoundEvent> WILDEBEEST_STAMPEDE = sound("entity.wildebeest.stampede");
    public static final DeferredHolder<SoundEvent, SoundEvent> WILDEBEEST_HURT = sound("entity.wildebeest.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> WILDEBEEST_DEATH = sound("entity.wildebeest.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> GAZELLE_BLEAT = sound("entity.gazelle.bleat");
    public static final DeferredHolder<SoundEvent, SoundEvent> GAZELLE_SNORT = sound("entity.gazelle.snort");
    public static final DeferredHolder<SoundEvent, SoundEvent> GAZELLE_HURT = sound("entity.gazelle.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> GAZELLE_DEATH = sound("entity.gazelle.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> HYENA_AMBIENT = sound("entity.hyena.ambient");
    /** Low, and up, and up again: "whoo-oop". */
    public static final DeferredHolder<SoundEvent, SoundEvent> HYENA_WHOOP = sound("entity.hyena.whoop");
    public static final DeferredHolder<SoundEvent, SoundEvent> HYENA_LAUGH = sound("entity.hyena.laugh");
    public static final DeferredHolder<SoundEvent, SoundEvent> HYENA_HURT = sound("entity.hyena.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> HYENA_DEATH = sound("entity.hyena.death");
    /** More like a bird than a cat. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CHEETAH_CHIRP = sound("entity.cheetah.chirp");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHEETAH_PURR = sound("entity.cheetah.purr");

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<HippoEntity>> HIPPO =
            ModRegistries.ENTITY_TYPES.register("hippo", () -> EntityType.Builder.of(HippoEntity::new, MobCategory.CREATURE)
                    .sized(1.6F, 1.75F)
                    .eyeHeight(1.68F)
                    .clientTrackingRange(10)
                    .build("hippo"));
    public static final DeferredHolder<EntityType<?>, EntityType<CrocodileEntity>> CROCODILE =
            ModRegistries.ENTITY_TYPES.register("crocodile", () -> EntityType.Builder.of(CrocodileEntity::new, MobCategory.CREATURE)
                    .sized(1.35F, 0.7F)
                    .eyeHeight(0.66F)
                    .clientTrackingRange(10)
                    .build("crocodile"));
    public static final DeferredHolder<EntityType<?>, EntityType<WarthogEntity>> WARTHOG =
            ModRegistries.ENTITY_TYPES.register("warthog", () -> EntityType.Builder.of(WarthogEntity::new, MobCategory.CREATURE)
                    .sized(0.85F, 0.95F)
                    .eyeHeight(0.75F)
                    .clientTrackingRange(10)
                    .build("warthog"));
    public static final DeferredHolder<EntityType<?>, EntityType<WildebeestEntity>> WILDEBEEST =
            ModRegistries.ENTITY_TYPES.register("wildebeest", () -> EntityType.Builder.of(WildebeestEntity::new, MobCategory.CREATURE)
                    .sized(1.1F, 1.6F)
                    .eyeHeight(1.4F)
                    .clientTrackingRange(10)
                    .build("wildebeest"));
    public static final DeferredHolder<EntityType<?>, EntityType<GazelleEntity>> GAZELLE =
            ModRegistries.ENTITY_TYPES.register("gazelle", () -> EntityType.Builder.of(GazelleEntity::new, MobCategory.CREATURE)
                    .sized(0.7F, 1.1F)
                    .eyeHeight(1.0F)
                    .clientTrackingRange(10)
                    .build("gazelle"));
    public static final DeferredHolder<EntityType<?>, EntityType<HyenaEntity>> HYENA =
            ModRegistries.ENTITY_TYPES.register("hyena", () -> EntityType.Builder.of(HyenaEntity::new, MobCategory.CREATURE)
                    .sized(0.9F, 1.1F)
                    .eyeHeight(0.95F)
                    .clientTrackingRange(10)
                    .build("hyena"));
    public static final DeferredHolder<EntityType<?>, EntityType<CheetahEntity>> CHEETAH =
            ModRegistries.ENTITY_TYPES.register("cheetah", () -> EntityType.Builder.of(CheetahEntity::new, MobCategory.CREATURE)
                    .sized(0.85F, 1.1F)
                    .eyeHeight(0.95F)
                    .clientTrackingRange(10)
                    .build("cheetah"));

    public static final DeferredItem<DeferredSpawnEggItem> HIPPO_SPAWN_EGG = ModRegistries.ITEMS.register("hippo_spawn_egg",
            () -> new DeferredSpawnEggItem(HIPPO, 0x7A6A6E, 0xD49A94, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> CROCODILE_SPAWN_EGG = ModRegistries.ITEMS.register("crocodile_spawn_egg",
            () -> new DeferredSpawnEggItem(CROCODILE, 0x6E6B3E, 0x34331F, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> WARTHOG_SPAWN_EGG = ModRegistries.ITEMS.register("warthog_spawn_egg",
            () -> new DeferredSpawnEggItem(WARTHOG, 0x7C6A5C, 0x4A2C1C, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> WILDEBEEST_SPAWN_EGG = ModRegistries.ITEMS.register("wildebeest_spawn_egg",
            () -> new DeferredSpawnEggItem(WILDEBEEST, 0x6C6A70, 0x231F20, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> GAZELLE_SPAWN_EGG = ModRegistries.ITEMS.register("gazelle_spawn_egg",
            () -> new DeferredSpawnEggItem(GAZELLE, 0xC98B4E, 0xF6EFE2, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> HYENA_SPAWN_EGG = ModRegistries.ITEMS.register("hyena_spawn_egg",
            () -> new DeferredSpawnEggItem(HYENA, 0xB59A6E, 0x3A2A20, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> CHEETAH_SPAWN_EGG = ModRegistries.ITEMS.register("cheetah_spawn_egg",
            () -> new DeferredSpawnEggItem(CHEETAH, 0xE8BE6C, 0x201813, new Item.Properties()));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(HIPPO_SPAWN_EGG, CROCODILE_SPAWN_EGG, WARTHOG_SPAWN_EGG,
            WILDEBEEST_SPAWN_EGG, GAZELLE_SPAWN_EGG, HYENA_SPAWN_EGG, CHEETAH_SPAWN_EGG);

    // --- What they live in

    public static final DeferredBlock<WarthogBurrowBlock> WARTHOG_BURROW = ModRegistries.BLOCKS.register("warthog_burrow",
            () -> new WarthogBurrowBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIRT)
                    .strength(0.8F)
                    .sound(SoundType.GRAVEL)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> WARTHOG_BURROW_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(WARTHOG_BURROW);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WarthogBurrowBlockEntity>> WARTHOG_BURROW_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("warthog_burrow",
                    () -> BlockEntityType.Builder.of(WarthogBurrowBlockEntity::new, WARTHOG_BURROW.get()).build(null));
    /** So warthogs find the burrows round them quickly. */
    public static final DeferredHolder<PoiType, PoiType> WARTHOG_BURROW_POI = ModRegistries.POI_TYPES.register("warthog_burrow",
            () -> new PoiType(ImmutableSet.copyOf(WARTHOG_BURROW.get().getStateDefinition().getPossibleStates()), 0, 1));

    // --- Termites

    public static final DeferredBlock<TermiteMoundBlock> TERMITE_MOUND = ModRegistries.BLOCKS.register("termite_mound",
            () -> new TermiteMoundBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_ORANGE)
                    .strength(1.2F)
                    .sound(SoundType.PACKED_MUD)
                    .randomTicks()
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> TERMITE_MOUND_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(TERMITE_MOUND);
    /** Finer and richer than the ground it came out of: it does what Yield Fertilizer does. */
    public static final DeferredItem<SoilFertilizerItem> TERMITE_SOIL = ModRegistries.ITEMS.register("termite_soil",
            () -> new SoilFertilizerItem(FertilizerType.YIELD, new Item.Properties()));

    /** What goes in the creative tab besides the spawn eggs, in order. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(WARTHOG_BURROW_ITEM, TERMITE_MOUND_ITEM, TERMITE_SOIL);

    // --- Tags

    /** What each eats, breeds on, follows and is won over with; a hippo's treats go down in one bite and do the most good. */
    public static final TagKey<Item> HIPPO_FOOD = ItemTags.create(ReikosFarming.id("hippo_food"));
    public static final TagKey<Item> HIPPO_TREATS = ItemTags.create(ReikosFarming.id("hippo_treats"));
    public static final TagKey<Item> WARTHOG_FOOD = ItemTags.create(ReikosFarming.id("warthog_food"));
    public static final TagKey<Item> WILDEBEEST_FOOD = ItemTags.create(ReikosFarming.id("wildebeest_food"));
    public static final TagKey<Item> GAZELLE_FOOD = ItemTags.create(ReikosFarming.id("gazelle_food"));
    /** The ground warthogs dig in, and termites build on. */
    public static final TagKey<Block> WARTHOG_DIGGABLE = BlockTags.create(ReikosFarming.id("warthog_diggable"));
    public static final TagKey<Block> TERMITE_GROUND = BlockTags.create(ReikosFarming.id("termite_ground"));
    /** What crocodiles lie in wait for. */
    public static final TagKey<EntityType<?>> CROCODILE_PREY = entities("crocodile_prey");
    /** The herds that go along when the wildebeest move on. */
    public static final TagKey<EntityType<?>> GRAZES_WITH_WILDEBEEST = entities("grazes_with_wildebeest");
    /** What a warthog won't come out of its burrow to, and gores at the hole. */
    public static final TagKey<EntityType<?>> WARTHOG_THREATS = entities("warthog_threats");
    /** Biomes each lives wild in, and those with Termite Mounds. */
    public static final TagKey<Biome> HIPPOS_SPAWN_IN = biomes("spawns_hippos");
    public static final TagKey<Biome> CROCODILES_SPAWN_IN = biomes("spawns_crocodiles");
    public static final TagKey<Biome> WARTHOGS_SPAWN_IN = biomes("spawns_warthogs");
    public static final TagKey<Biome> WILDEBEEST_SPAWN_IN = biomes("spawns_wildebeest");
    public static final TagKey<Biome> GAZELLES_SPAWN_IN = biomes("spawns_gazelles");
    public static final TagKey<Biome> HYENAS_SPAWN_IN = biomes("spawns_hyenas");
    public static final TagKey<Biome> CHEETAHS_SPAWN_IN = biomes("spawns_cheetahs");
    public static final TagKey<Biome> HAS_TERMITE_MOUNDS = biomes("has_termite_mounds");

    /** How near water hippos and crocodiles turn up, in blocks. */
    private static final int WATER_RANGE = 12;

    private Plains() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static TagKey<EntityType<?>> entities(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id(name));
    }

    private static TagKey<Biome> biomes(String name) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id(name));
    }

    // --- Config

    public static boolean hipposCharge() {
        return Config.SPEC.isLoaded() ? Config.HIPPOS_CHARGE.get() : Config.HIPPOS_CHARGE.getDefault();
    }

    public static boolean hipposTipBoats() {
        return Config.SPEC.isLoaded() ? Config.HIPPOS_TIP_BOATS.get() : Config.HIPPOS_TIP_BOATS.getDefault();
    }

    public static double hippoManureChance() {
        return Config.SPEC.isLoaded() ? Config.HIPPO_MANURE_CHANCE.get() : Config.HIPPO_MANURE_CHANCE.getDefault();
    }

    public static boolean crocodilesHunt() {
        return Config.SPEC.isLoaded() ? Config.CROCODILES_HUNT.get() : Config.CROCODILES_HUNT.getDefault();
    }

    public static int crocodileHuntDays() {
        return Config.SPEC.isLoaded() ? Config.CROCODILE_HUNT_DAYS.get() : Config.CROCODILE_HUNT_DAYS.getDefault();
    }

    public static boolean crocodilesAttackPeople() {
        return Config.SPEC.isLoaded() ? Config.CROCODILES_ATTACK_PEOPLE.get() : Config.CROCODILES_ATTACK_PEOPLE.getDefault();
    }

    public static boolean warthogsDig() {
        return Config.SPEC.isLoaded() ? Config.WARTHOGS_DIG.get() : Config.WARTHOGS_DIG.getDefault();
    }

    public static boolean wildebeestStampede() {
        return Config.SPEC.isLoaded() ? Config.WILDEBEEST_STAMPEDES.get() : Config.WILDEBEEST_STAMPEDES.getDefault();
    }

    /** How many days a herd of wildebeest stays in one place, 0 for good. */
    public static int migrationDays() {
        return Config.SPEC.isLoaded() ? Config.WILDEBEEST_MIGRATION_DAYS.get() : Config.WILDEBEEST_MIGRATION_DAYS.getDefault();
    }

    /** The chance a hunter gives up when a gazelle stots at it. */
    public static double stotChance() {
        return Config.SPEC.isLoaded() ? Config.GAZELLE_STOT_CHANCE.get() : Config.GAZELLE_STOT_CHANCE.getDefault();
    }

    public static boolean hyenasSteal() {
        return Config.SPEC.isLoaded() ? Config.HYENAS_STEAL_KILLS.get() : Config.HYENAS_STEAL_KILLS.getDefault();
    }

    /** How much Bone Meal a hyena makes of a bone, 0 if it leaves bones alone. */
    public static int hyenaBoneMeal() {
        return Config.SPEC.isLoaded() ? Config.HYENA_BONE_MEAL.get() : Config.HYENA_BONE_MEAL.getDefault();
    }

    public static double moundGrowthChance() {
        return Config.SPEC.isLoaded() ? Config.TERMITE_MOUND_GROWTH_CHANCE.get() : Config.TERMITE_MOUND_GROWTH_CHANCE.getDefault();
    }

    // --- Burrows

    /** The Warthog Burrows within {@code radius} blocks of {@code pos}, nearest first. */
    public static List<DenBlockEntity> burrowsNear(ServerLevel level, BlockPos pos, int radius) {
        return Dens.near(level, WARTHOG_BURROW_POI.getKey(), pos, radius);
    }

    // --- Registration

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(HIPPO.get(), HippoEntity.createAttributes().build());
            event.put(CROCODILE.get(), CrocodileEntity.createAttributes().build());
            event.put(WARTHOG.get(), WarthogEntity.createAttributes().build());
            event.put(WILDEBEEST.get(), WildebeestEntity.createAttributes().build());
            event.put(GAZELLE.get(), GazelleEntity.createAttributes().build());
            event.put(HYENA.get(), HyenaEntity.createAttributes().build());
            event.put(CHEETAH.get(), CheetahEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            for (EntityType<? extends Animal> type : List.of(WARTHOG.get(), WILDEBEEST.get(), GAZELLE.get(), HYENA.get(), CHEETAH.get())) {
                event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
            for (EntityType<? extends Animal> type : List.of(HIPPO.get(), CROCODILE.get())) {
                event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Plains::canSpawnByWater, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
        });
    }

    /** Hippos and crocodiles only live where there's water. */
    private static boolean canSpawnByWater(EntityType<? extends Animal> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos,
            RandomSource random) {
        return MobSpawnType.isSpawner(spawnType) || Animal.checkAnimalSpawnRules(type, level, spawnType, pos, random) && isByWater(level, pos);
    }

    /** Whether there's water within {@value #WATER_RANGE} blocks of {@code pos}, as seen from above. */
    public static boolean isByWater(LevelAccessor level, BlockPos pos) {
        for (int dx = -WATER_RANGE; dx <= WATER_RANGE; dx += 3) {
            for (int dz = -WATER_RANGE; dz <= WATER_RANGE; dz += 3) {
                BlockPos column = pos.offset(dx, 0, dz);
                if (level.hasChunkAt(column) && !level.getFluidState(level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column).below()).isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }
}
