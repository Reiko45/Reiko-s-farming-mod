package io.github.reiko45.reikosfarming.gamefish;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.fishfarm.FarmFishEntity;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.fishfarm.FryBucketItem;
import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * Freshwater game fish, and something to brag about them with.
 *
 * <ul>
 *   <li>{@link BassEntity Largemouth bass}, {@link PikeEntity northern pike}, {@link PerchEntity yellow perch} and
 *       {@link WalleyeEntity walleye} live in rivers, lakes and swamps. Cast near one you can see and it may well be the one that bites.</li>
 *   <li>Whatever's caught in fresh water on a rod is mostly a freshwater fish now ({@link FreshwaterCatchModifier}).</li>
 *   <li>Every fish caught on a rod is weighed ({@link GameFishing}). A really big one is a trophy, for a {@link TrophyMountBlock Trophy
 *       Mount}, and the best there have been are on the {@link RecordBoardBlock Fishing Record Board} ({@link FishRecords}).</li>
 * </ul>
 */
public final class GameFish {
    public static final DeferredHolder<EntityType<?>, EntityType<BassEntity>> BASS = fish("largemouth_bass", BassEntity::new, 0.6F, 0.5F);
    public static final DeferredHolder<EntityType<?>, EntityType<PikeEntity>> PIKE = fish("northern_pike", PikeEntity::new, 0.9F, 0.4F);
    public static final DeferredHolder<EntityType<?>, EntityType<PerchEntity>> PERCH = fish("yellow_perch", PerchEntity::new, 0.4F, 0.35F);
    public static final DeferredHolder<EntityType<?>, EntityType<WalleyeEntity>> WALLEYE = fish("walleye", WalleyeEntity::new, 0.7F, 0.42F);

    public static final DeferredItem<DeferredSpawnEggItem> BASS_SPAWN_EGG = egg("largemouth_bass", BASS, 0x566B2E, 0x1F2812);
    public static final DeferredItem<DeferredSpawnEggItem> PIKE_SPAWN_EGG = egg("northern_pike", PIKE, 0x4A5C2A, 0xD9DB95);
    public static final DeferredItem<DeferredSpawnEggItem> PERCH_SPAWN_EGG = egg("yellow_perch", PERCH, 0xE6B436, 0x3D4519);
    public static final DeferredItem<DeferredSpawnEggItem> WALLEYE_SPAWN_EGG = egg("walleye", WALLEYE, 0x8C7A33, 0xE9F4EF);

    // --- Buckets

    public static final DeferredItem<MobBucketItem> BASS_BUCKET = bucket("largemouth_bass", BASS);
    public static final DeferredItem<MobBucketItem> PIKE_BUCKET = bucket("northern_pike", PIKE);
    public static final DeferredItem<MobBucketItem> PERCH_BUCKET = bucket("yellow_perch", PERCH);
    public static final DeferredItem<MobBucketItem> WALLEYE_BUCKET = bucket("walleye", WALLEYE);
    public static final DeferredItem<FryBucketItem> BASS_FRY_BUCKET = fryBucket("largemouth_bass", BASS);
    public static final DeferredItem<FryBucketItem> PIKE_FRY_BUCKET = fryBucket("northern_pike", PIKE);
    public static final DeferredItem<FryBucketItem> PERCH_FRY_BUCKET = fryBucket("yellow_perch", PERCH);
    public static final DeferredItem<FryBucketItem> WALLEYE_FRY_BUCKET = fryBucket("walleye", WALLEYE);

    // --- To eat

    public static final DeferredItem<Item> RAW_BASS = food("raw_largemouth_bass", 2, 0.1F);
    public static final DeferredItem<Item> COOKED_BASS = food("cooked_largemouth_bass", 6, 0.6F);
    public static final DeferredItem<Item> RAW_PIKE = food("raw_northern_pike", 3, 0.1F);
    public static final DeferredItem<Item> COOKED_PIKE = food("cooked_northern_pike", 7, 0.7F);
    public static final DeferredItem<Item> RAW_PERCH = food("raw_yellow_perch", 1, 0.1F);
    public static final DeferredItem<Item> COOKED_PERCH = food("cooked_yellow_perch", 4, 0.6F);
    public static final DeferredItem<Item> RAW_WALLEYE = food("raw_walleye", 2, 0.1F);
    public static final DeferredItem<Item> COOKED_WALLEYE = food("cooked_walleye", 6, 0.8F);
    public static final DeferredItem<Item> LEMON_BUTTER_BASS = food("lemon_butter_bass", 9, 0.9F);
    public static final DeferredItem<Item> SMOKED_PIKE = food("smoked_northern_pike", 8, 1.0F);
    public static final DeferredItem<Item> FRIED_PERCH = food("fried_perch", 6, 0.8F);
    /** Walleye fried by the lake, with potatoes and beans, the way it's meant to be. */
    public static final DeferredItem<Item> SHORE_LUNCH = ModRegistries.ITEMS.registerSimpleItem("shore_lunch", new Item.Properties().stacksTo(16)
            .food(new FoodProperties.Builder().nutrition(12).saturationModifier(0.9F).usingConvertsTo(Items.BOWL).build()));

    // --- To brag with

    /** What a trophy fish weighed, who caught it and when. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<FishCatch>> CATCH = ModRegistries.DATA_COMPONENTS.registerComponentType("fish_catch",
            builder -> builder.persistent(FishCatch.CODEC).networkSynchronized(FishCatch.STREAM_CODEC));

    public static final DeferredBlock<RecordBoardBlock> RECORD_BOARD = ModRegistries.BLOCKS.register("fishing_record_board",
            () -> new RecordBoardBlock(wooden()));
    public static final DeferredItem<BlockItem> RECORD_BOARD_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(RECORD_BOARD);
    public static final DeferredBlock<TrophyMountBlock> TROPHY_MOUNT = ModRegistries.BLOCKS.register("trophy_mount", () -> new TrophyMountBlock(wooden()));
    public static final DeferredItem<BlockItem> TROPHY_MOUNT_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(TROPHY_MOUNT);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RecordBoardBlockEntity>> RECORD_BOARD_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("fishing_record_board", () -> BlockEntityType.Builder.of(RecordBoardBlockEntity::new, RECORD_BOARD.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TrophyMountBlockEntity>> TROPHY_MOUNT_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("trophy_mount", () -> BlockEntityType.Builder.of(TrophyMountBlockEntity::new, TROPHY_MOUNT.get()).build(null));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(BASS_SPAWN_EGG, PIKE_SPAWN_EGG, PERCH_SPAWN_EGG, WALLEYE_SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> STOCK = List.of(BASS_FRY_BUCKET, PIKE_FRY_BUCKET, PERCH_FRY_BUCKET, WALLEYE_FRY_BUCKET, BASS_BUCKET, PIKE_BUCKET,
            PERCH_BUCKET, WALLEYE_BUCKET);
    public static final List<DeferredItem<Item>> FOODS = List.of(RAW_BASS, COOKED_BASS, LEMON_BUTTER_BASS, RAW_PIKE, COOKED_PIKE, SMOKED_PIKE, RAW_PERCH, COOKED_PERCH,
            FRIED_PERCH, RAW_WALLEYE, COOKED_WALLEYE, SHORE_LUNCH);
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(RECORD_BOARD_ITEM, TROPHY_MOUNT_ITEM);

    // --- Tags

    /** The fish the records are kept of, in the order they're on the board. */
    public static final TagKey<Item> RECORD_FISH = ItemTags.create(ReikosFarming.id("record_fish"));
    /** Fish of the sea: in fresh water something else bites instead, most of the time ({@code freshwaterCatchChance}). */
    public static final TagKey<Item> SEA_CATCHES = ItemTags.create(ReikosFarming.id("sea_catches"));
    /** What a bass lies under: lily pads, logs, leaves and the like. */
    public static final TagKey<Block> FISH_COVER = BlockTags.create(ReikosFarming.id("fish_cover"));
    /** What a pike hangs in: weed. */
    public static final TagKey<Block> FISH_WEED = BlockTags.create(ReikosFarming.id("fish_weed"));
    /** What a pike eats, besides fry. */
    public static final TagKey<EntityType<?>> PIKE_PREY = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("pike_prey"));
    public static final TagKey<Biome> BASS_SPAWN_IN = biomes("spawns_largemouth_bass");
    public static final TagKey<Biome> PIKE_SPAWN_IN = biomes("spawns_northern_pike");
    public static final TagKey<Biome> PERCH_SPAWN_IN = biomes("spawns_yellow_perch");
    public static final TagKey<Biome> WALLEYE_SPAWN_IN = biomes("spawns_walleye");

    /** How far down in the water they live. */
    private static final int DEEPEST = 13;
    /** Only one in this many of those that could turn up in a pond does. */
    private static final int RARE_IN_PONDS = 6;
    private static final int FRY_PRICE = 4;

    private GameFish() {
    }

    // --- Making them

    private static <T extends GameFishEntity> DeferredHolder<EntityType<?>, EntityType<T>> fish(String name, EntityType.EntityFactory<T> factory, float width, float height) {
        return ModRegistries.ENTITY_TYPES.register(name, () -> EntityType.Builder.of(factory, MobCategory.WATER_AMBIENT).sized(width, height).eyeHeight(height * 0.6F)
                .clientTrackingRange(5).build(name));
    }

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, Supplier<? extends EntityType<? extends Mob>> type, int back, int spots) {
        return ModRegistries.ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    private static Item.Properties inBucket() {
        return new Item.Properties().stacksTo(1).component(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY);
    }

    private static DeferredItem<MobBucketItem> bucket(String name, Supplier<? extends EntityType<? extends GameFishEntity>> type) {
        return ModRegistries.ITEMS.register(name + "_bucket", () -> new MobBucketItem(type.get(), Fluids.WATER, SoundEvents.BUCKET_EMPTY_FISH, inBucket()));
    }

    private static DeferredItem<FryBucketItem> fryBucket(String name, Supplier<? extends EntityType<? extends FarmFishEntity>> type) {
        return ModRegistries.ITEMS.register(name + "_fry_bucket",
                () -> new FryBucketItem(type, inBucket().component(FishFarming.FRY_COUNT.get(), FishFarming.FRY_PER_BUCKET)));
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.registerSimpleItem(name,
                new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build()));
    }

    private static BlockBehaviour.Properties wooden() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).instrument(NoteBlockInstrument.BASS).strength(1.5F).sound(SoundType.WOOD).noOcclusion().ignitedByLava();
    }

    private static TagKey<Biome> biomes(String name) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id(name));
    }

    // --- Config

    /** How far off a game fish sees a bobber, in blocks; 0 if they don't care for them. */
    public static int lureRange() {
        return Config.SPEC.isLoaded() ? Config.GAME_FISH_LURE_RANGE.get() : Config.GAME_FISH_LURE_RANGE.getDefault();
    }

    public static double freshwaterCatchChance() {
        return Config.SPEC.isLoaded() ? Config.FRESHWATER_CATCH_CHANCE.get() : Config.FRESHWATER_CATCH_CHANCE.getDefault();
    }

    public static boolean pikesHunt() {
        return Config.SPEC.isLoaded() ? Config.PIKES_HUNT.get() : Config.PIKES_HUNT.getDefault();
    }

    public static int pikeHungerTime() {
        return Config.SPEC.isLoaded() ? Config.PIKE_HUNGER_TIME.get() : Config.PIKE_HUNGER_TIME.getDefault();
    }

    public static boolean weighs() {
        return Config.SPEC.isLoaded() ? Config.WEIGH_FISH.get() : Config.WEIGH_FISH.getDefault();
    }

    public static boolean announces() {
        return Config.SPEC.isLoaded() ? Config.FISH_RECORD_MESSAGES.get() : Config.FISH_RECORD_MESSAGES.getDefault();
    }

    public static boolean inPounds() {
        return Config.SPEC.isLoaded() ? Config.FISH_WEIGHTS_IN_POUNDS.get() : Config.FISH_WEIGHTS_IN_POUNDS.getDefault();
    }

    // --- In the water

    /** Whether there's weed at {@code pos} or right beside it. */
    public static boolean isWeedy(BlockGetter level, BlockPos pos) {
        if (level.getBlockState(pos).is(FISH_WEED) || level.getBlockState(pos.below()).is(FISH_WEED)) {
            return true;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (level.getBlockState(pos.relative(side)).is(FISH_WEED)) {
                return true;
            }
        }
        return false;
    }

    /**
     * As fish do, but only near the top of the water, not in some flooded cave. In a pond in the woods or the fields hardly anything else
     * swims, so they don't come there as readily: they'd be all the fish there are for a long way round, and the river next to it empty.
     */
    private static boolean checkSpawnRules(EntityType<? extends Mob> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (spawnType == MobSpawnType.NATURAL && random.nextInt(RARE_IN_PONDS) != 0) {
            Holder<Biome> biome = level.getBiome(pos);
            if (!biome.is(BiomeTags.IS_RIVER) && !biome.is(Tags.Biomes.IS_SWAMP)) {
                return false;
            }
        }
        return pos.getY() <= level.getSeaLevel() && pos.getY() >= level.getSeaLevel() - DEEPEST && SeaAnimal.hasRoom(level, pos, 2, 0);
    }

    // --- Prices

    /** How much more a trophy fetches: the more it's over what's ordinary, the more anybody pays for it. */
    public static double priceFactor(ItemStack stack) {
        FishCatch prize = FishCatch.of(stack);
        FishSize size = prize == null ? null : FishSize.of(stack);
        return size == null ? 1.0 : Mth.clamp(prize.weight() / size.typical() * 2.0, 1.0, 40.0);
    }

    /** A bucket of fry of one of them, whichever the fisherman has. */
    private record FryListing(int price, int uses, int experience) implements VillagerTrades.ItemListing {
        @Override
        public MerchantOffer getOffer(Entity trader, RandomSource random) {
            ItemStack fry = new ItemStack(STOCK.get(random.nextInt(4)).get());
            return new MerchantOffer(new ItemCost(Items.EMERALD, price), Optional.of(new ItemCost(Items.BUCKET)), fry, uses, experience, 0.05F);
        }
    }

    // --- Tooltips

    /** What a trophy weighed and who caught it, and what the fish in a bucket weighs. */
    private static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        FishCatch prize = FishCatch.of(stack);
        List<Component> lines = event.getToolTip();
        if (prize != null) {
            FishSize size = FishSize.of(stack);
            int at = Math.min(1, lines.size());
            lines.add(at, Component.translatable("item.reikosfarming.trophy_fish.caught", prize.angler(), prize.day()).withStyle(ChatFormatting.GRAY));
            lines.add(at, (size == null ? FishSize.both(prize.weight()).copy()
                    : Component.translatable("item.reikosfarming.trophy_fish.weight", FishSize.both(prize.weight()), size.length(prize.weight()))).withStyle(ChatFormatting.GOLD));
        } else if (stack.is(BASS_BUCKET) || stack.is(PIKE_BUCKET) || stack.is(PERCH_BUCKET) || stack.is(WALLEYE_BUCKET)) {
            float weight = stack.getOrDefault(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY).copyTag().getFloat("Weight");
            if (weight > 0.0F) {
                lines.add(Math.min(1, lines.size()), FishSize.both(weight).copy().withStyle(ChatFormatting.GRAY));
            }
        }
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        ModRegistries.LOOT_MODIFIERS.register("freshwater_catch", () -> FreshwaterCatchModifier.CODEC);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(BASS.get(), BassEntity.createAttributes().build());
            event.put(PIKE.get(), PikeEntity.createAttributes().build());
            event.put(PERCH.get(), PerchEntity.createAttributes().build());
            event.put(WALLEYE.get(), WalleyeEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            for (Supplier<? extends EntityType<? extends Mob>> type : List.of(BASS, PIKE, PERCH, WALLEYE)) {
                event.register(type.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, GameFish::checkSpawnRules,
                        RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
        });
        modEventBus.addListener((RegisterDataMapTypesEvent event) -> event.register(FishSize.DATA));
        modEventBus.addListener(FishRecordsPayload::register);
        // Before a stocked pond has its say: a fish that's seen to bite is the one that's caught. And weighed once everyone has had theirs.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, GameFishing::onItemFished);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, GameFishing::onCatchLanded);
        NeoForge.EVENT_BUS.addListener(FishRecords::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener(GameFish::onTooltip);
        NeoForge.EVENT_BUS.addListener((VillagerTradesEvent event) -> {
            if (event.getType() == VillagerProfession.FISHERMAN) {
                event.getTrades().get(3).add(new FryListing(FRY_PRICE, 8, 15));
                event.getTrades().get(4).add(new BasicItemListing(new ItemStack(Items.EMERALD, 6), new ItemStack(TROPHY_MOUNT_ITEM.get()), 4, 15, 0.05F));
            }
        });
        NeoForge.EVENT_BUS.addListener((WandererTradesEvent event) -> event.getGenericTrades().add(new BasicItemListing(FRY_PRICE + 1, new ItemStack(PERCH_FRY_BUCKET.get()), 4, 1)));
    }
}
