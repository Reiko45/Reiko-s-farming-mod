package io.github.reiko45.reikosfarming.rainforest;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.Comparator;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The rainforest floor, and what grows on it.
 *
 * <ul>
 *   <li>{@link JaguarEntity Jaguars} hunt in the water as well as out of it.</li>
 *   <li>{@link TapirEntity Tapirs} hide under water, and plant trees from the fruit they eat.</li>
 *   <li>{@link AnteaterEntity Giant anteaters} lap up termites, crop pests and silverfish, and stand up to anybody.</li>
 *   <li>{@link DartFrogEntity Poison dart frogs} are not to be touched, unless it's with an arrow. They raise their tadpoles in
 *       {@linkplain BromeliadBlock Bromeliads}.</li>
 *   <li>{@linkplain TermiteMoundBlock Termite Mounds} stand about the savanna and the edges of the jungle.</li>
 * </ul>
 */
public final class Rainforest {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A jaguar's roar: short, hoarse grunts, like somebody sawing wood. */
    public static final DeferredHolder<SoundEvent, SoundEvent> JAGUAR_SAW = sound("entity.jaguar.saw");
    /** A tapir's whistle, far too high for the size of it. */
    public static final DeferredHolder<SoundEvent, SoundEvent> TAPIR_WHISTLE = sound("entity.tapir.whistle");
    public static final DeferredHolder<SoundEvent, SoundEvent> TAPIR_SNORT = sound("entity.tapir.snort");
    public static final DeferredHolder<SoundEvent, SoundEvent> TAPIR_HURT = sound("entity.tapir.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> TAPIR_DEATH = sound("entity.tapir.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTEATER_SNUFFLE = sound("entity.giant_anteater.snuffle");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTEATER_LAP = sound("entity.giant_anteater.lap");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTEATER_HISS = sound("entity.giant_anteater.hiss");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTEATER_HURT = sound("entity.giant_anteater.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANTEATER_DEATH = sound("entity.giant_anteater.death");
    /** A dart frog's peeping, more like a cricket than a frog. */
    public static final DeferredHolder<SoundEvent, SoundEvent> FROG_PEEP = sound("entity.poison_dart_frog.peep");

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<JaguarEntity>> JAGUAR =
            ModRegistries.ENTITY_TYPES.register("jaguar", () -> EntityType.Builder.of(JaguarEntity::new, MobCategory.CREATURE)
                    .sized(1.0F, 1.0F)
                    .eyeHeight(0.85F)
                    .clientTrackingRange(10)
                    .build("jaguar"));
    public static final DeferredHolder<EntityType<?>, EntityType<TapirEntity>> TAPIR =
            ModRegistries.ENTITY_TYPES.register("tapir", () -> EntityType.Builder.of(TapirEntity::new, MobCategory.CREATURE)
                    .sized(1.0F, 1.15F)
                    .eyeHeight(1.0F)
                    .clientTrackingRange(10)
                    .build("tapir"));
    public static final DeferredHolder<EntityType<?>, EntityType<AnteaterEntity>> GIANT_ANTEATER =
            ModRegistries.ENTITY_TYPES.register("giant_anteater", () -> EntityType.Builder.of(AnteaterEntity::new, MobCategory.CREATURE)
                    .sized(0.95F, 0.95F)
                    .eyeHeight(0.6F)
                    .passengerAttachments(0.88F)
                    .clientTrackingRange(10)
                    .build("giant_anteater"));
    public static final DeferredHolder<EntityType<?>, EntityType<DartFrogEntity>> DART_FROG =
            ModRegistries.ENTITY_TYPES.register("poison_dart_frog", () -> EntityType.Builder.of(DartFrogEntity::new, MobCategory.CREATURE)
                    .sized(0.35F, 0.3F)
                    .eyeHeight(0.22F)
                    .clientTrackingRange(8)
                    .build("poison_dart_frog"));

    /** A jaguar's gold and black. */
    public static final DeferredItem<DeferredSpawnEggItem> JAGUAR_SPAWN_EGG = ModRegistries.ITEMS.register("jaguar_spawn_egg",
            () -> new DeferredSpawnEggItem(JAGUAR, 0xD99A3A, 0x2A1C12, new Item.Properties()));
    /** A Malayan tapir's black and white. */
    public static final DeferredItem<DeferredSpawnEggItem> TAPIR_SPAWN_EGG = ModRegistries.ITEMS.register("tapir_spawn_egg",
            () -> new DeferredSpawnEggItem(TAPIR, 0x2C292D, 0xE4E0DA, new Item.Properties()));
    /** An anteater's brown and its black, white-edged stripe. */
    public static final DeferredItem<DeferredSpawnEggItem> GIANT_ANTEATER_SPAWN_EGG = ModRegistries.ITEMS.register("giant_anteater_spawn_egg",
            () -> new DeferredSpawnEggItem(GIANT_ANTEATER, 0x7A6552, 0x1D1917, new Item.Properties()));
    /** A dart frog's blue and black. */
    public static final DeferredItem<DeferredSpawnEggItem> DART_FROG_SPAWN_EGG = ModRegistries.ITEMS.register("poison_dart_frog_spawn_egg",
            () -> new DeferredSpawnEggItem(DART_FROG, 0x2A6FE0, 0x101426, new Item.Properties()));
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS =
            List.of(JAGUAR_SPAWN_EGG, TAPIR_SPAWN_EGG, GIANT_ANTEATER_SPAWN_EGG, DART_FROG_SPAWN_EGG);

    // --- What grows there

    public static final DeferredBlock<TermiteMoundBlock> TERMITE_MOUND = ModRegistries.BLOCKS.register("termite_mound",
            () -> new TermiteMoundBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.TERRACOTTA_ORANGE)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .strength(1.4F)
                    .sound(SoundType.PACKED_MUD)
                    .randomTicks()
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> TERMITE_MOUND_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(TERMITE_MOUND);
    public static final DeferredBlock<BromeliadBlock> BROMELIAD = ModRegistries.BLOCKS.register("bromeliad",
            () -> new BromeliadBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PLANT)
                    .noCollission()
                    .instabreak()
                    .sound(SoundType.AZALEA)
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> BROMELIAD_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(BROMELIAD);
    /** A wriggling handful. Not bad fried, if you don't look too closely. */
    public static final DeferredItem<Item> TERMITES = ModRegistries.ITEMS.register("termites",
            () -> new Snack(new Item.Properties().food(new FoodProperties.Builder().nutrition(1).saturationModifier(0.2F).fast().build())));
    public static final DeferredItem<Item> ROASTED_TERMITES = ModRegistries.ITEMS.register("roasted_termites",
            () -> new Snack(new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.6F).fast().build())));
    /** Things to put with the farm goods in the creative tab. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(TERMITE_MOUND_ITEM, TERMITES, ROASTED_TERMITES, BROMELIAD_ITEM);
    /** Mounds are points of interest, so the animals that like termites find them quickly. */
    public static final DeferredHolder<PoiType, PoiType> MOUND_POI = ModRegistries.POI_TYPES.register("termite_mound",
            () -> new PoiType(ImmutableSet.copyOf(TERMITE_MOUND.get().getStateDefinition().getPossibleStates()), 0, 1));

    // --- Tags

    /** What each eats, is won over with and breeds on. */
    public static final TagKey<Item> TAPIR_FOOD = ItemTags.create(ReikosFarming.id("tapir_food"));
    public static final TagKey<Item> ANTEATER_FOOD = ItemTags.create(ReikosFarming.id("anteater_food"));
    public static final TagKey<Item> DART_FROG_FOOD = ItemTags.create(ReikosFarming.id("dart_frog_food"));
    /** What a jaguar goes into the water for, on top of what every big cat hunts. */
    public static final TagKey<EntityType<?>> JAGUAR_PREY = entities("jaguar_prey");
    /** Vermin an anteater eats: silverfish and the like. */
    public static final TagKey<EntityType<?>> ANTEATERS_EAT = entities("anteaters_eat");
    /** Biomes they live wild in, and mounds and bromeliads are found in. */
    public static final TagKey<Biome> JAGUARS_SPAWN_IN = biomes("spawns_jaguars");
    public static final TagKey<Biome> TAPIRS_SPAWN_IN = biomes("spawns_tapirs");
    public static final TagKey<Biome> ANTEATERS_SPAWN_IN = biomes("spawns_giant_anteaters");
    public static final TagKey<Biome> DART_FROGS_SPAWN_IN = biomes("spawns_poison_dart_frogs");
    public static final TagKey<Biome> HAS_TERMITE_MOUNDS = biomes("has_termite_mounds");
    public static final TagKey<Biome> HAS_BROMELIADS = biomes("has_bromeliads");

    /** A jaguar's bite, on what it catches in the water. */
    static final AttributeModifier SKULL_BITE = new AttributeModifier(ReikosFarming.id("skull_bite"), JaguarEntity.SKULL_BITE - 1.0,
            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);

    private Rainforest() {
    }

    /** Something to eat, with a line about it in its tooltip. */
    private static final class Snack extends Item {
        Snack(Properties properties) {
            super(properties);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
        }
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

    // --- Config

    public static double termiteRegrowChance() {
        return Config.SPEC.isLoaded() ? Config.TERMITE_REGROW_CHANCE.get() : Config.TERMITE_REGROW_CHANCE.getDefault();
    }

    public static int tapirSeedTime() {
        return Config.SPEC.isLoaded() ? Config.TAPIR_SEED_TIME.get() : Config.TAPIR_SEED_TIME.getDefault();
    }

    public static boolean anteatersSwipe() {
        return Config.SPEC.isLoaded() ? Config.ANTEATERS_SWIPE.get() : Config.ANTEATERS_SWIPE.getDefault();
    }

    public static int anteaterPestRadius() {
        return Config.SPEC.isLoaded() ? Config.ANTEATER_PEST_RADIUS.get() : Config.ANTEATER_PEST_RADIUS.getDefault();
    }

    public static boolean dartFrogsPoison() {
        return Config.SPEC.isLoaded() ? Config.DART_FROGS_POISON.get() : Config.DART_FROGS_POISON.getDefault();
    }

    public static int frogArrowTime() {
        return Config.SPEC.isLoaded() ? Config.DART_FROG_ARROW_TIME.get() : Config.DART_FROG_ARROW_TIME.getDefault();
    }

    public static int frogPestRadius() {
        return Config.SPEC.isLoaded() ? Config.DART_FROG_PEST_RADIUS.get() : Config.DART_FROG_PEST_RADIUS.getDefault();
    }

    public static int tadpoleTime() {
        return Config.SPEC.isLoaded() ? Config.DART_FROG_TADPOLE_TIME.get() : Config.DART_FROG_TADPOLE_TIME.getDefault();
    }

    // --- Termite Mounds

    /** The Termite Mounds with termites in them within {@code radius} blocks of {@code pos}, nearest first. */
    public static List<BlockPos> moundsNear(ServerLevel level, BlockPos pos, int radius) {
        return level.getPoiManager().findAll(type -> type.is(MOUND_POI.getKey()), mound -> TermiteMoundBlock.termites(level, mound) > 0, pos, radius,
                        PoiManager.Occupancy.ANY)
                .map(BlockPos::immutable)
                .sorted(Comparator.comparingDouble(mound -> mound.distSqr(pos)))
                .toList();
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(JAGUAR.get(), JaguarEntity.createAttributes().build());
            event.put(TAPIR.get(), TapirEntity.createAttributes().build());
            event.put(GIANT_ANTEATER.get(), AnteaterEntity.createAttributes().build());
            event.put(DART_FROG.get(), DartFrogEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            for (EntityType<? extends Animal> type : List.of(JAGUAR.get(), TAPIR.get(), GIANT_ANTEATER.get(), DART_FROG.get())) {
                event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
        });
    }
}
