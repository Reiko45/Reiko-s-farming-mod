package io.github.reiko45.reikosfarming.penguin;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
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
 * Penguins: emperors and gentoos on the ice and snowy shores, African penguins on warm beaches.
 *
 * <ul>
 *   <li>They live in colonies ({@link PenguinEntity}): marching in line, tobogganing, fishing by day, and huddling up at night.</li>
 *   <li>A pair bred on raw fish minds an egg till it hatches ({@code penguinBroodTime}).</li>
 *   <li>A {@link PenguinNestBoxBlock Penguin Nest Box} near the sea draws in a pair now and then ({@code penguinArrivalChance} a
 *       minute). Most mornings each of them leaves {@link PenguinGuanoItem Penguin Guano} in it ({@code penguinGuanoChance}), a
 *       fertilizer for better crops.</li>
 * </ul>
 */
public final class Penguins {
    /** How often a pair may come to an empty nest box, and boxes are looked over for guano, in ticks. */
    public static final int CHECK_INTERVAL = 1200;
    /** How far round each player nest boxes are looked over. */
    public static final int CHECK_REACH = 48;
    /** How far a penguin without a nest box looks for one, and how far one with a box goes from it. */
    public static final int BOX_SEARCH = 16;
    public static final int RANGE = 32;
    /** Penguins to a nest box: a pair. */
    public static final int MAX_PENGUINS = 2;
    /** How much open water a nest box needs near it, and how near. */
    public static final int WATER_NEEDED = 8;
    public static final int WATER_REACH = 12;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** An emperor's buzzing trumpet call. */
    public static final DeferredHolder<SoundEvent, SoundEvent> TRUMPET = sound("entity.penguin.trumpet");
    /** A gentoo's or an African penguin's donkey-like bray. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BRAY = sound("entity.penguin.bray");
    /** A chick's whistling peep. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CHICK = sound("entity.penguin.chick");
    /** A flop and a long slide over the snow. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SLIDE = sound("entity.penguin.slide");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUNCH = sound("entity.penguin.munch");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.penguin.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.penguin.death");

    // --- The bird

    public static final DeferredHolder<EntityType<?>, EntityType<PenguinEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("penguin", () -> EntityType.Builder.of(PenguinEntity::new, MobCategory.CREATURE)
                    .sized(0.55F, 1.1F)
                    .eyeHeight(0.95F)
                    .immuneTo(Blocks.POWDER_SNOW)
                    .clientTrackingRange(10)
                    .build("penguin"));

    /** Black, and an emperor's gold. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("penguin_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x1E232B, 0xF2C14A, new Item.Properties()));

    // --- The nest box and the guano

    public static final DeferredBlock<PenguinNestBoxBlock> NEST_BOX = ModRegistries.BLOCKS.register("penguin_nest_box",
            () -> new PenguinNestBoxBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> NEST_BOX_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(NEST_BOX);
    public static final DeferredItem<PenguinGuanoItem> GUANO = ModRegistries.ITEMS.register("penguin_guano",
            () -> new PenguinGuanoItem(new Item.Properties()));
    /** So penguins find the nest boxes round them quickly. */
    public static final DeferredHolder<PoiType, PoiType> NEST_BOX_POI = ModRegistries.POI_TYPES.register("penguin_nest_box",
            () -> new PoiType(ImmutableSet.copyOf(NEST_BOX.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(NEST_BOX_ITEM);

    // --- Tags

    /** What a penguin toboggans over. */
    public static final TagKey<Block> SLIDES = BlockTags.create(ReikosFarming.id("penguin_slides"));
    /** Biomes emperors and gentoos live wild in: snowy beaches, icy wastes and the frozen ocean. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_penguins"));
    /** Biomes African penguins live wild in: beaches. */
    public static final TagKey<Biome> SPAWNS_AFRICAN_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_african_penguins"));

    private Penguins() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    // --- Config

    public static int broodTime() {
        return Config.SPEC.isLoaded() ? Config.PENGUIN_BROOD_TIME.get() : Config.PENGUIN_BROOD_TIME.getDefault();
    }

    public static double arrivalChance() {
        return Config.SPEC.isLoaded() ? Config.PENGUIN_ARRIVAL_CHANCE.get() : Config.PENGUIN_ARRIVAL_CHANCE.getDefault();
    }

    public static double guanoChance() {
        return Config.SPEC.isLoaded() ? Config.PENGUIN_GUANO_CHANCE.get() : Config.PENGUIN_GUANO_CHANCE.getDefault();
    }

    public static boolean isSlippery(BlockState ground) {
        return ground.is(SLIDES);
    }

    // --- Nest boxes

    /** The penguins that live at the nest box at {@code box}. */
    public static List<PenguinEntity> residents(ServerLevel level, BlockPos box) {
        return level.getEntitiesOfClass(PenguinEntity.class, new AABB(box).inflate(RANGE + 16.0),
                penguin -> penguin.isAlive() && box.equals(penguin.getHome()));
    }

    /** {@code penguin} makes its home at {@code box}, if there's room. Returns whether it did. */
    public static boolean takeIn(ServerLevel level, BlockPos box, PenguinEntity penguin) {
        List<PenguinEntity> residents = residents(level, box);
        if (residents.size() >= MAX_PENGUINS) {
            return false;
        }
        penguin.setHome(box, residents.stream().anyMatch(other -> other.getSide() == 0) ? 1 : 0);
        return true;
    }

    /** Whether wild penguins might come to the nest box at {@code box}: it's on the coast, with the water close by. */
    public static boolean isGoodSpot(ServerLevel level, BlockPos box) {
        return level.getBiome(box).is(Shores.COASTS) && Shores.openWaterNear(level, box, WATER_REACH, 5) >= WATER_NEEDED;
    }

    /** Once a minute: a pair may come to each empty nest box near a player; and once each morning the pairs leave guano in theirs. */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % CHECK_INTERVAL != 0) {
            return;
        }
        boolean morning = level.getDayTime() % 24000L < CHECK_INTERVAL;
        Shores.eachNearPlayers(level, NEST_BOX_POI.getKey(), CHECK_REACH, box -> {
            if (morning) {
                leaveGuano(level, box, level.getRandom());
            }
            if (level.getRandom().nextDouble() < arrivalChance() && isGoodSpot(level, box)) {
                arrive(level, box, level.getRandom());
            }
        });
    }

    /** Each penguin living at {@code box} leaves some guano in it, with {@code penguinGuanoChance}. Returns how much there is now. */
    public static int leaveGuano(ServerLevel level, BlockPos box, RandomSource random) {
        BlockState state = level.getBlockState(box);
        if (!state.is(NEST_BOX.get())) {
            return 0;
        }
        int before = state.getValue(PenguinNestBoxBlock.GUANO);
        int guano = before;
        for (PenguinEntity penguin : residents(level, box)) {
            if (!penguin.isBaby() && random.nextDouble() < guanoChance()) {
                guano++;
            }
        }
        guano = Math.min(guano, PenguinNestBoxBlock.MAX_GUANO);
        if (guano != before) {
            level.setBlockAndUpdate(box, state.setValue(PenguinNestBoxBlock.GUANO, guano));
        }
        return guano;
    }

    /**
     * A pair of wild penguins comes to live at the nest box at {@code box}: they come up out of the water, or along the shore, 4 to 14 blocks
     * off. Returns them: none if someone lives there already or there's nowhere for them to come from.
     */
    public static List<PenguinEntity> arrive(ServerLevel level, BlockPos box, RandomSource random) {
        List<PenguinEntity> pair = new ArrayList<>();
        if (!residents(level, box).isEmpty()) {
            return pair;
        }
        SpawnGroupData colony = null;
        for (int tries = 0; tries < 40 && pair.size() < MAX_PENGUINS; tries++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            double distance = 4.0 + random.nextDouble() * 10.0;
            int x = Mth.floor(box.getX() + 0.5 + Mth.cos(angle) * distance);
            int z = Mth.floor(box.getZ() + 0.5 + Mth.sin(angle) * distance);
            if (!level.isLoaded(new BlockPos(x, box.getY(), z))) {
                continue;
            }
            BlockPos spot = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            boolean water = Shores.isWater(level, spot.below());
            if (Math.abs(spot.getY() - box.getY()) > 5 || !water && !Shores.isShore(level, spot)) {
                continue;
            }
            PenguinEntity penguin = ENTITY.get().create(level);
            if (penguin == null) {
                return pair;
            }
            penguin.moveTo(x + 0.5, water ? spot.getY() - 0.8 : spot.getY(), z + 0.5, random.nextFloat() * 360.0F, 0.0F);
            if (!level.noCollision(penguin)) {
                penguin.discard();
                continue;
            }
            colony = penguin.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, colony);
            penguin.setBaby(false);
            level.addFreshEntity(penguin);
            penguin.setHome(box, pair.size());
            pair.add(penguin);
        }
        return pair;
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlock(Capabilities.ItemHandler.BLOCK,
                (level, pos, state, blockEntity, side) -> new PenguinNestBoxBlock.GuanoHandler(level, pos.immutable()), NEST_BOX.get());
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), PenguinEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), Shores.ON_SHORE, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        PenguinEntity::checkPenguinSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        modEventBus.addListener(Penguins::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(Penguins::onLevelTick);
    }
}
