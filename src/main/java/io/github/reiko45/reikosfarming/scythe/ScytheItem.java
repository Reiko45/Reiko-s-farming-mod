package io.github.reiko45.reikosfarming.scythe;

import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntSupplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * A scythe: a long blade on a two-handed snath, for mowing a meadow or cutting a field of grain in wide sweeps.
 *
 * <p>Hold right-click to swing it back (it takes {@value #WIND_UP} ticks, half a second) and let go to sweep it round in
 * a half circle in front of you, out to its reach: by default iron 2 blocks, gold and diamond 3, netherite 4 (set per tier
 * in the config). The sweep mows down grass, ferns and dead bushes ({@link Scythes#CUTS}) and harvests and replants ripe
 * grain ({@link Scythes#CROPS}: wheat, rice, sorghum, and HarvestCraft's barley, oats and rye...), on the level you stand
 * on and one block up or down, so it follows a slope. Unripe grain, flowers and other crops are left standing: the sickles
 * are for picking a patch of anything.
 *
 * <p>It takes both hands, so it only swings from the main hand with the off hand empty. One swing that cuts anything costs
 * one durability. Fortune on it brings more seeds and grain, as on a sickle.
 */
public class ScytheItem extends Item {
    /** How long the scythe must be swung back before letting go sweeps it, in ticks. */
    public static final int WIND_UP = 10;
    /** How far below and above the level you stand on it cuts, in blocks. */
    public static final int SLOPE = 1;
    /** How far round to each side of straight ahead the sweep goes, as the cosine of the angle: a little past square. */
    private static final double SIDE_REACH = -0.2;
    private static final int USE_DURATION = 72000;

    private final TagKey<Item> repairMaterial;
    private final IntSupplier reach;
    private final int enchantmentValue;

    /**
     * @param repairMaterial   what repairs it in an anvil, e.g. {@code c:ingots/iron}
     * @param reach            how far its sweep reaches, in blocks, read from the config
     * @param enchantmentValue how good its enchanting table offers are, like vanilla tools of the same material
     */
    public ScytheItem(Properties properties, TagKey<Item> repairMaterial, IntSupplier reach, int enchantmentValue) {
        super(properties);
        this.repairMaterial = repairMaterial;
        this.reach = reach;
        this.enchantmentValue = enchantmentValue;
    }

    /** How far out this scythe's sweep reaches from where you stand, in blocks. */
    public int getReach() {
        return reach.getAsInt();
    }

    /** Whether {@code player} has their hands free to swing a scythe: it's in their main hand and the off hand is empty. */
    public static boolean handsFree(Player player, InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND && player.getOffhandItem().isEmpty();
    }

    /** Starts swinging it back, if both hands are free for it. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!handsFree(player, hand)) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("item.reikosfarming.scythe.two_handed"), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        if (player.isSpectator() || !player.mayBuild()) {
            return InteractionResultHolder.pass(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return USE_DURATION;
    }

    /** Drawn as it's swung back by the client's own hand and arm poses (see the mod's client code), not a vanilla one. */
    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    /** How far it's been swung back, 0 to 1 once it's ready to sweep, from how long it's been held. */
    public static float windUp(int ticksUsing) {
        return Math.min(1.0F, ticksUsing / (float) WIND_UP);
    }

    /** Letting go once it's swung right back sweeps it round. */
    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (!(entity instanceof Player player) || getUseDuration(stack, entity) - timeLeft < WIND_UP) {
            return;
        }
        InteractionHand hand = player.getUsedItemHand();
        if (!handsFree(player, hand)) {
            return;
        }
        player.swing(hand); // the client swings its own arm; the server shows the others
        if (level instanceof ServerLevel serverLevel) {
            sweep(serverLevel, player, stack);
        }
    }

    /**
     * Sweeps the scythe round in front of {@code player}: mows what it cuts and harvests ripe grain in its swath, as far as
     * they may change things there. Returns how many blocks it cut or harvested. Costs one durability if that's any.
     */
    public int sweep(ServerLevel level, Player player, ItemStack scythe) {
        int cut = 0;
        if (player.mayBuild()) {
            for (BlockPos pos : swath(player, getReach())) {
                if (level.isLoaded(pos) && mow(level, pos, player, scythe)) {
                    cut++;
                }
            }
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F,
                0.8F + level.random.nextFloat() * 0.2F);
        showSweep(level, player);
        player.awardStat(Stats.ITEM_USED.get(this));
        if (cut > 0) {
            player.causeFoodExhaustion(0.1F); // as much as a sword swing
            scythe.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        }
        return cut;
    }

    /**
     * The blocks a sweep from {@code player} reaches: those whose middles lie in the half circle in front of them (a little
     * past square to each side), {@code reach} blocks out, and the one they stand in; on the level they stand on and
     * {@value #SLOPE} block above and below it. Nearest first.
     */
    public static List<BlockPos> swath(Player player, int reach) {
        Vec3 at = player.position();
        Vec3 ahead = Vec3.directionFromRotation(0.0F, player.getYRot());
        // The level of the plants they stand among: on farmland (a little lower than a full block) it's the crops' level too.
        BlockPos base = BlockPos.containing(at.x, at.y + 0.5, at.z);
        double radius = reach + 0.5;
        List<BlockPos> columns = new ArrayList<>();
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                double x = base.getX() + dx + 0.5 - at.x;
                double z = base.getZ() + dz + 0.5 - at.z;
                double distance = Math.sqrt(x * x + z * z);
                boolean underfoot = dx == 0 && dz == 0;
                if (!underfoot && (distance > radius || (x * ahead.x + z * ahead.z) < SIDE_REACH * distance)) {
                    continue;
                }
                columns.add(base.offset(dx, 0, dz));
            }
        }
        columns.sort((a, b) -> Double.compare(a.distToCenterSqr(at), b.distToCenterSqr(at)));
        List<BlockPos> blocks = new ArrayList<>();
        for (BlockPos column : columns) {
            for (int dy = -SLOPE; dy <= SLOPE; dy++) {
                blocks.add(column.above(dy));
            }
        }
        return blocks;
    }

    /** Whether a scythe cuts down {@code state} whatever its age (grass and the like). */
    public static boolean cuts(BlockState state) {
        return state.is(Scythes.CUTS);
    }

    /** Whether a scythe harvests {@code state}: ripe grain. */
    public static boolean harvests(BlockState state) {
        return state.is(Scythes.CROPS) && RightClickHarvest.isRipeHarvestableCrop(state);
    }

    /** Cuts what's at {@code pos}, if the scythe cuts it and {@code player} may. Returns whether it did. */
    private static boolean mow(ServerLevel level, BlockPos pos, Player player, ItemStack scythe) {
        BlockState state = level.getBlockState(pos);
        if (!level.mayInteract(player, pos)) {
            return false;
        }
        if (harvests(state)) {
            return RightClickHarvest.harvest(level, pos, state, player, scythe);
        }
        if (!cuts(state)) {
            return false;
        }
        // The top of tall grass is cut from its foot, which is where its loot comes from.
        if (state.getBlock() instanceof DoublePlantBlock && state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER) {
            pos = pos.below();
            state = level.getBlockState(pos);
            if (!cuts(state)) {
                return false;
            }
        }
        if (player instanceof ServerPlayer serverPlayer
                && CommonHooks.fireBlockBreak(level, serverPlayer.gameMode.getGameModeForPlayer(), serverPlayer, pos, state).isCanceled()) {
            return false; // a claim, or another mod, says no
        }
        Block.dropResources(state, level, pos, null, player, scythe);
        level.destroyBlock(pos, false, player);
        player.awardStat(Stats.BLOCK_MINED.get(state.getBlock()));
        return true;
    }

    /** Sweep marks in an arc in front of {@code player}, like a sword's sweeping attack but wider. */
    private void showSweep(ServerLevel level, Player player) {
        double radius = Math.max(1.0, getReach() * 0.7);
        float yaw = player.getYRot();
        for (int i = -2; i <= 2; i++) {
            Vec3 dir = Vec3.directionFromRotation(0.0F, yaw + i * 35.0F);
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, player.getX() + dir.x * radius, player.getY() + 0.5,
                    player.getZ() + dir.z * radius, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.scythe.reach", getReach()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.reikosfarming.scythe.hint").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public int getEnchantmentValue() {
        return enchantmentValue;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairCandidate) {
        return repairCandidate.is(repairMaterial);
    }

    /** Smoothly from 0 at rest to 1 swung right back, for drawing it: {@link #windUp} with the partial tick. */
    public static float windUp(LivingEntity entity, float partialTick) {
        if (!entity.isUsingItem() || !(entity.getUseItem().getItem() instanceof ScytheItem)) {
            return 0.0F;
        }
        return Mth.clamp((entity.getTicksUsingItem() + partialTick) / WIND_UP, 0.0F, 1.0F);
    }
}
