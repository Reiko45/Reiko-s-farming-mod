package io.github.reiko45.reikosfarming.wildbee;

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

/**
 * A bumblebee (worker or queen) or mason bee caught in a Bug Net. Right-click a Bumblebee Box or Mason Bee House with it to put it
 * in (see their blocks); right-click anywhere else to let it go, and it stays round there like a butterfly.
 */
public class CaughtWildBeeItem extends CaughtInsectItem {
    private final boolean queen;

    public CaughtWildBeeItem(Supplier<? extends EntityType<? extends GardenInsect>> type, boolean queen, Properties properties) {
        super(type, null, properties);
        this.queen = queen;
    }

    /** Whether it's a bumblebee queen, who starts a colony. */
    public boolean isQueen() {
        return queen;
    }

    @Nullable
    @Override
    public GardenInsect release(ServerLevel level, Vec3 at, BlockPos home, @Nullable Player player) {
        GardenInsect insect = super.release(level, at, home, player);
        if (insect instanceof BumblebeeEntity bumblebee) {
            bumblebee.setQueen(queen);
        }
        return insect;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String key = getDescriptionId() + ".tooltip";
        tooltip.add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
    }
}
