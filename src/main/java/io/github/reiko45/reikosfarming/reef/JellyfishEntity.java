package io.github.reiko45.reikosfarming.reef;

import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Bucketable;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.Vec3;

/**
 * A jellyfish: a bell that opens and shuts, and what trails after it (see {@link ReefLife}). It drifts up and down through the sea on its
 * own time, in blooms of its own {@link Kind}, and glows at night. Whoever swims into it is stung ({@code jellyfishSting}). Scoop it up
 * in a Bucket, and it'll live in a {@link JellyfishLampBlock Jellyfish Lamp}.
 */
public class JellyfishEntity extends WaterAnimal implements Bucketable {
    private static final EntityDataAccessor<Byte> DATA_KIND = SynchedEntityData.defineId(JellyfishEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_FROM_BUCKET = SynchedEntityData.defineId(JellyfishEntity.class, EntityDataSerializers.BOOLEAN);
    private static final byte EVENT_PULSE = 91;

    /** How long one beat of its bell takes, in ticks, and the least and the most time between two. */
    public static final int PULSE_TIME = 18;
    public static final int PULSE_REST = 22;
    /** How often one jellyfish stings, in ticks. */
    public static final int STING_REST = 20;

    /** A kind of jellyfish: how big it is, against a middling one, and what its sting does. */
    public enum Kind implements StringRepresentable {
        /** Clear as glass, with four rings in it like a clover. You'd hardly feel it. */
        MOON(0.85F, 0.0F, 0),
        /** Golden, with long frilled arms. */
        SEA_NETTLE(1.0F, 1.0F, 80),
        /** Round and blue, with a bunch of clubs for arms. */
        BLUE_BLUBBER(0.8F, 1.0F, 0),
        /** The biggest there is, with a mane of red tentacles. */
        LIONS_MANE(1.7F, 3.0F, 160),
        /** Small and clear, with a ring of green lights: the brightest of them. */
        CRYSTAL(0.6F, 0.0F, 0);

        private static final Kind[] VALUES = values();

        private final float size;
        private final float sting;
        private final int poison;

        Kind(float size, float sting, int poison) {
            this.size = size;
            this.sting = sting;
            this.poison = poison;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        public float size() {
            return size;
        }

        /** Damage it does. */
        public float sting() {
            return sting;
        }

        public static Kind byId(int id) {
            return id >= 0 && id < VALUES.length ? VALUES[id] : MOON;
        }

        public static Kind byName(String name) {
            for (Kind kind : VALUES) {
                if (kind.getSerializedName().equals(name)) {
                    return kind;
                }
            }
            return MOON;
        }

        /** The ones that live in {@code biome}: golden and blue ones where it's warm, the red ones where it's cold, moon jellies anywhere. */
        static Kind wild(Holder<Biome> biome, RandomSource random) {
            int pick = random.nextInt(10);
            if (biome.is(ReefLife.COLD_WATERS)) {
                return pick < 4 ? LIONS_MANE : pick < 7 ? CRYSTAL : MOON;
            }
            if (biome.is(ReefLife.WARM_WATERS)) {
                return pick < 4 ? BLUE_BLUBBER : pick < 7 ? SEA_NETTLE : MOON;
            }
            return pick < 5 ? MOON : pick < 8 ? SEA_NETTLE : CRYSTAL;
        }
    }

    /** Ticks till the next beat, which way it's drifting, and whether it's on its way up. */
    private int pulseIn = 10;
    private float heading;
    private boolean rising = true;
    private int stingIn;
    /** Not saved. */
    private int stings;

    /** Client side: ticks into this beat, or past its end. */
    private int pulseTicks = PULSE_TIME;

    public JellyfishEntity(EntityType<? extends JellyfishEntity> type, Level level) {
        super(type, level);
        heading = random.nextFloat() * Mth.TWO_PI;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 4.0).add(Attributes.MOVEMENT_SPEED, 0.05);
    }

    /** In the top of the sea, with a few blocks of water under it. */
    public static boolean checkJellyfishSpawnRules(EntityType<JellyfishEntity> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return pos.getY() <= level.getSeaLevel() && pos.getY() >= level.getSeaLevel() - 20 && Shores.isWater(level, pos) && Shores.isWater(level, pos.above())
                && Shores.isWater(level, pos.below(2));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, (byte) 0);
        builder.define(DATA_FROM_BUCKET, false);
    }

    // --- What it is

    public Kind getKind() {
        return Kind.byId(entityData.get(DATA_KIND));
    }

    public void setKind(Kind kind) {
        entityData.set(DATA_KIND, (byte) kind.ordinal());
        var scale = getAttribute(Attributes.SCALE);
        if (scale != null) {
            scale.setBaseValue(kind.size());
        }
    }

    public int stings() {
        return stings;
    }

    /** How far through a beat its bell is, from 0 to 1; 1 is at rest. Client side. */
    public float getPulse(float partialTick) {
        return Mth.clamp((pulseTicks + partialTick) / PULSE_TIME, 0.0F, 1.0F);
    }

    /** Whether its lights show: at night, and down in the dark. */
    public boolean isGlowing() {
        return level().getMaxLocalRawBrightness(blockPosition(), level().getSkyDarken()) < 8 || level().getDayTime() % 24000L > 12500L;
    }

    // --- Drifting

    @Override
    public void handleEntityEvent(byte id) {
        if (id == EVENT_PULSE) {
            pulseTicks = 0;
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            if (pulseTicks < PULSE_TIME) {
                pulseTicks++;
            }
            return;
        }
        if (stingIn > 0) {
            stingIn--;
        }
        if (isInWater()) {
            drift();
            if (stingIn <= 0 && ReefLife.jellyfishSting()) {
                for (LivingEntity one : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.12), this::stingable)) {
                    sting(one);
                }
            }
        }
    }

    private void drift() {
        if (--pulseIn > 0) {
            return;
        }
        pulseIn = PULSE_TIME + random.nextInt(PULSE_REST);
        heading += (random.nextFloat() - 0.5F) * 0.9F;
        double top = io.github.reiko45.reikosfarming.sealife.SeaAnimal.surfaceOver(level(), blockPosition());
        if (rising && getY() + getBbHeight() > top - 0.7 || !rising && !Shores.isWater(level(), blockPosition().below(2))) {
            rising = !rising;
        } else if (random.nextInt(14) == 0) {
            rising = !rising;
        }
        double up = rising ? 0.11 : 0.025;
        setDeltaMovement(getDeltaMovement().add(Mth.cos(heading) * 0.03, up, Mth.sin(heading) * 0.03));
        level().broadcastEntityEvent(this, EVENT_PULSE);
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (!isInWater()) {
            super.travel(travelVector);
            return;
        }
        if (isControlledByLocalInstance()) {
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.92).add(0.0, -0.0018, 0.0));
        }
    }

    // --- Stinging

    private boolean stingable(LivingEntity one) {
        return one.isAlive() && !(one instanceof WaterAnimal) && !one.getType().is(ReefLife.STING_PROOF) && !(one instanceof Player player && (player.isCreative() || player.isSpectator()));
    }

    /** It stings {@code swimmer}: hard or hardly at all, by its kind. */
    public void sting(LivingEntity swimmer) {
        stingIn = STING_REST;
        stings++;
        Kind kind = getKind();
        if (kind.sting > 0.0F) {
            swimmer.hurt(damageSources().mobAttack(this), kind.sting);
        }
        if (kind.poison > 0) {
            swimmer.addEffect(new MobEffectInstance(MobEffects.POISON, kind.poison), this);
        } else {
            swimmer.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40), this);
        }
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, swimmer.getX(), swimmer.getY(0.4), swimmer.getZ(), 5, 0.2, 0.3, 0.2, 0.02);
        }
        playSound(ReefLife.JELLYFISH_STING.get(), 0.7F, 1.0F);
    }

    // --- Buckets

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        return Bucketable.bucketMobPickup(player, hand, this).orElseGet(() -> super.mobInteract(player, hand));
    }

    @Override
    public boolean fromBucket() {
        return entityData.get(DATA_FROM_BUCKET);
    }

    @Override
    public void setFromBucket(boolean fromBucket) {
        entityData.set(DATA_FROM_BUCKET, fromBucket);
    }

    @Override
    public void saveToBucketTag(ItemStack stack) {
        Bucketable.saveDefaultDataToBucketTag(this, stack);
        CustomData.update(DataComponents.BUCKET_ENTITY_DATA, stack, tag -> tag.putString("Kind", getKind().getSerializedName()));
    }

    @Override
    public void loadFromBucketTag(CompoundTag tag) {
        Bucketable.loadDefaultDataFromBucketTag(this, tag);
        if (tag.contains("Kind")) {
            setKind(Kind.byName(tag.getString("Kind")));
        }
    }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(ReefLife.JELLYFISH_BUCKET.get());
    }

    @Override
    public SoundEvent getPickupSound() {
        return SoundEvents.BUCKET_FILL_FISH;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return super.requiresCustomPersistence() || fromBucket();
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return !fromBucket() && !hasCustomName();
    }

    /** A bloom is all of one kind. */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        BloomData bloom = groupData instanceof BloomData data ? data : new BloomData(Kind.wild(level.getBiome(blockPosition()), level.getRandom()));
        if (spawnType != MobSpawnType.BUCKET) {
            setKind(bloom.kind());
        }
        return super.finalizeSpawn(level, difficulty, spawnType, bloom);
    }

    record BloomData(Kind kind) implements SpawnGroupData {
    }

    // --- Sounds

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SLIME_HURT_SMALL;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SLIME_DEATH_SMALL;
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", getKind().getSerializedName());
        tag.putBoolean("FromBucket", fromBucket());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(Kind.byName(tag.getString("Kind")));
        setFromBucket(tag.getBoolean("FromBucket"));
    }
}
