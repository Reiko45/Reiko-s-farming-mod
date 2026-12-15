package io.github.reiko45.reikosfarming.grazing;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A Pasture Gate: a fence gate that looks after the fenced paddocks on either side of it (see {@link RotationalGrazing}). It
 * opens and shuts like any gate; sneak and right-click it with an empty hand to see how its paddocks are doing.
 */
public class PastureGateBlock extends FenceGateBlock implements EntityBlock {
    public PastureGateBlock(WoodType type, Properties properties) {
        super(type, properties);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PastureGateBlockEntity(pos, state);
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() || type != RotationalGrazing.PASTURE_GATE_BLOCK_ENTITY.get() ? null
                : (BlockEntityTicker<T>) (BlockEntityTicker<PastureGateBlockEntity>) PastureGateBlockEntity::serverTick;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isSecondaryUseActive()) {
            return super.useWithoutItem(state, level, pos, player, hit);
        }
        if (level instanceof ServerLevel server) {
            for (Component line : report(server, pos, state)) {
                player.sendSystemMessage(line);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** How the paddocks on both sides of the gate at {@code pos} are doing: one line for each side. */
    public static List<Component> report(ServerLevel level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        PastureData data = PastureData.get(level);
        List<Component> lines = new java.util.ArrayList<>();
        lines.add(Component.translatable("block.reikosfarming.pasture_gate.report").withStyle(ChatFormatting.GOLD));
        for (Direction side : new Direction[] {facing, facing.getOpposite()}) {
            Paddock.Survey survey = Paddock.survey(level, pos, side, RotationalGrazing.reach());
            Component about;
            if (!survey.fenced()) {
                about = Component.translatable("grazing.reikosfarming.not_fenced", RotationalGrazing.reach());
            } else if (!survey.isPaddock()) {
                about = Component.translatable("grazing.reikosfarming.no_pasture");
            } else {
                about = RotationalGrazing.describe(survey, data.find(survey.key()));
            }
            lines.add(Component.translatable("block.reikosfarming.pasture_gate.side", RotationalGrazing.sideName(side), about));
        }
        return lines;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.pasture_gate.hint").withStyle(ChatFormatting.GRAY));
    }
}
