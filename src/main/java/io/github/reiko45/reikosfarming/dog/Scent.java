package io.github.reiko45.reikosfarming.dog;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

/**
 * The scent of one animal.
 *
 * @param kind   what kind it is
 * @param animal which one it is
 * @param name   its name, if it has one
 */
public record Scent(EntityType<?> kind, UUID animal, Optional<Component> name) {
    public static final Codec<Scent> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.ENTITY_TYPE.byNameCodec().fieldOf("kind").forGetter(Scent::kind),
            UUIDUtil.CODEC.fieldOf("animal").forGetter(Scent::animal),
            ComponentSerialization.FLAT_CODEC.optionalFieldOf("name").forGetter(Scent::name)).apply(instance, Scent::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Scent> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.registry(Registries.ENTITY_TYPE), Scent::kind,
            UUIDUtil.STREAM_CODEC, Scent::animal,
            ComponentSerialization.OPTIONAL_STREAM_CODEC, Scent::name, Scent::new);

    public static Scent of(LivingEntity animal) {
        return new Scent(animal.getType(), animal.getUUID(), Optional.ofNullable(animal.getCustomName()));
    }

    /** What to call it: its own name, or its kind's. */
    public Component describe() {
        return name.orElseGet(kind::getDescription);
    }
}
