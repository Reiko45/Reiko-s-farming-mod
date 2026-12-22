package io.github.reiko45.reikosfarming.woodland;

import io.github.reiko45.reikosfarming.showybird.LandBird;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A nightingale: a plain little brown bird with a rusty tail, until it opens its bill.
 *
 * <ul>
 *   <li>It sings all night, from a bush or a fence. No phantom comes near while it does ({@code nightingaleQuietRadius}), and the farm
 *       animals that hear it are the happier for it next day.</li>
 *   <li>One that has been fed by hand sings for you: whoever's hurt and within {@code nightingaleSongRadius} mends as they listen.</li>
 *   <li>Round noon it's asleep.</li>
 * </ul>
 */
public class NightingaleEntity extends LandBird {
    public static final List<String> KINDS = List.of("nightingale");
    /** How long a song is, in ticks, and how long each phrase of it. */
    public static final int SONG_TIME = 480;
    public static final int PHRASE_TIME = 60;
    /** How long after a song the night's still quiet, in ticks. */
    public static final int QUIET_TIME = 2400;

    /** When it last sang, as a game time. Not saved. */
    private long lastSong = -QUIET_TIME;
    private int songs;
    private int healed;

    public NightingaleEntity(EntityType<? extends NightingaleEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new FlyGoal());
        goalSelector.addGoal(1, new BreedGoal(this, 1.0));
        goalSelector.addGoal(2, new SongGoal());
        goalSelector.addGoal(3, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(5, new NapGoal());
        goalSelector.addGoal(6, new FlitGoal(700));
        goalSelector.addGoal(7, new ForageGoal(500));
        goalSelector.addGoal(8, new StrollGoal(0.8));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    // --- What it is

    @Override
    public List<String> kinds() {
        return KINDS;
    }

    @Override
    protected String wildKind(ServerLevelAccessor level, BlockPos pos, RandomSource random) {
        return KINDS.getFirst();
    }

    @Override
    public String coat() {
        return isBaby() ? "chick" : "nightingale";
    }

    @Override
    protected TagKey<Item> foodTag() {
        return Woodlands.NIGHTINGALE_FOOD;
    }

    @Override
    protected int hungerTime() {
        return 5000;
    }

    @Override
    protected double flushRadius() {
        return 3.0;
    }

    @Override
    protected double cruise() {
        return 0.32;
    }

    @Override
    protected float perchShare() {
        return 0.9F;
    }

    @Override
    protected SoundEvent call() {
        return Woodlands.NIGHTINGALE_CHIRP.get();
    }

    /** All night, and at either end of the day. */
    @Override
    public boolean isOut() {
        long time = Math.floorMod(level().getDayTime(), 24000L);
        return time < 3500L || time > 9000L;
    }

    // --- Its song

    public int songs() {
        return songs;
    }

    /** How often somebody has mended a little listening to it. Not saved. */
    public int healed() {
        return healed;
    }

    /** Whether it's singing, or has only just stopped. */
    public boolean hasSungLately() {
        return getAction() == Action.CALLING || level().getGameTime() - lastSong < QUIET_TIME;
    }

    /** One phrase of its song, for everybody who can hear it. */
    public void singPhrase(ServerLevel level) {
        lastSong = level.getGameTime();
        playSound(Woodlands.NIGHTINGALE_SONG.get(), 2.0F, getVoicePitch());
        level.sendParticles(ParticleTypes.NOTE, getX(), getY() + getBbHeight() + 0.25, getZ(), 1, 0.15, 0.1, 0.15, 1.0);
        Birdsong.heardAt(level, blockPosition());
        double radius = Woodlands.nightingaleSongRadius();
        if (!isTrusting() || radius <= 0.0) {
            return;
        }
        for (Player player : level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(radius), player -> player.isAlive() && player.getHealth() < player.getMaxHealth())) {
            if (player.distanceToSqr(this) <= radius * radius && !player.hasEffect(MobEffects.REGENERATION)) {
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0, true, true));
                healed++;
            }
        }
    }

    /** Whether there's a nightingale about near {@code where} that has no patience with phantoms. */
    public static boolean keepsPhantomsOff(ServerLevel level, Vec3 where) {
        double radius = Woodlands.nightingaleQuietRadius();
        return radius > 0.0 && !level.getEntitiesOfClass(NightingaleEntity.class, AABB.ofSize(where, radius * 2.0, 64.0, radius * 2.0),
                bird -> bird.isAlive() && !bird.isBaby() && bird.hasSungLately()).isEmpty();
    }

    /** It finds something to sit on, puffs out its throat and lets go. */
    private final class SongGoal extends Goal {
        private int ticks;
        private int time;

        SongGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return !isBaby() && isIdle() && onGround() && level().isNight() && random.nextInt(reducedTickDelay(isPerched() ? 160 : 900)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < time && !isFlying() && getAction() == Action.CALLING;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            time = SONG_TIME / 2 + random.nextInt(SONG_TIME);
            songs++;
            getNavigation().stop();
            setAction(Action.CALLING);
        }

        @Override
        public void tick() {
            if (ticks++ % PHRASE_TIME == 0 && level() instanceof ServerLevel level) {
                singPhrase(level);
            }
        }

        @Override
        public void stop() {
            NightingaleEntity.this.stop(Action.CALLING);
        }
    }
}
