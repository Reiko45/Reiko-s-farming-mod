package io.github.reiko45.reikosfarming.ape;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Gorillas, chimpanzees and orangutans, and their little cousins the ring-tailed lemurs.
 *
 * <ul>
 *   <li>{@link GorillaEntity Gorillas} live in families round a silverback, who beats his chest at anyone who comes too near, and keeps
 *       wolves and big cats away.</li>
 *   <li>{@link ChimpanzeeEntity Chimpanzees} fish for termites with a stick, and groom each other, and the farm's animals.</li>
 *   <li>{@link OrangutanEntity Orangutans} hold a leaf over their heads in the rain, and copy you when you harvest.</li>
 *   <li>{@link LemurEntity Ring-tailed lemurs} sit in the morning sun, have stink fights, pollinate crops and warn of trouble.</li>
 *   <li>All of them are wild. Fed by hand, a troop may come to trust people ({@code apeTrustChance}). The great apes sleep in
 *       {@linkplain ApeNestBlock leaf nests} they make each evening.</li>
 * </ul>
 */
public final class Apes {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A silverback beating his chest: a quick, hollow drumming. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CHEST_BEAT = sound("entity.gorilla.chest_beat");
    public static final DeferredHolder<SoundEvent, SoundEvent> GORILLA_GRUNT = sound("entity.gorilla.grunt");
    public static final DeferredHolder<SoundEvent, SoundEvent> GORILLA_ROAR = sound("entity.gorilla.roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> GORILLA_HURT = sound("entity.gorilla.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> GORILLA_DEATH = sound("entity.gorilla.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIMP_HOOT = sound("entity.chimpanzee.hoot");
    /** A troop at dawn: hoots that come quicker and quicker, and end in a scream. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIMP_PANT_HOOT = sound("entity.chimpanzee.pant_hoot");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIMP_SCREAM = sound("entity.chimpanzee.scream");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIMP_HURT = sound("entity.chimpanzee.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIMP_DEATH = sound("entity.chimpanzee.death");
    /** An orangutan's kiss-squeak. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ORANGUTAN_SQUEAK = sound("entity.orangutan.squeak");
    /** A grown male's long call: a string of deep, bubbling groans. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ORANGUTAN_LONG_CALL = sound("entity.orangutan.long_call");
    public static final DeferredHolder<SoundEvent, SoundEvent> ORANGUTAN_HURT = sound("entity.orangutan.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> ORANGUTAN_DEATH = sound("entity.orangutan.death");
    /** A lemur's mew to the rest of the troop, and its alarm: a string of yaps. */
    public static final DeferredHolder<SoundEvent, SoundEvent> LEMUR_CALL = sound("entity.lemur.call");
    public static final DeferredHolder<SoundEvent, SoundEvent> LEMUR_YAP = sound("entity.lemur.yap");
    public static final DeferredHolder<SoundEvent, SoundEvent> LEMUR_HURT = sound("entity.lemur.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> LEMUR_DEATH = sound("entity.lemur.death");

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<GorillaEntity>> GORILLA =
            ModRegistries.ENTITY_TYPES.register("gorilla", () -> EntityType.Builder.of(GorillaEntity::new, MobCategory.CREATURE)
                    .sized(1.1F, 1.35F)
                    .eyeHeight(1.15F)
                    .passengerAttachments(1.0F)
                    .clientTrackingRange(10)
                    .build("gorilla"));
    public static final DeferredHolder<EntityType<?>, EntityType<ChimpanzeeEntity>> CHIMPANZEE =
            ModRegistries.ENTITY_TYPES.register("chimpanzee", () -> EntityType.Builder.of(ChimpanzeeEntity::new, MobCategory.CREATURE)
                    .sized(0.7F, 0.95F)
                    .eyeHeight(0.8F)
                    .passengerAttachments(0.72F)
                    .clientTrackingRange(10)
                    .build("chimpanzee"));
    public static final DeferredHolder<EntityType<?>, EntityType<OrangutanEntity>> ORANGUTAN =
            ModRegistries.ENTITY_TYPES.register("orangutan", () -> EntityType.Builder.of(OrangutanEntity::new, MobCategory.CREATURE)
                    .sized(0.8F, 1.05F)
                    .eyeHeight(0.9F)
                    .passengerAttachments(0.78F)
                    .clientTrackingRange(10)
                    .build("orangutan"));
    public static final DeferredHolder<EntityType<?>, EntityType<LemurEntity>> LEMUR =
            ModRegistries.ENTITY_TYPES.register("ring_tailed_lemur", () -> EntityType.Builder.of(LemurEntity::new, MobCategory.CREATURE)
                    .sized(0.45F, 0.6F)
                    .eyeHeight(0.45F)
                    .passengerAttachments(0.4F)
                    .clientTrackingRange(10)
                    .build("ring_tailed_lemur"));

    /** A silverback's black coat and silver back. */
    public static final DeferredItem<DeferredSpawnEggItem> GORILLA_SPAWN_EGG = ModRegistries.ITEMS.register("gorilla_spawn_egg",
            () -> new DeferredSpawnEggItem(GORILLA, 0x26242A, 0xB4B8BE, new Item.Properties()));
    /** A chimpanzee's black coat and bare face. */
    public static final DeferredItem<DeferredSpawnEggItem> CHIMPANZEE_SPAWN_EGG = ModRegistries.ITEMS.register("chimpanzee_spawn_egg",
            () -> new DeferredSpawnEggItem(CHIMPANZEE, 0x2B2523, 0xD9A47E, new Item.Properties()));
    /** An orangutan's red coat and grey face. */
    public static final DeferredItem<DeferredSpawnEggItem> ORANGUTAN_SPAWN_EGG = ModRegistries.ITEMS.register("orangutan_spawn_egg",
            () -> new DeferredSpawnEggItem(ORANGUTAN, 0xB4501C, 0x5A4C4A, new Item.Properties()));
    /** A lemur's grey coat and orange eyes. */
    public static final DeferredItem<DeferredSpawnEggItem> LEMUR_SPAWN_EGG = ModRegistries.ITEMS.register("ring_tailed_lemur_spawn_egg",
            () -> new DeferredSpawnEggItem(LEMUR, 0x9A9592, 0x1B1819, new Item.Properties()));
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS =
            List.of(GORILLA_SPAWN_EGG, CHIMPANZEE_SPAWN_EGG, ORANGUTAN_SPAWN_EGG, LEMUR_SPAWN_EGG);

    // --- Their nests

    public static final DeferredBlock<ApeNestBlock> NEST = ModRegistries.BLOCKS.register("ape_nest",
            () -> new ApeNestBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PLANT)
                    .strength(0.3F)
                    .sound(SoundType.AZALEA_LEAVES)
                    .randomTicks()
                    .noOcclusion()
                    .ignitedByLava()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> NEST_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(NEST);

    // --- Tags

    /** What each eats, is won over with and breeds on. */
    public static final TagKey<Item> GORILLA_FOOD = ItemTags.create(ReikosFarming.id("gorilla_food"));
    public static final TagKey<Item> CHIMPANZEE_FOOD = ItemTags.create(ReikosFarming.id("chimpanzee_food"));
    public static final TagKey<Item> ORANGUTAN_FOOD = ItemTags.create(ReikosFarming.id("orangutan_food"));
    public static final TagKey<Item> LEMUR_FOOD = ItemTags.create(ReikosFarming.id("lemur_food"));
    /** What a silverback sees off. */
    public static final TagKey<EntityType<?>> GORILLAS_SEE_OFF = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("gorillas_see_off"));
    /** The ground apes make their nests on. */
    public static final TagKey<Block> NESTS_ON = BlockTags.create(ReikosFarming.id("apes_nest_on"));
    /** What may come up where a nest has rotted away. */
    public static final TagKey<Block> NEST_SPROUTS = BlockTags.create(ReikosFarming.id("ape_nest_sprouts"));
    /** Biomes they live wild in. */
    public static final TagKey<Biome> GORILLAS_SPAWN_IN = biomes("spawns_gorillas");
    public static final TagKey<Biome> CHIMPANZEES_SPAWN_IN = biomes("spawns_chimpanzees");
    public static final TagKey<Biome> ORANGUTANS_SPAWN_IN = biomes("spawns_orangutans");
    public static final TagKey<Biome> LEMURS_SPAWN_IN = biomes("spawns_lemurs");

    private Apes() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static TagKey<Biome> biomes(String name) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id(name));
    }

    // --- Config

    public static double trustChance() {
        return Config.SPEC.isLoaded() ? Config.APE_TRUST_CHANCE.get() : Config.APE_TRUST_CHANCE.getDefault();
    }

    public static boolean gorillasCharge() {
        return Config.SPEC.isLoaded() ? Config.GORILLAS_CHARGE.get() : Config.GORILLAS_CHARGE.getDefault();
    }

    public static int silverbackGuardRadius() {
        return Config.SPEC.isLoaded() ? Config.SILVERBACK_GUARD_RADIUS.get() : Config.SILVERBACK_GUARD_RADIUS.getDefault();
    }

    public static boolean buildNests() {
        return Config.SPEC.isLoaded() ? Config.APES_BUILD_NESTS.get() : Config.APES_BUILD_NESTS.getDefault();
    }

    public static double nestSproutChance() {
        return Config.SPEC.isLoaded() ? Config.APE_NEST_SPROUT_CHANCE.get() : Config.APE_NEST_SPROUT_CHANCE.getDefault();
    }

    public static int orangutanCopies() {
        return Config.SPEC.isLoaded() ? Config.ORANGUTAN_COPIES.get() : Config.ORANGUTAN_COPIES.getDefault();
    }

    public static int lemurPollinationRadius() {
        return Config.SPEC.isLoaded() ? Config.LEMUR_POLLINATION_RADIUS.get() : Config.LEMUR_POLLINATION_RADIUS.getDefault();
    }

    // --- What they do for a farm

    /** Whether a lemur that's out and about pollinates the crop at {@code pos}. */
    public static boolean isPollinated(ServerLevel level, BlockPos pos) {
        int radius = lemurPollinationRadius();
        return radius > 0 && !level.isNight() && !level.getEntitiesOfClass(LemurEntity.class, new AABB(pos).inflate(radius), LemurEntity::isPollinating).isEmpty();
    }

    /** Somebody has harvested a ripe crop by hand at {@code pos}: orangutans may be watching. */
    private static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level && RightClickHarvest.isRipeHarvestableCrop(event.getState())) {
            OrangutanEntity.watch(level, event.getPos(), event.getPlayer());
        }
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(GORILLA.get(), GorillaEntity.createAttributes().build());
            event.put(CHIMPANZEE.get(), ChimpanzeeEntity.createAttributes().build());
            event.put(ORANGUTAN.get(), OrangutanEntity.createAttributes().build());
            event.put(LEMUR.get(), LemurEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            for (EntityType<? extends Animal> type : List.of(GORILLA.get(), CHIMPANZEE.get(), ORANGUTAN.get(), LEMUR.get())) {
                event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Apes::onBlockBreak);
    }
}
