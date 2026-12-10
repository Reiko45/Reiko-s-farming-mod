package io.github.reiko45.reikosfarming.tractor;

import io.github.reiko45.reikosfarming.item.SeedBagItem;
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
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * A seeder on a Farm Tractor: a seed box over three openers and press wheels. Lowered, it sows the empty farmland it
 * passes over, three rows at a time, from the seeds in its box (nine slots, any mix: it uses the first that will grow
 * there). It takes the same seeds a Seed Bag does.
 */
public class SeederEntity extends StorageAttachmentEntity {
    public static final int ROWS = 1;
    /** The press wheels' radius, in blocks. */
    private static final float WHEEL_RADIUS = 3.0F / 16.0F;

    /** Set once the driver's been told the box is empty, so it isn't said every tick. */
    private boolean saidEmpty;

    public SeederEntity(EntityType<? extends SeederEntity> type, Level level) {
        super(type, level, ROWS);
    }

    /** Whether {@code stack} can go in a seeder's box: seeds that plant a crop, as in a Seed Bag. */
    public static boolean canSow(ItemStack stack) {
        return SeedBagItem.canHold(stack);
    }

    @Override
    public Item item() {
        return ModRegistries.SEEDER.get();
    }

    @Override
    protected MenuType<ChestMenu> menuType() {
        return ModRegistries.SEEDER_MENU.get();
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return canSow(stack);
    }

    @Override
    protected SoundEvent workSound() {
        return SoundEvents.CROP_PLANTED;
    }

    @Override
    protected Component loweredMessage() {
        return Component.translatable("attachment.reikosfarming.seeder.lowered");
    }

    @Override
    public float spinPerBlock() {
        return 1.0F / WHEEL_RADIUS;
    }

    @Override
    protected boolean canWork(Player driver) {
        if (storage().isEmpty()) {
            if (!saidEmpty) {
                driver.displayClientMessage(Component.translatable("attachment.reikosfarming.seeder.empty"), true);
                saidEmpty = true;
            }
            return false;
        }
        saidEmpty = false;
        return true;
    }

    /** Sows the farmland at {@code ground}, if nothing's growing there, with the first seeds in the box that grow on it. */
    @Override
    protected boolean work(ServerLevel level, BlockPos ground, Player driver) {
        BlockPos spot = ground.above();
        if (!level.isEmptyBlock(spot)) {
            return false;
        }
        for (int slot = 0; slot < storage().getContainerSize(); slot++) {
            ItemStack seeds = storage().getItem(slot);
            if (!canSow(seeds) || !(seeds.getItem() instanceof BlockItem seed)) {
                continue;
            }
            BlockState plant = seed.getBlock().defaultBlockState();
            if (!plant.canSurvive(level, spot)) {
                continue;
            }
            if (!mayChange(level, spot, driver)) {
                return false;
            }
            level.setBlock(spot, plant, Block.UPDATE_ALL_IMMEDIATE);
            level.gameEvent(GameEvent.BLOCK_PLACE, spot, GameEvent.Context.of(driver, plant));
            if (!driver.hasInfiniteMaterials()) {
                seeds.shrink(1);
                storage().setChanged();
            }
            return true;
        }
        return false;
    }
}
