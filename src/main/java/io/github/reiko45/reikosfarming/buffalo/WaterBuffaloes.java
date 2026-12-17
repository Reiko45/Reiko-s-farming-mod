package io.github.reiko45.reikosfarming.buffalo;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.parlor.MilkBottleItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MilkBucketItem;
import net.minecraft.world.level.LevelAccessor;

import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Water buffalo: big, gentle, wet-loving cattle that plough paddies and give rich milk.
 *
 * <ul>
 *   <li>Water buffalo ({@link WaterBuffaloEntity}) live wild in swamps, mangroves and by jungle rivers, and breed on wheat,
 *       rice and sugar cane. They love a wallow: each day they go looking for water or mud to lie in, and one that's had its
 *       wallow is happier, one that hasn't unhappier (see {@link io.github.reiko45.reikosfarming.care.AnimalCare}).</li>
 *   <li>A Buffalo Plough goes on a grown buffalo. Lead it on a lead and it ploughs a strip three blocks wide behind it
 *       ({@code buffaloPloughWidth}): grass and dirt into farmland, and mud, or ground beside water, into a
 *       {@link PaddyFieldBlock Paddy Field}, flooded for rice. Rice grows faster in a paddy ({@code paddyGrowthChance}), which
 *       never dries out and isn't trampled; nothing else grows there. Sneak and use shears to take the plough off.</li>
 *   <li>A bucket milks a buffalo for Buffalo Milk, richer than a cow's: it churns into three butter rather than two, and the
 *       {@link CheeseKettleBlock Cheese Kettle} stretches its curds into twice the Mozzarella. Mozzarella makes Burrata, a
 *       Margherita pizza, and does anywhere cheese is called for.</li>
 * </ul>
 */
public final class WaterBuffaloes {
    // --- The animal

    public static final DeferredHolder<EntityType<?>, EntityType<WaterBuffaloEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("water_buffalo", () -> EntityType.Builder.of(WaterBuffaloEntity::new, MobCategory.CREATURE)
                    .sized(1.3F, 1.5F)
                    .eyeHeight(1.25F)
                    .clientTrackingRange(10)
                    .build("water_buffalo"));

    /** A slate grey hide and pale horns. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("water_buffalo_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x3B3836, 0xB9A98F, new Item.Properties()));

    /** What a water buffalo gives when milked: drinks like milk, and counts as milk in every recipe that takes {@code c:buckets/milk}. */
    public static final DeferredItem<MilkBucketItem> BUFFALO_MILK_BUCKET = ModRegistries.ITEMS.register("buffalo_milk_bucket",
            () -> new MilkBucketItem(new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    /** A quarter of a bucket of buffalo milk, in a glass bottle. */
    public static final DeferredItem<MilkBottleItem> BUFFALO_MILK_BOTTLE = ModRegistries.ITEMS.register("buffalo_milk_bottle",
            () -> new MilkBottleItem(new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE)));
    /** A wooden yoke with traces back to a little iron-shod plough: put it on a buffalo, and lead it to plough. */
    public static final DeferredItem<BuffaloPloughItem> BUFFALO_PLOUGH = ModRegistries.ITEMS.register("buffalo_plough",
            () -> new BuffaloPloughItem(new Item.Properties().stacksTo(1)));

    // --- The paddy

    public static final DeferredBlock<PaddyFieldBlock> PADDY_FIELD = ModRegistries.BLOCKS.register("paddy_field",
            () -> new PaddyFieldBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_CYAN)
                    .randomTicks()
                    .strength(0.6F)
                    .sound(SoundType.MUD)
                    .isViewBlocking((state, level, pos) -> true)
                    .isSuffocating((state, level, pos) -> true)));
    public static final DeferredItem<BlockItem> PADDY_FIELD_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(PADDY_FIELD);

    // --- Mozzarella

    public static final DeferredBlock<CheeseKettleBlock> CHEESE_KETTLE = ModRegistries.BLOCKS.register("cheese_kettle",
            () -> new CheeseKettleBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.COPPER)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> CHEESE_KETTLE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(CHEESE_KETTLE);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CheeseKettleBlockEntity>> CHEESE_KETTLE_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("cheese_kettle",
                    () -> BlockEntityType.Builder.of(CheeseKettleBlockEntity::new, CHEESE_KETTLE.get()).build(null));

    /** Soft, milky balls of fresh cheese, stretched from curds in hot water. */
    public static final DeferredItem<Item> MOZZARELLA = ModRegistries.ITEMS.register("mozzarella",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.6F).build())));
    /** A pouch of mozzarella filled with shreds of curd and cream. */
    public static final DeferredItem<Item> BURRATA = ModRegistries.ITEMS.register("burrata",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.8F).build())));

    /** The spawn egg, after the other animals'. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    /** The plough, the paddy and the kettle, after the Milking Machine. */
    public static final List<DeferredItem<? extends Item>> TOOLS = List.of(BUFFALO_PLOUGH, PADDY_FIELD_ITEM, CHEESE_KETTLE_ITEM);
    /** The milk and its cheeses, after the goat milk bottle. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(BUFFALO_MILK_BUCKET, BUFFALO_MILK_BOTTLE, MOZZARELLA, BURRATA);

    // --- Tags

    /** What water buffalo eat, breed on and follow: wheat, rice and sugar cane. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("water_buffalo_food"));
    /** Buffalo milk, in buckets and bottles. */
    public static final TagKey<Item> BUFFALO_MILK = ItemTags.create(ReikosFarming.id("buffalo_milk"));
    /** What the Cheese Kettle takes as a bucket of milk: {@code #c:buckets/milk}. */
    public static final TagKey<Item> KETTLE_MILK = ItemTags.create(ReikosFarming.id("cheese_kettle_milk"));
    /** What sets milk into curds in the Cheese Kettle: vinegar, or a lemon or lime. */
    public static final TagKey<Item> CURDLERS = ItemTags.create(ReikosFarming.id("curdlers"));
    /** The cream that fills a Burrata: a bucket of buffalo milk, or any mod's cream. */
    public static final TagKey<Item> BURRATA_CREAMS = ItemTags.create(ReikosFarming.id("burrata_creams"));

    /** Crops that grow in a Paddy Field: rice, this mod's and HarvestCraft's. Nothing else can be planted in one. */
    public static final TagKey<Block> PADDY_CROPS = BlockTags.create(ReikosFarming.id("paddy_crops"));
    /** Ground a Buffalo Plough turns into a Paddy Field, wherever it is: mud. */
    public static final TagKey<Block> PADDY_SOILS = BlockTags.create(ReikosFarming.id("paddy_soils"));
    /** What a buffalo wallows in, besides water: mud and paddies. */
    public static final TagKey<Block> WALLOWS = BlockTags.create(ReikosFarming.id("buffalo_wallows"));
    /** What wild buffalo spawn on: grass, and the mud of mangroves. */
    public static final TagKey<Block> SPAWNS_ON = BlockTags.create(ReikosFarming.id("water_buffalo_spawnable_on"));
    /** What heats a Cheese Kettle: what heats a Fryer. */
    public static final TagKey<Block> KETTLE_HEAT_SOURCES = BlockTags.create(ReikosFarming.id("cheese_kettle_heat_sources"));
    /** Biomes water buffalo live wild in. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_water_buffalo"));

    private WaterBuffaloes() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityAttributeCreationEvent event) ->
                event.put(ENTITY.get(), WaterBuffaloEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        WaterBuffaloEntity::checkBuffaloSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        NeoForge.EVENT_BUS.addListener(PaddyFieldBlock::onCropGrow);
    }

    // --- Milk

    /**
     * The milk a bucket on {@code animal} fills with, before any quality: buffalo milk from a buffalo, yak milk from a yak, milk
     * from a cow.
     */
    public static ItemStack milkBucketFor(Animal animal) {
        if (animal instanceof io.github.reiko45.reikosfarming.yak.YakEntity) {
            return new ItemStack(io.github.reiko45.reikosfarming.yak.Yaks.YAK_MILK_BUCKET.get());
        }
        if (animal instanceof io.github.reiko45.reikosfarming.reindeer.ReindeerEntity) {
            return new ItemStack(io.github.reiko45.reikosfarming.reindeer.Reindeer.REINDEER_MILK_BUCKET.get());
        }
        if (animal instanceof net.minecraft.world.entity.animal.camel.Camel) {
            return new ItemStack(io.github.reiko45.reikosfarming.camel.Camels.CAMEL_MILK_BUCKET.get());
        }
        return new ItemStack(animal instanceof WaterBuffaloEntity ? BUFFALO_MILK_BUCKET.get() : Items.MILK_BUCKET);
    }

    /** Whether {@code animal} is a buffalo hard at work at the plough, which makes it hungry twice as fast. */
    public static boolean isPloughing(Animal animal) {
        return animal instanceof WaterBuffaloEntity buffalo && buffalo.hasPlough() && buffalo.isLedByAPlayer();
    }

    // --- Config

    public static int ploughWidth() {
        return Config.SPEC.isLoaded() ? Config.BUFFALO_PLOUGH_WIDTH.get() : Config.BUFFALO_PLOUGH_WIDTH.getDefault();
    }

    public static double paddyGrowthChance() {
        return Config.SPEC.isLoaded() ? Config.PADDY_GROWTH_CHANCE.get() : Config.PADDY_GROWTH_CHANCE.getDefault();
    }

    public static int curdTime() {
        return Config.SPEC.isLoaded() ? Config.CHEESE_KETTLE_CURD_TIME.get() : Config.CHEESE_KETTLE_CURD_TIME.getDefault();
    }

    public static int stretches() {
        return Config.SPEC.isLoaded() ? Config.CHEESE_KETTLE_STRETCHES.get() : Config.CHEESE_KETTLE_STRETCHES.getDefault();
    }

    /** Whether {@code state} is something a buffalo wallows in when it stands on it. */
    public static boolean isWallow(BlockState state) {
        return state.is(WALLOWS);
    }

    /** Whether {@code level} has water beside {@code pos} on any of its four sides. */
    public static boolean isBesideWater(LevelAccessor level, BlockPos pos) {
        for (var direction : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            if (level.getFluidState(pos.relative(direction)).is(net.minecraft.tags.FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }
}
