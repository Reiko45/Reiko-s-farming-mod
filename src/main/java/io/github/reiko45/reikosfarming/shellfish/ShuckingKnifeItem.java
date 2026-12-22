package io.github.reiko45.reikosfarming.shellfish;

import io.github.reiko45.reikosfarming.kelpcoast.SeaUrchinItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * A short, stout Shucking Knife. Hold right-click to shuck the oysters you're carrying (the ones in your other hand first), one
 * at a time: each gives a Shucked Oyster and its Oyster Shell, and now and then ({@code pearlChance}) a Pearl. It opens sea urchins
 * for their roe just the same. The knife wears a little with each.
 */
public class ShuckingKnifeItem extends Item {
    /** How long shucking one oyster takes, in ticks. */
    public static final int SHUCK_TIME = 16;

    public ShuckingKnifeItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return SHUCK_TIME;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BRUSH;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack knife = player.getItemInHand(hand);
        if (findOyster(player, hand).isEmpty()) {
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable("item.reikosfarming.shucking_knife.no_oysters"), true);
            }
            return InteractionResultHolder.fail(knife);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(knife);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack knife, Level level, LivingEntity entity) {
        if (level instanceof ServerLevel serverLevel && entity instanceof Player player) {
            shuck(serverLevel, player, player.getUsedItemHand());
        }
        return knife;
    }

    /**
     * Shucks one of the oysters {@code player} carries with the knife in {@code hand}. Returns whether there was one to
     * shuck.
     */
    public static boolean shuck(ServerLevel level, Player player, InteractionHand hand) {
        ItemStack oyster = findOyster(player, hand);
        if (oyster.isEmpty()) {
            return false;
        }
        ItemStack shell = oyster.split(1);
        for (ItemStack got : opened(shell, level.getRandom())) {
            if (!player.getInventory().add(got)) {
                player.drop(got, false);
            }
        }
        player.getItemInHand(hand).hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TURTLE_EGG_CRACK, SoundSource.PLAYERS, 0.7F,
                1.3F + level.getRandom().nextFloat() * 0.2F);
        level.gameEvent(player, GameEvent.ITEM_INTERACT_FINISH, player.position());
        return true;
    }

    /** What's in {@code shell}, an oyster or a sea urchin, when it's opened: and the shell, if it's worth keeping. */
    public static List<ItemStack> opened(ItemStack shell, RandomSource random) {
        return shell.getItem() instanceof SeaUrchinItem ? SeaUrchinItem.opened(shell) : shucked(random);
    }

    /** What one oyster gives when it's shucked: a Shucked Oyster and its shell, and now and then a Pearl. */
    public static List<ItemStack> shucked(RandomSource random) {
        List<ItemStack> got = new ArrayList<>(List.of(new ItemStack(Shellfish.SHUCKED_OYSTER.get()),
                new ItemStack(Shellfish.OYSTER_SHELL.get())));
        if (random.nextDouble() < Shellfish.pearlChance()) {
            got.add(new ItemStack(Shellfish.PEARL.get()));
        }
        return got;
    }

    /** The oysters {@code player} would shuck next with the knife in {@code hand}: the other hand first, then the inventory. */
    public static ItemStack findOyster(Player player, InteractionHand hand) {
        ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (other.is(Shellfish.SHUCKABLE)) {
            return other;
        }
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(Shellfish.SHUCKABLE)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
