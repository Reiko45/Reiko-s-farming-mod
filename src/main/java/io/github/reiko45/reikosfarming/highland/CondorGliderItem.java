package io.github.reiko45.reikosfarming.highland;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A Condor Glider: a pair of condor-feather wings on a light frame, to hold up over your head. Step off somewhere high with it in either
 * hand and it carries you: down slowly, and on the way you're looking, without a scratch at the end of it. Over a campfire, a fire or lava
 * the warm air takes you up again, as it does the condor. Crouch to drop.
 */
public class CondorGliderItem extends Item {
    /** How fast it comes down, in blocks a tick, and how fast it goes along at the most. */
    public static final double SINK = -0.12;
    public static final double PACE = 0.55;
    private static final double PUSH = 0.03;
    /** How far below it feels a fire's warmth, in blocks. */
    public static final int WARM_AIR = 20;
    /** It wears by one every this many ticks in the air. */
    public static final int WEAR_TIME = 20;

    public CondorGliderItem(Properties properties) {
        super(properties);
    }

    /** Whether {@code player}, with one in hand, is falling, and it would hold them up. */
    public static boolean canGlide(Player player) {
        return !player.onGround() && !player.isInWater() && !player.isInLava() && !player.isPassenger() && !player.getAbilities().flying
                && !player.isFallFlying() && !player.isSpectator() && !player.onClimbable() && !player.isShiftKeyDown() && !player.isSleeping()
                && (player.fallDistance > 0.6F || isGliding(player));
    }

    /** Whether {@code player} is hanging from one just now. Works on the client too, for whoever's looking. */
    public static boolean isGliding(Player player) {
        return player.getData(Highlands.GLIDING);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!(entity instanceof Player player) || stack != player.getMainHandItem() && stack != player.getOffhandItem()) {
            return;
        }
        if (stack == player.getOffhandItem() && player.getMainHandItem().getItem() instanceof CondorGliderItem) {
            return; // one's enough
        }
        if (canGlide(player)) {
            glide(player);
            if (level instanceof ServerLevel server) {
                carry(server, player, stack);
            }
        }
    }

    /** One tick of it: it slows the fall and takes {@code player} on the way they're looking. */
    public static void glide(Player player) {
        Vec3 motion = player.getDeltaMovement();
        Vec3 look = Vec3.directionFromRotation(0.0F, player.getYRot());
        double x = motion.x + look.x * PUSH;
        double z = motion.z + look.z * PUSH;
        double pace = Math.sqrt(x * x + z * z);
        if (pace > PACE) {
            x *= PACE / pace;
            z *= PACE / pace;
        }
        // The wings catch a fall within a few ticks. Gravity pulls again after this, so what's left of the fall each time is less than half of it.
        // The warm air's lift is an effect of its own; nothing to add to it here.
        double y = player.hasEffect(MobEffects.LEVITATION) || motion.y >= SINK ? motion.y : Math.min(SINK, motion.y * 0.6);
        player.setDeltaMovement(x, y, z);
        player.resetFallDistance();
    }

    /** What the server sees to: that it's seen, the warm air, and the wear on it. */
    private static void carry(ServerLevel level, Player player, ItemStack stack) {
        if (!isGliding(player)) {
            player.setData(Highlands.GLIDING, true);
            player.playSound(Highlands.GLIDER_OPEN.get(), 0.8F, 1.0F);
        }
        if (player.tickCount % 5 == 0 && isOverWarmAir(level, player.blockPosition())) {
            player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 8, 5, true, false, false));
        }
        if (player.tickCount % WEAR_TIME == 0) {
            stack.hurtAndBreak(1, player, stack == player.getOffhandItem() ? net.minecraft.world.entity.EquipmentSlot.OFFHAND
                    : net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        }
    }

    /** Whether there's a fire, a lit campfire or lava straight below {@code pos}, with nothing in between. */
    public static boolean isOverWarmAir(Level level, BlockPos pos) {
        BlockPos.MutableBlockPos at = pos.mutable();
        for (int down = 0; down <= WARM_AIR; down++, at.move(0, -1, 0)) {
            BlockState state = level.getBlockState(at);
            if (state.is(BlockTags.CAMPFIRES)) {
                return CampfireBlock.isLitCampfire(state);
            }
            if (state.is(BlockTags.FIRE) || state.is(Blocks.MAGMA_BLOCK) || state.getFluidState().is(FluidTags.LAVA)) {
                return true;
            }
            if (!state.getCollisionShape(level, at).isEmpty()) {
                return false;
            }
        }
        return false;
    }

    /** Down again, or with it put away: called each tick for everyone who was gliding. */
    static void checkLanded(Player player) {
        if (isGliding(player) && !(isHeld(player) && canGlide(player))) {
            player.setData(Highlands.GLIDING, false);
        }
    }

    private static boolean isHeld(LivingEntity player) {
        return player.getMainHandItem().getItem() instanceof CondorGliderItem || player.getOffhandItem().getItem() instanceof CondorGliderItem;
    }

    /** Condor plumes mend it. */
    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(Highlands.CONDOR_PLUME.get());
    }

    @Override
    public int getEnchantmentValue() {
        return 5;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.condor_glider.hint").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.reikosfarming.condor_glider.warm_air").withStyle(ChatFormatting.GRAY));
    }
}
