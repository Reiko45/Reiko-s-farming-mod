package io.github.reiko45.reikosfarming.warmfish;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.fishfarm.FryBucketItem;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Warm-water fish farming: catfish and tilapia, raised from fry like carp and trout, but only in a warm pond.
 *
 * <ul>
 *   <li>Wild {@link CatfishEntity catfish} live in swamps, mangrove swamps and rivers, and wild {@link TilapiaEntity tilapia} in
 *       jungles, savannas and mangrove swamps. Fishermen and wandering traders sell Buckets of Catfish Fry and Tilapia Fry.</li>
 *   <li>Their fry only grow, and grown ones only breed at a Fish Feeder, where the pond is warm: in a warm biome, or heated by
 *       lit campfires, magma blocks or lit Charcoal Braziers (see {@link WarmWater}).</li>
 *   <li>Catfish scavenge bait thrown into the water; tilapia grow fast, hatch two fry at a time and graze Pond Algae.</li>
 *   <li>Catfish fry crisp in the Fryer, and tilapia blackens with hot pepper and black pepper.</li>
 * </ul>
 */
public final class WarmWaterFish {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** Many catfish grunt when they are caught, by drumming on their swim bladder. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CATFISH_GRUNT = SOUND_EVENTS.register("entity.catfish.grunt",
            () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id("entity.catfish.grunt")));

    public static final DeferredHolder<EntityType<?>, EntityType<CatfishEntity>> CATFISH =
            ModRegistries.ENTITY_TYPES.register("catfish", () -> EntityType.Builder.of(CatfishEntity::new, MobCategory.WATER_AMBIENT)
                    .sized(0.7F, 0.4F)
                    .eyeHeight(0.22F)
                    .clientTrackingRange(4)
                    .build("catfish"));
    public static final DeferredHolder<EntityType<?>, EntityType<TilapiaEntity>> TILAPIA =
            ModRegistries.ENTITY_TYPES.register("tilapia", () -> EntityType.Builder.of(TilapiaEntity::new, MobCategory.WATER_AMBIENT)
                    .sized(0.5F, 0.5F)
                    .eyeHeight(0.3F)
                    .clientTrackingRange(4)
                    .build("tilapia"));

    // --- Spawn eggs: a catfish's slate back and pale belly, a tilapia's grey-olive and its red-flushed fins

    public static final DeferredItem<DeferredSpawnEggItem> CATFISH_SPAWN_EGG = ModRegistries.ITEMS.register("catfish_spawn_egg",
            () -> new DeferredSpawnEggItem(CATFISH, 0x5B6670, 0xD9D6CC, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> TILAPIA_SPAWN_EGG = ModRegistries.ITEMS.register("tilapia_spawn_egg",
            () -> new DeferredSpawnEggItem(TILAPIA, 0x8C8F7A, 0xB5604A, new Item.Properties()));

    // --- Buckets

    public static final DeferredItem<MobBucketItem> CATFISH_BUCKET = ModRegistries.ITEMS.register("catfish_bucket",
            () -> new MobBucketItem(CATFISH.get(), Fluids.WATER, SoundEvents.BUCKET_EMPTY_FISH, bucket()));
    public static final DeferredItem<MobBucketItem> TILAPIA_BUCKET = ModRegistries.ITEMS.register("tilapia_bucket",
            () -> new MobBucketItem(TILAPIA.get(), Fluids.WATER, SoundEvents.BUCKET_EMPTY_FISH, bucket()));
    public static final DeferredItem<FryBucketItem> CATFISH_FRY_BUCKET = ModRegistries.ITEMS.register("catfish_fry_bucket",
            () -> new FryBucketItem(CATFISH, bucket().component(FishFarming.FRY_COUNT.get(), FishFarming.FRY_PER_BUCKET)));
    public static final DeferredItem<FryBucketItem> TILAPIA_FRY_BUCKET = ModRegistries.ITEMS.register("tilapia_fry_bucket",
            () -> new FryBucketItem(TILAPIA, bucket().component(FishFarming.FRY_COUNT.get(), FishFarming.FRY_PER_BUCKET)));

    // --- The catch: catfish fillets fry crisp, tilapia blackens with spice

    public static final DeferredItem<Item> RAW_CATFISH = food("raw_catfish", 2, 0.1F);
    public static final DeferredItem<Item> COOKED_CATFISH = food("cooked_catfish", 6, 0.6F);
    public static final DeferredItem<Item> FRIED_CATFISH = food("fried_catfish", 8, 0.8F);
    public static final DeferredItem<Item> RAW_TILAPIA = food("raw_tilapia", 2, 0.1F);
    public static final DeferredItem<Item> COOKED_TILAPIA = food("cooked_tilapia", 5, 0.6F);
    public static final DeferredItem<Item> BLACKENED_TILAPIA = food("blackened_tilapia", 8, 1.0F);

    /** The spawn eggs, after the trout's. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(CATFISH_SPAWN_EGG, TILAPIA_SPAWN_EGG);
    /** The buckets of fry and fish, after the buckets of trout. */
    public static final List<DeferredItem<? extends Item>> STOCK = List.of(CATFISH_FRY_BUCKET, TILAPIA_FRY_BUCKET, CATFISH_BUCKET,
            TILAPIA_BUCKET);
    /** The fish to eat, after Smoked Trout. */
    public static final List<DeferredItem<Item>> GOODS = List.of(RAW_CATFISH, COOKED_CATFISH, FRIED_CATFISH, RAW_TILAPIA, COOKED_TILAPIA,
            BLACKENED_TILAPIA);

    // --- Tags

    /** What catfish eat out of the water, and their fry from the hand: Earthworms, rotten flesh and spider eyes. */
    public static final TagKey<Item> CATFISH_BAIT = ItemTags.create(ReikosFarming.id("catfish_bait"));
    /** What heats a pond for warm-water fish, lit if it can be: campfires, magma blocks and Charcoal Braziers. */
    public static final TagKey<Block> POND_HEATERS = BlockTags.create(ReikosFarming.id("pond_heaters"));
    /** Biomes wild catfish live in: swamps, mangrove swamps and rivers. */
    public static final TagKey<Biome> SPAWNS_CATFISH = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_catfish"));
    /** Biomes wild tilapia live in: jungles, savannas and mangrove swamps. */
    public static final TagKey<Biome> SPAWNS_TILAPIA = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_tilapia"));

    /** Emeralds a fisherman asks for a Bucket of Tilapia Fry (with a bucket), and for catfish fry; a wandering trader asks one more. */
    public static final int TILAPIA_FRY_PRICE = 3;
    public static final int CATFISH_FRY_PRICE = 4;

    private WarmWaterFish() {
    }

    private static Item.Properties bucket() {
        return new Item.Properties().stacksTo(1).component(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY);
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.register(name,
                () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build())));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(CATFISH.get(), CatfishEntity.createAttributes().build());
            event.put(TILAPIA.get(), TilapiaEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            event.register(CATFISH.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    WaterAnimal::checkSurfaceWaterAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(TILAPIA.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    WaterAnimal::checkSurfaceWaterAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        });
        NeoForge.EVENT_BUS.addListener(WarmWaterFish::onVillagerTrades);
        NeoForge.EVENT_BUS.addListener(WarmWaterFish::onWandererTrades);
    }

    /** Fishermen sell buckets of fry: tilapia once they're apprentices, catfish once they're journeymen. */
    private static void onVillagerTrades(VillagerTradesEvent event) {
        if (event.getType() == VillagerProfession.FISHERMAN) {
            event.getTrades().get(2).add(new BasicItemListing(new ItemStack(Items.EMERALD, TILAPIA_FRY_PRICE), new ItemStack(Items.BUCKET),
                    new ItemStack(TILAPIA_FRY_BUCKET.get()), 8, 10, 0.05F));
            event.getTrades().get(3).add(new BasicItemListing(new ItemStack(Items.EMERALD, CATFISH_FRY_PRICE), new ItemStack(Items.BUCKET),
                    new ItemStack(CATFISH_FRY_BUCKET.get()), 8, 15, 0.05F));
        }
    }

    /** Wandering traders sell buckets of fry too, bucket and all. */
    private static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add(new BasicItemListing(TILAPIA_FRY_PRICE + 1, new ItemStack(TILAPIA_FRY_BUCKET.get()), 4, 1));
        event.getGenericTrades().add(new BasicItemListing(CATFISH_FRY_PRICE + 1, new ItemStack(CATFISH_FRY_BUCKET.get()), 4, 1));
    }
}
