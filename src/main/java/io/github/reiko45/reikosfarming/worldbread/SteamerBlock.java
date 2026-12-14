package io.github.reiko45.reikosfarming.worldbread;

import com.mojang.serialization.MapCodec;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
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
 * A Bamboo Steamer: round woven bamboo baskets set on a cauldron of water over a fire, for buns and dumplings steamed soft.
 *
 * <ul>
 *   <li>Dough steams into Steamed Buns, Raw Pork Buns into Pork Buns, Raw Dumplings into Dumplings and Raw Tamales into
 *       Tamales.</li>
 *   <li>Four things fit in a steamer. Stack up to three steamers on one pot; the top one wears the lid.</li>
 *   <li>It only steams on a water cauldron with something hot and lit right below the cauldron: a campfire, fire, magma, a
 *       Charcoal Brazier, or a lit furnace or stove. Steam pours off it while it works, and boils the water away bit by bit.</li>
 *   <li>Right-click to put something in, right-click with an empty hand to take out what's done. Hoppers and pipes work too.</li>
 * </ul>
 */
public class SteamerBlock extends CookSpotsBlock {
    public static final MapCodec<SteamerBlock> CODEC = simpleCodec(SteamerBlock::new);
    /** Whether it's steaming: steam pours off it. */
    public static final BooleanProperty STEAMING = BooleanProperty.create("steaming");
    /** Whether it wears the lid: nothing is stacked on it. */
    public static final BooleanProperty LID = BooleanProperty.create("lid");
    private static final VoxelShape SHAPE = Block.box(1.0, 0.0, 1.0, 15.0, 16.0, 15.0);

    public SteamerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(STEAMING, false).setValue(LID, true));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(STEAMING, LID);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(LID, !context.getLevel().getBlockState(context.getClickedPos().above()).is(this));
    }

    /** The top steamer of a stack wears the lid. */
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        if (direction == Direction.UP) {
            return state.setValue(LID, !neighborState.is(this));
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SteamerBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, WorldBreads.BAMBOO_STEAMER_BLOCK_ENTITY.get(), CookSpotsBlockEntity::serverTick);
    }

    @Override
    protected SoundEvent putSound() {
        return SoundEvents.BAMBOO_WOOD_PLACE;
    }

    @Override
    protected SoundEvent takeSound() {
        return SoundEvents.BAMBOO_WOOD_HIT;
    }

    // --- Steam pouring off it

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(STEAMING)) {
            return;
        }
        if (state.getValue(LID)) {
            // Steam rises from round the lid.
            for (int i = 0; i < 2; i++) {
                double angle = random.nextDouble() * Math.PI * 2.0;
                double x = pos.getX() + 0.5 + Math.cos(angle) * 0.35;
                double z = pos.getZ() + 0.5 + Math.sin(angle) * 0.35;
                level.addParticle(ParticleTypes.CLOUD, x, pos.getY() + 0.9, z, 0.0, 0.03 + random.nextDouble() * 0.02, 0.0);
            }
        } else if (random.nextInt(3) == 0) {
            // A wisp escapes between the tiers.
            double angle = random.nextDouble() * Math.PI * 2.0;
            level.addParticle(ParticleTypes.WHITE_SMOKE, pos.getX() + 0.5 + Math.cos(angle) * 0.45, pos.getY() + 0.5,
                    pos.getZ() + 0.5 + Math.sin(angle) * 0.45, Math.cos(angle) * 0.01, 0.02, Math.sin(angle) * 0.01);
        }
    }
}
