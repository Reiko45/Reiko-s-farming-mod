package io.github.reiko45.reikosfarming.alpaca;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Alpacas: small, woolly cousins of the llama, kept for the finest fiber there is, in eight natural shades.
 *
 * <ul>
 *   <li>Alpacas ({@link AlpacaEntity}) live wild in herds in meadows and on windswept hills, and eat (and breed on) wheat and hay.
 *       They hum to each other, and keep together: one that strays wanders back to its herd.</li>
 *   <li>They're herd animals through and through: a cared-for alpaca on its own is unhappy, and one with a single companion a
 *       little low; with two or more about it's content ({@link #herdMood}).</li>
 *   <li>Shears (or a Shearing Station) take two to four Alpaca Fiber from a grown alpaca, in its natural shade ({@link AlpacaShade}).
 *       The fleece grows back in {@code alpacaFleeceRegrowTime}, or at once with a hay bale by hand or a feed from a trough.</li>
 *   <li>Alpaca fiber is fine: one spins into two Alpaca Yarn, keeping its shade, and knitwear from it is warm (one more warmth a
 *       piece) and lasts twice as long, in the shade of its yarn without any dye. The Dye Vat dyes fiber and yarn, the dye taking
 *       the shade's place, and two fiber weave a Woolen Cloth.</li>
 * </ul>
 */
public final class Alpacas {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);

    // --- The animal

    public static final DeferredHolder<EntityType<?>, EntityType<AlpacaEntity>> ENTITY = ModRegistries.ENTITY_TYPES.register("alpaca",
            () -> EntityType.Builder.of(AlpacaEntity::new, MobCategory.CREATURE)
                    .sized(0.75F, 1.45F)
                    .eyeHeight(1.32F)
                    .clientTrackingRange(10)
                    .build("alpaca"));

    /** A fawn fleece and a darker face. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("alpaca_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0xD8C29E, 0x6E4E36, new Item.Properties()));

    /** Its soft hum. */
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT = SOUND_EVENTS.register("entity.alpaca.ambient",
            () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id("entity.alpaca.ambient")));
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = SOUND_EVENTS.register("entity.alpaca.hurt",
            () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id("entity.alpaca.hurt")));
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = SOUND_EVENTS.register("entity.alpaca.death",
            () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id("entity.alpaca.death")));

    // --- Fiber

    /** The natural shade of a piece of Alpaca Fiber or Alpaca Yarn, and of knitwear's yarn. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<AlpacaShade>> SHADE =
            ModRegistries.DATA_COMPONENTS.registerComponentType("alpaca_shade",
                    builder -> builder.persistent(AlpacaShade.CODEC).networkSynchronized(AlpacaShade.STREAM_CODEC));

    /** Shorn from an alpaca: fine, soft fiber in its natural shade. */
    public static final DeferredItem<ShadedFiberItem> ALPACA_FIBER = ModRegistries.ITEMS.register("alpaca_fiber",
            () -> new ShadedFiberItem(new Item.Properties()));

    /** The spawn egg, after the other animals'. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);

    // --- Tags

    /** What alpacas eat, breed on and follow: wheat and hay bales. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("alpaca_food"));
    /** Biomes alpacas live wild in: meadows and windswept hills. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_alpacas"));

    // --- Numbers

    /** The least fiber an alpaca gives (before animal care adds to it), and how many more it may give. */
    public static final int MIN_FIBER = 2;
    public static final int EXTRA_FIBER = 2;
    /** How much Alpaca Yarn one Alpaca Fiber spins into: it's that fine. */
    public static final int YARN_PER_FIBER = 2;
    /** How many Alpaca Fiber weave into a Woolen Cloth. */
    public static final int FIBER_PER_CLOTH = 2;
    /** How far round an alpaca looks for its herd, for its mood. */
    public static final double HERD_RANGE = 12.0;
    /** How a cared-for alpaca's mood is moved by being on its own, or with only one other. */
    public static final float MOOD_ALONE = -20.0F;
    public static final float MOOD_PAIR = -5.0F;
    /** The chance a cria of parents in two shades has a shade between them, when they have one. */
    public static final float BLEND_CHANCE = 0.25F;

    private Alpacas() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), AlpacaEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
    }

    // --- Fiber

    /** {@code count} Alpaca Fiber in {@code shade}. */
    public static ItemStack fiberFrom(AlpacaShade shade, int count) {
        ItemStack fiber = new ItemStack(ALPACA_FIBER.get(), count);
        fiber.set(SHADE.get(), shade);
        return fiber;
    }

    /** The natural shade of {@code stack}, or null if it has none (or has been dyed). */
    @Nullable
    public static AlpacaShade shadeOf(ItemStack stack) {
        return stack.get(SHADE.get());
    }

    /**
     * The colour {@code stack} shows in, as {@code 0xRRGGBB}: its dye, else its natural shade, else white. For Alpaca Fiber and
     * Yarn.
     */
    public static int colorOf(ItemStack stack) {
        DyeColor dyed = Dyeing.colorOf(stack);
        if (dyed != null) {
            return dyed.getTextureDiffuseColor() & 0xFFFFFF;
        }
        AlpacaShade shade = shadeOf(stack);
        return (shade == null ? AlpacaShade.WHITE : shade).color();
    }

    // --- The herd

    /** How many other grown or young alpacas are within {@value #HERD_RANGE} blocks of {@code alpaca}. */
    public static int companions(AlpacaEntity alpaca) {
        return alpaca.level().getEntitiesOfClass(AlpacaEntity.class, alpaca.getBoundingBox().inflate(HERD_RANGE),
                other -> other != alpaca && other.isAlive()).size();
    }

    /**
     * How {@code animal}'s company moves its mood, if it's an alpaca: {@value #MOOD_ALONE} on its own, {@value #MOOD_PAIR} with
     * only one other (a Paco-Vicuña is content with one), nothing with two or more about, or with a capybara for company. 0 for
     * any other animal.
     */
    public static float herdMood(Animal animal) {
        if (!(animal instanceof AlpacaEntity alpaca) || io.github.reiko45.reikosfarming.capybara.Capybaras.keepsCompany(alpaca)) {
            return 0.0F;
        }
        int others = companions(alpaca);
        return others == 0 ? MOOD_ALONE : others == 1 && !Breeds.contentInAPair(alpaca) ? MOOD_PAIR : 0.0F;
    }

    // --- Config

    public static int fleeceRegrowTime() {
        return Config.SPEC.isLoaded() ? Config.ALPACA_FLEECE_REGROW_TIME.get() : Config.ALPACA_FLEECE_REGROW_TIME.getDefault();
    }
}
