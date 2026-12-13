package io.github.reiko45.reikosfarming.duck;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
 * Ducks and the duck pond.
 *
 * <p>Ducks (see {@link DuckEntity}) live wild by rivers, in swamps, plains and forests, and breed on seeds like
 * chickens. They love water: they paddle about on ponds, and a duck that hasn't had a swim that day lays no eggs. A
 * Duck House set by (or in) the pond collects the Duck Eggs of every duck within {@code duckHouseRadius} blocks, like
 * a Nesting Box does for hens. Duck Eggs cook like eggs, go in cakes, and hatch into ducklings in an Incubator.
 *
 * <p>Ducks also keep the crops clean: a duck that spots a crop with bugs on it (within {@code duckPestRadius} blocks)
 * waddles over and eats them, leaving the crop alone. Blight they leave to the Sprayer.
 */
public final class Ducks {
    /** The quack, the hurt quack and the dying quack, drawn up for this mod. */
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> DUCK_AMBIENT = sound("entity.duck.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUCK_HURT = sound("entity.duck.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUCK_DEATH = sound("entity.duck.death");

    public static final DeferredHolder<EntityType<?>, EntityType<DuckEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("duck", () -> EntityType.Builder.of(DuckEntity::new, MobCategory.CREATURE)
                    .sized(0.45F, 0.7F)
                    .eyeHeight(0.6F)
                    .clientTrackingRange(10)
                    .build("duck"));

    /** A mallard's green head on a grey-brown body. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("duck_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x8C7B66, 0x2E6B3A, new Item.Properties()));

    public static final DeferredItem<Item> DUCK_EGG = ModRegistries.ITEMS.register("duck_egg",
            () -> new DuckEggItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> RAW_DUCK = ModRegistries.ITEMS.registerSimpleItem("raw_duck",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build()));
    public static final DeferredItem<Item> ROAST_DUCK = ModRegistries.ITEMS.registerSimpleItem("roast_duck",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(7).saturationModifier(0.7F).build()));

    public static final DeferredBlock<DuckHouseBlock> DUCK_HOUSE = ModRegistries.BLOCKS.register("duck_house",
            () -> new DuckHouseBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> DUCK_HOUSE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(DUCK_HOUSE);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DuckHouseBlockEntity>> DUCK_HOUSE_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("duck_house",
                    () -> BlockEntityType.Builder.of(DuckHouseBlockEntity::new, DUCK_HOUSE.get()).build(null));

    /** Lets a duck about to lay find the nearest Duck House without scanning every block around her. */
    public static final DeferredHolder<PoiType, PoiType> DUCK_HOUSE_POI = ModRegistries.POI_TYPES.register("duck_house",
            () -> new PoiType(ImmutableSet.copyOf(DUCK_HOUSE.get().getStateDefinition().getPossibleStates()), 0, 1));

    /** What ducks eat, breed on and follow: seeds. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("duck_food"));
    /** Biomes ducks live wild in. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_ducks"));

    /** The Duck House and the spawn egg, for the creative tab's farm blocks; the egg and the meat go with the food. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(DUCK_HOUSE_ITEM);
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(DUCK_EGG, RAW_DUCK, ROAST_DUCK);

    private Ducks() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    /** How far from a Duck House ducks lay their eggs in it. */
    public static int houseRadius() {
        return Config.SPEC.isLoaded() ? Config.DUCK_HOUSE_RADIUS.get() : Config.DUCK_HOUSE_RADIUS.getDefault();
    }

    /** How far a duck looks for crops with bugs on them. */
    public static int pestRadius() {
        return Config.SPEC.isLoaded() ? Config.DUCK_PEST_RADIUS.get() : Config.DUCK_PEST_RADIUS.getDefault();
    }

    /**
     * Lays {@code egg}, which {@code duck} is about to drop, in the nearest Duck House within {@code duckHouseRadius}
     * that has room for it. Returns whether it went in a house; if not, the duck drops it on the ground.
     */
    public static boolean layInHouse(Entity duck, ItemStack egg) {
        if (!(duck.level() instanceof ServerLevel level) || egg.isEmpty()) {
            return false;
        }
        BlockPos at = duck.blockPosition();
        return level.getPoiManager()
                .findAllClosestFirstWithType(type -> type.is(DUCK_HOUSE_POI.getKey()), pos -> true, at, houseRadius(), PoiManager.Occupancy.ANY)
                .map(found -> found.getSecond())
                .anyMatch(pos -> level.isLoaded(pos) && level.getBlockEntity(pos) instanceof DuckHouseBlockEntity house && house.lay(egg));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) ->
                event.put(ENTITY.get(), DuckEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        modEventBus.addListener((RegisterCapabilitiesEvent event) ->
                event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, DUCK_HOUSE_BLOCK_ENTITY.get(), (house, side) -> house.getItemHandler()));
    }
}
