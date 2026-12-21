package io.github.reiko45.reikosfarming.bat;

import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A little brown bat: warm brown fur, a paler belly, and dark ears, face and wings. It's a vanilla bat at heart (it flits about
 * the same way, squeaks the same, and hangs upside down under a block to sleep when it has nowhere better), but it lives in a
 * {@link BatHouseBlock Bat House} (see {@link BatHouses}).
 *
 * <ul>
 *   <li>By day it roosts in its house, out of the world. With no house, it hangs up under a block like any bat.</li>
 *   <li>At night it hunts within {@code batHouseRadius} blocks of its house: it finds the crops with pests on them, flies to
 *       each in turn and eats the bugs off it. With none to find it flits about over the fields catching moths.</li>
 *   <li>At dawn it flies back and goes in under the house, leaving its guano.</li>
 *   <li>One with no house (from a spawn egg, or whose house was broken) moves into the nearest Bat House with room within
 *       {@value BatHouses#HOUSE_SEARCH} blocks.</li>
 * </ul>
 */
public class BrownBatEntity extends Bat {
    /** How long a bat tries to get home before it finds its way in all the same, in ticks. */
    private static final int HOMING_TIME = 600;
    /** How close to its house a bat must be to find its way in all the same, in blocks. */
    private static final int HOMING_REACH = 24;
    /** How near a crop's bugs it must fly to snap them up, in blocks. */
    public static final double BITE_REACH = 1.0;
    /** How long it chases one crop's bugs before giving up on them, in ticks. */
    private static final int CHASE_TIME = 300;

    /** The Bat House it lives in, or null. */
    @Nullable
    private BlockPos home;
    /** How many crops' bugs it has eaten since it went out. */
    private int pestsEatenTonight;
    /** The crop whose bugs it's going for, or null. */
    @Nullable
    private BlockPos prey;
    private int chased;
    /** Where it's flitting to, hunting moths, or null. */
    @Nullable
    private Vec3 flitTo;
    private int homing;

    public BrownBatEntity(EntityType<? extends BrownBatEntity> type, Level level) {
        super(type, level);
    }

    // --- Where it lives

    @Nullable
    public BlockPos getHome() {
        return home;
    }

    /** Makes it live in the Bat House at {@code house} (or nowhere). */
    public void setHome(@Nullable BlockPos house) {
        home = house == null ? null : house.immutable();
        if (home != null) {
            setPersistenceRequired();
        }
        prey = null;
        flitTo = null;
        homing = 0;
    }

    /** Its Bat House, if it's loaded and it still lives there. */
    @Nullable
    public BatHouseBlockEntity homeHouse() {
        if (home == null || !level().isLoaded(home) || !(level().getBlockEntity(home) instanceof BatHouseBlockEntity house)) {
            return null;
        }
        return house.isHomeOf(this) ? house : null;
    }

    /** Whether it's out hunting now: at night. */
    public boolean isOut() {
        return BatHouses.isNight(level());
    }

    public int pestsEatenTonight() {
        return pestsEatenTonight;
    }

    /** Forgets the night's hunting, as it goes in to roost. */
    void clearNight() {
        pestsEatenTonight = 0;
        prey = null;
        flitTo = null;
        homing = 0;
    }

    @Nullable
    public BlockPos getPrey() {
        return prey;
    }

    // --- Hunting

    /**
     * The crop with pests on it that it goes for next: the nearest one within {@code batHouseRadius} blocks of its house (or of
     * itself, with no house), or null.
     */
    @Nullable
    public BlockPos findPrey(ServerLevel level) {
        int radius = BatHouses.houseRadius();
        Vec3 centre = home != null ? Vec3.atCenterOf(home) : position();
        List<BlockPos> crops = CropDiseases.afflictedIn(level, new AABB(centre, centre).inflate(radius, 12.0, radius), Affliction.PESTS);
        BlockPos nearest = null;
        double best = Double.MAX_VALUE;
        for (BlockPos crop : crops) {
            double fromHome = Vec3.atCenterOf(crop).distanceToSqr(centre.x, crop.getY() + 0.5, centre.z);
            double distance = distanceToSqr(Vec3.atCenterOf(crop));
            if (fromHome <= (double) radius * radius && distance < best) {
                best = distance;
                nearest = crop;
            }
        }
        return nearest;
    }

    /**
     * Snaps up the bugs on the crop at {@code crop}: they're gone, and its house counts the meal. Returns whether there were
     * any to eat.
     */
    public boolean eatBugs(ServerLevel level, BlockPos crop) {
        if (CropDiseases.getAffliction(level, crop) != Affliction.PESTS) {
            return false;
        }
        CropDiseases.forget(level, crop);
        level.sendParticles(ParticleTypes.POOF, crop.getX() + 0.5, crop.getY() + 0.6, crop.getZ() + 0.5, 3, 0.2, 0.15, 0.2, 0.0);
        playSound(SoundEvents.BAT_AMBIENT, 0.25F, 1.6F);
        pestsEatenTonight++;
        BatHouseBlockEntity house = homeHouse();
        if (house != null) {
            house.recordMeal();
        }
        return true;
    }

    // --- Each tick

    /**
     * With no house, it's any bat: it flits about and hangs up to sleep. With one, it hunts round it at night and flies home
     * at dawn.
     */
    @Override
    protected void customServerAiStep() {
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (tickCount % 20 == 0) {
            checkHome(level);
        }
        BatHouseBlockEntity house = homeHouse();
        if (house == null) {
            super.customServerAiStep();
            return;
        }
        if (isResting()) {
            setResting(false);
        }
        if (!isOut()) {
            flyHome(house);
        } else {
            hunt(level);
        }
    }

    /** Forgets a house that's gone (or someone else's now); a bat with none looks for one with room nearby. */
    private void checkHome(ServerLevel level) {
        if (home != null && level.isLoaded(home) && homeHouse() == null) {
            setHome(null);
        }
        if (home == null && tickCount % 100 == 0) {
            BatHouses.houseWithRoomNear(level, blockPosition(), BatHouses.HOUSE_SEARCH).ifPresent(found -> found.takeIn(this));
        }
    }

    /** Back to the house at dawn, in under its open bottom. */
    private void flyHome(BatHouseBlockEntity house) {
        Vec3 door = BatHouses.doorOf(house.getBlockPos());
        Vec3 middle = position().add(0.0, getBbHeight() * 0.5, 0.0);
        homing++;
        // Under the house, it goes in; if it can't find its way there for a while, it gets home all the same.
        if (middle.distanceToSqr(door) < 1.0 || homing > HOMING_TIME && middle.distanceToSqr(door) < HOMING_REACH * HOMING_REACH) {
            house.admit(this);
            return;
        }
        // Come at the door from below, so as not to bump the house.
        Vec3 target = middle.distanceToSqr(door.x, middle.y, door.z) > 4.0 ? door.add(0.0, -1.0, 0.0) : door;
        steerTo(target, 0.6);
    }

    /** At night: after the nearest crop pests, or flitting about over the fields after moths. */
    private void hunt(ServerLevel level) {
        homing = 0;
        if (prey != null && (CropDiseases.getAffliction(level, prey) != Affliction.PESTS || ++chased > CHASE_TIME)) {
            prey = null;
        }
        if (prey == null && tickCount % 20 == 0) {
            prey = findPrey(level);
            chased = 0;
        }
        if (prey != null) {
            Vec3 bugs = Vec3.atBottomCenterOf(prey).add(0.0, 0.7, 0.0);
            if (position().add(0.0, getBbHeight() * 0.5, 0.0).distanceToSqr(bugs) < BITE_REACH * BITE_REACH) {
                eatBugs(level, prey);
                prey = null;
                flitTo = null;
                return;
            }
            steerTo(bugs, 0.5);
            return;
        }
        if (flitTo == null || random.nextInt(30) == 0 || flitTo.distanceToSqr(position()) < 4.0) {
            flitTo = flitSpot(level);
        }
        steerTo(flitTo, 0.45);
    }

    /** Somewhere nearby to flit to after moths: low over the ground, within reach of its house. */
    private Vec3 flitSpot(ServerLevel level) {
        int radius = BatHouses.houseRadius();
        double x = getX() + random.nextInt(9) - random.nextInt(9);
        double z = getZ() + random.nextInt(9) - random.nextInt(9);
        if (home != null) {
            double dx = x - (home.getX() + 0.5);
            double dz = z - (home.getZ() + 0.5);
            double reach = Math.sqrt(dx * dx + dz * dz);
            if (reach > radius) {
                // Turned back towards home at the edge of its patch.
                x = home.getX() + 0.5 + dx / reach * (radius - 2);
                z = home.getZ() + 0.5 + dz / reach * (radius - 2);
            }
        }
        int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(x), Mth.floor(z));
        double y = Math.max(ground + 1.5 + random.nextDouble() * 4.0, Math.min(getY(), ground + 8.0) - 2.0);
        return new Vec3(x, y, z);
    }

    /** Flutters towards {@code target}, the way a bat does: jinking, and slowing as it gets there. */
    private void steerTo(Vec3 target, double speed) {
        Vec3 middle = position().add(0.0, getBbHeight() * 0.5, 0.0);
        double dx = target.x - middle.x;
        double dy = target.y - middle.y;
        double dz = target.z - middle.z;
        Vec3 motion = getDeltaMovement();
        Vec3 next = motion.add(
                (Math.signum(dx) * Math.min(1.0, Math.abs(dx)) * speed - motion.x) * 0.1,
                (Math.signum(dy) * Math.min(1.0, Math.abs(dy)) * 0.7 - motion.y) * 0.1,
                (Math.signum(dz) * Math.min(1.0, Math.abs(dz)) * speed - motion.z) * 0.1);
        setDeltaMovement(next);
        float yaw = (float) (Mth.atan2(next.z, next.x) * Mth.RAD_TO_DEG) - 90.0F;
        setYRot(getYRot() + Mth.wrapDegrees(yaw - getYRot()));
        zza = 0.5F;
    }

    /** Bats don't wander off and vanish: they're a colony's. */
    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) {
            tag.put("House", NbtUtils.writeBlockPos(home));
        }
        tag.putInt("PestsEaten", pestsEatenTonight);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setHome(NbtUtils.readBlockPos(tag, "House").orElse(null));
        pestsEatenTonight = tag.getInt("PestsEaten");
    }
}
