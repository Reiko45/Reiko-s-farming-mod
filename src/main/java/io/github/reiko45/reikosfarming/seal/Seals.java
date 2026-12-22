package io.github.reiko45.reikosfarming.seal;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.pondturtle.BaskingLogItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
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
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Seals: harbor and grey seals on the beaches, harp seals with their white pups on the ice.
 *
 * <ul>
 *   <li>A seal ({@link SealEntity}) fishes for itself in the sea, then hauls out to bask. It never takes fish from a Fish Feeder's
 *       pond.</li>
 *   <li>Feed one a raw fish and it may dive and bring you a gift off the bottom ({@code sealGiftChance}; loot table
 *       {@code reikosfarming:gameplay/seal_gift}).</li>
 *   <li>A {@link SealRaftBlock Seal Raft} afloat off the coast near a player draws in a seal to live on it
 *       ({@code sealArrivalChance} a minute). They breed on raw fish.</li>
 * </ul>
 */
public final class Seals {
    /** How often a seal may come to an empty raft, in ticks. */
    public static final int ARRIVAL_INTERVAL = 1200;
    /** How far round each player rafts are looked over for a seal to come to. */
    public static final int ARRIVAL_REACH = 48;
    /** How far a seal looks for a raft to haul out on, and how far one with a raft goes from it. */
    public static final int RAFT_SEARCH = 24;
    public static final int RANGE = 32;
    /** How much open water a raft needs round it for a seal to come, within how many blocks. */
    public static final int WATER_NEEDED = 20;
    public static final int WATER_REACH = 5;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** Its loud, hoarse bark. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BARK = sound("entity.seal.bark");
    /** A deep, contented grunt and a snort, basking. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GRUNT = sound("entity.seal.grunt");
    /** A pup's bleating cry. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PUP = sound("entity.seal.pup");
    /** Wet flippers slapped together. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CLAP = sound("entity.seal.clap");
    /** A fish going down whole. */
    public static final DeferredHolder<SoundEvent, SoundEvent> MUNCH = sound("entity.seal.munch");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.seal.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.seal.death");

    // --- The animal

    public static final DeferredHolder<EntityType<?>, EntityType<SealEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("seal", () -> EntityType.Builder.of(SealEntity::new, MobCategory.CREATURE)
                    .sized(1.0F, 0.7F)
                    .eyeHeight(0.5F)
                    .immuneTo(net.minecraft.world.level.block.Blocks.POWDER_SNOW)
                    .clientTrackingRange(10)
                    .build("seal"));

    /** A harbor seal's silver-grey and its dark spots. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("seal_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x9AA3A8, 0x3E444A, new Item.Properties()));

    // --- The raft

    public static final DeferredBlock<SealRaftBlock> RAFT = ModRegistries.BLOCKS.register("seal_raft",
            () -> new SealRaftBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BaskingLogItem> RAFT_ITEM = ModRegistries.ITEMS.register("seal_raft",
            () -> new BaskingLogItem(RAFT.get(), new Item.Properties()));
    /** So seals find the rafts round them quickly. */
    public static final DeferredHolder<PoiType, PoiType> RAFT_POI = ModRegistries.POI_TYPES.register("seal_raft",
            () -> new PoiType(ImmutableSet.copyOf(RAFT.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(RAFT_ITEM);

    // --- Tags and tables

    /** Biomes seals live wild in: beaches, stony shores and the frozen ocean. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_seals"));
    /** What a seal brings you up off the bottom. */
    public static final ResourceKey<LootTable> GIFT = ResourceKey.create(Registries.LOOT_TABLE, ReikosFarming.id("gameplay/seal_gift"));

    private Seals() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    // --- Config

    public static double giftChance() {
        return Config.SPEC.isLoaded() ? Config.SEAL_GIFT_CHANCE.get() : Config.SEAL_GIFT_CHANCE.getDefault();
    }

    public static boolean breathingHoles() {
        return Config.SPEC.isLoaded() ? Config.SEAL_BREATHING_HOLES.get() : Config.SEAL_BREATHING_HOLES.getDefault();
    }

    public static double arrivalChance() {
        return Config.SPEC.isLoaded() ? Config.SEAL_ARRIVAL_CHANCE.get() : Config.SEAL_ARRIVAL_CHANCE.getDefault();
    }

    /** What {@code seal} finds on the bottom: a roll of {@link #GIFT}. */
    public static ItemStack gift(ServerLevel level, SealEntity seal) {
        LootTable table = level.getServer().reloadableRegistries().getLootTable(GIFT);
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, seal.position())
                .withParameter(LootContextParams.THIS_ENTITY, seal)
                .create(LootContextParamSets.GIFT);
        List<ItemStack> loot = table.getRandomItems(params);
        return loot.isEmpty() ? ItemStack.EMPTY : loot.getFirst().copyWithCount(1);
    }

    // --- Rafts

    /** The seal whose raft is at {@code raft}, or null. */
    @Nullable
    public static SealEntity owner(ServerLevel level, BlockPos raft) {
        List<SealEntity> seals = level.getEntitiesOfClass(SealEntity.class, new AABB(raft).inflate(RANGE + 16.0),
                seal -> seal.isAlive() && raft.equals(seal.getHome()));
        return seals.isEmpty() ? null : seals.getFirst();
    }

    /** The raft {@code seal} would haul out on: its own, or the nearest that's no one's. Null if there's none, or it's being lain on. */
    @Nullable
    static BlockPos raftFor(ServerLevel level, SealEntity seal) {
        for (BlockPos raft : Shores.blocksNear(level, RAFT_POI.getKey(), seal.blockPosition(), RAFT_SEARCH)) {
            SealEntity owner = owner(level, raft);
            if ((owner == seal || owner == null && seal.getHome() == null) && !seal.isTaken(SealRaftBlock.top(raft))
                    && Shores.isWater(level, raft.below())) {
                return raft;
            }
        }
        return null;
    }

    /** Whether a wild seal might come to the raft at {@code raft}: it's afloat on a good stretch of water, on the coast. */
    public static boolean isGoodSpot(ServerLevel level, BlockPos raft) {
        return level.getBiome(raft).is(Shores.COASTS) && Shores.isWater(level, raft.below())
                && Shores.openWaterNear(level, raft.below(), WATER_REACH, 1) >= WATER_NEEDED;
    }

    /** Once a minute: with {@code sealArrivalChance}, a wild seal comes to live on each empty raft off the coast near a player. */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % ARRIVAL_INTERVAL != 0 || arrivalChance() <= 0.0) {
            return;
        }
        Shores.eachNearPlayers(level, RAFT_POI.getKey(), ARRIVAL_REACH, raft -> {
            if (level.getRandom().nextDouble() < arrivalChance() && isGoodSpot(level, raft)) {
                arrive(level, raft, level.getRandom());
            }
        });
    }

    /**
     * A wild seal comes to live on the raft at {@code raft}: its head comes up out of the water 4 to 12 blocks off. Returns it, or null if
     * the raft's taken or there's no water for it to come by.
     */
    @Nullable
    public static SealEntity arrive(ServerLevel level, BlockPos raft, RandomSource random) {
        if (owner(level, raft) != null) {
            return null;
        }
        for (int tries = 0; tries < 24; tries++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            double distance = 4.0 + random.nextDouble() * 8.0;
            BlockPos from = BlockPos.containing(raft.getX() + 0.5 + Mth.cos(angle) * distance, raft.getY() - 1,
                    raft.getZ() + 0.5 + Mth.sin(angle) * distance);
            if (!level.isLoaded(from) || !Shores.isSurface(level, from)) {
                continue;
            }
            SealEntity seal = ENTITY.get().create(level);
            if (seal == null) {
                return null;
            }
            seal.moveTo(from.getX() + 0.5, from.getY() + 0.2, from.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
            if (!level.noCollision(seal)) {
                seal.discard();
                continue;
            }
            seal.finalizeSpawn(level, level.getCurrentDifficultyAt(from), MobSpawnType.EVENT, null);
            level.addFreshEntity(seal);
            seal.setHome(raft);
            return seal;
        }
        return null;
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), SealEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), Shores.ON_SHORE, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        SealEntity::checkSealSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        NeoForge.EVENT_BUS.addListener(Seals::onLevelTick);
    }
}
