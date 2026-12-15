package io.github.reiko45.reikosfarming.woodlot;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.soil.SoilAcidity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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

/**
 * Wood Ash from a Charcoal Kiln. Dusted over crops (right-click one), it drives the bugs off them and the crops around it, and
 * keeps them off for a while (config {@code woodAshProtectTime}); it does nothing for blight. It's potash, too: it goes into Yield
 * Fertilizer, and composts. Like lime, it sweetens the soil under the crops a little (config {@code woodAshPhChange}).
 */
public class WoodAshItem extends Item {
    /** How far round the crop you click the ash is dusted: 1 is a 3 by 3 patch. */
    public static final int RADIUS = 1;

    public WoodAshItem(Properties properties) {
        super(properties);
    }

    public static long protectTime() {
        return Config.SPEC.isLoaded() ? Config.WOOD_ASH_PROTECT_TIME.get() : Config.WOOD_ASH_PROTECT_TIME.getDefault();
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        // Clicking the farmland under a crop dusts the crop.
        if (!CropDiseases.canGetSick(level.getBlockState(pos)) && CropDiseases.canGetSick(level.getBlockState(pos.above()))) {
            pos = pos.above();
        }
        if (!CropDiseases.canGetSick(level.getBlockState(pos))) {
            return InteractionResult.PASS;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }
        int dusted = dust(serverLevel, pos);
        Player player = context.getPlayer();
        if (dusted == 0) {
            if (player != null) {
                player.displayClientMessage(Component.translatable("item.reikosfarming.wood_ash.blighted"), true);
            }
            return InteractionResult.CONSUME;
        }
        context.getItemInHand().consume(1, player);
        level.playSound(null, pos, SoundEvents.SAND_PLACE, SoundSource.PLAYERS, 0.6F, 1.4F);
        return InteractionResult.CONSUME;
    }

    /**
     * Dusts the crops round {@code center}: each one that has bugs or nothing wrong with it is rid of them and kept clear for
     * {@code woodAshProtectTime}, and the soil under it limed a little. Blighted crops are left as they are. Returns how many crops
     * were dusted.
     */
    public static int dust(ServerLevel level, BlockPos center) {
        int dusted = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RADIUS, 0, -RADIUS), center.offset(RADIUS, 0, RADIUS))) {
            if (!CropDiseases.canGetSick(level.getBlockState(pos)) || CropDiseases.getAffliction(level, pos) == Affliction.BLIGHT) {
                continue;
            }
            CropDiseases.cureAndProtect(level, pos.immutable(), protectTime());
            SoilAcidity.change(level, pos.below(), SoilAcidity.woodAshChange());
            level.sendParticles(ParticleTypes.WHITE_ASH, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 12, 0.3, 0.2, 0.3, 0.02);
            dusted++;
        }
        return dusted;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.wood_ash.hint").withStyle(ChatFormatting.GRAY));
    }
}
