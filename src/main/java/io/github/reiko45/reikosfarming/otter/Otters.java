package io.github.reiko45.reikosfarming.otter;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.pond.PondFishing;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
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
 * River otters: sleek, playful fishers of the rivers and lakes.
 *
 * <ul>
 *   <li>Otters ({@link OtterEntity}) live wild along rivers, by lakes and in swamps. They're about by day and curl up on the bank
 *       (by their holt, if they have one) at night.</li>
 *   <li>They fish: an otter chases down cod, salmon and tropical fish swimming wild near it (never the fish in a Fish Feeder's
 *       pond, unless {@code otterRaidFishPonds} is on), and dives for crayfish and fish where there are none
 *       ({@code otterDiveCatchChance} a dive, from loot table {@code reikosfarming:gameplay/otter_catch}). A hungry one eats its
 *       catch, floating on its back or sat on the bank; a fed one living in an {@link OtterHoltBlock Otter Holt} brings
 *       {@code otterShareChance} of its catches home and leaves them in the holt's larder for you.</li>
 *   <li>They play: sliding down the bank on their bellies into the water again and again, juggling a pebble in their paws,
 *       romping and tumbling with another otter.</li>
 *   <li>An empty Otter Holt by the water near a player draws in a wild otter now and then by day ({@code otterArrivalChance} a
 *       minute). They breed on fish.</li>
 * </ul>
 */
public final class Otters {
    /** How often a wild otter may come to an empty holt, in ticks. */
    public static final int ARRIVAL_INTERVAL = 1200;
    /** How far round each player empty holts are looked over for an otter to come to. */
    public static final int ARRIVAL_REACH = 48;
    /** How far an otter without a holt looks for one with room, and how far it takes a catch home. */
    public static final int HOLT_SEARCH = 24;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** Its chirps and high whistles, calling to the family. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIRP = sound("entity.otter.chirp");
    /** Its happy chuckling chatter at play. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CHUCKLE = sound("entity.otter.chuckle");
    /** A crunching, slurping munch on a fish. */
    public static final DeferredHolder<SoundEvent, SoundEvent> MUNCH = sound("entity.otter.munch");
    /** A belly slide down the bank and a splash. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SLIDE = sound("entity.otter.slide");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.otter.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.otter.death");

    // --- The animal

    public static final DeferredHolder<EntityType<?>, EntityType<OtterEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("otter", () -> EntityType.Builder.of(OtterEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 0.5F)
                    .eyeHeight(0.38F)
                    .clientTrackingRange(8)
                    .build("otter"));

    /** An otter's dark brown back and pale, creamy throat. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("otter_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x4A3526, 0xC7B08E, new Item.Properties()));

    // --- The holt

    public static final DeferredBlock<OtterHoltBlock> HOLT = ModRegistries.BLOCKS.register("otter_holt",
            () -> new OtterHoltBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIRT)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.5F)
                    .sound(SoundType.ROOTED_DIRT)));
    public static final DeferredItem<BlockItem> HOLT_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(HOLT);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<OtterHoltBlockEntity>> HOLT_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("otter_holt",
                    () -> BlockEntityType.Builder.of(OtterHoltBlockEntity::new, HOLT.get()).build(null));
    /** So otters find the holts round them quickly. */
    public static final DeferredHolder<PoiType, PoiType> HOLT_POI = ModRegistries.POI_TYPES.register("otter_holt",
            () -> new PoiType(ImmutableSet.copyOf(HOLT.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(HOLT_ITEM);

    // --- Tags and tables

    /** What otters eat and breed on: raw fish and crayfish. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("otter_food"));
    /** The wild fish otters chase down: cod, salmon, tropical fish. */
    public static final TagKey<EntityType<?>> PREY = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("otter_prey"));
    /** What makes an otter make for the water: wolves, dogs, alligators, bears. */
    public static final TagKey<EntityType<?>> THREATS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("otter_threats"));
    /** Biomes otters live wild in: rivers, swamps, and the woods' lakesides. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_otters"));
    /** What an otter brings up from a dive. */
    public static final ResourceKey<LootTable> DIVE_CATCH = ResourceKey.create(Registries.LOOT_TABLE, ReikosFarming.id("gameplay/otter_catch"));

    private Otters() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    // --- Config

    public static double shareChance() {
        return Config.SPEC.isLoaded() ? Config.OTTER_SHARE_CHANCE.get() : Config.OTTER_SHARE_CHANCE.getDefault();
    }

    public static double diveCatchChance() {
        return Config.SPEC.isLoaded() ? Config.OTTER_DIVE_CATCH_CHANCE.get() : Config.OTTER_DIVE_CATCH_CHANCE.getDefault();
    }

    public static boolean raidFishPonds() {
        return Config.SPEC.isLoaded() ? Config.OTTER_RAID_FISH_PONDS.get() : Config.OTTER_RAID_FISH_PONDS.getDefault();
    }

    public static double arrivalChance() {
        return Config.SPEC.isLoaded() ? Config.OTTER_ARRIVAL_CHANCE.get() : Config.OTTER_ARRIVAL_CHANCE.getDefault();
    }

    // --- Fish

    /**
     * Whether an otter may take {@code fish}: a wild fish it hunts ({@link #PREY}), alive in the water, and not one of a Fish
     * Feeder's pond (unless {@code otterRaidFishPonds}).
     */
    public static boolean isPrey(Entity fish) {
        if (!fish.isAlive() || !fish.getType().is(PREY) || !fish.isInWater() || !(fish.level() instanceof ServerLevel level)) {
            return false;
        }
        return raidFishPonds() || PondFishing.feederCovering(level, fish.position()).isEmpty();
    }

    /** What an otter has in its mouth once it catches {@code fish}. */
    public static ItemStack catchOf(Entity fish) {
        if (fish.getType() == EntityType.SALMON) {
            return new ItemStack(Items.SALMON);
        }
        if (fish.getType() == EntityType.TROPICAL_FISH) {
            return new ItemStack(Items.TROPICAL_FISH);
        }
        if (fish.getType() == io.github.reiko45.reikosfarming.fishfarm.FishFarming.CARP.get()) {
            return new ItemStack(io.github.reiko45.reikosfarming.fishfarm.FishFarming.RAW_CARP.get());
        }
        if (fish.getType() == io.github.reiko45.reikosfarming.fishfarm.FishFarming.TROUT.get()) {
            return new ItemStack(io.github.reiko45.reikosfarming.fishfarm.FishFarming.RAW_TROUT.get());
        }
        if (fish.getType() == io.github.reiko45.reikosfarming.warmfish.WarmWaterFish.CATFISH.get()) {
            return new ItemStack(io.github.reiko45.reikosfarming.warmfish.WarmWaterFish.RAW_CATFISH.get());
        }
        if (fish.getType() == io.github.reiko45.reikosfarming.warmfish.WarmWaterFish.TILAPIA.get()) {
            return new ItemStack(io.github.reiko45.reikosfarming.warmfish.WarmWaterFish.RAW_TILAPIA.get());
        }
        if (fish.getType() == io.github.reiko45.reikosfarming.cave.CaveAnimals.BLIND_CAVE_FISH.get()) {
            return new ItemStack(io.github.reiko45.reikosfarming.cave.CaveAnimals.RAW_CAVE_FISH.get());
        }
        return new ItemStack(Items.COD);
    }

    /** What an otter brings up from a dive at {@code at}: a roll of {@link #DIVE_CATCH}. Nothing if the table gives nothing. */
    public static ItemStack diveCatch(ServerLevel level, Vec3 at, OtterEntity otter) {
        LootTable table = level.getServer().reloadableRegistries().getLootTable(DIVE_CATCH);
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, at)
                .withParameter(LootContextParams.THIS_ENTITY, otter)
                .create(LootContextParamSets.GIFT);
        List<ItemStack> loot = table.getRandomItems(params);
        return loot.isEmpty() ? ItemStack.EMPTY : loot.get(0).copyWithCount(1);
    }

    // --- Holts

    /** The Otter Holts within {@code radius} blocks of {@code pos}, nearest first. */
    public static List<OtterHoltBlockEntity> holtsNear(ServerLevel level, BlockPos pos, int radius) {
        return level.getPoiManager()
                .findAll(type -> type.is(HOLT_POI.getKey()), holtPos -> true, pos, radius, PoiManager.Occupancy.ANY)
                .sorted((a, b) -> Double.compare(a.distSqr(pos), b.distSqr(pos)))
                .map(holtPos -> level.getBlockEntity(holtPos) instanceof OtterHoltBlockEntity holt ? holt : null)
                .filter(holt -> holt != null)
                .toList();
    }

    /** Where an otter goes in and out of {@code holt}: just in front of its mouth. */
    public static Vec3 doorOf(BlockPos holt, Direction facing) {
        return Vec3.atBottomCenterOf(holt).add(facing.getStepX() * 0.9, 0.0, facing.getStepZ() * 0.9);
    }

    // --- Otters coming to empty holts

    /** Once a minute by day: with {@code otterArrivalChance}, a wild otter comes to each empty holt by the water near a player. */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % ARRIVAL_INTERVAL != 0 || level.isNight()) {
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
            for (OtterHoltBlockEntity holt : holtsNear(level, player.blockPosition(), ARRIVAL_REACH)) {
                if (seen.add(holt.getBlockPos().asLong()) && holt.isVacant() && level.getRandom().nextDouble() < chance) {
                    arrive(level, holt, level.getRandom());
                }
            }
        }
    }

    /**
     * A wild otter swims in to live in {@code holt}: it appears in the water (or on the bank) 6 to 12 blocks away and makes for
     * it. Returns it, or null if the holt's taken or isn't by the water, or there's nowhere for it to come from.
     */
    @Nullable
    public static OtterEntity arrive(ServerLevel level, OtterHoltBlockEntity holt, RandomSource random) {
        BlockPos at = holt.getBlockPos();
        if (!holt.isVacant()) {
            return null;
        }
        for (int tries = 0; tries < 12; tries++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            int distance = 6 + random.nextInt(7);
            int x = at.getX() + Mth.floor(Mth.cos(angle) * distance);
            int z = at.getZ() + Mth.floor(Mth.sin(angle) * distance);
            if (!level.isLoaded(new BlockPos(x, at.getY(), z))) {
                continue;
            }
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos spot = new BlockPos(x, y, z);
            boolean water = level.getFluidState(spot.below()).is(FluidTags.WATER);
            if (Math.abs(y - at.getY()) > 6 || !water && !level.getBlockState(spot.below()).isFaceSturdy(level, spot.below(), Direction.UP)) {
                continue;
            }
            OtterEntity otter = ENTITY.get().create(level);
            if (otter == null) {
                return null;
            }
            otter.moveTo(x + 0.5, water ? y - 0.4 : y, z + 0.5, random.nextFloat() * 360.0F, 0.0F);
            if (!level.noCollision(otter)) {
                otter.discard();
                continue;
            }
            otter.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
            level.addFreshEntity(otter);
            holt.takeIn(otter);
            return otter;
        }
        return null;
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, HOLT_BLOCK_ENTITY.get(), (holt, side) -> holt.getItemHandler());
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), OtterEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        OtterEntity::checkOtterSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        modEventBus.addListener(Otters::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(Otters::onLevelTick);
    }
}
