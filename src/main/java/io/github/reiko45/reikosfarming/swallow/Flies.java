package io.github.reiko45.reikosfarming.swallow;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.eucalyptus.EucalyptusTrees;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Flies: livestock out and about by day pick them up now and then ({@code flyChance} every five seconds), twice as often where
 * they're crowded together or there's manure lying about, and a pestered animal is out of sorts: its mood drifts lower (see
 * {@link AnimalCare#moodTarget}), and you can see the flies buzzing round it. There are none at night, out in the rain or
 * where it's cold enough to snow: the flies go with the dusk, or when the rain washes them off.
 *
 * <p>Barn swallows are what keeps them down: within {@code swallowRadius} of a Swallow Nest that swallows live in, animals pick
 * up flies only a quarter as often, and the swallows swoop on the ones that do and catch their flies (see
 * {@link BarnSwallowEntity}). Zebu cattle shrug flies off as they do ticks.
 *
 * <p>Only animals in {@code reikosfarming:gets_flies} get them (the cared-for livestock with hair: not birds), and only while
 * animal care is on ({@code animalCare}) and {@code animalFlies} too.
 */
public final class Flies {
    /** How often each animal is looked at for flies, in ticks (between animal care's own looks). */
    public static final int CHECK_INTERVAL = AnimalCare.CHECK_INTERVAL;
    /** How much flies sour an animal's mood. */
    public static final float MOOD_FLIES = -10.0F;
    /** How much more often an animal picks up flies where it's crowded or by manure. */
    public static final double DIRTY_FACTOR = 2.0;
    /** How much less often an animal picks up flies near a lived-in Swallow Nest. */
    public static final double NEST_FACTOR = 0.25;
    /** How far round an animal manure lying on the ground draws flies to it, in blocks. */
    public static final double MANURE_REACH = 4.0;

    /** Livestock that get pestered by flies. */
    public static final TagKey<EntityType<?>> GETS_FLIES = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("gets_flies"));

    /** When an animal picked up its flies, as a game time; 0 (and not saved) if it has none. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> FLIES =
            ModRegistries.ATTACHMENT_TYPES.register("flies",
                    () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG, time -> time != 0L).build());

    private Flies() {
    }

    /** Called from {@link BarnSwallows#register}. */
    static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(Flies::onEntityTick);
    }

    public static boolean enabled() {
        return AnimalCare.enabled() && (Config.SPEC.isLoaded() ? Config.ANIMAL_FLIES.get() : Config.ANIMAL_FLIES.getDefault());
    }

    private static double chance() {
        return Config.SPEC.isLoaded() ? Config.FLY_CHANCE.get() : Config.FLY_CHANCE.getDefault();
    }

    /** Whether {@code entity} is livestock that can get flies. */
    public static boolean getsFlies(Entity entity) {
        return entity instanceof Animal && entity.getType().is(GETS_FLIES);
    }

    /** Whether {@code animal} has flies round it just now. False whenever flies (or animal care) are turned off. */
    public static boolean hasFlies(Animal animal) {
        return enabled() && getsFlies(animal) && animal.getData(FLIES) != 0L;
    }

    /**
     * Gives {@code animal} flies. Returns false if it can't get them (a zebu shrugs them off, and Eucalyptus Oil keeps them off) or
     * has them already.
     */
    public static boolean infest(Animal animal) {
        if (!enabled() || !getsFlies(animal) || hasFlies(animal) || Breeds.shrugsOffTicks(animal) || EucalyptusTrees.isFlyProof(animal)) {
            return false;
        }
        animal.setData(FLIES, Math.max(1L, animal.level().getGameTime()));
        return true;
    }

    /** Takes {@code animal}'s flies off it. Returns whether it had any. */
    public static boolean remove(Animal animal) {
        boolean had = hasFlies(animal);
        animal.removeData(FLIES);
        return had;
    }

    /** What flies do to {@code animal}'s mood: {@value #MOOD_FLIES} while it has them. */
    public static float moodShift(Animal animal) {
        return hasFlies(animal) ? MOOD_FLIES : 0.0F;
    }

    /** Why {@code animal} is in the mood it's in, for the care report: the flies, if it has them. */
    public static void addReasons(Animal animal, List<Component> reasons) {
        if (hasFlies(animal)) {
            reasons.add(Component.translatable("care.reikosfarming.reason.flies"));
        }
    }

    /** Whether it's fly weather where {@code animal} is: by day, not out in the rain, and not cold enough to snow. */
    public static boolean flyWeather(ServerLevel level, Animal animal) {
        BlockPos pos = animal.blockPosition();
        return !level.isNight() && !level.isRainingAt(pos.above()) && Yaks.climate(level, pos) != Yaks.Climate.COLD;
    }

    /** Whether {@code animal} stands where flies breed: crowded in with others, or near manure lying on the ground. */
    public static boolean isDirty(ServerLevel level, Animal animal) {
        return AnimalCare.isCrowded(level, animal) || !level.getEntitiesOfClass(ItemEntity.class,
                animal.getBoundingBox().inflate(MANURE_REACH, 1.0, MANURE_REACH), item -> item.getItem().is(Composting.MANURE.get())).isEmpty();
    }

    /**
     * The chance, at one look, that {@code animal} picks up flies just now: {@code flyChance}, twice that where it's
     * {@linkplain #isDirty dirty}, a quarter of it near a lived-in Swallow Nest, and none out of fly weather.
     */
    public static double pickUpChance(ServerLevel level, Animal animal) {
        if (!flyWeather(level, animal)) {
            return 0.0;
        }
        double chance = chance();
        if (chance <= 0.0) {
            return 0.0;
        }
        if (isDirty(level, animal)) {
            chance *= DIRTY_FACTOR;
        }
        if (BarnSwallows.livedInNestNear(level, animal.blockPosition())) {
            chance *= NEST_FACTOR;
        }
        return chance;
    }

    /**
     * One look at {@code animal}: its flies go at dusk, in the rain or in the cold; out of those, an animal may pick some up.
     */
    public static void checkOn(ServerLevel level, Animal animal) {
        if (animal.getData(FLIES) != 0L) {
            if (!flyWeather(level, animal)) {
                animal.removeData(FLIES);
            }
            return;
        }
        double chance = pickUpChance(level, animal);
        if (chance > 0.0 && animal.getRandom().nextDouble() < chance) {
            infest(animal);
        }
    }

    /**
     * Looks at every animal that can get flies every {@value #CHECK_INTERVAL} ticks, a quarter of the way between animal care's
     * looks, and shows the flies buzzing round the ones that have them each second.
     */
    private static void onEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level) || !(entity instanceof Animal animal) || (entity.tickCount + entity.getId()) % 20 != 0
                || !animal.isAlive() || !getsFlies(animal) || !enabled()) {
            return;
        }
        if ((entity.tickCount + entity.getId() + CHECK_INTERVAL / 4) % CHECK_INTERVAL < 20) {
            checkOn(level, animal);
        }
        if (animal.getData(FLIES) != 0L) {
            float width = animal.getBbWidth();
            level.sendParticles(BarnSwallows.FLY.get(), animal.getX(), animal.getY() + animal.getBbHeight() * 0.75, animal.getZ(),
                    2, width * 0.45, animal.getBbHeight() * 0.25, width * 0.45, 0.0);
        }
    }
}
