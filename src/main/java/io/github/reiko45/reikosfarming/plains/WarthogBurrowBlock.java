package io.github.reiko45.reikosfarming.plains;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import io.github.reiko45.reikosfarming.den.MouthedDenBlock;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** A Warthog Burrow: a heap of dry red earth with a hole in the front. See {@link WarthogBurrowBlockEntity}. */
public class WarthogBurrowBlock extends MouthedDenBlock {
    public static final MapCodec<WarthogBurrowBlock> CODEC = simpleCodec(WarthogBurrowBlock::new);

    public WarthogBurrowBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<WarthogBurrowBlock> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WarthogBurrowBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Plains.WARTHOG_BURROW_BLOCK_ENTITY.get(), WarthogBurrowBlockEntity::serverTick);
    }

    @Override
    protected Component lookIn(ServerLevel level, DenBlockEntity den, Player player) {
        if (den.insideCount() > 0) {
            return Component.translatable("block.reikosfarming.warthog_burrow.home", den.insideCount());
        }
        return Component.translatable(den.residentCount() > 0 ? "block.reikosfarming.warthog_burrow.out" : "block.reikosfarming.warthog_burrow.empty");
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.warthog_burrow.hint").withStyle(ChatFormatting.GRAY));
    }
}
