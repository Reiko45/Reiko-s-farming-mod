package io.github.reiko45.reikosfarming.beekeeping;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A Bee Smoker: a tin firebox with a spout and a pair of bellows. Right-click to puff cool smoke where you're looking, up to
 * {@value #REACH} blocks off (see {@link BeeSmoke#puff}). Each puff burns one of its {@value #MAX_FUEL} puffs of fuel; load it
 * like a bundle, right-clicking fuel onto it in your inventory (or it onto fuel), {@value #PUFFS_PER_FUEL} puffs to the piece.
 */
public class BeeSmokerItem extends Item {
    /** The most puffs of fuel it holds. */
    public static final int MAX_FUEL = 64;
    /** Puffs from one piece of fuel. */
    public static final int PUFFS_PER_FUEL = 8;
    /** How far it puffs, in blocks. */
    public static final double REACH = 4.0;
    /** Ticks between puffs. */
    public static final int COOLDOWN = 10;
    /** Smoke grey, for the fuel bar. */
    private static final int BAR_COLOR = 0x9AA4AC;

    public BeeSmokerItem(Properties properties) {
        super(properties);
    }

    /** How many puffs of fuel {@code stack} has left. */
    public static int fuel(ItemStack stack) {
        return stack.getOrDefault(Beekeeping.SMOKER_FUEL.get(), 0);
    }

    public static void setFuel(ItemStack stack, int fuel) {
        stack.set(Beekeeping.SMOKER_FUEL.get(), Mth.clamp(fuel, 0, MAX_FUEL));
    }

    /** Whether {@code stack} is something a smoker burns. */
    public static boolean isFuel(ItemStack stack) {
        return !stack.isEmpty() && stack.is(Beekeeping.SMOKER_FUEL_ITEMS);
    }

    /**
     * Loads {@code smoker} with as much of {@code fuel} as it has room for (a piece takes up {@value #PUFFS_PER_FUEL} puffs, and
     * goes in as long as there's any room), using it up. Returns how many pieces went in.
     */
    public static int load(ItemStack smoker, ItemStack fuel) {
        if (!isFuel(fuel)) {
            return 0;
        }
        int pieces = 0;
        int puffs = fuel(smoker);
        while (pieces < fuel.getCount() && puffs < MAX_FUEL) {
            puffs += PUFFS_PER_FUEL;
            pieces++;
        }
        if (pieces > 0) {
            setFuel(smoker, puffs);
            fuel.shrink(pieces);
        }
        return pieces;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack smoker = player.getItemInHand(hand);
        boolean creative = player.getAbilities().instabuild;
        if (fuel(smoker) <= 0 && !creative) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("item.reikosfarming.bee_smoker.empty"), true);
            }
            return InteractionResultHolder.fail(smoker);
        }
        Vec3 eye = player.getEyePosition();
        HitResult hit = player.pick(REACH, 1.0F, false);
        Vec3 center = hit.getType() == HitResult.Type.MISS ? eye.add(player.getLookAngle().scale(REACH - 1.0)) : hit.getLocation();
        if (level instanceof ServerLevel server) {
            // A stream of smoke from the spout to where it's aimed, then a cloud there.
            Vec3 spout = eye.add(player.getLookAngle().scale(0.6)).add(0.0, -0.3, 0.0);
            Vec3 path = center.subtract(spout);
            for (int i = 1; i <= 6; i++) {
                Vec3 at = spout.add(path.scale(i / 6.0));
                server.sendParticles(ParticleTypes.WHITE_SMOKE, at.x, at.y, at.z, 2, 0.08 * i, 0.06 * i, 0.08 * i, 0.01);
            }
            server.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, center.x, center.y, center.z, 2, 0.4, 0.2, 0.4, 0.003);
            BeeSmoke.puff(server, center);
            level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), Beekeeping.SMOKER_PUFF.get(), SoundSource.PLAYERS, 0.8F,
                    0.9F + level.random.nextFloat() * 0.2F);
            player.gameEvent(GameEvent.ITEM_INTERACT_FINISH);
            if (!creative) {
                setFuel(smoker, fuel(smoker) - 1);
            }
        }
        player.getCooldowns().addCooldown(this, COOLDOWN);
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(smoker, level.isClientSide);
    }

    /** Right-clicking fuel onto the smoker (in a slot) loads it. */
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack smoker, ItemStack other, Slot slot, ClickAction action, Player player, SlotAccess access) {
        if (smoker.getCount() != 1 || action != ClickAction.SECONDARY || !slot.allowModification(player) || !isFuel(other)) {
            return false;
        }
        if (load(smoker, other) > 0) {
            player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
        }
        return true;
    }

    /** Right-clicking the smoker onto fuel in a slot loads it from there. */
    @Override
    public boolean overrideStackedOnOther(ItemStack smoker, Slot slot, ClickAction action, Player player) {
        if (smoker.getCount() != 1 || action != ClickAction.SECONDARY || !isFuel(slot.getItem()) || !slot.allowModification(player)) {
            return false;
        }
        ItemStack fuel = slot.getItem();
        if (load(smoker, fuel) > 0) {
            slot.setChanged();
            player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
        }
        return true;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * fuel(stack) / MAX_FUEL);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return BAR_COLOR;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.bee_smoker.fuel", fuel(stack), MAX_FUEL).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.reikosfarming.bee_smoker.hint").withStyle(ChatFormatting.GRAY));
    }
}
