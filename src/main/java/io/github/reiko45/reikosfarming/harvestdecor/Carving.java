package io.github.reiko45.reikosfarming.harvestdecor;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * A face carved in a pumpkin: a grid of {@link #SIZE} by {@link #SIZE} cuts across the pumpkin's front, inside its one-pixel rim.
 * Each row is a bit mask, bit {@code x} set where the flesh at column {@code x} (0 on the left as you look at it) is cut away;
 * row 0 is the top. It's the {@code reikosfarming:carving} data component of a Carved Pumpkin item, and what its block entity
 * keeps.
 */
public record Carving(List<Integer> rows) {
    /** Cuts across and down: the pumpkin's 16 pixels less a pixel of rim each side. */
    public static final int SIZE = 14;
    private static final int ROW_MASK = (1 << SIZE) - 1;
    public static final Carving EMPTY = new Carving(List.of());

    public static final Codec<Carving> CODEC = Codec.INT.listOf(0, SIZE).xmap(Carving::new, Carving::rows);
    public static final StreamCodec<ByteBuf, Carving> STREAM_CODEC = ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list(SIZE))
            .map(Carving::new, Carving::rows);

    public Carving {
        // Always SIZE rows, masked to SIZE columns, so equal faces are equal records.
        List<Integer> fixed = new ArrayList<>(SIZE);
        for (int y = 0; y < SIZE; y++) {
            fixed.add(y < rows.size() && rows.get(y) != null ? rows.get(y) & ROW_MASK : 0);
        }
        rows = List.copyOf(fixed);
    }

    /** A carving drawn as {@link #SIZE} strings, one a row, {@code #} where it's cut. Short rows and missing rows are uncut. */
    public static Carving of(String... lines) {
        List<Integer> rows = new ArrayList<>(SIZE);
        for (int y = 0; y < SIZE; y++) {
            int row = 0;
            if (y < lines.length) {
                for (int x = 0; x < Math.min(SIZE, lines[y].length()); x++) {
                    if (lines[y].charAt(x) == '#') {
                        row |= 1 << x;
                    }
                }
            }
            rows.add(row);
        }
        return new Carving(rows);
    }

    public static boolean inside(int x, int y) {
        return x >= 0 && x < SIZE && y >= 0 && y < SIZE;
    }

    /** Whether the flesh at column {@code x}, row {@code y} is cut away. Outside the grid, it isn't. */
    public boolean isCut(int x, int y) {
        return inside(x, y) && (rows.get(y) & (1 << x)) != 0;
    }

    /** This carving with the flesh at {@code x}, {@code y} cut ({@code cut}) or not. */
    public Carving with(int x, int y, boolean cut) {
        if (!inside(x, y)) {
            return this;
        }
        List<Integer> changed = new ArrayList<>(rows);
        changed.set(y, cut ? changed.get(y) | 1 << x : changed.get(y) & ~(1 << x));
        return new Carving(changed);
    }

    /** Every cut in this carving or in {@code other}. */
    public Carving plus(Carving other) {
        List<Integer> both = new ArrayList<>(SIZE);
        for (int y = 0; y < SIZE; y++) {
            both.add(rows.get(y) | other.rows.get(y));
        }
        return new Carving(both);
    }

    /** Whether every cut in {@code other} is cut in this one too. */
    public boolean covers(Carving other) {
        for (int y = 0; y < SIZE; y++) {
            if ((other.rows.get(y) & ~rows.get(y)) != 0) {
                return false;
            }
        }
        return true;
    }

    /** This carving flipped left to right. */
    public Carving mirrored() {
        List<Integer> flipped = new ArrayList<>(SIZE);
        for (int y = 0; y < SIZE; y++) {
            int row = 0;
            for (int x = 0; x < SIZE; x++) {
                if ((rows.get(y) & (1 << x)) != 0) {
                    row |= 1 << (SIZE - 1 - x);
                }
            }
            flipped.add(row);
        }
        return new Carving(flipped);
    }

    /** How many cuts there are. */
    public int cuts() {
        return rows.stream().mapToInt(Integer::bitCount).sum();
    }

    public boolean isEmpty() {
        return cuts() == 0;
    }
}
