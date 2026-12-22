package io.github.reiko45.reikosfarming.platypus;

import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import io.github.reiko45.reikosfarming.den.DenDweller;
import io.github.reiko45.reikosfarming.den.Dens;
import io.github.reiko45.reikosfarming.den.DigDenGoal;
import io.github.reiko45.reikosfarming.den.EnterDenGoal;
import io.github.reiko45.reikosfarming.shore.ShoreAnimal;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** A platypus. See {@link Platypuses}. */
public class PlatypusEntity extends ShoreAnimal implements DenDweller {
    private static final EntityDimensions YOUNG_DIMENSIONS = EntityDimensions.scalable(0.35F, 0.22F).withEyeHeight(0.13F);
    private static final EntityDataAccessor<Byte> DATA_COAT = SynchedEntityData.defineId(PlatypusEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_MALE = SynchedEntityData.defineId(PlatypusEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_FORAGING = SynchedEntityData.defineId(PlatypusEntity.class, EntityDataSerializers.BOOLEAN);

    /** How long it noses about one spot on the bottom, in ticks. */
    public static final int NOSE_TIME = 50;
    /** How deep it dives to forage, in blocks. */
    public static final int DIVE_DEPTH = 8;
    /** How long its venom hurts, in ticks. */
    public static final int VENOM_TIME = 200;
    /** How long one that's come ashore to dig stays there, in ticks. */
    private static final int ASHORE_TIME = 500;

    @Nullable
    private BlockPos den;
    private int eggsToLay;
    private int eggCoat;
    /** How many times it's found something on the bottom. Not saved. */
    private int foraged;
    private int ashoreTicks;

    // Client side: how brightly it's glowing.
    private float glow;
    private float glowO;
    private boolean lit;

    public PlatypusEntity(EntityType<? extends PlatypusEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new SurfaceGoal());
        goalSelector.addGoal(1, new EnterDenGoal<>(this, () -> isThreatened() && !isInWater(), this::den, () -> 1.6, () -> level().getGameTime() + 200));
        goalSelector.addGoal(2, new GoToSeaGoal(1.8) {
            @Override
            protected boolean wanted() {
                return isThreatened();
            }
        });
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new TemptGoal(this, 1.2, stack -> stack.is(Platypuses.FOOD), false));
        goalSelector.addGoal(5, new EnterDenGoal<>(this, () -> eggsToLay > 0 || !isOutTime(), this::den, () -> 1.2, () -> 0L));
        goalSelector.addGoal(6, new BankGoal());
        goalSelector.addGoal(7, new LookForHomeGoal());
        goalSelector.addGoal(7, new EatCatchGoal());
        goalSelector.addGoal(8, new ForageGoal());
        goalSelector.addGoal(9, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(10, new GoToSeaGoal(1.0) {
            @Override
            protected boolean wanted() {
                return den() != null ? isOutTime() : ashoreTicks == 0 && random.nextInt(20) == 0;
            }
        });
        goalSelector.addGoal(11, new SwimAboutGoal());
        goalSelector.addGoal(12, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(13, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, (byte) 0);
        builder.define(DATA_MALE, false);
        builder.define(DATA_FORAGING, false);
    }

    // --- What it is and what it's doing

    public int getCoat() {
        int coat = entityData.get(DATA_COAT);
        return coat >= 0 && coat < Platypuses.COATS.size() ? coat : 0;
    }

    public void setCoat(int coat) {
        entityData.set(DATA_COAT, (byte) (coat >= 0 && coat < Platypuses.COATS.size() ? coat : 0));
    }

    public String coatName() {
        return Platypuses.COATS.get(getCoat());
    }

    /** Whether it's a male, with a spur on each hind foot. Works on the client too. */
    public boolean isMale() {
        return entityData.get(DATA_MALE);
    }

    public void setMale(boolean male) {
        entityData.set(DATA_MALE, male);
    }

    /** Whether it's nosing about the bottom, with its eyes shut. Works on the client too. */
    public boolean isForaging() {
        return entityData.get(DATA_FORAGING);
    }

    public int foraged() {
        return foraged;
    }

    /** Whether it's up and about now, or asleep in its burrow, if it has one. */
    public boolean isOutTime() {
        return Platypuses.isOutTime(level());
    }

    @Override
    protected int hungerTime() {
        return Platypuses.forageTime();
    }

    @Override
    protected float landPace() {
        return isThreatened() ? 1.0F : 0.7F;
    }

    @Override
    protected SoundEvent munchSound() {
        return Platypuses.MUNCH.get();
    }

    @Override
    public int getMaxAirSupply() {
        return 1200;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Platypuses.FOOD);
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return isBaby() ? YOUNG_DIMENSIONS : super.getDefaultDimensions(pose);
    }

    /** Fed by hand, it stays; and it heals. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isFood(stack) && !level().isClientSide()) {
            setPersistenceRequired();
            heal(3.0F);
        }
        return super.mobInteract(player, hand);
    }

    // --- Venom

    /** Whoever lays hands on a male, close to, is spurred: a venom that makes them weak and ill for a while. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide() && isMale() && !isBaby() && Platypuses.venom() && source.getEntity() instanceof LivingEntity attacker
                && source.isDirect() && attacker.distanceToSqr(this) < 9.0 && !(attacker instanceof Player player && player.isCreative())
                && attacker.getMainHandItem().isEmpty()) {
            attacker.addEffect(new MobEffectInstance(MobEffects.POISON, VENOM_TIME / 2), this);
            attacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, VENOM_TIME), this);
            attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, VENOM_TIME), this);
        }
        return hurt;
    }

    // --- Its burrow and its eggs

    @Nullable
    @Override
    public BlockPos getDenPos() {
        return den;
    }

    @Override
    public void setDenPos(@Nullable BlockPos pos) {
        den = pos == null ? null : pos.immutable();
        if (den != null) {
            restrictTo(den, Platypuses.BURROW_SEARCH);
        } else {
            clearRestriction();
        }
    }

    public int eggsToLay() {
        return eggsToLay;
    }

    public int eggCoat() {
        return eggCoat;
    }

    public void setEggsToLay(int eggs, int coat) {
        eggsToLay = eggs;
        eggCoat = coat;
    }

    /** A pair has eggs, not young: one of them goes to its burrow and lays them. */
    @Override
    public void spawnChildFromBreeding(ServerLevel level, Animal mate) {
        PlatypusEntity layer = isMale() && mate instanceof PlatypusEntity other ? other : this;
        int coat = mate instanceof PlatypusEntity other && random.nextBoolean() ? other.getCoat() : getCoat();
        finalizeSpawnChildFromBreeding(level, mate, null);
        layer.setEggsToLay(1 + random.nextInt(PlatypusBurrowBlockEntity.MAX_EGGS), coat);
        layer.setPersistenceRequired();
    }

    @Override
    public boolean canFallInLove() {
        return super.canFallInLove() && eggsToLay == 0;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        PlatypusEntity young = Platypuses.ENTITY.get().create(level);
        if (young != null) {
            young.setCoat(otherParent instanceof PlatypusEntity other && random.nextBoolean() ? other.getCoat() : getCoat());
            young.setMale(random.nextBoolean());
        }
        return young;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        RandomSource random = level.getRandom();
        setCoat(random.nextInt(Platypuses.GOLDEN_CHANCE) == 0 ? 2 : random.nextInt(3) == 0 ? 1 : 0);
        setMale(random.nextBoolean());
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Nosing about the bottom

    /** What it turns up this time: a roll of {@link Platypuses#FORAGE_LOOT}. */
    public List<ItemStack> findOnBottom(ServerLevel level) {
        return level.getServer().reloadableRegistries().getLootTable(Platypuses.FORAGE_LOOT).getRandomItems(new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, position())
                .withParameter(LootContextParams.THIS_ENTITY, this)
                .create(LootContextParamSets.GIFT));
    }

    /** It has nosed something out of the mud: it eats what it can, and the rest floats up for whoever wants it. */
    public void forage(ServerLevel level) {
        foraged++;
        fed();
        for (ItemStack found : findOnBottom(level)) {
            if (isFood(found) && getCarried().isEmpty()) {
                carry(found.split(1));
            }
            if (!found.isEmpty()) {
                ItemEntity item = spawnAtLocation(found);
                if (item != null) {
                    item.setDeltaMovement(0.0, 0.08, 0.0);
                }
            }
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (ashoreTicks > 0) {
            ashoreTicks--;
        }
    }

    // --- On the client

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if ((tickCount + getId()) % 20 == 0 || tickCount == 1) {
                lit = isUnderGlowLight();
            }
            glowO = glow;
            glow = Mth.approach(glow, lit ? 1.0F : 0.0F, 0.05F);
        }
    }

    /** Whether there's a light near it that its fur glows under. */
    public boolean isUnderGlowLight() {
        int reach = Platypuses.GLOW_REACH;
        BlockPos at = blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-reach, -2, -reach), at.offset(reach, reach, reach))) {
            if (level().getBlockState(pos).is(Platypuses.GLOWS_BY)) {
                return true;
            }
        }
        return false;
    }

    /** Client side: how brightly its fur is glowing, 0 to 1. */
    public float getGlow(float partialTick) {
        return Mth.lerp(partialTick, glowO, glow);
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isUnderWater() ? null : Platypuses.AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Platypuses.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Platypuses.DEATH.get();
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", coatName());
        tag.putBoolean("Male", isMale());
        if (den != null) {
            tag.put("Den", NbtUtils.writeBlockPos(den));
        }
        if (eggsToLay > 0) {
            tag.putInt("EggsToLay", eggsToLay);
            tag.putInt("EggCoat", eggCoat);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(Math.max(0, Platypuses.COATS.indexOf(tag.getString("Coat"))));
        setMale(tag.getBoolean("Male"));
        setDenPos(NbtUtils.readBlockPos(tag, "Den").orElse(null));
        setEggsToLay(tag.getInt("EggsToLay"), tag.getInt("EggCoat"));
    }

    // --- Goals

    /** With nowhere to live, it moves into a burrow nearby, or digs one in the bank, opening onto the water. */
    private final class BankGoal extends DigDenGoal<PlatypusEntity> {
        private Direction mouth = Direction.NORTH;

        BankGoal() {
            super(PlatypusEntity.this);
        }

        @Override
        protected boolean wantsToDig(ServerLevel level) {
            return den() == null && !isThreatened();
        }

        @Nullable
        @Override
        protected DenBlockEntity findDen(ServerLevel level) {
            return Platypuses.burrowsNear(level, blockPosition(), Platypuses.BURROW_SEARCH).stream().filter(burrow -> burrow.hasRoomFor(getType()))
                    .findFirst().orElse(null);
        }

        @Nullable
        @Override
        protected BlockPos findSpot(ServerLevel level) {
            return findBank(level);
        }

        @Override
        protected boolean isSpot(ServerLevel level, BlockPos pos) {
            Direction side = Dens.canDigAt(level, pos, Platypuses.DIGGABLE) ? Platypuses.mouthSide(level, pos) : null;
            if (side == null) {
                return false;
            }
            mouth = side;
            return true;
        }

        @Override
        protected BlockState newDen() {
            return Platypuses.BURROW.get().defaultBlockState().setValue(PlatypusBurrowBlock.FACING, mouth);
        }

        @Override
        protected SoundEvent digSound() {
            return Platypuses.FORAGE.get();
        }

        @Override
        protected void setDigging(boolean digging) {
            entityData.set(DATA_FORAGING, digging);
        }

        @Override
        protected void dug(ServerLevel level, DenBlockEntity burrow) {
            super.dug(level, burrow);
            burrow.admit(PlatypusEntity.this, level.getGameTime() + 100);
        }
    }

    /** Somewhere on the bank round it to dig a burrow, opening onto the water, looked for at a few random spots; or null. */
    @Nullable
    private BlockPos findBank(ServerLevel level) {
        for (int tries = 0; tries < 24; tries++) {
            int x = getBlockX() + random.nextInt(17) - 8;
            int z = getBlockZ() + random.nextInt(17) - 8;
            BlockPos spot = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (Math.abs(spot.getY() - getBlockY()) <= 3 && Dens.canDigAt(level, spot, Platypuses.DIGGABLE) && Platypuses.mouthSide(level, spot) != null) {
                return spot;
            }
        }
        return null;
    }

    /** In the water, with nowhere to live, it climbs out where the bank's fit for a burrow, and stays ashore long enough to dig one. */
    private final class LookForHomeGoal extends GoAshoreGoal {
        LookForHomeGoal() {
            super(1.2);
        }

        @Override
        protected boolean wanted() {
            return den() == null && !isBaby() && !isThreatened() && !isInLove() && random.nextInt(8) == 0;
        }

        @Nullable
        @Override
        protected Vec3 findPlace() {
            BlockPos bank = level() instanceof ServerLevel level ? findBank(level) : null;
            return bank == null ? null : Vec3.atBottomCenterOf(bank);
        }

        @Override
        protected void arrived(Vec3 at) {
            ashoreTicks = ASHORE_TIME;
        }
    }

    /** Hungry, it dives to the bottom and noses about in the mud with its eyes shut, till it finds something. */
    private final class ForageGoal extends Goal {
        @Nullable
        private BlockPos spot;
        private int ticks;
        private int nosing;

        ForageGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isInWater() || !isHungry() || isBaby() || isThreatened() || eggsToLay > 0 || (tickCount + getId()) % 10 != 0) {
                return false;
            }
            spot = findBed();
            return spot != null;
        }

        /** Some spot on the bottom round it: water, with something solid under it. */
        @Nullable
        private BlockPos findBed() {
            for (int tries = 0; tries < 12; tries++) {
                BlockPos.MutableBlockPos at = blockPosition().offset(random.nextInt(13) - 6, 1, random.nextInt(13) - 6).mutable();
                for (int down = 0; down < DIVE_DEPTH + 2 && !Shores.isWater(level(), at); down++) {
                    at.move(Direction.DOWN);
                }
                int depth = 0;
                while (depth < DIVE_DEPTH && Shores.isWater(level(), at.below())) {
                    at.move(Direction.DOWN);
                    depth++;
                }
                if (Shores.isWater(level(), at) && level().getBlockState(at.below()).isFaceSturdy(level(), at.below(), Direction.UP)
                        && level().getBlockState(at).getCollisionShape(level(), at).isEmpty()) {
                    return at.immutable();
                }
            }
            return null;
        }

        @Override
        public void start() {
            ticks = 0;
            nosing = 0;
            getNavigation().stop();
        }

        @Override
        public boolean canContinueToUse() {
            return spot != null && ticks < 300 && isInWater() && !isThreatened();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (spot == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            Vec3 bed = new Vec3(spot.getX() + 0.5, spot.getY() + 0.1, spot.getZ() + 0.5);
            Vec3 away = bed.subtract(position());
            if (nosing == 0 && away.horizontalDistance() > 0.9 || Math.abs(away.y) > 0.8) {
                getMoveControl().setWantedPosition(bed.x, bed.y, bed.z, 1.3);
                return;
            }
            entityData.set(DATA_FORAGING, true);
            nosing++;
            // Slowly round and about, sweeping its bill from side to side.
            double angle = nosing * 0.12;
            getMoveControl().setWantedPosition(bed.x + Math.cos(angle) * 0.6, bed.y, bed.z + Math.sin(angle) * 0.6, 0.35);
            if (nosing % 10 == 5) {
                playSound(Platypuses.FORAGE.get(), 0.4F, 0.9F + random.nextFloat() * 0.3F);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(spot.below())), getX(), spot.getY() + 0.1, getZ(),
                        5, 0.2, 0.05, 0.2, 0.02);
                level.sendParticles(ParticleTypes.BUBBLE, getX(), getY() + 0.2, getZ(), 3, 0.15, 0.1, 0.15, 0.02);
            }
            if (nosing >= NOSE_TIME) {
                forage(level);
                spot = null;
            }
        }

        @Override
        public void stop() {
            entityData.set(DATA_FORAGING, false);
            spot = null;
        }
    }
}
