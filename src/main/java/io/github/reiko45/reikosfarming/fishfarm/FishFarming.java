package io.github.reiko45.reikosfarming.fishfarm;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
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

/**
 * Fish farming: carp and trout, stocked as fry and grown on Fish Food in a pond with a Fish Feeder.
 *
 * <p>Carp ({@link CarpEntity}) live wild in rivers and swamps and trout ({@link TroutEntity}) in rivers and taiga lakes,
 * and both can be bucketed like cod. Fishermen and wandering traders sell Buckets of Carp Fry and Trout Fry. In a pond
 * with a Fish Feeder, fry grow up on Fish Food (okara or oil cake pressed with grain) and grown carp and trout breed more
 * fry, the way the feeder breeds any fish. Their meat cooks like other fish, and trout smokes into Smoked Trout.
 */
public final class FishFarming {
    public static final DeferredHolder<EntityType<?>, EntityType<CarpEntity>> CARP =
            ModRegistries.ENTITY_TYPES.register("carp", () -> EntityType.Builder.of(CarpEntity::new, MobCategory.WATER_AMBIENT)
                    .sized(0.6F, 0.45F)
                    .eyeHeight(0.26F)
                    .clientTrackingRange(4)
                    .build("carp"));
    public static final DeferredHolder<EntityType<?>, EntityType<TroutEntity>> TROUT =
            ModRegistries.ENTITY_TYPES.register("trout", () -> EntityType.Builder.of(TroutEntity::new, MobCategory.WATER_AMBIENT)
                    .sized(0.6F, 0.35F)
                    .eyeHeight(0.2F)
                    .clientTrackingRange(4)
                    .build("trout"));

    /** How many fry a Bucket of Fry lets out. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> FRY_COUNT =
            ModRegistries.DATA_COMPONENTS.registerComponentType("fry_count",
                    builder -> builder.persistent(ExtraCodecs.intRange(1, 16)).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Fry a trader's bucket holds. */
    public static final int FRY_PER_BUCKET = 3;

    // --- Spawn eggs: a carp's bronze and a trout's olive back with its pink stripe

    public static final DeferredItem<DeferredSpawnEggItem> CARP_SPAWN_EGG = ModRegistries.ITEMS.register("carp_spawn_egg",
            () -> new DeferredSpawnEggItem(CARP, 0xA9853C, 0x5E4520, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> TROUT_SPAWN_EGG = ModRegistries.ITEMS.register("trout_spawn_egg",
            () -> new DeferredSpawnEggItem(TROUT, 0x66763F, 0xD87A86, new Item.Properties()));

    // --- Buckets

    public static final DeferredItem<MobBucketItem> CARP_BUCKET = ModRegistries.ITEMS.register("carp_bucket",
            () -> new MobBucketItem(CARP.get(), Fluids.WATER, SoundEvents.BUCKET_EMPTY_FISH, bucket()));
    public static final DeferredItem<MobBucketItem> TROUT_BUCKET = ModRegistries.ITEMS.register("trout_bucket",
            () -> new MobBucketItem(TROUT.get(), Fluids.WATER, SoundEvents.BUCKET_EMPTY_FISH, bucket()));
    public static final DeferredItem<FryBucketItem> CARP_FRY_BUCKET = ModRegistries.ITEMS.register("carp_fry_bucket",
            () -> new FryBucketItem(CARP, bucket().component(FRY_COUNT.get(), FRY_PER_BUCKET)));
    public static final DeferredItem<FryBucketItem> TROUT_FRY_BUCKET = ModRegistries.ITEMS.register("trout_fry_bucket",
            () -> new FryBucketItem(TROUT, bucket().component(FRY_COUNT.get(), FRY_PER_BUCKET)));

    /** Pellets of okara (or oil cake) and grain, which fry grow on. */
    public static final DeferredItem<Item> FISH_FOOD = ModRegistries.ITEMS.register("fish_food", () -> new FishFoodItem(new Item.Properties()));

    // --- The catch: carp cooks like cod, trout like salmon, and smokes into Smoked Trout

    public static final DeferredItem<Item> RAW_CARP = food("raw_carp", 2, 0.1F);
    public static final DeferredItem<Item> COOKED_CARP = food("cooked_carp", 5, 0.6F);
    public static final DeferredItem<Item> RAW_TROUT = food("raw_trout", 2, 0.1F);
    public static final DeferredItem<Item> COOKED_TROUT = food("cooked_trout", 6, 0.8F);
    public static final DeferredItem<Item> SMOKED_TROUT = food("smoked_trout", 6, 1.2F);

    /** The spawn eggs, which go with the other animals' in the creative tab. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(CARP_SPAWN_EGG, TROUT_SPAWN_EGG);
    /** The buckets of fish and fry, and Fish Food, which go right after the Fish Feeder. */
    public static final List<DeferredItem<? extends Item>> STOCK = List.of(CARP_FRY_BUCKET, TROUT_FRY_BUCKET, CARP_BUCKET, TROUT_BUCKET,
            FISH_FOOD);
    /** The fish to eat. */
    public static final List<DeferredItem<Item>> GOODS = List.of(RAW_CARP, COOKED_CARP, RAW_TROUT, COOKED_TROUT, SMOKED_TROUT);

    // --- Tags

    /** What fry eat, at a Fish Feeder or from the hand: Fish Food. */
    public static final TagKey<Item> FRY_FOOD = ItemTags.create(ReikosFarming.id("fry_food"));
    /** What Fish Food is pressed from, with grain: okara, and oil cake. */
    public static final TagKey<Item> FISH_FOOD_MEALS = ItemTags.create(ReikosFarming.id("fish_food_meals"));
    /** The grain that goes into Fish Food: wheat, barley, oats, rye, rice, corn and the like. */
    public static final TagKey<Item> FISH_FOOD_GRAINS = ItemTags.create(ReikosFarming.id("fish_food_grains"));
    /** Biomes wild carp live in: rivers and swamps. */
    public static final TagKey<Biome> SPAWNS_CARP = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_carp"));
    /** Biomes wild trout live in: rivers, frozen rivers and taiga lakes. */
    public static final TagKey<Biome> SPAWNS_TROUT = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_trout"));

    /** Emeralds a fisherman asks for a Bucket of Carp Fry (with a bucket), and for trout fry; a wandering trader asks one more. */
    public static final int CARP_FRY_PRICE = 3;
    public static final int TROUT_FRY_PRICE = 4;

    private FishFarming() {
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
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(CARP.get(), CarpEntity.createAttributes().build());
            event.put(TROUT.get(), TroutEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            event.register(CARP.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    WaterAnimal::checkSurfaceWaterAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(TROUT.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    WaterAnimal::checkSurfaceWaterAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        });
        NeoForge.EVENT_BUS.addListener(FishFarming::onVillagerTrades);
        NeoForge.EVENT_BUS.addListener(FishFarming::onWandererTrades);
    }

    /** Fishermen sell buckets of fry: carp once they're apprentices, trout once they're journeymen. */
    private static void onVillagerTrades(VillagerTradesEvent event) {
        if (event.getType() == VillagerProfession.FISHERMAN) {
            event.getTrades().get(2).add(new BasicItemListing(new ItemStack(Items.EMERALD, CARP_FRY_PRICE), new ItemStack(Items.BUCKET),
                    new ItemStack(CARP_FRY_BUCKET.get()), 8, 10, 0.05F));
            event.getTrades().get(3).add(new BasicItemListing(new ItemStack(Items.EMERALD, TROUT_FRY_PRICE), new ItemStack(Items.BUCKET),
                    new ItemStack(TROUT_FRY_BUCKET.get()), 8, 15, 0.05F));
        }
    }

    /** Wandering traders sell buckets of fry too, bucket and all. */
    private static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add(new BasicItemListing(CARP_FRY_PRICE + 1, new ItemStack(CARP_FRY_BUCKET.get()), 4, 1));
        event.getGenericTrades().add(new BasicItemListing(TROUT_FRY_PRICE + 1, new ItemStack(TROUT_FRY_BUCKET.get()), 4, 1));
    }
}
