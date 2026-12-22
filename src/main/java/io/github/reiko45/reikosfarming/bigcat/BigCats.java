package io.github.reiko45.reikosfarming.bigcat;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.ape.PrimateEntity;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.deer.FallowDeerEntity;
import io.github.reiko45.reikosfarming.dog.WorkingDogs;
import io.github.reiko45.reikosfarming.elk.BigDeerEntity;
import io.github.reiko45.reikosfarming.hutch.RabbitHutches;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.savanna.HerdAnimal;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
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
 * The big cats: lions, tigers, leopards and cougars.
 *
 * <ul>
 *   <li>They sleep the day away and hunt from dusk to dawn: creep up on a wild herd through the grass, rush, and pounce
 *       ({@link BigCatEntity}). One kill feeds a cat, or a whole pride, for {@code bigCatHuntDays} days, and they leave a kind alone
 *       while there are fewer than {@code bigCatsSpareHerdsUnder} of it about. Farm animals are left alone unless
 *       {@code bigCatsHuntLivestock} is on.</li>
 *   <li>{@link LionEntity Lions} live in prides on the savanna, hunt together and roar at dusk. {@link TigerEntity Tigers} prowl the
 *       jungles alone and love water. {@link LeopardEntity Leopards} sleep up in the trees; a black one is a panther.
 *       {@link CougarEntity Cougars} keep to the windy hills, taiga and badlands, and scream in the night.</li>
 *   <li>A lion or tiger that growls at you means it: back away. Leopards and cougars would rather not be seen at all.</li>
 *   <li>A well-fed cat leaves Big Cat Dung. On a {@link ScentPostBlock Scent Post} it keeps deer, rabbits, boar, foxes and
 *       raccoons off a garden.</li>
 * </ul>
 */
public final class BigCats {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> LION_ROAR = sound("entity.lion.roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> LION_AMBIENT = sound("entity.lion.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> TIGER_ROAR = sound("entity.tiger.roar");
    /** A tiger's friendly, fluttering snort. */
    public static final DeferredHolder<SoundEvent, SoundEvent> TIGER_CHUFF = sound("entity.tiger.chuff");
    /** A leopard's call: like somebody sawing wood. */
    public static final DeferredHolder<SoundEvent, SoundEvent> LEOPARD_SAW = sound("entity.leopard.saw");
    /** A cougar's scream in the night. */
    public static final DeferredHolder<SoundEvent, SoundEvent> COUGAR_SCREAM = sound("entity.cougar.scream");
    public static final DeferredHolder<SoundEvent, SoundEvent> COUGAR_PURR = sound("entity.cougar.purr");
    /** What they all share: the growl before the trouble, the snarl of a pounce, the slow breath of a sleeping cat. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GROWL = sound("entity.big_cat.growl");
    public static final DeferredHolder<SoundEvent, SoundEvent> SNARL = sound("entity.big_cat.snarl");
    public static final DeferredHolder<SoundEvent, SoundEvent> SLEEP = sound("entity.big_cat.sleep");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.big_cat.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.big_cat.death");

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<LionEntity>> LION =
            ModRegistries.ENTITY_TYPES.register("lion", () -> EntityType.Builder.of(LionEntity::new, MobCategory.CREATURE)
                    .sized(1.2F, 1.4F)
                    .eyeHeight(1.15F)
                    .clientTrackingRange(10)
                    .build("lion"));
    public static final DeferredHolder<EntityType<?>, EntityType<TigerEntity>> TIGER =
            ModRegistries.ENTITY_TYPES.register("tiger", () -> EntityType.Builder.of(TigerEntity::new, MobCategory.CREATURE)
                    .sized(1.2F, 1.4F)
                    .eyeHeight(1.15F)
                    .clientTrackingRange(10)
                    .build("tiger"));
    public static final DeferredHolder<EntityType<?>, EntityType<LeopardEntity>> LEOPARD =
            ModRegistries.ENTITY_TYPES.register("leopard", () -> EntityType.Builder.of(LeopardEntity::new, MobCategory.CREATURE)
                    .sized(0.8F, 0.9F)
                    .eyeHeight(0.75F)
                    .clientTrackingRange(10)
                    .build("leopard"));
    public static final DeferredHolder<EntityType<?>, EntityType<CougarEntity>> COUGAR =
            ModRegistries.ENTITY_TYPES.register("cougar", () -> EntityType.Builder.of(CougarEntity::new, MobCategory.CREATURE)
                    .sized(0.85F, 0.95F)
                    .eyeHeight(0.8F)
                    .clientTrackingRange(10)
                    .build("cougar"));

    public static final DeferredItem<DeferredSpawnEggItem> LION_SPAWN_EGG = ModRegistries.ITEMS.register("lion_spawn_egg",
            () -> new DeferredSpawnEggItem(LION, 0xC99A58, 0x6A3A1C, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> TIGER_SPAWN_EGG = ModRegistries.ITEMS.register("tiger_spawn_egg",
            () -> new DeferredSpawnEggItem(TIGER, 0xE07A24, 0x1E1613, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> LEOPARD_SPAWN_EGG = ModRegistries.ITEMS.register("leopard_spawn_egg",
            () -> new DeferredSpawnEggItem(LEOPARD, 0xDDA64A, 0x2A1B14, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> COUGAR_SPAWN_EGG = ModRegistries.ITEMS.register("cougar_spawn_egg",
            () -> new DeferredSpawnEggItem(COUGAR, 0xB98656, 0xF3E9DA, new Item.Properties()));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS =
            List.of(LION_SPAWN_EGG, TIGER_SPAWN_EGG, LEOPARD_SPAWN_EGG, COUGAR_SPAWN_EGG);

    // --- What they leave behind

    /** It smells of big cat, and nothing small wants to be anywhere near it. */
    public static final DeferredItem<Item> DUNG = ModRegistries.ITEMS.registerSimpleItem("big_cat_dung", new Item.Properties());
    public static final DeferredBlock<ScentPostBlock> SCENT_POST = ModRegistries.BLOCKS.register("scent_post",
            () -> new ScentPostBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(1.0F)
                    .sound(SoundType.WOOD)
                    .randomTicks()
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> SCENT_POST_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(SCENT_POST);
    /** Lets animals notice a Scent Post without searching every block round them. Only those that still smell of anything. */
    public static final DeferredHolder<PoiType, PoiType> SCENT_POST_POI = ModRegistries.POI_TYPES.register("scent_post",
            () -> new PoiType(ImmutableSet.copyOf(SCENT_POST.get().getStateDefinition().getPossibleStates().stream()
                    .filter(ScentPostBlock::smells).collect(Collectors.toSet())), 0, 1));

    /** What goes in the creative tab besides the spawn eggs, in order. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(DUNG, SCENT_POST_ITEM);

    // --- Tags

    /** What every big cat hunts: zebras, deer, pronghorn, boar, rabbits, and in the jungle capybaras and peafowl. */
    public static final TagKey<EntityType<?>> PREY = entities("big_cat_prey");
    /** What lions and tigers are big enough to hunt as well: elk and moose. */
    public static final TagKey<EntityType<?>> LARGE_PREY = entities("big_cat_large_prey");
    /** The farm animals they hunt too, with {@code bigCatsHuntLivestock} on. */
    public static final TagKey<EntityType<?>> LIVESTOCK_PREY = entities("big_cat_livestock_prey");
    /** What won't go near a Scent Post. Only animals that move by goals. */
    public static final TagKey<EntityType<?>> SCENT_POST_DETERS = entities("scent_post_deters");
    /** Biomes each lives wild in; leopards are mostly black panthers in {@link #PANTHER_COUNTRY}. */
    public static final TagKey<Biome> LIONS_SPAWN_IN = biomes("spawns_lions");
    public static final TagKey<Biome> TIGERS_SPAWN_IN = biomes("spawns_tigers");
    public static final TagKey<Biome> LEOPARDS_SPAWN_IN = biomes("spawns_leopards");
    public static final TagKey<Biome> COUGARS_SPAWN_IN = biomes("spawns_cougars");
    public static final TagKey<Biome> PANTHER_COUNTRY = biomes("black_panther_country");

    private BigCats() {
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

    // --- Config

    public static boolean hunt() {
        return Config.SPEC.isLoaded() ? Config.BIG_CATS_HUNT.get() : Config.BIG_CATS_HUNT.getDefault();
    }

    public static int huntRadius() {
        return Config.SPEC.isLoaded() ? Config.BIG_CAT_HUNT_RADIUS.get() : Config.BIG_CAT_HUNT_RADIUS.getDefault();
    }

    public static int huntDays() {
        return Config.SPEC.isLoaded() ? Config.BIG_CAT_HUNT_DAYS.get() : Config.BIG_CAT_HUNT_DAYS.getDefault();
    }

    public static int spareHerdsUnder() {
        return Config.SPEC.isLoaded() ? Config.BIG_CATS_SPARE_HERDS_UNDER.get() : Config.BIG_CATS_SPARE_HERDS_UNDER.getDefault();
    }

    public static boolean huntLivestock() {
        return Config.SPEC.isLoaded() ? Config.BIG_CATS_HUNT_LIVESTOCK.get() : Config.BIG_CATS_HUNT_LIVESTOCK.getDefault();
    }

    public static boolean attack() {
        return Config.SPEC.isLoaded() ? Config.BIG_CATS_ATTACK.get() : Config.BIG_CATS_ATTACK.getDefault();
    }

    public static double cubChance() {
        return Config.SPEC.isLoaded() ? Config.BIG_CAT_CUB_CHANCE.get() : Config.BIG_CAT_CUB_CHANCE.getDefault();
    }

    public static int scentRadius() {
        return Config.SPEC.isLoaded() ? Config.SCENT_POST_RADIUS.get() : Config.SCENT_POST_RADIUS.getDefault();
    }

    public static int scentDays() {
        return Config.SPEC.isLoaded() ? Config.SCENT_POST_DAYS.get() : Config.SCENT_POST_DAYS.getDefault();
    }

    // --- What they hunt

    /** Whether {@code animal} is somebody's: named, on a lead, owned, tamed, won over or kept in a hutch. Those are never hunted. */
    public static boolean isSomebodys(LivingEntity animal) {
        return animal.hasCustomName()
                || animal instanceof Mob mob && mob.isLeashed()
                || animal instanceof OwnableEntity pet && pet.getOwnerUUID() != null
                || animal instanceof HerdAnimal herd && herd.isTrusting()
                || animal instanceof PrimateEntity ape && ape.isTrusting()
                || animal instanceof BigDeerEntity deer && deer.isTame()
                || animal instanceof FallowDeerEntity fallow && fallow.isTame()
                || animal instanceof AbstractHorse horse && horse.isTamed()
                || RabbitHutches.isKept(animal);
    }

    /** Whether {@code cat} hunts animals like {@code entity}. */
    public static boolean isPrey(BigCatEntity cat, LivingEntity entity) {
        EntityType<?> type = entity.getType();
        if (huntLivestock() && type.is(LIVESTOCK_PREY)) {
            return isUpForGrabs(entity);
        }
        return (type.is(PREY) || cat.huntsLargePrey() && type.is(LARGE_PREY)) && isWildGame(entity);
    }

    private static boolean isUpForGrabs(LivingEntity entity) {
        return entity.isAlive() && !entity.isInvulnerable() && !entity.isPassenger() && !isSomebodys(entity) && !isHidden(entity)
                && !WorkingDogs.isGuarded(entity);
    }

    /** Whether {@code entity} is lying low where a hunter can't find it. */
    static boolean isHidden(LivingEntity entity) {
        return entity instanceof HerdAnimal game && game.isHidden();
    }

    /**
     * Whether {@code entity} may be hunted by a wild animal: nobody's, and living wild. Capybaras, peafowl and the like that somebody
     * feeds are farm animals, and so may their young be.
     */
    public static boolean isWildGame(LivingEntity entity) {
        return isUpForGrabs(entity) && !(entity.getType().is(AnimalCare.CARED_FOR) && entity instanceof Animal animal
                && (animal.isBaby() || AnimalCare.isLookedAfter(animal)));
    }

    // --- Scent Posts

    /** The nearest Scent Post that still smells, near enough to {@code pos} for an animal there to mind, if there's one. */
    public static Optional<BlockPos> scentPostNear(ServerLevel level, BlockPos pos) {
        int radius = scentRadius();
        return radius <= 0 ? Optional.empty() : level.getPoiManager()
                .findClosest(type -> type.is(SCENT_POST_POI.getKey()), pos, radius, PoiManager.Occupancy.ANY);
    }

    private static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof PathfinderMob mob && mob.getType().is(SCENT_POST_DETERS)) {
            mob.goalSelector.addGoal(AvoidScentGoal.PRIORITY, new AvoidScentGoal(mob));
        }
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(LION.get(), LionEntity.createAttributes().build());
            event.put(TIGER.get(), TigerEntity.createAttributes().build());
            event.put(LEOPARD.get(), LeopardEntity.createAttributes().build());
            event.put(COUGAR.get(), CougarEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            for (EntityType<? extends Animal> type : List.of(LION.get(), TIGER.get(), LEOPARD.get(), COUGAR.get())) {
                event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        BigCats::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
        });
        NeoForge.EVENT_BUS.addListener(BigCats::onEntityJoinLevel);
    }

    /** Big cats spawn where other animals do, and on the bare ground of the badlands. */
    private static boolean canSpawn(EntityType<? extends Animal> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos,
            RandomSource random) {
        return Animal.checkAnimalSpawnRules(type, level, spawnType, pos, random)
                || level.getBlockState(pos.below()).is(BlockTags.ARMADILLO_SPAWNABLE_ON) && level.getRawBrightness(pos, 0) > 8;
    }
}
