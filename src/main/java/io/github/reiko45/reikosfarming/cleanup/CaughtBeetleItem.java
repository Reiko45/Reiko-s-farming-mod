package io.github.reiko45.reikosfarming.cleanup;

import io.github.reiko45.reikosfarming.insect.CaughtInsectItem;
import io.github.reiko45.reikosfarming.insect.GardenInsect;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.phys.Vec3;

/** A dung beetle caught in a Bug Net, to let go by a field that could do with it. */
public class CaughtBeetleItem extends CaughtInsectItem {
    private final String kind;

    public CaughtBeetleItem(Supplier<? extends EntityType<? extends GardenInsect>> type, String kind, Properties properties) {
        super(type, null, properties);
        this.kind = kind;
    }

    @Nullable
    @Override
    public GardenInsect release(ServerLevel level, Vec3 at, BlockPos home, @Nullable Player player) {
        GardenInsect insect = super.release(level, at, home, player);
        if (insect instanceof DungBeetleEntity beetle) {
            beetle.setKind(kind);
        }
        return insect;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.dung_beetle.hint").withStyle(ChatFormatting.GRAY));
    }
}
