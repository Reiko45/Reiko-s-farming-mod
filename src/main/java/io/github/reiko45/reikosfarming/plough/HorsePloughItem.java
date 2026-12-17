package io.github.reiko45.reikosfarming.plough;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/**
 * A Horse Plough, ready to use: right-click the ground to set it down there, or a horse, donkey, mule or camel to hitch it on
 * (see {@link HorsePloughs}). Its durability is its share's edge, worn down a block of ploughing at a time; iron mends it at an
 * anvil or a Blacksmith's Forge.
 */
public class HorsePloughItem extends Item {
    public HorsePloughItem(Properties properties) {
        super(properties);
    }

    /** Sets a plough down on the block clicked, lying on its side, its nose pointing the way the player looks. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
        Vec3 at = Vec3.atBottomCenterOf(pos);
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        Player player = context.getPlayer();
        HorsePloughEntity plough = HorsePloughs.ENTITY.get().create(level);
        if (plough == null) {
            return InteractionResult.FAIL;
        }
        float yaw = player != null ? player.getYRot() : 0.0F;
        plough.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        ItemStack stack = context.getItemInHand();
        if (!level.noCollision(plough, plough.getBoundingBox())) {
            if (player != null) {
                player.displayClientMessage(Component.translatable("wagon.reikosfarming.no_room", stack.getHoverName()), true);
            }
            return InteractionResult.FAIL;
        }
        plough.loadFromItem(stack);
        level.addFreshEntity(plough);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.WOOD_PLACE, SoundSource.NEUTRAL, 1.0F, 0.8F);
        level.gameEvent(player, GameEvent.ENTITY_PLACE, at);
        stack.consume(1, player);
        return InteractionResult.CONSUME;
    }

    /** Iron puts a new edge on the share, at an anvil or a Blacksmith's Forge. */
    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairCandidate) {
        return repairCandidate.is(Tags.Items.INGOTS_IRON);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (stack.isDamageableItem() && stack.getDamageValue() >= stack.getMaxDamage()) {
            tooltip.add(Component.translatable(getDescriptionId() + ".blunt").withStyle(ChatFormatting.RED));
        }
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
