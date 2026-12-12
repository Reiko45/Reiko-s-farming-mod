package io.github.reiko45.reikosfarming.tractor;

import com.reiko.cars.car.CarEntity;
import com.reiko.cars.car.CarType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A Tractor Cab: glass all round the Farm Tractor's seat, under the sunshade roof it already has (a windscreen with a
 * wiper, a door each side and a back window), so whoever drives it stays dry. Rain and snow don't fall inside it, and
 * the driver doesn't count as out in the rain (so rain doesn't put them out if they're on fire, and other mods that
 * care whether a player is wet leave them be).
 *
 * <p>Its hitbox is a slab on the roof, over the seat, so the tractor itself can still be clicked to get in.
 */
public class CabEntity extends TractorPartEntity {
    /** The top of the tractor's roof, in blocks above its foot. */
    public static final double ROOF_TOP = 47.0 / 16.0;
    /** The cab's footprint, in blocks from the tractor's middle: how far out to each side, and its back and front. */
    public static final double HALF_WIDTH = 12.5 / 16.0;
    public static final double BACK = -20.5 / 16.0;
    public static final double FRONT = 4.0 / 16.0;
    /**
     * Where its hitbox sits: on the roof, over the steering wheel, far enough ahead of the Work Lights' (on the roof's
     * back edge) that the two never overlap, whichever way the tractor faces.
     */
    private static final Vec3 PLACE = new Vec3(0.0, ROOF_TOP, -3.0 / 16.0);

    public CabEntity(EntityType<? extends CabEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public Item item() {
        return TractorUpgrades.CAB.get();
    }

    @Override
    public Vec3 placeOn(Vec3 tractorPos, float yaw, CarType type) {
        return offsetFrom(tractorPos, yaw, PLACE);
    }

    /** The cab on the Farm Tractor {@code entity} rides, if it rides one that has a cab. */
    @Nullable
    public static CabEntity around(Entity entity) {
        Entity vehicle = entity.getVehicle();
        return vehicle instanceof CarEntity tractor && isTractor(tractor) ? find(tractor, CabEntity.class) : null;
    }

    /** Whether {@code entity} sits in a Farm Tractor with a cab, out of the rain. */
    public static boolean shelters(Entity entity) {
        return entity.getVehicle() != null && around(entity) != null;
    }

    /**
     * Whether the point {@code x}, {@code z} is under the roof of a cab on a tractor at {@code tractorPos} heading
     * {@code yaw}, give or take {@code margin} blocks all round.
     */
    public static boolean covers(Vec3 tractorPos, float yaw, double x, double z, double margin) {
        // Into the tractor's own frame: x to its left, z ahead (the inverse of TractorPartEntity.offsetFrom).
        Vec3 local = new Vec3(x - tractorPos.x, 0.0, z - tractorPos.z).yRot(yaw * Mth.DEG_TO_RAD);
        return Math.abs(local.x) <= HALF_WIDTH + margin && local.z >= BACK - margin && local.z <= FRONT + margin;
    }

    /** Anyone may knock on the glass; taking it off needs the tractor's key. */
    @Override
    protected boolean openToAll(Player player, InteractionHand hand) {
        return !player.isSecondaryUseActive();
    }

    /** It's drawn well beyond its hitbox: down the sides of the tractor to its fenders. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return new AABB(getX() - 1.5, getY() - 2.0, getZ() - 1.5, getX() + 1.5, getY() + 0.5, getZ() + 1.5);
    }

    @Override
    protected Component takenOffMessage(Component name) {
        return Component.translatable("upgrade.reikosfarming.removed", name);
    }

    @Override
    protected void use(Player player, InteractionHand hand) {
        player.displayClientMessage(Component.translatable("upgrade.reikosfarming.cab.dry"), true);
    }
}
