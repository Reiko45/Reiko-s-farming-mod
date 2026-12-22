package io.github.reiko45.reikosfarming.predator;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dog.WorkingDogs;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Coyotes and bobcats: the hunters that come round the farm at night after small livestock, and the guard animals that see
 * them off.
 *
 * <ul>
 *   <li>Both ({@link PredatorEntity}) sleep by day and hunt at night ({@code predatorsHunt}): they creep up on a hen, a rabbit
 *       or a lamb out in the open, rush it, and make off with the meat. One kill is enough for a night
 *       ({@code predatorKillsPerNight}), an animal with a name is left alone ({@code predatorsSpareNamed}), and mice and wild
 *       rabbits do them just as well.</li>
 *   <li>{@link CoyoteEntity Coyotes} go about the open country in small packs, howling to each other in the dark. A fence stops
 *       them.</li>
 *   <li>{@link BobcatEntity Bobcats} hunt alone in the woods, and leap an ordinary fence to get at what's behind it: a Game Fence
 *       or a roof over the pen stops them. A Live Trap baited with raw chicken or rabbit catches one.</li>
 *   <li>Neither will face a dog, or a person. A Farm Dog, a goose, or a llama, donkey or mule standing guard
 *       ({@link GuardLivestockGoal}) that sees one coming raises the alarm and sees it off, and it doesn't try again that
 *       night.</li>
 * </ul>
 */
public final class Predators {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A coyote's rising, yodelling howl. */
    public static final DeferredHolder<SoundEvent, SoundEvent> COYOTE_HOWL = sound("entity.coyote.howl");
    /** A coyote's quick yips. */
    public static final DeferredHolder<SoundEvent, SoundEvent> COYOTE_YIP = sound("entity.coyote.yip");
    public static final DeferredHolder<SoundEvent, SoundEvent> COYOTE_HURT = sound("entity.coyote.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> COYOTE_DEATH = sound("entity.coyote.death");
    /** A bobcat's low, grating growl. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BOBCAT_GROWL = sound("entity.bobcat.growl");
    /** A bobcat's hiss as it rushes, or runs. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BOBCAT_HISS = sound("entity.bobcat.hiss");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOBCAT_HURT = sound("entity.bobcat.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOBCAT_DEATH = sound("entity.bobcat.death");

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<CoyoteEntity>> COYOTE =
            ModRegistries.ENTITY_TYPES.register("coyote", () -> EntityType.Builder.of(CoyoteEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 0.8F)
                    .eyeHeight(0.65F)
                    .clientTrackingRange(10)
                    .build("coyote"));
    public static final DeferredHolder<EntityType<?>, EntityType<BobcatEntity>> BOBCAT =
            ModRegistries.ENTITY_TYPES.register("bobcat", () -> EntityType.Builder.of(BobcatEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 0.65F)
                    .eyeHeight(0.5F)
                    .clientTrackingRange(10)
                    .build("bobcat"));

    /** A coyote's grizzled grey back and tawny legs. */
    public static final DeferredItem<DeferredSpawnEggItem> COYOTE_SPAWN_EGG = ModRegistries.ITEMS.register("coyote_spawn_egg",
            () -> new DeferredSpawnEggItem(COYOTE, 0x9A8F80, 0xB98652, new Item.Properties()));
    /** A bobcat's tawny coat and dark spots. */
    public static final DeferredItem<DeferredSpawnEggItem> BOBCAT_SPAWN_EGG = ModRegistries.ITEMS.register("bobcat_spawn_egg",
            () -> new DeferredSpawnEggItem(BOBCAT, 0xB08A5E, 0x3F2F22, new Item.Properties()));

    /** After the raccoon's and the others': the night's hunters. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(COYOTE_SPAWN_EGG, BOBCAT_SPAWN_EGG);

    // --- Tags

    /** What they hunt, grown or not: farm birds, rabbits and other small animals, and mice. */
    public static final TagKey<EntityType<?>> PREY = entityTag("predator_prey");
    /** What they hunt only while it's young: lambs, kids, piglets and the like. */
    public static final TagKey<EntityType<?>> YOUNG_PREY = entityTag("predator_young_prey");
    /** What they won't go near: dogs, wolves, bears and iron golems. */
    public static final TagKey<EntityType<?>> THREATS = entityTag("predator_threats");
    /** The animals that stand guard over the others: llamas, donkeys and mules. */
    public static final TagKey<EntityType<?>> GUARDS = entityTag("guards_livestock");
    /** What guard animals see off: coyotes, bobcats and foxes. */
    public static final TagKey<EntityType<?>> LIVESTOCK_PREDATORS = entityTag("livestock_predators");
    /** The meat they make off with after a kill. */
    public static final TagKey<Item> MEAT = ItemTags.create(ReikosFarming.id("predator_meat"));
    /** What a bobcat goes into a Live Trap for: raw chicken and rabbit. */
    public static final TagKey<Item> BOBCAT_BAIT = ItemTags.create(ReikosFarming.id("bobcat_bait"));
    /** Biomes each lives wild in. */
    public static final TagKey<Biome> COYOTES_SPAWN_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_coyotes"));
    public static final TagKey<Biome> BOBCATS_SPAWN_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_bobcats"));

    private Predators() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static TagKey<EntityType<?>> entityTag(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id(name));
    }

    // --- Config

    public static boolean hunt() {
        return Config.SPEC.isLoaded() ? Config.PREDATORS_HUNT.get() : Config.PREDATORS_HUNT.getDefault();
    }

    public static int huntRadius() {
        return Config.SPEC.isLoaded() ? Config.PREDATOR_HUNT_RADIUS.get() : Config.PREDATOR_HUNT_RADIUS.getDefault();
    }

    public static int killsPerNight() {
        return Config.SPEC.isLoaded() ? Config.PREDATOR_KILLS_PER_NIGHT.get() : Config.PREDATOR_KILLS_PER_NIGHT.getDefault();
    }

    public static boolean spareNamed() {
        return Config.SPEC.isLoaded() ? Config.PREDATORS_SPARE_NAMED.get() : Config.PREDATORS_SPARE_NAMED.getDefault();
    }

    /** How far off a guard animal spots a predator, 0 for no guarding. */
    public static int guardRadius() {
        return Config.SPEC.isLoaded() ? Config.LIVESTOCK_GUARD_RADIUS.get() : Config.LIVESTOCK_GUARD_RADIUS.getDefault();
    }

    // --- Prey

    /**
     * Whether a coyote or bobcat would hunt {@code entity}: small livestock and other little animals ({@link #PREY}), and the young
     * of the bigger ones ({@link #YOUNG_PREY}). Not one with a name (unless {@code predatorsSpareNamed} is off), someone's pet, or
     * one out on the water, where they won't follow.
     */
    public static boolean isPrey(Entity entity) {
        return isFairGame(entity) && (entity.getType().is(PREY) || ((LivingEntity) entity).isBaby() && entity.getType().is(YOUNG_PREY));
    }

    /** Whether {@code entity}, whatever kind it is, could be hunted: not named, somebody's pet, out on the water, being carried or in a guardian dog's care. */
    public static boolean isFairGame(Entity entity) {
        if (!(entity instanceof LivingEntity living) || !living.isAlive() || living.isInvulnerable() || living.isInWater()
                || living.isPassenger() || WorkingDogs.isGuarded(living)) {
            return false;
        }
        return !(spareNamed() && living.hasCustomName()) && !(living instanceof OwnableEntity pet && pet.getOwnerUUID() != null);
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(COYOTE.get(), CoyoteEntity.createAttributes().build());
            event.put(BOBCAT.get(), BobcatEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            for (EntityType<? extends Animal> type : List.of(COYOTE.get(), BOBCAT.get())) {
                event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
        });
        NeoForge.EVENT_BUS.addListener(GuardLivestockGoal::onEntityJoinLevel);
    }
}
