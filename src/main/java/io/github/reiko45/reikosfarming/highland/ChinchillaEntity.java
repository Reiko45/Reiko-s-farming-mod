package io.github.reiko45.reikosfarming.highland;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.critter.NightCritter;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A chinchilla: a round ball of the thickest fur there is, with great round ears, long whiskers and a bushy tail. See {@link Highlands}.
 *
 * <ul>
 *   <li>It sleeps the day away among the stones and comes out at night, bounding about.</li>
 *   <li>Grabbed at, it leaves whoever did it with nothing but a tuft of its fur, and is off ({@code chinchillasSlipFur}). It can't do it
 *       again till that's grown back ({@code chinchillaFurTime}).</li>
 *   <li>It'd never get such fur clean with water: it rolls in dust ({@link DustBathGoal}). One that trusts you can be brushed for
 *       Chinchilla Fur, and gives more after a bath.</li>
 * </ul>
 */
public class ChinchillaEntity extends NightCritter {
    /** How long after a bath its fur's at its best, in ticks. */
    public static final int CLEAN_TIME = 24000;
    /** How long it runs when it has slipped somebody's grasp, in ticks. */
    private static final int SLIP_TIME = 160;
    private static final List<String> COATS = List.of("grey", "beige", "ebony", "white");
    private static final byte WON_OVER = 7;
    private static final byte STILL_WARY = 6;
    private static final EntityDataAccessor<Boolean> DATA_FURRY = SynchedEntityData.defineId(ChinchillaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_BATHING = SynchedEntityData.defineId(ChinchillaEntity.class, EntityDataSerializers.BOOLEAN);

    private boolean trusting;
    /** Ticks till its fur has grown back. */
    private int furTime;
    /** How often it has slipped somebody's grasp. Not saved. */
    private int slips;

    public ChinchillaEntity(EntityType<? extends ChinchillaEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 5.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.SAFE_FALL_DISTANCE, 8.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void addOwnGoals(GoalSelector goals) {
        goals.addGoal(5, new DustBathGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FURRY, true);
        builder.define(DATA_BATHING, false);
    }

    @Override
    public List<String> variantNames() {
        return COATS;
    }

    /** Grey, in the wild, but for one in a hundred. The other coats come of keeping them. */
    @Override
    protected int wildVariant(RandomSource random) {
        return random.nextInt(100) == 0 ? 1 + random.nextInt(3) : 0;
    }

    /** Now and then one's born in a coat neither of its parents has. */
    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        AgeableMob young = super.getBreedOffspring(level, otherParent);
        if (young instanceof ChinchillaEntity kit) {
            kit.setTrusting(true);
            if (random.nextInt(6) == 0) {
                kit.setVariant(random.nextInt(COATS.size()));
            }
        }
        return young;
    }

    // --- Trust

    public boolean isTrusting() {
        return trusting;
    }

    public void setTrusting(boolean trusting) {
        this.trusting = trusting;
    }

    /** People don't frighten one that knows them. */
    @Override
    public boolean isThreat(LivingEntity entity, double range) {
        return !(trusting && entity instanceof Player) && super.isThreat(entity, range);
    }

    /** It beds down among stones as gladly as under a bush. */
    @Override
    public boolean isCover(BlockPos pos) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockState beside = level().getBlockState(pos.relative(side));
            if (beside.is(BlockTags.BASE_STONE_OVERWORLD) || beside.is(net.neoforged.neoforge.common.Tags.Blocks.COBBLESTONES)) {
                return true;
            }
        }
        return super.isCover(pos);
    }

    @Override
    public boolean isBait(ItemStack stack) {
        return isFood(stack);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Highlands.CHINCHILLA_FOOD);
    }

    // --- Its fur

    /** Whether it has all its fur. Works on the client too. */
    public boolean isFurry() {
        return entityData.get(DATA_FURRY);
    }

    public void setFurry(boolean furry) {
        entityData.set(DATA_FURRY, furry);
        furTime = furry ? 0 : Highlands.chinchillaFurTime();
    }

    /** Whether it's rolling in a dust bath. Works on the client too. */
    public boolean isBathing() {
        return entityData.get(DATA_BATHING);
    }

    void setBathing(boolean bathing) {
        entityData.set(DATA_BATHING, bathing);
    }

    /** Whether it has had a bath lately. */
    public boolean isClean() {
        return Highlands.bathedWithin(this, CLEAN_TIME);
    }

    public int slips() {
        return slips;
    }

    private void leaveFur(@Nullable Player by, int count) {
        ItemStack fur = new ItemStack(Highlands.CHINCHILLA_FUR.get(), count);
        setFurry(false);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, fur), getX(), getY(0.5), getZ(), 8, 0.15, 0.1, 0.15, 0.04);
        }
        if (by != null) {
            FarmLedger.recordGoods(this, by, fur);
        }
        spawnAtLocation(fur, 0.2F);
    }

    /** Whoever strikes at it is left holding a tuft of fur, and it's gone. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide() && source.getEntity() instanceof LivingEntity attacker && attacker != this && !isBaby() && isFurry() && isAlive()
                && !isInvulnerableTo(source) && Highlands.chinchillasSlipFur()) {
            slips++;
            trusting = trusting && !(attacker instanceof Player);
            leaveFur(null, 1);
            playSound(Highlands.CHINCHILLA_BARK.get(), 0.9F, getVoicePitch());
            startle(attacker, SLIP_TIME);
            spring(position().subtract(attacker.position()));
            return false;
        }
        return super.hurt(source, amount);
    }

    /** It goes off like a spring, away in the direction {@code away}. */
    private void spring(Vec3 away) {
        Vec3 flat = away.multiply(1.0, 0.0, 1.0);
        Vec3 off = flat.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0.0F, getYRot()) : flat.normalize();
        setDeltaMovement(off.x * 0.45, 0.45, off.z * 0.45);
        hasImpulse = true;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean client = level().isClientSide();
        if (stack.is(AnimalCare.BRUSHES) && !isBaby()) {
            if (!client) {
                if (trusting && isFurry()) {
                    leaveFur(player, isClean() ? 2 : 1);
                    playSound(SoundEvents.BRUSH_GENERIC, 0.8F, 1.3F);
                    stack.hurtAndBreak(1, player, getSlotForHand(hand));
                } else {
                    player.displayClientMessage(net.minecraft.network.chat.Component.translatable("entity.reikosfarming.chinchilla."
                            + (trusting ? "thin" : "wary")), true);
                }
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (!trusting && isFood(stack)) {
            if (!client) {
                setAsleep(false);
                usePlayerItem(player, hand, stack);
                boolean won = random.nextInt(3) == 0;
                if (won) {
                    trusting = true;
                    setPersistenceRequired();
                }
                playSound(SoundEvents.RABBIT_AMBIENT, 0.7F, 1.2F);
                level().broadcastEntityEvent(this, won ? WON_OVER : STILL_WARY);
            }
            return InteractionResult.sidedSuccess(client);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == WON_OVER || id == STILL_WARY) {
            for (int i = 0; i < 6; i++) {
                level().addParticle(id == WON_OVER ? ParticleTypes.HEART : ParticleTypes.SMOKE, getRandomX(0.9), getRandomY() + 0.2, getRandomZ(0.9),
                        random.nextGaussian() * 0.02, random.nextGaussian() * 0.02, random.nextGaussian() * 0.02);
            }
        } else {
            super.handleEntityEvent(id);
        }
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        if (!isFurry() && !isBaby() && --furTime <= 0) {
            setFurry(true);
        }
        // It doesn't run, it bounds: high, and twice as high with something after it.
        if (onGround() && !isInWater() && !isAsleep() && !getNavigation().isDone() && random.nextInt(isFleeing() ? 5 : 30) == 0) {
            Vec3 way = Vec3.directionFromRotation(0.0F, getYRot());
            double push = isFleeing() ? 0.32 : 0.16;
            setDeltaMovement(getDeltaMovement().add(way.x * push, 0.0, way.z * push).with(Direction.Axis.Y, isFleeing() ? 0.46 : 0.32));
            hasImpulse = true;
        }
    }

    /** How far it is into the air, for how it holds itself: 1 on the way up, -1 on the way down. Client side. */
    public float bound() {
        return onGround() ? 0.0F : (float) Mth.clamp(getDeltaMovement().y * 3.0, -1.0, 1.0);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return super.causeFallDamage(fallDistance, multiplier * 0.5F, source);
    }

    // --- The rest

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() ? null : Highlands.CHINCHILLA_CHIRP.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Highlands.CHINCHILLA_BARK.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Highlands.CHINCHILLA_BARK.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.5F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.03F, 1.5F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Trusting", trusting);
        tag.putBoolean("Furry", isFurry());
        tag.putInt("FurTime", furTime);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        trusting = tag.getBoolean("Trusting");
        if (tag.contains("Furry")) {
            setFurry(tag.getBoolean("Furry"));
            furTime = tag.getInt("FurTime");
        }
    }
}
