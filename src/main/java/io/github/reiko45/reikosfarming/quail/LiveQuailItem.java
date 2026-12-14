package io.github.reiko45.reikosfarming.quail;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/**
 * A Live Quail: a tame quail picked up in the hand. Use it on a Quail Cage to put it in (the cage handles that), or on any other
 * block to set it down there. It carries the whole quail, its colour, age, mood and name included
 * ({@link Quails#CAUGHT_QUAIL}), so it comes out just as it went in.
 */
public class LiveQuailItem extends Item {
    /** What's left out of a carried quail's saved data: where it was, which way it moved, and who it was to the game. */
    private static final List<String> PLACE_KEYS = List.of("Pos", "Motion", "Rotation", "UUID", "FallDistance", "Fire", "Air",
            "OnGround", "PortalCooldown", "Leash");

    public LiveQuailItem(Properties properties) {
        super(properties);
    }

    /** A Live Quail carrying {@code quail}. Doesn't remove the quail from the world. */
    public static ItemStack pickUp(QuailEntity quail) {
        CompoundTag data = quail.saveWithoutId(new CompoundTag());
        PLACE_KEYS.forEach(data::remove);
        return of(data);
    }

    /** A Live Quail carrying the quail saved as {@code data}. */
    public static ItemStack of(CompoundTag data) {
        ItemStack stack = new ItemStack(Quails.LIVE_QUAIL.get());
        stack.set(Quails.CAUGHT_QUAIL.get(), CustomData.of(data));
        return stack;
    }

    /** The saved quail {@code stack} carries: an empty tag for a Live Quail from the creative tab, which comes out a new brown one. */
    public static CompoundTag quailData(ItemStack stack) {
        CustomData data = stack.get(Quails.CAUGHT_QUAIL.get());
        return data == null ? new CompoundTag() : data.copyTag();
    }

    /**
     * Makes the quail saved as {@code data} at {@code at}, facing {@code yaw}, and adds it to the world. A tag with nothing saved
     * in it gives a new tame brown quail. Returns it, or null if it couldn't be made.
     */
    @Nullable
    public static QuailEntity release(ServerLevel level, CompoundTag data, Vec3 at, float yaw) {
        QuailEntity quail = Quails.ENTITY.get().create(level);
        if (quail == null) {
            return null;
        }
        if (data.isEmpty()) {
            quail.setTame(true);
        } else {
            CompoundTag copy = data.copy();
            PLACE_KEYS.forEach(copy::remove);
            quail.load(copy);
        }
        quail.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        quail.setYHeadRot(yaw);
        quail.setYBodyRot(yaw);
        level.addFreshEntity(quail);
        return quail;
    }

    /** Sets the quail down on the face clicked (a Quail Cage takes it in instead, before this is asked). */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockPos spot = level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() ? pos : pos.relative(context.getClickedFace());
        if (level instanceof ServerLevel serverLevel) {
            Player player = context.getPlayer();
            float yaw = player != null ? player.getYRot() + 180.0F : 0.0F;
            QuailEntity quail = release(serverLevel, quailData(context.getItemInHand()), Vec3.atBottomCenterOf(spot), yaw);
            if (quail == null) {
                return InteractionResult.FAIL;
            }
            level.playSound(null, spot, SoundEvents.CHICKEN_STEP, SoundSource.NEUTRAL, 0.5F, 1.6F);
            level.gameEvent(player, GameEvent.ENTITY_PLACE, spot);
            if (player == null || !player.getAbilities().instabuild) {
                context.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** The quail's colour, and "Chick" for a young one. */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag data = quailData(stack);
        QuailEntity.Variant variant = QuailEntity.Variant.byName(data.getString("Variant"));
        Component colour = Component.translatable("entity.reikosfarming.quail.variant." + variant.getSerializedName());
        tooltip.add((data.getInt("Age") < 0 ? Component.translatable("item.reikosfarming.live_quail.chick", colour) : colour.copy())
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.reikosfarming.live_quail.hint").withStyle(ChatFormatting.GRAY));
    }
}
