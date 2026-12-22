package io.github.reiko45.reikosfarming.guinea;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.southwilds.SouthWilds;
import io.github.reiko45.reikosfarming.yak.Yaks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Ticks: livestock that stand about in long grass and ferns pick them up now and then ({@code tickChance} every five seconds),
 * and a ticky animal is out of sorts: its mood drifts lower (see {@link AnimalCare#moodTarget}), and if it's unhappy as well
 * it falls sick twice as easily. There are none where it's cold enough to snow.
 *
 * <p>Ticks go when a Grooming Brush combs them out, when a guinea fowl pecks them off ({@link GuineaForageGoal}), or by
 * themselves after {@code tickStayTime} ticks. An animal within {@code guineaForageRadius} blocks of a grown guinea fowl picks
 * up no new ones: the flock keeps the grass round it clear.
 *
 * <p>Only animals in {@code reikosfarming:gets_ticks} get them (the cared-for livestock with hair: not birds), and only while
 * animal care is on ({@code animalCare}) and {@code animalTicks} too.
 */
public final class Ticks {
    /** How often each animal is looked at for ticks, in ticks (between animal care's own looks). */
    public static final int CHECK_INTERVAL = AnimalCare.CHECK_INTERVAL;
    /** How much ticks sour an animal's mood. */
    public static final float MOOD_TICKS = -15.0F;
    /** How much more easily an unhappy animal with ticks falls sick. */
    public static final double SICKNESS = 2.0;

    /** Livestock that pick up ticks. */
    public static final TagKey<EntityType<?>> GETS_TICKS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("gets_ticks"));
    /** What animals pick up ticks standing in: grass and ferns. */
    public static final TagKey<Block> TICK_GRASS = BlockTags.create(ReikosFarming.id("tick_grass"));

    /** When an animal picked up its ticks, as a game time; 0 (and not saved) if it has none. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> TICKS =
            ModRegistries.ATTACHMENT_TYPES.register("ticks",
                    () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG, time -> time != 0L).build());

    private Ticks() {
    }

    /** Called from {@link GuineaFowl#register}. */
    static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(Ticks::onEntityTick);
    }

    public static boolean enabled() {
        return AnimalCare.enabled() && (Config.SPEC.isLoaded() ? Config.ANIMAL_TICKS.get() : Config.ANIMAL_TICKS.getDefault());
    }

    private static double chance() {
        return Config.SPEC.isLoaded() ? Config.TICK_CHANCE.get() : Config.TICK_CHANCE.getDefault();
    }

    private static int stayTime() {
        return Config.SPEC.isLoaded() ? Config.TICK_STAY_TIME.get() : Config.TICK_STAY_TIME.getDefault();
    }

    /** Whether {@code entity} is livestock that can pick up ticks. */
    public static boolean getsTicks(Entity entity) {
        return entity instanceof Animal && entity.getType().is(GETS_TICKS);
    }

    /** Whether {@code animal} has ticks just now. False whenever ticks (or animal care) are turned off. */
    public static boolean hasTicks(Animal animal) {
        return enabled() && getsTicks(animal) && animal.getData(TICKS) != 0L;
    }

    /**
     * Gives {@code animal} ticks, as long grass does. Returns false if it can't get them (a zebu shrugs them off) or has them
     * already.
     */
    public static boolean infest(Animal animal) {
        if (!enabled() || !getsTicks(animal) || hasTicks(animal) || Breeds.shrugsOffTicks(animal)) {
            return false;
        }
        animal.setData(TICKS, Math.max(1L, animal.level().getGameTime()));
        return true;
    }

    /** Takes {@code animal}'s ticks off it. Returns whether it had any. */
    public static boolean remove(Animal animal) {
        boolean had = hasTicks(animal);
        animal.removeData(TICKS);
        return had;
    }

    /** What ticks do to {@code animal}'s mood: {@value #MOOD_TICKS} while it has them. */
    public static float moodShift(Animal animal) {
        return hasTicks(animal) ? MOOD_TICKS : 0.0F;
    }

    /** What ticks do to {@code animal}'s chance of falling sick (when it's unhappy): twice as likely while it has them. */
    public static double sicknessFactor(Animal animal) {
        return hasTicks(animal) ? SICKNESS : 1.0;
    }

    /** Whether {@code animal} is standing in grass or ferns, where ticks wait. */
    public static boolean inTickGrass(Animal animal) {
        return animal.level().getBlockState(animal.blockPosition()).is(TICK_GRASS);
    }

    /** Whether it's too cold where {@code animal} is for ticks: cold enough to snow. */
    public static boolean tooCold(Animal animal) {
        return Yaks.climate(animal.level(), animal.blockPosition()) == Yaks.Climate.COLD;
    }

    /**
     * Whether a grown guinea fowl is near enough {@code pos} ({@code guineaForageRadius} blocks, twice that for a Crested) to keep
     * the ticks down, or a coati with mint in its fur.
     */
    public static boolean guarded(ServerLevel level, BlockPos pos) {
        if (SouthWilds.keepsTicksOff(level, pos)) {
            return true;
        }
        double radius = GuineaFowl.forageRadius() * Breeds.CRESTED_FORAGE;
        AABB near = new AABB(pos);
        return !level.getEntitiesOfClass(GuineaFowlEntity.class, near.inflate(radius, 4.0, radius), guinea -> {
            double reach = guinea.forageRadius();
            return guinea.isAlive() && !guinea.isBaby() && near.inflate(reach, 4.0, reach).intersects(guinea.getBoundingBox());
        }).isEmpty();
    }

    /**
     * One look at {@code animal}: its ticks drop off if they've been on {@code tickStayTime} ticks, and an animal standing in
     * grass or ferns (where it isn't too cold, and no guinea fowl is about) may pick some up.
     */
    public static void checkOn(ServerLevel level, Animal animal) {
        long since = animal.getData(TICKS);
        if (since != 0L) {
            if (level.getGameTime() - since >= stayTime() || level.getGameTime() < since) {
                animal.removeData(TICKS);
            }
            return;
        }
        if (inTickGrass(animal) && !tooCold(animal) && animal.getRandom().nextDouble() < chance() && !guarded(level, animal.blockPosition())) {
            infest(animal);
        }
    }

    /** Looks at every animal that can get ticks every {@value #CHECK_INTERVAL} ticks, half way between animal care's looks. */
    private static void onEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if ((entity.tickCount + entity.getId() + CHECK_INTERVAL / 2) % CHECK_INTERVAL != 0 || !(entity.level() instanceof ServerLevel level)
                || !(entity instanceof Animal animal) || !animal.isAlive() || !getsTicks(animal) || !enabled()) {
            return;
        }
        checkOn(level, animal);
    }
}
