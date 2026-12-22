package io.github.reiko45.reikosfarming.wombat;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import io.github.reiko45.reikosfarming.den.Dens;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Wombats: low, solid, cheerful bulldozers that dig burrows and leave cube-shaped droppings.
 *
 * <ul>
 *   <li>A wombat ({@link WombatEntity}) sleeps by day in its {@link WombatBurrowBlock burrow}, which it digs itself
 *       ({@code wombatsDig}) in earth away from tilled fields, and comes out at dusk to graze.</li>
 *   <li>Frightened, it runs, faster than you'd think, and dives down the nearest burrow. Its rump is solid gristle: a blow from
 *       behind hardly hurts it.</li>
 *   <li>Every night it leaves a few {@link WombatCubesBlock Wombat Cubes} near home, stacked where others will see them. They're as
 *       good as Growth Fertilizer.</li>
 * </ul>
 */
public final class Wombats {
    /** Its coats, in order. */
    public static final List<String> COATS = List.of("brown", "dark", "sandy", "grey");
    /** How far a wombat looks for a burrow. */
    public static final int BURROW_SEARCH = 20;
    /** How much of a blow from behind gets through to it. */
    public static final float RUMP_ARMOUR = 0.25F;
    /** How many piles of cubes it leaves round its burrow before it's marked enough, and how far round they lie. */
    public static final int MAX_PILES = 3;
    public static final int MARK_REACH = 6;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** Low grunts, and a huff. */
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT = sound("entity.wombat.ambient");
    /** Claws throwing earth. */
    public static final DeferredHolder<SoundEvent, SoundEvent> DIG = sound("entity.wombat.dig");
    /** A blow landing on that rump. */
    public static final DeferredHolder<SoundEvent, SoundEvent> RUMP = sound("entity.wombat.rump");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.wombat.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.wombat.death");

    public static final DeferredHolder<EntityType<?>, EntityType<WombatEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("wombat", () -> EntityType.Builder.of(WombatEntity::new, MobCategory.CREATURE)
                    .sized(0.8F, 0.7F)
                    .eyeHeight(0.45F)
                    .clientTrackingRange(8)
                    .build("wombat"));
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("wombat_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x6E5747, 0x2B2321, new Item.Properties()));

    public static final DeferredBlock<WombatBurrowBlock> BURROW = ModRegistries.BLOCKS.register("wombat_burrow",
            () -> new WombatBurrowBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIRT)
                    .strength(0.8F)
                    .sound(SoundType.GRAVEL)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> BURROW_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(BURROW);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WombatBurrowBlockEntity>> BURROW_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("wombat_burrow",
                    () -> BlockEntityType.Builder.of(WombatBurrowBlockEntity::new, BURROW.get()).build(null));
    /** So wombats find the burrows round them quickly. */
    public static final DeferredHolder<PoiType, PoiType> BURROW_POI = ModRegistries.POI_TYPES.register("wombat_burrow",
            () -> new PoiType(ImmutableSet.copyOf(BURROW.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final DeferredBlock<WombatCubesBlock> CUBES = ModRegistries.BLOCKS.register("wombat_cubes",
            () -> new WombatCubesBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_BROWN)
                    .strength(0.1F)
                    .sound(SoundType.ROOTED_DIRT)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<WombatCubesItem> CUBES_ITEM = ModRegistries.ITEMS.register("wombat_cubes",
            () -> new WombatCubesItem(CUBES.get(), new Item.Properties()));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(BURROW_ITEM, CUBES_ITEM);

    // --- Tags

    /** What wombats eat out of your hand, and breed on. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("wombat_food"));
    /** The ground they dig in. */
    public static final TagKey<Block> DIGGABLE = BlockTags.create(ReikosFarming.id("wombat_diggable"));
    /** Biomes wombats live wild in. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_wombats"));

    private Wombats() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    // --- Config

    public static boolean dig() {
        return Config.SPEC.isLoaded() ? Config.WOMBATS_DIG.get() : Config.WOMBATS_DIG.getDefault();
    }

    /** The chance a wombat leaves a few cubes on any one night. */
    public static double cubeChance() {
        return Config.SPEC.isLoaded() ? Config.WOMBAT_CUBE_CHANCE.get() : Config.WOMBAT_CUBE_CHANCE.getDefault();
    }

    // --- Burrows and piles

    /** The burrows within {@code radius} blocks of {@code pos}, nearest first. */
    public static List<DenBlockEntity> burrowsNear(ServerLevel level, BlockPos pos, int radius) {
        return Dens.near(level, BURROW_POI.getKey(), pos, radius);
    }

    /** Which way a burrow dug at {@code pos} could open: onto level ground with room to walk out, on {@code first} if it can; or null. */
    @Nullable
    public static Direction mouthSide(Level level, BlockPos pos, Direction first) {
        for (Direction side : new Direction[] {first, first.getClockWise(), first.getCounterClockWise(), first.getOpposite()}) {
            BlockPos front = pos.relative(side);
            if (level.getBlockState(front).getCollisionShape(level, front).isEmpty() && level.getFluidState(front).isEmpty()
                    && level.getBlockState(front.below()).isFaceSturdy(level, front.below(), Direction.UP)) {
                return side;
            }
        }
        return null;
    }

    /** How many piles of cubes lie within {@value #MARK_REACH} blocks of {@code pos}. */
    public static int pilesNear(Level level, BlockPos pos) {
        int piles = 0;
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-MARK_REACH, -2, -MARK_REACH), pos.offset(MARK_REACH, 2, MARK_REACH))) {
            if (level.getBlockState(at).is(CUBES)) {
                piles++;
            }
        }
        return piles;
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), WombatEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
    }
}
