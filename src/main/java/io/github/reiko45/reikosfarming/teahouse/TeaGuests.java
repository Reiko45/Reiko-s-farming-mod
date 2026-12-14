package io.github.reiko45.reikosfarming.teahouse;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bakeshop.Customers;
import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import io.github.reiko45.reikosfarming.drinkware.DrinkwareBlockEntity;
import io.github.reiko45.reikosfarming.drinkware.DrinkwareKind;
import java.util.Comparator;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Guests at the tea house: villagers who come by for a cup in the afternoon.
 *
 * <ul>
 *   <li>Every {@value #INTERVAL} ticks from late morning to dusk, a Teapot with tea in it and an empty Teacup set out on a table
 *       beside it (within {@value #PLACE_REACH} blocks) calls over the nearest grown-up villager within {@code teaGuestRange} blocks
 *       who hasn't had tea today (and isn't asleep or trading).</li>
 *   <li>When they get to the pot they're poured a cup, drink it from the teacup set out for them, and leave it on the table. They
 *       think the better of the host, whoever poured the water or set the pot down: {@code teaGuestGossip}, half again for a
 *       herbal blend. Now and then ({@code teaGuestTipChance}) they leave an emerald by the cup.</li>
 * </ul>
 */
public final class TeaGuests {
    /** How often a teapot looks for a guest, or sees how the one it called is getting on, in ticks. */
    public static final int INTERVAL = 100;
    /** How far from the teapot a set-out teacup may be, in blocks across (and one up or down). */
    public static final int PLACE_REACH = 2;
    /** How near the teapot a guest has to be to be served, in blocks. */
    public static final double SERVE_DISTANCE = 2.5;
    /** Ticks a guest called over has to reach the pot before the pot gives up on them. */
    public static final int GIVE_UP_TICKS = 600;
    /** How far above and below a teapot villagers are called from. */
    private static final int GUEST_HEIGHT = 4;
    /** Teatime, by the time of day: from late morning (5000) until dusk (11500). */
    private static final long TEATIME_START = 5000L;
    private static final long TEATIME_END = 11500L;
    /** Where a villager remembers the day they last had tea. */
    public static final String LAST_TEA_DAY = ReikosFarming.id("last_tea_day").toString();

    /** A teacup set out for a guest: the table it's on and its spot. */
    public record Place(DrinkwareBlockEntity table, int slot) {
    }

    private TeaGuests() {
    }

    /** The day it is, by the clock: a new day starts every 24000 ticks of day time. */
    public static long day(Level level) {
        return level.getDayTime() / 24000L;
    }

    /** Whether it's teatime: late morning to dusk. */
    public static boolean isTeatime(Level level) {
        long time = level.getDayTime() % 24000L;
        return time >= TEATIME_START && time < TEATIME_END;
    }

    /** Whether {@code villager} has had tea today already. */
    public static boolean hadTeaToday(Villager villager) {
        var data = villager.getPersistentData();
        return data.contains(LAST_TEA_DAY) && data.getLong(LAST_TEA_DAY) == day(villager.level());
    }

    /** Whether {@code villager} can come for tea: grown up, awake, not trading with a player, and not had tea today. */
    public static boolean canBeGuest(Villager villager) {
        return villager.isAlive() && !villager.isBaby() && !villager.isSleeping() && !villager.isTrading() && !hadTeaToday(villager);
    }

    /** An empty teacup set out on a table near the teapot at {@code pos}, or null if there's none. */
    @Nullable
    public static Place place(Level level, BlockPos pos) {
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-PLACE_REACH, -1, -PLACE_REACH), pos.offset(PLACE_REACH, 1, PLACE_REACH))) {
            if (level.getBlockEntity(near) instanceof DrinkwareBlockEntity table) {
                for (int slot = 0; slot < DrinkwareBlockEntity.SLOTS; slot++) {
                    ItemStack cup = table.get(slot);
                    if (Drinkware.isEmptyGlass(cup) && Drinkware.kindOf(cup) == DrinkwareKind.TEACUP) {
                        return new Place(table, slot);
                    }
                }
            }
        }
        return null;
    }

    /** The nearest villager who can come for tea, within {@code teaGuestRange} of the teapot at {@code pos}. */
    @Nullable
    public static Villager findGuest(ServerLevel level, BlockPos pos) {
        int range = Config.TEA_GUEST_RANGE.get();
        Vec3 centre = Vec3.atCenterOf(pos);
        return level.getEntitiesOfClass(Villager.class, new AABB(pos).inflate(range, GUEST_HEIGHT, range), TeaGuests::canBeGuest)
                .stream()
                .min(Comparator.comparingDouble(villager -> villager.distanceToSqr(centre)))
                .orElse(null);
    }

    /**
     * What a teapot does every {@value #INTERVAL} ticks: serves the guest it called if they've arrived, gives up on them if they're
     * too long, or calls one over if it's teatime ({@code anyTime} skips the clock, for tests) and a cup is set out.
     */
    public static void tick(ServerLevel level, TeapotBlockEntity pot, boolean anyTime) {
        BlockPos pos = pot.getBlockPos();
        if (!Config.TEA_GUESTS.get() || pot.cups() <= 0 || pot.host() == null) {
            pot.setGuest(null, 0L);
            return;
        }
        UUID called = pot.guest();
        if (called != null) {
            Entity entity = level.getEntity(called);
            if (!(entity instanceof Villager villager) || !canBeGuest(villager)
                    || level.getGameTime() - pot.guestCalledAt() > GIVE_UP_TICKS) {
                pot.setGuest(null, 0L);
                return;
            }
            if (villager.distanceToSqr(Vec3.atCenterOf(pos)) <= SERVE_DISTANCE * SERVE_DISTANCE) {
                Place place = place(level, pos);
                if (place != null) {
                    serve(level, pot, villager, place);
                }
                pot.setGuest(null, 0L);
            } else {
                Customers.callOver(villager, pos);
            }
            return;
        }
        if ((anyTime || isTeatime(level)) && place(level, pos) != null) {
            Villager guest = findGuest(level, pos);
            if (guest != null) {
                pot.setGuest(guest.getUUID(), level.getGameTime());
                Customers.callOver(guest, pos);
            }
        }
    }

    /**
     * Serves {@code guest} a cup from {@code pot}, in the teacup at {@code place}: they drink it and leave the cup, think the better
     * of the host, and may leave a tip. Returns the gossip the host got.
     */
    public static int serve(ServerLevel level, TeapotBlockEntity pot, Villager guest, Place place) {
        ItemStack tea = pot.pour();
        if (tea.isEmpty()) {
            return 0;
        }
        int gossip = Config.TEA_GUEST_GOSSIP.get();
        if (tea.is(TeaHouse.BLENDED_TEAS)) {
            gossip += gossip / 2;
        }
        UUID host = pot.host();
        if (host != null && gossip > 0) {
            guest.getGossips().add(host, GossipType.MINOR_POSITIVE, gossip);
        }
        guest.getPersistentData().putLong(LAST_TEA_DAY, day(level));
        BlockPos cup = place.table().getBlockPos();
        guest.getLookControl().setLookAt(Vec3.atCenterOf(cup));
        level.broadcastEntityEvent(guest, (byte) 12); // hearts
        level.playSound(null, guest.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.NEUTRAL, 0.8F, 1.0F);
        level.playSound(null, guest.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 1.0F, guest.getVoicePitch());
        if (level.random.nextFloat() < Config.TEA_GUEST_TIP_CHANCE.get()) {
            Block.popResource(level, cup, new ItemStack(Items.EMERALD));
        }
        return gossip;
    }
}
