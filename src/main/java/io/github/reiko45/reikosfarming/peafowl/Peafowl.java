package io.github.reiko45.reikosfarming.peafowl;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Peafowl: showy birds kept for their looks, and for the long, eyed feathers of the peacock's train.
 *
 * <ul>
 *   <li>Peafowl ({@link PeafowlEntity}) live wild in jungles, Indian blue, green or now and then white, and breed on seeds and corn.
 *       A peacock carries a train of long eyed feathers behind him; a peahen is a plainer brown, green or white bird.</li>
 *   <li>Now and then, and far more often with a peahen about or when he's in love, a peacock raises his train in a great shimmering
 *       fan, rattles it and turns slowly to show it off, calling loudly. Peahens nearby turn to watch.</li>
 *   <li>A peacock drops one of his train feathers every so often ({@code peacockFeatherTime}): a Peacock Feather, or a White
 *       Peacock Feather from a white bird. A peahen drops a plain feather. Like other farm animals they get hungry, have moods and
 *       can fall sick (see {@code AnimalCare}): a happy bird drops more, a sick one none.</li>
 *   <li>At dusk they fly up to roost on a fence, a wall or in a tree, like guinea fowl.</li>
 *   <li>Feathers make hat plumes ({@link HatPlumes}): craft one with a hat, and it stands up from the band for all to see. Five
 *       train feathers and a stick make a Peacock Fan ({@link PeacockFanItem}), to fan an oven's fire hotter or just to flourish.</li>
 * </ul>
 */
public final class Peafowl {
    /** The peacock's loud "may-awe" call, the rattle of a shaken train, the hurt squawk and the dying one, drawn up for this mod. */
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> PEAFOWL_AMBIENT = sound("entity.peafowl.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> PEAFOWL_RATTLE = sound("entity.peafowl.rattle");
    public static final DeferredHolder<SoundEvent, SoundEvent> PEAFOWL_HURT = sound("entity.peafowl.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> PEAFOWL_DEATH = sound("entity.peafowl.death");
    /** The swish of a fan. */
    public static final DeferredHolder<SoundEvent, SoundEvent> FAN_SWISH = sound("item.peacock_fan.swish");

    public static final DeferredHolder<EntityType<?>, EntityType<PeafowlEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("peafowl", () -> EntityType.Builder.of(PeafowlEntity::new, MobCategory.CREATURE)
                    .sized(0.7F, 1.2F)
                    .eyeHeight(1.1F)
                    .clientTrackingRange(10)
                    .build("peafowl"));

    /** An Indian blue peacock's blue neck and his green-gold train. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("peafowl_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x1C4FA6, 0x4E9A3C, new Item.Properties()));

    /** One long feather from a peacock's train, green and bronze with a blue eye at its tip. */
    public static final DeferredItem<Item> PEACOCK_FEATHER = ModRegistries.ITEMS.register("peacock_feather",
            () -> new PlumeFeatherItem(new Item.Properties()));
    /** A white peacock's: all white, the eye just a shadow. */
    public static final DeferredItem<Item> WHITE_PEACOCK_FEATHER = ModRegistries.ITEMS.register("white_peacock_feather",
            () -> new PlumeFeatherItem(new Item.Properties()));
    public static final DeferredItem<PeacockFanItem> PEACOCK_FAN = ModRegistries.ITEMS.register("peacock_fan",
            () -> new PeacockFanItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<PeacockFanItem> WHITE_PEACOCK_FAN = ModRegistries.ITEMS.register("white_peacock_fan",
            () -> new PeacockFanItem(new Item.Properties().stacksTo(1)));

    /** The feather standing up from a hat's band. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Holder<Item>>> PLUME =
            ModRegistries.DATA_COMPONENTS.registerComponentType("plume",
                    builder -> builder.persistent(BuiltInRegistries.ITEM.holderByNameCodec())
                            .networkSynchronized(ByteBufCodecs.holderRegistry(Registries.ITEM)));
    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<HatPlumeRecipe>> HAT_PLUME =
            ModRegistries.RECIPE_SERIALIZERS.register("hat_plume", () -> new SimpleCraftingRecipeSerializer<>(HatPlumeRecipe::new));

    /** What peafowl eat, breed on and follow: seeds and corn. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("peafowl_food"));
    /** Biomes peafowl live wild in: jungles. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_peafowl"));
    /** What peafowl roost on at night: fences, walls and leaves. */
    public static final TagKey<Block> PERCHES = BlockTags.create(ReikosFarming.id("peafowl_perches"));
    /** Feathers that make a hat plume: peacock feathers, plain feathers, an ostrich's plumes. */
    public static final TagKey<Item> PLUMES = ItemTags.create(ReikosFarming.id("hat_plumes"));
    /** Hats and helmets that take a plume. */
    public static final TagKey<Item> PLUMED_HATS = ItemTags.create(ReikosFarming.id("plumed_hats"));

    /** The spawn egg goes with the other animals'; the feathers and fans with the goods. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(PEACOCK_FEATHER, WHITE_PEACOCK_FEATHER, PEACOCK_FAN,
            WHITE_PEACOCK_FAN);

    private Peafowl() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) ->
                event.put(ENTITY.get(), PeafowlEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
    }

    public static int featherTime() {
        return Config.SPEC.isLoaded() ? Config.PEACOCK_FEATHER_TIME.get() : Config.PEACOCK_FEATHER_TIME.getDefault();
    }

    /** How much heat fanning adds, as a share (0 to 0.5) of all an oven holds. */
    public static float fanHeat() {
        return (Config.SPEC.isLoaded() ? Config.FAN_HEAT.get() : Config.FAN_HEAT.getDefault()) / 100.0F;
    }
}
