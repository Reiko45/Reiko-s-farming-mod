package io.github.reiko45.reikosfarming.river;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.fishfarm.FryBucketItem;
import io.github.reiko45.reikosfarming.hummingbird.Hummingbirds;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.sealife.HintItem;
import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * What lives in rivers: manatees ({@link ManateeEntity}), river dolphins ({@link RiverDolphinEntity}), piranhas ({@link PiranhaEntity}),
 * electric eels ({@link ElectricEelEntity}) and sturgeon ({@link SturgeonEntity}).
 *
 * <ul>
 *   <li>Manatees graze the river, and the crops along the bank do well by it ({@link #dung}, {@code manateeFeedsCropsRadius}).</li>
 *   <li>A river dolphin that's been fed helps with the fishing ({@link #onItemFished}) and brings presents.</li>
 *   <li>Piranhas strip meat to the bone, and anything bleeding too. Their jaws make scissors.</li>
 *   <li>An electric eel in an {@link EelTankBlock Eel Tank} runs Grow Lights and gives a redstone signal, for a fish now and then.</li>
 *   <li>Sturgeon are raised for their roe. Salted, it's Caviar ({@link Caviar}), best on Blini with sour cream.</li>
 * </ul>
 */
public final class RiverLife {
    /** How far a dolphin comes to help with the fishing, in blocks. */
    public static final double HELP_RANGE = 16.0;
    /** How many crops a manatee does good each time. */
    public static final int DUNG_CROPS = 3;
    /** Rivers are full of life, but big animals are a rare sight there too. */
    private static final int RARITY = 3;
    /** Emeralds a fisherman asks for a Bucket of Sturgeon Fry, with a bucket; and what a wandering trader does. */
    public static final int STURGEON_FRY_PRICE = 8;
    public static final int STURGEON_FRY_WANDERER_PRICE = 10;
    /** Emeralds a fisherman gives for a jar of Caviar. */
    public static final int CAVIAR_PRICE = 3;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A little squeak, for something that size. */
    public static final DeferredHolder<SoundEvent, SoundEvent> MANATEE_SQUEAK = sound("entity.manatee.squeak");
    /** Clicks, running into a squeal. */
    public static final DeferredHolder<SoundEvent, SoundEvent> RIVER_DOLPHIN_CALL = sound("entity.river_dolphin.call");
    /** A flurry of water and snapping teeth. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PIRANHA_FRENZY = sound("entity.piranha.frenzy");
    /** Red-bellied piranhas bark when they are caught. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PIRANHA_BARK = sound("entity.piranha.bark");
    /** A mains hum, with a crackle in it. */
    public static final DeferredHolder<SoundEvent, SoundEvent> EEL_HUM = sound("entity.electric_eel.hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> EEL_ZAP = sound("entity.electric_eel.zap");

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<ManateeEntity>> MANATEE = ModRegistries.ENTITY_TYPES.register("manatee",
            () -> EntityType.Builder.of(ManateeEntity::new, MobCategory.WATER_CREATURE).sized(1.4F, 1.0F).eyeHeight(0.6F).clientTrackingRange(10).build("manatee"));
    public static final DeferredHolder<EntityType<?>, EntityType<RiverDolphinEntity>> RIVER_DOLPHIN = ModRegistries.ENTITY_TYPES.register("river_dolphin",
            () -> EntityType.Builder.of(RiverDolphinEntity::new, MobCategory.WATER_CREATURE).sized(0.9F, 0.65F).eyeHeight(0.4F).clientTrackingRange(10).build("river_dolphin"));
    public static final DeferredHolder<EntityType<?>, EntityType<PiranhaEntity>> PIRANHA = ModRegistries.ENTITY_TYPES.register("piranha",
            () -> EntityType.Builder.of(PiranhaEntity::new, MobCategory.WATER_AMBIENT).sized(0.4F, 0.35F).eyeHeight(0.2F).clientTrackingRange(6).build("piranha"));
    public static final DeferredHolder<EntityType<?>, EntityType<ElectricEelEntity>> ELECTRIC_EEL = ModRegistries.ENTITY_TYPES.register("electric_eel",
            () -> EntityType.Builder.of(ElectricEelEntity::new, MobCategory.WATER_AMBIENT).sized(0.7F, 0.35F).eyeHeight(0.2F).clientTrackingRange(8).build("electric_eel"));
    public static final DeferredHolder<EntityType<?>, EntityType<SturgeonEntity>> STURGEON = ModRegistries.ENTITY_TYPES.register("sturgeon",
            () -> EntityType.Builder.of(SturgeonEntity::new, MobCategory.WATER_AMBIENT).sized(0.85F, 0.5F).eyeHeight(0.3F).clientTrackingRange(6).build("sturgeon"));

    public static final DeferredItem<DeferredSpawnEggItem> MANATEE_SPAWN_EGG = egg("manatee", MANATEE, 0x8F8D86, 0x5E7A34);
    public static final DeferredItem<DeferredSpawnEggItem> RIVER_DOLPHIN_SPAWN_EGG = egg("river_dolphin", RIVER_DOLPHIN, 0xE5A9AD, 0x8E858D);
    public static final DeferredItem<DeferredSpawnEggItem> PIRANHA_SPAWN_EGG = egg("piranha", PIRANHA, 0x566370, 0xD8432A);
    public static final DeferredItem<DeferredSpawnEggItem> ELECTRIC_EEL_SPAWN_EGG = egg("electric_eel", ELECTRIC_EEL, 0x4C4A3B, 0xD8812F);
    public static final DeferredItem<DeferredSpawnEggItem> STURGEON_SPAWN_EGG = egg("sturgeon", STURGEON, 0x6B7276, 0xD6D0B4);

    // --- Buckets, and what they give

    public static final DeferredItem<MobBucketItem> PIRANHA_BUCKET = ModRegistries.ITEMS.register("piranha_bucket",
            () -> new MobBucketItem(PIRANHA.get(), Fluids.WATER, SoundEvents.BUCKET_EMPTY_FISH, bucket()));
    public static final DeferredItem<MobBucketItem> EEL_BUCKET = ModRegistries.ITEMS.register("electric_eel_bucket",
            () -> new MobBucketItem(ELECTRIC_EEL.get(), Fluids.WATER, SoundEvents.BUCKET_EMPTY_FISH, bucket()));
    public static final DeferredItem<FryBucketItem> STURGEON_FRY_BUCKET = ModRegistries.ITEMS.register("sturgeon_fry_bucket",
            () -> new FryBucketItem(STURGEON, bucket().component(FishFarming.FRY_COUNT.get(), FishFarming.FRY_PER_BUCKET)));
    public static final DeferredItem<MobBucketItem> STURGEON_BUCKET = ModRegistries.ITEMS.register("sturgeon_bucket",
            () -> new MobBucketItem(STURGEON.get(), Fluids.WATER, SoundEvents.BUCKET_EMPTY_FISH, bucket()));

    public static final DeferredItem<Item> RAW_PIRANHA = food("raw_piranha", 1, 0.1F);
    public static final DeferredItem<Item> COOKED_PIRANHA = food("cooked_piranha", 4, 0.6F);
    /** Sharp enough to cut hair with, and that's what it's for: it does what Shears do. */
    public static final DeferredItem<ShearsItem> PIRANHA_JAW = ModRegistries.ITEMS.register("piranha_jaw", () -> new PiranhaJawItem(
            new Item.Properties().durability(140).component(DataComponents.TOOL, ShearsItem.createToolProperties())));
    public static final DeferredItem<Item> RAW_STURGEON = food("raw_sturgeon", 3, 0.2F);
    public static final DeferredItem<Item> COOKED_STURGEON = food("cooked_sturgeon", 7, 0.7F);
    public static final DeferredItem<Item> SMOKED_STURGEON = food("smoked_sturgeon", 8, 1.2F);
    public static final DeferredItem<Item> STURGEON_ROE = food("sturgeon_roe", 1, 0.3F);
    public static final DeferredItem<HintItem> CAVIAR = ModRegistries.ITEMS.register("caviar", () -> new HintItem(new Item.Properties()
            .food(new FoodProperties.Builder().nutrition(4).saturationModifier(1.0F).fast().build())));
    public static final DeferredItem<Item> BLINI_BATTER = ModRegistries.ITEMS.registerSimpleItem("blini_batter", new Item.Properties());
    public static final DeferredItem<Item> BLINI = food("blini", 2, 0.5F);
    public static final DeferredItem<Item> CAVIAR_BLINI = food("caviar_blini", 8, 1.2F);

    public static final DeferredBlock<EelTankBlock> EEL_TANK = ModRegistries.BLOCKS.register("eel_tank",
            () -> new EelTankBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(0.8F).sound(SoundType.GLASS).noOcclusion()
                    .isRedstoneConductor((state, level, pos) -> false).lightLevel(state -> state.getValue(EelTankBlock.CHARGED) ? 7 : 0)));
    public static final DeferredItem<BlockItem> EEL_TANK_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(EEL_TANK);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EelTankBlockEntity>> EEL_TANK_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("eel_tank", () -> BlockEntityType.Builder.of(EelTankBlockEntity::new, EEL_TANK.get()).build(null));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(MANATEE_SPAWN_EGG, RIVER_DOLPHIN_SPAWN_EGG, PIRANHA_SPAWN_EGG, ELECTRIC_EEL_SPAWN_EGG,
            STURGEON_SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(EEL_TANK_ITEM, EEL_BUCKET, PIRANHA_BUCKET, PIRANHA_JAW, RAW_PIRANHA, COOKED_PIRANHA,
            STURGEON_FRY_BUCKET, STURGEON_BUCKET, RAW_STURGEON, COOKED_STURGEON, SMOKED_STURGEON, STURGEON_ROE, CAVIAR, BLINI_BATTER, BLINI, CAVIAR_BLINI);

    // --- Tags, loot and damage

    /** What a manatee eats from the hand: lettuce above all. */
    public static final TagKey<Item> MANATEE_FOOD = ItemTags.create(ReikosFarming.id("manatee_food"));
    /** What a manatee crops: weed in the water and on it. */
    public static final TagKey<Block> MANATEES_GRAZE = BlockTags.create(ReikosFarming.id("manatees_graze"));
    /** What piranhas strip to the bone. */
    public static final TagKey<Item> PIRANHA_FOOD = ItemTags.create(ReikosFarming.id("piranha_food"));
    /** What piranhas can't get their teeth into, or know better than to. */
    public static final TagKey<EntityType<?>> PIRANHAS_LEAVE = entities("piranhas_leave");
    /** What an electric eel takes for trouble, besides people and monsters. */
    public static final TagKey<EntityType<?>> EELS_FEAR = entities("electric_eels_fear");
    /** Footwear that keeps an electric eel's shock out. */
    public static final TagKey<Item> INSULATES = ItemTags.create(ReikosFarming.id("insulated_footwear"));
    public static final TagKey<Biome> MANATEES_SPAWN_IN = biomes("spawns_manatees");
    public static final TagKey<Biome> RIVER_DOLPHINS_SPAWN_IN = biomes("spawns_river_dolphins");
    public static final TagKey<Biome> PIRANHAS_SPAWN_IN = biomes("spawns_piranhas");
    public static final TagKey<Biome> ELECTRIC_EELS_SPAWN_IN = biomes("spawns_electric_eels");
    public static final TagKey<Biome> STURGEON_SPAWN_IN = biomes("spawns_sturgeon");

    public static final ResourceKey<LootTable> GIFT_LOOT = ResourceKey.create(Registries.LOOT_TABLE, ReikosFarming.id("gameplay/river_dolphin_gift"));
    public static final ResourceKey<DamageType> SHOCK = ResourceKey.create(Registries.DAMAGE_TYPE, ReikosFarming.id("electric_shock"));

    private RiverLife() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static TagKey<Biome> biomes(String name) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id(name));
    }

    private static TagKey<EntityType<?>> entities(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id(name));
    }

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, Supplier<? extends EntityType<? extends Mob>> type, int back, int spots) {
        return ModRegistries.ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    private static Item.Properties bucket() {
        return new Item.Properties().stacksTo(1).component(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY);
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.registerSimpleItem(name,
                new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build()));
    }

    // --- Config

    public static boolean manateesGraze() {
        return Config.SPEC.isLoaded() ? Config.MANATEES_GRAZE.get() : Config.MANATEES_GRAZE.getDefault();
    }

    public static int manateeFeedsCropsRadius() {
        return Config.SPEC.isLoaded() ? Config.MANATEE_FEEDS_CROPS_RADIUS.get() : Config.MANATEE_FEEDS_CROPS_RADIUS.getDefault();
    }

    public static int manateeAlgaeTime() {
        return Config.SPEC.isLoaded() ? Config.MANATEE_ALGAE_TIME.get() : Config.MANATEE_ALGAE_TIME.getDefault();
    }

    public static double catchChance() {
        return Config.SPEC.isLoaded() ? Config.RIVER_DOLPHIN_CATCH_CHANCE.get() : Config.RIVER_DOLPHIN_CATCH_CHANCE.getDefault();
    }

    public static double giftChance() {
        return Config.SPEC.isLoaded() ? Config.RIVER_DOLPHIN_GIFT_CHANCE.get() : Config.RIVER_DOLPHIN_GIFT_CHANCE.getDefault();
    }

    public static boolean piranhasBite() {
        return Config.SPEC.isLoaded() ? Config.PIRANHAS_BITE.get() : Config.PIRANHAS_BITE.getDefault();
    }

    public static double boneChance() {
        return Config.SPEC.isLoaded() ? Config.PIRANHA_BONE_CHANCE.get() : Config.PIRANHA_BONE_CHANCE.getDefault();
    }

    public static boolean eelsShock() {
        return Config.SPEC.isLoaded() ? Config.ELECTRIC_EELS_SHOCK.get() : Config.ELECTRIC_EELS_SHOCK.getDefault();
    }

    public static int eelTankTime() {
        return Config.SPEC.isLoaded() ? Config.EEL_TANK_TIME.get() : Config.EEL_TANK_TIME.getDefault();
    }

    public static int sturgeonFryMeals() {
        return Config.SPEC.isLoaded() ? Config.STURGEON_FRY_MEALS.get() : Config.STURGEON_FRY_MEALS.getDefault();
    }

    public static int sturgeonRoeMeals() {
        return Config.SPEC.isLoaded() ? Config.STURGEON_ROE_MEALS.get() : Config.STURGEON_ROE_MEALS.getDefault();
    }

    // --- What they do for you

    /**
     * What a manatee leaves in the river does the crops along it good: up to {@value #DUNG_CROPS} of those within
     * {@code manateeFeedsCropsRadius} blocks grow a stage. Returns how many did.
     */
    public static int dung(ServerLevel level, ManateeEntity manatee) {
        int radius = manateeFeedsCropsRadius();
        if (radius <= 0) {
            return 0;
        }
        BlockPos middle = manatee.blockPosition();
        // However deep it is, it's the banks that count: up to three blocks over the water.
        int banks = Math.max(5, Mth.ceil(SeaAnimal.surfaceOver(level, middle) - middle.getY()) + 3);
        List<BlockPos> crops = new ArrayList<>();
        for (BlockPos at : BlockPos.betweenClosed(middle.offset(-radius, -2, -radius), middle.offset(radius, Math.min(banks, 16), radius))) {
            if (level.isLoaded(at) && level.getBlockState(at).is(BlockTags.CROPS)) {
                crops.add(at.immutable());
            }
        }
        RandomSource random = level.getRandom();
        int grown = 0;
        while (grown < DUNG_CROPS && !crops.isEmpty()) {
            BlockPos crop = crops.remove(random.nextInt(crops.size()));
            if (Hummingbirds.setFruit(level, crop, level.getBlockState(crop))) {
                grown++;
            }
        }
        return grown;
    }

    /** The shock an electric eel gives. */
    public static DamageSource shockDamage(ServerLevel level, @Nullable Entity eel) {
        return level.damageSources().source(SHOCK, eel);
    }

    /**
     * A river dolphin that owes the angler a favour drives another fish onto the hook, now and then: the same again
     * ({@code riverDolphinCatchChance}).
     */
    public static void onItemFished(ItemFishedEvent event) {
        FishingHook hook = event.getHookEntity();
        Player player = event.getEntity();
        if (player == null || event.getDrops().isEmpty() || !(hook.level() instanceof ServerLevel level)) {
            return;
        }
        List<RiverDolphinEntity> helpers = level.getEntitiesOfClass(RiverDolphinEntity.class, hook.getBoundingBox().inflate(HELP_RANGE), dolphin -> dolphin.helps(player));
        if (helpers.isEmpty()) {
            return;
        }
        helpers.getFirst().helped(hook.position());
        if (level.getRandom().nextDouble() >= catchChance()) {
            return;
        }
        for (ItemStack stack : event.getDrops()) {
            if (!stack.is(ItemTags.FISHES)) {
                continue;
            }
            ItemEntity item = new ItemEntity(level, hook.getX(), hook.getY(), hook.getZ(), stack.copy());
            double dx = player.getX() - hook.getX();
            double dy = player.getY() - hook.getY();
            double dz = player.getZ() - hook.getZ();
            item.setDeltaMovement(dx * 0.1, dy * 0.1 + Math.sqrt(Math.sqrt(dx * dx + dy * dy + dz * dz)) * 0.08, dz * 0.1);
            level.addFreshEntity(item);
            break;
        }
    }

    // --- In the wild

    /** Whether there's room for one in the water at {@code pos}: a river, a lake or the shallows, not some flooded cave. */
    public static boolean checkRiverSpawnRules(EntityType<? extends SeaAnimal> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (spawnType == MobSpawnType.NATURAL && type.getCategory() == MobCategory.WATER_CREATURE && random.nextInt(RARITY) != 0) {
            return false;
        }
        return pos.getY() <= level.getSeaLevel() && pos.getY() >= level.getSeaLevel() - 10 && SeaAnimal.hasRoom(level, pos, 2, type.getWidth() > 0.8F ? 1 : 0);
    }

    /** As fish do, but only near the top of the water. */
    private static boolean checkFishSpawnRules(EntityType<? extends Mob> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return pos.getY() <= level.getSeaLevel() && pos.getY() >= level.getSeaLevel() - 13 && SeaAnimal.hasRoom(level, pos, 2, 0);
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(MANATEE.get(), ManateeEntity.createAttributes().build());
            event.put(RIVER_DOLPHIN.get(), RiverDolphinEntity.createAttributes().build());
            event.put(PIRANHA.get(), PiranhaEntity.createAttributes().build());
            event.put(ELECTRIC_EEL.get(), ElectricEelEntity.createAttributes().build());
            event.put(STURGEON.get(), SturgeonEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            event.register(MANATEE.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, RiverLife::checkRiverSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(RIVER_DOLPHIN.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, RiverLife::checkRiverSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(ELECTRIC_EEL.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, RiverLife::checkRiverSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(PIRANHA.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, RiverLife::checkFishSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(STURGEON.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, RiverLife::checkFishSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
        });
        modEventBus.addListener((RegisterCapabilitiesEvent event) ->
                event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, EEL_TANK_BLOCK_ENTITY.get(), (tank, side) -> tank.handler()));
        // After a stocked pond's own catch (which cancels it), and whatever else has a say in what's on the hook.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, RiverLife::onItemFished);
        NeoForge.EVENT_BUS.addListener((VillagerTradesEvent event) -> {
            if (event.getType() == VillagerProfession.FISHERMAN) {
                event.getTrades().get(3).add(new BasicItemListing(new ItemStack(Items.EMERALD, STURGEON_FRY_PRICE), new ItemStack(Items.BUCKET),
                        new ItemStack(STURGEON_FRY_BUCKET.get()), 6, 15, 0.05F));
                event.getTrades().get(4).add(new BasicItemListing(new ItemStack(CAVIAR.get()), new ItemStack(Items.EMERALD, CAVIAR_PRICE), 12, 20, 0.05F));
            }
        });
        NeoForge.EVENT_BUS.addListener((WandererTradesEvent event) ->
                event.getRareTrades().add(new BasicItemListing(STURGEON_FRY_WANDERER_PRICE, new ItemStack(STURGEON_FRY_BUCKET.get()), 2, 3)));
    }
}
