package io.github.reiko45.reikosfarming.harvestdecor;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Carving Knife: a short, pointed blade for carving pumpkins. Right-click a pumpkin (or a carved pumpkin, or a jack o'lantern)
 * to open the carving screen and cut a face in it, square by square, or start from a ready-made face.
 */
public class CarvingKnifeItem extends Item {
    public CarvingKnifeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (!PumpkinCarving.isCarvable(state) || context.getPlayer() == null) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            Direction face = PumpkinCarving.faceFor(state, context.getClickedFace(), context.getHorizontalDirection());
            boolean lit = state.is(net.minecraft.world.level.block.Blocks.JACK_O_LANTERN)
                    || state.hasProperty(CarvedPumpkinBlock.LIGHT) && state.getValue(CarvedPumpkinBlock.LIGHT).isLit();
            boolean soul = state.hasProperty(CarvedPumpkinBlock.LIGHT) && state.getValue(CarvedPumpkinBlock.LIGHT) == PumpkinLight.SOUL;
            io.github.reiko45.reikosfarming.client.CarvingScreen.open(pos, face, PumpkinCarving.existing(level, pos),
                    soul ? PumpkinLight.SOUL : lit ? PumpkinLight.FLAME : PumpkinLight.NONE);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
