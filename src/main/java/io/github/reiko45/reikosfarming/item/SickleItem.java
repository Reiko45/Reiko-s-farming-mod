package io.github.reiko45.reikosfarming.item;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Right-click a crop with a sickle to harvest and replant every ripe crop in a square around it
 * (3×3 by default, set by {@code sickleRadius} in the config). Uses one durability per swing.
 *
 * <p>It harvests the same crops as bare-hand right-click harvesting (the
 * {@code reikosfarming:right_click_harvestable} block tag), and works even if bare-hand harvesting
 * is switched off in the config.
 */
public class SickleItem extends Item {
    private final TagKey<Item> repairMaterial;

    public SickleItem(Properties properties, TagKey<Item> repairMaterial) {
        super(properties);
        this.repairMaterial = repairMaterial;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player != null && (player.isSpectator() || !player.mayBuild())) {
            return InteractionResult.PASS;
        }

        // Clicking the farmland under a crop works too.
        BlockPos clicked = context.getClickedPos();
        BlockPos center = RightClickHarvest.isRipeHarvestableCrop(level.getBlockState(clicked)) ? clicked : clicked.above();
        int radius = Config.SICKLE_RADIUS.get();
        Iterable<BlockPos> area = BlockPos.betweenClosed(center.offset(-radius, 0, -radius), center.offset(radius, 0, radius));

        if (!(level instanceof ServerLevel serverLevel)) {
            // Client: just decide whether to swing.
            for (BlockPos pos : area) {
                if (RightClickHarvest.isRipeHarvestableCrop(level.getBlockState(pos))) {
                    return InteractionResult.SUCCESS;
                }
            }
            return InteractionResult.PASS;
        }

        ItemStack sickle = context.getItemInHand();
        int harvested = 0;
        for (BlockPos pos : area) {
            if (player != null && !level.mayInteract(player, pos)) {
                continue;
            }
            BlockPos target = pos.immutable();
            if (RightClickHarvest.harvest(serverLevel, target, level.getBlockState(target), player, sickle)) {
                harvested++;
            }
        }
        if (harvested == 0) {
            return InteractionResult.PASS;
        }
        if (player != null) {
            sickle.hurtAndBreak(1, player, LivingEntity.getSlotForHand(context.getHand()));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairCandidate) {
        return repairCandidate.is(repairMaterial);
    }
}
