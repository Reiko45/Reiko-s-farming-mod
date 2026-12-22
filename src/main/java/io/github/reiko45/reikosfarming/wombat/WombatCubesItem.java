package io.github.reiko45.reikosfarming.wombat;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizers;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * A Wombat Cube: used on farmland, or on a crop, it's worked into the 3×3 of farmland round it as Growth Fertilizer. Anywhere else
 * it's put down, up to four to a pile.
 */
public class WombatCubesItem extends BlockItem {
    public WombatCubesItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos soil = SoilFertilizers.soilFor(level, context.getClickedPos());
        if (soil == null) {
            return super.useOn(context);
        }
        if (level instanceof ServerLevel server) {
            if (!SoilFertilizers.fertilize(server, soil, FertilizerType.GROWTH, context.getPlayer(), SoilFertilizers.RADIUS)) {
                return InteractionResult.FAIL;
            }
            if (context.getPlayer() == null || !context.getPlayer().hasInfiniteMaterials()) {
                context.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.wombat_cubes.hint",
                Config.SPEC.isLoaded() ? Config.FERTILIZER_HARVESTS.get() : Config.FERTILIZER_HARVESTS.getDefault())
                .withStyle(ChatFormatting.GRAY));
    }
}
