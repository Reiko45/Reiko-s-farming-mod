package io.github.reiko45.reikosfarming.catalog;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.item.FertilizerItem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * The Cornucopia, a horn of plenty: the reward for filling the whole {@link SeedCatalog Seed Catalog}. Right-click a
 * crop with it and every plant in the square around it (5×5 at first; the {@code cornucopiaRadius} setting) grows as if
 * given Fertilizer. It is never used up; it rests for a few seconds after each use ({@code cornucopiaCooldown}).
 */
public class CornucopiaItem extends Item {
    public CornucopiaItem(Properties properties) {
        super(properties);
    }

    public static int radius() {
        return Config.CORNUCOPIA_RADIUS.get();
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos clicked = context.getClickedPos();
        Player player = context.getPlayer();
        // Clicking the farmland under a crop works too.
        BlockPos center = FertilizerItem.isTarget(level, clicked, level.getBlockState(clicked)) ? clicked : clicked.above();
        if (level.isClientSide()) {
            return FertilizerItem.hasTarget(level, center, radius()) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (!FertilizerItem.fertilize((ServerLevel) level, center, player, radius())) {
            return InteractionResult.PASS;
        }
        level.playSound(null, center, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.2F);
        if (player != null && Config.CORNUCOPIA_COOLDOWN.get() > 0) {
            player.getCooldowns().addCooldown(this, Config.CORNUCOPIA_COOLDOWN.get());
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int side = radius() * 2 + 1;
        tooltip.add(Component.translatable("item.reikosfarming.cornucopia.hint", side, side).withStyle(ChatFormatting.GRAY));
    }
}
