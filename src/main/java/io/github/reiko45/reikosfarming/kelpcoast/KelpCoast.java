package io.github.reiko45.reikosfarming.kelpcoast;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.reef.ClingingAnimal;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.sealife.HintItem;
import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import io.github.reiko45.reikosfarming.sealife.SeaLife;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * What lives where the kelp grows: sea otters ({@link SeaOtterEntity}), sea lions ({@link SeaLionEntity}), cuttlefish
 * ({@link CuttlefishEntity}), sea urchins ({@link SeaUrchinEntity}) and, further out, sunfish ({@link SunfishEntity}).
 *
 * <ul>
 *   <li>Urchins eat the kelp, and sea otters eat the urchins: the otters are what keeps a kelp forest standing.</li>
 *   <li>An urchin fed on kelp is full of roe: Uni, for the table.</li>
 *   <li>A cuttlefish gives sepia, for dye and for black pasta, and leaves its {@link CuttleboneItem Cuttlebone} to the hens.</li>
 *   <li>A sea lion will balance a Beach Ball, and villagers pay to see it.</li>
 *   <li>Brushing a sunfish brings luck.</li>
 * </ul>
 */
public final class KelpCoast {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A thin, high whistle. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SEA_OTTER_SQUEAK = sound("entity.sea_otter.squeak");
    /** A shell knocked on a stone. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SEA_OTTER_CRACK = sound("entity.sea_otter.crack");
    /** Ark, ark, ark. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SEA_LION_BARK = sound("entity.sea_lion.bark");
    public static final DeferredHolder<SoundEvent, SoundEvent> CUTTLEFISH_STRIKE = sound("entity.cuttlefish.strike");
    public static final DeferredHolder<SoundEvent, SoundEvent> URCHIN_PRICK = sound("entity.sea_urchin.prick");
    /** Half a ton of fish coming down flat. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SUNFISH_SLAP = sound("entity.sunfish.slap");
    /** Air in thin rubber. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BALL = sound("item.beach_ball.bounce");

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<SeaOtterEntity>> SEA_OTTER = ModRegistries.ENTITY_TYPES.register("sea_otter",
            () -> EntityType.Builder.of(SeaOtterEntity::new, MobCategory.WATER_CREATURE).sized(0.8F, 0.55F).eyeHeight(0.32F).passengerAttachments(0.42F)
                    .clientTrackingRange(10).build("sea_otter"));
    public static final DeferredHolder<EntityType<?>, EntityType<SeaLionEntity>> SEA_LION = ModRegistries.ENTITY_TYPES.register("sea_lion",
            () -> EntityType.Builder.of(SeaLionEntity::new, MobCategory.CREATURE).sized(1.1F, 1.1F).eyeHeight(0.9F).clientTrackingRange(10).build("sea_lion"));
    public static final DeferredHolder<EntityType<?>, EntityType<CuttlefishEntity>> CUTTLEFISH = ModRegistries.ENTITY_TYPES.register("cuttlefish",
            () -> EntityType.Builder.of(CuttlefishEntity::new, MobCategory.WATER_AMBIENT).sized(0.6F, 0.45F).eyeHeight(0.28F).clientTrackingRange(8).build("cuttlefish"));
    public static final DeferredHolder<EntityType<?>, EntityType<SeaUrchinEntity>> SEA_URCHIN = ModRegistries.ENTITY_TYPES.register("sea_urchin",
            () -> EntityType.Builder.of(SeaUrchinEntity::new, MobCategory.WATER_AMBIENT).sized(0.44F, 0.34F).eyeHeight(0.17F).clientTrackingRange(6).updateInterval(10)
                    .build("sea_urchin"));
    public static final DeferredHolder<EntityType<?>, EntityType<SunfishEntity>> SUNFISH = ModRegistries.ENTITY_TYPES.register("sunfish",
            () -> EntityType.Builder.of(SunfishEntity::new, MobCategory.WATER_CREATURE).sized(1.5F, 1.5F).eyeHeight(0.85F).clientTrackingRange(10).build("sunfish"));

    public static final DeferredItem<DeferredSpawnEggItem> SEA_OTTER_SPAWN_EGG = egg("sea_otter", SEA_OTTER, 0x4B2F20, 0xD9C3A3);
    public static final DeferredItem<DeferredSpawnEggItem> SEA_LION_SPAWN_EGG = egg("sea_lion", SEA_LION, 0x7A5233, 0xC79A62);
    public static final DeferredItem<DeferredSpawnEggItem> CUTTLEFISH_SPAWN_EGG = egg("cuttlefish", CUTTLEFISH, 0xC9A27C, 0x5B3A6E);
    public static final DeferredItem<DeferredSpawnEggItem> SEA_URCHIN_SPAWN_EGG = egg("sea_urchin", SEA_URCHIN, 0x5A2C82, 0x2B1540);
    public static final DeferredItem<DeferredSpawnEggItem> SUNFISH_SPAWN_EGG = egg("sunfish", SUNFISH, 0x9AA5AC, 0xE4E7E4);

    // --- Things

    /** A live sea urchin of each kind. */
    public static final List<DeferredItem<SeaUrchinItem>> URCHIN_ITEMS = urchinItems();
    /** Sea urchin roe, soft and golden. */
    public static final DeferredItem<Item> UNI = food("uni", 3, 0.5F);
    public static final DeferredItem<Item> UNI_NIGIRI = food("uni_nigiri", 6, 0.8F);
    /** A bottle of cuttlefish ink. */
    public static final DeferredItem<HintItem> SEPIA = ModRegistries.ITEMS.register("sepia",
            () -> new HintItem(new Item.Properties().craftRemainder(Items.GLASS_BOTTLE).stacksTo(16)));
    public static final DeferredItem<Item> BLACK_PASTA = food("black_pasta", 9, 0.8F);
    public static final DeferredItem<CuttleboneItem> CUTTLEBONE = ModRegistries.ITEMS.register("cuttlebone", () -> new CuttleboneItem(new Item.Properties()));
    public static final DeferredItem<HintItem> BEACH_BALL = ModRegistries.ITEMS.register("beach_ball", () -> new HintItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<MobBucketItem> CUTTLEFISH_BUCKET = ModRegistries.ITEMS.register("cuttlefish_bucket",
            () -> new MobBucketItem(CUTTLEFISH.get(), Fluids.WATER, SoundEvents.BUCKET_EMPTY_FISH,
                    new Item.Properties().stacksTo(1).component(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY)));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SEA_OTTER_SPAWN_EGG, SEA_LION_SPAWN_EGG, CUTTLEFISH_SPAWN_EGG, SEA_URCHIN_SPAWN_EGG,
            SUNFISH_SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> GOODS = goods();

    // --- Tags and loot

    /** What sea otters eat: things in shells. */
    public static final TagKey<Item> SEA_OTTER_FOOD = ItemTags.create(ReikosFarming.id("sea_otter_food"));
    public static final TagKey<Item> SUNFISH_FOOD = ItemTags.create(ReikosFarming.id("sunfish_food"));
    /** Kelp, to feed an urchin by hand. */
    public static final TagKey<Item> URCHIN_FOOD = ItemTags.create(ReikosFarming.id("sea_urchin_food"));
    public static final TagKey<Item> SEA_URCHINS = ItemTags.create(ReikosFarming.id("sea_urchins"));
    /** What urchins graze on: kelp and seagrass. */
    public static final TagKey<Block> URCHINS_GRAZE = BlockTags.create(ReikosFarming.id("sea_urchins_graze"));
    /** What a sea otter wraps round itself to sleep. */
    public static final TagKey<Block> OTTERS_WRAP_IN = BlockTags.create(ReikosFarming.id("sea_otters_wrap_in"));
    /** The birds a Cuttlebone is good for. */
    public static final TagKey<EntityType<?>> CUTTLEBONE_BIRDS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("cuttlebone_birds"));
    public static final TagKey<Biome> SEA_OTTERS_SPAWN_IN = biomes("spawns_sea_otters");
    public static final TagKey<Biome> SEA_LIONS_SPAWN_IN = biomes("spawns_sea_lions");
    public static final TagKey<Biome> SEA_URCHINS_SPAWN_IN = biomes("spawns_sea_urchins");

    public static final ResourceKey<LootTable> OTTER_DIVE_LOOT = ResourceKey.create(Registries.LOOT_TABLE, ReikosFarming.id("gameplay/sea_otter_dive"));

    public static final SeaLife.Species CUTTLEFISHES = new SeaLife.Species(CUTTLEFISH, biomes("spawns_cuttlefish"), 3, 1, null);
    public static final SeaLife.Species SUNFISHES = new SeaLife.Species(SUNFISH, biomes("spawns_sunfish"), 7, 3, null);

    private KelpCoast() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static TagKey<Biome> biomes(String name) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id(name));
    }

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, Supplier<? extends EntityType<? extends Mob>> type, int back, int spots) {
        return ModRegistries.ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.registerSimpleItem(name,
                new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build()));
    }

    private static List<DeferredItem<SeaUrchinItem>> urchinItems() {
        List<DeferredItem<SeaUrchinItem>> items = new ArrayList<>();
        for (SeaUrchinEntity.Kind kind : SeaUrchinEntity.Kind.values()) {
            items.add(ModRegistries.ITEMS.register(kind.getSerializedName() + "_sea_urchin", () -> new SeaUrchinItem(kind, new Item.Properties())));
        }
        return List.copyOf(items);
    }

    private static List<DeferredItem<? extends Item>> goods() {
        List<DeferredItem<? extends Item>> goods = new ArrayList<>(URCHIN_ITEMS);
        goods.addAll(List.of(UNI, UNI_NIGIRI, CUTTLEFISH_BUCKET, SEPIA, BLACK_PASTA, CUTTLEBONE, BEACH_BALL));
        return List.copyOf(goods);
    }

    public static Item urchinItem(SeaUrchinEntity.Kind kind) {
        return URCHIN_ITEMS.get(kind.ordinal()).get();
    }

    // --- Config

    public static double otterShareChance() {
        return Config.SPEC.isLoaded() ? Config.SEA_OTTER_SHARE_CHANCE.get() : Config.SEA_OTTER_SHARE_CHANCE.getDefault();
    }

    public static int otterKelpRadius() {
        return Config.SPEC.isLoaded() ? Config.SEA_OTTER_KELP_RADIUS.get() : Config.SEA_OTTER_KELP_RADIUS.getDefault();
    }

    public static double seaLionTipChance() {
        return Config.SPEC.isLoaded() ? Config.SEA_LION_TIP_CHANCE.get() : Config.SEA_LION_TIP_CHANCE.getDefault();
    }

    public static int sepiaTime() {
        return Config.SPEC.isLoaded() ? Config.SEPIA_TIME.get() : Config.SEPIA_TIME.getDefault();
    }

    public static boolean urchinsGraze() {
        return Config.SPEC.isLoaded() ? Config.SEA_URCHINS_GRAZE.get() : Config.SEA_URCHINS_GRAZE.getDefault();
    }

    public static int urchinGrazeTime() {
        return Config.SPEC.isLoaded() ? Config.SEA_URCHIN_GRAZE_TIME.get() : Config.SEA_URCHIN_GRAZE_TIME.getDefault();
    }

    public static boolean urchinsPrick() {
        return Config.SPEC.isLoaded() ? Config.SEA_URCHINS_PRICK.get() : Config.SEA_URCHINS_PRICK.getDefault();
    }

    public static int sunfishItchTime() {
        return Config.SPEC.isLoaded() ? Config.SUNFISH_ITCH_TIME.get() : Config.SUNFISH_ITCH_TIME.getDefault();
    }

    public static int sunfishLuckTime() {
        return Config.SPEC.isLoaded() ? Config.SUNFISH_LUCK_TIME.get() : Config.SUNFISH_LUCK_TIME.getDefault();
    }

    // --- Kelp and otters

    /** One strand of the kelp round {@code pos}, where a sea otter lives, grows a little. Returns whether there was one that could. */
    public static boolean tendKelp(ServerLevel level, BlockPos pos, RandomSource random) {
        int radius = otterKelpRadius();
        if (radius <= 0) {
            return false;
        }
        List<BlockPos> tips = new ArrayList<>();
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-radius, -SeaOtterEntity.DIVE, -radius), pos.offset(radius, 1, radius))) {
            if (level.isLoaded(at) && level.getBlockState(at).is(Blocks.KELP) && Shores.isWater(level, at.above()) && level.getBlockState(at.above()).is(Blocks.WATER)) {
                tips.add(at.immutable());
            }
        }
        if (tips.isEmpty()) {
            return false;
        }
        BlockPos tip = tips.get(random.nextInt(tips.size()));
        BlockState state = level.getBlockState(tip);
        if (!(state.getBlock() instanceof BonemealableBlock plant) || !plant.isValidBonemealTarget(level, tip, state)) {
            return false;
        }
        plant.performBonemeal(level, random, tip, state);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, tip.getX() + 0.5, tip.getY() + 0.8, tip.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0.0);
        return true;
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        SeaLife.addSpecies(CUTTLEFISHES);
        SeaLife.addSpecies(SUNFISHES);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(SEA_OTTER.get(), SeaOtterEntity.createAttributes().build());
            event.put(SEA_LION.get(), SeaLionEntity.createAttributes().build());
            event.put(CUTTLEFISH.get(), CuttlefishEntity.createAttributes().build());
            event.put(SEA_URCHIN.get(), SeaUrchinEntity.createAttributes().build());
            event.put(SUNFISH.get(), SunfishEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            event.register(SEA_OTTER.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, SeaOtterEntity::checkSeaOtterSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(SEA_LION.get(), Shores.ON_SHORE, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, SeaLionEntity::checkSeaLionSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(CUTTLEFISH.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, SeaAnimal::checkSeaSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(SEA_URCHIN.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.OCEAN_FLOOR, ClingingAnimal::checkClingingSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(SUNFISH.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, SeaAnimal::checkSeaSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
        });
    }
}
