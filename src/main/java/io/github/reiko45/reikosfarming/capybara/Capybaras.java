package io.github.reiko45.reikosfarming.capybara;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Capybaras: big, calm cavies (the guinea pig's giant cousins) for wet pastures, that everything else likes to be near.
 *
 * <ul>
 *   <li>Capybaras ({@link CapybaraEntity}) live wild in groups in swamps, mangrove swamps and sparse jungle, in brown, russet or
 *       (now and then) dark coats. They eat (and breed on) sugar cane, melon, wheat and corn, and graze water plants as they swim.</li>
 *   <li>They swim well and love water: a cared-for capybara is happier for a soak each day, and a little low without one. They
 *       often sit down to rest, on the bank or in the shallows; pet one (an empty hand) and it flops over to be scratched.</li>
 *   <li>Everything likes a capybara: cared-for animals within {@code capybaraCalmRadius} blocks of one are calmer and happier
 *       for it, and a lone alpaca or guinea pig counts it as company. Other farm animals now and then wander over and lounge
 *       beside a resting one ({@link LoungeByCapybaraGoal}), and small ones (the animals in {@code reikosfarming:capybara_riders}:
 *       chickens, ducks, quail, rabbits, guinea pigs and frogs) climb up and ride on its back for a while ({@link RideCapybaraGoal},
 *       {@code capybaraRiders}).</li>
 *   <li>They come from the warm south: a capybara where it's cold enough to snow is unhappy.</li>
 * </ul>
 */
public final class Capybaras {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);

    /** How a cared-for animal's mood is moved by a capybara nearby; how a capybara's is by a soak today, or none. */
    public static final float MOOD_CALMED = 10.0F;
    public static final float MOOD_SOAKED = 10.0F;
    public static final float MOOD_NO_SOAK = -10.0F;
    public static final float MOOD_PETTED = 10.0F;
    public static final float MOOD_COLD = -15.0F;

    // --- The animal

    public static final DeferredHolder<EntityType<?>, EntityType<CapybaraEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("capybara", () -> EntityType.Builder.of(CapybaraEntity::new, MobCategory.CREATURE)
                    .sized(0.95F, 0.95F)
                    .eyeHeight(0.8F)
                    .clientTrackingRange(10)
                    .build("capybara"));

    /** A brown coat and a darker face. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("capybara_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x9A7048, 0x4E3624, new Item.Properties()));

    /** Its soft clicks and whistles to the group. */
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT = sound("entity.capybara.ambient");
    /** A deep, happy purr, when it's scratched. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PURR = sound("entity.capybara.purr");
    /** Its gruff alarm bark. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.capybara.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.capybara.death");

    /** The spawn egg, after the guinea pig's. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);

    // --- Tags

    /** What capybaras eat, breed on and follow: sugar cane, melon, wheat and corn. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("capybara_food"));
    /** The small animals that climb up and ride on a capybara's back. */
    public static final TagKey<EntityType<?>> RIDERS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("capybara_riders"));
    /** Biomes capybaras live wild in. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_capybaras"));
    /** What wild capybaras spawn on: grass, and the mud and clay of swamp banks. */
    public static final TagKey<Block> SPAWNS_ON = BlockTags.create(ReikosFarming.id("capybaras_spawnable_on"));

    /** Animals that have been given the goals of lounging by (or riding on) a capybara, so they're only given once. */
    private static final Map<Entity, Boolean> GIVEN_GOALS = new WeakHashMap<>();

    private Capybaras() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), CapybaraEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Capybaras::checkSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        NeoForge.EVENT_BUS.addListener(Capybaras::onEntityJoinLevel);
    }

    /** Wild capybaras spawn on grass, mud or clay, where it's light enough for an animal to spawn. */
    public static boolean checkSpawnRules(EntityType<CapybaraEntity> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos,
            RandomSource random) {
        return level.getBlockState(pos.below()).is(SPAWNS_ON) && CapybaraEntity.isBrightEnough(level, pos);
    }

    /** Farm animals learn to lounge by a resting capybara, and the small ones to ride on one. */
    private static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof PathfinderMob mob) || mob instanceof CapybaraEntity
                || GIVEN_GOALS.containsKey(mob)) {
            return;
        }
        if (mob.getType().is(RIDERS)) {
            mob.goalSelector.addGoal(5, new RideCapybaraGoal(mob));
            GIVEN_GOALS.put(mob, Boolean.TRUE);
        } else if (mob instanceof Animal && AnimalCare.isCaredFor(mob)) {
            mob.goalSelector.addGoal(5, new LoungeByCapybaraGoal(mob));
            GIVEN_GOALS.put(mob, Boolean.TRUE);
        }
    }

    // --- Company

    /** The nearest capybara (other than {@code entity} itself) within {@code range} blocks of {@code entity}, or null. */
    @Nullable
    public static CapybaraEntity nearest(Entity entity, double range) {
        CapybaraEntity nearest = null;
        double best = Double.MAX_VALUE;
        for (CapybaraEntity capybara : entity.level().getEntitiesOfClass(CapybaraEntity.class, entity.getBoundingBox().inflate(range),
                capybara -> capybara != entity && capybara.isAlive())) {
            double distance = capybara.distanceToSqr(entity);
            if (distance <= range * range && distance < best) {
                best = distance;
                nearest = capybara;
            }
        }
        return nearest;
    }

    /** Whether a capybara (another one, for a capybara) is within {@code capybaraCalmRadius} blocks of {@code entity}. */
    public static boolean keepsCompany(Entity entity) {
        return nearest(entity, calmRadius()) != null;
    }

    /**
     * How a capybara's company (and, for a capybara, its own life) moves a cared-for animal's mood, for
     * {@link AnimalCare#moodTarget}. A capybara is happier for a soak today and a little low without one, happier for being
     * petted, and unhappy in the snow.
     */
    public static float moodShift(ServerLevel level, Animal animal) {
        float shift = keepsCompany(animal) ? MOOD_CALMED : 0.0F;
        if (animal instanceof CapybaraEntity capybara) {
            shift += capybara.soakedToday() ? MOOD_SOAKED : MOOD_NO_SOAK;
            if (capybara.pettedToday()) {
                shift += MOOD_PETTED;
            }
            if (Yaks.climate(level, capybara.blockPosition()) == Yaks.Climate.COLD) {
                shift += MOOD_COLD;
            }
        }
        return shift;
    }

    /** What a capybara's company (and its own life) does for a cared-for animal's mood, for {@link AnimalCare#reasons}. */
    public static void addReasons(Animal animal, List<Component> reasons) {
        if (!(animal.level() instanceof ServerLevel level)) {
            return;
        }
        if (animal instanceof CapybaraEntity capybara) {
            reasons.add(Component.translatable(capybara.soakedToday() ? "care.reikosfarming.reason.capybara_soaked"
                    : "care.reikosfarming.reason.capybara_no_soak"));
            if (capybara.pettedToday()) {
                reasons.add(Component.translatable("care.reikosfarming.reason.petted"));
            }
            if (Yaks.climate(level, capybara.blockPosition()) == Yaks.Climate.COLD) {
                reasons.add(Component.translatable("care.reikosfarming.reason.too_cold"));
            }
            if (keepsCompany(animal)) {
                reasons.add(Component.translatable("care.reikosfarming.reason.capybara_group"));
            }
            return;
        }
        if (keepsCompany(animal)) {
            reasons.add(Component.translatable("care.reikosfarming.reason.capybara_calm"));
        }
    }

    // --- Config

    public static double calmRadius() {
        return Config.SPEC.isLoaded() ? Config.CAPYBARA_CALM_RADIUS.get() : Config.CAPYBARA_CALM_RADIUS.getDefault();
    }

    public static boolean riders() {
        return Config.SPEC.isLoaded() ? Config.CAPYBARA_RIDERS.get() : Config.CAPYBARA_RIDERS.getDefault();
    }

    public static int rideTime() {
        return Config.SPEC.isLoaded() ? Config.CAPYBARA_RIDE_TIME.get() : Config.CAPYBARA_RIDE_TIME.getDefault();
    }
}
