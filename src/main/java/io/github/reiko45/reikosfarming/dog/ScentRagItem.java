package io.github.reiko45.reikosfarming.dog;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * A Scent Rag: rub it on an animal, and it keeps the scent of that very one. Let your Bloodhound sniff it, and it'll track that animal down
 * wherever it has got to since. Sneak and use it to shake the scent out of it.
 */
public class ScentRagItem extends Item {
    public ScentRagItem(Properties properties) {
        super(properties);
    }

    /** The scent on {@code rag}, or null. */
    @Nullable
    public static Scent scentOn(ItemStack rag) {
        return rag.get(WorkingDogs.SCENT.get());
    }

    /** {@code player} rubs {@code rag} on {@code animal}. */
    static InteractionResult rub(ItemStack rag, Player player, LivingEntity animal) {
        if (animal instanceof Player || !animal.isAlive()) {
            return InteractionResult.PASS;
        }
        if (!player.level().isClientSide()) {
            Scent scent = Scent.of(animal);
            rag.set(WorkingDogs.SCENT.get(), scent);
            animal.playSound(SoundEvents.WOOL_PLACE, 0.6F, 1.4F);
            player.displayClientMessage(Component.translatable("item.reikosfarming.scent_rag.rubbed", scent.describe()), true);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack rag = player.getItemInHand(hand);
        if (!player.isSecondaryUseActive() || scentOn(rag) == null) {
            return InteractionResultHolder.pass(rag);
        }
        rag.remove(WorkingDogs.SCENT.get());
        player.playSound(SoundEvents.WOOL_HIT, 0.8F, 1.2F);
        if (!level.isClientSide()) {
            player.displayClientMessage(Component.translatable("item.reikosfarming.scent_rag.shaken"), true);
        }
        return InteractionResultHolder.sidedSuccess(rag, level.isClientSide());
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Scent scent = scentOn(stack);
        tooltip.add(scent != null ? Component.translatable("item.reikosfarming.scent_rag.scent", scent.describe()).withStyle(ChatFormatting.GOLD)
                : Component.translatable("item.reikosfarming.scent_rag.hint").withStyle(ChatFormatting.GRAY));
    }
}
