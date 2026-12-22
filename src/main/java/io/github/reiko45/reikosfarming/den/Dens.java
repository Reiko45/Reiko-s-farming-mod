package io.github.reiko45.reikosfarming.den;

import java.util.List;
import java.util.Objects;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** What the animals that live in dens ({@link DenBlockEntity}) have in common. */
public final class Dens {
    /** How far round a den its animals listen before they come out, in blocks. */
    public static final double WATCH_RANGE = 7.0;

    private Dens() {
    }

    /** The dens of the kind {@code poi} within {@code radius} blocks of {@code pos}, nearest first. */
    public static List<DenBlockEntity> near(ServerLevel level, ResourceKey<PoiType> poi, BlockPos pos, int radius) {
        return level.getPoiManager()
                .findAll(type -> type.is(poi), at -> true, pos, radius, PoiManager.Occupancy.ANY)
                .sorted((a, b) -> Double.compare(a.distSqr(pos), b.distSqr(pos)))
                .map(at -> level.getBlockEntity(at) instanceof DenBlockEntity den ? den : null)
                .filter(Objects::nonNull)
                .toList();
    }

    /**
     * Whether {@code player} frightens a small animal like {@code animal}: running, or walking within {@code range} blocks of it,
     * unless they tread softly (crouching) or hold out something it eats.
     */
    public static boolean isFrightening(Player player, Animal animal, TagKey<Item> food, double range) {
        if (player.isSpectator() || player.isCrouching()) {
            return false;
        }
        if (player.isSprinting()) {
            return true;
        }
        return !player.getMainHandItem().is(food) && !player.getOffhandItem().is(food) && player.distanceToSqr(animal) < range * range;
    }

    /** Whether there's anything about {@code pos} an animal wouldn't come out of its den to: one of {@code threats}, or a player running. */
    public static boolean isScaryNear(ServerLevel level, Vec3 pos, TagKey<EntityType<?>> threats) {
        return !level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(pos, 2 * WATCH_RANGE, WATCH_RANGE, 2 * WATCH_RANGE),
                entity -> entity.isAlive() && !entity.isSpectator()
                        && (entity.getType().is(threats) || entity instanceof Player player && player.isSprinting())).isEmpty();
    }

    /**
     * Whether a den can be dug at {@code pos}: in soft ground ({@code diggable}) with nothing but grass on it and room over it, and no
     * tilled field within two blocks.
     */
    public static boolean canDigAt(Level level, BlockPos pos, TagKey<Block> diggable) {
        if (!level.getBlockState(pos.below()).is(diggable) || !level.getBlockState(pos).canBeReplaced() || !level.getFluidState(pos).isEmpty()
                || level.getBlockState(pos).hasBlockEntity() || !level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
                || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
            return false;
        }
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-2, -2, -2), pos.offset(2, 1, 2))) {
            if (level.getBlockState(near).getBlock() instanceof FarmBlock) {
                return false;
            }
        }
        return true;
    }

    /** Which way a burrow dug at {@code pos} could open: onto level ground with room to walk out, on {@code first} if it can; or null. */
    @Nullable
    public static Direction mouthSide(Level level, BlockPos pos, Direction first) {
        for (Direction side : new Direction[] {first, first.getClockWise(), first.getCounterClockWise(), first.getOpposite()}) {
            BlockPos front = pos.relative(side);
            if (level.getBlockState(front).getCollisionShape(level, front).isEmpty() && level.getFluidState(front).isEmpty()
                    && level.getBlockState(front.below()).isFaceSturdy(level, front.below(), Direction.UP)) {
                return side;
            }
        }
        return null;
    }

    /** One that dies no longer lives in its den. */
    private static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof DenDweller dweller && event.getEntity().level() instanceof ServerLevel) {
            DenBlockEntity den = dweller.den();
            if (den != null) {
                den.leave(event.getEntity().getUUID());
            }
        }
    }

    /** Called from {@link io.github.reiko45.reikosfarming.registry.ModRegistries#register}. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener(Dens::onLivingDeath);
    }
}
