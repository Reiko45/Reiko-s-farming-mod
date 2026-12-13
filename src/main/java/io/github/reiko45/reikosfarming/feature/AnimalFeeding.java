package io.github.reiko45.reikosfarming.feature;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.livestock.Grazing;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tags.ModTags;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * What Animal Feed does. One feed, given to a farm animal:
 * <ul>
 * <li>makes a baby skip part of its growing time ({@code animalFeedGrowth}, a quarter by default,
 * so four feeds grow up a newborn),</li>
 * <li>cuts an adult's wait before it can breed again ({@code animalFeedCooldownCut}, also a quarter),</li>
 * <li>puts a ready adult in love mode, so feed breeds any of them, whatever they normally eat,</li>
 * <li>lets a grown animal graze ({@link Grazing}): a sheared sheep grows its wool back and a
 * milked goat has milk again,</li>
 * <li>and is a meal for a farm animal ({@link AnimalCare}), which fills it up and cheers it up.</li>
 * </ul>
 * Wild horses, donkeys, llamas and camels must be tamed before feed puts them in love mode, the
 * same as with their own food. If none of these applies, the feed is not used.
 */
public final class AnimalFeeding {
    /** How long a newborn takes to grow up, in ticks (20 minutes). */
    public static final int GROWING_TIME = -AgeableMob.BABY_START_AGE;
    /** How long an animal waits after breeding before it can breed again, in ticks (5 minutes). */
    public static final int BREEDING_WAIT = 6000;

    private AnimalFeeding() {
    }

    /** Runs before the animal's own interaction, so animals that ignore unknown items still eat it. */
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        ItemStack stack = event.getItemStack();
        if (!stack.is(ModRegistries.ANIMAL_FEED.get()) || !(event.getTarget() instanceof Animal animal) || !eatsFeed(animal)) {
            return;
        }
        Player player = event.getEntity();
        if (event.getLevel().isClientSide()) {
            // The client can't see love or breeding timers, so it only swings the arm; the server decides.
            if (animal.isBaby() || isTameEnough(animal)) {
                event.setCancellationResult(InteractionResult.SUCCESS);
                event.setCanceled(true);
            }
            return;
        }
        if (feed(animal, player)) {
            stack.consume(1, player);
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    public static boolean eatsFeed(Animal animal) {
        return animal.getType().is(ModTags.EntityTypes.EATS_ANIMAL_FEED);
    }

    /** Feeds one Animal Feed to {@code animal}. Returns false, changing nothing, if it has no effect. */
    public static boolean feed(Animal animal, @Nullable Player player) {
        boolean grazed = Grazing.graze(animal);
        int age = animal.getAge();
        if (age < 0) {
            // A baby: skip part of the growing time. Reaching 0 grows it up.
            int skip = (int) Math.ceil(GROWING_TIME * Config.ANIMAL_FEED_GROWTH.get());
            animal.setAge(Math.min(0, age + skip));
            celebrate(animal, false);
            mealIfNotGrazed(animal, grazed);
            return true;
        }
        if (age > 0) {
            // An adult that had a baby recently: shorten its wait.
            int cut = (int) Math.ceil(BREEDING_WAIT * Config.ANIMAL_FEED_COOLDOWN_CUT.get());
            animal.setAge(Math.max(0, age - cut));
            celebrate(animal, false);
            mealIfNotGrazed(animal, grazed);
            return true;
        }
        if (!animal.canFallInLove() || !isTameEnough(animal)) {
            if (grazed) {
                celebrate(animal, false);
            }
            return grazed;
        }
        animal.setInLove(player);
        celebrate(animal, true);
        mealIfNotGrazed(animal, grazed);
        return true;
    }

    /** Feed is a meal for a farm animal (see {@link AnimalCare}), unless grazing already gave it one. */
    private static void mealIfNotGrazed(Animal animal, boolean grazed) {
        if (!grazed) {
            AnimalCare.feed(animal, AnimalCare.MEAL);
        }
    }

    /**
     * Lets {@code animal} graze on one Animal Feed, without breeding it or shortening its wait: what a
     * Feeding Trough does for a sheared sheep or a milked goat it doesn't want to breed. Returns false,
     * changing nothing, if it needed no grazing.
     */
    public static boolean graze(Animal animal) {
        if (!Grazing.graze(animal)) {
            return false;
        }
        celebrate(animal, false);
        return true;
    }

    /** Horses, donkeys, llamas and camels only breed once tamed. */
    public static boolean isTameEnough(Animal animal) {
        return !(animal instanceof AbstractHorse horse) || horse.isTamed();
    }

    private static void celebrate(Animal animal, boolean inLove) {
        animal.playSound(SoundEvents.GENERIC_EAT, 1.0F, 0.8F + animal.getRandom().nextFloat() * 0.4F);
        animal.gameEvent(GameEvent.EAT);
        // Love mode shows hearts by itself; growing shows the green sparkles bone meal uses.
        if (!inLove && animal.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, animal.getX(), animal.getY() + animal.getBbHeight() * 0.6,
                    animal.getZ(), 8, animal.getBbWidth() * 0.4, animal.getBbHeight() * 0.3, animal.getBbWidth() * 0.4, 0.0);
        }
    }
}
