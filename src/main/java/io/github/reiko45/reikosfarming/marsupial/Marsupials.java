package io.github.reiko45.reikosfarming.marsupial;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

/** What kangaroos, koalas and wombats share: young that ride along with their mothers. See {@link MarsupialEntity}. */
public final class Marsupials {
    /** What sends one running, and its young back to the pouch: dogs, wolves, foxes, big cats and bears. */
    public static final TagKey<EntityType<?>> THREATS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("marsupial_threats"));

    private Marsupials() {
    }

    /** How long a newborn joey stays in its mother's pouch (or on her back), in ticks. */
    public static int pouchTime() {
        return Config.SPEC.isLoaded() ? Config.JOEY_POUCH_TIME.get() : Config.JOEY_POUCH_TIME.getDefault();
    }
}
