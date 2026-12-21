package io.github.reiko45.reikosfarming.mole;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Moles: velvet-black little tunnellers that live almost all their lives underground, under fields, lawns and pastures.
 *
 * <ul>
 *   <li>A mole ({@link MoleEntity}) keeps to a patch of ground {@code moleTerritory} blocks round, tunnelling just under the
 *       surface (where you see the earth stir, but not the mole) and now and then pushing up a {@link MolehillBlock molehill},
 *       up to {@code moleMolehills} at a time. Flatten one and in time it pushes up another. Once in a while, mostly at night,
 *       one comes up for a look about before it digs back down; one in forty is a pale cream mole.</li>
 *   <li>It eats the grubs and wireworms in the soil: a crop in a mole's patch often has the pests that would have settled on it
 *       eaten out from under it first ({@code moleGuardChance}). But tunnelling under a seedling, it may push it right out of
 *       the ground ({@code moleUprootChance}).</li>
 *   <li>Molehills are made of fine, crumbly soil the mole has sifted: dig one up for {@link MolehillSoilItem Molehill Soil},
 *       which, scattered on farmland, makes a fine seedbed, as good as a harrowing.</li>
 *   <li>To be rid of a mole, set a {@link MoleTrapBlock Mole Trap} in its run: a mole tunnelling under it is caught alive, and
 *       the trap, picked up, carries it off to let go somewhere far from your crops. A {@link MoleChaserBlock Mole Chaser}, a
 *       little windmill on a stake, rattles the ground round it so moles won't tunnel within {@code moleChaserRadius} blocks.
 *       A mole above ground fits in a Wicker Carrier, too.</li>
 * </ul>
 */
public final class Moles {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A thin, high squeak, above ground. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SQUEAK = sound("entity.mole.squeak");
    /** Earth crumbling and shifting as it tunnels below. */
    public static final DeferredHolder<SoundEvent, SoundEvent> DIG = sound("entity.mole.dig");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.mole.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.mole.death");
    /** The trap's doors dropping shut. */
    public static final DeferredHolder<SoundEvent, SoundEvent> TRAP_SHUT = sound("block.mole_trap.shut");

    // --- The animal

    public static final DeferredHolder<EntityType<?>, EntityType<MoleEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("mole", () -> EntityType.Builder.of(MoleEntity::new, MobCategory.CREATURE)
                    .sized(0.4F, 0.25F)
                    .eyeHeight(0.18F)
                    .clientTrackingRange(8)
                    .build("mole"));

    /** A mole's velvet-black coat and pink snout. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("mole_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x232226, 0xE39AA4, new Item.Properties()));

    // --- Molehills

    public static final DeferredBlock<MolehillBlock> MOLEHILL = ModRegistries.BLOCKS.register("molehill",
            () -> new MolehillBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIRT)
                    .strength(0.2F)
                    .sound(SoundType.ROOTED_DIRT)
                    .randomTicks()
                    .noOcclusion()));
    /** The fine, crumbly earth of a molehill. */
    public static final DeferredItem<MolehillSoilItem> MOLEHILL_SOIL = ModRegistries.ITEMS.register("molehill_soil",
            () -> new MolehillSoilItem(new Item.Properties()));

    // --- The trap and the chaser

    public static final DeferredBlock<MoleTrapBlock> MOLE_TRAP = ModRegistries.BLOCKS.register("mole_trap",
            () -> new MoleTrapBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));
    public static final DeferredItem<MoleTrapItem> MOLE_TRAP_ITEM = ModRegistries.ITEMS.register("mole_trap",
            () -> new MoleTrapItem(MOLE_TRAP.get(), new Item.Properties().stacksTo(16)));
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MoleTrapBlockEntity>> MOLE_TRAP_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("mole_trap",
                    () -> BlockEntityType.Builder.of(MoleTrapBlockEntity::new, MOLE_TRAP.get()).build(null));
    /** So moles find the traps set in their runs. */
    public static final DeferredHolder<PoiType, PoiType> MOLE_TRAP_POI = ModRegistries.POI_TYPES.register("mole_trap",
            () -> new PoiType(ImmutableSet.copyOf(MOLE_TRAP.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final DeferredBlock<MoleChaserBlock> MOLE_CHASER = ModRegistries.BLOCKS.register("mole_chaser",
            () -> new MoleChaserBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(0.8F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> MOLE_CHASER_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(MOLE_CHASER);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MoleChaserBlockEntity>> MOLE_CHASER_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("mole_chaser",
                    () -> BlockEntityType.Builder.of(MoleChaserBlockEntity::new, MOLE_CHASER.get()).build(null));
    /** So moles find the chasers round them. */
    public static final DeferredHolder<PoiType, PoiType> MOLE_CHASER_POI = ModRegistries.POI_TYPES.register("mole_chaser",
            () -> new PoiType(ImmutableSet.copyOf(MOLE_CHASER.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    /** Molehill Soil, the Mole Trap and the Mole Chaser, in the order they go in the creative tab. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(MOLEHILL_SOIL, MOLE_TRAP_ITEM, MOLE_CHASER_ITEM);

    // --- Tags

    /** Ground soft enough for a mole to tunnel through: dirt, grass, farmland and the like. */
    public static final TagKey<Block> DIGGABLE = BlockTags.create(ReikosFarming.id("mole_diggable"));
    /** Biomes moles live wild in. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_moles"));

    private Moles() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    // --- Config

    public static int territory() {
        return Config.SPEC.isLoaded() ? Config.MOLE_TERRITORY.get() : Config.MOLE_TERRITORY.getDefault();
    }

    public static int tunnelTime() {
        return Config.SPEC.isLoaded() ? Config.MOLE_TUNNEL_TIME.get() : Config.MOLE_TUNNEL_TIME.getDefault();
    }

    public static int molehills() {
        return Config.SPEC.isLoaded() ? Config.MOLE_MOLEHILLS.get() : Config.MOLE_MOLEHILLS.getDefault();
    }

    public static double uprootChance() {
        return Config.SPEC.isLoaded() ? Config.MOLE_UPROOT_CHANCE.get() : Config.MOLE_UPROOT_CHANCE.getDefault();
    }

    public static double guardChance() {
        return Config.SPEC.isLoaded() ? Config.MOLE_GUARD_CHANCE.get() : Config.MOLE_GUARD_CHANCE.getDefault();
    }

    public static int chaserRadius() {
        return Config.SPEC.isLoaded() ? Config.MOLE_CHASER_RADIUS.get() : Config.MOLE_CHASER_RADIUS.getDefault();
    }

    // --- Below ground

    /** Whether {@code level}'s block at {@code pos} is ground a mole can tunnel through. */
    public static boolean isDiggable(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(DIGGABLE) && level.getFluidState(pos).isEmpty();
    }

    /**
     * The topsoil a mole tunnels through in the column at {@code x}, {@code z}, near height {@code y}: the highest diggable block
     * from a block above to two below, with open air (or a crop, grass, a molehill, a trap) over it. Null if there's none: rock, water,
     * a path or a building.
     */
    @Nullable
    public static BlockPos topsoil(Level level, int x, int z, int y) {
        for (int dy = 1; dy >= -2; dy--) {
            BlockPos pos = new BlockPos(x, y + dy, z);
            if (!level.isLoaded(pos) || !isDiggable(level, pos)) {
                continue;
            }
            BlockPos above = pos.above();
            BlockState over = level.getBlockState(above);
            if (over.getCollisionShape(level, above).isEmpty() && level.getFluidState(above).isEmpty() || over.is(MOLEHILL.get())
                    || over.is(MOLE_TRAP.get())) {
                return pos;
            }
        }
        return null;
    }

    /** The Mole Chaser nearest {@code pos} whose rattle reaches it ({@code moleChaserRadius}), or null if none does. */
    @Nullable
    public static BlockPos chaserNear(ServerLevel level, BlockPos pos) {
        int radius = chaserRadius();
        return level.getPoiManager()
                .findAll(type -> type.is(MOLE_CHASER_POI.getKey()), chaser -> true, pos, radius + 1, PoiManager.Occupancy.ANY)
                .filter(chaser -> horizontalDistanceSqr(chaser, pos) <= (double) radius * radius && Math.abs(chaser.getY() - pos.getY()) <= 6)
                .min((a, b) -> Double.compare(a.distSqr(pos), b.distSqr(pos)))
                .orElse(null);
    }

    /** The set (empty) Mole Traps within {@code radius} blocks of {@code pos} across. */
    public static List<BlockPos> setTrapsNear(ServerLevel level, BlockPos pos, int radius) {
        return level.getPoiManager()
                .findAll(type -> type.is(MOLE_TRAP_POI.getKey()), trap -> true, pos, radius + 4, PoiManager.Occupancy.ANY)
                .filter(trap -> horizontalDistanceSqr(trap, pos) <= (double) radius * radius)
                .filter(trap -> level.getBlockEntity(trap) instanceof MoleTrapBlockEntity entity && !entity.hasMole())
                .toList();
    }

    public static double horizontalDistanceSqr(BlockPos a, BlockPos b) {
        double dx = a.getX() - b.getX();
        double dz = a.getZ() - b.getZ();
        return dx * dx + dz * dz;
    }

    // --- Keeping pests off

    /**
     * Whether a mole whose patch takes in the crop at {@code pos} eats the grubs about to settle on it first, this time
     * ({@code moleGuardChance}), day or night. Only rolls when there's a mole about, so crops far from any see the same luck
     * as before.
     */
    public static boolean eatGrubs(ServerLevel level, BlockPos pos, RandomSource random) {
        double chance = guardChance();
        if (chance <= 0.0) {
            return false;
        }
        int reach = territory();
        AABB area = new AABB(pos).inflate(reach * 2.0, 6.0, reach * 2.0);
        boolean moleAbout = !level.getEntitiesOfClass(MoleEntity.class, area, mole -> mole.isAlive() && mole.patchTakesIn(pos)).isEmpty();
        return moleAbout && random.nextDouble() < chance;
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), MoleEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
    }
}
