package io.github.reiko45.reikosfarming.petcat;

import io.github.reiko45.reikosfarming.voice.Voices;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;

/**
 * A Siamese: slender, blue-eyed, and never short of something to say. Its points are where it's coolest: kittens are born cream all over
 * and darken as they grow, and one that lives somewhere cold goes darker still. When monsters come for you it yowls, and they glow so
 * that you can see them, walls or no walls.
 */
public class SiameseEntity extends PetCatEntity {
    /** How long what it yowls at glows, and how long it is before it yowls again, in ticks. */
    public static final int GLOW_TIME = 200;
    public static final int YOWL_EVERY = 400;
    /** Somewhere colder than this darkens its coat. */
    public static final float COLD = 0.3F;
    private static final List<String> COATS = List.of("seal_point", "blue_point", "chocolate_point");
    private static final EntityDataAccessor<Boolean> DATA_COLD = SynchedEntityData.defineId(SiameseEntity.class, EntityDataSerializers.BOOLEAN);

    private int quietFor;

    public SiameseEntity(EntityType<? extends SiameseEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createCatAttributes(10.0, 0.32, 3.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COLD, false);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    public String skin() {
        return isBaby() ? getCoat() + "_kitten" : isInTheCold() ? getCoat() + "_winter" : getCoat();
    }

    /** Whether it has gone dark with the cold. Works on the client too. */
    public boolean isInTheCold() {
        return entityData.get(DATA_COLD);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (tickCount % 100 == 1) {
            entityData.set(DATA_COLD, level.getBiome(blockPosition()).value().getBaseTemperature() < COLD);
        }
        if (quietFor > 0) {
            quietFor--;
        } else if (tickCount % 20 == 0 && isTame() && !isBaby()) {
            List<Mob> monsters = threats();
            if (!monsters.isEmpty()) {
                yowl(level, monsters);
            }
        }
    }

    /** The monsters near it that are after its owner, or near enough to be a worry. */
    public List<Mob> threats() {
        int radius = PetCats.siameseWarningRadius();
        LivingEntity owner = radius <= 0 ? null : ownerWithin(radius);
        if (owner == null) {
            return List.of();
        }
        return level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(radius, 8.0, radius), mob -> mob instanceof Enemy && mob.isAlive()
                && mob.getTarget() == owner);
    }

    /** Yowls the house down: every one of {@code monsters} glows. */
    public void yowl(ServerLevel level, List<Mob> monsters) {
        quietFor = YOWL_EVERY;
        playSound(Voices.SIAMESE_YOWL.get(), 1.6F, getVoicePitch());
        for (Mob monster : monsters) {
            monster.addEffect(new MobEffectInstance(MobEffects.GLOWING, GLOW_TIME), this);
        }
        getLookControl().setLookAt(monsters.getFirst());
        level.sendParticles(ParticleTypes.ANGRY_VILLAGER, getX(), getY() + getBbHeight() + 0.2, getZ(), 1, 0.0, 0.0, 0.0, 0.0);
    }

    /** It talks twice as much as any other cat, and louder. */
    @Override
    public int getAmbientSoundInterval() {
        return 60;
    }

    @Override
    protected float getSoundVolume() {
        return 1.2F;
    }

    @Override
    protected SoundEvent getMeowSound() {
        return Voices.SIAMESE_AMBIENT.get();
    }
}
