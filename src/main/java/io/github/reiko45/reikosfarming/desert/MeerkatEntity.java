package io.github.reiko45.reikosfarming.desert;

import io.github.reiko45.reikosfarming.den.BurrowAnimal;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A meerkat: long and slim, with dark patches round its eyes, and as often as not standing bolt upright to see who you are. See
 * {@link DesertAnimals}.
 *
 * <ul>
 *   <li>First thing in the morning the whole family stands in a row and warms its bellies in the rising sun.</li>
 *   <li>Two or more grown ones together aren't afraid of a rattlesnake, or of silverfish and the like: they gang up on it, tails
 *       up, till it's gone ({@link MobGoal}). Venom does nothing to them.</li>
 *   <li>They dig for grubs in the sand all day, and turn up odds and ends ({@link #digUp}).</li>
 * </ul>
 */
public class MeerkatEntity extends BurrowAnimal {
    /** How near another grown one must be to gang up with, and how near a snake or the like must be to gang up on. */
    public static final double MOB_REACH = 9.0;
    /** How close they come, and how often each darts in. */
    public static final double NIP_REACH = 1.7;
    public static final int NIP_INTERVAL = 25;
    public static final float NIP = 2.0F;
    /** How long it digs for its dinner, in ticks. */
    public static final int GRUB_TIME = 50;
    /** The sun's up, and they stand warming themselves till this time of day. */
    public static final int SUNBATHE_UNTIL = 3000;

    private static final List<String> COATS = List.of("tan", "grey", "red");

    private long nextGrub;

    public MeerkatEntity(EntityType<? extends MeerkatEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void addOwnGoals(GoalSelector goals) {
        goals.addGoal(3, new MobGoal());
        goals.addGoal(9, new GrubGoal());
    }

    @Override
    public List<String> coatNames() {
        return COATS;
    }

    @Override
    protected int wildCoat(RandomSource random) {
        int roll = random.nextInt(20);
        return roll < 12 ? 0 : roll < 17 ? 1 : 2;
    }

    @Override
    public TagKey<Item> food() {
        return DesertAnimals.MEERKAT_FOOD;
    }

    @Override
    public TagKey<EntityType<?>> threats() {
        return DesertAnimals.MEERKAT_THREATS;
    }

    @Override
    public ResourceKey<PoiType> burrowPoi() {
        return DesertAnimals.MEERKAT_BURROW_POI.getKey();
    }

    @Override
    protected BlockState newBurrow() {
        return DesertAnimals.MEERKAT_BURROW.get().defaultBlockState();
    }

    @Override
    protected TagKey<Block> diggable() {
        return DesertAnimals.MEERKAT_DIGGABLE;
    }

    @Override
    protected boolean digs() {
        return DesertAnimals.meerkatsDig();
    }

    @Override
    public boolean wantsIn() {
        return !level().isDay();
    }

    /** First thing, whatever the weather's like where there's no rain. */
    @Override
    protected int sunTime() {
        return level().getDayTime() % 24000L < SUNBATHE_UNTIL && !level().isRainingAt(blockPosition().above()) ? 300 + random.nextInt(300) : 0;
    }

    /** It suns itself standing up, belly to the sun. */
    @Override
    public boolean isUpright(Action action) {
        return super.isUpright(action) || action == Action.SUNNING;
    }

    // --- Ganging up

    /** With another grown one by it, it isn't afraid of what they'd gang up on. */
    @Override
    public boolean isUnafraidOf(LivingEntity entity) {
        return entity.getType().is(DesertAnimals.MEERKATS_MOB) && !isBaby() && gang() >= 2;
    }

    /** How many grown ones there are about, itself among them. */
    public int gang() {
        return level().getEntitiesOfClass(MeerkatEntity.class, getBoundingBox().inflate(MOB_REACH), other -> other.isAlive() && !other.isBaby()).size();
    }

    @Nullable
    private LivingEntity intruder() {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(MOB_REACH, 3.0, MOB_REACH),
                        entity -> entity.isAlive() && entity.getType().is(DesertAnimals.MEERKATS_MOB)
                                && !(entity instanceof RattlesnakeEntity snake && snake.isFleeing())).stream()
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** It darts in and nips {@code intruder}. A snake has had enough and goes; a bug gets eaten. */
    public void nip(LivingEntity intruder) {
        swing(getUsedItemHand());
        playSound(DesertAnimals.MEERKAT_BARK.get(), 0.9F, getVoicePitch() * 1.1F);
        if (intruder instanceof RattlesnakeEntity snake) {
            snake.flee(position());
        } else {
            intruder.hurt(damageSources().mobAttack(this), NIP);
        }
    }

    /** Venom does nothing to a meerkat. */
    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return !effect.is(MobEffects.POISON) && super.canBeAffected(effect);
    }

    // --- Digging

    /** It turns up its dinner, and now and then something else besides. Returns what, or an empty stack. */
    public ItemStack digUp(ServerLevel level) {
        heal(1.0F);
        if (random.nextDouble() >= DesertAnimals.meerkatFindChance()) {
            return ItemStack.EMPTY;
        }
        ItemStack found = DesertAnimals.roll(level, DesertAnimals.MEERKAT_DIGGING, this).stream().findFirst().orElse(ItemStack.EMPTY);
        if (!found.isEmpty()) {
            spawnAtLocation(found.copy());
            playSound(SoundEvents.ITEM_PICKUP, 0.4F, 1.4F);
        }
        return found;
    }

    // --- Sounds

    @Override
    protected SoundEvent alarmSound() {
        return DesertAnimals.MEERKAT_BARK.get();
    }

    @Override
    protected SoundEvent digSound() {
        return DesertAnimals.SAND_DIG.get();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return DesertAnimals.MEERKAT_CHIRP.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return DesertAnimals.MEERKAT_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return DesertAnimals.MEERKAT_DEATH.get();
    }

    // --- Goals

    /** A gang of two or more goes for a snake or the like together: round it, backs arched and tails up, darting in by turns. */
    private final class MobGoal extends Goal {
        @Nullable
        private LivingEntity intruder;
        private int ticks;
        private int nextNip;

        MobGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if ((tickCount + getId()) % 6 > 1 || isBaby() || isFrightened()) {
                return false;
            }
            intruder = intruder();
            return intruder != null && isUnafraidOf(intruder);
        }

        @Override
        public boolean canContinueToUse() {
            return intruder != null && intruder.isAlive() && ticks < 400 && !isFrightened() && distanceToSqr(intruder) < MOB_REACH * MOB_REACH * 2.0
                    && !(intruder instanceof RattlesnakeEntity snake && snake.isFleeing()) && isUnafraidOf(intruder);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            nextNip = 10 + random.nextInt(NIP_INTERVAL);
        }

        @Override
        public void stop() {
            endAction(Action.THREATENING);
            intruder = null;
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (intruder == null) {
                return;
            }
            ticks++;
            getLookControl().setLookAt(intruder, 40.0F, 40.0F);
            double away = distanceToSqr(intruder);
            if (away < 9.0) {
                if (getAction() == Action.NONE) {
                    setAction(Action.THREATENING);
                }
                nextNip--;
            }
            if (away > NIP_REACH * NIP_REACH) {
                if (ticks % 5 == 1) {
                    getNavigation().moveTo(getNavigation().createPath(intruder, 0), 1.5);
                }
            } else {
                getNavigation().stop();
                if (nextNip <= 0) {
                    nextNip = NIP_INTERVAL;
                    nip(intruder);
                }
            }
        }
    }

    /** Head down and tail up, it digs for grubs wherever there's sand. */
    private final class GrubGoal extends Goal {
        private int ticks;

        GrubGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        private BlockPos under() {
            return blockPosition().below();
        }

        @Override
        public boolean canUse() {
            return !isBaby() && onGround() && level().getGameTime() >= nextGrub && random.nextInt(reducedTickDelay(60)) == 0 && !isFrightened()
                    && !isInLove() && !wantsIn() && level().getBlockState(under()).is(DesertAnimals.MEERKAT_DIGGABLE);
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < GRUB_TIME && !isFrightened();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().stop();
            setAction(Action.DIGGING);
        }

        @Override
        public void stop() {
            endAction(Action.DIGGING);
        }

        @Override
        public void tick() {
            ticks++;
            if (!(level() instanceof ServerLevel level)) {
                return;
            }
            if (ticks % 5 == 0) {
                BlockState ground = level.getBlockState(under());
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), getX(), getY() + 0.1, getZ(), 4, 0.15, 0.05, 0.15, 0.05);
            }
            if (ticks % 12 == 1) {
                playSound(digSound(), 0.4F, 1.2F);
            }
            if (ticks == GRUB_TIME) {
                nextGrub = level.getGameTime() + 1200 + random.nextInt(2400);
                digUp(level);
            }
        }
    }
}
