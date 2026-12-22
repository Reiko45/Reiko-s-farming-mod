package io.github.reiko45.reikosfarming.smallpet;

import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A budgie: grass green with a yellow face, black bars down its back, and never quiet.
 *
 * <ul>
 *   <li>Wild ones are green, every one, but some carry other colours without showing it. Breed them, and yellow, blue, white and violet ones
 *       turn up ({@link Genes}).</li>
 *   <li>One that has been fed by hand learns tunes: play it up to {@value Tune#LONGEST} notes on a note block within {@value #EARSHOT} blocks,
 *       leave a pause, and it whistles them back, then and whenever the mood takes it.</li>
 * </ul>
 */
public class BudgieEntity extends CageBird {
    public static final String GREEN = "green";
    public static final String YELLOW = "yellow";
    public static final String BLUE = "blue";
    public static final String WHITE = "white";
    public static final String VIOLET = "violet";
    public static final List<String> KINDS = List.of(GREEN, YELLOW, BLUE, WHITE, VIOLET);
    /** How far off it hears a note block, in blocks. */
    public static final int EARSHOT = 12;

    /**
     * What it has from its parents, one of each from either. Yellow ground is dominant, and without it the bird's blue; so is having any
     * black in its feathers, without which it's plain yellow or white. Violet shows only over blue.
     */
    public record Genes(boolean yellowA, boolean yellowB, boolean blackA, boolean blackB, boolean violetA, boolean violetB) {
        public static final Genes WILD = new Genes(true, true, true, true, false, false);
        /** One in how many of a wild bird's genes is an odd one. */
        private static final int ODD = 5;

        public String colour() {
            boolean black = blackA || blackB;
            if (yellowA || yellowB) {
                return black ? GREEN : YELLOW;
            }
            return !black ? WHITE : violetA || violetB ? VIOLET : BLUE;
        }

        /** A wild bird: green, whatever it carries. */
        public static Genes wild(RandomSource random) {
            boolean first = random.nextBoolean();
            boolean yellow = random.nextInt(ODD) != 0;
            boolean black = random.nextInt(ODD) != 0;
            return new Genes(first || yellow, !first || yellow, first || black, !first || black, random.nextInt(ODD * 2) == 0, false);
        }

        /** The plainest bird of {@code colour}. */
        public static Genes of(String colour) {
            boolean yellow = colour.equals(GREEN) || colour.equals(YELLOW);
            boolean black = !colour.equals(YELLOW) && !colour.equals(WHITE);
            boolean violet = colour.equals(VIOLET);
            return new Genes(yellow, yellow, black, black, violet, violet);
        }

        /** One of each from {@code mother}, and one from {@code father}. */
        public static Genes mix(Genes mother, Genes father, RandomSource random) {
            return new Genes(random.nextBoolean() ? mother.yellowA : mother.yellowB, random.nextBoolean() ? father.yellowA : father.yellowB,
                    random.nextBoolean() ? mother.blackA : mother.blackB, random.nextBoolean() ? father.blackA : father.blackB,
                    random.nextBoolean() ? mother.violetA : mother.violetB, random.nextBoolean() ? father.violetA : father.violetB);
        }

        int toBits() {
            return (yellowA ? 1 : 0) | (yellowB ? 2 : 0) | (blackA ? 4 : 0) | (blackB ? 8 : 0) | (violetA ? 16 : 0) | (violetB ? 32 : 0);
        }

        static Genes fromBits(int bits) {
            return new Genes((bits & 1) != 0, (bits & 2) != 0, (bits & 4) != 0, (bits & 8) != 0, (bits & 16) != 0, (bits & 32) != 0);
        }
    }

    private Genes genes = Genes.WILD;
    private Tune tune = new Tune();
    private final Tune.Ear ear = new Tune.Ear();
    /** Whether it's going to whistle as soon as it can. */
    private boolean keen;
    private int whistles;

    public BudgieEntity(EntityType<? extends BudgieEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new WhistleGoal());
    }

    // --- What it is

    @Override
    public List<String> kinds() {
        return KINDS;
    }

    @Override
    protected String wildKind(ServerLevelAccessor level, BlockPos pos, RandomSource random) {
        return GREEN;
    }

    public Genes genes() {
        return genes;
    }

    public void setGenes(Genes genes) {
        this.genes = genes;
        super.setKind(genes.colour());
    }

    /** Makes it the plainest bird of that colour. */
    @Override
    public void setKind(String kind) {
        setGenes(Genes.of(KINDS.contains(kind) ? kind : GREEN));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        setGenes(Genes.wild(level.getRandom()));
        return data;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        AgeableMob chick = super.getBreedOffspring(level, otherParent);
        if (chick instanceof BudgieEntity young) {
            young.setGenes(Genes.mix(genes, otherParent instanceof BudgieEntity other ? other.genes : genes, random));
        }
        return chick;
    }

    @Override
    protected SoundEvent call() {
        return SmallPets.BUDGIE_CHATTER.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    /** Wild flocks are never far from water, so where they come down is worth knowing. */
    @Nullable
    @Override
    protected Vec3 landingNear(Vec3 centre, double near, double far, Predicate<BlockPos> suits) {
        if (!isTrusting() && random.nextInt(3) == 0) {
            BlockPos water = Shores.waterNear(level(), BlockPos.containing(centre), 24, 1);
            if (water != null) {
                Vec3 beside = super.landingNear(Vec3.atCenterOf(water), 1.0, 5.0, suits);
                if (beside != null) {
                    return beside;
                }
            }
        }
        return super.landingNear(centre, near, far, suits);
    }

    // --- Tunes

    public Tune tune() {
        return tune;
    }

    public void learn(Tune tune) {
        this.tune = tune;
    }

    public int whistles() {
        return whistles;
    }

    /** It hears {@code note} from a note block. */
    public void hear(int note) {
        if (isTrusting() && !isBaby()) {
            ear.hear(note, level().getGameTime());
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level() instanceof ServerLevel level) {
            Tune heard = ear.finished(level.getGameTime());
            if (heard.size() >= 2) {
                learn(heard);
                keen = true;
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + getBbHeight() + 0.1, getZ(), 4, 0.15, 0.1, 0.15, 0.0);
            }
        }
    }

    /** One tick of whistling it: the note that's due, if any. */
    private void whistle(ServerLevel level, Vec3 where, int tick) {
        int note = tune.noteAt(tick);
        if (note >= 0) {
            level.playSound(null, where.x, where.y, where.z, SmallPets.BUDGIE_WHISTLE.get(), SoundSource.NEUTRAL, 1.4F, Tune.pitch(note));
            level.sendParticles(ParticleTypes.NOTE, where.x, where.y + 0.35, where.z, 0, note / 24.0, 0.0, 0.0, 1.0);
        }
    }

    @Override
    public void performCaged(ServerLevel level, BlockPos cage, int tick) {
        if (!tune.isEmpty()) {
            whistle(level, Vec3.atCenterOf(cage), tick);
        } else if (tick == 0) {
            level.playSound(null, cage, SmallPets.BUDGIE_CHATTER.get(), SoundSource.NEUTRAL, 1.0F, getVoicePitch());
        }
    }

    @Override
    public int performanceTime() {
        return tune.isEmpty() ? 30 : tune.length();
    }

    /** It whistles what it knows. */
    private final class WhistleGoal extends Goal {
        private int ticks;

        WhistleGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return !tune.isEmpty() && isIdle() && !isBaby() && onGround() && (keen || isOut() && random.nextInt(reducedTickDelay(1800)) == 0);
        }

        @Override
        public boolean canContinueToUse() {
            return ticks <= tune.length() && !isFlying() && getAction() == Action.CALLING;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            keen = false;
            whistles++;
            getNavigation().stop();
            setAction(Action.CALLING);
        }

        @Override
        public void tick() {
            if (level() instanceof ServerLevel level) {
                whistle(level, position().add(0.0, getEyeHeight(), 0.0), ticks++);
            }
        }

        @Override
        public void stop() {
            BudgieEntity.this.stop(Action.CALLING);
        }
    }

    /** Somebody has fed it: it says what it's called, now and then. */
    @Override
    protected void onFed(ServerLevel level, Player player) {
        if (hasCustomName() && random.nextInt(4) == 0) {
            player.displayClientMessage(Component.translatable("entity.reikosfarming.budgie.says_name", getCustomName()), true);
        }
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Genes", genes.toBits());
        tune.save(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Genes")) {
            setGenes(Genes.fromBits(tag.getInt("Genes")));
        }
        tune = Tune.load(tag);
    }
}
