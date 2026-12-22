package io.github.reiko45.reikosfarming.deepsea;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.sealife.HintItem;
import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import io.github.reiko45.reikosfarming.sealife.SeaLife;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumMap;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * What lives down in the deep: anglerfish ({@link AnglerfishEntity}), giant squid ({@link GiantSquidEntity}), moray eels
 * ({@link MorayEntity}) and lobsters ({@link LobsterEntity}).
 *
 * <ul>
 *   <li>An anglerfish's light, cut off her rod, makes an {@link AnglerCapItem Angler Cap} to see under water by.</li>
 *   <li>A giant squid is a fight to the finish, for calamari and its beak: sperm whales turn beaks into ambergris.</li>
 *   <li>A moray moves into a {@link MorayDenBlock Moray Den} ({@code morayArrivalChance}), and lobsters like to live next to one.</li>
 *   <li>Lobsters are caught in {@link LobsterPotBlock Lobster Pots}, on a rope from a buoy. Rare ones are worth more alive than in a roll.</li>
 * </ul>
 */
public final class DeepSea {
    /** How often a moray may come to an empty den, in ticks, and how far round each player dens are looked over. */
    public static final int CHECK_INTERVAL = 1200;
    public static final int CHECK_REACH = 48;
    /** How far a den helps Lobster Pots, in blocks. */
    public static final int DEN_REACH = 8;
    /** How far down the deep starts, in blocks under the surface. */
    public static final int DEEP = 18;
    /** Giant squid are a rare sight: this many times out of so many, there's just the glow squid there always were. */
    private static final int RARITY = 4;
    /** Lobsters a fisherman wants for an emerald, and emeralds for a blue one. */
    public static final int LOBSTERS_FOR_EMERALD = 2;
    public static final int BLUE_LOBSTER_PRICE = 9;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, ReikosFarming.MOD_ID);
    /** Big glassy teeth, shut in one go. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ANGLERFISH_SNAP = sound("entity.anglerfish.snap");
    /** A wet squeeze, and suckers. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SQUID_GRAB = sound("entity.giant_squid.grab");
    public static final DeferredHolder<SoundEvent, SoundEvent> MORAY_SNAP = sound("entity.moray.snap");
    /** Two dry clicks of a claw. */
    public static final DeferredHolder<SoundEvent, SoundEvent> LOBSTER_CLICK = sound("entity.lobster.click");
    /** Rope creaking over the side, and water running off. */
    public static final DeferredHolder<SoundEvent, SoundEvent> POT_HAUL = sound("block.lobster_pot.haul");
    /** The little bell on a buoy. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BUOY_BELL = sound("block.lobster_buoy.bell");

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<AnglerfishEntity>> ANGLERFISH = ModRegistries.ENTITY_TYPES.register("anglerfish",
            () -> EntityType.Builder.of(AnglerfishEntity::new, MobCategory.UNDERGROUND_WATER_CREATURE).sized(0.8F, 0.7F).eyeHeight(0.45F).clientTrackingRange(8).build("anglerfish"));
    public static final DeferredHolder<EntityType<?>, EntityType<GiantSquidEntity>> GIANT_SQUID = ModRegistries.ENTITY_TYPES.register("giant_squid",
            () -> EntityType.Builder.of(GiantSquidEntity::new, MobCategory.UNDERGROUND_WATER_CREATURE).sized(1.8F, 1.4F).eyeHeight(0.7F).clientTrackingRange(10).build("giant_squid"));
    public static final DeferredHolder<EntityType<?>, EntityType<MorayEntity>> MORAY = ModRegistries.ENTITY_TYPES.register("moray",
            () -> EntityType.Builder.of(MorayEntity::new, MobCategory.WATER_AMBIENT).sized(0.6F, 0.45F).eyeHeight(0.3F).clientTrackingRange(8).build("moray"));
    public static final DeferredHolder<EntityType<?>, EntityType<LobsterEntity>> LOBSTER = ModRegistries.ENTITY_TYPES.register("lobster",
            () -> EntityType.Builder.of(LobsterEntity::new, MobCategory.WATER_AMBIENT).sized(0.5F, 0.3F).eyeHeight(0.2F).clientTrackingRange(6).build("lobster"));

    public static final DeferredItem<DeferredSpawnEggItem> ANGLERFISH_SPAWN_EGG = egg("anglerfish", ANGLERFISH, 0x33251F, 0x9FF2E4);
    public static final DeferredItem<DeferredSpawnEggItem> GIANT_SQUID_SPAWN_EGG = egg("giant_squid", GIANT_SQUID, 0xA83C2C, 0xF0D8C0);
    public static final DeferredItem<DeferredSpawnEggItem> MORAY_SPAWN_EGG = egg("moray", MORAY, 0x6E8B2A, 0xE9DDA8);
    public static final DeferredItem<DeferredSpawnEggItem> LOBSTER_SPAWN_EGG = egg("lobster", LOBSTER, 0x5B3420, 0x2F6FC4);

    // --- Things

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<LobsterEntity.Variant>> LOBSTER_VARIANT =
            ModRegistries.DATA_COMPONENTS.registerComponentType("lobster_variant",
                    builder -> builder.persistent(LobsterEntity.Variant.CODEC).networkSynchronized(NeoForgeStreamCodecs.enumCodec(LobsterEntity.Variant.class)));
    /** On a lobster that's carrying eggs: what colour their father is. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<LobsterEntity.Variant>> BERRIED =
            ModRegistries.DATA_COMPONENTS.registerComponentType("berried_lobster",
                    builder -> builder.persistent(LobsterEntity.Variant.CODEC).networkSynchronized(NeoForgeStreamCodecs.enumCodec(LobsterEntity.Variant.class)));

    public static final DeferredItem<MobBucketItem> ANGLERFISH_BUCKET = ModRegistries.ITEMS.register("anglerfish_bucket",
            () -> new MobBucketItem(ANGLERFISH.get(), Fluids.WATER, SoundEvents.BUCKET_EMPTY_FISH,
                    new Item.Properties().stacksTo(1).component(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY)));
    public static final DeferredItem<HintItem> GLOWING_LURE = ModRegistries.ITEMS.register("glowing_lure", () -> new HintItem(new Item.Properties()));
    /** Leather, and a light: mended with another lure. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> ANGLER_CAP_MATERIAL = ARMOR_MATERIALS.register("angler_cap", () -> new ArmorMaterial(
            Util.make(new EnumMap<>(ArmorItem.Type.class), defense -> {
                for (ArmorItem.Type type : ArmorItem.Type.values()) {
                    defense.put(type, 2);
                }
            }),
            12,
            SoundEvents.ARMOR_EQUIP_LEATHER,
            () -> Ingredient.of(GLOWING_LURE.get()),
            List.of(new ArmorMaterial.Layer(ReikosFarming.id("angler_cap"))),
            0.0F,
            0.0F));
    public static final DeferredItem<AnglerCapItem> ANGLER_CAP = ModRegistries.ITEMS.register("angler_cap",
            () -> new AnglerCapItem(ANGLER_CAP_MATERIAL, new Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(12))));
    public static final DeferredItem<HintItem> SQUID_BEAK = ModRegistries.ITEMS.register("squid_beak", () -> new HintItem(new Item.Properties()));
    public static final DeferredItem<Item> RAW_CALAMARI = food("raw_calamari", 1, 0.2F);
    public static final DeferredItem<Item> GRILLED_CALAMARI = food("grilled_calamari", 5, 0.6F);
    public static final DeferredItem<Item> FRIED_CALAMARI = food("fried_calamari", 6, 0.8F);

    public static final DeferredItem<LobsterItem> LOBSTER_ITEM = ModRegistries.ITEMS.register("lobster",
            () -> new LobsterItem(new Item.Properties().stacksTo(16).component(LOBSTER_VARIANT, LobsterEntity.Variant.BROWN)));
    public static final DeferredItem<Item> COOKED_LOBSTER = food("cooked_lobster", 7, 0.8F);
    public static final DeferredItem<Item> LOBSTER_ROLL = food("lobster_roll", 9, 0.9F);
    public static final DeferredItem<Item> LOBSTER_BISQUE = ModRegistries.ITEMS.registerSimpleItem("lobster_bisque", new Item.Properties().stacksTo(16)
            .craftRemainder(Items.BOWL).food(new FoodProperties.Builder().nutrition(10).saturationModifier(0.9F).usingConvertsTo(Items.BOWL).build()));

    public static final DeferredBlock<LobsterPotBlock> LOBSTER_POT = ModRegistries.BLOCKS.register("lobster_pot",
            () -> new LobsterPotBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.0F).sound(SoundType.WOOD).noOcclusion()));
    public static final DeferredItem<LobsterPotItem> LOBSTER_POT_ITEM = ModRegistries.ITEMS.register("lobster_pot",
            () -> new LobsterPotItem(LOBSTER_POT.get(), new Item.Properties()));
    public static final DeferredBlock<LobsterBuoyBlock> LOBSTER_BUOY = ModRegistries.BLOCKS.register("lobster_buoy",
            () -> new LobsterBuoyBlock(BlockBehaviour.Properties.of().mapColor(state -> state.getValue(LobsterBuoyBlock.COLOUR).getMapColor()).strength(0.2F)
                    .sound(SoundType.WOOD).noOcclusion().noCollission().noLootTable().pushReaction(PushReaction.BLOCK)));
    public static final DeferredBlock<MorayDenBlock> MORAY_DEN = ModRegistries.BLOCKS.register("moray_den",
            () -> new MorayDenBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.2F).sound(SoundType.STONE).noOcclusion()));
    public static final DeferredItem<BlockItem> MORAY_DEN_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(MORAY_DEN);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LobsterPotBlockEntity>> LOBSTER_POT_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("lobster_pot", () -> BlockEntityType.Builder.of(LobsterPotBlockEntity::new, LOBSTER_POT.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LobsterBuoyBlockEntity>> LOBSTER_BUOY_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("lobster_buoy", () -> BlockEntityType.Builder.of(LobsterBuoyBlockEntity::new, LOBSTER_BUOY.get()).build(null));

    public static final DeferredHolder<PoiType, PoiType> MORAY_DEN_POI = poi("moray_den", MORAY_DEN);
    public static final DeferredHolder<PoiType, PoiType> LOBSTER_POT_POI = poi("lobster_pot", LOBSTER_POT);

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(ANGLERFISH_SPAWN_EGG, GIANT_SQUID_SPAWN_EGG, MORAY_SPAWN_EGG, LOBSTER_SPAWN_EGG);
    /** What's in the creative tab, but for the lobsters: there's one of each colour of those. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(LOBSTER_POT_ITEM, MORAY_DEN_ITEM, COOKED_LOBSTER, LOBSTER_ROLL, LOBSTER_BISQUE, ANGLERFISH_BUCKET,
            GLOWING_LURE, ANGLER_CAP, SQUID_BEAK, RAW_CALAMARI, GRILLED_CALAMARI, FRIED_CALAMARI);

    // --- Tags and loot

    /** What lobsters eat, from the hand or in a pot: fish, and things in shells. */
    public static final TagKey<Item> LOBSTER_FOOD = ItemTags.create(ReikosFarming.id("lobster_food"));
    public static final TagKey<Biome> ANGLERFISH_SPAWN_IN = biomes("spawns_anglerfish");
    public static final TagKey<Biome> GIANT_SQUID_SPAWN_IN = biomes("spawns_giant_squid");
    /** Where Lobster Pots catch anything, and lobsters live. */
    public static final TagKey<Biome> LOBSTER_WATERS = biomes("spawns_lobsters");
    /** Seas warm enough for spiny lobsters. */
    public static final TagKey<Biome> SPINY_WATERS = biomes("spiny_lobster_waters");
    public static final SeaLife.Species MORAYS = new SeaLife.Species(MORAY, biomes("spawns_morays"), 3, 1, null);

    public static final ResourceKey<LootTable> BY_CATCH_LOOT = ResourceKey.create(Registries.LOOT_TABLE, ReikosFarming.id("gameplay/lobster_pot"));

    static {
        ModRegistries.LOOT_MODIFIERS.register("squid_meat", () -> SquidMeatModifier.CODEC);
    }

    private DeepSea() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static TagKey<Biome> biomes(String name) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id(name));
    }

    private static DeferredHolder<PoiType, PoiType> poi(String name, Supplier<? extends Block> block) {
        return ModRegistries.POI_TYPES.register(name, () -> new PoiType(ImmutableSet.copyOf(block.get().getStateDefinition().getPossibleStates()), 0, 1));
    }

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, Supplier<? extends EntityType<? extends Mob>> type, int back, int spots) {
        return ModRegistries.ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.registerSimpleItem(name,
                new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build()));
    }

    // --- Config

    public static double mateChance() {
        return Config.SPEC.isLoaded() ? Config.ANGLERFISH_MATE_CHANCE.get() : Config.ANGLERFISH_MATE_CHANCE.getDefault();
    }

    public static int lureTime() {
        return Config.SPEC.isLoaded() ? Config.GLOWING_LURE_TIME.get() : Config.GLOWING_LURE_TIME.getDefault();
    }

    public static boolean squidsGrab() {
        return Config.SPEC.isLoaded() ? Config.GIANT_SQUIDS_GRAB.get() : Config.GIANT_SQUIDS_GRAB.getDefault();
    }

    public static double beakChance() {
        return Config.SPEC.isLoaded() ? Config.SQUID_BEAK_CHANCE.get() : Config.SQUID_BEAK_CHANCE.getDefault();
    }

    public static double morayArrivalChance() {
        return Config.SPEC.isLoaded() ? Config.MORAY_ARRIVAL_CHANCE.get() : Config.MORAY_ARRIVAL_CHANCE.getDefault();
    }

    public static double morayPotBonus() {
        return Config.SPEC.isLoaded() ? Config.MORAY_POT_BONUS.get() : Config.MORAY_POT_BONUS.getDefault();
    }

    public static double rareChance() {
        return Config.SPEC.isLoaded() ? Config.RARE_LOBSTER_CHANCE.get() : Config.RARE_LOBSTER_CHANCE.getDefault();
    }

    public static int potTime() {
        return Config.SPEC.isLoaded() ? Config.LOBSTER_POT_TIME.get() : Config.LOBSTER_POT_TIME.getDefault();
    }

    public static int potCapacity() {
        return Config.SPEC.isLoaded() ? Config.LOBSTER_POT_CAPACITY.get() : Config.LOBSTER_POT_CAPACITY.getDefault();
    }

    public static int potRope() {
        return Config.SPEC.isLoaded() ? Config.LOBSTER_POT_ROPE.get() : Config.LOBSTER_POT_ROPE.getDefault();
    }

    // --- In the wild

    /** Whether there's nothing but water from {@code pos} up to sea level: it's out in the sea, not in some flooded cave. */
    public static boolean isOpenSea(LevelAccessor level, BlockPos pos) {
        BlockPos.MutableBlockPos at = pos.mutable();
        for (int y = pos.getY(); y < level.getSeaLevel(); y++) {
            if (!Shores.isWater(level, at.setY(y))) {
                return false;
            }
        }
        return true;
    }

    /** Deep down in the open sea, with room to swim. */
    public static boolean checkDeepSpawnRules(EntityType<? extends SeaAnimal> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (spawnType == MobSpawnType.NATURAL && type == GIANT_SQUID.get() && random.nextInt(RARITY) != 0) {
            return false;
        }
        return pos.getY() <= level.getSeaLevel() - DEEP && SeaAnimal.hasRoom(level, pos, 3, 1) && isOpenSea(level, pos);
    }

    /** A wild moray comes to the den at {@code den}, if no one lives there. Returns it, or null. */
    @Nullable
    public static MorayEntity morayArrives(ServerLevel level, BlockPos den, RandomSource random) {
        if (!MorayDenBlock.residents(level, den).isEmpty()) {
            return null;
        }
        for (int tries = 0; tries < 20; tries++) {
            BlockPos spot = den.offset(random.nextInt(11) - 5, random.nextInt(3), random.nextInt(11) - 5);
            MorayEntity moray = MORAY.get().create(level);
            if (moray == null) {
                return null;
            }
            moray.moveTo(spot.getX() + 0.5, spot.getY() + 0.1, spot.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
            if (!Shores.isWater(level, spot) || !level.noCollision(moray)) {
                moray.discard();
                continue;
            }
            moray.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
            moray.setBaby(false);
            moray.setHome(den);
            level.addFreshEntity(moray);
            return moray;
        }
        return null;
    }

    /** How long a Lobster Pot at {@code pos} waits, against how long it would without a moray living close by to keep the octopuses off. */
    public static double denPace(@Nullable Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel server) || morayPotBonus() <= 0.0) {
            return 1.0;
        }
        for (BlockPos den : Shores.blocksNear(server, MORAY_DEN_POI.getKey(), pos, DEN_REACH)) {
            if (!MorayDenBlock.residents(server, den).isEmpty()) {
                return 1.0 - morayPotBonus();
            }
        }
        return 1.0;
    }

    /** Once a minute: a moray may move into each empty den near a player. */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % CHECK_INTERVAL != 0) {
            return;
        }
        RandomSource random = level.getRandom();
        Shores.eachNearPlayers(level, MORAY_DEN_POI.getKey(), CHECK_REACH, den -> {
            if (random.nextDouble() < morayArrivalChance() && MorayDenBlock.isGoodSpot(level, den)) {
                morayArrives(level, den, random);
            }
        });
    }

    /** Fishermen buy lobsters, and pay a good deal more for a blue one. */
    private static void addTrades(VillagerTradesEvent event) {
        if (event.getType() == VillagerProfession.FISHERMAN) {
            event.getTrades().get(3).add((trader, random) -> new MerchantOffer(new ItemCost(LOBSTER_ITEM.get(), LOBSTERS_FOR_EMERALD), new ItemStack(Items.EMERALD), 12, 10, 0.05F));
            event.getTrades().get(5).add((trader, random) -> new MerchantOffer(
                    new ItemCost(LOBSTER_ITEM.get()).withComponents(what -> what.expect(LOBSTER_VARIANT.get(), LobsterEntity.Variant.BLUE)), Optional.empty(),
                    new ItemStack(Items.EMERALD, BLUE_LOBSTER_PRICE), 3, 30, 0.05F));
        }
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        ARMOR_MATERIALS.register(modEventBus);
        SeaLife.addSpecies(MORAYS);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(ANGLERFISH.get(), AnglerfishEntity.createAttributes().build());
            event.put(GIANT_SQUID.get(), GiantSquidEntity.createAttributes().build());
            event.put(MORAY.get(), MorayEntity.createAttributes().build());
            event.put(LOBSTER.get(), LobsterEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            event.register(ANGLERFISH.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, DeepSea::checkDeepSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(GIANT_SQUID.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, DeepSea::checkDeepSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(MORAY.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, SeaAnimal::checkSeaSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(LOBSTER.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.OCEAN_FLOOR, LobsterEntity::checkLobsterSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
        });
        modEventBus.addListener((RegisterCapabilitiesEvent event) ->
                event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, LOBSTER_POT_BLOCK_ENTITY.get(), (pot, side) -> pot.handler()));
        NeoForge.EVENT_BUS.addListener(DeepSea::onLevelTick);
        NeoForge.EVENT_BUS.addListener(DeepSea::addTrades);
    }
}
