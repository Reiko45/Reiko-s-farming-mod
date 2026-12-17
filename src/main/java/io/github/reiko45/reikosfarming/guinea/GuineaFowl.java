package io.github.reiko45.reikosfarming.guinea;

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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Guinea fowl: noisy, speckled birds that roam the farm in a flock, eat the ticks off the livestock and the bugs off the
 * crops, and raise the alarm at anything that comes creeping in the night.
 *
 * <ul>
 *   <li>Guinea fowl ({@link GuineaFowlEntity}) live wild on the savanna, in pearl grey, lavender, royal purple and the odd white,
 *       and breed on seeds and corn. They range further than hens, and keep together as a flock.</li>
 *   <li>They forage ({@link GuineaForageGoal}): they peck the ticks off cows, sheep, goats, horses, camels and the rest of the
 *       livestock (see {@link Ticks}), and the bugs off crops, within {@code guineaForageRadius} blocks. While a grown guinea
 *       fowl is about, the animals near it pick up no new ticks.</li>
 *   <li>They keep watch: when a monster, a fox or a wild wolf comes within {@code guineaAlarmRadius} blocks, a guinea fowl
 *       raises the alarm, a rattling racket the whole flock takes up, loud enough to hear across the farm, and the intruder glows
 *       for a few seconds. They don't fight it: they scatter, or stay put up on their roost. At night the alarm also tells
 *       whoever can hear it what's coming and from which way ({@code guineaNightWarnings}).</li>
 *   <li>At dusk they flutter up to roost on a fence, a wall or a bush ({@link GuineaRoostGoal}), where they see further.</li>
 *   <li>They lay small, speckled Guinea Eggs (into a Nesting Box nearby, like hens), which cook and bake like eggs and hatch
 *       into keets in an Incubator, and drop a feather now and then. Raw Guinea Fowl roasts like chicken.</li>
 * </ul>
 */
public final class GuineaFowl {
    /** The two-note "buck-wheat" call, the alarm rattle, the hurt squawk and the dying one, drawn up for this mod. */
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> GUINEA_AMBIENT = sound("entity.guinea_fowl.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUINEA_ALARM = sound("entity.guinea_fowl.alarm");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUINEA_HURT = sound("entity.guinea_fowl.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> GUINEA_DEATH = sound("entity.guinea_fowl.death");

    public static final DeferredHolder<EntityType<?>, EntityType<GuineaFowlEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("guinea_fowl", () -> EntityType.Builder.of(GuineaFowlEntity::new, MobCategory.CREATURE)
                    .sized(0.55F, 0.8F)
                    .eyeHeight(0.72F)
                    .clientTrackingRange(10)
                    .build("guinea_fowl"));

    /** A pearl guinea fowl's slate grey and its white speckles. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("guinea_fowl_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x3E4250, 0xE8E6EE, new Item.Properties()));

    /** A small, pointed, cream egg freckled with brown. */
    public static final DeferredItem<Item> GUINEA_EGG = ModRegistries.ITEMS.register("guinea_egg",
            () -> new GuineaEggItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> RAW_GUINEA_FOWL = ModRegistries.ITEMS.registerSimpleItem("raw_guinea_fowl",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).build()));
    /** Darker and gamier than chicken. */
    public static final DeferredItem<Item> ROAST_GUINEA_FOWL = ModRegistries.ITEMS.registerSimpleItem("roast_guinea_fowl",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(7).saturationModifier(0.7F).build()));

    /** What guinea fowl eat, breed on and follow: seeds and corn. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("guinea_fowl_food"));
    /** Biomes guinea fowl live wild in: the savanna. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_guinea_fowl"));
    /** Animals guinea fowl raise the alarm at, as well as monsters: foxes and wolves (a tame wolf is a friend, though). */
    public static final TagKey<EntityType<?>> INTRUDERS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("guinea_fowl_intruders"));
    /** Monsters guinea fowl pay no mind to at all. Empty to begin with. */
    public static final TagKey<EntityType<?>> IGNORES = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("guinea_fowl_ignore"));
    /** What guinea fowl roost on at night: fences, walls and leaves. */
    public static final TagKey<Block> PERCHES = BlockTags.create(ReikosFarming.id("guinea_fowl_perches"));

    /** The spawn egg goes with the other animals'; the egg and the meat go with the other goods. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(GUINEA_EGG, RAW_GUINEA_FOWL, ROAST_GUINEA_FOWL);

    /** How far away a night warning reaches: as far as the alarm can be heard. */
    public static final double WARN_REACH = 48.0;
    /** Ticks before the same player is warned again. */
    public static final long WARN_AGAIN = 200L;

    /** When each player was last warned, so a long alarm doesn't fill their screen. */
    private static final Map<Player, Long> LAST_WARNED = new WeakHashMap<>();

    private GuineaFowl() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) ->
                event.put(ENTITY.get(), GuineaFowlEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        Ticks.register(modEventBus);
    }

    // ---- config

    public static boolean alarmEnabled() {
        return Config.SPEC.isLoaded() ? Config.GUINEA_ALARM.get() : Config.GUINEA_ALARM.getDefault();
    }

    public static int alarmRadius() {
        return Config.SPEC.isLoaded() ? Config.GUINEA_ALARM_RADIUS.get() : Config.GUINEA_ALARM_RADIUS.getDefault();
    }

    public static boolean nightWarnings() {
        return Config.SPEC.isLoaded() ? Config.GUINEA_NIGHT_WARNINGS.get() : Config.GUINEA_NIGHT_WARNINGS.getDefault();
    }

    public static int forageRadius() {
        return Config.SPEC.isLoaded() ? Config.GUINEA_FORAGE_RADIUS.get() : Config.GUINEA_FORAGE_RADIUS.getDefault();
    }

    // ---- keeping watch

    /**
     * Whether {@code entity} is the kind of thing guinea fowl raise the alarm at: a monster (bar the ones in {@link #IGNORES}),
     * or an animal in {@link #INTRUDERS} that isn't someone's pet. Never a player, nor another guinea fowl.
     */
    public static boolean isIntruderKind(Entity entity) {
        if (!(entity instanceof LivingEntity living) || living instanceof Player || living instanceof GuineaFowlEntity) {
            return false;
        }
        EntityType<?> type = living.getType();
        if (type.is(IGNORES)) {
            return false;
        }
        boolean intruder = living instanceof Enemy || type.is(INTRUDERS);
        return intruder && !(living instanceof TamableAnimal pet && pet.isTame());
    }

    /** The nearest living intruder {@code guinea} can see within {@code radius} blocks (and 6 up or down), or null. */
    @Nullable
    public static LivingEntity findIntruder(GuineaFowlEntity guinea, double radius) {
        if (radius <= 0) {
            return null;
        }
        AABB area = guinea.getBoundingBox().inflate(radius, 6.0, radius);
        LivingEntity nearest = null;
        double best = radius * radius;
        for (LivingEntity living : guinea.level().getEntitiesOfClass(LivingEntity.class, area,
                entity -> isIntruderKind(entity) && entity.isAlive() && !entity.isSpectator() && guinea.hasLineOfSight(entity))) {
            double distance = living.distanceToSqr(guinea);
            if (distance <= best) {
                best = distance;
                nearest = living;
            }
        }
        return nearest;
    }

    /** Whether it's night where {@code level} is: guinea fowl roost, and their alarms warn players. */
    public static boolean isNight(Level level) {
        long time = level.getDayTime() % 24000L;
        return time >= 12500L && time < 23500L;
    }

    /**
     * Tells each player within earshot of {@code guinea}'s alarm (and not told in the last {@value #WARN_AGAIN} ticks) what
     * it's calling about and from which way, e.g. "Guinea fowl alarm: Zombie, 14 blocks north-east". Returns how many it told.
     */
    public static int warnPlayers(ServerLevel level, GuineaFowlEntity guinea, LivingEntity intruder) {
        long now = level.getGameTime();
        int told = 0;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || player.distanceToSqr(guinea) > WARN_REACH * WARN_REACH) {
                continue;
            }
            Long last = LAST_WARNED.get(player);
            if (last != null && now - last < WARN_AGAIN && now >= last) {
                continue;
            }
            LAST_WARNED.put(player, now);
            player.displayClientMessage(warning(player, intruder), true);
            told++;
        }
        return told;
    }

    /** "Guinea fowl alarm: Zombie, 14 blocks north-east", from where {@code player} stands. */
    public static Component warning(Entity player, Entity intruder) {
        double dx = intruder.getX() - player.getX();
        double dz = intruder.getZ() - player.getZ();
        int blocks = Mth.floor(Math.sqrt(dx * dx + dz * dz));
        if (blocks < 2) {
            return Component.translatable("entity.reikosfarming.guinea_fowl.alarm_here", intruder.getDisplayName());
        }
        return Component.translatable("entity.reikosfarming.guinea_fowl.alarm", intruder.getDisplayName(), blocks,
                Component.translatable("direction.reikosfarming." + compass(dx, dz)));
    }

    /** The compass point (north, north_east, ...) a step of {@code dx}, {@code dz} goes towards. North is -z. */
    public static String compass(double dx, double dz) {
        // Degrees clockwise from north.
        double bearing = Math.toDegrees(Math.atan2(dx, -dz));
        int sector = Math.floorMod((int) Math.round(bearing / 45.0), 8);
        return switch (sector) {
            case 0 -> "north";
            case 1 -> "north_east";
            case 2 -> "east";
            case 3 -> "south_east";
            case 4 -> "south";
            case 5 -> "south_west";
            case 6 -> "west";
            default -> "north_west";
        };
    }

    /** Forgets when players were warned (for tests). */
    public static void forgetWarnings() {
        LAST_WARNED.clear();
    }
}
