package io.github.reiko45.reikosfarming.bees;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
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
 * <p>Right-click it with an empty hand to see how many bees live in it and how full it is.
 */
public class ApiaryBlock extends BeehiveBlock {
    public static final MapCodec<ApiaryBlock> CODEC = simpleCodec(ApiaryBlock::new);
    /** How often (in ticks) an empty Apiary checks whether a wild bee moves in. */
    public static final int CHECK_INTERVAL = 1200;
    /** How far away flowers can be for a wild bee to move in. */
    public static final int FLOWER_RADIUS = 5;
    /** How far from its hive a bee that lives there can be and still count. Bees fly home from 22 blocks. */
    public static final int BEE_RANGE = 32;

    public ApiaryBlock(Properties properties) {
        super(properties);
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
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.HONEY_BOTTLE)));
            level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
        }
        if (!level.isClientSide()) {
            player.awardStat(Stats.ITEM_USED.get(used));
        }
        // Unlike a wild hive, the bees stay inside and calm, smoke or no smoke.
        resetHoneyLevel(level, state, pos);
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel serverLevel && level.getBlockEntity(pos) instanceof BeehiveBlockEntity hive) {
            int bees = hive.getOccupantCount() + beesOut(serverLevel, pos);
            Component message;
            if (bees > 0) {
                message = Component.translatable("block.reikosfarming.apiary.status", bees,
                        state.getValue(HONEY_LEVEL), MAX_HONEY_LEVELS);
            } else if (hasFlowersNearby(serverLevel, pos)) {
                message = Component.translatable("block.reikosfarming.apiary.waiting");
            } else {
                message = Component.translatable("block.reikosfarming.apiary.no_flowers", FLOWER_RADIUS);
            }
            player.displayClientMessage(message, true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    // --- Wild bees moving in

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, BlockEntityType.BEEHIVE, ApiaryBlock::serverTick);
    }

    private static void serverTick(Level level, BlockPos pos, BlockState state, BeehiveBlockEntity hive) {
        BeehiveBlockEntity.serverTick(level, pos, state, hive);
        // Each Apiary checks once a minute, spread out so they don't all check on the same tick.
        if (Math.floorMod(level.getGameTime() + Mth.getSeed(pos), CHECK_INTERVAL) == 0 && level instanceof ServerLevel serverLevel) {
            tryAttractBee(serverLevel, pos, hive, Config.APIARY_BEE_CHANCE.get());
        }
    }

    /**
     * With {@code chance}, a wild bee moves into the Apiary at {@code pos}, if no bees live there
     * yet and flowers grow nearby. The bee comes out when it is day and not raining. Returns
     * whether one moved in.
     */
    public static boolean tryAttractBee(ServerLevel level, BlockPos pos, BeehiveBlockEntity hive, double chance) {
        if (!hive.isEmpty() || chance <= 0 || level.getRandom().nextDouble() >= chance) {
            return false;
        }
        if (!hasFlowersNearby(level, pos) || beesOut(level, pos) > 0) {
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

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.apiary.hint").withStyle(ChatFormatting.GRAY));
    }
}
