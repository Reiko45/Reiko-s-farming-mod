package io.github.reiko45.reikosfarming.item;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.feature.Watering;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * A watering can. Right-click a water source to fill it, then hold right-click while looking at
 * crops to water the 3×3 patch you are looking at: farmland is hydrated, and each crop has a
 * chance per pour to grow (set by {@code wateringCanGrowthChance} in the config). One fill lasts
 * {@value #CAPACITY} pours, about 20 seconds of watering. The water level shows as a blue bar.
 */
public class WateringCanItem extends Item {
    public static final int CAPACITY = 100;
    /** Ticks between pours while right-click is held. */
    public static final int POUR_INTERVAL = 4;
    private static final int WATER_BAR_COLOR = 0x3F76E4;

    public WateringCanItem(Properties properties) {
        super(properties);
    }

    public static int getWater(ItemStack stack) {
        return stack.getOrDefault(ModRegistries.WATER.get(), 0);
    }

    public static void setWater(ItemStack stack, int water) {
        stack.set(ModRegistries.WATER.get(), Math.max(0, Math.min(CAPACITY, water)));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);

        // Looking at a water source: fill up. The water source is not used up.
        BlockHitResult waterHit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (waterHit.getType() == HitResult.Type.BLOCK
                && level.getFluidState(waterHit.getBlockPos()).is(FluidTags.WATER)
                && getWater(stack) < CAPACITY) {
            setWater(stack, CAPACITY);
            level.playSound(player, player.getX(), player.getY(), player.getZ(), SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 1.0F, 1.0F);
            level.gameEvent(player, GameEvent.FLUID_PICKUP, waterHit.getBlockPos());
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }

        // Otherwise start pouring, if there is water left.
        if (getWater(stack) > 0) {
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }
        return InteractionResultHolder.fail(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingUseDuration) {
        int ticksUsed = getUseDuration(stack, entity) - remainingUseDuration;
        if (ticksUsed % POUR_INTERVAL != 0 || !(entity instanceof Player player)) {
            return;
        }
        if (getWater(stack) <= 0) {
            entity.releaseUsingItem();
            return;
        }
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE);
        if (hit.getType() != HitResult.Type.BLOCK || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        pour(serverLevel, player, stack, hit.getBlockPos(), ticksUsed);
    }

    /** One pour onto the 3×3 patch around {@code target}: uses one water. */
    public static void pour(ServerLevel level, Player player, ItemStack stack, BlockPos target, int ticksUsed) {
        // One block up and down, so it works whether you look at the crop or the farmland under it.
        Watering.waterArea(level, target, 1, 1, 1, Config.WATERING_CAN_GROWTH_CHANCE.get(), level.getRandom());
        if (!player.hasInfiniteMaterials()) {
            setWater(stack, getWater(stack) - 1);
        }
        level.sendParticles(ParticleTypes.SPLASH, target.getX() + 0.5, target.getY() + 1.1, target.getZ() + 0.5,
                12, 1.0, 0.1, 1.0, 0.0);
        if (ticksUsed % (POUR_INTERVAL * 5) == 0) {
            level.playSound(null, target, SoundEvents.WEATHER_RAIN, SoundSource.PLAYERS, 0.4F, 1.4F);
        }
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * getWater(stack) / CAPACITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return WATER_BAR_COLOR;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.watering_can.water", getWater(stack), CAPACITY)
                .withStyle(ChatFormatting.BLUE));
        tooltip.add(Component.translatable("item.reikosfarming.watering_can.hint").withStyle(ChatFormatting.GRAY));
    }
}
