package io.github.reiko45.reikosfarming.elk;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.deer.AntlerMountBlock;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.reindeer.ReindeerEntity;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Elk and moose: the big deer of the northern woods, farmed (as the fallow deer are) for venison, antlers and hides.
 *
 * <ul>
 *   <li>Elk ({@link ElkEntity}) roam the taiga and mountain meadows in herds. A wild elk is wary, keeps away from anyone without
 *       food for it in hand, and leaps an ordinary fence (it takes a Game Fence to keep one); fed apples, carrots, berries or
 *       wheat by hand, it may come to trust you ({@code deerTameChance}), and only trusting elk breed. When one is hurt the
 *       herd round it bolts. Bulls bugle in the rut, a long whistle heard far off.</li>
 *   <li>Moose ({@link MooseEntity}) live alone in the taiga, the snowy taiga and the swamps. A moose doesn't run from you, but
 *       a wild one charges whoever hurts it, and a cow anyone who comes close to her calf ({@code mooseCharge}). It eats
 *       leaves, lily pads, apples, berries and willow, and is won over by hand like an elk. It wades into water now and then to
 *       browse the water plants, which feeds it and cheers it up, and it loves the cold. One in fifty is white.</li>
 *   <li>Bulls of both grow antlers every year, as fallow bucks do ({@code antlerYear}), and shed them: two Elk Antlers, long
 *       and branching, or two Moose Antlers, broad flat paddles. Both go wherever Shed Antlers do (Antler Handles, the Antler
 *       Chandelier, bone meal in the Grain Mill), and two on a slab make an Elk or a Moose Antler Mount for the wall.</li>
 *   <li>An elk gives Raw Venison and a Raw Hide; a moose more venison and two Raw Hides, it's so big.</li>
 * </ul>
 */
public final class ElkMoose {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> ELK_AMBIENT = sound("entity.elk.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> ELK_BUGLE = sound("entity.elk.bugle");
    public static final DeferredHolder<SoundEvent, SoundEvent> ELK_HURT = sound("entity.elk.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> ELK_DEATH = sound("entity.elk.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> MOOSE_AMBIENT = sound("entity.moose.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> MOOSE_GRUNT = sound("entity.moose.grunt");
    public static final DeferredHolder<SoundEvent, SoundEvent> MOOSE_HURT = sound("entity.moose.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> MOOSE_DEATH = sound("entity.moose.death");

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<ElkEntity>> ELK =
            ModRegistries.ENTITY_TYPES.register("elk", () -> EntityType.Builder.of(ElkEntity::new, MobCategory.CREATURE)
                    .sized(1.1F, 1.75F)
                    .eyeHeight(1.65F)
                    .clientTrackingRange(10)
                    .build("elk"));
    public static final DeferredHolder<EntityType<?>, EntityType<MooseEntity>> MOOSE =
            ModRegistries.ENTITY_TYPES.register("moose", () -> EntityType.Builder.of(MooseEntity::new, MobCategory.CREATURE)
                    .sized(1.35F, 2.2F)
                    .eyeHeight(2.05F)
                    .clientTrackingRange(10)
                    .build("moose"));

    /** An elk's tawny coat and dark brown mane. */
    public static final DeferredItem<DeferredSpawnEggItem> ELK_SPAWN_EGG = ModRegistries.ITEMS.register("elk_spawn_egg",
            () -> new DeferredSpawnEggItem(ELK, 0xA87E52, 0x4A3222, new Item.Properties()));
    /** A moose's dark brown coat and pale grey legs. */
    public static final DeferredItem<DeferredSpawnEggItem> MOOSE_SPAWN_EGG = ModRegistries.ITEMS.register("moose_spawn_egg",
            () -> new DeferredSpawnEggItem(MOOSE, 0x3A2A1E, 0xA89A86, new Item.Properties()));

    // --- Antlers

    /** One of a bull elk's antlers, shed at the end of his year: a long curving beam with six points. */
    public static final DeferredItem<Item> ELK_ANTLER = ModRegistries.ITEMS.registerSimpleItem("elk_antler", new Item.Properties());
    /** One of a bull moose's antlers, shed at the end of his year: a broad flat paddle edged with points. */
    public static final DeferredItem<Item> MOOSE_ANTLER = ModRegistries.ITEMS.registerSimpleItem("moose_antler", new Item.Properties());

    /** A pair of elk antlers on a carved oak shield, for the wall. */
    public static final DeferredBlock<AntlerMountBlock> ELK_ANTLER_MOUNT = ModRegistries.BLOCKS.register("elk_antler_mount",
            () -> new AntlerMountBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(1.0F)
                    .sound(SoundType.WOOD)
                    .noCollission()
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> ELK_ANTLER_MOUNT_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(ELK_ANTLER_MOUNT);
    /** A pair of moose antlers on a carved oak shield, for the wall: the broadest trophy there is. */
    public static final DeferredBlock<AntlerMountBlock> MOOSE_ANTLER_MOUNT = ModRegistries.BLOCKS.register("moose_antler_mount",
            () -> new AntlerMountBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(1.0F)
                    .sound(SoundType.WOOD)
                    .noCollission()
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> MOOSE_ANTLER_MOUNT_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(MOOSE_ANTLER_MOUNT);

    /** The spawn eggs, after the fallow deer's. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(ELK_SPAWN_EGG, MOOSE_SPAWN_EGG);
    /** The antlers, after the reindeer's. */
    public static final List<DeferredItem<? extends Item>> ANTLERS = List.of(ELK_ANTLER, MOOSE_ANTLER);
    /** The mounts, after the Antler Mount. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(ELK_ANTLER_MOUNT_ITEM, MOOSE_ANTLER_MOUNT_ITEM);

    // --- Tags

    /** What elk eat, breed on, follow and are won over with: what fallow deer eat (apples, carrots, berries), and wheat. */
    public static final TagKey<Item> ELK_FOOD = ItemTags.create(ReikosFarming.id("elk_food"));
    /** What moose eat, breed on, follow and are won over with: leaves, lily pads, apples, berries and willow. */
    public static final TagKey<Item> MOOSE_FOOD = ItemTags.create(ReikosFarming.id("moose_food"));
    /** The antlers a plain Antler Mount is made of: a fallow deer's Shed Antlers and Reindeer Antlers. */
    public static final TagKey<Item> MOUNT_ANTLERS = ItemTags.create(ReikosFarming.id("antler_mount_antlers"));
    /** Biomes elk live wild in: the taiga, old growth taiga and mountain meadows. */
    public static final TagKey<Biome> ELK_SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_elk"));
    /** Biomes moose live wild in: the taiga, the snowy taiga, old growth spruce taiga and swamps. */
    public static final TagKey<Biome> MOOSE_SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_moose"));

    private ElkMoose() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(ELK.get(), ElkEntity.createAttributes().build());
            event.put(MOOSE.get(), MooseEntity.createAttributes().build());
        });
        // Both spawn on grass, snow, podzol and moss, as reindeer do.
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            event.register(ELK.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    ReindeerEntity::checkReindeerSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(MOOSE.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    ReindeerEntity::checkReindeerSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
        });
    }

    // --- Config

    /** Whether a wild moose charges whoever hurts it, or comes too close to her calf. */
    public static boolean mooseCharges() {
        return Config.SPEC.isLoaded() ? Config.MOOSE_CHARGE.get() : Config.MOOSE_CHARGE.getDefault();
    }
}
