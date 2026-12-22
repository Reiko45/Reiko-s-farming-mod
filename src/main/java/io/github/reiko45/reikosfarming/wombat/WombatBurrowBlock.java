package io.github.reiko45.reikosfarming.wombat;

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

/** A Wombat Burrow: a grassy hump of earth with a wide, dark hole in the front of it. See {@link WombatBurrowBlockEntity}. */
public class WombatBurrowBlock extends MouthedDenBlock {
    public static final MapCodec<WombatBurrowBlock> CODEC = simpleCodec(WombatBurrowBlock::new);

    public WombatBurrowBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<WombatBurrowBlock> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WombatBurrowBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Wombats.BURROW_BLOCK_ENTITY.get(), WombatBurrowBlockEntity::serverTick);
    }

    @Override
    protected Component lookIn(ServerLevel level, DenBlockEntity den, Player player) {
        if (den.insideCount() > 0) {
            return Component.translatable("block.reikosfarming.wombat_burrow.home", den.insideCount());
        }
        return Component.translatable(den.residentCount() > 0 ? "block.reikosfarming.wombat_burrow.out" : "block.reikosfarming.wombat_burrow.empty");
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.wombat_burrow.hint").withStyle(ChatFormatting.GRAY));
    }
}
