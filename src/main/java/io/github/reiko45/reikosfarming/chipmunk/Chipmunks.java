package io.github.reiko45.reikosfarming.chipmunk;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import io.github.reiko45.reikosfarming.den.Dens;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.squirrel.Squirrels;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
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
 * Chipmunks: tiny, striped and forever carrying off seeds.
 *
 * <ul>
 *   <li>Chipmunks ({@link ChipmunkEntity}) live wild in the woods. By day one picks up the seeds and nuts it finds lying about, and
 *       rummages in the grass for more (every {@code chipmunkForageTime} ticks or so), stuffing up to
 *       {@value ChipmunkEntity#CHEEK_ROOM} of them in its cheeks, which swell up like balloons.</li>
 *   <li>With its cheeks full it runs home and stores them in the larder of its {@link ChipmunkBurrowBlock Chipmunk Burrow}. A
 *       homeless one digs itself a burrow ({@code chipmunkDigsBurrows}). Help yourself to the larder with an empty hand, or a hopper
 *       under the burrow does it for you.</li>
 *   <li>It bolts down its burrow when something scary comes near, and sleeps there at night. An empty burrow you've made draws a
 *       wild chipmunk where there are trees ({@code chipmunkArrivalChance} a minute). They breed on seeds and nuts.</li>
 * </ul>
 */
public final class Chipmunks {
    public static final int ARRIVAL_INTERVAL = 1200;
    public static final int ARRIVAL_REACH = 48;
    /** How far a homeless chipmunk looks for a burrow with room. */
    public static final int BURROW_SEARCH = 24;
    /** How far it looks for seeds lying about, and for grass to rummage in. */
    public static final int SEED_SEARCH = 10;
    /** How long seeds must have lain before it takes them, in ticks: long enough for you to pick up what you've dropped. */
    public static final int LAIN_TIME = 100;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A quick, high "chip-chip". */
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIP = sound("entity.chipmunk.chip");
    /** Seeds going into its cheeks. */
    public static final DeferredHolder<SoundEvent, SoundEvent> STUFF = sound("entity.chipmunk.stuff");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.chipmunk.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.chipmunk.death");

    public static final DeferredHolder<EntityType<?>, EntityType<ChipmunkEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("chipmunk", () -> EntityType.Builder.of(ChipmunkEntity::new, MobCategory.CREATURE)
                    .sized(0.35F, 0.35F)
                    .eyeHeight(0.25F)
                    .clientTrackingRange(8)
                    .build("chipmunk"));

    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("chipmunk_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0xA5632E, 0xF1E3C4, new Item.Properties()));

    public static final DeferredBlock<ChipmunkBurrowBlock> BURROW = ModRegistries.BLOCKS.register("chipmunk_burrow",
            () -> new ChipmunkBurrowBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIRT)
                    .strength(0.5F)
                    .sound(SoundType.ROOTED_DIRT)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> BURROW_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(BURROW);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ChipmunkBurrowBlockEntity>> BURROW_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("chipmunk_burrow",
                    () -> BlockEntityType.Builder.of(ChipmunkBurrowBlockEntity::new, BURROW.get()).build(null));
    public static final DeferredHolder<PoiType, PoiType> BURROW_POI = ModRegistries.POI_TYPES.register("chipmunk_burrow",
            () -> new PoiType(ImmutableSet.copyOf(BURROW.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(BURROW_ITEM);

    // --- Tags

    /** What chipmunks gather, store and breed on: seeds of all kinds, nuts and acorns. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("chipmunk_food"));
    /** Plants it rummages in for seeds: grasses and ferns. */
    public static final TagKey<Block> RUMMAGES_IN = BlockTags.create(ReikosFarming.id("chipmunk_rummages_in"));
    /** What sends it down its burrow: dogs, cats, foxes, wolves, ferrets, owls and the like. */
    public static final TagKey<EntityType<?>> THREATS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("chipmunk_threats"));
    /** Biomes chipmunks live wild in: the woods. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_chipmunks"));
    /** The pine and spruce woods, where they're the small, grey least chipmunks. */
    public static final TagKey<Biome> LEAST_CHIPMUNK_BIOMES = TagKey.create(Registries.BIOME, ReikosFarming.id("least_chipmunk_biomes"));

    private Chipmunks() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    // --- Config

    /** About how long it is between rummages in the grass, in ticks. */
    public static int forageTime() {
        return Config.SPEC.isLoaded() ? Config.CHIPMUNK_FORAGE_TIME.get() : Config.CHIPMUNK_FORAGE_TIME.getDefault();
    }

    public static boolean digsBurrows() {
        return Config.SPEC.isLoaded() ? Config.CHIPMUNK_DIGS_BURROWS.get() : Config.CHIPMUNK_DIGS_BURROWS.getDefault();
    }

    public static double arrivalChance() {
        return Config.SPEC.isLoaded() ? Config.CHIPMUNK_ARRIVAL_CHANCE.get() : Config.CHIPMUNK_ARRIVAL_CHANCE.getDefault();
    }

    // --- Seeds

    /**
     * What a chipmunk finds rummaging in the plant at {@code pos}: a seed the plant itself could have dropped (so other mods' seeds in
     * the grass too), or nothing this time. The plant is left standing.
     */
    public static ItemStack rummage(ServerLevel level, BlockPos pos) {
        BlockState plant = level.getBlockState(pos);
        if (!plant.is(RUMMAGES_IN)) {
            return ItemStack.EMPTY;
        }
        for (int tries = 0; tries < 8; tries++) {
            for (ItemStack drop : Block.getDrops(plant, level, pos, null)) {
                if (drop.is(FOOD)) {
                    return drop.copyWithCount(1);
                }
            }
        }
        return ItemStack.EMPTY;
    }

    // --- Burrows

    /** The burrows within {@code radius} blocks of {@code pos}, nearest first. */
    public static List<ChipmunkBurrowBlockEntity> burrowsNear(ServerLevel level, BlockPos pos, int radius) {
        return Dens.near(level, BURROW_POI.getKey(), pos, radius).stream()
                .filter(ChipmunkBurrowBlockEntity.class::isInstance).map(ChipmunkBurrowBlockEntity.class::cast).toList();
    }

    /** The nearest burrow within {@code radius} blocks of {@code pos} with room for another chipmunk, or null. */
    @Nullable
    public static DenBlockEntity burrowWithRoomNear(ServerLevel level, BlockPos pos, int radius) {
        return burrowsNear(level, pos, radius).stream().filter(burrow -> burrow.hasRoomFor(ENTITY.get())).findFirst().orElse(null);
    }

    /** Once a minute by day: a wild chipmunk may move into each empty burrow near a player. */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % ARRIVAL_INTERVAL != 0 || !level.isDay()) {
            return;
        }
        double chance = arrivalChance();
        if (chance <= 0.0) {
            return;
        }
        LongSet seen = new LongOpenHashSet();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            for (ChipmunkBurrowBlockEntity burrow : burrowsNear(level, player.blockPosition(), ARRIVAL_REACH)) {
                if (seen.add(burrow.getBlockPos().asLong()) && burrow.residentCount() == 0 && level.getRandom().nextDouble() < chance) {
                    arrive(level, burrow);
                }
            }
        }
    }

    /** A wild chipmunk moves into the empty burrow {@code burrow}: it pops up out of it. Returns it, or null if there are no trees near. */
    @Nullable
    public static ChipmunkEntity arrive(ServerLevel level, ChipmunkBurrowBlockEntity burrow) {
        BlockPos pos = burrow.getBlockPos();
        if (burrow.residentCount() > 0 || !burrow.doorIsClear(level) || !Squirrels.hasTreesNear(level, pos)) {
            return null;
        }
        ChipmunkEntity chipmunk = ENTITY.get().create(level);
        if (chipmunk == null) {
            return null;
        }
        Vec3 door = burrow.doorway();
        chipmunk.moveTo(door.x, door.y, door.z, level.getRandom().nextFloat() * 360.0F, 0.0F);
        chipmunk.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
        level.addFreshEntity(chipmunk);
        burrow.settle(chipmunk);
        return chipmunk;
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BURROW_BLOCK_ENTITY.get(), (burrow, side) -> burrow.getItemHandler());
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), ChipmunkEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        modEventBus.addListener(Chipmunks::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(Chipmunks::onLevelTick);
    }
}
