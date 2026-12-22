package io.github.reiko45.reikosfarming.nocturnal;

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

/** An Aardvark Burrow: a hole dug by an expert, with the earth thrown out behind it. See {@link AardvarkBurrowBlockEntity}. */
public class AardvarkBurrowBlock extends MouthedDenBlock {
    public static final MapCodec<AardvarkBurrowBlock> CODEC = simpleCodec(AardvarkBurrowBlock::new);

    public AardvarkBurrowBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<AardvarkBurrowBlock> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AardvarkBurrowBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, Nocturnals.AARDVARK_BURROW_BLOCK_ENTITY.get(), AardvarkBurrowBlockEntity::serverTick);
    }

    @Override
    protected Component lookIn(ServerLevel level, DenBlockEntity den, Player player) {
        if (den.insideCount() > 0) {
            return Component.translatable("block.reikosfarming.aardvark_burrow.home", den.insideCount());
        }
        return Component.translatable(den.residentCount() > 0 ? "block.reikosfarming.aardvark_burrow.out" : "block.reikosfarming.aardvark_burrow.empty");
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.aardvark_burrow.hint").withStyle(ChatFormatting.GRAY));
    }
}
