package io.github.reiko45.reikosfarming.smithy;

import com.reiko.cars.car.CarCondition;
import com.reiko.cars.car.CarEntity;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.tractor.TractorPartEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Heavy-duty parts for Reiko's Car Mod's Farm Tractor, forged from the car mod's own spare parts and steel. Right-click the
 * tractor with one to fit it; it stays on for good. Each stands up to one part of the car mod's wear and tear
 * ({@link CarCondition}): with {@code forgedPartWear} at 0.5, Steel-Belted Tires make its tires wear half as fast, a Forged
 * Crankshaft its engine, Hardened Brake Drums its brakes, and a Steel Grille Guard halves the dents crashes put in its body.
 *
 * <p>The car mod does the wearing; each tick this gives back that share of whatever a reinforced part lost since the tick
 * before. Repairs at the car mod's Repair Bench work as ever. If the tractor is broken or picked up, its forged parts come off
 * and drop beside it.
 */
public final class ForgedParts {
    private ForgedParts() {
    }

    /** How much of the usual wear a reinforced part still takes, in percent: 50 by default. */
    public static int wearPercent() {
        return (int) Math.round(Config.FORGED_PART_WEAR.get() * 100.0);
    }

    /** Whether {@code tractor} has {@code part} fitted. */
    public static boolean has(Entity tractor, ForgedPart part) {
        return (tractor.getData(Smithy.FORGED_PARTS) & part.bit()) != 0;
    }

    /** The forged parts on {@code tractor}. */
    public static List<ForgedPart> fitted(Entity tractor) {
        List<ForgedPart> parts = new ArrayList<>();
        if (!tractor.hasData(Smithy.FORGED_PARTS)) {
            return parts;
        }
        for (ForgedPart part : ForgedPart.values()) {
            if (has(tractor, part)) {
                parts.add(part);
            }
        }
        return parts;
    }

    /**
     * Fits {@code part} to {@code car} for {@code player}. Returns false (and says why) if it isn't a Farm Tractor, it's locked
     * and not theirs, or it has one already.
     */
    public static boolean fit(CarEntity car, Player player, ForgedPart part) {
        Component name = part.item().getDescription();
        if (!TractorPartEntity.isTractor(car)) {
            player.displayClientMessage(Component.translatable("upgrade.reikosfarming.not_a_tractor", name), true);
            return false;
        }
        if (!car.canBeUsedBy(player)) {
            player.displayClientMessage(Component.translatable("attachment.reikosfarming.locked"), true);
            return false;
        }
        if (has(car, part)) {
            player.displayClientMessage(Component.translatable("item.reikosfarming.forged_part.already", name), true);
            return false;
        }
        car.setData(Smithy.FORGED_PARTS, car.getData(Smithy.FORGED_PARTS) | part.bit());
        car.setData(Smithy.LAST_CONDITION, car.condition());
        car.level().playSound(null, car.getX(), car.getY(), car.getZ(), SoundEvents.SMITHING_TABLE_USE, SoundSource.NEUTRAL, 1.0F, 0.9F);
        player.displayClientMessage(Component.translatable("item.reikosfarming.forged_part.fitted." + part.id(), wearPercent()), true);
        return true;
    }

    /**
     * Gives back the share of the wear {@code tractor}'s reinforced parts took since {@code before}, and returns its wear as it
     * now is.
     */
    public static CarCondition standUp(CarEntity tractor, CarCondition before) {
        CarCondition now = tractor.condition();
        float kept = (float) Config.FORGED_PART_WEAR.get().doubleValue();
        float[] values = {now.oil(), now.engine(), now.tires(), now.brakes(), now.body()};
        boolean changed = false;
        for (ForgedPart part : ForgedPart.values()) {
            if (!has(tractor, part)) {
                continue;
            }
            float was = before.get(part.part());
            float is = now.get(part.part());
            if (is < was) {
                int index = indexOf(part.part());
                values[index] = was - (was - is) * kept;
                changed = true;
            }
        }
        if (!changed) {
            return now;
        }
        CarCondition sturdier = new CarCondition(values[0], values[1], values[2], values[3], values[4], now.damage());
        tractor.setCondition(sturdier);
        return sturdier;
    }

    private static int indexOf(CarCondition.Part part) {
        return switch (part) {
            case OIL -> 0;
            case ENGINE -> 1;
            case TIRES -> 2;
            case BRAKES -> 3;
            default -> 4;
        };
    }

    // --- Events

    /** Right-clicking a car with a forged part fits it, if it's a Farm Tractor. */
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof ForgedPartItem item) || !(event.getTarget() instanceof CarEntity car)) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (!event.getLevel().isClientSide && fit(car, event.getEntity(), item.part())) {
            stack.consume(1, event.getEntity());
        }
    }

    /** Each tick, a tractor with forged parts gets back their share of what it wore. */
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof CarEntity car) || car.level().isClientSide || !car.hasData(Smithy.FORGED_PARTS)) {
            return;
        }
        CarCondition before = car.hasData(Smithy.LAST_CONDITION) ? car.getData(Smithy.LAST_CONDITION) : car.condition();
        car.setData(Smithy.LAST_CONDITION, standUp(car, before));
    }

    /** A tractor that's broken, picked up or killed drops its forged parts. */
    public static void onEntityLeaveLevel(EntityLeaveLevelEvent event) {
        if (!(event.getEntity() instanceof CarEntity car) || car.level().isClientSide || !car.hasData(Smithy.FORGED_PARTS)) {
            return;
        }
        Entity.RemovalReason reason = car.getRemovalReason();
        if (reason == null || !reason.shouldDestroy() || !car.level().getGameRules().getBoolean(GameRules.RULE_DOENTITYDROPS)) {
            return;
        }
        for (ForgedPart part : fitted(car)) {
            car.spawnAtLocation(new ItemStack(part.item()));
        }
        car.removeData(Smithy.FORGED_PARTS);
    }
}
