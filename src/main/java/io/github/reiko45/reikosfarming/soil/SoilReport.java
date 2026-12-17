package io.github.reiko45.reikosfarming.soil;

import io.github.reiko45.reikosfarming.crossbreeding.Crossbreeding;
import io.github.reiko45.reikosfarming.fertilizer.FertilizedFarmlandBlock;
import io.github.reiko45.reikosfarming.fertilizer.Fertilizers;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Right-click farmland with both hands empty to see what's in the soil: the last crop harvested
 * there and how many times in a row, the fertilizer in it, its Vermicompost and Mulch, and whether it's
 * harrowed to a fine seedbed.
 */
public final class SoilReport {
    private SoilReport() {
    }

    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (event.getHand() != InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty()
                || player.isSpectator()) {
            return;
        }
        Level level = event.getLevel();
        if (!Soils.isFarmland(level.getBlockState(event.getPos()))) {
            return;
        }
        if (!level.isClientSide()) {
            show(player, level, event.getPos());
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide()));
        event.setCanceled(true);
    }

    /** Shows the report for the farmland at {@code pos} above {@code player}'s hotbar. */
    public static void show(Player player, Level level, BlockPos pos) {
        player.displayClientMessage(describe(level, pos), true);
    }

    /** "Last crop: Wheat, 3 times in a row · Growth Fertilizer: 2 harvests · Vermicompost: 4 harvests". */
    public static Component describe(Level level, BlockPos pos) {
        SoilMemory.Entry memory = Soils.get(level, pos);
        List<Component> parts = new ArrayList<>(3);
        if (memory.lastCrop() != null && CropRotation.enabled()) {
            Component crop = Crossbreeding.cropName(BuiltInRegistries.BLOCK.get(memory.lastCrop()));
            String key = CropRotation.isLegume(memory.lastCrop()) ? "soil.reikosfarming.last_legume" : "soil.reikosfarming.last_crop";
            parts.add(memory.streak() > 1
                    ? Component.translatable(key + ".streak", crop, memory.streak())
                    : Component.translatable(key, crop));
        } else if (CropRotation.enabled()) {
            parts.add(Component.translatable("soil.reikosfarming.fresh"));
        }
        BlockState state = level.getBlockState(pos);
        if (state.is(Fertilizers.FERTILIZED_FARMLAND.get())) {
            parts.add(Component.translatable("soil.reikosfarming.fertilizer",
                    Component.translatable(state.getValue(FertilizedFarmlandBlock.FERTILIZER).itemKey()),
                    state.getValue(FertilizedFarmlandBlock.HARVESTS)));
        }
        if (memory.rich() > 0) {
            parts.add(Component.translatable("soil.reikosfarming.rich", memory.rich()));
        }
        if (memory.mulch() > 0) {
            parts.add(Component.translatable("soil.reikosfarming.mulched", memory.mulch()));
        }
        if (memory.seedbed() > 0) {
            parts.add(Component.translatable("soil.reikosfarming.seedbed"));
        }
        if (parts.isEmpty()) {
            return Component.translatable("soil.reikosfarming.plain");
        }
        MutableComponent line = Component.empty();
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) {
                line.append(Component.literal(" · "));
            }
            line.append(parts.get(i));
        }
        return line;
    }
}
