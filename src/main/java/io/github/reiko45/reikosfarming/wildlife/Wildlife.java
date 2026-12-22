package io.github.reiko45.reikosfarming.wildlife;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** What keeps the wild animals of all the mod's lists in balance with each other. */
public final class Wildlife {
    private static final DeferredRegister<MapCodec<? extends BiomeModifier>> BIOME_MODIFIERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS, ReikosFarming.MOD_ID);

    /**
     * Animals a biome should never run short of, however many other kinds live there: farm animals, those
     * that live in only a few kinds of country (armadillos, turtles, polar bears), squid and the fish people eat.
     */
    public static final TagKey<EntityType<?>> COMMON_ANIMALS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("common_animals"));

    public static final DeferredHolder<MapCodec<? extends BiomeModifier>, MapCodec<CommonAnimalsModifier>> COMMON_ANIMALS_MODIFIER =
            BIOME_MODIFIERS.register("common_animals", () -> CommonAnimalsModifier.CODEC);

    private Wildlife() {
    }

    /** Called from the mod's constructor. */
    public static void register(IEventBus modBus) {
        BIOME_MODIFIERS.register(modBus);
    }
}
