package io.github.reiko45.reikosfarming.reef;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.sealife.SeaLife;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * An Octopus Pot: a big clay jar with a wide mouth, such as fishermen sink for octopuses, which can't resist a dark hole just their size.
 * Set it on the sea bed, and one moves in (see {@link ReefLife}); it goes out foraging from there, and what it brings home it leaves
 * in the pot for you.
 */
public class OctopusPotBlock extends FindsBlock {
    public static final MapCodec<OctopusPotBlock> CODEC = simpleCodec(OctopusPotBlock::new);
    private static final VoxelShape SHAPE = Shapes.join(Shapes.or(Block.box(3, 0, 3, 13, 2, 13), Block.box(1, 2, 1, 15, 10, 15), Block.box(3, 10, 3, 13, 14, 13)),
            Block.box(4, 4, 4, 12, 16, 12), BooleanOp.ONLY_FIRST);

    public OctopusPotBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Where an octopus sits in the pot at {@code pos}, with its eyes just over the rim. */
    public static Vec3 inside(BlockPos pos) {
        return Vec3.atBottomCenterOf(pos).add(0.0, 0.42, 0.0);
    }

    // --- Who lives there

    /** The octopuses that live in the pot at {@code pos}: one, at most. */
    public static List<OctopusEntity> residents(ServerLevel level, BlockPos pos) {
        return level.getEntitiesOfClass(OctopusEntity.class, new AABB(pos).inflate(OctopusEntity.RANGE + 16.0),
                octopus -> octopus.isAlive() && pos.equals(octopus.getHome()));
    }

    /** {@code octopus} moves into the pot at {@code pos}, if it's empty and under water. Returns whether it did. */
    public static boolean takeIn(ServerLevel level, BlockPos pos, OctopusEntity octopus) {
        if (!isUnderWater(level, pos) || !residents(level, pos).isEmpty()) {
            return false;
        }
        octopus.setHome(pos);
        return true;
    }

    private static boolean isUnderWater(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(ReefLife.OCTOPUS_POT.get()) && state.getValue(WATERLOGGED) && level.getFluidState(pos.above()).is(net.minecraft.tags.FluidTags.WATER);
    }

    /** Whether a wild octopus might come to it: it's under water, in the sea. */
    public static boolean isGoodSpot(ServerLevel level, BlockPos pos) {
        return isUnderWater(level, pos) && level.getBiome(pos).is(SeaLife.HOTEL_WATERS);
    }

    @Override
    protected Component status(ServerLevel level, BlockPos pos) {
        return look(level, pos);
    }

    /** What it says when it's looked into with nothing in it. */
    public static Component look(ServerLevel level, BlockPos pos) {
        List<OctopusEntity> there = residents(level, pos);
        String how = !there.isEmpty() ? there.getFirst().getAction() == OctopusEntity.Action.DENNED ? "in" : "out"
                : !isUnderWater(level, pos) ? "dry" : level.getBiome(pos).is(SeaLife.HOTEL_WATERS) ? "empty" : "inland";
        return Component.translatable("block.reikosfarming.octopus_pot." + how);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.octopus_pot.hint").withStyle(ChatFormatting.GRAY));
    }
}
