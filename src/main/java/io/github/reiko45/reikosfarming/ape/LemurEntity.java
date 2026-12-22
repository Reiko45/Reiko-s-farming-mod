package io.github.reiko45.reikosfarming.ape;

import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A ring-tailed lemur, its long striped tail straight up in the air so the others can see where it's got to.
 *
 * <ul>
 *   <li>First thing in the morning a troop sits down in the sun, arms out and bellies to it, to warm up ({@link #isBasking}).</li>
 *   <li>They sip nectar with their whole faces in the flowers: crops within {@code lemurPollinationRadius} blocks of one by day are
 *       pollinated.</li>
 *   <li>Rival males settle things with a stink fight: they wave tails they've rubbed with scent at each other till one gives in.</li>
 *   <li>A fox, a wolf or a big cat sets them yapping and sends them up the trees; and if the troop trusts people, whatever it was glows
 *       for {@value #SHOWN_TIME} ticks, so you see it as well.</li>
 * </ul>
 */
public class LemurEntity extends PrimateEntity {
    public static final List<String> COATS = List.of("grey", "brown");
    /** Until when in the morning they sit in the sun, as a time of day. */
    public static final long BASKING_ENDS = 2600L;
    /** How long a stink fight lasts, and how long a threat a trusting troop spots glows, in ticks. */
    public static final int FIGHT_TIME = 120;
    public static final int SHOWN_TIME = 200;

    @Nullable
    private LemurEntity rival;
    private int fightTicks;
    /** How many stink fights it's had. Not saved. */
    private int fights;

    public LemurEntity(EntityType<? extends LemurEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void addOwnGoals() {
        goalSelector.addGoal(3, new StinkFightGoal());
        goalSelector.addGoal(7, new BaskGoal());
        goalSelector.addGoal(10, new RoostGoal());
        goalSelector.addGoal(10, new SleepHereGoal());
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    public TagKey<Item> food() {
        return Apes.LEMUR_FOOD;
    }

    @Override
    protected ItemStack snack() {
        return new ItemStack(random.nextBoolean() ? Items.SWEET_BERRIES : Items.TORCHFLOWER);
    }

    /** Whether it's out and about, its face in the flowers. */
    public boolean isPollinating() {
        return isAlive() && !isAsleep() && !level().isNight() && !level().isRaining();
    }

    // --- The sun

    /** Whether lemurs would sit in the sun at {@code pos} just now: early in the day, under a clear sky. */
    public static boolean isBasking(Level level, BlockPos pos) {
        long time = Math.floorMod(level.getDayTime(), 24000L);
        return time < BASKING_ENDS && !level.isRaining() && level.canSeeSky(pos);
    }

    // --- Lookouts

    /** The whole troop yaps; and one that trusts people shows them what at. */
    @Override
    protected void spot(LivingEntity threat) {
        super.spot(threat);
        if (isTrusting() && !(threat instanceof Player)) {
            threat.addEffect(new MobEffectInstance(MobEffects.GLOWING, SHOWN_TIME), this);
        }
    }

    // --- Stink fights

    /** The male it's having it out with, or null. */
    @Nullable
    public LemurEntity rival() {
        return rival;
    }

    public int fights() {
        return fights;
    }

    /** Whether it's up for a stink fight: a grown male at his ease, by day. */
    private boolean canFight() {
        return isMale() && !isBaby() && isAtEase() && rival == null && !level().isNight() && getAction() == Action.NONE;
    }

    /** It squares up to {@code other}, tail over its head, and {@code other} to it. */
    public void squareUp(LemurEntity other) {
        rival = other;
        fightTicks = FIGHT_TIME;
        other.rival = this;
        other.fightTicks = FIGHT_TIME;
        fights++;
        other.fights++;
    }

    private void endFight() {
        rival = null;
        fightTicks = 0;
    }

    @Override
    public void takeFright(Vec3 from) {
        super.takeFright(from);
        endFight();
    }

    // --- The rest

    @Override
    protected SoundEvent getCall() {
        return Apes.LEMUR_CALL.get();
    }

    @Override
    protected SoundEvent getAlarmCall() {
        return Apes.LEMUR_YAP.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Apes.LEMUR_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Apes.LEMUR_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.07F, 1.5F);
    }

    // --- Goals

    /** Of a morning it sits down facing the sun, arms out. */
    private final class BaskGoal extends Goal {
        /** East, where the sun comes up. */
        private static final float EAST = -90.0F;

        BaskGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isAtEase() && !isLeashed() && random.nextInt(reducedTickDelay(60)) == 0 && isBasking(level(), blockPosition());
        }

        @Override
        public boolean canContinueToUse() {
            return isAtEase() && !isLeashed() && isBasking(level(), blockPosition());
        }

        @Override
        public void start() {
            getNavigation().stop();
            setAction(Action.SUN);
        }

        @Override
        public void tick() {
            setYRot(EAST);
            yBodyRot = EAST;
            yHeadRot = EAST;
            setXRot(-12.0F);
        }

        @Override
        public void stop() {
            setAction(Action.NONE);
        }
    }

    /** Two males have it out: they stand facing each other and waft their tails, and then one slinks off. */
    private final class StinkFightGoal extends Goal {
        private static final int LOOK_INTERVAL = 1200;
        private int nextLook = LOOK_INTERVAL;

        StinkFightGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (rival != null) {
                return isAtEase();
            }
            if (--nextLook > 0 || !canFight()) {
                return false;
            }
            nextLook = reducedTickDelay(LOOK_INTERVAL + random.nextInt(LOOK_INTERVAL));
            level().getEntitiesOfClass(LemurEntity.class, getBoundingBox().inflate(8.0, 3.0, 8.0), other -> other != LemurEntity.this && other.canFight())
                    .stream().findFirst().ifPresent(LemurEntity.this::squareUp);
            return rival != null;
        }

        @Override
        public boolean canContinueToUse() {
            return rival != null && rival.isAlive() && rival.rival == LemurEntity.this && isAtEase() && fightTicks > 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (rival == null) {
                return;
            }
            getLookControl().setLookAt(rival, 30.0F, 30.0F);
            if (distanceToSqr(rival) > 2.2 * 2.2 && fightTicks > FIGHT_TIME - 60) {
                if (fightTicks % 10 == 0) {
                    getNavigation().moveTo(rival, 1.0);
                }
                fightTicks--;
                return;
            }
            getNavigation().stop();
            setAction(Action.WAFT);
            yBodyRot = Mth.rotLerp(0.3F, yBodyRot, yHeadRot);
            if (--fightTicks % 8 == 0 && level() instanceof ServerLevel level) {
                level.sendParticles(ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0.62F, 0.72F, 0.25F), getX(), getY() + 0.9, getZ(), 2, 0.2, 0.15, 0.2, 0.0);
            }
        }

        @Override
        public void stop() {
            LemurEntity other = rival;
            endFight();
            setAction(Action.NONE);
            if (other != null && getId() > other.getId() && isAtEase()) {
                // It gives in, and makes itself scarce.
                playSound(Apes.LEMUR_CALL.get(), 0.8F, getVoicePitch() * 1.2F);
                var away = DefaultRandomPos.getPosAway(LemurEntity.this, 8, 4, other.position());
                if (away != null) {
                    getNavigation().moveTo(away.x, away.y, away.z, 1.3);
                }
            }
        }
    }

    /** At night they sleep up in the trees. */
    private final class RoostGoal extends ClimbGoal {
        RoostGoal() {
            super(1.1);
        }

        @Override
        protected boolean wantsUp() {
            return level().isNight() && !isInLove();
        }

        @Override
        protected void hold(int held) {
            if (held == 40) {
                setAsleep(true);
            }
        }

        @Override
        protected void down() {
            setAsleep(false);
        }
    }

    /** Or curled up where they are, if there's no tree. */
    private final class SleepHereGoal extends Goal {
        SleepHereGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return level().isNight() && isAtEase() && getNavigation().isDone() && random.nextInt(reducedTickDelay(60)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return level().isNight() && isAsleep() && !isAlarmed();
        }

        @Override
        public void start() {
            getNavigation().stop();
            setAsleep(true);
        }

        @Override
        public void stop() {
            setAsleep(false);
        }
    }
}
