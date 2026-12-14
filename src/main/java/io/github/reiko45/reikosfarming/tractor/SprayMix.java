package io.github.reiko45.reikosfarming.tractor;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.compost.CompostTea;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.Fertilizers;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * What a {@link SprayerBoomEntity Sprayer Boom} can have in its tank, one at a time: water, Compost Tea, Crop Spray, or one
 * of the three soil fertilizers mixed with water. Each costs {@link #perBlock()} mB for every block of the field it treats.
 */
public enum SprayMix implements StringRepresentable {
    /** Wets farmland, and gives the crops on it a chance of an extra growth tick, like a watering can. */
    WATER("water", 0x3F76E4, null),
    /** Works Growth Fertilizer into farmland that hasn't any, like a sprinkler spraying tea. */
    COMPOST_TEA("compost_tea", CompostTea.COLOR & 0xFFFFFF, null),
    /** Cures blight and pests, and keeps them away for a day, like the hand Sprayer. */
    CROP_SPRAY("crop_spray", 0x7CC8B0, null),
    GROWTH_FERTILIZER("growth_fertilizer", 0x6DBA45, FertilizerType.GROWTH),
    QUALITY_FERTILIZER("quality_fertilizer", 0xE2B93B, FertilizerType.QUALITY),
    YIELD_FERTILIZER("yield_fertilizer", 0xC9773C, FertilizerType.YIELD);

    public static final Codec<SprayMix> CODEC = StringRepresentable.fromEnum(SprayMix::values);
    public static final StreamCodec<ByteBuf, SprayMix> STREAM_CODEC = ByteBufCodecs.idMapper(id -> values()[id], SprayMix::ordinal);

    /** Water a block of farmland takes, in mB. */
    public static final int WATER_PER_BLOCK = 5;
    /** Crop Spray a crop takes, in mB: a bottle sprays 125 crops. */
    public static final int CROP_SPRAY_PER_CROP = 2;
    /** Fertilizer mix a block of farmland takes, in mB: one fertilizer, mixed in, covers ten blocks. */
    public static final int FERTILIZER_PER_BLOCK = 25;
    /** What a bottle of Crop Spray or a bag of fertilizer adds to the tank, in mB. */
    public static final int PER_ITEM = 250;

    private final String name;
    private final int color;
    @Nullable
    private final FertilizerType fertilizer;

    SprayMix(String name, int color, @Nullable FertilizerType fertilizer) {
        this.name = name;
        this.color = color;
        this.fertilizer = fertilizer;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** Its colour, for the boom's gauge and its spray (RGB). */
    public int color() {
        return color;
    }

    /** The fertilizer it works into the soil, or null if it isn't a fertilizer. */
    @Nullable
    public FertilizerType fertilizer() {
        return fertilizer;
    }

    /** The fluid it is, for water and Compost Tea, which pour in and out by the bucket; null for the mixes made from items. */
    @Nullable
    public Fluid fluid() {
        return switch (this) {
            case WATER -> Fluids.WATER;
            case COMPOST_TEA -> CompostTea.SOURCE.get();
            default -> null;
        };
    }

    /** How much of it one block of the field takes, in mB. */
    public int perBlock() {
        return switch (this) {
            case WATER -> WATER_PER_BLOCK;
            case COMPOST_TEA -> Math.max(1, Config.COMPOST_TEA_PER_FARMLAND.get());
            case CROP_SPRAY -> CROP_SPRAY_PER_CROP;
            default -> FERTILIZER_PER_BLOCK;
        };
    }

    /** Its name, for messages: "Water", "Growth Fertilizer mix". */
    public Component displayName() {
        return Component.translatable("spray_mix.reikosfarming." + name);
    }

    /** The mix a fluid is, if it's water or Compost Tea. */
    @Nullable
    public static SprayMix ofFluid(FluidStack stack) {
        if (stack.is(Fluids.WATER)) {
            return WATER;
        }
        return CompostTea.isTea(stack) ? COMPOST_TEA : null;
    }

    /** The mix an item goes into the tank as, {@value #PER_ITEM} mB of it: Crop Spray, or a soil fertilizer. Null for anything else. */
    @Nullable
    public static SprayMix ofItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        if (stack.is(ModRegistries.CROP_SPRAY.get())) {
            return CROP_SPRAY;
        }
        for (SprayMix mix : values()) {
            if (mix.fertilizer != null && stack.is(Fertilizers.item(mix.fertilizer).get())) {
                return mix;
            }
        }
        return null;
    }
}
