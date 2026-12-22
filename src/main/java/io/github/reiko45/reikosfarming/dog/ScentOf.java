package io.github.reiko45.reikosfarming.dog;

import com.mojang.serialization.Codec;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;

/** The kinds of animal an item smells of, for a Bloodhound: a sheep for wool, say. It looks for whichever's nearest. */
public record ScentOf(List<EntityType<?>> animals) {
    public static final Codec<ScentOf> CODEC = BuiltInRegistries.ENTITY_TYPE.byNameCodec().listOf(1, 64).xmap(ScentOf::new, ScentOf::animals);

    public static ScentOf of(EntityType<?>... animals) {
        return new ScentOf(List.of(animals));
    }
}
