package io.github.reiko45.reikosfarming.vet;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * The vet's supplies used by hand, and the Stethoscope. Runs before the animal's own interaction (like animal care's medicine
 * and brush): right-click a farm animal with
 *
 * <ul>
 *   <li>a Stethoscope to examine it ({@link Examination});</li>
 *   <li>a Bandage to dress its wound;</li>
 *   <li>a Splint to set its lame leg, if it's been brought to a Vet Bench (anywhere else it says so);</li>
 *   <li>a Dewormer or an Animal Vaccine to dose it, which gives the bottle back.</li>
 * </ul>
 */
public final class VetTreatments {
    private VetTreatments() {
    }

    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Animal animal) || !AnimalCare.isCaredFor(animal)) {
            return;
        }
        ItemStack stack = event.getItemStack();
        Player player = event.getEntity();
        if (stack.is(Vet.STETHOSCOPE.get())) {
            done(event);
            if (player instanceof ServerPlayer serverPlayer) {
                Examination.examine(serverPlayer, animal);
            }
            return;
        }
        if (!AnimalCare.enabled()) {
            return;
        }
        if (stack.is(Vet.BANDAGES)) {
            use(event, animal, Injuries.hasOpenWound(animal), () -> Injuries.bandage(animal), "bandaged", "no_wound",
                    SoundEvents.WOOL_PLACE);
        } else if (stack.is(Vet.SPLINTS)) {
            if (Injuries.needsSplint(animal) && benchNear(animal) == null) {
                done(event);
                if (!event.getLevel().isClientSide()) {
                    player.displayClientMessage(Component.translatable("vet.reikosfarming.splint_at_bench", animal.getDisplayName()), true);
                }
                return;
            }
            use(event, animal, Injuries.needsSplint(animal), () -> Injuries.splint(animal), "splinted", "not_lame",
                    SoundEvents.WOOD_PLACE);
        } else if (stack.is(Vet.DEWORMERS)) {
            use(event, animal, !Injuries.isDewormed(animal), () -> {
                boolean dosed = Injuries.deworm(animal);
                Injuries.refresh(animal);
                return dosed;
            }, "dewormed", "already_dewormed", SoundEvents.GENERIC_DRINK);
        } else if (stack.is(Vet.VACCINES)) {
            use(event, animal, !Injuries.isVaccinated(animal), () -> Injuries.vaccinate(animal), "vaccinated", "already_vaccinated",
                    SoundEvents.GENERIC_DRINK);
        }
    }

    private interface Treatment {
        boolean apply();
    }

    /**
     * Uses the supply in the player's hand on {@code animal}, if it {@code needs} it: one is used up (a bottle comes back) and
     * the player is told so; if it doesn't, the player is told that instead, and nothing's used.
     */
    private static void use(PlayerInteractEvent.EntityInteract event, Animal animal, boolean needs, Treatment treatment, String doneKey,
            String notNeededKey, SoundEvent sound) {
        done(event);
        Player player = event.getEntity();
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!needs || !treatment.apply()) {
            event.setCancellationResult(InteractionResult.CONSUME);
            player.displayClientMessage(Component.translatable("vet.reikosfarming." + notNeededKey, animal.getDisplayName()), true);
            return;
        }
        ItemStack stack = event.getItemStack();
        ItemStack left = stack.getCraftingRemainingItem();
        if (left.isEmpty()) {
            stack.consume(1, player);
        } else {
            player.setItemInHand(event.getHand(), ItemUtils.createFilledResult(stack, player, left));
        }
        level.playSound(null, animal.getX(), animal.getY(), animal.getZ(), sound, SoundSource.PLAYERS, 0.8F, 1.2F);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, animal.getX(), animal.getY() + animal.getBbHeight() * 0.9, animal.getZ(), 4,
                animal.getBbWidth() * 0.3, 0.15, animal.getBbWidth() * 0.3, 0.02);
        animal.gameEvent(GameEvent.ENTITY_INTERACT, player);
        player.displayClientMessage(Component.translatable("vet.reikosfarming." + doneKey, animal.getDisplayName()), true);
    }

    private static void done(PlayerInteractEvent.EntityInteract event) {
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    /** The Vet Bench {@code animal} has been brought to (it's within {@link Vet#PATIENT_REACH} of it), or null. */
    @Nullable
    public static VetBenchBlockEntity benchNear(Animal animal) {
        Level level = animal.level();
        int reach = (int) Math.ceil(Vet.PATIENT_REACH);
        BlockPos at = animal.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-reach, -Vet.HEIGHT, -reach), at.offset(reach, Vet.HEIGHT, reach))) {
            if (level.getBlockEntity(pos) instanceof VetBenchBlockEntity bench && bench.isPatient(animal)) {
                return bench;
            }
        }
        return null;
    }

    /** The space round {@code pos} where a bench's patients stand. */
    static AABB patientSpace(BlockPos pos) {
        return new AABB(pos).inflate(Vet.PATIENT_REACH, Vet.HEIGHT, Vet.PATIENT_REACH);
    }
}
