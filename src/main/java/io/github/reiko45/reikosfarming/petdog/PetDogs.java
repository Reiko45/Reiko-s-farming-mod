package io.github.reiko45.reikosfarming.petdog;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dog.FarmDogEntity;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.sled.TeamSledItem;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.DispenserBlock;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Eight pet breeds of dog. None of them lives in the wild: they're born to tame wolves, sold as puppies by the wandering trader, and
 * breed true (see {@link io.github.reiko45.reikosfarming.petcat.PetBreeding}). Each is told to stay, follow and work like a Farm Dog,
 * and each has something of its own that it does:
 *
 * <ul>
 *   <li>{@link HuskyEntity Husky}: pulls the {@link DogSledEntity Dog Sled}, howls at night, digs snow away.</li>
 *   <li>{@link DalmatianEntity Dalmatian}: its spots come in as it grows; runs with your horse; stamps out fires.</li>
 *   <li>{@link GoldenRetrieverEntity Golden Retriever}: puts what's lying about into a chest.</li>
 *   <li>{@link GermanShepherdEntity German Shepherd}: guards you, or a yard; barks at creepers, that keep away from it.</li>
 *   <li>{@link DachshundEntity Dachshund}: bolts badgers from their setts, and noses silverfish out of stone.</li>
 *   <li>{@link PoodleEntity Poodle}: is clipped for its wool, three ways; dances to cheer the farm up.</li>
 *   <li>{@link PugEntity Pug}: wins villagers over; naps and snores.</li>
 *   <li>{@link SaintBernardEntity Saint Bernard}: brings a swig from its keg to anyone hurt or freezing.</li>
 * </ul>
 * All of them, and every other tame dog, bring back a {@link BallItem Ball} you throw.
 */
public final class PetDogs {
    /** How far round its spot a working pug makes its rounds, in blocks. */
    public static final int PUG_ROUNDS = 24;
    /** How far a horse with a Dalmatian running by it is speeded up, and what the dog itself puts on to keep up. */
    public static final ResourceLocation CARRIAGE_DOG = ReikosFarming.id("carriage_dog");

    // --- The dogs

    public static final DeferredHolder<EntityType<?>, EntityType<HuskyEntity>> HUSKY = dog("husky", HuskyEntity::new, 0.7F, 0.95F, 0.8F);
    public static final DeferredHolder<EntityType<?>, EntityType<DalmatianEntity>> DALMATIAN = dog("dalmatian", DalmatianEntity::new, 0.65F, 0.95F, 0.85F);
    public static final DeferredHolder<EntityType<?>, EntityType<GoldenRetrieverEntity>> GOLDEN_RETRIEVER =
            dog("golden_retriever", GoldenRetrieverEntity::new, 0.7F, 0.95F, 0.8F);
    public static final DeferredHolder<EntityType<?>, EntityType<GermanShepherdEntity>> GERMAN_SHEPHERD =
            dog("german_shepherd", GermanShepherdEntity::new, 0.7F, 1.0F, 0.85F);
    public static final DeferredHolder<EntityType<?>, EntityType<DachshundEntity>> DACHSHUND = dog("dachshund", DachshundEntity::new, 0.5F, 0.5F, 0.4F);
    public static final DeferredHolder<EntityType<?>, EntityType<PoodleEntity>> POODLE = dog("poodle", PoodleEntity::new, 0.65F, 1.0F, 0.85F);
    public static final DeferredHolder<EntityType<?>, EntityType<PugEntity>> PUG = dog("pug", PugEntity::new, 0.45F, 0.55F, 0.45F);
    public static final DeferredHolder<EntityType<?>, EntityType<SaintBernardEntity>> SAINT_BERNARD =
            dog("saint_bernard", SaintBernardEntity::new, 0.9F, 1.1F, 0.95F);

    public static final DeferredItem<DeferredSpawnEggItem> HUSKY_SPAWN_EGG = egg("husky", HUSKY, 0x5E656D, 0xF3F4F6);
    public static final DeferredItem<DeferredSpawnEggItem> DALMATIAN_SPAWN_EGG = egg("dalmatian", DALMATIAN, 0xF7F5F0, 0x1E1B1A);
    public static final DeferredItem<DeferredSpawnEggItem> GOLDEN_RETRIEVER_SPAWN_EGG = egg("golden_retriever", GOLDEN_RETRIEVER, 0xD79A4C, 0xF3DBAE);
    public static final DeferredItem<DeferredSpawnEggItem> GERMAN_SHEPHERD_SPAWN_EGG = egg("german_shepherd", GERMAN_SHEPHERD, 0xB37B45, 0x211C1A);
    public static final DeferredItem<DeferredSpawnEggItem> DACHSHUND_SPAWN_EGG = egg("dachshund", DACHSHUND, 0x8E4524, 0x3A1C10);
    public static final DeferredItem<DeferredSpawnEggItem> POODLE_SPAWN_EGG = egg("poodle", POODLE, 0xF4F1EC, 0xE39AA8);
    public static final DeferredItem<DeferredSpawnEggItem> PUG_SPAWN_EGG = egg("pug", PUG, 0xDDBE92, 0x2A2322);
    public static final DeferredItem<DeferredSpawnEggItem> SAINT_BERNARD_SPAWN_EGG = egg("saint_bernard", SAINT_BERNARD, 0xA0522D, 0xF6F1EA);

    // --- What goes with them

    public static final DeferredHolder<EntityType<?>, EntityType<BallEntity>> BALL_ENTITY = ModRegistries.ENTITY_TYPES.register("ball",
            () -> EntityType.Builder.<BallEntity>of(BallEntity::new, MobCategory.MISC).sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10).build("ball"));
    public static final DeferredItem<BallItem> BALL = ModRegistries.ITEMS.register("ball", () -> new BallItem(new Item.Properties().stacksTo(16)));
    public static final DeferredHolder<EntityType<?>, EntityType<DogSledEntity>> DOG_SLED = ModRegistries.ENTITY_TYPES.register("dog_sled",
            () -> EntityType.Builder.<DogSledEntity>of(DogSledEntity::new, MobCategory.MISC).sized(1.1F, 0.8F).clientTrackingRange(10)
                    .build("dog_sled"));
    public static final DeferredItem<TeamSledItem<FarmDogEntity>> DOG_SLED_ITEM = ModRegistries.ITEMS.register("dog_sled",
            () -> new TeamSledItem<>(PetDogs.DOG_SLED, new Item.Properties().stacksTo(1)));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(HUSKY_SPAWN_EGG, DALMATIAN_SPAWN_EGG, GOLDEN_RETRIEVER_SPAWN_EGG,
            GERMAN_SHEPHERD_SPAWN_EGG, DACHSHUND_SPAWN_EGG, POODLE_SPAWN_EGG, PUG_SPAWN_EGG, SAINT_BERNARD_SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(BALL, DOG_SLED_ITEM);
    /** Every breed of them. */
    public static final List<DeferredHolder<EntityType<?>, ? extends EntityType<? extends PetDogEntity>>> BREEDS = List.of(HUSKY, DALMATIAN,
            GOLDEN_RETRIEVER, GERMAN_SHEPHERD, DACHSHUND, POODLE, PUG, SAINT_BERNARD);

    // --- Data

    /** The dogs that can be hitched to a Dog Sled. */
    public static final TagKey<EntityType<?>> PULLS_SLED = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("pulls_dog_sled"));
    /** What a Saint Bernard's keg can be filled with. */
    public static final TagKey<Item> KEG_DRINKS = ItemTags.create(ReikosFarming.id("rescue_keg_drinks"));

    private PetDogs() {
    }

    private static <T extends PetDogEntity> DeferredHolder<EntityType<?>, EntityType<T>> dog(String name, EntityType.EntityFactory<T> factory,
            float width, float height, float eyes) {
        return ModRegistries.ENTITY_TYPES.register(name,
                () -> EntityType.Builder.of(factory, MobCategory.CREATURE).sized(width, height).eyeHeight(eyes).clientTrackingRange(10).build(name));
    }

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, DeferredHolder<EntityType<?>, ? extends EntityType<? extends PetDogEntity>> type,
            int shell, int spots) {
        return ModRegistries.ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, shell, spots, new Item.Properties()));
    }

    // --- Settings

    /** How fast six huskies pull a Dog Sled over snow, in blocks a tick. */
    public static double dogSledSpeed() {
        return (Config.SPEC.isLoaded() ? Config.DOG_SLED_SPEED.get() : Config.DOG_SLED_SPEED.getDefault()) / 20.0;
    }

    public static int huskyDigRadius() {
        return Config.SPEC.isLoaded() ? Config.HUSKY_DIG_RADIUS.get() : Config.HUSKY_DIG_RADIUS.getDefault();
    }

    public static double dalmatianHorseBoost() {
        return Config.SPEC.isLoaded() ? Config.DALMATIAN_HORSE_BOOST.get() : Config.DALMATIAN_HORSE_BOOST.getDefault();
    }

    public static int dalmatianFireRadius() {
        return Config.SPEC.isLoaded() ? Config.DALMATIAN_FIRE_RADIUS.get() : Config.DALMATIAN_FIRE_RADIUS.getDefault();
    }

    public static int retrieverRadius() {
        return Config.SPEC.isLoaded() ? Config.RETRIEVER_RADIUS.get() : Config.RETRIEVER_RADIUS.getDefault();
    }

    public static int guardDogRadius() {
        return Config.SPEC.isLoaded() ? Config.GUARD_DOG_RADIUS.get() : Config.GUARD_DOG_RADIUS.getDefault();
    }

    public static int dachshundRadius() {
        return Config.SPEC.isLoaded() ? Config.DACHSHUND_RADIUS.get() : Config.DACHSHUND_RADIUS.getDefault();
    }

    public static int poodleCurlTime() {
        return Config.SPEC.isLoaded() ? Config.POODLE_CURL_TIME.get() : Config.POODLE_CURL_TIME.getDefault();
    }

    public static int pugCharm() {
        return Config.SPEC.isLoaded() ? Config.PUG_CHARM.get() : Config.PUG_CHARM.getDefault();
    }

    public static int rescueDogRadius() {
        return Config.SPEC.isLoaded() ? Config.RESCUE_DOG_RADIUS.get() : Config.RESCUE_DOG_RADIUS.getDefault();
    }

    // --- Horses and Dalmatians

    /** Sees whether {@code rider}'s horse has a Dalmatian of theirs running with it, and speeds it up while it has. */
    public static void checkHorse(LivingEntity rider) {
        if (!(rider.getVehicle() instanceof AbstractHorse horse) || horse.getAttribute(Attributes.MOVEMENT_SPEED) == null) {
            return;
        }
        double boost = dalmatianHorseBoost();
        boolean company = boost > 0.0 && !horse.level().getEntitiesOfClass(DalmatianEntity.class,
                horse.getBoundingBox().inflate(DalmatianEntity.CARRIAGE_RANGE), dog -> dog.isRunningWith(horse)).isEmpty();
        AttributeInstance speed = horse.getAttribute(Attributes.MOVEMENT_SPEED);
        if (!company) {
            speed.removeModifier(CARRIAGE_DOG);
        } else if (!speed.hasModifier(CARRIAGE_DOG)) {
            speed.addTransientModifier(new AttributeModifier(CARRIAGE_DOG, boost, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide() && player.tickCount % 10 == 0 && player.isPassenger()) {
            checkHorse(player);
        }
    }

    private static void onMount(EntityMountEvent event) {
        Entity mount = event.getEntityBeingMounted();
        if (event.isDismounting() && !event.getLevel().isClientSide() && mount instanceof AbstractHorse horse && horse.getAttribute(Attributes.MOVEMENT_SPEED) != null) {
            horse.getAttribute(Attributes.MOVEMENT_SPEED).removeModifier(CARRIAGE_DOG);
        }
    }

    // --- Other mobs

    /** Wolves learn to fetch, and creepers to keep away from German Shepherds. */
    private static void onJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (event.getEntity() instanceof Wolf wolf) {
            wolf.goalSelector.addGoal(4, new FetchBallGoal(wolf));
        } else if (event.getEntity() instanceof Creeper creeper) {
            GermanShepherdEntity.teach(creeper);
        }
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(HUSKY.get(), HuskyEntity.createAttributes().build());
            event.put(DALMATIAN.get(), DalmatianEntity.createAttributes().build());
            event.put(GOLDEN_RETRIEVER.get(), GoldenRetrieverEntity.createAttributes().build());
            event.put(GERMAN_SHEPHERD.get(), GermanShepherdEntity.createAttributes().build());
            event.put(DACHSHUND.get(), DachshundEntity.createAttributes().build());
            event.put(POODLE.get(), PoodleEntity.createAttributes().build());
            event.put(PUG.get(), PugEntity.createAttributes().build());
            event.put(SAINT_BERNARD.get(), SaintBernardEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterCapabilitiesEvent event) -> {
            event.registerEntity(Capabilities.ItemHandler.ENTITY, DOG_SLED.get(), (sled, context) -> sled.itemHandler());
            event.registerEntity(Capabilities.ItemHandler.ENTITY_AUTOMATION, DOG_SLED.get(), (sled, side) -> sled.itemHandler());
        });
        modEventBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> DispenserBlock.registerProjectileBehavior(BALL.get())));
        NeoForge.EVENT_BUS.addListener(PetDogs::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(PetDogs::onMount);
        NeoForge.EVENT_BUS.addListener(PetDogs::onJoinLevel);
    }
}
