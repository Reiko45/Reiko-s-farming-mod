package io.github.reiko45.reikosfarming.fruit;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.tags.ModTags;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * What grows in a Citrus Pot: nothing yet, or a lemon, lime, orange or grapefruit tree, or a little olive tree (not a citrus,
 * but just as happy in a pot) for Olive Tapenade and Olive Oil.
 *
 * <p>HarvestCraft 2 Trees grows the same five on full-size trees. When it's installed (and the integration is on), a potted
 * tree gives its fruit instead of this mod's, so there's only one lemon in the game and every HarvestCraft recipe takes it.
 */
public enum CitrusKind implements StringRepresentable {
    NONE("none"),
    LEMON("lemon"),
    LIME("lime"),
    ORANGE("orange"),
    GRAPEFRUIT("grapefruit"),
    OLIVE("olive");

    public static final Codec<CitrusKind> CODEC = StringRepresentable.fromEnum(CitrusKind::values);
    /** The trees: the four citrus and the olive. */
    public static final CitrusKind[] TREES = {LEMON, LIME, ORANGE, GRAPEFRUIT, OLIVE};

    private final String name;

    CitrusKind(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** This mod's fruit of this tree. */
    public Item ownFruit() {
        return GreenhouseFruits.FRUITS.get(this).get();
    }

    /** The seedling that plants this tree in a pot. */
    public Item seedling() {
        return GreenhouseFruits.SEEDLINGS.get(this).get();
    }

    /**
     * Any mod's fruit of this tree ({@code c:fruits/<name>}; for olives {@code c:crops/olive}, where HarvestCraft files them):
     * planting one in an empty pot sows its pips.
     */
    public TagKey<Item> fruitTag() {
        return isCitrus() ? ModTags.Items.fruit(name) : ModTags.Items.crop(name);
    }

    /** Whether this is a citrus tree: its blossom makes Citrus Blossom Honey. Not the olive, nor an empty pot. */
    public boolean isCitrus() {
        return this != NONE && this != OLIVE;
    }

    /** Whether HarvestCraft 2 Trees' citrus takes the place of this mod's. */
    public static boolean harvestCraftReplaces() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.TREES) && Config.HARVESTCRAFT_INTEGRATION.get();
    }

    /** What a tree in fruit gives: HarvestCraft's lemon (and so on) when it replaces this mod's, otherwise this mod's. */
    public Item produce() {
        if (harvestCraftReplaces()) {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.TREES, name + "item"));
            if (item != Items.AIR) {
                return item;
            }
        }
        return ownFruit();
    }

    /** The tree that {@code seedling} plants, or null if it isn't a citrus seedling. */
    @Nullable
    public static CitrusKind ofSeedling(Item seedling) {
        for (CitrusKind kind : TREES) {
            if (kind.seedling() == seedling) {
                return kind;
            }
        }
        return null;
    }
}
