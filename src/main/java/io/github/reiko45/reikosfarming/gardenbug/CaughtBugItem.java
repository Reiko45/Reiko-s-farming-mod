package io.github.reiko45.reikosfarming.gardenbug;

import io.github.reiko45.reikosfarming.insect.CaughtInsectItem;
import io.github.reiko45.reikosfarming.insect.GardenInsect;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** A garden bug caught in a Bug Net, to let go where you'd like it to live. */
public class CaughtBugItem extends CaughtInsectItem {
    private final int kind;

    public CaughtBugItem(Supplier<? extends EntityType<? extends GardenInsect>> type, int kind, Properties properties) {
        super(type, null, properties);
        this.kind = kind;
    }

    @Nullable
    @Override
    public GardenInsect release(ServerLevel level, Vec3 at, BlockPos home, @Nullable Player player) {
        GardenInsect insect = super.release(level, at, home, player);
        if (insect instanceof GardenBug bug) {
            bug.setKind(kind);
        }
        return insect;
    }
}
