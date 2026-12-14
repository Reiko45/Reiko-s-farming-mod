package io.github.reiko45.reikosfarming.fishfarm;

import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluids;

/**
 * A Bucket of Carp Fry or Trout Fry: a few young fish in water, to stock a pond with. Emptying it lets them all out (as
 * many as it says, {@link FishFarming#FRY_COUNT}; three from a trader, one scooped up). They grow up on Fish Food at a
 * Fish Feeder.
 */
public class FryBucketItem extends MobBucketItem {
    private final Supplier<? extends EntityType<? extends FarmFishEntity>> type;

    public FryBucketItem(Supplier<? extends EntityType<? extends FarmFishEntity>> type, Properties properties) {
        super(type.get(), Fluids.WATER, SoundEvents.BUCKET_EMPTY_FISH, properties);
        this.type = type;
    }

    /** How many fry are in this bucket. */
    public static int fryIn(ItemStack stack) {
        return Math.max(1, stack.getOrDefault(FishFarming.FRY_COUNT.get(), 1));
    }

    @Override
    public void checkExtraContent(@Nullable Player player, Level level, ItemStack stack, BlockPos pos) {
        if (level instanceof ServerLevel server) {
            CustomData data = stack.getOrDefault(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY);
            for (int i = 0; i < fryIn(stack); i++) {
                FarmFishEntity fry = type.get().spawn(server, stack, null, pos, MobSpawnType.BUCKET, true, false);
                if (fry != null) {
                    fry.loadFromBucketTag(data.copyTag());
                    fry.setFromBucket(true);
                    fry.setFry(true);
                    // Spread out a little, so they don't all start in one spot.
                    fry.setPos(fry.getX() + (server.random.nextDouble() - 0.5) * 0.6, fry.getY(),
                            fry.getZ() + (server.random.nextDouble() - 0.5) * 0.6);
                }
            }
            level.gameEvent(player, GameEvent.ENTITY_PLACE, pos);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.fry_bucket.count", fryIn(stack)).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.reikosfarming.fry_bucket.hint").withStyle(ChatFormatting.GRAY));
    }
}
