package io.github.reiko45.reikosfarming.ferret;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.mini.MiniAnimals;
import io.github.reiko45.reikosfarming.mini.WickerCarrierItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Working ferrets: long, lithe hunters that clear rabbits out of the fields and mice out of the barns.
 *
 * <ul>
 *   <li>A few ferrets ({@link FerretEntity}) live wild in woods and meadows, in sable, cinnamon, silver or (now and then)
 *       albino coats; a wandering trader sometimes has one for sale in a Ferret Box. Tame a wild one with raw meat or an egg
 *       (one in three takes to you).</li>
 *   <li>Like the Farm Dog, a tame ferret is told by a right-click to stay (it curls up asleep), to follow you, or to work where
 *       it stands; sneak and right-click it to hear how its hunting has gone.</li>
 *   <li>A working ferret hunts the field {@code ferretRadius} blocks round its spot: it catches the mice there and the wild
 *       rabbits (never ones kept at a Rabbit Hutch, penned, on a lead or named), and no mouse moves in at a food store in its
 *       field (see {@link io.github.reiko45.reikosfarming.mice.Mice}). After a catch it does a little war dance.</li>
 *   <li>A Ferret Box carries your ferret about: use it on the ferret to put it in, and on the ground to let it out, and it sets
 *       to work where you let it out.</li>
 * </ul>
 */
public final class Ferrets {
    /** The emeralds a wandering trader asks for a ferret in a Ferret Box. */
    public static final int TRADER_PRICE = 6;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A ferret's happy chuckle, the "dook". */
    public static final DeferredHolder<SoundEvent, SoundEvent> FERRET_AMBIENT = sound("entity.ferret.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> FERRET_HURT = sound("entity.ferret.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> FERRET_DEATH = sound("entity.ferret.death");

    public static final DeferredHolder<EntityType<?>, EntityType<FerretEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("ferret", () -> EntityType.Builder.of(FerretEntity::new, MobCategory.CREATURE)
                    .sized(0.45F, 0.4F)
                    .eyeHeight(0.32F)
                    .clientTrackingRange(8)
                    .build("ferret"));

    /** A sable ferret's dark coat and cream mask. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("ferret_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x4E3A2C, 0xEADFC8, new Item.Properties()));
    /** A small wooden box with air holes and a strap, to carry a ferret out to work in. */
    public static final DeferredItem<FerretBoxItem> FERRET_BOX = ModRegistries.ITEMS.register("ferret_box",
            () -> new FerretBoxItem(new Item.Properties().stacksTo(1)));

    /** The spawn egg, after the barn owl's. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    /** The Ferret Box, after the Wicker Carrier. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(FERRET_BOX);

    /** What ferrets eat, breed on, heal on and are tamed with: raw meat and eggs. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("ferret_food"));
    /** Biomes ferrets live wild in. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_ferrets"));

    private Ferrets() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), FerretEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        NeoForge.EVENT_BUS.addListener(Ferrets::onWandererTrades);
    }

    /** Now and then a wandering trader has a ferret in a Ferret Box for sale. */
    private static void onWandererTrades(WandererTradesEvent event) {
        event.getRareTrades().add(new BasicItemListing(TRADER_PRICE, boxed(), 1, 1));
    }

    /** A Ferret Box with a new ferret in it, as a wandering trader sells one: it's yours once you let it out. */
    public static ItemStack boxed() {
        ItemStack box = new ItemStack(FERRET_BOX.get());
        box.set(MiniAnimals.CARRIED_ANIMAL.get(), WickerCarrierItem.holding(ENTITY.get()).get(MiniAnimals.CARRIED_ANIMAL.get()));
        return box;
    }

    // --- Who keeps mice away

    /** The working ferrets whose fields take in {@code pos}. */
    public static List<FerretEntity> workingOver(Level level, BlockPos pos) {
        double reach = fieldRadius() + FerretEntity.FIELD_HEIGHT;
        Vec3 at = Vec3.atCenterOf(pos);
        return level.getEntitiesOfClass(FerretEntity.class, new AABB(pos).inflate(reach),
                ferret -> ferret.isAlive() && ferret.isWorking() && ferret.isInField(at));
    }

    /** Whether a working ferret hunts the field round {@code pos}, so no mouse moves in there and those there run off. */
    public static boolean watchesOver(Level level, BlockPos pos) {
        return !workingOver(level, pos).isEmpty();
    }

    // --- Config

    /** How far to each side of its spot a working ferret hunts. */
    public static int fieldRadius() {
        return Config.SPEC.isLoaded() ? Config.FERRET_RADIUS.get() : Config.FERRET_RADIUS.getDefault();
    }
}
