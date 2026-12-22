package io.github.reiko45.reikosfarming.river;

import io.github.reiko45.reikosfarming.sealife.AirBreather;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.swan.Swans;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A manatee: a great grey sausage of a thing with a bristly split lip, that minds its own business and eats weed all day (see
 * {@link RiverLife}).
 *
 * <ul>
 *   <li>It crops the river ({@link GrazeGoal}): seagrass, kelp, lily pads and Pond Algae go down it ({@code manateesGraze}), and what
 *       comes out again does the crops along the bank good ({@link RiverLife#dung}).</li>
 *   <li>It loves lettuce. Give it some and it trusts you, and rolls over to have its belly rubbed.</li>
 *   <li>Algae grows on its back, it's that slow. A Brush gets it off: that's a handful of Pond Algae, and a clean manatee, until it
 *       grows back ({@code manateeAlgaeTime}). Some have old scars there from a boat.</li>
 * </ul>
 */
public class ManateeEntity extends AirBreather {
    private static final EntityDataAccessor<Boolean> DATA_MOSSY = SynchedEntityData.defineId(ManateeEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_SCARRED = SynchedEntityData.defineId(ManateeEntity.class, EntityDataSerializers.BOOLEAN);
    /** How far off it sees something green, in blocks, and how long it takes over it, in ticks. */
    public static final int GRAZE_RANGE = 9;
    public static final int GRAZE_TIME = 70;
    public static final int ROLL_TIME = 110;

    /** What it's doing: nothing in particular, breathing, eating weed, or rolling over to have its belly rubbed. */
    public enum Action {
        NONE, BREATHING, GRAZING, ROLLING
    }

    /** The game time from which algae grows on it again. */
    private long cleanUntil = NEVER;
    /** Not saved. */
    private int grazed;

    public ManateeEntity(EntityType<? extends ManateeEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.09)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.7)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FleeGoal());
        goalSelector.addGoal(1, new BreatheGoal());
        goalSelector.addGoal(2, new RollGoal());
        goalSelector.addGoal(3, new BreedGoal(this, 1.2));
        goalSelector.addGoal(4, new TemptGoal(this, 1.4, this::isFood, false));
        goalSelector.addGoal(5, new GrazeGoal());
        goalSelector.addGoal(6, new FollowParentGoal(this, 1.3));
        goalSelector.addGoal(7, new PodGoal(160));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F, 0.02F));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MOSSY, false);
        builder.define(DATA_SCARRED, false);
    }

    // --- What it is and what it's doing

    /** The name of its skin's texture. */
    public String coat() {
        return "manatee/" + (isBaby() ? "calf" : isMossy() ? "mossy" : isScarred() ? "scarred" : "grey");
    }

    /** Whether algae is growing on its back. */
    public boolean isMossy() {
        return entityData.get(DATA_MOSSY);
    }

    public void setMossy(boolean mossy) {
        entityData.set(DATA_MOSSY, mossy);
    }

    public boolean isScarred() {
        return entityData.get(DATA_SCARRED);
    }

    public void setScarred(boolean scarred) {
        entityData.set(DATA_SCARRED, scarred);
    }

    public Action getAction() {
        int action = actionId();
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    /** How many plants it has eaten. */
    public int grazed() {
        return grazed;
    }

    @Override
    protected int breathingAction() {
        return Action.BREATHING.ordinal();
    }

    @Override
    protected float turnRate() {
        return 2.5F;
    }

    @Override
    protected int hungerTime() {
        return 2400;
    }

    @Override
    protected int shallowest() {
        return 0;
    }

    @Override
    protected int deepest() {
        return 6;
    }

    @Override
    protected SoundEvent voice() {
        return RiverLife.MANATEE_SQUEAK.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 360;
    }

    @Override
    protected float blowPitch() {
        return isBaby() ? 1.5F : 1.15F;
    }

    // --- Lettuce, belly rubs, and a good scrub

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(RiverLife.MANATEE_FOOD);
    }

    /** Whether it would turn over for a rub: it trusts people, it's awake, and it's in the water. */
    public boolean wantsRub() {
        return isTrusting() && !isBaby() && isInWater() && getAction() != Action.ROLLING && getAction() != Action.BREATHING;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(Items.BRUSH) && isMossy()) {
            if (level() instanceof ServerLevel) {
                scrub();
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (stack.isEmpty() && hand == InteractionHand.MAIN_HAND && wantsRub()) {
            if (!level().isClientSide()) {
                rub();
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    /** It turns over and has its belly rubbed. */
    public void rub() {
        getNavigation().stop();
        act(Action.ROLLING.ordinal(), ROLL_TIME);
        heal(2.0F);
        spray(ParticleTypes.HEART, position().add(0.0, getBbHeight() + 0.3, 0.0), 4, 0.5, 0.2, 0.02);
        playSound(voice(), getSoundVolume(), getVoicePitch() * 1.15F);
    }

    /** The algae comes off it. */
    public void scrub() {
        setMossy(false);
        cleanUntil = level().getGameTime() + RiverLife.manateeAlgaeTime();
        spawnAtLocation(new ItemStack(Swans.POND_ALGAE_ITEM.get(), 1 + random.nextInt(3)), getBbHeight());
        spray(new BlockParticleOption(ParticleTypes.BLOCK, Swans.POND_ALGAE.get().defaultBlockState()), position().add(0.0, getBbHeight(), 0.0), 24, 0.6, 0.15, 0.05);
        playSound(SoundEvents.BRUSH_GENERIC, 1.0F, 0.9F);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && !isMossy() && cleanUntil != NEVER && level().getGameTime() >= cleanUntil) {
            setMossy(true);
            cleanUntil = NEVER;
        }
    }

    // --- Grazing

    /** Whether it would eat what's at {@code pos}: weed, and of kelp only the top, so there's some left to grow. */
    public static boolean isGrazing(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(RiverLife.MANATEES_GRAZE) && (Shores.isWater(level, pos) || Shores.isWater(level, pos.below()));
    }

    /** It eats what's at {@code pos}. */
    public void graze(BlockPos pos) {
        BlockState plant = level().getBlockState(pos);
        if (level() instanceof ServerLevel level) {
            spray(new BlockParticleOption(ParticleTypes.BLOCK, plant), Vec3.atCenterOf(pos), 12, 0.25, 0.2, 0.05);
            if (RiverLife.manateesGraze() && net.neoforged.neoforge.event.EventHooks.canEntityGrief(level, this)) {
                level.setBlock(pos, level.getFluidState(pos).createLegacyBlock(), Block.UPDATE_ALL);
            }
            fed();
            grazed++;
            heal(2.0F);
            RiverLife.dung(level, this);
        }
    }

    // --- Calves

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setMossy(random.nextInt(5) < 2);
        setScarred(random.nextInt(4) == 0);
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        ManateeEntity calf = RiverLife.MANATEE.get().create(level);
        if (calf != null) {
            calf.setTrusting(true);
            calf.cleanUntil = level.getGameTime() + RiverLife.manateeAlgaeTime() * 2L;
        }
        return calf;
    }

    // --- Sounds

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return RiverLife.MANATEE_SQUEAK.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return RiverLife.MANATEE_SQUEAK.get();
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Mossy", isMossy());
        tag.putBoolean("Scarred", isScarred());
        if (cleanUntil != NEVER) {
            tag.putLong("CleanUntil", cleanUntil);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setMossy(tag.getBoolean("Mossy"));
        setScarred(tag.getBoolean("Scarred"));
        cleanUntil = tag.contains("CleanUntil") ? tag.getLong("CleanUntil") : NEVER;
    }

    // --- Goals

    /** While it's having its belly rubbed it hangs still. */
    private final class RollGoal extends Goal {
        RollGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return getAction() == Action.ROLLING;
        }
    }

    /** Hungry, it swims up to some weed, takes it between its lips with its flippers, and munches it. */
    private final class GrazeGoal extends Goal {
        @Nullable
        private BlockPos plant;
        private int ticks;
        private int munching;

        GrazeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (isBaby() || !isInWater() || !isHungry() || getAction() != Action.NONE || (tickCount + getId()) % 20 > 1) {
                return false;
            }
            plant = Shores.nearest(level(), blockPosition(), GRAZE_RANGE, 5, at -> isGrazing(level(), at) && isClearTo(Vec3.atBottomCenterOf(at)));
            return plant != null;
        }

        @Override
        public boolean canContinueToUse() {
            return plant != null && isInWater() && ticks < 400 && isGrazing(level(), plant);
        }

        @Override
        public void start() {
            ticks = 0;
            munching = 0;
        }

        @Override
        public void stop() {
            if (getAction() == Action.GRAZING) {
                setActionId(0);
            }
            plant = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (plant == null) {
                return;
            }
            ticks++;
            Vec3 at = Vec3.atCenterOf(plant);
            Vec3 to = at.subtract(position().add(0.0, getBbHeight() / 2.0, 0.0));
            if (munching == 0 && to.length() > 1.1 + getBbWidth() * 0.7) {
                swimTo(at.add(0.0, -getBbHeight() / 2.0, 0.0), 1.2);
                return;
            }
            if (munching++ == 0) {
                setActionId(Action.GRAZING.ordinal());
            }
            setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F, 4.0F));
            yBodyRot = getYRot();
            if (munching % 18 == 1) {
                playSound(SoundEvents.GENERIC_EAT, 0.6F, 0.7F);
                spray(new BlockParticleOption(ParticleTypes.BLOCK, level().getBlockState(plant)), at, 4, 0.2, 0.2, 0.02);
            }
            if (munching >= GRAZE_TIME) {
                BlockPos eaten = plant;
                plant = null;
                graze(eaten);
            }
        }
    }
}
