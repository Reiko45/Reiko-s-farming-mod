package io.github.reiko45.reikosfarming.softcheese;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The round outline of a soft cheese, as columns from west to east like {@link io.github.reiko45.reikosfarming.dairy.CheeseWheelBlock#COLUMNS}:
 * a Brie is wide and flat, a Camembert small and deep, a Blue Cheese a tall drum. The blocks' outlines and models are built
 * from the same columns, cut from the west side as wedges are taken.
 */
public enum CheeseShape implements StringRepresentable {
    /** As wide as a cheese wheel, half as tall. */
    BRIE("brie", 3, new float[][] {{1, 3, 5, 11}, {3, 5, 3, 13}, {5, 11, 2, 14}, {11, 13, 3, 13}, {13, 15, 5, 11}}),
    /** A little round, eight pixels across and four deep. */
    CAMEMBERT("camembert", 4, new float[][] {{4, 5, 6, 10}, {5, 11, 4, 12}, {11, 12, 6, 10}}),
    /** A tall drum, ten across and eight high. */
    BLUE("blue", 8, new float[][] {{3, 4, 6, 10}, {4, 6, 4, 12}, {6, 10, 3, 13}, {10, 12, 4, 12}, {12, 13, 6, 10}});

    public static final Codec<CheeseShape> CODEC = StringRepresentable.fromEnum(CheeseShape::values);

    private final String name;
    private final int height;
    private final float[][] columns;

    CheeseShape(String name, int height, float[][] columns) {
        this.name = name;
        this.height = height;
        this.columns = columns;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** How tall it is, in sixteenths. */
    public int height() {
        return height;
    }

    /** Its columns from west to east: {x1, x2, z1, z2} in sixteenths. */
    public float[][] columns() {
        return columns;
    }

    /** How wide it is, from its west edge to its east edge, in sixteenths. */
    public float width() {
        return columns[columns.length - 1][1] - columns[0][0];
    }

    /** Where it's cut with {@code cut} of {@code slices} wedges gone, in sixteenths from the west side of the block. */
    public float cutX(int cut, int slices) {
        return columns[0][0] + width() * cut / slices;
    }

    /** Its outline with {@code cut} of its {@code slices} wedges cut off its west side. */
    public VoxelShape shape(int cut, int slices) {
        float cutX = cutX(cut, slices);
        VoxelShape shape = Shapes.empty();
        for (float[] column : columns) {
            if (column[1] > cutX) {
                shape = Shapes.or(shape, Block.box(Math.max(column[0], cutX), 0, column[2], column[1], height, column[3]));
            }
        }
        return shape;
    }
}
