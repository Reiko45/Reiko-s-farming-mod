package io.github.reiko45.reikosfarming.worldbread;

import com.mojang.serialization.MapCodec;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Griddle: a flat, seasoned cast-iron plate set right on top of a fire, for flatbreads cooked dry and quick.
 *
 * <ul>
 *   <li>Dough cooks into Flour Tortillas, Masa Dough into Corn Tortillas (HarvestCraft's Tortillas, with its Food Extended), Soda
 *       Bread Dough into Soda Farls, cornmeal into Johnnycakes and batter into Crumpets.</li>
 *   <li>Four things fit; right-click to lay one on, right-click with an empty hand to take off what's done.</li>
 *   <li>It only cooks over something hot and lit right below it, like a Toaster Rack: a campfire, fire, magma, a Charcoal Brazier
 *       (faster), or a lit furnace, smoker or stove. It sizzles while it works.</li>
 *   <li>Hoppers and pipes can lay things on it and take what's done off.</li>
 * </ul>
 */
public class GriddleBlock extends CookSpotsBlock {
    public static final MapCodec<GriddleBlock> CODEC = simpleCodec(GriddleBlock::new);
    /** Whether something on it is cooking over a fire: wisps of steam and a sizzle. */
    public static final BooleanProperty SIZZLING = BooleanProperty.create("sizzling");
    private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 2.0, 15.0);

    public GriddleBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(SIZZLING, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SIZZLING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GriddleBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, WorldBreads.GRIDDLE_BLOCK_ENTITY.get(), CookSpotsBlockEntity::serverTick);
    }

    @Override
    protected SoundEvent putSound() {
        return SoundEvents.WOOL_PLACE;
    }

    @Override
    protected SoundEvent takeSound() {
        return SoundEvents.ITEM_PICKUP;
    }

    // --- A sizzle and a wisp of steam while it cooks

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(SIZZLING)) {
            return;
        }
        if (random.nextInt(3) == 0) {
            double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.7;
            double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.7;
            level.addParticle(ParticleTypes.WHITE_SMOKE, x, pos.getY() + 0.2, z, 0.0, 0.015, 0.0);
        }
        if (random.nextInt(25) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS,
                    0.08F, 1.6F + random.nextFloat() * 0.3F, false);
        }
    }
}
