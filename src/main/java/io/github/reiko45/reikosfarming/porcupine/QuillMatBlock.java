package io.github.reiko45.reikosfarming.porcupine;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Quill Mat: a thin board stuck all over with porcupine quills, laid on the ground. Animals that raid gardens and stores
 * ({@link Porcupines#QUILL_MAT_DETERS}) won't set foot on it, so a ring of them keeps a garden safe without a fence; monsters
 * blunder over it and are pricked, and so is anyone barefoot who doesn't tread carefully. Farm animals and their farmer in
 * boots step over it unharmed.
 */
public class QuillMatBlock extends Block {
    public static final MapCodec<QuillMatBlock> CODEC = simpleCodec(QuillMatBlock::new);
    /** How much it hurts to tread on. */
    public static final float DAMAGE = 1.0F;

    private static final VoxelShape SHAPE = box(0.0, 0.0, 0.0, 16.0, 3.0, 16.0);
    private static final VoxelShape COLLISION = box(0.0, 0.0, 0.0, 16.0, 1.0, 16.0);

    public QuillMatBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<QuillMatBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return COLLISION;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return type == PathComputationType.LAND;
    }

    /**
     * Something to be careful of: animals in {@link Porcupines#QUILL_MAT_DETERS} are set never to walk through it (see
     * {@link Porcupines}), and it costs everyone else nothing.
     */
    @Nullable
    @Override
    public PathType getBlockPathType(BlockState state, BlockGetter level, BlockPos pos, @Nullable Mob mob) {
        return PathType.DAMAGE_CAUTIOUS;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        return direction == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    /** Whether the quills prick {@code entity} as it treads on them. */
    public static boolean pricks(LivingEntity entity) {
        if (entity instanceof Player player) {
            return !player.isCrouching() && !player.getAbilities().invulnerable && player.getItemBySlot(EquipmentSlot.FEET).isEmpty();
        }
        return entity instanceof Enemy || entity.getType().is(Porcupines.QUILL_MAT_DETERS);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!level.isClientSide() && entity instanceof LivingEntity living && living.isAlive() && pricks(living)
                && living.hurt(level.damageSources().cactus(), DAMAGE)) {
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("block.reikosfarming.quill_mat.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
