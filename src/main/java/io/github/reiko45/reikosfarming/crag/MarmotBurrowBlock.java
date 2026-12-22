package io.github.reiko45.reikosfarming.crag;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.den.BurrowBlock;
import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Marmot Burrow: stones and earth heaped round a hole. With marmots living in it, it tells the weather: whoever looks in is told
 * what they make of the sky.
 */
public class MarmotBurrowBlock extends BurrowBlock {
    public static final MapCodec<MarmotBurrowBlock> CODEC = simpleCodec(MarmotBurrowBlock::new);

    public MarmotBurrowBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<MarmotBurrowBlock> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MarmotBurrowBlockEntity(pos, state);
    }

    @Override
    protected Component lookIn(ServerLevel level, DenBlockEntity den, Player player) {
        if (den.residentCount() == 0) {
            return Component.translatable("block.reikosfarming.marmot_burrow.empty");
        }
        MutableComponent home = Component.translatable("block.reikosfarming.marmot_burrow.lived_in", den.residentCount(), den.insideCount());
        return home.append(" ").append(CragAnimals.Forecast.of(level).message());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.marmot_burrow.hint").withStyle(ChatFormatting.GRAY));
    }
}
