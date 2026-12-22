package io.github.reiko45.reikosfarming.dog;

import com.google.common.collect.Sets;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bear.BearEntity;
import io.github.reiko45.reikosfarming.critter.NightCritter;
import io.github.reiko45.reikosfarming.downunder.DingoEntity;
import io.github.reiko45.reikosfarming.predator.PredatorEntity;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.savanna.SafariAnimal;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * The working breeds: dogs with a job of their own, that isn't herding. They tame with a bone, stay, follow and work where they're told,
 * wear a collar and answer the Farm Bell like any Farm Dog ({@link FarmDogEntity}).
 *
 * <ul>
 *   <li>The Great Pyrenees ({@link GreatPyreneesEntity}) lives with the herd: it lies among them by day, walks round them by night,
 *       moves along when they do, and sees off anything that hunts ({@link #GUARDIAN_SEES_OFF}) within {@code guardianDogRadius} blocks.
 *       Hunters don't touch an animal in its care ({@link #isGuarded}).</li>
 *   <li>The Jack Russell Terrier ({@link JackRussellEntity}) runs down the mice that get at your stores, and digs moles out.</li>
 *   <li>The Bloodhound ({@link BloodhoundEntity}) follows a scent to the animal it came from: one off a {@link ScentRagItem Scent Rag}, or
 *       off wool, a feather and the like ({@link #SCENTS}).</li>
 * </ul>
 * A {@link DogWhistleItem Dog Whistle} calls all your dogs to you at once.
 */
public final class WorkingDogs {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A Great Pyrenees' bark: deep enough to feel. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GUARDIAN_BARK = sound("entity.great_pyrenees.bark");
    /** A terrier's yap. */
    public static final DeferredHolder<SoundEvent, SoundEvent> TERRIER_YAP = sound("entity.jack_russell_terrier.yap");
    /** A hound's long, ringing bay when it has found what it was after. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BAY = sound("entity.bloodhound.bay");
    public static final DeferredHolder<SoundEvent, SoundEvent> WHISTLE = sound("item.dog_whistle.blow");

    // --- The dogs

    public static final DeferredHolder<EntityType<?>, EntityType<GreatPyreneesEntity>> GREAT_PYRENEES = ModRegistries.ENTITY_TYPES.register("great_pyrenees",
            () -> EntityType.Builder.of(GreatPyreneesEntity::new, MobCategory.CREATURE).sized(0.85F, 1.05F).eyeHeight(0.95F).clientTrackingRange(10).build("great_pyrenees"));
    public static final DeferredHolder<EntityType<?>, EntityType<JackRussellEntity>> JACK_RUSSELL = ModRegistries.ENTITY_TYPES.register("jack_russell_terrier",
            () -> EntityType.Builder.of(JackRussellEntity::new, MobCategory.CREATURE).sized(0.45F, 0.5F).eyeHeight(0.42F).clientTrackingRange(10).build("jack_russell_terrier"));
    public static final DeferredHolder<EntityType<?>, EntityType<BloodhoundEntity>> BLOODHOUND = ModRegistries.ENTITY_TYPES.register("bloodhound",
            () -> EntityType.Builder.of(BloodhoundEntity::new, MobCategory.CREATURE).sized(0.7F, 0.95F).eyeHeight(0.82F).clientTrackingRange(10).build("bloodhound"));

    public static final DeferredItem<DeferredSpawnEggItem> GREAT_PYRENEES_SPAWN_EGG = ModRegistries.ITEMS.register("great_pyrenees_spawn_egg",
            () -> new DeferredSpawnEggItem(GREAT_PYRENEES, 0xF6F2E8, 0xA8937B, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> JACK_RUSSELL_SPAWN_EGG = ModRegistries.ITEMS.register("jack_russell_terrier_spawn_egg",
            () -> new DeferredSpawnEggItem(JACK_RUSSELL, 0xF7F3EA, 0xBD763A, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> BLOODHOUND_SPAWN_EGG = ModRegistries.ITEMS.register("bloodhound_spawn_egg",
            () -> new DeferredSpawnEggItem(BLOODHOUND, 0xB87038, 0x201916, new Item.Properties()));

    // --- What goes with them

    /** What a Scent Rag was rubbed on. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Scent>> SCENT = ModRegistries.DATA_COMPONENTS.registerComponentType("scent",
            builder -> builder.persistent(Scent.CODEC).networkSynchronized(Scent.STREAM_CODEC));
    public static final DeferredItem<ScentRagItem> SCENT_RAG = ModRegistries.ITEMS.register("scent_rag", () -> new ScentRagItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<DogWhistleItem> DOG_WHISTLE = ModRegistries.ITEMS.register("dog_whistle", () -> new DogWhistleItem(new Item.Properties().stacksTo(1)));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(GREAT_PYRENEES_SPAWN_EGG, JACK_RUSSELL_SPAWN_EGG, BLOODHOUND_SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(DOG_WHISTLE, SCENT_RAG);

    // --- Data

    /** The animals a Bloodhound will look for when it's given a sniff of an item: sheep for wool, and so on. */
    public static final DataMapType<Item, ScentOf> SCENTS = DataMapType.builder(ReikosFarming.id("scents"), Registries.ITEM, ScentOf.CODEC).synced(ScentOf.CODEC, false).build();
    /** The animals a Great Pyrenees lives with and looks after. */
    public static final TagKey<EntityType<?>> GUARDED = entities("guardian_dog_guards");
    /** What it won't have near them. */
    public static final TagKey<EntityType<?>> GUARDIAN_SEES_OFF = entities("guardian_dog_sees_off");
    /** Those of them that barking alone won't shift: they have to be bitten. */
    public static final TagKey<EntityType<?>> STANDS_UP_TO_DOGS = entities("stands_up_to_dogs");
    /** What a Jack Russell catches, besides moles. */
    public static final TagKey<EntityType<?>> TERRIER_CATCHES = entities("terrier_catches");
    /** What a working Bloodhound noses out of its hiding place and sends packing. */
    public static final TagKey<EntityType<?>> BLOODHOUND_ROUTS = entities("bloodhound_routs");
    public static final TagKey<Biome> GREAT_PYRENEES_SPAWN_IN = biomes("spawns_great_pyrenees");
    public static final TagKey<Biome> JACK_RUSSELLS_SPAWN_IN = biomes("spawns_jack_russell_terriers");
    public static final TagKey<Biome> BLOODHOUNDS_SPAWN_IN = biomes("spawns_bloodhounds");

    /** The guardian dogs at work just now, wherever they are. */
    private static final Set<GreatPyreneesEntity> ON_DUTY = Sets.newConcurrentHashSet();

    private WorkingDogs() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static TagKey<EntityType<?>> entities(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id(name));
    }

    private static TagKey<Biome> biomes(String name) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id(name));
    }

    // --- Settings

    public static int guardianRadius() {
        return Config.SPEC.isLoaded() ? Config.GUARDIAN_DOG_RADIUS.get() : Config.GUARDIAN_DOG_RADIUS.getDefault();
    }

    /** Whether a guardian dog moves along with its herd. */
    public static boolean guardiansFollowHerd() {
        return Config.SPEC.isLoaded() ? Config.GUARDIAN_DOGS_FOLLOW_HERD.get() : Config.GUARDIAN_DOGS_FOLLOW_HERD.getDefault();
    }

    public static int terrierRadius() {
        return Config.SPEC.isLoaded() ? Config.TERRIER_RADIUS.get() : Config.TERRIER_RADIUS.getDefault();
    }

    public static boolean terriersDigOutMoles() {
        return Config.SPEC.isLoaded() ? Config.TERRIERS_DIG_OUT_MOLES.get() : Config.TERRIERS_DIG_OUT_MOLES.getDefault();
    }

    public static int bloodhoundRange() {
        return Config.SPEC.isLoaded() ? Config.BLOODHOUND_RANGE.get() : Config.BLOODHOUND_RANGE.getDefault();
    }

    public static int bloodhoundGlowTime() {
        return Config.SPEC.isLoaded() ? Config.BLOODHOUND_GLOW_TIME.get() : Config.BLOODHOUND_GLOW_TIME.getDefault();
    }

    public static int whistleRange() {
        return Config.SPEC.isLoaded() ? Config.DOG_WHISTLE_RANGE.get() : Config.DOG_WHISTLE_RANGE.getDefault();
    }

    // --- The herd's guardians

    /** {@code dog} is at work, or has stopped. */
    static void setOnDuty(GreatPyreneesEntity dog, boolean onDuty) {
        if (onDuty) {
            ON_DUTY.add(dog);
        } else {
            ON_DUTY.remove(dog);
        }
    }

    /** Whether {@code animal} is in the care of a guardian dog that's at work: hunters leave it alone. */
    public static boolean isGuarded(Entity animal) {
        if (ON_DUTY.isEmpty() || !animal.getType().is(GUARDED)) {
            return false;
        }
        for (GreatPyreneesEntity dog : ON_DUTY) {
            if (dog.level() == animal.level() && dog.isAlive() && !dog.isRemoved() && dog.isWorking() && dog.isInField(animal.position())) {
                return true;
            }
        }
        return false;
    }

    /** Wolves and foxes, that pick their targets the plain way, leave a guarded animal alone too. */
    private static void onChangeTarget(LivingChangeTargetEvent event) {
        LivingEntity target = event.getNewAboutToBeSetTarget();
        if (target != null && !ON_DUTY.isEmpty() && event.getEntity().getType().is(GUARDIAN_SEES_OFF) && isGuarded(target)) {
            event.setCanceled(true);
        }
    }

    // --- Seeing off

    /** Whether a dog would see {@code mob} off at all: it's not somebody's pet, or used to people. */
    public static boolean isStranger(Mob mob) {
        return mob.isAlive() && !mob.isLeashed() && !mob.isPassenger() && !(mob instanceof OwnableEntity pet && pet.getOwnerUUID() != null)
                && !(mob instanceof DingoEntity dingo && dingo.isTrusting());
    }

    /** Whether {@code mob} is running already, or knows better than to try anything for now. */
    public static boolean isSeenOff(Mob mob) {
        return switch (mob) {
            case PredatorEntity predator -> predator.isFleeing() || predator.isSeenOff();
            case NightCritter critter -> critter.isFleeing();
            case BearEntity bear -> bear.isFleeing() || bear.isSeenOff();
            case SafariAnimal animal -> animal.isFleeing() || animal.isSeenOff();
            default -> {
                long scared = Herding.lastScared(mob);
                yield scared != Long.MIN_VALUE && mob.level().getGameTime() - scared < 400;
            }
        };
    }

    /** {@code mob} thinks better of it, and runs from {@code from}. */
    public static void seeOff(Mob mob, Vec3 from) {
        mob.setTarget(null);
        if (mob instanceof NeutralMob angry) {
            angry.stopBeingAngry();
        }
        switch (mob) {
            case PredatorEntity predator -> predator.seeOff(from);
            case NightCritter critter -> critter.startle(from, NightCritter.FLEE_TIME * 2);
            case BearEntity bear -> bear.spray(from); // as good as a face full of Bear Spray
            case SafariAnimal animal -> {
                Herding.scare(animal, from);
                animal.startle(from, 200);
            }
            case PathfinderMob other -> Herding.scare(other, from);
            default -> {
            }
        }
    }

    // --- Terriers

    /** Whether there's a terrier at work whose field takes in {@code pos}. */
    public static boolean terrierWatches(Level level, BlockPos pos) {
        double reach = terrierRadius() + 1.0;
        return !level.getEntitiesOfClass(JackRussellEntity.class, new AABB(pos).inflate(reach * 1.5, 8.0, reach * 1.5),
                dog -> dog.isWorking() && dog.isInField(Vec3.atCenterOf(pos))).isEmpty();
    }

    // --- Scents

    /** A Scent Rag is rubbed on an animal before anything else it might do about being clicked on: sit down, or be ridden. */
    private static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getItemStack().getItem() instanceof ScentRagItem && event.getTarget() instanceof LivingEntity animal
                && !(animal instanceof BloodhoundEntity hound && hound.isOwnedBy(event.getEntity()))) {
            InteractionResult result = ScentRagItem.rub(event.getItemStack(), event.getEntity(), animal);
            if (result.consumesAction()) {
                event.setCanceled(true);
                event.setCancellationResult(result);
            }
        }
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(GREAT_PYRENEES.get(), GreatPyreneesEntity.createAttributes().build());
            event.put(JACK_RUSSELL.get(), JackRussellEntity.createAttributes().build());
            event.put(BLOODHOUND.get(), BloodhoundEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            for (EntityType<? extends Animal> type : List.of(GREAT_PYRENEES.get(), JACK_RUSSELL.get(), BLOODHOUND.get())) {
                event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Animal::checkAnimalSpawnRules,
                        RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
        });
        modEventBus.addListener((RegisterDataMapTypesEvent event) -> event.register(SCENTS));
        NeoForge.EVENT_BUS.addListener(WorkingDogs::onChangeTarget);
        NeoForge.EVENT_BUS.addListener(WorkingDogs::onEntityInteract);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> ON_DUTY.clear());
    }
}
