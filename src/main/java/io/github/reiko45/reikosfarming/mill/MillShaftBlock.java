package io.github.reiko45.reikosfarming.mill;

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
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * An upright wooden axle that carries a Windmill's turning down its tower to the Grain Mill. Stack
 * them in a straight column, the Windmill on top and the mill at the foot.
 */
public class MillShaftBlock extends Block {
    public static final MapCodec<MillShaftBlock> CODEC = simpleCodec(MillShaftBlock::new);
    private static final VoxelShape SHAPE = box(5, 0, 5, 11, 16, 11);

    public MillShaftBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.mill_shaft.hint").withStyle(ChatFormatting.GRAY));
    }
}
