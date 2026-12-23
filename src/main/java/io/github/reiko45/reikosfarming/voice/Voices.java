package io.github.reiko45.reikosfarming.voice;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The voices of the farm animals and pets that used to speak with the game's own sounds: recordings of the real animals, or of their
 * closest relatives. Who recorded them stands in {@code reikosfarming_sound_credits.md}. A clip is already as high or low as its
 * animal's voice, so an animal plays its clips near pitch 1.
 */
public final class Voices {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);

    // --- Cattle, goats and pigs

    public static final Voice OX = voice("ox");
    public static final Voice MINI_COW = voice("mini_cow");
    public static final Voice YAK = voice("yak");
    public static final Voice WATER_BUFFALO = voice("water_buffalo");
    public static final Voice MUSK_OX = voice("musk_ox");
    /** The roar of a musk ox that rings up its herd. */
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSK_OX_ROAR = sound("entity.musk_ox.roar");
    public static final Voice MINI_GOAT = voice("mini_goat");
    public static final Voice MINI_PIG = voice("mini_pig");

    // --- Horses

    public static final Voice PONY = voice("pony");
    public static final DeferredHolder<SoundEvent, SoundEvent> PONY_ANGRY = sound("entity.pony.angry");
    public static final Voice WILD_HORSE = voice("wild_horse");
    public static final DeferredHolder<SoundEvent, SoundEvent> WILD_HORSE_ANGRY = sound("entity.wild_horse.angry");

    // --- Dogs

    public static final DeferredHolder<SoundEvent, SoundEvent> DOG_BARK = sound("entity.dog.bark");
    /** The bark of a corgi, a dachshund, a pug or a poodle. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SMALL_DOG_BARK = sound("entity.small_dog.bark");
    public static final DeferredHolder<SoundEvent, SoundEvent> DOG_PANT = sound("entity.dog.pant");
    public static final DeferredHolder<SoundEvent, SoundEvent> DOG_WHINE = sound("entity.dog.whine");
    public static final DeferredHolder<SoundEvent, SoundEvent> DOG_HOWL = sound("entity.dog.howl");
    public static final DeferredHolder<SoundEvent, SoundEvent> DOG_SNORE = sound("entity.dog.snore");
    public static final DeferredHolder<SoundEvent, SoundEvent> DOG_SNIFF = sound("entity.dog.sniff");
    public static final DeferredHolder<SoundEvent, SoundEvent> DOG_HURT = sound("entity.dog.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DOG_DEATH = sound("entity.dog.death");

    // --- Cats

    public static final Voice CAT = voice("pet_cat");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAT_PURR = sound("entity.pet_cat.purr");
    /** The little chirrup a cat greets its friends with. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CAT_TRILL = sound("entity.pet_cat.trill");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAT_HISS = sound("entity.pet_cat.hiss");
    public static final DeferredHolder<SoundEvent, SoundEvent> SIAMESE_AMBIENT = sound("entity.siamese.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> SIAMESE_YOWL = sound("entity.siamese.yowl");
    public static final DeferredHolder<SoundEvent, SoundEvent> MAINE_COON_AMBIENT = sound("entity.maine_coon.ambient");

    // --- Poultry

    /** The peeping of a chick, for any poultry's young. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CHICK_PEEP = sound("entity.chick.peep");

    private Voices() {
    }

    /** What an animal says by itself, and its cries when it's hurt and when it dies. */
    public record Voice(DeferredHolder<SoundEvent, SoundEvent> ambient, DeferredHolder<SoundEvent, SoundEvent> hurt,
            DeferredHolder<SoundEvent, SoundEvent> death) {
    }

    private static Voice voice(String animal) {
        return new Voice(sound("entity." + animal + ".ambient"), sound("entity." + animal + ".hurt"), sound("entity." + animal + ".death"));
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
    }
}
