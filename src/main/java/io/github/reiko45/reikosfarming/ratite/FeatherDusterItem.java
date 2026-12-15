package io.github.reiko45.reikosfarming.ratite;

import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * A Feather Duster: a bundle of ostrich plumes on a stick. Used on a crop, it brushes the bugs off it and every crop round it
 * (a 3x3 patch), a use for each crop it clears. It doesn't help with blight.
 */
public class FeatherDusterItem extends Item {
    /** How far round the crop it's used on it reaches, in blocks. */
    public static final int REACH = 1;

    public FeatherDusterItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos center = context.getClickedPos();
        if (!(level instanceof ServerLevel server)) {
            return CropDiseases.canGetSick(level.getBlockState(center)) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        int dusted = dust(server, center, context.getItemInHand(), context.getPlayer(), LivingEntity.getSlotForHand(context.getHand()));
        return dusted > 0 || CropDiseases.canGetSick(level.getBlockState(center)) ? InteractionResult.CONSUME : InteractionResult.PASS;
    }

    /**
     * Brushes the bugs off the crops in the 3x3 patch round {@code center}, wearing {@code duster} once for each. Returns how
     * many it cleared.
     */
    public static int dust(ServerLevel level, BlockPos center, ItemStack duster, @Nullable Player player, EquipmentSlot slot) {
        int dusted = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-REACH, 0, -REACH), center.offset(REACH, 0, REACH))) {
            if (duster.isEmpty()) {
                break;
            }
            if (CropDiseases.getAffliction(level, pos) != Affliction.PESTS) {
                continue;
            }
            CropDiseases.cureAndProtect(level, pos, 0L);
            level.sendParticles(ParticleTypes.WHITE_ASH, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.02);
            dusted++;
            if (player != null) {
                duster.hurtAndBreak(1, player, slot);
            } else {
                duster.hurtAndBreak(1, level, null, item -> {
                });
            }
        }
        if (dusted > 0) {
            level.playSound(null, center, SoundEvents.WOOL_HIT, SoundSource.PLAYERS, 0.8F, 1.4F);
        }
        return dusted;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.feather_duster.hint").withStyle(ChatFormatting.GRAY));
    }
}
