package io.github.reiko45.reikosfarming.koi;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Koi ponds: ornamental carp, bred for rare colour varieties and sold at market.
 *
 * <ul>
 *   <li>Master fishermen and wandering traders sell a Bucket of Koi Fry: three fry of common varieties (Chagoi, Kohaku, Bekko,
 *       Asagi). A pair of carp at a Fish Feeder now and then hatches a Chagoi too ({@code koiFromCarpChance}).</li>
 *   <li>Koi breed at a Fish Feeder like other pond fish, their fry growing on Fish Food. A fry's variety comes from its parents
 *       (see {@link KoiBreeding}): crossing varieties gives Sanke and Showa, and a pair of one variety now and then hatches a
 *       rare Tancho, Ogon, Shusui or Platinum Ogon. To breed a particular pair, keep them in a pond of their own.</li>
 *   <li>A Bucket of Koi keeps its koi's variety and sells at a Market Stall, for more the rarer it is.</li>
 * </ul>
 */
public final class KoiPonds {
    public static final DeferredHolder<EntityType<?>, EntityType<KoiEntity>> KOI =
            ModRegistries.ENTITY_TYPES.register("koi", () -> EntityType.Builder.of(KoiEntity::new, MobCategory.WATER_AMBIENT)
                    .sized(0.65F, 0.4F)
                    .eyeHeight(0.24F)
                    .clientTrackingRange(4)
                    .build("koi"));

    /** A Kohaku's white and red. */
    public static final DeferredItem<DeferredSpawnEggItem> KOI_SPAWN_EGG = ModRegistries.ITEMS.register("koi_spawn_egg",
            () -> new DeferredSpawnEggItem(KOI, 0xF2EFE8, 0xD8321F, new Item.Properties()));
    public static final DeferredItem<KoiBucketItem> KOI_BUCKET = ModRegistries.ITEMS.register("koi_bucket",
            () -> new KoiBucketItem(bucket()));
    public static final DeferredItem<KoiFryBucketItem> KOI_FRY_BUCKET = ModRegistries.ITEMS.register("koi_fry_bucket",
            () -> new KoiFryBucketItem(bucket().component(FishFarming.FRY_COUNT.get(), FishFarming.FRY_PER_BUCKET)));

    /** The spawn egg, after the tilapia's. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(KOI_SPAWN_EGG);
    /** The buckets, after the buckets of tilapia. */
    public static final List<DeferredItem<? extends Item>> STOCK = List.of(KOI_FRY_BUCKET, KOI_BUCKET);

    /** Fish kept for their looks, which pond fishing never catches: koi. */
    public static final TagKey<EntityType<?>> ORNAMENTAL_FISH = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("ornamental_fish"));

    /** Emeralds a master fisherman asks for a Bucket of Koi Fry (with a bucket); a wandering trader asks one more. */
    public static final int KOI_FRY_PRICE = 6;

    private KoiPonds() {
    }

    private static Item.Properties bucket() {
        return new Item.Properties().stacksTo(1).component(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY);
    }

    /** What the creative tab shows for {@code item}: a plain Bucket of Koi and one of every variety, and anything else as itself. */
    public static List<ItemStack> tabStacks(Item item) {
        if (item == KOI_BUCKET.get()) {
            // A plain one first (a common koi at random), then one of each variety.
            List<ItemStack> stacks = new ArrayList<>();
            stacks.add(new ItemStack(item));
            Arrays.stream(KoiVariety.values()).map(KoiBucketItem::of).forEach(stacks::add);
            return stacks;
        }
        return List.of(new ItemStack(item));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(KOI.get(), KoiEntity.createAttributes().build()));
        NeoForge.EVENT_BUS.addListener(KoiPonds::onVillagerTrades);
        NeoForge.EVENT_BUS.addListener(KoiPonds::onWandererTrades);
    }

    /** Master fishermen sell Buckets of Koi Fry. */
    private static void onVillagerTrades(VillagerTradesEvent event) {
        if (event.getType() == VillagerProfession.FISHERMAN) {
            event.getTrades().get(4).add(new BasicItemListing(new ItemStack(Items.EMERALD, KOI_FRY_PRICE), new ItemStack(Items.BUCKET),
                    new ItemStack(KOI_FRY_BUCKET.get()), 6, 20, 0.05F));
        }
    }

    /** Wandering traders sell them too, bucket and all. */
    private static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add(new BasicItemListing(KOI_FRY_PRICE + 1, new ItemStack(KOI_FRY_BUCKET.get()), 3, 1));
    }
}
