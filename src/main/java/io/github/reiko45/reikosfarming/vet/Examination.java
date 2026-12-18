package io.github.reiko45.reikosfarming.vet;

import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.animal.Animal;

/**
 * A Stethoscope's examination of a farm animal, written to the chat: its health, temperature, mood and appetite, its injuries
 * and how soon they'll mend, ticks and worms, whether it's vaccinated and dewormed, whether it's ready to breed (or how soon it
 * grows up), and what's making it feel the way it does.
 */
public final class Examination {
    /** Ticks in a Minecraft day, and in a minute. */
    private static final long DAY = 24000L;
    private static final long MINUTE = 1200L;

    private Examination() {
    }

    /** Examines {@code animal} for {@code player}: a heartbeat, and the findings in the chat. */
    public static void examine(ServerPlayer player, Animal animal) {
        player.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 0.7F, 1.6F);
        for (Component line : findings(animal)) {
            player.sendSystemMessage(line);
        }
    }

    /** What an examination of {@code animal} finds, a line each, the first saying who it is. */
    public static List<Component> findings(Animal animal) {
        List<Component> lines = new ArrayList<>();
        HealthSigns signs = HealthSigns.of(animal);
        Component name = animal.hasCustomName() ? animal.getDisplayName() : Breeds.displayName(animal);
        lines.add(Component.translatable("vet.reikosfarming.exam.title", name).withStyle(ChatFormatting.GOLD));
        lines.add(line("health", Component.literal(hearts(signs.health()) + " / " + hearts(signs.maxHealth()) + " \u2764")
                .withStyle(signs.hurt() ? ChatFormatting.RED : ChatFormatting.GREEN)));

        boolean caredFor = AnimalCare.enabled() && AnimalCare.isCaredFor(animal);
        if (caredFor) {
            lines.add(line("temperature", Component.translatable(signs.sick() ? "vet.reikosfarming.exam.fever" : "vet.reikosfarming.exam.normal")
                    .withStyle(signs.sick() ? ChatFormatting.RED : ChatFormatting.GREEN)));
            lines.add(line("mood", Component.translatable("vet.reikosfarming.exam.mood_value", Component.translatable(signs.mood().key()),
                    Component.translatable(signs.hunger().key()))));
            lines.add(line("injuries", injuries(animal, signs)));
            lines.add(line("parasites", parasites(signs)));
            lines.add(line("prevention", prevention(animal)));
        }
        lines.add(line("breeding", breeding(animal)));
        if (caredFor) {
            List<Component> reasons = AnimalCare.reasons(animal);
            if (!reasons.isEmpty()) {
                MutableComponent joined = Component.empty();
                for (int i = 0; i < reasons.size(); i++) {
                    if (i > 0) {
                        joined.append(", ");
                    }
                    joined.append(reasons.get(i));
                }
                lines.add(line("notes", joined.withStyle(ChatFormatting.GRAY)));
            }
        }
        return lines;
    }

    private static Component line(String what, Component value) {
        return Component.translatable("vet.reikosfarming.exam." + what, value).withStyle(ChatFormatting.YELLOW);
    }

    private static Component injuries(Animal animal, HealthSigns signs) {
        if (!signs.wounded() && !signs.lame()) {
            return Component.translatable("vet.reikosfarming.exam.no_injuries").withStyle(ChatFormatting.GREEN);
        }
        MutableComponent found = Component.empty();
        if (signs.wounded()) {
            found.append(Component.translatable(signs.bandaged() ? "vet.reikosfarming.exam.wound_dressed" : "vet.reikosfarming.exam.wound_open",
                    duration(Injuries.woundMendsIn(animal))).withStyle(signs.bandaged() ? ChatFormatting.WHITE : ChatFormatting.RED));
        }
        if (signs.lame()) {
            if (signs.wounded()) {
                found.append(", ");
            }
            found.append(Component.translatable(signs.splinted() ? "vet.reikosfarming.exam.leg_splinted" : "vet.reikosfarming.exam.leg_lame",
                    duration(Injuries.legMendsIn(animal))).withStyle(signs.splinted() ? ChatFormatting.WHITE : ChatFormatting.RED));
        }
        return found;
    }

    private static Component parasites(HealthSigns signs) {
        if (!signs.ticks() && !signs.worms()) {
            return Component.translatable("vet.reikosfarming.exam.no_parasites").withStyle(ChatFormatting.GREEN);
        }
        String key = signs.ticks() && signs.worms() ? "ticks_and_worms" : signs.ticks() ? "ticks" : "worms";
        return Component.translatable("vet.reikosfarming.exam." + key).withStyle(ChatFormatting.RED);
    }

    private static Component prevention(Animal animal) {
        long vaccine = Injuries.vaccinatedFor(animal);
        long dewormer = Injuries.dewormedFor(animal);
        Component vaccinated = vaccine > 0 ? Component.translatable("vet.reikosfarming.exam.vaccinated", duration(vaccine))
                : Component.translatable("vet.reikosfarming.exam.not_vaccinated");
        Component dewormed = dewormer > 0 ? Component.translatable("vet.reikosfarming.exam.dewormed", duration(dewormer))
                : Component.translatable("vet.reikosfarming.exam.not_dewormed");
        return Component.translatable("vet.reikosfarming.exam.prevention_value", vaccinated, dewormed);
    }

    private static Component breeding(Animal animal) {
        int age = animal.getAge();
        if (age < 0) {
            return Component.translatable("vet.reikosfarming.exam.grows_up_in", duration(-age));
        }
        if (age > 0) {
            return Component.translatable("vet.reikosfarming.exam.breeds_again_in", duration(age));
        }
        return Component.translatable(animal.isInLove() ? "vet.reikosfarming.exam.in_love" : "vet.reikosfarming.exam.ready_to_breed");
    }

    /** Half hearts as hearts: 7 as "3.5", 10 as "5". */
    public static String hearts(float health) {
        float hearts = Math.round(health) / 2.0F;
        return hearts == Math.floor(hearts) ? Integer.toString((int) hearts) : String.format(Locale.ROOT, "%.1f", hearts);
    }

    /** {@code ticks} as days, once it's a day or more, else as minutes (rounded up): "2 days", "1 day", "5 min". */
    public static Component duration(long ticks) {
        if (ticks >= DAY) {
            long days = (ticks + DAY / 2) / DAY;
            return days == 1 ? Component.translatable("vet.reikosfarming.time.day")
                    : Component.translatable("vet.reikosfarming.time.days", days);
        }
        return Component.translatable("vet.reikosfarming.time.minutes", Math.max(1L, (ticks + MINUTE - 1) / MINUTE));
    }
}
