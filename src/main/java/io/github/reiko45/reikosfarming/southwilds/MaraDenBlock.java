package io.github.reiko45.reikosfarming.southwilds;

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

/** A Mara Den: a hole in the ground just big enough for pups, where all the pairs about leave theirs. See {@link MaraDenBlockEntity}. */
public class MaraDenBlock extends MouthedDenBlock {
    public static final MapCodec<MaraDenBlock> CODEC = simpleCodec(MaraDenBlock::new);

    public MaraDenBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<MaraDenBlock> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MaraDenBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, SouthWilds.MARA_DEN_BLOCK_ENTITY.get(), MaraDenBlockEntity::serverTick);
    }

    @Override
    protected Component lookIn(ServerLevel level, DenBlockEntity den, Player player) {
        if (den.insideCount() > 0) {
            return Component.translatable("block.reikosfarming.mara_den.home", den.insideCount());
        }
        return Component.translatable(den.residentCount() > 0 ? "block.reikosfarming.mara_den.out" : "block.reikosfarming.mara_den.empty");
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.mara_den.hint").withStyle(ChatFormatting.GRAY));
    }
}
