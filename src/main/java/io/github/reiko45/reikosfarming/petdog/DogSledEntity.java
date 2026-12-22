package io.github.reiko45.reikosfarming.petdog;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.dog.FarmDogEntity;
import io.github.reiko45.reikosfarming.sled.TeamSledEntity;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A Dog Sled: long and light, its basket slung between two runners, with a bow at the front, and a handlebar behind it where the
 * musher stands. Up to six dogs pull it, two by two in a line.
 *
 * <ul>
 *   <li>Right-click it with your huskies following you, or with any dog that pulls ({@code reikosfarming:pulls_dog_sled}) on a lead, to
 *       hitch them; or a dog with a sled in hand. A lead takes one out again.</li>
 *   <li>Right-click to step on the runners and drive, steering like a boat. The more dogs, the faster it goes: six huskies run at
 *       {@code dogSledSpeed} over snow and ice. Bigger, heavier breeds pull, but not as fast as a husky.</li>
 *   <li>Sneak and right-click it to open its basket, {@value #ROWS} rows of nine.</li>
 *   <li>Hit it to pick it up, load and all.</li>
 * </ul>
 *
 * <p>The dogs all bark when they set off. How a sled goes is in {@link TeamSledEntity}.
 */
public class DogSledEntity extends TeamSledEntity<FarmDogEntity> {
    /** How many dogs pull it at most, and how many people ride. */
    public static final int TEAM = 6;
    public static final int SEATS = 1;
    /** Rows of nine in its basket. */
    public static final int ROWS = 3;
    /** How far ahead of its middle the last pair of its team runs, how far apart the pairs are, and how far to the side each dog. */
    public static final double TEAM_AHEAD = 2.1;
    public static final double PAIR_GAP = 1.3;
    public static final double TEAM_SPREAD = 0.42;
    /** Where its musher stands: how high the runners are, and how far behind the middle. */
    public static final double STAND_HEIGHT = 0.16;
    public static final double STAND_BACK = 1.05;
    /** How fast one husky pulls it, as a share of how fast six do; and how much a dog of another breed pulls next to a husky. */
    public static final double ONE_DOG = 0.4;
    public static final double OTHER_BREEDS = 0.6;
    /** How far off your huskies may be when you hitch them, in blocks. */
    public static final double FOLLOWING = 10.0;
    /** How long it must have stood still for the team to be raring to go, in ticks. */
    private static final int IMPATIENT_AFTER = 40;

    private int stood = IMPATIENT_AFTER;
    private double lastX;
    private double lastZ;

    public DogSledEntity(EntityType<? extends DogSledEntity> type, Level level) {
        super(type, level, FarmDogEntity.class);
    }

    @Override
    public int teamSize() {
        return TEAM;
    }

    @Override
    public int seats() {
        return SEATS;
    }

    @Override
    protected int rows() {
        return ROWS;
    }

    @Override
    protected MenuType<ChestMenu> menu() {
        return MenuType.GENERIC_9x3;
    }

    @Override
    protected Item item() {
        return PetDogs.DOG_SLED_ITEM.get();
    }

    @Override
    protected double reachAhead() {
        return TEAM_AHEAD + 2.0 * PAIR_GAP;
    }

    /** The musher stands on the runners behind. */
    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    protected Vec3 seat(int seat, int count) {
        return new Vec3(0.0, STAND_HEIGHT, -STAND_BACK);
    }

    /**
     * Where the dog in place {@code slot} of a team of {@code count} runs: the first ones hitched lead, two by two, and an odd dog out
     * leads alone in the middle.
     */
    public static Vec3 teamSpot(int slot, int count, Vec3 middle, float yaw) {
        int pairs = (count + 1) / 2;
        boolean odd = count % 2 == 1;
        int place = odd ? slot + 1 : slot; // an odd leader has the front row to itself
        int row = place / 2;
        double side = odd && slot == 0 ? 0.0 : place % 2 == 0 ? TEAM_SPREAD : -TEAM_SPREAD;
        double ahead = TEAM_AHEAD + (pairs - 1 - row) * PAIR_GAP;
        return middle.add(forward(yaw).scale(ahead)).add(left(yaw).scale(side));
    }

    @Override
    protected Vec3 spotFor(int slot, int count, Vec3 middle, float yaw) {
        return teamSpot(slot, count, middle, yaw);
    }

    // --- How fast

    /** How many huskies' worth of pulling its team has in it: any that are sick don't pull. */
    public double strength() {
        double strength = 0.0;
        for (FarmDogEntity dog : team()) {
            if (!AnimalCare.isSick(dog)) {
                strength += dog instanceof HuskyEntity ? 1.0 : OTHER_BREEDS;
            }
        }
        return strength;
    }

    /** The fastest a team as strong as {@code strength} huskies pulls it, in blocks a tick: over snow if {@code snow}, dragging if not. */
    public static double topSpeed(double strength, boolean snow) {
        if (strength <= 0.0) {
            return 0.0;
        }
        double share = strength <= 1.0 ? ONE_DOG * strength : Math.min(1.0, ONE_DOG + (1.0 - ONE_DOG) * (strength - 1.0) / (TEAM - 1));
        double top = PetDogs.dogSledSpeed() * share;
        return snow ? top : top * DRAG_SHARE;
    }

    @Override
    protected double teamSpeed(boolean snow) {
        return topSpeed(strength(), snow);
    }

    // --- Hitching

    @Nullable
    @Override
    protected Component whyNot(FarmDogEntity dog) {
        if (!dog.getType().is(PetDogs.PULLS_SLED)) {
            return Component.translatable("sled.reikosfarming.wrong_dog", dog.getName());
        }
        return super.whyNot(dog);
    }

    /** The dogs {@code player} has on leads, and the huskies of theirs that are following them. */
    @Override
    protected List<FarmDogEntity> broughtBy(Player player) {
        if (team().size() >= TEAM) {
            return List.of(); // a full team: time to get on
        }
        List<FarmDogEntity> dogs = new ArrayList<>(ledBy(player, FarmDogEntity.class, dog -> dog.getType().is(PetDogs.PULLS_SLED) && !dog.isBaby()));
        dogs.addAll(level().getEntitiesOfClass(HuskyEntity.class, getBoundingBox().inflate(FOLLOWING), husky -> husky.isKeepingCompany()
                && husky.isOwnedBy(player) && !AnimalCare.isSick(husky)));
        dogs.sort(Comparator.comparingDouble(dog -> dog.distanceToSqr(this)));
        return dogs;
    }

    /** A dog in the traces is up and ready, whatever it was told before. */
    @Override
    public boolean hitch(FarmDogEntity dog, @Nullable Player player) {
        boolean hitched = super.hitch(dog, player);
        if (hitched) {
            dog.setMode(FarmDogEntity.Mode.FOLLOW);
        }
        return hitched;
    }

    // --- Going

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            return;
        }
        double moved = Math.hypot(getX() - lastX, getZ() - lastZ);
        lastX = getX();
        lastZ = getZ();
        if (moved < 0.01) {
            stood++;
        } else if (moved < 2.0) {
            if (stood >= IMPATIENT_AFTER && getControllingPassenger() != null) {
                cheerOff();
            }
            stood = 0;
        }
    }

    /** They're off, every one of them barking. */
    private void cheerOff() {
        team().forEach(FarmDogEntity::bark);
    }

    /** Its musher looks where they like, standing up: only their feet face the way it goes. */
    @Override
    protected void clampRotation(Entity rider) {
        rider.setYBodyRot(getYRot());
    }
}
