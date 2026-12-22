package io.github.reiko45.reikosfarming.feature;

import io.github.reiko45.reikosfarming.ape.OrangutanEntity;
import io.github.reiko45.reikosfarming.florist.CutFlowerCropBlock;
import io.github.reiko45.reikosfarming.fruit.BananaPlantBlock;
import io.github.reiko45.reikosfarming.fruit.CitrusPotBlock;
import io.github.reiko45.reikosfarming.fruit.StrawberryPlantBlock;
import io.github.reiko45.reikosfarming.mushroomlog.MushroomLogBlock;
import io.github.reiko45.reikosfarming.hedge.HedgeBlock;
import io.github.reiko45.reikosfarming.silk.MulberryBushBlock;
import io.github.reiko45.reikosfarming.tea.BeverageBushBlock;
import io.github.reiko45.reikosfarming.spice.SpicePlantBlock;
import io.github.reiko45.reikosfarming.spirits.AgaveBlock;
import io.github.reiko45.reikosfarming.spirits.JuniperBushBlock;
import io.github.reiko45.reikosfarming.vineyard.GrapeTrellisBlock;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.item.SickleItem;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.mushroom.SporeJarItem;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.scythe.ScytheItem;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Right-click a ripe crop to harvest it and replant it in one go.
 *
 * <p>Works on any {@link CropBlock} in the {@code reikosfarming:right_click_harvestable} block tag,
 * which holds {@code #minecraft:crops} (wheat, carrots, potatoes, beetroots, ...) and every
 * Pam's HarvestCraft 2 crop. Modpacks can add or remove crops with a data pack.
 *
 * <p>The crop drops what it would drop if broken, minus one seed (or, for crops like carrots and
 * HarvestCraft's, one of the crop items) which is used to replant it. Sneaking turns it off, so
 * players can still use items on the block. Can be switched off with {@code rightClickHarvest} in
 * the common config.
 */
public final class RightClickHarvest {
    private RightClickHarvest() {
    }

    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !Config.RIGHT_CLICK_HARVEST.get()) {
            return;
        }
        Player player = event.getEntity();
        if (player.getMainHandItem().getItem() instanceof SickleItem) {
            return; // the sickle harvests a whole area itself
        }
        if (player.getMainHandItem().getItem() instanceof ScytheItem) {
            return; // the scythe is swung back with right-click, and sweeps a whole swath when let go
        }
        if (player.getMainHandItem().getItem() instanceof SporeJarItem) {
            return; // the jar collects spores from ripe mushrooms instead of picking them
        }
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof CutFlowerCropBlock && player.getMainHandItem().is(Tags.Items.TOOLS_SHEAR)) {
            return; // shears cut a cut flower's blooms and leave it to bud again, instead of digging it up
        }
        if (!canHarvest(level, pos, state, player)) {
            return;
        }

        // Cancel on both sides: the client swings the arm and does not try to use the held item,
        // and the server does the actual harvesting.
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (level instanceof ServerLevel serverLevel) {
            harvest(serverLevel, pos, state, player, player.getMainHandItem());
            OrangutanEntity.watch(serverLevel, pos, player); // one that trusts them picks another for them
        }
    }

    public static boolean isRipeHarvestableCrop(BlockState state) {
        return (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state) || GrapeTrellisBlock.isRipe(state)
                || BeverageBushBlock.isRipe(state) || SpicePlantBlock.isRipe(state) || MulberryBushBlock.isRipe(state)
                || JuniperBushBlock.isRipe(state) || AgaveBlock.isRipe(state) || MushroomLogBlock.isRipe(state) || HedgeBlock.isRipe(state)
                || StrawberryPlantBlock.isRipe(state) || CitrusPotBlock.isRipe(state) || BananaPlantBlock.isRipe(state))
                && state.is(ModTags.Blocks.RIGHT_CLICK_HARVESTABLE);
    }

    private static boolean canHarvest(Level level, BlockPos pos, BlockState state, Player player) {
        return isRipeHarvestableCrop(state)
                && !player.isSpectator()
                && !player.isSecondaryUseActive() // sneaking
                && player.mayBuild()               // not in adventure mode
                && level.mayInteract(player, pos); // not spawn-protected
    }

    /**
     * Harvests a ripe crop and replants it. {@code tool} is used for the loot table, so Fortune on
     * it adds drops. Returns false (and changes nothing) if the block is not a ripe, harvestable crop.
     */
    public static boolean harvest(ServerLevel level, BlockPos pos, BlockState state, @Nullable Player player, ItemStack tool) {
        return harvest(level, pos, state, player, tool, stack -> Block.popResource(level, pos, stack));
    }

    /**
     * Like {@link #harvest(ServerLevel, BlockPos, BlockState, Player, ItemStack)}, but hands each
     * drop to {@code sink} instead of dropping it on the ground. The Auto-Harvester uses this to
     * keep what it harvests.
     */
    public static boolean harvest(ServerLevel level, BlockPos pos, BlockState state, @Nullable Player player, ItemStack tool,
            Consumer<ItemStack> sink) {
        // Everything picked goes in the Farm Ledger: the player's, or the nearest farmer's for a machine or a golem.
        // Written down before it's put away anywhere, while its count still holds.
        return pick(level, pos, state, player, tool, stack -> {
            FarmLedger.recordHarvest(level, pos, player, stack);
            sink.accept(stack);
        });
    }

    /**
     * Picks a ripe crop and replants it, as {@link #harvest} does, without writing it in anyone's Farm Ledger: for a thief that has
     * it off the plant, say. Returns false (and changes nothing) if it isn't a ripe, harvestable crop.
     */
    public static boolean pick(ServerLevel level, BlockPos pos, BlockState state, @Nullable Player player, ItemStack tool,
            Consumer<ItemStack> dropSink) {
        if (!isRipeHarvestableCrop(state)) {
            return false;
        }
        if (state.getBlock() instanceof GrapeTrellisBlock) {
            // A grape vine stays on its trellis: only its grapes come off.
            return GrapeTrellisBlock.harvest(level, pos, state, player, dropSink);
        }
        if (state.getBlock() instanceof BeverageBushBlock) {
            // A tea or coffee bush stays too: its leaves or cherries are picked, and it grows more.
            return BeverageBushBlock.pick(level, pos, state, player, dropSink);
        }
        if (state.getBlock() instanceof MulberryBushBlock) {
            // And a mulberry bush: its leaves and berries are picked, and it grows more.
            return MulberryBushBlock.pick(level, pos, state, player, dropSink);
        }
        if (state.getBlock() instanceof SpicePlantBlock) {
            // So does a spice plant: its peppercorns, bark or pods are picked, and it grows more.
            return SpicePlantBlock.pick(level, pos, state, player, dropSink);
        }
        if (state.getBlock() instanceof JuniperBushBlock) {
            // And a juniper bush: its berries are picked, and it grows more.
            return JuniperBushBlock.pick(level, pos, state, player, dropSink);
        }
        if (state.getBlock() instanceof AgaveBlock) {
            // An agave has its heart cut out, and a pup takes its place.
            return AgaveBlock.pick(level, pos, state, player, dropSink);
        }
        if (state.getBlock() instanceof MushroomLogBlock) {
            // A Shiitake or Oyster Log has its mushrooms picked, and rests to fruit again.
            return MushroomLogBlock.pick(level, pos, state, player, dropSink);
        }
        if (state.getBlock() instanceof HedgeBlock) {
            // A hedge has its berries picked, and goes back to leaf for next year.
            return HedgeBlock.pick(level, pos, state, player, dropSink);
        }
        if (state.getBlock() instanceof StrawberryPlantBlock) {
            // A Strawberry Plant has its berries picked, and flowers again.
            return StrawberryPlantBlock.pick(level, pos, state, player, dropSink);
        }
        if (state.getBlock() instanceof CitrusPotBlock) {
            // A potted citrus tree has its fruit picked, and blossoms again.
            return CitrusPotBlock.pick(level, pos, state, player, dropSink);
        }
        if (state.getBlock() instanceof BananaPlantBlock) {
            // So does a potted banana plant: its bunch is cut, and it flowers again.
            return BananaPlantBlock.pick(level, pos, state, player, dropSink);
        }
        CropBlock crop = (CropBlock) state.getBlock();
        List<ItemStack> drops = Block.getDrops(state, level, pos, null, player, tool);

        // Use one of the drops to replant: the crop's own seed if it dropped one, otherwise any
        // drop that plants this crop (a carrot for carrots, a tomato for HarvestCraft tomatoes).
        Item seed = crop.getCloneItemStack(level, pos, state).getItem();
        boolean replanted = takeOne(drops, stack -> stack.is(seed))
                || takeOne(drops, stack -> stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() == crop);
        BlockState newState = replanted ? crop.getStateForAge(0) : level.getFluidState(pos).createLegacyBlock();

        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state)); // break sound and particles
        level.setBlock(pos, newState, Block.UPDATE_ALL);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, newState));
        drops.stream().filter(stack -> !stack.isEmpty()).forEach(dropSink);

        if (player != null) {
            player.awardStat(Stats.BLOCK_MINED.get(crop));
            player.causeFoodExhaustion(0.005F); // same as breaking a block
        }
        return true;
    }

    /** Uses up one matching drop, a plain one if there is one, so quality produce is kept. */
    private static boolean takeOne(List<ItemStack> drops, Predicate<ItemStack> filter) {
        return takeFirst(drops, filter.and(stack -> CropQuality.get(stack) == null)) || takeFirst(drops, filter);
    }

    private static boolean takeFirst(List<ItemStack> drops, Predicate<ItemStack> filter) {
        for (ItemStack stack : drops) {
            if (!stack.isEmpty() && filter.test(stack)) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }
}
