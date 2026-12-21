package io.github.reiko45.reikosfarming.critter;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.pigfarm.Litters;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Raccoons, skunks and opossums: the wild night wanderers that come round a farm after dark.
 *
 * <ul>
 *   <li>All three ({@link NightCritter}) sleep by day, curled up under a hedge, a bush or the leaves, and come out at dusk. A
 *       dog, cat, fox or wolf close by, a player sprinting at them or a blow startles them.</li>
 *   <li>A {@link RaccoonEntity raccoon} raids the farm's stores at night: a Produce Crate with nothing weighing its lid down, a
 *       Nesting Box's eggs, a Pantry or Cellar Shelf, a Drying Rack or a Corn Crib it can get to (see {@link OpenStores}). It
 *       takes the food off to water to wash before it eats it, and drops it if it's startled on the way. A crate with a block on
 *       its lid, or a store behind a shut door or gate, is safe.</li>
 *   <li>A {@link SkunkEntity skunk} digs the grubs and beetles out from round the crops at night, and when it's startled it
 *       stamps and raises its tail as a warning, then turns and sprays: {@link SkunkedEffect Skunked}. Crouch and it stays calm.
 *       A {@link SkunkWashItem Skunk Wash} gets the smell out; milk doesn't.</li>
 *   <li>An {@link OpossumEntity opossum} picks the ticks off livestock and eats carrion and rotten eggs at night, and when it's
 *       frightened it keels over and plays dead until the coast is clear. Its joeys ride on its back.</li>
 *   <li>A {@link LiveTrapBlock Live Trap}, baited with what one of them likes, catches it alive at night, to carry off and let
 *       go somewhere else. Cover a trap with a skunk in it before you open it.</li>
 * </ul>
 */
public final class NightCritters {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredRegister<MobEffect> MOB_EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, ReikosFarming.MOD_ID);

    // --- Sounds

    /** A raccoon's churring chitter. */
    public static final DeferredHolder<SoundEvent, SoundEvent> RACCOON_CHITTER = sound("entity.raccoon.chitter");
    /** A raccoon's snarling hiss, when it's cornered. */
    public static final DeferredHolder<SoundEvent, SoundEvent> RACCOON_HISS = sound("entity.raccoon.hiss");
    public static final DeferredHolder<SoundEvent, SoundEvent> RACCOON_HURT = sound("entity.raccoon.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> RACCOON_DEATH = sound("entity.raccoon.death");
    /** A skunk's soft grunting and sniffing as it roots about. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SKUNK_SNIFF = sound("entity.skunk.sniff");
    /** A skunk stamping its front feet: its warning. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SKUNK_STAMP = sound("entity.skunk.stamp");
    /** The hissing spurt of a skunk's spray. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SKUNK_SPRAY = sound("entity.skunk.spray");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKUNK_HURT = sound("entity.skunk.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKUNK_DEATH = sound("entity.skunk.death");
    /** An opossum's open-mouthed hiss. */
    public static final DeferredHolder<SoundEvent, SoundEvent> OPOSSUM_HISS = sound("entity.opossum.hiss");
    /** The little clicks an opossum makes, to its joeys and as it forages. */
    public static final DeferredHolder<SoundEvent, SoundEvent> OPOSSUM_CLICK = sound("entity.opossum.click");
    public static final DeferredHolder<SoundEvent, SoundEvent> OPOSSUM_HURT = sound("entity.opossum.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> OPOSSUM_DEATH = sound("entity.opossum.death");

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<RaccoonEntity>> RACCOON =
            ModRegistries.ENTITY_TYPES.register("raccoon", () -> EntityType.Builder.of(RaccoonEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 0.6F)
                    .eyeHeight(0.45F)
                    .clientTrackingRange(8)
                    .build("raccoon"));
    public static final DeferredHolder<EntityType<?>, EntityType<SkunkEntity>> SKUNK =
            ModRegistries.ENTITY_TYPES.register("skunk", () -> EntityType.Builder.of(SkunkEntity::new, MobCategory.CREATURE)
                    .sized(0.55F, 0.5F)
                    .eyeHeight(0.35F)
                    .clientTrackingRange(8)
                    .build("skunk"));
    public static final DeferredHolder<EntityType<?>, EntityType<OpossumEntity>> OPOSSUM =
            ModRegistries.ENTITY_TYPES.register("opossum", () -> EntityType.Builder.of(OpossumEntity::new, MobCategory.CREATURE)
                    .sized(0.55F, 0.5F)
                    .eyeHeight(0.35F)
                    .clientTrackingRange(8)
                    .build("opossum"));

    /** A raccoon's grizzled grey coat and black mask. */
    public static final DeferredItem<DeferredSpawnEggItem> RACCOON_SPAWN_EGG = ModRegistries.ITEMS.register("raccoon_spawn_egg",
            () -> new DeferredSpawnEggItem(RACCOON, 0x8A8580, 0x1E1C1B, new Item.Properties()));
    /** Black, with a skunk's white stripes. */
    public static final DeferredItem<DeferredSpawnEggItem> SKUNK_SPAWN_EGG = ModRegistries.ITEMS.register("skunk_spawn_egg",
            () -> new DeferredSpawnEggItem(SKUNK, 0x1A1A1C, 0xF2F0EA, new Item.Properties()));
    /** An opossum's pale grey coat and pink nose. */
    public static final DeferredItem<DeferredSpawnEggItem> OPOSSUM_SPAWN_EGG = ModRegistries.ITEMS.register("opossum_spawn_egg",
            () -> new DeferredSpawnEggItem(OPOSSUM, 0xB9B6B0, 0xE8A3A8, new Item.Properties()));

    // --- Skunk smell

    public static final DeferredHolder<MobEffect, SkunkedEffect> SKUNKED = MOB_EFFECTS.register("skunked", SkunkedEffect::new);

    /** A bottle of vinegar and wood ash, to wash off a skunk's spray. */
    public static final DeferredItem<SkunkWashItem> SKUNK_WASH = ModRegistries.ITEMS.register("skunk_wash",
            () -> new SkunkWashItem(new Item.Properties().stacksTo(16)));

    // --- The Live Trap

    /** The raccoon, skunk or opossum a Live Trap item holds: its saved data, all but where it was. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CustomData>> TRAPPED_ANIMAL =
            ModRegistries.DATA_COMPONENTS.registerComponentType("trapped_animal",
                    builder -> builder.persistent(CustomData.CODEC).networkSynchronized(CustomData.STREAM_CODEC));

    public static final DeferredBlock<LiveTrapBlock> LIVE_TRAP = ModRegistries.BLOCKS.register("live_trap",
            () -> new LiveTrapBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.0F, 3.0F)
                    .sound(SoundType.CHAIN)
                    .noOcclusion()));
    public static final DeferredItem<LiveTrapItem> LIVE_TRAP_ITEM = ModRegistries.ITEMS.register("live_trap",
            () -> new LiveTrapItem(LIVE_TRAP.get(), new Item.Properties().stacksTo(16)));
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LiveTrapBlockEntity>> LIVE_TRAP_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("live_trap",
                    () -> BlockEntityType.Builder.of(LiveTrapBlockEntity::new, LIVE_TRAP.get()).build(null));
    /** So the animals find baited traps round them quickly. */
    public static final DeferredHolder<PoiType, PoiType> LIVE_TRAP_POI = ModRegistries.POI_TYPES.register("live_trap",
            () -> new PoiType(ImmutableSet.copyOf(LIVE_TRAP.get().getStateDefinition().getPossibleStates()), 0, 1));

    /** The spawn eggs, after the hedgehog's: the other wild animals that come round at night. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(RACCOON_SPAWN_EGG, SKUNK_SPAWN_EGG, OPOSSUM_SPAWN_EGG);
    /** The Live Trap and Skunk Wash, after the Hedgehog House. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(LIVE_TRAP_ITEM, SKUNK_WASH);

    // --- Tags

    /** What raccoons raid the stores for: crops, fruit, bread, cheese, eggs, fish and meat. */
    public static final TagKey<Item> RACCOON_FOOD = ItemTags.create(ReikosFarming.id("raccoon_food"));
    /** What a raccoon is tempted by and breeds on, and goes into a trap for: sweet berries, corn, eggs and fish. */
    public static final TagKey<Item> RACCOON_TREATS = ItemTags.create(ReikosFarming.id("raccoon_treats"));
    /** What a skunk is tempted by and breeds on, and goes into a trap for: earthworms, eggs and sweet berries. */
    public static final TagKey<Item> SKUNK_FOOD = ItemTags.create(ReikosFarming.id("skunk_food"));
    /** What an opossum is tempted by and breeds on, and goes into a trap for: fruit, berries and eggs. */
    public static final TagKey<Item> OPOSSUM_FOOD = ItemTags.create(ReikosFarming.id("opossum_food"));
    /** What an opossum eats off the ground: carrion and rotten eggs. */
    public static final TagKey<Item> OPOSSUM_SCAVENGES = ItemTags.create(ReikosFarming.id("opossum_scavenges"));
    /** What goes over a Live Trap to keep a skunk in it calm: wool, carpet, canvas. */
    public static final TagKey<Item> TRAP_COVERS = ItemTags.create(ReikosFarming.id("live_trap_covers"));
    /** The stores a raccoon raids, if it can get to them (see {@link OpenStores}). */
    public static final TagKey<Block> RACCOON_RAIDS = BlockTags.create(ReikosFarming.id("raccoon_raids"));
    /**
     * Stores with a lid a raccoon pries off, unless something on top weighs it down: Produce Crates.
     */
    public static final TagKey<Block> LIDDED_STORES = BlockTags.create(ReikosFarming.id("raccoon_lidded_stores"));
    /** What they bed down under, or beside, by day: what hedgehogs do, and logs. */
    public static final TagKey<Block> DEN_COVER = BlockTags.create(ReikosFarming.id("night_critter_cover"));
    /** What startles them: dogs, cats, foxes, wolves, ferrets, bears and alligators. */
    public static final TagKey<EntityType<?>> THREATS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("night_critter_threats"));
    /** Biomes each lives wild in. */
    public static final TagKey<Biome> RACCOONS_SPAWN_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_raccoons"));
    public static final TagKey<Biome> SKUNKS_SPAWN_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_skunks"));
    public static final TagKey<Biome> OPOSSUMS_SPAWN_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_opossums"));

    /** True while this class adds a baby to a litter, so that baby doesn't bring a litter of its own. */
    private static boolean addingBaby;

    private NightCritters() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    // --- Config

    public static boolean raccoonRaids() {
        return Config.SPEC.isLoaded() ? Config.RACCOON_RAIDS.get() : Config.RACCOON_RAIDS.getDefault();
    }

    public static int raccoonRaidRadius() {
        return Config.SPEC.isLoaded() ? Config.RACCOON_RAID_RADIUS.get() : Config.RACCOON_RAID_RADIUS.getDefault();
    }

    public static int raccoonRaidsPerNight() {
        return Config.SPEC.isLoaded() ? Config.RACCOON_RAIDS_PER_NIGHT.get() : Config.RACCOON_RAIDS_PER_NIGHT.getDefault();
    }

    public static boolean skunksSpray() {
        return Config.SPEC.isLoaded() ? Config.SKUNKS_SPRAY.get() : Config.SKUNKS_SPRAY.getDefault();
    }

    /** How long a skunk's spray lingers on whoever it hits, in ticks. */
    public static int skunkSmellTime() {
        return 20 * (Config.SPEC.isLoaded() ? Config.SKUNK_SMELL_TIME.get() : Config.SKUNK_SMELL_TIME.getDefault());
    }

    public static int critterForageRadius() {
        return Config.SPEC.isLoaded() ? Config.NIGHT_CRITTER_FORAGE_RADIUS.get() : Config.NIGHT_CRITTER_FORAGE_RADIUS.getDefault();
    }

    // --- Litters

    /** How many babies come with the first: raccoon kits come three to five, skunk kits and opossum joeys four to six. */
    public static int extraBabies(NightCritter mother, ServerLevel level) {
        int extra = mother instanceof RaccoonEntity ? 2 + level.getRandom().nextInt(3) : 3 + level.getRandom().nextInt(3);
        return Math.min(extra, Litters.MAX_LITTER - 1);
    }

    /** When two of them have a baby, the rest of the litter comes with it, each through its own event. */
    private static void onBabySpawn(BabyEntitySpawnEvent event) {
        if (addingBaby || event.isCanceled() || !(event.getChild() instanceof NightCritter)
                || !(event.getParentA() instanceof NightCritter mother) || !(event.getParentB() instanceof NightCritter father)
                || !(mother.level() instanceof ServerLevel level)) {
            return;
        }
        int extra = extraBabies(mother, level);
        addingBaby = true;
        try {
            for (int i = 0; i < extra; i++) {
                Litters.addBaby(level, mother, father);
            }
        } finally {
            addingBaby = false;
        }
    }

    // --- Skunk smell

    /** Villagers won't trade with anyone who smells of skunk: they back off, holding their noses. */
    private static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        Player player = event.getEntity();
        if (event.getTarget() instanceof AbstractVillager villager && player.hasEffect(SKUNKED)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(player.level().isClientSide()));
            if (!player.level().isClientSide()) {
                villager.setUnhappyCounter(40);
                villager.playSound(SoundEvents.VILLAGER_NO, 1.0F, villager.getVoicePitch());
                player.displayClientMessage(Component.translatable("effect.reikosfarming.skunked.villager"), true);
            }
        }
    }

    /** Whoever smells of skunk loses the smell faster in water: a swim takes it off three times as fast. */
    private static void onEntityTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof net.minecraft.world.entity.LivingEntity living && !living.level().isClientSide()
                && living.tickCount % 20 == 0 && living.isInWater()) {
            SkunkedEffect.rinse(living, 40);
        }
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        MOB_EFFECTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(RACCOON.get(), RaccoonEntity.createAttributes().build());
            event.put(SKUNK.get(), SkunkEntity.createAttributes().build());
            event.put(OPOSSUM.get(), OpossumEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            for (EntityType<? extends Animal> type : List.of(RACCOON.get(), SKUNK.get(), OPOSSUM.get())) {
                event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
        });
        NeoForge.EVENT_BUS.addListener(NightCritters::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(NightCritters::onEntityTick);
        // Last, once the first baby has had everything else's say: then the rest of the litter goes through the same.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, NightCritters::onBabySpawn);
    }
}
