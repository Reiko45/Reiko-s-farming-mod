package io.github.reiko45.reikosfarming.gamebird;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.item.HintedItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Pheasants, partridges and the Release Pen.
 *
 * <ul>
 *   <li>Pheasants ({@link PheasantEntity}) live wild in woods, on the plains and in meadows: a cock is all copper and gold with a
 *       glossy green head, red wattles, a white ring round his neck and a long barred tail (or dark green-black, or a golden
 *       pheasant's scarlet and gold, or white); a hen is a mottled buff brown. Partridges ({@link PartridgeEntity}) keep to the
 *       open plains, meadows and savanna in coveys: grey partridges with their orange faces, red-legged partridges and chukars
 *       with their black necklaces and barred flanks.</li>
 *   <li>Both are shy. Come near one on foot, not sneaking and with no seeds in hand, or let a dog, fox or cat near it, and it
 *       bursts up from under your feet with a whirr of wings ({@link GameBirdEntity#flush}), flies off low and fast and glides
 *       down a good way off. A covey of partridges goes up all together.</li>
 *   <li>Raise them in a {@link ReleasePenBlock Release Pen}: set pheasant or partridge eggs in its nest
 *       ({@code releasePenHatchTime}), keep its feeder in seeds, and the poults grow up in it ({@code releasePenGrowTime}). Grown,
 *       they're let out to live round the pen ({@code releasePenRadius}): tamer than wild birds, they come back to the feeder to
 *       eat, and the hens lay in the pen's egg tray. Wild birds move in round a pen with seeds in it, too.</li>
 *   <li>Hens lay Pheasant or Partridge Eggs (in a pen, or a Nesting Box nearby; a wild hen hides hers), which cook and bake like
 *       eggs and hatch in an Incubator too. Every bird drops a feather now and then, and a pheasant cock now and then drops a
 *       long Pheasant Tail Feather, for a hat. Raw pheasant and partridge roast.</li>
 * </ul>
 */
public final class GameBirds {
    /** How far round a wild game bird looks for a Release Pen with seeds in it to move in round, in blocks. */
    public static final int PEN_SEARCH = 8;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A pheasant cock's harsh, double "kok-kok", and a hen's soft piping. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PHEASANT_CALL = sound("entity.pheasant.ambient");
    /** A grey partridge's creaky "kirr-ik". */
    public static final DeferredHolder<SoundEvent, SoundEvent> PARTRIDGE_CALL = sound("entity.partridge.ambient");
    /** The loud whirr of short wings as a game bird bursts up. */
    public static final DeferredHolder<SoundEvent, SoundEvent> FLUSH = sound("entity.game_bird.flush");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.game_bird.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.game_bird.death");

    public static final DeferredHolder<EntityType<?>, EntityType<PheasantEntity>> PHEASANT =
            ModRegistries.ENTITY_TYPES.register("pheasant", () -> EntityType.Builder.of(PheasantEntity::new, MobCategory.CREATURE)
                    .sized(0.5F, 0.6F)
                    .eyeHeight(0.52F)
                    .clientTrackingRange(10)
                    .build("pheasant"));
    public static final DeferredHolder<EntityType<?>, EntityType<PartridgeEntity>> PARTRIDGE =
            ModRegistries.ENTITY_TYPES.register("partridge", () -> EntityType.Builder.of(PartridgeEntity::new, MobCategory.CREATURE)
                    .sized(0.45F, 0.45F)
                    .eyeHeight(0.38F)
                    .clientTrackingRange(10)
                    .build("partridge"));

    /** A ring-necked cock's copper and his green head. */
    public static final DeferredItem<DeferredSpawnEggItem> PHEASANT_SPAWN_EGG = ModRegistries.ITEMS.register("pheasant_spawn_egg",
            () -> new DeferredSpawnEggItem(PHEASANT, 0xA4602C, 0x2F6B45, new Item.Properties()));
    /** A grey partridge's grey and its orange face. */
    public static final DeferredItem<DeferredSpawnEggItem> PARTRIDGE_SPAWN_EGG = ModRegistries.ITEMS.register("partridge_spawn_egg",
            () -> new DeferredSpawnEggItem(PARTRIDGE, 0x8F8B80, 0xC9773A, new Item.Properties()));

    // --- The Release Pen

    public static final DeferredBlock<ReleasePenBlock> RELEASE_PEN = ModRegistries.BLOCKS.register("release_pen",
            () -> new ReleasePenBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> RELEASE_PEN_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(RELEASE_PEN);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ReleasePenBlockEntity>> RELEASE_PEN_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("release_pen",
                    () -> BlockEntityType.Builder.of(ReleasePenBlockEntity::new, RELEASE_PEN.get()).build(null));
    /** So game birds find the pens round them quickly. */
    public static final DeferredHolder<PoiType, PoiType> RELEASE_PEN_POI = ModRegistries.POI_TYPES.register("release_pen",
            () -> new PoiType(ImmutableSet.copyOf(RELEASE_PEN.get().getStateDefinition().getPossibleStates()), 0, 1));

    // --- Items

    /** An olive-brown egg. */
    public static final DeferredItem<Item> PHEASANT_EGG = ModRegistries.ITEMS.register("pheasant_egg",
            () -> new HintedItem(new Item.Properties().stacksTo(16)));
    /** A small, pale olive egg. */
    public static final DeferredItem<Item> PARTRIDGE_EGG = ModRegistries.ITEMS.register("partridge_egg",
            () -> new HintedItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> RAW_PHEASANT = ModRegistries.ITEMS.registerSimpleItem("raw_pheasant",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).build()));
    public static final DeferredItem<Item> ROAST_PHEASANT = ModRegistries.ITEMS.registerSimpleItem("roast_pheasant",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(7).saturationModifier(0.8F).build()));
    public static final DeferredItem<Item> RAW_PARTRIDGE = ModRegistries.ITEMS.registerSimpleItem("raw_partridge",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).build()));
    public static final DeferredItem<Item> ROAST_PARTRIDGE = ModRegistries.ITEMS.registerSimpleItem("roast_partridge",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(5).saturationModifier(0.7F).build()));
    /** A cock pheasant's long, barred tail feather: tuck one in a hat band. */
    public static final DeferredItem<Item> PHEASANT_TAIL_FEATHER = ModRegistries.ITEMS.register("pheasant_tail_feather",
            () -> new HintedItem(new Item.Properties()));

    // --- Tags

    /** What game birds eat, breed on and follow, and what a Release Pen's feeder holds: seeds, corn and berries. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("game_bird_food"));
    /** The eggs a Release Pen's nest takes. */
    public static final TagKey<Item> PEN_EGGS = ItemTags.create(ReikosFarming.id("release_pen_eggs"));
    /** What flushes game birds as people on foot do: dogs, wolves, foxes, cats and ocelots. */
    public static final TagKey<EntityType<?>> FLUSHES = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("flushes_game_birds"));
    /** Biomes wild pheasants live in. */
    public static final TagKey<Biome> SPAWNS_PHEASANTS = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_pheasants"));
    /** Biomes wild partridges live in. */
    public static final TagKey<Biome> SPAWNS_PARTRIDGES = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_partridges"));

    /** The spawn eggs go with the other animals'; the pen with the coop's blocks; the eggs, meat and feathers with the goods. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(PHEASANT_SPAWN_EGG, PARTRIDGE_SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(RELEASE_PEN_ITEM);
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(PHEASANT_EGG, PARTRIDGE_EGG, RAW_PHEASANT, ROAST_PHEASANT,
            RAW_PARTRIDGE, ROAST_PARTRIDGE, PHEASANT_TAIL_FEATHER);

    private GameBirds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    // --- Config

    public static int flushRadius() {
        return Config.SPEC.isLoaded() ? Config.GAME_BIRD_FLUSH_RADIUS.get() : Config.GAME_BIRD_FLUSH_RADIUS.getDefault();
    }

    public static int penCapacity() {
        return Config.SPEC.isLoaded() ? Config.RELEASE_PEN_CAPACITY.get() : Config.RELEASE_PEN_CAPACITY.getDefault();
    }

    public static int hatchTime() {
        return Config.SPEC.isLoaded() ? Config.RELEASE_PEN_HATCH_TIME.get() : Config.RELEASE_PEN_HATCH_TIME.getDefault();
    }

    public static int growTime() {
        return Config.SPEC.isLoaded() ? Config.RELEASE_PEN_GROW_TIME.get() : Config.RELEASE_PEN_GROW_TIME.getDefault();
    }

    public static int penRadius() {
        return Config.SPEC.isLoaded() ? Config.RELEASE_PEN_RADIUS.get() : Config.RELEASE_PEN_RADIUS.getDefault();
    }

    // --- Pens

    /** The nearest Release Pen within {@code radius} blocks of {@code pos} with seeds in its feeder, if any. */
    public static Optional<ReleasePenBlockEntity> stockedPenNear(ServerLevel level, BlockPos pos, int radius) {
        return level.getPoiManager()
                .findAll(type -> type.is(RELEASE_PEN_POI.getKey()), at -> true, pos, radius, PoiManager.Occupancy.ANY)
                .sorted((a, b) -> Double.compare(a.distSqr(pos), b.distSqr(pos)))
                .map(at -> level.getBlockEntity(at) instanceof ReleasePenBlockEntity pen ? pen : null)
                .filter(pen -> pen != null && pen.seedCount() > 0)
                .findFirst();
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(PHEASANT.get(), PheasantEntity.createAttributes().build());
            event.put(PARTRIDGE.get(), PartridgeEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            event.register(PHEASANT.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(PARTRIDGE.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        });
        modEventBus.addListener(GameBirds::registerCapabilities);
    }

    /** Hoppers and pipes fill a pen's feeder and nest, and take the eggs out of its tray. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, RELEASE_PEN_BLOCK_ENTITY.get(), (pen, side) -> pen.getItemHandler());
    }
}
