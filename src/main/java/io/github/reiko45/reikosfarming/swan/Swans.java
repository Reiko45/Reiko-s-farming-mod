package io.github.reiko45.reikosfarming.swan;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PlaceOnWaterBlockItem;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Swans, call ducks and Pond Algae: the pond birds that keep the water clear and look after the young ones on it.
 *
 * <ul>
 *   <li>Swans ({@link SwanEntity}) live wild in pairs on rivers and in swamps: white mute swans, now and then a black swan, and
 *       whooper swans where it's cold. They live on the water, gliding about on it, and breed on wheat, seagrass and Pond Algae.
 *       A pair that raises cygnets together is mated for life, and won't breed with any other while its mate lives. Their grey
 *       cygnets ride on their backs out on the water.</li>
 *   <li>Swans guard the young pond birds (the entity tag {@code reikosfarming:young_pond_birds}: ducklings, goslings and cygnets)
 *       within {@code swanGuardRadius} blocks: a fox, wolf or wild cat (the entity tag {@code reikosfarming:pond_predators}) that
 *       comes near one, or anything at all that hurts one, gets hissed at and driven off with blows of the wings
 *       ({@link SwanGuardGoal}). Foxes, wolves and wild cats give grown swans a wide berth. A swan hisses a warning, wings arched,
 *       at a player who comes too close to its cygnets.</li>
 *   <li>Foxes hunt young pond birds as they hunt chickens ({@code foxesHuntDucklings}), but never one out on the water or riding
 *       on a swan.</li>
 *   <li>Call ducks are a breed of duck ({@link CallDucks}): tiny, loud bantams that sound the alarm when a predator comes near the
 *       pond, sending the young ones there running for the water and the swans round about to see the trouble off. Out on the
 *       water they now and then call a wild duck down to the pond, as the old decoy ducks did.</li>
 *   <li>Pond Algae ({@link PondAlgaeBlock}) starts on the water of a pond that a Fish Feeder feeds, and spreads in the sun; while
 *       it covers half the pond, the feeder breeds no fish ({@link PondAlgae}). Swans graze it off the water, and so do call
 *       ducks, more slowly ({@link AlgaeGrazeGoal}). It grows wild in swamps, too.</li>
 * </ul>
 */
public final class Swans {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);

    /** How a cared-for swan's mood is moved by having its mate near. */
    public static final float MOOD_WITH_MATE = 10.0F;
    /** How near its mate has to be for a swan to count as with it, in blocks. */
    public static final double MATE_NEAR = 16.0;
    /** How far off a swan still finds its mate; one further away (or gone) is lost, and it may take another. */
    public static final double MATE_SEARCH = 64.0;

    // --- The swan

    public static final DeferredHolder<EntityType<?>, EntityType<SwanEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("swan", () -> EntityType.Builder.of(SwanEntity::new, MobCategory.CREATURE)
                    .sized(0.85F, 1.3F)
                    .eyeHeight(1.2F)
                    .clientTrackingRange(10)
                    .build("swan"));

    /** A white swan and its orange bill. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("swan_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0xF3F1EA, 0xE2742B, new Item.Properties()));

    /** A mute swan's soft grunts and snorts on the water. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SWAN_AMBIENT = sound("entity.swan.ambient");
    /** A whooper swan's loud whoops. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SWAN_WHOOP = sound("entity.swan.whoop");
    /** A black swan's reedy bugle. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SWAN_BUGLE = sound("entity.swan.bugle");
    /** The long hiss of a swan warning something off. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SWAN_HISS = sound("entity.swan.hiss");
    /** The heavy beat of its wings, as it strikes. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SWAN_WINGS = sound("entity.swan.wings");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWAN_HURT = sound("entity.swan.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWAN_DEATH = sound("entity.swan.death");
    /** A call duck's alarm: loud, fast, high quacks, heard across the farm. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CALL_DUCK_ALARM = sound("entity.call_duck.alarm");

    // --- Pond Algae

    public static final DeferredBlock<PondAlgaeBlock> POND_ALGAE = ModRegistries.BLOCKS.register("pond_algae",
            () -> new PondAlgaeBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PLANT)
                    .instabreak()
                    .noCollission()
                    .noOcclusion()
                    .randomTicks()
                    .sound(SoundType.LILY_PAD)
                    .pushReaction(PushReaction.DESTROY)));
    /** Set on still water like a lily pad. */
    public static final DeferredItem<PlaceOnWaterBlockItem> POND_ALGAE_ITEM = ModRegistries.ITEMS.register("pond_algae",
            () -> new PlaceOnWaterBlockItem(POND_ALGAE.get(), new Item.Properties()));

    /** The swan's spawn egg, after the goose's. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);

    // --- Tags

    /** What swans eat, breed on and follow: wheat, seagrass and Pond Algae. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("swan_food"));
    /** Biomes swans live wild in. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_swans"));
    /** Biomes Pond Algae grows wild in: swamps. */
    public static final TagKey<Biome> HAS_WILD_ALGAE = TagKey.create(Registries.BIOME, ReikosFarming.id("has_wild_pond_algae"));
    /** The pond birds whose young swans guard, call ducks warn and foxes hunt: ducks, geese and swans. */
    public static final TagKey<EntityType<?>> YOUNG_POND_BIRDS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("young_pond_birds"));
    /** What swans drive off and call ducks sound the alarm at: foxes, wolves and wild cats (a pet is a friend, though). */
    public static final TagKey<EntityType<?>> POND_PREDATORS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("pond_predators"));
    /** Animals that keep away from grown swans: foxes, wolves and wild cats. */
    public static final TagKey<EntityType<?>> AFRAID_OF_SWANS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("afraid_of_swans"));

    /** Animals that have been given their goals about swans and young pond birds, so they're only given once. */
    private static final Map<Entity, Boolean> GIVEN_GOALS = new WeakHashMap<>();

    private Swans() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), SwanEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        NeoForge.EVENT_BUS.addListener(Swans::onEntityJoinLevel);
    }

    /** Foxes learn to hunt young pond birds; foxes, wolves and wild cats learn to keep away from grown swans. */
    private static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof PathfinderMob mob) || mob instanceof SwanEntity
                || GIVEN_GOALS.containsKey(mob)) {
            return;
        }
        boolean given = false;
        if (mob instanceof Fox fox) {
            fox.targetSelector.addGoal(5, new NearestAttackableTargetGoal<>(fox, Animal.class, 10, false, false,
                    Swans::isHuntable));
            given = true;
        }
        if (mob.getType().is(AFRAID_OF_SWANS)) {
            mob.goalSelector.addGoal(2, new AvoidEntityGoal<>(mob, SwanEntity.class, 6.0F, 1.2, 1.5,
                    swan -> !swan.isBaby() && !(mob instanceof TamableAnimal pet && pet.isTame())));
            given = true;
        }
        if (given) {
            GIVEN_GOALS.put(mob, Boolean.TRUE);
        }
    }

    /** Whether {@code mob} has been given its goals about swans and young pond birds. */
    public static boolean knowsAboutSwans(Entity mob) {
        return GIVEN_GOALS.containsKey(mob);
    }

    // --- Young pond birds and their enemies

    /**
     * Whether a fox would hunt {@code entity}: a young pond bird on dry land. Ducklings out on the water, and cygnets riding on a
     * swan, are safe from foxes.
     */
    public static boolean isHuntable(LivingEntity entity) {
        return foxesHuntDucklings() && isYoungPondBird(entity) && !entity.isInWater() && !entity.isPassenger();
    }

    /** Whether {@code entity} is a duckling, gosling or cygnet: a young one of {@link #YOUNG_POND_BIRDS}. */
    public static boolean isYoungPondBird(Entity entity) {
        return entity instanceof Animal animal && animal.isBaby() && animal.isAlive() && animal.getType().is(YOUNG_POND_BIRDS);
    }

    /** Whether {@code entity} is the kind of animal swans drive off: in {@link #POND_PREDATORS}, and nobody's pet. */
    public static boolean isPredator(Entity entity) {
        return entity instanceof LivingEntity living && living.isAlive() && !living.isSpectator() && !(living instanceof Player)
                && !(living instanceof SwanEntity) && living.getType().is(POND_PREDATORS)
                && !(living instanceof TamableAnimal pet && pet.isTame());
    }

    /** The nearest predator within {@code radius} blocks of {@code watcher} that it can see, or null. */
    @Nullable
    public static LivingEntity nearestPredator(LivingEntity watcher, double radius) {
        if (radius <= 0) {
            return null;
        }
        LivingEntity nearest = null;
        double best = radius * radius;
        for (LivingEntity living : watcher.level().getEntitiesOfClass(LivingEntity.class, watcher.getBoundingBox().inflate(radius, 4.0, radius),
                entity -> isPredator(entity) && watcher.hasLineOfSight(entity))) {
            double distance = living.distanceToSqr(watcher);
            if (distance <= best) {
                best = distance;
                nearest = living;
            }
        }
        return nearest;
    }

    /** The young pond birds within {@code radius} blocks of {@code entity}. */
    public static List<Animal> youngPondBirdsNear(Entity entity, double radius) {
        return entity.level().getEntitiesOfClass(Animal.class, entity.getBoundingBox().inflate(radius, 4.0, radius),
                animal -> animal != entity && isYoungPondBird(animal) && animal.distanceToSqr(entity) <= radius * radius);
    }

    /** The grown swans within {@code radius} blocks of {@code entity}. */
    public static List<SwanEntity> swansNear(Entity entity, double radius) {
        return entity.level().getEntitiesOfClass(SwanEntity.class, entity.getBoundingBox().inflate(radius, 8.0, radius),
                swan -> swan != entity && swan.isAlive() && !swan.isBaby() && swan.distanceToSqr(entity) <= radius * radius);
    }

    /** Everything in {@code area} that's a grown swan. */
    public static List<SwanEntity> swansIn(ServerLevel level, AABB area) {
        return level.getEntitiesOfClass(SwanEntity.class, area, swan -> swan.isAlive() && !swan.isBaby());
    }

    // --- Mood

    /** A cared-for swan is happier with its mate near, for {@link io.github.reiko45.reikosfarming.care.AnimalCare#moodTarget}. */
    public static float moodShift(Animal animal) {
        return animal instanceof SwanEntity swan && swan.isWithMate() ? MOOD_WITH_MATE : 0.0F;
    }

    /** Why a swan's mood is as it is, for {@link io.github.reiko45.reikosfarming.care.AnimalCare#reasons}. */
    public static void addReasons(Animal animal, List<Component> reasons) {
        if (animal instanceof SwanEntity swan && swan.isWithMate()) {
            reasons.add(Component.translatable("care.reikosfarming.reason.swan_mate"));
        }
    }

    // --- Config

    public static int guardRadius() {
        return Config.SPEC.isLoaded() ? Config.SWAN_GUARD_RADIUS.get() : Config.SWAN_GUARD_RADIUS.getDefault();
    }

    public static int grazeRadius() {
        return Config.SPEC.isLoaded() ? Config.SWAN_GRAZE_RADIUS.get() : Config.SWAN_GRAZE_RADIUS.getDefault();
    }

    public static int grazeTime() {
        return Config.SPEC.isLoaded() ? Config.SWAN_GRAZE_TIME.get() : Config.SWAN_GRAZE_TIME.getDefault();
    }

    public static boolean cygnetRides() {
        return Config.SPEC.isLoaded() ? Config.CYGNET_RIDES.get() : Config.CYGNET_RIDES.getDefault();
    }

    public static boolean foxesHuntDucklings() {
        return Config.SPEC.isLoaded() ? Config.FOXES_HUNT_DUCKLINGS.get() : Config.FOXES_HUNT_DUCKLINGS.getDefault();
    }

    public static int alarmRadius() {
        return Config.SPEC.isLoaded() ? Config.SWAN_ALARM_RADIUS.get() : Config.SWAN_ALARM_RADIUS.getDefault();
    }
}
