package io.github.reiko45.reikosfarming.item;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * A crop sprayer. Right-click while looking at crops to spray the 3×3 patch you are looking at:
 * blight and pests there are cured, and the crops stay safe from them for a day
 * ({@code cropSprayProtection}). It holds {@value #CAPACITY} sprays, one bottle of Crop Spray,
 * and refills itself from Crop Spray in your inventory when it runs dry, giving the empty bottle
 * back. What's left shows as a green bar.
 */
public class SprayerItem extends Item {
    public static final int CAPACITY = 8;
    public static final int RADIUS = 1;
    /** Ticks between sprays. */
    public static final int COOLDOWN = 10;
    private static final int BAR_COLOR = 0x5FB89A;
    private static final int MIST_COLOR = 0xFF7CC8B0;

    public SprayerItem(Properties properties) {
        super(properties);
    }

    public static int getSpray(ItemStack stack) {
        return stack.getOrDefault(ModRegistries.SPRAY.get(), 0);
    }

    public static void setSpray(ItemStack stack, int spray) {
        stack.set(ModRegistries.SPRAY.get(), Math.max(0, Math.min(CAPACITY, spray)));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockHitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return InteractionResultHolder.pass(stack);
        }
        if (getSpray(stack) <= 0 && !player.hasInfiniteMaterials() && !refill(player, stack, level.isClientSide())) {
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable("item.reikosfarming.sprayer.empty"), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        if (level instanceof ServerLevel serverLevel) {
            spray(serverLevel, player, stack, hit.getBlockPos());
        }
        player.getCooldowns().addCooldown(this, COOLDOWN);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /**
     * Sprays the 3×3 patch around {@code target}, one block up and down so it works whether you
     * look at the crop or the farmland. Uses one spray. Returns how many sick crops it cured.
     */
    public static int spray(ServerLevel level, Player player, ItemStack stack, BlockPos target) {
        long protection = Config.CROP_SPRAY_PROTECTION.get();
        int cured = 0;
        for (BlockPos pos : BlockPos.betweenClosed(target.offset(-RADIUS, -1, -RADIUS), target.offset(RADIUS, 1, RADIUS))) {
            if (!level.mayInteract(player, pos)) {
                continue;
            }
            BlockPos crop = pos.immutable();
            if (CropDiseases.cureAndProtect(level, crop, protection)) {
                cured++;
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, crop.getX() + 0.5, crop.getY() + 0.5, crop.getZ() + 0.5,
                        4, 0.25, 0.25, 0.25, 0.0);
            }
        }
        if (!player.hasInfiniteMaterials()) {
            setSpray(stack, getSpray(stack) - 1);
        }
        level.sendParticles(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, MIST_COLOR),
                target.getX() + 0.5, target.getY() + 1.0, target.getZ() + 0.5, 30, 1.0, 0.3, 1.0, 0.0);
        level.playSound(null, target, SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.25F, 1.8F);
        level.gameEvent(player, GameEvent.ITEM_INTERACT_FINISH, target);
        return cured;
    }

    /** Fills an empty sprayer from a bottle of Crop Spray in the inventory. Returns whether it found one. */
    public static boolean refill(Player player, ItemStack sprayer, boolean simulate) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack bottle = inventory.getItem(slot);
            if (bottle.is(ModRegistries.CROP_SPRAY.get())) {
                if (!simulate) {
                    bottle.shrink(1);
                    setSpray(sprayer, CAPACITY);
                    ItemStack empty = new ItemStack(Items.GLASS_BOTTLE);
                    if (!inventory.add(empty)) {
                        player.drop(empty, false);
                    }
                    player.level().playSound(null, player.blockPosition(), SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 0.8F, 1.0F);
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * getSpray(stack) / CAPACITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return BAR_COLOR;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.sprayer.spray", getSpray(stack), CAPACITY)
                .withStyle(ChatFormatting.DARK_AQUA));
        tooltip.add(Component.translatable("item.reikosfarming.sprayer.hint").withStyle(ChatFormatting.GRAY));
    }
}
