package io.github.reiko45.reikosfarming.platypus;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import io.github.reiko45.reikosfarming.den.Dens;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Platypuses: a duck's bill, a beaver's tail, an otter's feet, and eggs.
 *
 * <ul>
 *   <li>A platypus ({@link PlatypusEntity}) lives by a river, in a {@link PlatypusBurrowBlock burrow} it digs in the bank. From dusk
 *       to early morning, and on rainy days, it's in the water, nosing about the bottom for worms and crayfish (loot table
 *       {@code reikosfarming:gameplay/platypus_forage}); what it can't eat it lets go, and you can pick it up.</li>
 *   <li>It lays eggs in its burrow, and they hatch after {@code platypusEggTime}.</li>
 *   <li>A male has a venomous spur on each hind foot: don't handle one roughly ({@code platypusVenom}).</li>
 *   <li>Under a Grow Light, or soul light ({@link #GLOWS_BY}), its fur glows blue-green.</li>
 * </ul>
 */
public final class Platypuses {
    /** Its coats, in order. */
    public static final List<String> COATS = List.of("brown", "dark", "golden");
    /** One wild platypus in this many is golden. */
    public static final int GOLDEN_CHANCE = 30;
    /** How far a platypus looks for a burrow, and how near water it digs one, in blocks. */
    public static final int BURROW_SEARCH = 24;
    public static final int BANK_WIDTH = 3;
    /** How near a light that shows it up has to be, in blocks. */
    public static final int GLOW_REACH = 5;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A soft growl, like a cross puppy. */
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT = sound("entity.platypus.ambient");
    /** A bill nosing through mud under water. */
    public static final DeferredHolder<SoundEvent, SoundEvent> FORAGE = sound("entity.platypus.forage");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUNCH = sound("entity.platypus.munch");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.platypus.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.platypus.death");

    public static final DeferredHolder<EntityType<?>, EntityType<PlatypusEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("platypus", () -> EntityType.Builder.of(PlatypusEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 0.35F)
                    .eyeHeight(0.2F)
                    .clientTrackingRange(8)
                    .build("platypus"));
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("platypus_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x5B3F2C, 0x4D5560, new Item.Properties()));

    public static final DeferredBlock<PlatypusBurrowBlock> BURROW = ModRegistries.BLOCKS.register("platypus_burrow",
            () -> new PlatypusBurrowBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIRT)
                    .strength(0.6F)
                    .sound(SoundType.MUD)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> BURROW_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(BURROW);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PlatypusBurrowBlockEntity>> BURROW_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("platypus_burrow",
                    () -> BlockEntityType.Builder.of(PlatypusBurrowBlockEntity::new, BURROW.get()).build(null));
    /** So platypuses find the burrows round them quickly. */
    public static final DeferredHolder<PoiType, PoiType> BURROW_POI = ModRegistries.POI_TYPES.register("platypus_burrow",
            () -> new PoiType(ImmutableSet.copyOf(BURROW.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(BURROW_ITEM);

    /** What it turns up on the bottom. */
    public static final ResourceKey<LootTable> FORAGE_LOOT = ResourceKey.create(Registries.LOOT_TABLE, ReikosFarming.id("gameplay/platypus_forage"));

    // --- Tags

    /** What platypuses eat: worms and crayfish. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("platypus_food"));
    /** The ground they dig in. */
    public static final TagKey<Block> DIGGABLE = BlockTags.create(ReikosFarming.id("platypus_diggable"));
    /** Lights their fur glows under. */
    public static final TagKey<Block> GLOWS_BY = BlockTags.create(ReikosFarming.id("platypus_glows_by"));
    /** Biomes platypuses live wild in. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_platypuses"));

    private Platypuses() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    // --- Config

    /** How long its eggs take to hatch, in ticks. */
    public static int eggTime() {
        return Config.SPEC.isLoaded() ? Config.PLATYPUS_EGG_TIME.get() : Config.PLATYPUS_EGG_TIME.getDefault();
    }

    public static boolean venom() {
        return Config.SPEC.isLoaded() ? Config.PLATYPUS_VENOM.get() : Config.PLATYPUS_VENOM.getDefault();
    }

    /** How long after one good forage a platypus has another, in ticks. */
    public static int forageTime() {
        return Config.SPEC.isLoaded() ? Config.PLATYPUS_FORAGE_TIME.get() : Config.PLATYPUS_FORAGE_TIME.getDefault();
    }

    // --- Its day, and its burrow

    /** Whether platypuses are out and about: from late afternoon till early morning, and all day in the rain. */
    public static boolean isOutTime(Level level) {
        long time = level.getDayTime() % 24000L;
        return time > 11000L || time < 1500L || level.isRaining();
    }

    /** The burrows within {@code radius} blocks of {@code pos}, nearest first. */
    public static List<DenBlockEntity> burrowsNear(ServerLevel level, BlockPos pos, int radius) {
        return Dens.near(level, BURROW_POI.getKey(), pos, radius);
    }

    /** Which way a burrow in the bank at {@code pos} would open: toward the nearest open water, with room in front of it; or null. */
    @Nullable
    public static Direction mouthSide(Level level, BlockPos pos) {
        Direction best = null;
        int nearest = BANK_WIDTH + 1;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos front = pos.relative(side);
            if (!Shores.isOpen(level, front)) {
                continue;
            }
            for (int away = 1; away <= BANK_WIDTH; away++) {
                BlockPos at = pos.relative(side, away).below();
                if ((Shores.isSurface(level, at) || Shores.isSurface(level, at.below())) && away < nearest) {
                    best = side;
                    nearest = away;
                }
            }
        }
        return best;
    }

    /** On the bank, a few steps from the water, by day. */
    private static boolean checkSpawnRules(EntityType<PlatypusEntity> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos,
            RandomSource random) {
        return level.getBlockState(pos.below()).is(DIGGABLE) && level.getRawBrightness(pos, 0) > 8 && Shores.waterNear(level, pos, 6, 1) != null;
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), PlatypusEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Platypuses::checkSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
    }
}
