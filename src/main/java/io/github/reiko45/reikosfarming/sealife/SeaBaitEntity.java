package io.github.reiko45.reikosfarming.sealife;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * A handful of krill or chum drifting at the top of the water: a pink or red cloud that sea animals come and feed at. It's gone once
 * it's eaten up, or after {@value #LIFE} ticks. Out at sea it may draw one in from afar ({@link SeaLife#lure}).
 */
public class SeaBaitEntity extends Entity {
    /** How long it lasts, in ticks, from the last handful. */
    public static final int LIFE = 1800;
    /** Servings in a handful, and the most there can be in one place. */
    public static final int HANDFUL = 4;
    public static final int MOST = 24;
    /** How often it may draw something in, in ticks. */
    public static final int LURE_INTERVAL = 100;

    private static final EntityDataAccessor<Boolean> DATA_CHUM = SynchedEntityData.defineId(SeaBaitEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_SERVINGS = SynchedEntityData.defineId(SeaBaitEntity.class, EntityDataSerializers.INT);

    /** What the bait is. */
    public enum Kind {
        /** Krill: for humpbacks, manta rays and seahorses. */
        KRILL(0xF2836F),
        /** Chum: for sharks, orcas and sperm whales. */
        CHUM(0x8E1F1A);

        private final DustParticleOptions dust;

        Kind(int colour) {
            this.dust = new DustParticleOptions(new Vector3f((colour >> 16 & 0xFF) / 255.0F, (colour >> 8 & 0xFF) / 255.0F, (colour & 0xFF) / 255.0F), 1.1F);
        }
    }

    private int age;

    public SeaBaitEntity(EntityType<? extends SeaBaitEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** Scatters a handful of {@code kind} at {@code at}, the top of the water: into the cloud that's there, if there's one within 4 blocks. */
    public static SeaBaitEntity scatter(ServerLevel level, Vec3 at, Kind kind) {
        for (SeaBaitEntity near : level.getEntitiesOfClass(SeaBaitEntity.class, net.minecraft.world.phys.AABB.ofSize(at, 8.0, 4.0, 8.0),
                bait -> bait.isAlive() && bait.getKind() == kind)) {
            near.setServings(Math.min(MOST, near.getServings() + HANDFUL));
            near.age = 0;
            return near;
        }
        SeaBaitEntity bait = new SeaBaitEntity(SeaLife.BAIT.get(), level);
        bait.entityData.set(DATA_CHUM, kind == Kind.CHUM);
        bait.setServings(HANDFUL);
        bait.setPos(at);
        level.addFreshEntity(bait);
        return bait;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_CHUM, false);
        builder.define(DATA_SERVINGS, HANDFUL);
    }

    public Kind getKind() {
        return entityData.get(DATA_CHUM) ? Kind.CHUM : Kind.KRILL;
    }

    public int getServings() {
        return entityData.get(DATA_SERVINGS);
    }

    public void setServings(int servings) {
        entityData.set(DATA_SERVINGS, servings);
    }

    /** Something has a mouthful. With the last one it's gone. */
    public void takeServing() {
        if (level() instanceof ServerLevel level) {
            level.sendParticles(getKind().dust, getX(), getY(), getZ(), 12, 0.6, 0.1, 0.6, 0.0);
            level.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.1, getZ(), 10, 0.5, 0.05, 0.5, 0.05);
        }
        setServings(getServings() - 1);
        if (getServings() <= 0) {
            discard();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            double wide = 0.8 + Math.min(getServings(), 12) * 0.12;
            for (int i = 0; i < 1 + getServings() / 4; i++) {
                level().addParticle(getKind().dust, getX() + random.nextGaussian() * wide, getY() - random.nextDouble() * 0.5 + 0.08,
                        getZ() + random.nextGaussian() * wide, 0.0, 0.0, 0.0);
            }
            if (random.nextInt(4) == 0) {
                level().addParticle(ParticleTypes.FISHING, getX() + random.nextGaussian() * wide, getY() + 0.05, getZ() + random.nextGaussian() * wide,
                        0.0, 0.02, 0.0);
            }
            return;
        }
        if (++age > LIFE || !level().getFluidState(BlockPos.containing(getX(), getY() - 0.3, getZ())).is(net.minecraft.tags.FluidTags.WATER)) {
            discard();
            return;
        }
        if (age % LURE_INTERVAL == 0 && level() instanceof ServerLevel level && random.nextDouble() < SeaLife.lureChance()) {
            SeaLife.lure(level, this, random);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(DATA_CHUM, tag.getBoolean("Chum"));
        setServings(tag.getInt("Servings"));
        age = tag.getInt("BaitAge");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("Chum", getKind() == Kind.CHUM);
        tag.putInt("Servings", getServings());
        tag.putInt("BaitAge", age);
    }
}
