package io.github.reiko45.reikosfarming.reef;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;

/** A live starfish in the hand. Use it on any side of a block, and it holds on there. */
public class StarfishItem extends Item {
    private final StarfishEntity.Colour colour;

    public StarfishItem(StarfishEntity.Colour colour, Properties properties) {
        super(properties);
        this.colour = colour;
    }

    public StarfishEntity.Colour colour() {
        return colour;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockPos pos = context.getClickedPos();
        Direction side = context.getClickedFace();
        if (!context.getLevel().getBlockState(pos).isFaceSturdy(context.getLevel(), pos, side)
                || context.getPlayer() != null && !context.getPlayer().mayUseItemAt(pos.relative(side), side, context.getItemInHand())) {
            return InteractionResult.PASS;
        }
        if (context.getLevel() instanceof ServerLevel level) {
            StarfishEntity starfish = ReefLife.STARFISH.get().create(level);
            if (starfish == null) {
                return InteractionResult.FAIL;
            }
            ItemStack stack = context.getItemInHand();
            starfish.setColour(colour);
            CustomData data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
            if (data.contains("Arms")) {
                starfish.setArms(data.copyTag().getByte("Arms"));
            }
            if (stack.has(DataComponents.CUSTOM_NAME)) {
                starfish.setCustomName(stack.getHoverName());
            }
            Vec3 at = onFace(pos, side, context.getClickLocation());
            starfish.setPersistenceRequired();
            starfish.stickTo(at, side, context.getRotation());
            level.addFreshEntity(starfish);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.NEUTRAL, 0.4F, 1.6F);
            stack.consume(1, context.getPlayer());
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
    }

    /** Where it was clicked, but not hanging over the edge. */
    private static Vec3 onFace(BlockPos pos, Direction side, Vec3 click) {
        double[] at = {click.x - pos.getX(), click.y - pos.getY(), click.z - pos.getZ()};
        int across = side.getAxis().ordinal();
        for (int axis = 0; axis < 3; axis++) {
            if (axis != across) {
                at[axis] = Math.max(0.25, Math.min(0.75, at[axis]));
            }
        }
        return new Vec3(pos.getX() + at[0], pos.getY() + at[1], pos.getZ() + at[2]);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.starfish.hint").withStyle(ChatFormatting.GRAY));
    }
}
