package io.github.reiko45.reikosfarming.prairiedog;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.den.Dens;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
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
 * Prairie dogs: plump little ground squirrels of the open plains, living in towns of burrows.
 *
 * <ul>
 *   <li>Prairie dogs ({@link PrairieDogEntity}) dig {@link PrairieDogMoundBlock mounds}, {@value PrairieDogMoundBlockEntity#ROOM} to a
 *       mound, and as they multiply they dig more round about ({@code prairieDogsDig}), up to {@code prairieDogTownSize}: a town. The
 *       mounds within {@value #TOWN_REACH} blocks of one another join up underground, so one that goes down here may come up there.</li>
 *   <li>One always stands sentry, bolt upright on its mound. When it sees danger coming (a dog, a wolf, a monster by daylight, a
 *       player running) it barks, everyone dives down the nearest hole, and monsters it barked at glow for a moment so you see
 *       them too ({@code prairieDogAlarmGlow}). When it's safe again the first one up throws itself back with a "yip!", and the
 *       whole town joins in.</li>
 *   <li>They graze the grass short round their mounds and turn bare dirt green again, and leave your crops be. Feed one and the
 *       town trusts you for the day.</li>
 * </ul>
 */
public final class PrairieDogs {
    public static final int ARRIVAL_INTERVAL = 1200;
    public static final int ARRIVAL_REACH = 48;
    /** How far apart mounds of one town may be, in blocks. */
    public static final int TOWN_REACH = 24;
    /** How far off a bark is heeded, in blocks. */
    public static final double BARK_REACH = 20.0;
    /** How far a sentry sees danger, and how far everyone else does, in blocks. */
    public static final double SENTRY_SIGHT = 14.0;
    public static final double SIGHT = 7.0;
    /** How long a monster barked at glows, in ticks. */
    public static final int GLOW_TIME = 100;
    /** How long the town trusts someone who has fed it, in ticks: a day. */
    public static final long TRUST_TIME = 24000L;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** The alarm: sharp, squeaky barks, over and over. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BARK = sound("entity.prairie_dog.bark");
    /** All clear: "wee-oo!", head thrown back. */
    public static final DeferredHolder<SoundEvent, SoundEvent> YIP = sound("entity.prairie_dog.yip");
    /** Little chirrups as it goes about. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIRP = sound("entity.prairie_dog.chirp");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.prairie_dog.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.prairie_dog.death");

    public static final DeferredHolder<EntityType<?>, EntityType<PrairieDogEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("prairie_dog", () -> EntityType.Builder.of(PrairieDogEntity::new, MobCategory.CREATURE)
                    .sized(0.4F, 0.45F)
                    .eyeHeight(0.35F)
                    .clientTrackingRange(8)
                    .build("prairie_dog"));

    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("prairie_dog_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0xC79A5F, 0x4A3524, new Item.Properties()));

    public static final DeferredBlock<PrairieDogMoundBlock> MOUND = ModRegistries.BLOCKS.register("prairie_dog_mound",
            () -> new PrairieDogMoundBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIRT)
                    .strength(0.6F)
                    .sound(SoundType.GRAVEL)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> MOUND_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(MOUND);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PrairieDogMoundBlockEntity>> MOUND_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("prairie_dog_mound",
                    () -> BlockEntityType.Builder.of(PrairieDogMoundBlockEntity::new, MOUND.get()).build(null));
    public static final DeferredHolder<PoiType, PoiType> MOUND_POI = ModRegistries.POI_TYPES.register("prairie_dog_mound",
            () -> new PoiType(ImmutableSet.copyOf(MOUND.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(MOUND_ITEM);

    // --- Tags

    /** What prairie dogs eat and breed on: grass, dandelions, carrots, wheat. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("prairie_dog_food"));
    /** What they bark at, besides monsters: dogs, wolves, foxes, cats, ferrets, badgers, owls. */
    public static final TagKey<EntityType<?>> THREATS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("prairie_dog_threats"));
    /** What they dig their mounds in. */
    public static final TagKey<Block> DIGGABLE = BlockTags.create(ReikosFarming.id("prairie_dog_diggable"));
    /** Bare earth near a mound that slowly greens over: dirt and coarse dirt. */
    public static final TagKey<Block> GREENS_OVER = BlockTags.create(ReikosFarming.id("prairie_dog_greens_over"));
    /** Biomes prairie dogs live wild in: the open plains. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_prairie_dogs"));

    private PrairieDogs() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    // --- Config

    public static boolean dig() {
        return Config.SPEC.isLoaded() ? Config.PRAIRIE_DOGS_DIG.get() : Config.PRAIRIE_DOGS_DIG.getDefault();
    }

    /** The most mounds prairie dogs dig in one town. */
    public static int townSize() {
        return Config.SPEC.isLoaded() ? Config.PRAIRIE_DOG_TOWN_SIZE.get() : Config.PRAIRIE_DOG_TOWN_SIZE.getDefault();
    }

    public static double pupChance() {
        return Config.SPEC.isLoaded() ? Config.PRAIRIE_DOG_PUP_CHANCE.get() : Config.PRAIRIE_DOG_PUP_CHANCE.getDefault();
    }

    public static boolean alarmGlow() {
        return Config.SPEC.isLoaded() ? Config.PRAIRIE_DOG_ALARM_GLOW.get() : Config.PRAIRIE_DOG_ALARM_GLOW.getDefault();
    }

    public static double arrivalChance() {
        return Config.SPEC.isLoaded() ? Config.PRAIRIE_DOG_ARRIVAL_CHANCE.get() : Config.PRAIRIE_DOG_ARRIVAL_CHANCE.getDefault();
    }

    // --- Towns

    /** The mounds of the town round {@code pos}: those within {@value #TOWN_REACH} blocks, nearest first. */
    public static List<PrairieDogMoundBlockEntity> townAt(ServerLevel level, BlockPos pos) {
        return moundsNear(level, pos, TOWN_REACH);
    }

    public static List<PrairieDogMoundBlockEntity> moundsNear(ServerLevel level, BlockPos pos, int radius) {
        return Dens.near(level, MOUND_POI.getKey(), pos, radius).stream()
                .filter(PrairieDogMoundBlockEntity.class::isInstance).map(PrairieDogMoundBlockEntity.class::cast).toList();
    }

    /** The town round {@code pos} trusts people for the next day. */
    public static void trust(ServerLevel level, BlockPos pos) {
        townAt(level, pos).forEach(mound -> mound.trustUntil(level.getGameTime() + TRUST_TIME));
    }

    /**
     * {@code barker} has seen {@code danger}: it barks, every prairie dog within {@value #BARK_REACH} blocks runs for the nearest
     * hole, and a monster glows for a moment.
     */
    public static void alarm(ServerLevel level, PrairieDogEntity barker, LivingEntity danger) {
        barker.bark();
        for (PrairieDogEntity dog : level.getEntitiesOfClass(PrairieDogEntity.class, barker.getBoundingBox().inflate(BARK_REACH),
                LivingEntity::isAlive)) {
            dog.frighten(danger);
        }
        if (danger instanceof Enemy && alarmGlow()) {
            danger.addEffect(new MobEffectInstance(MobEffects.GLOWING, GLOW_TIME, 0, false, false));
        }
    }

    /** Turns one patch of bare earth within {@code radius} blocks of {@code pos} to grass. Returns where, or null if there's none. */
    @Nullable
    public static BlockPos greenOver(ServerLevel level, BlockPos pos, int radius, RandomSource random) {
        List<BlockPos> bare = new ArrayList<>();
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-radius, -2, -radius), pos.offset(radius, 1, radius))) {
            BlockState above = level.getBlockState(at.above());
            if (level.getBlockState(at).is(GREENS_OVER) && above.getCollisionShape(level, at.above()).isEmpty()
                    && above.getFluidState().isEmpty() && !above.is(MOUND.get())) {
                bare.add(at.immutable());
            }
        }
        if (bare.isEmpty()) {
            return null;
        }
        BlockPos at = bare.get(random.nextInt(bare.size()));
        level.setBlock(at, Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_ALL);
        return at;
    }

    /** Once a minute by day: a wild pair may move into each empty mound near a player, on the plains. */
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
            for (PrairieDogMoundBlockEntity mound : moundsNear(level, player.blockPosition(), ARRIVAL_REACH)) {
                if (seen.add(mound.getBlockPos().asLong()) && mound.residentCount() == 0 && level.getRandom().nextDouble() < chance
                        && level.getBiome(mound.getBlockPos()).is(SPAWNS_IN)) {
                    arrive(level, mound);
                }
            }
        }
    }

    /** A wild pair moves into the empty mound {@code mound}, popping up out of it. Returns them. */
    public static List<PrairieDogEntity> arrive(ServerLevel level, PrairieDogMoundBlockEntity mound) {
        List<PrairieDogEntity> pair = new ArrayList<>();
        if (mound.residentCount() > 0 || !mound.doorIsClear(level)) {
            return pair;
        }
        Vec3 door = mound.doorway();
        for (int i = 0; i < 2; i++) {
            PrairieDogEntity dog = ENTITY.get().create(level);
            if (dog == null) {
                break;
            }
            dog.moveTo(door.x + i * 0.3 - 0.15, door.y, door.z, level.getRandom().nextFloat() * 360.0F, 0.0F);
            dog.finalizeSpawn(level, level.getCurrentDifficultyAt(mound.getBlockPos()), MobSpawnType.EVENT, null);
            level.addFreshEntity(dog);
            mound.settle(dog);
            pair.add(dog);
        }
        return pair;
    }

    /** Whether there's a sentry up within {@code reach} blocks of {@code pos}, other than {@code but}. */
    static boolean hasSentry(ServerLevel level, BlockPos pos, double reach, PrairieDogEntity but) {
        return !level.getEntitiesOfClass(PrairieDogEntity.class, new AABB(pos).inflate(reach),
                dog -> dog != but && dog.isAlive() && dog.isOnWatch()).isEmpty();
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), PrairieDogEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        NeoForge.EVENT_BUS.addListener(PrairieDogs::onLevelTick);
    }
}
