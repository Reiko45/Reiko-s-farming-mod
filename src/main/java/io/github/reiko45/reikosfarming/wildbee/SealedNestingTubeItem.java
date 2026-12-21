package io.github.reiko45.reikosfarming.wildbee;

import io.github.reiko45.reikosfarming.Config;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * A Nesting Tube a mason bee filled and walled up with mud, its cocoons spun. Right-click to tear it open and clean the cocoons
 * out ({@code masonBeeCocoonsPerTube} of them), ready to hatch in a Mason Bee House. The old tube is spoiled and thrown away, as
 * beekeepers do, so mites and mould don't carry over.
 */
public class SealedNestingTubeItem extends Item {
    public SealedNestingTubeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            player.getInventory().placeItemBackInInventory(open());
            stack.consume(1, player);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BAMBOO_WOOD_BREAK, SoundSource.PLAYERS, 0.8F, 1.4F);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** The cocoons in one sealed tube. */
    public static ItemStack open() {
        return new ItemStack(WildBees.MASON_BEE_COCOONS.get(), Config.MASON_BEE_COCOONS_PER_TUBE.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".tooltip").withStyle(ChatFormatting.GRAY));
    }
}
