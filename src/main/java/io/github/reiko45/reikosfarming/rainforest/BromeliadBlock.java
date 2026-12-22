package io.github.reiko45.reikosfarming.rainforest;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A bromeliad: a rosette of stiff leaves round a bright flower, with rain standing in the middle of it. A poison dart frog brings its
 * tadpole here to grow up ({@link DartFrogEntity}); after {@code dartFrogTadpoleTime} a froglet climbs out. It grows on the forest floor,
 * and on logs.
 */
public class BromeliadBlock extends BushBlock {
    public static final MapCodec<BromeliadBlock> CODEC = simpleCodec(BromeliadBlock::new);
    /** The tadpole in its pool: 0 for none, or one more than its kind's place among {@link DartFrogEntity.Kind}. */
    public static final IntegerProperty TADPOLE = IntegerProperty.create("tadpole", 0, DartFrogEntity.Kind.COUNT);
    private static final VoxelShape SHAPE = box(2.0, 0.0, 2.0, 14.0, 11.0, 14.0);

    public BromeliadBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(TADPOLE, 0));
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TADPOLE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return super.mayPlaceOn(state, level, pos) || state.is(BlockTags.LOGS);
    }

    /** Puts a {@code kind} tadpole in the pool at {@code pos}. Returns whether there was room. */
    public static boolean putIn(ServerLevel level, BlockPos pos, DartFrogEntity.Kind kind) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BromeliadBlock) || state.getValue(TADPOLE) != 0) {
            return false;
        }
        level.setBlock(pos, state.setValue(TADPOLE, kind.ordinal() + 1), UPDATE_ALL);
        level.scheduleTick(pos, state.getBlock(), Rainforest.tadpoleTime());
        level.playSound(null, pos, SoundEvents.FROG_LAY_SPAWN, SoundSource.BLOCKS, 0.6F, 1.5F);
        return true;
    }

    /** The tadpole has grown up: a froglet climbs out. */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int tadpole = state.getValue(TADPOLE);
        if (tadpole == 0) {
            return;
        }
        level.setBlock(pos, state.setValue(TADPOLE, 0), UPDATE_ALL);
        DartFrogEntity froglet = Rainforest.DART_FROG.get().create(level);
        if (froglet != null) {
            froglet.setKind(DartFrogEntity.Kind.byId(tadpole - 1));
            froglet.setAge(AgeableMob.BABY_START_AGE);
            froglet.setToxic(false); // it's had no ants or termites yet
            froglet.setPersistenceRequired();
            froglet.moveTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
            level.addFreshEntity(froglet);
        }
        level.playSound(null, pos, SoundEvents.TADPOLE_GROW_UP, SoundSource.BLOCKS, 0.8F, 1.3F);
    }

    /** Now and then a drop falls into its pool. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(state.getValue(TADPOLE) > 0 ? 8 : 30) == 0) {
            level.addParticle(ParticleTypes.SPLASH, pos.getX() + 0.4 + random.nextDouble() * 0.2, pos.getY() + 0.35, pos.getZ() + 0.4 + random.nextDouble() * 0.2, 0.0, 0.05, 0.0);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
