package io.github.reiko45.reikosfarming.island;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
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
 * Tropical islands ({@link TropicalIslandStructure}) out in the warm seas, and the animals that live there and nowhere else: giant tortoises
 * ({@link GiantTortoiseEntity}), coconut crabs ({@link CoconutCrabEntity}), blue-footed boobies ({@link BoobyEntity}) and frigatebirds
 * ({@link FrigatebirdEntity}). What grows there is in {@link CoconutPalms}.
 *
 * <ul>
 *   <li>Giant tortoises get older ({@code giantTortoiseYearsPerDay}) and bigger, sow what they've eaten ({@code giantTortoiseSeedChance}),
 *       and carry whoever they know.</li>
 *   <li>Coconut crabs come to palms by the sea ({@code coconutCrabArrivalChance}), make off with your things
 *       ({@code coconutCrabsTakeThings}), and tidy up once tame ({@code coconutCrabTidyRadius}).</li>
 *   <li>Blue-footed boobies dance, give presents ({@code boobyPresentChance}), and nest in rings of guano ({@code boobyGuanoChance}).</li>
 *   <li>Frigatebirds rob the others ({@code frigatebirdsRob}), keep gulls away ({@code frigatebirdGullRadius}), and show sailors the way to
 *       land ({@code frigatebirdsLeadToIslands}, {@code frigatebirdVisitChance}).</li>
 * </ul>
 */
public final class Islands {
    /** How often a frigatebird may pass over someone at sea, in ticks. */
    public static final int VISIT_INTERVAL = 1200;
    /** How far round the nearest island is looked for, in steps of the grid they're spread out on. */
    private static final int ISLAND_SEARCH = 3;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> TORTOISE_GROAN = sound("entity.giant_tortoise.groan");
    /** The air going out of it as it pulls its head in. */
    public static final DeferredHolder<SoundEvent, SoundEvent> TORTOISE_HISS = sound("entity.giant_tortoise.hiss");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAB_CLICK = sound("entity.coconut_crab.click");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAB_CRACK = sound("entity.coconut_crab.crack");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAB_HURT = sound("entity.coconut_crab.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOOBY_WHISTLE = sound("entity.booby.whistle");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOOBY_HONK = sound("entity.booby.honk");
    public static final DeferredHolder<SoundEvent, SoundEvent> FRIGATEBIRD_RATTLE = sound("entity.frigatebird.rattle");
    /** The bill drumming on the balloon. */
    public static final DeferredHolder<SoundEvent, SoundEvent> FRIGATEBIRD_DRUM = sound("entity.frigatebird.drum");

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<GiantTortoiseEntity>> GIANT_TORTOISE = ModRegistries.ENTITY_TYPES.register("giant_tortoise",
            () -> EntityType.Builder.of(GiantTortoiseEntity::new, MobCategory.CREATURE).sized(1.35F, 1.2F).eyeHeight(0.9F).passengerAttachments(1.12F)
                    .clientTrackingRange(10).build("giant_tortoise"));
    public static final DeferredHolder<EntityType<?>, EntityType<CoconutCrabEntity>> COCONUT_CRAB = ModRegistries.ENTITY_TYPES.register("coconut_crab",
            () -> EntityType.Builder.of(CoconutCrabEntity::new, MobCategory.CREATURE).sized(0.85F, 0.5F).eyeHeight(0.35F).clientTrackingRange(10)
                    .updateInterval(2).build("coconut_crab"));
    public static final DeferredHolder<EntityType<?>, EntityType<BoobyEntity>> BOOBY = ModRegistries.ENTITY_TYPES.register("blue_footed_booby",
            () -> EntityType.Builder.of(BoobyEntity::new, MobCategory.CREATURE).sized(0.6F, 0.85F).eyeHeight(0.75F).clientTrackingRange(10)
                    .updateInterval(2).build("blue_footed_booby"));
    public static final DeferredHolder<EntityType<?>, EntityType<FrigatebirdEntity>> FRIGATEBIRD = ModRegistries.ENTITY_TYPES.register("frigatebird",
            () -> EntityType.Builder.of(FrigatebirdEntity::new, MobCategory.CREATURE).sized(0.7F, 0.8F).eyeHeight(0.65F).clientTrackingRange(12)
                    .updateInterval(2).build("frigatebird"));

    public static final DeferredItem<DeferredSpawnEggItem> GIANT_TORTOISE_SPAWN_EGG = egg("giant_tortoise", GIANT_TORTOISE, 0x5C5346, 0x9A8E72);
    public static final DeferredItem<DeferredSpawnEggItem> COCONUT_CRAB_SPAWN_EGG = egg("coconut_crab", COCONUT_CRAB, 0x3B4C7E, 0xC65A3A);
    public static final DeferredItem<DeferredSpawnEggItem> BOOBY_SPAWN_EGG = egg("blue_footed_booby", BOOBY, 0x6E5A47, 0x2FA9DC);
    public static final DeferredItem<DeferredSpawnEggItem> FRIGATEBIRD_SPAWN_EGG = egg("frigatebird", FRIGATEBIRD, 0x1E1E26, 0xD1202A);
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(GIANT_TORTOISE_SPAWN_EGG, COCONUT_CRAB_SPAWN_EGG, BOOBY_SPAWN_EGG, FRIGATEBIRD_SPAWN_EGG);

    /** A bare patch with a ring of guano round it, and eggs in it. */
    public static final DeferredBlock<BoobyNestBlock> BOOBY_NEST = ModRegistries.BLOCKS.register("booby_nest",
            () -> new BoobyNestBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.4F).randomTicks().sound(SoundType.SAND).noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> BOOBY_NEST_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(BOOBY_NEST);
    public static final DeferredItem<SeabirdGuanoItem> SEABIRD_GUANO = ModRegistries.ITEMS.register("seabird_guano", () -> new SeabirdGuanoItem(new Item.Properties()));
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(SEABIRD_GUANO, BOOBY_NEST_ITEM);

    // --- The islands

    public static final DeferredRegister<StructureType<?>> STRUCTURE_TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, ReikosFarming.MOD_ID);
    public static final DeferredRegister<StructurePieceType> STRUCTURE_PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, ReikosFarming.MOD_ID);
    public static final DeferredHolder<StructureType<?>, StructureType<TropicalIslandStructure>> ISLAND_TYPE = STRUCTURE_TYPES.register("tropical_island",
            () -> () -> TropicalIslandStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> ISLAND_PIECE = STRUCTURE_PIECES.register("tropical_island",
            () -> (StructurePieceType.ContextlessType) TropicalIslandPiece::new);
    public static final ResourceKey<Structure> TROPICAL_ISLAND = ResourceKey.create(Registries.STRUCTURE, ReikosFarming.id("tropical_island"));
    public static final ResourceKey<StructureSet> TROPICAL_ISLANDS_SET = ResourceKey.create(Registries.STRUCTURE_SET, ReikosFarming.id("tropical_islands"));
    /** What a frigatebird knows the way to. */
    public static final TagKey<Structure> TROPICAL_ISLANDS = TagKey.create(Registries.STRUCTURE, ReikosFarming.id("tropical_islands"));

    // --- Tags and loot

    public static final TagKey<Item> GIANT_TORTOISE_FOOD = ItemTags.create(ReikosFarming.id("giant_tortoise_food"));
    public static final TagKey<Item> COCONUT_CRAB_FOOD = ItemTags.create(ReikosFarming.id("coconut_crab_food"));
    /** What a wild coconut crab can't leave lying: shiny things and tools. */
    public static final TagKey<Item> COCONUT_CRAB_TREASURES = ItemTags.create(ReikosFarming.id("coconut_crab_treasures"));
    /** What a giant tortoise grazes on, and what comes up from the seeds that went through it. */
    public static final TagKey<Block> GIANT_TORTOISE_GRAZES = BlockTags.create(ReikosFarming.id("giant_tortoise_grazes"));
    public static final TagKey<Block> GIANT_TORTOISE_SOWS = BlockTags.create(ReikosFarming.id("giant_tortoise_sows"));
    /** What a tame coconut crab puts things in. */
    public static final TagKey<Block> COCONUT_CRAB_CHESTS = BlockTags.create(ReikosFarming.id("coconut_crab_chests"));
    public static final TagKey<Block> BOOBIES_NEST_ON = BlockTags.create(ReikosFarming.id("boobies_nest_on"));
    /** The birds a frigatebird robs. */
    public static final TagKey<EntityType<?>> FRIGATEBIRD_VICTIMS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("frigatebird_victims"));
    public static final TagKey<Biome> HAS_TROPICAL_ISLANDS = biomes("has_structure/tropical_island");
    /** The shores where coconut crabs come to a palm. */
    public static final TagKey<Biome> COCONUT_CRABS_COME_IN = biomes("coconut_crabs_come_in");
    /** The seas frigatebirds pass over. */
    public static final TagKey<Biome> FRIGATEBIRDS_VISIT = biomes("frigatebirds_visit");

    /** What a booby gives whoever has danced with him. */
    public static final ResourceKey<LootTable> BOOBY_PRESENT = ResourceKey.create(Registries.LOOT_TABLE, ReikosFarming.id("gameplay/booby_present"));
    /** What the robber crabs of an island have carried off over the years. */
    public static final ResourceKey<LootTable> ROBBER_CRAB_HOARD = ResourceKey.create(Registries.LOOT_TABLE, ReikosFarming.id("chests/robber_crab_hoard"));

    private Islands() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static TagKey<Biome> biomes(String name) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id(name));
    }

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, Supplier<? extends EntityType<? extends Mob>> type, int back, int spots) {
        return ModRegistries.ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    // --- Config

    public static double giantTortoiseSeedChance() {
        return Config.SPEC.isLoaded() ? Config.GIANT_TORTOISE_SEED_CHANCE.get() : Config.GIANT_TORTOISE_SEED_CHANCE.getDefault();
    }

    public static double giantTortoiseYearsPerDay() {
        return Config.SPEC.isLoaded() ? Config.GIANT_TORTOISE_YEARS_PER_DAY.get() : Config.GIANT_TORTOISE_YEARS_PER_DAY.getDefault();
    }

    public static double coconutCrabTameChance() {
        return Config.SPEC.isLoaded() ? Config.COCONUT_CRAB_TAME_CHANCE.get() : Config.COCONUT_CRAB_TAME_CHANCE.getDefault();
    }

    public static boolean coconutCrabsTakeThings() {
        return Config.SPEC.isLoaded() ? Config.COCONUT_CRABS_TAKE_THINGS.get() : Config.COCONUT_CRABS_TAKE_THINGS.getDefault();
    }

    public static int coconutCrabTidyRadius() {
        return Config.SPEC.isLoaded() ? Config.COCONUT_CRAB_TIDY_RADIUS.get() : Config.COCONUT_CRAB_TIDY_RADIUS.getDefault();
    }

    public static double coconutCrabArrivalChance() {
        return Config.SPEC.isLoaded() ? Config.COCONUT_CRAB_ARRIVAL_CHANCE.get() : Config.COCONUT_CRAB_ARRIVAL_CHANCE.getDefault();
    }

    public static double boobyPresentChance() {
        return Config.SPEC.isLoaded() ? Config.BOOBY_PRESENT_CHANCE.get() : Config.BOOBY_PRESENT_CHANCE.getDefault();
    }

    public static double boobyGuanoChance() {
        return Config.SPEC.isLoaded() ? Config.BOOBY_GUANO_CHANCE.get() : Config.BOOBY_GUANO_CHANCE.getDefault();
    }

    public static double boobyHatchChance() {
        return Config.SPEC.isLoaded() ? Config.BOOBY_HATCH_CHANCE.get() : Config.BOOBY_HATCH_CHANCE.getDefault();
    }

    public static boolean frigatebirdsRob() {
        return Config.SPEC.isLoaded() ? Config.FRIGATEBIRDS_ROB.get() : Config.FRIGATEBIRDS_ROB.getDefault();
    }

    public static int frigatebirdGullRadius() {
        return Config.SPEC.isLoaded() ? Config.FRIGATEBIRD_GULL_RADIUS.get() : Config.FRIGATEBIRD_GULL_RADIUS.getDefault();
    }

    public static boolean frigatebirdsLeadToIslands() {
        return Config.SPEC.isLoaded() ? Config.FRIGATEBIRDS_LEAD_TO_ISLANDS.get() : Config.FRIGATEBIRDS_LEAD_TO_ISLANDS.getDefault();
    }

    public static double frigatebirdVisitChance() {
        return Config.SPEC.isLoaded() ? Config.FRIGATEBIRD_VISIT_CHANCE.get() : Config.FRIGATEBIRD_VISIT_CHANCE.getDefault();
    }

    // --- What they do

    /** Whether there's a frigatebird that trusts people near enough to {@code pos} to keep gulls from stealing. */
    public static boolean keepsGullsOff(Level level, BlockPos pos) {
        int radius = frigatebirdGullRadius();
        return radius > 0 && !level.getEntitiesOfClass(FrigatebirdEntity.class, new AABB(pos).inflate(radius), bird -> bird.isAlive() && bird.isTrusting()).isEmpty();
    }

    /** The nearest tropical island to {@code pos}, or null if there's none in reach. */
    @Nullable
    public static BlockPos nearestIsland(ServerLevel level, BlockPos pos) {
        BlockPos island = level.findNearestMapStructure(TROPICAL_ISLANDS, pos, ISLAND_SEARCH, false);
        return island == null ? null : island.atY(level.getSeaLevel());
    }

    /** Whether {@code player} is out on a warm sea by day, for a frigatebird to find. */
    private static boolean isAtSea(ServerLevel level, Player player) {
        return !player.isSpectator() && level.isDay() && level.getBiome(player.blockPosition()).is(FRIGATEBIRDS_VISIT) && level.canSeeSky(player.blockPosition().above())
                && Shores.waterNear(level, player.blockPosition(), 2, 3) != null;
    }

    /** A frigatebird turns up over {@code player}, and leads them to {@code island}. Returns it, or null. */
    @Nullable
    public static FrigatebirdEntity visit(ServerLevel level, Player player, BlockPos island, RandomSource random) {
        FrigatebirdEntity bird = FRIGATEBIRD.get().create(level);
        if (bird == null) {
            return null;
        }
        double angle = random.nextDouble() * Mth.TWO_PI;
        bird.moveTo(player.getX() + Math.cos(angle) * 24.0, player.getY() + 16.0, player.getZ() + Math.sin(angle) * 24.0, random.nextFloat() * 360.0F, 0.0F);
        bird.finalizeSpawn(level, level.getCurrentDifficultyAt(bird.blockPosition()), MobSpawnType.EVENT, null);
        bird.setVisitor(true);
        bird.lead(player, island);
        level.addFreshEntity(bird);
        return bird;
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % VISIT_INTERVAL != 0 || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)
                || !frigatebirdsLeadToIslands()) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (level.random.nextDouble() < frigatebirdVisitChance() && isAtSea(level, player)
                    && level.getEntitiesOfClass(FrigatebirdEntity.class, player.getBoundingBox().inflate(80.0)).isEmpty()) {
                BlockPos island = nearestIsland(level, player.blockPosition());
                if (island != null && island.getCenter().subtract(player.position()).horizontalDistance() > FrigatebirdEntity.THERE * 1.5) {
                    visit(level, player, island, level.random);
                }
            }
        }
    }

    /** On soft ground or sand, in the light. */
    private static boolean canSpawn(EntityType<? extends Animal> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        BlockState ground = level.getBlockState(pos.below());
        return (ground.is(BlockTags.DIRT) || ground.is(BlockTags.SAND)) && (MobSpawnType.ignoresLightRequirements(spawnType) || level.getRawBrightness(pos, 0) > 8);
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        STRUCTURE_TYPES.register(modEventBus);
        STRUCTURE_PIECES.register(modEventBus);
        CoconutPalms.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(GIANT_TORTOISE.get(), GiantTortoiseEntity.createAttributes().build());
            event.put(COCONUT_CRAB.get(), CoconutCrabEntity.createAttributes().build());
            event.put(BOOBY.get(), BoobyEntity.createAttributes(10.0, 0.17).build());
            event.put(FRIGATEBIRD.get(), FrigatebirdEntity.createAttributes(10.0, 0.12).build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            for (EntityType<? extends Animal> type : List.of(GIANT_TORTOISE.get(), COCONUT_CRAB.get(), BOOBY.get(), FRIGATEBIRD.get())) {
                event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Islands::canSpawn,
                        RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
        });
        NeoForge.EVENT_BUS.addListener(Islands::onLevelTick);
    }
}
