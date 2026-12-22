package io.github.reiko45.reikosfarming.shorebird;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.shellfish.Shellfish;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;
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
 * The birds of the shore: seagulls ({@link SeagullEntity}), pelicans ({@link PelicanEntity}), puffins ({@link PuffinEntity}) and
 * flamingos ({@link FlamingoEntity}).
 *
 * <ul>
 *   <li>Seagulls steal food ({@code gullsStealFood}); a {@link HawkKiteBlock Hawk Kite} keeps them off, and they crack shellfish for
 *       whoever gives them some.</li>
 *   <li>A pelican comes to live on a {@link DockPilingBlock Dock Piling} ({@code pelicanArrivalChance}) and shares its catch.</li>
 *   <li>A pair of puffins comes to a {@link PuffinBurrowBlock Puffin Burrow} ({@code puffinArrivalChance}) and greens the ground
 *       round it every morning.</li>
 *   <li>A flock of flamingos comes to the shallows by a {@link LawnFlamingoBlock Lawn Flamingo} ({@code flamingoArrivalChance}), and
 *       sheds Flamingo Feathers.</li>
 * </ul>
 */
public final class Shorebirds {
    /** How often birds may come to what's been put out for them, in ticks, and how far round each player that's looked over. */
    public static final int CHECK_INTERVAL = 1200;
    public static final int CHECK_REACH = 48;
    /** How far off they fly in from, in blocks, and how high up. */
    public static final int ARRIVE_NEAR = 14;
    public static final int ARRIVE_FAR = 24;
    public static final double ARRIVE_HEIGHT = 10.0;
    /** How warm it has to be for flamingos: plains and up. */
    public static final float FLAMINGO_WARMTH = 0.7F;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A gull's long keening cry. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GULL_CALL = sound("entity.seagull.call");
    /** A run of short, laughing cries: what you hear when it has your lunch. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GULL_LAUGH = sound("entity.seagull.laugh");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELL_CRACK = sound("entity.seagull.shell_crack");
    public static final DeferredHolder<SoundEvent, SoundEvent> PELICAN_GRUNT = sound("entity.pelican.grunt");
    /** A big bill clapping shut, with water running out of it. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PELICAN_SCOOP = sound("entity.pelican.scoop");
    /** A puffin's low creaking growl. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PUFFIN_GROWL = sound("entity.puffin.growl");
    public static final DeferredHolder<SoundEvent, SoundEvent> BILL_CLACK = sound("entity.puffin.bill_clack");
    /** A flamingo's goose-like honk. */
    public static final DeferredHolder<SoundEvent, SoundEvent> FLAMINGO_HONK = sound("entity.flamingo.honk");
    /** A bill sifting water. */
    public static final DeferredHolder<SoundEvent, SoundEvent> DABBLE = sound("entity.flamingo.dabble");
    /** A puffling's or a flamingo chick's peep. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CHICK = sound("entity.shorebird.chick");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.shorebird.hurt");

    // --- The birds

    public static final DeferredHolder<EntityType<?>, EntityType<SeagullEntity>> SEAGULL = ModRegistries.ENTITY_TYPES.register("seagull",
            () -> EntityType.Builder.of(SeagullEntity::new, MobCategory.CREATURE).sized(0.5F, 0.6F).eyeHeight(0.5F).clientTrackingRange(10).build("seagull"));
    public static final DeferredHolder<EntityType<?>, EntityType<PelicanEntity>> PELICAN = ModRegistries.ENTITY_TYPES.register("pelican",
            () -> EntityType.Builder.of(PelicanEntity::new, MobCategory.CREATURE).sized(0.7F, 1.1F).eyeHeight(0.95F).clientTrackingRange(10).build("pelican"));
    public static final DeferredHolder<EntityType<?>, EntityType<PuffinEntity>> PUFFIN = ModRegistries.ENTITY_TYPES.register("puffin",
            () -> EntityType.Builder.of(PuffinEntity::new, MobCategory.CREATURE).sized(0.4F, 0.65F).eyeHeight(0.52F).clientTrackingRange(10).build("puffin"));
    public static final DeferredHolder<EntityType<?>, EntityType<FlamingoEntity>> FLAMINGO = ModRegistries.ENTITY_TYPES.register("flamingo",
            () -> EntityType.Builder.of(FlamingoEntity::new, MobCategory.CREATURE).sized(0.6F, 1.9F).eyeHeight(1.75F).clientTrackingRange(10).build("flamingo"));

    public static final DeferredItem<DeferredSpawnEggItem> SEAGULL_SPAWN_EGG = egg("seagull", SEAGULL, 0xF7F8F6, 0xA9B3BD);
    public static final DeferredItem<DeferredSpawnEggItem> PELICAN_SPAWN_EGG = egg("pelican", PELICAN, 0x75695F, 0xF0A03A);
    public static final DeferredItem<DeferredSpawnEggItem> PUFFIN_SPAWN_EGG = egg("puffin", PUFFIN, 0x17181C, 0xF0651F);
    public static final DeferredItem<DeferredSpawnEggItem> FLAMINGO_SPAWN_EGG = egg("flamingo", FLAMINGO, 0xF3A9AB, 0xE84F59);

    // --- What's put out for them, and what they leave

    public static final DeferredBlock<HawkKiteBlock> KITE = ModRegistries.BLOCKS.register("hawk_kite", () -> new HawkKiteBlock(post(MapColor.COLOR_BROWN)));
    public static final DeferredBlock<DockPilingBlock> PILING = ModRegistries.BLOCKS.register("dock_piling",
            () -> new DockPilingBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.8F).sound(SoundType.WOOD).noOcclusion()));
    public static final DeferredBlock<PuffinBurrowBlock> BURROW = ModRegistries.BLOCKS.register("puffin_burrow",
            () -> new PuffinBurrowBlock(BlockBehaviour.Properties.of().mapColor(MapColor.GRASS).strength(0.7F).sound(SoundType.GRASS).noOcclusion()));
    public static final DeferredBlock<LawnFlamingoBlock> LAWN_FLAMINGO = ModRegistries.BLOCKS.register("lawn_flamingo",
            () -> new LawnFlamingoBlock(post(MapColor.COLOR_PINK).sound(SoundType.CANDLE)));

    public static final DeferredItem<BlockItem> KITE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(KITE);
    public static final DeferredItem<BlockItem> PILING_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(PILING);
    public static final DeferredItem<BlockItem> BURROW_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(BURROW);
    public static final DeferredItem<BlockItem> LAWN_FLAMINGO_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(LAWN_FLAMINGO);
    /** As good as any feather, and it makes pink dye. */
    public static final DeferredItem<Item> FLAMINGO_FEATHER = ModRegistries.ITEMS.registerSimpleItem("flamingo_feather", new Item.Properties());

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HawkKiteBlockEntity>> KITE_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("hawk_kite", () -> BlockEntityType.Builder.of(HawkKiteBlockEntity::new, KITE.get()).build(null));

    public static final DeferredHolder<PoiType, PoiType> KITE_POI = poi("hawk_kite", KITE::get);
    public static final DeferredHolder<PoiType, PoiType> PILING_POI = ModRegistries.POI_TYPES.register("dock_piling",
            () -> new PoiType(PILING.get().getStateDefinition().getPossibleStates().stream().filter(state -> state.getValue(DockPilingBlock.TOP))
                    .collect(ImmutableSet.toImmutableSet()), 0, 1));
    public static final DeferredHolder<PoiType, PoiType> BURROW_POI = poi("puffin_burrow", BURROW::get);
    public static final DeferredHolder<PoiType, PoiType> LAWN_FLAMINGO_POI = poi("lawn_flamingo", LAWN_FLAMINGO::get);

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SEAGULL_SPAWN_EGG, PELICAN_SPAWN_EGG, PUFFIN_SPAWN_EGG, FLAMINGO_SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(KITE_ITEM, PILING_ITEM, BURROW_ITEM, LAWN_FLAMINGO_ITEM, FLAMINGO_FEATHER);

    // --- Tags

    /** What a seagull will take from your hand, follow and breed on: fish and bread. */
    public static final TagKey<Item> GULL_FOOD = ItemTags.create(ReikosFarming.id("seagull_food"));
    /** Food a seagull won't steal, though you could eat it. */
    public static final TagKey<Item> GULLS_LEAVE = ItemTags.create(ReikosFarming.id("seagulls_leave"));
    public static final TagKey<Biome> GULLS_SPAWN_IN = biomes("spawns_seagulls");
    public static final TagKey<Biome> PELICANS_SPAWN_IN = biomes("spawns_pelicans");
    public static final TagKey<Biome> PUFFINS_SPAWN_IN = biomes("spawns_puffins");
    public static final TagKey<Biome> FLAMINGOS_SPAWN_IN = biomes("spawns_flamingos");

    private Shorebirds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static TagKey<Biome> biomes(String name) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id(name));
    }

    private static BlockBehaviour.Properties post(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(0.5F).sound(SoundType.WOOD).noOcclusion().pushReaction(PushReaction.DESTROY);
    }

    private static DeferredHolder<PoiType, PoiType> poi(String name, Supplier<? extends net.minecraft.world.level.block.Block> block) {
        return ModRegistries.POI_TYPES.register(name, () -> new PoiType(ImmutableSet.copyOf(block.get().getStateDefinition().getPossibleStates()), 0, 1));
    }

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, Supplier<? extends EntityType<? extends ShoreBird>> type, int back, int spots) {
        return ModRegistries.ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    // --- Config

    public static boolean gullsStealFood() {
        return Config.SPEC.isLoaded() ? Config.GULLS_STEAL_FOOD.get() : Config.GULLS_STEAL_FOOD.getDefault();
    }

    public static int kiteRadius() {
        return Config.SPEC.isLoaded() ? Config.HAWK_KITE_RADIUS.get() : Config.HAWK_KITE_RADIUS.getDefault();
    }

    public static double pearlChance() {
        return Config.SPEC.isLoaded() ? Config.GULL_PEARL_CHANCE.get() : Config.GULL_PEARL_CHANCE.getDefault();
    }

    public static double pelicanArrivalChance() {
        return Config.SPEC.isLoaded() ? Config.PELICAN_ARRIVAL_CHANCE.get() : Config.PELICAN_ARRIVAL_CHANCE.getDefault();
    }

    public static double puffinArrivalChance() {
        return Config.SPEC.isLoaded() ? Config.PUFFIN_ARRIVAL_CHANCE.get() : Config.PUFFIN_ARRIVAL_CHANCE.getDefault();
    }

    public static double puffinGreenChance() {
        return Config.SPEC.isLoaded() ? Config.PUFFIN_GREEN_CHANCE.get() : Config.PUFFIN_GREEN_CHANCE.getDefault();
    }

    public static double puffinEggChance() {
        return Config.SPEC.isLoaded() ? Config.PUFFIN_EGG_CHANCE.get() : Config.PUFFIN_EGG_CHANCE.getDefault();
    }

    public static double flamingoArrivalChance() {
        return Config.SPEC.isLoaded() ? Config.FLAMINGO_ARRIVAL_CHANCE.get() : Config.FLAMINGO_ARRIVAL_CHANCE.getDefault();
    }

    public static double featherChance() {
        return Config.SPEC.isLoaded() ? Config.FLAMINGO_FEATHER_CHANCE.get() : Config.FLAMINGO_FEATHER_CHANCE.getDefault();
    }

    // --- Kites and shells

    /** Whether there's a Hawk Kite within {@code hawkKiteRadius} blocks of {@code pos}. */
    public static boolean isKiteNear(ServerLevel level, BlockPos pos) {
        return !Shores.blocksNear(level, KITE_POI.getKey(), pos, kiteRadius()).isEmpty();
    }

    /** Whether a gull would take {@code stack} up and drop it to crack it: a live oyster or mussel. */
    public static boolean isShellfish(ItemStack stack) {
        return stack.is(Shellfish.OYSTER.get()) || stack.is(Shellfish.MUSSEL.get());
    }

    // --- Coming to what's been put out for them

    /** Once a minute by day, birds may come to each empty home near a player; and once each morning the puffins' burrows are seen to. */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % CHECK_INTERVAL != 0 || level.isNight()) {
            return;
        }
        RandomSource random = level.getRandom();
        boolean morning = level.getDayTime() % 24000L < CHECK_INTERVAL;
        Shores.eachNearPlayers(level, PILING_POI.getKey(), CHECK_REACH, piling -> {
            if (random.nextDouble() < pelicanArrivalChance() && DockPilingBlock.isGoodSpot(level, piling)) {
                pelicanArrives(level, piling, random);
            }
        });
        Shores.eachNearPlayers(level, BURROW_POI.getKey(), CHECK_REACH, burrow -> {
            if (morning) {
                PuffinBurrowBlock.morning(level, burrow, random);
            }
            if (random.nextDouble() < puffinArrivalChance() && PuffinBurrowBlock.isGoodSpot(level, burrow)) {
                puffinsArrive(level, burrow, random);
            }
        });
        Shores.eachNearPlayers(level, LAWN_FLAMINGO_POI.getKey(), CHECK_REACH, lawn -> {
            if (random.nextDouble() < flamingoArrivalChance() && LawnFlamingoBlock.isWarm(level, lawn)
                    && LawnFlamingoBlock.shallows(level, lawn) >= LawnFlamingoBlock.WATER_NEEDED) {
                flamingosArrive(level, lawn, random);
            }
        });
    }

    /** A wild pelican flies in to the piling at {@code piling}, if it's free. Returns it, or null. */
    @Nullable
    public static PelicanEntity pelicanArrives(ServerLevel level, BlockPos piling, RandomSource random) {
        if (!DockPilingBlock.residents(level, piling).isEmpty()) {
            return null;
        }
        PelicanEntity pelican = PELICAN.get().create(level);
        if (pelican == null || flyIn(level, pelican, Vec3.atBottomCenterOf(piling.above()), null, random) == null) {
            return null;
        }
        pelican.setHome(piling);
        return pelican;
    }

    /** A pair of wild puffins flies in to the burrow at {@code burrow}, if no one lives there. Returns them. */
    public static List<PuffinEntity> puffinsArrive(ServerLevel level, BlockPos burrow, RandomSource random) {
        List<PuffinEntity> pair = new ArrayList<>();
        if (!PuffinBurrowBlock.residents(level, burrow).isEmpty()) {
            return pair;
        }
        SpawnGroupData group = null;
        for (int i = 0; i < PuffinBurrowBlock.MAX_PUFFINS; i++) {
            PuffinEntity puffin = PUFFIN.get().create(level);
            if (puffin == null) {
                break;
            }
            group = flyIn(level, puffin, PuffinBurrowBlock.door(burrow, level.getBlockState(burrow), i), group, random);
            if (group == null) {
                break;
            }
            puffin.setHome(burrow);
            pair.add(puffin);
        }
        return pair;
    }

    /** A flock of wild flamingos flies in to the shallows by the Lawn Flamingo at {@code lawn}, if there's none about. Returns them. */
    public static List<FlamingoEntity> flamingosArrive(ServerLevel level, BlockPos lawn, RandomSource random) {
        List<FlamingoEntity> flock = new ArrayList<>();
        if (!LawnFlamingoBlock.flock(level, lawn).isEmpty()) {
            return flock;
        }
        SpawnGroupData group = null;
        for (int i = 0; i < LawnFlamingoBlock.FLOCK; i++) {
            BlockPos spot = Shores.nearest(level, lawn, LawnFlamingoBlock.WATER_REACH, 4, pos -> Shores.isWater(level, pos)
                    && FlamingoEntity.isWading(level, pos) && random.nextInt(5) == 0);
            FlamingoEntity flamingo = FLAMINGO.get().create(level);
            if (spot == null || flamingo == null) {
                continue;
            }
            group = flyIn(level, flamingo, Vec3.atBottomCenterOf(spot), group, random);
            if (group == null) {
                break;
            }
            flock.add(flamingo);
        }
        return flock;
    }

    /** {@code bird} comes flying in from {@value #ARRIVE_NEAR} to {@value #ARRIVE_FAR} blocks off to land at {@code to}. Null if it can't. */
    @Nullable
    private static SpawnGroupData flyIn(ServerLevel level, ShoreBird bird, Vec3 to, @Nullable SpawnGroupData group, RandomSource random) {
        for (int tries = 0; tries < 20; tries++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            double distance = Mth.lerp(random.nextDouble(), ARRIVE_NEAR, ARRIVE_FAR) * (tries < 10 ? 1.0 : 0.4);
            bird.moveTo(to.x + Mth.cos(angle) * distance, to.y + ARRIVE_HEIGHT * (tries < 14 ? 1.0 : 0.3), to.z + Mth.sin(angle) * distance, angle * Mth.RAD_TO_DEG + 90.0F, 0.0F);
            if (!level.isPositionEntityTicking(bird.blockPosition()) || !level.noCollision(bird) || !level.canSeeSky(bird.blockPosition())) {
                continue;
            }
            SpawnGroupData next = bird.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(to)), MobSpawnType.EVENT, group);
            bird.setBaby(false);
            level.addFreshEntity(bird);
            bird.flyTo(to, 1.0);
            return next;
        }
        bird.discard();
        return null;
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(SEAGULL.get(), ShoreBird.createAttributes(8.0, 0.22).build());
            event.put(PELICAN.get(), ShoreBird.createAttributes(14.0, 0.19).build());
            event.put(PUFFIN.get(), ShoreBird.createAttributes(6.0, 0.2).build());
            event.put(FLAMINGO.get(), ShoreBird.createAttributes(12.0, 0.2).build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            placement(event, SEAGULL.get());
            placement(event, PELICAN.get());
            placement(event, PUFFIN.get());
            placement(event, FLAMINGO.get());
        });
        NeoForge.EVENT_BUS.addListener(Shorebirds::onLevelTick);
    }

    private static <T extends ShoreBird> void placement(RegisterSpawnPlacementsEvent event, EntityType<T> type) {
        event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ShoreBird::checkShoreBirdSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
