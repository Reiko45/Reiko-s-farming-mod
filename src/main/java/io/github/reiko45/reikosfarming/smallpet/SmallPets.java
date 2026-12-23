package io.github.reiko45.reikosfarming.smallpet;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.shorebird.ShoreBird;
import io.github.reiko45.reikosfarming.showybird.ShowyBirds;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Small pets: {@linkplain HamsterEntity hamsters}, {@linkplain BudgieEntity budgies} and {@linkplain CanaryEntity canaries}, the cages they
 * live in, and the {@linkplain AviaryFeederBlock aviary}.
 */
public final class SmallPets {
    /** What the wandering trader wants for a hamster, and for a bird with its cage. */
    private static final int HAMSTER_PRICE = 6;
    private static final int BIRD_PRICE = 10;
    /** How far off a caged budgie hears a note block, in blocks. */
    public static final int CAGE_EARSHOT = 6;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> HAMSTER_SQUEAK = sound("entity.hamster.squeak");
    /** The scream of a hamster that is hurt. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HAMSTER_HURT = sound("entity.hamster.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> HAMSTER_DEATH = sound("entity.hamster.death");
    /** A seed going in, or coming out. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HAMSTER_STUFF = sound("entity.hamster.stuff");
    public static final DeferredHolder<SoundEvent, SoundEvent> HAMSTER_WHEEL = sound("block.hamster_cage.wheel");
    public static final DeferredHolder<SoundEvent, SoundEvent> BUDGIE_CHATTER = sound("entity.budgie.chatter");
    /** One note, F sharp in the middle: see {@link Tune#pitch}. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BUDGIE_WHISTLE = sound("entity.budgie.whistle");
    public static final DeferredHolder<SoundEvent, SoundEvent> CANARY_CHIRP = sound("entity.canary.chirp");
    public static final DeferredHolder<SoundEvent, SoundEvent> CANARY_SONG = sound("entity.canary.song");
    public static final DeferredHolder<SoundEvent, SoundEvent> CANARY_ALARM = sound("entity.canary.alarm");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAGE_DOOR = sound("block.birdcage.door");

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<HamsterEntity>> HAMSTER = ModRegistries.ENTITY_TYPES.register("hamster",
            () -> EntityType.Builder.of(HamsterEntity::new, MobCategory.CREATURE).sized(0.35F, 0.3F).eyeHeight(0.2F).clientTrackingRange(8).build("hamster"));
    public static final DeferredHolder<EntityType<?>, EntityType<BudgieEntity>> BUDGIE = ModRegistries.ENTITY_TYPES.register("budgie",
            () -> EntityType.Builder.of(BudgieEntity::new, MobCategory.CREATURE).sized(0.3F, 0.4F).eyeHeight(0.32F).clientTrackingRange(8).build("budgie"));
    public static final DeferredHolder<EntityType<?>, EntityType<CanaryEntity>> CANARY = ModRegistries.ENTITY_TYPES.register("canary",
            () -> EntityType.Builder.of(CanaryEntity::new, MobCategory.CREATURE).sized(0.3F, 0.4F).eyeHeight(0.32F).clientTrackingRange(8).build("canary"));

    public static final DeferredItem<DeferredSpawnEggItem> HAMSTER_SPAWN_EGG = egg("hamster", HAMSTER, 0xF4E6CE, 0xCF7F35);
    public static final DeferredItem<DeferredSpawnEggItem> BUDGIE_SPAWN_EGG = egg("budgie", BUDGIE, 0x58B533, 0xF6E04B);
    public static final DeferredItem<DeferredSpawnEggItem> CANARY_SPAWN_EGG = egg("canary", CANARY, 0xFBD32B, 0xEFA41E);

    // --- What they live in

    public static final DeferredItem<PocketHamsterItem> POCKET_HAMSTER = ModRegistries.ITEMS.register("hamster",
            () -> new PocketHamsterItem(HAMSTER, new Item.Properties().stacksTo(1)));

    public static final DeferredBlock<HamsterCageBlock> HAMSTER_CAGE = ModRegistries.BLOCKS.register("hamster_cage", () -> new HamsterCageBlock(cage(MapColor.WOOD)));
    public static final DeferredBlock<BirdcageBlock> BIRDCAGE = ModRegistries.BLOCKS.register("birdcage",
            () -> new BirdcageBlock(cage(MapColor.GOLD).pushReaction(PushReaction.DESTROY)));
    /** Wire netting on a wooden frame: birds don't get through it, and light and rain do. */
    public static final DeferredBlock<TransparentBlock> AVIARY_MESH = ModRegistries.BLOCKS.register("aviary_mesh",
            () -> new TransparentBlock(mesh().isValidSpawn((state, level, pos, type) -> false).isRedstoneConductor(SmallPets::never).isSuffocating(SmallPets::never).isViewBlocking(SmallPets::never)));
    public static final DeferredBlock<DoorBlock> AVIARY_DOOR = ModRegistries.BLOCKS.register("aviary_door",
            () -> new DoorBlock(BlockSetType.OAK, mesh().pushReaction(PushReaction.DESTROY)));
    public static final DeferredBlock<AviaryFeederBlock> AVIARY_FEEDER = ModRegistries.BLOCKS.register("aviary_feeder",
            () -> new AviaryFeederBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.2F).sound(SoundType.WOOD).noOcclusion().ignitedByLava()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HamsterCageBlockEntity>> HAMSTER_CAGE_BLOCK_ENTITY = ModRegistries.BLOCK_ENTITY_TYPES
            .register("hamster_cage", () -> BlockEntityType.Builder.of(HamsterCageBlockEntity::new, HAMSTER_CAGE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BirdcageBlockEntity>> BIRDCAGE_BLOCK_ENTITY = ModRegistries.BLOCK_ENTITY_TYPES
            .register("birdcage", () -> BlockEntityType.Builder.of(BirdcageBlockEntity::new, BIRDCAGE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AviaryFeederBlockEntity>> AVIARY_FEEDER_BLOCK_ENTITY = ModRegistries.BLOCK_ENTITY_TYPES
            .register("aviary_feeder", () -> BlockEntityType.Builder.of(AviaryFeederBlockEntity::new, AVIARY_FEEDER.get()).build(null));

    public static final DeferredItem<BlockItem> HAMSTER_CAGE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(HAMSTER_CAGE);
    public static final DeferredItem<BirdcageItem> BIRDCAGE_ITEM = ModRegistries.ITEMS.register("birdcage",
            () -> new BirdcageItem(BIRDCAGE.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<BlockItem> AVIARY_MESH_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(AVIARY_MESH);
    public static final DeferredItem<DoubleHighBlockItem> AVIARY_DOOR_ITEM = ModRegistries.ITEMS.register("aviary_door",
            () -> new DoubleHighBlockItem(AVIARY_DOOR.get(), new Item.Properties()));
    public static final DeferredItem<BlockItem> AVIARY_FEEDER_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(AVIARY_FEEDER);

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(HAMSTER_SPAWN_EGG, BUDGIE_SPAWN_EGG, CANARY_SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(POCKET_HAMSTER, HAMSTER_CAGE_ITEM, BIRDCAGE_ITEM, AVIARY_FEEDER_ITEM, AVIARY_MESH_ITEM,
            AVIARY_DOOR_ITEM);

    // --- Tags

    public static final TagKey<Item> HAMSTER_FOOD = ItemTags.create(ReikosFarming.id("hamster_food"));
    /** What goes in a hamster's cheeks, and in the bowl in its cage. */
    public static final TagKey<Item> HAMSTER_GATHERS = ItemTags.create(ReikosFarming.id("hamster_gathers"));
    /** What budgies, canaries and the birds in an aviary eat. */
    public static final TagKey<Item> BIRDSEED = ItemTags.create(ReikosFarming.id("birdseed"));
    public static final TagKey<Item> CANARY_COLOR_FOOD = ItemTags.create(ReikosFarming.id("canary_color_food"));
    /** Blocks birds don't get out through, though they aren't solid: netting, glass, panes, bars. */
    public static final TagKey<Block> AVIARY_WALLS = BlockTags.create(ReikosFarming.id("aviary_walls"));
    /** Birds that count in an aviary. */
    public static final TagKey<EntityType<?>> AVIARY_BIRDS = entities("aviary_birds");
    /** Those of them that nest there. */
    public static final TagKey<EntityType<?>> NESTS_IN_AVIARIES = entities("nests_in_aviaries");
    /** Birds you don't put in a cage. */
    public static final TagKey<EntityType<?>> PINES_IN_A_CAGE = entities("pines_in_a_cage");
    public static final TagKey<Biome> HAMSTERS_SPAWN_IN = biomes("spawns_hamsters");
    public static final TagKey<Biome> BUDGIES_SPAWN_IN = biomes("spawns_budgies");
    public static final TagKey<Biome> CANARIES_SPAWN_IN = biomes("spawns_canaries");

    private SmallPets() {
    }

    private static boolean never(BlockState state, BlockGetter level, BlockPos pos) {
        return false;
    }

    private static BlockBehaviour.Properties cage(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(1.0F).sound(SoundType.LANTERN).noOcclusion();
    }

    private static BlockBehaviour.Properties mesh() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.0F).sound(SoundType.WOOD).noOcclusion().ignitedByLava();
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

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, Supplier<? extends EntityType<? extends Mob>> type, int back, int spots) {
        return ModRegistries.ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    // --- Config

    public static boolean hamstersGather() {
        return Config.SPEC.isLoaded() ? Config.HAMSTERS_GATHER.get() : Config.HAMSTERS_GATHER.getDefault();
    }

    public static int hamsterWheelTime() {
        return Config.SPEC.isLoaded() ? Config.HAMSTER_WHEEL_TIME.get() : Config.HAMSTER_WHEEL_TIME.getDefault();
    }

    public static int canaryColorTime() {
        return Config.SPEC.isLoaded() ? Config.CANARY_COLOR_TIME.get() : Config.CANARY_COLOR_TIME.getDefault();
    }

    public static int canaryAlarmRadius() {
        return Config.SPEC.isLoaded() ? Config.CANARY_ALARM_RADIUS.get() : Config.CANARY_ALARM_RADIUS.getDefault();
    }

    public static int aviaryMaxSize() {
        return Config.SPEC.isLoaded() ? Config.AVIARY_MAX_SIZE.get() : Config.AVIARY_MAX_SIZE.getDefault();
    }

    public static double aviaryBreedChance() {
        return Config.SPEC.isLoaded() ? Config.AVIARY_BREED_CHANCE.get() : Config.AVIARY_BREED_CHANCE.getDefault();
    }

    public static double aviaryFeatherChance() {
        return Config.SPEC.isLoaded() ? Config.AVIARY_FEATHER_CHANCE.get() : Config.AVIARY_FEATHER_CHANCE.getDefault();
    }

    public static int aviaryChorusTime() {
        return Config.SPEC.isLoaded() ? Config.AVIARY_CHORUS_TIME.get() : Config.AVIARY_CHORUS_TIME.getDefault();
    }

    // --- What goes on round them

    /** Budgies near a note block prick up their ears, in a cage or out of it. */
    private static void onGameEvent(VanillaGameEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !event.getVanillaEvent().is(GameEvent.NOTE_BLOCK_PLAY)) {
            return;
        }
        BlockPos where = BlockPos.containing(event.getEventPosition());
        BlockState state = level.getBlockState(where);
        if (state.hasProperty(NoteBlock.NOTE)) {
            heard(level, where, state.getValue(NoteBlock.NOTE));
        }
    }

    /** Every budgie within {@value BudgieEntity#EARSHOT} blocks of {@code where} hears {@code note}. */
    public static void heard(ServerLevel level, BlockPos where, int note) {
        level.getEntitiesOfClass(BudgieEntity.class, new AABB(where).inflate(BudgieEntity.EARSHOT)).forEach(bird -> bird.hear(note));
        for (BlockPos pos : BlockPos.betweenClosed(where.offset(-CAGE_EARSHOT, -CAGE_EARSHOT, -CAGE_EARSHOT), where.offset(CAGE_EARSHOT, CAGE_EARSHOT, CAGE_EARSHOT))) {
            if (level.getBlockState(pos).getBlock() instanceof BirdcageBlock && level.getBlockEntity(pos) instanceof BirdcageBlockEntity cage) {
                cage.hear(note);
            }
        }
    }

    private static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add(new BasicItemListing(HAMSTER_PRICE, PocketHamsterItem.of("golden"), 2, 2));
        event.getRareTrades().add(new BasicItemListing(HAMSTER_PRICE * 2, PocketHamsterItem.of("banded"), 1, 5));
        event.getGenericTrades().add(new BasicItemListing(BIRD_PRICE, BirdcageItem.with(CANARY.get(), CanaryEntity.YELLOW), 1, 5));
        event.getGenericTrades().add(new BasicItemListing(BIRD_PRICE, BirdcageItem.with(BUDGIE.get(), BudgieEntity.GREEN), 1, 5));
        event.getRareTrades().add(new BasicItemListing(BIRD_PRICE * 2, BirdcageItem.with(BUDGIE.get(), BudgieEntity.BLUE), 1, 5));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(HAMSTER.get(), HamsterEntity.createAttributes().build());
            event.put(BUDGIE.get(), ShoreBird.createAttributes(4.0, 0.18).build());
            event.put(CANARY.get(), ShoreBird.createAttributes(4.0, 0.18).build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            event.register(HAMSTER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Animal::checkAnimalSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            ShowyBirds.placement(event, BUDGIE.get(), false);
            ShowyBirds.placement(event, CANARY.get(), true);
        });
        modEventBus.addListener((RegisterCapabilitiesEvent event) -> {
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, HAMSTER_CAGE_BLOCK_ENTITY.get(), (cage, side) -> cage.handler());
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, AVIARY_FEEDER_BLOCK_ENTITY.get(), (feeder, side) -> feeder.handler());
        });
        NeoForge.EVENT_BUS.addListener(SmallPets::onGameEvent);
        NeoForge.EVENT_BUS.addListener(SmallPets::onWandererTrades);
    }
}
