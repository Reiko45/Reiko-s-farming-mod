package io.github.reiko45.reikosfarming.soil;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * A Soil Test Kit: a vial of litmus and test papers. Right-click dirt, farmland or the crop on it to read the soil's pH above the
 * hotbar, with what the crop there likes (or most crops, if nothing's planted) and how much Garden Lime or Garden Sulfur would
 * bring it there. A little cloud of colour shows over the soil: red for acid, green near neutral, blue for alkaline. Each test
 * uses up one of its 64.
 */
public class SoilTestKitItem extends Item {
    public SoilTestKitItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos soil = SoilAcidity.soilFor(level, context.getClickedPos());
        if (soil == null) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            test(serverLevel, soil, context.getPlayer());
            if (context.getPlayer() != null) {
                context.getItemInHand().hurtAndBreak(1, context.getPlayer(), LivingEntity.getSlotForHand(context.getHand()));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Tests the soil at {@code soil}: tells {@code player} its pH, and shows its colour over it. */
    public static void test(ServerLevel level, BlockPos soil, Player player) {
        int ph = SoilAcidity.ph(level, soil);
        if (player != null) {
            player.displayClientMessage(SoilAcidity.report(level, soil), true);
        }
        level.sendParticles(new DustParticleOptions(SoilAcidity.litmus(ph), 1.2F), soil.getX() + 0.5, soil.getY() + 1.15,
                soil.getZ() + 0.5, 10, 0.3, 0.1, 0.3, 0.0);
        level.playSound(null, soil, SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 0.5F, 1.6F);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.soil_test_kit.hint").withStyle(ChatFormatting.GRAY));
    }
}
