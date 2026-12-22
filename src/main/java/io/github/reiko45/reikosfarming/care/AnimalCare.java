package io.github.reiko45.reikosfarming.care;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.buffalo.WaterBuffaloEntity;
import io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes;
import io.github.reiko45.reikosfarming.duck.DuckEntity;
import io.github.reiko45.reikosfarming.felt.SaddlePads;
import io.github.reiko45.reikosfarming.genetics.Genetics;
import io.github.reiko45.reikosfarming.grazing.RotationalGrazing;
import io.github.reiko45.reikosfarming.guinea.Ticks;
import io.github.reiko45.reikosfarming.hutch.RabbitHutches;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.pack.MillSweepBlockEntity;
import io.github.reiko45.reikosfarming.pack.MillSweeps;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.stable.Stables;
import io.github.reiko45.reikosfarming.yak.YakEntity;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Animal care: farm animals (those in {@code reikosfarming:cared_for}) get hungry, have moods and can fall sick, and
 * happy, well-fed ones give more.
 *
 * <p>Every {@value #CHECK_INTERVAL} ticks each one is looked in on:
 * <ul>
 *   <li><b>Hunger.</b> An animal empties over {@code animalHungerTime} ticks (a day). Standing on pasture (grass, podzol,
 *       mycelium or moss) it grazes and fills up again; ducks also forage while they swim. Animal Feed by hand or from a
 *       Feeding Trough is a meal, and its own food by hand a snack. A trough feeds any animal that isn't well fed.</li>
 *   <li><b>Mood</b> drifts towards how its life is going: up for being well fed, brushed with a Grooming Brush today
 *       and fed a treat today (a meal or snack from someone, or bugs for a duck), a drink from a Water Trough today,
 *       for ducks a swim today, for water buffalo a wallow today, for yaks and reindeer cold air (where it's cold enough to snow), for
 *       rabbits a Rabbit Hutch to live at, and for horses a Horse Stall; down for hunger, a yak's being somewhere hot, a cow's
 *       standing out in the sun somewhere hot (but for zebu and Watusi: {@link io.github.reiko45.reikosfarming.zebu.HeatStress}),
 *       crowding ({@code animalCrowdLimit} or more animals pressed round it), being hurt, a wound or a lame leg (see
 *       {@link io.github.reiko45.reikosfarming.vet.Injuries}), and sickness.</li>
 *   <li><b>Paddocks.</b> In a paddock behind a Pasture Gate ({@link RotationalGrazing}), fresh pasture cheers an animal up
 *       and grass grazed bare sours its mood. An animal hitched to a Mill Sweep, or a buffalo or horse pulling a plough with
 *       its share in the ground (or a horse dragging a harrow), gets hungry twice as fast.</li>
 *   <li><b>Sickness.</b> An unhappy animal may fall sick ({@code animalSicknessChance} each check): half as likely on fresh
 *       pasture, and twice as likely (content or not) with worms from grazing one paddock too long. A sick animal
 *       sneezes, moves slowly, and gives nothing: no eggs, no milk, and its wool doesn't grow back. It gets better on its
 *       own after {@code animalRecoveryTime} ticks if it isn't hungry, or at once with medicine (anything in
 *       {@code reikosfarming:animal_medicine}, like the Animal Tonic). Nothing ever dies of it.</li>
 * </ul>
 *
 * <p>A happy animal that isn't hungry gives more: hens and ducks sometimes lay two eggs (always, when very happy),
 * sheep grow one more wool (two when very happy), cows, mooshrooms and goats give silver quality milk (gold when
 * very happy), which churns into more butter and presses into cheese faster, and rabbits shed more fur and give more
 * meat and hide ({@link RabbitHutches}), llamas and yaks grow one more fiber (two when very happy), bison one more wool
 * (two when very happy), and horses, donkeys and mules run faster ({@link Stables}). A content animal gives what it would
 * in vanilla. Sneak and right-click one with an empty hand to see how it's doing (a horse: right-click
 * its Horse Stall, or brush it).
 *
 * <p>Some animals are of a breed ({@link Breeds}), which changes some of this: a Jersey's or a Nubian's milk is a step
 * richer, a Hereford or a Tamworth fills up twice as fast grazing, an Araucana, a Tamworth or a Fjord rarely falls sick,
 * crowding never upsets an Orpington, an Old Spot or a Pekin, a Fjord gets hungry half as fast, hard work makes a Clydesdale
 * no hungrier, and a Muscovy duck doesn't mind going without a swim.
 *
 * <p>Pigs are happier for a roll in the mud that day, and for a bedded Pigsty nearby
 * ({@link io.github.reiko45.reikosfarming.pigfarm.PigFarming}).
 *
 * <p>Guinea pigs are herd animals too, lonely on their own, and happier for a bedded Guinea Pig Hutch to live at
 * ({@link io.github.reiko45.reikosfarming.guineapig.GuineaPigs#moodShift}). A capybara calms the farm animals round it and keeps
 * a lone alpaca or guinea pig company; a capybara itself is happier for a soak and a scratch, and unhappy in the snow
 * ({@link io.github.reiko45.reikosfarming.capybara.Capybaras#moodShift}). An alligator is happier for a bask in the sun that day
 * and miserable in the snow, and finds its own food in the water ({@link io.github.reiko45.reikosfarming.alligator.Alligators}).
 *
 * <p>Swans graze the water plants as they glide, and a swan is happier with its mate near
 * ({@link io.github.reiko45.reikosfarming.swan.Swans#moodShift}).
 *
 * <p>Mini cows, goats and pigs ({@link io.github.reiko45.reikosfarming.mini.MiniAnimals}) get hungry half as fast, take half the
 * room in a crowd and never mind one, and are happier for being petted today. Alpacas are herd animals: on its own an alpaca
 * is unhappy, and with only one other a little low ({@link io.github.reiko45.reikosfarming.alpaca.Alpacas#herdMood}).
 *
 * <p>An animal's genes ({@link Genetics}) count too: Yield now and then gives an extra egg or wool or richer milk,
 * Hardiness keeps sickness off, and Temper lifts its mood.
 *
 * <p>All of it can be turned off ({@code animalCare}), and sickness on its own ({@code animalSickness}).
 */
public final class AnimalCare {
    // ---- tuning

    /** How often each animal is looked in on, in ticks. */
    public static final int CHECK_INTERVAL = 100;
    public static final float START_FULLNESS = 75.0F;
    public static final float START_MOOD = 55.0F;
    /** Below this an animal is hungry: it's unhappy, and gives nothing extra. */
    public static final float HUNGRY = 25.0F;
    /** At this or more it's well fed, which cheers it up. A Feeding Trough feeds animals below it. */
    public static final float WELL_FED = 60.0F;
    /** What a meal fills: Animal Feed, by hand or from a trough. */
    public static final float MEAL = 50.0F;
    /** What a snack fills: its own food by hand, or bugs for a duck. */
    public static final float SNACK = 25.0F;
    /** What grazing on pasture fills each check. */
    public static final float GRAZE = 4.0F;
    /** How far mood moves towards how the animal's life is going, each check. */
    public static final float MOOD_STEP = 2.0F;
    /** What brushing cheers it up at once, besides the day's good mood. */
    public static final float BRUSH_CHEER = 5.0F;
    /** What being hurt sours its mood at once, besides the while it stays upset. */
    public static final float HURT_SOUR = 10.0F;
    /** A day, in ticks: how long brushing and treats keep an animal cheerful. */
    public static final long DAY = 24000L;
    /** How long an animal stays upset after being hurt, in ticks. */
    public static final long HURT_MEMORY = 1200L;
    /** How long after brushing it can be brushed again, in ticks. */
    public static final long BRUSH_AGAIN = 6000L;
    /** How close other animals have to be to crowd it. */
    public static final double CROWD_REACH = 1.5;

    // How each thing moves the mood an animal drifts towards (from a middling 50).
    static final float MOOD_BASE = 50.0F;
    static final float MOOD_WELL_FED = 15.0F;
    static final float MOOD_HUNGRY = -25.0F;
    static final float MOOD_STARVING = -40.0F;
    static final float MOOD_BRUSHED = 20.0F;
    static final float MOOD_TREAT = 10.0F;
    static final float MOOD_WATERED = 10.0F;
    static final float MOOD_SWIM = 10.0F;
    static final float MOOD_NO_SWIM = -10.0F;
    static final float MOOD_COLD_AIR = 10.0F;
    static final float MOOD_HEAT = -15.0F;
    static final float MOOD_HUTCH = 10.0F;
    static final float MOOD_STALL = 10.0F;
    static final float MOOD_SADDLE_PAD = 10.0F;
    static final float MOOD_PETTED = 10.0F;
    static final float MOOD_CROWDED = -20.0F;
    static final float MOOD_HURT = -20.0F;
    static final float MOOD_SICK = -25.0F;

    /** How much slower a sick animal moves. */
    private static final ResourceLocation SICK_SLOWNESS = ReikosFarming.id("sick");
    /** How much faster a happy horse runs. */
    private static final ResourceLocation HAPPY_STRIDE = ReikosFarming.id("happy_stride");

    // ---- registry entries

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CareState>> CARE =
            ModRegistries.ATTACHMENT_TYPES.register("animal_care",
                    () -> AttachmentType.builder(CareState::new).serialize(CareState.CODEC).sync(CareState.SYNC).build());

    public static final DeferredItem<Item> GROOMING_BRUSH = ModRegistries.ITEMS.register("grooming_brush",
            () -> new CareItem(new Item.Properties().durability(128), "grooming_brush"));
    public static final DeferredItem<Item> ANIMAL_TONIC = ModRegistries.ITEMS.register("animal_tonic",
            () -> new CareItem(new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE), "animal_tonic"));
    /** The brush and the tonic, in the order they go in the creative tab. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(GROOMING_BRUSH, ANIMAL_TONIC);

    /** The animals that get hungry, have moods and can fall sick. */
    public static final TagKey<EntityType<?>> CARED_FOR = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("cared_for"));
    /** Medicine that cures a sick animal when it's used on it. The Animal Tonic is in it; other medicine can join. */
    public static final TagKey<Item> MEDICINE = ItemTags.create(ReikosFarming.id("animal_medicine"));
    /** Brushes that groom an animal. */
    public static final TagKey<Item> BRUSHES = ItemTags.create(ReikosFarming.id("animal_brushes"));
    /** What animals graze on when they stand on it. */
    public static final TagKey<Block> PASTURE = BlockTags.create(ReikosFarming.id("pasture"));

    /** What a content, happy or very happy animal gives, or a sick one doesn't. */
    public enum Produce {
        /** Sick: nothing. */
        NONE,
        /** What it would give in vanilla. */
        NORMAL,
        /** Happy: a bit more. */
        GOOD,
        /** Very happy: the most. */
        BEST
    }

    private AnimalCare() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(AnimalCare::onEntityTick);
        NeoForge.EVENT_BUS.addListener(AnimalCare::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(AnimalCare::onLivingDamage);
    }

    // ---- reading and changing an animal's state

    public static boolean enabled() {
        return Config.SPEC.isLoaded() ? Config.ANIMAL_CARE.get() : Config.ANIMAL_CARE.getDefault();
    }

    private static boolean sicknessEnabled() {
        return enabled() && (Config.SPEC.isLoaded() ? Config.ANIMAL_SICKNESS.get() : Config.ANIMAL_SICKNESS.getDefault());
    }

    /** Whether {@code entity} is a farm animal that animal care looks after. */
    public static boolean isCaredFor(Entity entity) {
        return entity instanceof Animal && entity.getType().is(CARED_FOR);
    }

    /** How {@code animal} is doing. Changing it doesn't tell the client: use the methods here. */
    public static CareState state(Animal animal) {
        return animal.getData(CARE);
    }

    /** Whether somebody looks after {@code animal}: it was fed, by hand or from a trough, watered or brushed at some time. */
    public static boolean isLookedAfter(Animal animal) {
        CareState state = state(animal);
        return state.lastTreat != CareState.NEVER || state.lastBrushed != CareState.NEVER || state.lastDrink != CareState.NEVER;
    }

    /** Whether {@code animal} is sick right now. False whenever animal care or sickness is turned off. */
    public static boolean isSick(Animal animal) {
        return sicknessEnabled() && isCaredFor(animal) && state(animal).isSick();
    }

    /** Makes {@code animal} sick, or well again. */
    public static void setSick(Animal animal, boolean sick) {
        CareState state = state(animal);
        if (state.sick != sick) {
            state.sick = sick;
            state.sickSince = sick ? animal.level().getGameTime() : CareState.NEVER;
            updateSlowness(animal, state);
            updateStride(animal);
            changed(animal, state);
        }
    }

    /** Cures {@code animal} of sickness and cheers it up a little. Returns whether it was sick. */
    public static boolean cure(Animal animal) {
        if (!isSick(animal)) {
            return false;
        }
        setSick(animal, false);
        CareState state = state(animal);
        state.setMood(state.mood + BRUSH_CHEER);
        changed(animal, state);
        return true;
    }

    /** Sets how full {@code animal} is, from 0 (starving) to {@value CareState#MAX}. */
    public static void setFullness(Animal animal, float fullness) {
        CareState state = state(animal);
        state.setFullness(fullness);
        changed(animal, state);
    }

    /** Sets {@code animal}'s mood, from 0 (miserable) to {@value CareState#MAX}. */
    public static void setMood(Animal animal, float mood) {
        CareState state = state(animal);
        state.setMood(mood);
        changed(animal, state);
    }

    /** Whether {@code animal} was brushed within the last day. */
    public static boolean brushedToday(Animal animal) {
        return animal.level().getGameTime() - state(animal).lastBrushed < DAY;
    }

    /** Whether {@code animal} was fed a meal or snack by someone (or found bugs, for a duck) within the last day. */
    public static boolean hadATreatToday(Animal animal) {
        return animal.level().getGameTime() - state(animal).lastTreat < DAY;
    }

    /** Whether {@code animal} had a drink from a Water Trough within the last day. */
    public static boolean hadADrinkToday(Animal animal) {
        return animal.level().getGameTime() - state(animal).lastDrink < DAY;
    }

    /** Whether a Water Trough would water {@code animal}: it's a farm animal that hasn't had a drink today. */
    public static boolean wantsADrink(Animal animal) {
        return enabled() && isCaredFor(animal) && !hadADrinkToday(animal);
    }

    /** {@code animal} has a drink from a Water Trough: it's happier for the rest of the day. */
    public static void drink(Animal animal) {
        if (!enabled() || !isCaredFor(animal)) {
            return;
        }
        CareState state = state(animal);
        state.lastDrink = animal.level().getGameTime();
        changed(animal, state);
    }

    /** Whether a Feeding Trough would feed {@code animal}: it isn't well fed. */
    public static boolean wantsFeeding(Animal animal) {
        return enabled() && isCaredFor(animal) && !animal.isBaby() && state(animal).fullness < WELL_FED;
    }

    /**
     * Fills {@code animal} up by {@code amount} from its usual food, like a Horse Stall's manger: not a treat, just a
     * meal.
     */
    public static void eat(Animal animal, float amount) {
        if (!enabled() || !isCaredFor(animal)) {
            return;
        }
        CareState state = state(animal);
        state.setFullness(state.fullness + amount);
        changed(animal, state);
    }

    /**
     * Brushes {@code animal} without anyone holding the brush, like a Horse Stall's brush does, if it wasn't brushed within
     * the last {@code notWithin} ticks: it stays happier all day. Returns whether it was brushed.
     */
    public static boolean groom(ServerLevel level, Animal animal, long notWithin) {
        if (!enabled() || !isCaredFor(animal)) {
            return false;
        }
        CareState state = state(animal);
        long now = level.getGameTime();
        if (now - state.lastBrushed < notWithin) {
            return false;
        }
        state.lastBrushed = now;
        state.setMood(state.mood + BRUSH_CHEER);
        level.playSound(null, animal.getX(), animal.getY(), animal.getZ(), SoundEvents.BRUSH_GENERIC, SoundSource.NEUTRAL, 0.8F, 1.2F);
        puff(level, animal, ParticleTypes.HAPPY_VILLAGER, 5);
        changed(animal, state);
        return true;
    }

    /** Feeds {@code animal} a meal or snack from someone: it fills up by {@code amount}, and it counts as a treat. */
    public static void feed(Animal animal, float amount) {
        if (!enabled() || !isCaredFor(animal)) {
            return;
        }
        CareState state = state(animal);
        state.setFullness(state.fullness + amount);
        state.lastTreat = animal.level().getGameTime();
        changed(animal, state);
    }

    /** A snack, like a duck's bugs. */
    public static void snack(Animal animal) {
        feed(animal, SNACK);
    }

    /** What {@code animal} gives right now (see the class notes). Animals animal care doesn't look after give the usual. */
    public static Produce produce(Animal animal) {
        if (!enabled() || !isCaredFor(animal)) {
            return Produce.NORMAL;
        }
        CareState state = state(animal);
        if (isSick(animal)) {
            return Produce.NONE;
        }
        if (state.fullness < HUNGRY || animal.isBaby()) {
            return Produce.NORMAL;
        }
        return switch (state.moodLevel()) {
            case VERY_HAPPY -> Produce.BEST;
            case HAPPY -> Produce.GOOD;
            default -> Produce.NORMAL;
        };
    }

    /**
     * How many eggs a hen or duck lays this time: none when sick, sometimes two when happy, two when very happy, and now and
     * then one more for a hen bred for Yield ({@link Genetics}).
     */
    public static int eggsToLay(Animal layer) {
        int eggs = switch (produce(layer)) {
            case NONE -> 0;
            case NORMAL -> 1;
            case GOOD -> layer.getRandom().nextBoolean() ? 2 : 1;
            case BEST -> 2;
        };
        return eggs > 0 ? eggs + Genetics.extraYield(layer) : 0;
    }

    /** How many more wool a sheep (or fiber a llama) gives when it's sheared: more when it's happy, or bred for Yield. */
    public static int extraWool(Animal sheep) {
        Produce produce = produce(sheep);
        int extra = switch (produce) {
            case GOOD -> 1;
            case BEST -> 2;
            default -> 0;
        };
        return produce == Produce.NONE ? 0 : extra + Genetics.extraYield(sheep);
    }

    /**
     * The quality of the milk {@code animal} gives, or null for plain milk. A Jersey's is a step richer, and a cow bred for
     * Yield's now and then a step richer again.
     */
    @Nullable
    public static Quality milkQuality(Animal animal) {
        Produce produce = produce(animal);
        Quality quality = switch (produce) {
            case GOOD -> Quality.SILVER;
            case BEST -> Quality.GOLD;
            default -> null;
        };
        if (produce != Produce.NONE && Breeds.richMilk(animal)) {
            quality = quality == null ? Quality.SILVER : Quality.GOLD;
        }
        if (produce != Produce.NONE && Genetics.richerMilk(animal)) {
            quality = quality == null ? Quality.SILVER : Quality.GOLD;
        }
        return quality;
    }

    /** {@code milk}, as {@code animal} gives it: plain, or silver or gold quality when it's happy. */
    public static ItemStack milkFrom(Animal animal, ItemStack milk) {
        Quality quality = milkQuality(animal);
        return quality == null ? milk : CropQuality.withQuality(milk, quality);
    }

    /** Whether {@code animal} is too poorly to be milked. */
    public static boolean refusesMilk(Animal animal) {
        return isSick(animal);
    }

    /** How much richer a bucket of milk is: 0 for plain, 1 for silver quality, 2 for gold. */
    public static int creaminess(ItemStack milk) {
        Quality quality = CropQuality.get(milk);
        return quality == Quality.GOLD ? 2 : quality == Quality.SILVER ? 1 : 0;
    }

    // ---- looking in on each animal

    /** Looks in on every farm animal every {@value #CHECK_INTERVAL} ticks, each at its own moment. */
    public static void onEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if ((entity.tickCount + entity.getId()) % CHECK_INTERVAL != 0 || !(entity.level() instanceof ServerLevel level)
                || !(entity instanceof Animal animal) || !animal.isAlive() || !isCaredFor(animal) || !enabled()) {
            return;
        }
        checkOn(level, animal);
    }

    /** One look in on {@code animal}: it gets hungrier or grazes, may fall sick or get better, and its mood drifts. */
    public static void checkOn(ServerLevel level, Animal animal) {
        CareState state = state(animal);
        long now = level.getGameTime();

        float drain = CareState.MAX * CHECK_INTERVAL / Math.max(1, Config.ANIMAL_HUNGER_TIME.get());
        if ((MillSweeps.isHitched(animal) || WaterBuffaloes.isPloughing(animal)
                || io.github.reiko45.reikosfarming.plough.HorseImplements.isHardAtWork(animal)
                || io.github.reiko45.reikosfarming.pony.Ponies.isPullingACart(animal)) && !Breeds.isDraft(animal)) {
            drain *= MillSweepBlockEntity.HUNGER_RATE; // hard work, walking a Mill Sweep round or pulling a plough or harrow
        }
        drain *= io.github.reiko45.reikosfarming.mini.MiniAnimals.hungerRate(animal); // a mini eats half as much
        drain *= Breeds.appetite(animal); // a thrifty Fjord gets hungry half as fast
        state.setFullness(state.fullness - drain + (isGrazing(animal) ? GRAZE * Breeds.grazing(animal) : 0.0F));

        if (state.sick) {
            if (!sicknessEnabled()
                    || now - state.sickSince >= Config.ANIMAL_RECOVERY_TIME.get() && state.fullness >= HUNGRY) {
                setSick(animal, false);
            }
        } else if (sicknessEnabled() && (state.moodLevel() == CareState.Mood.UNHAPPY || RotationalGrazing.hasWorms(animal))
                && animal.getRandom().nextDouble()
                        < Config.ANIMAL_SICKNESS_CHANCE.get() * Breeds.sickness(animal) * RotationalGrazing.sicknessFactor(animal)
                                * Ticks.sicknessFactor(animal) * Genetics.sicknessFactor(animal)
                                * io.github.reiko45.reikosfarming.vet.Injuries.sicknessFactor(animal)
                                * io.github.reiko45.reikosfarming.cleanup.CleanupCrew.sicknessFactor(animal)) {
            setSick(animal, true);
        }
        updateSlowness(animal, state);

        float target = moodTarget(level, animal);
        float gap = target - state.mood;
        state.setMood(state.mood + Math.signum(gap) * Math.min(Math.abs(gap), MOOD_STEP));
        updateStride(animal);

        showMood(level, animal, state);
        changed(animal, state);
    }

    /** The mood {@code animal} drifts towards, from how its life is going (see the class notes). */
    public static float moodTarget(ServerLevel level, Animal animal) {
        CareState state = state(animal);
        long now = level.getGameTime();
        float target = MOOD_BASE;
        if (state.fullness >= WELL_FED) {
            target += MOOD_WELL_FED;
        } else if (state.fullness < 1.0F) {
            target += MOOD_STARVING;
        } else if (state.fullness < HUNGRY) {
            target += MOOD_HUNGRY;
        }
        if (brushedToday(animal)) {
            target += MOOD_BRUSHED;
        }
        if (hadATreatToday(animal)) {
            target += MOOD_TREAT;
        }
        if (io.github.reiko45.reikosfarming.mini.MiniAnimals.pettedToday(animal)) {
            target += MOOD_PETTED;
        }
        if (hadADrinkToday(animal)) {
            target += MOOD_WATERED;
        }
        if (animal instanceof DuckEntity duck) {
            // A Muscovy is happy with a swim, but doesn't sulk without one.
            target += duck.hadASwimToday() ? MOOD_SWIM : Breeds.needsNoSwim(duck) ? 0.0F : MOOD_NO_SWIM;
        }
        if (io.github.reiko45.reikosfarming.pigfarm.PigFarming.hadAWallowToday(animal)) {
            target += MOOD_SWIM; // a pig loves a roll in the mud
        }
        if (io.github.reiko45.reikosfarming.pigfarm.PigFarming.isHoused(animal)) {
            target += MOOD_STALL; // a bedded Pigsty to sleep in
        }
        if (animal instanceof WaterBuffaloEntity buffalo) {
            target += buffalo.hadAWallowToday() ? MOOD_SWIM : MOOD_NO_SWIM;
        }
        if (animal instanceof io.github.reiko45.reikosfarming.elk.MooseEntity moose) {
            // A moose loves a wade in a pond, and the cold of the north woods; it suffers in the heat.
            if (moose.hadAWadeToday()) {
                target += MOOD_SWIM;
            }
            target += switch (Yaks.climate(level, animal.blockPosition())) {
                case COLD -> MOOD_COLD_AIR;
                case HOT -> MOOD_HEAT;
                case MILD -> 0.0F;
            };
        }
        if (animal instanceof YakEntity || animal instanceof io.github.reiko45.reikosfarming.reindeer.ReindeerEntity
                || animal instanceof io.github.reiko45.reikosfarming.muskox.MuskOxEntity) {
            // A yak (or a reindeer, or a musk ox) is happiest where it's cold enough to snow, and sulks in the heat under all that hair.
            target += switch (Yaks.climate(level, animal.blockPosition())) {
                case COLD -> MOOD_COLD_AIR;
                case HOT -> MOOD_HEAT;
                case MILD -> 0.0F;
            };
        }
        if (animal instanceof Camel) {
            // A camel is the other way round: happiest in the heat of a desert or savanna, and miserable in the snow (but for a
            // Bactrian, from the cold steppes).
            target += switch (Yaks.climate(level, animal.blockPosition())) {
                case HOT -> MOOD_COLD_AIR;
                case COLD -> Breeds.mindsNoCold(animal) ? 0.0F : MOOD_HEAT;
                case MILD -> 0.0F;
            };
        }
        // An ordinary cow suffers out in the sun somewhere hot; zebu and Watusi are at home there, and feel the cold instead.
        target += io.github.reiko45.reikosfarming.zebu.HeatStress.moodShift(level, animal);
        if (RabbitHutches.isKept(animal)) {
            target += MOOD_HUTCH;
        }
        if (Stables.isStalled(animal)) {
            target += MOOD_STALL;
        }
        if (SaddlePads.isPadded(animal)) {
            target += MOOD_SADDLE_PAD;
        }
        if (isCrowded(level, animal) && !Breeds.isCalm(animal) && !io.github.reiko45.reikosfarming.mini.MiniAnimals.isMini(animal)) {
            target += MOOD_CROWDED;
        }
        if (now - state.lastHurt < HURT_MEMORY) {
            target += MOOD_HURT;
        }
        if (isSick(animal)) {
            target += MOOD_SICK;
        }
        target += RotationalGrazing.moodShift(animal);
        target += Ticks.moodShift(animal);
        target += io.github.reiko45.reikosfarming.swallow.Flies.moodShift(animal);
        target += io.github.reiko45.reikosfarming.alpaca.Alpacas.herdMood(animal);
        target += Genetics.moodShift(animal);
        target += io.github.reiko45.reikosfarming.vet.Injuries.moodShift(animal);
        target += io.github.reiko45.reikosfarming.guineapig.GuineaPigs.moodShift(animal);
        target += io.github.reiko45.reikosfarming.capybara.Capybaras.moodShift(level, animal);
        target += io.github.reiko45.reikosfarming.ranch.RangeGame.moodShift(level, animal);
        target += io.github.reiko45.reikosfarming.swan.Swans.moodShift(animal);
        target += io.github.reiko45.reikosfarming.alligator.Alligators.moodShift(level, animal);
        target += io.github.reiko45.reikosfarming.songbird.Songbirds.moodShift(level, animal);
        return CareState.clamp(target);
    }

    /**
     * Whether {@code animal} stands on pasture, or is a duck or swan out on the water, or a moose wading in it, a capybara
     * swimming in it (browsing water plants) or an alligator hunting in it.
     */
    public static boolean isGrazing(Animal animal) {
        if (animal instanceof DuckEntity && animal.isInWater()) {
            return true;
        }
        if (animal instanceof io.github.reiko45.reikosfarming.swan.SwanEntity && animal.isInWater()) {
            return true; // a swan grazes the water plants as it glides
        }
        if (animal instanceof io.github.reiko45.reikosfarming.elk.MooseEntity && animal.isInWater()) {
            return true;
        }
        if (animal instanceof io.github.reiko45.reikosfarming.capybara.CapybaraEntity && animal.isInWater()) {
            return true; // a capybara grazes the water plants as it swims
        }
        if (animal instanceof io.github.reiko45.reikosfarming.alligator.AlligatorEntity && animal.isInWater()) {
            return true; // an alligator finds its own fish and frogs in the water
        }
        return animal.getBlockStateOn().is(PASTURE);
    }

    /**
     * Whether {@code animalCrowdLimit} or more other farm animals are pressed round {@code animal}. A mini takes half the room, so
     * it counts as half an animal.
     */
    public static boolean isCrowded(ServerLevel level, Animal animal) {
        int limit = Config.ANIMAL_CROWD_LIMIT.get();
        float crowd = 0.0F;
        for (Animal other : level.getEntitiesOfClass(Animal.class, animal.getBoundingBox().inflate(CROWD_REACH, 0.5, CROWD_REACH),
                other -> other != animal && other.isAlive() && isCaredFor(other))) {
            crowd += io.github.reiko45.reikosfarming.mini.MiniAnimals.crowdWeight(other);
        }
        return crowd >= limit;
    }

    /** Slows a sick animal down, and lets it move freely again once it's well. */
    private static void updateSlowness(Animal animal, CareState state) {
        AttributeInstance speed = animal.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        if (state.sick && sicknessEnabled()) {
            speed.addOrUpdateTransientModifier(new AttributeModifier(SICK_SLOWNESS, -0.25, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        } else if (speed.hasModifier(SICK_SLOWNESS)) {
            speed.removeModifier(SICK_SLOWNESS);
        }
    }

    /**
     * A happy horse (or donkey or mule) runs faster, ridden or pulling a wagon: {@value Stables#HAPPY_STRIDE_PERCENT}%
     * when happy, {@value Stables#VERY_HAPPY_STRIDE_PERCENT}% when very happy, as long as it isn't hungry or sick.
     */
    public static void updateStride(Animal animal) {
        if (!(animal instanceof AbstractHorse)) {
            return;
        }
        AttributeInstance speed = animal.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        int percent = switch (produce(animal)) {
            case GOOD -> Stables.HAPPY_STRIDE_PERCENT;
            case BEST -> Stables.VERY_HAPPY_STRIDE_PERCENT;
            default -> 0;
        };
        if (percent > 0) {
            speed.addOrUpdateTransientModifier(new AttributeModifier(HAPPY_STRIDE, percent / 100.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        } else if (speed.hasModifier(HAPPY_STRIDE)) {
            speed.removeModifier(HAPPY_STRIDE);
        }
    }

    /** Now and then shows how it feels: a sneeze when sick, a sparkle when very happy, a grumpy cloud when unhappy. */
    private static void showMood(ServerLevel level, Animal animal, CareState state) {
        int roll = animal.getRandom().nextInt(12);
        if (isSick(animal)) {
            if (roll < 4) {
                puff(level, animal, ParticleTypes.SNEEZE, 3);
                level.playSound(null, animal.getX(), animal.getY(), animal.getZ(), SoundEvents.PANDA_SNEEZE, SoundSource.NEUTRAL,
                        0.4F, animal.isBaby() ? 1.8F : 1.3F);
            }
        } else if (state.moodLevel() == CareState.Mood.VERY_HAPPY) {
            if (roll < 3) {
                puff(level, animal, ParticleTypes.HAPPY_VILLAGER, 3);
            }
        } else if (state.moodLevel() == CareState.Mood.UNHAPPY && roll < 2) {
            puff(level, animal, ParticleTypes.ANGRY_VILLAGER, 1);
        }
    }

    private static void puff(ServerLevel level, Animal animal, ParticleOptions particle, int count) {
        level.sendParticles(particle, animal.getX(), animal.getY() + animal.getBbHeight() * 0.9, animal.getZ(), count,
                animal.getBbWidth() * 0.3, 0.15, animal.getBbWidth() * 0.3, 0.02);
    }

    /** Tells the client, if what it sees (sick, mood level, hunger level) changed. */
    private static void changed(Animal animal, CareState state) {
        int view = state.view();
        if (view != state.syncedView && !animal.level().isClientSide()) {
            state.syncedView = view;
            animal.syncData(CARE);
        }
    }

    // ---- players

    /** Being hurt upsets an animal for a while. */
    public static void onLivingDamage(LivingDamageEvent.Post event) {
        LivingEntity entity = event.getEntity();
        // A killing blow doesn't sour its mood: what it drops goes by how it felt before.
        if (entity.level().isClientSide() || !(entity instanceof Animal animal) || !isCaredFor(animal) || !enabled()
                || animal.isDeadOrDying()) {
            return;
        }
        CareState state = state(animal);
        state.lastHurt = animal.level().getGameTime();
        state.setMood(state.mood - HURT_SOUR);
        changed(animal, state);
    }

    /**
     * Runs before the animal's own interaction: medicine cures a sick animal, a brush grooms it, sneaking with an empty
     * hand asks how it's doing, a bucket on a sick cow gets nothing (and on a happy one, quality milk), and its own food
     * feeds an animal that wouldn't otherwise eat it.
     */
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Animal animal) || !isCaredFor(animal)) {
            return;
        }
        Player player = event.getEntity();
        ItemStack stack = event.getItemStack();
        if (!enabled()) {
            // Breeds and genes count with animal care off too: a Jersey's milk is rich all the same.
            if ((Breeds.richMilk(animal) || Genetics.genes(animal).yield() > 0) && animal instanceof Cow && !animal.isBaby()
                    && stack.is(Items.BUCKET)) {
                milkCow(event, animal, player, stack);
            }
            return;
        }
        if (stack.is(MEDICINE)) {
            giveMedicine(event, animal, player, stack);
        } else if (stack.is(BRUSHES)) {
            brush(event, animal, player, stack);
        } else if (stack.isEmpty() && player.isSecondaryUseActive() && event.getHand() == InteractionHand.MAIN_HAND
                && !(animal instanceof AbstractHorse)) {
            // (Sneaking at a horse opens its saddle bags or mounts it, as usual: ask its Horse Stall how it's doing.)
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            if (!event.getLevel().isClientSide()) {
                player.displayClientMessage(status(animal), true);
            }
        } else if (animal instanceof Cow && !animal.isBaby() && (stack.is(Items.BUCKET) || stack.is(Items.BOWL) && animal instanceof MushroomCow)) {
            milkCow(event, animal, player, stack);
        } else if (animal.isFood(stack) && !(animal instanceof AbstractHorse)) {
            // (Horses eat their own food the vanilla way, which heals and tames them: see Stables.onHandFed.)
            handFeed(event, animal, player, stack);
        }
    }

    private static void giveMedicine(PlayerInteractEvent.EntityInteract event, Animal animal, Player player, ItemStack stack) {
        if (!isSick(animal)) {
            if (stack.is(ANIMAL_TONIC.get())) {
                // Leave other mods' medicine alone (it may do something else for a healthy animal); ours just says so.
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.CONSUME);
                if (!event.getLevel().isClientSide()) {
                    player.displayClientMessage(Component.translatable("care.reikosfarming.not_sick", animal.getDisplayName()), true);
                }
            }
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getLevel().isClientSide() || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        cure(animal);
        ItemStack left = stack.getCraftingRemainingItem();
        if (left.isEmpty()) {
            stack.consume(1, player);
        } else {
            player.setItemInHand(event.getHand(), ItemUtils.createFilledResult(stack, player, left));
        }
        animal.playSound(SoundEvents.GENERIC_DRINK, 0.8F, 1.2F);
        puff(level, animal, ParticleTypes.HEART, 4);
        player.displayClientMessage(Component.translatable("care.reikosfarming.cured", animal.getDisplayName()), true);
    }

    private static void brush(PlayerInteractEvent.EntityInteract event, Animal animal, Player player, ItemStack stack) {
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getLevel().isClientSide() || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        CareState state = state(animal);
        long now = level.getGameTime();
        // The brush combs any ticks out, even when the animal had its brushing today.
        boolean combed = Ticks.remove(animal);
        if (combed) {
            puff(level, animal, ParticleTypes.POOF, 4);
        }
        if (now - state.lastBrushed < BRUSH_AGAIN) {
            if (combed) {
                level.playSound(null, animal.getX(), animal.getY(), animal.getZ(), SoundEvents.BRUSH_GENERIC, SoundSource.PLAYERS, 1.0F, 1.2F);
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(event.getHand()));
                player.displayClientMessage(Component.translatable("care.reikosfarming.ticks_combed", animal.getDisplayName()), true);
            } else {
                player.displayClientMessage(Component.translatable("care.reikosfarming.already_brushed", animal.getDisplayName()), true);
            }
            return;
        }
        state.lastBrushed = now;
        state.setMood(state.mood + BRUSH_CHEER);
        stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(event.getHand()));
        level.playSound(null, animal.getX(), animal.getY(), animal.getZ(), SoundEvents.BRUSH_GENERIC, SoundSource.PLAYERS, 1.0F, 1.2F);
        puff(level, animal, ParticleTypes.HAPPY_VILLAGER, 5);
        animal.gameEvent(GameEvent.ENTITY_INTERACT, player);
        changed(animal, state);
        // A rabbit gives up its loose fur to the brush.
        RabbitHutches.brushFur(level, animal, player);
        player.displayClientMessage(status(animal), true);
    }

    /** Cows and mooshrooms (goats are milked in {@code GoatMilking}): none when sick, and quality milk when happy. */
    private static void milkCow(PlayerInteractEvent.EntityInteract event, Animal cow, Player player, ItemStack stack) {
        boolean sick = isSick(cow);
        Quality quality = stack.is(Items.BUCKET) ? milkQuality(cow) : null;
        if (!sick && quality == null) {
            return; // the usual milking
        }
        event.setCanceled(true);
        if (event.getLevel().isClientSide()) {
            event.setCancellationResult(sick ? InteractionResult.CONSUME : InteractionResult.SUCCESS);
            return;
        }
        if (sick) {
            event.setCancellationResult(InteractionResult.CONSUME);
            player.displayClientMessage(Component.translatable("care.reikosfarming.no_milk", cow.getDisplayName()), true);
            return;
        }
        cow.level().playSound(null, cow, SoundEvents.COW_MILK, SoundSource.PLAYERS, 1.0F, 1.0F);
        ItemStack milk = CropQuality.withQuality(WaterBuffaloes.milkBucketFor(cow), quality);
        FarmLedger.recordGoods(cow, player, milk);
        player.setItemInHand(event.getHand(), ItemUtils.createFilledResult(stack, player, milk));
        cow.gameEvent(GameEvent.ENTITY_INTERACT, player);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    /**
     * Its own food by hand. When the animal would eat it anyway (to breed, or to grow up) it also counts as a snack. A
     * grown animal waiting to breed again would leave it, so it's fed here instead, if it has room for it.
     */
    private static void handFeed(PlayerInteractEvent.EntityInteract event, Animal animal, Player player, ItemStack stack) {
        if (event.getLevel().isClientSide() || !(event.getLevel() instanceof ServerLevel level)) {
            return; // the animal's own interaction answers on the client
        }
        boolean eatsAnyway = animal.isBaby() || animal.getAge() == 0 && animal.canFallInLove();
        if (eatsAnyway) {
            feed(animal, SNACK);
            return;
        }
        CareState state = state(animal);
        if (state.fullness > CareState.MAX - SNACK / 2.0F && hadATreatToday(animal)) {
            return; // full up, and had a treat already
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        stack.consume(1, player);
        feed(animal, SNACK);
        animal.playSound(SoundEvents.GENERIC_EAT, 1.0F, 0.8F + animal.getRandom().nextFloat() * 0.4F);
        animal.gameEvent(GameEvent.EAT);
        puff(level, animal, ParticleTypes.HAPPY_VILLAGER, 3);
    }

    // ---- telling players how an animal is doing

    /** E.g. "Cow is happy, well fed and healthy (brushed today, had a treat, gives silver quality milk)". */
    public static Component status(Animal animal) {
        CareState state = state(animal);
        Component health = Component.translatable(isSick(animal) ? "care.reikosfarming.health.sick" : "care.reikosfarming.health.healthy");
        MutableComponent line = Component.translatable("care.reikosfarming.status", Breeds.displayName(animal),
                Component.translatable(state.moodLevel().key()), Component.translatable(state.hungerLevel().key()), health);
        List<Component> reasons = reasons(animal);
        if (!reasons.isEmpty()) {
            MutableComponent joined = Component.empty();
            for (int i = 0; i < reasons.size(); i++) {
                if (i > 0) {
                    joined.append(", ");
                }
                joined.append(reasons.get(i));
            }
            line.append(Component.translatable("care.reikosfarming.reasons", joined));
        }
        return line;
    }

    /** What's making {@code animal} feel the way it does, and what it gives for it. */
    public static List<Component> reasons(Animal animal) {
        List<Component> reasons = new ArrayList<>();
        if (!(animal.level() instanceof ServerLevel level)) {
            return reasons;
        }
        CareState state = state(animal);
        long now = level.getGameTime();
        AnimalBreed breed = Breeds.breed(animal);
        if (breed != AnimalBreed.COMMON) {
            reasons.add(Component.translatable(breed.strengthKey()));
        }
        if (brushedToday(animal)) {
            reasons.add(Component.translatable("care.reikosfarming.reason.brushed"));
        }
        if (hadATreatToday(animal)) {
            reasons.add(Component.translatable("care.reikosfarming.reason.treat"));
        }
        if (io.github.reiko45.reikosfarming.mini.MiniAnimals.pettedToday(animal)) {
            reasons.add(Component.translatable("care.reikosfarming.reason.petted"));
        }
        if (hadADrinkToday(animal)) {
            reasons.add(Component.translatable("care.reikosfarming.reason.watered"));
        }
        if (isGrazing(animal)) {
            reasons.add(Component.translatable("care.reikosfarming.reason.grazing"));
        }
        Component pasture = RotationalGrazing.reason(animal);
        if (pasture != null) {
            reasons.add(pasture);
        }
        if (MillSweeps.isHitched(animal)) {
            reasons.add(Component.translatable("care.reikosfarming.reason.sweep"));
        }
        if (animal instanceof DuckEntity duck) {
            if (duck.hadASwimToday()) {
                reasons.add(Component.translatable("care.reikosfarming.reason.swam"));
            } else if (!Breeds.needsNoSwim(duck)) {
                reasons.add(Component.translatable("care.reikosfarming.reason.no_swim"));
            }
        }
        if (io.github.reiko45.reikosfarming.pigfarm.PigFarming.hadAWallowToday(animal)) {
            reasons.add(Component.translatable("care.reikosfarming.reason.wallowed"));
        }
        if (io.github.reiko45.reikosfarming.pigfarm.PigFarming.isHoused(animal)) {
            reasons.add(Component.translatable("care.reikosfarming.reason.sty"));
        }
        if (io.github.reiko45.reikosfarming.pigfarm.PigFarming.isSwillFed(animal)) {
            reasons.add(Component.translatable("care.reikosfarming.reason.swill"));
        }
        if (animal instanceof YakEntity || animal instanceof io.github.reiko45.reikosfarming.reindeer.ReindeerEntity
                || animal instanceof io.github.reiko45.reikosfarming.muskox.MuskOxEntity) {
            Yaks.Climate climate = Yaks.climate(level, animal.blockPosition());
            if (climate != Yaks.Climate.MILD) {
                reasons.add(Component.translatable(climate == Yaks.Climate.COLD ? "care.reikosfarming.reason.cold_air"
                        : "care.reikosfarming.reason.too_hot"));
            }
        }
        if (animal instanceof io.github.reiko45.reikosfarming.elk.MooseEntity moose) {
            if (moose.hadAWadeToday()) {
                reasons.add(Component.translatable("care.reikosfarming.reason.waded"));
            }
            Yaks.Climate climate = Yaks.climate(level, animal.blockPosition());
            if (climate != Yaks.Climate.MILD) {
                reasons.add(Component.translatable(climate == Yaks.Climate.COLD ? "care.reikosfarming.reason.cold_air"
                        : "care.reikosfarming.reason.too_hot"));
            }
        }
        if (animal instanceof Camel) {
            Yaks.Climate climate = Yaks.climate(level, animal.blockPosition());
            if (climate == Yaks.Climate.HOT || climate == Yaks.Climate.COLD && !Breeds.mindsNoCold(animal)) {
                reasons.add(Component.translatable(climate == Yaks.Climate.HOT ? "care.reikosfarming.reason.warm_air"
                        : "care.reikosfarming.reason.too_cold"));
            }
        }
        io.github.reiko45.reikosfarming.zebu.HeatStress.addReasons(level, animal, reasons);
        if (Ticks.hasTicks(animal)) {
            reasons.add(Component.translatable("care.reikosfarming.reason.ticks"));
        }
        io.github.reiko45.reikosfarming.swallow.Flies.addReasons(animal, reasons);
        float herd = io.github.reiko45.reikosfarming.alpaca.Alpacas.herdMood(animal);
        if (herd != 0.0F) {
            reasons.add(Component.translatable(herd <= io.github.reiko45.reikosfarming.alpaca.Alpacas.MOOD_ALONE
                    ? "care.reikosfarming.reason.alpaca_alone" : "care.reikosfarming.reason.alpaca_pair"));
        }
        io.github.reiko45.reikosfarming.vet.Injuries.addReasons(animal, reasons);
        io.github.reiko45.reikosfarming.beef.Feedlots.addReasons(animal, reasons);
        io.github.reiko45.reikosfarming.guineapig.GuineaPigs.addReasons(animal, reasons);
        io.github.reiko45.reikosfarming.capybara.Capybaras.addReasons(animal, reasons);
        io.github.reiko45.reikosfarming.ranch.RangeGame.addReasons(level, animal, reasons);
        io.github.reiko45.reikosfarming.swan.Swans.addReasons(animal, reasons);
        io.github.reiko45.reikosfarming.alligator.Alligators.addReasons(animal, reasons);
        io.github.reiko45.reikosfarming.songbird.Songbirds.addReasons(animal, reasons);
        if (RabbitHutches.isKept(animal)) {
            reasons.add(Component.translatable("care.reikosfarming.reason.hutch"));
        }
        if (Stables.isStalled(animal)) {
            reasons.add(Component.translatable("care.reikosfarming.reason.stall"));
        }
        if (SaddlePads.isPadded(animal)) {
            reasons.add(Component.translatable("care.reikosfarming.reason.saddle_pad"));
        }
        if (isCrowded(level, animal) && !Breeds.isCalm(animal) && !io.github.reiko45.reikosfarming.mini.MiniAnimals.isMini(animal)) {
            reasons.add(Component.translatable("care.reikosfarming.reason.crowded"));
        }
        if (now - state.lastHurt < HURT_MEMORY) {
            reasons.add(Component.translatable("care.reikosfarming.reason.hurt"));
        }
        Produce produce = produce(animal);
        if (produce == Produce.GOOD || produce == Produce.BEST) {
            String best = produce == Produce.BEST ? ".best" : ".good";
            if (animal instanceof Chicken || animal instanceof DuckEntity) {
                reasons.add(Component.translatable("care.reikosfarming.reason.eggs" + best));
            } else if (animal instanceof Sheep) {
                reasons.add(Component.translatable("care.reikosfarming.reason.wool" + best));
            } else if (animal instanceof YakEntity) {
                reasons.add(Component.translatable("care.reikosfarming.reason.yak" + best));
            } else if (animal instanceof io.github.reiko45.reikosfarming.bison.BisonEntity) {
                reasons.add(Component.translatable("care.reikosfarming.reason.bison" + best));
            } else if (animal instanceof Cow || animal instanceof Goat) {
                reasons.add(Component.translatable("care.reikosfarming.reason.milk" + best));
            } else if (animal instanceof Rabbit) {
                reasons.add(Component.translatable("care.reikosfarming.reason.fur" + best));
            } else if (animal instanceof Llama || animal instanceof io.github.reiko45.reikosfarming.alpaca.AlpacaEntity
                    || animal instanceof io.github.reiko45.reikosfarming.muskox.MuskOxEntity) {
                reasons.add(Component.translatable("care.reikosfarming.reason.fiber" + best));
            } else if (animal instanceof Camel) {
                reasons.add(Component.translatable("care.reikosfarming.reason.camel" + best));
            } else if (animal instanceof AbstractHorse) {
                reasons.add(Component.translatable("care.reikosfarming.reason.stride" + best));
            }
        } else if (produce == Produce.NONE) {
            reasons.add(Component.translatable("care.reikosfarming.reason.gives_nothing"));
        }
        return reasons;
    }
}
