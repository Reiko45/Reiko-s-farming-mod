package io.github.reiko45.reikosfarming.pond;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.crayfish.CrayfishEntity;
import io.github.reiko45.reikosfarming.fishfarm.FarmFishEntity;
import io.github.reiko45.reikosfarming.gamefish.GameFishing;
import io.github.reiko45.reikosfarming.koi.KoiPonds;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.animal.TropicalFish;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;

/**
 * How fish breed in a pond with a Fish Feeder, and how fishing there catches them.
 *
 * <p>Fish only count while they swim in the feeder's reach. A pond always keeps
 * {@link #BREEDING_PAIR} grown fish of each kind: those can't be caught with a rod, so it can breed back.
 */
public final class PondFishing {
    /** Fish of a kind a pond keeps so it can go on breeding. */
    public static final int BREEDING_PAIR = 2;

    private PondFishing() {
    }

    /** Whether {@code entity} is a pond fish ({@link FishPonds#POND_FISH}) alive in water, not flopping on the bank. */
    public static boolean isPondFish(Entity entity) {
        return entity instanceof Mob && entity.isAlive() && entity.getType().is(FishPonds.POND_FISH)
                && entity.level().getFluidState(entity.blockPosition()).is(FluidTags.WATER);
    }

    /** The pond fish in {@code area}, fry included. */
    public static List<Mob> fishIn(ServerLevel level, AABB area) {
        return level.getEntitiesOfClass(Mob.class, area, PondFishing::isPondFish);
    }

    /** Whether {@code fish} is a carp or trout fry (or a young crayfish), too young to breed or to be caught. */
    public static boolean isFry(Mob fish) {
        return fish instanceof FarmFishEntity farmed ? farmed.isFry() : fish.isBaby();
    }

    /** The grown fish among {@code fish}: the ones that breed and can be caught. */
    static List<Mob> grown(List<Mob> fish) {
        return fish.stream().filter(mob -> !isFry(mob)).toList();
    }

    /** {@code fish} by kind, each kind nearest to {@code from} first, kinds in the order their nearest fish come. */
    static Map<EntityType<?>, List<Mob>> byKind(List<Mob> fish, Vec3 from) {
        List<Mob> nearestFirst = new ArrayList<>(fish);
        nearestFirst.sort(Comparator.comparingDouble(mob -> mob.distanceToSqr(from)));
        Map<EntityType<?>, List<Mob>> kinds = new LinkedHashMap<>();
        for (Mob mob : nearestFirst) {
            kinds.computeIfAbsent(mob.getType(), type -> new ArrayList<>()).add(mob);
        }
        return kinds;
    }

    /**
     * The two fish that breed next: the two nearest to {@code from} of the kind with the fewest grown fish
     * that still has two. Empty if no kind has two. Fry don't breed.
     */
    public static List<Mob> choosePair(List<Mob> fish, Vec3 from) {
        List<Mob> best = null;
        for (List<Mob> kind : byKind(grown(fish), from).values()) {
            if (kind.size() >= BREEDING_PAIR && (best == null || kind.size() < best.size())) {
                best = kind;
            }
        }
        return best == null ? List.of() : List.of(best.get(0), best.get(1));
    }

    /**
     * The fish a rod catches at {@code from}: the nearest grown fish of the kind the pond has most of,
     * as long as more than {@link #BREEDING_PAIR} grown fish of that kind would be left behind. Null if every
     * kind is down to its breeding pair. Fry are too small to catch, and koi ({@link KoiPonds#ORNAMENTAL_FISH}) are
     * kept for their looks, never caught.
     */
    @Nullable
    public static Mob catchable(List<Mob> fish, Vec3 from) {
        List<Mob> best = null;
        List<Mob> food = grown(fish).stream().filter(mob -> !mob.getType().is(KoiPonds.ORNAMENTAL_FISH)).toList();
        for (List<Mob> kind : byKind(food, from).values()) {
            if (kind.size() > BREEDING_PAIR && (best == null || kind.size() > best.size())) {
                best = kind;
            }
        }
        return best == null ? null : best.getFirst();
    }

    /**
     * Hatches a new fish of {@code first}'s kind next to it, kept from despawning. A tropical fish
     * takes its pattern and each of its two colours from one parent or the other, farmed fish (carp,
     * trout, catfish, tilapia, koi) hatch as fry, taking what their parents pass on (a koi's variety;
     * now and then a carp pair hatches a koi), and a crayfish hatches young, in one parent's colour or
     * the other's. Returns it, or null if it couldn't be made.
     */
    @Nullable
    public static Mob breed(ServerLevel level, Mob first, Mob second) {
        EntityType<?> type = first instanceof FarmFishEntity farmed && second instanceof FarmFishEntity mate
                ? farmed.fryType(mate, level.random) : first.getType();
        Entity entity = type.create(level);
        if (!(entity instanceof Mob child)) {
            if (entity != null) {
                entity.discard();
            }
            return null;
        }
        child.moveTo(first.getX(), first.getY(), first.getZ(), level.random.nextFloat() * 360.0F, 0.0F);
        EventHooks.finalizeMobSpawn(child, level, level.getCurrentDifficultyAt(child.blockPosition()), MobSpawnType.BREEDING, null);
        if (child instanceof TropicalFish baby && first instanceof TropicalFish mother && second instanceof TropicalFish father) {
            mixPattern(baby, mother, father, level.random);
        }
        if (child instanceof FarmFishEntity fry) {
            fry.setFry(true);
            if (first instanceof FarmFishEntity farmed && second instanceof FarmFishEntity mate) {
                farmed.passOn(fry, mate, level.random);
            }
        }
        if (child instanceof CrayfishEntity young && first instanceof CrayfishEntity mother && second instanceof CrayfishEntity father) {
            young.setAge(AgeableMob.BABY_START_AGE);
            young.inheritVariant(mother, father, level.random);
        }
        child.setPersistenceRequired();
        level.addFreshEntityWithPassengers(child);
        return child;
    }

    /** Gives {@code baby} a pattern, base colour and pattern colour, each from one of the parents. */
    private static void mixPattern(TropicalFish baby, TropicalFish mother, TropicalFish father, RandomSource random) {
        TropicalFish.Pattern pattern = (random.nextBoolean() ? mother : father).getVariant();
        DyeColor base = (random.nextBoolean() ? mother : father).getBaseColor();
        DyeColor stripes = (random.nextBoolean() ? mother : father).getPatternColor();
        int packed = pattern.getPackedId() & 0xFFFF | (base.getId() & 0xFF) << 16 | (stripes.getId() & 0xFF) << 24;
        // The same data a bucket of tropical fish keeps, which is the one way to set all three at once.
        CompoundTag tag = new CompoundTag();
        tag.putInt(TropicalFish.BUCKET_VARIANT_TAG, packed);
        baby.loadFromBucketTag(tag);
    }

    // --- Fishing in a stocked pond

    /**
     * When a rod reels in a catch in a pond with a Fish Feeder, the catch is one of the pond's own
     * fish instead (if one can be spared), which leaves the pond.
     */
    public static void onItemFished(ItemFishedEvent event) {
        FishingHook hook = event.getHookEntity();
        Player player = event.getEntity();
        if (!Config.POND_FISHING.get() || player == null || !(hook.level() instanceof ServerLevel level)) {
            return;
        }
        List<ItemStack> caught = catchFromPond(level, hook.position(), player);
        if (caught.isEmpty()) {
            return;
        }
        event.setCanceled(true);
        reelIn(level, hook, player, caught);
    }

    /** Reels {@code caught} in the way vanilla does: it flies to the player, with a little experience. */
    public static void reelIn(ServerLevel level, FishingHook hook, Player player, List<ItemStack> caught) {
        for (ItemStack stack : caught) {
            ItemEntity item = new ItemEntity(level, hook.getX(), hook.getY(), hook.getZ(), stack);
            double dx = player.getX() - hook.getX();
            double dy = player.getY() - hook.getY();
            double dz = player.getZ() - hook.getZ();
            item.setDeltaMovement(dx * 0.1, dy * 0.1 + Math.sqrt(Math.sqrt(dx * dx + dy * dy + dz * dz)) * 0.08, dz * 0.1);
            level.addFreshEntity(item);
            if (stack.is(ItemTags.FISHES)) {
                player.awardStat(Stats.FISH_CAUGHT, 1);
            }
        }
        level.addFreshEntity(new ExperienceOrb(level, player.getX(), player.getY() + 0.5, player.getZ() + 0.5, level.random.nextInt(6) + 1));
        if (player instanceof ServerPlayer serverPlayer) {
            ItemStack rod = player.getMainHandItem().getItem() instanceof FishingRodItem ? player.getMainHandItem() : player.getOffhandItem();
            CriteriaTriggers.FISHING_ROD_HOOKED.trigger(serverPlayer, rod, hook, caught);
        }
    }

    /**
     * Takes a fish out of the pond a hook at {@code at} lies in, and returns what it gives (the same
     * as killing it: raw cod and so on). Empty, and nothing is taken, when no Fish Feeder's pond
     * covers that spot or the pond has no fish to spare.
     */
    public static List<ItemStack> catchFromPond(ServerLevel level, Vec3 at, Player player) {
        return feederCovering(level, at).map(feeder -> catchFrom(level, feeder.reach(), at, player)).orElse(List.of());
    }

    /** Takes the fish a rod at {@code at} catches out of the pond in {@code pond}, and returns what it gives (see above). */
    public static List<ItemStack> catchFrom(ServerLevel level, AABB pond, Vec3 at, Player player) {
        Mob fish = catchable(fishIn(level, pond), at);
        if (fish == null) {
            return List.of();
        }
        LootTable table = level.getServer().reloadableRegistries().getLootTable(fish.getLootTable());
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.THIS_ENTITY, fish)
                .withParameter(LootContextParams.ORIGIN, fish.position())
                .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().playerAttack(player))
                .withOptionalParameter(LootContextParams.ATTACKING_ENTITY, player)
                .withOptionalParameter(LootContextParams.DIRECT_ATTACKING_ENTITY, player)
                .withOptionalParameter(LootContextParams.LAST_DAMAGE_PLAYER, player)
                .withLuck(player.getLuck())
                .create(LootContextParamSets.ENTITY);
        List<ItemStack> drops = new ArrayList<>(table.getRandomItems(params));
        drops.removeIf(ItemStack::isEmpty);
        if (drops.isEmpty()) {
            return List.of();
        }
        level.sendParticles(ParticleTypes.BUBBLE, fish.getX(), fish.getY() + 0.2, fish.getZ(), 6, 0.2, 0.1, 0.2, 0.05);
        GameFishing.weigh(level, player, drops, fish);
        fish.discard();
        return drops;
    }

    /** The Fish Feeder whose pond {@code at} lies in, if any. */
    public static Optional<FishFeederBlockEntity> feederCovering(ServerLevel level, Vec3 at) {
        // Far enough to find a feeder at its reach's far corner (and a little below).
        int search = Config.FISH_FEEDER_RADIUS.get() * 2 + FishFeederBlockEntity.DEPTH;
        BlockPos pos = BlockPos.containing(at);
        return level.getPoiManager()
                .findAll(type -> type.is(FishPonds.FISH_FEEDER_POI.getKey()), feederPos -> true, pos, search, PoiManager.Occupancy.ANY)
                .sorted(Comparator.comparingDouble(feederPos -> feederPos.distSqr(pos)))
                .map(feederPos -> level.getBlockEntity(feederPos) instanceof FishFeederBlockEntity feeder ? feeder : null)
                .filter(feeder -> feeder != null && feeder.reach().contains(at))
                .findFirst();
    }
}
