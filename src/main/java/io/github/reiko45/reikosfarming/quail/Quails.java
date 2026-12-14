package io.github.reiko45.reikosfarming.quail;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Quail: little round game birds kept in cages, that lay lots of tiny speckled eggs.
 *
 * <ul>
 *   <li>Quail (see {@link QuailEntity}) live wild in coveys on plains, meadows and savannas. Wild ones are shy and scurry off
 *       when you come near, unless you hold seeds; feed one and it's tame. They breed on seeds, and lay a Quail Egg about twice
 *       as often as a hen (in a Nesting Box, if there's one near).</li>
 *   <li>Pick a tame quail up with an empty hand: it comes as a Live Quail, to carry to a Quail Cage (or set down again
 *       anywhere). A cage keeps up to four. Fill its feeder with seeds and the quail lay into its egg tray, a seed an egg; take
 *       the eggs out by hand or with a hopper underneath. Chicks in a cage grow up there.</li>
 *   <li>Quail Eggs cook and bake like eggs (they're in {@code c:eggs}), hatch into chicks in an Incubator, boil, pickle in the
 *       Fermentation Crock and make Devilled Quail Eggs. Raw Quail roasts, and with rosemary and thyme makes Herb-Roasted
 *       Quail.</li>
 * </ul>
 *
 * <p>HarvestCraft 2 has no quail of its own, so ours joins its tags: Quail Eggs go in {@code c:egg} (the tag its egg recipes
 * ask for) and Raw Quail in {@code c:rawmeats}.
 */
public final class Quails {
    /** The quail's call, its squeak when hurt and its last one, drawn up for this mod. */
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> QUAIL_AMBIENT = sound("entity.quail.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> QUAIL_HURT = sound("entity.quail.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> QUAIL_DEATH = sound("entity.quail.death");

    public static final DeferredHolder<EntityType<?>, EntityType<QuailEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("quail", () -> EntityType.Builder.of(QuailEntity::new, MobCategory.CREATURE)
                    .sized(0.4F, 0.45F)
                    .eyeHeight(0.38F)
                    .clientTrackingRange(10)
                    .build("quail"));

    /** A wild quail's speckled brown and its cream stripes. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("quail_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x8A6A48, 0xE8D8B0, new Item.Properties()));

    // --- The Quail Cage

    public static final DeferredBlock<QuailCageBlock> QUAIL_CAGE = ModRegistries.BLOCKS.register("quail_cage",
            () -> new QuailCageBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> QUAIL_CAGE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(QUAIL_CAGE);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<QuailCageBlockEntity>> QUAIL_CAGE_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("quail_cage",
                    () -> BlockEntityType.Builder.of(QuailCageBlockEntity::new, QUAIL_CAGE.get()).build(null));

    /** The quail a Live Quail carries: everything about it but where it was, as it was saved when it was picked up. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CustomData>> CAUGHT_QUAIL =
            ModRegistries.DATA_COMPONENTS.registerComponentType("caught_quail",
                    builder -> builder.persistent(CustomData.CODEC).networkSynchronized(CustomData.STREAM_CODEC));

    // --- Items

    /** A tame quail picked up in the hand, to put in a Quail Cage or set down again (see {@link LiveQuailItem}). */
    public static final DeferredItem<LiveQuailItem> LIVE_QUAIL = ModRegistries.ITEMS.register("live_quail",
            () -> new LiveQuailItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<Item> QUAIL_EGG = ModRegistries.ITEMS.register("quail_egg",
            () -> new QuailEggItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> RAW_QUAIL = ModRegistries.ITEMS.registerSimpleItem("raw_quail",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).build()));
    public static final DeferredItem<Item> ROAST_QUAIL = ModRegistries.ITEMS.registerSimpleItem("roast_quail",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(5).saturationModifier(0.7F).build()));
    /** A quail egg boiled in its shell: a quick bite. */
    public static final DeferredItem<Item> BOILED_QUAIL_EGG = ModRegistries.ITEMS.registerSimpleItem("boiled_quail_egg",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.5F).fast().build()));
    /** Boiled quail eggs pickled in brine in the Fermentation Crock. */
    public static final DeferredItem<Item> PICKLED_QUAIL_EGGS = ModRegistries.ITEMS.registerSimpleItem("pickled_quail_eggs",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.7F).build()));
    /** Boiled quail eggs halved and filled with their yolks, mashed with parsley. */
    public static final DeferredItem<Item> DEVILLED_QUAIL_EGGS = ModRegistries.ITEMS.registerSimpleItem("devilled_quail_eggs",
            new Item.Properties().stacksTo(16).food(new FoodProperties.Builder().nutrition(7).saturationModifier(0.8F).build()));
    /** A roast quail with rosemary and thyme, on a bed of herbs. */
    public static final DeferredItem<Item> HERB_ROASTED_QUAIL = ModRegistries.ITEMS.registerSimpleItem("herb_roasted_quail",
            new Item.Properties().stacksTo(16).food(new FoodProperties.Builder().nutrition(10).saturationModifier(0.9F).build()));

    // --- Tags

    /** What quail eat, breed on and follow, and what fills a cage's feeder: seeds. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("quail_food"));
    /** Biomes quail live wild in. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_quail"));

    /** The cage, in the creative tab after the Incubator. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(QUAIL_CAGE_ITEM);
    /** The live quail, the eggs, the meat and what's made of them, with the other birds' food. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(LIVE_QUAIL, QUAIL_EGG, BOILED_QUAIL_EGG, PICKLED_QUAIL_EGGS,
            DEVILLED_QUAIL_EGGS, RAW_QUAIL, ROAST_QUAIL, HERB_ROASTED_QUAIL);

    private Quails() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) ->
                event.put(ENTITY.get(), QuailEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        modEventBus.addListener(Quails::registerCapabilities);
    }

    /** Hoppers and pipes fill a cage's feeder with seeds and take its eggs. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, QUAIL_CAGE_BLOCK_ENTITY.get(), (cage, side) -> cage.getItemHandler());
    }
}
