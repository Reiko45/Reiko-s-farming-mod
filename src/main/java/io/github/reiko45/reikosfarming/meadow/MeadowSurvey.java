package io.github.reiko45.reikosfarming.meadow;

import io.github.reiko45.reikosfarming.fruit.CitrusPotBlock;
import java.util.EnumMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * The flowers around a beehive, counted for its honey: how many there are, and how many give each flavour.
 *
 * <p>Everything within {@value #RADIUS} blocks across (and {@value #HEIGHT} up or down) that bees feed on counts: anything
 * in {@code #minecraft:flowers} (a tall flower once), anything that gives a flavour, and Citrus Pots, but only while their
 * trees are in blossom or fruit. With fewer than {@value #MIN_FLOWERS} flowers the honey is plain. Otherwise, a flavour that
 * has at least half the flowers to itself is the honey's flavour, and a mix with no such flavour makes Wildflower Honey.
 *
 * <p>An Apiary in a real meadow ({@value #MEADOW_FLOWERS} flowers or more) also does better: see {@link Meadows}.
 */
public record MeadowSurvey(int flowers, Map<HoneyFlavor, Integer> counts) {
    /** How far from the hive flowers count, across. */
    public static final int RADIUS = 8;
    /** How far up or down. */
    public static final int HEIGHT = 3;
    /** The fewest flowers that give honey a flavour. */
    public static final int MIN_FLOWERS = 6;
    /** The fewest flowers that make a meadow good enough to feed an Apiary's bees better. */
    public static final int MEADOW_FLOWERS = 12;
    /** No flowers at all. */
    public static final MeadowSurvey NONE = new MeadowSurvey(0, Map.of());

    /** Counts the flowers around the hive at {@code hive}. */
    public static MeadowSurvey around(Level level, BlockPos hive) {
        int flowers = 0;
        Map<HoneyFlavor, Integer> counts = new EnumMap<>(HoneyFlavor.class);
        for (BlockPos pos : BlockPos.betweenClosed(hive.offset(-RADIUS, -HEIGHT, -RADIUS), hive.offset(RADIUS, HEIGHT, RADIUS))) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || !isFlower(state)) {
                continue;
            }
            flowers++;
            HoneyFlavor flavor = flavorOf(state);
            if (flavor != null) {
                counts.merge(flavor, 1, Integer::sum);
            }
        }
        return new MeadowSurvey(flowers, counts);
    }

    /** Whether bees feed on {@code state}: a flower (the bottom of a tall one), a flowering sunflower, or a citrus tree in blossom. */
    public static boolean isFlower(BlockState state) {
        if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) {
            return false;
        }
        if (state.getBlock() instanceof CitrusPotBlock) {
            return CitrusPotBlock.isInBlossom(state);
        }
        if (state.getBlock() instanceof CropBlock crop && !crop.isMaxAge(state)) {
            return false; // a sunflower crop only once it has its head
        }
        return state.is(BlockTags.FLOWERS) || flavorOf(state) != null;
    }

    /** The honey flavour {@code state} gives, if any (Wildflower Honey comes from no flower in particular). */
    @Nullable
    public static HoneyFlavor flavorOf(BlockState state) {
        if (state.getBlock() instanceof CitrusPotBlock && !state.getValue(CitrusPotBlock.TREE).isCitrus()) {
            return null; // an olive in blossom feeds bees, but it's no citrus
        }
        for (HoneyFlavor flavor : HoneyFlavor.values()) {
            if (flavor.flowers() != null && state.is(flavor.flowers())) {
                return flavor;
            }
        }
        return null;
    }

    /** How many of the flowers give {@code flavor}. */
    public int count(HoneyFlavor flavor) {
        return counts.getOrDefault(flavor, 0);
    }

    /** Whether there are flowers enough to feed an Apiary's bees better. */
    public boolean isMeadow() {
        return flowers >= MEADOW_FLOWERS;
    }

    /** The honey's flavour, or null for plain honey (too few flowers). */
    @Nullable
    public HoneyFlavor flavor() {
        if (flowers < MIN_FLOWERS) {
            return null;
        }
        HoneyFlavor best = null;
        int most = 0;
        for (HoneyFlavor flavor : HoneyFlavor.values()) {
            if (flavor != HoneyFlavor.WILDFLOWER && count(flavor) > most) {
                best = flavor;
                most = count(flavor);
            }
        }
        return best != null && most * 2 >= flowers ? best : HoneyFlavor.WILDFLOWER;
    }
}
