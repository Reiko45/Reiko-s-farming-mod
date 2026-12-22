package io.github.reiko45.reikosfarming.highland;

import com.google.common.collect.ImmutableSet;
import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.crag.CragAnimals;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.EnumMap;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The animals of the high Andes: condors ({@link CondorEntity}), vicuñas ({@link VicunaEntity}), chinchillas ({@link ChinchillaEntity}) and
 * spectacled bears ({@link SpectacledBearEntity}).
 *
 * <ul>
 *   <li>Condors circle over farm animals that are failing ({@code condorWatchRadius}), clear up meat, and leave a plume now and then
 *       ({@code condorPlumeChance}): the wings of a {@link CondorGliderItem Condor Glider} are made of them.</li>
 *   <li>Vicuñas have the finest fleece there is ({@code vicunaWoolTime}), and it's to be had by rounding them up with a
 *       {@link ChaccuRopeBlock Chaccu Rope}.</li>
 *   <li>Chinchillas slip out of anybody's hands ({@code chinchillasSlipFur}), and roll in a {@link DustBathBlock Dust Bath} at night. So do
 *       hens and the like, by day, and they're the happier for it. Their fur makes {@link FurEarmuffsItem Fur Earmuffs}.</li>
 *   <li>Spectacled bears shake the fruit out of trees ({@code spectacledBearShakeTime}) and sow new ones
 *       ({@code spectacledBearSeedChance}).</li>
 * </ul>
 */
public final class Highlands {
    /** How much happier a bath in the dust makes a farm bird. */
    public static final float DUST_CHEER = 8.0F;
    /** How long it is before one wants another, in ticks. */
    public static final long BATH_AGAIN = 18000L;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A condor's hiss: it has no voice to speak of. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CONDOR_HISS = sound("entity.condor.hiss");
    public static final DeferredHolder<SoundEvent, SoundEvent> CONDOR_GRUNT = sound("entity.condor.grunt");
    public static final DeferredHolder<SoundEvent, SoundEvent> VICUNA_HUM = sound("entity.vicuna.hum");
    /** The high whistle that sets the whole herd off. */
    public static final DeferredHolder<SoundEvent, SoundEvent> VICUNA_WHISTLE = sound("entity.vicuna.whistle");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHINCHILLA_CHIRP = sound("entity.chinchilla.chirp");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHINCHILLA_BARK = sound("entity.chinchilla.bark");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPECTACLED_BEAR_TRILL = sound("entity.spectacled_bear.trill");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPECTACLED_BEAR_HUFF = sound("entity.spectacled_bear.huff");
    public static final DeferredHolder<SoundEvent, SoundEvent> DUST_BATH_SOUND = sound("block.dust_bath.roll");
    public static final DeferredHolder<SoundEvent, SoundEvent> GLIDER_OPEN = sound("item.condor_glider.open");

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<CondorEntity>> CONDOR = ModRegistries.ENTITY_TYPES.register("condor",
            () -> EntityType.Builder.of(CondorEntity::new, MobCategory.CREATURE).sized(0.8F, 1.2F).eyeHeight(1.05F).clientTrackingRange(12).build("condor"));
    public static final DeferredHolder<EntityType<?>, EntityType<VicunaEntity>> VICUNA = ModRegistries.ENTITY_TYPES.register("vicuna",
            () -> EntityType.Builder.of(VicunaEntity::new, MobCategory.CREATURE).sized(0.8F, 1.55F).eyeHeight(1.4F).clientTrackingRange(10).build("vicuna"));
    public static final DeferredHolder<EntityType<?>, EntityType<ChinchillaEntity>> CHINCHILLA = ModRegistries.ENTITY_TYPES.register("chinchilla",
            () -> EntityType.Builder.of(ChinchillaEntity::new, MobCategory.CREATURE).sized(0.45F, 0.45F).eyeHeight(0.32F).clientTrackingRange(8).build("chinchilla"));
    public static final DeferredHolder<EntityType<?>, EntityType<SpectacledBearEntity>> SPECTACLED_BEAR = ModRegistries.ENTITY_TYPES.register("spectacled_bear",
            () -> EntityType.Builder.of(SpectacledBearEntity::new, MobCategory.CREATURE).sized(1.1F, 1.15F).eyeHeight(0.95F).clientTrackingRange(10).build("spectacled_bear"));

    public static final DeferredItem<DeferredSpawnEggItem> CONDOR_SPAWN_EGG = egg("condor", CONDOR, 0x1E1C20, 0xF4F1EA);
    public static final DeferredItem<DeferredSpawnEggItem> VICUNA_SPAWN_EGG = egg("vicuna", VICUNA, 0xC58A4E, 0xF7EFE0);
    public static final DeferredItem<DeferredSpawnEggItem> CHINCHILLA_SPAWN_EGG = egg("chinchilla", CHINCHILLA, 0x8F939C, 0xE7B7AE);
    public static final DeferredItem<DeferredSpawnEggItem> SPECTACLED_BEAR_SPAWN_EGG = egg("spectacled_bear", SPECTACLED_BEAR, 0x262120, 0xE2C48D);

    // --- What they give, and what's put out for them

    /** A great black and white flight feather. */
    public static final DeferredItem<Item> CONDOR_PLUME = ModRegistries.ITEMS.registerSimpleItem("condor_plume");
    public static final DeferredItem<CondorGliderItem> CONDOR_GLIDER = ModRegistries.ITEMS.register("condor_glider",
            () -> new CondorGliderItem(new Item.Properties().durability(600)));
    /** The finest fiber there is: it spins into yarn by the wisp. */
    public static final DeferredItem<Item> VICUNA_FIBER = ModRegistries.ITEMS.registerSimpleItem("vicuna_fiber");
    public static final DeferredItem<Item> CHINCHILLA_FUR = ModRegistries.ITEMS.registerSimpleItem("chinchilla_fur");

    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, ReikosFarming.MOD_ID);
    /** Soft fur: it keeps out the cold, and not much else. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> FUR_MATERIAL = ARMOR_MATERIALS.register("chinchilla_fur", () -> new ArmorMaterial(
            Util.make(new EnumMap<>(ArmorItem.Type.class), defense -> {
                for (ArmorItem.Type type : ArmorItem.Type.values()) {
                    defense.put(type, 1);
                }
            }),
            15,
            SoundEvents.ARMOR_EQUIP_LEATHER,
            () -> Ingredient.of(Highlands.CHINCHILLA_FUR.get()),
            List.of(new ArmorMaterial.Layer(ReikosFarming.id("fur_earmuffs"))),
            0.0F,
            0.0F));
    public static final DeferredItem<FurEarmuffsItem> FUR_EARMUFFS = ModRegistries.ITEMS.register("fur_earmuffs",
            () -> new FurEarmuffsItem(FUR_MATERIAL, new Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(6))));

    public static final DeferredBlock<ChaccuRopeBlock> CHACCU_ROPE = ModRegistries.BLOCKS.register("chaccu_rope",
            () -> new ChaccuRopeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.NONE).noOcclusion().instabreak().sound(SoundType.WOOL)
                    .pushReaction(PushReaction.DESTROY).ignitedByLava()));
    public static final DeferredItem<BlockItem> CHACCU_ROPE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(CHACCU_ROPE);
    public static final DeferredBlock<DustBathBlock> DUST_BATH = ModRegistries.BLOCKS.register("dust_bath",
            () -> new DustBathBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).strength(1.0F).sound(SoundType.DECORATED_POT).noOcclusion()));
    public static final DeferredItem<BlockItem> DUST_BATH_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(DUST_BATH);
    public static final DeferredHolder<PoiType, PoiType> DUST_BATH_POI = ModRegistries.POI_TYPES.register("dust_bath",
            () -> new PoiType(ImmutableSet.copyOf(DUST_BATH.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(CONDOR_SPAWN_EGG, VICUNA_SPAWN_EGG, CHINCHILLA_SPAWN_EGG,
            SPECTACLED_BEAR_SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(CHACCU_ROPE_ITEM, DUST_BATH_ITEM, VICUNA_FIBER, CHINCHILLA_FUR,
            FUR_EARMUFFS, CONDOR_PLUME, CONDOR_GLIDER);

    /** When an animal last had a bath in the dust, as a game time; 0 if it never has. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> LAST_BATH = ModRegistries.ATTACHMENT_TYPES.register("last_dust_bath",
            () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG, time -> time != 0L).build());
    /** Whether a player's hanging from a Condor Glider: for whoever's looking. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> GLIDING = ModRegistries.ATTACHMENT_TYPES.register("condor_gliding",
            () -> AttachmentType.builder(() -> false).sync(ByteBufCodecs.BOOL).build());

    // --- Tags and loot

    /** What a condor eats: raw meat, however far gone. */
    public static final TagKey<Item> CONDOR_FOOD = ItemTags.create(ReikosFarming.id("condor_food"));
    public static final TagKey<Item> VICUNA_FOOD = ItemTags.create(ReikosFarming.id("vicuna_food"));
    public static final TagKey<Item> CHINCHILLA_FOOD = ItemTags.create(ReikosFarming.id("chinchilla_food"));
    /** What a spectacled bear eats: fruit. */
    public static final TagKey<Item> SPECTACLED_BEAR_FOOD = ItemTags.create(ReikosFarming.id("spectacled_bear_food"));
    /** What fills a Dust Bath: wood ash, or sand. */
    public static final TagKey<Item> DUST = ItemTags.create(ReikosFarming.id("dust_bath_dust"));
    /** The farm birds that come to a Dust Bath by day. */
    public static final TagKey<EntityType<?>> DUST_BATHERS = entities("dust_bathers");
    /** What sends a spectacled bear up a tree. */
    public static final TagKey<EntityType<?>> SPECTACLED_BEAR_THREATS = entities("spectacled_bear_threats");
    public static final TagKey<Biome> CONDORS_SPAWN_IN = biomes("spawns_condors");
    public static final TagKey<Biome> VICUNAS_SPAWN_IN = biomes("spawns_vicunas");
    public static final TagKey<Biome> CHINCHILLAS_SPAWN_IN = biomes("spawns_chinchillas");
    public static final TagKey<Biome> SPECTACLED_BEARS_SPAWN_IN = biomes("spawns_spectacled_bears");

    /** The fruit a spectacled bear shakes out of a tree, besides what its leaves drop. */
    public static final ResourceKey<LootTable> BEAR_SHAKE_LOOT = ResourceKey.create(Registries.LOOT_TABLE, ReikosFarming.id("gameplay/spectacled_bear_shake"));

    private Highlands() {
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

    // --- Config

    public static int condorWatchRadius() {
        return Config.SPEC.isLoaded() ? Config.CONDOR_WATCH_RADIUS.get() : Config.CONDOR_WATCH_RADIUS.getDefault();
    }

    public static double condorPlumeChance() {
        return Config.SPEC.isLoaded() ? Config.CONDOR_PLUME_CHANCE.get() : Config.CONDOR_PLUME_CHANCE.getDefault();
    }

    public static int vicunaWoolTime() {
        return Config.SPEC.isLoaded() ? Config.VICUNA_WOOL_TIME.get() : Config.VICUNA_WOOL_TIME.getDefault();
    }

    public static double vicunaCalmChance() {
        return Config.SPEC.isLoaded() ? Config.VICUNA_CALM_CHANCE.get() : Config.VICUNA_CALM_CHANCE.getDefault();
    }

    public static boolean chinchillasSlipFur() {
        return Config.SPEC.isLoaded() ? Config.CHINCHILLAS_SLIP_FUR.get() : Config.CHINCHILLAS_SLIP_FUR.getDefault();
    }

    public static int chinchillaFurTime() {
        return Config.SPEC.isLoaded() ? Config.CHINCHILLA_FUR_TIME.get() : Config.CHINCHILLA_FUR_TIME.getDefault();
    }

    public static int bearShakeTime() {
        return Config.SPEC.isLoaded() ? Config.SPECTACLED_BEAR_SHAKE_TIME.get() : Config.SPECTACLED_BEAR_SHAKE_TIME.getDefault();
    }

    public static double bearSeedChance() {
        return Config.SPEC.isLoaded() ? Config.SPECTACLED_BEAR_SEED_CHANCE.get() : Config.SPECTACLED_BEAR_SEED_CHANCE.getDefault();
    }

    // --- Dust baths

    /** The nearest Dust Bath with dust in it within {@code reach} blocks of {@code pos}, or null. */
    @Nullable
    public static BlockPos nearestBath(ServerLevel level, BlockPos pos, int reach) {
        return level.getPoiManager().findClosest(type -> type.is(DUST_BATH_POI.getKey()), bath -> DustBathBlock.hasDust(level.getBlockState(bath)),
                pos, reach, PoiManager.Occupancy.ANY).orElse(null);
    }

    /** Whether {@code entity} had a bath in the dust in the last {@code ticks}. */
    public static boolean bathedWithin(Entity entity, long ticks) {
        long last = entity.hasData(LAST_BATH) ? entity.getData(LAST_BATH) : 0L;
        return last != 0L && entity.level().getGameTime() - last < ticks;
    }

    public static boolean bathedToday(Entity entity) {
        return bathedWithin(entity, BATH_AGAIN);
    }

    /** {@code animal} has had its bath: it's clean, and the better for it. */
    public static void bathed(Animal animal) {
        animal.setData(LAST_BATH, Math.max(1L, animal.level().getGameTime()));
        if (AnimalCare.enabled() && AnimalCare.isCaredFor(animal)) {
            AnimalCare.setMood(animal, AnimalCare.state(animal).mood() + DUST_CHEER);
        }
    }

    /** One roll of {@code table}, where {@code finder} is. */
    static List<ItemStack> forage(ServerLevel level, Entity finder, ResourceKey<LootTable> table) {
        return level.getServer().reloadableRegistries().getLootTable(table).getRandomItems(new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, finder.position())
                .withParameter(LootContextParams.THIS_ENTITY, finder)
                .create(LootContextParamSets.GIFT));
    }

    /** Birds that like a Dust Bath go looking for one now and then. */
    private static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof Animal animal && animal.getType().is(DUST_BATHERS)) {
            animal.goalSelector.addGoal(DustBathGoal.PRIORITY, new DustBathGoal(animal));
        }
    }

    /** On grass, stone, gravel or snow, in the light; or, for a chinchilla, at any hour. */
    private static boolean canSpawn(EntityType<? extends Animal> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return level.getBlockState(pos.below()).is(CragAnimals.SPAWNABLE_ON) && (type == CHINCHILLA.get() ? level.canSeeSky(pos)
                : MobSpawnType.ignoresLightRequirements(spawnType) || level.getRawBrightness(pos, 0) > 8);
    }

    /** A spectacled bear lives where there are trees, on soft ground. */
    private static boolean canBearSpawn(EntityType<SpectacledBearEntity> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return (level.getBlockState(pos.below()).is(BlockTags.DIRT) || level.getBlockState(pos.below()).is(CragAnimals.SPAWNABLE_ON))
                && (MobSpawnType.ignoresLightRequirements(spawnType) || level.getRawBrightness(pos, 0) > 8);
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        ARMOR_MATERIALS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(CONDOR.get(), CondorEntity.createAttributes().build());
            event.put(VICUNA.get(), VicunaEntity.createAttributes().build());
            event.put(CHINCHILLA.get(), ChinchillaEntity.createAttributes().build());
            event.put(SPECTACLED_BEAR.get(), SpectacledBearEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            event.register(CONDOR.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, CondorEntity::checkCondorSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            for (EntityType<? extends Animal> type : List.of(VICUNA.get(), CHINCHILLA.get())) {
                event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Highlands::canSpawn,
                        RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
            event.register(SPECTACLED_BEAR.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Highlands::canBearSpawn,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
        });
        NeoForge.EVENT_BUS.addListener(Highlands::onEntityJoinLevel);
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (!event.getEntity().level().isClientSide()) {
                CondorGliderItem.checkLanded(event.getEntity());
            }
        });
    }
}
