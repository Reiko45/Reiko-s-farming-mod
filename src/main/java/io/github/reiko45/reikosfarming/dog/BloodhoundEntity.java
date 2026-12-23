package io.github.reiko45.reikosfarming.dog;

import io.github.reiko45.reikosfarming.critter.NightCritter;
import io.github.reiko45.reikosfarming.voice.Voices;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * A Bloodhound: a big, sad-eyed hound with ears that drag on the ground, and the best nose there is.
 *
 * <ul>
 *   <li>Give your own a sniff of something, and it'll lead you to the animal it came from: a {@link ScentRagItem Scent Rag} takes it to the
 *       very one you rubbed it on; wool, a feather, a hide and the like ({@link WorkingDogs#SCENTS}) to the nearest of the kind. It can
 *       follow a trail {@code bloodhoundRange} blocks, or half that in the rain.</li>
 *   <li>It goes nose to the ground, and stops and looks back for you if you fall {@value #LEAD} blocks behind. When it's there it throws up
 *       its head and bays, and the animal shows up, even through walls, for {@code bloodhoundGlowTime} ticks.</li>
 *   <li>Told to work, it noses out raiders ({@link WorkingDogs#BLOODHOUND_ROUTS}) round its spot, fast asleep under a bush though they may
 *       be, and sends them packing.</li>
 * </ul>
 */
public class BloodhoundEntity extends FarmDogEntity {
    /** How far ahead of its owner it goes on a trail. */
    public static final double LEAD = 10.0;
    /** How near it gets to what it's after. */
    public static final double FOUND_RANGE = 5.0;
    /** How long it keeps at it without getting any nearer, and how long it waits for its owner, in ticks. */
    public static final int STUCK_TIME = 400;
    public static final int WAIT_TIME = 1200;
    /** How long it bays, in ticks. */
    public static final int BAY_TIME = 40;
    /** How far on its next stretch of the way goes, when it's a long one. */
    private static final int STRETCH = 14;
    private static final byte BAY_EVENT = 122;
    private static final List<DogCoat> COATS = List.of(DogCoat.BLACK_AND_TAN, DogCoat.LIVER_AND_TAN, DogCoat.RED);
    private static final EntityDataAccessor<Boolean> DATA_TRAIL = SynchedEntityData.defineId(BloodhoundEntity.class, EntityDataSerializers.BOOLEAN);

    /** What it's following: one animal, or any of some kinds; and which one it has settled on. */
    @Nullable
    private UUID wanted;
    private List<EntityType<?>> wantedKinds = List.of();
    /** How many it has found. */
    private int found;
    /** Ticks left of a bay. */
    private int bayTicks;

    public BloodhoundEntity(EntityType<? extends BloodhoundEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.29)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void addWorkGoals() {
        goalSelector.addGoal(3, new TrackGoal());
        goalSelector.addGoal(3, new SeeOffGoal(this, this::findRaider, raider -> {
            bay();
            ignore(raider, 600);
        }));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TRAIL, false);
    }

    @Override
    public List<DogCoat> coats() {
        return COATS;
    }

    @Override
    protected DogCoat randomCoat(RandomSource random) {
        int roll = random.nextInt(10);
        return roll < 5 ? DogCoat.BLACK_AND_TAN : roll < 8 ? DogCoat.RED : DogCoat.LIVER_AND_TAN;
    }

    @Override
    protected String workMessageKey() {
        return "dog.reikosfarming.mode.work.bloodhound";
    }

    // --- Scents

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (isTame() && isOwnedBy(player) && !isBaby() && !isFood(held)) {
            Scent scent = ScentRagItem.scentOn(held);
            ScentOf kinds = scent == null ? held.getItemHolder().getData(WorkingDogs.SCENTS) : null;
            if (scent != null || kinds != null) {
                if (!level().isClientSide()) {
                    playSound(Voices.DOG_SNIFF.get(), 1.0F, 0.95F);
                    LivingEntity animal = scent != null ? track(scent) : track(kinds);
                    Component what = scent != null ? scent.describe() : kinds.animals().getFirst().getDescription();
                    player.displayClientMessage(animal == null ? Component.translatable("dog.reikosfarming.trail.none", getDisplayName(), what)
                            : Component.translatable("dog.reikosfarming.trail.start", getDisplayName(), animal.getDisplayName()), true);
                }
                return InteractionResult.sidedSuccess(level().isClientSide());
            }
        }
        return super.mobInteract(player, hand);
    }

    /** How far it can follow a trail just now. The rain washes it thin. */
    public int trackingRange() {
        int range = WorkingDogs.bloodhoundRange();
        return level().isRainingAt(blockPosition().above()) ? range / 2 : range;
    }

    /** It takes up the trail of the animal {@code scent} came off, if it's in range. Returns the animal, or null. */
    @Nullable
    public LivingEntity track(Scent scent) {
        return follow(scent.animal(), List.of(scent.kind()));
    }

    /** It takes up the trail of the nearest animal of {@code kinds}. Returns it, or null if there's none in range. */
    @Nullable
    public LivingEntity track(ScentOf kinds) {
        LivingEntity nearest = nearest(kinds.animals());
        return nearest == null ? null : follow(nearest.getUUID(), kinds.animals());
    }

    @Nullable
    private LivingEntity follow(UUID animal, List<EntityType<?>> kinds) {
        if (isBaby() || isLeashed() || !(level() instanceof ServerLevel level) || !(level.getEntity(animal) instanceof LivingEntity quarry)
                || !canSmell(quarry)) {
            return null;
        }
        if (getMode() != Mode.WORK && getMode() != Mode.FOLLOW) {
            setMode(Mode.FOLLOW);
        }
        wanted = animal;
        wantedKinds = List.copyOf(kinds);
        entityData.set(DATA_TRAIL, true);
        return quarry;
    }

    private boolean canSmell(LivingEntity animal) {
        double range = trackingRange();
        return animal != this && animal.isAlive() && !animal.isRemoved() && animal.level() == level() && distanceToSqr(animal) <= range * range;
    }

    @Nullable
    private LivingEntity nearest(List<EntityType<?>> kinds) {
        double range = trackingRange();
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range, 64.0, range),
                        animal -> kinds.contains(animal.getType()) && canSmell(animal))
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** What it's after just now, if it's still about, or null. */
    @Nullable
    public LivingEntity quarry() {
        return wanted != null && level() instanceof ServerLevel level && level.getEntity(wanted) instanceof LivingEntity animal && animal.isAlive() ? animal : null;
    }

    /** Whether it's on the trail of something. Works on the client too. */
    public boolean isOnTrail() {
        return entityData.get(DATA_TRAIL);
    }

    /** It leaves the trail it's on. */
    public void leaveTrail() {
        wanted = null;
        wantedKinds = List.of();
        entityData.set(DATA_TRAIL, false);
    }

    /** It's there: it bays, and {@code animal} shows up plainly. */
    public void find(LivingEntity animal) {
        found++;
        bay();
        animal.addEffect(new MobEffectInstance(MobEffects.GLOWING, WorkingDogs.bloodhoundGlowTime(), 0, false, false));
        tell(Component.translatable("dog.reikosfarming.trail.found", getDisplayName(), animal.getDisplayName()));
        leaveTrail();
    }

    private void tell(Component message) {
        if (getOwner() instanceof Player owner) {
            owner.displayClientMessage(message, true);
        }
    }

    /** How many it has found. */
    public int found() {
        return found;
    }

    /** It throws up its head and bays. */
    public void bay() {
        playSound(WorkingDogs.BAY.get(), 2.5F, 0.95F + random.nextFloat() * 0.1F);
        bayTicks = BAY_TIME;
        level().broadcastEntityEvent(this, BAY_EVENT);
    }

    /** How far up its head is, baying, 0 to 1. Client side. */
    public float getBay(float partialTick) {
        float t = bayTicks - partialTick;
        return bayTicks <= 0 ? 0.0F : Mth.clamp(Math.min(t, BAY_TIME - t) / 6.0F, 0.0F, 1.0F);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == BAY_EVENT) {
            bayTicks = BAY_TIME;
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (bayTicks > 0) {
            bayTicks--;
        }
        if (!level().isClientSide() && isOnTrail() && (isLeashed() || isOrderedToSit() || getMode() == Mode.HOME)) {
            leaveTrail(); // called off
        }
    }

    // --- At work

    /** The nearest raider in its field, awake or asleep, or null. */
    @Nullable
    public Mob findRaider() {
        return isOnTrail() ? null : level().getEntitiesOfClass(Mob.class, field(), mob -> mob.getType().is(WorkingDogs.BLOODHOUND_ROUTS)
                        && WorkingDogs.isStranger(mob) && !isIgnored(mob) && !(mob instanceof NightCritter critter && critter.isFleeing()))
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    @Override
    public Component status() {
        LivingEntity quarry = quarry();
        return isOnTrail() && quarry != null
                ? Component.translatable("dog.reikosfarming.status.trail", getDisplayName(), quarry.getDisplayName(), Math.round(distanceTo(quarry)))
                : super.status();
    }

    @Override
    protected Component workStatus() {
        return Component.translatable("dog.reikosfarming.status.bloodhound", getDisplayName(), fieldRadius());
    }

    // --- The rest

    @Override
    protected SoundEvent getBarkSound() {
        return WorkingDogs.GUARDIAN_BARK.get();
    }

    @Override
    protected float pitchScale() {
        return 0.95F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isOnTrail() ? Voices.DOG_SNIFF.get() : super.getAmbientSound();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Found", found);
        if (wanted != null) {
            tag.putUUID("Trail", wanted);
            ListTag kinds = new ListTag();
            wantedKinds.forEach(kind -> kinds.add(StringTag.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey(kind).toString())));
            tag.put("TrailKinds", kinds);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        found = tag.getInt("Found");
        leaveTrail();
        if (tag.hasUUID("Trail")) {
            wanted = tag.getUUID("Trail");
            wantedKinds = tag.getList("TrailKinds", Tag.TAG_STRING).stream().map(kind -> ResourceLocation.tryParse(kind.getAsString()))
                    .map(BuiltInRegistries.ENTITY_TYPE::getOptional).flatMap(Optional::stream).<EntityType<?>>map(kind -> kind).toList();
            entityData.set(DATA_TRAIL, true);
        }
    }

    // --- Goals

    /** Nose down, along the trail, with an eye out for its owner. */
    private final class TrackGoal extends Goal {
        private int ticks;
        private int waited;
        private double nearest;
        private int stuck;

        TrackGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return isOnTrail() && !isLeashed() && !isOrderedToSit();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            waited = 0;
            stuck = 0;
            nearest = Double.MAX_VALUE;
        }

        @Override
        public void tick() {
            LivingEntity quarry = quarry();
            if (quarry == null || !(level() instanceof ServerLevel level)) {
                giveUp();
                return;
            }
            ticks++;
            double distance = distanceTo(quarry);
            if (distance <= FOUND_RANGE + quarry.getBbWidth() * 0.5 && (hasLineOfSight(quarry) || distance <= 3.5)) {
                getNavigation().stop();
                getLookControl().setLookAt(quarry);
                find(quarry);
                return;
            }
            if (isWaiting()) {
                return;
            }
            waited = 0;
            if (distance < nearest - 0.5) {
                nearest = distance;
                stuck = 0;
            } else if (++stuck > STUCK_TIME) {
                // It can't get any nearer. If that's near, it's there: up a tree, or behind a wall.
                if (distance <= FOUND_RANGE * 3.0) {
                    find(quarry);
                } else {
                    giveUp();
                }
                return;
            }
            if (ticks % 20 == 1 || getNavigation().isDone()) {
                goOn(level, quarry, distance);
            }
            if (ticks % 30 == 0) {
                playSound(Voices.DOG_SNIFF.get(), 0.8F, 0.9F + random.nextFloat() * 0.1F);
            }
            if (ticks % 6 == 0) {
                Vec3 ahead = quarry.position().subtract(position()).multiply(1.0, 0.0, 1.0).normalize();
                level.sendParticles(ParticleTypes.WAX_ON, getX() + ahead.x * 1.4, getY() + 0.15, getZ() + ahead.z * 1.4, 1, 0.15, 0.05, 0.15, 0.0);
            }
        }

        /** Its owner has fallen behind: it stops, looks round, and gives them a bark. */
        private boolean isWaiting() {
            LivingEntity owner = getOwner();
            if (owner != null && owner.level() == level() && distanceToSqr(owner) <= LEAD * LEAD) {
                return false;
            }
            if (getMode() == Mode.WORK && owner == null) {
                return false;
            }
            getNavigation().stop();
            if (owner != null) {
                getLookControl().setLookAt(owner);
            }
            if (++waited % 80 == 40) {
                bark();
            }
            if (waited > WAIT_TIME) {
                giveUp();
            }
            return true;
        }

        private void goOn(ServerLevel level, LivingEntity quarry, double distance) {
            if (distance <= STRETCH * 1.6) {
                Path way = getNavigation().createPath(quarry, 1);
                if (way != null && (way.canReach() || stuck < 40)) {
                    getNavigation().moveTo(way, 1.15);
                    return;
                }
            }
            // A long way, or a hard one: a stretch at a time, over whatever ground lies that way.
            Vec3 ahead = quarry.position().subtract(position()).multiply(1.0, 0.0, 1.0).normalize();
            for (float turn : stuck < 60 ? new float[] {0.0F, 0.5F, -0.5F, 1.0F, -1.0F} : new float[] {0.8F, -0.8F, 1.5F, -1.5F}) {
                Vec3 to = position().add(ahead.yRot(turn).scale(STRETCH));
                int x = Mth.floor(to.x);
                int z = Mth.floor(to.z);
                Path way = getNavigation().createPath(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z, 1);
                if (way != null && way.canReach()) {
                    getNavigation().moveTo(way, 1.15);
                    return;
                }
            }
            Vec3 toward = DefaultRandomPos.getPosTowards(BloodhoundEntity.this, 12, 6, quarry.position(), Math.PI / 2);
            if (toward != null) {
                getNavigation().moveTo(toward.x, toward.y, toward.z, 1.15);
            }
        }

        private void giveUp() {
            tell(Component.translatable("dog.reikosfarming.trail.lost", BloodhoundEntity.this.getDisplayName()));
            leaveTrail();
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }
}
