package io.github.reiko45.reikosfarming.mole;

import io.github.reiko45.reikosfarming.plough.HorseHarrows;
import io.github.reiko45.reikosfarming.soil.Soils;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Molehill Soil: the fine, crumbly, sifted earth of a molehill, the best a gardener could ask for. Scattered on farmland (or
 * round a crop growing in it) it makes a fine seedbed, as a harrowing does: the next crop grown there comes on faster.
 */
public class MolehillSoilItem extends Item {
    public MolehillSoilItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos clicked = context.getClickedPos();
        BlockState state = level.getBlockState(clicked);
        BlockPos soil = state.getBlock() instanceof CropBlock ? clicked.below() : clicked;
        if (!Soils.isFarmland(level.getBlockState(soil))) {
            return InteractionResult.PASS;
        }
        Player player = context.getPlayer();
        if (HorseHarrows.isSeedbed(level, soil)) {
            if (player != null && !level.isClientSide()) {
                player.displayClientMessage(Component.translatable("item.reikosfarming.molehill_soil.already"), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (level instanceof ServerLevel server) {
            HorseHarrows.makeSeedbed(level, soil);
            server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Moles.MOLEHILL.get().defaultBlockState()),
                    soil.getX() + 0.5, soil.getY() + 1.0, soil.getZ() + 0.5, 10, 0.3, 0.05, 0.3, 0.0);
            level.playSound(null, soil, SoundEvents.ROOTED_DIRT_PLACE, SoundSource.BLOCKS, 0.8F, 1.1F);
            context.getItemInHand().consume(1, player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.molehill_soil.hint").withStyle(ChatFormatting.GRAY));
    }
}
