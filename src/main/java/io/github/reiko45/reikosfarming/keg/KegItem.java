package io.github.reiko45.reikosfarming.keg;

import io.github.reiko45.reikosfarming.brewing.AleCaskBlock;
import io.github.reiko45.reikosfarming.brewing.AleCaskBlockEntity;
import io.github.reiko45.reikosfarming.drinks.DrinkQuality;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * A Keg in hand. Right-clicking an Ale Cask with it racks the cask's beer (or mead or sake, young or aged, once it's ready)
 * straight into the keg, as much as fits, instead of drawing it off a bottle at a time. Sneak to set the keg down against the
 * cask instead.
 */
public class KegItem extends BlockItem {
    private static final String KEY = "block.reikosfarming.keg.";

    public KegItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (player != null && !player.isSecondaryUseActive() && level.getBlockEntity(pos) instanceof AleCaskBlockEntity cask) {
            if (!level.isClientSide()) {
                rack(cask, context.getItemInHand(), player, context, level, pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        return super.useOn(context);
    }

    /** Racks what's ready in {@code cask} into one keg of {@code stack}, and hands that keg to the player. */
    private static void rack(AleCaskBlockEntity cask, ItemStack stack, Player player, UseOnContext context, Level level, BlockPos pos) {
        KegContents contents = stack.getOrDefault(Kegs.KEG_CONTENTS.get(), KegContents.EMPTY);
        boolean ready = cask.getBottles() > 0
                && (cask.getStage() == AleCaskBlock.Stage.ALE || cask.getStage() == AleCaskBlock.Stage.AGED);
        if (!ready) {
            player.displayClientMessage(Component.translatable(KEY + "rack.not_ready"), true);
            return;
        }
        Item next = cask.getStage() == AleCaskBlock.Stage.AGED ? cask.getBrew().aged() : cask.getBrew().young();
        if (!contents.isEmpty() && contents.drink() != next) {
            player.displayClientMessage(Component.translatable(KEY + "other_drink", contents.drink().getDescription()), true);
            return;
        }
        int servings = contents.isEmpty() ? 0 : contents.servings();
        float points = contents.isEmpty() ? 0.0F : contents.qualityPoints();
        int racked = 0;
        while (servings < KegBlockEntity.capacity()) {
            ItemStack drawn = cask.drawOff();
            if (drawn.isEmpty()) {
                break;
            }
            servings++;
            points += DrinkQuality.level(drawn);
            racked++;
        }
        if (racked == 0) {
            player.displayClientMessage(Component.translatable(KEY + "full", KegBlockEntity.capacity()), true);
            return;
        }
        ItemStack full = stack.copyWithCount(1);
        full.set(Kegs.KEG_CONTENTS.get(), new KegContents(next, servings, points));
        player.setItemInHand(context.getHand(), ItemUtils.createFilledResult(stack, player, full, false));
        level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1.0F, 0.8F);
        player.displayClientMessage(Component.translatable(KEY + "racked", racked, next.getDescription(), servings,
                KegBlockEntity.capacity()), true);
    }
}
