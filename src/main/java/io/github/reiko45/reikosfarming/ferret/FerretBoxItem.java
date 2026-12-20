package io.github.reiko45.reikosfarming.ferret;

import io.github.reiko45.reikosfarming.mini.WickerCarrierItem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/**
 * A Ferret Box: a little wooden box with air holes and a shoulder strap, to carry a ferret out to work in. Use it on a
 * ferret (your own, or a wild one) to put it in, and on the ground to let it out: your ferret sets to work right there.
 * A ferret bought from a wandering trader becomes yours as you let it out.
 */
public class FerretBoxItem extends Item {
    public FerretBoxItem(Properties properties) {
        super(properties);
    }

    /** Whether {@code player} may put {@code ferret} in a box: it's theirs, or nobody's. */
    public static boolean canBox(Player player, FerretEntity ferret) {
        return ferret.isAlive() && !ferret.isPassenger() && !ferret.isVehicle() && (!ferret.isTame() || ferret.isOwnedBy(player));
    }

    /** An empty box takes a ferret. */
    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (WickerCarrierItem.isFull(stack) || !(target instanceof FerretEntity ferret)) {
            return InteractionResult.PASS;
        }
        if (!canBox(player, ferret)) {
            if (!player.level().isClientSide()) {
                player.displayClientMessage(Component.translatable("item.reikosfarming.ferret_box.not_yours", ferret.getDisplayName()), true);
            }
            return InteractionResult.FAIL;
        }
        if (!player.level().isClientSide()) {
            if (ferret.isLeashed()) {
                ferret.dropLeash(true, !player.getAbilities().instabuild);
            }
            WickerCarrierItem.pickUp(player.getItemInHand(hand), ferret);
            player.level().playSound(null, player, SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 0.8F, 1.2F);
            player.level().gameEvent(player, GameEvent.ENTITY_INTERACT, target.position());
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide());
    }

    /** A full box lets its ferret out on the face clicked; your own ferret sets to work there. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        if (!WickerCarrierItem.isFull(stack)) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockPos spot = level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() ? pos : pos.relative(context.getClickedFace());
        if (level instanceof ServerLevel serverLevel) {
            Player player = context.getPlayer();
            boolean bought = WickerCarrierItem.carried(stack).size() <= 1; // only its kind: fresh from a trader
            float yaw = player != null ? player.getYRot() + 180.0F : 0.0F;
            Entity released = WickerCarrierItem.release(serverLevel, stack, Vec3.atBottomCenterOf(spot), yaw, player);
            if (released == null) {
                return InteractionResult.FAIL;
            }
            if (released instanceof FerretEntity ferret && player != null) {
                letOut(ferret, player, bought);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** A ferret let out of a box by {@code player}: a bought one becomes theirs, and theirs sets to work where it is. */
    public static void letOut(FerretEntity ferret, Player player, boolean bought) {
        if (bought && !ferret.isTame()) {
            ferret.tameBy(player);
        }
        if (ferret.isOwnedBy(player)) {
            ferret.setMode(FerretEntity.Mode.WORK);
            player.displayClientMessage(ferret.modeMessage(), true);
        }
    }

    /** What's in it ("Ferret, Sable", and "Kit" for a young one), or how to use it, when it's empty. */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (!WickerCarrierItem.isFull(stack)) {
            tooltip.add(Component.translatable("item.reikosfarming.ferret_box.empty").withStyle(ChatFormatting.GRAY));
            return;
        }
        CompoundTag data = WickerCarrierItem.carried(stack);
        Component what = Ferrets.ENTITY.get().getDescription();
        if (data.contains("Coat")) {
            what = Component.translatable("item.reikosfarming.ferret_box.coat", what,
                    Component.translatable("ferret.reikosfarming.coat." + FerretEntity.Coat.byName(data.getString("Coat")).getSerializedName()));
        } else if (data.size() <= 1) {
            what = Component.translatable("item.reikosfarming.ferret_box.new", what);
        }
        tooltip.add(what.copy().withStyle(ChatFormatting.GRAY));
        if (data.getInt("Age") < 0) {
            tooltip.add(Component.translatable("item.reikosfarming.ferret_box.young").withStyle(ChatFormatting.GRAY));
        }
        tooltip.add(Component.translatable("item.reikosfarming.ferret_box.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
