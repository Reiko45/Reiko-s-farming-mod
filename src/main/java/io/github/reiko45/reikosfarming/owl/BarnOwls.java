package io.github.reiko45.reikosfarming.owl;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Barn owls: the night shift to the barn cats' day.
 *
 * <ul>
 *   <li>An {@link OwlBoxBlock Owl Box} hung up in the barn (or anywhere) is a home for a barn owl. An empty one near a player
 *       draws in a wild owl now and then at night ({@code owlArrivalChance} a minute); an owl from a spawn egg, or one whose
 *       box is gone, moves into the nearest empty box by itself.</li>
 *   <li>By day its owl roosts inside, asleep (you can see its pale face in the hole). At dusk it flies out to hunt mice
 *       within {@code owlBoxRadius} blocks of its box, swoops on the ones it hears and catches them, and brings each catch
 *       home: a while later it coughs up an Owl Pellet, kept in the box until you take it. At dawn it goes back to roost.</li>
 *   <li>While its owl lives there, no mouse moves in at a store within {@code owlBoxRadius} blocks of the box at night (see
 *       {@link io.github.reiko45.reikosfarming.mice.Mice}); by day the cats keep watch.</li>
 *   <li>Owl Pellets (fur and tiny bones) crumble into bone meal, or go on the compost.</li>
 * </ul>
 */
public final class BarnOwls {
    /** How often a wild owl may come to an empty box, in ticks. */
    public static final int ARRIVAL_INTERVAL = 1200;
    /** How far round each player empty boxes are looked over for an owl to come to. */
    public static final int ARRIVAL_REACH = 48;
    /** How far a homeless owl looks for an empty box to move into. */
    public static final int BOX_SEARCH = 32;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> OWL_SCREECH = sound("entity.barn_owl.screech");
    public static final DeferredHolder<SoundEvent, SoundEvent> OWL_HURT = sound("entity.barn_owl.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> OWL_DEATH = sound("entity.barn_owl.death");

    public static final DeferredHolder<EntityType<?>, EntityType<BarnOwlEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("barn_owl", () -> EntityType.Builder.of(BarnOwlEntity::new, MobCategory.CREATURE)
                    .sized(0.5F, 0.75F)
                    .eyeHeight(0.62F)
                    .clientTrackingRange(8)
                    .build("barn_owl"));

    /** A golden-buff back and a white face. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("barn_owl_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0xD4A262, 0xF4EEE4, new Item.Properties()));

    public static final DeferredBlock<OwlBoxBlock> OWL_BOX = ModRegistries.BLOCKS.register("owl_box",
            () -> new OwlBoxBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> OWL_BOX_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(OWL_BOX);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<OwlBoxBlockEntity>> OWL_BOX_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("owl_box",
                    () -> BlockEntityType.Builder.of(OwlBoxBlockEntity::new, OWL_BOX.get()).build(null));
    /** So owls and stores find the boxes round them quickly. */
    public static final DeferredHolder<PoiType, PoiType> OWL_BOX_POI = ModRegistries.POI_TYPES.register("owl_box",
            () -> new PoiType(ImmutableSet.copyOf(OWL_BOX.get().getStateDefinition().getPossibleStates()), 0, 1));

    /** A barn owl's pellet: the fur and tiny bones of the mice it ate, coughed up. */
    public static final DeferredItem<Item> OWL_PELLET = ModRegistries.ITEMS.registerSimpleItem("owl_pellet");

    /** The spawn egg, after the mouse's. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    /** The Owl Box and its pellets, after the Cat Basket. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(OWL_BOX_ITEM, OWL_PELLET);

    private BarnOwls() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    // --- Config

    public static int boxRadius() {
        return Config.SPEC.isLoaded() ? Config.OWL_BOX_RADIUS.get() : Config.OWL_BOX_RADIUS.getDefault();
    }

    public static double arrivalChance() {
        return Config.SPEC.isLoaded() ? Config.OWL_ARRIVAL_CHANCE.get() : Config.OWL_ARRIVAL_CHANCE.getDefault();
    }

    // --- Night and day

    /** Whether it's night in {@code level}: when owls are out hunting. Never in a dimension without days. */
    public static boolean isNight(Level level) {
        return level.isNight();
    }

    // --- Boxes

    /** The Owl Boxes within {@code radius} blocks of {@code pos}, nearest first. */
    public static List<OwlBoxBlockEntity> boxesNear(ServerLevel level, BlockPos pos, int radius) {
        return level.getPoiManager()
                .findAll(type -> type.is(OWL_BOX_POI.getKey()), boxPos -> true, pos, radius, PoiManager.Occupancy.ANY)
                .sorted((a, b) -> Double.compare(a.distSqr(pos), b.distSqr(pos)))
                .map(boxPos -> level.getBlockEntity(boxPos) instanceof OwlBoxBlockEntity box ? box : null)
                .filter(box -> box != null)
                .toList();
    }

    /** The nearest Owl Box within {@code radius} blocks of {@code pos} that no owl lives in, if any. */
    public static Optional<OwlBoxBlockEntity> emptyBoxNear(ServerLevel level, BlockPos pos, int radius) {
        return boxesNear(level, pos, radius).stream().filter(box -> !box.hasResident()).findFirst();
    }

    /** Whether an owl lives in an Owl Box within {@code owlBoxRadius} blocks of {@code pos}: it hunts round there at night. */
    public static boolean livedInBoxNear(Level level, BlockPos pos) {
        return level instanceof ServerLevel server
                && boxesNear(server, pos, boxRadius()).stream().anyMatch(box -> box.hasResident()
                        && box.getBlockPos().distSqr(pos) <= (double) boxRadius() * boxRadius());
    }

    /** Whether a barn owl keeps watch over {@code pos} now: at night, with an owl living in a box within reach. */
    public static boolean watchesOver(Level level, BlockPos pos) {
        return isNight(level) && livedInBoxNear(level, pos);
    }

    // --- Owls coming to live in empty boxes

    /**
     * Once a minute at night in each level: with {@code owlArrivalChance}, a wild owl comes to each empty Owl Box within
     * {@value #ARRIVAL_REACH} blocks of a player.
     */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % ARRIVAL_INTERVAL != 0 || !isNight(level)) {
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
            for (OwlBoxBlockEntity box : boxesNear(level, player.blockPosition(), ARRIVAL_REACH)) {
                if (seen.add(box.getBlockPos().asLong()) && !box.hasResident() && level.getRandom().nextDouble() < chance) {
                    arrive(level, box, level.getRandom());
                }
            }
        }
    }

    /**
     * A wild owl flies in from somewhere off over the fields to live in {@code box}: it appears up in the air 12 to 20 blocks
     * away and makes for the box. Returns the owl, or null if the box is taken or there's no open sky for it to come from.
     */
    @Nullable
    public static BarnOwlEntity arrive(ServerLevel level, OwlBoxBlockEntity box, RandomSource random) {
        if (box.hasResident()) {
            return null;
        }
        BlockPos at = box.getBlockPos();
        for (int tries = 0; tries < 8; tries++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            int distance = 12 + random.nextInt(9);
            int x = at.getX() + Mth.floor(Mth.cos(angle) * distance);
            int z = at.getZ() + Mth.floor(Mth.sin(angle) * distance);
            if (!level.isLoaded(new BlockPos(x, at.getY(), z))) {
                continue;
            }
            int y = Math.max(at.getY() + 4, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 3);
            BlockPos spot = new BlockPos(x, y, z);
            BarnOwlEntity owl = ENTITY.get().create(level);
            if (owl == null) {
                return null;
            }
            owl.moveTo(x + 0.5, y, z + 0.5, random.nextFloat() * 360.0F, 0.0F);
            if (!level.noCollision(owl) || !level.getFluidState(spot).isEmpty()) {
                owl.discard();
                continue;
            }
            owl.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
            level.addFreshEntity(owl);
            box.takeIn(owl);
            return owl;
        }
        return null;
    }

    /** Where an owl comes out of (and goes into) {@code box}: just in front of its hole. */
    public static net.minecraft.world.phys.Vec3 doorOf(BlockPos box, Direction facing) {
        return net.minecraft.world.phys.Vec3.atCenterOf(box).add(facing.getStepX() * 0.85, 0.05, facing.getStepZ() * 0.85);
    }

    // --- Events

    /** An owl that dies leaves its box empty for another. */
    private static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof BarnOwlEntity owl && owl.level() instanceof ServerLevel level) {
            OwlBoxBlockEntity box = owl.homeBox();
            if (box != null && box.isHomeOf(owl)) {
                box.forgetResident();
            }
        }
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), BarnOwlEntity.createAttributes().build()));
        NeoForge.EVENT_BUS.addListener(BarnOwls::onLevelTick);
        NeoForge.EVENT_BUS.addListener(BarnOwls::onLivingDeath);
    }
}
