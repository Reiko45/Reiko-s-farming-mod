package io.github.reiko45.reikosfarming.tractor;

import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.compost.CompostTea;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizerItem;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizers;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.soil.RichSoil;
import io.github.reiko45.reikosfarming.soil.Soils;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What a {@link RotaryTillerEntity Rotary Tiller} mixes into the soil from its hopper, and how far each item goes.
 *
 * <ul>
 *   <li><b>Vermicompost</b> makes the farmland rich, as it does spread by hand ({@link RichSoil}).</li>
 *   <li><b>Fertilizer</b> from the Compost Bin, and barn <b>Manure</b>, feed it: they work Growth Fertilizer into plain
 *       farmland, or farmland whose Growth Fertilizer is wearing off, as Compost Tea does. Farmland with Quality or Yield
 *       Fertilizer is left as it is.</li>
 *   <li><b>Growth, Quality and Yield Fertilizer</b> are worked in as they are by hand, taking the place of any other
 *       fertilizer there.</li>
 * </ul>
 *
 * Vermicompost and a fertilizer stack, as they do by hand, so the tiller mixes in one of each where it has both. An item
 * goes as far as a handful does when spread by hand, a 3×3 of farmland; Manure, which hasn't been rotted down into
 * Fertilizer, a third as far.
 */
public enum TillerCompost implements StringRepresentable {
    VERMICOMPOST("vermicompost", 9, null),
    COMPOST("compost", 9, FertilizerType.GROWTH),
    MANURE("manure", 3, FertilizerType.GROWTH),
    GROWTH_FERTILIZER("growth_fertilizer", 9, FertilizerType.GROWTH),
    QUALITY_FERTILIZER("quality_fertilizer", 9, FertilizerType.QUALITY),
    YIELD_FERTILIZER("yield_fertilizer", 9, FertilizerType.YIELD);

    public static final StringRepresentable.EnumCodec<TillerCompost> CODEC = StringRepresentable.fromEnum(TillerCompost::values);

    private final String name;
    private final int blocks;
    @Nullable
    private final FertilizerType fertilizer;

    TillerCompost(String name, int blocks, @Nullable FertilizerType fertilizer) {
        this.name = name;
        this.blocks = blocks;
        this.fertilizer = fertilizer;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** How many blocks of farmland one item goes. */
    public int blocks() {
        return blocks;
    }

    /** Whether it makes farmland rich (Vermicompost), rather than working a fertilizer in. */
    public boolean enriches() {
        return fertilizer == null;
    }

    /** Whether it feeds hungry farmland as Compost Tea does (Fertilizer and Manure), rather than going in like a bag of fertilizer. */
    private boolean feeds() {
        return this == COMPOST || this == MANURE;
    }

    /** What the tiller mixes in from {@code stack}, or null if it doesn't take it. */
    @Nullable
    public static TillerCompost of(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        if (stack.is(Soils.VERMICOMPOST.get())) {
            return VERMICOMPOST;
        }
        if (stack.is(ModRegistries.FERTILIZER.get())) {
            return COMPOST;
        }
        if (stack.is(Composting.MANURE.get())) {
            return MANURE;
        }
        if (stack.getItem() instanceof SoilFertilizerItem bag) {
            return switch (bag.type()) {
                case GROWTH -> GROWTH_FERTILIZER;
                case QUALITY -> QUALITY_FERTILIZER;
                case YIELD -> YIELD_FERTILIZER;
            };
        }
        return null;
    }

    /** Whether the tiller takes {@code stack} in its hopper. */
    public static boolean isCompost(ItemStack stack) {
        return of(stack) != null;
    }

    /** Whether mixing this into the farmland at {@code soil} would do it any good. */
    public boolean wanted(ServerLevel level, BlockPos soil) {
        BlockState state = level.getBlockState(soil);
        if (fertilizer == null) {
            return Soils.isFarmland(state) && Soils.get(level, soil).rich() < RichSoil.harvests();
        }
        if (feeds()) {
            return CompostTea.isHungry(state);
        }
        return SoilFertilizers.canFertilize(state) && !SoilFertilizers.isFullyFertilized(state, fertilizer);
    }

    /** Mixes this into the farmland at {@code soil}. Check {@link #wanted} first. */
    public void mixInto(ServerLevel level, BlockPos soil) {
        if (fertilizer == null) {
            Soils.set(level, soil, Soils.get(level, soil).withRich(RichSoil.harvests()));
        } else {
            SoilFertilizers.fertilizeSoil(level, soil, fertilizer, false, 0);
        }
    }
}
