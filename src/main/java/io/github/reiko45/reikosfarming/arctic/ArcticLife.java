package io.github.reiko45.reikosfarming.arctic;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.hutch.RabbitHutches;
import io.github.reiko45.reikosfarming.mice.MouseEntity;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import io.github.reiko45.reikosfarming.sealife.SeaBaitEntity;
import io.github.reiko45.reikosfarming.sealife.SeaLife;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.shorebird.Shorebirds;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The animals of the far north: walruses ({@link WalrusEntity}), narwhals ({@link NarwhalEntity}), belugas ({@link BelugaEntity}),
 * arctic hares ({@link ArcticHareEntity}) and snowy owls ({@link SnowyOwlEntity}).
 *
 * <ul>
 *   <li>Narwhals and belugas live in the frozen and cold seas and break their own holes in the ice ({@link #breakIce},
 *       {@code arcticAnimalsBreakIce}). Narwhals cross tusks, and now and then a tip breaks off ({@code narwhalTuskChance}): it makes an
 *       {@link AlicornCupItem Alicorn Cup}. A narwhal that trusts you goes ahead of your boat and breaks the ice for it; a beluga
 *       fetches what you've dropped in the sea ({@code belugasFetch}) and blows rings of air.</li>
 *   <li>Walruses lie about on the ice in heaps, dig for shellfish ({@code walrusShareChance}) and stand by each other
 *       ({@code walrusesFight}).</li>
 *   <li>Arctic hares turn white in the snow and grey away from it ({@code arcticHareMoultTime}), and dig up what's under the snow
 *       ({@code arcticHareFindChance}).</li>
 *   <li>A pair of snowy owls comes to an {@link OwlHummockBlock Owl Hummock} ({@code snowyOwlArrivalChance}), and keeps mice off the
 *       stores round it by day ({@code snowyOwlGuardRadius}).</li>
 * </ul>
 */
public final class ArcticLife {
    /** How often owls may come to an empty hummock, in ticks, and how far round each player hummocks are looked over. */
    public static final int CHECK_INTERVAL = 1200;
    public static final int CHECK_REACH = 48;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> WALRUS_BELLOW = sound("entity.walrus.bellow");
    public static final DeferredHolder<SoundEvent, SoundEvent> WALRUS_SNORE = sound("entity.walrus.snore");
    public static final DeferredHolder<SoundEvent, SoundEvent> WALRUS_WHISTLE = sound("entity.walrus.whistle");
    /** Shellfish sucked out of their shells. */
    public static final DeferredHolder<SoundEvent, SoundEvent> WALRUS_MUNCH = sound("entity.walrus.munch");
    public static final DeferredHolder<SoundEvent, SoundEvent> WALRUS_HURT = sound("entity.walrus.hurt");
    /** Two tusks knocking together: a walrus's or a narwhal's. */
    public static final DeferredHolder<SoundEvent, SoundEvent> TUSK_CLACK = sound("entity.narwhal.tusk_clack");
    public static final DeferredHolder<SoundEvent, SoundEvent> TUSK_SNAP = sound("entity.narwhal.tusk_snap");
    public static final DeferredHolder<SoundEvent, SoundEvent> NARWHAL_CLICKS = sound("entity.narwhal.clicks");
    /** A beluga's chirps, trills and squeaks: sailors called them sea canaries. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BELUGA_SONG = sound("entity.beluga.song");
    public static final DeferredHolder<SoundEvent, SoundEvent> BUBBLE_RING = sound("entity.beluga.bubble_ring");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICE_WHALE_HURT = sound("entity.narwhal.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> HARE_THUMP = sound("entity.arctic_hare.thump");
    /** His deep hoots, that carry for miles. */
    public static final DeferredHolder<SoundEvent, SoundEvent> OWL_HOOT = sound("entity.snowy_owl.hoot");
    /** Her barking call. */
    public static final DeferredHolder<SoundEvent, SoundEvent> OWL_BARK = sound("entity.snowy_owl.bark");
    public static final DeferredHolder<SoundEvent, SoundEvent> OWL_HISS = sound("entity.snowy_owl.hiss");
    public static final DeferredHolder<SoundEvent, SoundEvent> OWL_CHICK = sound("entity.snowy_owl.chick");

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<WalrusEntity>> WALRUS = ModRegistries.ENTITY_TYPES.register("walrus",
            () -> EntityType.Builder.of(WalrusEntity::new, MobCategory.CREATURE).sized(1.4F, 1.3F).eyeHeight(1.05F).clientTrackingRange(10).build("walrus"));
    public static final DeferredHolder<EntityType<?>, EntityType<NarwhalEntity>> NARWHAL = ModRegistries.ENTITY_TYPES.register("narwhal",
            () -> EntityType.Builder.of(NarwhalEntity::new, MobCategory.WATER_CREATURE).sized(1.2F, 1.0F).eyeHeight(0.55F).clientTrackingRange(10).build("narwhal"));
    public static final DeferredHolder<EntityType<?>, EntityType<BelugaEntity>> BELUGA = ModRegistries.ENTITY_TYPES.register("beluga",
            () -> EntityType.Builder.of(BelugaEntity::new, MobCategory.WATER_CREATURE).sized(1.2F, 1.05F).eyeHeight(0.6F).clientTrackingRange(10).build("beluga"));
    public static final DeferredHolder<EntityType<?>, EntityType<ArcticHareEntity>> ARCTIC_HARE = ModRegistries.ENTITY_TYPES.register("arctic_hare",
            () -> EntityType.Builder.of(ArcticHareEntity::new, MobCategory.CREATURE).sized(0.6F, 0.65F).eyeHeight(0.55F).clientTrackingRange(8).build("arctic_hare"));
    public static final DeferredHolder<EntityType<?>, EntityType<SnowyOwlEntity>> SNOWY_OWL = ModRegistries.ENTITY_TYPES.register("snowy_owl",
            () -> EntityType.Builder.of(SnowyOwlEntity::new, MobCategory.CREATURE).sized(0.55F, 0.85F).eyeHeight(0.7F).clientTrackingRange(10).build("snowy_owl"));

    public static final DeferredItem<DeferredSpawnEggItem> WALRUS_SPAWN_EGG = egg("walrus", WALRUS, 0x8C6A54, 0xF3EBD8);
    public static final DeferredItem<DeferredSpawnEggItem> NARWHAL_SPAWN_EGG = egg("narwhal", NARWHAL, 0x6E7A86, 0xE9E2CF);
    public static final DeferredItem<DeferredSpawnEggItem> BELUGA_SPAWN_EGG = egg("beluga", BELUGA, 0xF1F5F6, 0xBFD0D8);
    public static final DeferredItem<DeferredSpawnEggItem> ARCTIC_HARE_SPAWN_EGG = egg("arctic_hare", ARCTIC_HARE, 0xF7F7F4, 0x2A2523);
    public static final DeferredItem<DeferredSpawnEggItem> SNOWY_OWL_SPAWN_EGG = egg("snowy_owl", SNOWY_OWL, 0xFAFAF7, 0xF2C230);

    // --- What they leave, and what's put out for them

    /** The end of a narwhal's tusk, knocked off by another's. It grows on. */
    public static final DeferredItem<Item> TUSK_TIP = ModRegistries.ITEMS.registerSimpleItem("narwhal_tusk_tip", new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<AlicornCupItem> ALICORN_CUP = ModRegistries.ITEMS.register("alicorn_cup",
            () -> new AlicornCupItem(false, new Item.Properties().durability(AlicornCupItem.USES).rarity(Rarity.RARE)));
    public static final DeferredItem<AlicornCupItem> ALICORN_CUP_OF_WATER = ModRegistries.ITEMS.register("alicorn_cup_of_water",
            () -> new AlicornCupItem(true, new Item.Properties().durability(AlicornCupItem.USES).rarity(Rarity.RARE)));

    public static final DeferredBlock<OwlHummockBlock> OWL_HUMMOCK = ModRegistries.BLOCKS.register("owl_hummock",
            () -> new OwlHummockBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_GREEN).strength(0.6F).sound(SoundType.MOSS_CARPET).noOcclusion()));
    public static final DeferredItem<BlockItem> OWL_HUMMOCK_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(OWL_HUMMOCK);
    public static final DeferredHolder<PoiType, PoiType> HUMMOCK_POI = ModRegistries.POI_TYPES.register("owl_hummock",
            () -> new PoiType(ImmutableSet.copyOf(OWL_HUMMOCK.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(WALRUS_SPAWN_EGG, NARWHAL_SPAWN_EGG, BELUGA_SPAWN_EGG, ARCTIC_HARE_SPAWN_EGG,
            SNOWY_OWL_SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(TUSK_TIP, ALICORN_CUP, ALICORN_CUP_OF_WATER, OWL_HUMMOCK_ITEM);

    // --- Tags and loot

    /** What a walrus eats: shellfish, and fish at a pinch. */
    public static final TagKey<Item> WALRUS_FOOD = ItemTags.create(ReikosFarming.id("walrus_food"));
    public static final TagKey<Item> HARE_FOOD = ItemTags.create(ReikosFarming.id("arctic_hare_food"));
    public static final TagKey<Item> OWL_FOOD = ItemTags.create(ReikosFarming.id("snowy_owl_food"));
    /** The soft bottom a walrus digs for shellfish in. */
    public static final TagKey<Block> WALRUS_DIGS = BlockTags.create(ReikosFarming.id("walrus_digs"));
    /** The ground arctic hares and snowy owls live on. */
    public static final TagKey<Block> SNOWFIELD = BlockTags.create(ReikosFarming.id("arctic_animals_spawn_on"));
    /** What an arctic hare runs from. */
    public static final TagKey<EntityType<?>> HARE_THREATS = entities("arctic_hare_threats");
    /** What a snowy owl hunts: mice. */
    public static final TagKey<EntityType<?>> OWL_PREY = entities("snowy_owl_prey");
    public static final TagKey<Biome> WALRUSES_SPAWN_IN = biomes("spawns_walruses");
    public static final TagKey<Biome> HARES_SPAWN_IN = biomes("spawns_arctic_hares");
    public static final TagKey<Biome> OWLS_SPAWN_IN = biomes("spawns_snowy_owls");

    /** What a walrus digs up and lets go of. */
    public static final ResourceKey<LootTable> WALRUS_DIG_LOOT = loot("gameplay/walrus_dig");
    /** What an arctic hare digs up out of the snow. */
    public static final ResourceKey<LootTable> HARE_DIG_LOOT = loot("gameplay/arctic_hare_dig");

    public static final SeaLife.Species NARWHALS = new SeaLife.Species(NARWHAL, biomes("spawns_narwhals"), 6, 3, SeaBaitEntity.Kind.CHUM);
    public static final SeaLife.Species BELUGAS = new SeaLife.Species(BELUGA, biomes("spawns_belugas"), 5, 3, SeaBaitEntity.Kind.CHUM);

    private ArcticLife() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static TagKey<Biome> biomes(String name) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id(name));
    }

    private static TagKey<EntityType<?>> entities(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id(name));
    }

    private static ResourceKey<LootTable> loot(String name) {
        return ResourceKey.create(Registries.LOOT_TABLE, ReikosFarming.id(name));
    }

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, Supplier<? extends EntityType<? extends Mob>> type, int back, int spots) {
        return ModRegistries.ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    // --- Config

    public static boolean breaksIce() {
        return Config.SPEC.isLoaded() ? Config.ARCTIC_ANIMALS_BREAK_ICE.get() : Config.ARCTIC_ANIMALS_BREAK_ICE.getDefault();
    }

    public static double tuskChance() {
        return Config.SPEC.isLoaded() ? Config.NARWHAL_TUSK_CHANCE.get() : Config.NARWHAL_TUSK_CHANCE.getDefault();
    }

    public static boolean belugasFetch() {
        return Config.SPEC.isLoaded() ? Config.BELUGAS_FETCH.get() : Config.BELUGAS_FETCH.getDefault();
    }

    public static boolean walrusesFight() {
        return Config.SPEC.isLoaded() ? Config.WALRUSES_FIGHT.get() : Config.WALRUSES_FIGHT.getDefault();
    }

    public static double walrusShareChance() {
        return Config.SPEC.isLoaded() ? Config.WALRUS_SHARE_CHANCE.get() : Config.WALRUS_SHARE_CHANCE.getDefault();
    }

    public static int hareMoultTime() {
        return Config.SPEC.isLoaded() ? Config.ARCTIC_HARE_MOULT_TIME.get() : Config.ARCTIC_HARE_MOULT_TIME.getDefault();
    }

    public static double hareFindChance() {
        return Config.SPEC.isLoaded() ? Config.ARCTIC_HARE_FIND_CHANCE.get() : Config.ARCTIC_HARE_FIND_CHANCE.getDefault();
    }

    public static double owlArrivalChance() {
        return Config.SPEC.isLoaded() ? Config.SNOWY_OWL_ARRIVAL_CHANCE.get() : Config.SNOWY_OWL_ARRIVAL_CHANCE.getDefault();
    }

    public static double owlEggChance() {
        return Config.SPEC.isLoaded() ? Config.SNOWY_OWL_EGG_CHANCE.get() : Config.SNOWY_OWL_EGG_CHANCE.getDefault();
    }

    public static double owlPelletChance() {
        return Config.SPEC.isLoaded() ? Config.SNOWY_OWL_PELLET_CHANCE.get() : Config.SNOWY_OWL_PELLET_CHANCE.getDefault();
    }

    public static int owlGuardRadius() {
        return Config.SPEC.isLoaded() ? Config.SNOWY_OWL_GUARD_RADIUS.get() : Config.SNOWY_OWL_GUARD_RADIUS.getDefault();
    }

    // --- The ice

    /** {@code by} breaks the ice at {@code pos}, if that's what it is and it may. Only the sea's own ice: not packed ice, nor blue. */
    public static boolean breakIce(ServerLevel level, BlockPos pos, Entity by) {
        if (!breaksIce() || !level.getBlockState(pos).is(Blocks.ICE) || !EventHooks.canEntityGrief(level, by)) {
            return false;
        }
        level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.GLASS_BREAK, SoundSource.NEUTRAL, 0.8F, 0.7F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()), pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                20, 0.4, 0.1, 0.4, 0.1);
        return true;
    }

    /** {@code by} comes up under the ice and breaks a hole in it wide enough for the whole of it. Returns how many blocks of ice went. */
    public static int breakIceOver(ServerLevel level, Entity by) {
        AABB body = by.getBoundingBox();
        double lid = body.maxY + 0.3;
        int broken = 0;
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(body.minX - 0.1, lid, body.minZ - 0.1), BlockPos.containing(body.maxX + 0.1, lid, body.maxZ + 0.1))) {
            if (breakIce(level, pos.immutable(), by)) {
                broken++;
            }
        }
        return broken;
    }

    /** Whether {@code animal} has something right over it that it can't swim through. */
    public static boolean isLidded(Entity animal) {
        return !animal.level().noCollision(animal, animal.getBoundingBox().move(0.0, 0.3, 0.0));
    }

    // --- What they dig up

    /** One roll of {@code table}, where {@code finder} is. */
    public static List<ItemStack> forage(ServerLevel level, Entity finder, ResourceKey<LootTable> table) {
        return level.getServer().reloadableRegistries().getLootTable(table).getRandomItems(new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, finder.position())
                .withParameter(LootContextParams.THIS_ENTITY, finder)
                .create(LootContextParamSets.GIFT));
    }

    // --- Owls and mice

    /** What {@code prey} looks like from an owl's bill: a tuft of fur. */
    static ItemStack asCarried(LivingEntity prey) {
        return new ItemStack(RabbitHutches.RABBIT_FUR.get());
    }

    /** Whether snowy owls live on a hummock within {@code snowyOwlGuardRadius} blocks of {@code pos}. */
    public static boolean owlsNear(Level level, BlockPos pos) {
        int radius = owlGuardRadius();
        if (radius <= 0 || !(level instanceof ServerLevel server)) {
            return false;
        }
        for (BlockPos hummock : Shores.blocksNear(server, HUMMOCK_POI.getKey(), pos, radius)) {
            if (!OwlHummockBlock.residents(server, hummock).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** Whether no mouse ({@link MouseEntity}) would dare move in at {@code pos} now: snowy owls watch over it, and it's day. */
    public static boolean owlsWatchOver(ServerLevel level, BlockPos pos) {
        return !level.isNight() && owlsNear(level, pos);
    }

    /** Once a minute by day, a pair of owls may come to each empty hummock near a player; and once a morning the nests are seen to. */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % CHECK_INTERVAL != 0 || level.isNight()) {
            return;
        }
        RandomSource random = level.getRandom();
        boolean morning = level.getDayTime() % 24000L < CHECK_INTERVAL;
        Shores.eachNearPlayers(level, HUMMOCK_POI.getKey(), CHECK_REACH, hummock -> {
            if (morning) {
                OwlHummockBlock.morning(level, hummock, random);
            }
            if (random.nextDouble() < owlArrivalChance() && OwlHummockBlock.isGoodSpot(level, hummock)) {
                owlsArrive(level, hummock, random);
            }
        });
    }

    /** A pair of wild snowy owls flies in to the hummock at {@code hummock}, if no one lives there. Returns them. */
    public static List<SnowyOwlEntity> owlsArrive(ServerLevel level, BlockPos hummock, RandomSource random) {
        List<SnowyOwlEntity> pair = new ArrayList<>();
        if (!OwlHummockBlock.residents(level, hummock).isEmpty()) {
            return pair;
        }
        SpawnGroupData group = null;
        for (int i = 0; i < OwlHummockBlock.MAX_OWLS; i++) {
            SnowyOwlEntity owl = SNOWY_OWL.get().create(level);
            if (owl == null) {
                break;
            }
            group = Shorebirds.flyIn(level, owl, OwlHummockBlock.top(hummock).add(i * 1.2, i == 0 ? 0.0 : -OwlHummockBlock.HEIGHT, 0.0), group, random);
            if (group == null) {
                break;
            }
            owl.setMale(i == 1);
            owl.setHome(hummock);
            owl.setPersistenceRequired();
            pair.add(owl);
        }
        return pair;
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        SeaLife.addSpecies(NARWHALS);
        SeaLife.addSpecies(BELUGAS);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(WALRUS.get(), WalrusEntity.createAttributes().build());
            event.put(NARWHAL.get(), NarwhalEntity.createAttributes().build());
            event.put(BELUGA.get(), BelugaEntity.createAttributes().build());
            event.put(ARCTIC_HARE.get(), ArcticHareEntity.createAttributes().build());
            event.put(SNOWY_OWL.get(), SnowyOwlEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            event.register(WALRUS.get(), Shores.ON_SHORE, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WalrusEntity::checkWalrusSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(NARWHAL.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.OCEAN_FLOOR, SeaAnimal::checkSeaSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(BELUGA.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.OCEAN_FLOOR, SeaAnimal::checkSeaSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(ARCTIC_HARE.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ArcticHareEntity::checkHareSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(SNOWY_OWL.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, SnowyOwlEntity::checkOwlSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
        });
        NeoForge.EVENT_BUS.addListener(ArcticLife::onLevelTick);
    }
}
