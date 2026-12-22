package io.github.reiko45.reikosfarming.ape;

import io.github.reiko45.reikosfarming.bigcat.BigCats;
import io.github.reiko45.reikosfarming.smallhunter.SmallHunters;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A gorilla: enormous, gentle, and most of the day eating bamboo.
 *
 * <ul>
 *   <li>A family goes where its silverback, its grown male, goes. Somebody who walks up to him is told about it: he stands up and beats
 *       his chest for {@value #BEAT_TIME} ticks. If they're still there he charges, and pulls up short: it's a bluff. Stand your ground
 *       a second time and it isn't ({@code gorillasCharge}).</li>
 *   <li>Crouch, and he takes you for a well-mannered visitor. Food in hand helps too.</li>
 *   <li>Whoever hurts one of the family has him to deal with. And what's after them he sees off with a roar: a family that trusts people
 *       keeps wolves and big cats off the farm round it too ({@code silverbackGuardRadius}).</li>
 *   <li>Every dusk each makes itself a fresh leaf nest ({@link NestGoal}).</li>
 * </ul>
 */
public class GorillaEntity extends PrimateEntity {
    public static final List<String> COATS = List.of("lowland", "mountain");
    /** How near someone may come to a silverback before he minds, and to one of his family's babies, in blocks. */
    public static final double WARN_RANGE = 5.0;
    public static final double BABY_RANGE = 7.0;
    /** How long he beats his chest, in ticks. */
    public static final int BEAT_TIME = 70;
    /** How close a bluff charge comes, in blocks, and how long after one he remembers who stood their ground, in ticks. */
    public static final double BLUFF_STOP = 2.4;
    public static final int GRUDGE_TIME = 1200;
    /** How long he lets everyone be after making his point, in ticks. */
    public static final int CALM_TIME = 200;
    /** From how close he sees something off, in blocks, and how long after the last blow he's still angry, in ticks. */
    public static final double SEE_OFF_RANGE = 3.5;
    private static final int ANGER_TIME = 200;

    private long calmUntil;
    private long angryUntil;
    @Nullable
    private UUID bluffed;
    private long grudgeUntil;
    /** Whether the one he's after now gets one blow and no more. */
    private boolean oneBlow;
    /** How often he has beaten his chest, bluffed, and seen something off. Not saved. */
    private int beats;
    private int bluffs;
    private int seenOff;

    public GorillaEntity(EntityType<? extends GorillaEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 44.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.ATTACK_DAMAGE, 8.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.8)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.7)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void addOwnGoals() {
        goalSelector.addGoal(3, new AngryGoal());
        goalSelector.addGoal(3, new WarnGoal());
        goalSelector.addGoal(4, new GuardGoal());
        goalSelector.addGoal(10, new NestGoal(this));
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    public TagKey<Item> food() {
        return Apes.GORILLA_FOOD;
    }

    @Override
    protected ItemStack snack() {
        return new ItemStack(Items.BAMBOO);
    }

    /** A grown male, with a saddle of silver hair: the family's leader. Works on the client too. */
    public boolean isSilverback() {
        return isMale() && !isBaby();
    }

    /** One male to a family. */
    @Override
    protected boolean isMaleInTroop(int index) {
        return index == 0;
    }

    @Override
    protected boolean leads(PrimateEntity one, PrimateEntity other) {
        boolean first = one instanceof GorillaEntity gorilla && gorilla.isSilverback();
        boolean second = other instanceof GorillaEntity gorilla && gorilla.isSilverback();
        return first != second ? first : super.leads(one, other);
    }

    /** Far too heavy for it. */
    @Override
    protected boolean climbs() {
        return false;
    }

    // --- His temper

    /** Whether he's in a mood to face anyone down. */
    private boolean isTouchy() {
        return isSilverback() && !isAsleep() && !isLeashed() && !isPassenger() && !isInWater() && level().getGameTime() >= calmUntil;
    }

    /** Whether he minds {@code player} coming near: not somebody he trusts, who's crouching, or who has food for him. */
    public boolean minds(Player player) {
        return !isTrusting() && !player.isCrouching() && !holdsFood(player) && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) && player.isAlive();
    }

    /** Which of {@code players} has come closer than he'll stand for, to him or to a baby of the family, or null. */
    @Nullable
    public Player tooClose(List<? extends Player> players) {
        if (!isTouchy()) {
            return null;
        }
        List<PrimateEntity> babies = troop().stream().filter(PrimateEntity::isBaby).toList();
        for (Player player : players) {
            if (minds(player) && (distanceToSqr(player) <= WARN_RANGE * WARN_RANGE
                    || babies.stream().anyMatch(baby -> baby.distanceToSqr(player) <= BABY_RANGE * BABY_RANGE) && distanceToSqr(player) <= 16.0 * 16.0)) {
                return player;
            }
        }
        return null;
    }

    /** He has made his point. */
    private void calmDown() {
        calmUntil = level().getGameTime() + CALM_TIME;
        setTarget(null);
        oneBlow = false;
    }

    /** One of the family has been hurt by {@code attacker}: he goes for them. */
    public void defend(LivingEntity attacker) {
        if (isSilverback() && attacker != this && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(attacker) && !(attacker instanceof GorillaEntity)) {
            setAsleep(false);
            setTarget(attacker);
            angryUntil = level().getGameTime() + ANGER_TIME;
            oneBlow = false;
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide() && source.getEntity() instanceof LivingEntity attacker) {
            defend(attacker);
            for (PrimateEntity other : troop()) {
                if (other instanceof GorillaEntity gorilla) {
                    gorilla.defend(attacker);
                }
            }
        }
        return hurt;
    }

    /** A silverback doesn't run from anything. */
    @Override
    public void takeFright(Vec3 from) {
        if (!isSilverback()) {
            super.takeFright(from);
        }
    }

    /** The rest of the family leaves the lookout to him. */
    @Override
    protected boolean isAnxious() {
        return super.isAnxious() && !isSilverback();
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        swing(InteractionHand.MAIN_HAND);
        boolean hit = super.doHurtTarget(target);
        if (hit && oneBlow) {
            calmDown();
        }
        return hit;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && getTarget() != null && (level().getGameTime() >= angryUntil || !getTarget().isAlive())) {
            setTarget(null);
        }
    }

    /** What he sees off: wolves, big cats and the like that come within {@code silverbackGuardRadius}, or for a wild family, near them. */
    @Nullable
    public Mob intruder() {
        if (!isSilverback() || isAsleep()) {
            return null;
        }
        double range = isTrusting() ? Apes.silverbackGuardRadius() : Math.min(10, Apes.silverbackGuardRadius());
        return level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(range, 6.0, range),
                        mob -> mob.isAlive() && mob.getType().is(Apes.GORILLAS_SEE_OFF) && !SmallHunters.isOnTheRun(mob) && !mob.isLeashed()
                                && !BigCats.isSomebodys(mob))
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    public int beats() {
        return beats;
    }

    public int bluffs() {
        return bluffs;
    }

    public int seenOff() {
        return seenOff;
    }

    // --- Sounds

    @Override
    protected SoundEvent getCall() {
        return Apes.GORILLA_GRUNT.get();
    }

    @Override
    protected SoundEvent getAlarmCall() {
        return Apes.GORILLA_ROAR.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Apes.GORILLA_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Apes.GORILLA_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.18F, 0.7F);
    }

    // --- Goals

    /** He goes for whoever hurt the family, or stood their ground once too often. */
    private final class AngryGoal extends MeleeAttackGoal {
        AngryGoal() {
            super(GorillaEntity.this, 1.55, true);
        }
    }

    /** Somebody's too near: he stands up and beats his chest at them, and charges if they don't back off. */
    private final class WarnGoal extends Goal {
        @Nullable
        private Player warned;
        private int ticks;
        private int charging;
        private int nextLook;
        private boolean done;

        WarnGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (getTarget() != null || --nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(10);
            warned = tooClose(level().players());
            return warned != null && hasLineOfSight(warned);
        }

        @Override
        public boolean canContinueToUse() {
            return !done && warned != null && warned.isAlive() && getTarget() == null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            charging = 0;
            done = false;
            getNavigation().stop();
            setAction(Action.BEAT);
            playSound(Apes.GORILLA_ROAR.get(), 1.4F, getVoicePitch());
            beats++;
        }

        @Override
        public void tick() {
            if (done || warned == null) {
                return;
            }
            getLookControl().setLookAt(warned, 30.0F, 30.0F);
            yBodyRot = Mth.rotLerp(0.3F, yBodyRot, yHeadRot);
            if (charging > 0) {
                charge(warned);
                return;
            }
            if (ticks % 24 == 6) {
                playSound(Apes.CHEST_BEAT.get(), 2.0F, 0.95F + random.nextFloat() * 0.1F);
            }
            ticks++;
            if (ticks > 15 && ticks % 5 == 0 && tooClose(List.of(warned)) == null) {
                done = true; // they've backed off, or crouched down
            } else if (ticks >= BEAT_TIME) {
                setAction(Action.NONE);
                charging = 1;
            }
        }

        /** Straight at them; and he stops short, unless it's somebody who has been told before. */
        private void charge(Player player) {
            boolean meansIt = Apes.gorillasCharge() && player.getUUID().equals(bluffed) && level().getGameTime() < grudgeUntil;
            if (meansIt) {
                oneBlow = true;
                angryUntil = level().getGameTime() + 100;
                setTarget(player);
                done = true;
                return;
            }
            double reach = BLUFF_STOP + getBbWidth() * 0.5;
            if (distanceToSqr(player) <= reach * reach || ++charging > 60) {
                getNavigation().stop();
                playSound(Apes.GORILLA_ROAR.get(), 1.6F, getVoicePitch());
                bluffs++;
                bluffed = player.getUUID();
                grudgeUntil = level().getGameTime() + GRUDGE_TIME;
                calmUntil = level().getGameTime() + 60;
                done = true;
            } else if (charging % 5 == 2) {
                getNavigation().moveTo(player, 1.7);
            }
        }

        @Override
        public void stop() {
            setAction(Action.NONE);
            warned = null;
            nextLook = reducedTickDelay(30);
        }
    }

    /** Something's after the family: he runs at it, roaring, till it makes off. */
    private final class GuardGoal extends Goal {
        @Nullable
        private Mob intruder;
        private int nextLook;
        private int ticks;
        private int beating;

        GuardGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || getTarget() != null || isLeashed()) {
                return false;
            }
            nextLook = reducedTickDelay(20);
            intruder = intruder();
            return intruder != null;
        }

        @Override
        public boolean canContinueToUse() {
            return beating > 0 || intruder != null && intruder.isAlive() && ticks < 300 && !SmallHunters.isOnTheRun(intruder);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            beating = 0;
            playSound(Apes.GORILLA_ROAR.get(), 1.8F, getVoicePitch());
        }

        @Override
        public void tick() {
            if (beating > 0) {
                if (beating-- % 24 == 0) {
                    playSound(Apes.CHEST_BEAT.get(), 2.0F, 1.0F);
                }
                return;
            }
            if (intruder == null) {
                return;
            }
            ticks++;
            getLookControl().setLookAt(intruder, 30.0F, 30.0F);
            double reach = SEE_OFF_RANGE + (getBbWidth() + intruder.getBbWidth()) * 0.5;
            if (distanceToSqr(intruder) <= reach * reach && hasLineOfSight(intruder)) {
                getNavigation().stop();
                SmallHunters.seeOff(intruder, position());
                seenOff++;
                beats++;
                intruder = null;
                beating = 48;
                setAction(Action.BEAT);
            } else if (ticks % 8 == 1) {
                getNavigation().moveTo(intruder, 1.6);
            }
        }

        @Override
        public void stop() {
            setAction(Action.NONE);
            intruder = null;
            beating = 0;
        }
    }
}
