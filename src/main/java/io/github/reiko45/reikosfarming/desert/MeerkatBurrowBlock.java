package io.github.reiko45.reikosfarming.desert;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.den.BurrowBlock;
import io.github.reiko45.reikosfarming.den.DenBlockEntity;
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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A Meerkat Burrow: sand thrown up round a hole. */
public class MeerkatBurrowBlock extends BurrowBlock {
    public static final MapCodec<MeerkatBurrowBlock> CODEC = simpleCodec(MeerkatBurrowBlock::new);

    public MeerkatBurrowBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<MeerkatBurrowBlock> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MeerkatBurrowBlockEntity(pos, state);
    }

    @Override
    protected Component lookIn(ServerLevel level, DenBlockEntity den, Player player) {
        return den.residentCount() == 0 ? Component.translatable("block.reikosfarming.meerkat_burrow.empty")
                : Component.translatable("block.reikosfarming.meerkat_burrow.lived_in", den.residentCount(), den.insideCount());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.meerkat_burrow.hint").withStyle(ChatFormatting.GRAY));
    }
}
