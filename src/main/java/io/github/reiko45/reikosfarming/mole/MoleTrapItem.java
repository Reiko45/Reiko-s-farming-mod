package io.github.reiko45.reikosfarming.mole;

import io.github.reiko45.reikosfarming.mini.WickerCarrierItem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/**
 * The Mole Trap as an item. An empty one sets a trap in the ground where you click; one lifted with a mole in it (the mole is
 * kept, saved, the way a Wicker Carrier keeps an animal) lets it out on the ground you click instead, empty again after, to set
 * once more. The mole digs in where it's let out and makes its patch there.
 */
public class MoleTrapItem extends BlockItem {
    public MoleTrapItem(Block block, Properties properties) {
        super(block, properties);
    }

    /** Whether {@code stack} holds a mole. */
    public static boolean holdsMole(ItemStack stack) {
        return WickerCarrierItem.isFull(stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        ItemStack stack = context.getItemInHand();
        if (!holdsMole(stack)) {
            return super.useOn(context);
        }
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockPos spot = level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() ? pos : pos.relative(context.getClickedFace());
        if (level instanceof ServerLevel server) {
            Player player = context.getPlayer();
            float yaw = player != null ? player.getYRot() + 180.0F : 0.0F;
            Entity released = WickerCarrierItem.release(server, stack, Vec3.atBottomCenterOf(spot), yaw, player);
            if (released == null) {
                return InteractionResult.FAIL;
            }
            if (released instanceof MoleEntity mole) {
                mole.settleAt(spot.below());
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (holdsMole(stack)) {
            tooltip.add(Component.translatable("item.reikosfarming.mole_trap.full").withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("item.reikosfarming.mole_trap.full_hint").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tooltip.add(Component.translatable("item.reikosfarming.mole_trap.hint").withStyle(ChatFormatting.GRAY));
        }
    }
}
