package io.github.reiko45.reikosfarming.desert;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.den.Burrows;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The animals of the desert and the badlands.
 *
 * <ul>
 *   <li>Meerkats ({@link MeerkatEntity}) live in burrows in the sand, sun themselves of a morning, dig up odds and ends, and gang
 *       up on rattlesnakes.</li>
 *   <li>Roadrunners ({@link RoadrunnerEntity}) race whatever goes by, eat snakes and mice, and bring presents to whoever feeds
 *       them.</li>
 *   <li>Tortoises ({@link TortoiseEntity}) keep the weeds down, leave a little Manure, and shut themselves up in their shells.</li>
 *   <li>Rattlesnakes ({@link RattlesnakeEntity}) rattle before they strike. A rattle off one is a {@link SnakeRattleItem} that
 *       scares raiders off, and its venom, milked into a bottle, makes {@link AntivenomItem Antivenom}.</li>
 * </ul>
 */
public final class DesertAnimals {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredRegister<MobEffect> MOB_EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, ReikosFarming.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> MEERKAT_CHIRP = sound("entity.meerkat.chirp");
    /** The alarm, and what they shout at a snake. */
    public static final DeferredHolder<SoundEvent, SoundEvent> MEERKAT_BARK = sound("entity.meerkat.bark");
    public static final DeferredHolder<SoundEvent, SoundEvent> MEERKAT_HURT = sound("entity.meerkat.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> MEERKAT_DEATH = sound("entity.meerkat.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> SAND_DIG = sound("entity.meerkat.dig");
    /** A roadrunner's song: a run of low coos, going down. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ROADRUNNER_COO = sound("entity.roadrunner.coo");
    /** The clatter of its beak. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ROADRUNNER_CLACK = sound("entity.roadrunner.clack");
    public static final DeferredHolder<SoundEvent, SoundEvent> ROADRUNNER_HURT = sound("entity.roadrunner.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> TORTOISE_AMBIENT = sound("entity.tortoise.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> TORTOISE_TUCK = sound("entity.tortoise.tuck");
    public static final DeferredHolder<SoundEvent, SoundEvent> TORTOISE_HURT = sound("entity.tortoise.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> RATTLESNAKE_RATTLE = sound("entity.rattlesnake.rattle");
    public static final DeferredHolder<SoundEvent, SoundEvent> RATTLESNAKE_STRIKE = sound("entity.rattlesnake.strike");
    public static final DeferredHolder<SoundEvent, SoundEvent> RATTLESNAKE_HURT = sound("entity.rattlesnake.hurt");

    public static final DeferredHolder<MobEffect, VenomProofEffect> VENOM_PROOF = MOB_EFFECTS.register("venom_proof", VenomProofEffect::new);

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<MeerkatEntity>> MEERKAT =
            ModRegistries.ENTITY_TYPES.register("meerkat", () -> EntityType.Builder.of(MeerkatEntity::new, MobCategory.CREATURE)
                    .sized(0.4F, 0.6F)
                    .eyeHeight(0.5F)
                    .clientTrackingRange(8)
                    .build("meerkat"));
    public static final DeferredHolder<EntityType<?>, EntityType<RoadrunnerEntity>> ROADRUNNER =
            ModRegistries.ENTITY_TYPES.register("roadrunner", () -> EntityType.Builder.of(RoadrunnerEntity::new, MobCategory.CREATURE)
                    .sized(0.45F, 0.75F)
                    .eyeHeight(0.65F)
                    .clientTrackingRange(8)
                    .build("roadrunner"));
    public static final DeferredHolder<EntityType<?>, EntityType<TortoiseEntity>> TORTOISE =
            ModRegistries.ENTITY_TYPES.register("tortoise", () -> EntityType.Builder.of(TortoiseEntity::new, MobCategory.CREATURE)
                    .sized(0.8F, 0.6F)
                    .eyeHeight(0.4F)
                    .clientTrackingRange(8)
                    .build("tortoise"));
    public static final DeferredHolder<EntityType<?>, EntityType<RattlesnakeEntity>> RATTLESNAKE =
            ModRegistries.ENTITY_TYPES.register("rattlesnake", () -> EntityType.Builder.of(RattlesnakeEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 0.35F)
                    .eyeHeight(0.25F)
                    .clientTrackingRange(8)
                    .build("rattlesnake"));

    /** A meerkat's tan coat and dark eyes. */
    public static final DeferredItem<DeferredSpawnEggItem> MEERKAT_SPAWN_EGG = ModRegistries.ITEMS.register("meerkat_spawn_egg",
            () -> new DeferredSpawnEggItem(MEERKAT, 0xC9A77A, 0x3B2A20, new Item.Properties()));
    /** A roadrunner's streaky brown and the blue behind its eye. */
    public static final DeferredItem<DeferredSpawnEggItem> ROADRUNNER_SPAWN_EGG = ModRegistries.ITEMS.register("roadrunner_spawn_egg",
            () -> new DeferredSpawnEggItem(ROADRUNNER, 0x6B5A48, 0x5FA3C8, new Item.Properties()));
    /** A tortoise's horn-brown shell. */
    public static final DeferredItem<DeferredSpawnEggItem> TORTOISE_SPAWN_EGG = ModRegistries.ITEMS.register("tortoise_spawn_egg",
            () -> new DeferredSpawnEggItem(TORTOISE, 0x6E5836, 0xC2A766, new Item.Properties()));
    /** A rattlesnake's sand and brown diamonds. */
    public static final DeferredItem<DeferredSpawnEggItem> RATTLESNAKE_SPAWN_EGG = ModRegistries.ITEMS.register("rattlesnake_spawn_egg",
            () -> new DeferredSpawnEggItem(RATTLESNAKE, 0xBFA67C, 0x5A4028, new Item.Properties()));

    // --- Goods

    public static final DeferredItem<SnakeRattleItem> SNAKE_RATTLE = ModRegistries.ITEMS.register("snake_rattle",
            () -> new SnakeRattleItem(new Item.Properties().durability(SnakeRattleItem.SHAKES)));
    /** A glass bottle of a rattlesnake's venom. */
    public static final DeferredItem<Item> SNAKE_VENOM = ModRegistries.ITEMS.registerSimpleItem("snake_venom");
    public static final DeferredItem<AntivenomItem> ANTIVENOM = ModRegistries.ITEMS.register("antivenom",
            () -> new AntivenomItem(new Item.Properties().stacksTo(16)));

    public static final DeferredBlock<MeerkatBurrowBlock> MEERKAT_BURROW = ModRegistries.BLOCKS.register("meerkat_burrow",
            () -> new MeerkatBurrowBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SAND)
                    .strength(0.6F)
                    .sound(SoundType.SAND)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> MEERKAT_BURROW_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(MEERKAT_BURROW);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MeerkatBurrowBlockEntity>> MEERKAT_BURROW_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("meerkat_burrow",
                    () -> BlockEntityType.Builder.of(MeerkatBurrowBlockEntity::new, MEERKAT_BURROW.get()).build(null));
    public static final DeferredHolder<PoiType, PoiType> MEERKAT_BURROW_POI = ModRegistries.POI_TYPES.register("meerkat_burrow",
            () -> new PoiType(ImmutableSet.copyOf(MEERKAT_BURROW.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(MEERKAT_SPAWN_EGG, ROADRUNNER_SPAWN_EGG, TORTOISE_SPAWN_EGG,
            RATTLESNAKE_SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(MEERKAT_BURROW_ITEM, SNAKE_RATTLE, SNAKE_VENOM, ANTIVENOM);

    /** What meerkats turn up besides grubs. */
    public static final ResourceKey<LootTable> MEERKAT_DIGGING = ResourceKey.create(Registries.LOOT_TABLE, ReikosFarming.id("gameplay/meerkat_digging"));
    /** What a roadrunner thinks makes a nice present. */
    public static final ResourceKey<LootTable> ROADRUNNER_GIFT = ResourceKey.create(Registries.LOOT_TABLE, ReikosFarming.id("gameplay/roadrunner_gift"));

    // --- Tags

    /** What meerkats eat: earthworms, spider eyes, eggs and fruit. */
    public static final TagKey<Item> MEERKAT_FOOD = ItemTags.create(ReikosFarming.id("meerkat_food"));
    public static final TagKey<Item> ROADRUNNER_FOOD = ItemTags.create(ReikosFarming.id("roadrunner_food"));
    public static final TagKey<Item> TORTOISE_FOOD = ItemTags.create(ReikosFarming.id("tortoise_food"));
    public static final TagKey<Item> RATTLESNAKE_FOOD = ItemTags.create(ReikosFarming.id("rattlesnake_food"));
    public static final TagKey<Block> MEERKAT_DIGGABLE = BlockTags.create(ReikosFarming.id("meerkat_diggable"));
    /** The weeds a tortoise crops. */
    public static final TagKey<Block> TORTOISE_GRAZES = BlockTags.create(ReikosFarming.id("tortoise_grazes"));
    /** What the desert animals stand on to come into the world: sand and terracotta, besides grass. */
    public static final TagKey<Block> SPAWNABLE_ON = BlockTags.create(ReikosFarming.id("desert_animals_spawnable_on"));
    public static final TagKey<EntityType<?>> MEERKAT_THREATS = entityTag("meerkat_threats");
    /** What two or more meerkats go for together. */
    public static final TagKey<EntityType<?>> MEERKATS_MOB = entityTag("meerkats_mob");
    public static final TagKey<EntityType<?>> ROADRUNNER_THREATS = entityTag("roadrunner_threats");
    public static final TagKey<EntityType<?>> ROADRUNNER_PREY = entityTag("roadrunner_prey");
    public static final TagKey<EntityType<?>> TORTOISE_THREATS = entityTag("tortoise_threats");
    /** What a rattlesnake slides away from without a fight: roadrunners. */
    public static final TagKey<EntityType<?>> SNAKE_HUNTERS = entityTag("rattlesnake_hunters");
    /** The wild raiders a shaken Snake Rattle sends running. */
    public static final TagKey<EntityType<?>> RATTLE_SCARES = entityTag("snake_rattle_scares");
    public static final TagKey<Biome> MEERKATS_SPAWN_IN = biomeTag("spawns_meerkats");
    public static final TagKey<Biome> ROADRUNNERS_SPAWN_IN = biomeTag("spawns_roadrunners");
    public static final TagKey<Biome> TORTOISES_SPAWN_IN = biomeTag("spawns_tortoises");
    public static final TagKey<Biome> RATTLESNAKES_SPAWN_IN = biomeTag("spawns_rattlesnakes");

    private DesertAnimals() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static TagKey<EntityType<?>> entityTag(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id(name));
    }

    private static TagKey<Biome> biomeTag(String name) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id(name));
    }

    // --- Config

    public static boolean meerkatsDig() {
        return Config.SPEC.isLoaded() ? Config.MEERKATS_DIG.get() : Config.MEERKATS_DIG.getDefault();
    }

    public static double meerkatPupChance() {
        return Config.SPEC.isLoaded() ? Config.MEERKAT_PUP_CHANCE.get() : Config.MEERKAT_PUP_CHANCE.getDefault();
    }

    /** The chance a meerkat digging for grubs turns something else up. */
    public static double meerkatFindChance() {
        return Config.SPEC.isLoaded() ? Config.MEERKAT_FIND_CHANCE.get() : Config.MEERKAT_FIND_CHANCE.getDefault();
    }

    public static double roadrunnerGiftChance() {
        return Config.SPEC.isLoaded() ? Config.ROADRUNNER_GIFT_CHANCE.get() : Config.ROADRUNNER_GIFT_CHANCE.getDefault();
    }

    /** How many meals between a tortoise's droppings; 0 for none. */
    public static int tortoiseDroppingMeals() {
        return Config.SPEC.isLoaded() ? Config.TORTOISE_DROPPING_MEALS.get() : Config.TORTOISE_DROPPING_MEALS.getDefault();
    }

    public static boolean rattlesnakesStrike() {
        return Config.SPEC.isLoaded() ? Config.RATTLESNAKES_STRIKE.get() : Config.RATTLESNAKES_STRIKE.getDefault();
    }

    /** How long a rattlesnake rattles at someone right by it before it strikes, in ticks. */
    public static int rattlesnakeWarningTime() {
        return Config.SPEC.isLoaded() ? Config.RATTLESNAKE_WARNING_TIME.get() : Config.RATTLESNAKE_WARNING_TIME.getDefault();
    }

    /** What {@code finder} comes up with: a roll of {@code table}. */
    public static List<ItemStack> roll(ServerLevel level, ResourceKey<LootTable> table, Entity finder) {
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, finder.position())
                .withParameter(LootContextParams.THIS_ENTITY, finder)
                .create(LootContextParamSets.GIFT);
        return level.getServer().reloadableRegistries().getLootTable(table).getRandomItems(params);
    }

    // --- Spawning

    /** On sand, terracotta or grass, in the light. */
    private static boolean canSpawn(EntityType<? extends Animal> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return level.getBlockState(pos.below()).is(SPAWNABLE_ON) && (MobSpawnType.ignoresLightRequirements(spawnType) || level.getRawBrightness(pos, 0) > 8);
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        Burrows.tickArrivals(event, MEERKAT_BURROW_POI.getKey(), MEERKATS_SPAWN_IN);
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        MOB_EFFECTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(MEERKAT.get(), MeerkatEntity.createAttributes().build());
            event.put(ROADRUNNER.get(), RoadrunnerEntity.createAttributes().build());
            event.put(TORTOISE.get(), TortoiseEntity.createAttributes().build());
            event.put(RATTLESNAKE.get(), RattlesnakeEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            for (EntityType<? extends Animal> type : List.of(MEERKAT.get(), ROADRUNNER.get(), TORTOISE.get(), RATTLESNAKE.get())) {
                event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, DesertAnimals::canSpawn,
                        RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
        });
        NeoForge.EVENT_BUS.addListener(DesertAnimals::onLevelTick);
        NeoForge.EVENT_BUS.addListener(VenomProofEffect::onEffectApplicable);
    }
}
