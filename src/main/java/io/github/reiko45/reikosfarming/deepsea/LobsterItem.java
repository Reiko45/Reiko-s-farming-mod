package io.github.reiko45.reikosfarming.deepsea;

import java.util.Arrays;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

/** A live Lobster in the hand, in its own colour ({@link DeepSea#LOBSTER_VARIANT}), and with her eggs if she has any. Use it to let it go. */
public class LobsterItem extends Item {
    public LobsterItem(Properties properties) {
        super(properties);
    }

    /** One in the colour {@code variant}, carrying eggs of {@code father}'s if there's one. */
    public static ItemStack of(LobsterEntity.Variant variant, @Nullable LobsterEntity.Variant father) {
        ItemStack stack = new ItemStack(DeepSea.LOBSTER_ITEM.get());
        stack.set(DeepSea.LOBSTER_VARIANT.get(), variant);
        if (father != null) {
            stack.set(DeepSea.BERRIED.get(), father);
        }
        return stack;
    }

    public static ItemStack of(LobsterEntity lobster) {
        ItemStack stack = of(lobster.getVariant(), lobster.isBerried() ? lobster.getFather() : null);
        if (lobster.hasCustomName()) {
            stack.set(DataComponents.CUSTOM_NAME, lobster.getCustomName());
        }
        return stack;
    }

    /** One of each colour, for the creative tab. */
    public static List<ItemStack> everyColour() {
        return Arrays.stream(LobsterEntity.Variant.values()).map(variant -> of(variant, null)).toList();
    }

    public static LobsterEntity.Variant variant(ItemStack stack) {
        return stack.getOrDefault(DeepSea.LOBSTER_VARIANT.get(), LobsterEntity.Variant.BROWN);
    }

    public static boolean isBerried(ItemStack stack) {
        return stack.has(DeepSea.BERRIED.get());
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(getDescriptionId() + "." + variant(stack).getSerializedName());
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockPos at = context.getLevel().getBlockState(context.getClickedPos()).getCollisionShape(context.getLevel(), context.getClickedPos()).isEmpty()
                ? context.getClickedPos() : context.getClickedPos().relative(context.getClickedFace());
        if (context.getPlayer() != null && !context.getPlayer().mayUseItemAt(at, context.getClickedFace(), context.getItemInHand())) {
            return InteractionResult.PASS;
        }
        if (context.getLevel() instanceof ServerLevel level) {
            LobsterEntity lobster = DeepSea.LOBSTER.get().create(level);
            if (lobster == null) {
                return InteractionResult.FAIL;
            }
            ItemStack stack = context.getItemInHand();
            lobster.setVariant(variant(stack));
            LobsterEntity.Variant father = stack.get(DeepSea.BERRIED.get());
            if (father != null) {
                lobster.setBerried(father);
            }
            if (stack.has(DataComponents.CUSTOM_NAME)) {
                lobster.setCustomName(stack.getHoverName());
            }
            lobster.setPersistenceRequired();
            lobster.moveTo(at.getX() + 0.5, at.getY() + 0.05, at.getZ() + 0.5, context.getRotation(), 0.0F);
            level.addFreshEntity(lobster);
            level.playSound(null, at, SoundEvents.BUCKET_EMPTY_FISH, SoundSource.NEUTRAL, 0.5F, 0.8F);
            stack.consume(1, context.getPlayer());
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (variant(stack).isRare()) {
            tooltip.add(Component.translatable("item.reikosfarming.lobster.rare").withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(Component.translatable(isBerried(stack) ? "item.reikosfarming.lobster.berried" : "item.reikosfarming.lobster.hint").withStyle(ChatFormatting.GRAY));
    }
}
