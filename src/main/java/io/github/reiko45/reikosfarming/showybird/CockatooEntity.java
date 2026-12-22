package io.github.reiko45.reikosfarming.showybird;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A cockatoo: sulphur-crested, a pink galah, a red-tailed black or a Major Mitchell's, with a crest that goes up like a fan whenever it's
 * excited. See {@link ShowyBirds}.
 *
 * <ul>
 *   <li>It dances to music: a jukebox, note blocks, a goat horn or a Lyre ({@link #hear}). Farm animals that see it cheer up
 *       ({@code cockatoosCheerAnimals}).</li>
 *   <li>Sitting in a tree it snips off twigs, saplings and apples ({@code cockatooTwigTime}) and drops them; the leaves are none the
 *       worse for it.</li>
 *   <li>A pair lives in a {@link NestHollowBlock Nest Hollow}.</li>
 * </ul>
 */
public class CockatooEntity extends HollowBird {
    public static final String SULPHUR_CRESTED = "sulphur_crested";
    public static final String GALAH = "galah";
    public static final String BLACK = "black";
    public static final String MAJOR_MITCHELLS = "major_mitchells";
    public static final List<String> KINDS = List.of(SULPHUR_CRESTED, GALAH, BLACK, MAJOR_MITCHELLS);
    /** How far off it hears music, in blocks. */
    public static final double EARSHOT = 12.0;
    /** How long it goes on dancing after a note, in ticks: a jukebox sounds a beat every 20. */
    public static final int BEAT_TIME = 50;
    /** How often its dancing cheers the animals round it up, by how much, and from how far off. */
    public static final int CHEER_INTERVAL = 200;
    public static final float CHEER = 5.0F;
    public static final double CHEER_RANGE = 10.0;
    private static final int SNIP_TIME = 60;

    private long musicUntil = -1L;
    @Nullable
    private Vec3 music;
    private long nextTwig = -1L;
    private int cheers;

    /** Client side: how far its crest is up, from 0 to 1. */
    private float crest;
    private float oldCrest;

    public CockatooEntity(EntityType<? extends CockatooEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new FlyGoal());
        goalSelector.addGoal(1, new DanceGoal());
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(5, new SnipGoal());
        goalSelector.addGoal(6, new NapGoal());
        goalSelector.addGoal(7, new ForageGoal(500));
        goalSelector.addGoal(8, new HollowFlitGoal(800));
        goalSelector.addGoal(9, new StrollGoal(0.9));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    @Override
    public List<String> kinds() {
        return KINDS;
    }

    /** Galahs in the savanna, Major Mitchell's in the dry country, and a black one here and there in the woods. */
    @Override
    protected String wildKind(ServerLevelAccessor level, BlockPos pos, RandomSource random) {
        var biome = level.getBiome(pos);
        if (biome.is(BiomeTags.IS_BADLANDS) || biome.value().getBaseTemperature() >= 1.9F && !biome.is(BiomeTags.IS_SAVANNA)) {
            return MAJOR_MITCHELLS;
        }
        if (biome.is(BiomeTags.IS_SAVANNA)) {
            return random.nextInt(4) == 0 ? MAJOR_MITCHELLS : GALAH;
        }
        return random.nextInt(4) == 0 ? BLACK : SULPHUR_CRESTED;
    }

    @Override
    public String coat() {
        return isBaby() ? "young" : getKind();
    }

    @Override
    protected TagKey<Item> foodTag() {
        return ShowyBirds.COCKATOO_FOOD;
    }

    @Override
    protected int hungerTime() {
        return 4000;
    }

    @Override
    protected double flushRadius() {
        return 3.0;
    }

    @Override
    protected double cruise() {
        return 0.38;
    }

    @Override
    protected SoundEvent call() {
        return ShowyBirds.COCKATOO_SCREECH.get();
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isBaby() || !isOut() || random.nextInt(4) == 0 ? super.getAmbientSound() : ShowyBirds.COCKATOO_CHATTER.get();
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * (getKind().equals(BLACK) ? 0.8F : getKind().equals(GALAH) ? 1.2F : 1.0F);
    }

    // --- Its crest

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            oldCrest = crest;
            boolean up = getAction() == Action.DANCING || hurtTime > 0 || isInLove() || spread(1.0F) > 0.05F && spread(1.0F) < 0.95F
                    || Mth.sin((tickCount + getId() * 37) * 0.021F) > 0.93F;
            crest = Mth.clamp(crest + (up ? 0.2F : -0.12F), 0.0F, 1.0F);
        }
    }

    /** How far its crest is up, from 0 (lying back) to 1 (a fan). */
    public float crest(float partialTick) {
        return Mth.lerp(partialTick, oldCrest, crest);
    }

    // --- Dancing

    /** It hears a note played at {@code where}. */
    public void hear(Vec3 where) {
        if (!isBaby() && isOut() && !isPassenger()) {
            music = where;
            musicUntil = level().getGameTime() + BEAT_TIME;
        }
    }

    public boolean hearsMusic() {
        return music != null && level().getGameTime() < musicUntil;
    }

    /** How many times its dancing has cheered an animal up. */
    public int cheers() {
        return cheers;
    }

    /** The farm animals near enough to see it dance feel better for it. */
    private void cheerUp(ServerLevel level) {
        if (!ShowyBirds.cockatoosCheerAnimals() || !AnimalCare.enabled()) {
            return;
        }
        for (Animal animal : level.getEntitiesOfClass(Animal.class, getBoundingBox().inflate(CHEER_RANGE, 5.0, CHEER_RANGE), AnimalCare::isCaredFor)) {
            AnimalCare.setMood(animal, AnimalCare.state(animal).mood() + CHEER);
            level.sendParticles(ParticleTypes.NOTE, animal.getX(), animal.getY() + animal.getBbHeight() + 0.3, animal.getZ(), 1, 0.2, 0.1, 0.2, 0.5);
            cheers++;
        }
    }

    /** Head bobbing, foot up, crest up: for as long as the music plays. */
    private final class DanceGoal extends Goal {
        private int ticks;

        DanceGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return hearsMusic() && !isFlying();
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().stop();
            setAction(Action.DANCING);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (!hearsMusic()) {
                return;
            }
            ticks++;
            if (music != null) {
                getLookControl().setLookAt(music.x, music.y, music.z);
            }
            if (level() instanceof ServerLevel level) {
                if (ticks % 12 == 0) {
                    level.sendParticles(ParticleTypes.NOTE, getX(), getY() + getBbHeight() + 0.25, getZ(), 1, 0.2, 0.1, 0.2, 1.0);
                }
                if (ticks % 90 == 45) {
                    playSound(ShowyBirds.COCKATOO_CHATTER.get(), 0.9F, getVoicePitch() * 1.1F);
                }
                if (ticks % CHEER_INTERVAL == 0) {
                    cheerUp(level);
                }
            }
        }

        @Override
        public void stop() {
            CockatooEntity.this.stop(Action.DANCING);
        }
    }

    // --- Snipping twigs

    /** The leaves it's sitting on or among, or null. */
    @Nullable
    private BlockPos leaves() {
        BlockPos under = getOnPos();
        for (BlockPos pos : List.of(under, blockPosition(), under.north(), under.south(), under.east(), under.west())) {
            if (level().getBlockState(pos).is(BlockTags.LEAVES)) {
                return pos;
            }
        }
        return null;
    }

    /** It turns a twig over in its beak, and down it comes: a stick, a sapling, or an apple. The leaves stay as they are. */
    public void snip(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), getX(), getY() + 0.1, getZ(), 10, 0.25, 0.1, 0.25, 0.02);
        for (ItemStack stack : ShowyBirds.roll(level, ShowyBirds.COCKATOO_TWIGS, position(), this)) {
            spawnAtLocation(stack);
        }
        playSound(SoundEvents.BEEHIVE_SHEAR, 0.6F, 1.5F);
        nextTwig = level.getGameTime() + ShowyBirds.cockatooTwigTime();
    }

    private final class SnipGoal extends Goal {
        @Nullable
        private BlockPos twig;
        private int time;

        SnipGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (nextTwig < 0L) {
                nextTwig = level().getGameTime() + random.nextInt(ShowyBirds.cockatooTwigTime());
            }
            if (isBaby() || !isIdle() || !isOut() || level().getGameTime() < nextTwig || random.nextInt(reducedTickDelay(40)) != 0) {
                return false;
            }
            twig = leaves();
            return twig != null;
        }

        @Override
        public boolean canContinueToUse() {
            return time > 0 && !isFlying();
        }

        @Override
        public void start() {
            time = SNIP_TIME;
            getNavigation().stop();
            setAction(Action.FORAGING);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (time > 0 && --time == 0 && twig != null && level() instanceof ServerLevel level) {
                snip(level, twig);
            }
        }

        @Override
        public void stop() {
            time = 0;
            CockatooEntity.this.stop(Action.FORAGING);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("NextTwig", nextTwig);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        nextTwig = tag.contains("NextTwig") ? tag.getLong("NextTwig") : -1L;
    }
}
