package io.github.reiko45.reikosfarming.bees;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.meadow.HoneyFlavor;
import io.github.reiko45.reikosfarming.meadow.MeadowSurvey;
import io.github.reiko45.reikosfarming.meadow.Meadows;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.Containers;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.ItemAbilities;

/**
 * The Apiary: a beehive made for farms. Bees live in it and fill it with honey exactly like a
 * vanilla beehive (it uses the vanilla beehive block entity), with three differences:
 *
 * <ul>
 *   <li>It is crafted from planks, slabs and a flower, so no honeycomb is needed to start.</li>
 *   <li>A wild bee moves into an empty Apiary on its own when flowers grow within
 *       {@value #FLOWER_RADIUS} blocks ({@code apiaryBeeChance} each minute).</li>
 *   <li>Its bees are used to their keeper: taking honey or honeycomb never makes them angry,
 *       so no campfire is needed underneath.</li>
 * </ul>
 *
 * <p>Its honey tastes of the flowers round it, and a meadow of them feeds its bees better: see {@link Meadows}.
 *
 * <p>Right-click it with an empty hand to see how many bees live in it and how full it is. A beekeeper can also put
 * Hive Frames, a Bee Queen and Royal Jelly in it, and sneak and right-click with an empty hand to take things out
 * again: see {@link BeeQueens}. Its front shows a little gold crown while a queen lives there.
 */
public class ApiaryBlock extends BeehiveBlock {
    public static final MapCodec<ApiaryBlock> CODEC = simpleCodec(ApiaryBlock::new);
    /** How often (in ticks) an empty Apiary checks whether a wild bee moves in. */
    public static final int CHECK_INTERVAL = 1200;
    /** How far away flowers can be for a wild bee to move in. */
    public static final int FLOWER_RADIUS = 5;
    /** How far from its hive a bee that lives there can be and still count. Bees fly home from 22 blocks. */
    public static final int BEE_RANGE = 32;
    /** Whether a Bee Queen lives in the Apiary. */
    public static final BooleanProperty QUEEN = BooleanProperty.create("queen");

    public ApiaryBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(QUEEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(QUEEN);
    }

    @Override
    @SuppressWarnings("unchecked")
    public MapCodec<BeehiveBlock> codec() {
        return (MapCodec<BeehiveBlock>) (MapCodec<?>) CODEC;
    }

    // --- Taking honey

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.is(BeeQueens.HIVE_FRAME.get()) || stack.is(BeeQueens.BEE_QUEEN.get()) || stack.is(BeeQueens.ROYAL_JELLY.get())) {
            return useBeekeepingItem(stack, level, pos, player, hand);
        }
        boolean shears = stack.canPerformAction(ItemAbilities.SHEARS_HARVEST);
        boolean bottle = stack.is(Items.GLASS_BOTTLE);
        if (state.getValue(HONEY_LEVEL) < MAX_HONEY_LEVELS || !shears && !bottle) {
            // An empty hand shows what is inside; anything else is used as normal (blocks get placed).
            return stack.isEmpty() ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                    : ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        Item used = stack.getItem();
        if (shears) {
            level.playSound(player, player.getX(), player.getY(), player.getZ(), SoundEvents.BEEHIVE_SHEAR, SoundSource.BLOCKS, 1.0F, 1.0F);
            dropHoneycomb(level, pos);
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            level.gameEvent(player, GameEvent.SHEAR, pos);
        } else {
            level.playSound(player, player.getX(), player.getY(), player.getZ(), SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
            // The honey tastes of the flowers the bees fed on (see MeadowSurvey).
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, Meadows.honeyFrom(level, pos)));
            level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
        }
        if (!level.isClientSide()) {
            player.awardStat(Stats.ITEM_USED.get(used));
        }
        // Unlike a wild hive, the bees stay inside and calm, smoke or no smoke.
        resetHoneyLevel(level, state, pos);
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /** A Hive Frame, a Bee Queen or Royal Jelly, given to the Apiary. */
    private static ItemInteractionResult useBeekeepingItem(ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel serverLevel) || !(level.getBlockEntity(pos) instanceof BeehiveBlockEntity hive)) {
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        String key = "block.reikosfarming.apiary.";
        if (stack.is(BeeQueens.HIVE_FRAME.get())) {
            if (!BeeQueens.addFrame(hive)) {
                player.displayClientMessage(Component.translatable(key + "frames_full", BeeQueens.MAX_FRAMES), true);
                return ItemInteractionResult.CONSUME;
            }
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.8F, 1.3F);
            player.displayClientMessage(Component.translatable(key + "frame_added", BeeQueens.colony(hive).frames(), BeeQueens.MAX_FRAMES), true);
        } else if (stack.is(BeeQueens.BEE_QUEEN.get())) {
            QueenGenes old = BeeQueens.setQueen(hive, BeeQueens.genes(stack));
            ItemStack placed = stack.copyWithCount(1);
            stack.consume(1, player);
            if (old != null) {
                ItemStack back = BeeQueens.queenItem(old);
                if (stack.isEmpty()) {
                    player.setItemInHand(hand, back);
                } else if (!player.getInventory().add(back)) {
                    player.drop(back, false);
                }
            }
            level.playSound(null, pos, SoundEvents.BEEHIVE_ENTER, SoundSource.BLOCKS, 1.0F, 1.2F);
            serverLevel.sendParticles(ParticleTypes.WAX_ON, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 6, 0.3, 0.1, 0.3, 0.0);
            player.displayClientMessage(Component.translatable(old != null ? key + "queen_swapped" : key + "queen_added",
                    placed.getHoverName()), true);
        } else {
            BeeQueens.Rearing rearing = BeeQueens.startRearing(serverLevel, pos, hive);
            if (rearing == BeeQueens.Rearing.STARTED) {
                stack.consume(1, player);
            }
            player.displayClientMessage(Component.translatable(key + "rearing." + rearing.name().toLowerCase(java.util.Locale.ROOT)), true);
            if (rearing != BeeQueens.Rearing.STARTED) {
                return ItemInteractionResult.CONSUME;
            }
        }
        return ItemInteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof BeehiveBlockEntity hive) {
            if (player.isSecondaryUseActive()) {
                takeOut(serverLevel, pos, hive, player);
            } else {
                player.displayClientMessage(status(serverLevel, pos, state, hive), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Sneaking with an empty hand: takes one thing out (see {@link BeeQueens#takeOne}) and hands it over. */
    private static void takeOut(ServerLevel level, BlockPos pos, BeehiveBlockEntity hive, Player player) {
        ItemStack taken = BeeQueens.takeOne(hive);
        if (taken.isEmpty()) {
            player.displayClientMessage(Component.translatable("block.reikosfarming.apiary.nothing_to_take"), true);
            return;
        }
        level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.0F);
        player.displayClientMessage(Component.translatable("block.reikosfarming.apiary.took", taken.getCount(), taken.getHoverName()), true);
        if (!player.getInventory().add(taken)) {
            player.drop(taken, false);
        }
    }

    /**
     * What an empty hand shows: how many bees live here and how full it is, and then the queen, the frames and a young
     * queen being raised, if there are any.
     */
    public static Component status(ServerLevel level, BlockPos pos, BlockState state, BeehiveBlockEntity hive) {
        String key = "block.reikosfarming.apiary.";
        int bees = hive.getOccupantCount() + beesOut(level, pos);
        MutableComponent message;
        if (bees > 0) {
            message = Component.translatable(key + "status", bees, state.getValue(HONEY_LEVEL), MAX_HONEY_LEVELS);
        } else if (hasFlowersNearby(level, pos)) {
            message = Component.translatable(key + "waiting");
        } else {
            message = Component.translatable(key + "no_flowers", FLOWER_RADIUS);
        }
        // The flowers round it, and the honey they make.
        MeadowSurvey meadow = MeadowSurvey.around(level, pos);
        if (meadow.flowers() > 0) {
            HoneyFlavor flavor = meadow.flavor();
            message.append(Component.translatable(meadow.isMeadow() ? key + "status.meadow" : key + "status.flowers", meadow.flowers(),
                    flavor == null ? Component.translatable(key + "plain_honey") : flavor.honey().getDescription()));
        }
        ApiaryColony colony = BeeQueens.existingColony(hive);
        if (colony == null) {
            return message;
        }
        if (colony.queen() != null) {
            message.append(Component.translatable(key + "status.queen", colony.queen().pollination(), colony.queen().honey()));
        }
        if (colony.frames() > 0) {
            message.append(Component.translatable(key + "status.frames", colony.frames(), colony.filledFrames()));
        }
        if (colony.jelly() > 0) {
            message.append(Component.translatable(key + "status.jelly", colony.jelly()));
        }
        if (colony.raised() != null) {
            message.append(Component.translatable(key + "status.raised"));
        } else if (colony.isRearing()) {
            message.append(Component.translatable(key + "status.rearing", BeeQueens.rearingPercent(colony)));
        }
        return message;
    }

    // --- Wild bees moving in

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, BlockEntityType.BEEHIVE, ApiaryBlock::serverTick);
    }

    /** The vanilla beehive's tick, then the Apiary's own: frames, young queens and wild bees moving in. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, BeehiveBlockEntity hive) {
        BeehiveBlockEntity.serverTick(level, pos, state, hive);
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        // Bees that came home with nectar just now fill the frames, once vanilla has added its honey.
        BeeQueens.useDeliveries(serverLevel, pos, hive);
        long time = level.getGameTime() + Mth.getSeed(pos);
        // A young queen being raised grows a little every second.
        if (Math.floorMod(time, BeeQueens.REARING_STEP) == 0) {
            BeeQueens.raise(serverLevel, pos, hive, BeeQueens.REARING_STEP);
        }
        // Each Apiary checks once a minute, spread out so they don't all check on the same tick.
        if (Math.floorMod(time, CHECK_INTERVAL) == 0) {
            tryAttractBee(serverLevel, pos, hive, Config.APIARY_BEE_CHANCE.get());
        }
    }

    /**
     * With {@code chance}, a wild bee moves into the Apiary at {@code pos}, if no bees live there
     * yet and flowers grow nearby. An Apiary with a queen draws bees until her colony is full
     * ({@value BeehiveBlockEntity#MAX_OCCUPANTS} bees). The bee comes out when it is day and not
     * raining. Returns whether one moved in.
     */
    public static boolean tryAttractBee(ServerLevel level, BlockPos pos, BeehiveBlockEntity hive, double chance) {
        ApiaryColony colony = BeeQueens.existingColony(hive);
        boolean queen = colony != null && colony.queen() != null;
        if (hive.isFull() || !queen && !hive.isEmpty() || chance <= 0) {
            return false;
        }
        boolean rolledOut = level.getRandom().nextDouble() >= chance;
        if (!hasFlowersNearby(level, pos)) {
            return false;
        }
        // A meadow round it draws wild bees twice as readily: a second roll if the first missed.
        if (rolledOut && (level.getRandom().nextDouble() >= chance || !MeadowSurvey.around(level, pos).isMeadow())) {
            return false;
        }
        int out = beesOut(level, pos);
        if (queen ? hive.getOccupantCount() + out >= BeehiveBlockEntity.MAX_OCCUPANTS : out > 0) {
            return false;
        }
        hive.storeBee(BeehiveBlockEntity.Occupant.create(0));
        hive.setChanged();
        level.playSound(null, pos, SoundEvents.BEEHIVE_ENTER, SoundSource.BLOCKS, 1.0F, 1.0F);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(hive.getBlockState()));
        return true;
    }

    /** Whether a flower grows within {@value #FLOWER_RADIUS} blocks (2 up or down). */
    public static boolean hasFlowersNearby(Level level, BlockPos pos) {
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-FLOWER_RADIUS, -2, -FLOWER_RADIUS),
                pos.offset(FLOWER_RADIUS, 2, FLOWER_RADIUS))) {
            if (level.isLoaded(near) && level.getBlockState(near).is(BlockTags.FLOWERS)) {
                return true;
            }
        }
        return false;
    }

    /** How many bees that live in the hive at {@code pos} are out flying (within {@value #BEE_RANGE} blocks). */
    public static int beesOut(ServerLevel level, BlockPos pos) {
        return level.getEntitiesOfClass(Bee.class, new AABB(pos).inflate(BEE_RANGE),
                bee -> bee.isAlive() && pos.equals(bee.getHivePos())).size();
    }

    /** A broken Apiary spills its frames, queen and Royal Jelly; the bees go as they do from any beehive. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide() && level.getBlockEntity(pos) instanceof BeehiveBlockEntity hive) {
            ApiaryColony colony = BeeQueens.existingColony(hive);
            if (colony != null) {
                for (ItemStack stack : BeeQueens.contents(colony)) {
                    Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
                }
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.apiary.hint").withStyle(ChatFormatting.GRAY));
    }
}
