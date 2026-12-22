package io.github.reiko45.reikosfarming.savanna;

import io.github.reiko45.reikosfarming.bear.Bears;
import io.github.reiko45.reikosfarming.feature.Watering;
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
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * An elephant: the biggest animal there is, following its matriarch from one watering hole to the next.
 *
 * <ul>
 *   <li>After a drink it carries {@value #TRUNKFULS} trunkfuls of water. It showers itself with one, and sprays the rest over
 *       anything on fire near it and, once it trusts people, over dry farmland within {@value #GARDEN_REACH} blocks.</li>
 *   <li>Wild ones raid gardens for melons, pumpkins, sugar cane and corn ({@link ElephantRaidGoal}); a fence keeps them out, and
 *       they won't come near a beehive.</li>
 *   <li>Come too close, or anywhere near a calf, and it spreads its ears, trumpets, and then charges.</li>
 *   <li>It pushes straight through leaves that are in its way.</li>
 * </ul>
 */
public class ElephantEntity extends HerdAnimal {
    public static final List<String> COATS = List.of("grey", "dusty");
    /** How near to it, and to its calf, someone may come. */
    public static final double WARN_RANGE = 6.0;
    public static final double CALF_RANGE = 10.0;
    /** How many trunkfuls of water it carries off after a drink. */
    public static final int TRUNKFULS = 3;
    /** How far off it sees to dry farmland, and how far it can spray. */
    public static final int GARDEN_REACH = 12;
    public static final double SPRAY_REACH = 6.0;
    /** How far round where it aims it wets, and the chance that makes a plant grow a step. */
    public static final int SPRAY_RADIUS = 2;
    public static final double SPRAY_GROWTH = 0.3;
    /** How long a spray takes, in ticks. */
    public static final int SPRAY_TIME = 30;
    /** How many melons and the like it eats in a day. */
    public static final int APPETITE = 3;
    private static final byte SPRAY_EVENT = 123;

    /** Trunkfuls of water it has with it. */
    private int water;
    /** What it has eaten from gardens today, and which day that is. */
    private int treatsToday;
    private long treatDay = Long.MIN_VALUE;
    /** Client side: ticks left of a spray. */
    private int sprayTicks;

    public ElephantEntity(EntityType<? extends ElephantEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 80.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.ATTACK_DAMAGE, 10.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.6)
                .add(Attributes.STEP_HEIGHT, 1.25)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void addOwnGoals() {
        super.addOwnGoals();
        goalSelector.addGoal(2, new TrampleGoal());
        goalSelector.addGoal(8, new SprayGoal());
        goalSelector.addGoal(9, new ElephantRaidGoal(this));
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    protected TagKey<Item> food() {
        return Savanna.ELEPHANT_FOOD;
    }

    @Override
    protected float shyDistance() {
        return 0.0F;
    }

    @Override
    public boolean isGiant() {
        return true;
    }

    @Override
    protected boolean fearsCats() {
        return isBaby();
    }

    @Override
    public double warnDistance() {
        return WARN_RANGE;
    }

    @Override
    public double guardDistance() {
        return CALF_RANGE;
    }

    @Override
    protected boolean charges() {
        return !isBaby() && Savanna.bigOnesCharge();
    }

    /** Mostly cows and calves: grown bulls go their own way. */
    @Override
    protected int cowsPerBull() {
        return 6;
    }

    // --- Its trunk

    /** How many trunkfuls of water it has with it. */
    public int water() {
        return water;
    }

    public void setWater(int trunkfuls) {
        water = Mth.clamp(trunkfuls, 0, TRUNKFULS);
    }

    /** After a drink it fills its trunk. */
    @Override
    public void drink(ServerLevel level, BlockPos hole) {
        super.drink(level, hole);
        if (!isBaby()) {
            water = TRUNKFULS;
        }
    }

    /**
     * Where a trunkful of water would do some good: the nearest fire within {@value #GARDEN_REACH} blocks, or, for one that trusts
     * people, the nearest dry farmland. Null if there's neither.
     */
    @Nullable
    public BlockPos findThirstyGround(ServerLevel level) {
        BlockPos fire = null;
        BlockPos dry = null;
        double fireDistance = Double.MAX_VALUE;
        double dryDistance = Double.MAX_VALUE;
        BlockPos at = blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-GARDEN_REACH, -3, -GARDEN_REACH), at.offset(GARDEN_REACH, 4, GARDEN_REACH))) {
            BlockState state = level.getBlockState(pos);
            double distance = pos.distSqr(at);
            if (state.is(BlockTags.FIRE) && distance < fireDistance) {
                fire = pos.immutable();
                fireDistance = distance;
            } else if (isTrusting() && distance < dryDistance && state.getBlock() instanceof FarmBlock
                    && state.getValue(FarmBlock.MOISTURE) < FarmBlock.MAX_MOISTURE) {
                dry = pos.immutable();
                dryDistance = distance;
            }
        }
        return fire != null ? fire : dry;
    }

    /**
     * It empties a trunkful over the {@value #SPRAY_RADIUS} blocks round {@code target}: farmland is soaked, plants may grow a
     * step, fires go out, and so does anyone alight. Returns whether it had any water to spray.
     */
    public boolean spray(ServerLevel level, BlockPos target) {
        if (water <= 0) {
            return false;
        }
        water--;
        Watering.waterArea(level, target, SPRAY_RADIUS, 1, 1, SPRAY_GROWTH, random);
        for (BlockPos pos : BlockPos.betweenClosed(target.offset(-SPRAY_RADIUS, -1, -SPRAY_RADIUS), target.offset(SPRAY_RADIUS, 2, SPRAY_RADIUS))) {
            if (level.getBlockState(pos).is(BlockTags.FIRE)) {
                level.removeBlock(pos, false);
                level.levelEvent(null, 1009, pos, 0); // the hiss of a fire going out
            }
        }
        for (LivingEntity wet : level.getEntitiesOfClass(LivingEntity.class, new AABB(target).inflate(SPRAY_RADIUS))) {
            wet.clearFire();
        }
        return true;
    }

    /** A tick's worth of spray, from the end of its trunk in an arc to {@code to}. */
    void sprinkle(ServerLevel level, Vec3 to) {
        Vec3 trunk = position().add(getForward().multiply(1.0, 0.0, 1.0).normalize().scale(2.0)).add(0.0, getBbHeight() * 0.75, 0.0);
        for (int i = 0; i < 6; i++) {
            double along = random.nextDouble();
            Vec3 drop = trunk.lerp(to, along).add(0.0, Mth.sin((float) (along * Mth.PI)) * 1.4, 0.0);
            level.sendParticles(ParticleTypes.FALLING_WATER, drop.x, drop.y, drop.z, 1, 0.15 + along * 0.4, 0.1, 0.15 + along * 0.4, 0.0);
        }
        level.sendParticles(ParticleTypes.SPLASH, to.x, to.y + 0.2, to.z, 6, 1.0, 0.1, 1.0, 0.0);
    }

    // --- Gardens

    /** Whether it's out after melons and the like (see {@link ElephantRaidGoal}): wild, grown, and not full yet. */
    public boolean raids() {
        return Savanna.elephantRaids() && isWild() && !isBaby() && !isFleeing() && !isSeenOff() && getTarget() == null
                && treatsLeft() > 0 && (!(level() instanceof ServerLevel level) || EventHooks.canEntityGrief(level, this));
    }

    /** How many more it'll eat today. */
    public int treatsLeft() {
        return Bears.dayOf(level()) == treatDay ? Math.max(0, APPETITE - treatsToday) : APPETITE;
    }

    /** It eats the melon, pumpkin, cane or ripe crop at {@code pos}. A crop is left to grow again. Returns whether there was one. */
    public boolean eatTreat(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!Savanna.isTreat(level, pos, state)) {
            return false;
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 24,
                0.3, 0.3, 0.3, 0.0);
        if (state.getBlock() instanceof CropBlock crop) {
            level.setBlock(pos, crop.getStateForAge(0), Block.UPDATE_CLIENTS);
        } else {
            level.removeBlock(pos, false);
        }
        level.gameEvent(GameEvent.BLOCK_DESTROY, pos, GameEvent.Context.of(this, state));
        playSound(SoundEvents.GENERIC_EAT, 1.2F, 0.6F);
        long day = Bears.dayOf(level);
        if (day != treatDay) {
            treatDay = day;
            treatsToday = 0;
        }
        treatsToday++;
        heal(4.0F);
        return true;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            if (sprayTicks > 0) {
                sprayTicks--;
            }
        } else if (horizontalCollision && !isBaby() && level() instanceof ServerLevel level && EventHooks.canEntityGrief(level, this)) {
            pushThroughLeaves(level);
        }
    }

    /** It breaks the leaves it's up against. Returns how many. */
    public int pushThroughLeaves(ServerLevel level) {
        int broken = 0;
        AABB box = getBoundingBox().inflate(0.3, 0.0, 0.3);
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ),
                BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            if (level.getBlockState(pos).getBlock() instanceof LeavesBlock && level.destroyBlock(pos.immutable(), true, this)) {
                broken++;
            }
        }
        return broken;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == SPRAY_EVENT) {
            sprayTicks = SPRAY_TIME;
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** How far up its trunk is, spraying, 0 to 1. Client side. */
    public float getSpray(float partialTick) {
        if (sprayTicks <= 0) {
            return 0.0F;
        }
        float t = sprayTicks - partialTick;
        return Mth.clamp(Math.min(t, SPRAY_TIME - t) / 6.0F, 0.0F, 1.0F);
    }

    // --- The rest

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return Savanna.ELEPHANT_RUMBLE.get();
    }

    @Override
    protected SoundEvent getWarningSound() {
        return Savanna.ELEPHANT_TRUMPET.get();
    }

    @Override
    protected SoundEvent getAlarmSound() {
        return Savanna.ELEPHANT_TRUMPET.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Savanna.ELEPHANT_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Savanna.ELEPHANT_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.RAVAGER_STEP, 0.12F, 0.8F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Water", water);
        if (treatDay != Long.MIN_VALUE) {
            tag.putLong("TreatDay", treatDay);
            tag.putInt("TreatsToday", treatsToday);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setWater(tag.getInt("Water"));
        treatDay = tag.contains("TreatDay") ? tag.getLong("TreatDay") : Long.MIN_VALUE;
        treatsToday = tag.getInt("TreatsToday");
    }

    // --- Goals

    /** It runs at whoever it's angry with, and tosses them. */
    private final class TrampleGoal extends MeleeAttackGoal {
        TrampleGoal() {
            super(ElephantEntity.this, 1.5, true);
        }

        @Override
        public boolean canUse() {
            return charges() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return charges() && super.canContinueToUse();
        }
    }

    /** With water in its trunk, it showers itself, and then looks round for something else that could do with some. */
    private final class SprayGoal extends Goal {
        @Nullable
        private BlockPos target;
        private boolean shower;
        private int nextLook;
        private int ticks;
        private int spraying;

        SprayGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (water <= 0 || getTarget() != null || --nextLook > 0 || !(level() instanceof ServerLevel level)) {
                return false;
            }
            nextLook = reducedTickDelay(60);
            target = findThirstyGround(level);
            shower = target == null && water == TRUNKFULS;
            if (shower) {
                target = blockPosition();
            }
            return target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return target != null && ticks < 300 && getTarget() == null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            spraying = 0;
        }

        @Override
        public void tick() {
            if (target == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            Vec3 at = shower ? position().add(0.0, getBbHeight(), 0.0) : Vec3.atCenterOf(target);
            if (!shower) {
                getLookControl().setLookAt(at.x, at.y, at.z, 30.0F, 30.0F);
                if (spraying == 0 && distanceToSqr(at) > SPRAY_REACH * SPRAY_REACH) {
                    if (ticks % 20 == 1) {
                        getNavigation().moveTo(at.x, at.y, at.z, 1.0);
                    }
                    return;
                }
                setYBodyRot(yHeadRot);
            }
            getNavigation().stop();
            if (spraying++ == 0) {
                level.broadcastEntityEvent(ElephantEntity.this, SPRAY_EVENT);
                playSound(Savanna.ELEPHANT_SPRAY.get(), 1.0F, getVoicePitch());
            }
            if (spraying > 5) {
                sprinkle(level, at);
            }
            if (spraying >= SPRAY_TIME) {
                spray(level, target);
                target = null;
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
            target = null;
        }
    }
}
