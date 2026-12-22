package io.github.reiko45.reikosfarming.mill;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.cane.CanePressBlockEntity;
import io.github.reiko45.reikosfarming.chocolate.ChocolateGrinderBlockEntity;
import io.github.reiko45.reikosfarming.compost.TurningBinBlockEntity;
import io.github.reiko45.reikosfarming.denim.CottonGinBlockEntity;
import io.github.reiko45.reikosfarming.growlight.GrowLightBlockEntity;
import io.github.reiko45.reikosfarming.oil.OilPressBlockEntity;
import io.github.reiko45.reikosfarming.pack.MillSweepBlockEntity;
import io.github.reiko45.reikosfarming.paper.PaperPressBlockEntity;
import io.github.reiko45.reikosfarming.pasta.PastaMakerBlockEntity;
import io.github.reiko45.reikosfarming.seedgrade.SeedCleanerBlockEntity;
import io.github.reiko45.reikosfarming.soy.TofuPressBlockEntity;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * What turns the farm's mills and presses (the Grain Mill, the Oil Press, the Cane Press, the Pasta Maker, the Tofu Press, the Chocolate
 * Grinder, the Turning Bin, Grow Lights and Grain Augers): a Windmill
 * on top of them, up a column of Mill Shafts, or a Water Wheel beside them, along a line of Mill Shafts laid on their side
 * from its axle, or a Mill Sweep a donkey, mule or horse walks round, on top of them or under them, up or down a column of
 * Mill Shafts. When more than one turns one, the fastest does.
 */
public final class MillPower {
    /** What's turning a machine. */
    public enum Source {
        NONE,
        WINDMILL,
        WATER_WHEEL,
        /** A Mill Sweep, walked round by a donkey, mule or horse. */
        SWEEP,
        /** An electric eel in an Eel Tank. It turns nothing, but lights the Grow Lights beside it. */
        EEL,
        /** A hamster in its wheel in a Hamster Cage: half as good as an eel. */
        HAMSTER
    }

    /** What turns a machine, and how fast: 1 is full speed. */
    public record Power(Source source, float speed) {
        public static final Power NONE = new Power(Source.NONE, 0.0F);

        public boolean turning() {
            return source != Source.NONE && speed > 0.0F;
        }

        /**
         * The word for it in the machines' messages, as in {@code block.reikosfarming.grain_mill.wind},
         * {@code block.reikosfarming.grain_mill.water} and {@code block.reikosfarming.grain_mill.sweep} (Grow Lights have an
         * {@code eel} too).
         */
        public String messageKey() {
            return switch (source) {
                case WATER_WHEEL -> "water";
                case SWEEP -> "sweep";
                case EEL -> "eel";
                case HAMSTER -> "hamster";
                default -> "wind";
            };
        }
    }

    private MillPower() {
    }

    /**
     * What turns the machine at {@code pos}: the Windmill up the shafts on top of it, a Water Wheel whose axle reaches
     * it from one of its sides, or a Mill Sweep up or down the shafts from it, whichever turns fastest. {@link Power#NONE} if neither is turning.
     */
    public static Power at(Level level, BlockPos pos) {
        Power best = Power.NONE;
        WindmillBlockEntity windmill = GrainMillBlockEntity.windmillAbove(level, pos);
        if (windmill != null && windmill.getSpeed() > 0.0F) {
            best = new Power(Source.WINDMILL, windmill.getSpeed());
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            WaterWheelBlockEntity wheel = wheelAt(level, pos, side);
            if (wheel != null && wheel.getSpeed() > best.speed()) {
                best = new Power(Source.WATER_WHEEL, wheel.getSpeed());
            }
        }
        for (Direction upOrDown : new Direction[] {Direction.UP, Direction.DOWN}) {
            if (atEndOfShafts(level, pos, upOrDown) instanceof MillSweepBlockEntity sweep && sweep.getSpeed() > best.speed()) {
                best = new Power(Source.SWEEP, sweep.getSpeed());
            }
        }
        return best;
    }

    /**
     * Where a straight run of Mill Shafts from {@code pos} going {@code direction} ends: the first block past {@code pos}
     * that isn't a shaft lying that way, after at most {@code millShaftLength} of them. Null if it runs into a chunk that
     * isn't loaded.
     */
    @Nullable
    public static BlockPos endOfShafts(Level level, BlockPos pos, Direction direction) {
        BlockPos.MutableBlockPos cursor = pos.mutable();
        int shafts = 0;
        int most = Config.MILL_SHAFT_LENGTH.get();
        while (true) {
            cursor.move(direction);
            if (!level.isLoaded(cursor)) {
                return null;
            }
            if (shafts < most && MillShaftBlock.isShaft(level.getBlockState(cursor), direction.getAxis())) {
                shafts++;
                continue;
            }
            return cursor.immutable();
        }
    }

    /** The block entity at the end of the shafts from {@code pos} going {@code direction} (see {@link #endOfShafts}), or null. */
    @Nullable
    public static BlockEntity atEndOfShafts(Level level, BlockPos pos, Direction direction) {
        BlockPos end = endOfShafts(level, pos, direction);
        return end == null ? null : level.getBlockEntity(end);
    }

    /**
     * The Water Wheel whose axle reaches the machine at {@code pos} from the side {@code side}: right beside it, or at the
     * end of Mill Shafts laid out that way, its axle pointing back at the machine. Null if there's none.
     */
    @Nullable
    public static WaterWheelBlockEntity wheelAt(Level level, BlockPos pos, Direction side) {
        return atEndOfShafts(level, pos, side) instanceof WaterWheelBlockEntity wheel && wheel.getFacing() == side.getOpposite() ? wheel : null;
    }

    /** The machine a Water Wheel at {@code pos} with its axle pointing {@code facing} turns, along its shafts, or null. */
    @Nullable
    public static BlockEntity machineTurnedBy(Level level, BlockPos pos, Direction facing) {
        BlockEntity machine = atEndOfShafts(level, pos, facing);
        return isMachine(machine) ? machine : null;
    }

    /** Whether a windmill or water wheel turns {@code blockEntity}. */
    public static boolean isMachine(@Nullable BlockEntity blockEntity) {
        return blockEntity instanceof GrainMillBlockEntity || blockEntity instanceof OilPressBlockEntity
                || blockEntity instanceof CanePressBlockEntity || blockEntity instanceof TurningBinBlockEntity
                || blockEntity instanceof PastaMakerBlockEntity || blockEntity instanceof TofuPressBlockEntity
                || blockEntity instanceof ChocolateGrinderBlockEntity || blockEntity instanceof PaperPressBlockEntity
                || blockEntity instanceof GrowLightBlockEntity || blockEntity instanceof CottonGinBlockEntity
                || blockEntity instanceof SeedCleanerBlockEntity
                || blockEntity instanceof io.github.reiko45.reikosfarming.conveying.GrainAugerBlockEntity auger && auger.isIntake();
    }

    /**
     * The word for {@code machine} in the windmill's and water wheel's messages, as in
     * {@code block.reikosfarming.windmill.turning_mill}: mill, press, cane_press, bin, pasta_maker, tofu_press,
     * chocolate_grinder, paper_press, grow_light, cotton_gin, seed_cleaner or grain_auger. Empty
     * for none.
     */
    public static String machineKey(@Nullable BlockEntity machine) {
        if (machine instanceof GrainMillBlockEntity) {
            return "mill";
        } else if (machine instanceof OilPressBlockEntity) {
            return "press";
        } else if (machine instanceof CanePressBlockEntity) {
            return "cane_press";
        } else if (machine instanceof TurningBinBlockEntity) {
            return "bin";
        } else if (machine instanceof PastaMakerBlockEntity) {
            return "pasta_maker";
        } else if (machine instanceof TofuPressBlockEntity) {
            return "tofu_press";
        } else if (machine instanceof ChocolateGrinderBlockEntity) {
            return "chocolate_grinder";
        } else if (machine instanceof PaperPressBlockEntity) {
            return "paper_press";
        } else if (machine instanceof GrowLightBlockEntity) {
            return "grow_light";
        } else if (machine instanceof CottonGinBlockEntity) {
            return "cotton_gin";
        } else if (machine instanceof SeedCleanerBlockEntity) {
            return "seed_cleaner";
        } else if (machine instanceof io.github.reiko45.reikosfarming.conveying.GrainAugerBlockEntity) {
            return "grain_auger";
        }
        return "";
    }
}
