package io.github.reiko45.reikosfarming.woodland;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.coop.NestingBoxBlockEntity;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.shorebird.ShoreBird;
import io.github.reiko45.reikosfarming.showybird.ShowyBirds;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerSpawnPhantomsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The animals of the woods at home: {@linkplain RoeDeerEntity roe deer}, {@linkplain DormouseEntity dormice}, {@linkplain PineMartenEntity
 * pine martens}, {@linkplain CuckooEntity cuckoos} and {@linkplain NightingaleEntity nightingales}, the boxes that are put up for two of
 * them, the Deer Call, and the Cuckoo Clock.
 */
public final class Woodlands {
    /** How often Nesting Boxes near players are looked at for a cuckoo's egg, in ticks, and how near. */
    public static final int NEST_INTERVAL = 1200;
    private static final int NEST_REACH = 48;
    /** How near a crop a cuckoo has to be to eat its caterpillars, in blocks. */
    public static final double PEST_RANGE = 12.0;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** Like a dog's, but hoarser. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ROE_DEER_BARK = sound("entity.roe_deer.bark");
    public static final DeferredHolder<SoundEvent, SoundEvent> ROE_DEER_SQUEAK = sound("entity.roe_deer.squeak");
    public static final DeferredHolder<SoundEvent, SoundEvent> ROE_DEER_HURT = sound("entity.roe_deer.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEER_CALL_PEEP = sound("item.deer_call.peep");
    public static final DeferredHolder<SoundEvent, SoundEvent> DORMOUSE_CHATTER = sound("entity.dormouse.chatter");
    public static final DeferredHolder<SoundEvent, SoundEvent> DORMOUSE_SNORE = sound("entity.dormouse.snore");
    public static final DeferredHolder<SoundEvent, SoundEvent> DORMOUSE_SQUEAK = sound("entity.dormouse.squeak");
    public static final DeferredHolder<SoundEvent, SoundEvent> PINE_MARTEN_CHATTER = sound("entity.pine_marten.chatter");
    /** What it says to the others in the middle of the night. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PINE_MARTEN_CRY = sound("entity.pine_marten.cry");
    public static final DeferredHolder<SoundEvent, SoundEvent> PINE_MARTEN_HURT = sound("entity.pine_marten.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CUCKOO_CALL = sound("entity.cuckoo.call");
    /** What the hen says, when she's pleased with herself. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CUCKOO_CHUCKLE = sound("entity.cuckoo.chuckle");
    public static final DeferredHolder<SoundEvent, SoundEvent> CUCKOO_BEG = sound("entity.cuckoo.beg");
    public static final DeferredHolder<SoundEvent, SoundEvent> CUCKOO_CLOCK_STRIKE = sound("block.cuckoo_clock.strike");
    public static final DeferredHolder<SoundEvent, SoundEvent> CUCKOO_CLOCK_TICK = sound("block.cuckoo_clock.tick");
    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHTINGALE_SONG = sound("entity.nightingale.song");
    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHTINGALE_CHIRP = sound("entity.nightingale.chirp");

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<RoeDeerEntity>> ROE_DEER = ModRegistries.ENTITY_TYPES.register("roe_deer",
            () -> EntityType.Builder.of(RoeDeerEntity::new, MobCategory.CREATURE).sized(0.7F, 1.2F).eyeHeight(1.08F).clientTrackingRange(10).build("roe_deer"));
    public static final DeferredHolder<EntityType<?>, EntityType<DormouseEntity>> DORMOUSE = ModRegistries.ENTITY_TYPES.register("dormouse",
            () -> EntityType.Builder.of(DormouseEntity::new, MobCategory.CREATURE).sized(0.35F, 0.35F).eyeHeight(0.22F).clientTrackingRange(8).build("dormouse"));
    public static final DeferredHolder<EntityType<?>, EntityType<PineMartenEntity>> PINE_MARTEN = ModRegistries.ENTITY_TYPES.register("pine_marten",
            () -> EntityType.Builder.of(PineMartenEntity::new, MobCategory.CREATURE).sized(0.55F, 0.55F).eyeHeight(0.45F).clientTrackingRange(10).build("pine_marten"));
    public static final DeferredHolder<EntityType<?>, EntityType<CuckooEntity>> CUCKOO = ModRegistries.ENTITY_TYPES.register("cuckoo",
            () -> EntityType.Builder.of(CuckooEntity::new, MobCategory.CREATURE).sized(0.4F, 0.55F).eyeHeight(0.45F).clientTrackingRange(10).build("cuckoo"));
    public static final DeferredHolder<EntityType<?>, EntityType<NightingaleEntity>> NIGHTINGALE = ModRegistries.ENTITY_TYPES.register("nightingale",
            () -> EntityType.Builder.of(NightingaleEntity::new, MobCategory.CREATURE).sized(0.3F, 0.4F).eyeHeight(0.32F).clientTrackingRange(8).build("nightingale"));

    public static final DeferredItem<DeferredSpawnEggItem> ROE_DEER_SPAWN_EGG = egg("roe_deer", ROE_DEER, 0xB4602C, 0xF6EEDF);
    public static final DeferredItem<DeferredSpawnEggItem> DORMOUSE_SPAWN_EGG = egg("dormouse", DORMOUSE, 0xE09A3C, 0x2A1A12);
    public static final DeferredItem<DeferredSpawnEggItem> PINE_MARTEN_SPAWN_EGG = egg("pine_marten", PINE_MARTEN, 0x4B2E1F, 0xF1CF7B);
    public static final DeferredItem<DeferredSpawnEggItem> CUCKOO_SPAWN_EGG = egg("cuckoo", CUCKOO, 0x7E8A97, 0xF1F1EE);
    public static final DeferredItem<DeferredSpawnEggItem> NIGHTINGALE_SPAWN_EGG = egg("nightingale", NIGHTINGALE, 0x8A6240, 0xB5552B);

    // --- What they leave, and what's put up for them

    /** A short rough antler with three points. */
    public static final DeferredItem<Item> ROE_ANTLER = ModRegistries.ITEMS.registerSimpleItem("roe_antler");
    public static final DeferredItem<DeerCallItem> DEER_CALL = ModRegistries.ITEMS.register("deer_call", () -> new DeerCallItem(new Item.Properties().durability(64)));
    public static final DeferredItem<SleepingDormouseItem> SLEEPING_DORMOUSE = ModRegistries.ITEMS.register("sleeping_dormouse",
            () -> new SleepingDormouseItem(DORMOUSE, new Item.Properties().stacksTo(1)));
    /** It looks like the others, if you don't look twice. */
    public static final DeferredItem<Item> CUCKOO_EGG = ModRegistries.ITEMS.registerSimpleItem("cuckoo_egg", new Item.Properties().stacksTo(16));
    public static final DeferredItem<Item> CUCKOO_FEATHER = ModRegistries.ITEMS.registerSimpleItem("cuckoo_feather");

    public static final DeferredBlock<SleepBoxBlock> DORMOUSE_BOX = ModRegistries.BLOCKS.register("dormouse_box", () -> new SleepBoxBlock(SleepBoxBlock.Kind.DORMOUSE, box()));
    public static final DeferredBlock<SleepBoxBlock> MARTEN_DEN_BOX = ModRegistries.BLOCKS.register("marten_den_box", () -> new SleepBoxBlock(SleepBoxBlock.Kind.MARTEN, box()));
    public static final DeferredBlock<CuckooClockBlock> CUCKOO_CLOCK = ModRegistries.BLOCKS.register("cuckoo_clock",
            () -> new CuckooClockBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.0F).sound(SoundType.WOOD).noOcclusion().ignitedByLava()
                    .pushReaction(PushReaction.DESTROY)));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SleepBoxBlockEntity>> SLEEP_BOX_BLOCK_ENTITY = ModRegistries.BLOCK_ENTITY_TYPES
            .register("sleep_box", () -> BlockEntityType.Builder.of(SleepBoxBlockEntity::new, DORMOUSE_BOX.get(), MARTEN_DEN_BOX.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CuckooClockBlockEntity>> CUCKOO_CLOCK_BLOCK_ENTITY = ModRegistries.BLOCK_ENTITY_TYPES
            .register("cuckoo_clock", () -> BlockEntityType.Builder.of(CuckooClockBlockEntity::new, CUCKOO_CLOCK.get()).build(null));

    public static final DeferredItem<BlockItem> DORMOUSE_BOX_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(DORMOUSE_BOX);
    public static final DeferredItem<BlockItem> MARTEN_DEN_BOX_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(MARTEN_DEN_BOX);
    public static final DeferredItem<BlockItem> CUCKOO_CLOCK_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(CUCKOO_CLOCK);

    public static final DeferredHolder<PoiType, PoiType> DORMOUSE_BOX_POI = poi("dormouse_box", DORMOUSE_BOX);
    public static final DeferredHolder<PoiType, PoiType> MARTEN_DEN_BOX_POI = poi("marten_den_box", MARTEN_DEN_BOX);

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(ROE_DEER_SPAWN_EGG, DORMOUSE_SPAWN_EGG, PINE_MARTEN_SPAWN_EGG, CUCKOO_SPAWN_EGG,
            NIGHTINGALE_SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(ROE_ANTLER, DEER_CALL, SLEEPING_DORMOUSE, DORMOUSE_BOX_ITEM, MARTEN_DEN_BOX_ITEM, CUCKOO_EGG,
            CUCKOO_FEATHER, CUCKOO_CLOCK_ITEM);

    // --- Tags and loot

    /** What wins over a roe deer. */
    public static final TagKey<Item> ROE_DEER_FOOD = ItemTags.create(ReikosFarming.id("roe_deer_food"));
    public static final TagKey<Item> DORMOUSE_FOOD = ItemTags.create(ReikosFarming.id("dormouse_food"));
    /** Jam, above all. */
    public static final TagKey<Item> PINE_MARTEN_FOOD = ItemTags.create(ReikosFarming.id("pine_marten_food"));
    public static final TagKey<Item> CUCKOO_FOOD = ItemTags.create(ReikosFarming.id("cuckoo_food"));
    public static final TagKey<Item> NIGHTINGALE_FOOD = ItemTags.create(ReikosFarming.id("nightingale_food"));
    /** Money to have in your pocket when you hear the first cuckoo. */
    public static final TagKey<Item> LUCKY_COINS = ItemTags.create(ReikosFarming.id("cuckoo_lucky_coins"));
    /** What comes up where roe deer have run rings. */
    public static final TagKey<Block> RING_PLANTS = BlockTags.create(ReikosFarming.id("roe_ring_plants"));
    /** What a Deer Call brings. */
    public static final TagKey<EntityType<?>> COMES_TO_DEER_CALL = entities("comes_to_deer_call");
    /** What pine martens hunt; red squirrels excepted. */
    public static final TagKey<EntityType<?>> PINE_MARTEN_PREY = entities("pine_marten_prey");
    /** Who'd take on a cuckoo's chick. */
    public static final TagKey<EntityType<?>> FOSTERS_CUCKOOS = entities("fosters_cuckoos");
    public static final TagKey<Biome> ROE_DEER_SPAWN_IN = biomes("spawns_roe_deer");
    public static final TagKey<Biome> DORMICE_SPAWN_IN = biomes("spawns_dormice");
    public static final TagKey<Biome> PINE_MARTENS_SPAWN_IN = biomes("spawns_pine_martens");
    public static final TagKey<Biome> CUCKOOS_SPAWN_IN = biomes("spawns_cuckoos");
    public static final TagKey<Biome> NIGHTINGALES_SPAWN_IN = biomes("spawns_nightingales");

    public static final ResourceKey<LootTable> DORMOUSE_LARDER = loot("gameplay/dormouse_larder");
    public static final ResourceKey<LootTable> MARTEN_LARDER = loot("gameplay/marten_larder");

    private Woodlands() {
    }

    private static BlockBehaviour.Properties box() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.2F).sound(SoundType.WOOD).noOcclusion().ignitedByLava();
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static TagKey<EntityType<?>> entities(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id(name));
    }

    private static TagKey<Biome> biomes(String name) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id(name));
    }

    private static ResourceKey<LootTable> loot(String name) {
        return ResourceKey.create(Registries.LOOT_TABLE, ReikosFarming.id(name));
    }

    private static DeferredHolder<PoiType, PoiType> poi(String name, Supplier<? extends Block> block) {
        return ModRegistries.POI_TYPES.register(name, () -> new PoiType(ImmutableSet.copyOf(block.get().getStateDefinition().getPossibleStates()), 0, 1));
    }

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, Supplier<? extends EntityType<? extends Mob>> type, int back, int spots) {
        return ModRegistries.ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    /** One roll of the loot table {@code table} for {@code finder} at {@code where}. */
    public static List<ItemStack> roll(ServerLevel level, ResourceKey<LootTable> table, Vec3 where, Entity finder) {
        return level.getServer().reloadableRegistries().getLootTable(table).getRandomItems(new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, where)
                .withParameter(LootContextParams.THIS_ENTITY, finder)
                .create(LootContextParamSets.GIFT));
    }

    // --- Config

    public static boolean roeDeerBarkAtMonsters() {
        return Config.SPEC.isLoaded() ? Config.ROE_DEER_BARK_AT_MONSTERS.get() : Config.ROE_DEER_BARK_AT_MONSTERS.getDefault();
    }

    public static boolean roeDeerMakeRings() {
        return Config.SPEC.isLoaded() ? Config.ROE_DEER_MAKE_RINGS.get() : Config.ROE_DEER_MAKE_RINGS.getDefault();
    }

    public static int roeAntlerTime() {
        return Config.SPEC.isLoaded() ? Config.ROE_ANTLER_TIME.get() : Config.ROE_ANTLER_TIME.getDefault();
    }

    public static int deerCallRadius() {
        return Config.SPEC.isLoaded() ? Config.DEER_CALL_RADIUS.get() : Config.DEER_CALL_RADIUS.getDefault();
    }

    public static boolean dormiceHibernate() {
        return Config.SPEC.isLoaded() ? Config.DORMICE_HIBERNATE.get() : Config.DORMICE_HIBERNATE.getDefault();
    }

    public static int dormouseRestTime() {
        return Config.SPEC.isLoaded() ? Config.DORMOUSE_REST_TIME.get() : Config.DORMOUSE_REST_TIME.getDefault();
    }

    public static double sleepBoxLarderChance() {
        return Config.SPEC.isLoaded() ? Config.SLEEP_BOX_LARDER_CHANCE.get() : Config.SLEEP_BOX_LARDER_CHANCE.getDefault();
    }

    public static double sleepBoxArrivalChance() {
        return Config.SPEC.isLoaded() ? Config.SLEEP_BOX_ARRIVAL_CHANCE.get() : Config.SLEEP_BOX_ARRIVAL_CHANCE.getDefault();
    }

    public static boolean pineMartensHunt() {
        return Config.SPEC.isLoaded() ? Config.PINE_MARTENS_HUNT.get() : Config.PINE_MARTENS_HUNT.getDefault();
    }

    public static double redSquirrelReturnChance() {
        return Config.SPEC.isLoaded() ? Config.RED_SQUIRREL_RETURN_CHANCE.get() : Config.RED_SQUIRREL_RETURN_CHANCE.getDefault();
    }

    public static double pineMartenSowChance() {
        return Config.SPEC.isLoaded() ? Config.PINE_MARTEN_SOW_CHANCE.get() : Config.PINE_MARTEN_SOW_CHANCE.getDefault();
    }

    public static int cuckooLuckTime() {
        return Config.SPEC.isLoaded() ? Config.CUCKOO_LUCK_TIME.get() : Config.CUCKOO_LUCK_TIME.getDefault();
    }

    public static boolean cuckoosLayInNests() {
        return Config.SPEC.isLoaded() ? Config.CUCKOOS_LAY_IN_NESTS.get() : Config.CUCKOOS_LAY_IN_NESTS.getDefault();
    }

    public static int cuckooEggTime() {
        return Config.SPEC.isLoaded() ? Config.CUCKOO_EGG_TIME.get() : Config.CUCKOO_EGG_TIME.getDefault();
    }

    public static int cuckooHatchTime() {
        return Config.SPEC.isLoaded() ? Config.CUCKOO_HATCH_TIME.get() : Config.CUCKOO_HATCH_TIME.getDefault();
    }

    public static double cuckooPestChance() {
        return Config.SPEC.isLoaded() ? Config.CUCKOO_PEST_CHANCE.get() : Config.CUCKOO_PEST_CHANCE.getDefault();
    }

    public static double cuckooFeatherChance() {
        return Config.SPEC.isLoaded() ? Config.CUCKOO_FEATHER_CHANCE.get() : Config.CUCKOO_FEATHER_CHANCE.getDefault();
    }

    public static int nightingaleSongRadius() {
        return Config.SPEC.isLoaded() ? Config.NIGHTINGALE_SONG_RADIUS.get() : Config.NIGHTINGALE_SONG_RADIUS.getDefault();
    }

    public static int nightingaleQuietRadius() {
        return Config.SPEC.isLoaded() ? Config.NIGHTINGALE_QUIET_RADIUS.get() : Config.NIGHTINGALE_QUIET_RADIUS.getDefault();
    }

    // --- What goes on round them

    /** Whether a cuckoo near {@code pos} has the caterpillar that was about to settle on the crop there. */
    public static boolean cuckooEats(ServerLevel level, BlockPos pos) {
        return level.isDay() && level.getRandom().nextDouble() < cuckooPestChance() && !level.getEntitiesOfClass(CuckooEntity.class,
                new AABB(pos).inflate(PEST_RANGE, 8.0, PEST_RANGE), bird -> bird.isAlive() && !bird.isBaby()).isEmpty();
    }

    /** Once a minute, a cuckoo's egg in a Nesting Box near a player may hatch. */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % NEST_INTERVAL != 0) {
            return;
        }
        double chance = (double) NEST_INTERVAL / cuckooHatchTime();
        Shores.eachNearPlayers(level, ChickenCoop.NESTING_BOX_POI.getKey(), NEST_REACH, pos -> {
            if (level.getBlockEntity(pos) instanceof NestingBoxBlockEntity box && box.contents().stream().anyMatch(stack -> stack.is(CUCKOO_EGG.get()))
                    && level.getRandom().nextDouble() < chance) {
                hatch(level, pos, box);
            }
        });
    }

    /** The cuckoo's egg in {@code box} hatches, before any of the others, as they do. Returns the chick, or null if there was no such egg. */
    @Nullable
    public static CuckooEntity hatch(ServerLevel level, BlockPos pos, NestingBoxBlockEntity box) {
        for (int slot = 0; slot < box.getItemHandler().getSlots(); slot++) {
            if (!box.getItemHandler().getStackInSlot(slot).is(CUCKOO_EGG.get())) {
                continue;
            }
            CuckooEntity chick = CUCKOO.get().create(level);
            if (chick == null) {
                return null;
            }
            box.getItemHandler().extractItem(slot, 1, false);
            chick.moveTo(pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
            chick.setKind(level.random.nextInt(3) == 0 ? CuckooEntity.RUFOUS : CuckooEntity.GREY);
            chick.setFemale(level.random.nextBoolean());
            chick.setAge(AgeableMob.BABY_START_AGE);
            chick.setTrusting(true);
            chick.setPersistenceRequired();
            level.addFreshEntity(chick);
            level.playSound(null, pos, SoundEvents.TURTLE_EGG_HATCH, SoundSource.BLOCKS, 0.8F, 1.1F);
            return chick;
        }
        return null;
    }

    private static void onPhantoms(PlayerSpawnPhantomsEvent event) {
        if (event.getEntity().level() instanceof ServerLevel level && NightingaleEntity.keepsPhantomsOff(level, event.getEntity().position())) {
            event.setResult(PlayerSpawnPhantomsEvent.Result.DENY);
        }
    }

    /** Waking up in the morning, not getting up in the night. (Only when the night's been slept through is nobody else asked.) */
    private static void onWakeUp(PlayerWakeUpEvent event) {
        Player player = event.getEntity();
        if (player.level() instanceof ServerLevel level && !event.wakeImmediately() && (!event.updateLevel() || level.isDay())) {
            player.getSleepingPos().filter(bed -> DormouseEntity.isOneAsleepNear(level, bed, player)).ifPresent(bed -> DormouseEntity.rest(player));
        }
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(ROE_DEER.get(), RoeDeerEntity.createAttributes().build());
            event.put(DORMOUSE.get(), DormouseEntity.createAttributes().build());
            event.put(PINE_MARTEN.get(), PineMartenEntity.createAttributes().build());
            event.put(CUCKOO.get(), ShoreBird.createAttributes(6.0, 0.18).build());
            event.put(NIGHTINGALE.get(), ShoreBird.createAttributes(4.0, 0.18).build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            event.register(ROE_DEER.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Animal::checkAnimalSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(DORMOUSE.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Animal::checkAnimalSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(PINE_MARTEN.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Animal::checkAnimalSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            ShowyBirds.placement(event, CUCKOO.get(), true);
            ShowyBirds.placement(event, NIGHTINGALE.get(), false);
        });
        modEventBus.addListener((RegisterCapabilitiesEvent event) ->
                event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, SLEEP_BOX_BLOCK_ENTITY.get(), (box, side) -> box.handler()));
        NeoForge.EVENT_BUS.addListener(Woodlands::onLevelTick);
        NeoForge.EVENT_BUS.addListener(Woodlands::onPhantoms);
        NeoForge.EVENT_BUS.addListener(Woodlands::onWakeUp);
    }
}
