package io.github.reiko45.reikosfarming.well;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A section of a Windpump's steel lattice tower: four corner legs and cross braces, with the pump rod down the middle. Stack
 * them on a Hand Pump and put a {@link WindpumpBlock Windpump} on top.
 */
public class WindpumpTowerBlock extends Block {
    public static final MapCodec<WindpumpTowerBlock> CODEC = simpleCodec(WindpumpTowerBlock::new);
    /** The four legs, which are what you bump into. */
    private static final VoxelShape LEGS = Shapes.or(box(1, 0, 1, 3, 16, 3), box(13, 0, 1, 15, 16, 3), box(1, 0, 13, 3, 16, 15),
            box(13, 0, 13, 15, 16, 15), box(7, 0, 7, 9, 16, 9));
    private static final VoxelShape OUTLINE = box(1, 0, 1, 15, 16, 15);

    public WindpumpTowerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OUTLINE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return LEGS;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.windpump_tower.hint").withStyle(ChatFormatting.GRAY));
    }
}
