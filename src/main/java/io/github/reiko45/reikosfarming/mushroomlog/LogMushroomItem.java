package io.github.reiko45.reikosfarming.mushroomlog;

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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * A Shiitake or an Oyster Mushroom. Right-clicked on a log with its bark on (any vanilla wood), it's pushed into the log as
 * spawn, and the log becomes a {@link MushroomLogBlock} of the same wood that grows more of it.
 */
public class LogMushroomItem extends Item {
    private final LogMushroom kind;

    public LogMushroomItem(LogMushroom kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public LogMushroom kind() {
        return kind;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        BlockState log = level.getBlockState(pos);
        LogWood wood = LogWood.of(log.getBlock());
        ItemStack stack = context.getItemInHand();
        if (wood == null || player != null && !player.mayUseItemAt(pos, context.getClickedFace(), stack)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            inoculate(serverLevel, pos, log, wood, player);
            stack.consume(1, player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Turns the plain log at {@code pos} into this mushroom's log, lying the same way. */
    public void inoculate(ServerLevel level, BlockPos pos, BlockState log, LogWood wood, @Nullable Player player) {
        BlockState inoculated = kind.log().defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, log.getValue(RotatedPillarBlock.AXIS))
                .setValue(MushroomLogBlock.WOOD, wood);
        level.setBlock(pos, inoculated, Block.UPDATE_ALL);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, inoculated));
        level.playSound(null, pos, SoundEvents.FUNGUS_PLACE, SoundSource.BLOCKS, 1.0F, 0.9F);
        level.sendParticles(ParticleTypes.MYCELIUM, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 16, 0.4, 0.4, 0.4, 0.0);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming." + kind.getSerializedName() + "_log_spawn.hint").withStyle(ChatFormatting.GRAY));
    }
}
