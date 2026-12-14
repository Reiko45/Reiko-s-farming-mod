package io.github.reiko45.reikosfarming.sourdough;

import io.github.reiko45.reikosfarming.quality.Quality;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/** A Sourdough Starter in its jar, picked up: its tooltip says how it's doing. It doesn't get hungrier while it's carried. */
public class SourdoughStarterItem extends BlockItem {
    private static final String KEY = "block.reikosfarming.sourdough_starter.";

    public SourdoughStarterItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        StarterState state = stack.getOrDefault(Sourdough.STARTER_STATE.get(), StarterState.NEW);
        tooltip.add(Component.translatable(KEY + "look." + state.look().getSerializedName()).withStyle(ChatFormatting.BLUE));
        if (!state.dead()) {
            tooltip.add(Component.translatable(state.established() ? KEY + "tooltip.established" : KEY + "tooltip.fed_times", state.feedings())
                    .withStyle(ChatFormatting.GRAY));
            Quality levain = state.levainQuality();
            if (levain != null && state.awake()) {
                tooltip.add(Component.translatable(KEY + "tooltip.levain_quality", Component.translatable(levain.translationKey()))
                        .withColor(levain.rgb()));
            }
        }
        tooltip.add(Component.translatable(KEY + "hint").withStyle(ChatFormatting.GRAY));
    }
}
