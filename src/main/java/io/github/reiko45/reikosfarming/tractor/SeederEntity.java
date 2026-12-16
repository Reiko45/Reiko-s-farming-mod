package io.github.reiko45.reikosfarming.tractor;

import io.github.reiko45.reikosfarming.item.SeedBagItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.seedgrade.SeedGrading;
import io.github.reiko45.reikosfarming.tags.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Container;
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
import org.jetbrains.annotations.Nullable;

/**
 * A seeder on a Farm Tractor: a seed box over three openers and press wheels. Lowered, it sows the empty farmland it
 * passes over, three rows at a time (five with wings), from the seeds in its box (nine slots, any mix: it uses the first
 * that will grow there), and once those run out, from seeds in the tractor's toolbox, then in the
 * {@link FarmTrailerEntity Farm Trailer} towed behind it. It takes the same seeds a Seed Bag does.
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

    /** Whether {@code stack} can go in a seeder's box: seeds that plant a crop, as in a Seed Bag, plain or Select. */
    public static boolean canSow(ItemStack stack) {
        return SeedBagItem.canHold(stack)
                || SeedGrading.isPlainSelect(stack) && stack.is(ModTags.Items.SEED_BAG_SEEDS) && stack.getItem() instanceof BlockItem;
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

    /** Just behind the seed box and press wheels. */
    @Override
    public double rearHitch() {
        return 10.0 / 16.0;
    }

    @Override
    public float spinPerBlock() {
        return 1.0F / WHEEL_RADIUS;
    }

    @Override
    protected boolean canWork(Player driver) {
        ToolboxEntity toolbox = toolbox();
        FarmTrailerEntity trailer = trailer();
        if (storage().isEmpty() && (toolbox == null || !hasSeeds(toolbox.storage())) && (trailer == null || !hasSeeds(trailer.bed()))) {
            if (!saidEmpty) {
                driver.displayClientMessage(Component.translatable("attachment.reikosfarming.seeder.empty"), true);
                saidEmpty = true;
            }
            return false;
        }
        saidEmpty = false;
        return true;
    }

    /** Whether {@code container} holds any seeds a seeder can sow. */
    private static boolean hasSeeds(Container container) {
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            if (canSow(container.getItem(slot))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Sows the farmland at {@code ground}, if nothing's growing there, with the first seeds in the box that grow on it, or
     * else the first in the tractor's toolbox, or else the first in the trailer.
     */
    @Override
    protected boolean work(ServerLevel level, BlockPos ground, Player driver) {
        BlockPos spot = ground.above();
        if (!level.isEmptyBlock(spot)) {
            return false;
        }
        Boolean sown = sowFrom(storage(), level, spot, driver);
        ToolboxEntity toolbox = toolbox();
        if (sown == null && toolbox != null) {
            sown = sowFrom(toolbox.storage(), level, spot, driver);
        }
        FarmTrailerEntity trailer = trailer();
        if (sown == null && trailer != null) {
            sown = sowFrom(trailer.bed(), level, spot, driver);
        }
        return sown != null && sown;
    }

    /**
     * Sows {@code spot} with the first seeds in {@code container} that grow there, as {@code driver}. Returns true if it
     * did, false if the driver may not plant there, or null if none of the seeds will grow there. The hand-pushed
     * {@link io.github.reiko45.reikosfarming.drill.SeedDrillEntity Seed Drill} sows the same way.
     */
    @Nullable
    public static Boolean sowFrom(Container container, ServerLevel level, BlockPos spot, Player driver) {
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            ItemStack seeds = container.getItem(slot);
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
            // A crop sown from Select seed remembers it.
            SeedGrading.sown(level, spot, plant.getBlock(), seeds);
            if (!driver.hasInfiniteMaterials()) {
                seeds.shrink(1);
                container.setChanged();
            }
            return true;
        }
        return null;
    }
}
