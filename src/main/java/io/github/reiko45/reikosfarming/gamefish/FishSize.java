package io.github.reiko45.reikosfarming.gamefish;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.ReikosFarming;
import java.util.Locale;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.datamaps.DataMapType;

/**
 * How big a kind of fish gets: data map {@code reikosfarming:fish_size}, in {@code data/<namespace>/data_maps/item/fish_size.json}. A fish in
 * it is weighed when it's caught on a rod.
 *
 * @param typical what an ordinary one weighs, in kilograms
 * @param biggest what the biggest one there ever was weighs
 * @param length  how long an ordinary one is, in centimetres
 * @param entity  the fish itself, to hang up in a {@link TrophyMountBlock Trophy Mount}
 */
public record FishSize(float typical, float biggest, float length, Optional<EntityType<?>> entity) {
    public static final Codec<FishSize> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("typical_kg").forGetter(FishSize::typical),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("biggest_kg").forGetter(FishSize::biggest),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("length_cm").forGetter(FishSize::length),
            BuiltInRegistries.ENTITY_TYPE.byNameCodec().optionalFieldOf("entity").forGetter(FishSize::entity)
    ).apply(instance, FishSize::new));
    public static final DataMapType<Item, FishSize> DATA = DataMapType.builder(ReikosFarming.id("fish_size"), Registries.ITEM, CODEC).synced(CODEC, false).build();

    /** How many times what's ordinary a fish has to weigh to be a trophy: about one in twenty does. */
    public static final float TROPHY = 2.6F;
    /** No fish weighs less than this much of what's ordinary, and how far over that they tend to be. */
    private static final float LEAST = 0.4F;
    private static final float SPREAD = 0.75F;
    /** How small and how big a fish is drawn, to an ordinary one. */
    private static final float SMALLEST = 0.6F;
    private static final float LARGEST = 2.0F;
    /** Luck gives a fish another chance to be a big one, this many times at most. */
    private static final int MOST_LUCK = 4;

    private static final float POUNDS = 2.2046226F;

    /** How big {@code item} gets, or null if it's nothing anybody weighs. */
    @Nullable
    public static FishSize of(Item item) {
        return item.builtInRegistryHolder().getData(DATA);
    }

    @Nullable
    public static FishSize of(ItemStack stack) {
        return stack.isEmpty() ? null : of(stack.getItem());
    }

    /** What {@code fish} is called alive: a Trout, not a Raw Trout. */
    public static Component name(Item fish) {
        FishSize size = of(fish);
        return size == null || size.entity.isEmpty() ? fish.getDescription() : size.entity.get().getDescription();
    }

    /** What one weighs, out of all there are: most of them are about ordinary, and the bigger the rarer. */
    public float roll(RandomSource random, float luck) {
        float best = once(random);
        float tries = Mth.clamp(luck, 0.0F, MOST_LUCK);
        while (tries > 0.0F) {
            if (random.nextFloat() < tries) {
                best = Math.max(best, once(random));
            }
            tries--;
        }
        return best;
    }

    private float once(RandomSource random) {
        float weight = typical * (LEAST + SPREAD * (float) -Math.log(1.0 - random.nextDouble()));
        // The very biggest there are aren't all the same.
        return Math.min(weight, biggest * (0.92F + 0.08F * random.nextFloat()));
    }

    /** How big one of {@code weight} is, to an ordinary one: it's as much wider and higher as it's longer. */
    public float scale(float weight) {
        return Mth.clamp((float) Math.cbrt(weight / typical), SMALLEST, LARGEST);
    }

    /** How long one of {@code weight} is, in whole centimetres. */
    public int length(float weight) {
        return Math.max(1, Math.round(length * (float) Math.cbrt(weight / typical)));
    }

    public boolean isTrophy(float weight) {
        return weight >= typical * TROPHY;
    }

    // --- Saying it

    /** {@code weight} in kilograms, or in grams if it's a small one. */
    public static Component metric(float weight) {
        return weight < 0.9995F ? Component.translatable("fish_weight.reikosfarming.grams", Math.max(1, Math.round(weight * 1000.0F)))
                : Component.translatable("fish_weight.reikosfarming.kilograms", String.format(Locale.ROOT, "%.2f", weight));
    }

    /** {@code weight} in pounds and ounces. */
    public static Component pounds(float weight) {
        int ounces = Math.max(1, Math.round(weight * POUNDS * 16.0F));
        return ounces < 16 ? Component.translatable("fish_weight.reikosfarming.ounces", ounces)
                : Component.translatable("fish_weight.reikosfarming.pounds", ounces / 16, ounces % 16);
    }

    /** {@code weight} the way this game's set to show it ({@code fishWeightsInPounds}). */
    public static Component shown(float weight) {
        return GameFish.inPounds() ? pounds(weight) : metric(weight);
    }

    /** {@code weight} both ways. */
    public static Component both(float weight) {
        return GameFish.inPounds() ? Component.translatable("fish_weight.reikosfarming.both", pounds(weight), metric(weight))
                : Component.translatable("fish_weight.reikosfarming.both", metric(weight), pounds(weight));
    }
}
