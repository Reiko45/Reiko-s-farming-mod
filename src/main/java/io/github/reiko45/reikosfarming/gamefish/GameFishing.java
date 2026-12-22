package io.github.reiko45.reikosfarming.gamefish;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.pond.FishFeederBlockEntity;
import io.github.reiko45.reikosfarming.pond.PondFishing;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;

/** What's on the hook: a game fish that was seen to bite is the one that's reeled in, and whatever is caught is weighed. */
public final class GameFishing {
    /** What a trophy fish does to a rod, on top of the usual. */
    private static final int HARD_ON_THE_ROD = 2;

    private GameFishing() {
    }

    /** The game fish with {@code hook} in its mouth, if there is one. */
    @Nullable
    public static GameFishEntity on(FishingHook hook) {
        return hook.level().getEntitiesOfClass(GameFishEntity.class, hook.getBoundingBox().inflate(5.0), fish -> fish.isOn(hook)).stream()
                .min(Comparator.comparingDouble(hook::distanceToSqr)).orElse(null);
    }

    /** A game fish that went for the bobber is what comes in on it, unless it's one of the last pair in a Fish Feeder's pond. */
    public static void onItemFished(ItemFishedEvent event) {
        FishingHook hook = event.getHookEntity();
        Player player = event.getEntity();
        if (player == null || !(hook.level() instanceof ServerLevel level)) {
            return;
        }
        GameFishEntity fish = on(hook);
        if (fish == null || !canBeSpared(level, fish, hook)) {
            return;
        }
        ItemStack caught = new ItemStack(fish.asFish());
        level.sendParticles(ParticleTypes.SPLASH, hook.getX(), hook.getY() + 0.2, hook.getZ(), 12, 0.25, 0.05, 0.25, 0.1);
        if (fish.isTrophy()) {
            event.damageRodBy(event.getRodDamage() + HARD_ON_THE_ROD);
        }
        weigh(level, player, List.of(caught), fish);
        fish.discard();
        event.setCanceled(true);
        PondFishing.reelIn(level, hook, player, List.of(caught));
    }

    /** A pond with a Fish Feeder keeps two grown fish of each kind to breed from. */
    private static boolean canBeSpared(ServerLevel level, GameFishEntity fish, FishingHook hook) {
        FishFeederBlockEntity feeder = Config.POND_FISHING.get() ? PondFishing.feederCovering(level, hook.position()).orElse(null) : null;
        return feeder == null || !feeder.reach().contains(fish.position()) || PondFishing.fishIn(level, feeder.reach()).stream()
                .filter(other -> other.getType() == fish.getType() && !PondFishing.isFry(other)).count() > PondFishing.BREEDING_PAIR;
    }

    /** Anything else that's caught is weighed as it comes in. */
    public static void onCatchLanded(ItemFishedEvent event) {
        Player player = event.getEntity();
        if (player != null && event.getHookEntity().level() instanceof ServerLevel level) {
            weigh(level, player, event.getDrops(), null);
        }
    }

    /**
     * Weighs what {@code player} has {@code caught}: tells them, makes a trophy of one that's big enough, and enters it in the {@link FishRecords
     * records}.
     *
     * @param fish the fish it was, if it was one that could be seen: a game fish weighs what it weighed in the water
     */
    public static void weigh(ServerLevel level, Player player, List<ItemStack> caught, @Nullable Entity fish) {
        if (!GameFish.weighs()) {
            return;
        }
        for (ItemStack stack : caught) {
            FishSize size = FishSize.of(stack);
            if (size == null || FishCatch.of(stack) != null) {
                continue;
            }
            float weight = fish instanceof GameFishEntity game && game.asFish() == stack.getItem() && game.getWeight() > 0.0F ? game.getWeight()
                    : size.roll(level.getRandom(), luck(level, player));
            FishCatch landed = new FishCatch(weight, player.getScoreboardName(), level.getDayTime() / 24000L + 1L);
            if (size.isTrophy(weight) && stack.getCount() == 1) {
                landed.onto(stack);
            }
            FishRecords.enter(level, player, stack.getItem(), landed);
            // One line's enough for one cast.
            fish = null;
        }
    }

    private static float luck(ServerLevel level, Player player) {
        ItemStack rod = player.getMainHandItem().getItem() instanceof FishingRodItem ? player.getMainHandItem() : player.getOffhandItem();
        return player.getLuck() + (rod.isEmpty() ? 0 : EnchantmentHelper.getFishingLuckBonus(level, rod, player));
    }
}
