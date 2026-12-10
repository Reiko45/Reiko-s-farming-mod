package io.github.reiko45.reikosfarming.tractor;

import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A harvester on a Farm Tractor: a header with a turning reel, and a bin of 27 slots behind it. Lowered, it harvests
 * and replants the ripe crops it passes over, three rows at a time, the same way right-click harvesting does (unripe
 * crops are left to grow), and keeps the produce in its bin. When the bin has no empty slot left it stops and says so.
 */
public class HarvesterEntity extends StorageAttachmentEntity {
    public static final int ROWS = 3;
    /** The reel's radius, in blocks. */
    private static final float REEL_RADIUS = 6.0F / 16.0F;

    /** Set once the driver's been told the bin is full, so it isn't said every tick. */
    private boolean saidFull;

    public HarvesterEntity(EntityType<? extends HarvesterEntity> type, Level level) {
        super(type, level, ROWS);
    }

    @Override
    public Item item() {
        return ModRegistries.HARVESTER.get();
    }

    @Override
    protected MenuType<ChestMenu> menuType() {
        return ModRegistries.HARVESTER_MENU.get();
    }

    /** Nothing goes into the bin by hand: crops only come out. */
    @Override
    public boolean mayPlace(ItemStack stack) {
        return false;
    }

    @Override
    protected SoundEvent workSound() {
        return SoundEvents.CROP_BREAK;
    }

    @Override
    protected Component loweredMessage() {
        return Component.translatable("attachment.reikosfarming.harvester.lowered");
    }

    @Override
    public float spinPerBlock() {
        return 1.0F / REEL_RADIUS;
    }

    @Override
    protected boolean canWork(Player driver) {
        if (!hasEmptySlot()) {
            if (!saidFull) {
                driver.displayClientMessage(Component.translatable("attachment.reikosfarming.harvester.full"), true);
                saidFull = true;
            }
            return false;
        }
        saidFull = false;
        return true;
    }

    /** Harvests and replants the ripe crop on {@code ground}, if there is one and the bin has room. */
    @Override
    protected boolean work(ServerLevel level, BlockPos ground, Player driver) {
        BlockPos crop = ground.above();
        BlockState state = level.getBlockState(crop);
        if (!RightClickHarvest.isRipeHarvestableCrop(state) || !hasEmptySlot() || !mayChange(level, crop, driver)) {
            return false;
        }
        return RightClickHarvest.harvest(level, crop, state, driver, ItemStack.EMPTY, stack -> {
            ItemStack left = storage().addItem(stack);
            if (!left.isEmpty()) {
                Block.popResource(level, crop, left); // the last few that didn't fit
            }
        });
    }
}
