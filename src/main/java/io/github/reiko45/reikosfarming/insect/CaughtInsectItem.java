package io.github.reiko45.reikosfarming.insect;

import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/**
 * A butterfly or firefly caught in a Bug Net. Right-click a block (or the air) to let it go there: it stays near where it was
 * let go for good, so a few in a greenhouse pollinate the crops under its glass, and a few in the garden light it up at
 * night. Fireflies go into Firefly Jars too.
 */
public class CaughtInsectItem extends Item {
    private final Supplier<? extends EntityType<? extends GardenInsect>> type;
    @Nullable
    private final ButterflyKind kind;

    public CaughtInsectItem(Supplier<? extends EntityType<? extends GardenInsect>> type, @Nullable ButterflyKind kind, Properties properties) {
        super(properties);
        this.type = type;
        this.kind = kind;
    }

    @Nullable
    public ButterflyKind kind() {
        return kind;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        if (context.getLevel() instanceof ServerLevel level) {
            release(level, Vec3.atBottomCenterOf(pos).add(0.0, 0.3, 0.0), pos, context.getPlayer());
            context.getItemInHand().consume(1, context.getPlayer());
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel serverLevel) {
            Vec3 at = player.getEyePosition().add(player.getViewVector(1.0F).scale(1.5));
            release(serverLevel, at, BlockPos.containing(at), player);
            stack.consume(1, player);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** Lets the insect go at {@code at}, to stay round {@code home}. Returns it, or null if it couldn't be made. */
    @Nullable
    public GardenInsect release(ServerLevel level, Vec3 at, BlockPos home, @Nullable Player player) {
        GardenInsect insect = type.get().create(level);
        if (insect == null) {
            return null;
        }
        insect.moveTo(at.x, at.y, at.z, level.getRandom().nextFloat() * 360.0F, 0.0F);
        insect.finalizeSpawn(level, level.getCurrentDifficultyAt(home), MobSpawnType.SPAWN_EGG, null);
        if (insect instanceof ButterflyEntity butterfly && kind != null) {
            butterfly.setKind(kind);
        }
        insect.setHome(home);
        insect.setPersistenceRequired();
        level.addFreshEntity(insect);
        level.gameEvent(player, GameEvent.ENTITY_PLACE, at);
        return insect;
    }
}
