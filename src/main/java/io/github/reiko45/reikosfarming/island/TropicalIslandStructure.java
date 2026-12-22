package io.github.reiko45.reikosfarming.island;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** Where a {@link TropicalIslandPiece tropical island} rises out of the sea: in open water, a good way from any other land. */
public class TropicalIslandStructure extends Structure {
    public static final MapCodec<TropicalIslandStructure> CODEC = simpleCodec(TropicalIslandStructure::new);
    /** How deep the sea has to be where it stands, in blocks. */
    public static final int DEPTH = 8;
    /** How far from its middle there may be no other land, in blocks. */
    private static final int[] CLEAR = {24, 48};

    public TropicalIslandStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int x = context.chunkPos().getMiddleBlockX();
        int z = context.chunkPos().getMiddleBlockZ();
        int sea = context.chunkGenerator().getSeaLevel();
        if (floor(context, x, z) > sea - DEPTH) {
            return Optional.empty();
        }
        for (int away : CLEAR) {
            for (int side = 0; side < 8; side++) {
                double angle = side * Math.PI / 4.0;
                if (floor(context, x + (int) (Math.cos(angle) * away), z + (int) (Math.sin(angle) * away)) > sea - 3) {
                    return Optional.empty();
                }
            }
        }
        BlockPos middle = new BlockPos(x, sea, z);
        return Optional.of(new GenerationStub(middle, builder -> builder.addPiece(new TropicalIslandPiece(middle, context.random().nextLong()))));
    }

    private static int floor(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
    }

    @Override
    public StructureType<?> type() {
        return Islands.ISLAND_TYPE.get();
    }
}
