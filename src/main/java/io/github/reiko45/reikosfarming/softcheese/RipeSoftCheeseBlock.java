package io.github.reiko45.reikosfarming.softcheese;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.dairy.AgedCheeseWheelBlock;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A ripe Brie, Camembert or Blue Cheese, its rind grown. Like an {@link AgedCheeseWheelBlock aged cheese wheel} it's cut into
 * {@value AgedCheeseWheelBlock#SLICES} wedges with an empty hand, and broken whole drops itself, broken cut the wedges left;
 * only its shape is its own.
 */
public class RipeSoftCheeseBlock extends AgedCheeseWheelBlock {
    public static final MapCodec<RipeSoftCheeseBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("slice").forGetter(cheese -> cheese.slice()),
            CheeseShape.CODEC.fieldOf("shape").forGetter(cheese -> cheese.shape),
            propertiesCodec()
    ).apply(instance, (slice, shape, properties) -> new RipeSoftCheeseBlock(properties, () -> slice, shape)));

    private final CheeseShape shape;
    private final VoxelShape[] shapes = new VoxelShape[SLICES];

    public RipeSoftCheeseBlock(Properties properties, Supplier<? extends Item> wedge, CheeseShape shape) {
        super(properties, wedge);
        this.shape = shape;
        for (int cut = 0; cut < SLICES; cut++) {
            shapes[cut] = shape.shape(cut, SLICES);
        }
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    public CheeseShape cheeseShape() {
        return shape;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes[state.getValue(CUT)];
    }
}
