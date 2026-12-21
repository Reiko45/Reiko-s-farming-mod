package io.github.reiko45.reikosfarming.critter;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FastColor;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.EffectCure;
import net.neoforged.neoforge.common.EffectCures;

/**
 * Skunked: a skunk's spray, and its smell, which hangs about whoever it hit for {@code skunkSmellTime} seconds.
 *
 * <ul>
 *   <li>Farm animals near anyone who smells of it keep away from them: those within {@value #STINK_RANGE} blocks move off.</li>
 *   <li>Villagers won't trade with a player who smells of skunk (see {@link NightCritters}).</li>
 *   <li>Milk does nothing for it. A {@link SkunkWashItem Skunk Wash} takes it straight off, and a swim wears it off three
 *       times as fast.</li>
 * </ul>
 *
 * <p>{@link #spray} is the spray itself: a stinging cloud that makes eyes water (Nausea) and drenches all in its way.
 */
public class SkunkedEffect extends MobEffect {
    /** A sickly yellow-green. */
    public static final int COLOR = 0xB9C25A;
    /** How far from someone who smells of skunk farm animals keep, in blocks. */
    public static final double STINK_RANGE = 6.0;
    /** How far an animal shies away from someone who smells of skunk. */
    public static final int SHY_DISTANCE = 10;
    /** How far a skunk's spray reaches, in blocks. */
    public static final double SPRAY_RANGE = 4.5;
    /** How wide the spray spreads, as the cosine of the angle off its line. */
    public static final double SPRAY_SPREAD = 0.55;
    /** How long a spray in the face makes eyes water (Nausea), in ticks. */
    public static final int NAUSEA_TIME = 140;
    /** How long the cloud a spray leaves hangs in the air, in ticks. */
    public static final int CLOUD_TIME = 120;

    public SkunkedEffect() {
        super(MobEffectCategory.HARMFUL, COLOR);
    }

    /** Milk doesn't touch it: only a Skunk Wash, a swim or time do. (A Totem of Undying still clears it.) */
    @Override
    public void fillEffectCures(Set<EffectCure> cures, MobEffectInstance effectInstance) {
        cures.add(EffectCures.PROTECTED_BY_TOTEM);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 20 == 0;
    }

    /** Once a second, the farm animals near it move off, away from the smell. */
    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level() instanceof ServerLevel level) {
            scareAnimals(level, entity);
        }
        return true;
    }

    /**
     * Sends the farm animals within {@value #STINK_RANGE} blocks of {@code smelly} away from it: not pets, or ones on a lead.
     * Returns the animals sent off.
     */
    public static List<Animal> scareAnimals(ServerLevel level, LivingEntity smelly) {
        AABB around = smelly.getBoundingBox().inflate(STINK_RANGE);
        List<Animal> scared = level.getEntitiesOfClass(Animal.class, around, animal -> animal != smelly && animal.isAlive()
                && !(animal instanceof NightCritter) && !animal.isLeashed() && !animal.isPassenger() && !animal.isVehicle()
                && !(animal instanceof OwnableEntity ownable && ownable.getOwnerUUID() != null) && !animal.hasEffect(NightCritters.SKUNKED));
        for (Animal animal : scared) {
            Vec3 away = LandRandomPos.getPosAway(animal, SHY_DISTANCE, 4, smelly.position());
            if (away == null) {
                // The random search can miss, even on open ground: then it just heads straight away.
                Vec3 off = animal.position().subtract(smelly.position()).multiply(1.0, 0.0, 1.0);
                away = animal.position().add(off.lengthSqr() < 1.0E-4 ? new Vec3(SHY_DISTANCE, 0.0, 0.0) : off.normalize().scale(SHY_DISTANCE));
            }
            animal.getNavigation().moveTo(away.x, away.y, away.z, 1.3);
        }
        return scared;
    }

    /** Whether {@code entity} smells of skunk. */
    public static boolean smellsOfSkunk(LivingEntity entity) {
        return entity.hasEffect(NightCritters.SKUNKED);
    }

    /** {@code entity} is drenched in skunk spray: it smells for {@code skunkSmellTime}, and a player's eyes water. */
    public static boolean drench(LivingEntity entity, @Nullable LivingEntity skunk) {
        if (!entity.isAlive() || entity instanceof SkunkEntity) {
            return false;
        }
        boolean took = entity.addEffect(new MobEffectInstance(NightCritters.SKUNKED, NightCritters.skunkSmellTime()), skunk);
        if (took && entity instanceof Player) {
            entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION, NAUSEA_TIME), skunk);
        }
        return took;
    }

    /** Washes the smell off {@code entity}. Returns whether it smelled. */
    public static boolean wash(LivingEntity entity) {
        return entity.removeEffect(NightCritters.SKUNKED);
    }

    /** Takes {@code ticks} more off the smell on {@code entity}, as a swim does. */
    public static void rinse(LivingEntity entity, int ticks) {
        MobEffectInstance smell = entity.getEffect(NightCritters.SKUNKED);
        if (smell == null || smell.isInfiniteDuration()) {
            return;
        }
        int left = smell.getDuration() - ticks;
        entity.removeEffect(NightCritters.SKUNKED);
        if (left > 0) {
            entity.addEffect(new MobEffectInstance(NightCritters.SKUNKED, left, smell.getAmplifier(), smell.isAmbient(), smell.isVisible(),
                    smell.showIcon()));
        }
    }

    /**
     * A skunk's spray, from {@code from} toward {@code toward}: it drenches everyone within {@value #SPRAY_RANGE} blocks in
     * its way (and {@code target}, if it's in reach), and leaves a cloud of the smell hanging there. {@code skunk} is the skunk
     * that sprayed, or null for one shut in a trap. Returns how many it drenched.
     */
    public static int spray(ServerLevel level, Vec3 from, Vec3 toward, @Nullable LivingEntity skunk, @Nullable LivingEntity target) {
        Vec3 line = toward.subtract(from);
        line = line.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, 1.0) : line.normalize();
        int drenched = 0;
        AABB reach = new AABB(from, from).inflate(SPRAY_RANGE);
        List<LivingEntity> near = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class, reach,
                entity -> entity != skunk && entity.isAlive()));
        if (target != null && target != skunk && target.isAlive() && !near.contains(target)) {
            near.add(target);
        }
        for (LivingEntity entity : near) {
            Vec3 to = entity.getBoundingBox().getCenter().subtract(from);
            double distance = to.length();
            boolean inLine = distance <= SPRAY_RANGE && (distance < 0.8 || to.normalize().dot(line) >= SPRAY_SPREAD);
            if ((inLine || entity == target && distance <= SPRAY_RANGE + 1.0) && drench(entity, skunk)) {
                drenched++;
            }
        }
        // The spray: a fine yellow-green mist all along its way.
        ColorParticleOption mist = ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, FastColor.ARGB32.opaque(COLOR));
        for (int i = 0; i < 24; i++) {
            double along = 0.3 + level.getRandom().nextDouble() * (SPRAY_RANGE - 0.5);
            Vec3 at = from.add(line.scale(along));
            level.sendParticles(mist, at.x, at.y, at.z, 1, 0.25 * along / 2.0, 0.2, 0.25 * along / 2.0, 0.0);
        }
        level.playSound(null, from.x, from.y, from.z, NightCritters.SKUNK_SPRAY.get(), SoundSource.NEUTRAL, 1.0F,
                0.9F + level.getRandom().nextFloat() * 0.2F);
        // And the smell hangs there a while, for anyone who walks into it.
        Vec3 middle = from.add(line.scale(SPRAY_RANGE * 0.5));
        AreaEffectCloud cloud = new AreaEffectCloud(level, middle.x, Math.floor(from.y - 0.4), middle.z);
        cloud.setOwner(skunk);
        cloud.setRadius(1.6F);
        cloud.setRadiusPerTick(-0.004F);
        cloud.setDuration(CLOUD_TIME);
        cloud.setWaitTime(0);
        cloud.addEffect(new MobEffectInstance(NightCritters.SKUNKED, NightCritters.skunkSmellTime()));
        level.addFreshEntity(cloud);
        return drenched;
    }
}
