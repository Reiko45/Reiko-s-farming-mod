package io.github.reiko45.reikosfarming.yak;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.parlor.MilkBottleItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MilkBucketItem;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Yaks: big, shaggy cattle of the cold mountains, for rich milk, butter tea and the warmest fiber there is.
 *
 * <ul>
 *   <li>Yaks ({@link YakEntity}) live wild on snowy slopes, in groves and on windswept hills, in black, brown, pied and (now
 *       and then) white coats, and breed on wheat and barley. Snow and powder snow don't bother them; they're happiest where
 *       it's cold enough to snow, and sulk in hot places (see {@link io.github.reiko45.reikosfarming.care.AnimalCare}). They
 *       love salt: they follow anyone holding some, and a pinch by hand is a treat.</li>
 *   <li>A bucket milks a yak for Yak Milk, which goes wherever milk does and churns into three Yak Butter.</li>
 *   <li>Shears comb the down out of a grown yak's coat: Yak Fiber in the yak's own colour (black, brown, grey from a pied yak,
 *       natural cream from a white one). It grows back by itself ({@code yakFiberRegrowTime}), or at once on a feed from a
 *       Feeding Trough. The Spinning Wheel spins it into Yak Yarn, the warmest of the yarns.</li>
 *   <li>The {@link TeaChurnBlock Tea Churn} churns tea with Yak Butter and salt into Butter Tea, poured into bowls or Teacups:
 *       filling, warming and a pick-me-up.</li>
 * </ul>
 */
public final class Yaks {
    // --- The animal

    public static final DeferredHolder<EntityType<?>, EntityType<YakEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("yak", () -> EntityType.Builder.of(YakEntity::new, MobCategory.CREATURE)
                    .sized(1.2F, 1.5F)
                    .eyeHeight(1.2F)
                    .clientTrackingRange(10)
                    .build("yak"));

    /** A near-black shaggy coat and pale horns. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("yak_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x2A2523, 0xCFC3AE, new Item.Properties()));

    // --- Milk and butter

    /** What a yak gives when milked: drinks like milk, and counts as milk in every recipe that takes {@code c:buckets/milk}. */
    public static final DeferredItem<MilkBucketItem> YAK_MILK_BUCKET = ModRegistries.ITEMS.register("yak_milk_bucket",
            () -> new MilkBucketItem(new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    /** A quarter of a bucket of yak milk, in a glass bottle. */
    public static final DeferredItem<MilkBottleItem> YAK_MILK_BOTTLE = ModRegistries.ITEMS.register("yak_milk_bottle",
            () -> new MilkBottleItem(new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE)));
    /** Rich golden butter churned from yak milk: butter anywhere butter goes, and what makes Butter Tea. */
    public static final DeferredItem<Item> YAK_BUTTER = ModRegistries.ITEMS.registerSimpleItem("yak_butter");

    // --- Fiber

    /** The soft down combed (sheared) out of a yak's coat, in the yak's colour. */
    public static final DeferredItem<Item> YAK_FIBER = ModRegistries.ITEMS.registerSimpleItem("yak_fiber");

    // --- Butter tea

    public static final DeferredBlock<TeaChurnBlock> TEA_CHURN = ModRegistries.BLOCKS.register("tea_churn",
            () -> new TeaChurnBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_BROWN)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> TEA_CHURN_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(TEA_CHURN);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TeaChurnBlockEntity>> TEA_CHURN_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("tea_churn",
                    () -> BlockEntityType.Builder.of(TeaChurnBlockEntity::new, TEA_CHURN.get()).build(null));

    /** Tea churned with yak butter and salt, in a wooden bowl: filling, warming, and tea's pick-me-up. */
    public static final DeferredItem<ButterTeaItem> BUTTER_TEA = ModRegistries.ITEMS.register("butter_tea",
            () -> new ButterTeaItem(new Item.Properties().stacksTo(1).craftRemainder(Items.BOWL)
                    .food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.8F).alwaysEdible().usingConvertsTo(Items.BOWL).build())));

    /** The spawn egg, after the other animals'. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    /** The milk and the butter, after the water buffalo's cheeses. */
    public static final List<DeferredItem<? extends Item>> DAIRY = List.of(YAK_MILK_BUCKET, YAK_MILK_BOTTLE, YAK_BUTTER);
    /** The churn and its Butter Tea, after the teas. */
    public static final List<DeferredItem<? extends Item>> TEA_THINGS = List.of(TEA_CHURN_ITEM, BUTTER_TEA);

    // --- Tags

    /** What yaks eat, breed on and follow: wheat and barley. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("yak_food"));
    /** What yaks lick from your hand as a treat, and follow you for: salt. */
    public static final TagKey<Item> SALT_LICKS = ItemTags.create(ReikosFarming.id("yak_salt_licks"));
    /** Yak milk, in buckets and bottles. */
    public static final TagKey<Item> YAK_MILK = ItemTags.create(ReikosFarming.id("yak_milk"));
    /** The tea a Tea Churn takes, a cup at a time: this mod's Tea, and HarvestCraft's Hot Tea. */
    public static final TagKey<Item> CHURN_TEAS = ItemTags.create(ReikosFarming.id("tea_churn_teas"));
    /** The butter a Tea Churn takes: Yak Butter. */
    public static final TagKey<Item> CHURN_BUTTERS = ItemTags.create(ReikosFarming.id("tea_churn_butters"));
    /** The salt a Tea Churn takes: {@code c:salt}. */
    public static final TagKey<Item> CHURN_SALTS = ItemTags.create(ReikosFarming.id("tea_churn_salts"));
    /** What a Tea Churn pours Butter Tea into, besides a Teacup: a bowl. */
    public static final TagKey<Item> CHURN_BOWLS = ItemTags.create(ReikosFarming.id("tea_churn_bowls"));
    /** What wild yaks spawn on: what goats do (grass, snow, stone and gravel). */
    public static final TagKey<Block> SPAWNS_ON = BlockTags.create(ReikosFarming.id("yak_spawnable_on"));
    /** Biomes yaks live wild in: snowy slopes, groves and windswept hills. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_yaks"));

    /** How much butter a bucket of yak milk churns into: it's much richer than cow's milk. */
    public static final int BUTTER_PER_BUCKET = 3;

    private Yaks() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), YakEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        YakEntity::checkYakSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
    }

    // --- Fiber

    /** {@code count} Yak Fiber in the colour of a {@code variant} yak's down: natural (cream) from a white yak. */
    public static ItemStack fiberFrom(YakEntity.Variant variant, int count) {
        ItemStack fiber = new ItemStack(YAK_FIBER.get(), count);
        DyeColor color = variant.fiberColor();
        return color == null ? fiber : Dyeing.dyed(fiber, color);
    }

    // --- The weather

    /** How a yak finds the air somewhere. */
    public enum Climate {
        /** Cold enough to snow: just how a yak likes it. */
        COLD,
        /** Neither here nor there. */
        MILD,
        /** A hot biome (a desert, savanna or badlands, or the Nether): too hot under all that hair. */
        HOT
    }

    /** Biomes warmer than this are too hot for a yak. Plains are 0.8, jungles 0.95; deserts, savannas and badlands 2. */
    public static final float HOT_BIOME = 1.0F;

    /** How the air at {@code pos} feels to a yak: cold enough to snow there (high up, it gets colder), hot, or mild. */
    public static Climate climate(LevelReader level, BlockPos pos) {
        Biome biome = level.getBiome(pos).value();
        if (biome.coldEnoughToSnow(pos)) {
            return Climate.COLD;
        }
        return biome.getBaseTemperature() > HOT_BIOME ? Climate.HOT : Climate.MILD;
    }

    // --- Config

    public static int fiberRegrowTime() {
        return Config.SPEC.isLoaded() ? Config.YAK_FIBER_REGROW_TIME.get() : Config.YAK_FIBER_REGROW_TIME.getDefault();
    }

    public static int churnPlunges() {
        return Config.SPEC.isLoaded() ? Config.TEA_CHURN_PLUNGES.get() : Config.TEA_CHURN_PLUNGES.getDefault();
    }

    /** Whether {@code stack} is something a yak treats as a lick of salt. */
    public static boolean isSaltLick(@Nullable ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.is(SALT_LICKS);
    }
}
