package io.github.reiko45.reikosfarming.meadow;

import net.minecraft.core.Holder;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.material.MapColor;

/**
 * The five wildflowers a meadow is sown with. Each is a small flower like a dandelion (it goes in a flower pot, makes a dye
 * and flavours suspicious stew), and each gives honey its own flavour when bees feed on a meadow of it.
 */
public enum WildflowerKind implements StringRepresentable {
    /** Low white clover heads on three-leaved stems: Clover Honey, mild and filling. */
    CLOVER("clover", MobEffects.SATURATION, 0.35F, DyeColor.WHITE, MapColor.SNOW, HoneyFlavor.CLOVER),
    /** Purple spikes of lavender: Lavender Honey, which settles a sore head. */
    LAVENDER("lavender", MobEffects.REGENERATION, 8.0F, DyeColor.PURPLE, MapColor.COLOR_PURPLE, HoneyFlavor.LAVENDER),
    /** Tiny pink-purple bells of heather: Heather Honey, thick and strong. */
    HEATHER("heather", MobEffects.SLOW_FALLING, 6.0F, DyeColor.MAGENTA, MapColor.COLOR_MAGENTA, HoneyFlavor.HEATHER),
    /** Pale pink buckwheat sprays: Buckwheat Honey, dark and rich. */
    BUCKWHEAT("buckwheat", MobEffects.ABSORPTION, 6.0F, DyeColor.PINK, MapColor.COLOR_PINK, HoneyFlavor.BUCKWHEAT),
    /** Tall magenta fireweed: Fireweed Honey, light and buttery. */
    FIREWEED("fireweed", MobEffects.FIRE_RESISTANCE, 4.0F, DyeColor.RED, MapColor.COLOR_RED, HoneyFlavor.FIREWEED);

    private final String name;
    private final Holder<MobEffect> stewEffect;
    private final float stewSeconds;
    private final DyeColor dye;
    private final MapColor mapColor;
    private final HoneyFlavor honey;

    WildflowerKind(String name, Holder<MobEffect> stewEffect, float stewSeconds, DyeColor dye, MapColor mapColor, HoneyFlavor honey) {
        this.name = name;
        this.stewEffect = stewEffect;
        this.stewSeconds = stewSeconds;
        this.dye = dye;
        this.mapColor = mapColor;
        this.honey = honey;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** What the flower adds to suspicious stew. */
    public Holder<MobEffect> stewEffect() {
        return stewEffect;
    }

    /** For how long, in seconds. */
    public float stewSeconds() {
        return stewSeconds;
    }

    /** The dye the flower crafts into. */
    public DyeColor dye() {
        return dye;
    }

    public MapColor mapColor() {
        return mapColor;
    }

    /** The honey a meadow of this flower gives. */
    public HoneyFlavor honey() {
        return honey;
    }
}
