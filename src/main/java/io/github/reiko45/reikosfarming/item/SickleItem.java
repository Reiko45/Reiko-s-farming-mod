package io.github.reiko45.reikosfarming.item;

import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import java.util.function.IntSupplier;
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
 * Right-click a crop with a sickle to harvest and replant every ripe crop in a square around it.
 * Each tier reaches further: by default iron 3×3, gold and diamond 5×5, netherite 7×7 (set per
 * tier in the config). Uses one durability per swing.
 *
 * <p>It harvests the same crops as bare-hand right-click harvesting (the
 * {@code reikosfarming:right_click_harvestable} block tag), and works even if bare-hand harvesting
 * is switched off in the config.
 */
public class SickleItem extends Item {
    private final TagKey<Item> repairMaterial;
    private final IntSupplier radius;
    private final int enchantmentValue;

    /**
     * @param repairMaterial   what repairs it in an anvil, e.g. {@code c:ingots/iron}
     * @param radius           how far it reaches from the clicked crop (1 is 3×3), read from the config
     * @param enchantmentValue how good its enchanting table offers are, like vanilla tools of the same material
     */
    public SickleItem(Properties properties, TagKey<Item> repairMaterial, IntSupplier radius, int enchantmentValue) {
        super(properties);
        this.repairMaterial = repairMaterial;
        this.radius = radius;
        this.enchantmentValue = enchantmentValue;
    }

    /** How far this sickle reaches from the crop you click: 1 is 3×3, 2 is 5×5 and so on. */
    public int getRadius() {
        return radius.getAsInt();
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
        int radius = getRadius();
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
    public int getEnchantmentValue() {
        return enchantmentValue;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairCandidate) {
        return repairCandidate.is(repairMaterial);
    }
}
