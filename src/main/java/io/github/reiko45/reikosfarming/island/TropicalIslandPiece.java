package io.github.reiko45.reikosfarming.island;

import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * A tropical island: a hill of old lava with grass and flowers on it, white sand all round, a mud hole, palms, cactus, and a shelf under the
 * water for coral to grow on. Its animals are there from the start: giant tortoises, coconut crabs, a colony of blue-footed boobies on
 * their nests, and a few frigatebirds. What the crabs have carried off lies buried by one of the palms.
 */
public class TropicalIslandPiece extends StructurePiece {
    private final BlockPos middle;
    private final IslandShape shape;

    public TropicalIslandPiece(BlockPos middle, long seed) {
        super(Islands.ISLAND_PIECE.get(), 0, new BoundingBox(middle.getX() - IslandShape.REACH, middle.getY() - IslandShape.DEEP, middle.getZ() - IslandShape.REACH,
                middle.getX() + IslandShape.REACH, middle.getY() + IslandShape.TOP, middle.getZ() + IslandShape.REACH));
        this.middle = middle;
        this.shape = new IslandShape(seed);
    }

    public TropicalIslandPiece(CompoundTag tag) {
        super(Islands.ISLAND_PIECE.get(), tag);
        middle = NbtUtils.readBlockPos(tag, "Middle").orElse(BlockPos.ZERO);
        shape = new IslandShape(tag.getLong("Seed"));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.put("Middle", NbtUtils.writeBlockPos(middle));
        tag.putLong("Seed", shape.seed);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pos) {
        for (int x = Math.max(box.minX(), boundingBox.minX()); x <= Math.min(box.maxX(), boundingBox.maxX()); x++) {
            for (int z = Math.max(box.minZ(), boundingBox.minZ()); z <= Math.min(box.maxZ(), boundingBox.maxZ()); z++) {
                column(level, x, z);
            }
        }
        for (int i = 0; i < shape.palms.size(); i++) {
            RandomSource own = RandomSource.create(shape.seed + i * 31L);
            int height = CoconutPalms.SHORTEST + own.nextInt(CoconutPalms.TALLEST - CoconutPalms.SHORTEST + 1);
            for (Map.Entry<BlockPos, BlockState> part : CoconutPalms.plan(at(shape.palms.get(i)), height, own).entrySet()) {
                if (box.isInside(part.getKey()) && level.getBlockState(part.getKey()).canBeReplaced()) {
                    level.setBlock(part.getKey(), part.getValue(), Block.UPDATE_CLIENTS);
                }
            }
        }
        for (BlockPos spot : shape.cactuses) {
            RandomSource own = RandomSource.create(shape.seed ^ spot.asLong());
            int height = 2 + own.nextInt(2);
            for (int up = 0; up < height; up++) {
                BlockPos part = at(spot).above(up);
                if (box.isInside(part) && level.getBlockState(part).canBeReplaced() && Blocks.CACTUS.defaultBlockState().canSurvive(level, part)) {
                    level.setBlock(part, Blocks.CACTUS.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        hoard(level, box);
        for (BlockPos spot : shape.nests) {
            BlockPos nest = at(spot);
            if (box.isInside(nest)) {
                level.setBlock(nest, Islands.BOOBY_NEST.get().defaultBlockState().setValue(BoobyNestBlock.GUANO, 1 + random.nextInt(BoobyNestBlock.MAX_GUANO))
                        .setValue(BoobyNestBlock.EGGS, random.nextInt(BoobyNestBlock.MAX_EGGS + 1)), Block.UPDATE_CLIENTS);
                for (String kind : BoobyEntity.KINDS) {
                    if (animal(level, box, Islands.BOOBY.get(), nest, random) instanceof BoobyEntity booby) {
                        booby.setKind(kind);
                        booby.setHome(nest.below());
                    }
                }
            }
        }
        shape.tortoises.forEach(spot -> animal(level, box, Islands.GIANT_TORTOISE.get(), at(spot), random));
        shape.crabs.forEach(spot -> animal(level, box, Islands.COCONUT_CRAB.get(), at(spot), random));
        shape.roosts.forEach(spot -> animal(level, box, Islands.FRIGATEBIRD.get(), at(spot), random));
    }

    private BlockPos at(BlockPos spot) {
        return middle.offset(spot);
    }

    /** One column of it, from the top down to whatever's there already. */
    private void column(WorldGenLevel level, int x, int z) {
        int dx = x - middle.getX();
        int dz = z - middle.getZ();
        if (dx * dx + dz * dz > IslandShape.REACH * IslandShape.REACH) {
            return;
        }
        int height = shape.height(dx, dz);
        IslandShape.Ground ground = shape.ground(dx, dz);
        // The same for the same column, whichever chunk is asking.
        RandomSource random = RandomSource.create(shape.seed ^ BlockPos.asLong(dx, 0, dz) * 0x9E3779B97F4A7C15L);
        random.nextInt();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(x, middle.getY() + height, z);
        for (int down = 0; at.getY() > boundingBox.minY() && !isSolid(level.getBlockState(at)); down++) {
            level.setBlock(at, layer(ground, down, random), Block.UPDATE_CLIENTS);
            at.move(Direction.DOWN);
        }
        BlockPos above = new BlockPos(x, middle.getY() + height + 1, z);
        if (ground == IslandShape.Ground.GRASS && level.getBlockState(above).isAir() && level.getBlockState(above.below()).is(Blocks.GRASS_BLOCK)) {
            BlockState plant = plant(random);
            if (!plant.isAir() && shape.palms.stream().noneMatch(palm -> palm.getX() == dx && palm.getZ() == dz)) {
                level.setBlock(above, plant, Block.UPDATE_CLIENTS);
            }
        }
    }

    private static boolean isSolid(BlockState state) {
        return state.blocksMotion() && state.getFluidState().isEmpty();
    }

    private static BlockState layer(IslandShape.Ground ground, int down, RandomSource random) {
        BlockState lava = (random.nextInt(4) == 0 ? Blocks.TUFF : random.nextInt(5) == 0 ? Blocks.SMOOTH_BASALT : Blocks.BASALT).defaultBlockState();
        return switch (ground) {
            case GRASS -> down == 0 ? Blocks.GRASS_BLOCK.defaultBlockState() : down < 3 ? Blocks.DIRT.defaultBlockState() : lava;
            case BARE -> down < 2 ? Blocks.COARSE_DIRT.defaultBlockState() : lava;
            case SAND -> down < 3 ? Blocks.SAND.defaultBlockState() : down < 5 ? Blocks.SANDSTONE.defaultBlockState() : lava;
            case SEABED -> down < 2 ? Blocks.SAND.defaultBlockState() : down < 4 ? Blocks.SANDSTONE.defaultBlockState() : lava;
            case MUD -> down < 2 ? Blocks.MUD.defaultBlockState() : lava;
            case POOL -> down == 0 ? Blocks.WATER.defaultBlockState() : down < 3 ? Blocks.MUD.defaultBlockState() : lava;
            case ROCK -> lava;
        };
    }

    private static BlockState plant(RandomSource random) {
        int pick = random.nextInt(100);
        return (pick < 24 ? Blocks.SHORT_GRASS : pick < 34 ? Blocks.FERN : pick < 37 ? Blocks.FLOWERING_AZALEA : pick < 39 ? Blocks.AZALEA : pick < 42 ? Blocks.ORANGE_TULIP
                : pick < 45 ? Blocks.POPPY : pick < 47 ? Blocks.ALLIUM : Blocks.AIR).defaultBlockState();
    }

    /** What the crabs have carried off, a block under the sand by one of the palms. */
    private void hoard(WorldGenLevel level, BoundingBox box) {
        int y = shape.height(shape.hoard.getX(), shape.hoard.getZ());
        BlockPos at = middle.offset(shape.hoard.getX(), y - 1, shape.hoard.getZ());
        if (box.isInside(at)) {
            level.setBlock(at, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP), Block.UPDATE_CLIENTS);
            RandomizableContainer.setBlockEntityLootTable(level, RandomSource.create(shape.seed), at, Islands.ROBBER_CRAB_HOARD);
        }
    }

    /** One of its animals, if {@code pos} is in the part that's being built. Returns it, or null. */
    @Nullable
    private static <T extends Mob> T animal(WorldGenLevel level, BoundingBox box, EntityType<T> type, BlockPos pos, RandomSource random) {
        T animal = box.isInside(pos) ? type.create(level.getLevel()) : null;
        if (animal != null) {
            animal.moveTo(pos.getX() + 0.5, pos.getY() + 0.05, pos.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
            animal.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
            level.addFreshEntityWithPassengers(animal);
        }
        return animal;
    }
}
