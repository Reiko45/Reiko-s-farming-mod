package io.github.reiko45.reikosfarming.sandwich;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * What a sandwich is made of: the bread it's on (a loaf makes both slices), its fillings bottom to top (up to {@value #MAX}),
 * and whether it's been toasted. Kept on the sandwich as data component {@code reikosfarming:sandwich}.
 *
 * <p>It's as filling as everything in it together, a little more for every different filling (up to three) and for being
 * toasted, and it brings along any effects its fillings have.
 */
public record SandwichContents(Item bread, List<Item> fillings, boolean toasted) {
    /** The most fillings a sandwich holds. */
    public static final int MAX = 6;
    /** The most hunger a sandwich can fill. */
    public static final int MAX_NUTRITION = 20;
    public static final SandwichContents EMPTY = new SandwichContents(Items.BREAD, List.of(), false);

    public static final Codec<SandwichContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("bread").forGetter(SandwichContents::bread),
            BuiltInRegistries.ITEM.byNameCodec().listOf()
                    .validate(list -> list.size() <= MAX ? DataResult.success(list) : DataResult.error(() -> "At most " + MAX + " fillings"))
                    .fieldOf("fillings").forGetter(SandwichContents::fillings),
            Codec.BOOL.optionalFieldOf("toasted", false).forGetter(SandwichContents::toasted)
    ).apply(instance, SandwichContents::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, SandwichContents> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.registry(Registries.ITEM), SandwichContents::bread,
            ByteBufCodecs.registry(Registries.ITEM).apply(ByteBufCodecs.list(MAX)), SandwichContents::fillings,
            ByteBufCodecs.BOOL, SandwichContents::toasted,
            SandwichContents::new);

    public SandwichContents {
        fillings = List.copyOf(fillings);
    }

    /** The same sandwich, toasted. */
    public SandwichContents toast() {
        return new SandwichContents(bread, fillings, true);
    }

    /** Each different filling once, in the order they went on. */
    public List<Item> distinctFillings() {
        return List.copyOf(new LinkedHashSet<>(fillings));
    }

    // --- What it's called

    /**
     * What it's called: a Grilled Cheese (toasted, just cheese), a BLT (bacon, lettuce and tomato), a Club Sandwich (toasted,
     * three or more fillings, one a meat), otherwise after its one or two fillings ("Aged Cheese and Smoked Ham Sandwich"), or
     * a Stacked Sandwich with three or more. Toasted ones say so.
     */
    public Component name() {
        List<Item> distinct = distinctFillings();
        String key = "item.reikosfarming.sandwich";
        if (distinct.isEmpty()) {
            return Component.translatable(key);
        }
        if (toasted && fillings.stream().allMatch(filling -> is(filling, ModTags.Items.CHEESE))) {
            return Component.translatable(key + ".grilled_cheese");
        }
        Component name;
        if (isBlt(distinct)) {
            name = Component.translatable(key + ".blt");
        } else if (toasted && distinct.size() >= 3 && distinct.stream().anyMatch(filling -> is(filling, Sandwiches.MEATS))) {
            return Component.translatable(key + ".club");
        } else if (distinct.size() == 1) {
            name = Component.translatable(key + ".one", distinct.get(0).getDescription());
        } else if (distinct.size() == 2) {
            name = Component.translatable(key + ".two", distinct.get(0).getDescription(), distinct.get(1).getDescription());
        } else {
            name = Component.translatable(key + ".stacked");
        }
        return toasted ? Component.translatable(key + ".toasted", name) : name;
    }

    private static boolean isBlt(List<Item> distinct) {
        return distinct.size() == 3 && distinct.stream().anyMatch(filling -> is(filling, Sandwiches.BACON))
                && distinct.stream().anyMatch(filling -> is(filling, Sandwiches.LETTUCE))
                && distinct.stream().anyMatch(filling -> is(filling, Sandwiches.TOMATOES));
    }

    @SuppressWarnings("deprecation")
    private static boolean is(Item item, TagKey<Item> tag) {
        return item.builtInRegistryHolder().is(tag);
    }

    // --- How filling it is

    /** How filling it is: everything in it together, plus a bonus for each different filling past the first and for toasting. */
    public FoodProperties food() {
        FoodProperties breadFood = foodOf(bread, 5, 6.0F);
        int nutrition = breadFood.nutrition();
        float saturation = breadFood.saturation();
        List<FoodProperties.PossibleEffect> effects = new ArrayList<>(breadFood.effects());
        for (Item filling : fillings) {
            FoodProperties food = foodOf(filling, 1, 0.4F);
            nutrition += food.nutrition();
            saturation += food.saturation();
            effects.addAll(food.effects());
        }
        int bonus = Math.min(3, Math.max(0, distinctFillings().size() - 1)) + (toasted ? 1 : 0);
        nutrition = Math.min(MAX_NUTRITION, nutrition + bonus);
        saturation = Math.min(nutrition * 2.0F, saturation + bonus * 1.2F);
        float eatSeconds = Math.min(4.0F, 1.6F + 0.4F * Math.max(0, fillings.size() - 1));
        return new FoodProperties(nutrition, saturation, false, eatSeconds, Optional.empty(), List.copyOf(effects));
    }

    /** What {@code item} is worth as food on its own, or a small default for things that aren't food by themselves. */
    private static FoodProperties foodOf(Item item, int nutrition, float saturation) {
        FoodProperties food = item.components().get(DataComponents.FOOD);
        return food != null ? food : new FoodProperties(nutrition, saturation, false, 1.6F, Optional.empty(), List.of());
    }

    /** The sandwich as an item: it carries these contents, its name and how filling it is. */
    public ItemStack toStack() {
        ItemStack stack = new ItemStack(Sandwiches.SANDWICH.get());
        stack.set(Sandwiches.CONTENTS.get(), this);
        stack.set(DataComponents.FOOD, food());
        return stack;
    }
}
