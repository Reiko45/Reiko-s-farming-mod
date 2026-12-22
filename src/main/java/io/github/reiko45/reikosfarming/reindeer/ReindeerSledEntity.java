package io.github.reiko45.reikosfarming.reindeer;

import io.github.reiko45.reikosfarming.sled.TeamSledEntity;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A Reindeer Sled: a low wooden sled on two long runners that curl up at the front, with a bench for two, a curved dash, and a
 * box at the back that holds {@value #ROWS} rows of nine. One or two reindeer pull it from the traces in front.
 *
 * <ul>
 *   <li>Lead a grown reindeer (or two) up to it on a lead and right-click it to hitch them; right-click a reindeer with a sled
 *       in hand to put a new sled in its traces. A lead on the sled (or on a hitched reindeer) takes one out again.</li>
 *   <li>Right-click to sit in it: the first to sit drives, steering like a boat. With one reindeer it runs at
 *       {@code reindeerSledSpeed} over snow, powder snow and ice ({@code reikosfarming:sled_glides_on}); a pair pulls it a
 *       quarter faster. Over anything else the runners drag, and it goes at a third of the speed. A sick reindeer won't pull.
 *       The team climbs a block at a time, and stops short of a wall.</li>
 *   <li>Sneak and right-click it to open its box; hoppers and pipes fill and empty it too. Hang Sleigh Bells on it and it jingles
 *       as it goes.</li>
 *   <li>Hit it to pick it up: its reindeer step out of the traces, and it keeps its load in the item.</li>
 * </ul>
 *
 * <p>How a sled goes is in {@link TeamSledEntity}; the legs of the reindeer in its traces keep pace with it
 * ({@link ReindeerEntity#rideTick}).
 */
public class ReindeerSledEntity extends TeamSledEntity<ReindeerEntity> {
    /** How many reindeer pull it at most: a pair, side by side. */
    public static final int TEAM = 2;
    /** How many people it seats. */
    public static final int SEATS = 2;
    /** Rows of nine in its box. */
    public static final int ROWS = 2;
    /** How far ahead of its middle its team stands, in blocks. */
    public static final double TEAM_AHEAD = 2.5;
    /** How far to either side of the middle each of a pair stands. */
    public static final double TEAM_SPREAD = 0.55;
    /** How high its bench is, where a rider sits, and how far behind its middle. */
    public static final double SEAT_HEIGHT = 0.5;
    public static final double SEAT_BACK = 0.2;
    /** How far to either side of the middle each of two riders sits. */
    public static final double SEAT_SIDE = 0.28;
    /** How much faster a pair pulls it than one reindeer. */
    public static final double PAIR_BOOST = 0.25;
    /** How far it goes between each jingle of its bells, in blocks. */
    private static final double JINGLE_EVERY = 0.7;

    private static final EntityDataAccessor<Boolean> DATA_BELLS = SynchedEntityData.defineId(ReindeerSledEntity.class, EntityDataSerializers.BOOLEAN);

    /** On the client: how far it has gone since the bells last jingled. */
    private double jingle;

    public ReindeerSledEntity(EntityType<? extends ReindeerSledEntity> type, Level level) {
        super(type, level, ReindeerEntity.class);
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
        return MenuType.GENERIC_9x2;
    }

    @Override
    protected Item item() {
        return Reindeer.SLED_ITEM.get();
    }

    @Override
    protected double reachAhead() {
        return TEAM_AHEAD;
    }

    /**
     * Where the reindeer in place {@code slot} of a team of {@code count} stands, for a sled heading {@code yaw} with its middle
     * at {@code middle}: one alone straight ahead, a pair side by side (the first on the left).
     */
    public static Vec3 teamSpot(int slot, int count, Vec3 middle, float yaw) {
        double side = count < 2 ? 0.0 : slot == 0 ? TEAM_SPREAD : -TEAM_SPREAD;
        return middle.add(forward(yaw).scale(TEAM_AHEAD)).add(left(yaw).scale(side));
    }

    @Override
    protected Vec3 spotFor(int slot, int count, Vec3 middle, float yaw) {
        return teamSpot(slot, count, middle, yaw);
    }

    @Override
    protected Vec3 seat(int seat, int count) {
        double side = count < 2 ? 0.0 : seat == 0 ? SEAT_SIDE : -SEAT_SIDE;
        return new Vec3(side, SEAT_HEIGHT, -SEAT_BACK);
    }

    /** The fastest {@code pullers} reindeer pull a sled, in blocks a tick: over snow if {@code snow}, dragging if not. */
    public static double topSpeed(int pullers, boolean snow) {
        if (pullers <= 0) {
            return 0.0;
        }
        double top = Reindeer.sledSpeed() * (pullers >= 2 ? 1.0 + PAIR_BOOST : 1.0);
        return snow ? top : top * DRAG_SHARE;
    }

    @Override
    protected double teamSpeed(boolean snow) {
        return topSpeed(pullers(), snow);
    }

    /** The grown reindeer {@code player} is leading on leads, nearest first. */
    @Override
    protected List<ReindeerEntity> broughtBy(Player player) {
        return ledBy(player, ReindeerEntity.class, ReindeerEntity::canPull);
    }

    // ---- its bells

    public boolean hasBells() {
        return entityData.get(DATA_BELLS);
    }

    public void setBells(boolean bells) {
        entityData.set(DATA_BELLS, bells);
    }

    /** Its bells (if it has them) jingle, more often the faster it goes. */
    @Override
    protected void goingAlong(double moved) {
        if (hasBells()) {
            jingle += moved;
            if (jingle >= JINGLE_EVERY) {
                jingle = 0.0;
                Vec3 at = position().add(forward(getYRot()).scale(TEAM_AHEAD * 0.75));
                level().playLocalSound(at.x, at.y + 1.0, at.z, Reindeer.SLEIGH_BELLS_SOUND.get(), SoundSource.NEUTRAL,
                        0.45F, 0.9F + random.nextFloat() * 0.25F, false);
            }
        }
    }

    /** Sleigh Bells are hung on it. */
    @Override
    protected boolean clickedWith(Player player, ItemStack held) {
        if (!held.is(Reindeer.SLEIGH_BELLS.get()) || hasBells()) {
            return false;
        }
        setBells(true);
        held.consume(1, player);
        level().playSound(null, getX(), getY(), getZ(), Reindeer.SLEIGH_BELLS_SOUND.get(), SoundSource.NEUTRAL, 0.8F, 1.0F);
        return true;
    }

    @Override
    protected List<ItemStack> fittings() {
        return hasBells() ? List.of(new ItemStack(Reindeer.SLEIGH_BELLS.get())) : List.of();
    }

    // ---- saving

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BELLS, false);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setBells(tag.getBoolean("Bells"));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (hasBells()) {
            tag.putBoolean("Bells", true);
        }
    }
}
